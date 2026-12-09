package com.astrogreg.gregpacks.common.data.config.helpers;

import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;

import com.astrogreg.gregpacks.common.data.item.UpgradeItem;
import com.astrogreg.gregpacks.common.data.upgrade.UpgradeType;

public class ToolbeltConfigHelper {

    private static final String KEY_AUTO_SWAP = "ToolbeltAutoSwap";

    public static ItemStack findModule(Container upgrades) {
        for (int i = 0; i < upgrades.getContainerSize(); i++) {
            ItemStack s = upgrades.getItem(i);
            if (!s.isEmpty() && s.getItem() instanceof UpgradeItem u &&
                    u.getUpgradeType() == UpgradeType.TOOLBELT) {
                return s;
            }
        }
        return ItemStack.EMPTY;
    }

    public static boolean isAutoSwap(ItemStack module) {
        return !module.isEmpty() && module.hasTag() && module.getTag().getBoolean(KEY_AUTO_SWAP);
    }

    public static void setAutoSwap(ItemStack module, boolean on) {
        module.getOrCreateTag().putBoolean(KEY_AUTO_SWAP, on);
    }
}
