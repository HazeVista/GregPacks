package com.astrogreg.gregpacks.common.data.inventory;

import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.settings.KeyConflictContext;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

import com.astrogreg.gregpacks.network.CPacketKeyState;
import com.astrogreg.gregpacks.network.CPacketOpenOmniPack;
import com.astrogreg.gregpacks.network.GregPacksNetwork;
import com.astrogreg.gregpacks.network.jetpack.CPacketJetpackControl;
import com.mojang.blaze3d.platform.InputConstants;
import org.lwjgl.glfw.GLFW;

import java.util.Arrays;

@OnlyIn(Dist.CLIENT)
public class OmniPackKeybind {

    // Two space presses within this many ticks count as a double tap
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

    // Call this from RegisterKeyMappingsEvent,
    public static void register(RegisterKeyMappingsEvent event) {
        event.register(OPEN_PACK);
        event.register(TOGGLE_JETPACK);
    }

    // Tick handler — runs on the client each tick to check if the key was pressed.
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

        // Double tap on space. Sent after the key state, so the server sees both in order.
        // The server decides whether it does anything (jetpack running for long enough).
        boolean jump = mc.options.keyJump.isDown();
        if (jump && !jumpWasDown && focused && mc.screen == null) {
            int now = mc.player.tickCount;
            if (now - lastJumpPressTick <= DOUBLE_TAP_TICKS) {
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

        while (OPEN_PACK.consumeClick()) {
            GregPacksNetwork.CHANNEL.sendToServer(new CPacketOpenOmniPack());
        }
    }
}
