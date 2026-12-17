package com.astrogreg.gregpacks.client.config;

import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.client.settings.KeyConflictContext;

import com.astrogreg.gregpacks.common.data.inventory.OmniPackKeybind;
import org.jetbrains.annotations.Nullable;
import org.lwjgl.glfw.GLFW;

import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.IntConsumer;
import java.util.function.IntFunction;

// in game client config editor
@OnlyIn(Dist.CLIENT)
public class GregPacksConfigScreen extends Screen {

    private static final int WIDTH = 200;
    private static final int HEIGHT = 20;
    private static final int GAP = 24;
    private static final int VOLUME_STEPS = 20;
    private static final int PACK_ROWS_MAX = 50;

    private final Screen parent;
    private int particles;
    private double volume;
    private boolean adaptive;
    private int rows;
    private boolean flip;
    private boolean scroll;

    public GregPacksConfigScreen(@Nullable Screen parent) {
        super(Component.translatable("config.gregpacks.title"));
        this.parent = parent;
        this.particles = GregPacksClientConfig.JETPACK_PARTICLES.get();
        this.volume = GregPacksClientConfig.JETPACK_SOUND_VOLUME.get();
        this.adaptive = GregPacksClientConfig.ADAPTIVE_LAYOUT.get();
        this.rows = GregPacksClientConfig.PACK_ROWS.get();
        this.flip = GregPacksClientConfig.FLIP_SIDES.get();
        this.scroll = GregPacksClientConfig.SCROLL_MOVES_ITEMS.get();
    }

    // Layout
    @Override
    protected void init() {
        int x = width / 2 - WIDTH / 2;
        int y = Math.max(36, height / 2 - 84);

        addRenderableWidget(new StepSlider(x, y, WIDTH, HEIGHT, 0, 2, particles,
                v -> option("config.gregpacks.jetpack_particles", particleLabel(v)),
                v -> particles = v));
        y += GAP;

        addRenderableWidget(new StepSlider(x, y, WIDTH, HEIGHT, 0, VOLUME_STEPS,
                (int) Math.round(volume * VOLUME_STEPS),
                v -> option("config.gregpacks.jetpack_volume", v == 0 ? offLabel() :
                        Component.literal(v * 100 / VOLUME_STEPS + "%")),
                v -> volume = v / (double) VOLUME_STEPS));
        y += GAP;

        StepSlider rowsSlider = new StepSlider(x, y + GAP, WIDTH, HEIGHT, 0, PACK_ROWS_MAX,
                Math.max(0, Math.min(PACK_ROWS_MAX, rows)),
                v -> option("config.gregpacks.pack_rows",
                        v == 0 ? Component.translatable("config.gregpacks.pack_rows.auto") :
                                Component.literal(String.valueOf(v))),
                v -> rows = v);
        Button layoutButton = toggle(x, y, "config.gregpacks.adaptive_layout", () -> adaptive, v -> {
            adaptive = v;
            rowsSlider.active = !adaptive;
        });
        layoutButton.setTooltip(Tooltip.create(Component.translatable("config.gregpacks.tooltip.adaptive_layout")
                .append("\n").append(Component.translatable("config.gregpacks.tooltip.next_open"))));
        y += GAP;

        rowsSlider.active = !adaptive;
        addRenderableWidget(rowsSlider);
        rowsSlider.setTooltip(Tooltip.create(Component.translatable("config.gregpacks.tooltip.next_open")));
        y += GAP;

        Button flipButton = toggle(x, y, "config.gregpacks.flip_sides", () -> flip, v -> flip = v);
        flipButton.setTooltip(Tooltip.create(Component.translatable("config.gregpacks.tooltip.next_open")));
        y += GAP;

        toggle(x, y, "config.gregpacks.scroll_moves_items", () -> scroll, v -> scroll = v);
        y += GAP + 10;

        addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, b -> {
            save();
            onClose();
        }).bounds(x, y, 98, HEIGHT).build());
        addRenderableWidget(Button.builder(CommonComponents.GUI_CANCEL, b -> onClose())
                .bounds(x + 102, y, 98, HEIGHT).build());
    }

    private Button toggle(int x, int y, String key, BooleanSupplier getter, Consumer<Boolean> setter) {
        Button button = Button.builder(option(key, onOff(getter.getAsBoolean())), b -> {
            boolean next = !getter.getAsBoolean();
            setter.accept(next);
            b.setMessage(option(key, onOff(next)));
        }).bounds(x, y, WIDTH, HEIGHT).build();
        return addRenderableWidget(button);
    }

    // Labels
    private static Component option(String key, Component value) {
        return Component.translatable(key).append(": ").append(value);
    }

    private static Component onOff(boolean on) {
        return Component.translatable(on ? "container.gregpacks.void.on" : "container.gregpacks.void.off");
    }

    private static Component offLabel() {
        return Component.translatable("container.gregpacks.void.off");
    }

    private static Component particleLabel(int level) {
        return switch (level) {
            case 0 -> offLabel();
            case 1 -> Component.translatable("config.gregpacks.particles.low");
            default -> Component.translatable("config.gregpacks.particles.normal");
        };
    }

    // Saving
    private void save() {
        GregPacksClientConfig.JETPACK_PARTICLES.set(particles);
        GregPacksClientConfig.JETPACK_SOUND_VOLUME.set(volume);
        GregPacksClientConfig.ADAPTIVE_LAYOUT.set(adaptive);
        GregPacksClientConfig.PACK_ROWS.set(rows);
        GregPacksClientConfig.FLIP_SIDES.set(flip);
        GregPacksClientConfig.SCROLL_MOVES_ITEMS.set(scroll);
        GregPacksClientConfig.SPEC.save();
    }

    // Closing
    @Override
    public void onClose() {
        if (minecraft != null) minecraft.setScreen(parent);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        KeyMapping key = OmniPackKeybind.OPEN_SETTINGS;
        if (key.getKey().getValue() == keyCode && key.getKeyModifier().isActive(KeyConflictContext.GUI)) {
            onClose();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        renderBackground(g);
        g.drawCenteredString(font, title, width / 2, 16, 0xFFFFFF);
        super.render(g, mouseX, mouseY, partialTick);
    }

    // Slider that snaps to whole steps
    private static final class StepSlider extends AbstractSliderButton {

        private final int min;
        private final int max;
        private final IntFunction<Component> label;
        private final IntConsumer onChange;
        private int current;

        StepSlider(int x, int y, int w, int h, int min, int max, int start, IntFunction<Component> label,
                   IntConsumer onChange) {
            super(x, y, w, h, Component.empty(), (start - min) / (double) (max - min));
            this.min = min;
            this.max = max;
            this.label = label;
            this.onChange = onChange;
            this.current = start;
            updateMessage();
        }

        @Override
        protected void updateMessage() {
            setMessage(label.apply(current));
        }

        @Override
        protected void applyValue() {
            int next = min + (int) Math.round(value * (max - min));
            value = (next - min) / (double) (max - min);
            if (next != current) {
                current = next;
                onChange.accept(next);
            }
        }

        private void step(int delta) {
            int next = Math.max(min, Math.min(max, current + delta));
            if (next == current) return;
            current = next;
            value = (next - min) / (double) (max - min);
            onChange.accept(next);
            updateMessage();
        }

        @Override
        public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
            if (keyCode == GLFW.GLFW_KEY_LEFT || keyCode == GLFW.GLFW_KEY_RIGHT) {
                step(keyCode == GLFW.GLFW_KEY_RIGHT ? 1 : -1);
                return true;
            }
            return super.keyPressed(keyCode, scanCode, modifiers);
        }
    }
}
