package net.phoenix.core.integration.gregpacks.common.item;

public enum UpgradeType {

    ITEM_CAPACITY_I(UpgradeCategory.ITEM_CAPACITY),
    ITEM_CAPACITY_II(UpgradeCategory.ITEM_CAPACITY),
    ITEM_CAPACITY_III(UpgradeCategory.ITEM_CAPACITY),

    FLUID_CAPACITY_I(UpgradeCategory.FLUID_CAPACITY),
    FLUID_CAPACITY_II(UpgradeCategory.FLUID_CAPACITY),
    FLUID_CAPACITY_III(UpgradeCategory.FLUID_CAPACITY),

    ENERGY_CAPACITY_I(UpgradeCategory.ENERGY_CAPACITY),
    ENERGY_CAPACITY_II(UpgradeCategory.ENERGY_CAPACITY),
    ENERGY_CAPACITY_III(UpgradeCategory.ENERGY_CAPACITY),

    MAGNET_I(UpgradeCategory.MAGNET),
    MAGNET_II(UpgradeCategory.MAGNET),
    FEEDING(UpgradeCategory.FEEDING),
    MAINTENANCE(UpgradeCategory.MAINTENANCE),

    JETPACK_I(UpgradeCategory.JETPACK),
    JETPACK_II(UpgradeCategory.JETPACK),
    CRAFTING(UpgradeCategory.CRAFTING),
    CHARGING_I(UpgradeCategory.CHARGING),
    CHARGING_II(UpgradeCategory.CHARGING),
    CHARGING_III(UpgradeCategory.CHARGING),
    VOID_I(UpgradeCategory.VOIDING),
    VOID_II(UpgradeCategory.VOIDING),
    TOOLBELT(UpgradeCategory.TOOLBELT),
    STONECUTTER(UpgradeCategory.STONECUTTER),
    PROCESSING(UpgradeCategory.PROCESSING);

    private final UpgradeCategory category;

    UpgradeType(UpgradeCategory category) {
        this.category = category;
    }

    public UpgradeCategory category() {
        return category;
    }
}
