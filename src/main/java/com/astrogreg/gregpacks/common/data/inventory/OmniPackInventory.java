package com.astrogreg.gregpacks.common.data.inventory;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ItemStack;

import com.astrogreg.gregpacks.common.data.tag.PackTags;

import java.util.function.BooleanSupplier;

public class OmniPackInventory extends SimpleContainer {

    private static final String TAG_ITEMS = "Items";
    private static final String TAG_UPGRADES = "Upgrades";
    private static final String TAG_SLOT = "Slot";
    private static final String TAG_CHARGING = "ChargingItems";
    private static final String TAG_TOOLBELT = "ToolbeltItems";
    private static final String TAG_STONECUTTER = "StoneCutterItems";

    // whether the owning pack has an Oversize Module
    private BooleanSupplier oversizeAllowed = () -> false;

    public OmniPackInventory(int slots) {
        super(slots);
    }

    public void setOversizeAllowed(BooleanSupplier supplier) {
        this.oversizeAllowed = supplier == null ? () -> false : supplier;
    }

    /**
     * Backpacks and items in the backpack_not_allowed can't be inserted into a pack.
     */
    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        return !PackTags.isPackBlocked(stack, oversizeAllowed.getAsBoolean()) && super.canPlaceItem(slot, stack);
    }

    // ItemStack nbt
    public void saveToItem(ItemStack stack) {
        stack.getOrCreateTag().put(TAG_ITEMS, serializeToTag());
    }

    public void loadFromItem(ItemStack stack) {
        if (!stack.hasTag()) return;
        deserializeFromTag(stack.getTag().getList(TAG_ITEMS, Tag.TAG_COMPOUND));
    }

    public static OmniPackInventory fromItem(ItemStack stack, int slots) {
        OmniPackInventory inv = new OmniPackInventory(slots);
        inv.loadFromItem(stack);
        return inv;
    }

    public static ItemStack getItemFromItemStack(ItemStack stack, int slot) {
        if (!stack.hasTag()) return ItemStack.EMPTY;
        ListTag list = stack.getTag().getList(TAG_ITEMS, Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag t = list.getCompound(i);
            if ((t.getByte(TAG_SLOT) & 0xFF) == slot) {
                return ItemStack.of(t);
            }
        }
        return ItemStack.EMPTY;
    }

    public void saveUpgradesToItem(ItemStack stack) {
        stack.getOrCreateTag().put(TAG_UPGRADES, serializeToTag());
    }

    public void loadUpgradesFromItem(ItemStack stack) {
        if (!stack.hasTag()) return;
        deserializeFromTag(stack.getTag().getList(TAG_UPGRADES, Tag.TAG_COMPOUND));
    }

    public static OmniPackInventory fromUpgradeItem(ItemStack stack, int slots) {
        OmniPackInventory inv = new OmniPackInventory(slots);
        inv.loadUpgradesFromItem(stack);
        return inv;
    }

    public void saveChargingToItem(ItemStack stack) {
        ListTag list = serializeToTag();
        if (list.isEmpty()) {
            if (stack.hasTag()) stack.getTag().remove(TAG_CHARGING);
        } else {
            stack.getOrCreateTag().put(TAG_CHARGING, list);
        }
    }

    public void loadChargingFromItem(ItemStack stack) {
        if (!stack.hasTag()) return;
        deserializeFromTag(stack.getTag().getList(TAG_CHARGING, Tag.TAG_COMPOUND));
    }

    public static OmniPackInventory fromChargingItem(ItemStack stack, int slots) {
        OmniPackInventory inv = new OmniPackInventory(slots);
        inv.loadChargingFromItem(stack);
        return inv;
    }

    public static boolean hasChargingItems(ItemStack stack) {
        return stack.hasTag() && stack.getTag().contains(TAG_CHARGING, Tag.TAG_LIST) &&
                !stack.getTag().getList(TAG_CHARGING, Tag.TAG_COMPOUND).isEmpty();
    }

    // Toolbelt contents, stored apart from the pack items
    public void saveToolbeltToItem(ItemStack stack) {
        ListTag list = serializeToTag();
        if (list.isEmpty()) {
            if (stack.hasTag()) stack.getTag().remove(TAG_TOOLBELT);
        } else {
            stack.getOrCreateTag().put(TAG_TOOLBELT, list);
        }
    }

    public void loadToolbeltFromItem(ItemStack stack) {
        if (!stack.hasTag()) return;
        deserializeFromTag(stack.getTag().getList(TAG_TOOLBELT, Tag.TAG_COMPOUND));
    }

    public static OmniPackInventory fromToolbeltItem(ItemStack stack, int slots) {
        OmniPackInventory inv = new OmniPackInventory(slots);
        inv.loadToolbeltFromItem(stack);
        return inv;
    }

    // Stone cutter input
    public void saveStoneCutterToItem(ItemStack stack) {
        ListTag list = serializeToTag();
        if (list.isEmpty()) {
            if (stack.hasTag()) stack.getTag().remove(TAG_STONECUTTER);
        } else {
            stack.getOrCreateTag().put(TAG_STONECUTTER, list);
        }
    }

    public void loadStoneCutterFromItem(ItemStack stack) {
        if (!stack.hasTag()) return;
        deserializeFromTag(stack.getTag().getList(TAG_STONECUTTER, Tag.TAG_COMPOUND));
    }

    public static OmniPackInventory fromStoneCutterItem(ItemStack stack, int slots) {
        OmniPackInventory inv = new OmniPackInventory(slots);
        inv.loadStoneCutterFromItem(stack);
        return inv;
    }

    // Direct tag serialization (for BlockEntity NBT)
    public ListTag serializeToTag() {
        ListTag list = new ListTag();
        for (int i = 0; i < getContainerSize(); i++) {
            ItemStack s = getItem(i);
            if (!s.isEmpty()) {
                CompoundTag t = new CompoundTag();
                t.putByte(TAG_SLOT, (byte) i);
                s.save(t);
                list.add(t);
            }
        }
        return list;
    }

    public void deserializeFromTag(ListTag list) {
        for (int i = 0; i < list.size(); i++) {
            CompoundTag t = list.getCompound(i);
            int slot = t.getByte(TAG_SLOT) & 0xFF;
            if (slot < getContainerSize()) setItem(slot, ItemStack.of(t));
        }
    }
}
