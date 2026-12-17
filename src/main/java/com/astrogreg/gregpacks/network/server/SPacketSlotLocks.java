package com.astrogreg.gregpacks.network.server;

import net.minecraft.client.Minecraft;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;

import com.astrogreg.gregpacks.common.data.inventory.OmniPackMenu;
import com.astrogreg.gregpacks.common.data.inventory.PackSlotLocks;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Supplier;

public class SPacketSlotLocks {

    private final int containerId;
    private final Map<Integer, String> entries;

    public SPacketSlotLocks(int containerId, Map<Integer, String> entries) {
        this.containerId = containerId;
        this.entries = entries;
    }

    public static void encode(SPacketSlotLocks msg, FriendlyByteBuf buf) {
        int count = Math.min(msg.entries.size(), PackSlotLocks.HARD_CAP);
        buf.writeVarInt(msg.containerId);
        buf.writeVarInt(count);
        int written = 0;
        for (Map.Entry<Integer, String> e : msg.entries.entrySet()) {
            if (written++ >= count) break;
            buf.writeShort(e.getKey());
            buf.writeUtf(e.getValue(), PackSlotLocks.MAX_ID_LENGTH);
        }
    }

    public static SPacketSlotLocks decode(FriendlyByteBuf buf) {
        int containerId = buf.readVarInt();
        int count = Math.max(0, Math.min(buf.readVarInt(), PackSlotLocks.HARD_CAP));
        Map<Integer, String> entries = new LinkedHashMap<>();
        for (int i = 0; i < count; i++) {
            int slot = buf.readUnsignedShort();
            entries.put(slot, buf.readUtf(PackSlotLocks.MAX_ID_LENGTH));
        }
        return new SPacketSlotLocks(containerId, entries);
    }

    public static void handle(SPacketSlotLocks msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            var mc = Minecraft.getInstance();
            if (mc.player == null || !(mc.player.containerMenu instanceof OmniPackMenu menu)) return;
            if (menu.containerId != msg.containerId) return;
            menu.setClientSlotLocks(msg.entries);
        });
        ctx.get().setPacketHandled(true);
    }
}
