package com.astrogreg.gregpacks.network.config;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.network.NetworkEvent;

import com.astrogreg.gregpacks.common.data.config.helpers.JetpackConfigHelper;
import com.astrogreg.gregpacks.common.data.inventory.OmniPackMenu;
import com.astrogreg.gregpacks.network.PacketGuards;

import java.util.function.Supplier;

public class CPacketJetpackConfig {

    private final boolean isSpeed;
    private final int delta;

    public CPacketJetpackConfig(boolean isSpeed, int delta) {
        this.isSpeed = isSpeed;
        this.delta = delta;
    }

    public static void encode(CPacketJetpackConfig msg, FriendlyByteBuf buf) {
        buf.writeBoolean(msg.isSpeed);
        buf.writeByte(msg.delta);
    }

    public static CPacketJetpackConfig decode(FriendlyByteBuf buf) {
        return new CPacketJetpackConfig(buf.readBoolean(), buf.readByte());
    }

    public static void handle(CPacketJetpackConfig msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer player = ctx.get().getSender();
            OmniPackMenu menu = PacketGuards.menu(player);
            if (menu == null) return;

            // only the Jetpack II module inside the pack this player has open can be edited
            ItemStack module = JetpackConfigHelper.findModule(menu.getUpgradeInventory());
            if (module.isEmpty()) return;

            int delta = Integer.signum(msg.delta);
            int speed = JetpackConfigHelper.getSpeed(module);
            int thrust = JetpackConfigHelper.getThrust(module);
            if (msg.isSpeed) {
                JetpackConfigHelper.setSpeed(module, speed + delta);
            } else {
                JetpackConfigHelper.setThrust(module, thrust + delta);
            }
            if (JetpackConfigHelper.getSpeed(module) == speed && JetpackConfigHelper.getThrust(module) == thrust)
                return;

            menu.getUpgradeInventory().setChanged();
            if (menu.getSourceBlockEntity() != null) menu.getSourceBlockEntity().setChanged();
        });
        ctx.get().setPacketHandled(true);
    }
}
