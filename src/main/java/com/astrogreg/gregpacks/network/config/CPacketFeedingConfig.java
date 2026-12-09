package com.astrogreg.gregpacks.network.config;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.network.NetworkEvent;

import com.astrogreg.gregpacks.common.data.config.helpers.FeedingConfigHelper;
import com.astrogreg.gregpacks.common.data.inventory.OmniPackInventory;
import com.astrogreg.gregpacks.common.data.inventory.OmniPackMenu;

import java.util.function.Supplier;

public class CPacketFeedingConfig {

    public static final int SET_PRIORITY = 0; // item = what the player is carrying (read server side)
    public static final int CLEAR_PRIORITY = 1;

    private final int action;

    public CPacketFeedingConfig(int action) {
        this.action = action;
    }

    public static void encode(CPacketFeedingConfig msg, FriendlyByteBuf buf) {
        buf.writeByte(msg.action);
    }

    public static CPacketFeedingConfig decode(FriendlyByteBuf buf) {
        return new CPacketFeedingConfig(buf.readByte());
    }

    public static void handle(CPacketFeedingConfig msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer player = ctx.get().getSender();
            if (player == null) return;
            if (!(player.containerMenu instanceof OmniPackMenu menu)) return;

            OmniPackInventory upgrades = menu.getUpgradeInventory();
            ItemStack module = FeedingConfigHelper.findModule(upgrades);
            if (module.isEmpty()) return;

            switch (msg.action) {
                case SET_PRIORITY -> {
                    ItemStack carried = menu.getCarried();
                    if (carried.isEmpty()) return;
                    FeedingConfigHelper.setPriorityItem(module, carried);
                }
                case CLEAR_PRIORITY -> FeedingConfigHelper.setPriorityItem(module, ItemStack.EMPTY);
                default -> {
                    return;
                }
            }

            // saves the upgrades onto the pack stack and syncs the changed module to the client
            upgrades.setChanged();
            if (menu.getSourceBlockEntity() != null) menu.getSourceBlockEntity().setChanged();
        });
        ctx.get().setPacketHandled(true);
    }
}
