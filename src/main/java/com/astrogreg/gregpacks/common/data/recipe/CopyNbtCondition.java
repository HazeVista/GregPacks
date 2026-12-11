package com.astrogreg.gregpacks.common.data.recipe;

import com.gregtechceu.gtceu.api.machine.trait.RecipeLogic;
import com.gregtechceu.gtceu.api.recipe.GTRecipe;
import com.gregtechceu.gtceu.api.recipe.RecipeCondition;
import com.gregtechceu.gtceu.api.recipe.condition.RecipeConditionType;

import net.minecraft.network.chat.Component;

import com.mojang.serialization.Codec;
import org.jetbrains.annotations.NotNull;

public class CopyNbtCondition extends RecipeCondition<CopyNbtCondition> {

    public static final Codec<CopyNbtCondition> CODEC = RecipeCondition.simpleCodec(CopyNbtCondition::new);

    public CopyNbtCondition() {
        super();
    }

    public CopyNbtCondition(boolean isReverse) {
        super(isReverse);
    }

    @Override
    public RecipeConditionType<CopyNbtCondition> getType() {
        return GregPacksRecipeConditions.COPY_NBT;
    }

    @Override
    public Component getTooltips() {
        return Component.translatableWithFallback("recipe.condition.gregpacks.copy_nbt.tooltip",
                "Keeps the OmniPack's contents");
    }

    @Override
    protected boolean testCondition(@NotNull GTRecipe recipe, @NotNull RecipeLogic recipeLogic) {
        return true;
    }

    @Override
    public CopyNbtCondition createTemplate() {
        return new CopyNbtCondition();
    }
}
