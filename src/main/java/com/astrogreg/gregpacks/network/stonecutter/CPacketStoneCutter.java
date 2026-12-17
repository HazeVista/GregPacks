package com.astrogreg.gregpacks.network.stonecutter;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import com.astrogreg.gregpacks.common.data.inventory.OmniPackMenu;
import com.astrogreg.gregpacks.network.PacketGuards;

import java.util.function.Supplier;

public class CPacketStoneCutter {

    private final int index;

    public CPacketStoneCutter(int index) {
        this.index = index;
    }

    public static void encode(CPacketStoneCutter msg, FriendlyByteBuf buf) {
        buf.writeVarInt(msg.index);
    }

    public static CPacketStoneCutter decode(FriendlyByteBuf buf) {
        return new CPacketStoneCutter(buf.readVarInt());
    }

    public static void handle(CPacketStoneCutter msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer player = ctx.get().getSender();
            OmniPackMenu menu = PacketGuards.menu(player);
            if (menu == null) return;
            int result = menu.getStoneCutterResultSlot();
            if (msg.index == menu.getSelectedStoneRecipe() && result >= 0 && menu.getSlot(result).hasItem()) return;
            if (menu.selectStoneRecipe(msg.index)) menu.broadcastChanges();
        });
        ctx.get().setPacketHandled(true);
    }
}
