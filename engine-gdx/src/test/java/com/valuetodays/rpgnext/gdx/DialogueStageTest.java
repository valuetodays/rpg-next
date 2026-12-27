package com.valuetodays.rpgnext.gdx;

import java.nio.file.Path;
import java.util.HashMap;
import java.util.Properties;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;

class DialogueStageTest {
    @TempDir Path root;

    @Test void actualFirstMeetingTransitionsFromDiagnosisToPairWithoutLeaking() throws Exception {
        var bundle = IntegratedPlaytestTest.assembled(root);
        var art = bundle.art();
        var p = new ChapterOnePlaythroughTest.Playthrough(bundle);
        p.door("pharmacy_door", "M03", "player");
        p.interactRegion("patient_area");
        p.expectEvent("patient_scene");
        var frames = new HashMap<Integer, DialogueStage.Frame>();
        p.drain(r -> {
            var line = r.dialogue();
            if (line != null) {
                var e = r.activeEvent();
                var cue = new DialogueStage.Cue(r.map().id(), e.eventId(), e.actionIndex());
                frames.put(e.actionIndex() + 1, art.dialogueStage().frame(art.characterArt(), cue,
                    art.identityForActor(line.portraitActor()), line.expression()));
            }
        });
        assertNull(frames.get(4).right());
        assertTrue(frames.containsKey(5));
        assertNull(frames.get(5));
        assertTrue(frames.get(15).left().speaking());
        assertFalse(frames.get(15).right().speaking());
        assertFalse(frames.get(16).left().speaking());
        assertTrue(frames.get(16).right().speaking());
        assertEquals(frames.get(15).left().art(), frames.get(16).left().art());
        assertEquals(frames.get(15).right().art(), frames.get(16).right().art());
        assertNull(art.dialogueStage().frame(art.characterArt(), null, "char_a", null).right());
        assertNull(art.dialogueStage().frame(art.characterArt(), null, null, null));
    }

    @Test void authoredSwapSupportsThirdListenerAndGuardsMismatchedLines() throws Exception {
        var bundle = QuestHandoffTest.presentationCandidate(root.resolve("three"));
        var art = bundle.art().characterArt();
        var catalog = bundle.chapter().catalog();
        var props = new Properties();
        String key = "dialoguePair.M03.patient_scene";
        props.setProperty(key, "char_a,char_b:15;char_d,char_b:16");
        var stage = DialogueStage.parse(props, catalog, art, bundle.art().actorIdentities());
        assertTrue(props.isEmpty());
        var cue = new DialogueStage.Cue("M03", "patient_scene", 15);
        var frame = stage.frame(art, cue, "char_b", "WORRIED");
        assertEquals(art.speaker("char_d", null), frame.left().art());
        assertEquals(art.speaker("char_b", "WORRIED"), frame.right().art());
        assertNull(stage.frame(art, cue, "char_a", null).right());
        for (String bad : new String[]{"char_a,char_a:15", "char_b,char_d:15", "char_a,char_b:5",
                "char_a,char_b:15,15", "char_a,missing:15", "char_a,char_b:0"}) {
            props.setProperty(key, bad);
            assertThrows(IllegalArgumentException.class, () ->
                DialogueStage.parse(props, catalog, art, bundle.art().actorIdentities()), bad);
        }
    }
}
