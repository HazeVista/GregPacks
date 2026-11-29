package com.astrogreg.gregpacks.config;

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
        @Configurable.Comment({ "Base EU per tick cost of the Jetpack Module II",
                "Traveling at max speed will cost 4x this value", "Default: 18" })
        public int jetpackModule2EUCost = 18;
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
        @Configurable.Comment({ "Number of filter slots of the Void Module I (1-81)", "Default: 16" })
        public int voidModule1Slots = 16;
        @Configurable
        @Configurable.Comment({ "Number of filter slots of the Void Module II (1-81)", "Default: 36" })
        public int voidModule2Slots = 36;
        @Configurable
        @Configurable.Comment({ "Number of regex pattern rule lines of the Void Module II (1-16)", "Default: 8" })
        public int voidModule2Rules = 8;
        @Configurable
        @Configurable.Synchronized
        @Configurable.Comment({
                "Comma-separated list of module IDs to disable, e.g. \"crafting_module, jetpack_module_1, jetpack_module_2\"",
                "Disabled modules can't be installed, installed copies stop working, and they are hidden from EMI/JEI.",
                "Use the registry names (the part after gregpacks:). Unknown IDs will be logged as warnings.",
                "Default: empty (nothing disabled)" })
        public String disabledModules = "";
    }
}
