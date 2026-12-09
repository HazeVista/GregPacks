package com.astrogreg.gregpacks.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.registries.ForgeRegistries;

import com.astrogreg.gregpacks.common.data.util.helpers.PackTopUp;
import com.astrogreg.gregpacks.network.server.SPacketPackTopUp;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/**
 * Client asks the server to move missing recipe ingredients from the worn pack into the player inventory.
 * The server always answers with SPacketPackTopUpAck, even when nothing moved.
 */
public class CPacketPackTopUp {

    private final int syncId;
    private final List<PackTopUp.Request> requests;

    public CPacketPackTopUp(int syncId, List<PackTopUp.Request> requests) {
        this.syncId = syncId;
        this.requests = requests;
    }

    public static void encode(CPacketPackTopUp msg, FriendlyByteBuf buf) {
        buf.writeVarInt(msg.syncId);
        buf.writeVarInt(msg.requests.size());
        for (PackTopUp.Request r : msg.requests) {
            buf.writeVarInt(r.need());
            buf.writeVarInt(r.items().size());
            for (Item item : r.items()) buf.writeResourceLocation(ForgeRegistries.ITEMS.getKey(item));
        }
    }

    public static CPacketPackTopUp decode(FriendlyByteBuf buf) {
        int syncId = buf.readVarInt();
        int count = buf.readVarInt();
        if (count < 0 || count > PackTopUp.MAX_REQUESTS) throw new IllegalArgumentException("Too many requests");
        List<PackTopUp.Request> requests = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            int need = buf.readVarInt();
            int n = buf.readVarInt();
            if (n < 0 || n > PackTopUp.MAX_CANDIDATES) throw new IllegalArgumentException("Too many items");
            List<Item> items = new ArrayList<>(n);
            for (int j = 0; j < n; j++) {
                Item item = ForgeRegistries.ITEMS.getValue(buf.readResourceLocation());
                if (item != null && item != Items.AIR) items.add(item);
            }
            requests.add(new PackTopUp.Request(items, need));
        }
        return new CPacketPackTopUp(syncId, requests);
    }

    public static void handle(CPacketPackTopUp msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer player = ctx.get().getSender();
            if (player == null) return;
            try {
                PackTopUp.perform(player, msg.syncId, msg.requests);
            } finally {
                GregPacksNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player),
                        new SPacketPackTopUp(msg.syncId));
            }
        });
        ctx.get().setPacketHandled(true);
    }
}
