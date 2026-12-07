package com.astrogreg.gregpacks.integration.tfc;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.function.Consumer;
import java.util.function.Predicate;

public final class LunchBoxAccess {

    private static final String TAG_ITEMS = "Items";
    private static final String TAG_COUNT = "Count";
    private static final String TAG_OPEN = "IsOpen";

    private LunchBoxAccess() {}

    // Detection
    public static boolean isLunchBox(ItemStack stack) {
        if (stack.isEmpty() || !stack.hasTag()) return false;
        ResourceLocation key = ForgeRegistries.ITEMS.getKey(stack.getItem());
        if (key == null || !key.getNamespace().equals(TFCCompat.LUNCH_BOX_ID)) return false;
        return entries(stack.getTag()) != null;
    }

    private static ListTag entries(CompoundTag tag) {
        if (tag.contains(TAG_ITEMS, Tag.TAG_COMPOUND)) {
            CompoundTag handler = tag.getCompound(TAG_ITEMS);
            if (handler.contains(TAG_ITEMS, Tag.TAG_LIST)) return handler.getList(TAG_ITEMS, Tag.TAG_COMPOUND);
            return null;
        }
        if (tag.contains(TAG_ITEMS, Tag.TAG_LIST)) return tag.getList(TAG_ITEMS, Tag.TAG_COMPOUND);
        return null;
    }

    // Consuming
    public static boolean consumeOne(ItemStack box, Predicate<ItemStack> accept, Consumer<ItemStack> onEat) {
        CompoundTag tag = box.getTag();
        if (tag == null || tag.getBoolean(TAG_OPEN)) return false;
        ListTag list = entries(tag);
        if (list == null) return false;

        for (int i = 0; i < list.size(); i++) {
            CompoundTag entry = list.getCompound(i);
            ItemStack stack = ItemStack.of(entry);
            if (stack.isEmpty() || !accept.test(stack)) continue;

            ItemStack single = stack.copy();
            single.setCount(1);
            onEat.accept(single);

            int left = stack.getCount() - 1;
            if (left <= 0) list.remove(i);
            else entry.putByte(TAG_COUNT, (byte) left);
            return true;
        }
        return false;
    }
}
