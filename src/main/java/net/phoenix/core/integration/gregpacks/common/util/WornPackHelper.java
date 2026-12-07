package net.phoenix.core.integration.gregpacks.common.util;

import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.fml.ModList;
import net.phoenix.core.integration.gregpacks.common.item.OmniPackItem;
import net.phoenix.core.integration.gregpacks.common.item.OmniPackTier;
import net.phoenix.core.integration.gregpacks.common.registry.OmniPackBlockItem;

import top.theillusivec4.curios.api.CuriosApi;

/** Finds the pack a player is wearing: the Curios back slot first, then the chest armor slot. */
public final class WornPackHelper {

    private WornPackHelper() {}

    public static ItemStack find(Player player) {
        if (player == null) return ItemStack.EMPTY;

        ItemStack curio = findCurios(player);
        if (!curio.isEmpty()) return curio;

        ItemStack chest = player.getItemBySlot(EquipmentSlot.CHEST);
        return getTier(chest) != null ? chest : ItemStack.EMPTY;
    }

    private static ItemStack findCurios(Player player) {
        if (!ModList.get().isLoaded("curios")) return ItemStack.EMPTY;
        return CuriosApi.getCuriosInventory(player)
                .map(inv -> {
                    var slots = inv.getCurios();
                    if (!slots.containsKey("back")) return ItemStack.EMPTY;
                    var handler = slots.get("back").getStacks();
                    for (int i = 0; i < handler.getSlots(); i++) {
                        ItemStack s = handler.getStackInSlot(i);
                        if (getTier(s) != null) return s;
                    }
                    return ItemStack.EMPTY;
                })
                .orElse(ItemStack.EMPTY);
    }

    public static OmniPackTier getTier(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return null;
        if (stack.getItem() instanceof OmniPackItem item) return item.getTier();
        if (stack.getItem() instanceof OmniPackBlockItem item) return item.getBlock().getTier();
        return null;
    }
}
