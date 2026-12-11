package net.phoenix.core.integration.gregpacks.common;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.phoenix.core.integration.gregpacks.common.inventory.OmniPackInventory;
import net.phoenix.core.integration.gregpacks.common.item.OmniPackTier;
import net.phoenix.core.integration.gregpacks.common.toolbelt.ToolbeltHelper;
import net.phoenix.core.integration.gregpacks.common.upgrade.UpgradeEffects;

import java.util.ArrayList;
import java.util.List;

/** Fetches what a crafting table recipe is short of out of the worn pack and its toolbelt. */
public final class PackTopUp {

    public static final int MAX_REQUESTS = 9;
    public static final int MAX_ITEMS = 64;
    public static final int MAX_NEED = 576;

    /** {@code need} of any of {@code items}, counting what the table and the inventory already hold. */
    public record Request(List<Item> items, int need) {}

    private PackTopUp() {}

    public static List<ItemStack> readPackStacks(ItemStack worn, OmniPackTier tier) {
        UpgradeEffects effects = effects(worn, tier);
        List<ItemStack> out = new ArrayList<>();
        collect(out, OmniPackInventory.fromItem(worn, effects.totalSlots));
        if (effects.hasToolbelt) collect(out, OmniPackInventory.fromToolbeltItem(worn, ToolbeltHelper.SLOTS));
        return out;
    }

    public static void perform(ServerPlayer player, int containerId, List<Request> requests) {
        if (!(player.containerMenu instanceof CraftingMenu menu) || menu.containerId != containerId) return;
        if (!player.isAlive() || player.isSpectator() || player.isCreative()) return;
        ToolbeltHelper.WornPack worn = ToolbeltHelper.findWornPack(player);
        if (worn == null) return;

        UpgradeEffects effects = effects(worn.stack(), worn.tier());
        OmniPackInventory pack = OmniPackInventory.fromItem(worn.stack(), effects.totalSlots);
        OmniPackInventory belt = effects.hasToolbelt ?
                OmniPackInventory.fromToolbeltItem(worn.stack(), ToolbeltHelper.SLOTS) : null;

        boolean packChanged = false;
        boolean beltChanged = false;
        for (Request request : requests) {
            int missing = Math.min(request.need(), MAX_NEED) - count(menu, request);
            if (missing <= 0) continue;
            int left = pull(pack, request, missing, player.getInventory());
            packChanged |= left < missing;
            if (belt != null && left > 0) beltChanged |= pull(belt, request, left, player.getInventory()) < left;
        }

        if (!packChanged && !beltChanged) return;
        if (packChanged) pack.saveToItem(worn.stack());
        if (beltChanged) belt.saveToolbeltToItem(worn.stack());
        worn.commit().run();
        player.getInventory().setChanged();
        menu.broadcastChanges();
    }

    private static UpgradeEffects effects(ItemStack worn, OmniPackTier tier) {
        return new UpgradeEffects(tier, OmniPackInventory.fromUpgradeItem(worn, tier.defaultMaxUpgrades));
    }

    private static void collect(List<ItemStack> out, OmniPackInventory inv) {
        for (int i = 0; i < inv.getContainerSize(); i++) {
            if (!inv.getItem(i).isEmpty()) out.add(inv.getItem(i));
        }
    }

    private static int count(CraftingMenu menu, Request request) {
        int total = 0;
        // slot 0 is the result
        for (int i = 1; i < menu.slots.size(); i++) {
            ItemStack stack = menu.slots.get(i).getItem();
            if (!stack.isEmpty() && request.items().contains(stack.getItem())) total += stack.getCount();
        }
        return total;
    }

    /** Returns how many are still missing. */
    private static int pull(OmniPackInventory from, Request request, int missing, Inventory to) {
        for (int i = 0; i < from.getContainerSize() && missing > 0; i++) {
            ItemStack stack = from.getItem(i);
            if (stack.isEmpty() || !request.items().contains(stack.getItem())) continue;
            ItemStack moving = stack.copyWithCount(Math.min(missing, stack.getCount()));
            int wanted = moving.getCount();
            to.add(moving);
            int moved = wanted - moving.getCount();
            if (moved <= 0) continue;
            stack.shrink(moved);
            if (stack.isEmpty()) from.setItem(i, ItemStack.EMPTY);
            missing -= moved;
        }
        return missing;
    }
}
