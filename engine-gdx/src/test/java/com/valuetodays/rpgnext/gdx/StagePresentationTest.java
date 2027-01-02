package com.valuetodays.rpgnext.gdx;

import com.valuetodays.rpgnext.core.event.EventDefinition.Say;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;

class StagePresentationTest {
    @TempDir Path root;

    @Test void firstDiagnosisBeforeJoiningUsesIdentityAndClearsForChild() throws Exception {
        var bundle = QuestHandoffTest.presentationCandidate(root.resolve("early"));
        var art = bundle.art().characterArt();
        var p = new ChapterOnePlaythroughTest.Playthrough(bundle);
        p.door("pharmacy_door", "M03", "player");
        p.interactRegion("patient_area");
        p.expectEvent("patient_scene");
        var lines = new ArrayList<Say>();
        p.drain(r -> {
            if (r.dialogue() != null) {
                lines.add(r.dialogue());
            }
        });
        assertEquals("柳清禾", lines.getFirst().speaker());
        assertEquals("char_b", lines.getFirst().portraitActor());
        var stage = bundle.art().dialogueStage();
        var bust = stage.speaker(art, lines.getFirst().portraitActor());
        assertEquals("illustrations/char_b_full.png", bust.path());
        assertNull(stage.speaker(art, lines.get(1).portraitActor()));
        assertEquals("char_b", lines.get(2).portraitActor());
        assertNull(stage.speaker(art, null));
        assertEquals(art.portrait("char_b", null), art.portrait("char_b", "UNAVAILABLE"));
        assertEquals("char_b_worried", art.portrait("char_b", "WORRIED"));
        assertSame(bust, stage.speaker(art, lines.get(2).portraitActor()));
    }

    @Test void everyNamedLeadLineHasStableIdentity() throws Exception {
        var bundle = QuestHandoffTest.presentationCandidate(root.resolve("all"));
        int count = 0;
        for (var map : bundle.chapter().catalog().maps().values()) {
            for (var event : map.events()) {
                for (var action : event.actions()) {
                    if (action instanceof Say line && List.of("柳清禾", "沈舟").contains(line.speaker())) {
                        assertEquals(line.speaker().equals("柳清禾") ? "char_b" : "char_a", line.portraitActor(), event.id());
                        count++;
                    }
                }
            }
        }
        assertEquals(361, count);
    }

    @Test void mirroredFootAndSourceFrameSurviveEnlargement() throws Exception {
        var bundle = QuestHandoffTest.presentationCandidate(root.resolve("battle"));
        for (String id : List.of("char_a", "char_b", "chapter_club", "chapter_shortknife")) {
            for (var action : List.of(BattleActorAssets.Action.IDLE, BattleActorAssets.Action.ATTACK,
                    BattleActorAssets.Action.HIT, BattleActorAssets.Action.DOWN)) {
                for (boolean flip : List.of(true, false)) {
                    var raw = bundle.battleActors().draw(id, new BattleActorAssets.State(action, .1), 400, 300, flip);
                    assertNotNull(raw, id + action);
                    var draw = BattleStageLayout.stage(raw, 400, 300, 1);
                    assertEquals(72, draw.width());
                    assertEquals(108, draw.height());
                    assertEquals(364f, draw.x());
                    assertEquals(298f, draw.y());
                    assertEquals(flip, draw.flipX());
                    assertSame(raw.frame(), draw.frame());
                }
            }
        }
    }

    @Test void formationsLeaveCommandsRailsAndOpponentsClearDuringLunge() {
        for (int count = 1; count <= 3; count++) {
            for (int i = 0; i < count; i++) {
                var a = BattleStageLayout.place(true, i, count);
                var b = BattleStageLayout.place(false, i, count);
                assertEquals(960f, a.footX() + b.footX());
                assertTrue(a.footX() - 36 > a.railX() + 232);
                assertTrue(a.footX() + BattleStageLayout.LUNGE + 36 < 480);
                assertTrue(a.footY() - 5 > 184 && a.footY() + 106 < 484);
                assertTrue(a.railTop() <= 484 && a.railTop() - 92 > 184);
                assertEquals(a.footY() + 50, a.effectY());
                for (int j = 0; j < i; j++) {
                    var other = BattleStageLayout.place(true, j, count);
                    assertTrue(Math.abs(other.footY() - a.footY()) >= 108
                        || Math.abs(other.footX() - a.footX()) >= 72 + BattleStageLayout.LUNGE);
                }
            }
        }
    }
}
