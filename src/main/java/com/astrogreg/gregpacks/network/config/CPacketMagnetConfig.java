package com.astrogreg.gregpacks.network.config;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.network.NetworkEvent;

import com.astrogreg.gregpacks.common.data.config.GregPacksConfig;
import com.astrogreg.gregpacks.common.data.config.helpers.MagnetConfigHelper;
import com.astrogreg.gregpacks.common.data.config.helpers.VoidConfigHelper;
import com.astrogreg.gregpacks.common.data.inventory.OmniPackInventory;
import com.astrogreg.gregpacks.common.data.inventory.OmniPackMenu;
import com.astrogreg.gregpacks.network.PacketGuards;

import java.util.Objects;
import java.util.function.Supplier;

public class CPacketMagnetConfig {

    public static final int RANGE = 0;
    public static final int TOGGLE_FILTER = 1;
    public static final int TOGGLE_MODE = 2;
    public static final int SET_SLOT = 3;
    public static final int CLEAR_SLOT = 4;
    public static final int SET_RULE = 5;

    private final int action;
    private final int value;
    private final String text;

    public CPacketMagnetConfig(int action, int value) {
        this(action, value, "");
    }

    public CPacketMagnetConfig(int action, int value, String text) {
        this.action = action;
        this.value = value;
        String t = text == null ? "" : text;
        this.text = t.length() > VoidConfigHelper.MAX_RULE_LENGTH ?
                t.substring(0, VoidConfigHelper.MAX_RULE_LENGTH) : t;
    }

    public static void encode(CPacketMagnetConfig msg, FriendlyByteBuf buf) {
        buf.writeByte(msg.action);
        buf.writeInt(msg.value);
        buf.writeUtf(msg.text, VoidConfigHelper.MAX_RULE_LENGTH);
    }

    public static CPacketMagnetConfig decode(FriendlyByteBuf buf) {
        return new CPacketMagnetConfig(buf.readByte(), buf.readInt(), buf.readUtf(VoidConfigHelper.MAX_RULE_LENGTH));
    }

    public static void handle(CPacketMagnetConfig msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer player = ctx.get().getSender();
            OmniPackMenu menu = PacketGuards.menu(player);
            if (menu == null) return;

            OmniPackInventory upgrades = menu.getUpgradeInventory();
            ItemStack module = MagnetConfigHelper.findModule(upgrades);
            if (module.isEmpty()) return;

            int maxRange = GregPacksConfig.INSTANCE.ModuleValues.magnetModule2Radius;

            CompoundTag before = module.hasTag() ? module.getTag().copy() : null;

            switch (msg.action) {
                case RANGE -> {
                    int delta = Math.max(-64, Math.min(64, msg.value));
                    int cur = MagnetConfigHelper.getRange(module, maxRange);
                    MagnetConfigHelper.setRange(module, cur + delta, maxRange);
                }
                case TOGGLE_FILTER -> MagnetConfigHelper.setFilterOn(module, !MagnetConfigHelper.isFilterOn(module));
                case TOGGLE_MODE -> MagnetConfigHelper.setWhitelist(module, !MagnetConfigHelper.isWhitelist(module));
                case SET_SLOT -> {
                    ItemStack carried = menu.getCarried();
                    if (carried.isEmpty()) return;
                    MagnetConfigHelper.setFilterItem(module, msg.value, carried);
                }
                case CLEAR_SLOT -> MagnetConfigHelper.setFilterItem(module, msg.value, ItemStack.EMPTY);
                case SET_RULE -> {
                    if (msg.value < 0 || msg.value >= MagnetConfigHelper.configuredRules()) return;
                    MagnetConfigHelper.setRule(module, msg.value, msg.text);
                }
                default -> {
                    return;
                }
            }

            if (Objects.equals(before, module.getTag())) return;

            upgrades.setChanged();
            if (menu.getSourceBlockEntity() != null) menu.getSourceBlockEntity().setChanged();
        });
        ctx.get().setPacketHandled(true);
    }
}
