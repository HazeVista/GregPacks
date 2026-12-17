package com.astrogreg.gregpacks.datagen.lang;

import com.tterrag.registrate.providers.RegistrateLangProvider;

@SuppressWarnings("all")
public class GregPacksLangHandler {

    public static void init(RegistrateLangProvider provider) {
        // OmniPack Item
        provider.add("item.gregpacks.omnipack.tooltip.slots", "§6Item Slots:§r %s");
        provider.add("item.gregpacks.omnipack.tooltip.fluid", "§9Fluid Capacity:§r %s mB");
        provider.add("item.gregpacks.omnipack.tooltip.energy", "§cEnergy Capacity:§r %s EU");
        provider.add("item.gregpacks.omnipack.tooltip.upgrades", "§aMax Upgrades:§r %s");
        multilineLang(provider, "item.gregpacks.omnipack.tooltip.place",
                "\n---------------------------\n\n§7Right-Click to open OmniPack GUI\n§7Shift-Right-Click to place");

        // OmniPack UI
        provider.add("container.gregpacks.tab.inventory", "Omnipack Inventory");
        provider.add("container.gregpacks.tab.upgrades", "Upgrade Modules");
        provider.add("container.gregpacks.omnipack", "OmniPack Inventory");
        provider.add("container.gregpacks.upgrades", "Upgrade Modules");
        provider.add("container.gregpacks.tab.crafting", "Crafting");
        provider.add("container.gregpacks.crafting.replace_items", "Replace Items");
        provider.add("container.gregpacks.crafting.tooltip.replace.1",
                "§7Refills used up crafting items from the pack with the same item");
        provider.add("container.gregpacks.crafting.tooltip.replace.2",
                "§7Broken tools are replaced with a tool of the same type");
        provider.add("container.gregpacks.sort.tooltip", "Middle-click to Sort Contents");
        provider.add("container.gregpacks.sort.tooltip.cycle", "§7Right-click to change the sort mode");
        provider.add("container.gregpacks.sort.mode", "§7Mode:§r %s");
        provider.add("container.gregpacks.sort.mode.default", "Mod ID");
        provider.add("container.gregpacks.sort.mode.name", "Name");
        provider.add("container.gregpacks.sort.mode.count", "Quantity");
        provider.add("container.gregpacks.slot_lock.title", "Slot Locking");
        provider.add("container.gregpacks.slot_lock.tooltip.1", "§7Click a pack slot to lock it to the item in it");
        provider.add("container.gregpacks.slot_lock.tooltip.2", "§7Click again to unlock the slot");
        provider.add("container.gregpacks.slot_lock.locked_to", "Locked to %s");
        provider.add("container.gregpacks.tab.charging", "Charging");
        provider.add("container.gregpacks.charging.per_item", "Charging Speed:");
        provider.add("container.gregpacks.charging.rate", "§e%s§r EU/t");
        provider.add("container.gregpacks.charging.toolbelt", "Toolbelt:");
        provider.add("container.gregpacks.charging.tooltip.toolbelt",
                "§7Charges electric tools in your Toolbelt Module");
        provider.add("container.gregpacks.tab.jetpack", "Jetpack Settings");
        provider.add("container.gregpacks.tab.magnet", "Magnet Settings");
        provider.add("container.gregpacks.tab.voiding", "Voiding Settings");
        provider.add("container.gregpacks.tab.toolbelt", "Toolbelt");
        provider.add("container.gregpacks.tab.feeding", "Feeding Settings");
        provider.add("container.gregpacks.tab.stonecutting", "Stonecutting");
        provider.add("container.gregpacks.feeding.priority", "Priority:");
        provider.add("container.gregpacks.feeding.tooltip.priority",
                "§7Food of this type is eaten before anything else");
        provider.add("container.gregpacks.toolbelt.auto_replace", "Auto-replace:");
        provider.add("container.gregpacks.toolbelt.tooltip.auto_replace.1",
                "§7Replaces a broken tool in your hand");
        provider.add("container.gregpacks.toolbelt.tooltip.auto_replace.2",
                "§7with one of the same type from the belt");
        provider.add("container.gregpacks.toolbelt.auto_swap", "Auto-swap:");
        provider.add("container.gregpacks.toolbelt.tooltip.auto_swap.1",
                "§7Swaps the best tool from the belt into your hand");
        provider.add("container.gregpacks.toolbelt.tooltip.auto_swap.2",
                "§7when you start mining a block, and the old tool goes in its slot");
        provider.add("container.gregpacks.void.state", "Voiding:");
        provider.add("container.gregpacks.void.mode", "Mode:");
        provider.add("container.gregpacks.void.on", "On");
        provider.add("container.gregpacks.void.off", "Off");
        provider.add("container.gregpacks.void.normal", "Normal");
        provider.add("container.gregpacks.void.inverse", "Inverse");
        provider.add("container.gregpacks.void.tooltip.toggle",
                "§7Turns voiding on or off. With nothing listed, nothing is voided.");
        provider.add("container.gregpacks.void.tooltip.normal", "§7Normal: void the listed items and matches");
        provider.add("container.gregpacks.void.tooltip.inverse",
                "§7Inverse: void everything except the listed items and matches");
        provider.add("container.gregpacks.void.tooltip.add", "§7Click with an item to add it to the filter");
        provider.add("container.gregpacks.void.tooltip.clear", "§7Click with an empty cursor to clear this slot");
        provider.add("container.gregpacks.void.rules.label", "Patterns:");
        provider.add("container.gregpacks.void.rules.hint", "id or #tag regex");
        provider.add("container.gregpacks.void.rules.help.title", "§ePattern rules");
        provider.add("container.gregpacks.void.rules.help.case", "§7One regex per line, not case sensitive");
        provider.add("container.gregpacks.void.rules.help.item", "§7Item id: §fgregtech:.*_ore");
        provider.add("container.gregpacks.void.rules.help.tag", "§7Tag: §f#forge:ingots/.*");
        provider.add("container.gregpacks.void.rules.help.full", "§7Must match the whole id. §f.*§7 = anything");
        provider.add("container.gregpacks.void.rules.help.union",
                "§7Slots and rules both count. §cRed§7 = invalid");

        // Molds
        provider.add("item.gregpacks.module_extruder_mold.tooltip", "Extruder shape for making Module Bases");
        provider.add("item.gregpacks.module_casting_mold.tooltip", "Mold for making Module Bases");

        // Upgrade Modules
        provider.add("item.gregpacks.item_module_1.tooltip",
                "An upgrade module that adds more item slots to your OmniPack");
        provider.add("item.gregpacks.item_module_2.tooltip",
                "An upgrade module that adds more item slots to your OmniPack");
        provider.add("item.gregpacks.item_module_3.tooltip",
                "An upgrade module that adds more item slots to your OmniPack");
        provider.add("item.gregpacks.fluid_module_1.tooltip",
                "An upgrade module that adds more fluid capacity to your OmniPack");
        provider.add("item.gregpacks.fluid_module_2.tooltip",
                "An upgrade module that adds more fluid capacity to your OmniPack");
        provider.add("item.gregpacks.fluid_module_3.tooltip",
                "An upgrade module that adds more fluid capacity to your OmniPack");
        provider.add("item.gregpacks.energy_module_1.tooltip",
                "An upgrade module that adds more EU capacity to your OmniPack");
        provider.add("item.gregpacks.energy_module_2.tooltip",
                "An upgrade module that adds more EU capacity to your OmniPack");
        provider.add("item.gregpacks.energy_module_3.tooltip",
                "An upgrade module that adds more EU capacity to your OmniPack");
        provider.add("item.gregpacks.crafting_module.tooltip",
                "An upgrade module that adds a crafting table interface to your OmniPack");
        provider.add("item.gregpacks.stone_cutter_module.tooltip",
                "An upgrade module that adds a stonecutter interface to your OmniPack");
        provider.add("item.gregpacks.feeding_module.tooltip",
                "An upgrade module that allows your OmniPack to consume food for you automatically");
        provider.add("item.gregpacks.jetpack_module_1.tooltip",
                "An upgrade module that grants creative flight");
        provider.add("item.gregpacks.jetpack_module_2.tooltip",
                "An upgrade module that grants creative flight with speed configurability");
        provider.add("item.gregpacks.maintenance_module.tooltip",
                "An upgrade module that allows you to use your OmniPack to satisfy maintenance requirements with tools in its inventory");
        provider.add("item.gregpacks.magnet_module_1.tooltip",
                "An upgrade module that increases your pickup range");
        provider.add("item.gregpacks.magnet_module_2.tooltip",
                "An upgrade module that increases your pickup range with configurable range and filtering");
        provider.add("item.gregpacks.charging_module_1.tooltip",
                "An upgrade module that adds charging slots to your OmniPack for charging items");
        provider.add("item.gregpacks.charging_module_2.tooltip",
                "An upgrade module that adds charging slots to your OmniPack for charging items faster");
        provider.add("item.gregpacks.charging_module_3.tooltip",
                "An upgrade module that adds charging slots to your OmniPack for charging items much faster");
        provider.add("item.gregpacks.void_module_1.tooltip",
                "An upgrade module that voids picked up items that are on its filter");
        provider.add("item.gregpacks.void_module_2.tooltip",
                "An upgrade module that voids picked up items using a larger filter and more advanced filtering options");
        provider.add("item.gregpacks.processing_module.tooltip",
                "An upgrade module that can be combined with singleblock machines for portable processing in your OmniPack");
        provider.add("item.gregpacks.toolbelt_module.tooltip",
                "An upgrade module that adds a 16 slot toolbelt to your OmniPack, with a radial menu for swapping tools");
        provider.add("item.gregpacks.oversize_module.tooltip",
                "An upgrade module that allows your OmniPack hold huge items");

        // Module tooltip lines
        provider.add("item.gregpacks.module.tooltip.item_slots", "§6Item Slot Increase:§r %s slots");
        provider.add("item.gregpacks.module.tooltip.fluid_multiplier", "§9Fluid Capacity Multiplier:§r %sx");
        provider.add("item.gregpacks.module.tooltip.energy_multiplier", "§cEnergy Capacity Multiplier:§r %sx");
        provider.add("item.gregpacks.module.tooltip.energy_cost", "§cEnergy Consumption:§r %s EU/t");
        provider.add("item.gregpacks.module.tooltip.magnet_radius", "§bPickup Radius:§r %s blocks");
        provider.add("item.gregpacks.module.tooltip.filter_active", "§aFiltering Active");
        provider.add("item.gregpacks.module.tooltip.filter_inactive", "§7Filtering Inactive");
        provider.add("item.gregpacks.module.tooltip.charge_multiplier", "§eCharging Speed Modifier:§r %sx");
        provider.add("item.gregpacks.module.tooltip.void_slots", "§dFilter Slots:§r %s");
        provider.add("item.gregpacks.module.tooltip.jetpack_ascend", "§cMax Consumption:§r %s EU/t");
        provider.add("item.gregpacks.module.tooltip.jetpack_hover", "§cHover Consumption:§r %s EU/t");
        provider.add("item.gregpacks.module.tooltip.auto_replace_on", "\u00a7aAuto-replace On");
        provider.add("item.gregpacks.module.tooltip.auto_replace_off", "\u00a77Auto-replace Off");
        provider.add("item.gregpacks.module.tooltip.auto_swap_on", "\u00a7aAuto-swap On");
        provider.add("item.gregpacks.module.tooltip.auto_swap_off", "\u00a77Auto-swap Off");

        provider.add("item.gregpacks.module.tooltip.belt_charging_on", "\u00a7aToolbelt charging On");
        provider.add("item.gregpacks.module.tooltip.belt_charging_off", "\u00a77Toolbelt charging Off");

        // Messages
        provider.add("message.gregpacks.maintenance_fixed",
                "\"Maintenance fixed!\"");
        provider.add("message.gregpacks.maintenance_failed",
                "\"Some problems fixed, missing tools in pack!\"");
        provider.add("message.gregpacks.module_limit",
                "§cOnly one module of this type can be installed in an OmniPack.");
        provider.add("message.gregpacks.module_disabled", "§cThis module has been disabled in configs");
        provider.add("message.gregpacks.capacity_blocked",
                "§cEmpty the extra item slots this module adds before removing it");
        provider.add("message.gregpacks.pack_nbt_full",
                "§cThis OmniPack's NBT data limit has been reached. Take something out first");
        provider.add("message.gregpacks.pack_equipped", "Omnipack equipped to your back slot");
        provider.add("message.gregpacks.toolbelt_blocked", "\u00a7cItem blacklisted from toolbelt");
        provider.add("message.gregpacks.tools_returned", "Tools returned to Toolbelt Module");
        provider.add("message.gregpacks.slot_lock_blocked", "§cThis item can't be locked to a slot");

        // Creative Tab
        provider.add("itemGroup.gregpacks.main", "GregPacks");

        // keybinds
        provider.add("key.gregpacks.open_omnipack", "Open/Close OmniPack");
        provider.add("key.category.gregpacks", "GregPacks");
        provider.add("key.categories.gregpacks", "GregPacks");
        provider.add("key.gregpacks.toolbelt", "Toolbelt Radial Menu");
        provider.add("key.gregpacks.toggle_jetpack", "Toggle Jetpack");
        provider.add("key.gregpacks.sort_pack", "Sort OmniPack Contents");
        provider.add("key.gregpacks.slot_lock", "Lock/Unlock Hovered Slot");
        provider.add("key.gregpacks.open_settings", "Open GregPacks Settings");

        // client settings screen
        provider.add("config.gregpacks.title", "GregPacks Settings");
        provider.add("config.gregpacks.jetpack_particles", "Jetpack Particles");
        provider.add("config.gregpacks.jetpack_volume", "Jetpack Volume");
        provider.add("config.gregpacks.adaptive_layout", "Adaptive Layout");
        provider.add("config.gregpacks.tooltip.adaptive_layout", "Widen large packs and show as many rows as fit.");
        provider.add("config.gregpacks.pack_rows", "Visible Rows");
        provider.add("config.gregpacks.flip_sides", "Flip Side Buttons");
        provider.add("config.gregpacks.scroll_moves_items", "Scroll Moves Items");
        provider.add("config.gregpacks.particles.low", "Low");
        provider.add("config.gregpacks.particles.normal", "Normal");
        provider.add("config.gregpacks.pack_rows.auto", "Auto");
        provider.add("config.gregpacks.tooltip.next_open", "§7Changes apply next time an OmniPack is opened");

        // Jade
        provider.add("gregpacks.jade.energy", "Energy: %s / %s EU");
        provider.add("gregpacks.jade.fluids", "Fluids:");
        provider.add("gregpacks.jade.inventory", "Inventory:");
        provider.add("config.jade.plugin_gregpacks", "GregPacks Integration");
        provider.add("config.jade.plugin_gregpacks.omnipack_provider", "OmniPack Info");
    }

    protected static void multilineLang(RegistrateLangProvider provider, String key, String multiline) {
        var lines = multiline.split("\n");
        multiLang(provider, key, lines);
    }

    protected static void multiLang(RegistrateLangProvider provider, String key, String... values) {
        for (var i = 0; i < values.length; i++) {
            provider.add(getSubKey(key, i), values[i]);
        }
    }

    protected static String getSubKey(String key, int index) {
        return key + "." + index;
    }
}
