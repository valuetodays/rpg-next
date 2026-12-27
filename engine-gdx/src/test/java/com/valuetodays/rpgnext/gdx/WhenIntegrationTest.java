package com.valuetodays.rpgnext.gdx;

import com.valuetodays.rpgnext.core.event.EventDefinition.When;
import java.io.ByteArrayInputStream;
import java.util.List;
import java.util.function.UnaryOperator;
import org.junit.jupiter.api.Test;
import static java.nio.charset.StandardCharsets.UTF_8;
import static org.junit.jupiter.api.Assertions.*;

class WhenIntegrationTest {
    static StoryContentBundle fixture(UnaryOperator<String> change) throws Exception {
        return fixture(change, false);
    }

    private static StoryContentBundle fixture(UnaryOperator<String> change, boolean sharedSword) throws Exception {
        var source = StoryContentBundle.bundled(WhenIntegrationTest.class.getClassLoader());
        String path = StoryContentBundle.manifest(source).chapter();
        try (var input = source.open(path)) {
            String original = new String(input.readAllBytes(), UTF_8);
            String modified = change.apply(original);
            assertNotEquals(original, modified);
            return StoryContentBundle.load(name -> {
                if (name.equals(path)) {
                    return new ByteArrayInputStream(modified.getBytes(UTF_8));
                }
                // Only the companion test permits a second wearer. Retail item rules remain untouched.
                if (sharedSword && name.equals("content/items.json")) {
                    try (var items = source.open(name)) {
                        var originalItems = new String(items.readAllBytes(), UTF_8);
                        var shared = originalItems.replaceFirst(
                            "(\"id\"\\s*:\\s*\"sword\"[^}]*\"allowed\"\\s*:\\s*\\[\\s*\"char_a\")",
                            "$1, \"char_b\"");
                        assertNotEquals(originalItems, shared);
                        return new ByteArrayInputStream(shared.getBytes(UTF_8));
                    }
                }
                return source.open(name);
            });
        }
    }

    private static StoryContentBundle example(String condition) throws Exception {
        return example(condition, false);
    }

    private static StoryContentBundle example(String condition, boolean sharedSword) throws Exception {
        return fixture(s -> s.replace("map.M01.events=", "map.M01.events=practice,") + """

            map.M01.event.practice.triggers=ACTOR:zhou
            map.M01.event.practice.conditions=PARTY_HAS:char_a;FLAG_FALSE:story_finished
            map.M01.event.practice.when=%s
            map.M01.event.practice.actions=1
            map.M01.event.practice.action.1.type=SAY
            map.M01.event.practice.action.1.speaker=周师傅
            map.M01.event.practice.action.1.text=试一试。
            map.M01.event.practice.repeat=ONCE
            map.M01.event.practice.priority=500
            map.M01.event.practice.lock=ALL
            """.formatted(condition), sharedSword);
    }

    @Test void npcPreviewExplainsShortCircuitAndOnlyOneExecutionConsumesOnce() throws Exception {
        var bundle = example("NOT FLAG_TRUE:child_helped OR ifequip sword");
        var p = new ChapterOnePlaythroughTest.Playthrough(bundle);
        p.approachActor("zhou");
        var before = p.game.snapshot();
        var lines = StoryDiagnosis.front(p.game, p.game.runtime().movement().position("zhou"));
        assertTrue(lines.stream().anyMatch(s -> s.contains("when TRUE")), lines.toString());
        assertTrue(lines.stream().anyMatch(s -> s.contains("SKIPPED")));
        assertEquals(before, p.game.snapshot());
        p.interactActor("zhou");
        p.expectEvent("practice");
        p.drain();
        p.interactActor("zhou");
        p.expectEvent("npc_zhou_default");
        p.drain();
    }

    @Test void swordOnCompanionAloneDoesNotQualifyTheProtagonist() throws Exception {
        var p = new ChapterOnePlaythroughTest.Playthrough(example("ifequip sword OR ifitem sword", true));
        p.openInvestigation();
        p.door("exit_to_m01", "M01", "from_pharmacy");
        p.game.openInventory();
        p.game.equip("sword", "char_b");
        p.game.closeInventory();
        assertEquals(0, p.game.bag().count("sword"));
        p.interactActor("zhou");
        assertNotEquals("practice", p.game.runtime().activeEvent().eventId());
        p.drain();
    }

    @Test void everyReferenceIsCheckedEvenInADeadArmAndFallbackCannotBeConditional() {
        for (String atom : List.of("REGION:missing", "ifequip herb", "ifitem missing",
                "PARTY_HAS:char_zzz", "FLAG_FALSE:missing", "ifvar visits < 2")) {
            var e = assertThrows(IllegalArgumentException.class,
                () -> example("FLAG_FALSE:child_helped OR " + atom), atom);
            assertTrue(e.getMessage().contains("map.M01.event.practice.when column "), e.toString());
        }
        assertThrows(IllegalArgumentException.class, () -> fixture(s -> s.replace(
            "map.M01.event.npc_zhou_default.conditions=", "map.M01.event.npc_zhou_default.conditions=\n"
                + "map.M01.event.npc_zhou_default.when=FLAG_FALSE:child_helped")));
    }

    @Test void alternativeFlagsAreDependenciesButNotContradictions() throws Exception {
        var bundle = example("FLAG_TRUE:night_scene_done OR NOT FLAG_TRUE:night_scene_done");
        var index = StoryIndex.from(bundle);
        var n = index.nodes().get("M01/practice");
        assertInstanceOf(When.class, n.event().conditions().getLast());
        assertEquals(2, n.possibleFlags().size());
        assertEquals(List.of(new StoryIndex.Flag("story_finished", false)), n.needs());
        assertTrue(index.incoming(n.key()).stream().anyMatch(e -> e.via().startsWith("候选分支 ")));
        StoryAudit.validate(n);
    }
}
