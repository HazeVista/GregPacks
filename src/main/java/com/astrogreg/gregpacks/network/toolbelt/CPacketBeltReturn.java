package com.astrogreg.gregpacks.network.toolbelt;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import com.astrogreg.gregpacks.common.data.util.BeltReturnHandler;
import com.astrogreg.gregpacks.network.PacketGuards;

import java.util.function.Supplier;

public class CPacketBeltReturn {

    private final int syncId;
    private final ResourceLocation recipe;

    public CPacketBeltReturn(int syncId, ResourceLocation recipe) {
        this.syncId = syncId;
        this.recipe = recipe;
    }

    public static void encode(CPacketBeltReturn msg, FriendlyByteBuf buf) {
        buf.writeVarInt(msg.syncId);
        buf.writeResourceLocation(msg.recipe);
    }

    public static CPacketBeltReturn decode(FriendlyByteBuf buf) {
        return new CPacketBeltReturn(buf.readVarInt(), buf.readResourceLocation());
    }

    public static void handle(CPacketBeltReturn msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer player = ctx.get().getSender();
            if (player == null || !PacketGuards.allow(player, PacketGuards.Limit.BELT_RETURN)) return;
            BeltReturnHandler.returnUnused(player, msg.syncId, msg.recipe);
        });
        ctx.get().setPacketHandled(true);
    }
}
