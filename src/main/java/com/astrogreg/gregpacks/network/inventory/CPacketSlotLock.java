package com.astrogreg.gregpacks.network.inventory;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import com.astrogreg.gregpacks.common.data.inventory.OmniPackMenu;
import com.astrogreg.gregpacks.network.PacketGuards;

import java.util.function.Supplier;

// lock/unlocks pack slots
public class CPacketSlotLock {

    public static final int ACTION_LOCK = 0;
    public static final int ACTION_UNLOCK = 1;

    private final int slot;
    private final int action;

    public CPacketSlotLock(int slot, int action) {
        this.slot = slot;
        this.action = action;
    }

    public static void encode(CPacketSlotLock msg, FriendlyByteBuf buf) {
        buf.writeShort(msg.slot);
        buf.writeByte(msg.action);
    }

    public static CPacketSlotLock decode(FriendlyByteBuf buf) {
        return new CPacketSlotLock(buf.readUnsignedShort(), buf.readByte());
    }

    public static void handle(CPacketSlotLock msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer player = ctx.get().getSender();
            OmniPackMenu menu = PacketGuards.menu(player);
            if (menu == null || !PacketGuards.allow(player, PacketGuards.Limit.SLOT_LOCK)) return;
            menu.applySlotLock(player, msg.slot, msg.action);
        });
        ctx.get().setPacketHandled(true);
    }
}
