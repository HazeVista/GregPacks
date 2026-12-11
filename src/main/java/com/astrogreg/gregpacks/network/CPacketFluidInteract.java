package com.astrogreg.gregpacks.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.fluids.FluidActionResult;
import net.minecraftforge.fluids.FluidUtil;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.network.NetworkEvent;

import com.astrogreg.gregpacks.common.data.block.OmniPackBlockEntity;
import com.astrogreg.gregpacks.common.data.inventory.OmniPackMenu;

import java.util.function.Supplier;

public class CPacketFluidInteract {

    private final boolean isLeftClick;

    public CPacketFluidInteract(boolean isLeftClick) {
        this.isLeftClick = isLeftClick;
    }

    public static void encode(CPacketFluidInteract msg, FriendlyByteBuf buf) {
        buf.writeBoolean(msg.isLeftClick);
    }

    public static CPacketFluidInteract decode(FriendlyByteBuf buf) {
        return new CPacketFluidInteract(buf.readBoolean());
    }

    public static void handle(CPacketFluidInteract msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer player = ctx.get().getSender();
            OmniPackMenu menu = PacketGuards.menu(player);
            if (menu == null) return;

            ItemStack carried = menu.getCarried();
            if (carried.isEmpty()) return;

            IFluidHandler packHandler = menu.getFluidHandler();
            if (packHandler == null) return;

            ItemStack single = carried.copyWithCount(1);
            FluidActionResult result = FluidActionResult.FAILURE;

            if (msg.isLeftClick) {
                result = FluidUtil.tryEmptyContainer(single, packHandler, Integer.MAX_VALUE, player, true);

                if (!result.isSuccess()) {
                    result = single.getCapability(ForgeCapabilities.FLUID_HANDLER_ITEM).map(itemHandler -> {
                        // source = itemHandler (drum), destination = pack
                        int moved = FluidUtil.tryFluidTransfer(packHandler, itemHandler, Integer.MAX_VALUE, true)
                                .getAmount();
                        return moved > 0 ? new FluidActionResult(itemHandler.getContainer()) :
                                FluidActionResult.FAILURE;
                    }).orElse(FluidActionResult.FAILURE);
                }
            } else {
                result = single.getCapability(ForgeCapabilities.FLUID_HANDLER_ITEM).map(itemHandler -> {
                    int moved = FluidUtil.tryFluidTransfer(itemHandler, packHandler, Integer.MAX_VALUE, true)
                            .getAmount();
                    return moved > 0 ? new FluidActionResult(itemHandler.getContainer()) : FluidActionResult.FAILURE;
                }).orElse(FluidActionResult.FAILURE);

                if (!result.isSuccess()) {
                    result = FluidUtil.tryFillContainer(single, packHandler, Integer.MAX_VALUE, player, true);
                }
            }

            if (result.isSuccess()) {
                if (carried.getCount() == 1) {
                    menu.setCarried(result.getResult());
                } else {
                    carried.shrink(1);
                    menu.setCarried(carried);
                    ItemStack out = result.getResult();
                    if (!out.isEmpty()) player.getInventory().placeItemBackInInventory(out);
                }
                menu.broadcastChanges();

                OmniPackBlockEntity be = menu.getSourceBlockEntity();
                if (be != null) {
                    be.setChanged();
                    player.level().sendBlockUpdated(
                            be.getBlockPos(), be.getBlockState(), be.getBlockState(), 3);
                }
            }
        });
        ctx.get().setPacketHandled(true);
    }
}
