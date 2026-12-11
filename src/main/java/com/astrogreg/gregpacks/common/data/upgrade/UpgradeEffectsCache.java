package com.astrogreg.gregpacks.common.data.upgrade;

import net.minecraft.nbt.ListTag;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.TagsUpdatedEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import com.astrogreg.gregpacks.GregPacks;
import com.astrogreg.gregpacks.common.data.config.GregPacksConfig;
import com.astrogreg.gregpacks.common.data.config.helpers.MagnetConfigHelper;
import com.astrogreg.gregpacks.common.data.config.helpers.VoidConfigHelper;
import com.astrogreg.gregpacks.common.data.inventory.OmniPackInventory;
import com.astrogreg.gregpacks.common.data.item.OmniPackTier;
import org.jetbrains.annotations.Nullable;

import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Predicate;

@Mod.EventBusSubscriber(modid = GregPacks.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class UpgradeEffectsCache {

    private static final Map<UUID, Entry> ENTRIES = new ConcurrentHashMap<>();
    private static volatile Stamp stamp;
    private static volatile int epoch;
    private static volatile Entry tooltipEntry;

    private UpgradeEffectsCache() {}

    // dumb ass long ass config snapshot list
    private record ConfigSnapshot(int item1, int item2, int item3,
                                  double fluid1, double fluid2, double fluid3,
                                  double energy1, double energy2, double energy3,
                                  int magnet1Radius, int magnet2Radius, int magnet2Rules,
                                  double charge1, double charge2, double charge3,
                                  int void1Slots, int void2Slots, int void2Rules,
                                  String disabledModules,
                                  int basicRate, int advancedRate, int eliteRate,
                                  int basicSlots, int advancedSlots, int eliteSlots) {

        // typing this out sucked absolute ass icl
        static ConfigSnapshot read() {
            GregPacksConfig cfg = GregPacksConfig.INSTANCE;
            GregPacksConfig.UpgradeConfigs m = cfg.ModuleValues;
            GregPacksConfig.PackValueConfigs base = cfg.OmniPackBaseValues;
            return new ConfigSnapshot(m.itemModule1Bonus, m.itemModule2Bonus, m.itemModule3Bonus,
                    m.fluidModule1Bonus, m.fluidModule2Bonus, m.fluidModule3Bonus,
                    m.energyModule1Bonus, m.energyModule2Bonus, m.energyModule3Bonus,
                    m.magnetModule1Radius, m.magnetModule2Radius, m.magnetModule2Rules,
                    m.chargingModule1Multiplier, m.chargingModule2Multiplier, m.chargingModule3Multiplier,
                    m.voidModule1Slots, m.voidModule2Slots, m.voidModule2Rules,
                    m.disabledModules,
                    base.basicPack.basicPackChargeRate, base.advancedPack.advancedPackChargeRate,
                    base.elitePack.elitePackChargeRate,
                    base.basicPack.basicPackChargingSlots, base.advancedPack.advancedPackChargingSlots,
                    base.elitePack.elitePackChargingSlots);
        }
    }

    private record Stamp(long time, ConfigSnapshot snapshot) {}

    private static ConfigSnapshot currentConfig(long time) {
        Stamp s = stamp;
        if (s != null && s.time() == time) return s.snapshot();
        ConfigSnapshot fresh = ConfigSnapshot.read();
        if (s != null && s.snapshot().equals(fresh)) fresh = s.snapshot();
        stamp = new Stamp(time, fresh);
        return fresh;
    }

    // entry
    public static final class Entry {

        private final OmniPackTier tier;
        private final ListTag upgrades;
        private final ConfigSnapshot config;
        private final OmniPackInventory upgradeInventory;
        private final UpgradeEffects effects;
        private Predicate<ItemStack> magnetFilter;
        private Predicate<ItemStack> voidFilter;

        private Entry(OmniPackTier tier, ListTag upgrades, ConfigSnapshot config,
                      OmniPackInventory upgradeInventory, UpgradeEffects effects) {
            this.tier = tier;
            this.upgrades = upgrades;
            this.config = config;
            this.upgradeInventory = upgradeInventory;
            this.effects = effects;
        }

        public UpgradeEffects effects() {
            return effects;
        }

        public OmniPackInventory upgradeInventory() {
            return upgradeInventory;
        }

        public Predicate<ItemStack> magnetFilter() {
            Predicate<ItemStack> p = magnetFilter;
            if (p == null) {
                p = MagnetConfigHelper.filterOf(effects.magnetModule);
                magnetFilter = p;
            }
            return p;
        }

        public Predicate<ItemStack> voidFilter() {
            Predicate<ItemStack> p = voidFilter;
            if (p == null) {
                p = VoidConfigHelper.voidFilter(effects.voidModule, effects.voidSlots, effects.voidRules,
                        effects.hasVoidInverse);
                voidFilter = p;
            }
            return p;
        }
    }

    private static Entry build(ItemStack pack, OmniPackTier tier, ListTag list, ConfigSnapshot config) {
        OmniPackInventory inv = OmniPackInventory.fromUpgradeItem(pack, tier.defaultMaxUpgrades);
        UpgradeEffects effects = new UpgradeEffects(tier, inv);
        return new Entry(tier, list == null ? null : list.copy(), config, inv, effects);
    }

    // Lookup
    public static Entry get(Player player, ItemStack pack, OmniPackTier tier) {
        if (player.level().isClientSide) return build(pack, tier, null, null);

        UUID id = player.getUUID();
        ConfigSnapshot config = currentConfig(player.level().getGameTime());
        ListTag list = OmniPackInventory.peekUpgrades(pack);

        Entry e = ENTRIES.get(id);
        if (e != null && e.tier == tier && e.config == config && Objects.equals(e.upgrades, list)) return e;

        Entry fresh = build(pack, tier, list, config);
        ENTRIES.put(id, fresh);
        return fresh;
    }

    // Tooltip support (client): one shared entry for whichever pack is being hovered, never mutate it
    public static Entry forTooltip(ItemStack pack, OmniPackTier tier, @Nullable Level level) {
        if (level == null) return build(pack, tier, null, null);

        ConfigSnapshot config = currentConfig(level.getGameTime());
        ListTag list = OmniPackInventory.peekUpgrades(pack);

        Entry e = tooltipEntry;
        if (e != null && e.tier == tier && e.config == config && Objects.equals(e.upgrades, list)) return e;

        Entry fresh = build(pack, tier, list, config);
        tooltipEntry = fresh;
        return fresh;
    }

    // Block entity support
    public static Object configToken(long gameTime) {
        return currentConfig(gameTime);
    }

    public static int epoch() {
        return epoch;
    }

    // Invalidation
    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        ENTRIES.remove(event.getEntity().getUUID());
        tooltipEntry = null;
    }

    @SubscribeEvent
    public static void onTagsUpdated(TagsUpdatedEvent event) {
        ENTRIES.clear();
        tooltipEntry = null;
        epoch++;
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        ENTRIES.clear();
        tooltipEntry = null;
        stamp = null;
        epoch++;
    }
}
