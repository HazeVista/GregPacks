package com.astrogreg.gregpacks.common.data.util;

import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundContainerSetSlotPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraftforge.event.entity.player.PlayerContainerEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import com.astrogreg.gregpacks.GregPacks;
import com.astrogreg.gregpacks.common.data.inventory.OmniPackInventory;
import com.astrogreg.gregpacks.common.data.inventory.OmniPackMenu;
import com.astrogreg.gregpacks.common.data.inventory.PackNbtBudget;
import com.astrogreg.gregpacks.common.data.tag.PackTags;
import com.astrogreg.gregpacks.common.data.upgrade.UpgradeEffects;
import com.astrogreg.gregpacks.common.data.util.helpers.ToolbeltHelper;

import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Mod.EventBusSubscriber(modid = GregPacks.MOD_ID)
public final class BeltReturnHandler {

    public record Home(int slot, Item item) {}

    // grid is empty for the crafting table, whose grid empties itself on close
    private record Pending(int containerId, Set<Home> homes, int[] grid) {}

    private static final Map<UUID, Pending> PENDING = new HashMap<>();

    // input slots of the vanilla table and Crafting Station menus
    private static final int[] TABLE_GRID = { 1, 2, 3, 4, 5, 6, 7, 8, 9 };

    private BeltReturnHandler() {}

    // tells it what belt slot to go back to, if available
    public static int targetSlot(OmniPackInventory belt, int home) {
        if (belt.getItem(home).isEmpty()) return home;
        for (int i = 0; i < belt.getContainerSize(); i++) {
            if (belt.getItem(i).isEmpty()) return i;
        }
        return -1;
    }

    public static void notifyReturned(ServerPlayer player) {
        player.displayClientMessage(Component.translatable("message.gregpacks.tools_returned"), true);
    }

    // crafting table memory thing

    public static void remember(ServerPlayer player, int containerId, List<Home> homes, int[] grid) {
        if (homes.isEmpty()) return;
        Pending pending = PENDING.get(player.getUUID());
        if (pending == null || pending.containerId() != containerId) {
            pending = new Pending(containerId, new LinkedHashSet<>(), grid);
            PENDING.put(player.getUUID(), pending);
        }
        pending.homes().addAll(homes);
    }

    // runs before an EMI fill, so borrowed tools the new recipe does not use never leave the belt's reach
    public static void returnUnused(ServerPlayer player, int containerId, ResourceLocation recipeId) {
        AbstractContainerMenu menu = player.containerMenu;
        if (menu.containerId != containerId || !menu.stillValid(player)) return;
        if (!player.isAlive() || player.isSpectator()) return;
        if (!(player.level().getRecipeManager().byKey(recipeId).orElse(null) instanceof CraftingRecipe recipe)) return;

        if (menu instanceof OmniPackMenu packMenu) {
            packMenu.returnUnusedBeltTools(recipe);
            return;
        }

        boolean table = menu instanceof CraftingMenu || GridMenus.isStation(menu);
        if (!table && !GridMenus.isAe2(menu)) return;
        Pending pending = PENDING.get(player.getUUID());
        if (pending == null || pending.containerId() != containerId) return;

        ToolbeltHelper.WornPack worn = ToolbeltHelper.findWornPack(player);
        if (worn == null) return;
        UpgradeEffects fx = new UpgradeEffects(worn.tier(),
                OmniPackInventory.fromUpgradeItem(worn.stack(), worn.tier().defaultMaxUpgrades));
        if (!fx.hasToolbelt) return;

        OmniPackInventory belt = OmniPackInventory.fromToolbeltItem(worn.stack(), ToolbeltHelper.SLOTS);
        int[] grid = table ? TABLE_GRID : pending.grid();
        boolean moved = false;

        for (Home home : List.copyOf(pending.homes())) {
            if (belt.getItem(home.slot()).is(home.item())) continue;
            int target = targetSlot(belt, home.slot());
            if (target < 0) continue;

            Slot gridSlot = findInGrid(menu, grid, home.item());
            if (gridSlot == null) continue;
            ItemStack tool = gridSlot.getItem();
            if (usedBy(recipe, tool) || isShared(player, menu, tool) || !canReturn(worn, fx, tool)) continue;

            belt.setItem(target, tool.copy());
            gridSlot.set(ItemStack.EMPTY);
            belt.saveToolbeltToItem(worn.stack());
            pending.homes().remove(home);
            moved = true;
        }

        if (!moved) return;
        worn.commit().run();
        player.getInventory().setChanged();
        menu.broadcastChanges();
        notifyReturned(player);
    }

    public static boolean usedBy(CraftingRecipe recipe, ItemStack tool) {
        return recipe.getIngredients().stream().anyMatch(i -> !i.isEmpty() && i.test(tool));
    }

    // fires after the grid has been emptied into the inventory
    @SubscribeEvent
    public static void onClose(PlayerContainerEvent.Close event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        Pending pending = PENDING.get(player.getUUID());
        AbstractContainerMenu menu = event.getContainer();
        if (pending == null || pending.containerId() != menu.containerId) return;
        PENDING.remove(player.getUUID());
        if (!player.isAlive() || player.hasDisconnected() || player.isSpectator()) return;
        returnTools(player, menu, pending);
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        PENDING.remove(event.getEntity().getUUID());
    }

    private static void returnTools(ServerPlayer player, AbstractContainerMenu menu, Pending pending) {
        ToolbeltHelper.WornPack worn = ToolbeltHelper.findWornPack(player);
        if (worn == null) return;
        UpgradeEffects fx = new UpgradeEffects(worn.tier(),
                OmniPackInventory.fromUpgradeItem(worn.stack(), worn.tier().defaultMaxUpgrades));
        if (!fx.hasToolbelt) return;

        OmniPackInventory belt = OmniPackInventory.fromToolbeltItem(worn.stack(), ToolbeltHelper.SLOTS);
        Inventory inventory = player.getInventory();
        boolean moved = false;

        for (Home home : pending.homes()) {
            if (belt.getItem(home.slot()).is(home.item())) continue;
            int target = targetSlot(belt, home.slot());
            if (target < 0) continue;

            // AE2 and Crafting Station keep their grid after closing
            Slot gridSlot = findInGrid(menu, pending.grid(), home.item());
            if (gridSlot != null) {
                ItemStack tool = gridSlot.getItem();
                if (isShared(player, menu, tool) || !canReturn(worn, fx, tool)) continue;
                belt.setItem(target, tool.copy());
                gridSlot.set(ItemStack.EMPTY);
                belt.saveToolbeltToItem(worn.stack());
                moved = true;
                continue;
            }

            for (int i = 0; i < inventory.items.size(); i++) {
                ItemStack tool = inventory.items.get(i);
                if (!tool.is(home.item()) || !canReturn(worn, fx, tool)) continue;

                belt.setItem(target, tool.copy());
                inventory.items.set(i, ItemStack.EMPTY);
                player.connection.send(new ClientboundContainerSetSlotPacket(
                        -2, 0, i, ItemStack.EMPTY));
                // saved per tool so the next budget check sees it
                belt.saveToolbeltToItem(worn.stack());
                moved = true;
                break;
            }
        }

        if (!moved) return;
        worn.commit().run();
        inventory.setChanged();
        notifyReturned(player);
    }

    private static boolean canReturn(ToolbeltHelper.WornPack worn, UpgradeEffects fx, ItemStack tool) {
        return ToolbeltHelper.isAllowed(tool) && !PackTags.isPackBlocked(tool, fx.hasOversize) &&
                !PackNbtBudget.wouldExceed(worn.stack().getTag(), PackNbtBudget.entrySize(tool));
    }

    private static Slot findInGrid(AbstractContainerMenu menu, int[] grid, Item item) {
        for (int index : grid) {
            if (index < menu.slots.size() && menu.slots.get(index).getItem().is(item)) return menu.slots.get(index);
        }
        return null;
    }

    // another player has the same grid open if their menu holds this exact stack
    private static boolean isShared(ServerPlayer player, AbstractContainerMenu menu, ItemStack tool) {
        for (ServerPlayer other : player.server.getPlayerList().getPlayers()) {
            if (other == player || other.containerMenu.getClass() != menu.getClass()) continue;
            for (Slot slot : other.containerMenu.slots) {
                if (slot.getItem() == tool) return true;
            }
        }
        return false;
    }
}
