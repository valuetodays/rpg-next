package com.valuetodays.rpgnext.gdx;

import com.valuetodays.rpgnext.core.GroundAnchor;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

/** A complete drawable entity. All parts use offsets from one ground anchor. */
record RenderEntity(String id, GroundAnchor anchor, List<Part> parts) {
    static final Comparator<RenderEntity> DRAW_ORDER =
        Comparator.comparingDouble((RenderEntity e) -> e.anchor.y()).reversed()
            .thenComparing(RenderEntity::id);

    record Part(float x,float y,float width,float height,float red,float green,float blue) {
        Part {
            if (!Float.isFinite(x) || !Float.isFinite(y) ||
                !Float.isFinite(width) || !Float.isFinite(height) || width <= 0 || height <= 0) {
                throw new IllegalArgumentException("Invalid visual part");
            }
        }
    }
    record Bounds(float x,float y,float width,float height) {}

    RenderEntity {
        Objects.requireNonNull(anchor);
        if (id == null || id.isBlank()) {
            throw new IllegalArgumentException("Missing entity ID");
        }
        parts = List.copyOf(parts);
        if (parts.isEmpty()) {
            throw new IllegalArgumentException("Entity must have visual parts");
        }
    }

    Bounds bounds() {
        float left=Float.POSITIVE_INFINITY, bottom=Float.POSITIVE_INFINITY;
        float right=Float.NEGATIVE_INFINITY, top=Float.NEGATIVE_INFINITY;
        for (Part p : parts) {
            left=Math.min(left,p.x()); bottom=Math.min(bottom,p.y());
            right=Math.max(right,p.x()+p.width()); top=Math.max(top,p.y()+p.height());
        }
        return new Bounds(anchor.x()+left,anchor.y()+bottom,right-left,top-bottom);
    }
}
