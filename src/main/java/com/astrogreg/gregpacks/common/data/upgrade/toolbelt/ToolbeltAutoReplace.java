package com.astrogreg.gregpacks.common.data.upgrade.toolbelt;

import com.gregtechceu.gtceu.api.capability.GTCapabilityHelper;
import com.gregtechceu.gtceu.api.capability.IElectricItem;
import com.gregtechceu.gtceu.api.item.IGTTool;
import com.gregtechceu.gtceu.api.item.tool.GTToolType;
import com.gregtechceu.gtceu.api.item.tool.ToolHelper;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.ToolAction;
import net.minecraftforge.common.ToolActions;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import com.astrogreg.gregpacks.GregPacks;
import com.astrogreg.gregpacks.common.data.config.helpers.ToolbeltConfigHelper;
import com.astrogreg.gregpacks.common.data.inventory.OmniPackInventory;
import com.astrogreg.gregpacks.common.data.inventory.OmniPackMenu;
import com.astrogreg.gregpacks.common.data.item.OmniPackTier;
import com.astrogreg.gregpacks.common.data.tag.PackTags;
import com.astrogreg.gregpacks.common.data.upgrade.UpgradeEffects;
import com.astrogreg.gregpacks.common.data.util.helpers.ToolbeltHelper;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

@Mod.EventBusSubscriber(modid = GregPacks.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class ToolbeltAutoReplace {

    private static final ToolAction[] VANILLA_ACTIONS = {
            ToolActions.PICKAXE_DIG, ToolActions.AXE_DIG, ToolActions.SHOVEL_DIG,
            ToolActions.SWORD_DIG, ToolActions.SHEARS_DIG, ToolActions.HOE_DIG
    };

    private static final Map<UUID, Tracked> TRACKED = new HashMap<>();

    private ToolbeltAutoReplace() {}

    private static final class Tracked {

        final int slot;
        final Item item;
        final ToolKey key;
        int broken;

        Tracked(int slot, Item item, ToolKey key, int broken) {
            this.slot = slot;
            this.item = item;
            this.key = key;
            this.broken = broken;
        }
    }

    private record ToolKey(@Nullable GTToolType gt, @Nullable ToolAction action, @Nullable Class<?> cls) {

        boolean matches(ToolKey o) {
            if (gt != null && gt == o.gt) return true;
            if (action != null && action == o.action) return true;
            return gt == null && action == null && o.gt == null && o.action == null &&
                    cls != null && cls == o.cls;
        }

        @Nullable
        static ToolKey of(ItemStack s) {
            if (s.isEmpty()) return null;
            if (s.getItem() instanceof IGTTool g) {
                GTToolType t = g.getToolType();
                return new ToolKey(t, baseAction(t), null);
            }
            if (!s.isDamageableItem()) return null;
            for (ToolAction a : VANILLA_ACTIONS) {
                if (s.canPerformAction(a)) return new ToolKey(null, a, null);
            }
            if (s.is(PackTags.TOOLBELT_ALLOWED)) return new ToolKey(null, null, s.getItem().getClass());
            return null;
        }

        @Nullable
        private static ToolAction baseAction(GTToolType t) {
            if (t == GTToolType.PICKAXE) return ToolActions.PICKAXE_DIG;
            if (t == GTToolType.AXE) return ToolActions.AXE_DIG;
            if (t == GTToolType.SHOVEL) return ToolActions.SHOVEL_DIG;
            if (t == GTToolType.SWORD) return ToolActions.SWORD_DIG;
            if (t == GTToolType.HOE) return ToolActions.HOE_DIG;
            if (t == GTToolType.SHEARS) return ToolActions.SHEARS_DIG;
            return null;
        }
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player)) return;

        UUID id = player.getUUID();
        ItemStack hand = player.getMainHandItem();
        int slot = player.getInventory().selected;
        Tracked t = TRACKED.get(id);

        if (t != null && t.slot == slot && (hand.isEmpty() || hand.getItem() != t.item) &&
                brokenCount(player, t.item) > t.broken) {
            replace(player, t);
            hand = player.getMainHandItem();
        }

        if (hand.isEmpty()) {
            TRACKED.remove(id);
            return;
        }
        if (t != null && t.slot == slot && t.item == hand.getItem()) {
            t.broken = brokenCount(player, t.item);
            return;
        }
        ToolKey key = ToolKey.of(hand);
        if (key == null) {
            TRACKED.remove(id);
            return;
        }
        TRACKED.put(id, new Tracked(slot, hand.getItem(), key, brokenCount(player, hand.getItem())));
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        TRACKED.remove(event.getEntity().getUUID());
    }

    private static int brokenCount(ServerPlayer player, Item item) {
        return player.getStats().getValue(Stats.ITEM_BROKEN.get(item));
    }

    private static void replace(ServerPlayer player, Tracked t) {
        if (!player.isAlive() || player.containerMenu instanceof OmniPackMenu) return;

        ToolbeltHelper.WornPack worn = ToolbeltHelper.findWornPack(player);
        if (worn == null) return;
        OmniPackTier tier = worn.tier();
        OmniPackInventory upgrades = OmniPackInventory.fromUpgradeItem(worn.stack(), tier.defaultMaxUpgrades);
        UpgradeEffects fx = new UpgradeEffects(tier, upgrades);
        if (!fx.hasToolbelt || !ToolbeltConfigHelper.isAutoReplace(ToolbeltConfigHelper.findModule(upgrades))) return;

        Inventory inv = player.getInventory();
        ItemStack replacement = ItemStack.EMPTY;

        OmniPackInventory belt = OmniPackInventory.fromToolbeltItem(worn.stack(), ToolbeltHelper.SLOTS);
        int idx = find(belt, t.key);
        if (idx >= 0) {
            replacement = belt.removeItemNoUpdate(idx);
            belt.saveToolbeltToItem(worn.stack());
            worn.commit().run();
        }

        if (replacement.isEmpty()) {
            for (int i = 0; i < inv.items.size(); i++) {
                if (i == t.slot) continue;
                ItemStack s = inv.items.get(i);
                if (matches(s, t.key)) {
                    replacement = s;
                    inv.items.set(i, ItemStack.EMPTY);
                    break;
                }
            }
        }

        if (replacement.isEmpty()) {
            OmniPackInventory packInv = OmniPackInventory.fromItem(worn.stack(), fx.totalSlots);
            idx = find(packInv, t.key);
            if (idx >= 0) {
                replacement = packInv.removeItemNoUpdate(idx);
                packInv.saveToItem(worn.stack());
                worn.commit().run();
            }
        }

        if (replacement.isEmpty()) return;

        ItemStack leftover = inv.getItem(t.slot);
        inv.setItem(t.slot, replacement);
        if (!leftover.isEmpty()) inv.placeItemBackInInventory(leftover);
        inv.setChanged();
    }

    private static int find(Container c, ToolKey key) {
        for (int i = 0; i < c.getContainerSize(); i++) {
            if (matches(c.getItem(i), key)) return i;
        }
        return -1;
    }

    private static boolean matches(ItemStack s, ToolKey key) {
        if (s.isEmpty()) return false;
        ToolKey k = ToolKey.of(s);
        return k != null && key.matches(k) && usable(s);
    }

    static boolean usable(ItemStack s) {
        if (s.getItem() instanceof IGTTool g) {
            if (!ToolHelper.canUse(s)) return false;
            if (g.isElectric()) {
                IElectricItem e = GTCapabilityHelper.getElectricItem(s);
                return e != null && e.getCharge() > 0;
            }
            return true;
        }
        return s.getDamageValue() < s.getMaxDamage();
    }
}
