package net.phoenix.core.integration.gregpacks.common.util;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.Container;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.phoenix.core.integration.gregpacks.common.item.UpgradeItem;
import net.phoenix.core.integration.gregpacks.common.item.UpgradeType;
import net.phoenix.core.util.StackNbt;

import java.util.function.Predicate;

/** The Feeding module's setting, kept on the module item: the food level below which the pack eats for you. */
public final class FeedingConfigHelper {

    private static final String KEY_THRESHOLD = "FeedingThreshold";
    private static final String KEY_MODE = "FeedingMode";
    private static final String KEY_PRIORITY = "FeedingPriority";
    private static final String KEY_SAFE = "FeedingSafe";
    private static final String KEY_NO_WASTE = "FeedingNoWaste";
    private static final String KEY_TAGS = "FeedingTags";
    private static final String KEY_ITEMS = "FeedingItems";
    public static final int ITEM_SLOTS = 6;
    public static final int MODE_ANY = 0, MODE_WHITELIST = 1, MODE_BLACKLIST = 2;
    public static final int PRIORITY_PACK = 0, PRIORITY_SMALLEST = 1, PRIORITY_BIGGEST = 2, PRIORITY_SATURATION = 3;
    public static final int MIN = 1, MAX = 20, DEFAULT = 20;

    private FeedingConfigHelper() {}

    public static ItemStack findModule(Container upgrades) {
        for (int i = 0; i < upgrades.getContainerSize(); i++) {
            ItemStack s = upgrades.getItem(i);
            if (!s.isEmpty() && s.getItem() instanceof UpgradeItem u && !DisabledModules.isDisabled(s) &&
                    u.getUpgradeType() == UpgradeType.FEEDING) {
                return s;
            }
        }
        return ItemStack.EMPTY;
    }

    /** The pack eats while the food level is below this. 20 means it eats as soon as anything is missing. */
    public static int getThreshold(ItemStack module) {
        if (module.isEmpty() || !StackNbt.hasTag(module)) return DEFAULT;
        CompoundTag tag = StackNbt.getTag(module);
        return tag.contains(KEY_THRESHOLD) ? Math.max(MIN, Math.min(MAX, tag.getInt(KEY_THRESHOLD))) : DEFAULT;
    }

    public static void setThreshold(ItemStack module, int value) {
        StackNbt.getOrCreateTag(module).putInt(KEY_THRESHOLD, Math.max(MIN, Math.min(MAX, value)));
    }

    private static CompoundTag tag(ItemStack module) {
        return module.isEmpty() || !StackNbt.hasTag(module) ? new CompoundTag() : StackNbt.getTag(module);
    }

    public static int getMode(ItemStack module) {
        return Math.max(0, Math.min(2, tag(module).getInt(KEY_MODE)));
    }

    public static void cycleMode(ItemStack module) {
        StackNbt.getOrCreateTag(module).putInt(KEY_MODE, (getMode(module) + 1) % 3);
    }

    public static int getPriority(ItemStack module) {
        return Math.max(0, Math.min(3, tag(module).getInt(KEY_PRIORITY)));
    }

    public static void cyclePriority(ItemStack module) {
        StackNbt.getOrCreateTag(module).putInt(KEY_PRIORITY, (getPriority(module) + 1) % 4);
    }

    public static boolean isSafeOnly(ItemStack module) {
        CompoundTag t = tag(module);
        return !t.contains(KEY_SAFE) || t.getBoolean(KEY_SAFE);
    }

    public static void toggleSafeOnly(ItemStack module) {
        StackNbt.getOrCreateTag(module).putBoolean(KEY_SAFE, !isSafeOnly(module));
    }

    public static boolean isNoWaste(ItemStack module) {
        return tag(module).getBoolean(KEY_NO_WASTE);
    }

    public static void toggleNoWaste(ItemStack module) {
        StackNbt.getOrCreateTag(module).putBoolean(KEY_NO_WASTE, !isNoWaste(module));
    }

    public static String getTags(ItemStack module) {
        return tag(module).getString(KEY_TAGS);
    }

    public static void setTags(ItemStack module, String text) {
        String v = text == null ? "" : text.trim();
        if (v.length() > TagExpression.MAX_LENGTH) v = v.substring(0, TagExpression.MAX_LENGTH);
        if (v.isEmpty()) {
            if (StackNbt.hasTag(module)) StackNbt.removeTagKey(module, KEY_TAGS);
        } else {
            StackNbt.getOrCreateTag(module).putString(KEY_TAGS, v);
        }
    }

    private static String[] readItems(ItemStack module) {
        String[] ids = new String[ITEM_SLOTS];
        for (int i = 0; i < ITEM_SLOTS; i++) ids[i] = "";
        CompoundTag t = tag(module);
        if (t.contains(KEY_ITEMS, Tag.TAG_LIST)) {
            ListTag list = t.getList(KEY_ITEMS, Tag.TAG_STRING);
            for (int i = 0; i < Math.min(ITEM_SLOTS, list.size()); i++) ids[i] = list.getString(i);
        }
        return ids;
    }

    public static ItemStack getFilterItem(ItemStack module, int slot) {
        if (slot < 0 || slot >= ITEM_SLOTS) return ItemStack.EMPTY;
        ResourceLocation rl = ResourceLocation.tryParse(readItems(module)[slot]);
        if (rl == null) return ItemStack.EMPTY;
        Item item = BuiltInRegistries.ITEM.get(rl);
        return item == Items.AIR ? ItemStack.EMPTY : new ItemStack(item);
    }

    /** Pass EMPTY to clear the slot. Only the item is remembered, the stack is not used up. */
    public static void setFilterItem(ItemStack module, int slot, ItemStack stack) {
        if (slot < 0 || slot >= ITEM_SLOTS) return;
        String[] ids = readItems(module);
        ids[slot] = stack.isEmpty() ? "" : BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
        int last = -1;
        for (int i = 0; i < ITEM_SLOTS; i++) if (!ids[i].isEmpty()) last = i;
        if (last < 0) {
            if (StackNbt.hasTag(module)) StackNbt.removeTagKey(module, KEY_ITEMS);
            return;
        }
        ListTag list = new ListTag();
        for (int i = 0; i <= last; i++) list.add(StringTag.valueOf(ids[i]));
        StackNbt.getOrCreateTag(module).put(KEY_ITEMS, list);
    }

    private static boolean harmful(FoodProperties props) {
        for (FoodProperties.PossibleEffect e : props.effects()) {
            if (e.effect().getEffect().value().getCategory() == MobEffectCategory.HARMFUL) return true;
        }
        return false;
    }

    /** The slot of the food the pack should eat now, or -1. Applies the module's filter, safety, waste and order. */
    public static int pickFood(ItemStack module, Player player, Container items) {
        int mode = getMode(module);
        Predicate<ItemStack> expr = TagExpression.parse(getTags(module)).orElse(null);
        java.util.Set<Item> listed = new java.util.HashSet<>();
        for (int i = 0; i < ITEM_SLOTS; i++) {
            ItemStack f = getFilterItem(module, i);
            if (!f.isEmpty()) listed.add(f.getItem());
        }
        boolean hasRules = expr != null || !listed.isEmpty();
        boolean safe = isSafeOnly(module);
        boolean noWaste = isNoWaste(module);
        int priority = getPriority(module);
        int missing = 20 - player.getFoodData().getFoodLevel();

        int best = -1;
        float bestScore = 0;
        for (int i = 0; i < items.getContainerSize(); i++) {
            ItemStack food = items.getItem(i);
            if (food.isEmpty()) continue;
            FoodProperties props = food.getItem().getFoodProperties(food, player);
            if (props == null) continue;
            // chorus fruit teleports whoever eats it, which nobody wants to happen on its own
            if (food.is(Items.CHORUS_FRUIT)) continue;
            if (safe && harmful(props)) continue;
            if (noWaste && props.nutrition() > missing) continue;
            if (hasRules && mode != MODE_ANY) {
                boolean match = listed.contains(food.getItem()) || (expr != null && expr.test(food));
                if (mode == MODE_WHITELIST ? !match : match) continue;
            }
            if (priority == PRIORITY_PACK) return i;
            float score = switch (priority) {
                case PRIORITY_SMALLEST -> -props.nutrition();
                case PRIORITY_BIGGEST -> props.nutrition();
                default -> props.saturation() * props.nutrition();
            };
            if (best < 0 || score > bestScore) {
                best = i;
                bestScore = score;
            }
        }
        return best;
    }
}
