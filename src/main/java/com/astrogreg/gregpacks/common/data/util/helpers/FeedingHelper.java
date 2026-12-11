package com.astrogreg.gregpacks.common.data.util.helpers;

import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import com.astrogreg.gregpacks.common.data.config.GregPacksConfig;
import com.astrogreg.gregpacks.common.data.config.helpers.FeedingConfigHelper;
import com.astrogreg.gregpacks.common.data.inventory.OmniPackInventory;
import com.astrogreg.gregpacks.common.data.upgrade.UpgradeEffects;
import com.astrogreg.gregpacks.integration.tfc.LunchBoxAccess;
import com.astrogreg.gregpacks.integration.tfc.TFCCompat;
import com.mojang.datafixers.util.Pair;

import java.util.function.Predicate;

public final class FeedingHelper {

    private FeedingHelper() {}

    public static int interval() {
        return Math.max(1, Math.min(200, GregPacksConfig.INSTANCE.ModuleValues.feedingModuleInterval));
    }

    private static int threshold() {
        return Math.max(1, Math.min(20, GregPacksConfig.INSTANCE.ModuleValues.feedingModuleHungerThreshold));
    }

    public static boolean needsFood(Player player) {
        return player.getFoodData().getFoodLevel() < threshold();
    }

    public static boolean feed(Player player, UpgradeEffects effects, OmniPackInventory packInv) {
        if (!needsFood(player)) return false;

        boolean tfc = TFCCompat.feedingActive(player);
        Item priority = FeedingConfigHelper.priorityItemOf(effects.feedingModule);
        if (priority != null && tryFeed(player, packInv, tfc, s -> s.getItem() == priority)) return true;
        return tryFeed(player, packInv, tfc, s -> true);
    }

    private static boolean tryFeed(Player player, OmniPackInventory packInv, boolean tfc,
                                   Predicate<ItemStack> filter) {
        if (!tfc) return feedLoose(player, packInv, false, filter);

        boolean boxes = TFCCompat.lunchBoxFeedingActive();
        if (boxes && GregPacksConfig.INSTANCE.TFCCompatibility.lunchBoxFoodFirst) {
            if (feedFromBoxes(player, packInv, filter)) return true;
            return feedLoose(player, packInv, true, filter);
        }
        if (feedLoose(player, packInv, true, filter)) return true;
        return boxes && feedFromBoxes(player, packInv, filter);
    }

    private static boolean feedLoose(Player player, OmniPackInventory packInv, boolean tfc,
                                     Predicate<ItemStack> filter) {
        for (int i = 0; i < packInv.getContainerSize(); i++) {
            ItemStack food = packInv.getItem(i);
            if (food.isEmpty() || !filter.test(food)) continue;

            if (tfc) {
                if (!TFCCompat.isEdible(player, food)) continue;
                ItemStack single = food.copy();
                single.setCount(1);
                eatTFC(player, single);
            } else {
                FoodProperties props = food.getItem().getFoodProperties(food, player);
                if (props == null) continue;
                player.getFoodData().eat(food.getItem(), food);
                foodEffects(player, props);
            }

            food.shrink(1);
            if (food.isEmpty()) packInv.setItem(i, ItemStack.EMPTY);
            return true;
        }
        return false;
    }

    // covers lunchboxes in the player's pack and inventory
    private static boolean feedFromBoxes(Player player, OmniPackInventory packInv, Predicate<ItemStack> filter) {
        for (int i = 0; i < packInv.getContainerSize(); i++) {
            if (eatFromBox(player, packInv.getItem(i), filter)) return true;
        }
        if (!GregPacksConfig.INSTANCE.TFCCompatibility.lunchBoxesInInventory) return false;

        Inventory inv = player.getInventory();
        for (ItemStack stack : inv.items) {
            if (eatFromBox(player, stack, filter)) return true;
        }
        for (ItemStack stack : inv.offhand) {
            if (eatFromBox(player, stack, filter)) return true;
        }
        return false;
    }

    private static boolean eatFromBox(Player player, ItemStack box, Predicate<ItemStack> filter) {
        if (!LunchBoxAccess.isLunchBox(box)) return false;
        return LunchBoxAccess.consumeOne(box,
                s -> filter.test(s) && TFCCompat.isEdible(player, s),
                s -> eatTFC(player, s));
    }

    private static void foodEffects(Player player, FoodProperties props) {
        if (player.level().isClientSide) return;
        for (Pair<MobEffectInstance, Float> pair : props.getEffects()) {
            if (pair.getFirst() != null && player.getRandom().nextFloat() < pair.getSecond()) {
                player.addEffect(new MobEffectInstance(pair.getFirst()));
            }
        }
    }

    // makes sure containers like bowls get handed back
    private static void eatTFC(Player player, ItemStack single) {
        TFCCompat.eat(player, single);

        Item item = single.getItem();
        if (!item.hasCraftingRemainingItem(single)) return;
        ItemStack remainder = item.getCraftingRemainingItem(single);
        if (!remainder.isEmpty()) player.getInventory().placeItemBackInInventory(remainder);
    }
}
