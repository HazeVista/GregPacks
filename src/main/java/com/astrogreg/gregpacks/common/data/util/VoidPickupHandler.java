package com.astrogreg.gregpacks.common.data.util;

import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.TagsUpdatedEvent;
import net.minecraftforge.event.entity.player.EntityItemPickupEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import com.astrogreg.gregpacks.GregPacks;
import com.astrogreg.gregpacks.common.data.config.helpers.VoidConfigHelper;
import com.astrogreg.gregpacks.common.data.inventory.OmniPackInventory;
import com.astrogreg.gregpacks.common.data.item.OmniPackTier;
import com.astrogreg.gregpacks.common.data.upgrade.UpgradeEffects;
import com.astrogreg.gregpacks.common.data.util.helpers.WornPackHelper;

@Mod.EventBusSubscriber(modid = GregPacks.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public class VoidPickupHandler {

    @SubscribeEvent
    public static void onTagsUpdated(TagsUpdatedEvent event) {
        VoidConfigHelper.clearMatchCache();
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onPickup(EntityItemPickupEvent event) {
        Player player = event.getEntity();
        if (player.level().isClientSide) return;

        ItemEntity entity = event.getItem();
        if (entity.hasPickUpDelay()) return;

        ItemStack stack = entity.getItem();
        if (stack.isEmpty()) return;
        if (WornPackHelper.getTier(stack) != null) return; // never void packs

        ItemStack pack = WornPackHelper.find(player);
        if (pack.isEmpty()) return;
        OmniPackTier tier = WornPackHelper.getTier(pack);
        if (tier == null) return;

        UpgradeEffects effects = new UpgradeEffects(tier,
                OmniPackInventory.fromUpgradeItem(pack, tier.defaultMaxUpgrades));
        if (!effects.hasVoid) return;

        if (VoidConfigHelper.voidFilter(effects.voidModule, effects.voidSlots, effects.voidRules,
                effects.hasVoidInverse).test(stack)) {
            event.setCanceled(true);
            entity.discard();
        }
    }
}
