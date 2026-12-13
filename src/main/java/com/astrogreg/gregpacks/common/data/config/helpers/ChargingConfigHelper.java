package com.astrogreg.gregpacks.common.data.config.helpers;

import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;

import com.astrogreg.gregpacks.common.data.config.DisabledModules;
import com.astrogreg.gregpacks.common.data.config.GregPacksConfig;
import com.astrogreg.gregpacks.common.data.item.UpgradeItem;
import com.astrogreg.gregpacks.common.data.upgrade.UpgradeType;

public class ChargingConfigHelper {

    public static final String KEY_CHARGE_BELT = "ChargingToolbelt";

    // highest enabled charging module, matching how the charge multiplier is picked
    public static ItemStack findModule(Container upgrades) {
        ItemStack best = ItemStack.EMPTY;
        for (int i = 0; i < upgrades.getContainerSize(); i++) {
            ItemStack s = upgrades.getItem(i);
            if (moduleTier(s) > moduleTier(best) && !DisabledModules.isDisabled(s)) best = s;
        }
        return best;
    }

    private static int moduleTier(ItemStack stack) {
        if (stack.isEmpty() || !(stack.getItem() instanceof UpgradeItem u)) return 0;
        UpgradeType type = u.getUpgradeType();
        if (type == UpgradeType.CHARGING_I) return 1;
        if (type == UpgradeType.CHARGING_II) return 2;
        return type == UpgradeType.CHARGING_III ? 3 : 0;
    }

    public static boolean offersBeltCharging(ItemStack module) {
        if (GregPacksConfig.INSTANCE == null) return false;
        int min = Math.max(1, Math.min(3, GregPacksConfig.INSTANCE.ModuleValues.toolbeltChargingMinTier));
        return moduleTier(module) >= min;
    }

    public static boolean isBeltToggleOn(ItemStack module) {
        return !module.isEmpty() && module.hasTag() && module.getTag().getBoolean(KEY_CHARGE_BELT);
    }

    // true when the toggle is on and this module tier is still allowed to use it
    public static boolean chargesBelt(Container upgrades) {
        ItemStack module = findModule(upgrades);
        return offersBeltCharging(module) && isBeltToggleOn(module);
    }
}
