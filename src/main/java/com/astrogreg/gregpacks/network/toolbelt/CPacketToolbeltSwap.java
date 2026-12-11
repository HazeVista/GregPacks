package com.astrogreg.gregpacks.network.toolbelt;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import com.astrogreg.gregpacks.common.data.util.helpers.ToolbeltHelper;
import com.astrogreg.gregpacks.network.PacketGuards;

import java.util.function.Supplier;

public class CPacketToolbeltSwap {

    private final int slot;

    public CPacketToolbeltSwap(int slot) {
        this.slot = slot;
    }

    public static void encode(CPacketToolbeltSwap msg, FriendlyByteBuf buf) {
        buf.writeByte(msg.slot);
    }

    public static CPacketToolbeltSwap decode(FriendlyByteBuf buf) {
        return new CPacketToolbeltSwap(buf.readByte());
    }

    public static void handle(CPacketToolbeltSwap msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer player = ctx.get().getSender();
            if (player == null || !PacketGuards.allow(player, PacketGuards.Limit.SWAP)) return;
            ToolbeltHelper.swap(player, msg.slot);
        });
        ctx.get().setPacketHandled(true);
    }
}
