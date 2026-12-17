package com.astrogreg.gregpacks.integration.emi;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

import com.astrogreg.gregpacks.common.data.util.helpers.PackTopUpHelper;
import com.astrogreg.gregpacks.common.data.util.helpers.WornPackHelper;
import com.astrogreg.gregpacks.network.GregPacksNetwork;
import com.astrogreg.gregpacks.network.inventory.CPacketPackFill;
import dev.emi.emi.api.recipe.EmiPlayerInventory;
import dev.emi.emi.api.recipe.EmiRecipe;
import dev.emi.emi.api.recipe.VanillaEmiRecipeCategories;
import dev.emi.emi.api.recipe.handler.EmiCraftContext;
import dev.emi.emi.api.recipe.handler.EmiRecipeHandler;
import dev.emi.emi.api.recipe.handler.StandardRecipeHandler;
import dev.emi.emi.api.stack.EmiIngredient;
import dev.emi.emi.api.stack.EmiStack;
import dev.emi.emi.api.widget.Widget;

import java.util.ArrayList;
import java.util.List;

// sits in front of AE2's own handler
public class PackFillHandler<T extends AbstractContainerMenu> implements EmiRecipeHandler<T> {

    private final MenuType<T> type;

    public PackFillHandler(MenuType<T> type) {
        this.type = type;
    }

    @SuppressWarnings("unchecked")
    private StandardRecipeHandler<T> delegate() {
        for (Object handler : GregPacksEmiPlugin.handlersFor(type)) {
            if (handler != this && handler instanceof StandardRecipeHandler<?> standard) {
                return (StandardRecipeHandler<T>) standard;
            }
        }
        return null;
    }

    private static List<ItemStack> packStacks() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return List.of();
        ItemStack worn = WornPackHelper.find(mc.player);
        return worn.isEmpty() ? List.of() : PackTopUpHelper.readPackStacks(worn);
    }

    private static boolean packHasAny(EmiRecipe recipe) {
        List<ItemStack> stacks = packStacks();
        for (EmiIngredient ingredient : recipe.getInputs()) {
            for (EmiStack wanted : ingredient.getEmiStacks()) {
                ItemStack item = wanted.getItemStack();
                if (item.isEmpty()) continue;
                for (ItemStack s : stacks) {
                    if (s.is(item.getItem())) return true;
                }
            }
        }
        return false;
    }

    @Override
    public boolean supportsRecipe(EmiRecipe recipe) {
        if (recipe.getCategory() != VanillaEmiRecipeCategories.CRAFTING) return false;
        StandardRecipeHandler<T> delegate = delegate();
        return delegate != null && delegate.supportsRecipe(recipe);
    }

    @Override
    public boolean alwaysDisplaySupport(EmiRecipe recipe) {
        StandardRecipeHandler<T> delegate = delegate();
        return delegate != null && delegate.alwaysDisplaySupport(recipe);
    }

    @Override
    public EmiPlayerInventory getInventory(AbstractContainerScreen<T> screen) {
        StandardRecipeHandler<T> delegate = delegate();
        if (delegate == null) return new EmiPlayerInventory(new ArrayList<>());
        EmiPlayerInventory base = delegate.getInventory(screen);
        List<ItemStack> pack = packStacks();
        if (pack.isEmpty()) return base;

        for (ItemStack s : pack) {
            EmiStack stack = EmiStack.of(s);
            base.inventory.merge(stack, stack, (a, b) -> a.setAmount(a.getAmount() + b.getAmount()));
        }
        return base;
    }

    @Override
    public boolean canCraft(EmiRecipe recipe, EmiCraftContext<T> context) {
        StandardRecipeHandler<T> delegate = delegate();
        if (delegate == null) return false;
        return delegate.canCraft(recipe, context) ||
                (context.getType() == EmiCraftContext.Type.FILL_BUTTON && packHasAny(recipe));
    }

    @Override
    public boolean craft(EmiRecipe recipe, EmiCraftContext<T> context) {
        StandardRecipeHandler<T> delegate = delegate();
        if (delegate == null) return false;

        ResourceLocation id = recipe.getBackingRecipe() != null ? recipe.getBackingRecipe().getId() : recipe.getId();
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null && !WornPackHelper.find(mc.player).isEmpty()) {
            CraftingRecipeHandler.sendBeltReturn(recipe, context.getScreenHandler().containerId);
        }
        boolean filled = delegate.craft(recipe, context);
        if (id == null || !packHasAny(recipe)) return filled;

        T menu = context.getScreenHandler();
        List<Slot> grid = delegate.getCraftingSlots(menu);
        if (grid.size() != 9) return filled;
        int[] slots = new int[9];
        for (int i = 0; i < 9; i++) slots[i] = grid.get(i).index;

        if (!filled) Minecraft.getInstance().setScreen(context.getScreen());
        GregPacksNetwork.CHANNEL.sendToServer(new CPacketPackFill(menu.containerId, id, slots));
        return true;
    }

    @Override
    public List<ClientTooltipComponent> getTooltip(EmiRecipe recipe, EmiCraftContext<T> context) {
        StandardRecipeHandler<T> delegate = delegate();
        return delegate == null ? List.of() : delegate.getTooltip(recipe, context);
    }

    @Override
    public void render(EmiRecipe recipe, EmiCraftContext<T> context, List<Widget> widgets, GuiGraphics draw) {
        StandardRecipeHandler<T> delegate = delegate();
        if (delegate != null) delegate.render(recipe, context, widgets, draw);
    }
}
