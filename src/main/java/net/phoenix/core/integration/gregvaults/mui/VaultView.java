package net.phoenix.core.integration.gregvaults.mui;

import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.ItemStackHandler;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public final class VaultView {

    private final VaultAccess access;
    private final ItemStackHandler storage;
    public final VaultWindow window;

    private String query = "";
    private VaultSortMode sortMode = VaultSortMode.NAME;
    private boolean sortReversed = true;
    private VaultDisplayMode displayMode = VaultDisplayMode.SLOTS;
    private int scrollRow = 0;
    private int builtVersion = Integer.MIN_VALUE;
    private final Map<NameKey, String> names = new HashMap<>();

    public VaultView(VaultAccess access) {
        this.access = access;
        this.storage = access.storage();
        this.window = new VaultWindow(storage);
    }

    public VaultDisplayMode displayMode() {
        return displayMode;
    }

    public int scrollRow() {
        return scrollRow;
    }

    public int totalRows() {
        return (int) Math.ceil(window.entryCount() / (double) VaultWindow.COLS);
    }

    public int maxScroll() {
        return Math.max(0, totalRows() - VaultWindow.ROWS);
    }

    public int activeSlots() {
        return Math.max(0, Math.min(VaultWindow.SIZE, window.entryCount() - scrollRow * VaultWindow.COLS));
    }

    public void setScroll(int row) {
        scrollRow = Math.max(0, Math.min(maxScroll(), row));
        window.setOffset(scrollRow * VaultWindow.COLS);
    }

    public void setQuery(String text) {
        query = text == null ? "" : text;
        scrollRow = 0;
        rebuild();
    }

    public void setDisplayMode(VaultDisplayMode mode) {
        displayMode = mode;
        scrollRow = 0;
        rebuild();
    }

    public void setSort(VaultSortMode mode, boolean reversed) {
        sortMode = mode;
        sortReversed = reversed;
        scrollRow = 0;
        applySort();
        rebuild();
    }

    public void organize() {
        organizeStorage();
        rebuild();
    }

    public boolean tick() {
        int version = access.contentVersion();
        if (version == builtVersion) return false;
        builtVersion = version;
        if (query.isEmpty() && displayMode != VaultDisplayMode.STACKED) {
            setScroll(scrollRow);
            return true;
        }
        rebuild();
        return true;
    }

    public void rebuild() {
        builtVersion = access.contentVersion();
        int[] filtered = null;
        if (!query.isEmpty()) {
            String needle = query.toLowerCase(Locale.ROOT);
            List<Integer> matching = new ArrayList<>();
            for (int i = 0; i < storage.getSlots(); i++) {
                ItemStack stack = storage.getStackInSlot(i);
                if (!stack.isEmpty() && nameOf(stack).contains(needle)) {
                    matching.add(i);
                }
            }
            filtered = matching.stream().mapToInt(Integer::intValue).toArray();
        }
        window.setFilteredIndices(filtered);
        window.setAggregatedView(displayMode == VaultDisplayMode.STACKED ? aggregate(filtered) : null);
        setScroll(scrollRow);
    }

    private List<AggregatedStack> aggregate(int[] filtered) {
        List<AggregatedStack> out = new ArrayList<>();
        Map<Item, List<AggregatedStack>> byItem = new HashMap<>();
        int count = filtered != null ? filtered.length : storage.getSlots();
        for (int n = 0; n < count; n++) {
            int slot = filtered != null ? filtered[n] : n;
            ItemStack stack = storage.getStackInSlot(slot);
            if (stack.isEmpty()) continue;

            AggregatedStack found = null;
            List<AggregatedStack> group = byItem.computeIfAbsent(stack.getItem(), k -> new ArrayList<>());
            for (AggregatedStack candidate : group) {
                if (ItemStack.isSameItemSameComponents(candidate.displayStack, stack)) {
                    found = candidate;
                    break;
                }
            }
            if (found == null) {
                List<Integer> slots = new ArrayList<>();
                slots.add(slot);
                AggregatedStack created = new AggregatedStack(stack.copy(), slots);
                group.add(created);
                out.add(created);
            } else {
                found.backingSlots.add(slot);
                found.addCount(stack.getCount());
            }
        }
        return out;
    }

    private void applySort() {
        Comparator<AggregatedStack> byName = byName();
        Comparator<AggregatedStack> order = switch (sortMode) {
            case NAME -> byName;
            // the most first, going by everything of that item in the vault rather than one stack of it
            case COUNT -> Comparator.comparingLong(AggregatedStack::totalCount).reversed().thenComparing(byName);
        };
        arrange(sortReversed ? order.reversed() : order);
    }

    private void organizeStorage() {
        arrange(byName());
    }

    /** Name, then id, then components, so that items sharing a name always come out in the same order. */
    private Comparator<AggregatedStack> byName() {
        return Comparator
                .comparing((AggregatedStack group) -> nameOf(group.displayStack))
                .thenComparing(group -> registryName(group.displayStack))
                .thenComparing(group -> group.displayStack.getComponentsPatch().toString());
    }

    /** Merges part stacks and lays everything out in this order from the first slot. */
    private void arrange(Comparator<AggregatedStack> order) {
        List<AggregatedStack> groups = aggregate(null);
        groups.sort(order);

        int slots = storage.getSlots();
        List<ItemStack> laidOut = new ArrayList<>();
        for (AggregatedStack group : groups) {
            // the slot limit alone would pile up things that do not stack
            int limit = Math.min(group.displayStack.getMaxStackSize(), storage.getSlotLimit(0));
            for (long left = group.totalCount(); left > 0; left -= limit) {
                laidOut.add(group.displayStack.copyWithCount((int) Math.min(left, limit)));
                // something is stored in bigger stacks than it should be: leave the vault as it is
                if (laidOut.size() > slots) return;
            }
        }

        for (int i = 0; i < slots; i++) {
            ItemStack next = i < laidOut.size() ? laidOut.get(i) : ItemStack.EMPTY;
            if (ItemStack.matches(storage.getStackInSlot(i), next)) continue;
            storage.setStackInSlot(i, next);
        }
    }

    private record NameKey(Item item, DataComponentPatch components) {}

    /** Lower case display name, worked out once per kind of item as it is slow and asked for constantly. */
    private String nameOf(ItemStack stack) {
        return names.computeIfAbsent(new NameKey(stack.getItem(), stack.getComponentsPatch()),
                key -> stack.getHoverName().getString().toLowerCase(Locale.ROOT));
    }

    public static String registryName(ItemStack stack) {
        return BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
    }
}
