package com.astrogreg.gregpacks.common.data.util.helpers;

import com.gregtechceu.gtceu.api.item.IGTTool;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.fml.ModList;

import com.astrogreg.gregpacks.common.data.inventory.OmniPackInventory;
import com.astrogreg.gregpacks.common.data.inventory.OmniPackMenu;
import com.astrogreg.gregpacks.common.data.inventory.PackNbtBudget;
import com.astrogreg.gregpacks.common.data.item.OmniPackItem;
import com.astrogreg.gregpacks.common.data.item.OmniPackTier;
import com.astrogreg.gregpacks.common.data.tag.PackTags;
import com.astrogreg.gregpacks.common.data.upgrade.UpgradeEffects;
import com.astrogreg.gregpacks.common.registry.OmniPackBlockItem;
import org.jetbrains.annotations.Nullable;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.type.capability.ICuriosItemHandler;
import top.theillusivec4.curios.api.type.inventory.ICurioStacksHandler;

import java.util.Arrays;

public final class ToolbeltHelper {

    public static final int SLOTS = 16;
    public static final int RECENT_SHOWN = 2;
    private static final String TAG_RECENT = "RecentBelt";

    private ToolbeltHelper() {}

    public record WornPack(ItemStack stack, OmniPackTier tier, Runnable commit) {}

    public static boolean isAllowed(ItemStack stack) {
        return !stack.isEmpty() && !PackTags.isPackBlocked(stack) &&
                (stack.getItem() instanceof IGTTool || stack.is(PackTags.TOOLBELT_ALLOWED) || hasForgeToolTag(stack));
    }

    private static boolean hasForgeToolTag(ItemStack stack) {
        return stack.getTags().anyMatch(t -> t.location().getNamespace().equals("forge") &&
                t.location().getPath().startsWith("tools/"));
    }

    public static boolean canHold(ItemStack held) {
        return held.isEmpty() || isAllowed(held);
    }

    @Nullable
    public static OmniPackTier tierOf(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return null;
        if (stack.getItem() instanceof OmniPackItem item) return item.getTier();
        if (stack.getItem() instanceof OmniPackBlockItem item) return item.getBlock().getTier();
        return null;
    }

    // Curios back slot first, then the chest armor slot. Never lets a null reach LazyOptional.map.
    @Nullable
    public static WornPack findWornPack(Player player) {
        if (player == null) return null;

        WornPack curio = findCurios(player);
        if (curio != null) return curio;

        ItemStack chest = player.getItemBySlot(EquipmentSlot.CHEST);
        OmniPackTier tier = tierOf(chest);
        if (tier == null) return null;
        return new WornPack(chest, tier, () -> player.getInventory().setChanged());
    }

    @Nullable
    private static WornPack findCurios(Player player) {
        if (!ModList.get().isLoaded("curios")) return null;
        ICuriosItemHandler inv = CuriosApi.getCuriosInventory(player).resolve().orElse(null);
        if (inv == null) return null;

        ICurioStacksHandler h = inv.getCurios().get("back");
        if (h == null) return null;
        var stacks = h.getStacks();
        for (int i = 0; i < stacks.getSlots(); i++) {
            ItemStack s = stacks.getStackInSlot(i);
            OmniPackTier tier = tierOf(s);
            if (tier != null) {
                final int idx = i;
                return new WornPack(s, tier, () -> stacks.setStackInSlot(idx, s));
            }
        }
        return null;
    }

    public static boolean hasToolbelt(WornPack worn) {
        OmniPackInventory upgrades = OmniPackInventory.fromUpgradeItem(worn.stack(), worn.tier().defaultMaxUpgrades);
        return new UpgradeEffects(worn.tier(), upgrades).hasToolbelt;
    }

    public static boolean hasOversize(WornPack worn) {
        OmniPackInventory upgrades = OmniPackInventory.fromUpgradeItem(worn.stack(), worn.tier().defaultMaxUpgrades);
        return new UpgradeEffects(worn.tier(), upgrades).hasOversize;
    }

    public static void notifyBlocked(Player player) {
        player.displayClientMessage(Component.translatable("message.gregpacks.toolbelt_blocked"), true);
    }

    public static boolean swap(ServerPlayer player, int slot) {
        return swap(player, slot, true);
    }

    public static boolean swap(ServerPlayer player, int slot, boolean notify) {
        if (slot < 0 || slot >= SLOTS) return false;
        if (!player.isAlive() || player.isSpectator()) return false;
        if (player.containerMenu instanceof OmniPackMenu) return false;

        WornPack worn = findWornPack(player);
        if (worn == null) return false;
        UpgradeEffects fx = new UpgradeEffects(worn.tier(),
                OmniPackInventory.fromUpgradeItem(worn.stack(), worn.tier().defaultMaxUpgrades));
        if (!fx.hasToolbelt) return false;

        ItemStack held = player.getMainHandItem();
        if (!canHold(held) || (!held.isEmpty() && PackTags.isPackBlocked(held, fx.hasOversize))) {
            if (notify) notifyBlocked(player);
            return false;
        }

        OmniPackInventory belt = OmniPackInventory.fromToolbeltItem(worn.stack(), SLOTS);
        ItemStack inSlot = belt.getItem(slot);
        if (held.isEmpty() && inSlot.isEmpty()) return false;

        long growth = (long) PackNbtBudget.entrySize(held) - PackNbtBudget.entrySize(inSlot);
        if (growth > 0 && PackNbtBudget.wouldExceed(worn.stack().getTag(), growth)) {
            if (notify) PackNbtBudget.notifyFull(player);
            return false;
        }

        ItemStack heldCopy = held.copy();
        player.setItemInHand(InteractionHand.MAIN_HAND, inSlot.copy());
        belt.setItem(slot, heldCopy);
        belt.saveToolbeltToItem(worn.stack());
        if (!heldCopy.isEmpty()) markRecent(worn.stack(), slot);
        worn.commit().run();
        player.getInventory().setChanged();
        return true;
    }

    public static byte[] recentSlots(ItemStack pack) {
        return pack.hasTag() ? pack.getTag().getByteArray(TAG_RECENT) : new byte[0];
    }

    private static void markRecent(ItemStack pack, int slot) {
        byte[] old = recentSlots(pack);
        byte[] next = new byte[RECENT_SHOWN];
        next[0] = (byte) slot;
        int n = 1;
        for (int i = 0; i < old.length && n < RECENT_SHOWN; i++) {
            if (old[i] != slot) next[n++] = old[i];
        }
        pack.getOrCreateTag().putByteArray(TAG_RECENT, Arrays.copyOf(next, n));
    }
}
