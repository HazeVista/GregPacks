package com.astrogreg.gregpacks.integration.emi;

import net.minecraft.client.renderer.Rect2i;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ItemStack;

import com.astrogreg.gregpacks.common.data.config.DisabledModules;
import com.astrogreg.gregpacks.common.data.inventory.GregPacksMenus;
import com.astrogreg.gregpacks.common.data.inventory.OmniPackScreen;
import com.astrogreg.gregpacks.common.registry.GregPacksBlocks;
import dev.emi.emi.api.EmiEntrypoint;
import dev.emi.emi.api.EmiPlugin;
import dev.emi.emi.api.EmiRegistry;
import dev.emi.emi.api.widget.Bounds;

@EmiEntrypoint
public class GregPacksEmiPlugin implements EmiPlugin {

    @Override
    public void register(EmiRegistry registry) {
        registry.addRecipeHandler(GregPacksMenus.OMNIPACK_MENU.get(), new CraftingRecipeHandler());

        // In-world crafting table fill that can pull from the worn pack
        registry.addRecipeHandler(MenuType.CRAFTING, new PackCraftingMenuHandler());

        // keep EMI panels off the OmniPack UI
        registry.addExclusionArea(OmniPackScreen.class, (screen, consumer) -> {
            for (Rect2i area : screen.getExclusionAreas()) {
                consumer.accept(new Bounds(area.getX(), area.getY(), area.getWidth(), area.getHeight()));
            }
        });

        // Hides modules listed in the "disabledModules" config
        registry.removeEmiStacks(stack -> {
            ItemStack item = stack.getItemStack();
            if (item.isEmpty()) return false;
            return DisabledModules.isDisabled(item.getItem()) || GregPacksBlocks.isPrimitiveHidden(item.getItem());
        });
    }
}
