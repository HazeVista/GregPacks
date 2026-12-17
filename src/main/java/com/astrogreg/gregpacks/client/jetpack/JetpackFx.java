package com.astrogreg.gregpacks.client.jetpack;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import com.astrogreg.gregpacks.GregPacks;
import com.astrogreg.gregpacks.client.config.GregPacksClientConfig;
import com.astrogreg.gregpacks.network.server.SPacketJetpackState;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

// Client side jetpack thrust state per player (by entity id), the particles and the looping sound
@Mod.EventBusSubscriber(modid = GregPacks.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class JetpackFx {

    private static final double MAX_DISTANCE_SQR = 32.0 * 32.0;

    private static final Map<Integer, Integer> STATES = new HashMap<>();
    private static final Map<Integer, JetpackSound> SOUNDS = new HashMap<>();

    private JetpackFx() {}

    public static int state(int entityId) {
        Integer s = STATES.get(entityId);
        return s == null ? SPacketJetpackState.OFF : s;
    }

    public static void set(int entityId, int state) {
        if (state <= SPacketJetpackState.OFF) {
            STATES.remove(entityId);
            stopSound(entityId);
            return;
        }
        STATES.put(entityId, state);
        startSound(entityId);
    }

    // Sound
    private static void startSound(int entityId) {
        if (GregPacksClientConfig.JETPACK_SOUND_VOLUME.get() <= 0.0D) return;
        JetpackSound existing = SOUNDS.get(entityId);
        if (existing != null && !existing.isStopped()) return;

        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        Entity entity = mc.level.getEntity(entityId);
        if (!(entity instanceof Player)) return;

        JetpackSound sound = new JetpackSound(entity);
        SOUNDS.put(entityId, sound);
        mc.getSoundManager().play(sound);
    }

    private static void stopSound(int entityId) {
        JetpackSound sound = SOUNDS.remove(entityId);
        if (sound != null) sound.halt();
    }

    // Clearing
    private static void clearAll() {
        for (JetpackSound sound : SOUNDS.values()) sound.halt();
        SOUNDS.clear();
        STATES.clear();
    }

    @SubscribeEvent
    public static void onLoggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
        clearAll();
    }

    @SubscribeEvent
    public static void onPlayerClone(ClientPlayerNetworkEvent.Clone event) {
        clearAll();
    }

    // Tick
    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        if (STATES.isEmpty() && SOUNDS.isEmpty()) return;

        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        if (level == null || mc.player == null) {
            clearAll();
            return;
        }

        SOUNDS.values().removeIf(JetpackSound::isStopped);
        if (mc.isPaused()) return;

        int amount = GregPacksClientConfig.JETPACK_PARTICLES.get();
        long time = level.getGameTime();

        Iterator<Map.Entry<Integer, Integer>> it = STATES.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<Integer, Integer> entry = it.next();
            Entity entity = level.getEntity(entry.getKey());
            if (!(entity instanceof Player player) || player.isRemoved() || !player.isAlive()) {
                stopSound(entry.getKey());
                it.remove();
                continue;
            }
            if (amount <= 0 || player.isInWater()) continue;
            if (player.distanceToSqr(mc.player) > MAX_DISTANCE_SQR) continue;
            spawnParticles(level, player, entry.getValue(), amount, time);
        }
    }

    // Particles
    private static void spawnParticles(ClientLevel level, Player player, int state, int amount, long time) {
        boolean thrust = state == SPacketJetpackState.THRUST;
        int flameEvery = thrust ? (amount >= 2 ? 1 : 2) : (amount >= 2 ? 3 : 0);
        int smokeEvery = thrust ? (amount >= 2 ? 1 : 2) : (amount >= 2 ? 2 : 4);
        boolean flame = flameEvery > 0 && time % flameEvery == 0;
        boolean smoke = time % smokeEvery == 0;
        if (!flame && !smoke) return;

        double yaw = Math.toRadians(player.yBodyRot);
        double forwardX = -Math.sin(yaw);
        double forwardZ = Math.cos(yaw);
        double leftX = Math.cos(yaw);
        double leftZ = Math.sin(yaw);

        RandomSource random = level.random;
        double speedY = thrust ? -0.25D : -0.1D;

        for (int side = -1; side <= 1; side += 2) {
            double x = player.getX() + leftX * 0.15D * side - forwardX * 0.3D;
            double y = player.getY() + 0.6D;
            double z = player.getZ() + leftZ * 0.15D * side - forwardZ * 0.3D;
            double vx = (random.nextDouble() - 0.5D) * 0.04D;
            double vz = (random.nextDouble() - 0.5D) * 0.04D;

            if (flame) level.addParticle(ParticleTypes.FLAME, x, y, z, vx, speedY, vz);
            if (smoke) level.addParticle(ParticleTypes.SMOKE, x, y, z, vx, speedY, vz);
        }
    }
}
