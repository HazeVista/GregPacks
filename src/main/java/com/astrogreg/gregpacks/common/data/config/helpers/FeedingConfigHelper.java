package com.astrogreg.gregpacks.common.data.config.helpers;

import com.astrogreg.gregpacks.common.data.config.DisabledModules;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.Container;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.registries.ForgeRegistries;

import com.astrogreg.gregpacks.common.data.item.UpgradeItem;
import com.astrogreg.gregpacks.common.data.upgrade.UpgradeType;

public class FeedingConfigHelper {

    private static final String KEY_PRIORITY = "FeedingPriority";

    // Module
    public static ItemStack findModule(Container upgrades) {
        for (int i = 0; i < upgrades.getContainerSize(); i++) {
            ItemStack s = upgrades.getItem(i);
            if (!s.isEmpty() && s.getItem() instanceof UpgradeItem u &&
                    u.getUpgradeType() == UpgradeType.FEEDING && !DisabledModules.isDisabled(s)) {
                return s;
            }
        }
        return ItemStack.EMPTY;
    }

    // Priority item
    public static Item priorityItemOf(ItemStack module) {
        if (module.isEmpty()) return null;
        CompoundTag tag = module.getTag();
        if (tag == null || !tag.contains(KEY_PRIORITY)) return null;
        String id = tag.getString(KEY_PRIORITY);
        if (id.isEmpty()) return null;
        ResourceLocation rl = ResourceLocation.tryParse(id);
        if (rl == null) return null;
        Item item = ForgeRegistries.ITEMS.getValue(rl);
        return item == null || item == Items.AIR ? null : item;
    }

    public static ItemStack getPriorityItem(ItemStack module) {
        Item item = priorityItemOf(module);
        return item == null ? ItemStack.EMPTY : new ItemStack(item);
    }

    public static void setPriorityItem(ItemStack module, ItemStack stack) {
        ResourceLocation key = stack.isEmpty() ? null : ForgeRegistries.ITEMS.getKey(stack.getItem());
        if (key == null) {
            CompoundTag tag = module.getTag();
            if (tag != null) {
                tag.remove(KEY_PRIORITY);
                if (tag.isEmpty()) module.setTag(null);
            }
            return;
        }
        module.getOrCreateTag().putString(KEY_PRIORITY, key.toString());
    }
}
