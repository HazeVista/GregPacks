package com.astrogreg.gregpacks.integration.curios;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import com.astrogreg.gregpacks.common.data.block.GregPacksBlocks;
import com.astrogreg.gregpacks.common.data.item.OmniPackTier;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.type.capability.ICuriosItemHandler;
import top.theillusivec4.curios.api.type.inventory.ICurioStacksHandler;
import top.theillusivec4.curios.api.type.inventory.IDynamicStackHandler;

import java.util.ArrayList;
import java.util.List;

public final class CuriosCompat {

    private static final String BACK = "back";

    private CuriosCompat() {
    }

    public static void registerCurios() {
        OmniPackCurioHandler handler = new OmniPackCurioHandler();
        for (OmniPackTier tier : OmniPackTier.values()) {
            CuriosApi.registerCurio(GregPacksBlocks.getItemForTier(tier), handler);
        }
    }

    public static List<ItemStack> getBackStacks(Player player) {
        IDynamicStackHandler stacks = backStacks(player);
        if (stacks == null) return List.of();
        List<ItemStack> out = new ArrayList<>(stacks.getSlots());
        for (int i = 0; i < stacks.getSlots(); i++) out.add(stacks.getStackInSlot(i));
        return out;
    }

    public static void setBackStack(Player player, int slot, ItemStack stack) {
        IDynamicStackHandler stacks = backStacks(player);
        if (stacks != null && slot < stacks.getSlots()) stacks.setStackInSlot(slot, stack);
    }

    private static IDynamicStackHandler backStacks(Player player) {
        ICuriosItemHandler inv = CuriosApi.getCuriosInventory(player).resolve().orElse(null);
        if (inv == null) return null;
        ICurioStacksHandler handler = inv.getCurios().get(BACK);
        return handler == null ? null : handler.getStacks();
    }
}