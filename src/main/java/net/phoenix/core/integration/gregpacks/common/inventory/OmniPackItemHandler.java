package net.phoenix.core.integration.gregpacks.common.inventory;

import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.IItemHandlerModifiable;
import net.phoenix.core.integration.gregpacks.common.item.OmniPackTier;
import net.phoenix.core.integration.gregpacks.common.upgrade.UpgradeEffects;

import org.jetbrains.annotations.NotNull;

/**
 * The items inside a pack that is held or worn. The pack stack stays the only copy: every call reads it again and
 * every change is written straight back.
 */
public class OmniPackItemHandler implements IItemHandlerModifiable {

    private final ItemStack pack;
    private final OmniPackTier tier;

    public OmniPackItemHandler(ItemStack pack, OmniPackTier tier) {
        this.pack = pack;
        this.tier = tier;
    }

    private OmniPackInventory load() {
        OmniPackInventory upgrades = OmniPackInventory.fromUpgradeItem(pack, tier.defaultMaxUpgrades);
        return OmniPackInventory.fromItem(pack, new UpgradeEffects(tier, upgrades).totalSlots);
    }

    @Override
    public int getSlots() {
        return load().getContainerSize();
    }

    @Override
    public @NotNull ItemStack getStackInSlot(int slot) {
        return load().getItem(slot);
    }

    @Override
    public @NotNull ItemStack insertItem(int slot, @NotNull ItemStack stack, boolean simulate) {
        if (stack.isEmpty() || !isItemValid(slot, stack)) return stack;
        OmniPackInventory inv = load();
        ItemStack there = inv.getItem(slot);
        if (!there.isEmpty() && !ItemStack.isSameItemSameComponents(there, stack)) return stack;
        int moved = Math.min(stack.getCount(), stack.getMaxStackSize() - there.getCount());
        if (moved <= 0) return stack;
        if (!simulate) {
            inv.setItem(slot, stack.copyWithCount(there.getCount() + moved));
            inv.saveToItem(pack);
        }
        return stack.copyWithCount(stack.getCount() - moved);
    }

    @Override
    public @NotNull ItemStack extractItem(int slot, int amount, boolean simulate) {
        if (amount <= 0) return ItemStack.EMPTY;
        OmniPackInventory inv = load();
        ItemStack there = inv.getItem(slot);
        if (there.isEmpty()) return ItemStack.EMPTY;
        int taken = Math.min(amount, there.getCount());
        ItemStack out = there.copyWithCount(taken);
        if (!simulate) {
            there.shrink(taken);
            if (there.isEmpty()) inv.setItem(slot, ItemStack.EMPTY);
            inv.saveToItem(pack);
        }
        return out;
    }

    @Override
    public void setStackInSlot(int slot, @NotNull ItemStack stack) {
        OmniPackInventory inv = load();
        inv.setItem(slot, stack.copy());
        inv.saveToItem(pack);
    }

    @Override
    public int getSlotLimit(int slot) {
        return 64;
    }

    /** Packs cannot be put inside packs. */
    @Override
    public boolean isItemValid(int slot, @NotNull ItemStack stack) {
        return !stack.is(PackTags.CURIOS_BACK);
    }
}
