package com.astrogreg.gregpacks.common.data.tag;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import com.astrogreg.gregpacks.GregPacks;
import com.astrogreg.gregpacks.common.data.item.OmniPackItem;
import com.astrogreg.gregpacks.common.registry.OmniPackBlockItem;
import com.astrogreg.gregpacks.integration.tfc.TFCCompat;

public final class PackTags {

    public static final TagKey<Item> CURIOS_BACK = TagKey.create(Registries.ITEM,
            new ResourceLocation("curios", "back"));

    public static final TagKey<Item> TOOLBELT_ALLOWED = TagKey.create(Registries.ITEM,
            new ResourceLocation(GregPacks.MOD_ID, "toolbelt_allowed"));

    public static final TagKey<Item> BACKPACK_NOT_ALLOWED = TagKey.create(Registries.ITEM,
            new ResourceLocation(GregPacks.MOD_ID, "backpack_not_allowed"));

    public static boolean isOwnPack(ItemStack stack) {
        Item item = stack.getItem();
        return item instanceof OmniPackItem || item instanceof OmniPackBlockItem;
    }

    public static boolean isPackBlocked(ItemStack stack) {
        return isOwnPack(stack) || stack.is(BACKPACK_NOT_ALLOWED);
    }

    public static boolean isPackBlocked(ItemStack stack, boolean oversizeAllowed) {
        return isPackBlocked(stack) || (!oversizeAllowed && TFCCompat.isHugeBlocked(stack));
    }

    private PackTags() {}
}
