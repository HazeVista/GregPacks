package com.astrogreg.gregpacks.integration.jei;

import net.minecraft.client.renderer.Rect2i;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.ForgeRegistries;

import com.astrogreg.gregpacks.GregPacks;
import com.astrogreg.gregpacks.common.data.config.DisabledModules;
import com.astrogreg.gregpacks.common.data.inventory.OmniPackScreen;
import com.astrogreg.gregpacks.common.data.block.GregPacksBlocks;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.gui.handlers.IGuiContainerHandler;
import mezz.jei.api.registration.IGuiHandlerRegistration;
import mezz.jei.api.registration.IRecipeTransferRegistration;
import mezz.jei.api.runtime.IJeiRuntime;

import java.util.ArrayList;
import java.util.List;

@JeiPlugin
public class GregPacksJeiPlugin implements IModPlugin {

    private static IJeiRuntime runtime;

    // true while the JEI search box has keyboard focus
    public static boolean isSearchFocused() {
        IJeiRuntime current = runtime;
        return current != null && current.getIngredientListOverlay().hasKeyboardFocus();
    }

    @Override
    public ResourceLocation getPluginUid() {
        return GregPacks.id("jei_plugin");
    }

    // Keeps JEI panels off the OmniPack UI
    @Override
    public void registerGuiHandlers(IGuiHandlerRegistration registration) {
        registration.addGuiContainerHandler(OmniPackScreen.class, new IGuiContainerHandler<OmniPackScreen>() {

            @Override
            public List<Rect2i> getGuiExtraAreas(OmniPackScreen screen) {
                return screen.getExclusionAreas();
            }
        });
    }

    @Override
    public void registerRecipeTransferHandlers(IRecipeTransferRegistration registration) {
        registration.addRecipeTransferHandler(new CraftingTransferInfo());
    }

    // hides the modules listed in disabledModules config
    @Override
    public void onRuntimeAvailable(IJeiRuntime runtime) {
        GregPacksJeiPlugin.runtime = runtime;
        List<ItemStack> hidden = new ArrayList<>();
        for (Item item : ForgeRegistries.ITEMS) {
            if (DisabledModules.isDisabled(item) || GregPacksBlocks.isPrimitiveHidden(item)) {
                hidden.add(new ItemStack(item));
            }
        }
        if (!hidden.isEmpty()) {
            runtime.getIngredientManager().removeIngredientsAtRuntime(VanillaTypes.ITEM_STACK, hidden);
        }
    }
}
