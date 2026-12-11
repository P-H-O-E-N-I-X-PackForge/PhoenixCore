package net.phoenix.core.integration.gregpacks.common.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.energy.IEnergyStorage;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.wrapper.InvWrapper;
import net.phoenix.core.integration.gregpacks.common.OmniPackTickHandler;
import net.phoenix.core.integration.gregpacks.common.energy.OmniPackCharger;
import net.phoenix.core.integration.gregpacks.common.fluid.FluidNBTHelper;
import net.phoenix.core.integration.gregpacks.common.inventory.OmniPackInventory;
import net.phoenix.core.integration.gregpacks.common.inventory.OmniPackMenu;
import net.phoenix.core.integration.gregpacks.common.item.OmniPackTier;
import net.phoenix.core.integration.gregpacks.common.registry.GregPacksBlockEntities;
import net.phoenix.core.integration.gregpacks.common.registry.GregPacksBlocks;
import net.phoenix.core.integration.gregpacks.common.toolbelt.ToolbeltHelper;
import net.phoenix.core.integration.gregpacks.common.upgrade.UpgradeEffects;
import net.phoenix.core.util.StackNbt;

import lombok.Setter;
import org.jetbrains.annotations.NotNull;

public class OmniPackBlockEntity extends BlockEntity implements MenuProvider {

    private final OmniPackTier tier;
    private OmniPackInventory packInventory;
    private OmniPackInventory upgradeInventory;
    private FluidStack fluid = FluidStack.EMPTY;
    private long storedEU = 0L;
    private OmniPackInventory chargingInventory = new OmniPackInventory(OmniPackCharger.MAX_SLOTS);
    private OmniPackInventory toolbeltInventory = new OmniPackInventory(ToolbeltHelper.SLOTS);
    private OmniPackInventory stonecutterInventory = new OmniPackInventory(1);
    private net.phoenix.core.integration.gregpacks.common.energy.OmniPackGTEnergyContainer gtEnergyContainer;

    @Setter
    private boolean pickedUp = false;

    private final IFluidHandler fluidHandler;

    public OmniPackBlockEntity(BlockPos pos, BlockState state, OmniPackTier tier) {
        super(GregPacksBlockEntities.getTypeForTier(tier), pos, state);
        this.tier = tier;
        this.packInventory = new OmniPackInventory(tier.defaultSlots);
        this.upgradeInventory = new OmniPackInventory(tier.defaultMaxUpgrades);

        this.fluidHandler = new net.phoenix.core.integration.gregpacks.common.fluid.OmniPackFluidStorage() {

            @Override
            protected @NotNull FluidStack readFluid() {
                return fluid != null ? fluid : FluidStack.EMPTY;
            }

            @Override
            protected void writeFluid(@NotNull FluidStack stack) {
                fluid = stack;
                setChanged();
            }

            @Override
            protected int capacity() {
                return new UpgradeEffects(tier, upgradeInventory).totalFluidStorage;
            }
        };
    }

    @Override
    public @NotNull Component getDisplayName() {
        return Component.translatable("container.gregpacks.omnipack");
    }

    @Override
    public AbstractContainerMenu createMenu(int windowId, @NotNull Inventory playerInv, @NotNull Player player) {
        UpgradeEffects effects = new UpgradeEffects(tier, upgradeInventory);

        if (effects.totalSlots != packInventory.getContainerSize()) {
            OmniPackInventory resized = new OmniPackInventory(effects.totalSlots);
            for (int i = 0; i < Math.min(effects.totalSlots, packInventory.getContainerSize()); i++) {
                resized.setItem(i, packInventory.getItem(i));
            }
            packInventory = resized;
            invalidateItemHandler();
        }

        OmniPackMenu menu = new OmniPackMenu(windowId, playerInv, packInventory, upgradeInventory,
                chargingInventory, toolbeltInventory, stonecutterInventory, tier);
        menu.setSourceBlockEntity(this);
        if (player instanceof ServerPlayer sp) menu.setServerPlayer(sp);
        return menu;
    }

    public IItemHandler getItemHandler() {
        return new InvWrapper(packInventory);
    }

    public IFluidHandler getFluidHandler() {
        return fluidHandler;
    }

    public net.phoenix.core.integration.gregpacks.common.energy.OmniPackGTEnergyContainer getGtEnergyContainer() {
        if (gtEnergyContainer == null) {
            gtEnergyContainer = new net.phoenix.core.integration.gregpacks.common.energy.OmniPackGTEnergyContainer(this,
                    tier);
        }
        return gtEnergyContainer;
    }

    private static int toFe(long eu) {
        long ratio = Math.max(1, com.gregtechceu.gtceu.config.ConfigHolder.INSTANCE.compat.energy.euToFeRatio);
        if (eu > Integer.MAX_VALUE / ratio) return Integer.MAX_VALUE;
        return (int) (eu * ratio);
    }

    public IEnergyStorage getEnergyHandler() {
        return new IEnergyStorage() {

            @Override
            public int getEnergyStored() {
                return toFe(storedEU);
            }

            @Override
            public int getMaxEnergyStored() {
                return toFe(new UpgradeEffects(tier, upgradeInventory).totalEnergyStorage);
            }

            @Override
            public int receiveEnergy(int max, boolean sim) {
                long cap = new UpgradeEffects(tier, upgradeInventory).totalEnergyStorage;
                long space = cap - storedEU;
                if (space <= 0 || max <= 0) return 0;

                int feToEu = Math.max(1, com.gregtechceu.gtceu.config.ConfigHolder.INSTANCE.compat.energy.feToEuRatio);
                long euAccepted = Math.min(space, max / feToEu);
                if (euAccepted <= 0) return 0;

                if (!sim) {
                    storedEU += euAccepted;
                    setChanged();
                }
                return (int) (euAccepted * feToEu);
            }

            @Override
            public int extractEnergy(int max, boolean sim) {
                return 0;
            }

            @Override
            public boolean canExtract() {
                return false;
            }

            @Override
            public boolean canReceive() {
                return true;
            }
        };
    }

    public void loadFromItemStack(ItemStack stack) {
        UpgradeEffects effects = new UpgradeEffects(tier,
                OmniPackInventory.fromUpgradeItem(stack, tier.defaultMaxUpgrades));

        this.packInventory = OmniPackInventory.fromItem(stack, effects.totalSlots);
        this.upgradeInventory = OmniPackInventory.fromUpgradeItem(stack, tier.defaultMaxUpgrades);
        this.chargingInventory = OmniPackInventory.fromChargingItem(stack, OmniPackCharger.MAX_SLOTS);
        this.toolbeltInventory = OmniPackInventory.fromToolbeltItem(stack, ToolbeltHelper.SLOTS);
        this.stonecutterInventory = OmniPackInventory.fromStonecutterItem(stack);
        this.storedEU = OmniPackTickHandler.getStoredEU(stack);
        this.fluid = FluidNBTHelper.getFluid(stack);
        invalidateItemHandler();
        setChanged();
    }

    /** Pipes cache the item handler, which still points at the old inventory after a resize. */
    private void invalidateItemHandler() {
        if (level != null) level.invalidateCapabilities(worldPosition);
    }

    public ItemStack toItemStack() {
        ItemStack stack = new ItemStack(GregPacksBlocks.getItemForTier(tier));
        packInventory.saveToItem(stack);
        upgradeInventory.saveUpgradesToItem(stack);
        chargingInventory.saveChargingToItem(stack);
        toolbeltInventory.saveToolbeltToItem(stack);
        stonecutterInventory.saveStonecutterToItem(stack);

        if (storedEU > 0) {
            OmniPackTickHandler.setStoredEU(stack, storedEU,
                    new UpgradeEffects(tier, upgradeInventory).totalEnergyStorage);
        }
        if (!fluid.isEmpty()) {
            FluidNBTHelper.setFluid(stack, fluid);
        }
        return stack;
    }

    public void setFluid(FluidStack newFluid) {
        this.fluid = (newFluid == null) ? FluidStack.EMPTY : newFluid;
        setChanged();
    }

    @Override
    public void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put("Items", packInventory.serializeToTag());
        tag.put("Upgrades", upgradeInventory.serializeToTag());
        tag.put("ChargingItems", chargingInventory.serializeToTag());
        tag.put("ToolbeltItems", toolbeltInventory.serializeToTag());
        tag.put("StonecutterItems", stonecutterInventory.serializeToTag());
        if (storedEU > 0) tag.putLong("StoredEU", storedEU);
        if (!fluid.isEmpty()) tag.put("Fluid", StackNbt.saveFluid(fluid));
    }

    @Override
    public void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        upgradeInventory.deserializeFromTag(tag.getList("Upgrades", 10));
        // the pack holds more slots than its default when item capacity modules are installed, so size it first
        int slots = new UpgradeEffects(tier, upgradeInventory).totalSlots;
        if (packInventory.getContainerSize() != slots) packInventory = new OmniPackInventory(slots);
        packInventory.deserializeFromTag(tag.getList("Items", 10));
        chargingInventory.deserializeFromTag(tag.getList("ChargingItems", 10));
        toolbeltInventory.deserializeFromTag(tag.getList("ToolbeltItems", 10));
        stonecutterInventory.deserializeFromTag(tag.getList("StonecutterItems", 10));
        storedEU = tag.getLong("StoredEU");
        fluid = tag.contains("Fluid") ? StackNbt.loadFluid(tag.getCompound("Fluid")) : FluidStack.EMPTY;
    }

    public FluidStack getFluid() {
        return this.fluid != null ? this.fluid : FluidStack.EMPTY;
    }

    public boolean isPickedUp() {
        return pickedUp;
    }

    public OmniPackTier getTier() {
        return tier;
    }

    public OmniPackInventory getPackInventory() {
        return packInventory;
    }

    public OmniPackInventory getUpgradeInventory() {
        return upgradeInventory;
    }

    public OmniPackInventory getChargingInventory() {
        return chargingInventory;
    }

    public OmniPackInventory getToolbeltInventory() {
        return toolbeltInventory;
    }

    /** A placed pack with a charging module charges the items in its charging slots from its stored EU. */
    public static void serverTick(net.minecraft.world.level.Level level, BlockPos pos, BlockState state,
                                  OmniPackBlockEntity be) {
        if (level.isClientSide || be.storedEU <= 0 || be.chargingInventory.isEmpty()) return;
        UpgradeEffects effects = new UpgradeEffects(be.tier, be.upgradeInventory);
        if (!effects.hasCharging || effects.chargeRatePerItem <= 0) return;
        long used = OmniPackCharger.chargeSlots(be.chargingInventory, effects.chargingSlots, be.storedEU,
                effects.chargeRatePerItem);
        if (used > 0) {
            be.storedEU -= used;
            be.setChanged();
        }
    }

    public long getStoredEU() {
        return storedEU;
    }

    public void setStoredEUDirect(long eu) {
        this.storedEU = Math.max(0L, eu);
        setChanged();
    }
}
