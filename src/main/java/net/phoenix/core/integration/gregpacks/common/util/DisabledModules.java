package net.phoenix.core.integration.gregpacks.common.util;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.phoenix.core.PhoenixCore;
import net.phoenix.core.configs.PhoenixConfigs;
import net.phoenix.core.integration.gregpacks.common.item.UpgradeItem;

import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

/**
 * Reads the "disabledModules" config entry (comma separated module item ids, e.g. "crafting_module, jetpack_module_1").
 * The parsed set is cached and only rebuilt when the config string changes.
 */
public final class DisabledModules {

    private record Parsed(String raw, Set<String> ids) {}

    private static volatile Parsed parsed = new Parsed(null, Set.of());
    private static boolean validated = false;

    private DisabledModules() {}

    private static Set<String> ids() {
        if (PhoenixConfigs.INSTANCE == null) return Set.of();
        String raw = PhoenixConfigs.INSTANCE.ModuleValues.disabledModules;
        if (raw == null) raw = "";
        // "none" is the default; a value the config library once wrote as an array's text is treated as empty
        if (raw.startsWith("[L")) raw = "";

        Parsed current = parsed;
        if (raw.equals(current.raw())) return current.ids();

        Set<String> result = new HashSet<>();
        for (String part : raw.split("[,;\\s]+")) {
            String id = part.trim().toLowerCase(Locale.ROOT);
            if (id.startsWith("phoenixcore:")) id = id.substring("phoenixcore:".length());
            if (id.isEmpty() || id.equals("none")) continue;
            if (!id.matches("[a-z0-9/._-]+")) {
                PhoenixCore.LOGGER.warn("disabledModules contains '{}', which is not a valid module id. Ignoring it.",
                        id);
                continue;
            }
            result.add(id);
        }
        parsed = new Parsed(raw, result);
        return result;
    }

    /** id is the item's registry path, for example "crafting_module". */
    public static boolean isDisabled(String id) {
        return ids().contains(id);
    }

    public static boolean isDisabled(Item item) {
        if (!(item instanceof UpgradeItem)) return false;
        ResourceLocation key = BuiltInRegistries.ITEM.getKey(item);
        return key.getNamespace().equals(PhoenixCore.MOD_ID) && isDisabled(key.getPath());
    }

    public static boolean isDisabled(ItemStack stack) {
        return !stack.isEmpty() && isDisabled(stack.getItem());
    }

    /** Logs a warning for every id in the config that is not a pack module. Runs once. */
    public static void validate() {
        if (validated) return;
        validated = true;
        for (String id : ids()) {
            Item item = BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath(PhoenixCore.MOD_ID, id));
            if (!(item instanceof UpgradeItem)) {
                PhoenixCore.LOGGER.warn(
                        "disabledModules contains '{}', which is not a pack module. Use the module's item id, e.g. crafting_module",
                        id);
            }
        }
    }
}
