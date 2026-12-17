package com.astrogreg.gregpacks.common.data.inventory;

/** Client-side geometry only. Slot indices always follow the menu's storage order. */
record PackGridLayout(int columns, int rows, int visibleRows, int labelHeight, int top) {

    static final int SLOT_SIZE = 18;
    static final int PAD = 7;
    static final int GRID_TOP = PAD + 10;
    static final int LABEL_HEIGHT = 14;
    private static final int PLAYER_COLUMNS = 9;
    private static final int TARGET_ROWS = 9;
    private static final int CLASSIC_MARGIN = 16;
    private static final int COMPACT_GAP = 2;
    private static final int FIXED_HEIGHT = GRID_TOP + 4 * SLOT_SIZE + 4 + PAD;
    // EMI centers its search box at the bottom of the screen, independent of exclusion areas.
    private static final int SEARCH_SPACE = 23;
    private static final int SIDEBAR_SPACE = 4 * SLOT_SIZE + 4;

    static PackGridLayout fit(int slots, int width, int height, int tankWidth, int scrollbarWidth,
                              boolean adaptive, int configuredRows, boolean emi) {
        int search = adaptive && emi ? SEARCH_SPACE : 0;
        int label = search > 0 ? COMPACT_GAP : LABEL_HEIGHT;
        int margin = adaptive ? search : CLASSIC_MARGIN;
        int limit = Math.max(1, (height - margin - FIXED_HEIGHT - label) / SLOT_SIZE);
        if (!adaptive && configuredRows > 0) limit = Math.min(limit, configuredRows);

        int columns = PLAYER_COLUMNS;
        if (adaptive) {
            int preferred = Math.max(PLAYER_COLUMNS, ceilDiv(slots, TARGET_ROWS));
            int available = width - Math.max(tankWidth, emi ? SIDEBAR_SPACE : 0);
            columns = Math.max(PLAYER_COLUMNS, Math.min(preferred, available / SLOT_SIZE));
            if (ceilDiv(slots, columns) > limit) {
                columns = Math.max(PLAYER_COLUMNS, Math.min(preferred, (available - scrollbarWidth) / SLOT_SIZE));
            }
        }

        int rows = ceilDiv(slots, columns);
        int visible = Math.min(rows, limit);
        int spare = height - FIXED_HEIGHT - visible * SLOT_SIZE;
        if (spare >= LABEL_HEIGHT + search) label = LABEL_HEIGHT;
        int free = spare - label;
        int top = Math.max(0, Math.min(free / 2, free - search));
        return new PackGridLayout(columns, rows, visible, label, top);
    }

    private static int ceilDiv(int n, int d) {
        return (n + d - 1) / d;
    }

    int playerOffset() {
        return (columns - PLAYER_COLUMNS) * SLOT_SIZE / 2;
    }

    int maxScroll() {
        return (rows - visibleRows) * SLOT_SIZE;
    }
}
