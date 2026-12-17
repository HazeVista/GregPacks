package com.astrogreg.gregpacks.common.data.inventory;

import net.minecraft.world.item.ItemStack;
import net.minecraftforge.items.wrapper.InvWrapper;

import org.jetbrains.annotations.NotNull;

public class LockAwareItemHandler extends InvWrapper {

    private final OmniPackInventory pack;

    public LockAwareItemHandler(OmniPackInventory inv) {
        super(inv);
        this.pack = inv;
    }

    @Override
    public @NotNull ItemStack insertItem(int slot, @NotNull ItemStack stack, boolean simulate) {
        if (!stack.isEmpty() && pack.lockedRoomElsewhere(slot, stack)) return stack;
        return super.insertItem(slot, stack, simulate);
    }
}
