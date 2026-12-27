package com.valuetodays.rpgnext.gdx;

import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;

class VariableStoryTest {
    @TempDir Path root;

    private static StoryContentBundle practice(String comparison, String op, String value) throws Exception {
        return WhenIntegrationTest.fixture(text -> text.replace("map.M01.events=", "map.M01.events=practice_visit,")
            + "\n" + StoryCompatibility.VISITS + """
            map.M01.event.practice_visit.triggers=ACTOR:zhou
            map.M01.event.practice_visit.conditions=
            map.M01.event.practice_visit.when=ifvar practice_visits %s
            map.M01.event.practice_visit.actions=3
            map.M01.event.practice_visit.action.1.type=SAY
            map.M01.event.practice_visit.action.1.speaker=周师傅
            map.M01.event.practice_visit.action.1.text=今天也来练手吗？
            map.M01.event.practice_visit.action.2.type=CONFIRM
            map.M01.event.practice_visit.action.2.prompt=记下这次练习吗？
            map.M01.event.practice_visit.action.3.type=%s
            map.M01.event.practice_visit.action.3.id=practice_visits
            map.M01.event.practice_visit.action.3.value=%s
            map.M01.event.practice_visit.repeat=REPEATABLE
            map.M01.event.practice_visit.priority=200
            map.M01.event.practice_visit.lock=ALL
            """.formatted(comparison, op, value));
    }

    @Test void realInputCancellationTransferDiskReloadSecondCommitThenFallback() throws Exception {
        var bundle = practice("< 2", "ADD_VAR", "1");
        StoryReplay.run("practice.story", List.of("var practice_visits 0",
            "talk zhou practice_visit", "choose cancel", "drain", "var practice_visits 0",
            "talk zhou practice_visit", "choose confirm", "drain", "var practice_visits 1",
            "door inn_door M02 player", "saveReload", "var practice_visits 1",
            "door exit_to_m01 M01 from_inn", "var practice_visits 1",
            "talk zhou practice_visit", "choose confirm", "drain", "var practice_visits 2",
            "talk zhou npc_zhou_default", "drain", "saveReload", "var practice_visits 2"), root, bundle);
        var index = StoryIndex.from(bundle);
        var n = index.nodes().get("M01/practice_visit");
        var html = new StoryBrowser(bundle, index, null).render();
        assertTrue(html.contains("practice_visits 初值 0 范围 0 … 2"));
        assertTrue(html.contains("ifvar practice_visits &lt; 2"));
        assertEquals(1, n.variableReads().size());
        assertEquals(1, n.variableWrites().size());
        assertTrue(index.incoming(n.key()).stream().anyMatch(l -> l.via().contains("practice_visits")));
        assertFalse(StoryAudit.check(bundle, index).stream().anyMatch(f -> f.event().equals(n.key())));
        System.out.println("F14_REPLAY cancel=0 confirm=1 map_and_disk=1 second=2 fallback=2");
    }

    @Test void diagnosticAndReplayReadsDoNotWriteAndSetAndSubtractAreParsed() throws Exception {
        var bundle = practice(">= -1", "SET_VAR", "2");
        var p = new ChapterOnePlaythroughTest.Playthrough(bundle);
        p.approachActor("zhou");
        var before = p.game.snapshot();
        var detail = StoryDiagnosis.front(p.game, p.game.runtime().movement().position("zhou"));
        assertTrue(detail.stream().anyMatch(line -> line.contains("value=0")), detail.toString());
        assertEquals(before, p.game.snapshot());
        assertTrue(StoryAudit.check(bundle, StoryIndex.from(bundle)).stream()
            .anyMatch(f -> f.code().equals("CONSTANT") && f.event().equals("M01/practice_visit")));
        assertThrows(AssertionError.class, () -> StoryReplay.run("unknown", List.of("var missing 0"), root, bundle));
        assertThrows(AssertionError.class, () -> StoryReplay.run("write", List.of("setVar practice_visits 1"), root, bundle));
        StoryReplay.run("set", List.of("talk zhou practice_visit", "choose confirm", "drain", "var practice_visits 2"),
            root, bundle);
        var sub = practice("== 0", "SUB_VAR", "0");
        StoryReplay.run("subtract", List.of("talk zhou practice_visit", "choose confirm", "drain", "var practice_visits 0",
            "complete practice_visit"), root, sub);
    }

    @Test void invalidSchemaReferencesOperandsAndComparisonsCannotLoad() {
        String v = StoryCompatibility.VISITS;
        for (String invalid : List.of(v.replace("variables=practice_visits", "variables=practice_visits,practice_visits"),
                v.replace("practice_visits", "child_helped"), v.replace("initial=0", "initial=3"),
                v.replace("min=0", "min=-2147483649"), v.replace("variable.practice_visits.min=0", ""),
                v + "variable.orphan.max=1\n", v.replace("practice_visits", "bad-id"))) {
            assertThrows(IllegalArgumentException.class, () -> StoryCompatibility.variablePack(invalid), invalid);
        }
        for (String bad : List.of("= 0", "!=0", ">= +1", "< 2147483648", "< 2 AND ifvar missing == 0")) {
            assertThrows(IllegalArgumentException.class, () -> practice(bad, "SET_VAR", "1"), bad);
        }
        assertThrows(IllegalArgumentException.class, () -> practice("<= 2", "SET_VAR", "3"));
        assertThrows(IllegalArgumentException.class, () -> practice("!= 2", "SUB_VAR", "-1"));
    }

    @Test void externalReplaySelectsTheRequestedPackWithoutEditingIt() throws Exception {
        var dir = root.resolve("external");
        StoryContentBundle.exportBundled(dir);
        var chapter = dir.resolve(StoryContentBundle.manifest(StoryContentBundle.directory(dir)).chapter());
        String original = java.nio.file.Files.readString(chapter) + "\n" + StoryCompatibility.VISITS;
        java.nio.file.Files.writeString(chapter, original);
        var script = java.nio.file.Files.writeString(root.resolve("variable.story"),
            "var practice_visits 0\nsaveReload\nvar practice_visits 0\n");
        StoryReplay.main(new String[] {script.toString(), dir.toString()});
        assertEquals(original, java.nio.file.Files.readString(chapter));
        assertFalse(java.nio.file.Files.exists(dir.resolve("round-trip.sav")));
    }

    @Test void diskCompatibilityMatrix() throws Exception {
        StoryCompatibility.variableMatrix(root);
    }
}
