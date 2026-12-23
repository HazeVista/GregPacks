package com.astrogreg.gregpacks.common.data.util;

import com.gregtechceu.gtceu.api.item.tool.GTToolType;
import com.gregtechceu.gtceu.api.item.tool.ToolHelper;
import com.gregtechceu.gtceu.api.machine.IMachineBlockEntity;
import com.gregtechceu.gtceu.api.machine.MetaMachine;
import com.gregtechceu.gtceu.common.machine.multiblock.part.MaintenanceHatchPartMachine;

import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import com.astrogreg.gregpacks.GregPacks;
import com.astrogreg.gregpacks.common.data.inventory.OmniPackInventory;
import com.astrogreg.gregpacks.common.data.item.OmniPackItem;
import com.astrogreg.gregpacks.common.data.item.OmniPackTier;
import com.astrogreg.gregpacks.common.data.upgrade.UpgradeEffects;
import com.astrogreg.gregpacks.common.registry.OmniPackBlockItem;
import com.astrogreg.gregpacks.common.data.util.helpers.ToolbeltHelper;

@Mod.EventBusSubscriber(modid = GregPacks.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public class MaintenanceModuleHandler {

    @SubscribeEvent
    public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        Player player = event.getEntity();
        if (player.level().isClientSide) return;

        // check if the block is a maintenance hatch with problems
        BlockEntity be = player.level().getBlockEntity(event.getPos());
        if (!(be instanceof IMachineBlockEntity machineBE)) return;
        MetaMachine machine = machineBE.getMetaMachine();
        if (!(machine instanceof MaintenanceHatchPartMachine hatch)) return;
        if (!hatch.hasMaintenanceProblems()) return;

        ItemStack packStack = findPackWithMaintenance(player);
        if (packStack == null) return;

        byte problems = hatch.getMaintenanceProblems();
        OmniPackTier tier = getTier(packStack);
        UpgradeEffects effects = new UpgradeEffects(tier,
                OmniPackInventory.fromUpgradeItem(packStack, tier.defaultMaxUpgrades));
        OmniPackInventory packInv = OmniPackInventory.fromItem(packStack, effects.totalSlots);
        OmniPackInventory beltInv = effects.hasToolbelt ?
                OmniPackInventory.fromToolbeltItem(packStack, ToolbeltHelper.SLOTS) : null;

        boolean allFixed = true;
        boolean packChanged = false;
        boolean beltChanged = false;
        for (int i = 0; i < 6; i++) {
            if (((problems >> i) & 1) == 1) continue;

            GTToolType required = getToolForProblem(i);
            ItemStack toolFound = findToolInPack(packInv, required);
            boolean fromBelt = false;
            if (toolFound == null && beltInv != null) {
                toolFound = findToolInPack(beltInv, required);
                fromBelt = toolFound != null;
            }
            if (toolFound == null) {
                allFixed = false;
                continue;
            }
            hatch.setMaintenanceFixed(i);
            ToolHelper.damageItem(toolFound, player, 1);
            if (fromBelt) beltChanged = true;
            else packChanged = true;
        }

        if (packChanged) packInv.saveToItem(packStack);
        if (beltChanged) beltInv.saveToolbeltToItem(packStack);
        if (!packChanged && !beltChanged) return;

        event.setCanceled(true);

        if (allFixed) {
            player.displayClientMessage(
                    Component.translatable("message.gregpacks.maintenance_fixed"), true);
        } else {
            player.displayClientMessage(
                    Component.translatable("message.gregpacks.maintenance_failed"), true);
        }
    }

    private static GTToolType getToolForProblem(int index) {
        return switch (index) {
            case 0 -> GTToolType.WRENCH;
            case 1 -> GTToolType.SCREWDRIVER;
            case 2 -> GTToolType.SOFT_MALLET;
            case 3 -> GTToolType.HARD_HAMMER;
            case 4 -> GTToolType.WIRE_CUTTER;
            case 5 -> GTToolType.CROWBAR;
            default -> null;
        };
    }

    private static ItemStack findToolInPack(OmniPackInventory inv, GTToolType toolType) {
        if (toolType == null) return null;
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack stack = inv.getItem(i);
            if (!stack.isEmpty() && ToolHelper.is(stack, toolType)) {
                return stack;
            }
        }
        return null;
    }

    // Finds a pack with the maintenance module, it prioritizes equipped packs
    private static ItemStack findPackWithMaintenance(Player player) {
        if (net.minecraftforge.fml.ModList.get().isLoaded("curios")) {
            ItemStack curiosPack = top.theillusivec4.curios.api.CuriosApi.getCuriosInventory(player)
                    .map(inv -> {
                        var slots = inv.getCurios();
                        if (!slots.containsKey("back")) return ItemStack.EMPTY;
                        var handler = slots.get("back").getStacks();
                        for (int i = 0; i < handler.getSlots(); i++) {
                            ItemStack s = handler.getStackInSlot(i);
                            if (hasMaintenance(s)) return s;
                        }
                        return ItemStack.EMPTY;
                    }).orElse(ItemStack.EMPTY);
            if (!curiosPack.isEmpty()) return curiosPack;
        }

        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack s = player.getInventory().getItem(i);
            if (hasMaintenance(s)) return s;
        }
        return null;
    }

    private static boolean hasMaintenance(ItemStack stack) {
        OmniPackTier tier = getTier(stack);
        if (tier == null) return false;
        OmniPackInventory upgInv = OmniPackInventory.fromUpgradeItem(stack, tier.defaultMaxUpgrades);
        return new UpgradeEffects(tier, upgInv).hasMaintenance;
    }

    private static OmniPackTier getTier(ItemStack stack) {
        if (stack.isEmpty()) return null;
        if (stack.getItem() instanceof OmniPackItem item) return item.getTier();
        if (stack.getItem() instanceof OmniPackBlockItem item) return item.getBlock().getTier();
        return null;
    }
}
