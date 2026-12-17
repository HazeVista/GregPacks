package com.astrogreg.gregpacks.network.inventory;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.registries.ForgeRegistries;

import com.astrogreg.gregpacks.common.data.util.helpers.PackTopUpHelper;
import com.astrogreg.gregpacks.network.GregPacksNetwork;
import com.astrogreg.gregpacks.network.PacketGuards;
import com.astrogreg.gregpacks.network.server.SPacketPackTopUp;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

public class CPacketPackTopUp {

    private final int syncId;
    private final List<PackTopUpHelper.Request> requests;

    public CPacketPackTopUp(int syncId, List<PackTopUpHelper.Request> requests) {
        this.syncId = syncId;
        this.requests = requests;
    }

    public static void encode(CPacketPackTopUp msg, FriendlyByteBuf buf) {
        buf.writeVarInt(msg.syncId);
        buf.writeVarInt(msg.requests.size());
        for (PackTopUpHelper.Request r : msg.requests) {
            buf.writeVarInt(r.need());
            buf.writeVarInt(r.items().size());
            for (Item item : r.items()) buf.writeResourceLocation(ForgeRegistries.ITEMS.getKey(item));
        }
    }

    public static CPacketPackTopUp decode(FriendlyByteBuf buf) {
        int syncId = buf.readVarInt();
        int count = buf.readVarInt();
        if (count < 0 || count > PackTopUpHelper.MAX_REQUESTS) throw new IllegalArgumentException("Too many requests");
        List<PackTopUpHelper.Request> requests = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            int need = buf.readVarInt();
            int n = buf.readVarInt();
            if (n < 0 || n > PackTopUpHelper.MAX_CANDIDATES) throw new IllegalArgumentException("Too many items");
            List<Item> items = new ArrayList<>(n);
            for (int j = 0; j < n; j++) {
                Item item = ForgeRegistries.ITEMS.getValue(buf.readResourceLocation());
                if (item != null && item != Items.AIR) items.add(item);
            }
            requests.add(new PackTopUpHelper.Request(items, need));
        }
        return new CPacketPackTopUp(syncId, requests);
    }

    public static void handle(CPacketPackTopUp msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer player = ctx.get().getSender();
            if (player == null) return;
            try {
                if (PacketGuards.allow(player, PacketGuards.Limit.TOP_UP)) {
                    PackTopUpHelper.perform(player, msg.syncId, msg.requests);
                }
            } finally {
                GregPacksNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player),
                        new SPacketPackTopUp(msg.syncId));
            }
        });
        ctx.get().setPacketHandled(true);
    }
}
