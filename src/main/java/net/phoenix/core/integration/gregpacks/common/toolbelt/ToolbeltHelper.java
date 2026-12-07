package net.phoenix.core.integration.gregpacks.common.toolbelt;

import com.gregtechceu.gtceu.api.item.IGTTool;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.phoenix.core.integration.gregpacks.common.inventory.OmniPackInventory;
import net.phoenix.core.integration.gregpacks.common.inventory.OmniPackMenu;
import net.phoenix.core.integration.gregpacks.common.inventory.PackTags;
import net.phoenix.core.integration.gregpacks.common.item.OmniPackItem;
import net.phoenix.core.integration.gregpacks.common.item.OmniPackTier;
import net.phoenix.core.integration.gregpacks.common.registry.OmniPackBlockItem;
import net.phoenix.core.integration.gregpacks.common.upgrade.UpgradeEffects;

import org.jetbrains.annotations.Nullable;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.type.capability.ICuriosItemHandler;
import top.theillusivec4.curios.api.type.inventory.ICurioStacksHandler;

public final class ToolbeltHelper {

    public static final int SLOTS = 16;

    private ToolbeltHelper() {}

    /** The pack a player is wearing, with what it takes to save a change to it. */
    public record WornPack(ItemStack stack, OmniPackTier tier, Runnable commit) {}

    public static boolean isAllowed(ItemStack stack) {
        return !stack.isEmpty() && !stack.is(PackTags.CURIOS_BACK) &&
                (stack.getItem() instanceof IGTTool || stack.is(PackTags.TOOLBELT_ALLOWED) || hasToolTag(stack));
    }

    private static boolean hasToolTag(ItemStack stack) {
        return stack.getTags().anyMatch(t -> {
            String ns = t.location().getNamespace();
            return (ns.equals("c") || ns.equals("forge")) && t.location().getPath().startsWith("tools/");
        });
    }

    public static boolean canHold(ItemStack held) {
        return held.isEmpty() || isAllowed(held);
    }

    @Nullable
    public static OmniPackTier tierOf(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return null;
        if (stack.getItem() instanceof OmniPackItem item) return item.getTier();
        if (stack.getItem() instanceof OmniPackBlockItem item) return item.getBlock().getTier();
        return null;
    }

    /** The Curios back slot first, then the chest armor slot. */
    @Nullable
    public static WornPack findWornPack(Player player) {
        if (player == null) return null;

        WornPack curio = findCurios(player);
        if (curio != null) return curio;

        ItemStack chest = player.getItemBySlot(EquipmentSlot.CHEST);
        OmniPackTier tier = tierOf(chest);
        if (tier == null) return null;
        return new WornPack(chest, tier, () -> player.getInventory().setChanged());
    }

    @Nullable
    private static WornPack findCurios(Player player) {
        if (!net.neoforged.fml.ModList.get().isLoaded("curios")) return null;
        ICuriosItemHandler inv = CuriosApi.getCuriosInventory(player).orElse(null);
        if (inv == null) return null;

        ICurioStacksHandler h = inv.getCurios().get("back");
        if (h == null) return null;
        var stacks = h.getStacks();
        for (int i = 0; i < stacks.getSlots(); i++) {
            ItemStack s = stacks.getStackInSlot(i);
            OmniPackTier tier = tierOf(s);
            if (tier != null) {
                final int idx = i;
                return new WornPack(s, tier, () -> stacks.setStackInSlot(idx, s));
            }
        }
        return null;
    }

    public static boolean hasToolbelt(WornPack worn) {
        OmniPackInventory upgrades = OmniPackInventory.fromUpgradeItem(worn.stack(), worn.tier().defaultMaxUpgrades);
        return new UpgradeEffects(worn.tier(), upgrades).hasToolbelt;
    }

    public static void notifyBlocked(Player player) {
        player.displayClientMessage(Component.translatable("message.gregpacks.toolbelt_blocked"), true);
    }

    /** Swaps the item in the main hand with one slot of the worn pack's toolbelt. */
    public static boolean swap(ServerPlayer player, int slot) {
        if (slot < 0 || slot >= SLOTS) return false;
        if (!player.isAlive() || player.isSpectator()) return false;
        if (player.containerMenu instanceof OmniPackMenu) return false;

        WornPack worn = findWornPack(player);
        if (worn == null || !hasToolbelt(worn)) return false;

        ItemStack held = player.getMainHandItem();
        if (!canHold(held)) {
            notifyBlocked(player);
            return false;
        }

        OmniPackInventory belt = OmniPackInventory.fromToolbeltItem(worn.stack(), SLOTS);
        ItemStack inSlot = belt.getItem(slot);
        if (held.isEmpty() && inSlot.isEmpty()) return false;

        ItemStack heldCopy = held.copy();
        player.setItemInHand(InteractionHand.MAIN_HAND, inSlot.copy());
        belt.setItem(slot, heldCopy);
        belt.saveToolbeltToItem(worn.stack());
        worn.commit().run();
        player.getInventory().setChanged();
        return true;
    }
}
