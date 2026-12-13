package com.astrogreg.gregpacks.common.data.inventory;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

// this class just adds the sort feature, which sorts alphabetically by mod id, then by item id
public final class PackSorter {

    private PackSorter() {}

    private record Entry(ItemStack stack, String namespace, String path, String tag) {}

    // return true when anything is changed
    public static boolean sort(OmniPackInventory inv) {
        int size = inv.getContainerSize();
        int limit = inv.getMaxStackSize();

        // merge
        List<ItemStack> merged = new ArrayList<>();
        for (int i = 0; i < size; i++) {
            ItemStack s = inv.getItem(i);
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
            entries.add(new Entry(s, ns, path, s.hasTag() ? s.getTag().toString() : ""));
        }
        entries.sort(Comparator.comparing(Entry::namespace)
                .thenComparing(Entry::path)
                .thenComparing((Entry e) -> e.stack().getCount(), Comparator.reverseOrder())
                .thenComparing(Entry::tag));

        // writes back only touching slots that change
        boolean changed = false;
        for (int i = 0; i < size; i++) {
            ItemStack want = i < entries.size() ? entries.get(i).stack() : ItemStack.EMPTY;
            ItemStack have = inv.getItem(i);
            if (want.isEmpty() && have.isEmpty()) continue;
            if (!want.isEmpty() && !have.isEmpty() && ItemStack.isSameItemSameTags(want, have) &&
                    want.getCount() == have.getCount()) {
                continue;
            }
            inv.setItem(i, want);
            changed = true;
        }
        return changed;
    }
}
