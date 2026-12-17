package com.astrogreg.gregpacks.common.data.inventory;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public final class PackSorter {

    private PackSorter() {}

    public enum Mode {

        DEFAULT,
        NAME,
        COUNT;

        // anything out of range is the default
        public static Mode byId(int id) {
            Mode[] all = values();
            return id < 0 || id >= all.length ? DEFAULT : all[id];
        }
    }

    private record Entry(ItemStack stack, String namespace, String path, String tag, String name) {}

    public static boolean sort(OmniPackInventory inv) {
        return sort(inv, Mode.DEFAULT);
    }

    public static boolean sort(OmniPackInventory inv, Mode mode) {
        int[] slots = new int[inv.getContainerSize()];
        int count = 0;
        for (int i = 0; i < slots.length; i++) {
            if (!inv.isSlotLocked(i)) slots[count++] = i;
        }
        return sortSlots(inv, java.util.Arrays.copyOf(slots, count), mode);
    }

    // sorts the main 27 inventory slots
    public static boolean sortPlayer(Inventory inv, Mode mode, int keepSlot) {
        int[] slots = new int[27];
        int count = 0;
        for (int i = 9; i < 36; i++) {
            if (i != keepSlot) slots[count++] = i;
        }
        return sortSlots(inv, java.util.Arrays.copyOf(slots, count), mode);
    }

    // return true when anything is changed
    private static boolean sortSlots(Container inv, int[] slots, Mode mode) {
        int size = slots.length;
        int limit = inv.getMaxStackSize();

        // merge
        List<ItemStack> merged = new ArrayList<>();
        for (int i = 0; i < size; i++) {
            ItemStack s = inv.getItem(slots[i]);
            if (s.isEmpty()) continue;
            s = s.copy();
            for (ItemStack m : merged) {
                if (!ItemStack.isSameItemSameTags(m, s)) continue;
                int room = Math.min(m.getMaxStackSize(), limit) - m.getCount();
                if (room <= 0) continue;
                int moved = Math.min(room, s.getCount());
                m.grow(moved);
                s.shrink(moved);
                if (s.isEmpty()) break;
            }
            if (!s.isEmpty()) merged.add(s);
        }

        // sort
        List<Entry> entries = new ArrayList<>(merged.size());
        for (ItemStack s : merged) {
            ResourceLocation id = ForgeRegistries.ITEMS.getKey(s.getItem());
            String ns = id == null ? "" : id.getNamespace();
            String path = id == null ? "" : id.getPath();
            String name = mode == Mode.NAME ? s.getHoverName().getString() : "";
            entries.add(new Entry(s, ns, path, s.hasTag() ? s.getTag().toString() : "", name));
        }
        Comparator<Entry> byId = Comparator.comparing(Entry::namespace).thenComparing(Entry::path);
        Comparator<Entry> byCount = Comparator.comparing((Entry e) -> e.stack().getCount(), Comparator.reverseOrder());
        Comparator<Entry> order = switch (mode) {
            case NAME -> Comparator.comparing(Entry::name, String.CASE_INSENSITIVE_ORDER).thenComparing(byId)
                    .thenComparing(byCount);
            case COUNT -> byCount.thenComparing(byId);
            default -> byId.thenComparing(byCount);
        };
        entries.sort(order.thenComparing(Entry::tag));

        // writes back only touching slots that change
        boolean changed = false;
        for (int i = 0; i < size; i++) {
            ItemStack want = i < entries.size() ? entries.get(i).stack() : ItemStack.EMPTY;
            ItemStack have = inv.getItem(slots[i]);
            if (want.isEmpty() && have.isEmpty()) continue;
            if (!want.isEmpty() && !have.isEmpty() && ItemStack.isSameItemSameTags(want, have) &&
                    want.getCount() == have.getCount()) {
                continue;
            }
            inv.setItem(slots[i], want);
            changed = true;
        }
        return changed;
    }
}
