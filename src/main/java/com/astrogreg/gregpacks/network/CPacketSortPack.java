package com.astrogreg.gregpacks.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import com.astrogreg.gregpacks.common.data.inventory.OmniPackInventory;
import com.astrogreg.gregpacks.common.data.inventory.OmniPackMenu;
import com.astrogreg.gregpacks.common.data.inventory.PackSorter;

import java.util.function.Supplier;

public class CPacketSortPack {

    public CPacketSortPack() {}

    public static void encode(CPacketSortPack msg, FriendlyByteBuf buf) {}

    public static CPacketSortPack decode(FriendlyByteBuf buf) {
        return new CPacketSortPack();
    }

    public static void handle(CPacketSortPack msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer player = ctx.get().getSender();
            OmniPackMenu menu = PacketGuards.menu(player);
            if (menu == null || !PacketGuards.allow(player, PacketGuards.Limit.SORT)) return;

            OmniPackInventory inv = menu.getPackInventory();
            if (!PackSorter.sort(inv)) return;
            if (menu.getSourceBlockEntity() != null) menu.getSourceBlockEntity().setChanged();
        });
        ctx.get().setPacketHandled(true);
    }
}
