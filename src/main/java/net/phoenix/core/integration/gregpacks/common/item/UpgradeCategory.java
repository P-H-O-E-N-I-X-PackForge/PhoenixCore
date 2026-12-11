package net.phoenix.core.integration.gregpacks.common.item;

/**
 * The family an upgrade belongs to. Only one upgrade per exclusive category can be installed at a time,
 * so Magnet I and Magnet II cannot both be in a pack.
 */
public enum UpgradeCategory {

    ITEM_CAPACITY,
    FLUID_CAPACITY,
    ENERGY_CAPACITY,
    MAGNET,
    JETPACK,
    FEEDING,
    MAINTENANCE,
    CRAFTING,
    CHARGING,
    VOIDING,
    TOOLBELT,
    STONECUTTER,
    PROCESSING(false);

    private final boolean exclusive;

    UpgradeCategory() {
        this(true);
    }

    UpgradeCategory(boolean exclusive) {
        this.exclusive = exclusive;
    }

    public boolean isExclusive() {
        return exclusive;
    }
}
