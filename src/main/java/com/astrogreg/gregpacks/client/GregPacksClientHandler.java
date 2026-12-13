package com.astrogreg.gregpacks.client;

import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Player;

import com.astrogreg.gregpacks.client.jetpack.JetpackFx;

public class GregPacksClientHandler {

    public static void jetpackThrust(double velX, double velY, double velZ) {
        Player player = Minecraft.getInstance().player;
        if (player == null) return;
        player.setDeltaMovement(velX, velY, velZ);
        player.fallDistance = 0f;
    }

    public static void jetpackState(int entityId, int state) {
        JetpackFx.set(entityId, state);
    }
}
