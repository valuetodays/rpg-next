package com.valuetodays.rpgnext.gdx;

import com.valuetodays.rpgnext.core.event.EventDefinition;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import static com.valuetodays.rpgnext.core.event.EventDefinition.*;
import static org.junit.jupiter.api.Assertions.*;

class StoryIndexTest {
    @Test void indexMatchesEveryRealMapAndFindsTheFirstDiagnosisBothWays(@TempDir Path root) throws Exception {
        for (var bundle : List.of(StoryContentBundle.load((Path) null), IntegratedPlaytestTest.assembled(root))) {
            var index = StoryIndex.from(bundle);
            for (var map : bundle.chapter().catalog().maps().values()) {
                assertEquals(map.events(), index.nodes().values().stream()
                    .filter(n -> n.map().equals(map.id())).map(StoryIndex.Node::event).toList());
            }
            var first = index.nodes().get("M03/patient_scene");
            assertTrue(first.steps().stream().anyMatch(s -> s.action() instanceof Say));
            assertTrue(index.nodes().get("M02/night_scene").actors().contains("innkeeper"));
            var edge = index.outgoing(first.key()).stream().filter(e -> e.to().equals("M02/night_scene")
                && e.via().contains("child_helped=true")).findFirst().orElseThrow();
            assertTrue(index.incoming(edge.to()).contains(edge));
            assertFalse(index.outgoing(first.key()).stream().anyMatch(e -> e.to().equals("M02/night_scene_locked")
                && e.via().contains("child_helped")));
            var warnings = StoryAudit.check(bundle, index);
            System.out.println("STORY_INDEX " + bundle.manifest().revision() + " events=" + index.nodes().size()
                + " links=" + index.links().size() + " warnings=" + warnings.size());
            warnings.forEach(System.out::println);
        }
    }

    private static StoryIndex.Node node(Condition... conditions) {
        return StoryIndex.describe("probe", new EventDefinition("test", List.of(new ActorInteraction("npc")),
            List.of(conditions), List.of(new Say("NPC", "test")), Eligibility.PLAYER,
            Repeat.REPEATABLE, 0, LockScope.PARTICIPANTS));
    }

    @Test void onlyDefiniteConjunctionConflictsFail() {
        var problem = assertThrows(IllegalArgumentException.class, () -> StoryAudit.validate(
            node(new FlagCondition("gate", false), new FlagCondition("gate", true))));
        assertTrue(problem.getMessage().contains("probe/test"));
        assertTrue(problem.getMessage().contains("gate"));
        assertThrows(IllegalArgumentException.class, () -> StoryAudit.validate(
            node(new PartyMemberCondition("a", true), new PartyMemberCondition("a", false))));
        assertThrows(IllegalArgumentException.class, () -> StoryAudit.validate(
            node(new MoneyCondition(5, true), new MoneyCondition(5, false))));
        assertThrows(IllegalArgumentException.class, () -> StoryAudit.validate(
            node(new ItemCondition("sword", 2, true), new ItemCondition("sword", 1, false))));
        StoryAudit.validate(node(new ItemCondition("sword", 1, true), new ItemCondition("sword", 2, false),
            new HeroEquipmentCondition("sword")));
    }

    @Test void cyclesAreLocalAndNeverAssumedToProveDeadlock() {
        var graph = Map.of("a", Set.of("b"), "b", Set.of("a", "c"), "d", Set.of("a"));
        assertTrue(StoryAudit.cycles(graph, "a"));
        assertFalse(StoryAudit.cycles(graph, "d"));
        assertFalse(StoryAudit.cycles(graph, "c"));
    }

    @Test void debugRoomIncludesChoiceChildrenAndRetainsActionNumbers() throws Exception {
        var index = StoryIndex.from(DebugRoomLauncher.content());
        var step = index.nodes().values().stream().flatMap(n -> n.steps().stream())
            .filter(s -> s.action() instanceof DialogueChoice).findFirst().orElseThrow();
        var choice = (DialogueChoice) step.action();
        assertTrue(index.nodes().values().stream().flatMap(n -> n.steps().stream())
            .anyMatch(s -> s.path().equals(step.path() + "." + choice.options().getFirst().id() + ".1")));
    }
}
