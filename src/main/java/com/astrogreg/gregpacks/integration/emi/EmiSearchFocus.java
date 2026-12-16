package com.astrogreg.gregpacks.integration.emi;

import dev.emi.emi.api.EmiApi;

// stfu when EMI isn't present
public final class EmiSearchFocus {

    private EmiSearchFocus() {}

    public static boolean isFocused() {
        return EmiApi.isSearchFocused();
    }
}
