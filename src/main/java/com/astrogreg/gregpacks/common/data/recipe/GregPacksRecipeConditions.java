package com.astrogreg.gregpacks.common.data.recipe;

import com.gregtechceu.gtceu.api.GTCEuAPI;
import com.gregtechceu.gtceu.api.recipe.condition.RecipeConditionType;

public final class GregPacksRecipeConditions {

    public static final String COPY_NBT_ID = "gregpacks:copy_nbt";

    public static RecipeConditionType<CopyNbtCondition> COPY_NBT;

    private GregPacksRecipeConditions() {}

    public static void register(GTCEuAPI.RegisterEvent<String, RecipeConditionType<?>> event) {
        COPY_NBT = new RecipeConditionType<>(CopyNbtCondition::new, CopyNbtCondition.CODEC);
        event.register(COPY_NBT_ID, COPY_NBT);
    }
}
