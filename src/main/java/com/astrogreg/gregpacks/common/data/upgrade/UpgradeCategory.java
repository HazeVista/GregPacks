package com.astrogreg.gregpacks.common.data.upgrade;

/*
 * determines the family an upgrade belongs to
 * only one upgrade per category can be installed at a time
 * single module categories like feeding module behave as exact-type blocks
 */
public enum UpgradeCategory {

    // capacity modules
    ITEM_CAPACITY,
    FLUID_CAPACITY,
    ENERGY_CAPACITY,

    // utility modules
    MAGNET,
    JETPACK,
    FEEDING,
    MAINTENANCE,
    CRAFTING,
    STONECUTTER,
    CHARGING,
    VOIDING,
    TOOLBELT,

    // non-exclusive
    PROCESSING(false),

    // TFC compat
    OVERSIZE;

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
