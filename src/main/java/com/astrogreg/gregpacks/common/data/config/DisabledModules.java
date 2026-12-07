package com.astrogreg.gregpacks.common.data.config;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.ForgeRegistries;

import com.astrogreg.gregpacks.GregPacks;
import com.astrogreg.gregpacks.common.data.item.UpgradeItem;

import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

/**
 * Reads the "disabledModules" config entry (comma separated module item ids, e.g. "crafting_module, jetpack_module_1").
 * The parsed set is cached and only rebuilt when the config string changes.
 */
public final class DisabledModules {

    private record Parsed(String raw, Set<String> ids) {}

    private static volatile Parsed parsed = new Parsed(null, Set.of());
    private static boolean validated = false;

    private DisabledModules() {}

    private static Set<String> ids() {
        if (GregPacksConfig.INSTANCE == null) return Set.of();
        String raw = GregPacksConfig.INSTANCE.ModuleValues.disabledModules;
        if (raw == null) raw = "";

        Parsed current = parsed;
        if (raw.equals(current.raw())) return current.ids();

        Set<String> result = new HashSet<>();
        for (String part : raw.split("[,;\\s]+")) {
            String id = part.trim().toLowerCase(Locale.ROOT);
            String prefix = GregPacks.MOD_ID + ":";
            if (id.startsWith(prefix)) id = id.substring(prefix.length());
            if (id.isEmpty()) continue;
            if (!id.matches("[a-z0-9/._-]+")) {
                GregPacks.LOGGER.warn("disabledModules contains '{}', which is not a valid module id. Ignoring it.",
                        id);
                continue;
            }
            result.add(id);
        }
        parsed = new Parsed(raw, result);
        return result;
    }

    /** id is the item's registry path, for example "crafting_module". */
    public static boolean isDisabled(String id) {
        return ids().contains(id);
    }

    public static boolean isDisabled(Item item) {
        if (!(item instanceof UpgradeItem)) return false;
        ResourceLocation key = ForgeRegistries.ITEMS.getKey(item);
        return key != null && key.getNamespace().equals(GregPacks.MOD_ID) && isDisabled(key.getPath());
    }

    public static boolean isDisabled(ItemStack stack) {
        return !stack.isEmpty() && isDisabled(stack.getItem());
    }

    /** Logs a warning for every id in the config that is not a GregPacks module. Runs once. */
    public static void validate() {
        if (validated) return;
        validated = true;
        for (String id : ids()) {
            Item item = ForgeRegistries.ITEMS.getValue(new ResourceLocation(GregPacks.MOD_ID, id));
            if (!(item instanceof UpgradeItem)) {
                GregPacks.LOGGER.warn(
                        "disabledModules contains '{}', which is not a GregPacks module. Use the module's item id, e.g. crafting_module",
                        id);
            }
        }
    }
}
