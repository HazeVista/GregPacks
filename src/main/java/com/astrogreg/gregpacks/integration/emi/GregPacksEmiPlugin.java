package com.astrogreg.gregpacks.integration.emi;

import net.minecraft.client.renderer.Rect2i;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.ForgeRegistries;

import com.astrogreg.gregpacks.common.data.config.DisabledModules;
import com.astrogreg.gregpacks.common.data.inventory.OmniPackScreen;
import com.astrogreg.gregpacks.common.data.util.GridMenus;
import com.astrogreg.gregpacks.common.data.block.GregPacksBlocks;
import com.astrogreg.gregpacks.common.registry.GregPacksMenus;
import com.mojang.logging.LogUtils;
import dev.emi.emi.api.EmiEntrypoint;
import dev.emi.emi.api.EmiPlugin;
import dev.emi.emi.api.EmiRegistry;
import dev.emi.emi.api.recipe.handler.EmiRecipeHandler;
import dev.emi.emi.api.widget.Bounds;
import org.slf4j.Logger;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@EmiEntrypoint
public class GregPacksEmiPlugin implements EmiPlugin {

    private static final Logger LOGGER = LogUtils.getLogger();

    @Override
    public void register(EmiRegistry registry) {
        registry.addRecipeHandler(GregPacksMenus.OMNIPACK_MENU.get(), new CraftingRecipeHandler());

        // In world vanilla crafting table fill that can pull from worn packs
        PackCraftingMenuHandler<net.minecraft.world.inventory.CraftingMenu> tableHandler = new PackCraftingMenuHandler<>();
        registry.addRecipeHandler(MenuType.CRAFTING, tableHandler);
        moveToFront(MenuType.CRAFTING, tableHandler);

        // crafting menus from other mods
        MenuType<AbstractContainerMenu> station = menuType(GridMenus.STATION);
        if (station != null) {
            PackCraftingMenuHandler<AbstractContainerMenu> handler = new PackCraftingMenuHandler<>();
            registry.addRecipeHandler(station, handler);
            moveToFront(station, handler);
        }
        for (ResourceLocation id : GridMenus.AE2) {
            MenuType<AbstractContainerMenu> terminal = menuType(id);
            if (terminal == null) continue;
            PackFillHandler<AbstractContainerMenu> handler = new PackFillHandler<>(terminal);
            registry.addRecipeHandler(terminal, handler);
            moveToFront(terminal, handler);
        }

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
    private static MenuType<AbstractContainerMenu> menuType(ResourceLocation id) {
        if (!ForgeRegistries.MENU_TYPES.containsKey(id)) return null;
        return (MenuType<AbstractContainerMenu>) ForgeRegistries.MENU_TYPES.getValue(id);
    }

    // EMI's live handler list for a menu type, empty if it can't be read
    @SuppressWarnings("unchecked")
    static List<Object> handlersFor(MenuType<?> type) {
        try {
            Class<?> filler = Class.forName("dev.emi.emi.registry.EmiRecipeFiller");
            Field field = filler.getField("handlers");
            Map<Object, List<Object>> handlers = (Map<Object, List<Object>>) field.get(null);
            List<Object> list = handlers.get(type);
            return list == null ? new ArrayList<>() : list;
        } catch (ReflectiveOperationException | RuntimeException e) {
            LOGGER.warn("Could not read EMI's recipe handlers; the worn pack may not be used in other crafting " +
                    "menus ({})", e.toString());
            return new ArrayList<>();
        }
    }

    private static void moveToFront(MenuType<?> type, EmiRecipeHandler<?> handler) {
        List<Object> list = handlersFor(type);
        if (list.remove(handler)) list.add(0, handler);
    }
}
