package com.astrogreg.gregpacks.common.data.util;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerContainerEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.network.PacketDistributor;

import com.astrogreg.gregpacks.GregPacks;
import com.astrogreg.gregpacks.common.data.block.OmniPackBlockEntity;
import com.astrogreg.gregpacks.common.data.config.GregPacksConfig;
import com.astrogreg.gregpacks.common.data.config.helpers.JetpackConfigHelper;
import com.astrogreg.gregpacks.common.data.config.helpers.MagnetConfigHelper;
import com.astrogreg.gregpacks.common.data.energy.OmniPackCharger;
import com.astrogreg.gregpacks.common.data.inventory.OmniPackInventory;
import com.astrogreg.gregpacks.common.data.inventory.OmniPackMenu;
import com.astrogreg.gregpacks.common.data.item.OmniPackItem;
import com.astrogreg.gregpacks.common.data.item.OmniPackTier;
import com.astrogreg.gregpacks.common.data.upgrade.UpgradeEffects;
import com.astrogreg.gregpacks.common.data.util.helpers.FeedingHelper;
import com.astrogreg.gregpacks.common.data.util.helpers.WornPackHelper;
import com.astrogreg.gregpacks.common.registry.OmniPackBlockItem;
import com.astrogreg.gregpacks.network.CPacketKeyState;
import com.astrogreg.gregpacks.network.GregPacksNetwork;
import com.astrogreg.gregpacks.network.jetpack.CPacketJetpackControl;
import com.astrogreg.gregpacks.network.jetpack.SPacketJetpackThrust;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Predicate;

@Mod.EventBusSubscriber(modid = GregPacks.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public class OmniPackTickHandler {

    private static final String TAG_EU = "StoredEU";
    private static final String TAG_JETPACK_FLIGHT = "gregpacks_jetpack_flight";

    // Jetpack state, per player. A player is in JETPACK_TICKS while the jetpack is engaged (value = ticks engaged).
    // It ends on touching the ground, taking the pack off, a double tap on space or the toggle key.
    private static final Map<UUID, Integer> JETPACK_TICKS = new ConcurrentHashMap<>();
    // Players who just stopped the jetpack while still holding space: no re-engaging until space is released
    private static final Set<UUID> JETPACK_LOCK = ConcurrentHashMap.newKeySet();
    // A double tap only stops the jetpack after it has run this long (0.5 s), so tapping twice to lift off is safe
    private static final int JETPACK_DOUBLE_TAP_MIN_TICKS = 10;
    // Ticks after engaging during which being on the ground doesn't end it (lifting off from the ground)
    private static final int JETPACK_GROUND_GRACE = 3;
    // Jetpack II horizontal speed is reduced by this much at the maximum speed setting (5), ramping in from 3
    private static final float JETPACK_MAX_SPEED_REDUCTION = 0.20f;

    @SubscribeEvent
    public static void onContainerClose(PlayerContainerEvent.Close event) {
        if (!(event.getContainer() instanceof OmniPackMenu menu)) return;
        Player player = event.getEntity();

        OmniPackBlockEntity be = menu.getSourceBlockEntity();
        if (be != null) {
            be.setChanged();
            return;
        }

        ItemStack packStack = menu.getActiveStack();
        if (packStack == null || packStack.isEmpty()) return;

        menu.getPackInventory().saveToItem(packStack);
        menu.getUpgradeInventory().saveUpgradesToItem(packStack);
        menu.getChargingInventory().saveChargingToItem(packStack);
        menu.getToolbeltInventory().saveToolbeltToItem(packStack);
        if (menu.getCraftingContainer() != null)
            menu.getCraftingContainer().forceSave();
        player.getInventory().setChanged();

        int packSlot = menu.getPackSlotIndex();
        if (packSlot >= 0) {} else if (net.minecraftforge.fml.ModList.get().isLoaded("curios")) {
            top.theillusivec4.curios.api.CuriosApi.getCuriosInventory(player).ifPresent(inv -> {
                var slots = inv.getCurios();
                if (slots.containsKey("back")) {
                    var stacks = slots.get("back").getStacks();
                    for (int i = 0; i < stacks.getSlots(); i++) {
                        if (stacks.getStackInSlot(i) == packStack) {
                            stacks.setStackInSlot(i, packStack);
                            break;
                        }
                    }
                }
            });
        }
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        UUID id = event.getEntity().getUUID();
        clearJetpack(id);
        CPacketKeyState.KEYS.remove(id);
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Player player = event.player;
        if (player.level().isClientSide) return;

        setJetpackFlight(player, tickPack(player, player.level()));
    }

    // Returns true while the jetpack is actively flying the player this tick
    private static boolean tickPack(Player player, Level level) {
        ItemStack activeStack = WornPackHelper.find(player);
        boolean canJetpack = !activeStack.isEmpty();

        if (activeStack.isEmpty()) {
            activeStack = findPackInInventory(player);
            canJetpack = false;
        }

        if (activeStack == null || activeStack.isEmpty()) {
            clearJetpack(player.getUUID());
            return false;
        }

        OmniPackTier tier = getTier(activeStack);
        if (tier == null) {
            clearJetpack(player.getUUID());
            return false;
        }

        OmniPackInventory upgInv = OmniPackInventory.fromUpgradeItem(activeStack, tier.defaultMaxUpgrades);
        UpgradeEffects effects = new UpgradeEffects(tier, upgInv);

        // Magnet works from anywhere
        if (effects.magnetRadius > 0) applyMagnet(player, level, effects.magnetRadius, effects.magnetModule);

        OmniPackMenu openMenu = null;
        if (player.containerMenu instanceof OmniPackMenu opm && opm.getSourceBlockEntity() == null &&
                opm.getActiveStack() == activeStack) {
            openMenu = opm;
        }

        // throttled, works from anywhere
        if (player.tickCount % FeedingHelper.interval() == 0) {
            if (effects.hasFeeding) applyFeeding(player, activeStack, effects, openMenu);
        }
        applyCharging(activeStack, effects, openMenu);

        // the jetpack only works with the worn pack (curios back slot)
        if (!canJetpack) {
            clearJetpack(player.getUUID());
            return false;
        }
        return applyJetpack(player, activeStack, effects, upgInv);
    }

    // Pack finders
    private static ItemStack findPackInInventory(Player player) {
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack stack = player.getInventory().getItem(i);
            if (getTier(stack) != null) return stack;
        }
        return null;
    }

    private static void applyCharging(ItemStack packStack, UpgradeEffects effects, OmniPackMenu openMenu) {
        if (!effects.hasCharging || effects.chargeRatePerItem <= 0) return;

        long stored = getStoredEU(packStack);
        if (stored <= 0) return;
        if (openMenu == null && !OmniPackInventory.hasChargingItems(packStack)) return;

        OmniPackInventory chargeInv = openMenu != null ? openMenu.getChargingInventory() :
                OmniPackInventory.fromChargingItem(packStack, OmniPackCharger.MAX_SLOTS);

        long used = OmniPackCharger.chargeSlots(chargeInv, effects.chargingSlots, stored,
                effects.chargeRatePerItem);
        if (used <= 0) return;

        chargeInv.saveChargingToItem(packStack);
        setStoredEU(packStack, stored - used, effects.totalEnergyStorage);
        if (openMenu != null) openMenu.broadcastChanges();
    }

    private static void applyMagnet(Player player, Level level, int radius, ItemStack magnetModule) {
        Predicate<ItemStack> filter = MagnetConfigHelper.filterOf(magnetModule);
        AABB area = player.getBoundingBox().inflate(radius);
        List<ItemEntity> items = level.getEntitiesOfClass(ItemEntity.class, area);
        for (ItemEntity entity : items) {
            if (entity.hasPickUpDelay()) continue;
            if (getTier(entity.getItem()) != null) continue; // it doesn't attract other packs
            if (!filter.test(entity.getItem())) continue; // Magnet II filter
            entity.playerTouch(player);
        }
    }

    private static void applyFeeding(Player player, ItemStack packStack, UpgradeEffects effects,
                                     OmniPackMenu openMenu) {
        OmniPackInventory packInv = openMenu != null ? openMenu.getPackInventory() :
                OmniPackInventory.fromItem(packStack, effects.totalSlots);

        if (!FeedingHelper.feed(player, effects, packInv)) return;

        packInv.saveToItem(packStack);
        player.getInventory().setChanged();
        if (openMenu != null) openMenu.broadcastChanges();
    }

    // Jetpack state helpers
    private static void clearJetpack(UUID id) {
        JETPACK_TICKS.remove(id);
        JETPACK_LOCK.remove(id);
    }

    // Stops the jetpack. If space is still held it can't re-engage until space is released.
    private static void stopJetpack(Player player) {
        UUID id = player.getUUID();
        JETPACK_TICKS.remove(id);
        if (CPacketKeyState.isJumping(player)) JETPACK_LOCK.add(id);
    }

    /**
     * Called by CPacketJetpackControl. DOUBLE_TAP stops a jetpack that has been running for at least half a second.
     * TOGGLE stops a running jetpack, or starts hovering while in the air (on the ground use space to lift off).
     */
    public static void handleJetpackControl(ServerPlayer player, int action) {
        ItemStack pack = WornPackHelper.find(player);
        if (pack.isEmpty()) {
            clearJetpack(player.getUUID());
            return;
        }
        OmniPackTier tier = getTier(pack);
        if (tier == null) return;

        UpgradeEffects effects = new UpgradeEffects(tier,
                OmniPackInventory.fromUpgradeItem(pack, tier.defaultMaxUpgrades));
        if (!effects.hasJetpack1 && !effects.hasJetpack2) return;

        UUID id = player.getUUID();
        Integer ticks = JETPACK_TICKS.get(id);

        if (action == CPacketJetpackControl.DOUBLE_TAP) {
            if (ticks != null && ticks >= JETPACK_DOUBLE_TAP_MIN_TICKS) stopJetpack(player);
        } else if (action == CPacketJetpackControl.TOGGLE) {
            if (ticks != null) stopJetpack(player);
            else if (!player.onGround()) JETPACK_TICKS.put(id, 0);
        }
    }

    // Levels up to 3 are unchanged. Above that the horizontal speed ramps down to (1 - reduction) at level 5.
    private static float jetpackSpeedFactor(int speedLevel) {
        float t = Math.max(0f, Math.min(1f, (speedLevel - 3) / 2f));
        return 1f - JETPACK_MAX_SPEED_REDUCTION * t;
    }

    // Jetpack
    // Tier I: gentle lift (+0.12/tick, cap 0.30), low EU cost.
    // Tier II: strong thrust (+0.20/tick, cap 0.50), higher EU cost.
    // Only runs while engaged: space starts it, then it hovers until it is stopped (see JETPACK_TICKS).
    private static boolean applyJetpack(Player player, ItemStack packStack, UpgradeEffects effects,
                                        OmniPackInventory upgInv) {
        UUID id = player.getUUID();
        if (!effects.hasJetpack1 && !effects.hasJetpack2) {
            clearJetpack(id);
            return false;
        }

        boolean jumping = CPacketKeyState.isJumping(player);
        boolean sneaking = CPacketKeyState.isSneaking(player);
        boolean inAir = !player.onGround();

        // after a stop the lock ends as soon as space is released
        if (!jumping) JETPACK_LOCK.remove(id);

        Integer engagedTicks = JETPACK_TICKS.get(id);
        if (engagedTicks == null) {
            // not engaged: pressing space starts it
            if (!jumping || JETPACK_LOCK.contains(id)) return false;
            JETPACK_TICKS.put(id, 0);
        } else {
            int ticks = engagedTicks + 1;
            // touching the ground ends it (skipped for the first ticks so lifting off the ground works)
            if (!inAir && !jumping && ticks > JETPACK_GROUND_GRACE) {
                JETPACK_TICKS.remove(id);
                return false;
            }
            JETPACK_TICKS.put(id, ticks);
        }

        // Jetpack II settings live on the module stack, Jetpack I is fixed at 3/3
        ItemStack jetpackModule = effects.hasJetpack2 ? JetpackConfigHelper.findModule(upgInv) : ItemStack.EMPTY;
        int speedLevel = jetpackModule.isEmpty() ? 3 : JetpackConfigHelper.getSpeed(jetpackModule);
        int thrustLevel = jetpackModule.isEmpty() ? 3 : JetpackConfigHelper.getThrust(jetpackModule);

        if (!inAir && !jumping) return false;

        GregPacksConfig.UpgradeConfigs cfg = GregPacksConfig.INSTANCE.ModuleValues;
        int cfgCost = effects.hasJetpack2 ? cfg.jetpackModule2EUCost : cfg.jetpackModule1EUCost;
        long baseCost = JetpackConfigHelper.ascendCost(cfgCost, speedLevel, thrustLevel);
        double thrustY = (effects.hasJetpack2 ? 0.35 : 0.20) * (thrustLevel / 3.0);
        double capY = (effects.hasJetpack2 ? 1.00 : 0.50) * (thrustLevel / 3.0);
        float speedH = (effects.hasJetpack2 ? 0.35f : 0.14f) * (speedLevel / 3.0f) *
                jetpackSpeedFactor(speedLevel);

        long storedEU = getStoredEU(packStack);

        Vec3 vel = player.getDeltaMovement();
        double newY;

        if (jumping && !sneaking) {
            // Up
            if (storedEU < baseCost) return false;
            double accel = thrustY * (vel.y < 0.3 ? 2.5 : 1.0);
            newY = Math.min(vel.y + accel, capY);
            setStoredEU(packStack, storedEU - baseCost, effects.totalEnergyStorage);
        } else if (sneaking && !jumping) {
            // Down
            double accel = thrustY * (vel.y > -0.3 ? 2.5 : 1.0);
            newY = Math.max(vel.y - accel, -capY);
        } else {
            long hoverCost = JetpackConfigHelper.hoverCost(cfgCost, speedLevel, thrustLevel);
            if (storedEU < hoverCost) return false;
            newY = vel.y > 0 || Math.abs(vel.y) < 0.01 ? 0.0 : vel.y * 0.5;
            setStoredEU(packStack, storedEU - hoverCost, effects.totalEnergyStorage);
        }

        player.fallDistance = 0f;
        player.setDeltaMovement(vel.x, newY, vel.z);

        // Horizontal
        if (player.isSprinting()) speedH *= 1.3f;
        Vec3 movement = Vec3.ZERO;
        if (CPacketKeyState.isForward(player)) movement = movement.add(0, 0, speedH);
        if (CPacketKeyState.isBackward(player)) movement = movement.add(0, 0, -speedH * 0.8f);
        if (CPacketKeyState.isLeft(player)) movement = movement.add(speedH, 0, 0);
        if (CPacketKeyState.isRight(player)) movement = movement.add(-speedH, 0, 0);

        double dist = movement.length();
        if (dist >= 1.0E-7) player.moveRelative((float) dist, movement);

        if (player instanceof ServerPlayer sp) {
            GregPacksNetwork.CHANNEL.send(
                    PacketDistributor.PLAYER.with(() -> sp),
                    new SPacketJetpackThrust(player.getDeltaMovement().x, newY, player.getDeltaMovement().z));
        }
        return true;
    }

    private static void setJetpackFlight(Player player, boolean active) {
        var data = player.getPersistentData();
        boolean marked = data.getBoolean(TAG_JETPACK_FLIGHT);
        if (active) {
            if (!player.isNoGravity()) {
                player.setNoGravity(true);
                data.putBoolean(TAG_JETPACK_FLIGHT, true);
            }
        } else if (marked) {
            player.setNoGravity(false);
            data.remove(TAG_JETPACK_FLIGHT);
        }
    }

    @SubscribeEvent
    public static void onBreakSpeed(PlayerEvent.BreakSpeed event) {
        Player player = event.getEntity();
        if (player.onGround() || !player.isNoGravity()) return;

        ItemStack worn = WornPackHelper.find(player);
        OmniPackTier tier = getTier(worn);
        if (tier == null) return;

        UpgradeEffects effects = new UpgradeEffects(tier,
                OmniPackInventory.fromUpgradeItem(worn, tier.defaultMaxUpgrades));
        if (effects.hasJetpack1 || effects.hasJetpack2) event.setNewSpeed(event.getNewSpeed() * 5.0f);
    }

    public static long getStoredEU(ItemStack stack) {
        if (!stack.hasTag()) return 0L;
        return stack.getTag().contains(TAG_EU) ? stack.getTag().getLong(TAG_EU) : 0L;
    }

    public static void setStoredEU(ItemStack stack, long eu, long max) {
        stack.getOrCreateTag().putLong(TAG_EU, Math.max(0, Math.min(eu, max)));
    }

    // Tier helper
    private static OmniPackTier getTier(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return null;
        if (stack.getItem() instanceof OmniPackItem item) return item.getTier();
        if (stack.getItem() instanceof OmniPackBlockItem item) return item.getBlock().getTier();
        return null;
    }
}
