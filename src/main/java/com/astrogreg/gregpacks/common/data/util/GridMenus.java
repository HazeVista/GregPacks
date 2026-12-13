package com.astrogreg.gregpacks.common.data.util;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.List;

// Other mods' crafting menus, matched by id so there is no compile dependency on them
public final class GridMenus {

    public static final ResourceLocation STATION = new ResourceLocation("craftingstation", "crafting_station");

    public static final List<ResourceLocation> AE2 = List.of(
            new ResourceLocation("ae2", "craftingterm"),
            new ResourceLocation("ae2", "wirelesscraftingterm"),
            new ResourceLocation("ae2", "wireless_crafting_terminal"));

    private GridMenus() {}

    public static boolean isStation(AbstractContainerMenu menu) {
        return STATION.equals(idOf(menu));
    }

    public static boolean isAe2(AbstractContainerMenu menu) {
        ResourceLocation id = idOf(menu);
        return id != null && AE2.contains(id);
    }

    private static ResourceLocation idOf(AbstractContainerMenu menu) {
        try {
            return ForgeRegistries.MENU_TYPES.getKey(menu.getType());
        } catch (UnsupportedOperationException e) {
            // the player's own inventory menu has no type
            return null;
        }
    }
}
