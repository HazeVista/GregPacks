package com.astrogreg.gregpacks.common.data.recipe;

import com.gregtechceu.gtceu.api.capability.recipe.IO;
import com.gregtechceu.gtceu.api.capability.recipe.IRecipeCapabilityHolder;
import com.gregtechceu.gtceu.api.capability.recipe.ItemRecipeCapability;
import com.gregtechceu.gtceu.api.machine.MachineDefinition;
import com.gregtechceu.gtceu.api.machine.MetaMachine;
import com.gregtechceu.gtceu.api.recipe.GTRecipe;
import com.gregtechceu.gtceu.api.recipe.content.Content;
import com.gregtechceu.gtceu.api.recipe.ingredient.SizedIngredient;
import com.gregtechceu.gtceu.api.recipe.modifier.ModifierFunction;
import com.gregtechceu.gtceu.api.recipe.modifier.RecipeModifier;
import com.gregtechceu.gtceu.api.recipe.modifier.RecipeModifierList;
import com.gregtechceu.gtceu.api.registry.GTRegistries;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraftforge.items.IItemHandler;

import com.astrogreg.gregpacks.GregPacks;
import com.astrogreg.gregpacks.common.data.config.GregPacksConfig;
import com.astrogreg.gregpacks.common.data.fluid.FluidNBTHelper;
import com.astrogreg.gregpacks.common.data.inventory.OmniPackInventory;
import com.astrogreg.gregpacks.common.data.inventory.PackNbtBudget;
import com.astrogreg.gregpacks.common.data.item.OmniPackItem;
import com.astrogreg.gregpacks.common.data.item.OmniPackTier;
import com.astrogreg.gregpacks.common.data.upgrade.UpgradeEffects;
import com.astrogreg.gregpacks.common.data.util.OmniPackTickHandler;
import com.astrogreg.gregpacks.common.registry.OmniPackBlockItem;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public final class CarryPackModifier implements RecipeModifier {

    public static final CarryPackModifier INSTANCE = new CarryPackModifier();

    private static final String TAG_ITEMS = "Items";
    private static final String TAG_CHARGING = "ChargingItems";
    private static final String TAG_SLOT = "Slot";

    private CarryPackModifier() {}

    // Install
    public static void install() {
        int patched = 0;
        for (MachineDefinition def : GTRegistries.MACHINES.values()) {
            var types = def.getRecipeTypes();
            if (types == null || types.length == 0) continue;
            RecipeModifier current = def.getRecipeModifier();
            if (current instanceof RecipeModifierList list) {
                RecipeModifier[] old = list.getModifiers();
                if (Arrays.asList(old).contains(INSTANCE)) continue;
                RecipeModifier[] merged = Arrays.copyOf(old, old.length + 1);
                merged[old.length] = INSTANCE;
                def.setRecipeModifier(new RecipeModifierList(merged));
            } else if (current == null) {
                def.setRecipeModifier(new RecipeModifierList(INSTANCE));
            } else if (current != INSTANCE) {
                def.setRecipeModifier(new RecipeModifierList(current, INSTANCE));
            }
            patched++;
        }
        GregPacks.LOGGER.info("Carry-pack recipe modifier installed on {} machine definitions", patched);
    }

    // Modifier
    @Override
    public @NotNull ModifierFunction getModifier(@NotNull MetaMachine machine, @NotNull GTRecipe recipe) {
        if (!isMarked(recipe)) return ModifierFunction.IDENTITY;

        Ingredient packInput = singlePackContent(recipe.inputs.get(ItemRecipeCapability.CAP), true);
        Ingredient packOutput = singlePackContent(recipe.outputs.get(ItemRecipeCapability.CAP), false);
        if (packInput == null || packOutput == null || recipe.parallels > 1 || recipe.batchParallels > 1 ||
                recipe.subtickParallels > 1) {
            return ModifierFunction.cancel(invalid());
        }

        ItemStack source = findSourcePack(machine, packInput);
        if (source == null) return ModifierFunction.cancel(invalid());

        CompoundTag sourceTag = source.getTag();
        if (sourceTag == null || sourceTag.isEmpty()) return ModifierFunction.IDENTITY;

        ItemStack out = packOutput.getItems()[0].copy();
        out.setCount(1);
        CompoundTag merged = out.hasTag() ? out.getTag().copy() : new CompoundTag();
        merged.merge(sourceTag.copy());
        out.setTag(merged);

        Component refusal = checkFits(out, merged);
        if (refusal != null) return ModifierFunction.cancel(refusal);

        return r -> {
            GTRecipe result = r.copy();
            List<Content> outputs = result.outputs.get(ItemRecipeCapability.CAP);
            if (outputs == null) return null;
            List<Content> replaced = new ArrayList<>(outputs);
            for (int i = 0; i < replaced.size(); i++) {
                Ingredient ing = ItemRecipeCapability.CAP.of(replaced.get(i).content);
                if (isPackIngredient(ing)) {
                    Content old = replaced.get(i);
                    replaced.set(i, new Content(SizedIngredient.create(out.copy()), old.chance, old.maxChance,
                            old.tierChanceBoost));
                    result.outputs.put(ItemRecipeCapability.CAP, replaced);
                    return result;
                }
            }
            return null;
        };
    }

    // Recipe analysis
    private static boolean isMarked(GTRecipe recipe) {
        for (var condition : recipe.conditions) {
            if (condition instanceof CarryPackCondition) return true;
        }
        return false;
    }

    // The one content whose ingredient is an OmniPack, or null when there are none, several, or it is not safe
    private static Ingredient singlePackContent(List<Content> contents, boolean input) {
        if (contents == null) return null;
        Ingredient found = null;
        for (Content content : contents) {
            Ingredient ing = ItemRecipeCapability.CAP.of(content.content);
            if (!isPackIngredient(ing)) continue;
            if (found != null) return null;
            if (input && content.chance < content.maxChance) return null;
            ItemStack[] items = ing.getItems();
            int amount = ing instanceof SizedIngredient sized ? sized.getAmount() : items[0].getCount();
            if (amount != 1) return null;
            found = ing;
        }
        return found;
    }

    private static boolean isPackIngredient(Ingredient ing) {
        if (ing == null || ing.isEmpty()) return false;
        ItemStack[] items = ing.getItems();
        return items.length > 0 && isPack(items[0]);
    }

    private static boolean isPack(ItemStack stack) {
        return !stack.isEmpty() &&
                (stack.getItem() instanceof OmniPackBlockItem || stack.getItem() instanceof OmniPackItem);
    }

    private static OmniPackTier tierOf(ItemStack stack) {
        if (stack.getItem() instanceof OmniPackBlockItem blockItem) return blockItem.getBlock().getTier();
        return ((OmniPackItem) stack.getItem()).getTier();
    }

    // Machine inputs
    private static ItemStack findSourcePack(MetaMachine machine, Ingredient packInput) {
        if (!(machine instanceof IRecipeCapabilityHolder holder)) return null;
        ItemStack found = null;
        for (var handler : holder.getCapabilitiesFlat(IO.IN, ItemRecipeCapability.CAP)) {
            if (!(handler instanceof IItemHandler items)) continue;
            for (int slot = 0; slot < items.getSlots(); slot++) {
                ItemStack stack = items.getStackInSlot(slot);
                if (!isPack(stack) || !packInput.test(stack)) continue;
                if (found == stack) continue;
                if (found != null) return null;
                found = stack;
            }
        }
        return found;
    }

    private static Component checkFits(ItemStack out, CompoundTag merged) {
        long carryLimit = GregPacksConfig.INSTANCE.OmniPackBaseValues.maxCarryNbtBytes;
        boolean packCap = PackNbtBudget.enabled();
        if (carryLimit > 0L || packCap) {
            int size = PackNbtBudget.payloadSize(merged);
            if (carryLimit > 0L && size > carryLimit) {
                return Component.translatableWithFallback("recipe.gregpacks.carry_pack.too_big",
                        "The OmniPack holds too much data to carry through a recipe");
            }
            if (packCap && size > PackNbtBudget.limit()) return noFit();
        }

        OmniPackTier tier = tierOf(out);
        OmniPackInventory upgradeInv = OmniPackInventory.fromUpgradeItem(out, tier.defaultMaxUpgrades);
        UpgradeEffects effects = new UpgradeEffects(tier, upgradeInv);

        if (highestSlot(OmniPackInventory.peekUpgrades(out)) >= tier.defaultMaxUpgrades) return noFit();
        if (highestSlot(merged.getList(TAG_ITEMS, Tag.TAG_COMPOUND)) >= effects.totalSlots) return noFit();
        if (highestSlot(merged.getList(TAG_CHARGING, Tag.TAG_COMPOUND)) >= effects.chargingSlots) return noFit();
        if (FluidNBTHelper.getAmount(out) > effects.totalFluidStorage) return noFit();
        if (OmniPackTickHandler.getStoredEU(out) > effects.totalEnergyStorage) return noFit();
        return null;
    }

    private static int highestSlot(ListTag list) {
        int highest = -1;
        if (list == null) return highest;
        for (int i = 0; i < list.size(); i++) {
            highest = Math.max(highest, list.getCompound(i).getByte(TAG_SLOT) & 0xFF);
        }
        return highest;
    }

    // Messages
    private static Component invalid() {
        return Component.translatableWithFallback("recipe.gregpacks.carry_pack.invalid",
                "Needs exactly one OmniPack as a consumed input and one as the output");
    }

    private static Component noFit() {
        return Component.translatableWithFallback("recipe.gregpacks.carry_pack.no_fit",
                "The output OmniPack can't hold the input pack's contents");
    }
}
