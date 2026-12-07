package com.astrogreg.gregpacks.integration.jei;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.ForgeRegistries;

import com.astrogreg.gregpacks.GregPacks;
import com.astrogreg.gregpacks.common.data.config.DisabledModules;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.registration.IRecipeTransferRegistration;
import mezz.jei.api.runtime.IJeiRuntime;

import java.util.ArrayList;
import java.util.List;

@JeiPlugin
public class GregPacksJeiPlugin implements IModPlugin {

    @Override
    public ResourceLocation getPluginUid() {
        return GregPacks.id("jei_plugin");
    }

    @Override
    public void registerRecipeTransferHandlers(IRecipeTransferRegistration registration) {
        registration.addRecipeTransferHandler(new CraftingTransferInfo());
    }

    // hides the modules listed in disabledModules config
    @Override
    public void onRuntimeAvailable(IJeiRuntime runtime) {
        List<ItemStack> hidden = new ArrayList<>();
        for (Item item : ForgeRegistries.ITEMS) {
            if (DisabledModules.isDisabled(item)) hidden.add(new ItemStack(item));
        }
        if (!hidden.isEmpty()) {
            runtime.getIngredientManager().removeIngredientsAtRuntime(VanillaTypes.ITEM_STACK, hidden);
        }
    }
}
