package com.astrogreg.gregpacks.common.data.inventory;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ItemStack;

import com.astrogreg.gregpacks.common.data.tag.PackTags;

import java.util.Arrays;
import java.util.function.BooleanSupplier;

public class OmniPackInventory extends SimpleContainer implements PackNbtBudget.Section {

    private static final String TAG_ITEMS = "Items";
    private static final String TAG_UPGRADES = "Upgrades";
    public static final String TAG_SLOT = "Slot";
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

    private PackSlotLocks locks;

    public void bindLocks(PackSlotLocks locks) {
        this.locks = locks;
    }

    public PackSlotLocks getLocks() {
        return locks;
    }

    // makes sure locked slots only accept the item they're locked to
    public boolean lockAllows(int slot, ItemStack stack) {
        return locks == null || locks.allows(slot, stack);
    }

    public boolean isSlotLocked(int slot) {
        return locks != null && locks.isEnforced(slot);
    }

    // true when a slot other than this one is locked to the item and still has room for it
    public boolean lockedRoomElsewhere(int slot, ItemStack stack) {
        if (locks == null || isSlotLocked(slot)) return false;
        int max = getMaxStackSize();
        for (int s : locks.slotsFor(stack.getItem(), getContainerSize())) {
            if (s == slot) continue;
            ItemStack cur = getItem(s);
            if (cur.isEmpty()) {
                if (canPlaceItem(s, stack)) return true;
            } else if (ItemStack.isSameItemSameTags(cur, stack) &&
                    cur.getCount() < Math.min(max, cur.getMaxStackSize())) {
                        return true;
                    }
        }
        return false;
    }

    public int insertIntoLockedFirst(ItemStack stack, boolean checkNbt) {
        if (locks == null || stack.isEmpty()) return 0;
        int moved = 0;
        int max = getMaxStackSize();
        for (int slot : locks.slotsFor(stack.getItem(), getContainerSize())) {
            if (stack.isEmpty()) break;
            ItemStack cur = getItem(slot);
            if (cur.isEmpty()) {
                boolean fits = checkNbt ? canPlaceItem(slot, stack) :
                        !PackTags.isPackBlocked(stack, oversizeAllowed.getAsBoolean());
                if (!fits) continue;
                int n = Math.min(Math.min(max, stack.getMaxStackSize()), stack.getCount());
                setItem(slot, stack.copyWithCount(n));
                stack.shrink(n);
                moved += n;
            } else if (ItemStack.isSameItemSameTags(cur, stack)) {
                int room = Math.min(max, cur.getMaxStackSize()) - cur.getCount();
                if (room <= 0) continue;
                int n = Math.min(room, stack.getCount());
                setItem(slot, cur.copyWithCount(cur.getCount() + n));
                stack.shrink(n);
                moved += n;
            }
        }
        return moved;
    }

    // NBT budget
    private PackNbtBudget budget;
    private boolean enforceBudget = true;
    private int[] sizes;

    public void bindBudget(PackNbtBudget budget, boolean enforce) {
        this.budget = budget;
        this.enforceBudget = enforce;
        this.sizes = null;
        if (budget != null) budget.register(this);
    }

    @Override
    public void resetSizes() {
        sizes = null;
    }

    private int knownSize(int slot) {
        if (sizes == null) {
            sizes = new int[getContainerSize()];
            Arrays.fill(sizes, -1);
        }
        if (sizes[slot] < 0) sizes[slot] = PackNbtBudget.entrySize(getItem(slot));
        return sizes[slot];
    }

    private boolean tracking(int slot) {
        if (budget == null || slot < 0 || slot >= getContainerSize()) return false;
        if (!budget.isReady()) {
            sizes = null;
            return false;
        }
        return true;
    }

    // room for extra pack NBT that is not an item entry, like a slot lock
    public boolean fitsExtraNbt(long bytes) {
        return budget == null || !enforceBudget || budget.canGrow(bytes);
    }

    public void noteExtraNbt(long delta) {
        if (budget != null) budget.add(delta);
    }

    public boolean fitsNbt(int slot, ItemStack stack) {
        if (budget == null || !enforceBudget || slot < 0 || slot >= getContainerSize()) return true;
        ItemStack current = getItem(slot);
        return budget.canReplace(current, current.isEmpty() ? 0 : knownSize(slot), stack);
    }

    @Override
    public void setItem(int slot, ItemStack stack) {
        boolean track = tracking(slot);
        int old = track ? knownSize(slot) : 0;
        super.setItem(slot, stack);
        if (track) {
            int fresh = PackNbtBudget.entrySize(stack);
            sizes[slot] = fresh;
            budget.add((long) fresh - old);
        }
    }

    @Override
    public ItemStack removeItem(int slot, int amount) {
        boolean track = tracking(slot);
        int old = track ? knownSize(slot) : 0;
        ItemStack removed = super.removeItem(slot, amount);
        if (track && getItem(slot).isEmpty()) {
            sizes[slot] = 0;
            budget.add(-old);
        }
        return removed;
    }

    @Override
    public ItemStack removeItemNoUpdate(int slot) {
        boolean track = tracking(slot);
        int old = track ? knownSize(slot) : 0;
        ItemStack removed = super.removeItemNoUpdate(slot);
        if (track) {
            sizes[slot] = 0;
            budget.add(-old);
        }
        return removed;
    }

    @Override
    public void clearContent() {
        boolean track = budget != null && budget.isReady();
        long freed = 0L;
        if (track) {
            for (int i = 0; i < getContainerSize(); i++) freed += knownSize(i);
        } else if (budget != null) {
            sizes = null;
        }
        super.clearContent();
        if (track) {
            Arrays.fill(sizes, 0);
            budget.add(-freed);
        }
    }

    // OmniPacks and items with the backpack_not_allowed tag can't go into a pack
    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        return !PackTags.isPackBlocked(stack, oversizeAllowed.getAsBoolean()) && super.canPlaceItem(slot, stack) &&
                lockAllows(slot, stack) && fitsNbt(slot, stack);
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
        inv.bindLocks(PackSlotLocks.fromStack(stack));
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

    public static ListTag peekUpgrades(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        if (tag == null || !tag.contains(TAG_UPGRADES, Tag.TAG_LIST)) return null;
        return tag.getList(TAG_UPGRADES, Tag.TAG_COMPOUND);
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

    public static ListTag peekToolbelt(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        if (tag == null || !tag.contains(TAG_TOOLBELT, Tag.TAG_LIST)) return null;
        return tag.getList(TAG_TOOLBELT, Tag.TAG_COMPOUND);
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
