package com.astrogreg.gregpacks.common.data.fluid;

import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.capabilities.ICapabilityProvider;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.items.IItemHandler;

import com.astrogreg.gregpacks.common.data.energy.OmniPackEnergyHandler;
import com.astrogreg.gregpacks.common.data.inventory.OmniPackItemHandler;
import com.astrogreg.gregpacks.common.data.item.OmniPackTier;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

// Attaches IFluidHandlerItem, IEnergyStorage, and IItemHandler to OmniPack ItemStacks.
public class OmniPackCapabilityProvider implements ICapabilityProvider {

    private final ItemStack stack;
    private final OmniPackFluidHandler fluidHandler;
    private final OmniPackEnergyHandler energyHandler;
    private final OmniPackItemHandler itemHandler;

    private final LazyOptional<OmniPackFluidHandler> fluidOptional;
    private final LazyOptional<OmniPackEnergyHandler> energyOptional;
    private final LazyOptional<IItemHandler> itemOptional;

    public OmniPackCapabilityProvider(ItemStack stack, OmniPackTier tier) {
        this.stack = stack;
        this.fluidHandler = new OmniPackFluidHandler(stack, tier);
        this.energyHandler = new OmniPackEnergyHandler(stack, tier);
        this.itemHandler = new OmniPackItemHandler(stack, tier);
        this.fluidOptional = LazyOptional.of(() -> fluidHandler);
        this.energyOptional = LazyOptional.of(() -> energyHandler);
        this.itemOptional = LazyOptional.of(() -> itemHandler);
    }

    @Override
    public @NotNull <T> LazyOptional<T> getCapability(
                                                      @NotNull Capability<T> cap, @Nullable Direction side) {
        if (stack.isEmpty()) return LazyOptional.empty();
        if (cap == ForgeCapabilities.FLUID_HANDLER_ITEM) return fluidOptional.cast();
        if (cap == ForgeCapabilities.ENERGY) return energyOptional.cast();
        if (cap == ForgeCapabilities.ITEM_HANDLER) return itemOptional.cast();
        return LazyOptional.empty();
    }
}
