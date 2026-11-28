package net.phoenix.core.integration.gregpacks.common.inventory;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.ResultContainer;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.phoenix.core.configs.PhoenixConfigs;
import net.phoenix.core.integration.gregpacks.common.OmniPackTickHandler;
import net.phoenix.core.integration.gregpacks.common.block.OmniPackBlockEntity;
import net.phoenix.core.integration.gregpacks.common.fluid.FluidNBTHelper;
import net.phoenix.core.integration.gregpacks.common.item.OmniPackTier;
import net.phoenix.core.integration.gregpacks.common.item.UpgradeItem;
import net.phoenix.core.integration.gregpacks.common.upgrade.UpgradeEffects;
import net.phoenix.core.integration.gregpacks.common.util.JetpackConfigHelper;
import net.phoenix.core.integration.gregpacks.common.util.MagnetConfigHelper;
import net.phoenix.core.integration.gregpacks.common.util.PackSettings;

import lombok.Setter;

import java.util.Optional;

import javax.annotation.Nullable;

public class OmniPackMenu extends AbstractContainerMenu {

    public static final int SLOT_SIZE = 18;
    public static final int PACK_START_X = 8;
    public static final int PACK_START_Y = 22;
    public static final int COLS = 9;
    private final int packSlots;
    private final int maxUpgrades;
    private int packSlotIndex = -1;
    private final OmniPackInventory packInventory;
    private final OmniPackInventory upgradeInventory;
    private final OmniPackTier tier;
    private final ContainerData fluidData = new SimpleContainerData(4);
    private final ContainerData energyData = new SimpleContainerData(4);

    private ServerPlayer serverPlayer = null;
    private OmniPackBlockEntity sourceBlockEntity = null;

    @Setter
    private String syncedFluidKey = "";

    private final boolean craftingInstalled;
    private final OmniPackCraftingContainer craftingContainer;
    private final ResultContainer craftingResult = new ResultContainer();
    private int craftingGridStart = -1;
    private int craftingResultIndex = -1;

    public OmniPackMenu(int containerId, Inventory playerInventory,
                        OmniPackInventory packInventory, OmniPackInventory upgradeInventory,
                        OmniPackTier tier) {
        this(containerId, playerInventory, packInventory, upgradeInventory, tier,
                new UpgradeEffects(tier, upgradeInventory).hasCrafting);
    }

    private OmniPackMenu(int containerId, Inventory playerInventory,
                         OmniPackInventory packInventory, OmniPackInventory upgradeInventory,
                         OmniPackTier tier, boolean craftingInstalled) {
        super(GregPacksMenus.OMNIPACK_MENU.get(), containerId);
        this.tier = tier;
        this.upgradeInventory = upgradeInventory;
        this.maxUpgrades = upgradeInventory.getContainerSize();
        this.packSlots = packInventory.getContainerSize();
        this.packInventory = packInventory;
        this.craftingInstalled = craftingInstalled;
        this.craftingContainer = new OmniPackCraftingContainer(ItemStack.EMPTY);

        addPackSlots();
        addUpgradeSlots();
        addPlayerSlots(playerInventory);
        if (craftingInstalled) addCraftingSlots(playerInventory.player);
        addDataSlots(fluidData);
        addDataSlots(energyData);
        addDataSlots(jetpackData);
        addDataSlots(settingsData);
        upgradeInventory.addListener(c -> {
            if (serverPlayer != null) slotsChanged(upgradeInventory);
        });
        syncFluidData();
    }

    public OmniPackMenu(int containerId, Inventory playerInventory, FriendlyByteBuf buf) {
        this(containerId, playerInventory,
                new OmniPackInventory(buf.readShort()),
                new OmniPackInventory(buf.readByte()),
                OmniPackTier.values()[buf.readByte()],
                buf.readBoolean());

        this.packSlotIndex = buf.readInt();
    }

    private final ContainerData jetpackData = new SimpleContainerData(2);

    private final ContainerData settingsData = new SimpleContainerData(1);

    public boolean hasPackItem() {
        return (settingsData.get(0) & 0x100) != 0;
    }

    public boolean isModuleEnabled(PackSettings.Module module) {
        return (settingsData.get(0) & (1 << module.ordinal())) == 0;
    }

    private void syncSettingsData() {
        if (serverPlayer == null) return;
        ItemStack pack = getActiveStack();
        boolean has = pack != null && !pack.isEmpty();
        settingsData.set(0, has ? (PackSettings.offMask(pack) & 0xFF) | 0x100 : 0);
    }

    private void addCraftingSlots(Player player) {
        craftingGridStart = slots.size();
        for (int i = 0; i < 9; i++) {
            addSlot(new HideableSlot(craftingContainer, i, 0, 0));
        }
        craftingResultIndex = slots.size();
        addSlot(new HideableResultSlot(player, craftingContainer, craftingResult, 0, 0, 0) {

            @Override
            public void onTake(Player p, ItemStack stack) {
                super.onTake(p, stack);
                craftingContainer.save();
                updateCraftingResult();
            }
        });
        craftingContainer.setChangeListener(() -> {
            craftingContainer.save();
            updateCraftingResult();
        });
    }

    private void updateCraftingResult() {
        if (!craftingInstalled || serverPlayer == null || craftingResultIndex < 0) return;
        net.minecraft.world.level.Level level = serverPlayer.level();
        net.minecraft.world.item.crafting.CraftingInput input = craftingContainer.asCraftInput();
        ItemStack result = ItemStack.EMPTY;
        Optional<net.minecraft.world.item.crafting.RecipeHolder<net.minecraft.world.item.crafting.CraftingRecipe>> found = level
                .getRecipeManager()
                .getRecipeFor(net.minecraft.world.item.crafting.RecipeType.CRAFTING, input, level);
        if (found.isPresent()) {
            net.minecraft.world.item.crafting.RecipeHolder<net.minecraft.world.item.crafting.CraftingRecipe> holder = found
                    .get();
            if (craftingResult.setRecipeUsed(level, serverPlayer, holder)) {
                ItemStack assembled = holder.value().assemble(input, level.registryAccess());
                if (assembled.isItemEnabled(level.enabledFeatures())) result = assembled;
            }
        }
        craftingResult.setItem(0, result);
        setRemoteSlot(craftingResultIndex, result);
        serverPlayer.connection.send(new net.minecraft.network.protocol.game.ClientboundContainerSetSlotPacket(
                containerId, incrementStateId(), craftingResultIndex, result));
    }

    public boolean hasCrafting() {
        return craftingInstalled;
    }

    public int getCraftingGridStart() {
        return craftingGridStart;
    }

    public int getCraftingResultIndex() {
        return craftingResultIndex;
    }

    public HideableResultSlot getCraftingResultSlotObj() {
        return craftingResultIndex < 0 ? null : (HideableResultSlot) slots.get(craftingResultIndex);
    }

    public OmniPackCraftingContainer getCraftingContainer() {
        return craftingInstalled ? craftingContainer : null;
    }

    public int getJetpackSpeed() {
        return jetpackData.get(0);
    }

    public int getJetpackThrust() {
        return jetpackData.get(1);
    }

    public ItemStack getMagnetModule() {
        return MagnetConfigHelper.findModule(upgradeInventory);
    }

    public boolean hasMagnet2() {
        return !getMagnetModule().isEmpty();
    }

    public void syncModuleChange() {
        if (serverPlayer == null) return;
        ItemStack live = sourceStack != null ? sourceStack :
                (packSlotIndex >= 0 ? serverPlayer.getInventory().getItem(packSlotIndex) : ItemStack.EMPTY);
        if (!live.isEmpty()) {
            upgradeInventory.saveUpgradesToItem(live);
            serverPlayer.getInventory().setChanged();
        }
        if (sourceBlockEntity != null) sourceBlockEntity.setChanged();
        broadcastChanges();
    }

    public boolean hasJetpack2() {
        return new UpgradeEffects(tier, upgradeInventory).hasJetpack2;
    }

    private void syncJetpackData() {
        if (serverPlayer == null) return;
        ItemStack module = JetpackConfigHelper.findModule(upgradeInventory);
        jetpackData.set(0, JetpackConfigHelper.getSpeed(module));
        jetpackData.set(1, JetpackConfigHelper.getThrust(module));
    }

    private void returnCraftingGrid(Player player) {
        for (int i = 0; i < 9; i++) {
            ItemStack s = craftingContainer.removeItemNoUpdate(i);
            if (!s.isEmpty()) player.getInventory().placeItemBackInInventory(s);
        }
        craftingContainer.forceSave();
    }

    @Override
    public void removed(Player player) {
        super.removed(player);
        if (craftingInstalled && !player.level().isClientSide) {
            if (sourceBlockEntity != null) returnCraftingGrid(player);
            else craftingContainer.forceSave();
        }
    }

    private void addPackSlots() {
        for (int i = 0; i < packSlots; i++) {
            int col = i % COLS;
            int row = i / COLS;
            addSlot(new HideableSlot(packInventory, i,
                    PACK_START_X + col * SLOT_SIZE,
                    PACK_START_Y + row * SLOT_SIZE) {

                @Override
                public boolean mayPlace(ItemStack stack) {
                    return !stack.is(PackTags.CURIOS_BACK) && super.mayPlace(stack);
                }
            });
        }
    }

    private void addUpgradeSlots() {
        final OmniPackInventory upgradeInvRef = upgradeInventory;
        for (int i = 0; i < maxUpgrades; i++) {
            final int slotIdx = i;
            addSlot(new HideableSlot(upgradeInventory, i, 0, 0) {

                @Override
                public boolean mayPlace(ItemStack stack) {
                    return stack.getItem() instanceof UpgradeItem && !conflictsWithInstalled(stack, slotIdx);
                }

                @Override
                public boolean mayPickup(Player player) {
                    ItemStack current = upgradeInvRef.getItem(slotIdx);
                    if (current.isEmpty() || !(current.getItem() instanceof UpgradeItem upgradeItem))
                        return true;

                    PhoenixConfigs.UpgradeConfigs cfg = PhoenixConfigs.INSTANCE.ModuleValues;

                    int thisBonus = switch (upgradeItem.getUpgradeType()) {
                        case ITEM_CAPACITY_I -> cfg.itemModule1Bonus;
                        case ITEM_CAPACITY_II -> cfg.itemModule2Bonus;
                        case ITEM_CAPACITY_III -> cfg.itemModule3Bonus;
                        default -> 0;
                    };
                    if (thisBonus == 0) return true;
                    int slotsWithout = tier.defaultSlots;
                    for (int j = 0; j < maxUpgrades; j++) {
                        if (j == slotIdx) continue;
                        ItemStack other = upgradeInvRef.getItem(j);
                        if (other.isEmpty() || !(other.getItem() instanceof UpgradeItem otherUpgrade))
                            continue;
                        slotsWithout += switch (otherUpgrade.getUpgradeType()) {
                            case ITEM_CAPACITY_I -> cfg.itemModule1Bonus;
                            case ITEM_CAPACITY_II -> cfg.itemModule2Bonus;
                            case ITEM_CAPACITY_III -> cfg.itemModule3Bonus;
                            default -> 0;
                        };
                    }

                    for (int j = slotsWithout; j < packSlots; j++) {
                        if (!OmniPackMenu.this.packInventory.getItem(j).isEmpty())
                            return false;
                    }
                    return true;
                }
            });
        }
    }

    private boolean conflictsWithInstalled(ItemStack stack, int ignoreSlot) {
        if (!(stack.getItem() instanceof UpgradeItem incomingItem)) return false;
        var category = incomingItem.getUpgradeType().category();
        if (!category.isExclusive()) return false;
        for (int j = 0; j < maxUpgrades; j++) {
            if (j == ignoreSlot) continue;
            ItemStack other = upgradeInventory.getItem(j);
            if (!other.isEmpty() && other.getItem() instanceof UpgradeItem otherUpgrade &&
                    otherUpgrade.getUpgradeType().category() == category) {
                return true;
            }
        }
        return false;
    }

    private void notifyModuleLimit(Player player) {
        player.displayClientMessage(Component.translatable("message.gregpacks.module_limit"), true);
    }

    @Override
    public void slotsChanged(Container container) {
        super.slotsChanged(container);

        if (serverPlayer == null) return;
        if (container != upgradeInventory) return;

        clampStorageToUpgrades();

        ItemStack liveStack = sourceStack != null ? sourceStack :
                (packSlotIndex >= 0 ? serverPlayer.getInventory().getItem(packSlotIndex) : ItemStack.EMPTY);
        if (!liveStack.isEmpty()) {
            upgradeInventory.saveUpgradesToItem(liveStack);
            serverPlayer.getInventory().setChanged();
        }

        boolean craftChanged = new UpgradeEffects(tier, upgradeInventory).hasCrafting != craftingInstalled;
        int newSlotCount = computeCurrentSlotCount();
        if (newSlotCount == packSlots && !craftChanged) return;

        int slot = packSlotIndex;
        if (slot < 0) return;

        ItemStack packStack = sourceStack != null ? sourceStack :
                (packSlotIndex >= 0 ? serverPlayer.getInventory().getItem(packSlotIndex) : ItemStack.EMPTY);
        if (packStack.isEmpty()) return;

        if (craftChanged && craftingInstalled) returnCraftingGrid(serverPlayer);
        packInventory.saveToItem(packStack);
        upgradeInventory.saveUpgradesToItem(packStack);
        serverPlayer.getInventory().setChanged();

        serverPlayer.getServer().execute(() -> OpenPackHelper.open(serverPlayer, packStack, tier, packSlotIndex));
    }

    private void clampStorageToUpgrades() {
        UpgradeEffects effects = new UpgradeEffects(tier, upgradeInventory);
        int fluidCap = Math.max(1000, effects.totalFluidStorage);
        long euCap = effects.totalEnergyStorage;

        if (sourceBlockEntity != null) {
            FluidStack fluid = sourceBlockEntity.getFluid();
            if (!fluid.isEmpty() && fluid.getAmount() > fluidCap) {
                sourceBlockEntity.setFluid(fluid.copyWithAmount(fluidCap));
            }
            if (sourceBlockEntity.getStoredEU() > euCap) sourceBlockEntity.setStoredEUDirect(euCap);
        } else {
            ItemStack packStack = sourceStack != null ? sourceStack :
                    (packSlotIndex >= 0 ? serverPlayer.getInventory().getItem(packSlotIndex) : ItemStack.EMPTY);
            if (packStack.isEmpty()) return;
            FluidStack fluid = FluidNBTHelper.getFluid(packStack);
            if (!fluid.isEmpty() && fluid.getAmount() > fluidCap) {
                FluidNBTHelper.setFluid(packStack, fluid.copyWithAmount(fluidCap));
            }
            long storedEU = OmniPackTickHandler.getStoredEU(packStack);
            if (storedEU > euCap) OmniPackTickHandler.setStoredEU(packStack, euCap, euCap);
            serverPlayer.getInventory().setChanged();
        }
        broadcastChanges();
    }

    private int computeCurrentSlotCount() {
        PhoenixConfigs.UpgradeConfigs cfg = PhoenixConfigs.INSTANCE.ModuleValues;
        int total = tier.defaultSlots;
        for (int i = 0; i < maxUpgrades; i++) {
            ItemStack stack = upgradeInventory.getItem(i);
            if (stack.isEmpty() || !(stack.getItem() instanceof UpgradeItem upgradeItem)) continue;
            total += switch (upgradeItem.getUpgradeType()) {
                case ITEM_CAPACITY_I -> cfg.itemModule1Bonus;
                case ITEM_CAPACITY_II -> cfg.itemModule2Bonus;
                case ITEM_CAPACITY_III -> cfg.itemModule3Bonus;
                default -> 0;
            };
        }
        return total;
    }

    private HideableSlot playerSlot(Inventory inv, int invIndex, int x, int y) {
        return new HideableSlot(inv, invIndex, x, y) {

            private boolean isLockedPack() {
                return invIndex == OmniPackMenu.this.packSlotIndex;
            }

            @Override
            public boolean mayPickup(Player player) {
                return !isLockedPack() && super.mayPickup(player);
            }

            @Override
            public boolean mayPlace(ItemStack stack) {
                return !isLockedPack() && super.mayPlace(stack);
            }
        };
    }

    @Override
    public void clicked(int slotId, int button, ClickType clickType, Player player) {
        if (clickType == ClickType.SWAP && packSlotIndex >= 0 && button == packSlotIndex) return;

        if (!player.level().isClientSide && slotId >= packSlots && slotId < packSlots + maxUpgrades) {
            ItemStack incoming = ItemStack.EMPTY;
            if (clickType == ClickType.PICKUP) {
                incoming = getCarried();
            } else if (clickType == ClickType.SWAP && ((button >= 0 && button < 9) || button == 40)) {
                incoming = player.getInventory().getItem(button);
            }
            if (conflictsWithInstalled(incoming, slotId - packSlots)) notifyModuleLimit(player);
        }

        super.clicked(slotId, button, clickType, player);
    }

    private void addPlayerSlots(Inventory playerInventory) {
        int packRows = (int) Math.ceil(packSlots / (double) COLS);
        int playerInvY = PACK_START_Y + packRows * SLOT_SIZE + 8;
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlot(playerSlot(playerInventory,
                        col + row * 9 + 9,
                        PACK_START_X + col * SLOT_SIZE,
                        playerInvY + row * SLOT_SIZE));
            }
        }
        int hotbarY = playerInvY + 3 * SLOT_SIZE + 4;
        for (int col = 0; col < 9; col++) {
            addSlot(playerSlot(playerInventory, col,
                    PACK_START_X + col * SLOT_SIZE, hotbarY));
        }
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        ItemStack result = ItemStack.EMPTY;
        Slot slot = slots.get(index);
        if (slot.hasItem()) {
            ItemStack slotStack = slot.getItem();
            result = slotStack.copy();

            int upgradeStart = packSlots;
            int upgradeEnd = packSlots + maxUpgrades;
            int playerEnd = upgradeEnd + 36;
            boolean isResult = craftingResultIndex >= 0 && index == craftingResultIndex;
            boolean isGrid = craftingGridStart >= 0 && index >= craftingGridStart && index < craftingGridStart + 9;

            if (isResult) {
                slotStack.getItem().onCraftedBy(slotStack, player.level(), player);
                if (!moveItemStackTo(slotStack, upgradeEnd, playerEnd, true)) return ItemStack.EMPTY;
                slot.onQuickCraft(slotStack, result);
            } else if (isGrid) {
                if (!moveItemStackTo(slotStack, upgradeEnd, playerEnd, false)) return ItemStack.EMPTY;
            } else if (index < upgradeStart) {
                if (!moveItemStackTo(slotStack, upgradeEnd, playerEnd, true))
                    return ItemStack.EMPTY;
            } else if (index < upgradeEnd) {
                if (!moveItemStackTo(slotStack, upgradeEnd, playerEnd, true))
                    return ItemStack.EMPTY;
            } else {
                if (slotStack.getItem() instanceof UpgradeItem) {
                    if (!moveItemStackTo(slotStack, upgradeStart, upgradeEnd, false)) {
                        if (!player.level().isClientSide && conflictsWithInstalled(slotStack, -1)) {
                            notifyModuleLimit(player);
                        }
                        return ItemStack.EMPTY;
                    }
                } else {
                    if (!moveItemStackTo(slotStack, 0, upgradeStart, false))
                        return ItemStack.EMPTY;
                }
            }

            if (slotStack.isEmpty()) slot.setByPlayer(ItemStack.EMPTY);
            else slot.setChanged();

            if (isResult) {
                if (slotStack.getCount() == result.getCount()) return ItemStack.EMPTY;
                slot.onTake(player, slotStack);
            }
        }
        return result;
    }

    private String lastSentFluidKey = null;

    private void syncFluidData() {
        if (serverPlayer == null) return;

        FluidStack fluid;
        if (sourceBlockEntity != null) {
            fluid = sourceBlockEntity.getFluid();
        } else {
            ItemStack packStack = getActiveStack();
            if (packStack.isEmpty()) return;
            fluid = FluidNBTHelper.getFluid(packStack);
        }

        int amount = fluid.getAmount();
        int capacity = getTankCapacity();

        fluidData.set(0, (amount >> 16) & 0xFFFF);
        fluidData.set(1, amount & 0xFFFF);
        fluidData.set(2, (capacity >> 16) & 0xFFFF);
        fluidData.set(3, capacity & 0xFFFF);

        String key = fluid.isEmpty() ? "" :
                BuiltInRegistries.FLUID
                        .getKey(fluid.getFluid()).toString();
        if (!key.equals(lastSentFluidKey)) {
            lastSentFluidKey = key;
            net.neoforged.neoforge.network.PacketDistributor.sendToPlayer(serverPlayer,
                    new net.phoenix.core.integration.gregpacks.network.SPacketFluidSync(key));
        }
    }

    @Nullable
    public IFluidHandler getFluidHandler() {
        if (sourceBlockEntity != null) {
            return sourceBlockEntity.getFluidHandler();
        }
        ItemStack stack = getActiveStack();
        return Optional.ofNullable(stack.getCapability(Capabilities.FluidHandler.ITEM)).orElse(null);
    }

    private void syncEnergyData() {
        if (serverPlayer == null) return;

        long storedEU;
        long maxEU;

        if (sourceBlockEntity != null) {
            storedEU = sourceBlockEntity.getStoredEU();
            maxEU = new UpgradeEffects(tier, sourceBlockEntity.getUpgradeInventory()).totalEnergyStorage;
        } else {
            ItemStack packStack = getActiveStack();
            if (packStack.isEmpty()) return;
            storedEU = OmniPackTickHandler.getStoredEU(packStack);
            maxEU = new UpgradeEffects(tier, upgradeInventory).totalEnergyStorage;
        }

        int euScaled = (int) Math.min(storedEU / 100, Integer.MAX_VALUE);
        int maxScaled = (int) Math.min(maxEU / 100, Integer.MAX_VALUE);

        energyData.set(0, (euScaled >> 16) & 0xFFFF);
        energyData.set(1, euScaled & 0xFFFF);
        energyData.set(2, (maxScaled >> 16) & 0xFFFF);
        energyData.set(3, maxScaled & 0xFFFF);
    }

    public ItemStack getActiveStack() {
        if (sourceStack != null && !sourceStack.isEmpty()) return sourceStack;
        if (packSlotIndex >= 0) return serverPlayer.getInventory().getItem(packSlotIndex);
        return ItemStack.EMPTY;
    }

    public long getActiveStoredEU() {
        if (sourceBlockEntity != null) return sourceBlockEntity.getStoredEU();
        ItemStack stack = getActiveStack();
        return stack.isEmpty() ? 0L : OmniPackTickHandler.getStoredEU(stack);
    }

    public int getTankCapacity() {
        UpgradeEffects effects = new UpgradeEffects(tier, upgradeInventory);
        return effects.totalFluidStorage;
    }

    public int getSyncedFluidAmount() {
        return (fluidData.get(0) << 16) | (fluidData.get(1) & 0xFFFF);
    }

    public int getSyncedFluidCapacity() {
        return (fluidData.get(2) << 16) | (fluidData.get(3) & 0xFFFF);
    }

    public long getSyncedEU() {
        return ((long) ((energyData.get(0) << 16) | (energyData.get(1) & 0xFFFF))) * 100L;
    }

    public long getSyncedMaxEU() {
        return ((long) ((energyData.get(2) << 16) | (energyData.get(3) & 0xFFFF))) * 100L;
    }

    public Fluid getSyncedFluid() {
        if (syncedFluidKey.isEmpty()) return null;
        return BuiltInRegistries.FLUID.get(ResourceLocation.parse(syncedFluidKey));
    }

    @Override
    public boolean stillValid(Player player) {
        return true;
    }

    @Override
    public void broadcastChanges() {
        syncFluidData();
        syncEnergyData();
        syncJetpackData();
        syncSettingsData();
        super.broadcastChanges();
    }

    public void setServerPlayer(ServerPlayer player) {
        this.serverPlayer = player;
        updateCraftingResult();
    }

    private ItemStack sourceStack = null;

    public void setSourceStack(ItemStack stack) {
        this.sourceStack = stack;
        if (craftingInstalled) {
            craftingContainer.rebind(stack);
            updateCraftingResult();
        }
    }

    public ItemStack getSourceStack() {
        return sourceStack;
    }

    public void setSourceBlockEntity(OmniPackBlockEntity be) {
        this.sourceBlockEntity = be;
    }

    public OmniPackBlockEntity getSourceBlockEntity() {
        return sourceBlockEntity;
    }

    public OmniPackInventory getPackInventory() {
        return packInventory;
    }

    public OmniPackInventory getUpgradeInventory() {
        return upgradeInventory;
    }

    public OmniPackTier getTier() {
        return tier;
    }

    public int getPackSlots() {
        return packSlots;
    }

    public int getMaxUpgrades() {
        return maxUpgrades;
    }

    public int getPackSlotIndex() {
        return packSlotIndex;
    }

    public void setPackSlotIndex(int index) {
        this.packSlotIndex = index;
    }

    public HideableSlot getHideableSlot(int index) {
        return (HideableSlot) slots.get(index);
    }

    public Container getContainer() {
        return this.packInventory;
    }
}
