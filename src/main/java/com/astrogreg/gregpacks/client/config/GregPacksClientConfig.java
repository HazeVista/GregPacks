package com.astrogreg.gregpacks.client.config;

import net.minecraftforge.common.ForgeConfigSpec;

// client only visual settings for jetpack effects and the pack GUI
public class GregPacksClientConfig {

    public static final ForgeConfigSpec SPEC;
    public static final ForgeConfigSpec.IntValue JETPACK_PARTICLES;
    public static final ForgeConfigSpec.DoubleValue JETPACK_SOUND_VOLUME;
    public static final ForgeConfigSpec.BooleanValue ADAPTIVE_LAYOUT;
    public static final ForgeConfigSpec.IntValue PACK_ROWS;
    public static final ForgeConfigSpec.BooleanValue FLIP_SIDES;
    public static final ForgeConfigSpec.BooleanValue SCROLL_MOVES_ITEMS;

    static {
        ForgeConfigSpec.Builder builder = new ForgeConfigSpec.Builder();

        builder.push("jetpack_effects");
        JETPACK_PARTICLES = builder
                .comment("Jetpack flame and smoke particles: 0 = off, 1 = low, 2 = normal")
                .defineInRange("particles", 2, 0, 2);
        JETPACK_SOUND_VOLUME = builder
                .comment("Jetpack engine sound volume for you and nearby players: 0.0 = off, 1.0 = full")
                .defineInRange("soundVolume", 1.0D, 0.0D, 1.0D);
        builder.pop();

        builder.push("gui");
        ADAPTIVE_LAYOUT = builder
                .comment("Widen large OmniPacks to fit up to nine rows. Scroll only when the grid does not fit.",
                        "Overrides packRows while enabled.")
                .define("adaptiveLayout", false);
        PACK_ROWS = builder
                .comment("Number of rows shown in the OmniPack until the scroll bar appears",
                        "Selecting 0 will automatically adjust the UI to fit the window",
                        "Default: 6")
                .defineInRange("packRows", 6, 0, 50);
        FLIP_SIDES = builder
                .comment("Move the OmniPack side buttons and panels to the right side of the GUI",
                        "Default: false")
                .define("flipSides", false);
        SCROLL_MOVES_ITEMS = builder
                .comment("Scrolling the mouse wheel over an item moves",
                        "it between the OmniPack and your inventory",
                        "Default: true")
                .define("scrollMovesItems", true);
        builder.pop();

        SPEC = builder.build();
    }
}
