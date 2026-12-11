package net.phoenix.core.integration.gregpacks.datagen.lang;

import com.tterrag.registrate.providers.RegistrateLangProvider;

@SuppressWarnings("all")
public class GregPacksLangHandler {

    public static void init(RegistrateLangProvider provider) {
        provider.add("item.gregpacks.omnipack.tooltip.slots", "§6Item Slots:§r %s");
        provider.add("item.gregpacks.omnipack.tooltip.fluid", "§9Fluid Capacity:§r %s mB");
        provider.add("item.gregpacks.omnipack.tooltip.energy", "§cEnergy Capacity:§r %s EU");
        provider.add("item.gregpacks.omnipack.tooltip.upgrades", "§aMax Upgrades:§r %s");
        multilineLang(provider, "item.gregpacks.omnipack.tooltip.place",
                "\n---------------------------\n\n§7Right-Click to open OmniPack GUI\n§7Shift-Right-Click to place");

        provider.add("container.gregpacks.tab.inventory", "Omnipack Inventory");
        provider.add("container.gregpacks.tab.upgrades", "Upgrade Modules");
        provider.add("key.gregpacks.toggle_jetpack", "Toggle Jetpack");
        provider.add("container.gregpacks.tab.feeding", "Feeding Settings");
        provider.add("container.gregpacks.feeding.state", "Feeding:");
        provider.add("container.gregpacks.feeding.threshold", "Eat below: %s");
        provider.add("container.gregpacks.feeding.tooltip.toggle", "§7Turns automatic eating on or off");
        provider.add("container.gregpacks.feeding.tooltip.threshold.1",
                "§7The pack eats food from its slots while your");
        provider.add("container.gregpacks.feeding.tooltip.threshold.2",
                "§7food level is below this (20 = as soon as you are hungry)");
        provider.add("item.gregpacks.module.tooltip.feeding_threshold", "§aEats below food level:§r %s");
        provider.add("container.gregpacks.crafting.replace_items", "Replace Items");
        provider.add("container.gregpacks.crafting.tooltip.replace.1",
                "§7Refills used up crafting items from the pack with the same item");
        provider.add("container.gregpacks.crafting.tooltip.replace.2",
                "§7Broken tools are replaced with a tool of the same type");
        provider.add("container.gregpacks.tab.charging", "Charging");
        provider.add("container.gregpacks.charging.per_item", "Charging Speed:");
        provider.add("container.gregpacks.charging.rate", "§e%s§r EU/t");
        provider.add("container.gregpacks.tab.voiding", "Voiding Settings");
        provider.add("container.gregpacks.tab.toolbelt", "Toolbelt");
        provider.add("container.gregpacks.toolbelt.auto_swap", "Auto-swap:");
        provider.add("container.gregpacks.toolbelt.tooltip.auto_swap.1", "§7Replaces a broken tool in your hand");
        provider.add("container.gregpacks.toolbelt.tooltip.auto_swap.2",
                "§7with one of the same type from the belt, inventory or pack");
        provider.add("container.gregpacks.void.state", "Voiding:");
        provider.add("container.gregpacks.void.mode", "Mode:");
        provider.add("container.gregpacks.void.on", "On");
        provider.add("container.gregpacks.void.off", "Off");
        provider.add("container.gregpacks.void.normal", "Normal");
        provider.add("container.gregpacks.void.inverse", "Inverse");
        provider.add("container.gregpacks.void.tooltip.toggle",
                "§7Turns voiding on or off. With nothing listed, nothing is voided.");
        provider.add("container.gregpacks.void.tooltip.normal", "§7Normal: void the listed items and matches");
        provider.add("container.gregpacks.void.tooltip.inverse",
                "§7Inverse: void everything except the listed items and matches");
        provider.add("container.gregpacks.void.tooltip.add", "§7Click with an item to add it to the filter");
        provider.add("container.gregpacks.void.tooltip.clear", "§7Click with an empty cursor to clear this slot");
        provider.add("container.gregpacks.void.rules.label", "Patterns:");
        provider.add("container.gregpacks.void.rules.hint", "id or #tag regex");
        provider.add("container.gregpacks.void.rules.help.title", "§ePattern rules");
        provider.add("container.gregpacks.void.rules.help.case", "§7One regex per line, not case sensitive");
        provider.add("container.gregpacks.void.rules.help.item", "§7Item id: §fgregtech:.*_ore");
        provider.add("container.gregpacks.void.rules.help.tag", "§7Tag: §f#c:ingots/.*");
        provider.add("container.gregpacks.void.rules.help.full", "§7Must match the whole id. §f.*§7 = anything");
        provider.add("container.gregpacks.void.rules.help.union", "§7Slots and rules both count. §cRed§7 = invalid");
        provider.add("item.gregpacks.charging_module_1.tooltip",
                "An upgrade module that adds charging slots to your OmniPack for charging items");
        provider.add("item.gregpacks.charging_module_2.tooltip",
                "An upgrade module that adds charging slots to your OmniPack for charging items faster");
        provider.add("item.gregpacks.charging_module_3.tooltip",
                "An upgrade module that adds charging slots to your OmniPack for charging items much faster");
        provider.add("item.gregpacks.void_module_1.tooltip",
                "An upgrade module that voids picked up items that are on its filter");
        provider.add("item.gregpacks.void_module_2.tooltip",
                "An upgrade module that voids picked up items using a larger filter and more advanced filtering options");
        provider.add("item.gregpacks.toolbelt_module.tooltip",
                "An upgrade module that adds a 16 slot toolbelt to your OmniPack, with a radial menu for swapping tools");
        provider.add("item.gregpacks.module.tooltip.charge_multiplier", "§eCharging Speed Modifier:§r %sx");
        provider.add("item.gregpacks.module.tooltip.void_slots", "§dFilter Slots:§r %s");
        provider.add("item.gregpacks.module.tooltip.auto_swap_on", "§aAuto-swap On");
        provider.add("item.gregpacks.module.tooltip.auto_swap_off", "§7Auto-swap Off");
        provider.add("message.gregpacks.module_disabled", "§cThis module has been disabled in configs");
        provider.add("container.gregpacks.tab.stonecutting", "Stonecutter");
        provider.add("container.gregpacks.stonecutting.refill", "Refill:");
        provider.add("container.gregpacks.stonecutting.tooltip.refill",
                "§7When the input runs out, take more of it from the pack");
        provider.add("item.gregpacks.stonecutter_module.tooltip",
                "An upgrade module that adds a stonecutter to your OmniPack");
        provider.add("message.gregpacks.toolbelt_blocked", "§cItem blacklisted from toolbelt");
        provider.add("key.categories.gregpacks", "GregPacks");
        provider.add("key.gregpacks.toolbelt", "Toolbelt Radial Menu");
        provider.add("container.gregpacks.tab.crafting", "Crafting");
        provider.add("container.gregpacks.tab.jetpack", "Jetpack Settings");
        provider.add("container.gregpacks.tab.magnet", "Magnet Settings");
        provider.add("item.gregpacks.module.tooltip.item_slots", "§6Item Slot Increase:§r %s slots");
        provider.add("item.gregpacks.module.tooltip.fluid_multiplier", "§9Fluid Capacity Multiplier:§r %sx");
        provider.add("item.gregpacks.module.tooltip.energy_multiplier", "§cEnergy Capacity Multiplier:§r %sx");
        provider.add("item.gregpacks.module.tooltip.energy_cost", "§cEnergy Consumption:§r %s EU/t");
        provider.add("item.gregpacks.module.tooltip.magnet_radius", "§bPickup Radius:§r %s blocks");
        provider.add("item.gregpacks.module.tooltip.filter_active", "§aFiltering Active");
        provider.add("item.gregpacks.module.tooltip.filter_inactive", "§7Filtering Inactive");
        provider.add("item.gregpacks.module.tooltip.jetpack_ascend", "§cAscending:§r %s EU/t");
        provider.add("item.gregpacks.module.tooltip.jetpack_hover", "§cHovering:§r %s EU/t");
        provider.add("message.gregpacks.module_limit",
                "§cOnly one module of this type can be installed in an OmniPack.");
        provider.add("message.gregpacks.pack_equipped", "Omnipack equipped to your back slot");
        provider.add("container.gregpacks.omnipack", "OmniPack Inventory");
        provider.add("container.gregpacks.upgrades", "Upgrade Modules");

        provider.add("item.gregpacks.module_extruder_mold.tooltip", "Extruder shape for making Module Bases");
        provider.add("item.gregpacks.module_casting_mold.tooltip", "Mold for making Module Bases");

        provider.add("item.gregpacks.item_module_1.tooltip",
                "An upgrade module that adds more item slots to your OmniPack");
        provider.add("item.gregpacks.item_module_2.tooltip",
                "An upgrade module that adds more item slots to your OmniPack");
        provider.add("item.gregpacks.item_module_3.tooltip",
                "An upgrade module that adds more item slots to your OmniPack");
        provider.add("item.gregpacks.fluid_module_1.tooltip",
                "An upgrade module that adds more fluid capacity to your OmniPack");
        provider.add("item.gregpacks.fluid_module_2.tooltip",
                "An upgrade module that adds more fluid capacity to your OmniPack");
        provider.add("item.gregpacks.fluid_module_3.tooltip",
                "An upgrade module that adds more fluid capacity to your OmniPack");
        provider.add("item.gregpacks.energy_module_1.tooltip",
                "An upgrade module that adds more EU capacity to your OmniPack");
        provider.add("item.gregpacks.energy_module_2.tooltip",
                "An upgrade module that adds more EU capacity to your OmniPack");
        provider.add("item.gregpacks.energy_module_3.tooltip",
                "An upgrade module that adds more EU capacity to your OmniPack");
        provider.add("item.gregpacks.crafting_module.tooltip",
                "An upgrade module that adds a crafting table interface to your OmniPack");
        provider.add("item.gregpacks.feeding_module.tooltip",
                "An upgrade module that allows your OmniPack to consume food for you automatically");
        provider.add("item.gregpacks.jetpack_module_1.tooltip",
                "An upgrade module that grants creative flight");
        provider.add("item.gregpacks.jetpack_module_2.tooltip",
                "An upgrade module that grants creative flight with speed configurability");
        provider.add("item.gregpacks.maintenance_module.tooltip",
                "An upgrade module that allows you to use your OmniPack to satisfy maintenance requirements");
        provider.add("item.gregpacks.magnet_module_1.tooltip",
                "An upgrade module that increases your pickup range");
        provider.add("item.gregpacks.magnet_module_2.tooltip",
                "An upgrade module that increases your pickup range with configurable range and filtering");
        provider.add("item.gregpacks.processing_module.tooltip",
                "An upgrade module that can be combined with singleblock machines for portable processing in your OmniPack");

        provider.add("message.gregpacks.maintenance_fixed",
                "\"Maintenance fixed!\"");

        provider.add("message.gregpacks.maintenance_failed",
                "\"Some problems fixed, missing tools in pack!\"");

        provider.add("key.gregpacks.open_omnipack", "Open OmniPack Inventory");
        provider.add("key.gregpacks.restock_hotbar", "Restock Hotbar From OmniPack");
        provider.add("key.category.gregpacks", "GregPacks");

        provider.add("gregpacks.jade.energy", "Energy: %s / %s EU");
        provider.add("gregpacks.jade.fluids", "Fluids:");
        provider.add("gregpacks.jade.inventory", "Inventory:");
        provider.add("config.jade.plugin_phoenixcore", "PhoenixCore Integration");
        provider.add("config.jade.plugin_phoenixcore.omnipack_provider", "OmniPack Info");
    }

    protected static void multilineLang(RegistrateLangProvider provider, String key, String multiline) {
        var lines = multiline.split("\n");
        multiLang(provider, key, lines);
    }

    protected static void multiLang(RegistrateLangProvider provider, String key, String... values) {
        for (var i = 0; i < values.length; i++) {
            provider.add(getSubKey(key, i), values[i]);
        }
    }

    protected static String getSubKey(String key, int index) {
        return key + "." + index;
    }
}
