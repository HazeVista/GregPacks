package com.astrogreg.gregpacks.common.data.util.helpers;

import com.gregtechceu.gtceu.api.item.tool.GTToolType;
import com.gregtechceu.gtceu.api.item.tool.ToolHelper;

import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;

import java.util.HashSet;
import java.util.Set;

import javax.annotation.Nullable;

public final class CraftingToolHelper {

    public record Tool(ItemStack stack, Set<GTToolType> types) {}

    private record Match(Container source, int slot) {}

    private CraftingToolHelper() {}

    public static boolean isCraftingTool(ItemStack stack) {
        return !stack.isEmpty() && !ToolHelper.getCraftingToolTypes(stack).isEmpty();
    }

    public static Tool[] snapshot(Container grid) {
        Tool[] out = new Tool[grid.getContainerSize()];
        for (int i = 0; i < out.length; i++) {
            ItemStack s = grid.getItem(i);
            if (s.isEmpty()) continue;
            Set<GTToolType> types = ToolHelper.getCraftingToolTypes(s);
            if (!types.isEmpty()) out[i] = new Tool(new ItemStack(s.getItem()), new HashSet<>(types));
        }
        return out;
    }

    // sources are searched in the order given
    public static boolean replaceDestroyed(Container grid, Tool[] before, Container... sources) {
        boolean changed = false;
        for (int i = 0; i < before.length && i < grid.getContainerSize(); i++) {
            Tool destroyed = before[i];
            if (destroyed == null || !grid.getItem(i).isEmpty()) continue;

            Match match = findReplacement(sources, destroyed);
            if (match == null) continue;

            ItemStack candidate = match.source().getItem(match.slot());
            ItemStack moved = candidate.split(1);
            match.source().setItem(match.slot(), candidate.isEmpty() ? ItemStack.EMPTY : candidate);
            grid.setItem(i, moved);
            changed = true;
        }
        return changed;
    }

    @Nullable
    private static Match findReplacement(Container[] sources, Tool destroyed) {
        for (Container source : sources) {
            for (int j = 0; j < source.getContainerSize(); j++) {
                ItemStack c = source.getItem(j);
                if (!c.isEmpty() && usable(c) && ItemStack.isSameItem(c, destroyed.stack())) {
                    return new Match(source, j);
                }
            }
        }
        for (Container source : sources) {
            for (int j = 0; j < source.getContainerSize(); j++) {
                ItemStack c = source.getItem(j);
                if (c.isEmpty() || !usable(c)) continue;
                for (GTToolType type : ToolHelper.getCraftingToolTypes(c)) {
                    if (destroyed.types().contains(type)) return new Match(source, j);
                }
            }
        }
        return null;
    }

    private static boolean usable(ItemStack stack) {
        return ToolHelper.canUse(stack);
    }
}
