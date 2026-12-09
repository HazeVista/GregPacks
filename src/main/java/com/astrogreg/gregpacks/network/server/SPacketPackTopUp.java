package com.astrogreg.gregpacks.network.server;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;

import com.astrogreg.gregpacks.integration.emi.PackTopUpClient;

import java.util.function.Supplier;

public class SPacketPackTopUp {

    private final int syncId;

    public SPacketPackTopUp(int syncId) {
        this.syncId = syncId;
    }

    public static void encode(SPacketPackTopUp msg, FriendlyByteBuf buf) {
        buf.writeVarInt(msg.syncId);
    }

    public static SPacketPackTopUp decode(FriendlyByteBuf buf) {
        return new SPacketPackTopUp(buf.readVarInt());
    }

    public static void handle(SPacketPackTopUp msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> PackTopUpClient.onAck(msg.syncId));
        ctx.get().setPacketHandled(true);
    }
}
