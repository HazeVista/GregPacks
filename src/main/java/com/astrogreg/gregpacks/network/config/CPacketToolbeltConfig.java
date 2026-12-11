package com.astrogreg.gregpacks.network.config;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.network.NetworkEvent;

import com.astrogreg.gregpacks.common.data.config.DisabledModules;
import com.astrogreg.gregpacks.common.data.config.GregPacksConfig;
import com.astrogreg.gregpacks.common.data.config.helpers.ToolbeltConfigHelper;
import com.astrogreg.gregpacks.common.data.inventory.OmniPackInventory;
import com.astrogreg.gregpacks.common.data.inventory.OmniPackMenu;

import java.util.function.Supplier;

public class CPacketToolbeltConfig {

    public static final int TOGGLE_AUTO_REPLACE = 0;
    public static final int TOGGLE_AUTO_SWAP = 1;

    private final int action;

    public CPacketToolbeltConfig(int action) {
        this.action = action;
    }

    public static void encode(CPacketToolbeltConfig msg, FriendlyByteBuf buf) {
        buf.writeByte(msg.action);
    }

    public static CPacketToolbeltConfig decode(FriendlyByteBuf buf) {
        return new CPacketToolbeltConfig(buf.readByte());
    }

    public static void handle(CPacketToolbeltConfig msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer player = ctx.get().getSender();
            if (player == null) return;
            if (!(player.containerMenu instanceof OmniPackMenu menu)) return;

            OmniPackInventory upgrades = menu.getUpgradeInventory();
            ItemStack module = ToolbeltConfigHelper.findModule(upgrades);
            if (module.isEmpty() || DisabledModules.isDisabled(module)) return;

            if (msg.action == TOGGLE_AUTO_REPLACE) {
                ToolbeltConfigHelper.setAutoReplace(module, !ToolbeltConfigHelper.isAutoReplace(module));
            } else if (msg.action == TOGGLE_AUTO_SWAP) {
                if (!GregPacksConfig.INSTANCE.ModuleValues.toolbeltAutoSwapEnabled) return;
                ToolbeltConfigHelper.setAutoSwap(module, !ToolbeltConfigHelper.isAutoSwap(module));
            } else {
                return;
            }

            // saves the upgrades onto the pack stack and syncs the changed module to the client
            upgrades.setChanged();
            if (menu.getSourceBlockEntity() != null) menu.getSourceBlockEntity().setChanged();
        });
        ctx.get().setPacketHandled(true);
    }
}