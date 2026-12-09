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
import java.util.regex.Pattern;

public final class DisabledModules {

    private record Parsed(String raw, Set<String> ids) {}

    private static final Pattern ARRAY_TEXT = Pattern.compile("\\[L[\\w.$]+;@[0-9a-fA-F]+");

    private static volatile Parsed parsed = new Parsed(null, Set.of());
    private static volatile boolean validated = false;

    private DisabledModules() {}

    private static Set<String> ids() {
        if (GregPacksConfig.INSTANCE == null) return Set.of();
        String raw = GregPacksConfig.INSTANCE.ModuleValues.disabledModules;
        if (raw == null) raw = "";

        Parsed current = parsed;
        if (raw.equals(current.raw())) return current.ids();

        String source = raw;
        if (ARRAY_TEXT.matcher(raw).find()) {
            source = new GregPacksConfig.UpgradeConfigs().disabledModules;
            GregPacks.LOGGER.warn(
                    "disabledModules holds array text ('{}') instead of a module list. Using the default '{}'. Fix or delete the disabledModules line in the gregpacks config file.",
                    raw, source);
        }

        Set<String> result = new HashSet<>();
        String prefix = GregPacks.MOD_ID + ":";
        for (String part : source.split("[,;\\s]+")) {
            String id = part.trim().toLowerCase(Locale.ROOT);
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

    // ---- queries ----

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

    // ---- validation ----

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
