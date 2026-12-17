package com.astrogreg.gregpacks.common.data.util;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.ForgeEventFactory;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.PlayerContainerEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.items.ItemHandlerHelper;
import net.minecraftforge.network.PacketDistributor;

import com.astrogreg.gregpacks.GregPacks;
import com.astrogreg.gregpacks.common.data.block.OmniPackBlockEntity;
import com.astrogreg.gregpacks.common.data.config.GregPacksConfig;
import com.astrogreg.gregpacks.common.data.config.helpers.ChargingConfigHelper;
import com.astrogreg.gregpacks.common.data.config.helpers.JetpackConfigHelper;
import com.astrogreg.gregpacks.common.data.energy.OmniPackCharger;
import com.astrogreg.gregpacks.common.data.inventory.OmniPackInventory;
import com.astrogreg.gregpacks.common.data.inventory.OmniPackMenu;
import com.astrogreg.gregpacks.common.data.item.OmniPackItem;
import com.astrogreg.gregpacks.common.data.item.OmniPackTier;
import com.astrogreg.gregpacks.common.data.upgrade.UpgradeEffects;
import com.astrogreg.gregpacks.common.data.upgrade.UpgradeEffectsCache;
import com.astrogreg.gregpacks.common.data.util.helpers.FeedingHelper;
import com.astrogreg.gregpacks.common.data.util.helpers.ToolbeltHelper;
import com.astrogreg.gregpacks.common.data.util.helpers.WornPackHelper;
import com.astrogreg.gregpacks.common.registry.OmniPackBlockItem;
import com.astrogreg.gregpacks.network.CPacketKeyState;
import com.astrogreg.gregpacks.network.GregPacksNetwork;
import com.astrogreg.gregpacks.network.jetpack.CPacketJetpackControl;
import com.astrogreg.gregpacks.network.server.SPacketJetpackState;
import com.astrogreg.gregpacks.network.server.SPacketJetpackThrust;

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

    private static final Map<UUID, Integer> JETPACK_TICKS = new ConcurrentHashMap<>();
    private static final int JETPACK_DOUBLE_TAP_MIN_TICKS = 10;
    private static final int JETPACK_GROUND_GRACE = 3;
    private static final float JETPACK_MAX_SPEED_REDUCTION = 0.20f;

    // Jetpack II scaling, so 3:3 flies like the old 2 speed / 1 thrust
    private static final float JETPACK2_HORIZONTAL_SCALE = 2.0f / 3.0f;
    private static final double JETPACK2_VERTICAL_SCALE = 1.0 / 3.0;

    // last jetpack effect state sent to clients with the state it reached this tick
    private static final Map<UUID, Integer> JETPACK_FX_SENT = new ConcurrentHashMap<>();
    private static int jetpackFxNow = SPacketJetpackState.OFF;

    // players whose belt had nothing to charge at the last check
    private static final Set<UUID> BELT_IDLE = ConcurrentHashMap.newKeySet();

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
        JETPACK_FX_SENT.remove(id);
        BELT_IDLE.remove(id);
        CPacketKeyState.KEYS.remove(id);
    }

    // Jetpack effect state events
    @SubscribeEvent
    public static void onPlayerDeath(LivingDeathEvent event) {
        if (event.getEntity() instanceof ServerPlayer sp) syncJetpackFx(sp, SPacketJetpackState.OFF);
    }

    @SubscribeEvent
    public static void onChangedDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        JETPACK_FX_SENT.remove(event.getEntity().getUUID());
    }

    @SubscribeEvent
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        JETPACK_FX_SENT.remove(event.getEntity().getUUID());
    }

    @SubscribeEvent
    public static void onStartTracking(PlayerEvent.StartTracking event) {
        if (!(event.getTarget() instanceof ServerPlayer target) || !(event.getEntity() instanceof ServerPlayer viewer))
            return;
        Integer state = JETPACK_FX_SENT.get(target.getUUID());
        if (state == null || state <= SPacketJetpackState.OFF) return;
        GregPacksNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> viewer),
                new SPacketJetpackState(target.getId(), state));
    }

    // sends the state only when it changes
    private static void syncJetpackFx(ServerPlayer player, int state) {
        UUID id = player.getUUID();
        int last = JETPACK_FX_SENT.getOrDefault(id, SPacketJetpackState.OFF);
        if (state == last) return;
        if (state <= SPacketJetpackState.OFF) JETPACK_FX_SENT.remove(id);
        else JETPACK_FX_SENT.put(id, state);
        GregPacksNetwork.CHANNEL.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> player),
                new SPacketJetpackState(player.getId(), state));
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Player player = event.player;
        if (player.level().isClientSide) return;

        jetpackFxNow = SPacketJetpackState.OFF;
        boolean flying = tickPack(player, player.level());
        setJetpackFlight(player, flying);
        if (player instanceof ServerPlayer sp)
            syncJetpackFx(sp, flying && sp.isAlive() ? jetpackFxNow : SPacketJetpackState.OFF);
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

        UpgradeEffectsCache.Entry cached = UpgradeEffectsCache.get(player, activeStack, tier);
        UpgradeEffects effects = cached.effects();
        OmniPackInventory upgInv = cached.upgradeInventory();

        OmniPackMenu openMenu = null;
        if (player.containerMenu instanceof OmniPackMenu opm && opm.getSourceBlockEntity() == null &&
                opm.getActiveStack() == activeStack) {
            openMenu = opm;
        }

        // Magnet works from anywhere
        if (effects.magnetRadius > 0)
            applyMagnet(player, level, activeStack, effects, cached.magnetFilter(), openMenu);

        if (player.tickCount % FeedingHelper.interval() == 0) {
            if (effects.hasFeeding) applyFeeding(player, activeStack, effects, openMenu);
        }
        applyCharging(player, activeStack, effects, upgInv, openMenu);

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

    private static void applyCharging(Player player, ItemStack packStack, UpgradeEffects effects,
                                      OmniPackInventory upgInv, OmniPackMenu openMenu) {
        if (!effects.hasCharging || effects.chargeRatePerItem <= 0) return;

        long stored = getStoredEU(packStack);
        if (stored <= 0) return;

        boolean slotItems = openMenu != null || OmniPackInventory.hasChargingItems(packStack);
        boolean belt = effects.hasToolbelt && beltDue(player) && ChargingConfigHelper
                .chargesBelt(openMenu != null ? openMenu.getUpgradeInventory() : upgInv);
        if (!slotItems && !belt) return;

        OmniPackInventory chargeInv = openMenu != null ? openMenu.getChargingInventory() :
                OmniPackInventory.fromChargingItem(packStack, OmniPackCharger.MAX_SLOTS);

        long used = OmniPackCharger.chargeSlots(chargeInv, effects.chargingSlots, stored,
                effects.chargeRatePerItem);
        if (used > 0) chargeInv.saveChargingToItem(packStack);

        if (belt) used += chargeToolbelt(player, packStack, effects, openMenu, stored - used);

        if (used <= 0) return;
        setStoredEU(packStack, stored - used, effects.totalEnergyStorage);
        if (openMenu != null) openMenu.broadcastChanges();
    }

    // checks less often once nothing in the toolbelt is charging
    private static boolean beltDue(Player player) {
        return !BELT_IDLE.contains(player.getUUID()) || player.tickCount % OmniPackCharger.BELT_IDLE_INTERVAL == 0;
    }

    private static long chargeToolbelt(Player player, ItemStack packStack, UpgradeEffects effects,
                                       OmniPackMenu openMenu, long available) {
        if (available <= 0) return 0L;

        OmniPackInventory beltInv = openMenu != null ? openMenu.getToolbeltInventory() :
                OmniPackInventory.fromToolbeltItem(packStack, ToolbeltHelper.SLOTS);
        long used = OmniPackCharger.chargeBelt(beltInv, available, effects.chargeRatePerItem);

        if (used <= 0) {
            BELT_IDLE.add(player.getUUID());
            return 0L;
        }
        BELT_IDLE.remove(player.getUUID());
        beltInv.saveToolbeltToItem(packStack);
        return used;
    }

    private static void applyMagnet(Player player, Level level, ItemStack packStack, UpgradeEffects effects,
                                    Predicate<ItemStack> filter, OmniPackMenu openMenu) {
        AABB area = player.getBoundingBox().inflate(effects.magnetRadius);
        List<ItemEntity> items = level.getEntitiesOfClass(ItemEntity.class, area);
        if (items.isEmpty()) return;

        OmniPackInventory packInv = null;
        boolean changed = false;

        for (ItemEntity entity : items) {
            if (entity.hasPickUpDelay()) continue;
            ItemStack stack = entity.getItem();
            if (stack.isEmpty()) continue;
            if (getTier(stack) != null) continue; // it doesn't attract other packs
            if (!filter.test(stack)) continue; // Magnet II filter

            // fires the pickup event so the void module (and other mods) can cancel/consume
            if (ForgeEventFactory.onItemPickup(entity, player) < 0) continue;

            if (packInv == null) {
                packInv = openMenu != null ? openMenu.getPackInventory() :
                        OmniPackInventory.fromItem(packStack, effects.totalSlots);
                packInv.setOversizeAllowed(() -> effects.hasOversize);
            }

            int inserted = insertIntoPack(packInv, stack.copy());
            if (inserted <= 0) continue; // pack full it leaves on the ground

            ItemStack picked = ItemHandlerHelper.copyStackWithSize(stack, inserted);
            ForgeEventFactory.firePlayerItemPickupEvent(player, entity, picked);
            player.take(entity, inserted);
            level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.ITEM_PICKUP,
                    SoundSource.PLAYERS, 0.2F,
                    ((player.getRandom().nextFloat() - player.getRandom().nextFloat()) * 0.7F + 1.0F) * 2.0F);
            player.awardStat(Stats.ITEM_PICKED_UP.get(stack.getItem()), inserted);

            stack.shrink(inserted);
            if (stack.isEmpty()) entity.discard();
            else entity.setItem(stack);
            player.onItemPickup(entity);
            changed = true;
        }

        if (!changed || packInv == null) return;
        packInv.saveToItem(packStack);
        player.getInventory().setChanged();
        if (openMenu != null) openMenu.broadcastChanges();
    }

    private static int insertIntoPack(OmniPackInventory inv, ItemStack stack) {
        int count = stack.getCount();
        int size = inv.getContainerSize();
        int max = inv.getMaxStackSize();

        // slots locked to this item fill first
        inv.insertIntoLockedFirst(stack, true);

        for (int i = 0; i < size && !stack.isEmpty(); i++) {
            ItemStack slot = inv.getItem(i);
            if (slot.isEmpty() || !ItemHandlerHelper.canItemStacksStack(stack, slot)) continue;
            int space = Math.min(max, slot.getMaxStackSize()) - slot.getCount();
            if (space <= 0) continue;
            int moved = Math.min(space, stack.getCount());
            inv.setItem(i, ItemHandlerHelper.copyStackWithSize(slot, slot.getCount() + moved));
            stack.shrink(moved);
        }

        for (int i = 0; i < size && !stack.isEmpty(); i++) {
            if (!inv.getItem(i).isEmpty() || !inv.canPlaceItem(i, stack)) continue;
            int moved = Math.min(Math.min(max, stack.getMaxStackSize()), stack.getCount());
            inv.setItem(i, ItemHandlerHelper.copyStackWithSize(stack, moved));
            stack.shrink(moved);
        }

        return count - stack.getCount();
    }

    private static void applyFeeding(Player player, ItemStack packStack, UpgradeEffects effects,
                                     OmniPackMenu openMenu) {
        if (!FeedingHelper.needsFood(player)) return;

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
    }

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
            if (ticks == null) JETPACK_TICKS.put(id, 0);
            else if (ticks >= JETPACK_DOUBLE_TAP_MIN_TICKS) clearJetpack(id);
        } else if (action == CPacketJetpackControl.TOGGLE) {
            if (ticks != null) clearJetpack(id);
            else if (!player.onGround()) JETPACK_TICKS.put(id, 0);
        }
    }

    private static float jetpackSpeedFactor(int speedLevel) {
        float t = Math.max(0f, Math.min(1f, (speedLevel - 3) / 2f));
        return 1f - JETPACK_MAX_SPEED_REDUCTION * t;
    }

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

        Integer engagedTicks = JETPACK_TICKS.get(id);
        if (engagedTicks == null) return false;

        int ticks = engagedTicks + 1;
        // touching the ground ends it (skipped for the first ticks so lifting off the ground works)
        if (!inAir && !jumping && ticks > JETPACK_GROUND_GRACE) {
            JETPACK_TICKS.remove(id);
            return false;
        }
        JETPACK_TICKS.put(id, ticks);

        ItemStack jetpackModule = effects.hasJetpack2 ? JetpackConfigHelper.findModule(upgInv) : ItemStack.EMPTY;
        int speedLevel = jetpackModule.isEmpty() ? 3 : JetpackConfigHelper.getSpeed(jetpackModule);
        int thrustLevel = jetpackModule.isEmpty() ? 3 : JetpackConfigHelper.getThrust(jetpackModule);

        if (!inAir && !jumping) return false;

        GregPacksConfig.UpgradeConfigs cfg = GregPacksConfig.INSTANCE.ModuleValues;
        int cfgCost = effects.hasJetpack2 ? cfg.jetpackModule2EUCost : cfg.jetpackModule1EUCost;
        long baseCost = JetpackConfigHelper.ascendCost(cfgCost, speedLevel, thrustLevel);
        double verticalScale = effects.hasJetpack2 ? JETPACK2_VERTICAL_SCALE : 1.0;
        double thrustY = (effects.hasJetpack2 ? 0.35 : 0.20) * verticalScale * (thrustLevel / 3.0);
        double capY = (effects.hasJetpack2 ? 1.00 : 0.50) * verticalScale * (thrustLevel / 3.0);
        double cfgSpeed = effects.hasJetpack2 ? cfg.jetpackModule2Speed : cfg.jetpackModule1Speed;
        float horizontalScale = effects.hasJetpack2 ? JETPACK2_HORIZONTAL_SCALE : 1.0f;
        float speedH = (float) Math.max(0.0, Math.min(1.0, cfgSpeed)) * horizontalScale * (speedLevel / 3.0f) *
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

        jetpackFxNow = jumping && !sneaking ? SPacketJetpackState.THRUST : SPacketJetpackState.HOVER;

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

        UpgradeEffects effects = UpgradeEffectsCache.get(player, worn, tier).effects();
        if (effects.hasJetpack1 || effects.hasJetpack2) event.setNewSpeed(event.getNewSpeed() * 5.0f);
    }

    public static long getStoredEU(ItemStack stack) {
        if (!stack.hasTag()) return 0L;
        return stack.getTag().contains(TAG_EU) ? stack.getTag().getLong(TAG_EU) : 0L;
    }

    public static void setStoredEU(ItemStack stack, long eu, long max) {
        stack.getOrCreateTag().putLong(TAG_EU, Math.max(0, Math.min(eu, max)));
    }

    // tier helper
    private static OmniPackTier getTier(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return null;
        if (stack.getItem() instanceof OmniPackItem item) return item.getTier();
        if (stack.getItem() instanceof OmniPackBlockItem item) return item.getBlock().getTier();
        return null;
    }
}
