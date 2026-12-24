package com.astrogreg.gregpacks.network.inventory;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.network.NetworkEvent;

import com.astrogreg.gregpacks.common.data.inventory.OpenPackHelper;
import com.astrogreg.gregpacks.common.data.item.OmniPackItem;
import com.astrogreg.gregpacks.common.data.item.OmniPackTier;
import com.astrogreg.gregpacks.common.data.util.helpers.WornPackHelper;
import com.astrogreg.gregpacks.common.registry.OmniPackBlockItem;
import com.astrogreg.gregpacks.network.PacketGuards;

import java.util.function.Supplier;

public class CPacketOpenOmniPack {

    public CPacketOpenOmniPack() {}

    public static void encode(CPacketOpenOmniPack msg, FriendlyByteBuf buf) {}

    public static CPacketOpenOmniPack decode(FriendlyByteBuf buf) {
        return new CPacketOpenOmniPack();
    }

    public static void handle(CPacketOpenOmniPack msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer player = ctx.get().getSender();
            if (player == null || !PacketGuards.allow(player, PacketGuards.Limit.OPEN)) return;

            var Inv = player.getInventory();
            int chestIndex = Inv.items.size() + EquipmentSlot.CHEST.getIndex();
            ItemStack chestStack = Inv.getItem(chestIndex);
            OmniPackTier chestTier = getTier(chestStack);
            if (chestTier != null) {
                OpenPackHelper.open(player, chestStack, chestTier, chestIndex);
                return;
            }

            for (ItemStack stack : WornPackHelper.backStacks(player)) {
                OmniPackTier tier = getTier(stack);
                if (tier == null) continue;
                OpenPackHelper.open(player, stack, tier, -1);
                return;
            }

            // Fallback
            for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
                ItemStack stack = player.getInventory().getItem(i);
                OmniPackTier tier = getTier(stack);
                if (tier == null) continue;
                OpenPackHelper.open(player, stack, tier, i);
                return;
            }
        });
        ctx.get().setPacketHandled(true);
    }

    private static OmniPackTier getTier(ItemStack stack) {
        if (stack.getItem() instanceof OmniPackItem packItem) return packItem.getTier();
        if (stack.getItem() instanceof OmniPackBlockItem blockItem) return blockItem.getBlock().getTier();
        return null;
    }
}
