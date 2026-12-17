package com.astrogreg.gregpacks.common.data.inventory;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.ForgeRegistries;

import com.astrogreg.gregpacks.common.data.config.GregPacksConfig;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

// Pack-wide slot locks: pack slot index -> item id. Stored in the pack stack NBT (or the block entity NBT)
public final class PackSlotLocks {

    public static final String TAG = "SlotLocks";
    private static final String TAG_SLOT = "Slot";
    private static final String TAG_ITEM = "Item";

    // upper bound for anything read from NBT or a packet, whatever the config says
    public static final int HARD_CAP = 1024;
    public static final int MAX_ID_LENGTH = 256;
    private static final int ENTRY_OVERHEAD = 24;

    // entries are kept even when the slot no longer exists or the item id is unknown
    private final TreeMap<Integer, String> entries = new TreeMap<>();
    private int version;

    // Config
    public static boolean enabled() {
        GregPacksConfig cfg = GregPacksConfig.INSTANCE;
        return cfg != null && cfg.SlotLocking.enabled;
    }

    // approximate NBT bytes one entry adds to the pack
    public static int entrySize(String id) {
        return ENTRY_OVERHEAD + (id == null ? 0 : id.length());
    }

    public static boolean validId(String id) {
        return id != null && !id.isEmpty() && id.length() <= MAX_ID_LENGTH && ResourceLocation.tryParse(id) != null;
    }

    // Access
    public int size() {
        return entries.size();
    }

    public boolean isEmpty() {
        return entries.isEmpty();
    }

    // bumps on every change, lets a menu know when to resend
    public int version() {
        return version;
    }

    public String get(int slot) {
        return entries.get(slot);
    }

    public Map<Integer, String> entries() {
        return Collections.unmodifiableMap(entries);
    }

    // the item of a lock, or null when the slot is not locked or the id is unknown
    public Item itemFor(int slot) {
        String id = entries.get(slot);
        if (id == null) return null;
        ResourceLocation key = ResourceLocation.tryParse(id);
        if (key == null || !ForgeRegistries.ITEMS.containsKey(key)) return null;
        return ForgeRegistries.ITEMS.getValue(key);
    }

    // a lock with an unknown item id is kept but not enforced
    public boolean isEnforced(int slot) {
        return enabled() && !entries.isEmpty() && itemFor(slot) != null;
    }

    public boolean allows(int slot, ItemStack stack) {
        if (stack.isEmpty() || !enabled() || entries.isEmpty()) return true;
        Item locked = itemFor(slot);
        return locked == null || stack.is(locked);
    }

    // enforced slots locked to this item, ascending
    public List<Integer> slotsFor(Item item, int size) {
        List<Integer> out = new ArrayList<>();
        if (!enabled() || entries.isEmpty()) return out;
        for (Integer slot : entries.keySet()) {
            if (slot >= size) break;
            if (itemFor(slot) == item) out.add(slot);
        }
        return out;
    }

    // Changes
    public String put(int slot, String id) {
        String old = entries.put(slot, id);
        version++;
        return old;
    }

    public String remove(int slot) {
        String old = entries.remove(slot);
        if (old != null) version++;
        return old;
    }

    // used by the client to mirror what the server sent
    public void replaceAll(Map<Integer, String> fresh) {
        entries.clear();
        for (Map.Entry<Integer, String> e : fresh.entrySet()) {
            if (entries.size() >= HARD_CAP) break;
            if (e.getKey() == null || e.getKey() < 0 || e.getKey() > 0xFFFF || !validId(e.getValue())) continue;
            entries.put(e.getKey(), e.getValue());
        }
        version++;
    }

    public static Map<Integer, String> copyOf(PackSlotLocks locks) {
        return new LinkedHashMap<>(locks.entries);
    }

    // NBT
    public void loadFrom(CompoundTag packTag) {
        entries.clear();
        if (packTag != null && packTag.contains(TAG, Tag.TAG_LIST)) {
            ListTag list = packTag.getList(TAG, Tag.TAG_COMPOUND);
            for (int i = 0; i < list.size() && entries.size() < HARD_CAP; i++) {
                CompoundTag t = list.getCompound(i);
                String id = t.getString(TAG_ITEM);
                if (!validId(id)) continue;
                entries.put(t.getShort(TAG_SLOT) & 0xFFFF, id);
            }
        }
        version++;
    }

    public void loadFromStack(ItemStack stack) {
        loadFrom(stack == null ? null : stack.getTag());
    }

    public static PackSlotLocks fromStack(ItemStack stack) {
        PackSlotLocks locks = new PackSlotLocks();
        locks.loadFromStack(stack);
        return locks;
    }

    public void saveTo(CompoundTag packTag) {
        if (entries.isEmpty()) {
            packTag.remove(TAG);
            return;
        }
        ListTag list = new ListTag();
        for (Map.Entry<Integer, String> e : entries.entrySet()) {
            CompoundTag t = new CompoundTag();
            t.putShort(TAG_SLOT, (short) (int) e.getKey());
            t.putString(TAG_ITEM, e.getValue());
            list.add(t);
        }
        packTag.put(TAG, list);
    }

    public void saveToStack(ItemStack stack) {
        if (entries.isEmpty()) {
            if (stack.hasTag()) stack.getTag().remove(TAG);
        } else {
            saveTo(stack.getOrCreateTag());
        }
    }
}
