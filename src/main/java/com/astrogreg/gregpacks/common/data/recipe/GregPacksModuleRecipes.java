package com.astrogreg.gregpacks.common.data.recipe;

import com.gregtechceu.gtceu.api.data.chemical.material.stack.MaterialEntry;
import com.gregtechceu.gtceu.common.data.GTItems;
import com.gregtechceu.gtceu.common.data.GTMachines;
import com.gregtechceu.gtceu.data.recipe.CustomTags;
import com.gregtechceu.gtceu.data.recipe.VanillaRecipeHelper;

import net.minecraft.data.recipes.FinishedRecipe;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;

import com.astrogreg.gregpacks.GregPacks;
import com.astrogreg.gregpacks.common.data.config.DisabledModules;
import com.astrogreg.gregpacks.common.data.item.GregPacksItems;
import com.astrogreg.gregpacks.common.data.item.GregPacksUpgrades;

import java.util.function.Consumer;

import static com.astrogreg.gregpacks.common.data.item.GregPacksUpgrades.VOID_MODULE_II;
import static com.gregtechceu.gtceu.api.data.tag.TagPrefix.*;
import static com.gregtechceu.gtceu.common.data.GTMaterials.*;
import static com.gregtechceu.gtceu.common.data.GTRecipeTypes.ASSEMBLER_RECIPES;

@SuppressWarnings("all")
public class GregPacksModuleRecipes {

    public static void init(Consumer<FinishedRecipe> provider) {
        DisabledModules.validate();

        // Item Modules
        if (on("item_module_1")) {
            VanillaRecipeHelper.addShapedRecipe(provider, true,
                    GregPacks.id("item_module_1"), new ItemStack(GregPacksUpgrades.ITEM_CAPACITY_I),
                    "ABA", "CDC", "ABA",
                    'A', new MaterialEntry(cableGtSingle, Tin),
                    'B', GTMachines.WOODEN_CRATE.asStack(),
                    'C', GTItems.CONVEYOR_MODULE_LV,
                    'D', GregPacksItems.LV_MODULE_BASE);
        }

        if (on("item_module_2")) {
            ASSEMBLER_RECIPES.recipeBuilder(GregPacks.id("item_module_2"))
                    .inputItems(GregPacksItems.HV_MODULE_BASE)
                    .inputItems(CustomTags.HV_CIRCUITS)
                    .inputItems(GTMachines.STAINLESS_STEEL_CRATE)
                    .inputItems(GTItems.CONVEYOR_MODULE_HV)
                    .inputItems(cableGtSingle, Gold, 4)
                    .outputItems(GregPacksUpgrades.ITEM_CAPACITY_II)
                    .circuitMeta(32)
                    .duration(100)
                    .EUt(480)
                    .addMaterialInfo(true)
                    .save(provider);
        }

        if (on("item_module_3")) {
            ASSEMBLER_RECIPES.recipeBuilder(GregPacks.id("item_module_3"))
                    .inputItems(GregPacksItems.IV_MODULE_BASE)
                    .inputItems(CustomTags.IV_CIRCUITS)
                    .inputItems(GTMachines.TUNGSTENSTEEL_CRATE)
                    .inputItems(GTItems.CONVEYOR_MODULE_IV)
                    .inputItems(cableGtSingle, Platinum, 4)
                    .outputItems(GregPacksUpgrades.ITEM_CAPACITY_III)
                    .circuitMeta(32)
                    .duration(100)
                    .EUt(7680)
                    .addMaterialInfo(true)
                    .save(provider);
        }

        // Fluid Modules
        if (on("fluid_module_1")) {
            VanillaRecipeHelper.addShapedRecipe(provider, true,
                    GregPacks.id("fluid_module_1"), new ItemStack(GregPacksUpgrades.FLUID_CAPACITY_I),
                    "ABA", "CDC", "ABA",
                    'A', new MaterialEntry(cableGtSingle, Tin),
                    'B', GTMachines.WOODEN_DRUM.asStack(),
                    'C', GTItems.ELECTRIC_PUMP_LV,
                    'D', GregPacksItems.LV_MODULE_BASE);
        }

        if (on("fluid_module_2")) {
            ASSEMBLER_RECIPES.recipeBuilder(GregPacks.id("fluid_module_2"))
                    .inputItems(GregPacksItems.EV_MODULE_BASE)
                    .inputItems(CustomTags.EV_CIRCUITS)
                    .inputItems(GTMachines.TITANIUM_DRUM)
                    .inputItems(GTItems.ELECTRIC_PUMP_EV)
                    .inputItems(cableGtSingle, Aluminium, 4)
                    .outputItems(GregPacksUpgrades.FLUID_CAPACITY_II)
                    .circuitMeta(32)
                    .duration(100)
                    .EUt(1920)
                    .addMaterialInfo(true)
                    .save(provider);
        }

        if (on("fluid_module_3")) {
            ASSEMBLER_RECIPES.recipeBuilder(GregPacks.id("fluid_module_3"))
                    .inputItems(GregPacksItems.LUV_MODULE_BASE)
                    .inputItems(CustomTags.LuV_CIRCUITS)
                    .inputItems(GTMachines.TUNGSTENSTEEL_DRUM)
                    .inputItems(GTItems.ELECTRIC_PUMP_LuV)
                    .inputItems(cableGtSingle, NiobiumTitanium, 4)
                    .outputItems(GregPacksUpgrades.FLUID_CAPACITY_III)
                    .circuitMeta(32)
                    .duration(100)
                    .EUt(30720)
                    .addMaterialInfo(true)
                    .save(provider);
        }

        // Energy Modules
        if (on("energy_module_1")) {
            VanillaRecipeHelper.addShapedRecipe(provider, true,
                    GregPacks.id("energy_module_1"), new ItemStack(GregPacksUpgrades.ENERGY_CAPACITY_I),
                    "ABA", "CDC", "ABA",
                    'A', new MaterialEntry(cableGtSingle, Tin),
                    'B', new MaterialEntry(plate, BatteryAlloy),
                    'C', CustomTags.LV_BATTERIES,
                    'D', GregPacksItems.LV_MODULE_BASE);
        }

        if (on("energy_module_2")) {
            ASSEMBLER_RECIPES.recipeBuilder(GregPacks.id("energy_module_2"))
                    .inputItems(GregPacksItems.EV_MODULE_BASE)
                    .inputItems(CustomTags.EV_CIRCUITS)
                    .inputItems(CustomTags.EV_BATTERIES)
                    .inputItems(plate, BatteryAlloy)
                    .inputItems(cableGtSingle, Aluminium, 4)
                    .outputItems(GregPacksUpgrades.ENERGY_CAPACITY_II)
                    .circuitMeta(32)
                    .duration(100)
                    .EUt(1920)
                    .addMaterialInfo(true)
                    .save(provider);
        }

        if (on("energy_module_3")) {
            ASSEMBLER_RECIPES.recipeBuilder(GregPacks.id("energy_module_3"))
                    .inputItems(GregPacksItems.LUV_MODULE_BASE)
                    .inputItems(CustomTags.LuV_CIRCUITS)
                    .inputItems(CustomTags.LuV_BATTERIES)
                    .inputItems(plate, BatteryAlloy)
                    .inputItems(cableGtSingle, NiobiumTitanium, 4)
                    .outputItems(GregPacksUpgrades.ENERGY_CAPACITY_III)
                    .circuitMeta(32)
                    .duration(100)
                    .EUt(30720)
                    .addMaterialInfo(true)
                    .save(provider);
        }

        // Charging Modules
        if (on("charging_module_1")) {
            VanillaRecipeHelper.addShapedRecipe(provider, true,
                    GregPacks.id("charging_module_1"), new ItemStack(GregPacksUpgrades.CHARGING_MODULE_I),
                    "BAB", "BDB", "CAC",
                    'A', CustomTags.LV_CIRCUITS,
                    'B', new MaterialEntry(wireGtQuadruple, Tin),
                    'C', new MaterialEntry(cableGtSingle, Tin),
                    'D', GregPacksItems.LV_MODULE_BASE);
        }

        if (on("charging_module_2")) {
            ASSEMBLER_RECIPES.recipeBuilder(GregPacks.id("charging_module_2"))
                    .inputItems(CustomTags.HV_CIRCUITS, 2)
                    .inputItems(GregPacksItems.HV_MODULE_BASE)
                    .inputItems(wireGtQuadruple, Gold, 4)
                    .inputItems(cableGtSingle, Gold, 2)
                    .outputItems(GregPacksUpgrades.CHARGING_MODULE_II)
                    .circuitMeta(32)
                    .duration(200)
                    .EUt(30)
                    .addMaterialInfo(true)
                    .save(provider);
        }

        if (on("charging_module_3")) {
            ASSEMBLER_RECIPES.recipeBuilder(GregPacks.id("charging_module_3"))
                    .inputItems(CustomTags.LuV_CIRCUITS, 2)
                    .inputItems(GregPacksItems.LUV_MODULE_BASE)
                    .inputItems(wireGtQuadruple, NiobiumTitanium, 4)
                    .inputItems(cableGtSingle, NiobiumTitanium, 2)
                    .outputItems(GregPacksUpgrades.CHARGING_MODULE_III)
                    .circuitMeta(32)
                    .duration(200)
                    .EUt(30)
                    .addMaterialInfo(true)
                    .save(provider);
        }

        // Passive Modules
        if (on("magnet_module_1")) {
            VanillaRecipeHelper.addShapedRecipe(provider, true,
                    GregPacks.id("magnet_module_1"), new ItemStack(GregPacksUpgrades.MAGNET_MODULE_I),
                    "ABA", "CDC", "ABA",
                    'A', new MaterialEntry(rod, SteelMagnetic),
                    'B', new MaterialEntry(plate, Gold),
                    'C', new MaterialEntry(cableGtSingle, Tin),
                    'D', GregPacksItems.LV_MODULE_BASE);
        }

        if (on("magnet_module_2") && on("magnet_module_1")) {
            ASSEMBLER_RECIPES.recipeBuilder(GregPacks.id("magnet_module_2"))
                    .inputItems(GregPacksUpgrades.MAGNET_MODULE_I)
                    .inputItems(GregPacksItems.MV_MODULE_BASE)
                    .inputItems(GTItems.FIELD_GENERATOR_LV)
                    .inputItems(cableGtSingle, Copper, 2)
                    .outputItems(GregPacksUpgrades.MAGNET_MODULE_II)
                    .circuitMeta(32)
                    .duration(200)
                    .EUt(30)
                    .addMaterialInfo(true)
                    .save(provider);
        }

        if (on("feeding_module")) {
            VanillaRecipeHelper.addShapedRecipe(provider, true,
                    GregPacks.id("feeding_module"), new ItemStack(GregPacksUpgrades.FEEDING_MODULE),
                    "ABA", "CDC", "ABA",
                    'A', new MaterialEntry(cableGtSingle, Tin),
                    'B', new MaterialEntry(rod, Iron),
                    'C', GTItems.ROBOT_ARM_LV,
                    'D', GregPacksItems.LV_MODULE_BASE);
        }

        if (on("maintenance_module")) {
            VanillaRecipeHelper.addShapedRecipe(provider, true,
                    GregPacks.id("maintenance_module"), new ItemStack(GregPacksUpgrades.MAINTENANCE_MODULE),
                    "ABA", "CDC", "ABA",
                    'A', CustomTags.LV_CIRCUITS,
                    'B', new MaterialEntry(cableGtSingle, Tin),
                    'C', GTItems.ROBOT_ARM_LV,
                    'D', GregPacksItems.LV_MODULE_BASE);
        }

        // Active Modules
        if (on("jetpack_module_1")) {
            ASSEMBLER_RECIPES.recipeBuilder(GregPacks.id("jetpack_module_1"))
                    .inputItems(GregPacksItems.HV_MODULE_BASE)
                    .inputItems(CustomTags.HV_CIRCUITS, 2)
                    .inputItems(GTItems.POWER_THRUSTER, 2)
                    .inputItems(cableGtSingle, Gold, 2)
                    .outputItems(GregPacksUpgrades.JETPACK_MODULE_I)
                    .circuitMeta(32)
                    .duration(200)
                    .EUt(120)
                    .addMaterialInfo(true)
                    .save(provider);
        }

        if (on("jetpack_module_2") && on("jetpack_module_1")) {
            ASSEMBLER_RECIPES.recipeBuilder(GregPacks.id("jetpack_module_2"))
                    .inputItems(GregPacksUpgrades.JETPACK_MODULE_I)
                    .inputItems(GregPacksItems.IV_MODULE_BASE)
                    .inputItems(CustomTags.LuV_CIRCUITS, 2)
                    .inputItems(GTItems.POWER_THRUSTER_ADVANCED, 2)
                    .inputItems(cableGtSingle, Platinum, 2)
                    .outputItems(GregPacksUpgrades.JETPACK_MODULE_II)
                    .circuitMeta(32)
                    .duration(200)
                    .EUt(7680)
                    .addMaterialInfo(true)
                    .save(provider);
        }

        if (on("void_module_1")) {
            VanillaRecipeHelper.addShapedRecipe(provider, true,
                    GregPacks.id("void_module_1"), new ItemStack(GregPacksUpgrades.VOID_MODULE_I),
                    "ABA", "CDC", "AEA",
                    'A', new MaterialEntry(cableGtSingle, Tin),
                    'B', Items.ENDER_PEARL,
                    'C', CustomTags.LV_CIRCUITS,
                    'D', GregPacksItems.LV_MODULE_BASE,
                    'E', GTMachines.WOODEN_CRATE.asStack());
        }

        if (on("void_module_2") && on("void_module_1")) {
            ASSEMBLER_RECIPES.recipeBuilder(GregPacks.id("void_module_2"))
                    .inputItems(GregPacksUpgrades.VOID_MODULE_I)
                    .inputItems(GTItems.SENSOR_MV)
                    .inputItems(CustomTags.MV_CIRCUITS)
                    .inputItems(cableGtDouble, Copper, 2)
                    .outputItems(VOID_MODULE_II)
                    .circuitMeta(32)
                    .duration(200)
                    .EUt(120)
                    .addMaterialInfo(true)
                    .save(provider);
        }

        if (on("crafting_module")) {
            VanillaRecipeHelper.addShapelessRecipe(provider, GregPacks.id("crafting_module"),
                    new ItemStack(GregPacksUpgrades.CRAFTING_MODULE), GregPacksItems.LV_MODULE_BASE,
                    Blocks.CRAFTING_TABLE);
        }

        if (on("stonecutter_module")) {
            VanillaRecipeHelper.addShapelessRecipe(provider, GregPacks.id("stone_cutter_module"),
                    new ItemStack(GregPacksUpgrades.STONECUTTER_MODULE), GregPacksItems.LV_MODULE_BASE,
                    Blocks.STONECUTTER);
        }

        if (on("processing_module")) {
            ASSEMBLER_RECIPES.recipeBuilder(GregPacks.id("processing_module"))
                    .inputItems(GregPacksItems.HV_MODULE_BASE)
                    .inputItems(CustomTags.EV_CIRCUITS, 2)
                    .inputItems(GTItems.ROBOT_ARM_LV, 2)
                    .inputItems(cableGtSingle, Gold, 4)
                    .outputItems(GregPacksUpgrades.PROCESSING_MODULE)
                    .circuitMeta(32)
                    .duration(200)
                    .EUt(480)
                    .addMaterialInfo(true)
                    .save(provider);
        }
    }

    // true unless module is listed in the disabledModules config
    private static boolean on(String moduleId) {
        return !DisabledModules.isDisabled(moduleId);
    }
}
