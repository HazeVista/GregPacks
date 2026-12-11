package com.astrogreg.gregpacks.common.data.util.helpers;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import com.astrogreg.gregpacks.common.data.inventory.OmniPackInventory;
import com.astrogreg.gregpacks.common.data.item.OmniPackTier;
import com.astrogreg.gregpacks.common.data.upgrade.UpgradeEffects;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public final class PackTopUp {

    public static final int MAX_REQUESTS = 9;
    public static final int MAX_CANDIDATES = 256;
    public static final int MAX_NEED = 576;

    public record Request(List<Item> items, int need) {}

    private PackTopUp() {}

    public static List<ItemStack> readPackStacks(ItemStack worn) {
        List<ItemStack> out = new ArrayList<>();
        OmniPackTier tier = WornPackHelper.getTier(worn);
        if (tier == null) return out;
        OmniPackInventory upgrades = OmniPackInventory.fromUpgradeItem(worn, tier.defaultMaxUpgrades);
        UpgradeEffects fx = new UpgradeEffects(tier, upgrades);
        collect(out, OmniPackInventory.fromItem(worn, fx.totalSlots));
        if (fx.hasToolbelt) collect(out, OmniPackInventory.fromToolbeltItem(worn, ToolbeltHelper.SLOTS));
        return out;
    }

    private static void collect(List<ItemStack> out, OmniPackInventory inv) {
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack s = inv.getItem(i);
            if (!s.isEmpty()) out.add(s);
        }
    }

    // moves missing ingredients from the worn pack and toolbelt into the player inventory
    public static void perform(ServerPlayer player, int syncId, List<Request> requests) {
        if (!(player.containerMenu instanceof CraftingMenu menu) || menu.containerId != syncId) return;
        if (requests.isEmpty() || player.isCreative() || player.isSpectator() || !player.isAlive()) return;
        if (!menu.stillValid(player)) return;

        ToolbeltHelper.WornPack worn = ToolbeltHelper.findWornPack(player);
        if (worn == null) return;

        OmniPackInventory upgrades = OmniPackInventory.fromUpgradeItem(worn.stack(), worn.tier().defaultMaxUpgrades);
        UpgradeEffects fx = new UpgradeEffects(worn.tier(), upgrades);
        OmniPackInventory inv = OmniPackInventory.fromItem(worn.stack(), fx.totalSlots);
        OmniPackInventory belt = fx.hasToolbelt ?
                OmniPackInventory.fromToolbeltItem(worn.stack(), ToolbeltHelper.SLOTS) : null;

        boolean invChanged = false;
        boolean beltChanged = false;

        for (Request r : requests) {
            Set<Item> wanted = new HashSet<>(r.items());
            int missing = Math.max(0, Math.min(r.need(), MAX_NEED)) - count(menu, wanted);
            if (missing <= 0) continue;

            int left = pull(inv, wanted, missing, player.getInventory());
            if (left < missing) invChanged = true;

            if (belt != null && left > 0) {
                int beltLeft = pull(belt, wanted, left, player.getInventory());
                if (beltLeft < left) beltChanged = true;
            }
        }

        if (!invChanged && !beltChanged) return;
        if (invChanged) inv.saveToItem(worn.stack());
        if (beltChanged) belt.saveToolbeltToItem(worn.stack());
        worn.commit().run();
        player.getInventory().setChanged();
        menu.broadcastChanges();
    }

    private static int count(CraftingMenu menu, Set<Item> wanted) {
        int total = 0;
        for (int i = 1; i < menu.slots.size(); i++) {
            ItemStack s = menu.slots.get(i).getItem();
            if (!s.isEmpty() && wanted.contains(s.getItem())) total += s.getCount();
        }
        return total;
    }

    // returns how much is still missing after pulling
    private static int pull(OmniPackInventory src, Set<Item> wanted, int missing, Inventory dest) {
        for (int i = 0; i < src.getContainerSize() && missing > 0; i++) {
            ItemStack s = src.getItem(i);
            if (s.isEmpty() || !wanted.contains(s.getItem())) continue;

            ItemStack taken = s.copyWithCount(Math.min(missing, s.getCount()));
            int offered = taken.getCount();
            dest.add(taken);
            int moved = offered - taken.getCount();
            if (moved <= 0) continue;

            s.shrink(moved);
            if (s.isEmpty()) src.setItem(i, ItemStack.EMPTY);
            missing -= moved;
        }
        return missing;
    }
}
