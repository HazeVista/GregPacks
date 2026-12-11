package com.astrogreg.gregpacks.common.data.inventory;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.network.NetworkHooks;

import com.astrogreg.gregpacks.common.data.energy.OmniPackCharger;
import com.astrogreg.gregpacks.common.data.item.OmniPackTier;
import com.astrogreg.gregpacks.common.data.upgrade.UpgradeEffects;
import com.astrogreg.gregpacks.common.data.util.helpers.ToolbeltHelper;
import org.jetbrains.annotations.NotNull;

/**
 * helper for opening the OmniPack GUI from any context
 * buffer layout sent to client (must match OmniPackMenu client constructor):
 * [0] short - real pack slot count (base + upgrade bonuses)
 * [1] byte - upgrade slot count (= tier.defaultMaxUpgrades)
 * [2] byte - tier ordinal
 * [3] boolean - crafting module installed
 * [4] byte - charging slot count (config, so the client never reads its own config)
 * [5] int - inventory slot index of the open pack
 */
public class OpenPackHelper {

    public static void open(ServerPlayer player, ItemStack stack, OmniPackTier tier, int slotIndex) {
        if (player.containerMenu != player.inventoryMenu) player.doCloseContainer();

        OmniPackInventory upgradeInv = OmniPackInventory.fromUpgradeItem(stack, tier.defaultMaxUpgrades);
        UpgradeEffects effects = new UpgradeEffects(tier, upgradeInv);

        OmniPackInventory inv = OmniPackInventory.fromItem(stack, effects.totalSlots);
        OmniPackInventory chargingInv = OmniPackInventory.fromChargingItem(stack, OmniPackCharger.MAX_SLOTS);
        OmniPackInventory toolbeltInv = OmniPackInventory.fromToolbeltItem(stack, ToolbeltHelper.SLOTS);
        OmniPackInventory stoneCutterInv = OmniPackInventory.fromStoneCutterItem(stack, 1);
        PackNbtBudget budget = PackNbtBudget.enabled() ? PackNbtBudget.forStack(stack) : null;

        NetworkHooks.openScreen(player, new MenuProvider() {

            @Override
            public @NotNull Component getDisplayName() {
                return Component.translatable("container.gregpacks.omnipack");
            }

            @Override
            public AbstractContainerMenu createMenu(int windowId, @NotNull Inventory playerInv, @NotNull Player p) {
                OmniPackMenu menu = new OmniPackMenu(windowId, playerInv, inv, upgradeInv, chargingInv, toolbeltInv,
                        stoneCutterInv, tier);
                menu.setPackSlotIndex(slotIndex);
                menu.setSourceStack(stack);
                menu.setNbtBudget(budget);
                menu.setServerPlayer((ServerPlayer) p);
                return menu;
            }
        }, buf -> {
            buf.writeShort(effects.totalSlots);     // real pack slot count
            buf.writeByte(tier.defaultMaxUpgrades); // upgrade slot count
            buf.writeByte(tier.ordinal());          // tier ordinal
            buf.writeBoolean(effects.hasCrafting);  // crafting module installed
            buf.writeByte(UpgradeEffects.chargingSlotsFor(tier)); // charging slot count
            buf.writeInt(slotIndex);                // pack's inventory slot (lets client lock it too)
        });
    }

    public static int findSlot(Player player, ItemStack stack) {
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            if (player.getInventory().getItem(i) == stack) return i;
        }
        return -1;
    }
}
