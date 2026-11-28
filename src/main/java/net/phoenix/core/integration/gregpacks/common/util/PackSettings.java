package net.phoenix.core.integration.gregpacks.common.util;

import net.minecraft.world.item.ItemStack;
import net.phoenix.core.util.StackNbt;

public final class PackSettings {

    public enum Module {

        MAGNET("Magnet"),
        FEEDING("Feeding"),
        JETPACK("Jetpack"),
        MAINTENANCE("Maintenance"),
        CHARGING("Charging");

        public final String label;

        Module(String label) {
            this.label = label;
        }
    }

    private static final String KEY_OFF = "ModulesOff";

    private PackSettings() {}

    public static int offMask(ItemStack pack) {
        return StackNbt.hasTag(pack) ? StackNbt.getTag(pack).getInt(KEY_OFF) : 0;
    }

    public static boolean isEnabled(ItemStack pack, Module module) {
        return (offMask(pack) & (1 << module.ordinal())) == 0;
    }

    public static void toggle(ItemStack pack, Module module) {
        StackNbt.getOrCreateTag(pack).putInt(KEY_OFF, offMask(pack) ^ (1 << module.ordinal()));
    }
}
