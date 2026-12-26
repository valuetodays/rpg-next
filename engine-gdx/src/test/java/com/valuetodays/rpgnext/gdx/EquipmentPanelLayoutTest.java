package com.valuetodays.rpgnext.gdx;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class EquipmentPanelLayoutTest {
    @Test void oneChoiceMovesDetailsUpInsteadOfReservingThreeRows() {
        var details = List.of(20f, 20f, 20f, 20f, 20f);
        var preview = List.of(20f, 20f, 20f, 20f);
        var one = EquipmentPanelLayout.plan(1, 0, 23, i -> 28, details, preview).orElseThrow();
        var three = EquipmentPanelLayout.plan(3, 1, 23, i -> 28, details, preview).orElseThrow();
        assertEquals(1, one.options().size());
        assertEquals(3, three.options().size());
        assertTrue(one.details().getFirst().top() > three.details().getFirst().top());
        verify(one);
        verify(three);
    }

    @Test void wrappedPreviewAndLongDetailUseActualHeightsAndReduceListRows() {
        // Simulated measured multi-line results, including a wrapped delta.
        var details = List.of(23f, 23f, 35f, 23f, 23f);
        var preview = List.of(30f, 48f, 23f, 23f);
        var layout = EquipmentPanelLayout.plan(7, 6, 23, i -> 32, details, preview).orElseThrow();
        assertEquals(1, layout.options().size());
        assertEquals(6, layout.start());
        assertEquals(48f, layout.preview().get(1).height());
        verify(layout);
    }

    @Test void keyboardSelectionRemainsInsideTheVisibleWindowAndImpossibleLayoutRequestsRefit() {
        for (int selected : new int[]{0, 1, 5, 9}) {
            var layout = EquipmentPanelLayout.plan(10, selected, 20, i -> 32,
                List.of(20f, 20f), List.of(20f, 20f)).orElseThrow();
            assertEquals(3, layout.options().size());
            assertTrue(selected >= layout.start() && selected < layout.start() + layout.options().size());
            verify(layout);
        }
        assertTrue(EquipmentPanelLayout.plan(1, 0, 23, i -> 32, List.of(400f), List.of(23f)).isEmpty());
    }

    private static void verify(EquipmentPanelLayout.Layout layout) {
        var rows = new ArrayList<EquipmentPanelLayout.Row>();
        rows.add(layout.heading());
        rows.addAll(layout.options());
        rows.addAll(layout.details());
        rows.addAll(layout.preview());
        assertEquals(EquipmentPanelLayout.TOP, rows.getFirst().top());
        for (int i = 1; i < rows.size(); i++) {
            assertTrue(rows.get(i).top() < rows.get(i - 1).bottom(), "Rows must not overlap");
        }
        assertTrue(rows.getLast().bottom() >= EquipmentPanelLayout.BOTTOM);
    }
}
