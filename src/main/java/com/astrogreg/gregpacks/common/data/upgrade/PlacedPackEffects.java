package com.astrogreg.gregpacks.common.data.upgrade;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import com.astrogreg.gregpacks.common.data.inventory.OmniPackInventory;
import com.astrogreg.gregpacks.common.data.item.OmniPackTier;

public final class PlacedPackEffects {

    private final OmniPackTier tier;
    private Snapshot snapshot;

    private record Snapshot(ItemStack[] stacks, Object config, int epoch, UpgradeEffects effects) {}

    public PlacedPackEffects(OmniPackTier tier) {
        this.tier = tier;
    }

    // Lookup
    public UpgradeEffects get(OmniPackInventory upgrades, Level level) {
        if (level == null || level.isClientSide) return new UpgradeEffects(tier, upgrades);

        Object config = UpgradeEffectsCache.configToken(level.getGameTime());
        int epoch = UpgradeEffectsCache.epoch();
        Snapshot s = snapshot;
        if (s != null && s.config == config && s.epoch == epoch && sameStacks(s.stacks, upgrades)) {
            return s.effects;
        }

        UpgradeEffects effects = new UpgradeEffects(tier, upgrades);
        ItemStack[] copy = new ItemStack[upgrades.getContainerSize()];
        for (int i = 0; i < copy.length; i++) copy[i] = upgrades.getItem(i).copy();
        snapshot = new Snapshot(copy, config, epoch, effects);
        return effects;
    }

    private static boolean sameStacks(ItemStack[] saved, OmniPackInventory upgrades) {
        if (saved.length != upgrades.getContainerSize()) return false;
        for (int i = 0; i < saved.length; i++) {
            if (!ItemStack.matches(saved[i], upgrades.getItem(i))) return false;
        }
        return true;
    }
}
