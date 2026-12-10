package com.astrogreg.gregpacks.common.data.inventory;

import net.minecraft.world.item.ItemStack;
import net.minecraftforge.items.IItemHandlerModifiable;
import net.minecraftforge.items.ItemHandlerHelper;

import com.astrogreg.gregpacks.common.data.item.OmniPackTier;
import com.astrogreg.gregpacks.common.data.tag.PackTags;
import com.astrogreg.gregpacks.common.data.upgrade.UpgradeEffects;
import org.jetbrains.annotations.NotNull;

/**
 * IItemHandlerModifiable implementation for OmniPack ItemStacks.
 * Evaluates installed upgrades and inventory contents lazily from NBT so capability
 * attachment does not read config or stale state prematurely.
 */
public class OmniPackItemHandler implements IItemHandlerModifiable {

    private final ItemStack container;
    private final OmniPackTier tier;

    public OmniPackItemHandler(ItemStack container, OmniPackTier tier) {
        this.container = container;
        this.tier = tier;
    }

    private UpgradeEffects getEffects() {
        OmniPackInventory upgradeInv = OmniPackInventory.fromUpgradeItem(container, tier.defaultMaxUpgrades);
        return new UpgradeEffects(tier, upgradeInv);
    }

    private OmniPackInventory loadInventory() {
        UpgradeEffects effects = getEffects();
        OmniPackInventory inv = OmniPackInventory.fromItem(container, effects.totalSlots);
        inv.setOversizeAllowed(() -> effects.hasOversize);
        return inv;
    }

    @Override
    public int getSlots() {
        return getEffects().totalSlots;
    }

    @Override
    public @NotNull ItemStack getStackInSlot(int slot) {
        if (slot < 0 || slot >= getSlots()) return ItemStack.EMPTY;
        return OmniPackInventory.getItemFromItemStack(container, slot);
    }

    @Override
    public @NotNull ItemStack insertItem(int slot, @NotNull ItemStack stack, boolean simulate) {
        if (stack.isEmpty()) return ItemStack.EMPTY;
        if (!isItemValid(slot, stack)) return stack;

        OmniPackInventory inv = loadInventory();
        if (slot < 0 || slot >= inv.getContainerSize()) return stack;

        ItemStack existing = inv.getItem(slot);
        int limit = Math.min(getSlotLimit(slot), stack.getMaxStackSize());

        if (!existing.isEmpty()) {
            if (!ItemHandlerHelper.canItemStacksStack(stack, existing)) return stack;
            limit -= existing.getCount();
        }

        if (limit <= 0) return stack;

        boolean reachedLimit = stack.getCount() > limit;
        if (!simulate) {
            if (existing.isEmpty()) {
                inv.setItem(slot, reachedLimit ? ItemHandlerHelper.copyStackWithSize(stack, limit) : stack.copy());
            } else {
                existing.grow(reachedLimit ? limit : stack.getCount());
                inv.setItem(slot, existing);
            }
            inv.saveToItem(container);
        }

        return reachedLimit ? ItemHandlerHelper.copyStackWithSize(stack, stack.getCount() - limit) : ItemStack.EMPTY;
    }

    @Override
    public @NotNull ItemStack extractItem(int slot, int amount, boolean simulate) {
        if (amount <= 0) return ItemStack.EMPTY;

        OmniPackInventory inv = loadInventory();
        if (slot < 0 || slot >= inv.getContainerSize()) return ItemStack.EMPTY;

        ItemStack existing = inv.getItem(slot);
        if (existing.isEmpty()) return ItemStack.EMPTY;

        int toExtract = Math.min(amount, existing.getMaxStackSize());
        if (existing.getCount() <= toExtract) {
            if (!simulate) {
                inv.setItem(slot, ItemStack.EMPTY);
                inv.saveToItem(container);
                return existing;
            }
            return existing.copy();
        }

        if (!simulate) {
            inv.setItem(slot, ItemHandlerHelper.copyStackWithSize(existing, existing.getCount() - toExtract));
            inv.saveToItem(container);
        }
        return ItemHandlerHelper.copyStackWithSize(existing, toExtract);
    }

    @Override
    public void setStackInSlot(int slot, @NotNull ItemStack stack) {
        OmniPackInventory inv = loadInventory();
        if (slot < 0 || slot >= inv.getContainerSize()) return;
        inv.setItem(slot, stack.copy());
        inv.saveToItem(container);
    }

    @Override
    public int getSlotLimit(int slot) {
        return 64;
    }

    @Override
    public boolean isItemValid(int slot, @NotNull ItemStack stack) {
        return stack.isEmpty() || !PackTags.isPackBlocked(stack, getEffects().hasOversize);
    }
}
