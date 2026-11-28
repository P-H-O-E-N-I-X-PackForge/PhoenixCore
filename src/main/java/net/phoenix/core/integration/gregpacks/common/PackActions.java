package net.phoenix.core.integration.gregpacks.common;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.phoenix.core.integration.gregpacks.common.inventory.OmniPackCraftingContainer;
import net.phoenix.core.integration.gregpacks.common.inventory.OmniPackInventory;
import net.phoenix.core.integration.gregpacks.common.inventory.OmniPackMenu;
import net.phoenix.core.integration.gregpacks.common.item.OmniPackTier;
import net.phoenix.core.integration.gregpacks.common.upgrade.UpgradeEffects;
import net.phoenix.core.integration.gregpacks.common.util.PackSettings;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public final class PackActions {

    public static final int SORT = 0, RESTOCK = 1, CRAFT_CLEAR = 2, CRAFT_REFILL = 3, TOGGLE = 4;

    private PackActions() {}

    public static void run(ServerPlayer player, int action, int arg) {
        if (action == RESTOCK) {
            restock(player);
            return;
        }
        if (!(player.containerMenu instanceof OmniPackMenu menu)) return;
        ItemStack pack = menu.getActiveStack();

        switch (action) {
            case SORT -> {
                sort(menu.getPackInventory());
                if (menu.getSourceBlockEntity() != null) menu.getSourceBlockEntity().setChanged();
            }
            case CRAFT_CLEAR -> clearGrid(player, menu);
            case CRAFT_REFILL -> refillGrid(player, menu);
            case TOGGLE -> {
                if (pack == null || pack.isEmpty() || arg < 0 || arg >= PackSettings.Module.values().length) return;
                PackSettings.toggle(pack, PackSettings.Module.values()[arg]);
            }
            default -> {
                return;
            }
        }
        player.getInventory().setChanged();
        menu.broadcastChanges();
    }

    public static void sort(Container inv) {
        List<ItemStack> all = new ArrayList<>();
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack s = inv.getItem(i).copy();
            if (s.isEmpty()) continue;
            for (ItemStack e : all) {
                if (s.isEmpty()) break;
                if (e.getCount() < e.getMaxStackSize() && ItemStack.isSameItemSameComponents(e, s)) {
                    int move = Math.min(s.getCount(), e.getMaxStackSize() - e.getCount());
                    e.grow(move);
                    s.shrink(move);
                }
            }
            if (!s.isEmpty()) all.add(s);
        }
        all.sort(Comparator
                .comparing((ItemStack s) -> BuiltInRegistries.ITEM.getKey(s.getItem()).toString())
                .thenComparing(Comparator.comparingInt(ItemStack::getCount).reversed()));
        for (int i = 0; i < inv.getContainerSize(); i++) {
            inv.setItem(i, i < all.size() ? all.get(i) : ItemStack.EMPTY);
        }
    }

    private static void restock(ServerPlayer player) {
        ItemStack pack = OmniPackTickHandler.findActivePack(player);
        if (pack == null || pack.isEmpty()) return;
        OmniPackTier tier = OmniPackTickHandler.packTier(pack);
        if (tier == null) return;

        OmniPackMenu open = player.containerMenu instanceof OmniPackMenu m && m.getActiveStack() == pack ? m : null;
        OmniPackInventory inv = open != null ? open.getPackInventory() : OmniPackInventory.fromItem(pack,
                new UpgradeEffects(tier, OmniPackInventory.fromUpgradeItem(pack, tier.defaultMaxUpgrades)).totalSlots);

        boolean changed = false;
        Inventory pi = player.getInventory();
        for (int slot = 0; slot < 9; slot++) {
            ItemStack target = pi.getItem(slot);
            if (target.isEmpty() || target.getMaxStackSize() <= 1) continue;
            changed |= pull(inv, target);
        }
        if (changed) {
            inv.saveToItem(pack);
            pi.setChanged();
            if (open != null) open.broadcastChanges();
        }
    }

    private static boolean pull(Container source, ItemStack target) {
        boolean moved = false;
        for (int i = 0; i < source.getContainerSize() && target.getCount() < target.getMaxStackSize(); i++) {
            ItemStack s = source.getItem(i);
            if (s.isEmpty() || s == target || !ItemStack.isSameItemSameComponents(s, target)) continue;
            int n = Math.min(target.getMaxStackSize() - target.getCount(), s.getCount());
            target.grow(n);
            s.shrink(n);
            if (s.isEmpty()) source.setItem(i, ItemStack.EMPTY);
            moved = true;
        }
        return moved;
    }

    private static void clearGrid(ServerPlayer player, OmniPackMenu menu) {
        OmniPackCraftingContainer grid = menu.getCraftingContainer();
        if (grid == null) return;
        for (int i = 0; i < 9; i++) {
            ItemStack s = grid.removeItemNoUpdate(i);
            if (s.isEmpty()) continue;
            ItemStack rest = menu.getPackInventory().addItem(s);
            if (!rest.isEmpty()) player.getInventory().placeItemBackInInventory(rest);
        }
        grid.setChanged();
        if (menu.getSourceBlockEntity() != null) menu.getSourceBlockEntity().setChanged();
    }

    private static void refillGrid(ServerPlayer player, OmniPackMenu menu) {
        OmniPackCraftingContainer grid = menu.getCraftingContainer();
        if (grid == null) return;
        Inventory pi = player.getInventory();
        for (int i = 0; i < 9; i++) {
            ItemStack target = grid.getItem(i);
            if (target.isEmpty() || target.getMaxStackSize() <= 1) continue;
            pull(menu.getPackInventory(), target);
            for (int j = 0; j < 36 && target.getCount() < target.getMaxStackSize(); j++) {
                ItemStack s = pi.getItem(j);
                if (s.isEmpty() || j == menu.getPackSlotIndex() || !ItemStack.isSameItemSameComponents(s, target)) {
                    continue;
                }
                int n = Math.min(target.getMaxStackSize() - target.getCount(), s.getCount());
                target.grow(n);
                s.shrink(n);
            }
        }
        grid.setChanged();
        if (menu.getSourceBlockEntity() != null) menu.getSourceBlockEntity().setChanged();
    }
}
