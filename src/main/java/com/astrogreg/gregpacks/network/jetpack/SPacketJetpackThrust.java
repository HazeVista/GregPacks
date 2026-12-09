package com.astrogreg.gregpacks.network.jetpack;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import com.astrogreg.gregpacks.client.GregPacksClientHandler;

import java.util.function.Supplier;

public class SPacketJetpackThrust {

    private final double velX;
    private final double velY;
    private final double velZ;

    public SPacketJetpackThrust(double velX, double velY, double velZ) {
        this.velX = velX;
        this.velY = velY;
        this.velZ = velZ;
    }

    public static void encode(SPacketJetpackThrust msg, FriendlyByteBuf buf) {
        buf.writeDouble(msg.velX);
        buf.writeDouble(msg.velY);
        buf.writeDouble(msg.velZ);
    }

    public static SPacketJetpackThrust decode(FriendlyByteBuf buf) {
        return new SPacketJetpackThrust(buf.readDouble(), buf.readDouble(), buf.readDouble());
    }

    public static void handle(SPacketJetpackThrust msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                () -> () -> GregPacksClientHandler.jetpackThrust(msg.velX, msg.velY, msg.velZ)));
        ctx.get().setPacketHandled(true);
    }
}
