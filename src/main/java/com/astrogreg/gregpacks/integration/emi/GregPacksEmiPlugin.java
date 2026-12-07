package com.astrogreg.gregpacks.integration.emi;

import net.minecraft.world.item.ItemStack;

import com.astrogreg.gregpacks.common.data.config.DisabledModules;
import com.astrogreg.gregpacks.common.data.inventory.GregPacksMenus;
import dev.emi.emi.api.EmiEntrypoint;
import dev.emi.emi.api.EmiPlugin;
import dev.emi.emi.api.EmiRegistry;

@EmiEntrypoint
public class GregPacksEmiPlugin implements EmiPlugin {

    @Override
    public void register(EmiRegistry registry) {
        registry.addRecipeHandler(GregPacksMenus.OMNIPACK_MENU.get(), new CraftingRecipeHandler());

        // Hides modules listed in the "disabledModules" config. Their recipes are never registered.
        registry.removeEmiStacks(stack -> {
            ItemStack item = stack.getItemStack();
            return !item.isEmpty() && DisabledModules.isDisabled(item.getItem());
        });
    }
}
