package com.astrogreg.gregpacks.network;

import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import com.astrogreg.gregpacks.GregPacks;
import com.astrogreg.gregpacks.common.data.inventory.OmniPackMenu;
import org.jetbrains.annotations.Nullable;

import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

@Mod.EventBusSubscriber(modid = GregPacks.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class PacketGuards {

    public enum Limit {

        // tick rate limits
        OPEN(10),
        SWAP(4),
        TOP_UP(2),
        JETPACK(2),
        BELT_RETURN(2),
        SORT(4),
        SLOT_LOCK(2);

        private final int ticks;

        Limit(int ticks) {
            this.ticks = ticks;
        }
    }

    private static final Map<UUID, int[]> LAST = new HashMap<>();

    private PacketGuards() {}

    public static boolean allow(ServerPlayer player, Limit limit) {
        int now = player.getServer().getTickCount();
        int[] last = LAST.computeIfAbsent(player.getUUID(), id -> {
            int[] ticks = new int[Limit.values().length];
            Arrays.fill(ticks, -1);
            return ticks;
        });
        int previous = last[limit.ordinal()];
        if (previous >= 0 && now >= previous && now - previous < limit.ticks) return false;
        last[limit.ordinal()] = now;
        return true;
    }

    // menu checks
    @Nullable
    public static OmniPackMenu menu(@Nullable ServerPlayer player) {
        if (player == null || player.isSpectator() || !player.isAlive()) return null;
        return player.containerMenu instanceof OmniPackMenu menu && menu.stillValid(player) ? menu : null;
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        LAST.remove(event.getEntity().getUUID());
    }
}
