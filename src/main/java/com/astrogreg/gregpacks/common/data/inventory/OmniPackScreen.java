package com.astrogreg.gregpacks.common.data.inventory;

import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.StonecutterRecipe;
import net.minecraft.world.level.material.Fluid;
import net.minecraftforge.client.extensions.common.IClientFluidTypeExtensions;
import net.minecraftforge.fml.ModList;

import com.astrogreg.gregpacks.GregPacks;
import com.astrogreg.gregpacks.client.config.GregPacksClientConfig;
import com.astrogreg.gregpacks.common.data.config.GregPacksConfig;
import com.astrogreg.gregpacks.common.data.config.helpers.ChargingConfigHelper;
import com.astrogreg.gregpacks.common.data.config.helpers.FeedingConfigHelper;
import com.astrogreg.gregpacks.common.data.config.helpers.MagnetConfigHelper;
import com.astrogreg.gregpacks.common.data.config.helpers.ToolbeltConfigHelper;
import com.astrogreg.gregpacks.common.data.config.helpers.VoidConfigHelper;
import com.astrogreg.gregpacks.common.data.util.helpers.ToolbeltHelper;
import com.astrogreg.gregpacks.integration.SearchFocus;
import com.astrogreg.gregpacks.network.CPacketFluidInteract;
import com.astrogreg.gregpacks.network.GregPacksNetwork;
import com.astrogreg.gregpacks.network.config.*;
import com.astrogreg.gregpacks.network.inventory.CPacketSlotLock;
import com.astrogreg.gregpacks.network.inventory.CPacketSortPack;
import com.astrogreg.gregpacks.network.stonecutter.CPacketStoneCutter;
import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import org.jetbrains.annotations.NotNull;

import java.io.IOException;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@SuppressWarnings("all")
public class OmniPackScreen extends AbstractContainerScreen<OmniPackMenu> {

    private static final int C_BG = 0xFFC6C6C6;
    private static final int C_DARK = 0xFF555555;
    private static final int C_LIGHT = 0xFFFFFFFF;
    private static final int C_SLOT = 0xFF8B8B8B;
    private static final int C_SLOT_DARK = 0xFF373737;
    private static final int C_TEXT = 0xFF404040;
    private static final int C_BAR = 0xFF373737;
    private static final int C_FLUID = 0xFF0099FF;
    private static final int C_EU = 0xFFEEE600;

    // Layout
    private static final int PAD = PackGridLayout.PAD;
    private static final int SLOT_S = PackGridLayout.SLOT_SIZE;
    private static final int GRID_TOP = PackGridLayout.GRID_TOP;

    private static final int BAR_GAP = 3;

    // Tanks
    private static final int TANK_W = 12;
    private static final int TANK_H = 56;
    private static final int TANK_PAD = 3;
    private static final int TANK_SEP = 3;
    private static final int TANK_MODULE_W = TANK_PAD * 2 + TANK_W * 2 + TANK_SEP;
    private static final int TANK_MODULE_H = TANK_PAD * 2 + TANK_H;

    // Rail buttons
    private static final int BTN = 20;
    private static final int BTN_GAP = 2;
    private static final int ICON = 16;

    // Panels
    private static final int UP_COLS = 2;
    private static final int UP_PAD = 6;
    private static final int ARROW_GAP = 24;
    private static final int POPUP_GAP = 4;
    private static final int CRAFT_W = UP_PAD + 3 * SLOT_S + ARROW_GAP + SLOT_S + UP_PAD;
    private static final int CRAFT_TOGGLE_Y = UP_PAD + 3 * SLOT_S + 4;
    private static final int CRAFT_TOGGLE_H = 12;
    private static final int CRAFT_TOGGLE_W = 40;
    private static final int CRAFT_H = CRAFT_TOGGLE_Y + CRAFT_TOGGLE_H + UP_PAD;
    private static final int CHARGE_COLS = 9;
    private static final int CHARGE_PANEL_W = 100;
    private static final int CHARGE_HEADER_H = 28;
    private static final int CHARGE_BELT_ROW_H = 16;
    private static final ResourceLocation CHARGER_OVERLAY = new ResourceLocation("gtceu",
            "textures/gui/overlay/charger_slot_overlay.png");
    private static final int JETPACK_PANEL_W = 90;
    private static final int JETPACK_PANEL_H = 44;
    private static final int MAGNET_PANEL_W = 100;
    private static final int MAGNET_PANEL_H = 120;
    private static final int MAGNET_GRID_Y = 60;
    private static final int MAGNET_BTN_H = 12;
    private static final int FILTER_BTN_W = 40;
    private static final int MODE_BTN_W = 52;
    private static final int VOID_MIN_W = 100;
    private static final int VOID_MAX_COLS = 9;
    private static final int VOID_HEADER_1 = 22;
    private static final int VOID_HEADER_2 = 40;
    private static final int VOID_BTN_W = 40;
    private static final int VOID_MODE_W = 52;
    private static final int VOID_RULE_MIN_W = 130;
    private static final int VOID_RULES_GAP = 4;
    private static final int VOID_RULE_LABEL_H = 12;
    private static final int VOID_RULE_H = 14;
    private static final int VOID_RULE_BOX_H = 12;
    private static final int VOID_RULES_VISIBLE = 4;
    private static final int SCROLL_W = 6;
    private static final int SCROLL_GAP = 2;
    private static final int C_RULE_OK = 0xFFE0E0E0;
    private static final int C_RULE_BAD = 0xFFFF5555;
    private static final int TB_COLS = 4;
    private static final int TB_PANEL_W = 126;
    private static final int TB_HEADER_H = 22;
    private static final int TB_ROW_H = 14;
    private static final int TB_BTN_W = 36;
    private static final int SORT_BTN_W = 22;
    private static final int SORT_BTN_ID = 15;
    private static final int FEEDING_PANEL_W = 90;
    private static final int FEEDING_PANEL_H = UP_PAD * 2 + SLOT_S;
    private static final int STONE_COLS = 4;
    private static final int STONE_ROWS = 3;
    private static final int STONE_CELL = 18;
    private static final int STONE_GAP = 6;
    private static final int STONE_SCROLL_W = 8;
    private static final int STONE_GRID_W = STONE_COLS * STONE_CELL;
    private static final int STONE_GRID_H = STONE_ROWS * STONE_CELL;
    private static final int STONE_TOGGLE_Y = UP_PAD + STONE_GRID_H + 4;
    private static final int STONE_PANEL_W = UP_PAD + SLOT_S + STONE_GAP + STONE_GRID_W + 2 + STONE_SCROLL_W +
            STONE_GAP + SLOT_S + UP_PAD;
    private static final int STONE_PANEL_H = STONE_TOGGLE_Y + CRAFT_TOGGLE_H + UP_PAD;

    private enum Panel {

        UPGRADES("upgrades", "container.gregpacks.tab.upgrades"),
        CRAFTING("crafting", "container.gregpacks.tab.crafting"),
        CHARGING("charging", "container.gregpacks.tab.charging"),
        JETPACK("jetpack", "container.gregpacks.tab.jetpack"),
        MAGNET("magnet", "container.gregpacks.tab.magnet"),
        VOID("voiding", "container.gregpacks.tab.voiding"),
        TOOLBELT("toolbelt", "container.gregpacks.tab.toolbelt"),
        FEEDING("feeding", "container.gregpacks.tab.feeding"),
        STONECUTTING("stonecutting", "container.gregpacks.tab.stonecutting");

        final ResourceLocation icon;
        final String langKey;

        Panel(String name, String langKey) {
            this.icon = new ResourceLocation(GregPacks.MOD_ID, "textures/gui/icons/" + name + ".png");
            this.langKey = langKey;
        }
    }

    // State
    private static Panel lastSelected = null;

    private Panel selected = lastSelected;
    private Panel laidOut = null;
    private int lastFlags = -1;
    private int lastVoidKey = -1;
    private boolean flipped;
    // the open key closes the pack again, but only once it has been released after opening
    private boolean closeKeyArmed;
    private boolean railLeft;
    private int railX;
    private int panelX, panelY, panelW, panelH;
    private final Map<Panel, Boolean> iconPresent = new EnumMap<>(Panel.class);
    private final Map<Panel, Button> railButtons = new EnumMap<>(Panel.class);

    private final List<EditBox> ruleBoxes = new ArrayList<>();
    private boolean suppressRuleSend = false;
    private int ruleScroll = 0;
    private boolean draggingRules = false;

    private int pressedButton = -1;
    private long pressedUntil = 0;

    // Slot locking, lock mode is a toggle that resets whenever the pack is opened
    private boolean lockMode;
    private boolean lockIconPresent;
    private int lockIconW = LOCK_ICON_DRAW;
    private int lockIconH = LOCK_ICON_DRAW;
    private final Map<Integer, ItemStack> ghostStacks = new HashMap<>();
    private int ghostVersion = -1;

    private PackGridLayout grid;
    private int packGridBottom;
    private int invTop;
    private int hotbarTop;
    private final OmniPackScrollbar scrollbar;
    private int scrollPx = 0;
    private int[] partialSlots;
    private int[] partialY;
    private int partialCount = 0;
    private List<Rect2i> exclusionCache = null;
    private int stoneScroll = 0;
    private boolean draggingStoneScroll = false;

    public OmniPackScreen(OmniPackMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
        scrollbar = new OmniPackScrollbar(0, SLOT_S, () -> grid.maxScroll(), px -> {
            scrollPx = px;
            applyMainLayout();
        });
    }

    private void layoutInventory(int panelSpace) {
        boolean adaptive = GregPacksClientConfig.ADAPTIVE_LAYOUT.get();
        int tankSpace = hasTanks() ? BAR_GAP + TANK_MODULE_W : 0;
        int available = width - 2 * PAD - panelSpace - 4;
        grid = PackGridLayout.fit(menu.getPackSlots(), available, height, tankSpace,
                OmniPackScrollbar.TAB_W, adaptive, GregPacksClientConfig.PACK_ROWS.get(),
                ModList.get().isLoaded("emi"));
        // At most the first and last rows can be partially visible.
        partialSlots = new int[grid.columns() * 2];
        partialY = new int[partialSlots.length];
        imageWidth = PAD + grid.columns() * SLOT_S + PAD;
        packGridBottom = GRID_TOP + grid.visibleRows() * SLOT_S;
        invTop = packGridBottom + grid.labelHeight();
        hotbarTop = invTop + 3 * SLOT_S + 4;
        imageHeight = hotbarTop + SLOT_S + PAD;
        topPos = grid.top();
        leftPos = (width - imageWidth) / 2;
        int tab = scrollbar.isActive() ? OmniPackScrollbar.TAB_W : 0;
        if (adaptive) {
            // Reserve the widest installed panel even while closed so toggling tabs never moves slots.
            int minLeft = (flipped ? tankSpace : panelSpace) + 2;
            int maxLeft = width - imageWidth - tab - (flipped ? panelSpace : tankSpace) - 2;
            leftPos = Math.max(0, Math.min(Math.max(minLeft, leftPos), maxLeft));
        }

        scrollbar.setViewSize(grid.visibleRows() * SLOT_S);
        scrollbar.setBounds(leftPos + imageWidth + OmniPackScrollbar.EDGE, topPos + GRID_TOP,
                OmniPackScrollbar.TRACK_W, grid.visibleRows() * SLOT_S);
        scrollbar.setScrollOffset(scrollbar.getTargetOffset());
        scrollPx = scrollbar.getScrollOffset();
        applyMainLayout();
    }

    @Override
    protected void init() {
        super.init();
        flipped = GregPacksClientConfig.FLIP_SIDES.get();
        InputConstants.Key openKey = OmniPackKeybind.OPEN_PACK.getKey();
        closeKeyArmed = openKey.getType() != InputConstants.Type.KEYSYM ||
                !InputConstants.isKeyDown(minecraft.getWindow().getWindow(), openKey.getValue());

        for (Panel p : Panel.values()) {
            iconPresent.put(p, Minecraft.getInstance().getResourceManager().getResource(p.icon).isPresent());
        }
        loadLockIcon();

        railButtons.clear();
        for (Panel p : Panel.values()) {
            Button b = Button.builder(Component.empty(), btn -> onRailPressed(p))
                    .bounds(railX, topPos, BTN, BTN)
                    .tooltip(Tooltip.create(Component.translatable(p.langKey)))
                    .build();
            railButtons.put(p, addRenderableWidget(b));
        }

        ruleBoxes.clear();
        for (int i = 0; i < VoidConfigHelper.MAX_RULES; i++) {
            final int index = i;
            EditBox box = new EditBox(font, 0, 0, 100, VOID_RULE_BOX_H, Component.empty());
            box.setMaxLength(VoidConfigHelper.MAX_RULE_LENGTH);
            box.setHint(Component.translatable("container.gregpacks.void.rules.hint")
                    .withStyle(ChatFormatting.DARK_GRAY));
            box.setResponder(text -> onRuleEdited(index, text));
            box.setVisible(false);
            box.visible = false;
            ruleBoxes.add(addWidget(box));
        }

        laidOut = null;
        lastFlags = -1;
        lastVoidKey = -1;
        refreshPanel();
    }

    private void updateLayout() {
        int widest = 0;
        for (Panel p : visiblePanels()) widest = Math.max(widest, panelSize(p)[0]);
        int needed = POPUP_GAP + BTN + POPUP_GAP + widest;
        layoutInventory(needed);
        if (flipped) {
            // rail goes right of the scrollbar tab, or left of the tanks when there is no room
            int right = leftPos + imageWidth + (scrollbar.isActive() ? OmniPackScrollbar.TAB_W : 0);
            railLeft = right + needed > width - 2;
            railX = railLeft ? (hasTanks() ? tankX() : leftPos - BAR_GAP) - POPUP_GAP - BTN : right + POPUP_GAP;
        } else {
            railLeft = leftPos - needed >= 2;
            railX = railLeft ? leftPos - POPUP_GAP - BTN :
                    (hasTanks() ? tankX() + TANK_MODULE_W : tankX()) + POPUP_GAP;
        }
    }

    private void onRailPressed(Panel p) {
        selected = (laidOut == p) ? null : p;
        lastSelected = selected;
        refreshPanel();
    }

    private void positionRailButtons() {
        int row = 0;
        for (Panel p : Panel.values()) {
            Button b = railButtons.get(p);
            if (b == null) continue;
            boolean show = isAvailable(p);
            b.visible = show;
            if (show) b.setPosition(railX, btnY(row++));
        }
    }

    // Panel state
    private boolean isAvailable(Panel p) {
        return switch (p) {
            case UPGRADES -> true;
            case CRAFTING -> menu.hasCrafting();
            case CHARGING -> menu.hasCharging();
            case JETPACK -> menu.hasJetpack2();
            case MAGNET -> menu.hasMagnet2();
            case VOID -> menu.hasVoid();
            case TOOLBELT -> menu.hasToolbelt();
            case FEEDING -> hasFeedingModule();
            case STONECUTTING -> menu.hasStoneCutter();
        };
    }

    private Panel effectivePanel() {
        return selected != null && isAvailable(selected) ? selected : null;
    }

    private List<Panel> visiblePanels() {
        List<Panel> list = new ArrayList<>();
        for (Panel p : Panel.values()) {
            if (isAvailable(p)) list.add(p);
        }
        return list;
    }

    private void refreshPanel() {
        Panel eff = effectivePanel();
        int flags = (menu.hasCrafting() ? 1 : 0) | (menu.hasJetpack2() ? 2 : 0) | (menu.hasMagnet2() ? 4 : 0) |
                (menu.hasCharging() ? 8 : 0) | (menu.hasVoid() ? 16 : 0) | (menu.hasToolbelt() ? 32 : 0) |
                (hasFeedingModule() ? 64 : 0) | (menu.hasStoneCutter() ? 128 : 0) | (hasTanks() ? 256 : 0) |
                (beltButtonVisible() ? 512 : 0);
        // the void grid and rule counts arrive from the server a moment after the menu opens
        int voidKey = (menu.getVoidSlots() * 32 + menu.getVoidRules()) * 2 + (menu.hasVoid2() ? 1 : 0) +
                menu.getMagnetRules() * 100_000;
        if (eff == laidOut && flags == lastFlags && voidKey == lastVoidKey) return;
        if (flags != lastFlags || voidKey != lastVoidKey) updateLayout();
        laidOut = eff;
        lastFlags = flags;
        lastVoidKey = voidKey;
        positionRailButtons();
        layoutPanel(eff);
        exclusionCache = null;
    }

    private int[] panelSize(Panel p) {
        return switch (p) {
            case UPGRADES -> {
                int rows = (int) Math.ceil(menu.getMaxUpgrades() / (double) UP_COLS);
                yield new int[] { UP_PAD * 2 + UP_COLS * SLOT_S, UP_PAD * 2 + rows * SLOT_S };
            }
            case CRAFTING -> new int[] { CRAFT_W, CRAFT_H };
            case CHARGING -> new int[] { Math.max(CHARGE_PANEL_W, UP_PAD * 2 + menu.getChargingSlots() * SLOT_S),
                    CHARGE_HEADER_H + chargeRows() * SLOT_S + (beltButtonVisible() ? CHARGE_BELT_ROW_H : 0) + UP_PAD };
            case JETPACK -> new int[] { JETPACK_PANEL_W, JETPACK_PANEL_H };
            case MAGNET -> {
                int w = MAGNET_PANEL_W, h = MAGNET_PANEL_H;
                int n = Math.min(menu.getMagnetRules(), VoidConfigHelper.MAX_RULES);
                if (menu.hasMagnet2() && n > 0) {
                    w = Math.max(w, VOID_RULE_MIN_W);
                    h += VOID_RULES_GAP + VOID_RULE_LABEL_H + Math.min(n, VOID_RULES_VISIBLE) * VOID_RULE_H;
                }
                yield new int[] { w, h };
            }
            case VOID -> {
                int w = Math.max(VOID_MIN_W, UP_PAD * 2 + voidCols() * SLOT_S);
                int h = voidHeader() + voidRows() * SLOT_S + UP_PAD;
                if (voidRuleCount() > 0) {
                    w = Math.max(w, VOID_RULE_MIN_W);
                    // only the visible window counts, the rest scrolls
                    h += VOID_RULES_GAP + VOID_RULE_LABEL_H + voidVisibleRules() * VOID_RULE_H;
                }
                yield new int[] { w, h };
            }
            case TOOLBELT -> new int[] { TB_PANEL_W,
                    tbHeaderH() + (ToolbeltHelper.SLOTS / TB_COLS) * SLOT_S + UP_PAD };
            case FEEDING -> new int[] { FEEDING_PANEL_W, FEEDING_PANEL_H };
            case STONECUTTING -> new int[] { STONE_PANEL_W, STONE_PANEL_H };
        };
    }

    private void layoutPanel(Panel p) {
        hideUpSlots();
        hideCraftSlots();
        hideChargeSlots();
        hideToolbeltSlots();
        hideStoneCutterSlots();
        hideRuleBoxes();
        if (p == null) return;

        int[] size = panelSize(p);
        panelW = size[0];
        panelH = size[1];
        panelY = topPos;
        panelX = railLeft ? railX - POPUP_GAP - panelW : railX + BTN + POPUP_GAP;

        switch (p) {
            case UPGRADES -> placeUpgradeSlots();
            case CRAFTING -> placeCraftSlots();
            case CHARGING -> placeChargeSlots();
            case VOID, MAGNET -> placeRuleBoxes();
            case JETPACK -> {}
            case TOOLBELT -> placeToolbeltSlots();
            case FEEDING -> {}
            case STONECUTTING -> placeStoneCutterSlots();
        }
    }

    private void placeUpgradeSlots() {
        int uStart = menu.getPackSlots(), uEnd = uStart + menu.getMaxUpgrades();
        for (int i = uStart; i < uEnd; i++) {
            int idx = i - uStart;
            menu.getHideableSlot(i).moveTo(
                    panelX - leftPos + UP_PAD + (idx % UP_COLS) * SLOT_S,
                    panelY - topPos + UP_PAD + (idx / UP_COLS) * SLOT_S);
            menu.getHideableSlot(i).show();
        }
    }

    private void placeCraftSlots() {
        int gridStart = menu.getCraftingGridStart();
        if (gridStart < 0) return;
        for (int i = 0; i < 9; i++) {
            int col = i % 3, row = i / 3;
            menu.getHideableSlot(gridStart + i).moveTo(
                    panelX - leftPos + UP_PAD + col * SLOT_S,
                    panelY - topPos + UP_PAD + row * SLOT_S);
            menu.getHideableSlot(gridStart + i).show();
        }

        HideableResultSlot result = menu.getCraftingResultSlotObj();
        if (result != null) {
            result.moveTo(
                    panelX - leftPos + UP_PAD + 3 * SLOT_S + ARROW_GAP,
                    panelY - topPos + UP_PAD + SLOT_S);
            result.show();
        }
    }

    private int chargeRows() {
        return Math.max(1, (int) Math.ceil(menu.getChargingSlots() / (double) CHARGE_COLS));
    }

    private int chargeGridX() {
        int cols = Math.max(1, Math.min(menu.getChargingSlots(), CHARGE_COLS));
        return panelX + (panelW - cols * SLOT_S) / 2;
    }

    private void placeChargeSlots() {
        int start = menu.getChargingSlotStart();
        if (start < 0) return;
        for (int i = 0; i < menu.getChargingSlots(); i++) {
            HideableSlot s = menu.getHideableSlot(start + i);
            s.moveTo(chargeGridX() - leftPos + (i % CHARGE_COLS) * SLOT_S,
                    panelY - topPos + CHARGE_HEADER_H + (i / CHARGE_COLS) * SLOT_S);
            s.show();
        }
    }

    private void hideChargeSlots() {
        int start = menu.getChargingSlotStart();
        if (start < 0) return;
        for (int i = 0; i < menu.getChargingSlots(); i++) menu.getHideableSlot(start + i).hide();
    }

    private int toolbeltGridX() {
        return panelX + (panelW - TB_COLS * SLOT_S) / 2;
    }

    private void placeToolbeltSlots() {
        int start = menu.getToolbeltSlotStart();
        if (start < 0) return;
        for (int i = 0; i < ToolbeltHelper.SLOTS; i++) {
            HideableSlot s = menu.getHideableSlot(start + i);
            s.moveTo(toolbeltGridX() - leftPos + (i % TB_COLS) * SLOT_S,
                    panelY - topPos + tbHeaderH() + (i / TB_COLS) * SLOT_S);
            s.show();
        }
    }

    private void hideToolbeltSlots() {
        int start = menu.getToolbeltSlotStart();
        if (start < 0) return;
        for (int i = 0; i < ToolbeltHelper.SLOTS; i++) menu.getHideableSlot(start + i).hide();
    }

    // Stone cutter panel
    private int stoneGridX() {
        return panelX + UP_PAD + SLOT_S + STONE_GAP;
    }

    private int stoneGridY() {
        return panelY + UP_PAD;
    }

    private int stoneScrollX() {
        return stoneGridX() + STONE_GRID_W + 2;
    }

    private int stoneMaxScroll() {
        int rows = (int) Math.ceil(menu.getStoneCutterRecipes().size() / (double) STONE_COLS);
        return Math.max(0, rows - STONE_ROWS);
    }

    private void setStoneScroll(int value) {
        stoneScroll = Math.max(0, Math.min(stoneMaxScroll(), value));
    }

    private int stoneCellAt(double mx, double my) {
        if (!inRect(mx, my, stoneGridX(), stoneGridY(), STONE_GRID_W, STONE_GRID_H)) return -1;
        int col = ((int) mx - stoneGridX()) / STONE_CELL;
        int row = ((int) my - stoneGridY()) / STONE_CELL;
        int index = (stoneScroll + row) * STONE_COLS + col;
        return index < menu.getStoneCutterRecipes().size() ? index : -1;
    }

    private void placeStoneCutterSlots() {
        int in = menu.getStoneCutterInputSlot(), out = menu.getStoneCutterResultSlot();
        if (in < 0 || out < 0) return;
        int midY = panelY - topPos + UP_PAD + (STONE_GRID_H - SLOT_S) / 2;

        HideableSlot input = menu.getHideableSlot(in);
        input.moveTo(panelX - leftPos + UP_PAD, midY);
        input.show();

        HideableSlot result = menu.getHideableSlot(out);
        result.moveTo(panelX - leftPos + STONE_PANEL_W - UP_PAD - SLOT_S, midY);
        result.show();
    }

    private void hideStoneCutterSlots() {
        int in = menu.getStoneCutterInputSlot(), out = menu.getStoneCutterResultSlot();
        if (in >= 0) menu.getHideableSlot(in).hide();
        if (out >= 0) menu.getHideableSlot(out).hide();
    }

    private void renderStoneCutterPanel(GuiGraphics g, int mx, int my) {
        setStoneScroll(stoneScroll);

        int[] slotIndexes = { menu.getStoneCutterInputSlot(), menu.getStoneCutterResultSlot() };
        for (int slotIndex : slotIndexes) {
            if (slotIndex < 0) continue;
            HideableSlot s = menu.getHideableSlot(slotIndex);
            if (s.isVisible()) slotInset(g, leftPos + s.x - 1, topPos + s.y - 1);
        }

        List<StonecutterRecipe> recipes = menu.getStoneCutterRecipes();
        int selected = menu.getSelectedStoneRecipe();
        int hovered = stoneCellAt(mx, my);
        int gx = stoneGridX(), gy = stoneGridY();

        for (int row = 0; row < STONE_ROWS; row++) {
            for (int col = 0; col < STONE_COLS; col++) {
                int index = (stoneScroll + row) * STONE_COLS + col;
                int cx = gx + col * STONE_CELL, cy = gy + row * STONE_CELL;
                slotInset(g, cx, cy);
                if (index >= recipes.size()) continue;

                if (index == selected) {
                    g.fill(cx, cy, cx + STONE_CELL, cy + 1, C_EU);
                    g.fill(cx, cy + STONE_CELL - 1, cx + STONE_CELL, cy + STONE_CELL, C_EU);
                    g.fill(cx, cy, cx + 1, cy + STONE_CELL, C_EU);
                    g.fill(cx + STONE_CELL - 1, cy, cx + STONE_CELL, cy + STONE_CELL, C_EU);
                }
                g.renderItem(recipes.get(index).getResultItem(minecraft.level.registryAccess()), cx + 1, cy + 1);
                if (index == hovered) g.fill(cx + 1, cy + 1, cx + STONE_CELL - 1, cy + STONE_CELL - 1, 0x80FFFFFF);
            }
        }

        int sx = stoneScrollX();
        g.fill(sx, gy, sx + STONE_SCROLL_W, gy + STONE_GRID_H, C_SLOT);
        sunken(g, sx, gy, STONE_SCROLL_W, STONE_GRID_H);
        int max = stoneMaxScroll();
        int thumbH = 15;
        int thumbY = max == 0 ? 0 : Math.round((float) stoneScroll / max * (STONE_GRID_H - 2 - thumbH));
        g.fill(sx + 1, gy + 1 + thumbY, sx + STONE_SCROLL_W - 1, gy + 1 + thumbY + thumbH,
                max > 0 ? 0xFFD8D8D8 : 0xFF6E6E6E);

        // Replace toggle
        boolean replace = menu.isStoneReplace();
        g.drawString(font, "Replace:", panelX + UP_PAD, panelY + STONE_TOGGLE_Y + 2, C_TEXT, false);
        renderWideButton(g, stoneToggleX(), panelY + STONE_TOGGLE_Y, CRAFT_TOGGLE_W, replace ? "On" : "Off",
                replace ? 0xFF1E7A1E : C_TEXT, 12);
    }

    private int stoneToggleX() {
        return panelX + panelW - UP_PAD - CRAFT_TOGGLE_W;
    }

    private void renderStoneCutterTooltip(GuiGraphics g, int mx, int my) {
        if (laidOut != Panel.STONECUTTING) return;
        if (inRect(mx, my, panelX + UP_PAD, panelY + STONE_TOGGLE_Y, panelW - UP_PAD * 2, CRAFT_TOGGLE_H)) {
            g.renderTooltip(font, List.of(
                    Component.literal("Replace Items"),
                    Component.literal("\u00a77When the input stack runs out, it is refilled"),
                    Component.literal("\u00a77with the same item from the pack's item slots.")),
                    Optional.empty(), mx, my);
            return;
        }
        int index = stoneCellAt(mx, my);
        if (index < 0) return;
        g.renderTooltip(font,
                menu.getStoneCutterRecipes().get(index).getResultItem(minecraft.level.registryAccess()), mx, my);
    }

    private boolean handleStoneCutterClick(double mx, double my) {
        if (inRect(mx, my, stoneToggleX(), panelY + STONE_TOGGLE_Y, CRAFT_TOGGLE_W, CRAFT_TOGGLE_H)) {
            if (minecraft != null && minecraft.gameMode != null) {
                minecraft.gameMode.handleInventoryButtonClick(menu.containerId,
                        OmniPackMenu.BUTTON_TOGGLE_STONE_REPLACE);
            }
            pressedButton = 12;
            pressedUntil = System.currentTimeMillis() + 100;
            return true;
        }
        int index = stoneCellAt(mx, my);
        if (index >= 0) {
            if (menu.selectStoneRecipe(index)) {
                minecraft.getSoundManager()
                        .play(SimpleSoundInstance.forUI(SoundEvents.UI_STONECUTTER_SELECT_RECIPE, 1.0F));
                GregPacksNetwork.CHANNEL.sendToServer(new CPacketStoneCutter(index));
            }
            return true;
        }
        if (stoneMaxScroll() > 0 && inRect(mx, my, stoneScrollX(), stoneGridY(), STONE_SCROLL_W, STONE_GRID_H)) {
            draggingStoneScroll = true;
            dragStoneScroll(my);
            return true;
        }
        return false;
    }

    private void dragStoneScroll(double my) {
        int max = stoneMaxScroll();
        if (max == 0) return;
        double ratio = (my - stoneGridY() - 8) / (STONE_GRID_H - 15);
        setStoneScroll((int) Math.round(ratio * max));
    }

    private void hideUpSlots() {
        int uStart = menu.getPackSlots(), uEnd = uStart + menu.getMaxUpgrades();
        for (int i = uStart; i < uEnd; i++) menu.getHideableSlot(i).hide();
    }

    private void hideCraftSlots() {
        if (!menu.hasCrafting()) return;
        int gridStart = menu.getCraftingGridStart();
        if (gridStart < 0) return;
        for (int i = gridStart; i < gridStart + 9; i++) menu.getHideableSlot(i).hide();
        HideableResultSlot result = menu.getCraftingResultSlotObj();
        if (result != null) result.hide();
    }

    private int voidCols() {
        int n = Math.max(1, menu.getVoidSlots());
        return Math.min(VOID_MAX_COLS, (int) Math.ceil(Math.sqrt(n)));
    }

    private int voidRows() {
        int n = Math.max(1, menu.getVoidSlots());
        return (int) Math.ceil(n / (double) voidCols());
    }

    private int voidHeader() {
        return menu.hasVoid2() ? VOID_HEADER_2 : VOID_HEADER_1;
    }

    private int voidGridX() {
        return panelX + (panelW - voidCols() * SLOT_S) / 2;
    }

    private int voidGridY() {
        return panelY + voidHeader();
    }

    // Total number of rule lines the module has
    private int voidRuleCount() {
        int cap = ruleBoxes.isEmpty() ? VoidConfigHelper.MAX_RULES : ruleBoxes.size();
        if (laidOut == Panel.MAGNET) return menu.hasMagnet2() ? Math.min(menu.getMagnetRules(), cap) : 0;
        return menu.hasVoid2() ? Math.min(menu.getVoidRules(), cap) : 0;
    }

    private boolean isRulePanel() {
        return laidOut == Panel.VOID || laidOut == Panel.MAGNET;
    }

    // Number of rule lines shown at once
    private int voidVisibleRules() {
        return Math.min(voidRuleCount(), VOID_RULES_VISIBLE);
    }

    private boolean voidNeedsScroll() {
        return voidRuleCount() > VOID_RULES_VISIBLE;
    }

    private int voidMaxScroll() {
        return Math.max(0, voidRuleCount() - VOID_RULES_VISIBLE);
    }

    private int voidRulesY() {
        if (laidOut == Panel.MAGNET) return ghostY() + 3 * SLOT_S + VOID_RULES_GAP;
        return voidGridY() + voidRows() * SLOT_S + VOID_RULES_GAP;
    }

    private int voidListY() {
        return voidRulesY() + VOID_RULE_LABEL_H;
    }

    private int voidScrollX() {
        return panelX + panelW - UP_PAD - SCROLL_W;
    }

    private int voidScrollH() {
        return voidVisibleRules() * VOID_RULE_H - 2;
    }

    private int voidHandleH() {
        int count = Math.max(1, voidRuleCount());
        return Math.max(10, voidScrollH() * voidVisibleRules() / count);
    }

    private int voidHandleY() {
        int max = voidMaxScroll();
        if (max <= 0) return voidListY();
        return voidListY() + (voidScrollH() - voidHandleH()) * ruleScroll / max;
    }

    private boolean inScrollTrack(double mx, double my) {
        return voidNeedsScroll() && inRect(mx, my, voidScrollX(), voidListY(), SCROLL_W, voidScrollH());
    }

    private boolean inRuleArea(double mx, double my) {
        int n = voidRuleCount();
        return n > 0 && inRect(mx, my, panelX + UP_PAD, voidRulesY(), panelW - UP_PAD * 2,
                VOID_RULE_LABEL_H + voidVisibleRules() * VOID_RULE_H);
    }

    private int voidSlotAt(double mx, double my) {
        int cols = voidCols();
        for (int i = 0; i < menu.getVoidSlots(); i++) {
            int x = voidGridX() + (i % cols) * SLOT_S;
            int y = voidGridY() + (i / cols) * SLOT_S;
            if (inRect(mx, my, x, y, SLOT_S, SLOT_S)) return i;
        }
        return -1;
    }

    private void hideRuleBoxes() {
        draggingRules = false;
        for (EditBox box : ruleBoxes) {
            box.setFocused(false);
            box.setVisible(false);
            box.visible = false;
        }
    }

    private void placeRuleBoxes() {
        int n = voidRuleCount();
        if (n <= 0) return;

        ItemStack module = laidOut == Panel.MAGNET ? menu.getMagnetModule() : menu.getVoidModule();
        ruleScroll = Math.max(0, Math.min(ruleScroll, voidMaxScroll()));

        suppressRuleSend = true;
        for (int i = 0; i < n; i++) {
            EditBox box = ruleBoxes.get(i);
            box.setValue(laidOut == Panel.MAGNET ? MagnetConfigHelper.getRule(module, i) :
                    VoidConfigHelper.getRule(module, i));
            updateRuleColor(box);
        }
        suppressRuleSend = false;
        repositionRuleBoxes();
    }

    private void repositionRuleBoxes() {
        int n = voidRuleCount();
        int y0 = voidListY();
        int w = panelW - UP_PAD * 2 - (voidNeedsScroll() ? SCROLL_W + SCROLL_GAP : 0);
        for (int i = 0; i < ruleBoxes.size(); i++) {
            EditBox box = ruleBoxes.get(i);
            boolean inWindow = i < n && i >= ruleScroll && i < ruleScroll + VOID_RULES_VISIBLE;
            if (inWindow) {
                box.setX(panelX + UP_PAD);
                box.setY(y0 + (i - ruleScroll) * VOID_RULE_H);
                box.setWidth(w);
                box.setVisible(true);
                box.visible = true;
            } else {
                box.setFocused(false);
                box.setVisible(false);
                box.visible = false;
            }
        }
    }

    private void setRuleScroll(int value) {
        int clamped = Math.max(0, Math.min(value, voidMaxScroll()));
        if (clamped == ruleScroll) return;
        ruleScroll = clamped;
        repositionRuleBoxes();
    }

    private void dragScrollTo(double my) {
        int max = voidMaxScroll();
        if (max <= 0) return;
        int travel = voidScrollH() - voidHandleH();
        if (travel <= 0) return;
        double ratio = (my - voidListY() - voidHandleH() / 2.0) / travel;
        setRuleScroll((int) Math.round(ratio * max));
    }

    private void onRuleEdited(int index, String text) {
        if (suppressRuleSend) return;
        if (index >= 0 && index < ruleBoxes.size()) updateRuleColor(ruleBoxes.get(index));
        if (laidOut == Panel.MAGNET) {
            GregPacksNetwork.CHANNEL.sendToServer(new CPacketMagnetConfig(CPacketMagnetConfig.SET_RULE, index, text));
        } else {
            GregPacksNetwork.CHANNEL.sendToServer(new CPacketVoidConfig(CPacketVoidConfig.SET_RULE, index, text));
        }
    }

    private void updateRuleColor(EditBox box) {
        String text = box.getValue().trim();
        boolean ok = text.isEmpty() || VoidConfigHelper.parseRule(text).isPresent();
        box.setTextColor(ok ? C_RULE_OK : C_RULE_BAD);
    }

    private EditBox focusedRuleBox() {
        for (EditBox box : ruleBoxes) {
            if (box.visible && box.isFocused()) return box;
        }
        return null;
    }

    private void clearRuleFocus() {
        for (EditBox box : ruleBoxes) box.setFocused(false);
        this.setFocused(null);
    }

    // Render
    @Override
    public void render(@NotNull GuiGraphics g, int mx, int my, float pt) {
        scrollbar.animate();
        refreshPanel();
        renderBackground(g);
        renderPanel(g, mx, my);
        super.render(g, mx, my, pt);
        renderRailIcons(g);
        renderTanks(g, mx, my);
        renderTooltip(g, mx, my);
        renderMagnetTooltip(g, mx, my);
        renderVoidTooltip(g, mx, my);
        renderCraftTooltip(g, mx, my);
        renderChargeTooltip(g, mx, my);
        renderToolbeltTooltip(g, mx, my);
        renderFeedingTooltip(g, mx, my);
        renderStoneCutterTooltip(g, mx, my);
        renderSortTooltip(g, mx, my);
        renderLockTooltips(g, mx, my);
    }

    @Override
    protected void renderBg(GuiGraphics g, float pt, int mx, int my) {
        int x = leftPos, y = topPos;
        g.fill(x, y, x + imageWidth, y + imageHeight, C_BG);
        raised(g, x, y, imageWidth, imageHeight);

        int uStart = menu.getPackSlots(), uEnd = uStart + menu.getMaxUpgrades();
        int craftStart = menu.getCraftingGridStart();
        int craftEnd = craftStart >= 0 ? craftStart + 10 : -1;
        int chargeStart = menu.getChargingSlotStart();
        int chargeEnd = chargeStart >= 0 ? chargeStart + menu.getChargingSlots() : -1;
        int toolStart = menu.getToolbeltSlotStart();
        int toolEnd = toolStart >= 0 ? toolStart + ToolbeltHelper.SLOTS : -1;
        int stoneIn = menu.getStoneCutterInputSlot(), stoneOut = menu.getStoneCutterResultSlot();

        renderPackGridFrames(g);
        for (int i = 0; i < menu.slots.size(); i++) {
            if (i < uEnd) continue;
            if (craftStart >= 0 && i >= craftStart && i < craftEnd) continue;
            if (chargeStart >= 0 && i >= chargeStart && i < chargeEnd) continue;
            if (toolStart >= 0 && i >= toolStart && i < toolEnd) continue;
            if (i == stoneIn || i == stoneOut) continue;
            HideableSlot s = menu.getHideableSlot(i);
            if (s.isVisible()) slotInset(g, x + s.x - 1, y + s.y - 1);
        }

        renderLockGhosts(g);
        scrollbar.render(g);
        renderWideButton(g, sortBtnX(), sortBtnY(), SORT_BTN_W, sortModeLabel(sortMode()), C_TEXT, SORT_BTN_ID);
        renderLockButton(g);
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mx, int my) {
        int titleY = (GRID_TOP - font.lineHeight) / 2;
        g.drawString(font, title, PAD, titleY, C_TEXT, false);
        if (grid.labelHeight() >= font.lineHeight) {
            int invLabelY = packGridBottom + (grid.labelHeight() - font.lineHeight) / 2;
            g.drawString(font, Component.translatable("container.inventory"), playerLeft(), invLabelY, C_TEXT, false);
        }
        renderPartialPackRows(g);
        renderLockMarks(g);
    }

    // Pack grid
    private void renderPackGridFrames(GuiGraphics g) {
        int left = leftPos + PAD - 1, top = topPos + GRID_TOP - 1;
        int bottom = top + grid.visibleRows() * SLOT_S;
        g.enableScissor(left, top, left + grid.columns() * SLOT_S, bottom);
        try {
            int packSlots = menu.getPackSlots();
            int firstRow = scrollPx / SLOT_S;
            for (int row = firstRow; row <= firstRow + grid.visibleRows() && row < grid.rows(); row++) {
                int y = top + row * SLOT_S - scrollPx;
                for (int col = 0; col < grid.columns() && row * grid.columns() + col < packSlots; col++) {
                    slotInset(g, left + col * SLOT_S, y);
                }
            }

            int topRow = scrollPx / SLOT_S;
            int botRow = (scrollPx + grid.visibleRows() * SLOT_S - 1) / SLOT_S;
            for (int col = 0; col < grid.columns(); col++) {
                int x = left + col * SLOT_S;
                if (topRow * grid.columns() + col < packSlots) {
                    g.fill(x, top, x + SLOT_S - 1, top + 1, C_SLOT_DARK);
                }
                if (botRow * grid.columns() + col < packSlots) {
                    g.fill(x + 1, bottom - 1, x + SLOT_S, bottom, C_LIGHT);
                }
            }
        } finally {
            g.disableScissor();
        }
    }

    private void renderPartialPackRows(GuiGraphics g) {
        if (partialCount == 0) return;
        int left = leftPos + PAD - 1, top = topPos + GRID_TOP - 1;
        g.enableScissor(left, top, left + grid.columns() * SLOT_S, top + grid.visibleRows() * SLOT_S);
        try {
            for (int n = 0; n < partialCount; n++) {
                int i = partialSlots[n];
                ItemStack stack = menu.getHideableSlot(i).getItem();
                if (stack.isEmpty()) continue;
                int x = PAD + (i % grid.columns()) * SLOT_S, y = partialY[n];
                g.pose().pushPose();
                g.pose().translate(0.0F, 0.0F, 100.0F);
                g.renderItem(stack, x, y, x + y * imageWidth);
                g.renderItemDecorations(font, stack, x, y);
                g.pose().popPose();
            }
        } finally {
            g.disableScissor();
        }
    }

    // Rail
    private int btnY(int index) {
        return topPos + index * (BTN + BTN_GAP);
    }

    private void renderRailIcons(GuiGraphics g) {
        for (Panel p : Panel.values()) {
            Button b = railButtons.get(p);
            if (b == null || !b.visible) continue;

            boolean active = p == laidOut;
            if (active) g.fill(b.getX() + 2, b.getY() + 2, b.getX() + BTN - 2, b.getY() + BTN - 2, 0x50000000);

            int ix = b.getX() + (BTN - ICON) / 2;
            int iy = b.getY() + (BTN - ICON) / 2;

            g.blit(p.icon, ix, iy, 0, 0, ICON, ICON, ICON, ICON);

        }
    }

    // Panels
    private void renderPanel(GuiGraphics g, int mx, int my) {
        if (laidOut == null) return;
        g.fill(panelX, panelY, panelX + panelW, panelY + panelH, C_BG);
        raised(g, panelX, panelY, panelW, panelH);

        switch (laidOut) {
            case UPGRADES -> renderUpgradesPanel(g);
            case CRAFTING -> renderCraftPanel(g);
            case CHARGING -> renderChargePanel(g);
            case JETPACK -> renderJetpackPanel(g);
            case MAGNET -> renderMagnetPanel(g, mx, my);
            case VOID -> renderVoidPanel(g, mx, my);
            case TOOLBELT -> renderToolbeltPanel(g);
            case FEEDING -> renderFeedingPanel(g, mx, my);
            case STONECUTTING -> renderStoneCutterPanel(g, mx, my);
        }
    }

    private void renderUpgradesPanel(GuiGraphics g) {
        int uStart = menu.getPackSlots(), uEnd = uStart + menu.getMaxUpgrades();
        for (int i = uStart; i < uEnd; i++) {
            HideableSlot s = menu.getHideableSlot(i);
            if (s.isVisible()) slotInset(g, leftPos + s.x - 1, topPos + s.y - 1);
        }
    }

    private void renderCraftPanel(GuiGraphics g) {
        int gridStart = menu.getCraftingGridStart();
        if (gridStart >= 0) {
            for (int i = gridStart; i < gridStart + 9; i++) {
                HideableSlot s = menu.getHideableSlot(i);
                if (s.isVisible()) slotInset(g, leftPos + s.x - 1, topPos + s.y - 1);
            }
        }
        // The arrow
        int arrowX = panelX + UP_PAD + 3 * SLOT_S + 4;
        int arrowCY = panelY + UP_PAD + SLOT_S + SLOT_S / 2;
        drawArrowShape(g, arrowX + 1, arrowCY + 1, C_DARK);
        drawArrowShape(g, arrowX, arrowCY, C_SLOT);

        HideableResultSlot rs = menu.getCraftingResultSlotObj();
        if (rs != null && rs.isVisible()) {
            slotInset(g, leftPos + rs.x - 1, topPos + rs.y - 1);
        }

        // Replace Items toggle
        boolean replace = menu.isReplaceItems();
        g.drawString(font, "Replace:", panelX + UP_PAD, panelY + CRAFT_TOGGLE_Y + 2, C_TEXT, false);
        renderWideButton(g, craftToggleX(), panelY + CRAFT_TOGGLE_Y, CRAFT_TOGGLE_W, replace ? "On" : "Off",
                replace ? 0xFF1E7A1E : C_TEXT, 10);
    }

    private int craftToggleX() {
        return panelX + panelW - UP_PAD - CRAFT_TOGGLE_W;
    }

    private void renderCraftTooltip(GuiGraphics g, int mx, int my) {
        if (laidOut != Panel.CRAFTING) return;
        if (!inRect(mx, my, panelX + UP_PAD, panelY + CRAFT_TOGGLE_Y, panelW - UP_PAD * 2, CRAFT_TOGGLE_H)) return;
        g.renderTooltip(font, List.of(
                Component.literal("Replace Items"),
                Component.literal("\u00a77When a crafting tool breaks, the same item (or"),
                Component.literal("\u00a77another tool of the same type) is taken from"),
                Component.literal("\u00a77the pack's item slots and put back in the grid.")),
                Optional.empty(), mx, my);
    }

    private void renderChargePanel(GuiGraphics g) {
        g.drawString(font, Component.translatable("container.gregpacks.charging.per_item"),
                panelX + UP_PAD, panelY + 5, C_TEXT, false);
        g.drawString(font, Component.translatable("container.gregpacks.charging.rate",
                String.format(java.util.Locale.ROOT, "%,d", menu.getSyncedChargeRate())),
                panelX + UP_PAD, panelY + 16, C_TEXT, false);

        int start = menu.getChargingSlotStart();
        if (start < 0) return;
        for (int i = 0; i < menu.getChargingSlots(); i++) {
            HideableSlot s = menu.getHideableSlot(start + i);
            if (!s.isVisible()) continue;
            slotInset(g, leftPos + s.x - 1, topPos + s.y - 1);
            // drawn with the panel, so it stays under items, highlights and the carried stack
            if (!s.hasItem()) {
                RenderSystem.enableBlend();
                g.blit(CHARGER_OVERLAY, leftPos + s.x - 1, topPos + s.y - 1, 0, 0, SLOT_S, SLOT_S, SLOT_S, SLOT_S);
                RenderSystem.disableBlend();
            }
        }

        if (beltButtonVisible()) {
            boolean on = ChargingConfigHelper.isBeltToggleOn(menu.getChargingModule());
            g.drawString(font, Component.translatable("container.gregpacks.charging.toolbelt"),
                    panelX + UP_PAD, beltButtonY() + 2, C_TEXT, false);
            renderWideButton(g, beltButtonX(), beltButtonY(), TB_BTN_W,
                    Component.translatable(on ? "container.gregpacks.void.on" : "container.gregpacks.void.off")
                            .getString(),
                    on ? 0xFF1E7A1E : C_TEXT, 14);
        }
    }

    // Toolbelt charging button
    private boolean beltButtonVisible() {
        return menu.hasCharging() && ChargingConfigHelper.offersBeltCharging(menu.getChargingModule());
    }

    private int beltButtonX() {
        return panelX + panelW - UP_PAD - TB_BTN_W;
    }

    private int beltButtonY() {
        return panelY + CHARGE_HEADER_H + chargeRows() * SLOT_S + 3;
    }

    private void renderChargeTooltip(GuiGraphics g, int mx, int my) {
        if (laidOut != Panel.CHARGING || !beltButtonVisible()) return;
        if (!inRect(mx, my, beltButtonX(), beltButtonY(), TB_BTN_W, MAGNET_BTN_H)) return;
        g.renderTooltip(font, Component.translatable("container.gregpacks.charging.tooltip.toolbelt"), mx, my);
    }

    private void renderJetpackPanel(GuiGraphics g) {
        int px = panelX, py = panelY, pw = panelW;

        g.drawString(font, "Speed: " + menu.getJetpackSpeed(), px + UP_PAD, py + 6, C_TEXT, false);
        renderSmallButton(g, px + pw - UP_PAD - 22, py + 4, "-", 0);
        renderSmallButton(g, px + pw - UP_PAD - 10, py + 4, "+", 1);

        g.drawString(font, "Thrust: " + menu.getJetpackThrust(), px + UP_PAD, py + 24, C_TEXT, false);
        renderSmallButton(g, px + pw - UP_PAD - 22, py + 22, "-", 2);
        renderSmallButton(g, px + pw - UP_PAD - 10, py + 22, "+", 3);
    }

    private int ghostX() {
        return panelX + (panelW - 3 * SLOT_S) / 2;
    }

    private int ghostY() {
        return panelY + MAGNET_GRID_Y;
    }

    private void renderMagnetPanel(GuiGraphics g, int mx, int my) {
        ItemStack module = menu.getMagnetModule();
        int maxRange = GregPacksConfig.INSTANCE.ModuleValues.magnetModule2Radius;
        int px = panelX, py = panelY, pw = panelW;

        g.drawString(font, "Range: " + MagnetConfigHelper.getRange(module, maxRange),
                px + UP_PAD, py + 6, C_TEXT, false);
        renderSmallButton(g, px + pw - UP_PAD - 22, py + 4, "-", 4);
        renderSmallButton(g, px + pw - UP_PAD - 10, py + 4, "+", 5);

        boolean on = MagnetConfigHelper.isFilterOn(module);
        g.drawString(font, "Filter:", px + UP_PAD, py + 24, C_TEXT, false);
        renderWideButton(g, px + pw - UP_PAD - FILTER_BTN_W, py + 22, FILTER_BTN_W, on ? "On" : "Off",
                on ? 0xFF1E7A1E : C_TEXT, 6);

        boolean whitelist = MagnetConfigHelper.isWhitelist(module);
        g.drawString(font, "Mode:", px + UP_PAD, py + 42, C_TEXT, false);
        renderWideButton(g, px + pw - UP_PAD - MODE_BTN_W, py + 40, MODE_BTN_W,
                whitelist ? "Whitelist" : "Blacklist", C_TEXT, 7);

        // ghost filter slots: they only remember an item, nothing is consumed
        for (int i = 0; i < MagnetConfigHelper.FILTER_SLOTS; i++) {
            int x = ghostX() + (i % 3) * SLOT_S;
            int y = ghostY() + (i / 3) * SLOT_S;
            slotInset(g, x, y);
            ItemStack f = MagnetConfigHelper.getFilterItem(module, i);
            if (!f.isEmpty()) g.renderItem(f, x + 1, y + 1);
            if (inRect(mx, my, x, y, SLOT_S, SLOT_S)) g.fill(x + 1, y + 1, x + SLOT_S - 1, y + SLOT_S - 1, 0x80FFFFFF);
        }

        // pattern rules: only the visible window is drawn, the rest scrolls
        int rules = voidRuleCount();
        if (rules > 0) {
            int ry = voidRulesY();
            g.drawString(font, Component.translatable("container.gregpacks.void.rules.label"),
                    px + UP_PAD, ry + 2, C_TEXT, false);
            g.drawString(font, "(?)", px + pw - UP_PAD - font.width("(?)"), ry + 2, C_TEXT, false);

            int end = Math.min(rules, ruleScroll + VOID_RULES_VISIBLE);
            for (int i = ruleScroll; i < end; i++) ruleBoxes.get(i).render(g, mx, my, 0f);

            if (voidNeedsScroll()) renderRuleScrollbar(g, mx, my);
        }
    }

    private void renderMagnetTooltip(GuiGraphics g, int mx, int my) {
        if (laidOut != Panel.MAGNET) return;
        if (inRuleArea(mx, my)) {
            g.renderTooltip(font, List.of(
                    Component.translatable("container.gregpacks.void.rules.help.title"),
                    Component.translatable("container.gregpacks.void.rules.help.case"),
                    Component.translatable("container.gregpacks.void.rules.help.item"),
                    Component.translatable("container.gregpacks.void.rules.help.tag"),
                    Component.translatable("container.gregpacks.void.rules.help.full")),
                    Optional.empty(), mx, my);
            return;
        }
        ItemStack module = menu.getMagnetModule();
        for (int i = 0; i < MagnetConfigHelper.FILTER_SLOTS; i++) {
            int x = ghostX() + (i % 3) * SLOT_S;
            int y = ghostY() + (i / 3) * SLOT_S;
            if (!inRect(mx, my, x, y, SLOT_S, SLOT_S)) continue;
            ItemStack f = MagnetConfigHelper.getFilterItem(module, i);
            if (f.isEmpty()) {
                g.renderTooltip(font, Component.literal("§7Click with an item to add it to the filter"), mx, my);
            } else {
                g.renderTooltip(font, f, mx, my);
            }
            return;
        }
    }

    // Feeding panel
    private ItemStack getFeedingModule() {
        return FeedingConfigHelper.findModule(menu.getUpgradeInventory());
    }

    private boolean hasFeedingModule() {
        return !getFeedingModule().isEmpty();
    }

    private int feedingBoxX() {
        return panelX + panelW - UP_PAD - SLOT_S;
    }

    private int feedingBoxY() {
        return panelY + UP_PAD;
    }

    private void renderFeedingPanel(GuiGraphics g, int mx, int my) {
        ItemStack module = getFeedingModule();
        g.drawString(font, Component.translatable("container.gregpacks.feeding.priority"),
                panelX + UP_PAD, feedingBoxY() + (SLOT_S - font.lineHeight) / 2, C_TEXT, false);

        int x = feedingBoxX(), y = feedingBoxY();
        slotInset(g, x, y);
        ItemStack f = FeedingConfigHelper.getPriorityItem(module);
        if (!f.isEmpty()) g.renderItem(f, x + 1, y + 1);
        if (inRect(mx, my, x, y, SLOT_S, SLOT_S)) g.fill(x + 1, y + 1, x + SLOT_S - 1, y + SLOT_S - 1, 0x80FFFFFF);
    }

    private void renderFeedingTooltip(GuiGraphics g, int mx, int my) {
        if (laidOut != Panel.FEEDING) return;
        if (!inRect(mx, my, feedingBoxX(), feedingBoxY(), SLOT_S, SLOT_S)) return;

        ItemStack f = FeedingConfigHelper.getPriorityItem(getFeedingModule());
        if (f.isEmpty()) {
            g.renderTooltip(font, List.of(
                    Component.translatable("container.gregpacks.feeding.tooltip.priority"),
                    Component.translatable("container.gregpacks.void.tooltip.add")),
                    Optional.empty(), mx, my);
        } else {
            g.renderTooltip(font, List.of(
                    f.getHoverName(),
                    Component.translatable("container.gregpacks.void.tooltip.clear")),
                    Optional.empty(), mx, my);
        }
    }

    private void renderVoidPanel(GuiGraphics g, int mx, int my) {
        ItemStack module = menu.getVoidModule();
        int px = panelX, py = panelY, pw = panelW;

        boolean on = VoidConfigHelper.isOn(module);
        g.drawString(font, Component.translatable("container.gregpacks.void.state"),
                px + UP_PAD, py + 6, C_TEXT, false);
        renderWideButton(g, px + pw - UP_PAD - VOID_BTN_W, py + 4, VOID_BTN_W,
                Component.translatable(on ? "container.gregpacks.void.on" : "container.gregpacks.void.off")
                        .getString(),
                on ? 0xFF1E7A1E : C_TEXT, 8);

        if (menu.hasVoid2()) {
            boolean inverse = VoidConfigHelper.isInverse(module);
            g.drawString(font, Component.translatable("container.gregpacks.void.mode"),
                    px + UP_PAD, py + 24, C_TEXT, false);
            renderWideButton(g, px + pw - UP_PAD - VOID_MODE_W, py + 22, VOID_MODE_W,
                    Component.translatable(inverse ? "container.gregpacks.void.inverse" :
                            "container.gregpacks.void.normal").getString(),
                    inverse ? 0xFFB03030 : C_TEXT, 9);
        }

        int cols = voidCols();
        for (int i = 0; i < menu.getVoidSlots(); i++) {
            int x = voidGridX() + (i % cols) * SLOT_S;
            int y = voidGridY() + (i / cols) * SLOT_S;
            slotInset(g, x, y);
            ItemStack f = VoidConfigHelper.getFilterItem(module, i);
            if (!f.isEmpty()) g.renderItem(f, x + 1, y + 1);
            if (inRect(mx, my, x, y, SLOT_S, SLOT_S)) g.fill(x + 1, y + 1, x + SLOT_S - 1, y + SLOT_S - 1, 0x80FFFFFF);
        }

        int rules = voidRuleCount();
        if (rules > 0) {
            int ry = voidRulesY();
            g.drawString(font, Component.translatable("container.gregpacks.void.rules.label"),
                    px + UP_PAD, ry + 2, C_TEXT, false);
            g.drawString(font, "(?)", px + pw - UP_PAD - font.width("(?)"), ry + 2, C_TEXT, false);

            int end = Math.min(rules, ruleScroll + VOID_RULES_VISIBLE);
            for (int i = ruleScroll; i < end; i++) ruleBoxes.get(i).render(g, mx, my, 0f);

            if (voidNeedsScroll()) renderRuleScrollbar(g, mx, my);
        }
    }

    private void renderRuleScrollbar(GuiGraphics g, int mx, int my) {
        int x = voidScrollX();
        int y = voidListY();
        int h = voidScrollH();

        g.fill(x, y, x + SCROLL_W, y + h, C_SLOT_DARK);
        sunken(g, x, y, SCROLL_W, h);

        int hy = voidHandleY();
        int hh = voidHandleH();
        boolean hot = draggingRules || inRect(mx, my, x, hy, SCROLL_W, hh);
        g.fill(x + 1, hy, x + SCROLL_W - 1, hy + hh, hot ? C_LIGHT : C_BG);
        raised(g, x + 1, hy, SCROLL_W - 2, hh);
    }

    private void renderVoidTooltip(GuiGraphics g, int mx, int my) {
        if (laidOut != Panel.VOID) return;
        int px = panelX, py = panelY, pw = panelW;

        if (inRect(mx, my, px + pw - UP_PAD - VOID_BTN_W, py + 4, VOID_BTN_W, MAGNET_BTN_H)) {
            g.renderTooltip(font, Component.translatable("container.gregpacks.void.tooltip.toggle"), mx, my);
            return;
        }
        if (menu.hasVoid2() && inRect(mx, my, px + pw - UP_PAD - VOID_MODE_W, py + 22, VOID_MODE_W, MAGNET_BTN_H)) {
            g.renderTooltip(font, List.of(
                    Component.translatable("container.gregpacks.void.tooltip.normal"),
                    Component.translatable("container.gregpacks.void.tooltip.inverse")),
                    Optional.empty(), mx, my);
            return;
        }

        // short regex help over the label and the rule fields
        if (inRuleArea(mx, my)) {
            g.renderTooltip(font, List.of(
                    Component.translatable("container.gregpacks.void.rules.help.title"),
                    Component.translatable("container.gregpacks.void.rules.help.case"),
                    Component.translatable("container.gregpacks.void.rules.help.item"),
                    Component.translatable("container.gregpacks.void.rules.help.tag"),
                    Component.translatable("container.gregpacks.void.rules.help.full"),
                    Component.translatable("container.gregpacks.void.rules.help.union")),
                    Optional.empty(), mx, my);
            return;
        }

        int slot = voidSlotAt(mx, my);
        if (slot < 0) return;
        ItemStack f = VoidConfigHelper.getFilterItem(menu.getVoidModule(), slot);
        if (f.isEmpty()) {
            g.renderTooltip(font, Component.translatable("container.gregpacks.void.tooltip.add"), mx, my);
        } else {
            g.renderTooltip(font, f, mx, my);
        }
    }

    // The swap row is hidden when the server config turns Auto-swap off
    private static boolean swapRowVisible() {
        return GregPacksConfig.INSTANCE != null && GregPacksConfig.INSTANCE.ModuleValues.toolbeltAutoSwapEnabled;
    }

    private static int tbHeaderH() {
        return TB_HEADER_H + (swapRowVisible() ? TB_ROW_H : 0);
    }

    private int tbBtnX() {
        return panelX + panelW - UP_PAD - TB_BTN_W;
    }

    private int tbBtnY(int row) {
        return panelY + 4 + row * TB_ROW_H;
    }

    private void renderToolbeltToggle(GuiGraphics g, int row, String labelKey, boolean on, int id) {
        g.drawString(font, Component.translatable(labelKey), panelX + UP_PAD, tbBtnY(row) + 2, C_TEXT, false);
        renderWideButton(g, tbBtnX(), tbBtnY(row), TB_BTN_W,
                Component.translatable(on ? "container.gregpacks.void.on" : "container.gregpacks.void.off")
                        .getString(),
                on ? 0xFF1E7A1E : C_TEXT, id);
    }

    private void renderToolbeltPanel(GuiGraphics g) {
        renderToolbeltToggle(g, 0, "container.gregpacks.toolbelt.auto_replace",
                ToolbeltConfigHelper.isAutoReplace(menu.getToolbeltModule()), 11);
        if (swapRowVisible()) {
            renderToolbeltToggle(g, 1, "container.gregpacks.toolbelt.auto_swap",
                    ToolbeltConfigHelper.isAutoSwap(menu.getToolbeltModule()), 13);
        }

        int start = menu.getToolbeltSlotStart();
        if (start < 0) return;
        for (int i = 0; i < ToolbeltHelper.SLOTS; i++) {
            HideableSlot s = menu.getHideableSlot(start + i);
            if (s.isVisible()) slotInset(g, leftPos + s.x - 1, topPos + s.y - 1);
        }
    }

    private void renderToolbeltTooltip(GuiGraphics g, int mx, int my) {
        if (laidOut != Panel.TOOLBELT) return;
        if (inRect(mx, my, tbBtnX(), tbBtnY(0), TB_BTN_W, MAGNET_BTN_H)) {
            g.renderTooltip(font, List.of(
                    Component.translatable("container.gregpacks.toolbelt.tooltip.auto_replace.1"),
                    Component.translatable("container.gregpacks.toolbelt.tooltip.auto_replace.2")),
                    Optional.empty(), mx, my);
        } else if (swapRowVisible() && inRect(mx, my, tbBtnX(), tbBtnY(1), TB_BTN_W, MAGNET_BTN_H)) {
            g.renderTooltip(font, List.of(
                    Component.translatable("container.gregpacks.toolbelt.tooltip.auto_swap.1"),
                    Component.translatable("container.gregpacks.toolbelt.tooltip.auto_swap.2")),
                    Optional.empty(), mx, my);
        }
    }

    private void renderWideButton(GuiGraphics g, int x, int y, int w, String label, int color, int id) {
        boolean pressed = pressedButton == id && System.currentTimeMillis() < pressedUntil;
        g.fill(x, y, x + w, y + MAGNET_BTN_H, pressed ? C_DARK : C_BG);
        if (!pressed) raised(g, x, y, w, MAGNET_BTN_H);
        else sunken(g, x, y, w, MAGNET_BTN_H);
        g.drawString(font, label, x + (w - font.width(label)) / 2, y + (MAGNET_BTN_H - 8) / 2 + (pressed ? 1 : 0),
                color, false);
    }

    private void renderSmallButton(GuiGraphics g, int x, int y, String label, int id) {
        boolean pressed = pressedButton == id && System.currentTimeMillis() < pressedUntil;
        int bg = pressed ? C_DARK : C_BG;
        int textColor = C_TEXT;
        g.fill(x, y, x + 10, y + 10, bg);
        if (!pressed) raised(g, x, y, 10, 10);
        else sunken(g, x, y, 10, 10);
        g.drawString(font, label, x + (label.equals("+") ? 2 : 3), y + (pressed ? 2 : 1), textColor, false);
    }

    // Tanks
    private int tankX() {
        if (flipped) return leftPos - BAR_GAP - TANK_MODULE_W;
        return leftPos + imageWidth + (scrollbar.isActive() ? OmniPackScrollbar.TAB_W : 0) + BAR_GAP;
    }

    private int fluidTankX() {
        return tankX() + TANK_PAD + (flipped ? TANK_W + TANK_SEP : 0);
    }

    private int euTankX() {
        return tankX() + TANK_PAD + (flipped ? 0 : TANK_W + TANK_SEP);
    }

    private int tankY() {
        return topPos + TANK_PAD;
    }

    // Packs with no fluid and no energy capacity show no tank module
    private boolean hasTanks() {
        return menu.getSyncedFluidCapacity() > 0 || menu.getSyncedMaxEU() > 0;
    }

    private void renderTanks(GuiGraphics g, int mx, int my) {
        if (!hasTanks()) return;
        int hx = tankX(), hy = topPos;

        // housing with a soft drop shadow
        g.fill(hx + 2, hy + TANK_MODULE_H, hx + TANK_MODULE_W + 1, hy + TANK_MODULE_H + 1, 0x40000000);
        g.fill(hx + TANK_MODULE_W, hy + 2, hx + TANK_MODULE_W + 1, hy + TANK_MODULE_H + 1, 0x40000000);
        g.fill(hx, hy, hx + TANK_MODULE_W, hy + TANK_MODULE_H, C_BG);
        raised(g, hx, hy, TANK_MODULE_W, TANK_MODULE_H);

        int fx = fluidTankX(), ex = euTankX(), ty = tankY();

        // Fluid tank
        tankWell(g, fx, ty);
        int amt = menu.getSyncedFluidAmount(), cap = menu.getSyncedFluidCapacity();
        if (amt > 0 && cap > 0) {
            int fh = (int) ((float) amt / cap * (TANK_H - 2));
            int top = ty + TANK_H - 1 - fh;
            renderFluidFill(g, fx + 1, top, TANK_W - 2, fh, menu.getSyncedFluid());
            tankShading(g, fx + 1, top, TANK_W - 2, fh);
        }
        tankGlass(g, fx, ty);
        if (inRect(mx, my, fx, ty, TANK_W, TANK_H)) {
            Fluid fl = menu.getSyncedFluid();
            String nm = fl != null ? fl.getFluidType().getDescription().getString() : "Empty";
            g.renderTooltip(font, List.of(
                    Component.literal("§bFluid: " + nm),
                    Component.literal(amt + " / " + cap + " mB"),
                    Component.literal("§7Left-click to fill, Right-click to drain")),
                    Optional.empty(), mx, my);
        }

        // Energy tank
        tankWell(g, ex, ty);
        long eu = menu.getSyncedEU(), euMax = menu.getSyncedMaxEU();
        if (eu > 0 && euMax > 0) {
            int fh = (int) ((float) eu / euMax * (TANK_H - 2));
            int top = ty + TANK_H - 1 - fh;
            g.fillGradient(ex + 1, top, ex + TANK_W - 1, ty + TANK_H - 1, C_EU, 0xFFB5A900);
            tankShading(g, ex + 1, top, TANK_W - 2, fh);
        }
        tankGlass(g, ex, ty);
        if (inRect(mx, my, ex, ty, TANK_W, TANK_H)) {
            g.renderTooltip(font, List.of(
                    Component.literal("§6Energy (EU)"),
                    Component.literal(eu + " / " + euMax + " EU")),
                    Optional.empty(), mx, my);
        }
    }

    private void tankWell(GuiGraphics g, int x, int y) {
        g.fill(x, y, x + TANK_W, y + TANK_H, C_BAR);
        g.fillGradient(x + 1, y + 1, x + TANK_W - 1, y + TANK_H - 1, 0xFF2B2B2B, 0xFF1C1C1C);
        sunken(g, x, y, TANK_W, TANK_H);
        g.fill(x + 1, y + 1, x + TANK_W - 1, y + 3, 0x66000000);
        g.fill(x + 1, y + 1, x + 3, y + TANK_H - 1, 0x40000000);
    }

    private void tankShading(GuiGraphics g, int x, int top, int w, int h) {
        if (h <= 0) return;
        g.fillGradient(x, top + h / 2, x + w, top + h, 0x00000000, 0x45000000);
        g.fill(x, top, x + 2, top + h, 0x38FFFFFF);
        g.fill(x + w - 2, top, x + w, top + h, 0x40000000);
        g.fill(x, top, x + w, top + 1, 0x60FFFFFF);
    }

    private void tankGlass(GuiGraphics g, int x, int y) {
        g.fill(x + 2, y + 2, x + 3, y + TANK_H - 2, 0x20FFFFFF);
        for (int i = 1; i < 4; i++) {
            int ty = y + 1 + (TANK_H - 2) * i / 4;
            g.fill(x + TANK_W - 4, ty, x + TANK_W - 1, ty + 1, 0x70FFFFFF);
        }
    }

    private boolean overPackArea(double mx, double my) {
        return inRect(mx, my, leftPos + PAD, topPos + GRID_TOP, grid.columns() * SLOT_S, grid.visibleRows() * SLOT_S) ||
                scrollbar.isOverTab(mx, my);
    }

    // Input
    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        EditBox focused = focusedRuleBox();
        if (focused != null && keyCode != 256) {
            if (focused.keyPressed(keyCode, scanCode, modifiers) || focused.canConsumeInput()) return true;
        }
        if (OmniPackKeybind.SORT_PACK.isActiveAndMatches(InputConstants.getKey(keyCode, scanCode)) &&
                !SearchFocus.anyFocused()) {
            sendSort();
            return true;
        }
        if (lockButtonVisible() &&
                OmniPackKeybind.LOCK_SLOT.isActiveAndMatches(InputConstants.getKey(keyCode, scanCode)) &&
                !SearchFocus.anyFocused() && toggleSlotLock()) {
            return true;
        }
        if (closeKeyArmed && OmniPackKeybind.OPEN_PACK.matches(keyCode, scanCode) && !SearchFocus.anyFocused()) {
            onClose();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean keyReleased(int keyCode, int scanCode, int modifiers) {
        if (OmniPackKeybind.OPEN_PACK.matches(keyCode, scanCode)) closeKeyArmed = true;
        return super.keyReleased(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double delta) {
        // The last rendered hover can still point at an item when the cursor reaches the scrollbar.
        if (delta != 0 && !scrollbar.isOverTab(mx, my) && wheelMoveItems()) return true;
        if (scrollbar.isActive() && overPackArea(mx, my)) return scrollbar.mouseScrolled(delta);
        if (laidOut == Panel.STONECUTTING && stoneMaxScroll() > 0 && inRect(mx, my, panelX, panelY, panelW, panelH)) {
            setStoneScroll(stoneScroll - (int) Math.signum(delta));
            return true;
        }
        if (isRulePanel() && voidNeedsScroll() && inRuleArea(mx, my)) {
            setRuleScroll(ruleScroll - (int) Math.signum(delta));
            return true;
        }
        return super.mouseScrolled(mx, my, delta);
    }

    @Override
    public boolean mouseDragged(double mx, double my, int btn, double dx, double dy) {
        if (scrollbar.mouseDragged(my, btn)) return true;
        if (draggingStoneScroll && btn == 0) {
            dragStoneScroll(my);
            return true;
        }
        if (draggingRules && btn == 0) {
            dragScrollTo(my);
            return true;
        }
        return super.mouseDragged(mx, my, btn, dx, dy);
    }

    @Override
    public boolean mouseReleased(double mx, double my, int btn) {
        if (scrollbar.mouseReleased(btn)) return true;
        if (draggingStoneScroll && btn == 0) {
            draggingStoneScroll = false;
            return true;
        }
        if (draggingRules && btn == 0) {
            draggingRules = false;
            return true;
        }
        return super.mouseReleased(mx, my, btn);
    }

    @Override
    public boolean mouseClicked(double mx, double my, int btn) {
        if (scrollbar.mouseClicked(mx, my, btn)) return true;
        if (btn == 1 && lockModeOn()) {
            lockMode = false;
            minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
            return true;
        }
        if (btn == 0 && lockButtonVisible() && inRect(mx, my, lockBtnX(), lockBtnY(), LOCK_BTN_W, MAGNET_BTN_H)) {
            lockMode = !lockMode;
            minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
            return true;
        }
        if (lockClick(btn)) return true;

        if (btn == 2 && overPackArea(mx, my)) {
            sendSort();
            return true;
        }
        if (btn == 2 && overPlayerInventory(mx, my)) {
            GregPacksNetwork.CHANNEL.sendToServer(new CPacketSortPack(sortMode().ordinal(), true));
            return true;
        }

        if (btn == 0 && inRect(mx, my, sortBtnX(), sortBtnY(), SORT_BTN_W, MAGNET_BTN_H)) {
            sendSort();
            pressedButton = SORT_BTN_ID;
            pressedUntil = System.currentTimeMillis() + 100;
            return true;
        }
        if (btn == 1 && inRect(mx, my, sortBtnX(), sortBtnY(), SORT_BTN_W, MAGNET_BTN_H)) {
            cycleSortMode();
            return true;
        }

        if (laidOut == Panel.JETPACK) {
            int px = panelX, py = panelY, pw = panelW;
            if (inButton(mx, my, px + pw - UP_PAD - 22, py + 4)) {
                GregPacksNetwork.CHANNEL.sendToServer(new CPacketJetpackConfig(true, -1));
                pressedButton = 0;
                pressedUntil = System.currentTimeMillis() + 100;
                return true;
            } else if (inButton(mx, my, px + pw - UP_PAD - 10, py + 4)) {
                GregPacksNetwork.CHANNEL.sendToServer(new CPacketJetpackConfig(true, +1));
                pressedButton = 1;
                pressedUntil = System.currentTimeMillis() + 100;
                return true;
            } else if (inButton(mx, my, px + pw - UP_PAD - 22, py + 22)) {
                GregPacksNetwork.CHANNEL.sendToServer(new CPacketJetpackConfig(false, -1));
                pressedButton = 2;
                pressedUntil = System.currentTimeMillis() + 100;
                return true;
            } else if (inButton(mx, my, px + pw - UP_PAD - 10, py + 22)) {
                GregPacksNetwork.CHANNEL.sendToServer(new CPacketJetpackConfig(false, +1));
                pressedButton = 3;
                pressedUntil = System.currentTimeMillis() + 100;
                return true;
            }
        }

        if (laidOut == Panel.CHARGING && btn == 0 && beltButtonVisible() &&
                inRect(mx, my, beltButtonX(), beltButtonY(), TB_BTN_W, MAGNET_BTN_H)) {
            if (minecraft != null && minecraft.gameMode != null) {
                minecraft.gameMode.handleInventoryButtonClick(menu.containerId, OmniPackMenu.BUTTON_TOGGLE_BELT_CHARGE);
            }
            pressedButton = 14;
            pressedUntil = System.currentTimeMillis() + 100;
            return true;
        }

        if (laidOut == Panel.CRAFTING && btn == 0 &&
                inRect(mx, my, craftToggleX(), panelY + CRAFT_TOGGLE_Y, CRAFT_TOGGLE_W, CRAFT_TOGGLE_H)) {
            if (minecraft != null && minecraft.gameMode != null) {
                minecraft.gameMode.handleInventoryButtonClick(menu.containerId, OmniPackMenu.BUTTON_TOGGLE_REPLACE);
            }
            pressedButton = 10;
            pressedUntil = System.currentTimeMillis() + 100;
            return true;
        }

        if (laidOut == Panel.MAGNET) {
            int px = panelX, py = panelY, pw = panelW;
            if (btn == 0 && inScrollTrack(mx, my)) {
                clearRuleFocus();
                draggingRules = true;
                dragScrollTo(my);
                return true;
            }
            if (inButton(mx, my, px + pw - UP_PAD - 22, py + 4)) {
                sendMagnet(CPacketMagnetConfig.RANGE, -1, 4);
                return true;
            } else if (inButton(mx, my, px + pw - UP_PAD - 10, py + 4)) {
                sendMagnet(CPacketMagnetConfig.RANGE, +1, 5);
                return true;
            } else if (inRect(mx, my, px + pw - UP_PAD - FILTER_BTN_W, py + 22, FILTER_BTN_W, MAGNET_BTN_H)) {
                sendMagnet(CPacketMagnetConfig.TOGGLE_FILTER, 0, 6);
                return true;
            } else if (inRect(mx, my, px + pw - UP_PAD - MODE_BTN_W, py + 40, MODE_BTN_W, MAGNET_BTN_H)) {
                sendMagnet(CPacketMagnetConfig.TOGGLE_MODE, 0, 7);
                return true;
            }
            for (int i = 0; i < MagnetConfigHelper.FILTER_SLOTS; i++) {
                int x = ghostX() + (i % 3) * SLOT_S;
                int y = ghostY() + (i / 3) * SLOT_S;
                if (inRect(mx, my, x, y, SLOT_S, SLOT_S)) {
                    clearRuleFocus();
                    boolean carrying = !menu.getCarried().isEmpty();
                    sendMagnet(carrying ? CPacketMagnetConfig.SET_SLOT : CPacketMagnetConfig.CLEAR_SLOT, i, -1);
                    return true;
                }
            }
        }

        if (laidOut == Panel.TOOLBELT && btn == 0 &&
                inRect(mx, my, tbBtnX(), tbBtnY(0), TB_BTN_W, MAGNET_BTN_H)) {
            GregPacksNetwork.CHANNEL
                    .sendToServer(new CPacketToolbeltConfig(CPacketToolbeltConfig.TOGGLE_AUTO_REPLACE));
            pressedButton = 11;
            pressedUntil = System.currentTimeMillis() + 100;
            return true;
        }
        if (laidOut == Panel.TOOLBELT && btn == 0 && swapRowVisible() &&
                inRect(mx, my, tbBtnX(), tbBtnY(1), TB_BTN_W, MAGNET_BTN_H)) {
            GregPacksNetwork.CHANNEL.sendToServer(new CPacketToolbeltConfig(CPacketToolbeltConfig.TOGGLE_AUTO_SWAP));
            pressedButton = 13;
            pressedUntil = System.currentTimeMillis() + 100;
            return true;
        }

        if (laidOut == Panel.VOID) {
            int px = panelX, py = panelY, pw = panelW;
            if (btn == 0 && inScrollTrack(mx, my)) {
                clearRuleFocus();
                draggingRules = true;
                dragScrollTo(my);
                return true;
            }
            if (inRect(mx, my, px + pw - UP_PAD - VOID_BTN_W, py + 4, VOID_BTN_W, MAGNET_BTN_H)) {
                clearRuleFocus();
                sendVoid(CPacketVoidConfig.TOGGLE_ON, 0, 8);
                return true;
            } else if (menu.hasVoid2() &&
                    inRect(mx, my, px + pw - UP_PAD - VOID_MODE_W, py + 22, VOID_MODE_W, MAGNET_BTN_H)) {
                        clearRuleFocus();
                        sendVoid(CPacketVoidConfig.TOGGLE_INVERSE, 0, 9);
                        return true;
                    }
            int slot = voidSlotAt(mx, my);
            if (slot >= 0) {
                clearRuleFocus();
                boolean carrying = !menu.getCarried().isEmpty();
                sendVoid(carrying ? CPacketVoidConfig.SET_SLOT : CPacketVoidConfig.CLEAR_SLOT, slot, -1);
                return true;
            }
        }

        if (laidOut == Panel.STONECUTTING && btn == 0 && handleStoneCutterClick(mx, my)) return true;

        if (laidOut == Panel.FEEDING &&
                inRect(mx, my, feedingBoxX(), feedingBoxY(), SLOT_S, SLOT_S)) {
            boolean carrying = !menu.getCarried().isEmpty();
            GregPacksNetwork.CHANNEL.sendToServer(new CPacketFeedingConfig(
                    carrying ? CPacketFeedingConfig.SET_PRIORITY : CPacketFeedingConfig.CLEAR_PRIORITY));
            return true;
        }

        if (hasTanks() && inRect(mx, my, fluidTankX(), tankY(), TANK_W, TANK_H)) {
            if (btn == 0 || btn == 1) {
                GregPacksNetwork.CHANNEL.sendToServer(new CPacketFluidInteract(btn == 0));
                return true;
            }
        }

        return super.mouseClicked(mx, my, btn);
    }

    // slot locking
    private static final int LOCK_MARK_DRAW = 8;
    private static final double LOCK_GHOST_OPACITY = 0.35D;
    private static final int LOCK_BTN_W = 12;
    private static final int LOCK_ICON_DRAW = 8;
    private static final int LOCK_ON_TINT = 0x50000000;
    private static final ResourceLocation LOCK_ICON = new ResourceLocation(GregPacks.MOD_ID,
            "textures/gui/icons/slot_lock.png");

    private boolean lockButtonVisible() {
        return PackSlotLocks.enabled();
    }

    private boolean lockModeOn() {
        return lockMode && lockButtonVisible();
    }

    private int railRows() {
        return visiblePanels().size();
    }

    private boolean isPackSlot(Slot slot) {
        return slot != null && slot.container == menu.getPackInventory() && slot.index >= 0 &&
                slot.index < menu.getPackSlots();
    }

    private boolean lockClick(int btn) {
        if (!lockModeOn() || btn != 0) return false;
        return toggleSlotLock();
    }

    // locks/unlocks the slot the mouse is hovering over
    private boolean toggleSlotLock() {
        Slot slot = hoveredSlot;
        if (!isPackSlot(slot) || !slot.isActive()) return false;

        boolean locked = menu.getSlotLocks().get(slot.index) != null;
        if (!locked && !slot.hasItem() && menu.getCarried().isEmpty()) return true;

        GregPacksNetwork.CHANNEL.sendToServer(new CPacketSlotLock(slot.index,
                locked ? CPacketSlotLock.ACTION_UNLOCK : CPacketSlotLock.ACTION_LOCK));
        minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
        return true;
    }

    private Slot lockedTarget(ItemStack stack) {
        for (int i : menu.getSlotLocks().slotsFor(stack.getItem(), menu.getPackSlots())) {
            Slot s = menu.slots.get(i);
            if (!s.mayPlace(stack)) continue;
            ItemStack there = s.getItem();
            if (there.isEmpty() || (ItemStack.isSameItemSameTags(there, stack) &&
                    there.getCount() < Math.min(s.getMaxStackSize(stack), there.getMaxStackSize()))) {
                return s;
            }
        }
        return null;
    }

    private ItemStack ghostFor(int slot) {
        PackSlotLocks locks = menu.getSlotLocks();
        if (ghostVersion != locks.version()) {
            ghostStacks.clear();
            ghostVersion = locks.version();
        }
        ItemStack cached = ghostStacks.get(slot);
        if (cached == null) {
            var item = locks.itemFor(slot);
            cached = item == null ? ItemStack.EMPTY : new ItemStack(item);
            ghostStacks.put(slot, cached);
        }
        return cached;
    }

    private int lockBtnX() {
        return sortBtnX() - BTN_GAP - LOCK_BTN_W;
    }

    private int lockBtnY() {
        return sortBtnY();
    }

    private void loadLockIcon() {
        lockIconW = LOCK_ICON_DRAW;
        lockIconH = LOCK_ICON_DRAW;
        var res = Minecraft.getInstance().getResourceManager().getResource(LOCK_ICON);
        lockIconPresent = res.isPresent();
        if (!lockIconPresent) return;
        try (var in = res.get().open(); NativeImage img = NativeImage.read(in)) {
            lockIconW = Math.max(1, img.getWidth());
            lockIconH = Math.max(1, img.getHeight());
        } catch (IOException | RuntimeException e) {
            lockIconPresent = false;
        }
    }

    private void renderLockButton(GuiGraphics g) {
        if (!lockButtonVisible()) return;
        boolean on = lockModeOn();
        int x = lockBtnX(), y = lockBtnY();
        g.fill(x, y, x + LOCK_BTN_W, y + MAGNET_BTN_H, C_BG);
        raised(g, x, y, LOCK_BTN_W, MAGNET_BTN_H);

        if (lockIconPresent) {
            g.blit(LOCK_ICON, x + (LOCK_BTN_W - LOCK_ICON_DRAW) / 2, y + (MAGNET_BTN_H - LOCK_ICON_DRAW) / 2,
                    LOCK_ICON_DRAW, LOCK_ICON_DRAW, 0, 0, lockIconW, lockIconH, lockIconW, lockIconH);
        }
        // lock mode on darkens the button like an active rail button
        if (on) g.fill(x + 2, y + 2, x + LOCK_BTN_W - 2, y + MAGNET_BTN_H - 2, LOCK_ON_TINT);
    }

    // empty locked slots show their item faded, drawn in renderBg so real items and the carried item cover it
    private void renderLockGhosts(GuiGraphics g) {
        PackSlotLocks locks = menu.getSlotLocks();
        if (!PackSlotLocks.enabled() || locks.isEmpty()) return;

        int alpha = (int) Math.round((1.0D - LOCK_GHOST_OPACITY) * 255.0D);
        int cover = (Math.max(0, Math.min(255, alpha)) << 24) | (C_SLOT & 0xFFFFFF);
        int packSlots = menu.getPackSlots();
        for (int i : locks.entries().keySet()) {
            if (i >= packSlots) break;
            HideableSlot s = menu.getHideableSlot(i);
            if (!s.isVisible() || s.hasItem()) continue;
            ItemStack ghost = ghostFor(i);
            if (ghost.isEmpty()) continue;

            int x = leftPos + s.x, y = topPos + s.y;
            g.renderItem(ghost, x, y);
            g.pose().pushPose();
            g.pose().translate(0.0F, 0.0F, 200.0F);
            g.fill(x, y, x + 16, y + 16, cover);
            g.pose().popPose();
        }
    }

    // drawn after the slot items and before the carried item
    private void renderLockMarks(GuiGraphics g) {
        PackSlotLocks locks = menu.getSlotLocks();
        if (!PackSlotLocks.enabled() || locks.isEmpty()) return;

        if (!lockIconPresent) return;

        int packSlots = menu.getPackSlots();
        RenderSystem.disableDepthTest();
        RenderSystem.enableBlend();
        for (int i : locks.entries().keySet()) {
            if (i >= packSlots) break;
            HideableSlot s = menu.getHideableSlot(i);
            if (!s.isVisible()) continue;
            g.blit(LOCK_ICON, s.x, s.y, LOCK_MARK_DRAW, LOCK_MARK_DRAW, 0, 0, lockIconW, lockIconH,
                    lockIconW, lockIconH);
        }
        RenderSystem.disableBlend();
    }

    private void renderLockTooltips(GuiGraphics g, int mx, int my) {
        if (lockButtonVisible() && inRect(mx, my, lockBtnX(), lockBtnY(), LOCK_BTN_W, MAGNET_BTN_H)) {
            g.renderTooltip(font, List.of(
                    Component.translatable("container.gregpacks.slot_lock.title"),
                    Component.translatable("container.gregpacks.slot_lock.tooltip.1"),
                    Component.translatable("container.gregpacks.slot_lock.tooltip.2")), Optional.empty(), mx, my);
            return;
        }

        Slot slot = hoveredSlot;
        if (!PackSlotLocks.enabled() || !isPackSlot(slot) || !slot.isActive() || slot.hasItem()) return;
        String id = menu.getSlotLocks().get(slot.index);
        if (id == null) return;
        ItemStack ghost = ghostFor(slot.index);
        Component name = ghost.isEmpty() ? Component.literal(id) : ghost.getHoverName();
        g.renderTooltip(font, Component.translatable("container.gregpacks.slot_lock.locked_to", name), mx, my);
    }

    // Sort button
    private int sortBtnX() {
        return leftPos + imageWidth - PAD - SORT_BTN_W;
    }

    private int sortBtnY() {
        return topPos + 2;
    }

    private void renderSortTooltip(GuiGraphics g, int mx, int my) {
        if (!inRect(mx, my, sortBtnX(), sortBtnY(), SORT_BTN_W, MAGNET_BTN_H)) return;
        g.renderTooltip(font, List.of(
                Component.translatable("container.gregpacks.sort.tooltip",
                        OmniPackKeybind.SORT_PACK.getTranslatedKeyMessage()),
                Component.translatable("container.gregpacks.sort.mode",
                        Component.translatable("container.gregpacks.sort.mode." + sortMode().name().toLowerCase())),
                Component.translatable("container.gregpacks.sort.tooltip.cycle")), Optional.empty(), mx, my);
    }

    // the sort mode lives on the client for the session, the server validates it
    private static PackSorter.Mode currentSortMode = PackSorter.Mode.DEFAULT;

    private PackSorter.Mode sortMode() {
        return currentSortMode;
    }

    private static String sortModeLabel(PackSorter.Mode mode) {
        return switch (mode) {
            case NAME -> "A-Z";
            case COUNT -> "Qty";
            default -> "Mod";
        };
    }

    private void sendSort() {
        GregPacksNetwork.CHANNEL.sendToServer(new CPacketSortPack(sortMode().ordinal()));
    }

    // the 27 main inventory slots, hotbar excluded
    private boolean overPlayerInventory(double mx, double my) {
        int minX = Integer.MAX_VALUE, minY = Integer.MAX_VALUE, maxX = Integer.MIN_VALUE, maxY = Integer.MIN_VALUE;
        for (Slot s : menu.slots) {
            if (s.container != minecraft.player.getInventory() || !s.isActive()) continue;
            int index = s.getContainerSlot();
            if (index < 9 || index > 35) continue;
            minX = Math.min(minX, s.x);
            minY = Math.min(minY, s.y);
            maxX = Math.max(maxX, s.x);
            maxY = Math.max(maxY, s.y);
        }
        return minX != Integer.MAX_VALUE &&
                inRect(mx, my, leftPos + minX, topPos + minY, maxX - minX + SLOT_S, maxY - minY + SLOT_S);
    }

    private void cycleSortMode() {
        PackSorter.Mode[] modes = PackSorter.Mode.values();
        currentSortMode = modes[(currentSortMode.ordinal() + 1) % modes.length];
    }

    private boolean inButton(double mx, double my, int x, int y) {
        return inRect(mx, my, x, y, 10, 10);
    }

    private boolean inRect(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    private void sendMagnet(int action, int value, int pressedId) {
        GregPacksNetwork.CHANNEL.sendToServer(new CPacketMagnetConfig(action, value));
        if (pressedId >= 0) {
            pressedButton = pressedId;
            pressedUntil = System.currentTimeMillis() + 100;
        }
    }

    private void sendVoid(int action, int value, int pressedId) {
        GregPacksNetwork.CHANNEL.sendToServer(new CPacketVoidConfig(action, value));
        if (pressedId >= 0) {
            pressedButton = pressedId;
            pressedUntil = System.currentTimeMillis() + 100;
        }
    }

    // Scrolls the pack grid to a slot that would otherwise stay out of view
    private void scrollToPackSlot(int packSlot) {
        int rowTop = (packSlot / grid.columns()) * SLOT_S - scrollPx;
        if (rowTop >= 0 && rowTop + SLOT_S <= grid.visibleRows() * SLOT_S) return;
        int row = Math.max(0, Math.min(grid.rows() - grid.visibleRows(), packSlot / grid.columns()));
        scrollbar.setScrollOffset(row * SLOT_S);
        scrollPx = scrollbar.getScrollOffset();
        applyMainLayout();
    }

    @Override
    protected void slotClicked(Slot slot, int slotId, int mouseButton, ClickType type) {
        // lock mode never moves items, whatever the click or key
        if (lockModeOn() && isPackSlot(slot)) return;
        if (slot != null && slot.hasItem() && !slot.mayPickup(minecraft.player)) {
            int blocking = menu.getFirstBlockingPackSlot(slotId);
            if (blocking >= 0) scrollToPackSlot(blocking);
        }
        if (type == ClickType.QUICK_MOVE && slot != null && quickMoveToOpenModule(slot)) return;
        super.slotClicked(slot, slotId, mouseButton, type);
    }

    private boolean wheelMoveItems() {
        if (!GregPacksClientConfig.SCROLL_MOVES_ITEMS.get() || lockModeOn()) return false;
        Slot hovered = hoveredSlot;
        if (hovered == null || !hovered.hasItem() || !menu.getCarried().isEmpty()) return false;
        boolean inPack = hovered.container == menu.getPackInventory();
        boolean inPlayer = hovered.container == minecraft.player.getInventory();
        if ((!inPack && !inPlayer) || !hovered.isActive() || !hovered.mayPickup(minecraft.player)) return false;

        // no modifier moves one item, shift the whole stack, ctrl every matching stack
        if (!hasShiftDown() && !hasControlDown() && hovered.getItem().getCount() > 1) {
            moveOneItem(hovered, inPack);
            return true;
        }

        List<Slot> sources = new ArrayList<>();
        if (hasControlDown()) {
            ItemStack sample = hovered.getItem();
            for (Slot slot : menu.slots) {
                if (slot.container != hovered.container || !slot.hasItem() || !slot.mayPickup(minecraft.player))
                    continue;
                if (inPlayer && !slot.isActive()) continue;
                if (ItemStack.isSameItemSameTags(slot.getItem(), sample)) sources.add(slot);
            }
        } else {
            sources.add(hovered);
        }

        for (Slot s : sources) {
            ItemStack before = s.getItem().copy();
            super.slotClicked(s, s.index, 0, ClickType.QUICK_MOVE);
            // nothing moved means the destination is full for this item
            if (s.hasItem() && ItemStack.matches(s.getItem(), before)) break;
        }
        return true;
    }

    private void moveOneItem(Slot source, boolean fromPack) {
        ItemStack stack = source.getItem();
        Slot target = null;
        Slot empty = null;
        // a slot locked to this item fills first
        if (!fromPack) target = lockedTarget(stack);
        for (Slot s : target != null ? List.<Slot>of() : menu.slots) {
            boolean wanted = fromPack ? s.container == minecraft.player.getInventory() && s.isActive() :
                    s.container == menu.getPackInventory();
            if (!wanted || !s.mayPlace(stack)) continue;
            ItemStack there = s.getItem();
            if (there.isEmpty()) {
                if (empty == null) empty = s;
            } else if (ItemStack.isSameItemSameTags(there, stack) &&
                    there.getCount() < Math.min(s.getMaxStackSize(stack), there.getMaxStackSize())) {
                        target = s;
                        break;
                    }
        }
        if (target == null) target = empty;
        if (target == null) return;

        super.slotClicked(source, source.index, 0, ClickType.PICKUP);
        super.slotClicked(target, target.index, 1, ClickType.PICKUP);
        if (!menu.getCarried().isEmpty()) super.slotClicked(source, source.index, 0, ClickType.PICKUP);
    }

    // Shift-click puts an item into the open panel's slots first, when the slot accepts it
    private boolean quickMoveToOpenModule(Slot source) {
        if (!source.hasItem() || !menu.getCarried().isEmpty() || !source.mayPickup(minecraft.player)) return false;
        if (source.container != menu.getPackInventory() && source.container != minecraft.player.getInventory())
            return false;

        ItemStack stack = source.getItem();
        List<Slot> usable = new ArrayList<>();
        for (Slot target : openModuleTargets(stack)) {
            if (!target.isActive() || !target.mayPlace(stack)) continue;
            ItemStack there = target.getItem();
            if (there.isEmpty() || (ItemStack.isSameItemSameTags(there, stack) &&
                    there.getCount() < Math.min(target.getMaxStackSize(stack), stack.getMaxStackSize()))) {
                usable.add(target);
            }
        }
        if (usable.isEmpty()) return false;

        // pick up, drop into each slot that takes it, then put any rest back
        super.slotClicked(source, source.index, 0, ClickType.PICKUP);
        for (Slot target : usable) {
            if (menu.getCarried().isEmpty()) break;
            super.slotClicked(target, target.index, 0, ClickType.PICKUP);
        }
        if (!menu.getCarried().isEmpty()) super.slotClicked(source, source.index, 0, ClickType.PICKUP);
        return true;
    }

    private List<Slot> openModuleTargets(ItemStack stack) {
        List<Slot> targets = new ArrayList<>();
        if (laidOut == Panel.CRAFTING) {
            // the 9 input slots only, never the result slot
            int start = menu.getCraftingGridStart();
            if (start >= 0) {
                for (int i = 0; i < 9; i++) targets.add(menu.slots.get(start + i));
            }
        } else if (laidOut == Panel.CHARGING) {
            int start = menu.getChargingSlotStart();
            if (start >= 0) {
                for (int i = 0; i < menu.getChargingSlots(); i++) targets.add(menu.slots.get(start + i));
            }
        } else if (laidOut == Panel.TOOLBELT) {
            int start = menu.getToolbeltSlotStart();
            if (start >= 0) {
                for (int i = 0; i < ToolbeltHelper.SLOTS; i++) targets.add(menu.slots.get(start + i));
            }
        } else if (laidOut == Panel.STONECUTTING) {
            int in = menu.getStoneCutterInputSlot();
            if (in >= 0 && minecraft.level != null && !minecraft.level.getRecipeManager()
                    .getRecipesFor(RecipeType.STONECUTTING, new SimpleContainer(stack.copy()), minecraft.level)
                    .isEmpty()) {
                targets.add(menu.slots.get(in));
            }
        }
        return targets;
    }

    // exclusion areas so that J/EMI isn't overlapping
    public List<Rect2i> getExclusionAreas() {
        List<Rect2i> cached = exclusionCache;
        if (cached != null) return cached;

        List<Rect2i> areas = new ArrayList<>();
        if (hasTanks()) areas.add(new Rect2i(tankX(), topPos, TANK_MODULE_W + 1, TANK_MODULE_H + 1));
        if (scrollbar.isActive()) {
            areas.add(new Rect2i(leftPos + imageWidth - 1, topPos + GRID_TOP - OmniPackScrollbar.EDGE,
                    OmniPackScrollbar.TAB_W + 1, grid.visibleRows() * SLOT_S + OmniPackScrollbar.EDGE * 2));
        }
        int railH = railRows() * (BTN + BTN_GAP);
        areas.add(new Rect2i(railX, topPos, BTN, railH));
        if (laidOut != null) areas.add(new Rect2i(panelX, panelY, panelW + 1, panelH + 1));
        exclusionCache = List.copyOf(areas);
        return exclusionCache;
    }

    @Override
    protected boolean hasClickedOutside(double mx, double my, int guiLeft, int guiTop, int mouseButton) {
        if (hasTanks() && inRect(mx, my, tankX(), topPos, TANK_MODULE_W, TANK_MODULE_H)) return false;
        if (scrollbar.isOverTab(mx, my)) return false;

        int railH = railRows() * (BTN + BTN_GAP);
        if (mx >= railX && mx < railX + BTN && my >= guiTop && my < guiTop + railH) return false;

        if (laidOut != null) {
            if (mx >= panelX && mx < panelX + panelW && my >= panelY && my < panelY + panelH) return false;
        }

        return super.hasClickedOutside(mx, my, guiLeft, guiTop, mouseButton);
    }

    // Slot layout
    private int playerLeft() {
        return PAD + grid.playerOffset();
    }

    private void applyMainLayout() {
        int uStart = menu.getPackSlots(), uEnd = uStart + menu.getMaxUpgrades();

        scrollPx = Math.max(0, Math.min(grid.maxScroll(), scrollPx));
        int top = GRID_TOP, bottom = top + grid.visibleRows() * SLOT_S;
        partialCount = 0;
        for (int i = 0; i < uStart; i++) {
            int x = PAD + (i % grid.columns()) * SLOT_S;
            int y = top + (i / grid.columns()) * SLOT_S - scrollPx;
            if (y >= top && y + 16 <= bottom) {
                show(i, x, y);
                continue;
            }
            menu.getHideableSlot(i).hide();
            if (y + 16 > top - 1 && y < bottom && partialCount < partialSlots.length) {
                partialSlots[partialCount] = i;
                partialY[partialCount++] = y;
            }
        }

        for (int i = 0; i < 27; i++)
            show(uEnd + i, playerLeft() + (i % 9) * SLOT_S, invTop + (i / 9) * SLOT_S);

        for (int i = 0; i < 9; i++)
            show(uEnd + 27 + i, playerLeft() + i * SLOT_S, hotbarTop);
    }

    // Helpers
    private void show(int i, int x, int y) {
        menu.getHideableSlot(i).moveTo(x, y);
        menu.getHideableSlot(i).show();
    }

    private void raised(GuiGraphics g, int x, int y, int w, int h) {
        g.fill(x, y, x + w, y + 1, C_LIGHT);
        g.fill(x, y, x + 1, y + h, C_LIGHT);
        g.fill(x, y + h - 1, x + w, y + h, C_DARK);
        g.fill(x + w - 1, y, x + w, y + h, C_DARK);
    }

    private void sunken(GuiGraphics g, int x, int y, int w, int h) {
        g.fill(x, y, x + w, y + 1, C_SLOT_DARK);
        g.fill(x, y, x + 1, y + h, C_SLOT_DARK);
        g.fill(x, y + h - 1, x + w, y + h, C_LIGHT);
        g.fill(x + w - 1, y, x + w, y + h, C_LIGHT);
    }

    private void slotInset(GuiGraphics g, int x, int y) {
        g.fill(x, y, x + SLOT_S, y + SLOT_S, C_SLOT);
        g.fill(x, y, x + SLOT_S, y + 1, C_SLOT_DARK);
        g.fill(x, y, x + 1, y + SLOT_S, C_SLOT_DARK);
        g.fill(x, y + SLOT_S - 1, x + SLOT_S, y + SLOT_S, C_LIGHT);
        g.fill(x + SLOT_S - 1, y, x + SLOT_S, y + SLOT_S, C_LIGHT);
        g.fill(x + SLOT_S - 1, y, x + SLOT_S, y + 1, C_SLOT);
        g.fill(x, y + SLOT_S - 1, x + 1, y + SLOT_S, C_SLOT);
    }

    private void drawArrowShape(GuiGraphics g, int x, int cy, int color) {
        g.fill(x, cy - 2, x + 9, cy + 2, color);
        for (int i = 0; i < 6; i++) { // head
            g.fill(x + 8 + i, cy - 5 + i, x + 9 + i, cy + 5 - i, color);
        }
    }

    private void renderFluidFill(GuiGraphics g, int x, int top, int w, int fillH, Fluid fl) {
        if (fillH <= 0) return;
        if (fl == null) {
            g.fill(x, top, x + w, top + fillH, C_FLUID);
            return;
        }

        IClientFluidTypeExtensions ext = IClientFluidTypeExtensions.of(fl.getFluidType());
        TextureAtlasSprite sprite = Minecraft.getInstance()
                .getTextureAtlas(InventoryMenu.BLOCK_ATLAS)
                .apply(ext.getStillTexture());
        int tint = ext.getTintColor();
        float r = ((tint >> 16) & 0xFF) / 255f;
        float gn = ((tint >> 8) & 0xFF) / 255f;
        float b = (tint & 0xFF) / 255f;

        int bottom = top + fillH;
        g.enableScissor(x, top, x + w, bottom);
        g.setColor(r, gn, b, 1f);
        for (int yy = bottom - 16; yy > top - 16; yy -= 16) {
            g.blit(x, yy, 0, w, 16, sprite);
        }
        g.setColor(1f, 1f, 1f, 1f);
        g.disableScissor();
    }
}
