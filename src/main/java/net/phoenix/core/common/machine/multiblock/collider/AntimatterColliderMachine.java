package net.phoenix.core.common.machine.multiblock.collider;

import com.gregtechceu.gtceu.api.blockentity.BlockEntityCreationInfo;
import com.gregtechceu.gtceu.api.capability.IEnergyContainer;
import com.gregtechceu.gtceu.api.capability.recipe.EURecipeCapability;
import com.gregtechceu.gtceu.api.capability.recipe.IO;
import com.gregtechceu.gtceu.api.capability.recipe.IRecipeHandler;
import com.gregtechceu.gtceu.api.data.chemical.ChemicalHelper;
import com.gregtechceu.gtceu.api.data.tag.TagPrefix;
import com.gregtechceu.gtceu.api.machine.ConditionalSubscriptionHandler;
import com.gregtechceu.gtceu.api.machine.multiblock.MultiblockControllerMachine;
import com.gregtechceu.gtceu.api.sync_system.annotations.SaveField;
import com.gregtechceu.gtceu.api.sync_system.annotations.SyncToClient;
import com.gregtechceu.gtceu.common.data.GTMaterials;
import com.gregtechceu.gtceu.common.machine.multiblock.part.FluidHatchPartMachine;
import com.gregtechceu.gtceu.common.machine.multiblock.part.ItemBusPartMachine;

import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;

public class AntimatterColliderMachine extends MultiblockControllerMachine
                                       implements com.gregtechceu.gtceu.api.machine.feature.IMuiMachine {

    public static final int POWER = 0;
    public static final int ITEMS = 1;
    public static final int TRAP_CAP = 2000;

    public static final int AM_PER_ITEM = 50;

    public static final long EU_PER_AM = 100_000L;
    private static final int MATTER_MB = 100;
    private static final long BASE_UPKEEP = 4096L;
    private static final long BEAM_UPKEEP = 200L;
    private static final int MAX_BURN_PER_TICK = 5;

    @SaveField
    @SyncToClient
    private int beam;

    @SaveField
    @SyncToClient
    private int mode;

    @SaveField
    @SyncToClient
    private int trap;

    @SaveField
    @SyncToClient
    private boolean lit;

    @SyncToClient
    private int collisions;

    @SyncToClient
    private int itemsMade;

    @SyncToClient
    private boolean powered = true;

    @SyncToClient
    private boolean matterOk = true;

    @SyncToClient
    private int energyUse;

    @SyncToClient
    private int emitting;

    private int cooldown;
    private final Deque<ItemStack> pending = new ArrayDeque<>();
    private final ConditionalSubscriptionHandler tickHandler;

    public AntimatterColliderMachine(BlockEntityCreationInfo info) {
        super(info);
        this.tickHandler = new ConditionalSubscriptionHandler(this, this::colliderTick, this::isFormed);
    }

    public int beam() {
        return beam;
    }

    public int mode() {
        return mode;
    }

    public int trap() {
        return trap;
    }

    public boolean lit() {
        return lit;
    }

    public int collisions() {
        return collisions;
    }

    public int itemsMade() {
        return itemsMade;
    }

    public boolean powerOk() {
        return powered;
    }

    public boolean matterOk() {
        return matterOk;
    }

    public int energyUse() {
        return energyUse;
    }

    public int emitting() {
        return emitting;
    }

    public void control(int which, int value) {
        if (which == 0) {
            beam = Math.max(0, Math.min(100, value));
            syncDataHolder.markClientSyncFieldDirty("beam");
        } else if (which == 1) {
            mode = value == ITEMS ? ITEMS : POWER;
            syncDataHolder.markClientSyncFieldDirty("mode");
        }
    }

    @Override
    public void onLoad() {
        super.onLoad();
        tickHandler.initialize(getLevel());
    }

    @Override
    public void onUnload() {
        tickHandler.unsubscribe();
        super.onUnload();
    }

    @Override
    public void formStructure(String substructureName) {
        super.formStructure(substructureName);
        energyCache.clear();
        tickHandler.updateSubscription();
    }

    @Override
    public void invalidateStructure(String substructureName) {
        super.invalidateStructure(substructureName);
        energyCache.clear();
        tickHandler.updateSubscription();
    }

    private final java.util.EnumMap<IO, List<IEnergyContainer>> energyCache = new java.util.EnumMap<>(IO.class);

    private List<IEnergyContainer> energyHatches(IO io) {
        var cached = energyCache.get(io);
        if (cached == null) energyCache.put(io, cached = scanEnergyHatches(io));
        return cached;
    }

    private List<IEnergyContainer> scanEnergyHatches(IO io) {
        List<IEnergyContainer> found = new ArrayList<>();
        for (var part : getParts()) {
            for (var list : part.getRecipeHandlers()) {
                if (!list.isValid(io)) continue;
                for (IRecipeHandler<?> handler : list.getCapability(EURecipeCapability.CAP)) {
                    if (handler instanceof IEnergyContainer container) found.add(container);
                }
            }
        }
        return found;
    }

    private long inputCapacity() {
        long total = 0L;
        for (var c : energyHatches(IO.IN)) total += c.getEnergyCapacity();
        return total;
    }

    private long fitToHatches(long wanted) {
        long cap = inputCapacity();
        return cap <= 0 ? wanted : Math.min(wanted, Math.max(1L, cap * 3L / 4L));
    }

    private long energyAvailable() {
        long total = 0L;
        for (var hatch : energyHatches(IO.IN)) total += hatch.getEnergyStored();
        return total;
    }

    private void takeEnergy(long amount) {
        long left = amount;
        for (var hatch : energyHatches(IO.IN)) {
            if (left <= 0) break;
            long take = Math.min(left, hatch.getEnergyStored());
            if (take > 0) {
                hatch.changeEnergy(-take);
                left -= take;
            }
        }
    }

    private long giveEnergy(long amount) {
        long left = amount;
        for (var hatch : energyHatches(IO.OUT)) {
            if (left <= 0) break;
            long room = Math.max(0L,
                    hatch.getEnergyCapacity() - hatch.getEnergyStored());
            long put = Math.min(left, room);
            if (put > 0) {
                hatch.changeEnergy(put);
                left -= put;
            }
        }
        return amount - left;
    }

    private boolean takeMatter() {
        for (var part : getParts()) {
            if (!(part instanceof FluidHatchPartMachine hatch) || hatch.tank.getHandlerIO() != IO.IN) continue;
            for (int tank = 0; tank < hatch.tank.getTanks(); tank++) {
                FluidStack inside = hatch.tank.getFluidInTank(tank);
                if (inside.getAmount() < MATTER_MB) continue;
                FluidStack taken = hatch.tank.drainInternal(new FluidStack(inside.getFluid(), MATTER_MB),
                        IFluidHandler.FluidAction.EXECUTE);
                if (taken.getAmount() >= MATTER_MB) return true;
            }
        }
        return false;
    }

    private static ItemStack rareItem(RandomSource random) {
        int roll = random.nextInt(100);
        if (roll < 40) return ChemicalHelper.get(TagPrefix.dust, GTMaterials.Neutronium, 1);
        if (roll < 65) return ChemicalHelper.get(TagPrefix.ingot, GTMaterials.Naquadria, 1);
        if (roll < 80) return ChemicalHelper.get(TagPrefix.dust, GTMaterials.Naquadah, 2);
        if (roll < 92) return ChemicalHelper.get(TagPrefix.plate, GTMaterials.Neutronium, 1);
        return ChemicalHelper.get(TagPrefix.gem, GTMaterials.NetherStar, 1);
    }

    private void deliver() {
        while (!pending.isEmpty()) {
            ItemStack head = pending.pollFirst();
            for (var part : getParts()) {
                if (!(part instanceof ItemBusPartMachine bus) || bus.getInventory().getHandlerIO() != IO.OUT) continue;
                var inv = bus.getInventory();
                for (int slot = 0; slot < inv.getSlots() && !head.isEmpty(); slot++) {
                    head = inv.insertItem(slot, head, false);
                }
                if (head.isEmpty()) break;
            }
            if (!head.isEmpty()) {
                pending.addFirst(head);
                return;
            }
        }
    }

    private void colliderTick() {
        if (getLevel() == null || getLevel().isClientSide) return;

        long need = BASE_UPKEEP + beam * BEAM_UPKEEP;
        need = fitToHatches(need);
        boolean ok = inputCapacity() > 0 && energyAvailable() >= need;
        if (!lit) {
            if (!ok) {
                powered = false;
                energyUse = 0;
                emitting = 0;
                publish();
                return;
            }
            lit = true;
            syncDataHolder.markClientSyncFieldDirty("lit");
        }
        if (ok) takeEnergy(need);

        if (cooldown > 0) cooldown--;
        if (ok && beam > 0 && cooldown <= 0) {
            if (takeMatter()) {
                matterOk = true;
                int made = 2 + beam / 20 + getLevel().random.nextInt(3);
                trap = Math.min(TRAP_CAP, trap + made);
                collisions++;
                syncDataHolder.markClientSyncFieldDirty("collisions");
                cooldown = Math.max(6, 40 - beam * 3 / 10);
            } else {
                matterOk = false;
            }
        }

        if (!ok) trap = Math.max(0, trap - 2);

        long out = 0;
        if (ok && trap > 0) {
            if (mode == POWER) {
                long put = giveEnergy(Math.min(trap, MAX_BURN_PER_TICK) * EU_PER_AM);
                int spent = (int) Math.ceil(put / (double) EU_PER_AM);
                trap = Math.max(0, trap - spent);
                out = put;
            } else if (getLevel().getGameTime() % 20 == 0 && trap >= AM_PER_ITEM && pending.size() < 8) {
                trap -= AM_PER_ITEM;
                pending.add(rareItem(getLevel().random));
                itemsMade++;
                syncDataHolder.markClientSyncFieldDirty("itemsMade");
            }
        }
        if (getLevel().getGameTime() % 10 == 0) deliver();

        powered = ok;
        energyUse = (int) Math.min(Integer.MAX_VALUE, need);
        emitting = (int) Math.min(Integer.MAX_VALUE, out);
        publish();
    }

    private void publish() {
        boolean push = getLevel() != null && getLevel().getGameTime() % 2 == 0;
        if (push) {
            for (String name : new String[] { "trap", "powered", "matterOk", "energyUse", "emitting" }) {
                syncDataHolder.markClientSyncFieldDirty(name);
            }
        }
    }

    @Override
    public brachy.modularui.screen.ModularPanel<?> buildUI(brachy.modularui.factory.PosGuiData data,
                                                           brachy.modularui.value.sync.PanelSyncManager syncManager,
                                                           brachy.modularui.screen.UISettings settings) {
        return net.phoenix.core.util.PatternErrorUi.with(this, syncManager,
                net.phoenixvine.wiki.ui.hud.MachineHud.build(this, data, syncManager, settings, (id, value) -> {},
                        this::hudModel));
    }

    private static float frac(double v, double max) {
        return (float) Math.max(0.0, Math.min(1.0, v / max));
    }

    private net.phoenixvine.wiki.ui.hud.HudModel hudModel() {
        var T = net.phoenixvine.wiki.ui.hud.HudTheme.NEON;
        return net.phoenixvine.wiki.ui.hud.HudModel.of("Antimatter Collider")
                .theme(T)
                .formed(this::isFormed)
                .hero(net.phoenixvine.wiki.ui.hud.Heroes.equaliser(
                        net.phoenixvine.wiki.ui.hud.Heroes.eased(() -> lit() ? beam() / 100f : 0f),
                        net.phoenixvine.wiki.ui.hud.Heroes.eased(() -> lit() ? trap() / 100f : 0f), T.accent(),
                        T.accent2()), 40)
                .badge(() -> !powerOk() ?
                        new net.phoenixvine.wiki.ui.hud.HudModel.Badge("NO POWER",
                                net.phoenixvine.wiki.ui.hud.HudModel.ORANGE) :
                        !matterOk() ?
                                new net.phoenixvine.wiki.ui.hud.HudModel.Badge("NO MATTER",
                                        net.phoenixvine.wiki.ui.hud.HudModel.RED) :
                                lit() ? new net.phoenixvine.wiki.ui.hud.HudModel.Badge("COLLIDING",
                                        net.phoenixvine.wiki.ui.hud.HudModel.CYAN) :
                                        new net.phoenixvine.wiki.ui.hud.HudModel.Badge("IDLE",
                                                net.phoenixvine.wiki.ui.hud.HudModel.DIM))
                .subtitle(() -> mode() == POWER ? "Burning antimatter for power" : "Making items from collisions")
                .cells(() -> java.util.List.of(
                        net.phoenixvine.wiki.ui.hud.HudModel.cell("MODE", mode() == POWER ? "Power" : "Items",
                                "set on the full screen", net.phoenixvine.wiki.ui.hud.HudModel.CYAN),
                        net.phoenixvine.wiki.ui.hud.HudModel.cell("BEAM", beam() + "%", "upkeep rises with it",
                                net.phoenixvine.wiki.ui.hud.HudModel.PURPLE),
                        net.phoenixvine.wiki.ui.hud.HudModel.cell("TRAP", trap() + "%", "antimatter burn rate",
                                net.phoenixvine.wiki.ui.hud.HudModel.BLUE),
                        net.phoenixvine.wiki.ui.hud.HudModel.cell("COLLISIONS", Integer.toString(collisions()),
                                itemsMade() + " items made",
                                net.phoenixvine.wiki.ui.hud.HudModel.GOLD),
                        net.phoenixvine.wiki.ui.hud.HudModel.cell("POWER", energyUse() + " EU/t",
                                powerOk() ? "supplied" : "short",
                                powerOk() ? net.phoenixvine.wiki.ui.hud.HudModel.GREEN :
                                        net.phoenixvine.wiki.ui.hud.HudModel.RED),
                        net.phoenixvine.wiki.ui.hud.HudModel.cell("OUTPUT", emitting() + " EU/t",
                                matterOk() ? "matter fed" : "no matter",
                                matterOk() ? net.phoenixvine.wiki.ui.hud.HudModel.GREEN :
                                        net.phoenixvine.wiki.ui.hud.HudModel.RED)))
                .notes(() -> java.util.List.of(net.phoenixvine.wiki.ui.hud.HudModel.line(
                        "Sneak-click with an empty hand for the full Collider screen.",
                        net.phoenixvine.wiki.ui.hud.HudModel.MID)))
                .math(() -> java.util.List.of(
                        net.phoenixvine.wiki.ui.hud.HudModel.heading("BEAM"),
                        net.phoenixvine.wiki.ui.hud.HudModel.line(
                                "more beam makes more collisions, and costs more power to hold",
                                net.phoenixvine.wiki.ui.hud.HudModel.MID),
                        net.phoenixvine.wiki.ui.hud.HudModel.heading("TRAP"),
                        net.phoenixvine.wiki.ui.hud.HudModel.line(
                                "how much antimatter the trap may burn each tick in Power mode",
                                net.phoenixvine.wiki.ui.hud.HudModel.MID),
                        net.phoenixvine.wiki.ui.hud.HudModel.heading("NOW"),
                        net.phoenixvine.wiki.ui.hud.HudModel.line("beam " + beam() + "%, trap " + trap() + "%",
                                net.phoenixvine.wiki.ui.hud.HudModel.WHITE),
                        net.phoenixvine.wiki.ui.hud.HudModel.line(
                                collisions() + " collisions, " + itemsMade() + " items made",
                                net.phoenixvine.wiki.ui.hud.HudModel.WHITE)))
                .graph("beam %", net.phoenixvine.wiki.ui.hud.HudModel.PURPLE, () -> (float) beam(), 100.0f)
                .graph("trap %", net.phoenixvine.wiki.ui.hud.HudModel.BLUE, () -> (float) trap(), 100.0f)
                .graph("EU/t out", net.phoenixvine.wiki.ui.hud.HudModel.ORANGE, () -> (float) emitting(), 0.0f)
                .graph("EU/t in", net.phoenixvine.wiki.ui.hud.HudModel.GREEN, () -> (float) energyUse(), 0.0f);
    }

    @Override
    public net.minecraft.world.InteractionResult onUse(com.gregtechceu.gtceu.utils.ExtendedUseOnContext context) {
        if (isFormed() && context.getPlayer().isShiftKeyDown() &&
                net.phoenix.core.common.machine.multiblock.ScreenUse.opens(context.getItemInHand())) {
            if (context.getPlayer() instanceof net.minecraft.server.level.ServerPlayer player) {
                net.neoforged.neoforge.network.PacketDistributor.sendToPlayer(player,
                        new ColliderPackets.Open(getBlockPos()));
            }
            return net.minecraft.world.InteractionResult.sidedSuccess(isRemote());
        }
        return super.onUse(context);
    }
}
