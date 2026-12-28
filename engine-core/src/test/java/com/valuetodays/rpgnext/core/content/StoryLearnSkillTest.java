package com.valuetodays.rpgnext.core.content;

import com.valuetodays.rpgnext.core.event.EventDefinition.LearnSkill;
import com.valuetodays.rpgnext.core.event.EventScheduler;
import com.valuetodays.rpgnext.core.event.EventMatcher;
import com.valuetodays.rpgnext.core.event.StoryStateCondition;
import static com.valuetodays.rpgnext.core.event.ConditionExpression.Truth.*;
import com.valuetodays.rpgnext.core.event.GameProgress.EventKey;
import com.valuetodays.rpgnext.core.event.RuntimeCoordinator;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import java.util.List;
import org.junit.jupiter.api.Test;
import static com.valuetodays.rpgnext.core.GridMovement.Direction.RIGHT;
import static org.junit.jupiter.api.Assertions.*;

class StoryLearnSkillTest {
    private static final String EVENT = "map.village.event.briefing.";
    private static final EventKey KEY = new EventKey("village", "briefing");
    private static final String CONFIRM = "type=CONFIRM\nprompt=学习武学？";

    private static String action(String target, String skill, String expected) {
        return "type=LEARN_SKILL\ntarget=" + target + "\nskill=" + skill
            + "\nexpected=" + expected + "\nupdates=briefed:true";
    }

    private static String fixture(String... actions) throws Exception {
        String raw;
        try (var stream = ContentLoader.class.getResourceAsStream("/content/prologue.properties")) {
            assertNotNull(stream);
            raw = new String(stream.readAllBytes(), StandardCharsets.UTF_8);
        }
        raw = raw.replace("skills=slash,wind,heal,thrust", "skills=slash,wind,heal,thrust,trial_study")
            + "\nskill.trial_study.name=测试武学\nskill.trial_study.mp=1\nskill.trial_study.effect=DAMAGE\nskill.trial_study.power=2\n";
        int start = raw.indexOf(EVENT + "lock=");
        int end = raw.indexOf("map.village.event.gate_closed.triggers=", start);
        assertTrue(start >= 0 && end > start);
        var config = new StringBuilder(EVENT).append("lock=ALL\n")
            .append(EVENT).append("actions=").append(actions.length).append('\n');
        for (int i = 0; i < actions.length; i++) {
            for (String line : actions[i].split("\n")) {
                config.append(EVENT).append("action.").append(i + 1).append('.').append(line).append('\n');
            }
        }
        return raw.substring(0, start) + config + raw.substring(end);
    }

    private static GameSession game(String source) throws Exception {
        var g = new GameSession(ContentLoader.load(new StringReader(source)), bound -> 0);
        g.newGame();
        g.update(0, RuntimeCoordinator.Input.NONE);
        g.update(.2, new RuntimeCoordinator.Input(RIGHT, null, false, false, List.of()));
        assertEquals(RIGHT, g.runtime().facing("player"));
        return g;
    }

    private static void interact(GameSession g) {
        g.update(0, new RuntimeCoordinator.Input(null, null, true, false, List.of()));
    }

    private static void assertNotCommitted(GameSession g) {
        assertFalse(g.runtime().progress().flag("briefed"));
        assertFalse(g.runtime().progress().completedOnce().contains(KEY));
        assertNull(g.runtime().activeEvent());
        assertTrue(g.canSave());
    }

    @Test void confirmCancellationIsSideEffectFreeAndSuccessCommitsExactlyOnce() throws Exception {
        var g = game(fixture(CONFIRM, action("char_a", "trial_study", "briefed:false")));
        var initial = g.snapshot();
        var hero = g.heroState();
        var skill = g.content().battle().skill("trial_study");
        interact(g);
        assertNotNull(g.runtime().choicePrompt());
        assertFalse(g.heroState().hasSkill(skill.id()));
        g.update(0, new RuntimeCoordinator.Input(null, null, false, false, List.of(), true));
        assertNotCommitted(g);
        assertEquals(initial, g.snapshot());
        interact(g);
        assertNotNull(g.runtime().choicePrompt());
        g.update(0, new RuntimeCoordinator.Input(null, null, false, true, List.of()));
        assertEquals(hero.learnSkill(skill), g.heroState());
        assertEquals(List.of(skill), g.heroState().learnedSkills());
        assertTrue(g.runtime().progress().flag("briefed"));
        assertTrue(g.runtime().progress().completedOnce().contains(KEY));
        assertTrue(g.canSave());
        var learned = g.snapshot();
        interact(g);
        assertEquals(learned, g.snapshot());
        assertEquals(initial.bag(), learned.bag());
        assertEquals(initial.silver(), learned.silver());
        assertEquals(1, g.runtime().history().stream().filter(t -> "LEARN_SKILL".equals(t.actionType())
            && t.outcome() == EventScheduler.Outcome.SUCCESS).count());
    }

    @Test void duplicateInactiveTargetAndUnmetGuardDoNotConsumeEvent() throws Exception {
        for (String a : List.of(
            action("char_a", "slash", "briefed:false"),
            action("char_b", "trial_study", "briefed:false"),
            action("char_a", "trial_study", "briefed:false;prologue_complete:true"))) {
            var g = game(fixture(a));
            var before = g.snapshot();
            interact(g);
            assertNotCommitted(g);
            assertEquals(before, g.snapshot());
            assertTrue(g.runtime().history().stream().anyMatch(t -> "LEARN_SKILL".equals(t.actionType())
                && t.outcome() == EventScheduler.Outcome.FAILED));
        }
    }

    @Test void invalidReferencesAndUnsafeEventPlacementAreRejectedAtLoad() throws Exception {
        for (String target : List.of("PARTY", "player", "char_zz")) {
            assertThrows(IllegalArgumentException.class, () -> ContentLoader.load(new StringReader(
                fixture(action(target, "trial_study", "briefed:false")))));
        }
        assertThrows(IllegalArgumentException.class, () -> ContentLoader.load(new StringReader(
            fixture(action("char_a", "missing_skill", "briefed:false")))));
        String valid = fixture(action("char_a", "trial_study", "briefed:false"));
        assertThrows(IllegalArgumentException.class, () -> ContentLoader.load(new StringReader(
            valid.replace(EVENT + "repeat=ONCE", EVENT + "repeat=REPEATABLE"))));
        assertThrows(IllegalArgumentException.class, () -> ContentLoader.load(new StringReader(
            valid.replace(EVENT + "lock=ALL", EVENT + "lock=PARTICIPANTS"))));
        assertThrows(IllegalArgumentException.class, () -> ContentLoader.load(new StringReader(
            fixture(action("char_a", "trial_study", "briefed:false"), "type=WAIT\nseconds=0.2"))));
        assertTrue(ContentLoader.load(new StringReader(valid)).catalog().map("village").events().stream()
            .filter(event -> event.id().equals("briefing"))
            .flatMap(event -> event.actions().stream()).anyMatch(LearnSkill.class::isInstance));
    }

    @Test void loadedSkillConditionsTrackLearningAndRejectUnknownReferences() throws Exception {
        String raw = fixture(action("char_a", "trial_study", "briefed:false"));
        String source = raw.replace(EVENT + "lock=ALL", EVENT + "lock=ALL\n"
            + EVENT + "when=CHARACTER_HAS_SKILL:char_a:slash AND NOT CHARACTER_HAS_SKILL:char_a:trial_study");
        var g = game(source);
        var learn = StoryStateCondition.parse("CHARACTER_HAS_SKILL:char_a:trial_study");
        var absent = StoryStateCondition.parse("CHARACTER_HAS_SKILL:char_b:trial_study");
        assertEquals(FALSE, EventMatcher.evaluate(learn, null, null, g.runtime().progress().flags(), g.conditionResources()));
        assertEquals(UNKNOWN, EventMatcher.evaluate(absent, null, null, g.runtime().progress().flags(), g.conditionResources()));
        interact(g);
        assertTrue(g.heroState().hasSkill("trial_study"));
        assertEquals(TRUE, EventMatcher.evaluate(learn, null, null, g.runtime().progress().flags(), g.conditionResources()));
        for (String replacement : List.of("CHARACTER_HAS_SKILL:char_zz:slash", "CHARACTER_HAS_SKILL:char_a:missing_skill")) {
            String bad = source.replace("CHARACTER_HAS_SKILL:char_a:slash", replacement);
            assertThrows(IllegalArgumentException.class, () -> ContentLoader.load(new StringReader(bad)));
        }
        String direct = raw.replace(EVENT + "conditions=FLAG_FALSE:briefed",
            EVENT + "conditions=FLAG_FALSE:briefed;CHARACTER_HAS_SKILL:char_a:slash");
        var directGame = game(direct);
        interact(directGame);
        assertTrue(directGame.heroState().hasSkill("trial_study"));
    }
}
