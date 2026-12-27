package com.valuetodays.rpgnext.gdx;

import com.valuetodays.rpgnext.core.content.SaveFile;
import com.valuetodays.rpgnext.core.event.EventDefinition;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import static com.valuetodays.rpgnext.core.event.EventDefinition.*;
import static org.junit.jupiter.api.Assertions.*;

class StoryAuthorTest {
    @TempDir Path root;

    @Test void sampleRunsFromRealStartThroughKiteVictoryAndSave() throws Exception {
        StoryReplay.main(new String[0]);
    }

    @Test void externalFileHasItsOwnReadOnlyInputAndChecksDiskState() throws Exception {
        var script = root.resolve("本地 路线.story");
        String steps = "map M01\nparty char_a true\nsilver 0\nsaveReload\nmode EXPLORING\n";
        java.nio.file.Files.writeString(script, steps);
        StoryReplay.main(new String[] {script.toString()});
        assertEquals(steps, java.nio.file.Files.readString(script));
    }

    @Test void unknownAndMisleadingAssertionsFailAtTheirSourceLine() throws Exception {
        for (var line : List.of("setFlag child_helped true", "bag unknown 0", "equip herb false", "flag fake false",
                "actor nobody false", "checkpoint 8", "party char_b maybe", "map M02", "scan extra")) {
            var error = assertThrows(AssertionError.class,
                () -> StoryReplay.run("negative", List.of("# case", "map M01", line), root));
            assertTrue(error.getMessage().contains("negative:3 [M01] " + line));
        }
        assertThrows(IllegalArgumentException.class, () -> StoryReplay.run("empty", List.of("# only"), root));
    }

    @Test void generatedSlotsRevealOccupancyAutomaticBattleAndAnActualChoice() throws Exception {
        StoryReplay.run("exit", List.of("checkpoint 10", "enter chapter_exit chapter_finish",
            "choose cancel", "mode EXPLORING", "flag story_finished false", "saveReload",
            "enter chapter_exit chapter_finish", "choose confirm", "drain", "mode ENDING", "saveReload",
            "flag story_finished true"), root);
        var p = new ChapterOnePlaythroughTest.Playthrough();
        for (int id : List.of(2, 3, 4, 8, 9)) {
            p.game.restore(SaveFile.read(root.resolve("points/point-" + id + ".sav")));
            p.speed();
            var before = p.game.snapshot();
            var rows = StoryDiagnosis.scan(p.game);
            var report = rows.toString();
            assertEquals(before, p.game.snapshot());
            assertFalse(rows.isEmpty());
            switch (id) {
                case 2 -> {
                    assertTrue(report.contains("child_helped=false need true"));
                    assertTrue(rows.entrySet().stream().anyMatch(e -> e.getKey().startsWith("M03/npc_herbalist_default ")
                        && e.getValue().startsWith("SEPARATED")));
                }
                case 3 -> {
                    p.approachActor("innkeeper");
                    var tile = p.game.runtime().movement().position("innkeeper");
                    var entries = StoryDiagnosis.front(p.game, tile);
                    assertTrue(entries.contains("behind night_scene"), entries.toString());
                    assertEquals(1, entries.stream().filter("NPC preview"::equals).count());
                    p.interactActor("innkeeper");
                    p.expectEvent("night_scene");
                    p.drain();
                }
                case 4 -> {
                    assertTrue(rows.entrySet().stream().anyMatch(e -> e.getKey().startsWith("M03/npc_liuqinghe_treated ")
                        && e.getValue().startsWith("ABSENT")));
                    assertTrue(report.contains("USED ONCE"));
                }
                case 8, 9 -> {
                    var approach = rows.entrySet().stream().filter(e -> e.getKey().startsWith("M05/packaging_paper "))
                        .findFirst().orElseThrow().getValue();
                    assertTrue(approach.startsWith(id == 8 ? "CROSSES_ENTER" : "CLEAR"), approach);
                    assertEquals(id == 9, rows.entrySet().stream().anyMatch(e -> e.getKey().startsWith("M05/npc_shortknife_default ")
                        && e.getValue().startsWith("ABSENT")));
                    System.out.println("F13_ACCESS point=" + id + " paper=" + approach);
                }
                default -> fail("Unexpected checkpoint");
            }
        }
    }

    @Test void diagnosticMatchesFrontAndShowsEachMissingConditionWithoutConsumingEvents() throws Exception {
        var p = new ChapterOnePlaythroughTest.Playthrough();
        p.door("pharmacy_door", "M03", "player");
        var r = p.game.runtime();
        var area = r.map().regions().get("patient_area").tiles();
        p.approachInteractionTiles(area);
        var before = p.game.snapshot();
        var inspector = new EventInspector();
        inspector.toggle();
        var details = new java.util.ArrayList<String>();
        for (int i = 0; i < 6; i++) {
            details.addAll(inspector.lines(p.game));
            inspector.turn(1);
        }
        assertTrue(details.contains("? patient_scene"), details.toString());
        assertTrue(details.contains("region preview"));
        var blocked = new EventDefinition("probe", List.of(new RegionInteraction("patient_area")),
            List.of(new PartyMemberCondition("char_b", true), new MoneyCondition(500, true),
                new HeroEquipmentCondition("unworn"), new ItemCondition("herb", 99, true)),
            List.of(new Say("询问", "你好")), Eligibility.PLAYER, Repeat.REPEATABLE, 0, LockScope.ALL);
        var why = StoryDiagnosis.blockers(p.game, blocked);
        assertEquals(4, why.size(), why.toString());
        assertTrue(why.contains("hero missing unworn"));
        assertEquals(before, p.game.snapshot());
        p.interactRegion("patient_area");
        p.expectEvent("patient_scene");
        assertTrue(StoryDiagnosis.blockers(p.game, blocked).contains("BUSY"));
    }

    @Test void timelineSeparatesParallelOffsetsAndAuthoredWaitFromPlayerInput() throws Exception {
        var bundle = StoryContentBundle.load((Path) null);
        var index = StoryIndex.from(bundle);
        var end = StoryTimeline.inspect(index.nodes().get("M01/chapter_finish"));
        assertTrue(end.notes().get("18.parallel.1").contains("+0.0 s"));
        assertTrue(end.notes().get("18.parallel.2").contains("+0.0 s"));
        assertTrue(end.notes().get("19").contains("0.35 s"));
        assertTrue(end.notes().get("15").contains("确认"));
        var test = new EventDefinition("warning", List.of(new ActorInteraction("guide")), List.of(),
            List.of(new DespawnActor("guest"), new Say("来客", "远".repeat(41), "guest", null)),
            Eligibility.PLAYER, Repeat.ONCE, 0, LockScope.ALL);
        var notes = StoryTimeline.inspect(StoryIndex.describe("M01", test)).review();
        assertTrue(notes.stream().anyMatch(s -> s.contains("guest")));
        assertTrue(notes.stream().anyMatch(s -> s.contains("长对白")));
        var html = new StoryBrowser(bundle, index, null).render();
        assertTrue(html.contains("演出时间线"));
        assertTrue(html.contains("并行起点"));
        System.out.println("F13_TIMELINE events=" + index.nodes().size());
    }
}
