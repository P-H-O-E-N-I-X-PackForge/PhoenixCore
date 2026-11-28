package net.phoenix.core.integration.gregpacks.common.fluid;

import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandlerItem;
import net.phoenix.core.integration.gregpacks.common.inventory.OmniPackInventory;
import net.phoenix.core.integration.gregpacks.common.item.OmniPackTier;
import net.phoenix.core.integration.gregpacks.common.upgrade.UpgradeEffects;

import org.jetbrains.annotations.NotNull;

public class OmniPackFluidHandler extends OmniPackFluidStorage implements IFluidHandlerItem {

    private final ItemStack container;
    private final OmniPackTier tier;

    public OmniPackFluidHandler(ItemStack container, OmniPackTier tier) {
        this.container = container;
        this.tier = tier;
    }

    @Override
    public @NotNull ItemStack getContainer() {
        return container;
    }

    @Override
    protected @NotNull FluidStack readFluid() {
        return FluidNBTHelper.getFluid(container);
    }

    @Override
    protected void writeFluid(@NotNull FluidStack stack) {
        if (stack.isEmpty()) FluidNBTHelper.clear(container);
        else FluidNBTHelper.setFluid(container, stack);
    }

    @Override
    protected int capacity() {
        OmniPackInventory upgradeInv = OmniPackInventory.fromUpgradeItem(container, tier.defaultMaxUpgrades);
        return Math.max(1000, new UpgradeEffects(tier, upgradeInv).totalFluidStorage);
    }
}
