package net.phoenix.core.integration.gregpacks.common.item;

public enum UpgradeCategory {

    ITEM_CAPACITY,
    FLUID_CAPACITY,
    ENERGY_CAPACITY,
    MAGNET,
    JETPACK,
    FEEDING,
    MAINTENANCE,
    CRAFTING,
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
