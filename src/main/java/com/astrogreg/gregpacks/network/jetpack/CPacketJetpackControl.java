package com.astrogreg.gregpacks.network.jetpack;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import com.astrogreg.gregpacks.common.data.util.OmniPackTickHandler;

import java.util.function.Supplier;

/**
 * Client to server: jetpack on/off requests.
 * DOUBLE_TAP: the player tapped space twice quickly (the server only honours it after the jetpack has been
 * running for a while). TOGGLE: the toggle jetpack key was pressed.
 */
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
        // enqueueWork like CPacketKeyState, so both run in order and the key state is current
        ctx.get().enqueueWork(() -> {
            ServerPlayer player = ctx.get().getSender();
            if (player != null) OmniPackTickHandler.handleJetpackControl(player, msg.action);
        });
        ctx.get().setPacketHandled(true);
    }
}
