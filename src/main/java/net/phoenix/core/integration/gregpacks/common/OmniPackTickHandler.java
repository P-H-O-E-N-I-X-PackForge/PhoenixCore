package net.phoenix.core.integration.gregpacks.common;

import com.gregtechceu.gtceu.api.capability.GTCapability;
import com.gregtechceu.gtceu.api.capability.IElectricItem;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.energy.IEnergyStorage;
import net.neoforged.neoforge.event.EventHooks;
import net.neoforged.neoforge.event.entity.player.PlayerContainerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.phoenix.core.PhoenixCore;
import net.phoenix.core.configs.PhoenixConfigs;
import net.phoenix.core.integration.gregpacks.common.block.OmniPackBlockEntity;
import net.phoenix.core.integration.gregpacks.common.energy.OmniPackCharger;
import net.phoenix.core.integration.gregpacks.common.inventory.OmniPackInventory;
import net.phoenix.core.integration.gregpacks.common.inventory.OmniPackMenu;
import net.phoenix.core.integration.gregpacks.common.item.OmniPackItem;
import net.phoenix.core.integration.gregpacks.common.item.OmniPackTier;
import net.phoenix.core.integration.gregpacks.common.registry.OmniPackBlockItem;
import net.phoenix.core.integration.gregpacks.common.upgrade.UpgradeEffects;
import net.phoenix.core.integration.gregpacks.common.util.FeedingConfigHelper;
import net.phoenix.core.integration.gregpacks.common.util.JetpackConfigHelper;
import net.phoenix.core.integration.gregpacks.common.util.MagnetConfigHelper;
import net.phoenix.core.integration.gregpacks.common.util.PackSettings;
import net.phoenix.core.integration.gregpacks.common.util.WornPackHelper;
import net.phoenix.core.integration.gregpacks.network.CPacketJetpackControl;
import net.phoenix.core.integration.gregpacks.network.CPacketKeyState;
import net.phoenix.core.integration.gregpacks.network.SPacketJetpackThrust;
import net.phoenix.core.util.StackNbt;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@EventBusSubscriber(modid = PhoenixCore.MOD_ID)
public class OmniPackTickHandler {

    private static final int TICK_INTERVAL = 10;
    private static final String TAG_EU = "StoredEU";
    private static final String TAG_JETPACK_FLIGHT = "phoenixcore_jetpack_flight";

    // A player is in JETPACK_TICKS while the jetpack is engaged (the value is how long). It ends on touching the
    // ground, taking the pack off, a double tap on space or the toggle key.
    private static final Map<UUID, Integer> JETPACK_TICKS = new ConcurrentHashMap<>();
    // Players who just stopped the jetpack while still holding space: no re-engaging until space is released
    private static final Set<UUID> JETPACK_LOCK = ConcurrentHashMap.newKeySet();
    // A double tap only stops the jetpack after it has run this long (0.5 s), so tapping twice to lift off is safe
    private static final int JETPACK_DOUBLE_TAP_MIN_TICKS = 10;
    // Ticks after engaging during which being on the ground does not end it (lifting off from the ground)
    private static final int JETPACK_GROUND_GRACE = 3;
    // Jetpack II horizontal speed is reduced by this much at the maximum speed setting (5), ramping in from 3
    private static final float JETPACK_MAX_SPEED_REDUCTION = 0.20f;

    @SubscribeEvent
    public static void onContainerClose(PlayerContainerEvent.Close event) {
        if (!(event.getContainer() instanceof OmniPackMenu menu)) return;
        Player player = event.getEntity();

        OmniPackBlockEntity be = menu.getSourceBlockEntity();
        if (be != null) {
            be.setChanged();
            return;
        }

        ItemStack packStack = menu.getActiveStack();
        if (packStack == null || packStack.isEmpty()) return;

        if (menu.getCraftingContainer() != null) menu.getCraftingContainer().forceSave();
        menu.getPackInventory().saveToItem(packStack);
        menu.getUpgradeInventory().saveUpgradesToItem(packStack);
        menu.getChargingInventory().saveChargingToItem(packStack);
        menu.getToolbeltInventory().saveToolbeltToItem(packStack);
        menu.getStonecutterInventory().saveStonecutterToItem(packStack);
        player.getInventory().setChanged();

        int packSlot = menu.getPackSlotIndex();
        if (packSlot >= 0) {} else if (net.neoforged.fml.ModList.get().isLoaded("curios")) {
            top.theillusivec4.curios.api.CuriosApi.getCuriosInventory(player).ifPresent(inv -> {
                var slots = inv.getCurios();
                if (slots.containsKey("back")) {
                    // back to the slot the pack is in, which need not be the first one
                    var stacks = slots.get("back").getStacks();
                    for (int i = 0; i < stacks.getSlots(); i++) {
                        if (stacks.getStackInSlot(i) == packStack) {
                            stacks.setStackInSlot(i, packStack);
                            break;
                        }
                    }
                }
            });
        }
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        Player player = event.getEntity();
        if (player.level().isClientSide) return;

        setJetpackFlight(player, tickPack(player, player.level()));
    }

    /** Runs what the player's pack does each tick. Returns true while the jetpack is flying the player. */
    private static boolean tickPack(Player player, Level level) {
        ItemStack activeStack = WornPackHelper.find(player);
        boolean canJetpack = !activeStack.isEmpty();

        if (activeStack.isEmpty()) {
            activeStack = findPackInInventory(player);
            canJetpack = false;
        }

        if (activeStack == null || activeStack.isEmpty()) {
            clearJetpack(player.getUUID());
            return false;
        }

        OmniPackTier tier = getTier(activeStack);
        if (tier == null) {
            clearJetpack(player.getUUID());
            return false;
        }

        OmniPackInventory upgInv = OmniPackInventory.fromUpgradeItem(activeStack, tier.defaultMaxUpgrades);
        UpgradeEffects effects = new UpgradeEffects(tier, upgInv);

        if (effects.magnetRadius > 0 && PackSettings.isEnabled(activeStack, PackSettings.Module.MAGNET)) {
            applyMagnet(player, level, effects.magnetRadius, effects.magnetModule);
        }

        if (player.tickCount % TICK_INTERVAL == 0) feedFromFirstPack(player, activeStack);

        // EU in from batteries in the inventory, EU out into the charging slots
        if (PackSettings.isEnabled(activeStack, PackSettings.Module.CHARGING)) {
            applyBatteryPull(player, activeStack, effects);
            OmniPackMenu openMenu = null;
            if (player.containerMenu instanceof OmniPackMenu opm && opm.getSourceBlockEntity() == null &&
                    opm.getActiveStack() == activeStack) {
                openMenu = opm;
            }
            applyCharging(activeStack, effects, openMenu);
        }

        // the jetpack only works while the pack is worn
        if (!canJetpack || !PackSettings.isEnabled(activeStack, PackSettings.Module.JETPACK)) {
            clearJetpack(player.getUUID());
            return false;
        }
        return applyJetpack(player, activeStack, effects, upgInv);
    }

    private static void applyBatteryPull(Player player, ItemStack packStack, UpgradeEffects effects) {
        long cap = effects.totalEnergyStorage;
        if (cap <= 0) return;

        long stored = getStoredEU(packStack);
        if (stored >= cap) return;

        var energyCfg = com.gregtechceu.gtceu.config.ConfigHolder.INSTANCE.compat.energy;
        boolean feEnabled = energyCfg.enableFEConverters;
        int feToEu = Math.max(1, energyCfg.feToEuRatio);

        net.minecraft.world.entity.player.Inventory inv = player.getInventory();
        boolean dirty = false;

        for (int pass = 0; pass < 2 && stored < cap; pass++) {
            List<ItemStack> list = pass == 0 ? inv.items : inv.offhand;
            for (ItemStack stack : list) {
                if (stored >= cap) break;
                if (stack.isEmpty() || getTier(stack) != null) continue;

                IElectricItem electric = stack.getCapability(GTCapability.CAPABILITY_ELECTRIC_ITEM);
                if (electric != null) {
                    if (electric.canProvideChargeExternally() && electric.isDischargeMode()) {
                        long pulled = electric.discharge(cap - stored, Integer.MAX_VALUE, false, true, false);
                        if (pulled > 0) {
                            stored += pulled;
                            dirty = true;
                        }
                    }
                    continue;
                }

                if (!feEnabled) continue;
                IEnergyStorage fe = stack.getCapability(Capabilities.EnergyStorage.ITEM);
                if (fe == null || !fe.canExtract()) continue;

                long euWanted = Math.min(cap - stored, Integer.MAX_VALUE / feToEu);
                int available = fe.extractEnergy((int) (euWanted * feToEu), true);
                long euGained = available / feToEu;
                if (euGained <= 0) continue;

                int extracted = fe.extractEnergy((int) (euGained * feToEu), false);
                long gained = extracted / feToEu;
                if (gained > 0) {
                    stored += gained;
                    dirty = true;
                }
            }
        }

        if (dirty) {
            setStoredEU(packStack, stored, cap);
            inv.setChanged();
        }
    }

    /** Pushes the pack's EU into the items in its charging slots. */
    private static void applyCharging(ItemStack packStack, UpgradeEffects effects, OmniPackMenu openMenu) {
        if (!effects.hasCharging || effects.chargeRatePerItem <= 0) return;

        long stored = getStoredEU(packStack);
        if (stored <= 0) return;
        if (openMenu == null && !OmniPackInventory.hasChargingItems(packStack)) return;

        OmniPackInventory chargeInv = openMenu != null ? openMenu.getChargingInventory() :
                OmniPackInventory.fromChargingItem(packStack, OmniPackCharger.MAX_SLOTS);

        long used = OmniPackCharger.chargeSlots(chargeInv, effects.chargingSlots, stored, effects.chargeRatePerItem);
        if (used <= 0) return;

        chargeInv.saveChargingToItem(packStack);
        setStoredEU(packStack, stored - used, effects.totalEnergyStorage);
        if (openMenu != null) openMenu.broadcastChanges();
    }

    public static ItemStack findActivePack(Player player) {
        ItemStack worn = findPackInCurios(player);
        if (worn != null && !worn.isEmpty()) return worn;
        return findPackInInventory(player);
    }

    public static OmniPackTier packTier(ItemStack stack) {
        return getTier(stack);
    }

    private static ItemStack findPackInInventory(Player player) {
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack stack = player.getInventory().getItem(i);
            if (getTier(stack) != null) return stack;
        }
        return null;
    }

    private static ItemStack findPackInCurios(Player player) {
        if (!net.neoforged.fml.ModList.get().isLoaded("curios")) return null;
        return top.theillusivec4.curios.api.CuriosApi.getCuriosInventory(player)
                .map(inv -> {
                    var slots = inv.getCurios();
                    if (!slots.containsKey("back")) return ItemStack.EMPTY;
                    var handler = slots.get("back").getStacks();
                    for (int i = 0; i < handler.getSlots(); i++) {
                        ItemStack s = handler.getStackInSlot(i);
                        if (getTier(s) != null) return s;
                    }
                    return ItemStack.EMPTY;
                })
                .orElse(ItemStack.EMPTY);
    }

    private static void applyMagnet(Player player, Level level, int radius, ItemStack magnetModule) {
        java.util.function.Predicate<ItemStack> filter = MagnetConfigHelper.filterOf(magnetModule);
        AABB area = player.getBoundingBox().inflate(radius);
        List<ItemEntity> items = level.getEntitiesOfClass(ItemEntity.class, area);
        for (ItemEntity entity : items) {
            if (entity.hasPickUpDelay()) continue;
            if (getTier(entity.getItem()) != null) continue;
            if (!filter.test(entity.getItem())) continue;
            entity.playerTouch(player);
        }
    }

    /** Packs the player carries: the worn ones first (back slot, then chest), then the inventory in slot order. */
    private static List<ItemStack> carriedPacks(Player player, ItemStack worn) {
        List<ItemStack> packs = new java.util.ArrayList<>();
        if (!worn.isEmpty()) packs.add(worn);
        for (ItemStack stack : player.getInventory().armor) {
            if (stack != worn && getTier(stack) != null) packs.add(stack);
        }
        for (ItemStack stack : player.getInventory().items) {
            if (stack != worn && getTier(stack) != null) packs.add(stack);
        }
        for (ItemStack stack : player.getInventory().offhand) {
            if (stack != worn && getTier(stack) != null) packs.add(stack);
        }
        return packs;
    }

    /** Looks through every pack, and eats from the first one that has a Feeding module and a food it may eat. */
    private static void feedFromFirstPack(Player player, ItemStack worn) {
        for (ItemStack pack : carriedPacks(player, worn)) {
            OmniPackTier tier = getTier(pack);
            if (tier == null) continue;
            OmniPackInventory upgInv = OmniPackInventory.fromUpgradeItem(pack, tier.defaultMaxUpgrades);
            UpgradeEffects effects = new UpgradeEffects(tier, upgInv);
            if (!effects.hasFeeding || !PackSettings.isEnabled(pack, PackSettings.Module.FEEDING)) continue;
            if (applyFeeding(player, pack, effects, upgInv)) return;
        }
    }

    private static boolean applyFeeding(Player player, ItemStack packStack, UpgradeEffects effects,
                                        OmniPackInventory upgInv) {
        ItemStack module = FeedingConfigHelper.findModule(upgInv);
        int threshold = FeedingConfigHelper.getThreshold(module);
        if (player.getFoodData().getFoodLevel() >= threshold) return true;

        OmniPackInventory packInv = OmniPackInventory.fromItem(packStack, effects.totalSlots);
        int slot = FeedingConfigHelper.pickFood(module, player, packInv);
        if (slot < 0) return false;
        ItemStack food = packInv.getItem(slot);
        if (food.getItem().getFoodProperties(food, player) == null) return false;

        eat(player, food.copyWithCount(1));
        if (!player.hasInfiniteMaterials()) food.shrink(1);
        if (food.isEmpty()) packInv.setItem(slot, ItemStack.EMPTY);
        packInv.saveToItem(packStack);
        player.getInventory().setChanged();
        return true;
    }

    /**
     * Eats the way the player would, so effects, stew contents and mods that watch for eating all apply. Hands back
     * the bowl or bottle.
     */
    private static void eat(Player player, ItemStack single) {
        ItemStack original = single.copy();
        ItemStack left = EventHooks.onItemUseFinish(player, original, 0,
                single.finishUsingItem(player.level(), player));
        // in creative nothing is used up, so what comes back is the food itself
        if (left.isEmpty() || player.hasInfiniteMaterials() || ItemStack.isSameItem(left, original)) return;
        player.getInventory().placeItemBackInInventory(left);
    }

    // ---------------------------------------------------------------- jetpack state

    private static void clearJetpack(UUID id) {
        JETPACK_TICKS.remove(id);
        JETPACK_LOCK.remove(id);
    }

    // Stops the jetpack. If space is still held it cannot re-engage until space is released.
    private static void stopJetpack(Player player) {
        UUID id = player.getUUID();
        JETPACK_TICKS.remove(id);
        if (CPacketKeyState.isJumping(player)) JETPACK_LOCK.add(id);
    }

    /**
     * Called by CPacketJetpackControl. DOUBLE_TAP stops a jetpack that has been running for at least half a second.
     * TOGGLE stops a running jetpack, or starts hovering while in the air (on the ground use space to lift off).
     */
    public static void handleJetpackControl(ServerPlayer player, int action) {
        ItemStack pack = WornPackHelper.find(player);
        if (pack.isEmpty()) {
            clearJetpack(player.getUUID());
            return;
        }
        OmniPackTier tier = getTier(pack);
        if (tier == null) return;

        UpgradeEffects effects = new UpgradeEffects(tier,
                OmniPackInventory.fromUpgradeItem(pack, tier.defaultMaxUpgrades));
        if (!effects.hasJetpack1 && !effects.hasJetpack2) return;

        UUID id = player.getUUID();
        Integer ticks = JETPACK_TICKS.get(id);

        if (action == CPacketJetpackControl.DOUBLE_TAP) {
            if (ticks != null && ticks >= JETPACK_DOUBLE_TAP_MIN_TICKS) stopJetpack(player);
        } else if (action == CPacketJetpackControl.TOGGLE) {
            if (ticks != null) stopJetpack(player);
            else if (!player.onGround()) JETPACK_TICKS.put(id, 0);
        }
    }

    // levels up to 3 are unchanged; above that the horizontal speed ramps down to (1 - reduction) at level 5
    private static float jetpackSpeedFactor(int speedLevel) {
        float t = Math.max(0f, Math.min(1f, (speedLevel - 3) / 2f));
        return 1f - JETPACK_MAX_SPEED_REDUCTION * t;
    }

    /**
     * Only runs while engaged: space starts it, then it hovers until it is stopped (see JETPACK_TICKS).
     * Returns true while the jetpack is flying the player this tick.
     */
    private static boolean applyJetpack(Player player, ItemStack packStack, UpgradeEffects effects,
                                        OmniPackInventory upgInv) {
        UUID id = player.getUUID();
        if (!effects.hasJetpack1 && !effects.hasJetpack2) {
            clearJetpack(id);
            return false;
        }

        boolean jumping = CPacketKeyState.isJumping(player);
        boolean sneaking = CPacketKeyState.isSneaking(player);
        boolean inAir = !player.onGround();

        // after a stop the lock ends as soon as space is released
        if (!jumping) JETPACK_LOCK.remove(id);

        Integer engagedTicks = JETPACK_TICKS.get(id);
        if (engagedTicks == null) {
            // not engaged: pressing space starts it
            if (!jumping || JETPACK_LOCK.contains(id)) return false;
            JETPACK_TICKS.put(id, 0);
        } else {
            int ticks = engagedTicks + 1;
            // touching the ground ends it (skipped for the first ticks so lifting off the ground works)
            if (!inAir && !jumping && ticks > JETPACK_GROUND_GRACE) {
                JETPACK_TICKS.remove(id);
                return false;
            }
            JETPACK_TICKS.put(id, ticks);
        }

        // Jetpack II settings live on the module item, Jetpack I is fixed at 3/3
        ItemStack jetpackModule = effects.hasJetpack2 ? JetpackConfigHelper.findModule(upgInv) : ItemStack.EMPTY;
        int speedLevel = JetpackConfigHelper.getSpeed(jetpackModule);
        int thrustLevel = JetpackConfigHelper.getThrust(jetpackModule);

        if (!inAir && !jumping) return false;

        PhoenixConfigs.UpgradeConfigs cfg = PhoenixConfigs.INSTANCE.ModuleValues;
        int cfgCost = effects.hasJetpack2 ? cfg.jetpackModule2EUCost : cfg.jetpackModule1EUCost;
        long baseCost = JetpackConfigHelper.ascendCost(cfgCost, speedLevel, thrustLevel);
        double thrustY = (effects.hasJetpack2 ? 0.35 : 0.20) * (thrustLevel / 3.0);
        double capY = (effects.hasJetpack2 ? 1.00 : 0.50) * (thrustLevel / 3.0);
        float speedH = (effects.hasJetpack2 ? 0.35f : 0.14f) * (speedLevel / 3.0f) * jetpackSpeedFactor(speedLevel);

        long storedEU = getStoredEU(packStack);

        Vec3 vel = player.getDeltaMovement();
        double newY;

        if (jumping && !sneaking) {
            if (storedEU < baseCost) return false;
            double accel = thrustY * (vel.y < 0.3 ? 2.5 : 1.0);
            newY = Math.min(vel.y + accel, capY);
            setStoredEU(packStack, storedEU - baseCost, effects.totalEnergyStorage);
        } else if (sneaking && !jumping) {
            double accel = thrustY * (vel.y > -0.3 ? 2.5 : 1.0);
            newY = Math.max(vel.y - accel, -capY);
        } else {
            long hoverCost = JetpackConfigHelper.hoverCost(cfgCost, speedLevel, thrustLevel);
            if (storedEU < hoverCost) return false;
            newY = vel.y > 0 || Math.abs(vel.y) < 0.01 ? 0.0 : vel.y * 0.5;
            setStoredEU(packStack, storedEU - hoverCost, effects.totalEnergyStorage);
        }

        player.fallDistance = 0f;
        player.setDeltaMovement(vel.x, newY, vel.z);

        if (player.isSprinting()) speedH *= 1.3f;
        Vec3 movement = Vec3.ZERO;
        if (CPacketKeyState.isForward(player)) movement = movement.add(0, 0, speedH);
        if (CPacketKeyState.isBackward(player)) movement = movement.add(0, 0, -speedH * 0.8f);
        if (CPacketKeyState.isLeft(player)) movement = movement.add(speedH, 0, 0);
        if (CPacketKeyState.isRight(player)) movement = movement.add(-speedH, 0, 0);

        double dist = movement.length();
        if (dist >= 1.0E-7) player.moveRelative((float) dist, movement);

        if (player instanceof ServerPlayer sp) {
            PacketDistributor.sendToPlayer(sp,
                    new SPacketJetpackThrust(player.getDeltaMovement().x, newY, player.getDeltaMovement().z));
        }
        return true;
    }

    /** While the jetpack flies the player gravity is off, so hovering does not need a downward correction. */
    private static void setJetpackFlight(Player player, boolean active) {
        var data = player.getPersistentData();
        boolean marked = data.getBoolean(TAG_JETPACK_FLIGHT);
        if (active) {
            if (!player.isNoGravity()) {
                player.setNoGravity(true);
                data.putBoolean(TAG_JETPACK_FLIGHT, true);
            }
        } else if (marked) {
            player.setNoGravity(false);
            data.remove(TAG_JETPACK_FLIGHT);
        }
    }

    /** Mining in the air with the jetpack is not slowed, the way it is for a player that is falling. */
    @SubscribeEvent
    public static void onBreakSpeed(PlayerEvent.BreakSpeed event) {
        Player player = event.getEntity();
        if (player.onGround() || !player.isNoGravity()) return;

        ItemStack worn = WornPackHelper.find(player);
        OmniPackTier tier = getTier(worn);
        if (tier == null) return;

        UpgradeEffects effects = new UpgradeEffects(tier,
                OmniPackInventory.fromUpgradeItem(worn, tier.defaultMaxUpgrades));
        if (effects.hasJetpack1 || effects.hasJetpack2) event.setNewSpeed(event.getNewSpeed() * 5.0f);
    }

    public static long getStoredEU(ItemStack stack) {
        if (!StackNbt.hasTag(stack)) return 0L;
        return StackNbt.getTag(stack).contains(TAG_EU) ? StackNbt.getTag(stack).getLong(TAG_EU) : 0L;
    }

    public static void setStoredEU(ItemStack stack, long eu, long max) {
        StackNbt.getOrCreateTag(stack).putLong(TAG_EU, Math.max(0, Math.min(eu, max)));
    }

    private static OmniPackTier getTier(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return null;
        if (stack.getItem() instanceof OmniPackItem item) return item.getTier();
        if (stack.getItem() instanceof OmniPackBlockItem item) return item.getBlock().getTier();
        return null;
    }
}
