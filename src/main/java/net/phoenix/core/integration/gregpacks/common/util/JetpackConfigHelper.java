package net.phoenix.core.integration.gregpacks.common.util;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.phoenix.core.integration.gregpacks.common.item.UpgradeItem;
import net.phoenix.core.integration.gregpacks.common.item.UpgradeType;
import net.phoenix.core.util.StackNbt;

public final class JetpackConfigHelper {

    private static final String KEY_SPEED = "JetpackSpeed";
    private static final String KEY_THRUST = "JetpackThrust";
    private static final int MIN = 1, MAX = 5, DEFAULT = 3;

    private JetpackConfigHelper() {}

    public static ItemStack findModule(Container upgrades) {
        for (int i = 0; i < upgrades.getContainerSize(); i++) {
            ItemStack s = upgrades.getItem(i);
            if (!s.isEmpty() && s.getItem() instanceof UpgradeItem u && !DisabledModules.isDisabled(s) &&
                    u.getUpgradeType() == UpgradeType.JETPACK_II) {
                return s;
            }
        }
        return ItemStack.EMPTY;
    }

    public static int getSpeed(ItemStack module) {
        return read(module, KEY_SPEED);
    }

    public static void setSpeed(ItemStack module, int value) {
        StackNbt.getOrCreateTag(module).putInt(KEY_SPEED, Math.max(MIN, Math.min(MAX, value)));
    }

    public static int getThrust(ItemStack module) {
        return read(module, KEY_THRUST);
    }

    public static void setThrust(ItemStack module, int value) {
        StackNbt.getOrCreateTag(module).putInt(KEY_THRUST, Math.max(MIN, Math.min(MAX, value)));
    }

    private static int read(ItemStack module, String key) {
        if (module.isEmpty() || !StackNbt.hasTag(module)) return DEFAULT;
        CompoundTag tag = StackNbt.getTag(module);
        return tag.contains(key) ? Math.max(MIN, Math.min(MAX, tag.getInt(key))) : DEFAULT;
    }

    public static long ascendCost(int configCost, int speed, int thrust) {
        return Math.max(1L, (long) configCost * ((speed + thrust) / 2));
    }

    public static long hoverCost(int configCost, int speed, int thrust) {
        return Math.max(1L, ascendCost(configCost, speed, thrust) / 4);
    }
}
