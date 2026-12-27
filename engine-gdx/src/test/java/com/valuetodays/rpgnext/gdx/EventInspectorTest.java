package com.valuetodays.rpgnext.gdx;

import com.valuetodays.rpgnext.core.content.GameSession;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class EventInspectorTest {
    @Test void inspectorObservesDialogueAndDropsOldContextOnTransfer() throws Exception {
        var inspector = new EventInspector();
        var p = new ChapterOnePlaythroughTest.Playthrough();
        var initial = p.game.snapshot();
        assertTrue(inspector.lines(p.game).isEmpty());
        inspector.toggle();
        assertTrue(inspector.lines(null).isEmpty());
        assertTrue(inspector.lines(GameSession.forChapter(p.game.content(), p.game.chapterMapContent())).isEmpty());
        assertTrue(inspector.lines(p.game).getFirst().contains("M01"));
        assertEquals(initial, p.game.snapshot());
        p.door("pharmacy_door", "M03", "player");
        p.interactRegion("patient_area");
        boolean[] saw = {false};
        p.drain(r -> {
            if (r.dialogue() != null) {
                var rows = inspector.lines(p.game);
                assertTrue(rows.contains("Event patient_scene"));
                assertTrue(rows.get(4).contains("SAY"));
                saw[0] = true;
            }
        });
        assertTrue(saw[0]);
        assertTrue(inspector.lines(p.game).contains("Event -"));
        inspector.turn(-1);
        assertTrue(inspector.lines(p.game).size() <= 13);
        p.door("exit_to_m01", "M01", "from_pharmacy");
        var rows = inspector.lines(p.game);
        assertTrue(rows.getFirst().contains("M01"));
        assertTrue(rows.get(6).contains("1/"));
        assertFalse(rows.contains("Event patient_scene"));
        inspector.toggle();
        assertTrue(inspector.lines(p.game).isEmpty());
    }
}
