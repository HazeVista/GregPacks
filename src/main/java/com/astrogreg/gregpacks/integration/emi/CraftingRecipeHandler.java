package com.astrogreg.gregpacks.integration.emi;

import com.gregtechceu.gtceu.api.item.tool.GTToolType;
import com.gregtechceu.gtceu.api.item.tool.ToolHelper;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

import com.astrogreg.gregpacks.common.data.inventory.OmniPackMenu;
import com.astrogreg.gregpacks.common.data.util.helpers.CraftingToolHelper;
import com.astrogreg.gregpacks.common.data.util.helpers.ToolbeltHelper;
import com.astrogreg.gregpacks.network.GregPacksNetwork;
import com.astrogreg.gregpacks.network.toolbelt.CPacketBeltReturn;
import dev.emi.emi.api.recipe.EmiRecipe;
import dev.emi.emi.api.recipe.VanillaEmiRecipeCategories;
import dev.emi.emi.api.recipe.handler.EmiCraftContext;
import dev.emi.emi.api.recipe.handler.StandardRecipeHandler;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class CraftingRecipeHandler implements StandardRecipeHandler<OmniPackMenu> {

    @Override
    public boolean supportsRecipe(EmiRecipe recipe) {
        return recipe.getCategory() == VanillaEmiRecipeCategories.CRAFTING;
    }

    @Override
    public List<Slot> getInputSources(OmniPackMenu menu) {
        int playerStart = menu.getPackSlots() + menu.getMaxUpgrades();
        List<Slot> slots = new ArrayList<>();
        for (int i = 0; i < 36; i++) slots.add(menu.slots.get(playerStart + i));
        for (int i = 0; i < menu.getPackSlots(); i++) slots.add(menu.slots.get(i));

        // toolbelt slots count as a source for crafting tools only
        int beltStart = menu.getToolbeltSlotStart();
        if (beltStart >= 0 && menu.hasToolbelt()) {
            for (Slot slot : getCraftingSlots(menu)) {
                if (CraftingToolHelper.isCraftingTool(slot.getItem())) slots.add(slot);
            }
            Set<GTToolType> available = usableTypes(slots);
            for (int i = 0; i < ToolbeltHelper.SLOTS; i++) {
                Slot slot = menu.slots.get(beltStart + i);
                ItemStack stack = slot.getItem();
                if (CraftingToolHelper.isCraftingTool(stack) &&
                        !available.containsAll(ToolHelper.getCraftingToolTypes(stack))) {
                    slots.add(slot);
                }
            }
        }
        return slots;
    }

    private static Set<GTToolType> usableTypes(List<Slot> slots) {
        Set<GTToolType> types = new HashSet<>();
        for (Slot slot : slots) {
            ItemStack stack = slot.getItem();
            if (CraftingToolHelper.isCraftingTool(stack) && ToolHelper.canUse(stack)) {
                types.addAll(ToolHelper.getCraftingToolTypes(stack));
            }
        }
        return types;
    }

    @Override
    public boolean craft(EmiRecipe recipe, EmiCraftContext<OmniPackMenu> context) {
        OmniPackMenu menu = context.getScreenHandler();
        if (menu.hasToolbelt()) sendBeltReturn(recipe, menu.containerId);
        return StandardRecipeHandler.super.craft(recipe, context);
    }

    // must be sent before the fill so the server returns tools before the grid is cleared
    static void sendBeltReturn(EmiRecipe recipe, int containerId) {
        ResourceLocation id = recipe.getBackingRecipe() != null ? recipe.getBackingRecipe().getId() : recipe.getId();
        if (id != null) GregPacksNetwork.CHANNEL.sendToServer(new CPacketBeltReturn(containerId, id));
    }

    @Override
    public List<Slot> getCraftingSlots(OmniPackMenu menu) {
        int gridStart = menu.getCraftingGridStart();
        List<Slot> slots = new ArrayList<>(9);
        if (gridStart < 0) return slots;
        for (int i = 0; i < 9; i++) slots.add(menu.slots.get(gridStart + i));
        return slots;
    }
}
