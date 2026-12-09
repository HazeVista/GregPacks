package com.astrogreg.gregpacks.common.data.util;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;

import com.astrogreg.gregpacks.GregPacks;

import javax.swing.text.html.HTML;

public final class PackTags {

    public static final TagKey<Item> CURIOS_BACK = TagKey.create(Registries.ITEM,
            new ResourceLocation("curios", "back"));

    public static final TagKey<Item> TOOLBELT_ALLOWED = TagKey.create(Registries.ITEM,
            new ResourceLocation(GregPacks.MOD_ID, "toolbelt_allowed"));

    public static final TagKey<Item> BACKPACK_NOT_ALLOWED = TagKey.create(Registries.ITEM,
            new ResourceLocation(GregPacks.MOD_ID, "backpack_not_allowed"));

    private PackTags() {}
}
