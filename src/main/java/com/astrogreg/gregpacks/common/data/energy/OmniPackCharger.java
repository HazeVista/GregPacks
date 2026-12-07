package com.astrogreg.gregpacks.common.data.energy;

import com.gregtechceu.gtceu.api.capability.IElectricItem;
import com.gregtechceu.gtceu.api.capability.forge.GTCapability;
import com.gregtechceu.gtceu.config.ConfigHolder;

import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.energy.IEnergyStorage;

/**
 * Pushes EU from a pack into the items in its charging slots.
 * GT items always count. FE items only count while GTCEu's enableFEConverters is on.
 */
public final class OmniPackCharger {

    // Charging inventories always hold this many slots so a lowered config never voids items
    public static final int MAX_SLOTS = 9;

    private OmniPackCharger() {}

    public static boolean isChargeable(ItemStack stack) {
        if (stack.isEmpty()) return false;

        IElectricItem electric = stack.getCapability(GTCapability.CAPABILITY_ELECTRIC_ITEM).resolve().orElse(null);
        if (electric != null) return electric.chargeable();

        if (!ConfigHolder.INSTANCE.compat.energy.enableFEConverters) return false;
        IEnergyStorage fe = stack.getCapability(ForgeCapabilities.ENERGY).resolve().orElse(null);
        return fe != null && fe.canReceive();
    }

    public static long chargeSlots(Container inv, int slotLimit, long availableEU, long ratePerItem) {
        if (availableEU <= 0 || ratePerItem <= 0) return 0L;

        var energyCfg = ConfigHolder.INSTANCE.compat.energy;
        boolean feEnabled = energyCfg.enableFEConverters;
        int euToFe = Math.max(1, energyCfg.euToFeRatio);

        long remaining = availableEU;
        int limit = Math.min(slotLimit, inv.getContainerSize());

        for (int i = 0; i < limit && remaining > 0; i++) {
            ItemStack stack = inv.getItem(i);
            if (stack.isEmpty()) continue;

            long budget = Math.min(remaining, ratePerItem);

            IElectricItem electric = stack.getCapability(GTCapability.CAPABILITY_ELECTRIC_ITEM).resolve().orElse(null);
            if (electric != null) {
                if (!electric.chargeable()) continue;
                long charged = electric.charge(budget, Integer.MAX_VALUE, true, false);
                if (charged > 0) remaining -= charged;
                continue;
            }

            if (!feEnabled) continue;
            IEnergyStorage fe = stack.getCapability(ForgeCapabilities.ENERGY).resolve().orElse(null);
            if (fe == null || !fe.canReceive()) continue;

            long euBudget = Math.min(budget, Integer.MAX_VALUE / euToFe);
            if (euBudget <= 0) continue;
            int accepted = fe.receiveEnergy((int) (euBudget * euToFe), true);
            long euUsed = accepted / euToFe; // whole EU only
            if (euUsed <= 0) continue;

            int sent = fe.receiveEnergy((int) (euUsed * euToFe), false);
            long used = Math.min(remaining, (sent + euToFe - 1L) / euToFe);
            if (used > 0) remaining -= used;
        }

        return availableEU - remaining;
    }
}
