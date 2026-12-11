package com.astrogreg.gregpacks.common.data.inventory;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import com.astrogreg.gregpacks.common.data.config.GregPacksConfig;

import java.io.DataOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.function.LongSupplier;

public final class PackNbtBudget {

    public static final int ENTRY_BASE = 44;
    private static final int ENTRY_TAG_OVERHEAD = 6;

    public interface Section {

        void resetSizes();
    }

    private final List<Section> sections = new ArrayList<>(6);
    private final LongSupplier initial;
    private long total;
    private boolean ready;

    private PackNbtBudget(LongSupplier initial, long total, boolean ready) {
        this.initial = initial;
        this.total = total;
        this.ready = ready;
    }

    // Factories
    public static PackNbtBudget forStack(ItemStack stack) {
        return new PackNbtBudget(null, payloadSize(stack.getTag()), true);
    }

    public static PackNbtBudget lazy(LongSupplier measure) {
        return new PackNbtBudget(measure, 0L, false);
    }

    // Config
    public static long limit() {
        GregPacksConfig cfg = GregPacksConfig.INSTANCE;
        return cfg == null ? 0L : cfg.OmniPackBaseValues.maxPackNbtBytes;
    }

    public static boolean enabled() {
        return limit() > 0L;
    }

    // Measuring
    public static int entrySize(ItemStack stack) {
        if (stack.isEmpty()) return 0;
        CompoundTag tag = stack.getTag();
        if (tag == null) return ENTRY_BASE;
        return ENTRY_BASE + ENTRY_TAG_OVERHEAD + payloadSize(tag);
    }

    public static int payloadSize(Tag tag) {
        if (tag == null) return 0;
        CountingStream counter = new CountingStream();
        try {
            tag.write(new DataOutputStream(counter));
        } catch (IOException e) {
            return 0;
        }
        return (int) Math.min(counter.count, Integer.MAX_VALUE);
    }

    public static boolean wouldExceed(CompoundTag packTag, long growth) {
        long limit = limit();
        if (limit <= 0L || growth <= 0L) return false;
        return payloadSize(packTag) + growth > limit;
    }

    // Tracking
    public void register(Section section) {
        if (!sections.contains(section)) sections.add(section);
    }

    public boolean isReady() {
        return ready;
    }

    public void add(long delta) {
        if (ready) total += delta;
    }

    public void invalidate() {
        if (initial == null) return;
        ready = false;
        for (Section s : sections) s.resetSizes();
    }

    private void ensureReady() {
        if (!ready && initial != null) {
            total = initial.getAsLong();
            ready = true;
        }
    }

    // Checks
    public boolean canGrow(long delta) {
        if (delta <= 0L) return true;
        long limit = limit();
        if (limit <= 0L) return true;
        ensureReady();
        return total + delta <= limit;
    }

    public boolean canReplace(ItemStack current, int currentSize, ItemStack incoming) {
        if (incoming.isEmpty()) return true;
        long limit = limit();
        if (limit <= 0L) return true;
        if (!current.isEmpty() && ItemStack.isSameItemSameTags(current, incoming)) return true;
        ensureReady();
        if (current.isEmpty() && total + ENTRY_BASE > limit) return false;
        return canGrow((long) entrySize(incoming) - (current.isEmpty() ? 0 : currentSize));
    }

    public static void notifyFull(Player player) {
        player.displayClientMessage(Component.translatable("message.gregpacks.pack_nbt_full"), true);
    }

    // Counting stream
    private static final class CountingStream extends OutputStream {

        long count;

        @Override
        public void write(int b) {
            count++;
        }

        @Override
        public void write(byte[] b, int off, int len) {
            count += len;
        }
    }
}
