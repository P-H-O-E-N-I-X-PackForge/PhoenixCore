package net.phoenix.core.integration.gregpacks.common.util;

import com.gregtechceu.gtceu.api.item.tool.GTToolType;
import com.gregtechceu.gtceu.api.item.tool.ToolHelper;

import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;

import java.util.HashSet;
import java.util.Set;

/** The crafting module's "Replace Items" option: a tool used up by a craft is replaced from the pack. */
public final class CraftingToolHelper {

    public record Tool(ItemStack stack, Set<GTToolType> types) {}

    private CraftingToolHelper() {}

    public static boolean isCraftingTool(ItemStack stack) {
        return !stack.isEmpty() && !ToolHelper.getCraftingToolTypes(stack).isEmpty();
    }

    /** Remembers which grid slots hold crafting tools, before a craft uses them up. */
    public static Tool[] snapshot(Container grid) {
        Tool[] out = new Tool[grid.getContainerSize()];
        for (int i = 0; i < out.length; i++) {
            ItemStack s = grid.getItem(i);
            if (isCraftingTool(s)) out[i] = new Tool(s.copy(), new HashSet<>(ToolHelper.getCraftingToolTypes(s)));
        }
        return out;
    }

    /** Puts a replacement from the source into every slot whose tool broke. Returns whether anything moved. */
    public static boolean replaceDestroyed(Container grid, Tool[] before, Container source) {
        boolean changed = false;
        for (int i = 0; i < before.length && i < grid.getContainerSize(); i++) {
            Tool destroyed = before[i];
            if (destroyed == null || !grid.getItem(i).isEmpty()) continue;

            int from = findReplacement(source, destroyed);
            if (from < 0) continue;

            ItemStack candidate = source.getItem(from);
            ItemStack moved = candidate.split(1);
            source.setItem(from, candidate.isEmpty() ? ItemStack.EMPTY : candidate);
            grid.setItem(i, moved);
            changed = true;
        }
        return changed;
    }

    // first choice: the same item; second choice: any usable tool that shares a tool type
    private static int findReplacement(Container source, Tool destroyed) {
        for (int j = 0; j < source.getContainerSize(); j++) {
            ItemStack c = source.getItem(j);
            if (!c.isEmpty() && ToolHelper.canUse(c) && ItemStack.isSameItem(c, destroyed.stack())) return j;
        }
        for (int j = 0; j < source.getContainerSize(); j++) {
            ItemStack c = source.getItem(j);
            if (c.isEmpty() || !ToolHelper.canUse(c)) continue;
            for (GTToolType type : ToolHelper.getCraftingToolTypes(c)) {
                if (destroyed.types().contains(type)) return j;
            }
        }
        return -1;
    }
}
