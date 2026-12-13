package com.astrogreg.gregpacks.common.data.item;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import com.astrogreg.gregpacks.common.data.config.DisabledModules;
import com.astrogreg.gregpacks.common.data.config.GregPacksConfig;
import com.astrogreg.gregpacks.common.data.config.helpers.ChargingConfigHelper;
import com.astrogreg.gregpacks.common.data.config.helpers.JetpackConfigHelper;
import com.astrogreg.gregpacks.common.data.config.helpers.MagnetConfigHelper;
import com.astrogreg.gregpacks.common.data.config.helpers.ToolbeltConfigHelper;
import com.astrogreg.gregpacks.common.data.config.helpers.VoidConfigHelper;
import com.astrogreg.gregpacks.common.data.upgrade.UpgradeCategory;
import com.astrogreg.gregpacks.common.data.upgrade.UpgradeType;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.math.BigDecimal;
import java.util.List;

/**
 * Base class for all OmniPack upgrade modules.
 * Only one upgrade per {@link UpgradeCategory} can be installed.
 */
public class UpgradeItem extends Item {

    private final UpgradeType upgradeType;
    private final String descriptionKey;

    public UpgradeItem(UpgradeType upgradeType, String descriptionKey) {
        super(new Item.Properties().stacksTo(1));
        this.upgradeType = upgradeType;
        this.descriptionKey = descriptionKey;
    }

    public UpgradeType getUpgradeType() {
        return upgradeType;
    }

    @Override
    public void appendHoverText(@NotNull ItemStack stack, @Nullable Level level,
                                @NotNull List<Component> tooltipComponents, @NotNull TooltipFlag isAdvanced) {
        tooltipComponents.add(Component.translatable(descriptionKey));
        Component effect = effectLine(stack);
        if (effect != null) tooltipComponents.add(effect);

        if (upgradeType == UpgradeType.MAGNET_II) {
            tooltipComponents.add(Component.translatable(MagnetConfigHelper.isFilterOn(stack) ?
                    "item.gregpacks.module.tooltip.filter_active" : "item.gregpacks.module.tooltip.filter_inactive"));
        }

        if (upgradeType == UpgradeType.TOOLBELT) {
            tooltipComponents.add(Component.translatable(ToolbeltConfigHelper.isAutoReplace(stack) ?
                    "item.gregpacks.module.tooltip.auto_replace_on" :
                    "item.gregpacks.module.tooltip.auto_replace_off"));
            if (GregPacksConfig.INSTANCE != null && GregPacksConfig.INSTANCE.ModuleValues.toolbeltAutoSwapEnabled) {
                tooltipComponents.add(Component.translatable(ToolbeltConfigHelper.isAutoSwap(stack) ?
                        "item.gregpacks.module.tooltip.auto_swap_on" :
                        "item.gregpacks.module.tooltip.auto_swap_off"));
            }
        }

        if (ChargingConfigHelper.offersBeltCharging(stack)) {
            tooltipComponents.add(Component.translatable(ChargingConfigHelper.isBeltToggleOn(stack) ?
                    "item.gregpacks.module.tooltip.belt_charging_on" :
                    "item.gregpacks.module.tooltip.belt_charging_off"));
        }

        // Jetpack II: live drain from the module speed/thrust settings
        if (upgradeType == UpgradeType.JETPACK_II && GregPacksConfig.INSTANCE != null) {
            int cost = GregPacksConfig.INSTANCE.ModuleValues.jetpackModule2EUCost;
            int speed = JetpackConfigHelper.getSpeed(stack);
            int thrust = JetpackConfigHelper.getThrust(stack);
            tooltipComponents.add(Component.translatable("item.gregpacks.module.tooltip.jetpack_ascend",
                    String.valueOf(JetpackConfigHelper.ascendCost(cost, speed, thrust))));
            tooltipComponents.add(Component.translatable("item.gregpacks.module.tooltip.jetpack_hover",
                    String.valueOf(JetpackConfigHelper.hoverCost(cost, speed, thrust))));
        }

        if (DisabledModules.isDisabled(stack)) {
            tooltipComponents.add(Component.translatable("message.gregpacks.module_disabled"));
        }
    }

    // Reads the client's config values
    @Nullable
    private Component effectLine(ItemStack stack) {
        if (GregPacksConfig.INSTANCE == null) return null;
        GregPacksConfig.UpgradeConfigs cfg = GregPacksConfig.INSTANCE.ModuleValues;

        return switch (upgradeType) {
            case ITEM_CAPACITY_I -> slots(cfg.itemModule1Bonus);
            case ITEM_CAPACITY_II -> slots(cfg.itemModule2Bonus);
            case ITEM_CAPACITY_III -> slots(cfg.itemModule3Bonus);

            case FLUID_CAPACITY_I -> fluid(cfg.fluidModule1Bonus);
            case FLUID_CAPACITY_II -> fluid(cfg.fluidModule2Bonus);
            case FLUID_CAPACITY_III -> fluid(cfg.fluidModule3Bonus);

            case ENERGY_CAPACITY_I -> energy(cfg.energyModule1Bonus);
            case ENERGY_CAPACITY_II -> energy(cfg.energyModule2Bonus);
            case ENERGY_CAPACITY_III -> energy(cfg.energyModule3Bonus);

            case MAGNET_I -> radius(cfg.magnetModule1Radius);
            case MAGNET_II -> radius(MagnetConfigHelper.getRange(stack, cfg.magnetModule2Radius));

            case JETPACK_I -> cost(cfg.jetpackModule1EUCost);

            case CHARGING_I -> chargeMult(cfg.chargingModule1Multiplier);
            case CHARGING_II -> chargeMult(cfg.chargingModule2Multiplier);
            case CHARGING_III -> chargeMult(cfg.chargingModule3Multiplier);

            case VOID_I -> voidSlots(cfg.voidModule1Slots);
            case VOID_II -> voidSlots(cfg.voidModule2Slots);

            default -> null;
        };
    }

    private static Component slots(int v) {
        return Component.translatable("item.gregpacks.module.tooltip.item_slots", String.valueOf(v));
    }

    private static Component fluid(double v) {
        return Component.translatable("item.gregpacks.module.tooltip.fluid_multiplier", fmt(v));
    }

    private static Component energy(double v) {
        return Component.translatable("item.gregpacks.module.tooltip.energy_multiplier", fmt(v));
    }

    private static Component radius(int v) {
        return Component.translatable("item.gregpacks.module.tooltip.magnet_radius", String.valueOf(v));
    }

    private static Component chargeMult(double v) {
        return Component.translatable("item.gregpacks.module.tooltip.charge_multiplier", fmt(v));
    }

    private static Component voidSlots(int v) {
        return Component.translatable("item.gregpacks.module.tooltip.void_slots",
                String.valueOf(VoidConfigHelper.clampSlots(v)));
    }

    private static Component cost(int v) {
        return Component.translatable("item.gregpacks.module.tooltip.energy_cost", String.valueOf(v));
    }

    // remove trailing zeros
    private static String fmt(double v) {
        String s = BigDecimal.valueOf(v).stripTrailingZeros().toPlainString();
        return s.contains(".") ? s : s + ".0";
    }
}
