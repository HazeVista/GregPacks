package com.astrogreg.gregpacks.common.data.inventory;

import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.settings.IKeyConflictContext;
import net.minecraftforge.client.settings.KeyConflictContext;
import net.minecraftforge.client.settings.KeyModifier;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

import com.astrogreg.gregpacks.client.config.GregPacksConfigScreen;
import com.astrogreg.gregpacks.network.CPacketKeyState;
import com.astrogreg.gregpacks.network.GregPacksNetwork;
import com.astrogreg.gregpacks.network.inventory.CPacketOpenOmniPack;
import com.astrogreg.gregpacks.network.jetpack.CPacketJetpackControl;
import com.mojang.blaze3d.platform.InputConstants;
import org.lwjgl.glfw.GLFW;

import java.util.Arrays;

@OnlyIn(Dist.CLIENT)
public class OmniPackKeybind {

    // two space presses within this many ticks count as a double tap
    private static final int DOUBLE_TAP_TICKS = 7;

    private static boolean[] lastKeys = new boolean[6];
    private static boolean lastFocused = true;
    private static boolean jumpWasDown = false;
    private static int lastJumpPressTick = -100;

    public static final KeyMapping OPEN_PACK = new KeyMapping(
            "key.gregpacks.open_omnipack",
            KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_B,
            "key.categories.gregpacks");

    public static final KeyMapping TOGGLE_JETPACK = new KeyMapping(
            "key.gregpacks.toggle_jetpack",
            KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_G,
            "key.categories.gregpacks");

    // active only while the OmniPack screen is open. hopefully only conflicts with keys in the same context lol
    private static final IKeyConflictContext OMNIPACK_SCREEN = new IKeyConflictContext() {

        @Override
        public boolean isActive() {
            return Minecraft.getInstance().screen instanceof OmniPackScreen;
        }

        @Override
        public boolean conflicts(IKeyConflictContext other) {
            return this == other;
        }
    };

    public static final KeyMapping SORT_PACK = new KeyMapping(
            "key.gregpacks.sort_pack",
            OMNIPACK_SCREEN,
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_S,
            "key.categories.gregpacks");

    public static final KeyMapping LOCK_SLOT = new KeyMapping(
            "key.gregpacks.slot_lock",
            OMNIPACK_SCREEN,
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_L,
            "key.categories.gregpacks");

    public static final KeyMapping OPEN_SETTINGS = new KeyMapping(
            "key.gregpacks.open_settings",
            KeyConflictContext.IN_GAME,
            KeyModifier.ALT,
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_B,
            "key.categories.gregpacks");

    public static void register(RegisterKeyMappingsEvent event) {
        event.register(OPEN_PACK);
        event.register(TOGGLE_JETPACK);
        event.register(SORT_PACK);
        event.register(LOCK_SLOT);
        event.register(OPEN_SETTINGS);
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;

        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;

        boolean focused = mc.isWindowActive();
        if (!focused && lastFocused) {
            boolean[] allFalse = new boolean[6];
            lastKeys = allFalse.clone();
            GregPacksNetwork.CHANNEL.sendToServer(new CPacketKeyState(allFalse));
        }
        lastFocused = focused;

        if (focused) {
            Options o = mc.options;
            boolean[] keys = {
                    o.keyJump.isDown(),
                    o.keyUp.isDown(),
                    o.keyDown.isDown(),
                    o.keyLeft.isDown(),
                    o.keyRight.isDown(),
                    o.keyShift.isDown()
            };
            if (!Arrays.equals(keys, lastKeys)) {
                lastKeys = keys.clone();
                GregPacksNetwork.CHANNEL.sendToServer(new CPacketKeyState(keys));
            }
        }

        boolean jump = mc.options.keyJump.isDown();
        if (jump && !jumpWasDown && focused && mc.screen == null) {
            int now = mc.player.tickCount;
            if (now >= lastJumpPressTick && now - lastJumpPressTick <= DOUBLE_TAP_TICKS) {
                lastJumpPressTick = -100;
                GregPacksNetwork.CHANNEL.sendToServer(new CPacketJetpackControl(CPacketJetpackControl.DOUBLE_TAP));
            } else {
                lastJumpPressTick = now;
            }
        }
        jumpWasDown = jump;

        while (TOGGLE_JETPACK.consumeClick()) {
            GregPacksNetwork.CHANNEL.sendToServer(new CPacketJetpackControl(CPacketJetpackControl.TOGGLE));
        }

        boolean settings = false;
        while (OPEN_SETTINGS.consumeClick()) settings = true;
        if (settings && mc.screen == null &&
                OPEN_SETTINGS.getKeyModifier().isActive(OPEN_SETTINGS.getKeyConflictContext())) {
            // makes sure the same key press doesn't also open the OmniPack
            while (OPEN_PACK.consumeClick()) {}
            mc.setScreen(new GregPacksConfigScreen(null));
            return;
        }

        while (OPEN_PACK.consumeClick()) {
            GregPacksNetwork.CHANNEL.sendToServer(new CPacketOpenOmniPack());
        }
    }
}
