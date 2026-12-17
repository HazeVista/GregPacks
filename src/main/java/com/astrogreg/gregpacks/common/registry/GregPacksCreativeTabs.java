package com.astrogreg.gregpacks.common.registry;

import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

import com.astrogreg.gregpacks.GregPacks;
import com.astrogreg.gregpacks.common.data.block.GregPacksBlocks;
import com.astrogreg.gregpacks.common.data.config.DisabledModules;
import com.astrogreg.gregpacks.common.data.item.GregPacksItems;
import com.astrogreg.gregpacks.common.data.item.GregPacksUpgrades;

@SuppressWarnings("all")
public class GregPacksCreativeTabs {

    public static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister
            .create(Registries.CREATIVE_MODE_TAB, GregPacks.MOD_ID);

    public static final RegistryObject<CreativeModeTab> MAIN = TABS.register("main",
            () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.gregpacks.main"))
                    .icon(() -> new ItemStack(GregPacksBlocks.BASIC_OMNIPACK_BLOCK.asItem()))
                    .displayItems((params, output) -> {
                        // Packs
                        acceptPack(output, GregPacksBlocks.PRIMITIVE_OMNIPACK_BLOCK.asItem());
                        acceptPack(output, GregPacksBlocks.BASIC_OMNIPACK_BLOCK.asItem());
                        acceptPack(output, GregPacksBlocks.ADVANCED_OMNIPACK_BLOCK.asItem());
                        acceptPack(output, GregPacksBlocks.ELITE_OMNIPACK_BLOCK.asItem());

                        // Modules, grouped by category
                        acceptModule(output, GregPacksUpgrades.ITEM_CAPACITY_I);
                        acceptModule(output, GregPacksUpgrades.ITEM_CAPACITY_II);
                        acceptModule(output, GregPacksUpgrades.ITEM_CAPACITY_III);
                        acceptModule(output, GregPacksUpgrades.FLUID_CAPACITY_I);
                        acceptModule(output, GregPacksUpgrades.FLUID_CAPACITY_II);
                        acceptModule(output, GregPacksUpgrades.FLUID_CAPACITY_III);
                        acceptModule(output, GregPacksUpgrades.ENERGY_CAPACITY_I);
                        acceptModule(output, GregPacksUpgrades.ENERGY_CAPACITY_II);
                        acceptModule(output, GregPacksUpgrades.ENERGY_CAPACITY_III);
                        acceptModule(output, GregPacksUpgrades.CHARGING_MODULE_I);
                        acceptModule(output, GregPacksUpgrades.CHARGING_MODULE_II);
                        acceptModule(output, GregPacksUpgrades.CHARGING_MODULE_III);
                        acceptModule(output, GregPacksUpgrades.VOID_MODULE_I);
                        acceptModule(output, GregPacksUpgrades.VOID_MODULE_II);
                        acceptModule(output, GregPacksUpgrades.TOOLBELT_MODULE);
                        acceptModule(output, GregPacksUpgrades.CRAFTING_MODULE);
                        acceptModule(output, GregPacksUpgrades.STONECUTTER_MODULE);
                        acceptModule(output, GregPacksUpgrades.FEEDING_MODULE);
                        acceptModule(output, GregPacksUpgrades.JETPACK_MODULE_I);
                        acceptModule(output, GregPacksUpgrades.JETPACK_MODULE_II);
                        acceptModule(output, GregPacksUpgrades.MAINTENANCE_MODULE);
                        acceptModule(output, GregPacksUpgrades.MAGNET_MODULE_I);
                        acceptModule(output, GregPacksUpgrades.MAGNET_MODULE_II);
                        acceptModule(output, GregPacksUpgrades.PROCESSING_MODULE);
                        acceptModule(output, GregPacksUpgrades.OVERSIZE_MODULE);

                        // Module bases
                        output.accept(GregPacksItems.LV_MODULE_BASE);
                        output.accept(GregPacksItems.MV_MODULE_BASE);
                        output.accept(GregPacksItems.HV_MODULE_BASE);
                        output.accept(GregPacksItems.EV_MODULE_BASE);
                        output.accept(GregPacksItems.IV_MODULE_BASE);
                        output.accept(GregPacksItems.LUV_MODULE_BASE);

                        // Molds
                        output.accept(GregPacksItems.MODULE_EXTRUDER_MOLD);
                        output.accept(GregPacksItems.MODULE_CASTING_MOLD);
                    })
                    .build());

    private static void acceptPack(CreativeModeTab.Output output, Item item) {
        if (!GregPacksBlocks.isPrimitiveHidden(item)) output.accept(item);
    }

    private static void acceptModule(CreativeModeTab.Output output, ItemLike item) {
        ItemStack stack = new ItemStack(item);
        if (!DisabledModules.isDisabled(stack)) output.accept(stack);
    }
}
