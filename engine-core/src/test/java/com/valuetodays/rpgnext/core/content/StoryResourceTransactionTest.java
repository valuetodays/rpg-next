package com.valuetodays.rpgnext.core.content;

import com.valuetodays.rpgnext.core.event.EventDefinition.ResourceTransaction;
import com.valuetodays.rpgnext.core.event.EventScheduler;
import com.valuetodays.rpgnext.core.event.GameProgress.EventKey;
import com.valuetodays.rpgnext.core.event.RuntimeCoordinator;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import java.util.List;
import org.junit.jupiter.api.Test;
import static com.valuetodays.rpgnext.core.GridMovement.Direction.RIGHT;
import static org.junit.jupiter.api.Assertions.*;

class StoryResourceTransactionTest {
    private static final String EVENT = "map.village.event.briefing.";
    private static final EventKey KEY = new EventKey("village", "briefing");
    private static final String CONFIRM = "type=CONFIRM\nprompt=学习武学？";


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

    private static final String TRANSACTION = """
        type=RESOURCE_TRANSACTION
        operation.1.type=SPEND_MONEY
        operation.1.amount=20
        operation.2.type=TAKE_ITEM
        operation.2.item=herb
        operation.2.quantity=1
        operation.3.type=GAIN_ITEM
        operation.3.item=shoes
        operation.3.quantity=1
        operation.4.type=LEARN_SKILL
        operation.4.target=char_a
        operation.4.skill=trial_study
        expected=briefed:false
        updates=briefed:true
        """.strip();

    private static GameSession funded(String source, long amount) throws Exception {
        var g = game(source);
        var save = g.snapshot();
        g.restore(new GameSave(save.world(), save.characters(), save.bag(), amount, save.leaderScopes()));
        g.update(0, RuntimeCoordinator.Input.NONE);
        assertEquals(RIGHT, g.runtime().facing("player"));
        return g;
    }

    private static void assertRejected(GameSession g) {
        var before = g.snapshot();
        interact(g);
        assertNotCommitted(g);
        assertEquals(before, g.snapshot());
        assertTrue(g.drainResourceFeedback().isEmpty());
        assertTrue(g.runtime().history().stream().anyMatch(t -> "RESOURCE_TRANSACTION".equals(t.actionType())
            && t.outcome() == EventScheduler.Outcome.FAILED));
    }

    @Test void cancelThenCommitAllResourcesExactlyOnce() throws Exception {
        var g = funded(fixture(CONFIRM, TRANSACTION), 30);
        var initial = g.snapshot();
        var hero = g.heroState();
        interact(g);
        assertNotNull(g.runtime().choicePrompt());
        g.update(0, new RuntimeCoordinator.Input(null, null, false, false, List.of(), true));
        assertNotCommitted(g);
        assertEquals(initial, g.snapshot());
        assertTrue(g.drainResourceFeedback().isEmpty());
        interact(g);
        assertNotNull(g.runtime().choicePrompt());
        g.update(0, new RuntimeCoordinator.Input(null, null, false, true, List.of()));
        assertEquals(10, g.silver());
        assertEquals(initial.bag().remove("herb", 1).add("shoes", 1), g.bag());
        assertEquals(hero.learnSkill(g.content().battle().skill("trial_study")), g.heroState());
        assertTrue(g.runtime().progress().flag("briefed"));
        assertTrue(g.runtime().progress().completedOnce().contains(KEY));
        assertTrue(g.canSave());
        assertEquals(3, g.drainResourceFeedback().size());
        var committed = g.snapshot();
        interact(g);
        assertEquals(committed, g.snapshot());
        assertTrue(g.drainResourceFeedback().isEmpty());
        assertEquals(1, g.runtime().history().stream().filter(t -> "RESOURCE_TRANSACTION".equals(t.actionType())
            && t.outcome() == EventScheduler.Outcome.SUCCESS).count());
    }

    @Test void insufficientMoneyAndItemDoNotPublishAnyResource() throws Exception {
        assertRejected(funded(fixture(TRANSACTION), 19));
        assertRejected(funded(fixture(TRANSACTION.replace("operation.2.quantity=1", "operation.2.quantity=99")), 30));
    }

    @Test void lateSkillFailureAndUnmetGuardDoNotPublishAnyResource() throws Exception {
        for (String transaction : List.of(
            TRANSACTION.replace("operation.4.skill=trial_study", "operation.4.skill=slash"),
            TRANSACTION.replace("operation.4.target=char_a", "operation.4.target=char_b"),
            TRANSACTION.replace("expected=briefed:false", "expected=briefed:false;prologue_complete:true"))) {
            assertRejected(funded(fixture(transaction), 30));
        }
    }

    @Test
    void moneyGainRejectsPartialCreditAndKeepsEventRetryable() throws Exception {
        String source = fixture("type=GAIN_MONEY\namount=2\nexpected=briefed:false\nupdates=briefed:true");
        var game = funded(source, GameSession.SILVER_LIMIT - 1);
        var before = game.snapshot();
        interact(game);
        assertNotCommitted(game);
        assertEquals(before, game.snapshot());
        assertTrue(game.drainResourceFeedback().isEmpty());
        game.restore(new GameSave(before.world(), before.characters(), before.bag(),
            GameSession.SILVER_LIMIT - 2, before.leaderScopes()));
        game.update(0, RuntimeCoordinator.Input.NONE);
        interact(game);
        assertEquals(GameSession.SILVER_LIMIT, game.silver());
        assertTrue(game.runtime().progress().completedOnce().contains(KEY));
        assertTrue(game.runtime().progress().flag("briefed"));
        assertEquals(List.of(ResourceFeedback.money(2)), game.drainResourceFeedback());
    }

    @Test void overflowAndCapacityFailureAreAtomic() throws Exception {
        String overflow = TRANSACTION.replace("SPEND_MONEY", "GAIN_MONEY");
        assertThrows(IllegalArgumentException.class, () -> funded(fixture(overflow), Long.MAX_VALUE));
        assertRejected(funded(fixture(overflow), GameSession.SILVER_LIMIT));
        assertRejected(funded(fixture(overflow.replace("amount=20", "amount=" + Long.MAX_VALUE)), 1));
        var g = funded(fixture(TRANSACTION), 30);
        var save = g.snapshot();
        g.restore(new GameSave(save.world(), save.characters(), save.bag().add("shoes", 99),
            save.silver(), save.leaderScopes()));
        g.update(0, RuntimeCoordinator.Input.NONE);
        assertRejected(g);
    }

    @Test void validTransactionLoadsAndInvalidOperandsFailClosed() throws Exception {
        var loaded = ContentLoader.load(new StringReader(fixture(TRANSACTION)));
        assertTrue(loaded.catalog().map("village").events().stream()
            .filter(event -> event.id().equals("briefing"))
            .flatMap(event -> event.actions().stream()).anyMatch(ResourceTransaction.class::isInstance));
        for (String invalid : List.of(
            TRANSACTION.replace("operation.2.", "operation.5."),
            TRANSACTION + "\noperation.17.type=GAIN_MONEY\noperation.17.amount=1",
            TRANSACTION + "\noperation.1.expected=briefed:false",
            TRANSACTION.replace("operation.2.type=TAKE_ITEM", "operation.2.type=RESOURCE_TRANSACTION"),
            TRANSACTION.replace("operation.2.type=TAKE_ITEM", "operation.2.type=RECOVER"),
            TRANSACTION.replace("operation.2.item=herb", "operation.2.item=shoes"),
            TRANSACTION.replace("operation.2.item=herb", "operation.2.item=letter"),
            TRANSACTION.replace("operation.2.item=herb", "operation.2.item=missing_item"),
            TRANSACTION.replace("operation.4.skill=trial_study", "operation.4.skill=missing_skill"),
            TRANSACTION.replace("operation.4.target=char_a", "operation.4.target=char_zz"),
            TRANSACTION.replace("operation.4.target=char_a", "operation.4.target=PARTY"))) {
            assertThrows(IllegalArgumentException.class, () -> ContentLoader.load(new StringReader(fixture(invalid))), invalid);
        }
    }

    @Test void unsafePlacementAndSingleUnguardedOperationAreRejected() throws Exception {
        String valid = fixture(TRANSACTION);
        assertThrows(IllegalArgumentException.class, () -> ContentLoader.load(new StringReader(
            valid.replace(EVENT + "repeat=ONCE", EVENT + "repeat=REPEATABLE"))));
        assertThrows(IllegalArgumentException.class, () -> ContentLoader.load(new StringReader(
            valid.replace(EVENT + "lock=ALL", EVENT + "lock=PARTICIPANTS"))));
        assertThrows(IllegalArgumentException.class, () -> ContentLoader.load(new StringReader(
            fixture(TRANSACTION, "type=WAIT\nseconds=0.2"))));
        String single = "type=RESOURCE_TRANSACTION\noperation.1.type=GAIN_MONEY\noperation.1.amount=1";
        assertThrows(IllegalArgumentException.class, () -> ContentLoader.load(new StringReader(fixture(single))));
        var g = funded(fixture(single + "\nexpected=briefed:false\nupdates=briefed:true"), 0);
        interact(g);
        assertEquals(1, g.silver());
        assertTrue(g.runtime().progress().completedOnce().contains(KEY));
    }

    @Test void guardedFourthMemberRejectsBeforeAnyResourceOrFlagPublication() throws Exception {
        String transaction = TRANSACTION
            .replace("expected=briefed:false", "expected=briefed:false;healer_joined:false;guard_joined:false;trial_joined:false")
            .replace("updates=briefed:true", "updates=briefed:true;healer_joined:true;guard_joined:true;trial_joined:true");
        String source = fixture(transaction);
        String extra = source.lines().filter(line -> line.startsWith("companion.char_d."))
            .map(line -> line.replace("companion.char_d.", "companion.char_e.")
                .replace("guard_joined", "trial_joined").replace("陆衡", "隔离试验角色"))
            .collect(java.util.stream.Collectors.joining("\n"));
        assertFalse(extra.isBlank());
        source = source.replace("companions=char_b,char_d", "companions=char_b,char_d,char_e") + "\n" + extra + "\n";
        var g = funded(source, 30);
        assertEquals(1, g.party().size());
        assertRejected(g);
        assertEquals(1, g.party().size());
        assertFalse(g.runtime().progress().flag("healer_joined"));
        assertFalse(g.runtime().progress().flag("guard_joined"));
        assertFalse(g.runtime().progress().flag("trial_joined"));
        assertFalse(g.heroState().hasSkill("trial_study"));
        assertEquals("队伍变更不符合条件", g.notice());
    }

    @Test void secondSkillFailureDoesNotLeakTheFirstSkillOrFees() throws Exception {
        String transaction = TRANSACTION.replace("expected=briefed:false",
            "operation.5.type=LEARN_SKILL\noperation.5.target=char_a\noperation.5.skill=slash\nexpected=briefed:false");
        var g = funded(fixture(transaction), 30);
        assertRejected(g);
        assertFalse(g.heroState().hasSkill("trial_study"));
    }

    @Test void equippedOwnershipAtNinetyNinePreventsRewardWithoutSpendingFees() throws Exception {
        var g = funded(fixture(TRANSACTION), 30);
        var save = g.snapshot();
        var characters = new java.util.LinkedHashMap<>(save.characters());
        var hero = characters.get("char_a");
        var gear = new java.util.LinkedHashMap<>(hero.equipment());
        gear.put(com.valuetodays.rpgnext.core.item.ItemDefinition.Slot.SHOES, "shoes");
        characters.put("char_a", new GameSave.Person(hero.experience(), hero.permanent(), hero.hp(), hero.mp(),
            hero.statuses(), gear, hero.learnedSkillIds()));
        g.restore(new GameSave(save.world(), characters, save.bag().add("shoes", 98),
            save.silver(), save.leaderScopes()));
        g.update(0, RuntimeCoordinator.Input.NONE);
        assertEquals(99, g.owned("shoes"));
        assertEquals(98, g.bag().count("shoes"));
        assertRejected(g);
    }
}
