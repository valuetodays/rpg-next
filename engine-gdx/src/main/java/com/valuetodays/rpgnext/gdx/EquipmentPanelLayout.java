package com.valuetodays.rpgnext.gdx;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.IntToDoubleFunction;

/** Logical panel flow driven by measured wrapped text heights, not fixed row offsets. */
final class EquipmentPanelLayout {
    static final float TOP = 461;
    static final float BOTTOM = 90;
    private static final float ROW_GAP = 5;
    private static final float SECTION_GAP = 9;
    private static final int MAX_OPTIONS = 3;

    private EquipmentPanelLayout() {}

    record Row(float top, float height) {
        Row {
            if (!Float.isFinite(height) || height < 0) {
                throw new IllegalArgumentException("Invalid measured height");
            }
        }
        float bottom() { return top - height; }
    }

    record Layout(int start, Row heading, List<Row> options, List<Row> details, List<Row> preview) {
        Layout {
            options = List.copyOf(options);
            details = List.copyOf(details);
            preview = List.copyOf(preview);
        }
    }

    static Optional<Layout> plan(int count, int selected, float headingHeight, IntToDoubleFunction optionHeight,
                                 List<Float> details, List<Float> preview) {
        if (count <= 0 || selected < 0 || selected >= count) {
            throw new IllegalArgumentException("Invalid equipment choice");
        }
        for (int visible = Math.min(MAX_OPTIONS, count); visible >= 1; visible--) {
            int start = Math.clamp(selected - visible / 2, 0, count - visible);
            var heading = new Row(TOP, headingHeight);
            float top = heading.bottom() - SECTION_GAP;
            var optionRows = new ArrayList<Row>();
            for (int i = start; i < start + visible; i++) {
                var row = new Row(top, (float) optionHeight.applyAsDouble(i));
                optionRows.add(row);
                top = row.bottom() - ROW_GAP;
            }
            top -= SECTION_GAP - ROW_GAP;
            var detailRows = rows(top, details);
            top = after(detailRows, top) - SECTION_GAP;
            var previewRows = rows(top, preview);
            if (after(previewRows, top) >= BOTTOM) {
                return Optional.of(new Layout(start, heading, optionRows, detailRows, previewRows));
            }
        }
        return Optional.empty();
    }

    private static List<Row> rows(float top, List<Float> heights) {
        var result = new ArrayList<Row>();
        for (float height : heights) {
            var row = new Row(top, height);
            result.add(row);
            top = row.bottom() - ROW_GAP;
        }
        return result;
    }

    private static float after(List<Row> rows, float defaultTop) {
        return rows.isEmpty() ? defaultTop : rows.getLast().bottom();
    }
}
