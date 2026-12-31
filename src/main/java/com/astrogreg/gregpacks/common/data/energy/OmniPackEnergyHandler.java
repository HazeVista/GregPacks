package com.astrogreg.gregpacks.common.data.energy;

import com.gregtechceu.gtceu.config.ConfigHolder;

import net.minecraft.world.item.ItemStack;
import net.minecraftforge.energy.IEnergyStorage;

import com.astrogreg.gregpacks.common.data.inventory.OmniPackInventory;
import com.astrogreg.gregpacks.common.data.item.OmniPackTier;
import com.astrogreg.gregpacks.common.data.upgrade.UpgradeEffects;
import com.astrogreg.gregpacks.common.data.util.OmniPackTickHandler;

/**
 * IEnergyStorage implementation for OmniPack ItemStacks.
 * <p>
 * Capacity is read from installed upgrade modules so it always reflects
 * the current state of the pack. EU is stored in the item NBT under StoredEU
 * via {@link OmniPackTickHandler}.
 */
public class OmniPackEnergyHandler implements IEnergyStorage {

    private final ItemStack container;
    private final OmniPackTier tier;

    public OmniPackEnergyHandler(ItemStack container, OmniPackTier tier) {
        this.container = container;
        this.tier = tier;
    }

    private long capacityEU() {
        OmniPackInventory upgradeInv = OmniPackInventory.fromUpgradeItem(container, tier.defaultMaxUpgrades);
        return new UpgradeEffects(tier, upgradeInv).totalEnergyStorage;
    }

    // Capacity
    @Override
    public int getMaxEnergyStored() {
        return toFE(capacityEU());
    }

    @Override
    public int getEnergyStored() {
        return toFE(OmniPackTickHandler.getStoredEU(container));
    }

    @Override
    public int receiveEnergy(int maxReceive, boolean simulate) {
        if (maxReceive <= 0) return 0;

        long stored = OmniPackTickHandler.getStoredEU(container);
        long capacity = capacityEU();
        long space = capacity - stored;
        if (space <= 0) return 0;

        int FEtoEU = Math.max(1, ConfigHolder.INSTANCE.compat.energy.feToEuRatio);
        long euAccepted = Math.min(space, maxReceive / FEtoEU);
        if (euAccepted <= 0) return 0;

        if (!simulate) {
            OmniPackTickHandler.setStoredEU(container, stored + euAccepted, capacity);
        }
        return (int) (euAccepted * FEtoEU);
    }

    @Override
    public int extractEnergy(int maxExtract, boolean simulate) {
        if (maxExtract <= 0) return 0;

        long stored = OmniPackTickHandler.getStoredEU(container);
        if (stored <= 0) return 0;

        int EUtoFE = EUtoFE();
        long euDrained = Math.min(stored, maxExtract / EUtoFE);
        if (euDrained <= 0) return 0;

        if (!simulate) {
            OmniPackTickHandler.setStoredEU(container, stored - euDrained, capacityEU());
        }
        return (int) (euDrained * EUtoFE);
    }

    @Override
    public boolean canReceive() {
        return true;
    }

    @Override
    public boolean canExtract() {
        return true;
    }

    private static int EUtoFE() {
        return Math.max(1, ConfigHolder.INSTANCE.compat.energy.euToFeRatio);
    }

    private static int toFE(long eu) {
        int ratio = EUtoFE();
        if (eu > Integer.MAX_VALUE / ratio) return Integer.MAX_VALUE;
        return (int) (eu * ratio);
    }
}
