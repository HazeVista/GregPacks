package com.astrogreg.gregpacks.common.data.upgrade;

import net.minecraft.world.item.ItemStack;

import com.astrogreg.gregpacks.common.data.config.DisabledModules;
import com.astrogreg.gregpacks.common.data.config.GregPacksConfig;
import com.astrogreg.gregpacks.common.data.config.helpers.FeedingConfigHelper;
import com.astrogreg.gregpacks.common.data.config.helpers.MagnetConfigHelper;
import com.astrogreg.gregpacks.common.data.config.helpers.VoidConfigHelper;
import com.astrogreg.gregpacks.common.data.energy.OmniPackCharger;
import com.astrogreg.gregpacks.common.data.inventory.OmniPackInventory;
import com.astrogreg.gregpacks.common.data.item.OmniPackTier;
import com.astrogreg.gregpacks.common.data.item.UpgradeItem;

import java.util.EnumSet;
import java.util.Set;

public class UpgradeEffects {

    private final Set<UpgradeType> installed;

    public final int totalSlots;
    public final int totalFluidStorage;
    public final long totalEnergyStorage;
    public final int magnetRadius;
    public final ItemStack magnetModule;
    public final boolean hasFeeding;
    public final ItemStack feedingModule;
    public final boolean hasMaintenance;
    public final boolean hasJetpack1;
    public final boolean hasJetpack2;
    public final boolean hasCrafting;
    public final boolean hasStoneCutter;
    public final boolean hasProcessing;
    public final boolean hasCharging;
    public final long chargeRatePerItem;
    public final int chargingSlots;
    public final boolean hasVoid;
    public final boolean hasVoidInverse;
    public final int voidSlots;
    public final int voidRules;
    public final ItemStack voidModule;
    public final boolean hasToolbelt;
    public final boolean hasOversize;

    public UpgradeEffects(OmniPackTier tier, OmniPackInventory upgradeInventory) {
        this.installed = collectInstalled(upgradeInventory);

        GregPacksConfig.UpgradeConfigs cfg = GregPacksConfig.INSTANCE.ModuleValues;

        int bonusSlots = 0;
        if (installed.contains(UpgradeType.ITEM_CAPACITY_I)) bonusSlots += cfg.itemModule1Bonus;
        if (installed.contains(UpgradeType.ITEM_CAPACITY_II)) bonusSlots += cfg.itemModule2Bonus;
        if (installed.contains(UpgradeType.ITEM_CAPACITY_III)) bonusSlots += cfg.itemModule3Bonus;
        this.totalSlots = tier.defaultSlots + bonusSlots;

        double fluidMultiplier = 1.0;
        if (installed.contains(UpgradeType.FLUID_CAPACITY_I)) fluidMultiplier *= cfg.fluidModule1Bonus;
        if (installed.contains(UpgradeType.FLUID_CAPACITY_II)) fluidMultiplier *= cfg.fluidModule2Bonus;
        if (installed.contains(UpgradeType.FLUID_CAPACITY_III)) fluidMultiplier *= cfg.fluidModule3Bonus;
        this.totalFluidStorage = (int) (tier.defaultFluidStorage * fluidMultiplier);

        double energyMultiplier = 1.0;
        if (installed.contains(UpgradeType.ENERGY_CAPACITY_I)) energyMultiplier *= cfg.energyModule1Bonus;
        if (installed.contains(UpgradeType.ENERGY_CAPACITY_II)) energyMultiplier *= cfg.energyModule2Bonus;
        if (installed.contains(UpgradeType.ENERGY_CAPACITY_III)) energyMultiplier *= cfg.energyModule3Bonus;
        this.totalEnergyStorage = (long) (tier.defaultEnergyStorage * energyMultiplier);

        this.magnetModule = MagnetConfigHelper.findModule(upgradeInventory);
        if (installed.contains(UpgradeType.MAGNET_II))
            this.magnetRadius = MagnetConfigHelper.getRange(magnetModule, cfg.magnetModule2Radius);
        else if (installed.contains(UpgradeType.MAGNET_I)) this.magnetRadius = cfg.magnetModule1Radius;
        else this.magnetRadius = 0;

        this.hasFeeding = installed.contains(UpgradeType.FEEDING);
        this.feedingModule = hasFeeding ? FeedingConfigHelper.findModule(upgradeInventory) : ItemStack.EMPTY;
        this.hasMaintenance = installed.contains(UpgradeType.MAINTENANCE);
        this.hasJetpack1 = installed.contains(UpgradeType.JETPACK_I);
        this.hasJetpack2 = installed.contains(UpgradeType.JETPACK_II);
        this.hasCrafting = installed.contains(UpgradeType.CRAFTING);
        this.hasStoneCutter = installed.contains(UpgradeType.STONECUTTER);
        this.hasProcessing = installed.contains(UpgradeType.PROCESSING);

        double chargeMult = 0.0;
        if (installed.contains(UpgradeType.CHARGING_III)) chargeMult = cfg.chargingModule3Multiplier;
        else if (installed.contains(UpgradeType.CHARGING_II)) chargeMult = cfg.chargingModule2Multiplier;
        else if (installed.contains(UpgradeType.CHARGING_I)) chargeMult = cfg.chargingModule1Multiplier;
        this.hasCharging = installed.contains(UpgradeType.CHARGING_I) ||
                installed.contains(UpgradeType.CHARGING_II) || installed.contains(UpgradeType.CHARGING_III);
        this.chargeRatePerItem = hasCharging ? Math.max(0L, Math.round(baseChargeRate(tier) * chargeMult)) : 0L;
        this.chargingSlots = hasCharging ? chargingSlotsFor(tier) : 0;

        boolean void1 = installed.contains(UpgradeType.VOID_I);
        boolean void2 = installed.contains(UpgradeType.VOID_II);
        this.hasVoid = void1 || void2;
        this.hasVoidInverse = void2;
        if (void2) this.voidSlots = VoidConfigHelper.clampSlots(cfg.voidModule2Slots);
        else if (void1) this.voidSlots = VoidConfigHelper.clampSlots(cfg.voidModule1Slots);
        else this.voidSlots = 0;
        this.voidRules = void2 ? VoidConfigHelper.clampRules(cfg.voidModule2Rules) : 0;
        this.voidModule = hasVoid ? VoidConfigHelper.findModule(upgradeInventory) : ItemStack.EMPTY;
        this.hasToolbelt = installed.contains(UpgradeType.TOOLBELT);
        this.hasOversize = installed.contains(UpgradeType.OVERSIZE);
    }

    private static long baseChargeRate(OmniPackTier tier) {
        var base = GregPacksConfig.INSTANCE.OmniPackBaseValues;
        return switch (tier) {
            case ADVANCED -> base.advancedPack.advancedPackChargeRate;
            case ELITE -> base.elitePack.elitePackChargeRate;
            case PRIMITIVE -> 0L;
            default -> base.basicPack.basicPackChargeRate;
        };
    }

    public static int chargingSlotsFor(OmniPackTier tier) {
        var base = GregPacksConfig.INSTANCE.OmniPackBaseValues;
        int n = switch (tier) {
            case ADVANCED -> base.advancedPack.advancedPackChargingSlots;
            case ELITE -> base.elitePack.elitePackChargingSlots;
            default -> base.basicPack.basicPackChargingSlots;
        };
        return Math.max(1, Math.min(n, OmniPackCharger.MAX_SLOTS));
    }

    public static boolean hasInstalled(OmniPackInventory upgradeInventory, UpgradeType type) {
        return collectInstalled(upgradeInventory).contains(type);
    }

    public boolean has(UpgradeType type) {
        return installed.contains(type);
    }

    private static Set<UpgradeType> collectInstalled(OmniPackInventory inv) {
        Set<UpgradeType> result = EnumSet.noneOf(UpgradeType.class);
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack stack = inv.getItem(i);
            if (!stack.isEmpty() && stack.getItem() instanceof UpgradeItem upgradeItem) {
                UpgradeType type = upgradeItem.getUpgradeType();
                // Disabled modules are inert aside from Item Capacity modules since
                // ignoring them would shrink existing packs and delete excess items
                if (DisabledModules.isDisabled(stack) && type.category() != UpgradeCategory.ITEM_CAPACITY) continue;
                result.add(type);
            }
        }
        return result;
    }
}
