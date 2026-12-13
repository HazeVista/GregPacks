package com.astrogreg.gregpacks.common.data.inventory;

import net.minecraft.client.gui.GuiGraphics;

import java.util.function.IntConsumer;
import java.util.function.IntSupplier;

final class OmniPackScrollbar {

    static final int EDGE = 3;
    static final int TRACK_W = 10;
    static final int TAB_W = EDGE * 2 + TRACK_W;

    private static final int PANEL_COLOR = 0xFFC6C6C6;
    private static final int LIGHT_COLOR = 0xFFFFFFFF;
    private static final int DARK_COLOR = 0xFF555555;
    private static final int BORDER_COLOR = 0xFF555555;
    private static final int TRACK_COLOR = 0xFF8B8B8B;
    private static final int THUMB_COLOR = 0xFFD8D8D8;
    private static final int THUMB_COLOR_HIGHLIGHT = 0xFFFFFFFF;

    // Tuning
    private static final double GLIDE_SPEED = 20.0;
    private static final boolean SNAP_TO_ROW_ON_RELEASE = true;

    private int viewSize;
    private final int rowHeight;
    private final IntSupplier maxScrollSupplier;
    private final IntConsumer scrollListener;
    private int x;
    private int y;
    private int width;
    private int height;
    private int scrollOffset;
    private int target;
    private double position;
    private long lastFrameNanos;
    private boolean dragging;

    OmniPackScrollbar(int viewSize, int rowHeight, IntSupplier maxScrollSupplier, IntConsumer scrollListener) {
        this.viewSize = viewSize;
        this.rowHeight = Math.max(1, rowHeight);
        this.maxScrollSupplier = maxScrollSupplier;
        this.scrollListener = scrollListener;
    }

    void setViewSize(int viewSize) {
        this.viewSize = viewSize;
    }

    void setBounds(int x, int y, int width, int height) {
        this.x = x;
        this.y = y;
        this.width = width;
        this.height = height;
    }

    void setScrollOffset(int scrollOffset) {
        this.scrollOffset = clamp(scrollOffset);
        this.target = this.scrollOffset;
        this.position = this.scrollOffset;
    }

    int getScrollOffset() {
        return scrollOffset;
    }

    int getTargetOffset() {
        return target;
    }

    boolean isActive() {
        return maxScrollSupplier.getAsInt() > 0;
    }

    // Animation
    void animate() {
        long now = System.nanoTime();
        double seconds = lastFrameNanos == 0 ? 0 : Math.min(0.1, (now - lastFrameNanos) / 1.0e9);
        lastFrameNanos = now;

        int max = maxScrollSupplier.getAsInt();
        if (target > max) target = max;
        if (scrollOffset > max) {
            scrollOffset = max;
            position = max;
        }

        if (position == target) return;
        double next = position + (target - position) * (1 - Math.exp(-GLIDE_SPEED * seconds));
        if (Math.abs(target - next) < 0.5) next = target;
        position = next;
        moveTo((int) Math.round(next));
    }

    // Rendering
    void render(GuiGraphics graphics) {
        int maxScroll = maxScrollSupplier.getAsInt();
        if (maxScroll == 0) return;

        int left = x - EDGE - 1;
        int top = y - EDGE;
        int right = x + width + EDGE;
        int bottom = y + height + EDGE;
        graphics.fill(left, top, right, bottom, PANEL_COLOR);
        graphics.fill(left, top, right, top + 1, LIGHT_COLOR);
        graphics.fill(right - 1, top, right, bottom, DARK_COLOR);
        graphics.fill(left, bottom - 1, right, bottom, DARK_COLOR);

        graphics.fill(x, y, x + width, y + height - 1, BORDER_COLOR);
        graphics.fill(x + 1, y + 2, x + width - 1, y + height - 2, TRACK_COLOR);

        int thumbHeight = thumbHeight(maxScroll);
        int thumbY = y + Math.round((float) Math.min(scrollOffset, maxScroll) / maxScroll * (height - thumbHeight));

        int verticalInset = 2;
        int thumbTop = thumbY + verticalInset;
        int thumbBottom = thumbY + thumbHeight - verticalInset;

        graphics.fill(x + 2, thumbTop, x + width - 2, thumbBottom, THUMB_COLOR);
        graphics.fill(x + 2, thumbTop, x + 3, thumbBottom, THUMB_COLOR_HIGHLIGHT);
    }

    // Input
    boolean mouseDragged(double mouseY, int button) {
        if (button != 0 || !dragging) return false;
        scrollFromMouse(mouseY);
        return true;
    }

    boolean mouseScrolled(double delta) {
        int row = delta < 0 ? target / rowHeight + 1 : (target + rowHeight - 1) / rowHeight - 1;
        target = clamp(row * rowHeight);
        return true;
    }

    boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button != 0 || !isMouseOver(mouseX, mouseY)) return false;
        dragging = true;
        scrollFromMouse(mouseY);
        return true;
    }

    boolean mouseReleased(int button) {
        if (button != 0 || !dragging) return false;
        dragging = false;
        if (SNAP_TO_ROW_ON_RELEASE) {
            target = clamp((int) Math.round(scrollOffset / (double) rowHeight) * rowHeight);
        }
        return true;
    }

    boolean isOverTab(double mouseX, double mouseY) {
        return isActive() && mouseX >= x - EDGE - 1 && mouseX < x + width + EDGE &&
                mouseY >= y - EDGE && mouseY < y + height + EDGE;
    }

    private boolean isMouseOver(double mouseX, double mouseY) {
        return isActive() && mouseX >= x && mouseX < x + width && mouseY >= y && mouseY < y + height;
    }

    private void scrollFromMouse(double mouseY) {
        int maxScroll = maxScrollSupplier.getAsInt();
        if (maxScroll == 0) return;
        int thumbHeight = thumbHeight(maxScroll);
        double ratio = (mouseY - y - thumbHeight / 2.0) / (height - thumbHeight);
        int offset = clamp((int) Math.round(ratio * maxScroll));
        target = offset;
        position = offset;
        moveTo(offset);
    }

    private void moveTo(int scrollOffset) {
        int clamped = clamp(scrollOffset);
        if (clamped == this.scrollOffset) return;
        this.scrollOffset = clamped;
        scrollListener.accept(clamped);
    }

    private int clamp(int scrollOffset) {
        return Math.max(0, Math.min(maxScrollSupplier.getAsInt(), scrollOffset));
    }

    private int thumbHeight(int maxScroll) {
        return Math.max(12, height * viewSize / (maxScroll + viewSize));
    }
}
