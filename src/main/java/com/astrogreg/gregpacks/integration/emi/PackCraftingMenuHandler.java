package com.astrogreg.gregpacks.integration.emi;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.ForgeRegistries;

import com.astrogreg.gregpacks.client.PackTopUpClient;
import com.astrogreg.gregpacks.common.data.util.helpers.PackTopUpHelper;
import com.astrogreg.gregpacks.common.data.util.helpers.WornPackHelper;
import com.astrogreg.gregpacks.network.GregPacksNetwork;
import com.astrogreg.gregpacks.network.inventory.CPacketPackTopUp;
import dev.emi.emi.api.recipe.EmiPlayerInventory;
import dev.emi.emi.api.recipe.EmiRecipe;
import dev.emi.emi.api.recipe.VanillaEmiRecipeCategories;
import dev.emi.emi.api.recipe.handler.EmiCraftContext;
import dev.emi.emi.api.recipe.handler.StandardRecipeHandler;
import dev.emi.emi.api.stack.EmiIngredient;
import dev.emi.emi.api.stack.EmiStack;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

// this class checks the backpack to see if it has valid items for crafting while its closed
public class PackCraftingMenuHandler<T extends AbstractContainerMenu> implements StandardRecipeHandler<T> {

    private static final int GRID_START = 1;
    private static final int GRID_END = 10;

    @Override
    public boolean supportsRecipe(EmiRecipe recipe) {
        return recipe.getCategory() == VanillaEmiRecipeCategories.CRAFTING && recipe.supportsRecipeTree();
    }

    @Override
    public List<Slot> getInputSources(T menu) {
        return new ArrayList<>(menu.slots.subList(GRID_START, menu.slots.size()));
    }

    @Override
    public List<Slot> getCraftingSlots(T menu) {
        return new ArrayList<>(menu.slots.subList(GRID_START, GRID_END));
    }

    @Override
    public @Nullable Slot getOutputSlot(T menu) {
        return menu.slots.get(0);
    }

    @Override
    public EmiPlayerInventory getInventory(AbstractContainerScreen<T> screen) {
        List<EmiStack> stacks = new ArrayList<>();
        for (Slot slot : getInputSources(screen.getMenu())) stacks.add(EmiStack.of(slot.getItem()));
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null) {
            ItemStack worn = WornPackHelper.find(mc.player);
            if (!worn.isEmpty()) {
                for (ItemStack s : PackTopUpHelper.readPackStacks(worn)) stacks.add(EmiStack.of(s));
            }
        }
        return new EmiPlayerInventory(stacks);
    }

    @Override
    public boolean craft(EmiRecipe recipe, EmiCraftContext<T> context) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return fill(recipe, context);
        if (PackTopUpClient.isPending()) return true;

        ItemStack worn = WornPackHelper.find(mc.player);
        if (worn.isEmpty()) return fill(recipe, context);
        T menu = context.getScreenHandler();
        CraftingRecipeHandler.sendBeltReturn(recipe, menu.containerId);
        List<ItemStack> packStacks = PackTopUpHelper.readPackStacks(worn);
        if (packStacks.isEmpty()) return fill(recipe, context);

        List<PackTopUpHelper.Request> requests = buildRequests(recipe, context.getAmount(), menu, packStacks);
        if (requests.isEmpty()) return fill(recipe, context);

        mc.setScreen(context.getScreen());
        PackTopUpClient.begin(menu.containerId, () -> {
            if (mc.screen == context.getScreen() && mc.player != null && mc.player.containerMenu == menu) {
                fill(recipe, context);
            }
        });
        GregPacksNetwork.CHANNEL.sendToServer(new CPacketPackTopUp(menu.containerId, requests));
        return true;
    }

    private boolean fill(EmiRecipe recipe, EmiCraftContext<T> context) {
        return StandardRecipeHandler.super.craft(recipe, context);
    }

    private static final class Group {

        final Set<Item> items;
        long need;

        Group(Set<Item> items) {
            this.items = items;
        }
    }

    private static List<PackTopUpHelper.Request> buildRequests(EmiRecipe recipe, int amount, AbstractContainerMenu menu,
                                                               List<ItemStack> packStacks) {
        Map<String, Group> groups = new LinkedHashMap<>();
        for (EmiIngredient ing : recipe.getInputs()) {
            if (ing.isEmpty()) continue;
            Set<Item> items = ing.getEmiStacks().stream()
                    .map(EmiStack::getItemStack)
                    .filter(s -> !s.isEmpty())
                    .map(ItemStack::getItem)
                    .collect(Collectors.toSet());
            if (items.isEmpty()) continue;
            String key = items.stream().map(i -> String.valueOf(ForgeRegistries.ITEMS.getKey(i))).sorted()
                    .collect(Collectors.joining(","));
            groups.computeIfAbsent(key, k -> new Group(items)).need += Math.max(1L, ing.getAmount()) * amount;
        }

        List<PackTopUpHelper.Request> out = new ArrayList<>();
        for (Group g : groups.values()) {
            long have = 0;
            for (int i = GRID_START; i < menu.slots.size(); i++) {
                ItemStack s = menu.slots.get(i).getItem();
                if (!s.isEmpty() && g.items.contains(s.getItem())) have += s.getCount();
            }
            if (have >= g.need) continue;

            List<Item> candidates = new ArrayList<>();
            for (ItemStack s : packStacks) {
                if (g.items.contains(s.getItem()) && !candidates.contains(s.getItem())) candidates.add(s.getItem());
            }
            if (candidates.isEmpty()) continue;
            if (candidates.size() > PackTopUpHelper.MAX_CANDIDATES) {
                candidates = new ArrayList<>(candidates.subList(0, PackTopUpHelper.MAX_CANDIDATES));
            }
            out.add(new PackTopUpHelper.Request(candidates, (int) Math.min(g.need, PackTopUpHelper.MAX_NEED)));
            if (out.size() >= PackTopUpHelper.MAX_REQUESTS) break;
        }
        return out;
    }
}
