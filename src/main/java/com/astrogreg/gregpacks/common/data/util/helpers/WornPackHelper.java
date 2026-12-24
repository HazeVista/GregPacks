package com.astrogreg.gregpacks.common.data.util.helpers;

import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.fml.ModList;

import com.astrogreg.gregpacks.common.data.item.OmniPackItem;
import com.astrogreg.gregpacks.common.data.item.OmniPackTier;
import com.astrogreg.gregpacks.common.registry.OmniPackBlockItem;
import com.astrogreg.gregpacks.integration.curios.CuriosCompat;

import java.util.ArrayList;
import java.util.List;

public final class WornPackHelper {

    private WornPackHelper() {}

    public static ItemStack find(Player player) {
        if (player == null) return ItemStack.EMPTY;

        for (ItemStack s : backStacks(player)) {
            if (getTier(s) != null) return s;
        }

        ItemStack chest = player.getItemBySlot(EquipmentSlot.CHEST);
        return getTier(chest) != null ? chest : ItemStack.EMPTY;
    }

    public static List<ItemStack> findAllCurios(Player player) {
        List<ItemStack> result = new ArrayList<>();
        for (ItemStack s : backStacks(player)) {
            if (getTier(s) != null) result.add(s);
        }
        return result;
    }

    public static List<ItemStack> backStacks(Player player) {
        if (player == null || !ModList.get().isLoaded("curios")) return List.of();
        return CuriosCompat.getBackStacks(player);
    }

    public static void setBackStack(Player player, int slot, ItemStack stack) {
        if (!ModList.get().isLoaded("curios")) return;
        CuriosCompat.setBackStack(player, slot, stack);
    }

    public static boolean equipInBack(Player player, ItemStack pack) {
        List<ItemStack> back = backStacks(player);
        for (int i = 0; i < back.size(); i++) {
            if (back.get(i).isEmpty()) {
                setBackStack(player, i, pack);
                return true;
            }
        }
        return false;
    }

    public static OmniPackTier getTier(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return null;
        if (stack.getItem() instanceof OmniPackItem item) return item.getTier();
        if (stack.getItem() instanceof OmniPackBlockItem item) return item.getBlock().getTier();
        return null;
    }
}
