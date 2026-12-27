package com.valuetodays.rpgnext.gdx;

/** Logical 960 x 540 coordinates. Status rails flank the action, never the sprites. */
final class BattleStageLayout {
    static final int LUNGE = 12;
    record Place(float footX, float footY, float railX, float railTop, float scale) {
        float effectY() {
            return footY + 50 * scale;
        }
    }

    static Place place(boolean ally, int index, int count) {
        if (index < 0 || index >= count) {
            throw new IllegalArgumentException("Invalid formation index");
        }
        // Alternate depth columns so three 108-high actors fit without overlapping.
        float scale = Math.min(1f, 3f / count);
        float x = count == 1 ? 356 : index % 2 == 0 ? 303 : 399;
        float y = 284 + ((count - 1) / 2f - index) * (count == 2 ? 132 : 84) * scale;
        float top = 384 + ((count - 1) / 2f - index) * 98 * scale;
        return new Place(ally ? x : 960 - x, y, ally ? 16 : 712, top, scale);
    }

    /** Scale around the authored foot, including mirrored and off-centre anchors. */
    static BattleActorAssets.Draw stage(BattleActorAssets.Draw draw, float x, float y, float scale) {
        float factor = Math.min(72f / draw.width(), 108f / draw.height()) * scale;
        return new BattleActorAssets.Draw(draw.image(), draw.frame(),
            x + (draw.x() - x) * factor, y + (draw.y() - y) * factor,
            Math.round(draw.width() * factor), Math.round(draw.height() * factor), draw.flipX());
    }
}
