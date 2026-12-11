package com.astrogreg.gregpacks.network.config;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.network.NetworkEvent;

import com.astrogreg.gregpacks.common.data.config.helpers.VoidConfigHelper;
import com.astrogreg.gregpacks.common.data.inventory.OmniPackInventory;
import com.astrogreg.gregpacks.common.data.inventory.OmniPackMenu;
import com.astrogreg.gregpacks.common.data.upgrade.UpgradeEffects;
import com.astrogreg.gregpacks.network.PacketGuards;

import java.util.Objects;
import java.util.function.Supplier;

public class CPacketVoidConfig {

    public static final int TOGGLE_ON = 0;
    public static final int TOGGLE_INVERSE = 1;
    public static final int SET_SLOT = 2;
    public static final int CLEAR_SLOT = 3;
    public static final int SET_RULE = 4;

    private final int action;
    private final int value;
    private final String text;

    public CPacketVoidConfig(int action, int value) {
        this(action, value, "");
    }

    public CPacketVoidConfig(int action, int value, String text) {
        this.action = action;
        this.value = value;
        String t = text == null ? "" : text;
        this.text = t.length() > VoidConfigHelper.MAX_RULE_LENGTH ?
                t.substring(0, VoidConfigHelper.MAX_RULE_LENGTH) : t;
    }

    public static void encode(CPacketVoidConfig msg, FriendlyByteBuf buf) {
        buf.writeByte(msg.action);
        buf.writeVarInt(msg.value);
        buf.writeUtf(msg.text, VoidConfigHelper.MAX_RULE_LENGTH);
    }

    public static CPacketVoidConfig decode(FriendlyByteBuf buf) {
        return new CPacketVoidConfig(buf.readByte(), buf.readVarInt(), buf.readUtf(VoidConfigHelper.MAX_RULE_LENGTH));
    }

    public static void handle(CPacketVoidConfig msg, Supplier<NetworkEvent.Context> ctx) {
        ServerPlayer player = ctx.get().getSender();
        OmniPackMenu menu = PacketGuards.menu(player);
        if (menu == null) return;

        OmniPackInventory upgrades = menu.getUpgradeInventory();
        UpgradeEffects effects = new UpgradeEffects(menu.getTier(), upgrades);
        if (!effects.hasVoid) return;

        ItemStack module = VoidConfigHelper.findModule(upgrades);
        if (module.isEmpty()) return;

        CompoundTag before = module.hasTag() ? module.getTag().copy() : null;

        if (msg.action == TOGGLE_ON) {
            VoidConfigHelper.setOn(module, !VoidConfigHelper.isOn(module));
        } else if (msg.action == TOGGLE_INVERSE) {
            if (!effects.hasVoidInverse) return;
            VoidConfigHelper.setInverse(module, !VoidConfigHelper.isInverse(module));
        } else if (msg.action == SET_SLOT) {
            if (msg.value < 0 || msg.value >= effects.voidSlots) return;
            ItemStack carried = menu.getCarried();
            if (carried.isEmpty()) return;
            VoidConfigHelper.setFilterItem(module, msg.value, carried);
        } else if (msg.action == CLEAR_SLOT) {
            if (msg.value < 0 || msg.value >= effects.voidSlots) return;
            VoidConfigHelper.setFilterItem(module, msg.value, ItemStack.EMPTY);
        } else if (msg.action == SET_RULE) {
            if (msg.value < 0 || msg.value >= effects.voidRules) return;
            VoidConfigHelper.setRule(module, msg.value, msg.text);
        } else {
            return;
        }

        if (Objects.equals(before, module.getTag())) return;

        upgrades.setChanged();
        if (menu.getSourceBlockEntity() != null) menu.getSourceBlockEntity().setChanged();
    }
}
