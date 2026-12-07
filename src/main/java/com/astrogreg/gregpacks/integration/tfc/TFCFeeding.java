package com.astrogreg.gregpacks.integration.tfc;

import net.dries007.tfc.common.capabilities.food.FoodCapability;
import net.dries007.tfc.common.capabilities.food.IFood;
import net.dries007.tfc.common.capabilities.food.TFCFoodData;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import com.astrogreg.gregpacks.common.data.config.GregPacksConfig;

final class TFCFeeding {

    private TFCFeeding() {}

    static boolean usesTFCFood(Player player) {
        return player.getFoodData() instanceof TFCFoodData;
    }

    static boolean isEdible(Player player, ItemStack stack) {
        IFood food = FoodCapability.get(stack);
        if (food == null) return false;

        GregPacksConfig.TFCCompatConfigs cfg = GregPacksConfig.INSTANCE.TFCCompatibility;
        boolean rotten = food.isRotten();
        if (rotten) return cfg.eatRottenFood;

        if (cfg.avoidWastingFood) {
            int missing = TFCFoodData.MAX_HUNGER - player.getFoodData().getFoodLevel();
            if (food.getData().hunger() > missing) return false;
        }
        return true;
    }

    static void eat(Player player, ItemStack single) {
        IFood food = FoodCapability.get(single);
        if (food == null) return;
        if (player.getFoodData() instanceof TFCFoodData data) data.eat(food);
    }
}
