package com.astrogreg.gregpacks.client.config;

import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.client.ConfigScreenHandler;
import net.minecraftforge.fml.ModLoadingContext;

// Makes the Config button in the Mods list open the GregPacks settings screen
@OnlyIn(Dist.CLIENT)
@SuppressWarnings("all")
public final class ConfigScreenHook {

    private ConfigScreenHook() {}

    public static void register() {
        ModLoadingContext.get().registerExtensionPoint(ConfigScreenHandler.ConfigScreenFactory.class,
                () -> new ConfigScreenHandler.ConfigScreenFactory(
                        (minecraft, parent) -> new GregPacksConfigScreen(parent)));
    }
}
