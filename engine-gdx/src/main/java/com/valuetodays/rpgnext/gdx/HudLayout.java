package com.valuetodays.rpgnext.gdx;

/** Debug HUD layout in logical UI units; input/viewport bounds remain raw pixels. */
record HudLayout(float scale, int columns, int rowsPerColumn, int visibleRows,
                 int panelPixels, int windowHeight) {
    static final int LINE_HEIGHT = 20;
    static final int PADDING = 12;
    static final int TOTAL_LINES = 21;
    static final int LEFT_LINES = 12;

    static HudLayout of(int width, int height, double systemScale, boolean visible) {
        if (width <= 0 || height <= 0) {
            throw new IllegalArgumentException("Invalid window size");
        }
        float scale = normalizeScale(systemScale);
        int columns = width / scale >= 1240 ? 2 : 1;
        int rows = columns == 2 ? LEFT_LINES : TOTAL_LINES;
        // Keep space for the map even in short windows; page the HUD instead of shrinking text.
        int budget = Math.max(0, Math.min(height - 1, (int) (height * .60)));
        int visibleRows = visible ? Math.min(rows, Math.max(0,
            (int) Math.floor((budget / scale - 2 * PADDING) / LINE_HEIGHT))) : 0;
        int panel = visibleRows == 0 ? 0 :
            Math.min(budget, Math.round((2 * PADDING + visibleRows * LINE_HEIGHT) * scale));
        return new HudLayout(scale, columns, rows, visibleRows, panel, height);
    }

    static float normalizeScale(double scale) {
        if (!Double.isFinite(scale) || scale <= 0) {
            return 1f;
        }
        return (float) Math.max(.5, Math.min(4, scale));
    }

    int reservePixels(boolean reserved) {
        return reserved ? panelPixels : 0;
    }

    boolean overHud(int topLeftY) {
        return topLeftY >= 0 && topLeftY < panelPixels;
    }

    int maxOffset() {
        return Math.max(0, rowsPerColumn - visibleRows);
    }

    int page(int offset, int direction) {
        return Math.clamp(offset + direction * Math.max(1, visibleRows), 0, maxOffset());
    }
}
