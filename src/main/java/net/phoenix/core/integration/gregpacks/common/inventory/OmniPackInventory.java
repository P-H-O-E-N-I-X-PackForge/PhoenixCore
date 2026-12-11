package net.phoenix.core.integration.gregpacks.common.inventory;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ItemStack;
import net.phoenix.core.util.StackNbt;

public class OmniPackInventory extends SimpleContainer {

    private static final String TAG_ITEMS = "Items";
    private static final String TAG_UPGRADES = "Upgrades";
    private static final String TAG_SLOT = "Slot";
    private static final String TAG_CHARGING = "ChargingItems";
    private static final String TAG_TOOLBELT = "ToolbeltItems";
    private static final String TAG_STONECUTTER = "StonecutterItems";

    public OmniPackInventory(int slots) {
        super(slots);
    }

    public void saveToItem(ItemStack stack) {
        StackNbt.getOrCreateTag(stack).put(TAG_ITEMS, serializeToTag());
    }

    public void loadFromItem(ItemStack stack) {
        if (!StackNbt.hasTag(stack)) return;
        deserializeFromTag(StackNbt.getTag(stack).getList(TAG_ITEMS, Tag.TAG_COMPOUND));
    }

    public static OmniPackInventory fromItem(ItemStack stack, int slots) {
        OmniPackInventory inv = new OmniPackInventory(slots);
        inv.loadFromItem(stack);
        return inv;
    }

    public void saveUpgradesToItem(ItemStack stack) {
        StackNbt.getOrCreateTag(stack).put(TAG_UPGRADES, serializeToTag());
    }

    public void loadUpgradesFromItem(ItemStack stack) {
        if (!StackNbt.hasTag(stack)) return;
        deserializeFromTag(StackNbt.getTag(stack).getList(TAG_UPGRADES, Tag.TAG_COMPOUND));
    }

    public static OmniPackInventory fromUpgradeItem(ItemStack stack, int slots) {
        OmniPackInventory inv = new OmniPackInventory(slots);
        inv.loadUpgradesFromItem(stack);
        return inv;
    }

    // ---------------------------------------------------------------- charging slots

    public void saveChargingToItem(ItemStack stack) {
        saveListTo(stack, TAG_CHARGING);
    }

    public void loadChargingFromItem(ItemStack stack) {
        loadListFrom(stack, TAG_CHARGING);
    }

    public static OmniPackInventory fromChargingItem(ItemStack stack, int slots) {
        OmniPackInventory inv = new OmniPackInventory(slots);
        inv.loadChargingFromItem(stack);
        return inv;
    }

    public static boolean hasChargingItems(ItemStack stack) {
        if (!StackNbt.hasTag(stack)) return false;
        CompoundTag tag = StackNbt.getTag(stack);
        return tag.contains(TAG_CHARGING, Tag.TAG_LIST) && !tag.getList(TAG_CHARGING, Tag.TAG_COMPOUND).isEmpty();
    }

    // ---------------------------------------------------------------- toolbelt contents, apart from the pack items

    public void saveToolbeltToItem(ItemStack stack) {
        saveListTo(stack, TAG_TOOLBELT);
    }

    public void loadToolbeltFromItem(ItemStack stack) {
        loadListFrom(stack, TAG_TOOLBELT);
    }

    public static OmniPackInventory fromToolbeltItem(ItemStack stack, int slots) {
        OmniPackInventory inv = new OmniPackInventory(slots);
        inv.loadToolbeltFromItem(stack);
        return inv;
    }

    // ---------------------------------------------------------------- what is on the stonecutter

    public void saveStonecutterToItem(ItemStack stack) {
        saveListTo(stack, TAG_STONECUTTER);
    }

    public static OmniPackInventory fromStonecutterItem(ItemStack stack) {
        OmniPackInventory inv = new OmniPackInventory(1);
        inv.loadListFrom(stack, TAG_STONECUTTER);
        return inv;
    }

    private void saveListTo(ItemStack stack, String key) {
        ListTag list = serializeToTag();
        if (list.isEmpty()) {
            if (StackNbt.hasTag(stack)) StackNbt.removeTagKey(stack, key);
        } else {
            StackNbt.getOrCreateTag(stack).put(key, list);
        }
    }

    private void loadListFrom(ItemStack stack, String key) {
        if (!StackNbt.hasTag(stack)) return;
        deserializeFromTag(StackNbt.getTag(stack).getList(key, Tag.TAG_COMPOUND));
    }

    public ListTag serializeToTag() {
        ListTag list = new ListTag();
        for (int i = 0; i < getContainerSize(); i++) {
            ItemStack s = getItem(i);
            if (!s.isEmpty()) {
                CompoundTag t = new CompoundTag();
                t.putByte(TAG_SLOT, (byte) i);
                StackNbt.saveInto(s, t);
                list.add(t);
            }
        }
        return list;
    }

    public void deserializeFromTag(ListTag list) {
        for (int i = 0; i < list.size(); i++) {
            CompoundTag t = list.getCompound(i);
            int slot = t.getByte(TAG_SLOT) & 0xFF;
            if (slot < getContainerSize()) setItem(slot, StackNbt.loadStack(t));
        }
    }
}
