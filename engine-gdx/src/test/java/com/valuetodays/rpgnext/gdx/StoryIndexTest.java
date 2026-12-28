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

    @Test void skillSourcesLinkExactCharacterAndSkillWithoutClaimingMandatoryDependency() {
        var skill = new com.valuetodays.rpgnext.core.event.StoryStateCondition.SkillCondition("char_a", "trial_study");
        var writer = StoryIndex.describe("probe", new EventDefinition("teacher", List.of(new ActorInteraction("npc")),
            List.of(), List.of(new LearnSkill("char_a", "trial_study", null)), Eligibility.PLAYER,
            Repeat.ONCE, 10, LockScope.ALL));
        var other = StoryIndex.describe("probe", new EventDefinition("other", List.of(new ActorInteraction("npc")),
            List.of(), List.of(new LearnSkill("char_b", "trial_study", null)), Eligibility.PLAYER,
            Repeat.ONCE, 5, LockScope.ALL));
        var reader = node(skill);
        assertTrue(reader.actors().contains("char_a"));
        assertTrue(writer.actors().contains("char_a"));
        var when = new When("choice.probe", skill.toString(),
            new com.valuetodays.rpgnext.core.event.ConditionExpression.Atom(skill, 1));
        var chooser = StoryIndex.describe("probe", new EventDefinition("choice", List.of(new ActorInteraction("npc")),
            List.of(), List.of(new DialogueChoice("Ask", List.of(
                new DialogueOption("learned", "Learned", List.of(new Say("NPC", "yes")), when, ChoiceUnavailable.HIDE, null),
                new DialogueOption("fallback", "Leave", List.of(new Say("NPC", "bye")))))),
            Eligibility.PLAYER, Repeat.REPEATABLE, 0, LockScope.ALL));
        assertTrue(chooser.actors().contains("char_a"));
        var links = StoryIndex.dependencies(Map.of(writer.key(), writer, reader.key(), reader,
            other.key(), other, chooser.key(), chooser));
        assertEquals(Set.of(new StoryIndex.Link(writer.key(), reader.key(), "武学可能来源 " + skill),
            new StoryIndex.Link(writer.key(), chooser.key(), "对白分支 1.learned 武学可能来源 " + skill)), Set.copyOf(links));
        assertThrows(IllegalArgumentException.class, () -> StoryAudit.validate(node(skill, new PartyMemberCondition("char_a", false))));
    }

    @Test void transactionOperandsAreIndexedOnceAndSourcesAreOnlyPossible() {
        var transition = new CommitFlags(Map.of("paid", false), Map.of("paid", true));
        var tx = new ResourceTransaction(new com.valuetodays.rpgnext.core.event.ResourceTransactionSpec(
            List.of(new MoneyChange(true, 7, null), new ItemChange(true, "manual", 1, null),
                new LearnSkill("char_a", "trial_study", null)), transition));
        var writer = StoryIndex.describe("probe", new EventDefinition("reward", List.of(new ActorInteraction("npc")),
            List.of(), List.of(tx), Eligibility.PLAYER, Repeat.ONCE, 10, LockScope.ALL));
        assertEquals(1, writer.steps().size());
        assertEquals(List.of("1.operation.1", "1.operation.2", "1.operation.3"),
            writer.resourceOperands().stream().map(StoryIndex.ResourceOperand::path).toList());
        assertTrue(writer.resourceOperands().stream().allMatch(StoryIndex.ResourceOperand::transaction));
        assertEquals(List.of(new StoryIndex.Flag("paid", false)), writer.guards());
        assertEquals(List.of(new StoryIndex.Flag("paid", true)), writer.writes());
        assertTrue(writer.actors().contains("char_a"));

        var reader = node(new ItemCondition("manual", 1, true), new MoneyCondition(5, true),
            new com.valuetodays.rpgnext.core.event.StoryStateCondition.SkillCondition("char_a", "trial_study"));
        var spend = new ResourceTransaction(new com.valuetodays.rpgnext.core.event.ResourceTransactionSpec(
            List.of(new MoneyChange(false, 5, null), new ItemChange(false, "manual", 1, null)), null));
        var consumer = StoryIndex.describe("probe", new EventDefinition("consumer", List.of(new ActorInteraction("npc")),
            List.of(), List.of(spend), Eligibility.PLAYER, Repeat.ONCE, 1, LockScope.ALL));
        var links = StoryIndex.dependencies(Map.of(writer.key(), writer, reader.key(), reader, consumer.key(), consumer));
        assertEquals(3, links.stream().filter(l -> l.from().equals(writer.key()) && l.to().equals(reader.key())).count());
        assertEquals(2, links.stream().filter(l -> l.from().equals(writer.key()) && l.to().equals(consumer.key())
            && l.via().startsWith("资源可能来源 ")).count());
        assertTrue(links.stream().noneMatch(l -> l.from().equals(l.to())));
    }
}
