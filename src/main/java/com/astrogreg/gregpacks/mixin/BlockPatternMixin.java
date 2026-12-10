package com.astrogreg.gregpacks.mixin;

import com.gregtechceu.gtceu.api.pattern.BlockPattern;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.items.IItemHandler;

import com.astrogreg.gregpacks.common.data.util.helpers.WornPackHelper;
import org.jetbrains.annotations.NotNull;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

import java.util.ArrayList;
import java.util.List;

/**
 * Extends GTCEu's BlockPattern.autoBuild player inventory lookup to also include
 * OmniPacks equipped in the Curios "back" slot.
 */
@Mixin(value = BlockPattern.class, remap = false)
public class BlockPatternMixin {

    @SuppressWarnings("unchecked")
    @Redirect(
              method = "autoBuild(Lnet/minecraft/world/entity/player/Player;Lcom/gregtechceu/gtceu/api/pattern/MultiblockState;)V",
              at = @At(
                       value = "INVOKE",
                       target = "Lnet/minecraft/world/entity/player/Player;getCapability(Lnet/minecraftforge/common/capabilities/Capability;)Lnet/minecraftforge/common/util/LazyOptional;"))
    private <T> LazyOptional<T> gregpacks$includeCuriosPacks(Player player, Capability<T> cap) {
        LazyOptional<T> original = player.getCapability(cap);
        if (cap != ForgeCapabilities.ITEM_HANDLER) {
            return original;
        }

        List<ItemStack> wornPacks = WornPackHelper.findAllCurios(player);
        if (wornPacks.isEmpty()) {
            return original;
        }

        List<IItemHandler> handlers = new ArrayList<>();
        IItemHandler playerHandler = original.resolve().map(IItemHandler.class::cast).orElse(null);
        if (playerHandler != null) {
            handlers.add(playerHandler);
        }

        boolean addedPack = false;
        for (ItemStack pack : wornPacks) {
            IItemHandler packHandler = pack.getCapability(ForgeCapabilities.ITEM_HANDLER).resolve().orElse(null);
            if (packHandler != null) {
                handlers.add(packHandler);
                addedPack = true;
            }
        }

        if (!addedPack) {
            return original;
        }

        IItemHandler composite = new CompositeItemHandler(handlers);
        return (LazyOptional<T>) LazyOptional.of(() -> composite);
    }

    private static final class CompositeItemHandler implements IItemHandler {

        private final List<IItemHandler> handlers;
        private final int totalSlots;

        private CompositeItemHandler(List<IItemHandler> handlers) {
            this.handlers = handlers;
            int count = 0;
            for (IItemHandler handler : handlers) {
                count += handler.getSlots();
            }
            this.totalSlots = count;
        }

        @Override
        public int getSlots() {
            return totalSlots;
        }

        @Override
        public @NotNull ItemStack getStackInSlot(int slot) {
            int local = slot;
            for (IItemHandler handler : handlers) {
                int slots = handler.getSlots();
                if (local < slots) {
                    return handler.getStackInSlot(local);
                }
                local -= slots;
            }
            return ItemStack.EMPTY;
        }

        @Override
        public @NotNull ItemStack insertItem(int slot, @NotNull ItemStack stack, boolean simulate) {
            int local = slot;
            for (IItemHandler handler : handlers) {
                int slots = handler.getSlots();
                if (local < slots) {
                    return handler.insertItem(local, stack, simulate);
                }
                local -= slots;
            }
            return stack;
        }

        @Override
        public @NotNull ItemStack extractItem(int slot, int amount, boolean simulate) {
            int local = slot;
            for (IItemHandler handler : handlers) {
                int slots = handler.getSlots();
                if (local < slots) {
                    return handler.extractItem(local, amount, simulate);
                }
                local -= slots;
            }
            return ItemStack.EMPTY;
        }

        @Override
        public int getSlotLimit(int slot) {
            int local = slot;
            for (IItemHandler handler : handlers) {
                int slots = handler.getSlots();
                if (local < slots) {
                    return handler.getSlotLimit(local);
                }
                local -= slots;
            }
            return 0;
        }

        @Override
        public boolean isItemValid(int slot, @NotNull ItemStack stack) {
            int local = slot;
            for (IItemHandler handler : handlers) {
                int slots = handler.getSlots();
                if (local < slots) {
                    return handler.isItemValid(local, stack);
                }
                local -= slots;
            }
            return false;
        }
    }
}
