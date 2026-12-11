package net.phoenix.core.integration.gregpacks.common;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.phoenix.core.integration.gregpacks.common.inventory.OmniPackItemHandler;
import net.phoenix.core.integration.gregpacks.common.toolbelt.ToolbeltHelper;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public final class PackAutobuild {

    private PackAutobuild() {}

    /** Moves what is still {@code missing} out of the worn pack and into {@code have}. */
    public static void take(ServerPlayer player, Map<Item, Integer> have, Map<Item, Integer> missing) {
        ToolbeltHelper.WornPack worn = ToolbeltHelper.findWornPack(player);
        // TEMP: remove once autobuild from the pack is confirmed in game
        List<ItemStack> held = new ArrayList<>();
        if (worn != null) {
            OmniPackItemHandler peek = new OmniPackItemHandler(worn.stack(), worn.tier());
            for (int i = 0; i < peek.getSlots(); i++)
                if (!peek.getStackInSlot(i).isEmpty()) held.add(peek.getStackInSlot(i));
        }
        net.phoenix.core.PhoenixCore.LOGGER.info("[PackAutobuild] wanted from pack: {} | pack: {} | holds: {}", missing,
                worn == null ? "none found" : worn.stack(), held);
        if (worn == null || missing.isEmpty()) return;

        OmniPackItemHandler pack = new OmniPackItemHandler(worn.stack(), worn.tier());
        int slots = pack.getSlots();
        boolean changed = false;
        // over a copy of the keys: the caller's map is a fastutil one, whose entries cannot be written to
        for (Item item : List.copyOf(missing.keySet())) {
            int needed = missing.get(item);
            int left = needed;
            for (int slot = 0; slot < slots && left > 0; slot++) {
                ItemStack there = pack.getStackInSlot(slot);
                // a renamed or filled block is somebody's, not building material
                if (!there.is(item) || !there.getComponentsPatch().isEmpty()) continue;
                int taken = pack.extractItem(slot, left, false).getCount();
                left -= taken;
                changed |= taken > 0;
            }
            int moved = needed - left;
            if (moved > 0) have.merge(item, moved, Integer::sum);
            if (left == 0) missing.remove(item);
            else missing.put(item, left);
        }
        if (changed) worn.commit().run();
    }
}
