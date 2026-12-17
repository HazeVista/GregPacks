package com.astrogreg.gregpacks.network.inventory;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import com.astrogreg.gregpacks.common.data.inventory.OmniPackInventory;
import com.astrogreg.gregpacks.common.data.inventory.OmniPackMenu;
import com.astrogreg.gregpacks.common.data.inventory.PackSorter;
import com.astrogreg.gregpacks.network.PacketGuards;

import java.util.function.Supplier;

public class CPacketSortPack {

    private final int mode;
    private final boolean player;

    public CPacketSortPack() {
        this(PackSorter.Mode.DEFAULT.ordinal());
    }

    public CPacketSortPack(int mode) {
        this(mode, false);
    }

    // sort the player inventory instead of pack
    public CPacketSortPack(int mode, boolean player) {
        this.mode = mode;
        this.player = player;
    }

    public static void encode(CPacketSortPack msg, FriendlyByteBuf buf) {
        buf.writeByte(msg.mode);
        buf.writeBoolean(msg.player);
    }

    public static CPacketSortPack decode(FriendlyByteBuf buf) {
        return new CPacketSortPack(buf.readByte(), buf.readBoolean());
    }

    public static void handle(CPacketSortPack msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer player = ctx.get().getSender();
            OmniPackMenu menu = PacketGuards.menu(player);
            if (menu == null || !PacketGuards.allow(player, PacketGuards.Limit.SORT)) return;

            // an unknown mode falls back to the default sort
            if (msg.player) {
                PackSorter.sortPlayer(player.getInventory(), PackSorter.Mode.byId(msg.mode),
                        menu.getPackSlotIndex());
                player.getInventory().setChanged();
                return;
            }

            OmniPackInventory inv = menu.getPackInventory();
            if (!PackSorter.sort(inv, PackSorter.Mode.byId(msg.mode))) return;
            if (menu.getSourceBlockEntity() != null) menu.getSourceBlockEntity().setChanged();
        });
        ctx.get().setPacketHandled(true);
    }
}
