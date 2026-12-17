package com.astrogreg.gregpacks.client.jetpack;

import com.gregtechceu.gtceu.common.data.GTSoundEntries;

import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

import com.astrogreg.gregpacks.client.config.GregPacksClientConfig;
import com.astrogreg.gregpacks.network.server.SPacketJetpackState;

@OnlyIn(Dist.CLIENT)
public class JetpackSound extends AbstractTickableSoundInstance {

    private static final float THRUST_VOLUME = 0.3F;
    private static final float HOVER_VOLUME = 0.25F;
    private static final float THRUST_PITCH = 0.2F;
    private static final float HOVER_PITCH = 0.15F;

    private final Entity entity;
    private final int entityId;

    public JetpackSound(Entity entity) {
        super(GTSoundEntries.COMBUSTION.getMainEvent(), SoundSource.PLAYERS, SoundInstance.createUnseededRandom());
        this.entity = entity;
        this.entityId = entity.getId();
        this.looping = true;
        this.delay = 0;
        this.x = entity.getX();
        this.y = entity.getY();
        this.z = entity.getZ();
        this.volume = GregPacksClientConfig.JETPACK_SOUND_VOLUME.get().floatValue() * THRUST_VOLUME;
        this.pitch = THRUST_PITCH;
    }

    @Override
    public boolean canStartSilent() {
        return true;
    }

    public void halt() {
        stop();
    }

    @Override
    public void tick() {
        int state = JetpackFx.state(entityId);
        if (state <= SPacketJetpackState.OFF || entity.isRemoved() || !entity.isAlive()) {
            stop();
            return;
        }
        this.x = entity.getX();
        this.y = entity.getY();
        this.z = entity.getZ();

        boolean thrust = state == SPacketJetpackState.THRUST;
        float setting = GregPacksClientConfig.JETPACK_SOUND_VOLUME.get().floatValue();
        this.volume = setting * (thrust ? THRUST_VOLUME : HOVER_VOLUME);
        this.pitch = thrust ? THRUST_PITCH : HOVER_PITCH;
    }
}
