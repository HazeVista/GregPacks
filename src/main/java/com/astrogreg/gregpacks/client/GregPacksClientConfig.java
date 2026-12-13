package com.astrogreg.gregpacks.client;

import net.minecraftforge.common.ForgeConfigSpec;

// client only visual settings for jetpack effects
public class GregPacksClientConfig {

    public static final ForgeConfigSpec SPEC;
    public static final ForgeConfigSpec.IntValue JETPACK_PARTICLES;
    public static final ForgeConfigSpec.DoubleValue JETPACK_SOUND_VOLUME;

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

        SPEC = builder.build();
    }
}
