package com.astrogreg.gregpacks.common.data.recipe;

import com.gregtechceu.gtceu.api.GTCEuAPI;
import com.gregtechceu.gtceu.api.recipe.condition.RecipeConditionType;

public final class GregPacksRecipeConditions {

    public static final String CARRY_PACK_ID = "gregpacks:carry_pack";

    public static RecipeConditionType<CarryPackCondition> CARRY_PACK;

    private GregPacksRecipeConditions() {}

    public static void register(GTCEuAPI.RegisterEvent<String, RecipeConditionType<?>> event) {
        CARRY_PACK = new RecipeConditionType<>(CarryPackCondition::new, CarryPackCondition.CODEC);
        event.register(CARRY_PACK_ID, CARRY_PACK);
    }
}
