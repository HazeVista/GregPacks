package com.astrogreg.gregpacks.common.data.util.helpers;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.ShapedRecipe;

import com.astrogreg.gregpacks.common.data.inventory.OmniPackCraftingContainer;
import com.astrogreg.gregpacks.common.data.inventory.OmniPackInventory;
import com.astrogreg.gregpacks.common.data.item.OmniPackTier;
import com.astrogreg.gregpacks.common.data.upgrade.UpgradeEffects;
import com.astrogreg.gregpacks.common.data.util.BeltReturnHandler;
import com.astrogreg.gregpacks.common.data.util.GridMenus;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public final class PackTopUpHelper {

    public static final int MAX_REQUESTS = 9;
    public static final int MAX_CANDIDATES = 256;
    public static final int MAX_NEED = 576;

    public record Request(List<Item> items, int need) {}

    private static final int[] STATION_GRID = { 1, 2, 3, 4, 5, 6, 7, 8, 9 };

    private PackTopUpHelper() {}

    public static List<ItemStack> readPackStacks(ItemStack worn) {
        List<ItemStack> out = new ArrayList<>();
        OmniPackTier tier = WornPackHelper.getTier(worn);
        if (tier == null) return out;
        OmniPackInventory upgrades = OmniPackInventory.fromUpgradeItem(worn, tier.defaultMaxUpgrades);
        UpgradeEffects fx = new UpgradeEffects(tier, upgrades);
        collect(out, OmniPackInventory.fromItem(worn, fx.totalSlots));
        if (fx.hasCrafting) collect(out, new OmniPackCraftingContainer(worn));
        if (fx.hasToolbelt) collect(out, OmniPackInventory.fromToolbeltItem(worn, ToolbeltHelper.SLOTS));
        return out;
    }

    private static void collect(List<ItemStack> out, Container inv) {
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack s = inv.getItem(i);
            if (!s.isEmpty()) out.add(s);
        }
    }

    // moves missing ingredients from the worn pack and toolbelt into the player inventory
    public static void perform(ServerPlayer player, int syncId, List<Request> requests) {
        AbstractContainerMenu menu = player.containerMenu;
        boolean station = GridMenus.isStation(menu);
        if (!(menu instanceof CraftingMenu || station) || menu.containerId != syncId) return;
        if (requests.isEmpty() || player.isSpectator() || !player.isAlive()) return;
        if (!menu.stillValid(player)) return;

        ToolbeltHelper.WornPack worn = ToolbeltHelper.findWornPack(player);
        if (worn == null) return;

        OmniPackInventory upgrades = OmniPackInventory.fromUpgradeItem(worn.stack(), worn.tier().defaultMaxUpgrades);
        UpgradeEffects fx = new UpgradeEffects(worn.tier(), upgrades);
        OmniPackInventory inv = OmniPackInventory.fromItem(worn.stack(), fx.totalSlots);
        OmniPackCraftingContainer grid = fx.hasCrafting ? new OmniPackCraftingContainer(worn.stack()) : null;
        OmniPackInventory belt = fx.hasToolbelt ?
                OmniPackInventory.fromToolbeltItem(worn.stack(), ToolbeltHelper.SLOTS) : null;

        boolean invChanged = false;
        boolean gridChanged = false;
        boolean beltChanged = false;
        List<BeltReturnHandler.Home> fromBelt = new ArrayList<>();

        for (Request r : requests) {
            Set<Item> wanted = new HashSet<>(r.items());
            int missing = Math.max(0, Math.min(r.need(), MAX_NEED)) - count(menu, wanted);
            if (missing <= 0) continue;

            int left = pull(inv, wanted, missing, player.getInventory(), null);
            if (left < missing) invChanged = true;

            if (grid != null && left > 0) {
                int gridLeft = pull(grid, wanted, left, player.getInventory(), null);
                if (gridLeft < left) gridChanged = true;
                left = gridLeft;
            }

            if (belt != null && left > 0) {
                int beltLeft = pull(belt, wanted, left, player.getInventory(), fromBelt);
                if (beltLeft < left) beltChanged = true;
            }
        }

        if (!invChanged && !gridChanged && !beltChanged) return;
        if (invChanged) inv.saveToItem(worn.stack());
        if (gridChanged) grid.save();
        if (beltChanged) belt.saveToolbeltToItem(worn.stack());
        worn.commit().run();
        player.getInventory().setChanged();
        menu.broadcastChanges();
        BeltReturnHandler.remember(player, syncId, fromBelt, station ? STATION_GRID : new int[0]);
    }

    private static int count(AbstractContainerMenu menu, Set<Item> wanted) {
        int total = 0;
        for (int i = 1; i < menu.slots.size(); i++) {
            ItemStack s = menu.slots.get(i).getItem();
            if (!s.isEmpty() && wanted.contains(s.getItem())) total += s.getCount();
        }
        return total;
    }

    // runs after AE2 has filled its grid from the network and inventory, so the pack is always last
    public static void fillGrid(ServerPlayer player, int syncId, ResourceLocation recipeId, int[] gridSlots) {
        AbstractContainerMenu menu = player.containerMenu;
        if (!GridMenus.isAe2(menu) || menu.containerId != syncId) return;
        if (player.isSpectator() || !player.isAlive()) return;
        if (!menu.stillValid(player) || !isCraftingGrid(menu, gridSlots)) return;
        if (!(player.level().getRecipeManager().byKey(recipeId).orElse(null) instanceof CraftingRecipe recipe)) return;

        ToolbeltHelper.WornPack worn = ToolbeltHelper.findWornPack(player);
        if (worn == null) return;

        OmniPackInventory upgrades = OmniPackInventory.fromUpgradeItem(worn.stack(), worn.tier().defaultMaxUpgrades);
        UpgradeEffects fx = new UpgradeEffects(worn.tier(), upgrades);
        OmniPackInventory inv = OmniPackInventory.fromItem(worn.stack(), fx.totalSlots);
        OmniPackCraftingContainer grid = fx.hasCrafting ? new OmniPackCraftingContainer(worn.stack()) : null;
        OmniPackInventory belt = fx.hasToolbelt ?
                OmniPackInventory.fromToolbeltItem(worn.stack(), ToolbeltHelper.SLOTS) : null;

        boolean invChanged = false;
        boolean gridChanged = false;
        boolean beltChanged = false;
        List<BeltReturnHandler.Home> fromBelt = new ArrayList<>();

        // same grid layout AE2 uses
        int width = recipe instanceof ShapedRecipe shaped ? shaped.getWidth() : 3;
        List<Ingredient> ingredients = recipe.getIngredients();
        for (int i = 0; i < ingredients.size(); i++) {
            Ingredient ingredient = ingredients.get(i);
            int cell = (i / width) * 3 + i % width;
            if (ingredient.isEmpty() || cell >= gridSlots.length) continue;

            Slot slot = menu.slots.get(gridSlots[cell]);
            if (slot.hasItem()) continue;

            if (takeOne(inv, ingredient, slot) >= 0) {
                invChanged = true;
            } else if (grid != null && takeOne(grid, ingredient, slot) >= 0) {
                gridChanged = true;
            } else if (belt != null) {
                int from = takeOne(belt, ingredient, slot);
                if (from < 0) continue;
                beltChanged = true;
                fromBelt.add(new BeltReturnHandler.Home(from, slot.getItem().getItem()));
            }
        }

        if (!invChanged && !gridChanged && !beltChanged) return;
        if (invChanged) inv.saveToItem(worn.stack());
        if (gridChanged) grid.save();
        if (beltChanged) belt.saveToolbeltToItem(worn.stack());
        worn.commit().run();
        menu.broadcastChanges();
        BeltReturnHandler.remember(player, syncId, fromBelt, gridSlots);
    }

    // the client names the slots so only AE2 crafting matrix slots are accepted
    private static boolean isCraftingGrid(AbstractContainerMenu menu, int[] gridSlots) {
        if (gridSlots.length != 9) return false;
        Set<Integer> seen = new HashSet<>();
        for (int index : gridSlots) {
            if (index < 0 || index >= menu.slots.size() || !seen.add(index)) return false;
            if (!menu.slots.get(index).getClass().getSimpleName().equals("CraftingMatrixSlot")) return false;
        }
        return true;
    }

    // moves one matching item into the slot and returns the source slot, or -1
    private static int takeOne(Container src, Ingredient ingredient, Slot slot) {
        for (int i = 0; i < src.getContainerSize(); i++) {
            ItemStack s = src.getItem(i);
            if (s.isEmpty() || !ingredient.test(s) || !slot.mayPlace(s)) continue;

            slot.set(s.copyWithCount(1));
            s.shrink(1);
            src.setItem(i, s.isEmpty() ? ItemStack.EMPTY : s);
            return i;
        }
        return -1;
    }

    // returns how much is still missing after pulling
    private static int pull(Container src, Set<Item> wanted, int missing, Inventory dest,
                            List<BeltReturnHandler.Home> homes) {
        for (int i = 0; i < src.getContainerSize() && missing > 0; i++) {
            ItemStack s = src.getItem(i);
            if (s.isEmpty() || !wanted.contains(s.getItem())) continue;

            // a creative inventory deletes whatever does not fit, so only offer what there is room for
            int amount = Math.min(Math.min(missing, s.getCount()), room(dest, s));
            if (amount <= 0) continue;

            ItemStack taken = s.copyWithCount(amount);
            int offered = taken.getCount();
            dest.add(taken);
            int moved = offered - taken.getCount();
            if (moved <= 0) continue;
            if (homes != null) homes.add(new BeltReturnHandler.Home(i, s.getItem()));

            s.shrink(moved);
            src.setItem(i, s.isEmpty() ? ItemStack.EMPTY : s);
            missing -= moved;
        }
        return missing;
    }

    private static int room(Inventory inventory, ItemStack stack) {
        int room = 0;
        for (ItemStack s : inventory.items) {
            if (s.isEmpty()) room += stack.getMaxStackSize();
            else if (s.isStackable() && ItemStack.isSameItemSameTags(s, stack))
                room += s.getMaxStackSize() - s.getCount();
        }
        return room;
    }
}
