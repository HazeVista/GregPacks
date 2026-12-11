package com.astrogreg.gregpacks.network.jetpack;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import com.astrogreg.gregpacks.common.data.util.OmniPackTickHandler;
import com.astrogreg.gregpacks.network.PacketGuards;

import java.util.function.Supplier;

public class CPacketJetpackControl {

    public static final int DOUBLE_TAP = 0;
    public static final int TOGGLE = 1;

    private final int action;

    public CPacketJetpackControl(int action) {
        this.action = action;
    }

    public static void encode(CPacketJetpackControl msg, FriendlyByteBuf buf) {
        buf.writeByte(msg.action);
    }

    public static CPacketJetpackControl decode(FriendlyByteBuf buf) {
        return new CPacketJetpackControl(buf.readByte());
    }

    public static void handle(CPacketJetpackControl msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer player = ctx.get().getSender();
            if (player != null && PacketGuards.allow(player, PacketGuards.Limit.JETPACK)) {
                OmniPackTickHandler.handleJetpackControl(player, msg.action);
            }
        });
        ctx.get().setPacketHandled(true);
    }
}
