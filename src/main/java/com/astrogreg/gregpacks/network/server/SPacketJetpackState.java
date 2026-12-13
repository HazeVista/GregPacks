package com.astrogreg.gregpacks.network.server;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import com.astrogreg.gregpacks.client.GregPacksClientHandler;

import java.util.function.Supplier;

// sent only when a player's jetpack state changes, to the wearer and to players tracking them
public class SPacketJetpackState {

    public static final int OFF = 0;
    public static final int HOVER = 1;
    public static final int THRUST = 2;

    private final int entityId;
    private final int state;

    public SPacketJetpackState(int entityId, int state) {
        this.entityId = entityId;
        this.state = Math.max(OFF, Math.min(THRUST, state));
    }

    public static void encode(SPacketJetpackState msg, FriendlyByteBuf buf) {
        buf.writeVarInt(msg.entityId);
        buf.writeByte(msg.state);
    }

    public static SPacketJetpackState decode(FriendlyByteBuf buf) {
        return new SPacketJetpackState(buf.readVarInt(), buf.readByte());
    }

    public static void handle(SPacketJetpackState msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                () -> () -> GregPacksClientHandler.jetpackState(msg.entityId, msg.state)));
        ctx.get().setPacketHandled(true);
    }
}
