package com.astrogreg.gregpacks.integration.emi;

import com.astrogreg.gregpacks.common.registry.GregPacksMenus;
import com.mojang.logging.LogUtils;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ItemStack;

import com.astrogreg.gregpacks.common.data.config.DisabledModules;
import com.astrogreg.gregpacks.common.data.inventory.OmniPackScreen;
import com.astrogreg.gregpacks.common.registry.GregPacksBlocks;
import dev.emi.emi.api.EmiEntrypoint;
import dev.emi.emi.api.EmiPlugin;
import dev.emi.emi.api.EmiRegistry;
import dev.emi.emi.api.recipe.handler.EmiRecipeHandler;
import dev.emi.emi.api.widget.Bounds;
import org.slf4j.Logger;

import java.lang.reflect.Field;
import java.util.List;
import java.util.Map;

@EmiEntrypoint
public class GregPacksEmiPlugin implements EmiPlugin {

    private static final Logger LOGGER = LogUtils.getLogger();

    @Override
    public void register(EmiRegistry registry) {
        registry.addRecipeHandler(GregPacksMenus.OMNIPACK_MENU.get(), new CraftingRecipeHandler());

        // In world crafting table fill that can pull from worn packs
        PackCraftingMenuHandler tableHandler = new PackCraftingMenuHandler();
        registry.addRecipeHandler(MenuType.CRAFTING, tableHandler);
        moveToFront(MenuType.CRAFTING, tableHandler);

        // Exclusion zones to keep EMI off the UI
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

    @SuppressWarnings("unchecked")
    private static void moveToFront(MenuType<?> type, EmiRecipeHandler<?> handler) {
        try {
            Class<?> filler = Class.forName("dev.emi.emi.registry.EmiRecipeFiller");
            Field field = filler.getField("handlers");
            Map<Object, List<Object>> handlers = (Map<Object, List<Object>>) field.get(null);
            List<Object> list = handlers.get(type);
            if (list == null) return;

            Object ours = null;
            for (Object h : list) {
                if (h instanceof PackCraftingMenuHandler) ours = h;
            }
            if (ours != null) {
                list.remove(ours);
                list.add(0, ours);
            }
        } catch (ReflectiveOperationException | RuntimeException e) {
            LOGGER.warn("Could not put the pack crafting table handler first in EMI; the vanilla crafting table " +
                    "will not use the worn pack ({})", e.toString());
        }
    }
}