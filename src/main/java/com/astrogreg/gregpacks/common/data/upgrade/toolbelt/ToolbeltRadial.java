package com.astrogreg.gregpacks.common.data.upgrade.toolbelt;

import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.event.RenderGuiEvent;
import net.minecraftforge.client.settings.KeyConflictContext;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import com.astrogreg.gregpacks.GregPacks;
import com.astrogreg.gregpacks.common.data.inventory.OmniPackInventory;
import com.astrogreg.gregpacks.common.data.util.helpers.ToolbeltHelper;
import com.astrogreg.gregpacks.network.GregPacksNetwork;
import com.astrogreg.gregpacks.network.toolbelt.CPacketToolbeltSwap;
import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.Window;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import org.joml.Matrix4f;
import org.lwjgl.glfw.GLFW;

@OnlyIn(Dist.CLIENT)
public final class ToolbeltRadial {

    public static final KeyMapping KEY = new KeyMapping(
            "key.gregpacks.toolbelt",
            KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_R,
            "key.categories.gregpacks");

    private static final int N = ToolbeltHelper.SLOTS;
    private static final double STEP = Math.PI * 2 / N;
    private static final float INNER_R = 50f;
    private static final float OUTER_R = 105f;
    private static final float ICON_R = 78f;
    private static final double GAP = 0.012;

    private static boolean open = false;
    private static boolean wasDown = false;
    private static int hover = -1;
    private static final ItemStack[] belt = new ItemStack[N];

    static {
        java.util.Arrays.fill(belt, ItemStack.EMPTY);
    }

    private ToolbeltRadial() {
    }

    @Mod.EventBusSubscriber(modid = GregPacks.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
    public static final class ModEvents {

        @SubscribeEvent
        public static void onRegisterKeys(RegisterKeyMappingsEvent event) {
            event.register(KEY);
        }
    }

    @Mod.EventBusSubscriber(modid = GregPacks.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
    public static final class ForgeEvents {

        @SubscribeEvent
        public static void onClientTick(TickEvent.ClientTickEvent event) {
            if (event.phase != TickEvent.Phase.END) return;

            Minecraft mc = Minecraft.getInstance();
            LocalPlayer player = mc.player;
            boolean down = KEY.isDown();

            if (player == null) {
                open = false;
                wasDown = down;
                return;
            }

            if (!open) {
                if (down && !wasDown && mc.screen == null && mc.isWindowActive()) tryOpen(mc, player);
            } else if (mc.screen != null || !mc.isWindowActive()) {
                open = false;
            } else if (!down) {
                commit(mc, player);
            }
            wasDown = down;
        }

        @SubscribeEvent
        public static void onMouseButton(InputEvent.MouseButton.Pre event) {
            if (!open) return;
            if (KEY.matchesMouse(event.getButton()) && event.getAction() == GLFW.GLFW_RELEASE) return;
            event.setCanceled(true);
            if (event.getButton() != GLFW.GLFW_MOUSE_BUTTON_LEFT || event.getAction() != GLFW.GLFW_PRESS) return;
            Minecraft mc = Minecraft.getInstance();
            LocalPlayer player = mc.player;
            if (player != null && hover >= 0) commit(mc, player);
        }

        @SubscribeEvent
        public static void onScroll(InputEvent.MouseScrollingEvent event) {
            if (open) event.setCanceled(true);
        }

        @SubscribeEvent
        public static void onRenderGui(RenderGuiEvent.Post event) {
            if (!open) return;
            Minecraft mc = Minecraft.getInstance();
            if (mc.player == null || mc.screen != null || mc.options.hideGui) return;
            render(mc, event.getGuiGraphics());
        }
    }

    private static void tryOpen(Minecraft mc, LocalPlayer player) {
        ToolbeltHelper.WornPack worn = ToolbeltHelper.findWornPack(player);
        if (worn == null || !ToolbeltHelper.hasToolbelt(worn)) return;

        if (!ToolbeltHelper.canHold(player.getMainHandItem())) {
            ToolbeltHelper.notifyBlocked(player);
            return;
        }

        OmniPackInventory inv = OmniPackInventory.fromToolbeltItem(worn.stack(), N);
        for (int i = 0; i < N; i++) belt[i] = inv.getItem(i);
        hover = -1;
        open = true;
        mc.mouseHandler.releaseMouse();
    }

    private static void commit(Minecraft mc, LocalPlayer player) {
        int sel = hover;
        close(mc);
        if (sel < 0) return;

        ItemStack held = player.getMainHandItem();
        if (!ToolbeltHelper.canHold(held)) {
            ToolbeltHelper.notifyBlocked(player);
            return;
        }
        if (held.isEmpty() && belt[sel].isEmpty()) return;
        GregPacksNetwork.CHANNEL.sendToServer(new CPacketToolbeltSwap(sel));
    }

    private static void close(Minecraft mc) {
        open = false;
        hover = -1;
        mc.mouseHandler.grabMouse();
    }

    private static void render(Minecraft mc, GuiGraphics g) {
        Window w = mc.getWindow();
        int sw = w.getGuiScaledWidth();
        int sh = w.getGuiScaledHeight();
        double mx = mc.mouseHandler.xpos() * sw / (double) w.getScreenWidth();
        double my = mc.mouseHandler.ypos() * sh / (double) w.getScreenHeight();
        float cx = sw / 2f;
        float cy = sh / 2f;

        double dx = mx - cx;
        double dy = my - cy;
        hover = -1;
        if (Math.hypot(dx, dy) >= INNER_R) {
            double ang = Math.atan2(dx, -dy);
            if (ang < 0) ang += Math.PI * 2;
            hover = (int) Math.floor((ang + STEP / 2) / STEP) % N;
        }

        g.fill(0, 0, sw, sh, 0x40000000);

        for (int i = 0; i < N; i++) {
            int color = i == hover ? 0xB0FFFFFF : belt[i].isEmpty() ? 0x55000000 : 0x99222222;
            ringSector(g, cx, cy, INNER_R, OUTER_R, (i - 0.5) * STEP + GAP, (i + 0.5) * STEP - GAP, color);
        }

        for (int i = 0; i < N; i++) {
            if (belt[i].isEmpty()) continue;
            double a = i * STEP;
            int ix = (int) (cx + Math.sin(a) * ICON_R) - 8;
            int iy = (int) (cy - Math.cos(a) * ICON_R) - 8;
            g.renderItem(belt[i], ix, iy);
            g.renderItemDecorations(mc.font, belt[i], ix, iy);
        }

        ItemStack held = mc.player.getMainHandItem();
        if (!held.isEmpty()) g.renderItem(held, (int) cx - 8, (int) cy - 8);
        if (hover >= 0 && !belt[hover].isEmpty()) {
            Component name = belt[hover].getHoverName();
            g.drawCenteredString(mc.font, name, (int) cx, (int) cy + 22, 0xFFFFFFFF);
        }
    }

    // one ring segment drawn as a triangle strip between the inner and outer arc
    private static void ringSector(GuiGraphics g, float cx, float cy, float r0, float r1, double a0, double a1,
                                   int argb) {
        int a = (argb >>> 24) & 0xFF;
        int r = (argb >>> 16) & 0xFF;
        int gr = (argb >>> 8) & 0xFF;
        int b = argb & 0xFF;

        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableCull();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);

        Matrix4f m = g.pose().last().pose();
        BufferBuilder buf = Tesselator.getInstance().getBuilder();
        buf.begin(VertexFormat.Mode.TRIANGLE_STRIP, DefaultVertexFormat.POSITION_COLOR);
        int steps = 8;
        for (int i = 0; i <= steps; i++) {
            double ang = a0 + (a1 - a0) * i / steps;
            float sx = (float) Math.sin(ang);
            float sy = -(float) Math.cos(ang);
            buf.vertex(m, cx + sx * r1, cy + sy * r1, 0f).color(r, gr, b, a).endVertex();
            buf.vertex(m, cx + sx * r0, cy + sy * r0, 0f).color(r, gr, b, a).endVertex();
        }
        Tesselator.getInstance().end();

        RenderSystem.enableCull();
        RenderSystem.disableBlend();
    }
}
