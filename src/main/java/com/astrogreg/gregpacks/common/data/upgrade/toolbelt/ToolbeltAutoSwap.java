package com.astrogreg.gregpacks.common.data.upgrade.toolbelt;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import com.astrogreg.gregpacks.GregPacks;
import com.astrogreg.gregpacks.common.data.config.GregPacksConfig;
import com.astrogreg.gregpacks.common.data.config.helpers.ToolbeltConfigHelper;
import com.astrogreg.gregpacks.common.data.inventory.OmniPackInventory;
import com.astrogreg.gregpacks.common.data.inventory.OmniPackMenu;
import com.astrogreg.gregpacks.common.data.upgrade.UpgradeEffects;
import com.astrogreg.gregpacks.common.data.util.helpers.ToolbeltHelper;

// This is the Auto-Swap feature, which just adds the button in the toolbelt menu
// that toggles on automatically switching to a tool with the proper mining capabilities
@Mod.EventBusSubscriber(modid = GregPacks.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class ToolbeltAutoSwap {

    private ToolbeltAutoSwap() {}

    @SubscribeEvent
    public static void onLeftClickBlock(PlayerInteractEvent.LeftClickBlock event) {
        if (event.getAction() != PlayerInteractEvent.LeftClickBlock.Action.START) return;
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        if (player.isCreative() || player.isSpectator() || !player.isAlive()) return;
        if (!GregPacksConfig.INSTANCE.ModuleValues.toolbeltAutoSwapEnabled) return;
        if (player.containerMenu instanceof OmniPackMenu) return;

        ItemStack held = player.getMainHandItem();
        if (!held.isEmpty() && !ToolbeltHelper.isAllowed(held)) return;

        Level level = player.level();
        BlockPos pos = event.getPos();
        BlockState state = level.getBlockState(pos);
        if (state.isAir() || state.getDestroySpeed(level, pos) < 0) return;

        // held tool that already works is kept in the player's hand with this
        if (isEffective(held, state)) return;

        ToolbeltHelper.WornPack worn = ToolbeltHelper.findWornPack(player);
        if (worn == null) return;

        OmniPackInventory upgrades = OmniPackInventory.fromUpgradeItem(worn.stack(), worn.tier().defaultMaxUpgrades);
        UpgradeEffects fx = new UpgradeEffects(worn.tier(), upgrades);
        if (!fx.hasToolbelt || !ToolbeltConfigHelper.isAutoSwap(ToolbeltConfigHelper.findModule(upgrades))) return;

        boolean bestCorrect = correct(held, state);
        float bestSpeed = speed(held, state);
        int bestSlot = -1;

        OmniPackInventory belt = OmniPackInventory.fromToolbeltItem(worn.stack(), ToolbeltHelper.SLOTS);
        for (int i = 0; i < belt.getContainerSize(); i++) {
            ItemStack candidate = belt.getItem(i);
            if (candidate.isEmpty() || !ToolbeltAutoReplace.usable(candidate)) continue;

            boolean c = correct(candidate, state);
            float s = speed(candidate, state);
            if ((c && !bestCorrect) || (c == bestCorrect && s > bestSpeed)) {
                bestCorrect = c;
                bestSpeed = s;
                bestSlot = i;
            }
        }

        if (bestSlot >= 0) ToolbeltHelper.swap(player, bestSlot, false);
    }

    private static boolean isEffective(ItemStack tool, BlockState state) {
        return !tool.isEmpty() && ToolbeltAutoReplace.usable(tool) && correct(tool, state) &&
                speed(tool, state) > 1.0F;
    }

    private static boolean correct(ItemStack tool, BlockState state) {
        return !state.requiresCorrectToolForDrops() || (!tool.isEmpty() && tool.isCorrectToolForDrops(state));
    }

    private static float speed(ItemStack tool, BlockState state) {
        return tool.isEmpty() ? 1.0F : tool.getDestroySpeed(state);
    }
}
