package com.valuetodays.rpgnext.gdx;

/** Stable authored IDs; private-use characters are internal layout tokens, never authored Unicode icons. */
enum DialogueIcon {
    COIN("coin", '\uE100', "银两", UiRichText.Tone.YELLOW),
    MEDICINE("medicine", '\uE101', "药品", UiRichText.Tone.MEDICINE),
    QUEST("quest", '\uE102', "任务", UiRichText.Tone.BLUE);

    private final String id;
    private final char glyph;
    private final String label;
    private final UiRichText.Tone tone;

    DialogueIcon(String id, char glyph, String label, UiRichText.Tone tone) {
        this.id = id;
        this.glyph = glyph;
        this.label = label;
        this.tone = tone;
    }

    char glyph() { return glyph; }
    String label() { return label; }
    UiRichText.Tone tone() { return tone; }

    static DialogueIcon byId(String id) {
        for (var icon : values()) {
            if (icon.id.equals(id)) {
                return icon;
            }
        }
        throw new IllegalArgumentException("Unknown dialogue icon: " + id);
    }

    static DialogueIcon forGlyph(int glyph) {
        return switch (glyph) {
            case '\uE100' -> COIN;
            case '\uE101' -> MEDICINE;
            case '\uE102' -> QUEST;
            default -> null;
        };
    }
}
