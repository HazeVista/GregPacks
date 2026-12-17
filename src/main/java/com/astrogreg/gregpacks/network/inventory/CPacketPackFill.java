package com.astrogreg.gregpacks.network.inventory;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import com.astrogreg.gregpacks.common.data.util.helpers.PackTopUpHelper;
import com.astrogreg.gregpacks.network.PacketGuards;

import java.util.function.Supplier;

public class CPacketPackFill {

    private final int syncId;
    private final ResourceLocation recipe;
    private final int[] gridSlots;

    public CPacketPackFill(int syncId, ResourceLocation recipe, int[] gridSlots) {
        this.syncId = syncId;
        this.recipe = recipe;
        this.gridSlots = gridSlots;
    }

    public static void encode(CPacketPackFill msg, FriendlyByteBuf buf) {
        buf.writeVarInt(msg.syncId);
        buf.writeResourceLocation(msg.recipe);
        for (int i = 0; i < 9; i++) buf.writeVarInt(msg.gridSlots[i]);
    }

    public static CPacketPackFill decode(FriendlyByteBuf buf) {
        int syncId = buf.readVarInt();
        ResourceLocation recipe = buf.readResourceLocation();
        int[] gridSlots = new int[9];
        for (int i = 0; i < 9; i++) gridSlots[i] = buf.readVarInt();
        return new CPacketPackFill(syncId, recipe, gridSlots);
    }

    public static void handle(CPacketPackFill msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer player = ctx.get().getSender();
            if (player == null || !PacketGuards.allow(player, PacketGuards.Limit.TOP_UP)) return;
            PackTopUpHelper.fillGrid(player, msg.syncId, msg.recipe, msg.gridSlots);
        });
        ctx.get().setPacketHandled(true);
    }
}
