package net.phoenix.core.integration.gregpacks.common.util;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.Container;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.phoenix.core.integration.gregpacks.common.item.UpgradeItem;
import net.phoenix.core.integration.gregpacks.common.item.UpgradeType;
import net.phoenix.core.util.StackNbt;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Predicate;
import java.util.regex.Pattern;
import java.util.regex.PatternSyntaxException;

/**
 * Settings of the Void modules, stored on the module item.
 * Filter: ghost item slots (the item only) plus, on Void II, regex rules. A rule is matched against the whole item
 * id, or against every tag id of the item when it starts with #.
 */
public class VoidConfigHelper {

    public static final int MAX_SLOTS = 81;
    public static final int MAX_RULES = 16;
    public static final int MAX_RULE_LENGTH = 64;

    private static final String KEY_ON = "VoidOn";
    private static final String KEY_INVERSE = "VoidInverse";
    private static final String KEY_FILTER = "VoidFilter";
    private static final String KEY_RULES = "VoidRules";

    private static final int MAX_MATCH_STEPS = 20_000;
    private static final int MAX_CACHED_PATTERNS = 512;
    private static final Map<String, Optional<Pattern>> PATTERN_CACHE = new ConcurrentHashMap<>();

    // A rule set is the rule lines of one module. It is looked up by their text, so editing a rule makes a new set
    // and the old results are never reused. Each set remembers, per item, whether any rule matched, so the regexes
    // run at most once per item and every later pickup reads the stored answer.
    private static final int MAX_RULE_SETS = 64;
    private static final int MAX_CACHED_RESULTS = 4096;
    private static final Map<String, RuleSet> RULE_SETS = new ConcurrentHashMap<>();
    private static final RuleSet NO_RULES = new RuleSet(List.of());

    public record Rule(boolean tag, Pattern pattern) {}

    public static int clampSlots(int configured) {
        return Math.max(1, Math.min(MAX_SLOTS, configured));
    }

    public static int clampRules(int configured) {
        return Math.max(1, Math.min(MAX_RULES, configured));
    }

    public static ItemStack findModule(Container upgrades) {
        for (int i = 0; i < upgrades.getContainerSize(); i++) {
            ItemStack s = upgrades.getItem(i);
            if (s.isEmpty() || !(s.getItem() instanceof UpgradeItem u) || DisabledModules.isDisabled(s)) continue;
            UpgradeType type = u.getUpgradeType();
            if (type == UpgradeType.VOID_I || type == UpgradeType.VOID_II) return s;
        }
        return ItemStack.EMPTY;
    }

    private static CompoundTag tag(ItemStack module) {
        return StackNbt.hasTag(module) ? StackNbt.getTag(module) : new CompoundTag();
    }

    // on/off switch (defaults to on)
    public static boolean isOn(ItemStack module) {
        CompoundTag tag = tag(module);
        return !tag.contains(KEY_ON) || tag.getBoolean(KEY_ON);
    }

    public static void setOn(ItemStack module, boolean on) {
        StackNbt.getOrCreateTag(module).putBoolean(KEY_ON, on);
    }

    public static boolean isInverse(ItemStack module) {
        return tag(module).getBoolean(KEY_INVERSE);
    }

    public static void setInverse(ItemStack module, boolean inverse) {
        StackNbt.getOrCreateTag(module).putBoolean(KEY_INVERSE, inverse);
    }

    // ---------------------------------------------------------------- filter items

    private static String[] readIds(ItemStack module) {
        String[] ids = new String[MAX_SLOTS];
        for (int i = 0; i < MAX_SLOTS; i++) ids[i] = "";
        CompoundTag tag = tag(module);
        if (tag.contains(KEY_FILTER, Tag.TAG_LIST)) {
            ListTag list = tag.getList(KEY_FILTER, Tag.TAG_STRING);
            for (int i = 0; i < Math.min(MAX_SLOTS, list.size()); i++) ids[i] = list.getString(i);
        }
        return ids;
    }

    private static Item toItem(String id) {
        if (id.isEmpty()) return null;
        ResourceLocation rl = ResourceLocation.tryParse(id);
        if (rl == null) return null;
        Item item = BuiltInRegistries.ITEM.get(rl);
        return item == Items.AIR ? null : item;
    }

    public static ItemStack getFilterItem(ItemStack module, int slot) {
        if (slot < 0 || slot >= MAX_SLOTS) return ItemStack.EMPTY;
        Item item = toItem(readIds(module)[slot]);
        return item == null ? ItemStack.EMPTY : new ItemStack(item);
    }

    /** Pass EMPTY to clear the slot. */
    public static void setFilterItem(ItemStack module, int slot, ItemStack stack) {
        if (slot < 0 || slot >= MAX_SLOTS) return;
        String[] ids = readIds(module);
        ids[slot] = stack.isEmpty() ? "" : BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();

        int last = -1;
        for (int i = 0; i < MAX_SLOTS; i++) {
            if (!ids[i].isEmpty()) last = i;
        }
        writeStrings(module, KEY_FILTER, ids, last);
    }

    // ---------------------------------------------------------------- pattern rules (Void II)

    private static String[] readRules(ItemStack module) {
        String[] rules = new String[MAX_RULES];
        for (int i = 0; i < MAX_RULES; i++) rules[i] = "";
        CompoundTag tag = tag(module);
        if (tag.contains(KEY_RULES, Tag.TAG_LIST)) {
            ListTag list = tag.getList(KEY_RULES, Tag.TAG_STRING);
            for (int i = 0; i < Math.min(MAX_RULES, list.size()); i++) rules[i] = list.getString(i);
        }
        return rules;
    }

    public static String getRule(ItemStack module, int index) {
        if (index < 0 || index >= MAX_RULES) return "";
        return readRules(module)[index];
    }

    public static void setRule(ItemStack module, int index, String text) {
        if (index < 0 || index >= MAX_RULES) return;
        String value = text == null ? "" : text;
        if (value.length() > MAX_RULE_LENGTH) value = value.substring(0, MAX_RULE_LENGTH);
        if (value.isBlank()) value = "";

        String[] rules = readRules(module);
        rules[index] = value;

        int last = -1;
        for (int i = 0; i < MAX_RULES; i++) {
            if (!rules[i].isEmpty()) last = i;
        }
        writeStrings(module, KEY_RULES, rules, last);
    }

    private static void writeStrings(ItemStack module, String key, String[] values, int last) {
        if (last < 0) {
            if (StackNbt.hasTag(module)) StackNbt.removeTagKey(module, key);
            return;
        }

        ListTag list = new ListTag();
        for (int i = 0; i <= last; i++) list.add(StringTag.valueOf(values[i]));
        StackNbt.getOrCreateTag(module).put(key, list);
    }

    public static Optional<Rule> parseRule(String text) {
        if (text == null) return Optional.empty();
        String line = text.trim();
        if (line.isEmpty()) return Optional.empty();

        boolean tag = line.startsWith("#");
        String body = tag ? line.substring(1).trim() : line;
        if (body.isEmpty()) return Optional.empty();

        if (PATTERN_CACHE.size() > MAX_CACHED_PATTERNS) PATTERN_CACHE.clear();
        Optional<Pattern> pattern = PATTERN_CACHE.computeIfAbsent(body, b -> {
            try {
                return Optional.of(Pattern.compile(b, Pattern.CASE_INSENSITIVE));
            } catch (PatternSyntaxException e) {
                return Optional.empty();
            }
        });
        return pattern.map(p -> new Rule(tag, p));
    }

    /** Drops every cached match result. Call when item tags change, because tag rules depend on them. */
    public static void clearMatchCache() {
        RULE_SETS.clear();
    }

    private static final class RuleSet {

        final List<Rule> rules;
        // an item's id and tags never depend on its count or data, so the item is a safe key
        private final Map<Item, Boolean> results = Collections.synchronizedMap(
                new LinkedHashMap<Item, Boolean>() {

                    @Override
                    protected boolean removeEldestEntry(Map.Entry<Item, Boolean> eldest) {
                        return size() > MAX_CACHED_RESULTS;
                    }
                });

        RuleSet(List<Rule> rules) {
            this.rules = rules;
        }

        boolean matches(ItemStack stack) {
            if (rules.isEmpty()) return false;
            Item item = stack.getItem();
            Boolean cached = results.get(item);
            if (cached != null) return cached;
            // a pattern that hit the step limit or failed counts as "no match", and that is stored too
            boolean result = matchesAnyRule(rules, stack);
            results.put(item, result);
            return result;
        }
    }

    private static RuleSet ruleSetFor(String[] lines, int ruleCount) {
        StringBuilder key = new StringBuilder();
        for (int i = 0; i < Math.min(ruleCount, MAX_RULES); i++) key.append(lines[i].trim()).append('\n');
        String id = key.toString();
        if (id.isBlank()) return NO_RULES;

        RuleSet set = RULE_SETS.get(id);
        if (set != null) return set;

        List<Rule> rules = new ArrayList<>();
        for (int i = 0; i < Math.min(ruleCount, MAX_RULES); i++) parseRule(lines[i]).ifPresent(rules::add);
        set = new RuleSet(rules);
        if (RULE_SETS.size() >= MAX_RULE_SETS) RULE_SETS.clear();
        RULE_SETS.put(id, set);
        return set;
    }

    private static boolean matches(Pattern pattern, String input) {
        try {
            return pattern.matcher(new BoundedInput(input)).matches();
        } catch (IllegalStateException e) {
            return false;
        }
    }

    private static boolean matchesAnyRule(List<Rule> rules, ItemStack stack) {
        ResourceLocation key = null;
        for (Rule rule : rules) {
            if (rule.tag()) {
                if (stack.getTags().anyMatch(t -> matches(rule.pattern(), t.location().toString()))) return true;
            } else {
                if (key == null) key = BuiltInRegistries.ITEM.getKey(stack.getItem());
                if (matches(rule.pattern(), key.toString())) return true;
            }
        }
        return false;
    }

    /** Counts every character read, so a pattern that backtracks forever is cut off instead of freezing the server. */
    private static final class BoundedInput implements CharSequence {

        private final String text;
        private int steps;

        BoundedInput(String text) {
            this.text = text;
        }

        @Override
        public int length() {
            return text.length();
        }

        @Override
        public char charAt(int index) {
            if (++steps > MAX_MATCH_STEPS) throw new IllegalStateException("regex step limit");
            return text.charAt(index);
        }

        @Override
        public CharSequence subSequence(int start, int end) {
            return text.subSequence(start, end);
        }

        @Override
        public String toString() {
            return text;
        }
    }

    /** A predicate for rule lines alone (the Magnet II uses this for its patterns). */
    public static Predicate<ItemStack> rulePredicate(String[] lines, int ruleCount) {
        RuleSet set = ruleSetFor(lines, ruleCount);
        return set::matches;
    }

    /** The test a Void module applies to a picked up item: true means the item is voided. */
    public static Predicate<ItemStack> voidFilter(ItemStack module, int slots, int ruleCount, boolean allowInverse) {
        if (module.isEmpty() || !isOn(module)) return s -> false;

        String[] ids = readIds(module);
        Set<Item> items = new HashSet<>();
        for (int i = 0; i < Math.min(slots, MAX_SLOTS); i++) {
            Item item = toItem(ids[i]);
            if (item != null) items.add(item);
        }

        RuleSet rules = ruleSetFor(readRules(module), ruleCount);

        if (items.isEmpty() && rules.rules.isEmpty()) return s -> false;

        boolean inverse = allowInverse && isInverse(module);
        return s -> (items.contains(s.getItem()) || rules.matches(s)) != inverse;
    }
}
