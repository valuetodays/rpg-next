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
        var frames = new HashMap<Integer, StaticImageAssets.Draw>();
        p.drain(r -> {
            var line = r.dialogue();
            if (line != null) {
                var e = r.activeEvent();
                frames.put(e.actionIndex() + 1, art.dialogueStage().speaker(art.characterArt(),
                    art.identityForActor(line.portraitActor())));
            }
        });
        var a = art.dialogueStage().speaker(art.characterArt(), "char_a");
        var b = art.dialogueStage().speaker(art.characterArt(), "char_b");
        assertNotNull(a);
        assertNotNull(b);
        assertSame(b, frames.get(4));
        assertTrue(frames.containsKey(5));
        assertNull(frames.get(5));
        assertSame(a, frames.get(15));
        assertSame(b, frames.get(16));
        assertEquals(24f, a.x());
        assertEquals(a.x(), b.x());
        assertNull(art.dialogueStage().legacyPair(new DialogueStage.Cue("M03", "patient_scene", 14)));
        assertNull(art.dialogueStage().speaker(art.characterArt(), null));
    }

    @Test void worriedAndNeutralShareOneCropAcrossActualNightSceneLines() throws Exception {
        var bundle = IntegratedPlaytestTest.assembled(root);
        var art = bundle.art();
        var actions = bundle.chapter().catalog().map("M02").events().stream()
            .filter(e -> e.id().equals("night_scene")).findFirst().orElseThrow().actions();
        var draws = new HashMap<Integer, StaticImageAssets.Draw>();
        for (int number : new int[]{38, 39, 40, 47}) {
            var line = (com.valuetodays.rpgnext.core.event.EventDefinition.Say) actions.get(number - 1);
            var actor = art.identityForActor(line.portraitActor());
            var draw = art.dialogueStage().speaker(art.characterArt(), actor);
            assertEquals("illustrations/" + (number % 2 == 0 ? "char_b" : "char_a") + "_full.png", draw.path());
            assertEquals(24f, draw.x());
            assertEquals(240f, draw.height(), .001f);
            assertEquals(draw.width() / draw.height(), (float) draw.region().width() / draw.region().height(), .001f);
            if (number <= 40) {
                assertEquals("WORRIED", line.expression());
                assertTrue(art.characterArt().portrait(actor, line.expression()).endsWith("_worried"));
            }
            draws.put(number, draw);
        }
        assertSame(draws.get(38), draws.get(40));
        assertSame(draws.get(39), draws.get(47));
        var third = art.dialogueStage().speaker(art.characterArt(), "char_d");
        assertEquals(24f, third.x());
        assertEquals(240f, third.height(), .001f);
        assertNull(art.dialogueStage().speaker(art.characterArt(), "innkeeper"));
    }

    @Test void sourceCropIsRegionalAndRejectsInvalidOrOverflowingCoordinates() {
        var region = new StaticImageAssets.Rect(32, 64, 100, 160);
        assertEquals(new StaticImageAssets.Rect(34, 65, 98, 80), DialogueStage.crop(region, "2,1,98,80"));
        for (String bad : new String[]{"0,1,2", "-1,2,3,4", "0,0,0,1", "1,1,100,160", "2147483647,1,1,1"}) {
            assertThrows(IllegalArgumentException.class, () -> DialogueStage.crop(region, bad));
        }
    }

    @Test void authoredSwapSupportsThirdListenerAndGuardsMismatchedLines() throws Exception {
        var bundle = QuestHandoffTest.presentationCandidate(root.resolve("three"));
        var art = bundle.art().characterArt();
        var catalog = bundle.chapter().catalog();
        var props = new Properties();
        String key = "dialoguePair.M03.patient_scene";
        props.setProperty(key, "char_a,char_b:15;char_d,char_b:16");
        var stage = DialogueStage.parse(props, catalog, art, bundle.art().actorIdentities(), bundle.art().staticImages());
        assertTrue(props.isEmpty());
        var cue = new DialogueStage.Cue("M03", "patient_scene", 15);
        assertEquals(new DialogueStage.Pair("char_a", "char_b"),
            stage.legacyPair(new DialogueStage.Cue("M03", "patient_scene", 14)));
        assertEquals(new DialogueStage.Pair("char_d", "char_b"), stage.legacyPair(cue));
        assertEquals("illustrations/char_b_full.png", stage.speaker(art, "char_b").path());
        assertEquals("illustrations/char_a_full.png", stage.speaker(art, "char_a").path());
        for (String bad : new String[]{"char_a,char_a:15", "char_b,char_d:15", "char_a,char_b:5",
                "char_a,char_b:15,15", "char_a,missing:15", "char_a,char_b:0"}) {
            props.setProperty(key, bad);
            assertThrows(IllegalArgumentException.class, () ->
                DialogueStage.parse(props, catalog, art, bundle.art().actorIdentities(), bundle.art().staticImages()), bad);
        }
    }
}
