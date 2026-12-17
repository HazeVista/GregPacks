package com.astrogreg.gregpacks.common.data.block;

import com.gregtechceu.gtceu.api.capability.IEnergyContainer;
import com.gregtechceu.gtceu.api.capability.forge.GTCapability;
import com.gregtechceu.gtceu.config.ConfigHolder;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.energy.IEnergyStorage;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.items.IItemHandler;

import com.astrogreg.gregpacks.common.data.config.helpers.ChargingConfigHelper;
import com.astrogreg.gregpacks.common.data.energy.OmniPackCharger;
import com.astrogreg.gregpacks.common.data.energy.OmniPackGTEnergyContainer;
import com.astrogreg.gregpacks.common.data.fluid.FluidNBTHelper;
import com.astrogreg.gregpacks.common.data.fluid.OmniPackFluidStorage;
import com.astrogreg.gregpacks.common.data.inventory.LockAwareItemHandler;
import com.astrogreg.gregpacks.common.data.inventory.OmniPackInventory;
import com.astrogreg.gregpacks.common.data.inventory.OmniPackMenu;
import com.astrogreg.gregpacks.common.data.inventory.PackNbtBudget;
import com.astrogreg.gregpacks.common.data.inventory.PackSlotLocks;
import com.astrogreg.gregpacks.common.data.item.OmniPackTier;
import com.astrogreg.gregpacks.common.data.upgrade.PlacedPackEffects;
import com.astrogreg.gregpacks.common.data.upgrade.UpgradeEffects;
import com.astrogreg.gregpacks.common.data.upgrade.UpgradeType;
import com.astrogreg.gregpacks.common.data.util.OmniPackTickHandler;
import com.astrogreg.gregpacks.common.data.util.helpers.ToolbeltHelper;
import com.astrogreg.gregpacks.common.registry.GregPacksBlockEntities;
import org.jetbrains.annotations.NotNull;

import javax.annotation.Nullable;

public class OmniPackBlockEntity extends BlockEntity implements MenuProvider {

    private final OmniPackTier tier;
    private OmniPackInventory packInventory;
    private OmniPackInventory upgradeInventory;
    private OmniPackInventory chargingInventory = new OmniPackInventory(OmniPackCharger.MAX_SLOTS);
    private OmniPackInventory toolbeltInventory = new OmniPackInventory(ToolbeltHelper.SLOTS);
    private OmniPackInventory stoneCutterInventory = new OmniPackInventory(1);
    private final PackSlotLocks slotLocks = new PackSlotLocks();
    private FluidStack fluid = FluidStack.EMPTY;
    private long storedEU = 0L;
    private final PlacedPackEffects effectsCache;
    private final PackNbtBudget nbtBudget = PackNbtBudget
            .lazy(() -> PackNbtBudget.payloadSize(saveWithoutMetadata()));

    private boolean pickedUp = false;
    private boolean beltIdle = false;

    public void setPickedUp(boolean pickedUp) {
        this.pickedUp = pickedUp;
    }

    private LazyOptional<IItemHandler> itemCap;
    private final LazyOptional<IFluidHandler> fluidCap;
    private final LazyOptional<IEnergyContainer> gtEnergyCap;
    private final LazyOptional<IEnergyStorage> forgeEnergyCap;

    public OmniPackBlockEntity(BlockPos pos, BlockState state, OmniPackTier tier) {
        super(GregPacksBlockEntities.getTypeForTier(tier), pos, state);
        this.tier = tier;
        this.effectsCache = new PlacedPackEffects(tier);
        this.packInventory = new OmniPackInventory(tier.defaultSlots);
        this.upgradeInventory = new OmniPackInventory(tier.defaultMaxUpgrades);
        bindOversize(packInventory);
        bindBudget();

        refreshItemCap();

        this.fluidCap = LazyOptional.of(() -> new OmniPackFluidStorage() {

            @Override
            protected @NotNull FluidStack readFluid() {
                return fluid.isEmpty() ? FluidStack.EMPTY : fluid.copy();
            }

            @Override
            protected void writeFluid(@NotNull FluidStack stack) {
                fluid = stack.isEmpty() ? FluidStack.EMPTY : stack;
                markDirty();
            }

            @Override
            protected @NotNull FluidStack peekFluid() {
                return fluid.isEmpty() ? FluidStack.EMPTY : fluid;
            }

            @Override
            protected int capacity() {
                int total = getEffects().totalFluidStorage;
                return total <= 0 ? 0 : Math.max(1000, total);
            }
        });

        this.gtEnergyCap = LazyOptional.of(() -> new OmniPackGTEnergyContainer(this, tier));

        this.forgeEnergyCap = LazyOptional.of(() -> new IEnergyStorage() {

            // Amounts follow GTCEu config ratios
            @Override
            public int getEnergyStored() {
                return toFe(storedEU);
            }

            @Override
            public int getMaxEnergyStored() {
                return toFe(getEffects().totalEnergyStorage);
            }

            @Override
            public int receiveEnergy(int max, boolean sim) {
                long cap = getEffects().totalEnergyStorage;
                long space = cap - storedEU;
                if (space <= 0 || max <= 0) return 0;

                int feToEu = Math.max(1, ConfigHolder.INSTANCE.compat.energy.feToEuRatio);
                long euAccepted = Math.min(space, max / feToEu); // whole EU only
                if (euAccepted <= 0) return 0;

                if (!sim) {
                    storedEU += euAccepted;
                    markDirty();
                }
                return (int) (euAccepted * feToEu); // never more than max
            }

            @Override
            public int extractEnergy(int max, boolean sim) {
                return 0;
            }

            @Override
            public boolean canExtract() {
                return false;
            }

            @Override
            public boolean canReceive() {
                return true;
            }
        });
    }

    private void refreshItemCap() {
        if (itemCap != null) itemCap.invalidate();
        itemCap = LazyOptional.of(() -> new LockAwareItemHandler(packInventory));
    }

    private void bindOversize(OmniPackInventory inv) {
        inv.setOversizeAllowed(this::oversizeInstalled);
        inv.bindLocks(slotLocks);
    }

    private boolean oversizeInstalled() {
        Level l = getLevel();
        if (l == null || l.isClientSide) return UpgradeEffects.hasInstalled(upgradeInventory, UpgradeType.OVERSIZE);
        return getEffects().hasOversize;
    }

    public UpgradeEffects getEffects() {
        return effectsCache.get(upgradeInventory, getLevel());
    }

    private void markDirty() {
        Level l = getLevel();
        if (l != null) l.blockEntityChanged(worldPosition);
    }

    private void bindBudget() {
        packInventory.bindBudget(nbtBudget, true);
        upgradeInventory.bindBudget(nbtBudget, false);
        chargingInventory.bindBudget(nbtBudget, true);
        toolbeltInventory.bindBudget(nbtBudget, true);
        stoneCutterInventory.bindBudget(nbtBudget, true);
    }

    private static int toFe(long eu) {
        long ratio = Math.max(1, ConfigHolder.INSTANCE.compat.energy.euToFeRatio);
        if (eu > Integer.MAX_VALUE / ratio) return Integer.MAX_VALUE;
        return (int) (eu * ratio);
    }

    @Override
    public @NotNull Component getDisplayName() {
        return Component.translatable("container.gregpacks.omnipack");
    }

    // resizes the inventory to match item capacity modules
    public void syncPackSize() {
        UpgradeEffects effects = new UpgradeEffects(tier, upgradeInventory);
        if (effects.totalSlots != packInventory.getContainerSize()) {
            OmniPackInventory resized = new OmniPackInventory(effects.totalSlots);
            bindOversize(resized);
            for (int i = 0; i < Math.min(effects.totalSlots, packInventory.getContainerSize()); i++) {
                resized.setItem(i, packInventory.getItem(i));
            }
            packInventory = resized;
            bindBudget();
            nbtBudget.invalidate();
            refreshItemCap();
            setChanged();
        }
    }

    @Override
    public AbstractContainerMenu createMenu(int windowId, @NotNull Inventory playerInv, @NotNull Player player) {
        syncPackSize();
        nbtBudget.invalidate();

        OmniPackMenu menu = new OmniPackMenu(windowId, playerInv, packInventory, upgradeInventory, chargingInventory,
                toolbeltInventory, stoneCutterInventory, tier);
        menu.setSourceBlockEntity(this);
        menu.setNbtBudget(nbtBudget);
        if (player instanceof ServerPlayer sp) menu.setServerPlayer(sp);
        return menu;
    }

    @Override
    public <T> @NotNull LazyOptional<T> getCapability(@NotNull Capability<T> cap, @Nullable Direction side) {
        if (cap == ForgeCapabilities.ITEM_HANDLER) return itemCap.cast();
        // Tiers with no base storage expose no fluid or energy capability, so pipes and cables don't connect
        if (cap == ForgeCapabilities.FLUID_HANDLER) {
            return tier.defaultFluidStorage > 0 ? fluidCap.cast() : LazyOptional.empty();
        }
        if (cap == GTCapability.CAPABILITY_ENERGY_CONTAINER) {
            return tier.defaultEnergyStorage > 0 ? gtEnergyCap.cast() : LazyOptional.empty();
        }
        if (cap == ForgeCapabilities.ENERGY) {
            return tier.defaultEnergyStorage > 0 ? forgeEnergyCap.cast() : LazyOptional.empty();
        }
        return super.getCapability(cap, side);
    }

    public void loadFromItemStack(ItemStack stack) {
        OmniPackInventory upgrades = OmniPackInventory.fromUpgradeItem(stack, tier.defaultMaxUpgrades);
        UpgradeEffects effects = new UpgradeEffects(tier, upgrades);

        slotLocks.loadFromStack(stack);
        this.packInventory = OmniPackInventory.fromItem(stack, effects.totalSlots);
        this.upgradeInventory = upgrades;
        bindOversize(this.packInventory);
        refreshItemCap();
        this.chargingInventory = OmniPackInventory.fromChargingItem(stack, OmniPackCharger.MAX_SLOTS);
        this.toolbeltInventory = OmniPackInventory.fromToolbeltItem(stack, ToolbeltHelper.SLOTS);
        this.stoneCutterInventory = OmniPackInventory.fromStoneCutterItem(stack, 1);
        bindBudget();
        nbtBudget.invalidate();
        this.storedEU = OmniPackTickHandler.getStoredEU(stack);
        this.fluid = FluidNBTHelper.getFluid(stack);
        setChanged();
    }

    public ItemStack toItemStack() {
        ItemStack stack = new ItemStack(GregPacksBlocks.getItemForTier(tier));
        packInventory.saveToItem(stack);
        slotLocks.saveToStack(stack);
        upgradeInventory.saveUpgradesToItem(stack);
        chargingInventory.saveChargingToItem(stack);
        toolbeltInventory.saveToolbeltToItem(stack);
        stoneCutterInventory.saveStoneCutterToItem(stack);

        if (storedEU > 0) {
            OmniPackTickHandler.setStoredEU(stack, storedEU,
                    new UpgradeEffects(tier, upgradeInventory).totalEnergyStorage);
        }
        if (!fluid.isEmpty()) {
            FluidNBTHelper.setFluid(stack, fluid);
        }
        return stack;
    }

    public void setFluid(FluidStack newFluid) {
        this.fluid = (newFluid == null) ? FluidStack.EMPTY : newFluid;
        setChanged();
    }

    // EU helpers
    public void addStoredEU(long amount) {
        long cap = getEffects().totalEnergyStorage;
        storedEU = Math.min(storedEU + amount, cap);
        markDirty();
    }

    public void setStoredEUDirect(long value) {
        storedEU = value;
        markDirty();
    }

    @Override
    public void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.put("Items", packInventory.serializeToTag());
        slotLocks.saveTo(tag);
        tag.put("Upgrades", upgradeInventory.serializeToTag());
        tag.put("ChargingItems", chargingInventory.serializeToTag());
        tag.put("ToolbeltItems", toolbeltInventory.serializeToTag());
        tag.put("StoneCutterItems", stoneCutterInventory.serializeToTag());
        if (storedEU > 0) tag.putLong("StoredEU", storedEU);
        if (!fluid.isEmpty()) tag.put("Fluid", fluid.writeToNBT(new CompoundTag()));
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        slotLocks.loadFrom(tag);
        upgradeInventory.deserializeFromTag(tag.getList("Upgrades", 10));
        int expectedSlots = new UpgradeEffects(tier, upgradeInventory).totalSlots;
        if (expectedSlots != packInventory.getContainerSize()) {
            this.packInventory = new OmniPackInventory(expectedSlots);
            bindOversize(this.packInventory);
            bindBudget();
            refreshItemCap();
        }
        packInventory.deserializeFromTag(tag.getList("Items", 10));
        chargingInventory.deserializeFromTag(tag.getList("ChargingItems", 10));
        toolbeltInventory.deserializeFromTag(tag.getList("ToolbeltItems", 10));
        stoneCutterInventory.deserializeFromTag(tag.getList("StoneCutterItems", 10));
        storedEU = tag.getLong("StoredEU");
        fluid = tag.contains("Fluid") ? FluidStack.loadFluidStackFromNBT(tag.getCompound("Fluid")) : FluidStack.EMPTY;
        nbtBudget.invalidate();
    }

    @Override
    public void invalidateCaps() {
        super.invalidateCaps();
        itemCap.invalidate();
        fluidCap.invalidate();
        gtEnergyCap.invalidate();
        forgeEnergyCap.invalidate();
    }

    public FluidStack getFluid() {
        return this.fluid != null ? this.fluid : FluidStack.EMPTY;
    }

    public boolean isPickedUp() {
        return pickedUp;
    }

    public OmniPackTier getTier() {
        return tier;
    }

    public OmniPackInventory getPackInventory() {
        return packInventory;
    }

    public OmniPackInventory getUpgradeInventory() {
        return upgradeInventory;
    }

    public OmniPackInventory getChargingInventory() {
        return chargingInventory;
    }

    public OmniPackInventory getToolbeltInventory() {
        return toolbeltInventory;
    }

    public OmniPackInventory getStoneCutterInventory() {
        return stoneCutterInventory;
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, OmniPackBlockEntity be) {
        if (level.isClientSide || be.storedEU <= 0) return;
        boolean beltDue = !be.beltIdle || level.getGameTime() % OmniPackCharger.BELT_IDLE_INTERVAL == 0;
        if (!beltDue && be.chargingInventory.isEmpty()) return;

        UpgradeEffects effects = be.getEffects();
        if (!effects.hasCharging || effects.chargeRatePerItem <= 0) return;
        long used = OmniPackCharger.chargeSlots(be.chargingInventory, effects.chargingSlots, be.storedEU,
                effects.chargeRatePerItem);

        // the charging slots go first then the belt gets what is left this tick
        long left = be.storedEU - used;
        if (beltDue && left > 0 && effects.hasToolbelt) {
            long beltUsed = ChargingConfigHelper.chargesBelt(be.upgradeInventory) ?
                    OmniPackCharger.chargeBelt(be.toolbeltInventory, left, effects.chargeRatePerItem) : 0L;
            be.beltIdle = beltUsed <= 0;
            used += beltUsed;
        }

        if (used > 0) {
            be.storedEU -= used;
            be.markDirty();
        }
    }

    public long getStoredEU() {
        return storedEU;
    }
}
