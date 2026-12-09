package com.astrogreg.gregpacks.integration.tfc;

import net.dries007.tfc.common.capabilities.size.ItemSizeManager;
import net.dries007.tfc.common.capabilities.size.Size;
import net.minecraft.world.item.ItemStack;

final class TFCItemSize {

    private TFCItemSize() {}

    static boolean isHuge(ItemStack stack) {
        return ItemSizeManager.get(stack).getSize(stack) == Size.HUGE;
    }
}
