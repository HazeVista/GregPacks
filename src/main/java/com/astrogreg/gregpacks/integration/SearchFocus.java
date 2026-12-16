package com.astrogreg.gregpacks.integration;

import net.minecraftforge.fml.ModList;

import com.astrogreg.gregpacks.integration.emi.EmiSearchFocus;
import com.astrogreg.gregpacks.integration.jei.GregPacksJeiPlugin;

// asks EMI and JEI whether their search box is being typed in
public final class SearchFocus {

    private SearchFocus() {}

    // when the check fails key presses aren't ever taken from the text box
    public static boolean anyFocused() {
        ModList mods = ModList.get();
        try {
            if (mods.isLoaded("emi") && EmiSearchFocus.isFocused()) return true;
            if (mods.isLoaded("jei") && GregPacksJeiPlugin.isSearchFocused()) return true;
        } catch (LinkageError | RuntimeException e) {
            return true;
        }
        return false;
    }
}
