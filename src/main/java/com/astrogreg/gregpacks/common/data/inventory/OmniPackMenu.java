package com.astrogreg.gregpacks.common.data.inventory;

import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.StonecutterRecipe;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.registries.ForgeRegistries;

import com.astrogreg.gregpacks.common.data.block.OmniPackBlock;
import com.astrogreg.gregpacks.common.data.block.OmniPackBlockEntity;
import com.astrogreg.gregpacks.common.data.config.DisabledModules;
import com.astrogreg.gregpacks.common.data.config.GregPacksConfig;
import com.astrogreg.gregpacks.common.data.config.helpers.ChargingConfigHelper;
import com.astrogreg.gregpacks.common.data.config.helpers.JetpackConfigHelper;
import com.astrogreg.gregpacks.common.data.config.helpers.MagnetConfigHelper;
import com.astrogreg.gregpacks.common.data.config.helpers.ToolbeltConfigHelper;
import com.astrogreg.gregpacks.common.data.config.helpers.VoidConfigHelper;
import com.astrogreg.gregpacks.common.data.energy.OmniPackCharger;
import com.astrogreg.gregpacks.common.data.fluid.FluidNBTHelper;
import com.astrogreg.gregpacks.common.data.item.OmniPackTier;
import com.astrogreg.gregpacks.common.data.item.UpgradeItem;
import com.astrogreg.gregpacks.common.data.tag.PackTags;
import com.astrogreg.gregpacks.common.data.upgrade.UpgradeCategory;
import com.astrogreg.gregpacks.common.data.upgrade.UpgradeEffects;
import com.astrogreg.gregpacks.common.data.upgrade.UpgradeType;
import com.astrogreg.gregpacks.common.data.util.BeltReturnHandler;
import com.astrogreg.gregpacks.common.data.util.OmniPackTickHandler;
import com.astrogreg.gregpacks.common.data.util.helpers.CraftingToolHelper;
import com.astrogreg.gregpacks.common.data.util.helpers.ToolbeltHelper;
import com.astrogreg.gregpacks.common.registry.GregPacksMenus;
import com.astrogreg.gregpacks.network.GregPacksNetwork;
import com.astrogreg.gregpacks.network.server.SPacketFluidSync;
import com.astrogreg.gregpacks.network.server.SPacketSlotLocks;

import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import javax.annotation.Nullable;

public class OmniPackMenu extends AbstractContainerMenu {

    public static final int SLOT_SIZE = 18;
    public static final int PACK_START_X = 8;
    public static final int PACK_START_Y = 22;
    public static final int COLS = 9;
    private final int packSlots;
    private final int maxUpgrades;
    private int packSlotIndex = -1;
    private final OmniPackInventory packInventory;
    private final OmniPackInventory upgradeInventory;
    private final OmniPackTier tier;
    private final ContainerData fluidData = new SimpleContainerData(4);
    private final ContainerData energyData = new SimpleContainerData(4);
    private final ContainerData jetpackData = new SimpleContainerData(2);
    private final ContainerData chargeData = new SimpleContainerData(2);
    private final ContainerData voidData = new SimpleContainerData(2);
    private final ContainerData magnetData = new SimpleContainerData(1);
    private final ContainerData craftData = new SimpleContainerData(2);
    public static final int BUTTON_TOGGLE_REPLACE = 100;
    public static final int BUTTON_TOGGLE_STONE_REPLACE = 101;
    public static final int BUTTON_TOGGLE_BELT_CHARGE = 102;
    private static final String TAG_REPLACE_ITEMS = "CraftingReplaceItems";
    private static final String TAG_REPLACE_STONE = "StoneCutterReplaceItems";
    private final OmniPackInventory chargingInventory;
    private final int chargingSlots;
    private int chargingSlotStart = -1;
    private final OmniPackInventory toolbeltInventory;
    private int toolbeltSlotStart = -1;

    // Stone cutter module
    private final OmniPackInventory stoneCutterInventory;
    private final ResultContainer stoneCutterResult = new ResultContainer();
    private final DataSlot selectedStoneRecipe = DataSlot.standalone();
    private List<StonecutterRecipe> stoneRecipes = List.of();
    private ItemStack lastStoneInput = ItemStack.EMPTY;
    private int stoneCutterInputSlot = -1;
    private int stoneCutterResultSlot = -1;

    private OmniPackCraftingContainer craftingContainer = null;
    private final ResultContainer craftingResult = new ResultContainer();
    private int craftingGridStart = -1;
    private int craftingResultSlot = -1;
    private HideableResultSlot craftingResultSlotObj = null;
    private boolean craftingInstalled = false;

    // Batched crafting and stonecutter work
    private CraftingRecipe cachedCraftRecipe = null;
    private boolean craftResultDirty = false;
    private boolean craftSavePending = false;
    private boolean stoneSavePending = false;
    private boolean stoneInputBatch = false;

    private ServerPlayer serverPlayer = null;
    private OmniPackBlockEntity sourceBlockEntity = null;
    private Inventory playerInventory = null;

    private boolean nbtRefused = false;
    private boolean internalMove = false;

    // Belt slots and the tools seen in them while this menu is open
    private final Set<BeltReturnHandler.Home> beltHomes = new LinkedHashSet<>();
    private net.minecraft.world.ContainerListener beltListener = null;
    private boolean reopening = false;

    private String syncedFluidKey = "";

    public void setSyncedFluidKey(String key) {
        this.syncedFluidKey = key;
    }

    // server side constructor
    public OmniPackMenu(int containerId, Inventory playerInventory,
                        OmniPackInventory packInventory, OmniPackInventory upgradeInventory,
                        OmniPackInventory chargingInventory, OmniPackInventory toolbeltInventory,
                        OmniPackInventory stoneCutterInventory, OmniPackTier tier) {
        super(GregPacksMenus.OMNIPACK_MENU.get(), containerId);
        this.chargingInventory = chargingInventory;
        this.toolbeltInventory = toolbeltInventory;
        this.stoneCutterInventory = stoneCutterInventory;
        this.chargingSlots = UpgradeEffects.chargingSlotsFor(tier);
        this.tier = tier;
        this.upgradeInventory = upgradeInventory;
        this.maxUpgrades = upgradeInventory.getContainerSize();
        this.packSlots = packInventory.getContainerSize();
        this.packInventory = packInventory;
        this.playerInventory = playerInventory;
        this.craftingInstalled = new UpgradeEffects(tier, upgradeInventory).hasCrafting;
        addPackSlots();
        addUpgradeSlots();
        addPlayerSlots(playerInventory);
        addCraftingSlots();
        addChargingSlots();
        addStoneCutterSlots();
        addDataSlots(fluidData);
        addDataSlots(energyData);
        addDataSlots(jetpackData);
        addDataSlots(chargeData);
        addDataSlots(voidData);
        addDataSlots(magnetData);
        addDataSlots(craftData);
        syncFluidData(new UpgradeEffects(tier, upgradeInventory));
    }

    // the buffer layout must match what OpenPackHelper write
    // the pack's inventory slot index is the last value written
    public OmniPackMenu(int containerId, Inventory playerInventory, FriendlyByteBuf buf) {
        this(containerId, playerInventory,
                new OmniPackInventory(buf.readShort()),
                new OmniPackInventory(buf.readByte()),
                OmniPackTier.values()[buf.readByte()],
                buf.readBoolean(),
                buf.readByte());
        this.packSlotIndex = buf.readInt();
    }

    private OmniPackMenu(int containerId, Inventory playerInventory,
                         OmniPackInventory packInventory, OmniPackInventory upgradeInventory,
                         OmniPackTier tier, boolean craftingInstalled, int chargingSlotCount) {
        super(GregPacksMenus.OMNIPACK_MENU.get(), containerId);
        this.chargingInventory = new OmniPackInventory(OmniPackCharger.MAX_SLOTS);
        this.toolbeltInventory = new OmniPackInventory(ToolbeltHelper.SLOTS);
        this.stoneCutterInventory = new OmniPackInventory(1);
        this.chargingSlots = Math.max(0, Math.min(chargingSlotCount, OmniPackCharger.MAX_SLOTS));
        this.tier = tier;
        this.upgradeInventory = upgradeInventory;
        this.maxUpgrades = upgradeInventory.getContainerSize();
        this.packSlots = packInventory.getContainerSize();
        this.packInventory = packInventory;
        this.playerInventory = playerInventory;
        this.craftingInstalled = craftingInstalled;
        addPackSlots();
        addUpgradeSlots();
        addPlayerSlots(playerInventory);
        addCraftingSlots();
        addChargingSlots();
        addStoneCutterSlots();
        addDataSlots(fluidData);
        addDataSlots(energyData);
        addDataSlots(jetpackData);
        addDataSlots(chargeData);
        addDataSlots(voidData);
        addDataSlots(magnetData);
        addDataSlots(craftData);
    }

    private void addPackSlots() {
        for (int i = 0; i < packSlots; i++) {
            int col = i % COLS;
            int row = i / COLS;
            final int idx = i;
            addSlot(new HideableSlot(packInventory, i,
                    PACK_START_X + col * SLOT_SIZE,
                    PACK_START_Y + row * SLOT_SIZE) {

                @Override
                public boolean mayPlace(ItemStack stack) {
                    return !PackTags.isPackBlocked(stack, hasOversize()) && super.mayPlace(stack) &&
                            packInventory.lockAllows(idx, stack) && nbtFits(packInventory, idx, stack);
                }
            });
        }
    }

    private void addUpgradeSlots() {
        final OmniPackInventory upgradeInvRef = upgradeInventory;
        upgradeInventory.addListener(c -> onUpgradesChanged());
        for (int i = 0; i < maxUpgrades; i++) {
            final int slotIdx = i;
            addSlot(new HideableSlot(upgradeInventory, i, 0, 0) {

                @Override
                public boolean mayPlace(ItemStack stack) {
                    return stack.getItem() instanceof UpgradeItem && !DisabledModules.isDisabled(stack) &&
                            !blockedByTier(stack) && !conflictsWithInstalled(stack, slotIdx);
                }

                @Override
                public boolean mayPickup(Player player) {
                    ItemStack current = upgradeInvRef.getItem(slotIdx);
                    if (current.isEmpty() || !(current.getItem() instanceof UpgradeItem upgradeItem))
                        return true;

                    return firstBlockingPackSlot(slotIdx) < 0;
                }
            });
        }
    }

    // First pack slot that still holds an item and would be removed along with this capacity module, or -1
    private int firstBlockingPackSlot(int upgradeIdx) {
        ItemStack current = upgradeInventory.getItem(upgradeIdx);
        if (current.isEmpty() || !(current.getItem() instanceof UpgradeItem upgradeItem)) return -1;
        if (itemCapacityBonus(upgradeItem.getUpgradeType()) == 0) return -1;

        int slotsWithout = tier.defaultSlots;
        for (int j = 0; j < maxUpgrades; j++) {
            if (j == upgradeIdx) continue;
            ItemStack other = upgradeInventory.getItem(j);
            if (other.isEmpty() || !(other.getItem() instanceof UpgradeItem otherUpgrade)) continue;
            slotsWithout += itemCapacityBonus(otherUpgrade.getUpgradeType());
        }

        for (int j = slotsWithout; j < packSlots; j++) {
            if (!packInventory.getItem(j).isEmpty()) return j;
        }
        return -1;
    }

    public int getFirstBlockingPackSlot(int slotId) {
        if (slotId < packSlots || slotId >= packSlots + maxUpgrades) return -1;
        return firstBlockingPackSlot(slotId - packSlots);
    }

    private boolean blockedByTier(ItemStack stack) {
        return tier == OmniPackTier.PRIMITIVE && DisabledModules.isBlockedOnPrimitive(stack);
    }

    private boolean conflictsWithInstalled(ItemStack stack, int ignoreSlot) {
        if (!(stack.getItem() instanceof UpgradeItem incomingItem)) return false;
        var category = incomingItem.getUpgradeType().category();
        if (!category.isExclusive()) return false;
        for (int j = 0; j < maxUpgrades; j++) {
            if (j == ignoreSlot) continue;
            ItemStack other = upgradeInventory.getItem(j);
            if (!other.isEmpty() && other.getItem() instanceof UpgradeItem otherUpgrade &&
                    otherUpgrade.getUpgradeType().category() == category) {
                return true;
            }
        }
        return false;
    }

    // Action bar message (pass false instead of true to print in chat)
    private void notifyModuleLimit(Player player) {
        player.displayClientMessage(Component.translatable("message.gregpacks.module_limit"), true);
    }

    private void notifyCapacityBlocked(Player player) {
        player.displayClientMessage(Component.translatable("message.gregpacks.capacity_blocked"), true);
    }

    private void notifyModuleDisabled(Player player) {
        player.displayClientMessage(Component.translatable("message.gregpacks.module_disabled"), true);
    }

    private void addCraftingSlots() {
        if (!craftingInstalled) return;

        craftingContainer = new OmniPackCraftingContainer(ItemStack.EMPTY);
        craftingGridStart = slots.size();

        for (int i = 0; i < 9; i++) {
            final int idx = i;
            addSlot(new HideableSlot(craftingContainer, i, 0, 0) {

                @Override
                public boolean mayPlace(ItemStack stack) {
                    return !PackTags.isPackBlocked(stack, hasOversize()) && super.mayPlace(stack) &&
                            nbtFitsGrid(idx, stack);
                }

                @Override
                public void setChanged() {
                    super.setChanged();
                    craftResultDirty = true;
                }
            });
        }

        craftingResultSlot = slots.size();
        HideableResultSlot resultSlotObj = new HideableResultSlot(
                playerInventory.player,
                craftingContainer,
                craftingResult,
                0, 0, 0) {

            @Override
            public boolean mayPlace(ItemStack stack) {
                return false;
            }

            @Override
            public void onTake(Player player, ItemStack stack) {
                boolean replace = isReplaceItemsOn();
                CraftingToolHelper.Tool[] tools = replace ? CraftingToolHelper.snapshot(craftingContainer) : null;
                ItemStack[] before = replace ? snapshotGrid() : null;
                checkTakeAchievements(stack);
                consumeGrid(player);
                if (replace) {
                    replaceDestroyedTools(tools);
                    refillEmptiedGridSlots(before, tools, packInventory, player.getInventory());
                }
                if (player instanceof ServerPlayer) craftSavePending = true;
                updateCraftingResult();
            }
        };
        craftingResultSlotObj = resultSlotObj;
        addSlot(resultSlotObj);
    }

    private void consumeGrid(Player player) {
        Level level = player.level();
        net.minecraftforge.common.ForgeHooks.setCraftingPlayer(player);
        NonNullList<ItemStack> remaining;
        try {
            CraftingRecipe recipe = findCraftRecipe(level);
            remaining = recipe != null ? recipe.getRemainingItems(craftingContainer) :
                    level.getRecipeManager().getRemainingItemsFor(RecipeType.CRAFTING, craftingContainer, level);
        } finally {
            net.minecraftforge.common.ForgeHooks.setCraftingPlayer(null);
        }

        for (int i = 0; i < remaining.size(); i++) {
            ItemStack inGrid = craftingContainer.getItem(i);
            ItemStack leftover = remaining.get(i);
            if (!inGrid.isEmpty()) {
                craftingContainer.removeItem(i, 1);
                inGrid = craftingContainer.getItem(i);
            }
            if (leftover.isEmpty()) continue;

            if (inGrid.isEmpty()) {
                craftingContainer.setItem(i, leftover);
            } else if (ItemStack.isSameItemSameTags(inGrid, leftover)) {
                leftover.grow(inGrid.getCount());
                craftingContainer.setItem(i, leftover);
            } else if (!player.getInventory().add(leftover)) {
                player.drop(leftover, false);
            }
        }
    }

    private void addChargingSlots() {
        chargingSlotStart = slots.size();
        for (int i = 0; i < chargingSlots; i++) {
            final int idx = i;
            addSlot(new HideableSlot(chargingInventory, i, 0, 0) {

                @Override
                public boolean mayPlace(ItemStack stack) {
                    return hasCharging() && !PackTags.isPackBlocked(stack, hasOversize()) &&
                            OmniPackCharger.isChargeable(stack) && super.mayPlace(stack) &&
                            nbtFits(chargingInventory, idx, stack);
                }
            });
        }
        addToolbeltSlots();
    }

    private void addStoneCutterSlots() {
        stoneCutterInventory.addListener(c -> {
            if (!stoneInputBatch) onStoneCutterInputChanged();
        });

        stoneCutterInputSlot = slots.size();
        addSlot(new HideableSlot(stoneCutterInventory, 0, 0, 0) {

            @Override
            public boolean mayPlace(ItemStack stack) {
                return hasStoneCutter() && !PackTags.isPackBlocked(stack, hasOversize()) && super.mayPlace(stack) &&
                        nbtFits(stoneCutterInventory, 0, stack);
            }
        });

        stoneCutterResultSlot = slots.size();
        addSlot(new HideableSlot(stoneCutterResult, 0, 0, 0) {

            @Override
            public boolean mayPlace(ItemStack stack) {
                return false;
            }

            @Override
            public boolean mayPickup(Player player) {
                return hasStoneCutter();
            }

            @Override
            public void onTake(Player player, ItemStack stack) {
                takeStoneCutterResult(player, stack);
                super.onTake(player, stack);
            }
        });
        addDataSlot(selectedStoneRecipe);

        // the pack may already hold an input item that needs its recipe list
        onStoneCutterInputChanged();
    }

    private void onStoneCutterInputChanged() {
        ItemStack input = stoneCutterInventory.getItem(0);
        if (!input.is(lastStoneInput.getItem())) {
            lastStoneInput = input.copy();
            rebuildStoneRecipes(input);
        }
        if (serverPlayer != null) stoneSavePending = true;
    }

    private void rebuildStoneRecipes(ItemStack input) {
        stoneRecipes = List.of();
        selectedStoneRecipe.set(-1);
        stoneCutterResult.setItem(0, ItemStack.EMPTY);
        if (input.isEmpty() || playerInventory == null) return;
        Level level = playerInventory.player.level();
        stoneRecipes = level.getRecipeManager().getRecipesFor(RecipeType.STONECUTTING, stoneCutterInventory, level)
                .stream()
                .sorted(Comparator.comparing(StonecutterRecipe::getId))
                .toList();
    }

    private boolean isValidStoneRecipeIndex(int index) {
        return index >= 0 && index < stoneRecipes.size();
    }

    public boolean selectStoneRecipe(int index) {
        if (!hasStoneCutter() || !isValidStoneRecipeIndex(index)) return false;
        selectedStoneRecipe.set(index);
        setupStoneCutterResult();
        return true;
    }

    private void setupStoneCutterResult() {
        int index = selectedStoneRecipe.get();
        if (isValidStoneRecipeIndex(index) && playerInventory != null) {
            Level level = playerInventory.player.level();
            stoneCutterResult.setItem(0,
                    stoneRecipes.get(index).assemble(stoneCutterInventory, level.registryAccess()));
        } else {
            stoneCutterResult.setItem(0, ItemStack.EMPTY);
        }
    }

    private void takeStoneCutterResult(Player player, ItemStack stack) {
        stack.onCraftedBy(player.level(), player, stack.getCount());

        int previousSelection = selectedStoneRecipe.get();
        boolean refilled = false;
        ItemStack taken;
        stoneInputBatch = true;
        try {
            taken = stoneCutterInventory.removeItem(0, 1);
            if (!taken.isEmpty() && isReplaceStoneOn() && !player.level().isClientSide &&
                    stoneCutterInventory.getItem(0).isEmpty()) {
                refillStoneCutterInput(taken);
                refilled = true;
            }
        } finally {
            stoneInputBatch = false;
        }
        if (!taken.isEmpty()) {
            onStoneCutterInputChanged();
            if (refilled && isValidStoneRecipeIndex(previousSelection)) selectedStoneRecipe.set(previousSelection);
            setupStoneCutterResult();
        }

        if (!player.level().isClientSide) {
            player.level().playSound(null, player.blockPosition(), SoundEvents.UI_STONECUTTER_TAKE_RESULT,
                    SoundSource.PLAYERS, 1.0F, 1.0F);
        }
    }

    // Replace toggle: an emptied input slot is refilled from the pack with the same item
    private void refillStoneCutterInput(ItemStack used) {
        for (int j = 0; j < packInventory.getContainerSize(); j++) {
            ItemStack s = packInventory.getItem(j);
            if (s.isEmpty() || !ItemStack.isSameItemSameTags(s, used)) continue;
            if (PackTags.isPackBlocked(s, hasOversize())) continue;
            int moved = Math.min(s.getCount(), s.getMaxStackSize());
            ItemStack placed = s.copy();
            placed.setCount(moved);
            stoneCutterInventory.setItem(0, placed);
            if (moved >= s.getCount()) {
                packInventory.setItem(j, ItemStack.EMPTY);
            } else {
                ItemStack rest = s.copy();
                rest.setCount(s.getCount() - moved);
                packInventory.setItem(j, rest);
            }
            return;
        }
    }

    private void saveStoneCutterInventory() {
        if (serverPlayer == null) return;
        if (sourceBlockEntity != null) {
            sourceBlockEntity.setChanged();
            return;
        }
        ItemStack packStack = getActiveStack();
        if (!packStack.isEmpty()) stoneCutterInventory.saveStoneCutterToItem(packStack);
    }

    // Removing or disabling the module sends its input item to the player
    private void ejectUnusableStoneCutterItems() {
        if (serverPlayer == null || hasStoneCutter()) return;
        ItemStack s = stoneCutterInventory.getItem(0);
        if (s.isEmpty()) return;
        stoneCutterInventory.setItem(0, ItemStack.EMPTY);
        serverPlayer.getInventory().placeItemBackInInventory(s);
    }

    public boolean hasStoneCutter() {
        for (int i = 0; i < maxUpgrades; i++) {
            ItemStack s = upgradeInventory.getItem(i);
            if (!s.isEmpty() && s.getItem() instanceof UpgradeItem u &&
                    u.getUpgradeType().category() == UpgradeCategory.STONECUTTER &&
                    !DisabledModules.isDisabled(s))
                return true;
        }
        return false;
    }

    public int getStoneCutterInputSlot() {
        return stoneCutterInputSlot;
    }

    public int getStoneCutterResultSlot() {
        return stoneCutterResultSlot;
    }

    public List<StonecutterRecipe> getStoneCutterRecipes() {
        return stoneRecipes;
    }

    public int getSelectedStoneRecipe() {
        return selectedStoneRecipe.get();
    }

    public OmniPackInventory getStoneCutterInventory() {
        return stoneCutterInventory;
    }

    private void addToolbeltSlots() {
        toolbeltSlotStart = slots.size();
        for (int i = 0; i < ToolbeltHelper.SLOTS; i++) {
            final int idx = i;
            addSlot(new HideableSlot(toolbeltInventory, i, 0, 0) {

                @Override
                public boolean mayPlace(ItemStack stack) {
                    return hasToolbelt() && !PackTags.isPackBlocked(stack, hasOversize()) &&
                            ToolbeltHelper.isAllowed(stack) &&
                            super.mayPlace(stack) && nbtFits(toolbeltInventory, idx, stack);
                }
            });
        }
    }

    public boolean hasCharging() {
        for (int i = 0; i < maxUpgrades; i++) {
            ItemStack s = upgradeInventory.getItem(i);
            if (!s.isEmpty() && s.getItem() instanceof UpgradeItem u &&
                    u.getUpgradeType().category() == UpgradeCategory.CHARGING &&
                    !DisabledModules.isDisabled(s))
                return true;
        }
        return false;
    }

    public boolean hasToolbelt() {
        for (int i = 0; i < maxUpgrades; i++) {
            ItemStack s = upgradeInventory.getItem(i);
            if (!s.isEmpty() && s.getItem() instanceof UpgradeItem u &&
                    u.getUpgradeType().category() == UpgradeCategory.TOOLBELT &&
                    !DisabledModules.isDisabled(s))
                return true;
        }
        return false;
    }

    public boolean hasOversize() {
        for (int i = 0; i < maxUpgrades; i++) {
            ItemStack s = upgradeInventory.getItem(i);
            if (!s.isEmpty() && s.getItem() instanceof UpgradeItem u &&
                    u.getUpgradeType().category() == UpgradeCategory.OVERSIZE &&
                    !DisabledModules.isDisabled(s))
                return true;
        }
        return false;
    }

    public ItemStack getChargingModule() {
        return ChargingConfigHelper.findModule(upgradeInventory);
    }

    public ItemStack getToolbeltModule() {
        return ToolbeltConfigHelper.findModule(upgradeInventory);
    }

    public boolean hasVoid() {
        for (int i = 0; i < maxUpgrades; i++) {
            ItemStack s = upgradeInventory.getItem(i);
            if (!s.isEmpty() && s.getItem() instanceof UpgradeItem u &&
                    u.getUpgradeType().category() == UpgradeCategory.VOIDING &&
                    !DisabledModules.isDisabled(s))
                return true;
        }
        return false;
    }

    public boolean hasVoid2() {
        for (int i = 0; i < maxUpgrades; i++) {
            ItemStack s = upgradeInventory.getItem(i);
            if (!s.isEmpty() && s.getItem() instanceof UpgradeItem u &&
                    u.getUpgradeType() == UpgradeType.VOID_II && !DisabledModules.isDisabled(s))
                return true;
        }
        return false;
    }

    public ItemStack getVoidModule() {
        return VoidConfigHelper.findModule(upgradeInventory);
    }

    public int getVoidSlots() {
        return voidData.get(0);
    }

    public int getVoidRules() {
        return voidData.get(1);
    }

    public int getMagnetRules() {
        return magnetData.get(0);
    }

    // Items in charging slots the pack can no longer use go to the player's inventory
    private void ejectUnusableChargingItems() {
        if (serverPlayer == null) return;
        int usable = hasCharging() ? chargingSlots : 0;
        boolean moved = false;
        for (int i = usable; i < chargingInventory.getContainerSize(); i++) {
            ItemStack s = chargingInventory.getItem(i);
            if (s.isEmpty()) continue;
            chargingInventory.setItem(i, ItemStack.EMPTY);
            serverPlayer.getInventory().placeItemBackInInventory(s);
            moved = true;
        }
        if (moved) saveChargingInventory();
    }

    // removing or disabling a toolbelt module sends its items to player
    private void ejectUnusableToolbeltItems() {
        if (serverPlayer == null || hasToolbelt()) return;
        boolean moved = false;
        for (int i = 0; i < toolbeltInventory.getContainerSize(); i++) {
            ItemStack s = toolbeltInventory.getItem(i);
            if (s.isEmpty()) continue;
            toolbeltInventory.setItem(i, ItemStack.EMPTY);
            serverPlayer.getInventory().placeItemBackInInventory(s);
            moved = true;
        }
        if (moved) saveToolbeltInventory();
    }

    private void saveToolbeltInventory() {
        if (serverPlayer == null) return;
        if (sourceBlockEntity != null) {
            sourceBlockEntity.setChanged();
            return;
        }
        ItemStack packStack = getActiveStack();
        if (!packStack.isEmpty()) toolbeltInventory.saveToolbeltToItem(packStack);
    }

    private void saveChargingInventory() {
        if (sourceBlockEntity != null) {
            sourceBlockEntity.setChanged();
            return;
        }
        ItemStack packStack = getActiveStack();
        if (!packStack.isEmpty()) chargingInventory.saveChargingToItem(packStack);
    }

    private void syncChargeData(UpgradeEffects effects) {
        if (serverPlayer == null) return;
        long rate = effects.chargeRatePerItem;
        int r = (int) Math.min(rate, Integer.MAX_VALUE);
        chargeData.set(0, (r >> 16) & 0xFFFF);
        chargeData.set(1, r & 0xFFFF);
    }

    private void syncVoidData(UpgradeEffects effects) {
        if (serverPlayer == null) return;
        voidData.set(0, effects.voidSlots);
        voidData.set(1, effects.voidRules);
        magnetData.set(0, !effects.magnetModule.isEmpty() ? MagnetConfigHelper.configuredRules() : 0);
    }

    private void updateCraftingResult() {
        craftResultDirty = false;
        if (craftingContainer == null || (serverPlayer == null && !isReplaceItemsOn())) return;
        Level level = playerInventory.player.level();
        CraftingRecipe recipe = findCraftRecipe(level);
        craftingResult.setItem(0,
                recipe == null ? ItemStack.EMPTY : recipe.assemble(craftingContainer, level.registryAccess()));
    }

    @Nullable
    private CraftingRecipe findCraftRecipe(Level level) {
        if (craftingContainer == null) return null;
        CraftingRecipe cached = cachedCraftRecipe;
        if (cached != null && level.getRecipeManager().byKey(cached.getId()).orElse(null) == cached &&
                cached.matches(craftingContainer, level)) {
            return cached;
        }
        CraftingRecipe found = level.getRecipeManager()
                .getRecipeFor(RecipeType.CRAFTING, craftingContainer, level).orElse(null);
        if (found != null) cachedCraftRecipe = found;
        return found;
    }

    private void flushPendingSaves() {
        if (craftSavePending) {
            craftSavePending = false;
            if (craftingContainer != null) craftingContainer.save();
            if (sourceBlockEntity != null) sourceBlockEntity.setChanged();
        }
        if (stoneSavePending) {
            stoneSavePending = false;
            saveStoneCutterInventory();
        }
    }

    private void keepPackSlotQuiet() {
        if (packSlotIndex < 0 || packSlotIndex >= 36) return;
        int menuIndex = packSlots + maxUpgrades + (packSlotIndex < 9 ? 27 + packSlotIndex : packSlotIndex - 9);
        if (menuIndex < 0 || menuIndex >= slots.size()) return;
        ItemStack live = slots.get(menuIndex).getItem();
        if (!live.isEmpty() && live == getActiveStack()) setRemoteSlotNoCopy(menuIndex, live);
    }

    private static int itemCapacityBonus(UpgradeType type) {
        GregPacksConfig.UpgradeConfigs cfg = GregPacksConfig.INSTANCE.ModuleValues;
        return switch (type) {
            case ITEM_CAPACITY_I -> cfg.itemModule1Bonus;
            case ITEM_CAPACITY_II -> cfg.itemModule2Bonus;
            case ITEM_CAPACITY_III -> cfg.itemModule3Bonus;
            default -> 0;
        };
    }

    private void onUpgradesChanged() {
        if (serverPlayer == null) return;

        ejectUnusableChargingItems();
        ejectUnusableToolbeltItems();
        ejectUnusableStoneCutterItems();

        UpgradeEffects effects = new UpgradeEffects(tier, upgradeInventory);
        int fluidCap = effects.totalFluidStorage <= 0 ? 0 : Math.max(1000, effects.totalFluidStorage);
        long euCap = effects.totalEnergyStorage;

        if (sourceBlockEntity != null) {
            FluidStack fluid = sourceBlockEntity.getFluid();
            if (!fluid.isEmpty() && fluid.getAmount() > fluidCap) {
                FluidStack clamped = fluid.copy();
                clamped.setAmount(fluidCap);
                sourceBlockEntity.setFluid(clamped);
            }
            if (sourceBlockEntity.getStoredEU() > euCap) {
                sourceBlockEntity.setStoredEUDirect(euCap);
            }

            // A placed pack resizes and reopens the same way a carried one does
            if (effects.totalSlots != packSlots || effects.hasCrafting != craftingInstalled) {
                OmniPackBlockEntity be = sourceBlockEntity;
                be.syncPackSize();
                be.setChanged();
                reopening = true;
                serverPlayer.getServer().execute(() -> {
                    if (serverPlayer.containerMenu == this) OmniPackBlock.openMenu(serverPlayer, be);
                });
                return;
            }
        } else {
            ItemStack packStack = getActiveStack();
            if (!packStack.isEmpty()) {
                FluidStack fluid = FluidNBTHelper.getFluid(packStack);
                if (!fluid.isEmpty() && fluid.getAmount() > fluidCap) {
                    FluidStack clamped = fluid.copy();
                    clamped.setAmount(fluidCap);
                    FluidNBTHelper.setFluid(packStack, clamped);
                }
                long storedEU = OmniPackTickHandler.getStoredEU(packStack);
                if (storedEU > euCap) {
                    OmniPackTickHandler.setStoredEU(packStack, storedEU, euCap);
                }
                upgradeInventory.saveUpgradesToItem(packStack);
                chargingInventory.saveChargingToItem(packStack);
                toolbeltInventory.saveToolbeltToItem(packStack);
                serverPlayer.getInventory().setChanged();

                if ((effects.totalSlots != packSlots || effects.hasCrafting != craftingInstalled) &&
                        (packSlotIndex >= 0 || sourceStack != null)) {
                    packInventory.saveToItem(packStack);
                    reopening = true;
                    serverPlayer.getServer()
                            .execute(() -> OpenPackHelper.open(serverPlayer, packStack, tier, packSlotIndex));
                    return;
                }
            }
        }

        broadcastChanges();
    }

    // Creates a inventory slot that is locked while it holds the pack that this menu was opened from.
    private HideableSlot playerSlot(Inventory inv, int invIndex, int x, int y) {
        return new HideableSlot(inv, invIndex, x, y) {

            private boolean isLockedPack() {
                return invIndex == OmniPackMenu.this.packSlotIndex;
            }

            @Override
            public boolean mayPickup(Player player) {
                return !isLockedPack() && super.mayPickup(player);
            }

            @Override
            public boolean mayPlace(ItemStack stack) {
                return !isLockedPack() && super.mayPlace(stack);
            }
        };
    }

    private void addPlayerSlots(Inventory playerInventory) {
        int packRows = (int) Math.ceil(packSlots / (double) COLS);
        int playerInvY = PACK_START_Y + packRows * SLOT_SIZE + 8;
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlot(playerSlot(playerInventory,
                        col + row * 9 + 9,
                        PACK_START_X + col * SLOT_SIZE,
                        playerInvY + row * SLOT_SIZE));
            }
        }
        int hotbarY = playerInvY + 3 * SLOT_SIZE + 4;
        for (int col = 0; col < 9; col++) {
            addSlot(playerSlot(playerInventory, col,
                    PACK_START_X + col * SLOT_SIZE, hotbarY));
        }
    }

    @Override
    public void clicked(int slotId, int button, ClickType clickType, Player player) {
        if (clickType == ClickType.SWAP && packSlotIndex >= 0 && button == packSlotIndex) {
            return;
        }

        // tell the player why a module was refused
        if (!player.level().isClientSide && slotId >= packSlots && slotId < packSlots + maxUpgrades) {
            ItemStack incoming = ItemStack.EMPTY;
            if (clickType == ClickType.PICKUP) {
                incoming = getCarried();
            } else if (clickType == ClickType.SWAP && ((button >= 0 && button < 9) || button == 40)) {
                incoming = player.getInventory().getItem(button);
            }
            if (DisabledModules.isDisabled(incoming) || blockedByTier(incoming)) notifyModuleDisabled(player);
            else if (conflictsWithInstalled(incoming, slotId - packSlots)) notifyModuleLimit(player);

            Slot clickedSlot = slots.get(slotId);
            if (clickType != ClickType.QUICK_CRAFT && clickedSlot.hasItem() && !clickedSlot.mayPickup(player)) {
                notifyCapacityBlocked(player);
            }
        }

        // tell the player when an item can't go on the toolbelt
        if (!player.level().isClientSide && toolbeltSlotStart >= 0 && hasToolbelt() &&
                slotId >= toolbeltSlotStart && slotId < toolbeltSlotStart + ToolbeltHelper.SLOTS) {
            ItemStack incoming = ItemStack.EMPTY;
            if (clickType == ClickType.PICKUP) {
                incoming = getCarried();
            } else if (clickType == ClickType.SWAP && ((button >= 0 && button < 9) || button == 40)) {
                incoming = player.getInventory().getItem(button);
            }
            if (!incoming.isEmpty() && !ToolbeltHelper.isAllowed(incoming)) ToolbeltHelper.notifyBlocked(player);
        }

        nbtRefused = false;
        super.clicked(slotId, button, clickType, player);
        if (nbtRefused) {
            nbtRefused = false;
            if (!player.level().isClientSide) PackNbtBudget.notifyFull(player);
        }
    }

    @Override
    protected boolean moveItemStackTo(ItemStack stack, int startIndex, int endIndex, boolean reverseDirection) {
        if (PackTags.isPackBlocked(stack, hasOversize()) && startIndex < packSlots && endIndex > 0) return false;

        // slots locked to this item fill before any other pack slot
        boolean movedToLocked = false;
        if (startIndex == 0 && endIndex == packSlots && !reverseDirection && !stack.isEmpty()) {
            movedToLocked = packInventory.insertIntoLockedFirst(stack, !internalMove) > 0;
            if (stack.isEmpty()) return true;
        }
        return super.moveItemStackTo(stack, startIndex, endIndex, reverseDirection) || movedToLocked;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        internalMove = isPackSectionSlot(index);
        try {
            return quickMoveInner(player, index);
        } finally {
            internalMove = false;
        }
    }

    private ItemStack quickMoveInner(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;

        ItemStack slotStack = slot.getItem();
        ItemStack result = slotStack.copy();

        final int packStart = 0, packEnd = packSlots;
        final int upgradeStart = packSlots, upgradeEnd = packSlots + maxUpgrades;
        final int playerStart = upgradeEnd, playerEnd = upgradeEnd + 36;
        final boolean hasCraft = craftingGridStart >= 0;
        final int gridStart = craftingGridStart, gridEnd = hasCraft ? craftingGridStart + 9 : -1;

        if (hasCraft && index == craftingResultSlot && isReplaceItemsOn()) {
            craftOneStack(player);
            return ItemStack.EMPTY;
        }

        if (hasCraft && index == craftingResultSlot) {
            if (!moveItemStackTo(slotStack, packStart, packEnd, false) &&
                    !moveItemStackTo(slotStack, playerStart, playerEnd, true)) {
                return ItemStack.EMPTY;
            }
            slot.onQuickCraft(slotStack, result);
        } else if (stoneCutterResultSlot >= 0 && index == stoneCutterResultSlot) {
            if (!moveItemStackTo(slotStack, playerStart, playerEnd, true)) return ItemStack.EMPTY;
            slot.onQuickCraft(slotStack, result);
        } else if (stoneCutterInputSlot >= 0 && index == stoneCutterInputSlot) {
            if (!moveItemStackTo(slotStack, packStart, packEnd, false) &&
                    !moveItemStackTo(slotStack, playerStart, playerEnd, true)) {
                return ItemStack.EMPTY;
            }
        } else if (index >= packStart && index < packEnd) {
            if (!moveItemStackTo(slotStack, playerStart, playerEnd, true)) return ItemStack.EMPTY;
        } else if (index >= upgradeStart && index < upgradeEnd) {
            if (!moveItemStackTo(slotStack, playerStart, playerEnd, true)) return ItemStack.EMPTY;
        } else if (hasCraft && index >= gridStart && index < gridEnd) {
            if (!moveItemStackTo(slotStack, packStart, packEnd, false) &&
                    !moveItemStackTo(slotStack, playerStart, playerEnd, true)) {
                return ItemStack.EMPTY;
            }
        } else if (chargingSlotStart >= 0 && index >= chargingSlotStart &&
                index < chargingSlotStart + chargingSlots) {
                    if (!moveItemStackTo(slotStack, playerStart, playerEnd, true)) return ItemStack.EMPTY;
                } else
            if (toolbeltSlotStart >= 0 && index >= toolbeltSlotStart &&
                    index < toolbeltSlotStart + ToolbeltHelper.SLOTS) {
                        if (!moveItemStackTo(slotStack, playerStart, playerEnd, true)) return ItemStack.EMPTY;
                    } else {
                        if (slotStack.getItem() instanceof UpgradeItem) {
                            if (!moveItemStackTo(slotStack, upgradeStart, upgradeEnd, false)) {
                                if (!player.level().isClientSide) {
                                    if (DisabledModules.isDisabled(slotStack) || blockedByTier(slotStack))
                                        notifyModuleDisabled(player);
                                    else if (conflictsWithInstalled(slotStack, -1)) notifyModuleLimit(player);
                                }
                                return ItemStack.EMPTY;
                            }
                        } else if (!moveItemStackTo(slotStack, packStart, packEnd, false)) {
                            return ItemStack.EMPTY;
                        }
                    }

        if (slotStack.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();

        if (slotStack.getCount() == result.getCount()) return ItemStack.EMPTY;

        slot.onTake(player, slotStack);

        if (hasCraft && index == craftingResultSlot && !slotStack.isEmpty()) {
            player.drop(slotStack, false);
        }
        return result;
    }

    private String lastSentFluidKey = null;
    private Fluid lastSentFluid = null;
    private boolean fluidKeySent = false;

    private void syncFluidData(UpgradeEffects effects) {
        if (serverPlayer == null) return;

        FluidStack fluid;
        if (sourceBlockEntity != null) {
            fluid = sourceBlockEntity.getFluid();
        } else {
            ItemStack packStack = getActiveStack();
            if (packStack.isEmpty()) return;
            fluid = FluidNBTHelper.getFluid(packStack);
        }

        int amount = fluid.getAmount();
        int capacity = effects.totalFluidStorage;

        fluidData.set(0, (amount >> 16) & 0xFFFF);
        fluidData.set(1, amount & 0xFFFF);
        fluidData.set(2, (capacity >> 16) & 0xFFFF);
        fluidData.set(3, capacity & 0xFFFF);

        Fluid current = fluid.isEmpty() ? null : fluid.getFluid();
        if (fluidKeySent && current == lastSentFluid) return;
        lastSentFluid = current;
        fluidKeySent = true;

        String key = fluid.isEmpty() ? "" :
                net.minecraftforge.registries.ForgeRegistries.FLUIDS
                        .getKey(fluid.getFluid()).toString();
        if (!key.equals(lastSentFluidKey)) {
            lastSentFluidKey = key;
            com.astrogreg.gregpacks.network.GregPacksNetwork.CHANNEL.send(
                    net.minecraftforge.network.PacketDistributor.PLAYER.with(() -> serverPlayer),
                    new SPacketFluidSync(key));
        }
    }

    @Nullable
    public IFluidHandler getFluidHandler() {
        if (sourceBlockEntity != null) {
            return sourceBlockEntity.getCapability(ForgeCapabilities.FLUID_HANDLER).orElse(null);
        }
        ItemStack stack = getActiveStack();
        return stack.getCapability(ForgeCapabilities.FLUID_HANDLER_ITEM).orElse(null);
    }

    private void syncEnergyData(UpgradeEffects effects) {
        if (serverPlayer == null) return;

        long storedEU;
        long maxEU;

        if (sourceBlockEntity != null) {
            storedEU = sourceBlockEntity.getStoredEU();
            maxEU = new UpgradeEffects(tier, sourceBlockEntity.getUpgradeInventory()).totalEnergyStorage;
        } else {
            ItemStack packStack = getActiveStack();
            if (packStack.isEmpty()) return;
            storedEU = OmniPackTickHandler.getStoredEU(packStack);
            maxEU = effects.totalEnergyStorage;
        }

        int euScaled = (int) Math.min(storedEU / 100, Integer.MAX_VALUE);
        int maxScaled = (int) Math.min(maxEU / 100, Integer.MAX_VALUE);

        energyData.set(0, (euScaled >> 16) & 0xFFFF);
        energyData.set(1, euScaled & 0xFFFF);
        energyData.set(2, (maxScaled >> 16) & 0xFFFF);
        energyData.set(3, maxScaled & 0xFFFF);
    }

    public ItemStack getActiveStack() {
        if (sourceStack != null && !sourceStack.isEmpty()) return sourceStack;
        if (packSlotIndex >= 0) return playerInventory.getItem(packSlotIndex);
        return ItemStack.EMPTY;
    }

    public int getTankCapacity() {
        UpgradeEffects effects = new UpgradeEffects(tier, upgradeInventory);
        return effects.totalFluidStorage;
    }

    public int getJetpackSpeed() {
        return jetpackData.get(0);
    }

    public int getJetpackThrust() {
        return jetpackData.get(1);
    }

    public int getSyncedFluidAmount() {
        return (fluidData.get(0) << 16) | (fluidData.get(1) & 0xFFFF);
    }

    public int getSyncedFluidCapacity() {
        return (fluidData.get(2) << 16) | (fluidData.get(3) & 0xFFFF);
    }

    public long getSyncedEU() {
        return ((long) ((energyData.get(0) << 16) | (energyData.get(1) & 0xFFFF))) * 100L;
    }

    public long getSyncedMaxEU() {
        return ((long) ((energyData.get(2) << 16) | (energyData.get(3) & 0xFFFF))) * 100L;
    }

    public Fluid getSyncedFluid() {
        if (syncedFluidKey.isEmpty()) return null;
        return ForgeRegistries.FLUIDS.getValue(new ResourceLocation(syncedFluidKey));
    }

    @Override
    public boolean stillValid(Player player) {
        OmniPackBlockEntity be = sourceBlockEntity;
        if (be == null) return true;
        return !be.isRemoved() && be.getLevel() == player.level() &&
                player.distanceToSqr(Vec3.atCenterOf(be.getBlockPos())) <= 64.0D;
    }

    public ItemStack getMagnetModule() {
        return MagnetConfigHelper.findModule(upgradeInventory);
    }

    public boolean hasMagnet2() {
        return !getMagnetModule().isEmpty();
    }

    public boolean hasJetpack2() {
        for (int i = 0; i < maxUpgrades; i++) {
            ItemStack s = upgradeInventory.getItem(i);
            if (!s.isEmpty() && s.getItem() instanceof UpgradeItem u &&
                    u.getUpgradeType() == UpgradeType.JETPACK_II && !DisabledModules.isDisabled(s))
                return true;
        }
        return false;
    }

    @Override
    public void broadcastChanges() {
        if (serverPlayer != null) {
            if (craftResultDirty) updateCraftingResult();
            flushPendingSaves();
            craftData.set(0, isReplaceItemsOn() ? 1 : 0);
            craftData.set(1, isReplaceStoneOn() ? 1 : 0);
            keepPackSlotQuiet();
            syncSlotLocks();
        }
        UpgradeEffects effects = serverPlayer != null ? new UpgradeEffects(tier, upgradeInventory) : null;
        syncFluidData(effects);
        syncEnergyData(effects);
        syncChargeData(effects);
        syncVoidData(effects);
        super.broadcastChanges();

        ItemStack jetpack = JetpackConfigHelper.findModule(upgradeInventory);
        jetpackData.set(0, jetpack.isEmpty() ? 3 : JetpackConfigHelper.getSpeed(jetpack));
        jetpackData.set(1, jetpack.isEmpty() ? 3 : JetpackConfigHelper.getThrust(jetpack));
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (id == BUTTON_TOGGLE_REPLACE && craftingInstalled) {
            if (!toggleModuleFlag(findCraftingModule(), TAG_REPLACE_ITEMS)) return false;
            craftData.set(0, isReplaceItemsOn() ? 1 : 0);
            return true;
        }
        if (id == BUTTON_TOGGLE_STONE_REPLACE) {
            if (!hasStoneCutter()) return false;
            if (!toggleModuleFlag(findStoneCutterModule(), TAG_REPLACE_STONE)) return false;
            craftData.set(1, isReplaceStoneOn() ? 1 : 0);
            return true;
        }
        if (id == BUTTON_TOGGLE_BELT_CHARGE) {
            ItemStack module = getChargingModule();
            if (!ChargingConfigHelper.offersBeltCharging(module)) return false;
            return toggleModuleFlag(module, ChargingConfigHelper.KEY_CHARGE_BELT);
        }
        return super.clickMenuButton(player, id);
    }

    private ItemStack findCraftingModule() {
        for (int i = 0; i < maxUpgrades; i++) {
            ItemStack s = upgradeInventory.getItem(i);
            if (!s.isEmpty() && s.getItem() instanceof UpgradeItem u &&
                    u.getUpgradeType() == UpgradeType.CRAFTING && !DisabledModules.isDisabled(s))
                return s;
        }
        return ItemStack.EMPTY;
    }

    private ItemStack findStoneCutterModule() {
        for (int i = 0; i < maxUpgrades; i++) {
            ItemStack s = upgradeInventory.getItem(i);
            if (!s.isEmpty() && s.getItem() instanceof UpgradeItem u &&
                    u.getUpgradeType().category() == UpgradeCategory.STONECUTTER && !DisabledModules.isDisabled(s))
                return s;
        }
        return ItemStack.EMPTY;
    }

    private static boolean moduleFlag(ItemStack module, String key) {
        return !module.isEmpty() && module.hasTag() && module.getTag().getBoolean(key);
    }

    private boolean isReplaceItemsOn() {
        return moduleFlag(findCraftingModule(), TAG_REPLACE_ITEMS);
    }

    private boolean isReplaceStoneOn() {
        return moduleFlag(findStoneCutterModule(), TAG_REPLACE_STONE);
    }

    private boolean toggleModuleFlag(ItemStack module, String key) {
        if (module.isEmpty()) return false;
        if (!moduleFlag(module, key)) {
            module.getOrCreateTag().putBoolean(key, true);
        } else {
            CompoundTag tag = module.getTag();
            tag.remove(key);
            if (tag.isEmpty()) module.setTag(null);
        }
        // same path as the other module settings: saves a worn pack's item and marks a placed pack dirty
        upgradeInventory.setChanged();
        if (sourceBlockEntity != null) sourceBlockEntity.setChanged();
        return true;
    }

    private void migrateLegacyReplace(ItemStack stack) {
        if (stack == null || !stack.hasTag()) return;
        CompoundTag tag = stack.getTag();
        boolean moved = migrateFlag(tag, TAG_REPLACE_ITEMS, findCraftingModule());
        moved |= migrateFlag(tag, TAG_REPLACE_STONE, findStoneCutterModule());
        if (moved) upgradeInventory.saveUpgradesToItem(stack);
    }

    private static boolean migrateFlag(CompoundTag packTag, String key, ItemStack module) {
        if (!packTag.contains(key) || module.isEmpty()) return false;
        boolean on = packTag.getBoolean(key);
        packTag.remove(key);
        if (on && !(module.hasTag() && module.getTag().contains(key))) module.getOrCreateTag().putBoolean(key, true);
        return true;
    }

    public boolean isReplaceItems() {
        return craftData.get(0) != 0;
    }

    public boolean isStoneReplace() {
        return craftData.get(1) != 0;
    }

    // NBT budget
    public void setNbtBudget(PackNbtBudget budget) {
        packInventory.bindBudget(budget, true);
        upgradeInventory.bindBudget(budget, false);
        chargingInventory.bindBudget(budget, true);
        toolbeltInventory.bindBudget(budget, true);
        stoneCutterInventory.bindBudget(budget, true);
        if (craftingContainer != null) craftingContainer.bindBudget(budget);
    }

    private boolean nbtFits(OmniPackInventory inv, int slot, ItemStack stack) {
        if (internalMove || inv.fitsNbt(slot, stack)) return true;
        nbtRefused = true;
        return false;
    }

    private boolean nbtFitsGrid(int slot, ItemStack stack) {
        if (internalMove || craftingContainer == null || craftingContainer.fitsNbt(slot, stack)) return true;
        nbtRefused = true;
        return false;
    }

    private boolean isPackSectionSlot(int index) {
        if (craftingGridStart >= 0 && index >= craftingGridStart && index < craftingGridStart + 9) return true;
        if (stoneCutterInputSlot >= 0 && index == stoneCutterInputSlot) return true;
        if (chargingSlotStart >= 0 && index >= chargingSlotStart && index < chargingSlotStart + chargingSlots)
            return true;
        return toolbeltSlotStart >= 0 && index >= toolbeltSlotStart && index < toolbeltSlotStart + ToolbeltHelper.SLOTS;
    }

    @Override
    public void removed(Player player) {
        if (serverPlayer != null) {
            returnBeltTools();
            flushPendingSaves();
            returnGridItems();
        }
        super.removed(player);
    }

    private ItemStack[] snapshotGrid() {
        ItemStack[] out = new ItemStack[9];
        for (int i = 0; i < 9; i++) {
            ItemStack s = craftingContainer.getItem(i);
            out[i] = s.isEmpty() ? ItemStack.EMPTY : s.copyWithCount(1);
        }
        return out;
    }

    private void replaceDestroyedTools(CraftingToolHelper.Tool[] tools) {
        if (!hasToolbelt()) {
            CraftingToolHelper.replaceDestroyed(craftingContainer, tools, packInventory);
        } else if (CraftingToolHelper.replaceDestroyed(craftingContainer, tools, packInventory, toolbeltInventory)) {
            saveToolbeltInventory();
        }
    }

    private void refillEmptiedGridSlots(ItemStack[] before, CraftingToolHelper.Tool[] tools, Container pack,
                                        Container inventory) {
        for (int i = 0; i < before.length; i++) {
            ItemStack used = before[i];
            if (used.isEmpty() || (tools != null && tools[i] != null)) continue;
            if (!craftingContainer.getItem(i).isEmpty()) continue;

            if (!pullOne(pack, pack.getContainerSize(), used, i, false)) {
                pullOne(inventory, playerInventory.items.size(), used, i, true);
            }
        }
    }

    private boolean pullOne(Container source, int size, ItemStack like, int gridSlot, boolean checkNbt) {
        ItemStack active = getActiveStack();
        for (int j = 0; j < size; j++) {
            ItemStack s = source.getItem(j);
            if (s.isEmpty() || s == active || !ItemStack.isSameItemSameTags(s, like)) continue;
            if (PackTags.isPackBlocked(s, hasOversize())) continue;

            ItemStack one = s.copyWithCount(1);
            if (checkNbt && !craftingContainer.fitsNbt(gridSlot, one)) continue;

            source.setItem(j, s.getCount() <= 1 ? ItemStack.EMPTY : s.copyWithCount(s.getCount() - 1));
            craftingContainer.setItem(gridSlot, one);
            return true;
        }
        return false;
    }

    private void craftOneStack(Player player) {
        if (craftingResultSlotObj == null) return;
        ItemStack result = craftingResultSlotObj.getItem().copy();
        if (result.isEmpty()) return;

        final int playerStart = packSlots + maxUpgrades, playerEnd = playerStart + 36;
        int room = roomFor(result, playerStart, playerEnd);
        if (!PackTags.isPackBlocked(result, hasOversize())) room += roomFor(result, 0, packSlots);
        int crafts = Math.min(result.getMaxStackSize(), room) / result.getCount();
        if (crafts <= 0) return;

        SimpleContainer pack = copyOf(packInventory, packInventory.getContainerSize());
        SimpleContainer inventory = copyOf(playerInventory, playerInventory.items.size());
        SimpleContainer belt = hasToolbelt() ?
                copyOf(toolbeltInventory, toolbeltInventory.getContainerSize()) : new SimpleContainer(0);
        int[] packCounts = counts(pack);
        int[] inventoryCounts = counts(inventory);
        int[] beltCounts = counts(belt);

        Level level = player.level();
        ItemStack total = ItemStack.EMPTY;
        for (int n = 0; n < crafts; n++) {
            CraftingRecipe recipe = findCraftRecipe(level);
            if (recipe == null) break;
            ItemStack made = recipe.assemble(craftingContainer, level.registryAccess());
            if (made.getCount() != result.getCount() || !ItemStack.isSameItemSameTags(made, result)) break;
            if (!total.isEmpty() && !ItemStack.isSameItemSameTags(total, made)) break;

            CraftingToolHelper.Tool[] tools = CraftingToolHelper.snapshot(craftingContainer);
            ItemStack[] before = snapshotGrid();
            craftingResultSlotObj.recordCraft(made);
            consumeGrid(player);
            CraftingToolHelper.replaceDestroyed(craftingContainer, tools, pack, belt);
            refillEmptiedGridSlots(before, tools, pack, inventory);

            if (total.isEmpty()) total = made;
            else total.grow(made.getCount());
        }
        if (total.isEmpty()) return;

        writeBack(packInventory, pack, packCounts);
        writeBack(playerInventory, inventory, inventoryCounts);
        if (writeBack(toolbeltInventory, belt, beltCounts)) saveToolbeltInventory();

        moveItemStackTo(total, 0, packSlots, false);
        if (!total.isEmpty()) moveItemStackTo(total, playerStart, playerEnd, true);
        if (!total.isEmpty()) player.drop(total, false);

        if (player instanceof ServerPlayer) craftSavePending = true;
        updateCraftingResult();
    }

    private int roomFor(ItemStack stack, int start, int end) {
        int room = 0;
        for (int i = start; i < end && room < stack.getMaxStackSize(); i++) {
            Slot slot = slots.get(i);
            ItemStack current = slot.getItem();
            if (current.isEmpty()) {
                if (slot.mayPlace(stack)) room += Math.min(slot.getMaxStackSize(stack), stack.getMaxStackSize());
            } else if (stack.isStackable() && ItemStack.isSameItemSameTags(current, stack)) {
                room += Math.max(0, stack.getMaxStackSize() - current.getCount());
            }
        }
        return room;
    }

    private SimpleContainer copyOf(Container source, int size) {
        ItemStack active = getActiveStack();
        SimpleContainer copy = new SimpleContainer(size);
        for (int i = 0; i < size; i++) {
            ItemStack s = source.getItem(i);
            if (!s.isEmpty() && s != active) copy.setItem(i, s.copy());
        }
        return copy;
    }

    private static int[] counts(Container container) {
        int[] out = new int[container.getContainerSize()];
        for (int i = 0; i < out.length; i++) out[i] = container.getItem(i).getCount();
        return out;
    }

    private static boolean writeBack(Container real, Container copy, int[] before) {
        boolean changed = false;
        for (int i = 0; i < before.length; i++) {
            int taken = before[i] - copy.getItem(i).getCount();
            if (taken <= 0) continue;
            ItemStack s = real.getItem(i);
            int left = s.getCount() - taken;
            real.setItem(i, left > 0 ? s.copyWithCount(left) : ItemStack.EMPTY);
            changed = true;
        }
        return changed;
    }

    private void returnGridItems() {
        if (sourceBlockEntity == null || craftingContainer == null) return;
        boolean any = false;
        for (int i = 0; i < 9; i++) {
            ItemStack stack = craftingContainer.removeItemNoUpdate(i);
            if (stack.isEmpty()) continue;
            any = true;
            stack = insertIntoPack(stack);
            if (!stack.isEmpty()) serverPlayer.getInventory().placeItemBackInInventory(stack);
        }
        if (any) sourceBlockEntity.setChanged();
    }

    private ItemStack insertIntoPack(ItemStack stack) {
        int limit = packInventory.getMaxStackSize();
        packInventory.insertIntoLockedFirst(stack, true);
        for (int j = 0; j < packInventory.getContainerSize() && !stack.isEmpty(); j++) {
            ItemStack s = packInventory.getItem(j);
            if (s.isEmpty() || !ItemStack.isSameItemSameTags(s, stack)) continue;
            int room = Math.min(s.getMaxStackSize(), limit) - s.getCount();
            if (room <= 0) continue;
            int moved = Math.min(room, stack.getCount());
            ItemStack grown = s.copy();
            grown.grow(moved);
            packInventory.setItem(j, grown);
            stack.shrink(moved);
        }
        for (int j = 0; j < packInventory.getContainerSize() && !stack.isEmpty(); j++) {
            if (!packInventory.getItem(j).isEmpty() || !packInventory.canPlaceItem(j, stack)) continue;
            packInventory.setItem(j, stack);
            return ItemStack.EMPTY;
        }
        return stack;
    }

    public void setServerPlayer(ServerPlayer player) {
        this.serverPlayer = player;
        ejectUnusableChargingItems();
        ejectUnusableToolbeltItems();
        ejectUnusableStoneCutterItems();
        startBeltTracking();
    }

    private void startBeltTracking() {
        if (beltListener != null) return;
        trackBelt();
        beltListener = c -> trackBelt();
        toolbeltInventory.addListener(beltListener);
    }

    private void trackBelt() {
        for (int i = 0; i < toolbeltInventory.getContainerSize(); i++) {
            ItemStack s = toolbeltInventory.getItem(i);
            if (!s.isEmpty()) beltHomes.add(new BeltReturnHandler.Home(i, s.getItem()));
        }
    }

    // Tools that came off the belt and are still in the grid or on the cursor go back on close
    private void returnBeltTools() {
        if (beltListener != null) {
            toolbeltInventory.removeListener(beltListener);
            beltListener = null;
        }
        // A reopening menu keeps everything where it is
        if (reopening || !serverPlayer.isAlive() || serverPlayer.hasDisconnected() || !hasToolbelt()) return;

        boolean moved = false;
        for (BeltReturnHandler.Home home : List.copyOf(beltHomes)) {
            if (toolbeltInventory.getItem(home.slot()).is(home.item())) continue;
            moved |= returnToBelt(home, findInGrid(home.item()));
        }

        if (!moved) return;
        saveToolbeltInventory();
        BeltReturnHandler.notifyReturned(serverPlayer);
    }

    // Borrowed tools the next recipe does not use go back before the fill clears the grid
    public void returnUnusedBeltTools(CraftingRecipe recipe) {
        if (serverPlayer == null || craftingContainer == null || !hasToolbelt()) return;

        boolean moved = false;
        for (BeltReturnHandler.Home home : List.copyOf(beltHomes)) {
            if (toolbeltInventory.getItem(home.slot()).is(home.item())) continue;
            int grid = findInGrid(home.item());
            if (grid < 0 || BeltReturnHandler.usedBy(recipe, craftingContainer.getItem(grid))) continue;
            moved |= returnToBelt(home, grid);
        }

        if (!moved) return;
        saveToolbeltInventory();
        BeltReturnHandler.notifyReturned(serverPlayer);
        broadcastChanges();
    }

    private boolean returnToBelt(BeltReturnHandler.Home home, int grid) {
        ItemStack tool = grid >= 0 ? craftingContainer.getItem(grid) : getCarried();
        if (!tool.is(home.item()) || !ToolbeltHelper.isAllowed(tool) || PackTags.isPackBlocked(tool, hasOversize()))
            return false;

        int target = BeltReturnHandler.targetSlot(toolbeltInventory, home.slot());
        if (target < 0) return false;

        if (grid >= 0) slots.get(craftingGridStart + grid).set(ItemStack.EMPTY);
        else setCarried(ItemStack.EMPTY);

        if (!toolbeltInventory.fitsNbt(target, tool)) {
            if (grid >= 0) slots.get(craftingGridStart + grid).set(tool);
            else setCarried(tool);
            return false;
        }
        beltHomes.remove(home);
        toolbeltInventory.setItem(target, tool);
        if (grid >= 0) craftSavePending = true;
        return true;
    }

    private int findInGrid(net.minecraft.world.item.Item item) {
        if (craftingContainer == null) return -1;
        for (int i = 0; i < 9; i++) {
            if (craftingContainer.getItem(i).is(item)) return i;
        }
        return -1;
    }

    private ItemStack sourceStack = null;

    public void setSourceStack(ItemStack stack) {
        this.sourceStack = stack;
        migrateLegacyReplace(stack);
        if (craftingContainer != null) craftingContainer.rebind(stack);
    }

    public void setSourceBlockEntity(OmniPackBlockEntity be) {
        this.sourceBlockEntity = be;
        if (craftingContainer != null && be != null) {
            craftingContainer.rebind(ItemStack.EMPTY);
        }
    }

    public OmniPackBlockEntity getSourceBlockEntity() {
        return sourceBlockEntity;
    }

    public OmniPackInventory getPackInventory() {
        return packInventory;
    }

    // Slot locks
    public static final int SLOT_LOCK_SET = 0;
    public static final int SLOT_LOCK_CLEAR = 1;
    private int sentSlotLockVersion = -1;

    public PackSlotLocks getSlotLocks() {
        PackSlotLocks locks = packInventory.getLocks();
        if (locks == null) {
            locks = new PackSlotLocks();
            packInventory.bindLocks(locks);
        }
        return locks;
    }

    public void setClientSlotLocks(Map<Integer, String> entries) {
        getSlotLocks().replaceAll(entries);
    }

    public void applySlotLock(Player player, int slot, int action) {
        if (!PackSlotLocks.enabled() || slot < 0 || slot >= packSlots) return;
        PackSlotLocks locks = getSlotLocks();

        if (action == SLOT_LOCK_CLEAR) {
            String old = locks.remove(slot);
            if (old != null) slotLocksChanged(-PackSlotLocks.entrySize(old));
            return;
        }
        if (action != SLOT_LOCK_SET) return;

        ItemStack source = packInventory.getItem(slot);
        if (source.isEmpty()) source = getCarried();
        if (source.isEmpty()) return;
        if (PackTags.isPackBlocked(source, hasOversize())) {
            player.displayClientMessage(Component.translatable("message.gregpacks.slot_lock_blocked"), true);
            return;
        }
        ResourceLocation key = ForgeRegistries.ITEMS.getKey(source.getItem());
        if (key == null) return;

        String id = key.toString();
        String old = locks.get(slot);
        if (id.equals(old)) return;
        if (old == null && locks.size() >= PackSlotLocks.HARD_CAP) return;
        long delta = (long) PackSlotLocks.entrySize(id) - (old == null ? 0 : PackSlotLocks.entrySize(old));
        if (delta > 0 && !packInventory.fitsExtraNbt(delta)) {
            PackNbtBudget.notifyFull(player);
            return;
        }
        locks.put(slot, id);
        slotLocksChanged(delta);
    }

    private void slotLocksChanged(long nbtDelta) {
        packInventory.noteExtraNbt(nbtDelta);
        if (sourceBlockEntity != null) {
            sourceBlockEntity.setChanged();
            return;
        }
        ItemStack stack = getActiveStack();
        if (stack.isEmpty()) return;
        getSlotLocks().saveToStack(stack);
        if (serverPlayer != null) serverPlayer.getInventory().setChanged();
    }

    // sends the list when it changed since the last send, so it also reaches a second viewer of a placed pack
    private void syncSlotLocks() {
        PackSlotLocks locks = getSlotLocks();
        if (locks.version() == sentSlotLockVersion) return;
        sentSlotLockVersion = locks.version();
        GregPacksNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> serverPlayer),
                new SPacketSlotLocks(containerId, PackSlotLocks.copyOf(locks)));
    }

    public OmniPackInventory getUpgradeInventory() {
        return upgradeInventory;
    }

    public OmniPackInventory getChargingInventory() {
        return chargingInventory;
    }

    public int getChargingSlots() {
        return chargingSlots;
    }

    public int getChargingSlotStart() {
        return chargingSlotStart;
    }

    public OmniPackInventory getToolbeltInventory() {
        return toolbeltInventory;
    }

    public int getToolbeltSlotStart() {
        return toolbeltSlotStart;
    }

    public long getSyncedChargeRate() {
        return ((long) ((chargeData.get(0) << 16) | (chargeData.get(1) & 0xFFFF))) & 0xFFFFFFFFL;
    }

    public OmniPackTier getTier() {
        return tier;
    }

    public int getPackSlots() {
        return packSlots;
    }

    public int getMaxUpgrades() {
        return maxUpgrades;
    }

    public int getPackSlotIndex() {
        return packSlotIndex;
    }

    public void setPackSlotIndex(int index) {
        this.packSlotIndex = index;
    }

    public HideableSlot getHideableSlot(int index) {
        Slot s = slots.get(index);
        if (!(s instanceof HideableSlot hs)) {
            throw new IllegalArgumentException(
                    "Slot " + index + " is not a HideableSlot it's a " + s.getClass().getSimpleName() +
                            ". Check that renderbg skips crafting slots (indices " + craftingGridStart + ".." +
                            (craftingGridStart >= 0 ? craftingGridStart + 9 : "?") + ").");
        }
        return hs;
    }

    public Container getContainer() {
        return this.packInventory;
    }

    public boolean hasCrafting() {
        return craftingGridStart >= 0;
    }

    public int getCraftingGridStart() {
        return craftingGridStart;
    }

    public HideableResultSlot getCraftingResultSlotObj() {
        return craftingResultSlotObj;
    }

    public OmniPackCraftingContainer getCraftingContainer() {
        return craftingContainer;
    }
}
