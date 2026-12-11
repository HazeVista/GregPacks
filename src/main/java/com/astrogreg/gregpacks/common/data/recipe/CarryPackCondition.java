package com.astrogreg.gregpacks.common.data.recipe;

import com.gregtechceu.gtceu.api.machine.trait.RecipeLogic;
import com.gregtechceu.gtceu.api.recipe.GTRecipe;
import com.gregtechceu.gtceu.api.recipe.RecipeCondition;
import com.gregtechceu.gtceu.api.recipe.condition.RecipeConditionType;

import net.minecraft.network.chat.Component;

import com.mojang.serialization.Codec;
import org.jetbrains.annotations.NotNull;

public class CarryPackCondition extends RecipeCondition<CarryPackCondition> {

    public static final Codec<CarryPackCondition> CODEC = RecipeCondition.simpleCodec(CarryPackCondition::new);

    public CarryPackCondition() {
        super();
    }

    public CarryPackCondition(boolean isReverse) {
        super(isReverse);
    }

    @Override
    public RecipeConditionType<CarryPackCondition> getType() {
        return GregPacksRecipeConditions.CARRY_PACK;
    }

    @Override
    public Component getTooltips() {
        return Component.translatableWithFallback("recipe.condition.gregpacks.carry_pack.tooltip",
                "Keeps the OmniPack's contents");
    }

    @Override
    protected boolean testCondition(@NotNull GTRecipe recipe, @NotNull RecipeLogic recipeLogic) {
        return true;
    }

    @Override
    public CarryPackCondition createTemplate() {
        return new CarryPackCondition();
    }
}
