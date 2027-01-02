package com.valuetodays.rpgnext.gdx;

/** Logical coordinates in the 960 x 540 story viewport, above the unchanged bottom bar. */
record PropPanelLayout(float width, float height, float icon, float titleHeight) {
    private static final float INSET = 16;
    private static final float GAP = 10;

    static float textWidth(float natural, int pass) {
        float limit = switch (pass) {
            case 0 -> 448;
            case 1 -> 624;
            default -> 848;
        };
        return Math.min(limit, Math.max(168, (float) Math.ceil(natural) + 4));
    }

    static PropPanelLayout measure(float textWidth, float titleHeight, float bodyHeight) {
        float text = titleHeight + bodyHeight + 2 * (INSET + GAP);
        float icon = Math.max(48, Math.min(76, 360 - text));
        return new PropPanelLayout(textWidth + 2 * INSET, text + icon, icon, titleHeight);
    }

    float left() { return (960 - width) / 2; }
    float bottom() { return 326 - height / 2; }
    float iconLeft() { return (960 - icon) / 2; }
    float iconBottom() { return bottom() + height - INSET - icon; }
    float titleTop() { return iconBottom() - GAP; }
    float bodyTop() { return titleTop() - titleHeight - GAP; }
    float textLeft() { return left() + INSET; }
}
