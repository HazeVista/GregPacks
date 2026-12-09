package com.astrogreg.gregpacks.integration.tfc;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.fml.ModList;

import com.astrogreg.gregpacks.common.data.config.GregPacksConfig;

public final class TFCCompat {

    public static final String TFC_ID = "tfc";
    public static final String LUNCH_BOX_ID = "tfclunchbox";

    private TFCCompat() {}

    // Presence
    public static boolean isTFCLoaded() {
        return ModList.get().isLoaded(TFC_ID);
    }

    public static boolean isLunchBoxLoaded() {
        return ModList.get().isLoaded(LUNCH_BOX_ID);
    }

    // Size limit
    public static boolean isHugeBlocked(ItemStack stack) {
        if (stack.isEmpty() || GregPacksConfig.INSTANCE == null) return false;
        GregPacksConfig.TFCCompatConfigs cfg = GregPacksConfig.INSTANCE.TFCCompatibility;
        if (!cfg.enabled || !cfg.blockHugeItems) return false;
        return isTFCLoaded() && TFCItemSize.isHuge(stack);
    }

    // Feeding
    public static boolean feedingActive(Player player) {
        if (!GregPacksConfig.INSTANCE.TFCCompatibility.enabled) return false;
        return isTFCLoaded() && TFCFeeding.usesTFCFood(player);
    }

    public static boolean lunchBoxFeedingActive() {
        GregPacksConfig.TFCCompatConfigs cfg = GregPacksConfig.INSTANCE.TFCCompatibility;
        return cfg.enabled && cfg.lunchBoxFeeding && isTFCLoaded() && isLunchBoxLoaded();
    }

    public static boolean isEdible(Player player, ItemStack stack) {
        return TFCFeeding.isEdible(player, stack);
    }

    public static void eat(Player player, ItemStack single) {
        TFCFeeding.eat(player, single);
    }
}
