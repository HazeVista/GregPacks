package com.astrogreg.gregpacks.common.data.config;

import com.astrogreg.gregpacks.GregPacks;
import dev.toma.configuration.Configuration;
import dev.toma.configuration.config.Config;
import dev.toma.configuration.config.ConfigHolder;
import dev.toma.configuration.config.Configurable;
import dev.toma.configuration.config.format.ConfigFormats;

@SuppressWarnings("all")
@Config(id = GregPacks.MOD_ID)
public class GregPacksConfig {

    public static GregPacksConfig INSTANCE;

    public static ConfigHolder<GregPacksConfig> CONFIG_HOLDER;

    public static void init() {
        CONFIG_HOLDER = Configuration.registerConfig(GregPacksConfig.class, ConfigFormats.yaml());
        INSTANCE = CONFIG_HOLDER.getConfigInstance();
    }

    @Configurable
    @Configurable.Comment({ "Config options for OmniPacks base values" })
    public PackValueConfigs OmniPackBaseValues = new PackValueConfigs();
    @Configurable
    @Configurable.Comment({ "Config options for Upgrade Modules" })
    public UpgradeConfigs ModuleValues = new UpgradeConfigs();
    @Configurable
    @Configurable.Comment({ "Slot locking: lock a pack slot to one item from the pack GUI" })
    public SlotLockConfigs SlotLocking = new SlotLockConfigs();
    @Configurable
    @Configurable.Comment({ "Optional TerraFirmaCraft compatibility",
            "Does nothing when TerraFirmaCraft is not installed" })
    public TFCCompatConfigs TFCCompatibility = new TFCCompatConfigs();

    public static class PackValueConfigs {

        @Configurable
        @Configurable.Comment({ "Basic OmniPack Base Values" })
        public BasicPack basicPack = new BasicPack();
        @Configurable
        @Configurable.Comment({ "Advanced OmniPack Base Values" })
        public AdvancedPack advancedPack = new AdvancedPack();
        @Configurable
        @Configurable.Comment({ "Elite OmniPack Base Values" })
        public ElitePack elitePack = new ElitePack();
        @Configurable
        @Configurable.Comment({ "Primitive OmniPack Base Values",
                "The Primitive OmniPack has no fluid or EU storage" })
        public PrimitivePack primitivePack = new PrimitivePack();
        @Configurable
        @Configurable.Synchronized
        @Configurable.Comment({
                "Maximum NBT size in bytes of one OmniPack: items, modules, charging, toolbelt, stonecutter and crafting grid together",
                "Inserts that would go over it are refused, items can always be taken out",
                "A pack already over the limit keeps working and accepts items again once it is under",
                "0 or less turns the limit off", "Default: 524288 (512 KiB)" })
        public int maxPackNbtBytes = 524_288;
        @Configurable
        @Configurable.Comment({
                "Max OmniPack NBT size in bytes that a recipe using the copy_nbt condition can copy from input to output",
                "The copied data is stored in the machine's running recipe and synced to nearby players, so keep it small",
                "Packs with NBT size greater than the limit will fail the recipe condition with a message. Nothing is lost",
                "0 or less turns the limit off", "Default: 65536 (64 KiB)" })
        public int maxCopyNbtBytes = 65_536;

        public static class BasicPack {

            @Configurable
            @Configurable.Comment({ "Base number of slots for the Basic OmniPack", "Default: 27" })
            public int basicPackItemSlots = 27;
            @Configurable
            @Configurable.Comment({ "Base fluid capacity for the Basic OmniPack in millibuckets", "Default: 32000" })
            public int basicPackFluidStorage = 32_000;
            @Configurable
            @Configurable.Comment({ "Base EU capacity for the Basic OmniPack", "Default: 200000" })
            public int basicPackEUStorage = 200_000;
            @Configurable
            @Configurable.Comment({ "Number of upgrade slots on the Basic OmniPack", "Default: 6" })
            public int basicPackUpgradeSlots = 6;
            @Configurable
            @Configurable.Comment({
                    "EU/t each charging slot item receives on the Basic OmniPack, before the charging module multiplier",
                    "Default: 128 (MV)" })
            public int basicPackChargeRate = 128;
            @Configurable
            @Configurable.Comment({ "Charging slots on the Basic OmniPack (1-9)", "Default: 1" })
            public int basicPackChargingSlots = 1;
        }

        public static class AdvancedPack {

            @Configurable
            @Configurable.Comment({ "Base number of slots for the Advanced OmniPack", "Default: 45" })
            public int advancedPackItemSlots = 45;
            @Configurable
            @Configurable.Comment({ "Base fluid capacity for the Advanced OmniPack in millibuckets",
                    "Default: 128000" })
            public int advancedPackFluidStorage = 128_000;
            @Configurable
            @Configurable.Comment({ "Base EU capacity for the Advanced OmniPack", "Default: 1000000" })
            public int advancedPackEUStorage = 1_000_000;
            @Configurable
            @Configurable.Comment({ "Number of upgrade slots on the Advanced OmniPack", "Default: 10" })
            public int advancedPackUpgradeSlots = 10;
            @Configurable
            @Configurable.Comment({
                    "EU/t each charging slot item receives on the Advanced OmniPack, before the charging module multiplier",
                    "Default: 2048 (EV)" })
            public int advancedPackChargeRate = 2_048;
            @Configurable
            @Configurable.Comment({ "Charging slots on the Advanced OmniPack (1-9)", "Default: 2" })
            public int advancedPackChargingSlots = 2;
        }

        public static class ElitePack {

            @Configurable
            @Configurable.Comment({ "Base number of slots for the Elite OmniPack", "Default: 90" })
            public int elitePackItemSlots = 90;
            @Configurable
            @Configurable.Comment({ "Base fluid capacity for the Elite OmniPack in millibuckets", "Default: 512000" })
            public int elitePackFluidStorage = 512_000;
            @Configurable
            @Configurable.Comment({ "Base EU capacity for the Elite OmniPack", "Default: 200000000" })
            public int elitePackEUStorage = 200_000_000;
            @Configurable
            @Configurable.Comment({ "Number of upgrade slots on the Elite OmniPack", "Default: 16" })
            public int elitePackUpgradeSlots = 16;
            @Configurable
            @Configurable.Comment({
                    "EU/t each charging slot item receives on the Elite OmniPack, before the charging module multiplier",
                    "Default: 131072 (ZPM)" })
            public int elitePackChargeRate = 131_072;
            @Configurable
            @Configurable.Comment({ "Charging slots on the Elite OmniPack (1-9)", "Default: 4" })
            public int elitePackChargingSlots = 4;
        }

        public static class PrimitivePack {

            @Configurable
            @Configurable.Synchronized
            @Configurable.Comment({
                    "Show the Primitive OmniPack in the creative tab, EMI and JEI",
                    "Packs that already exist keep working when this is false",
                    "Default: false" })
            public boolean primitivePackEnabled = false;
            @Configurable
            @Configurable.Comment({ "Base number of slots for the Primitive OmniPack (1 or more)", "Default: 27" })
            public int primitivePackItemSlots = 27;
            @Configurable
            @Configurable.Comment({ "Number of upgrade slots on the Primitive OmniPack (1 or more)", "Default: 4" })
            public int primitivePackUpgradeSlots = 4;
            @Configurable
            @Configurable.Synchronized
            @Configurable.Comment({
                    "Comma-separated list of module IDs the Primitive OmniPack can't take, e.g. \"charging_module_1, jetpack_module_1\"",
                    "Use the registry names (the part after gregpacks:). Unknown IDs will be logged as warnings.",
                    "Default: " +
                            "fluid_module_1, fluid_module_2, fluid_module_3, energy_module_1, energy_module_2, energy_module_3, charging_module_1, charging_module_2, charging_module_3, jetpack_module_1, jetpack_module_2" })
            public String primitivePackBlockedModules = "fluid_module_1, fluid_module_2, fluid_module_3, energy_module_1, energy_module_2, energy_module_3, charging_module_1, charging_module_2, charging_module_3, jetpack_module_1, jetpack_module_2";
        }
    }

    public static class UpgradeConfigs {

        @Configurable
        @Configurable.Comment({ "Number of slots added by the Item Capacity Module I", "Default: 9" })
        public int itemModule1Bonus = 9;
        @Configurable
        @Configurable.Comment({ "Number of slots added by the Item Capacity Module II", "Default: 18" })
        public int itemModule2Bonus = 18;
        @Configurable
        @Configurable.Comment({ "Number of slots added by the Item Capacity Module III", "Default: 27" })
        public int itemModule3Bonus = 27;
        @Configurable
        @Configurable.Comment({ "Tank multiplier for the Fluid Capacity Module I", "Default: 2.00" })
        public double fluidModule1Bonus = 2.00;
        @Configurable
        @Configurable.Comment({ "Tank multiplier for the Fluid Capacity Module II", "Default: 4.00" })
        public double fluidModule2Bonus = 4.00;
        @Configurable
        @Configurable.Comment({ "Tank multiplier for the Fluid Capacity Module III", "Default: 8.00" })
        public double fluidModule3Bonus = 8.00;
        @Configurable
        @Configurable.Comment({ "EU capacity multiplier for the Energy Capacity Module I", "Default: 1.25" })
        public double energyModule1Bonus = 1.25;
        @Configurable
        @Configurable.Comment({ "EU capacity multiplier for the Energy Capacity Module II", "Default: 1.50" })
        public double energyModule2Bonus = 1.50;
        @Configurable
        @Configurable.Comment({ "EU capacity multiplier for the Energy Capacity Module III", "Default: 2.00" })
        public double energyModule3Bonus = 2.00;
        @Configurable
        @Configurable.Comment({ "EU per tick cost of the Jetpack Module I", "Default: 6" })
        public int jetpackModule1EUCost = 6;
        @Configurable
        @Configurable.Comment({ "EU per tick cost of the Jetpack Module II while ascending at speed 3 / thrust 3",
                "Lower settings cost less (1:1 costs half), and max speed and thrust (5:5) costs about 2x this value",
                "Default: 18" })
        public int jetpackModule2EUCost = 18;
        @Configurable
        @Configurable.Comment({ "Horizontal speed of the Jetpack Module I (0.0-1.0)",
                "Not blocks per tick: actual speed grows much faster than this number", "Default: 0.15" })
        public double jetpackModule1Speed = 0.15;
        @Configurable
        @Configurable.Comment({ "Base horizontal speed of the Jetpack Module II (0.0-1.0)",
                "The real speed at speed setting 3 is two thirds of this value, and other settings scale from there",
                "Not blocks per tick: actual speed grows much faster than this number", "Default: 0.35" })
        public double jetpackModule2Speed = 0.35;
        @Configurable
        @Configurable.Comment({ "Pickup radius in blocks of the Magnet Module I", "Default: 5" })
        public int magnetModule1Radius = 5;
        @Configurable
        @Configurable.Comment({ "Max pickup radius in blocks of the Magnet Module II", "Default: 10" })
        public int magnetModule2Radius = 10;
        @Configurable
        @Configurable.Comment({ "Number of regex pattern rule lines of the Magnet Module II (1-16)", "Default: 8" })
        public int magnetModule2Rules = 8;
        @Configurable
        @Configurable.Comment({ "Charge rate multiplier of the Charging Module I", "Default: 2.00" })
        public double chargingModule1Multiplier = 2.00;
        @Configurable
        @Configurable.Comment({ "Charge rate multiplier of the Charging Module II", "Default: 4.00" })
        public double chargingModule2Multiplier = 4.00;
        @Configurable
        @Configurable.Comment({ "Charge rate multiplier of the Charging Module III", "Default: 16.00" })
        public double chargingModule3Multiplier = 16.00;
        @Configurable
        @Configurable.Synchronized
        @Configurable.Comment({
                "Lowest Charging Module tier that can charge electric tools in the toolbelt (1-3)",
                "Default: 2" })
        public int toolbeltChargingMinTier = 2;
        @Configurable
        @Configurable.Comment({ "Number of filter slots of the Void Module I (1-81)", "Default: 16" })
        public int voidModule1Slots = 16;
        @Configurable
        @Configurable.Comment({ "Number of filter slots of the Void Module II (1-81)", "Default: 36" })
        public int voidModule2Slots = 36;
        @Configurable
        @Configurable.Comment({ "Number of regex pattern rule lines of the Void Module II (1-16)", "Default: 8" })
        public int voidModule2Rules = 8;
        @Configurable
        @Configurable.Comment({ "The Feeding Module eats when the food level is below this value (1-20)",
                "20 means it eats whenever any hunger is missing", "Default: 20" })
        public int feedingModuleHungerThreshold = 20;
        @Configurable
        @Configurable.Comment({ "Ticks between Feeding Module checks (1-200)", "Default: 100" })
        public int feedingModuleInterval = 100;
        @Configurable
        @Configurable.Synchronized
        @Configurable.Comment({
                "Allow the Toolbelt Module's Auto-swap, which puts the best belt tool in your hand when you start mining",
                "False hides the toggle and turns the feature off. Auto-replace is not affected.",
                "Default: true" })
        public boolean toolbeltAutoSwapEnabled = true;
        @Configurable
        @Configurable.Synchronized
        @Configurable.Comment({
                "Comma-separated list of module IDs to disable, e.g. \"crafting_module, jetpack_module_1, jetpack_module_2\"",
                "Disabled modules can't be installed, installed copies stop working, and they are hidden from EMI/JEI.",
                "Use the registry names (the part after gregpacks:). Unknown IDs will be logged as warnings.",
                "Default: processing_module" })
        public String disabledModules = "processing_module";
    }

    public static class SlotLockConfigs {

        @Configurable
        @Configurable.Synchronized
        @Configurable.Comment({
                "Allow players to lock item slots on the pack",
                "Default: true" })
        public boolean enabled = true;
    }

    public static class TFCCompatConfigs {

        @Configurable
        @Configurable.Synchronized
        @Configurable.Comment({
                "Master switch for all TerraFirmaCraft integration. Does nothing if TFC isn't part of your pack.",
                "False will turn off all integration.", "Default: true" })
        public boolean enabled = true;
        @Configurable
        @Configurable.Synchronized
        @Configurable.Comment({ "Packs refuse items that TerraFirmaCraft sizes as Huge",
                "The Oversize Module lets a pack hold them and is disabled if false.",
                "Default: true" })
        public boolean blockHugeItems = true;
        @Configurable
        @Configurable.Comment({ "The Feeding Module also eats from TFC Lunch Boxes", "Default: true" })
        public boolean lunchBoxFeeding = true;
        @Configurable
        @Configurable.Comment({
                "Also eat from TFC Lunch Boxes in the player's inventory, not only those inside the pack",
                "Default: true" })
        public boolean lunchBoxesInInventory = true;
        @Configurable
        @Configurable.Comment({ "Eat food from lunch boxes before loose food in the pack",
                "Loose food is eaten first by default so the preserved food in lunch boxes lasts longer",
                "Default: false" })
        public boolean lunchBoxFoodFirst = false;
        @Configurable
        @Configurable.Comment({ "Allow the Feeding Module to eat rotten food, with TFC's usual bad effects",
                "Default: false" })
        public boolean eatRottenFood = false;
        @Configurable
        @Configurable.Comment({
                "Only eat TFC food when the player is missing at least as much hunger as the food restores",
                "Default: true" })
        public boolean avoidWastingFood = true;
    }
}
