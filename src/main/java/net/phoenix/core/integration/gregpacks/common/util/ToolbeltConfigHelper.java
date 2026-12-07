package net.phoenix.core.integration.gregpacks.common.util;

import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.phoenix.core.integration.gregpacks.common.item.UpgradeItem;
import net.phoenix.core.integration.gregpacks.common.item.UpgradeType;
import net.phoenix.core.util.StackNbt;

/** The Toolbelt module's settings, kept on the module item itself. */
public class ToolbeltConfigHelper {

    private static final String KEY_AUTO_SWAP = "ToolbeltAutoSwap";

    public static ItemStack findModule(Container upgrades) {
        for (int i = 0; i < upgrades.getContainerSize(); i++) {
            ItemStack s = upgrades.getItem(i);
            if (!s.isEmpty() && s.getItem() instanceof UpgradeItem u && !DisabledModules.isDisabled(s) &&
                    u.getUpgradeType() == UpgradeType.TOOLBELT) {
                return s;
            }
        }
        return ItemStack.EMPTY;
    }

    public static boolean isAutoSwap(ItemStack module) {
        return !module.isEmpty() && StackNbt.hasTag(module) && StackNbt.getTag(module).getBoolean(KEY_AUTO_SWAP);
    }

    public static void setAutoSwap(ItemStack module, boolean on) {
        StackNbt.getOrCreateTag(module).putBoolean(KEY_AUTO_SWAP, on);
    }
}
