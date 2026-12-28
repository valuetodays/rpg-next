package com.valuetodays.rpgnext.core.event;

import com.valuetodays.rpgnext.core.CollisionMap;
import com.valuetodays.rpgnext.core.TileMap;
import com.valuetodays.rpgnext.core.TilePosition;
import org.junit.jupiter.api.Test;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static com.valuetodays.rpgnext.core.event.EventDefinition.*;
import static com.valuetodays.rpgnext.core.event.EventScheduler.*;
import static org.junit.jupiter.api.Assertions.*;

class EventSchedulerTest {
    private static TilePosition t(int x, int y) { return new TilePosition(x, y); }

    private static final class Context implements EventContext {
        final Map<String, TilePosition> positions = new HashMap<>(Map.of("player", t(1, 0), "npc", t(2, 0)));
        final Set<String> moving = new HashSet<>();
        final Set<String> locks = new HashSet<>();
        EventMatcher.Resources resources;
        boolean valid = true;
        boolean failTransfer;
        int commits;
        int acquisitions;
        int releases;
        Runnable beforeCommit = () -> {};

        public Map<String, TilePosition> positions() { return Map.copyOf(positions); }
        public EventMatcher.Resources resources() { return resources; }
        public boolean idle(String id) { return !moving.contains(id); }
        public boolean interactionValid(TriggerFact.Interaction fact) { return valid; }
        public void acquireLocks(Set<String> ids) {
            assertTrue(locks.isEmpty());
            locks.addAll(ids);
            acquisitions++;
        }
        public void releaseLocks(Set<String> ids) {
            assertEquals(locks, ids);
            locks.clear();
            releases++;
        }
        public PreparedTransfer prepareTransfer(TransferMap action) {
            if (failTransfer) {
                throw new IllegalArgumentException("injected preparation failure");
            }
            return () -> {
                beforeCommit.run();
                commits++;
            };
        }
    }

    private static EventDefinition event(String id, String region, int priority, Repeat repeat,
                                         LockScope scope, List<Condition> conditions, Action... actions) {
        return new EventDefinition(id, List.of(new PositionTrigger(Transition.ENTER, region)),
            conditions, List.of(actions), Eligibility.PLAYER, repeat, priority, scope);
    }

    private static EventMap map(String id, EventDefinition... events) {
        return new EventMap(id, new CollisionMap(new TileMap(6, 6, 32), Set.of()),
            t(0, 0), Map.of("npc", t(2, 0)),
            Map.of("a", GridRegion.tile("a", t(1, 0)), "b", GridRegion.tile("b", t(3, 0))),
            List.of(events));
    }

    private static TriggerFact.Step enter(long load, String region) {
        return region.equals("a") ? new TriggerFact.Step(load, "player", t(0, 0), t(1, 0))
            : new TriggerFact.Step(load, "player", t(2, 0), t(3, 0));
    }

    private static List<String> completed(EventScheduler s) {
        return s.history().stream().filter(x -> x.state() == State.COMPLETED)
            .map(Trace::eventId).toList();
    }

    private static ConditionExpression.Atom atom(Condition c) {
        return new ConditionExpression.Atom(c, 1);
    }

    @Test void previewAndAdmissionSelectOneBranchForWornOrBagAndRespectOnce() {
        var gate = new When("key", "ifequip sword OR ifitem sword",
            new ConditionExpression.Binary(atom(new HeroEquipmentCondition("sword")),
                ConditionExpression.Operator.OR, atom(new ItemCondition("sword", 1, true))));
        var first = conversation("first", 10, Repeat.ONCE, List.of(gate), new Say("NPC", "First"));
        var fallback = conversation("default", 0, Repeat.REPEATABLE, List.of(), new Say("NPC", "Default"));
        var map = map("map", first, fallback);
        var fact = new TriggerFact.Interaction(1, "player", t(1, 0), t(2, 0), "npc");
        for (int mask = 0; mask <= 3; mask++) {
            var ctx = new Context();
            ctx.resources = new EventMatcher.Resources(0, (mask & 1) == 1 ? Map.of("sword", 1) : Map.of(),
                Set.of("char_a", "char_b"), (mask & 2) == 2 ? Set.of("sword") : Set.of());
            var p = new GameProgress();
            var scheduler = new EventScheduler(map, 1, p, ctx);
            var expected = mask == 0 ? fallback : first;
            assertEquals(List.of(expected), EventMatcher.previewInteraction(map, fact, ctx.positions(),
                p.flags(), ctx.resources, e -> true));
            scheduler.admit(fact);
            scheduler.drain();
            assertEquals(expected.id(), scheduler.active().eventId());
            assertTrue(scheduler.confirm());
            scheduler.drain();
            assertEquals(List.of(expected.id()), completed(scheduler));
            scheduler.admit(fact);
            scheduler.drain();
            assertEquals("default", scheduler.active().eventId());
        }
    }

    @Test void missingContextCannotBeNegatedIntoEligibilityAndPositionsAreProjected() {
        var gate = new When("key", "NOT ifequip sword AND NOT REGION:b",
            new ConditionExpression.Binary(new ConditionExpression.Not(atom(new HeroEquipmentCondition("sword"))),
                ConditionExpression.Operator.AND, new ConditionExpression.Not(atom(new ActorInRegion("b")))));
        var e = conversation("branch", 10, Repeat.ONCE, List.of(gate), new Say("NPC", "Branch"));
        var map = map("map", e);
        var res = new EventMatcher.Resources(0, Map.of(), Set.of(), Set.of());
        assertFalse(EventMatcher.nonSpatialConditionsHold(e, Map.of(), null));
        assertFalse(EventMatcher.nonSpatialConditionsHold(e, Map.of(), new EventMatcher.Resources(0, Map.of())));
        assertTrue(EventMatcher.nonSpatialConditionsHold(e, Map.of(), res));
        assertFalse(EventMatcher.conditionsHold(map, e, "player", Map.of(), Map.of(), res));
        assertFalse(EventMatcher.conditionsHold(map, e, "player", Map.of("player", t(3, 0)), Map.of(), res));
        assertTrue(EventMatcher.conditionsHold(map, e, "player", Map.of("player", t(1, 0)), Map.of(), res));
    }

    @Test void queuedExpressionReadsPriorCommitAtExecutionTime() {
        var first = event("first", "a", 20, Repeat.ONCE, LockScope.NONE, List.of(), new SetFlag("ready", true));
        var gate = new When("key", "NOT FLAG_FALSE:ready",
            new ConditionExpression.Not(atom(new FlagCondition("ready", false))));
        var next = event("next", "a", 10, Repeat.ONCE, LockScope.NONE, List.of(gate), new SetFlag("ran", true));
        var p = new GameProgress();
        var s = new EventScheduler(map("map", first, next), 1, p, new Context());
        s.admit(enter(1, "a"));
        s.drain();
        assertEquals(List.of("first", "next"), completed(s));
        assertTrue(p.flag("ran"));
    }

    @Test void partyConditionFailsClosedAndMatchesActualMembership() {
        var present = event("present", "a", 10, Repeat.ONCE, LockScope.NONE,
            List.of(new PartyMemberCondition("char_b", true)), new ShowMessage("present"));
        var absent = event("absent", "a", 0, Repeat.REPEATABLE, LockScope.NONE,
            List.of(new PartyMemberCondition("char_b", false)), new ShowMessage("absent"));
        for (var branch : List.of(present, absent)) {
            assertFalse(EventMatcher.nonSpatialConditionsHold(branch, Map.of(), null));
            assertFalse(EventMatcher.nonSpatialConditionsHold(branch, Map.of(), new EventMatcher.Resources(0, Map.of())));
        }
        var active = new EventMatcher.Resources(0, Map.of(), Set.of("char_a", "char_b"));
        var departed = new EventMatcher.Resources(0, Map.of(), Set.of("char_a"));
        assertTrue(EventMatcher.nonSpatialConditionsHold(present, Map.of(), active));
        assertFalse(EventMatcher.nonSpatialConditionsHold(absent, Map.of(), active));
        assertFalse(EventMatcher.nonSpatialConditionsHold(present, Map.of(), departed));
        assertTrue(EventMatcher.nonSpatialConditionsHold(absent, Map.of(), departed));
        assertThrows(IllegalArgumentException.class, () -> new PartyMemberCondition("liuqinghe", true));
    }

    @Test void queuedPartyGuardIsReevaluatedWithoutConsumingOnceOnDeparture() {
        var blocker = event("blocker", "a", 100, Repeat.ONCE, LockScope.NONE, List.of(), new Wait(1));
        var gated = event("gated", "a", 10, Repeat.ONCE, LockScope.NONE,
            List.of(new PartyMemberCondition("char_b", true)), new SetFlag("ran", true));
        var progress = new GameProgress();
        var context = new Context();
        context.resources = new EventMatcher.Resources(0, Map.of(), Set.of("char_a", "char_b"));
        var scheduler = new EventScheduler(map("map", blocker, gated), 1, progress, context);
        scheduler.admit(enter(1, "a"));
        scheduler.drain();
        assertEquals("blocker", scheduler.active().eventId());
        context.resources = new EventMatcher.Resources(0, Map.of(), Set.of("char_a"));
        scheduler.advanceWait(1);
        scheduler.drain();
        assertFalse(progress.flag("ran"));
        assertFalse(progress.completedOnce().contains(new GameProgress.EventKey("map", "gated")));
        assertNull(scheduler.active());
        assertTrue(context.locks.isEmpty());
        context.resources = new EventMatcher.Resources(0, Map.of(), Set.of("char_a", "char_b"));
        scheduler.admit(enter(1, "a"));
        scheduler.drain();
        assertTrue(progress.flag("ran"));
        assertTrue(progress.completedOnce().contains(new GameProgress.EventKey("map", "gated")));
    }

    private static ChangeVariable add(int delta) {
        return new ChangeVariable(new StoryVariables.Change("visits", StoryVariables.Operation.ADD_VAR, delta));
    }

    private static GameProgress counters() {
        return new GameProgress(flags -> {}, new StoryVariables(Map.of("visits",
            new StoryVariables.Definition(0, 0, 2))));
    }

    @Test void variableWriteFailuresReleaseLocksAndCanBeRetriedWithoutConsumingOnce() {
        var e = event("write", "a", 1, Repeat.ONCE, LockScope.ALL, List.of(),
            new ConfirmChoice("Accept?"), add(2));
        var progress = counters();
        var context = new Context();
        var s = new EventScheduler(map("map", e), 1, progress, context);
        progress.change(add(1).change());
        s.admit(enter(1, "a"));
        s.drain();
        assertTrue(s.confirm());
        s.drain();
        assertTrue(s.history().stream().anyMatch(t -> t.state() == State.FAILED));
        assertEquals(1, progress.variables().get("visits"));
        assertTrue(context.locks.isEmpty());
        assertTrue(progress.completedOnce().isEmpty());
        progress.change(new StoryVariables.Change("visits", StoryVariables.Operation.SUB_VAR, 1));
        s.admit(enter(1, "a"));
        s.admit(enter(1, "a"));
        s.drain();
        assertTrue(s.confirm());
        s.drain();
        assertEquals(2, progress.variables().get("visits"));
        assertEquals(List.of("write"), completed(s));
        assertEquals(Set.of(new GameProgress.EventKey("map", "write")), progress.completedOnce());
    }

    @Test void noOpStillCompletesAndPerLoadMayReopenOnlyOnNextMapLoad() {
        var p = counters();
        var first = event("once", "a", 20, Repeat.ONCE, LockScope.ALL, List.of(), add(0));
        var next = event("each", "a", 1, Repeat.ONCE_PER_MAP_LOAD, LockScope.ALL, List.of(), add(1));
        var map = map("map", first, next);
        for (int load = 1; load <= 2; load++) {
            var s = new EventScheduler(map, load, p, new Context());
            for (int i = 0; i < 2; i++) {
                s.admit(enter(load, "a"));
                s.drain();
            }
            assertEquals(load, p.variables().get("visits"));
            assertEquals(1, p.completedOnce().size());
            assertEquals(Set.of("each"), s.completedPerLoad());
        }
    }

    @Test void cancelCloseAndLateEligibilityLossDoNotCommitVariables() {
        var c = new VariableCondition("visits", StoryVariables.Comparison.LT, 1);
        var e = event("write", "a", 1, Repeat.ONCE, LockScope.ALL,
            List.of(new When("key", "ifvar visits < 1", atom(c))), new ConfirmChoice("Accept?"), add(1));
        var p = counters();
        var ctx = new Context();
        var s = new EventScheduler(map("map", e), 1, p, ctx);
        s.admit(enter(1, "a"));
        s.drain();
        assertTrue(s.cancelChoice());
        assertEquals(0, p.variables().get("visits"));
        s.admit(enter(1, "a"));
        s.drain();
        p.change(add(1).change());
        assertTrue(s.confirm());
        s.drain();
        assertEquals(1, p.variables().get("visits"));
        p.change(new StoryVariables.Change("visits", StoryVariables.Operation.SET_VAR, 0));
        s.admit(enter(1, "a"));
        s.drain();
        s.close("fixture");
        assertEquals(0, p.variables().get("visits"));
        assertTrue(p.completedOnce().isEmpty());
        assertTrue(ctx.locks.isEmpty());
    }

    @Test void variableWritesCannotMixWithOtherMutationOrRunUnlocked() {
        for (var list : List.of(List.<Action>of(add(1), add(1)), List.<Action>of(new SetFlag("flag", true), add(1)),
                List.<Action>of(add(1), new Wait(0)))) {
            assertThrows(IllegalArgumentException.class, () -> event("bad", "a", 1, Repeat.ONCE,
                LockScope.ALL, List.of(), list.toArray(Action[]::new)));
        }
        assertThrows(IllegalArgumentException.class, () -> event("bad", "a", 1, Repeat.ONCE,
            LockScope.NONE, List.of(), add(1)));
    }

    @Test void terminalCommitIsAtomicAndCancellationDoesNotConsumeOnce() {
        var commit = new CommitFlags(Map.of("ready", true, "item", false, "task", false),
            Map.of("item", true, "task", true));
        var event = event("handoff", "a", 1, Repeat.ONCE, LockScope.ALL, List.of(),
            new ConfirmChoice("Accept?"), commit);
        var progress = new GameProgress();
        var scheduler = new EventScheduler(map("map", event), 1, progress, new Context());
        scheduler.admit(enter(1, "a"));
        scheduler.drain();
        assertTrue(scheduler.cancelChoice());
        assertTrue(progress.flags().isEmpty());
        assertTrue(progress.completedOnce().isEmpty());
        scheduler.admit(enter(1, "a"));
        scheduler.drain();
        assertTrue(scheduler.confirm());
        scheduler.drain();
        assertTrue(progress.flags().isEmpty());
        assertTrue(progress.completedOnce().isEmpty());
        progress.setFlag("ready", true);
        scheduler.admit(enter(1, "a"));
        scheduler.drain();
        assertTrue(scheduler.confirm());
        scheduler.drain();
        assertTrue(progress.flag("item"));
        assertTrue(progress.flag("task"));
        assertEquals(1, progress.completedOnce().size());
        assertThrows(IllegalStateException.class, () -> progress.commitFlags(commit));
        assertTrue(progress.flag("item"));
        assertTrue(progress.flag("task"));
    }

    @Test void fifoPriorityAndCoalescingWithExecutionTimeCondition() {
        var first = event("first", "a", 100, Repeat.REPEATABLE, LockScope.NONE,
            List.of(), new Wait(1), new SetFlag("ready", true));
        var second = event("second", "a", 0, Repeat.REPEATABLE, LockScope.NONE,
            List.of(new FlagCondition("ready", true)), new ShowMessage("second"));
        var third = event("third", "b", 500, Repeat.REPEATABLE, LockScope.NONE,
            List.of(), new ShowMessage("third"));
        var s = new EventScheduler(map("map", third, second, first), 1, new GameProgress(), new Context());
        s.admit(enter(1, "a"));
        s.drain();
        s.admit(enter(1, "a"));
        s.admit(enter(1, "b"));
        assertEquals("first", s.active().eventId());
        assertEquals(List.of("second", "third"), s.pending().stream().map(ExecutionView::eventId).toList());
        s.advanceWait(.5);
        s.drain();
        assertEquals(.5, s.remainingWait(), 1e-12);
        s.advanceWait(.5);
        s.drain();
        assertEquals(List.of("first", "second", "third"), completed(s));
        assertNull(s.active());
        s.admit(enter(1, "a"));
        s.drain();
        assertEquals("first", s.active().eventId());
    }

    @Test void waitDoesNotChargeNextActionAndConfirmationCannotBeBanked() {
        var e = event("wait", "a", 0, Repeat.REPEATABLE, LockScope.PARTICIPANTS, List.of(),
            new Wait(1), new Wait(2), new WaitForConfirm(), new WaitForConfirm());
        var context = new Context();
        var s = new EventScheduler(map("map", e), 1, new GameProgress(), context);
        assertFalse(s.confirm());
        s.admit(enter(1, "a"));
        s.drain();
        assertTrue(s.locked("player"));
        assertFalse(s.locked("npc"));
        assertThrows(IllegalArgumentException.class, () -> s.advanceWait(1.1));
        s.advanceWait(1);
        s.drain();
        assertEquals(2, s.remainingWait(), 0);
        s.advanceWait(2);
        s.drain();
        assertTrue(s.confirm());
        assertFalse(s.confirm());
        s.drain();
        assertEquals(3, s.active().actionIndex());
        assertTrue(s.confirm());
        s.drain();
        assertEquals(List.of("wait"), completed(s));
        assertTrue(context.locks.isEmpty());
        assertEquals(1, context.releases);
    }

    @Test void fractionalWaitIsReusableAndCannotBeSkippedByConfirm() {
        var e = event("pause", "a", 0, Repeat.REPEATABLE, LockScope.ALL, List.of(),
            new Wait(0.3), new WaitForConfirm());
        var s = new EventScheduler(map("map", e), 1, new GameProgress(), new Context());
        s.admit(enter(1, "a"));
        s.drain();
        assertEquals(0.3, s.remainingWait(), 1e-9);
        assertFalse(s.confirm());
        s.advanceWait(0.1);
        s.drain();
        assertEquals(0.2, s.remainingWait(), 1e-9);
        assertFalse(s.confirm());
        s.advanceWait(0.1);
        s.drain();
        assertEquals(0.1, s.remainingWait(), 1e-9);
        assertFalse(s.confirm());
        s.advanceWait(s.remainingWait());
        s.drain();
        assertEquals(1, s.active().actionIndex());
        assertTrue(s.confirm());
        s.drain();
        assertEquals(List.of("pause"), completed(s));
    }

    @Test void repeatStateScopeAndFalseCondition() {
        var once = event("once", "a", 0, Repeat.ONCE, LockScope.NONE,
            List.of(), new ShowMessage("once"));
        var perLoad = event("load", "a", 0, Repeat.ONCE_PER_MAP_LOAD, LockScope.NONE,
            List.of(), new ShowMessage("load"));
        var repeat = event("repeat", "a", 0, Repeat.REPEATABLE, LockScope.NONE,
            List.of(), new ShowMessage("repeat"));
        var blocked = event("blocked", "a", 0, Repeat.ONCE, LockScope.NONE,
            List.of(new FlagCondition("missing", true)), new ShowMessage("never"));
        var progress = new GameProgress();
        var m = map("a", once, perLoad, repeat, blocked);
        var s = new EventScheduler(m, 1, progress, new Context());
        for (int i = 0; i < 2; i++) {
            s.admit(enter(1, "a"));
            s.drain();
        }
        assertEquals(List.of("load", "once", "repeat", "repeat"), completed(s));
        assertEquals(Set.of(new GameProgress.EventKey("a", "once")), progress.completedOnce());
        assertEquals(Set.of("load"), s.completedPerLoad());
        s.close("reload");
        var next = new EventScheduler(m, 2, progress, new Context());
        next.admit(enter(1, "a"));
        next.drain();
        assertTrue(next.history().isEmpty());
        next.admit(enter(2, "a"));
        next.drain();
        assertEquals(List.of("load", "repeat"), completed(next));
        var other = new EventScheduler(map("b", once), 3, progress, new Context());
        other.admit(enter(3, "a"));
        other.drain();
        assertEquals(List.of("once"), completed(other));
    }

    private static EventDefinition conversation(String id, int priority, Repeat repeat,
                                                List<Condition> conditions, Action... actions) {
        return new EventDefinition(id, List.of(new ActorInteraction("npc")), conditions,
            List.of(actions), Eligibility.PLAYER, repeat, priority, LockScope.PARTICIPANTS);
    }

    @Test void npcConversationSelectsOneBranchAndReevaluatesOnlyOnNewInteraction() {
        var first = conversation("first", 100, Repeat.ONCE, List.of(new FlagCondition("ready", false)),
            new Say("NPC", "First"), new SetFlag("ready", true));
        var second = conversation("second", 100, Repeat.ONCE, List.of(new FlagCondition("ready", true)),
            new Say("NPC", "Second"));
        var state = conversation("state", 50, Repeat.REPEATABLE, List.of(new FlagCondition("ready", true)),
            new Say("NPC", "State"));
        var fallback = conversation("default", 0, Repeat.REPEATABLE, List.of(), new Say("NPC", "Default"));
        var overlappingRegion = new EventDefinition("region", List.of(new RegionInteraction("b")),
            List.of(), List.of(new ShowMessage("region")), Eligibility.PLAYER, Repeat.REPEATABLE, 999, LockScope.NONE);
        var ctx = new Context();
        ctx.positions.put("player", t(2, 0));
        ctx.positions.put("npc", t(3, 0));
        var progress = new GameProgress();
        var s = new EventScheduler(map("map", fallback, state, second, first, overlappingRegion), 1, progress, ctx);
        var fact = new TriggerFact.Interaction(1, "player", t(2, 0), t(3, 0), "npc");
        for (String expected : List.of("first", "second", "state", "state")) {
            s.admit(fact);
            s.drain();
            assertEquals(expected, s.active().eventId());
            assertTrue(s.pending().isEmpty());
            assertNotNull(s.dialogue());
            assertTrue(s.confirm());
            s.drain();
            assertNull(s.active(), "One input must not chain into a second branch");
            assertTrue(s.pending().isEmpty());
        }
        assertEquals(List.of("first", "second", "state", "state"), completed(s));
        assertTrue(progress.flag("ready"));
        assertEquals(2, progress.completedOnce().size());
        assertTrue(ctx.locks.isEmpty());
    }

    @Test void npcFallbackIsRepeatableAndTiesAreStable() {
        var unavailable = conversation("unavailable", 100, Repeat.ONCE,
            List.of(new FlagCondition("ready", true)), new Say("NPC", "Not yet"));
        var alpha = conversation("alpha", 50, Repeat.ONCE, List.of(), new Say("NPC", "Alpha"));
        var beta = conversation("beta", 50, Repeat.ONCE, List.of(), new Say("NPC", "Beta"));
        var fallback = conversation("default", 0, Repeat.REPEATABLE, List.of(), new Say("NPC", "Default"));
        var progress = new GameProgress();
        var s = new EventScheduler(map("map", fallback, beta, unavailable, alpha), 1, progress, new Context());
        var fact = new TriggerFact.Interaction(1, "player", t(1, 0), t(2, 0), "npc");
        for (String expected : List.of("alpha", "beta", "default", "default")) {
            s.admit(fact);
            s.drain();
            assertEquals(expected, s.active().eventId());
            assertTrue(s.confirm());
            s.drain();
            assertNull(s.active());
        }
        assertEquals(List.of("alpha", "beta", "default", "default"), completed(s));
        assertEquals(2, progress.completedOnce().size());
        assertTrue(progress.flags().isEmpty());
        var reloaded = new EventScheduler(map("map", fallback, beta, unavailable, alpha), 2, progress, new Context());
        reloaded.admit(new TriggerFact.Interaction(2, "player", t(1, 0), t(2, 0), "npc"));
        reloaded.drain();
        assertEquals("default", reloaded.active().eventId());
    }

    @Test void settlingRevalidatesInteractionAndReleasesLocksOnCancellation() {
        var e = new EventDefinition("talk", List.of(new ActorInteraction("npc")), List.of(),
            List.of(new WaitForConfirm()), Eligibility.PLAYER, Repeat.ONCE, 0, LockScope.PARTICIPANTS);
        var context = new Context();
        context.moving.add("npc");
        var progress = new GameProgress();
        var s = new EventScheduler(map("a", e), 1, progress, context);
        var fact = new TriggerFact.Interaction(1, "player", t(1, 0), t(2, 0), "npc");
        s.admit(fact);
        s.drain();
        assertEquals(Phase.SETTLING, s.active().phase());
        assertEquals(Set.of("player", "npc"), context.locks);
        context.valid = false;
        context.moving.clear();
        s.drain();
        assertNull(s.active());
        assertTrue(context.locks.isEmpty());
        assertTrue(progress.completedOnce().isEmpty());
        assertTrue(s.history().stream().anyMatch(x -> x.state() == State.CANCELLED));
        context.valid = true;
        s.admit(fact);
        s.drain();
        assertTrue(s.confirm());
        s.drain();
        assertEquals(List.of("talk"), completed(s));
    }

    @Test void failedTransferPreservesEffectsAndContinuesQueueWithoutRetry() {
        var transfer = event("transfer", "a", 10, Repeat.ONCE, LockScope.PARTICIPANTS,
            List.of(), new SetFlag("partial", true), new TransferMap("b", t(0, 0)));
        var next = event("next", "a", 0, Repeat.REPEATABLE, LockScope.NONE,
            List.of(new FlagCondition("partial", true)), new ShowMessage("next"));
        var context = new Context();
        context.failTransfer = true;
        var progress = new GameProgress();
        var s = new EventScheduler(map("a", transfer, next), 1, progress, context);
        s.admit(enter(1, "a"));
        s.drain();
        assertTrue(progress.flag("partial"));
        assertTrue(progress.completedOnce().isEmpty());
        assertEquals(0, context.commits);
        assertEquals(List.of("next"), completed(s));
        assertTrue(context.locks.isEmpty());
        assertFalse(s.closed());
        assertTrue(s.history().stream().anyMatch(x -> x.outcome() == Outcome.FAILED
            && "TRANSFER_MAP".equals(x.actionType()) && x.actionIndex() == 1));
        context.failTransfer = false;
        context.beforeCommit = () -> {
            assertTrue(s.closed());
            assertTrue(progress.completedOnce().contains(new GameProgress.EventKey("a", "transfer")));
            assertTrue(s.pending().isEmpty());
            assertTrue(context.locks.isEmpty());
        };
        s.admit(enter(1, "a"));
        s.drain();
        assertEquals(1, context.commits);
        assertEquals(List.of("next", "transfer"), completed(s));
        assertTrue(s.history().stream().anyMatch(x -> x.eventId().equals("next") && x.state() == State.CANCELLED));
    }

    @Test void closeCancelsActiveAndPendingWithoutConsumption() {
        var e = event("hold", "a", 1, Repeat.ONCE, LockScope.ALL, List.of(), new WaitForConfirm());
        var other = event("other", "a", 0, Repeat.ONCE, LockScope.NONE, List.of(), new ShowMessage("x"));
        var progress = new GameProgress();
        var c = new Context();
        var s = new EventScheduler(map("a", e, other), 1, progress, c);
        s.admit(enter(1, "a"));
        s.drain();
        assertEquals(Set.of("player", "npc"), c.locks);
        s.close("diagnostic reset");
        s.close("again");
        assertTrue(s.closed());
        assertNull(s.active());
        assertTrue(s.pending().isEmpty());
        assertTrue(c.locks.isEmpty());
        assertEquals(1, c.releases);
        assertTrue(progress.completedOnce().isEmpty());
        assertEquals(2, s.history().stream().filter(x -> x.state() == State.CANCELLED).count());
        assertFalse(s.confirm());
    }

    @Test void sameEventCoalescesAcrossActorsAndHistoryIsBounded() {
        var e = new EventDefinition("shared", List.of(new PositionTrigger(Transition.ENTER, "a")),
            List.of(), List.of(new ShowMessage("x")), Eligibility.ALL, Repeat.REPEATABLE, 0, LockScope.NONE);
        var s = new EventScheduler(map("a", e), 1, new GameProgress(), new Context());
        s.admit(enter(1, "a"));
        s.admit(new TriggerFact.Step(1, "npc", t(2, 0), t(1, 0)));
        assertEquals(1, s.pending().size());
        s.drain();
        assertEquals(List.of("shared"), completed(s));
        for (int i = 0; i < 100; i++) {
            s.admit(enter(1, "a"));
            s.drain();
        }
        assertEquals(64, s.history().size());
        assertEquals(State.COMPLETED, s.history().getLast().state());
    }

    private static DialogueChoice conditionalChoice() {
        var gate = new When("test.when", "PARTY_HAS:char_b", atom(new PartyMemberCondition("char_b", true)));
        return new DialogueChoice("Select", List.of(
            new DialogueOption("hidden", "Hidden", List.of(new SetFlag("hidden", true)), gate, ChoiceUnavailable.HIDE, null),
            new DialogueOption("disabled", "Disabled", List.of(new SetFlag("disabled", true)), gate, ChoiceUnavailable.DISABLE, "Requires companion"),
            new DialogueOption("fallback", "Fallback", List.of(new SetFlag("fallback", true))),
            new DialogueOption("other", "Other", List.of(new SetFlag("other", true)))), "hidden");
    }

    @Test void choicesProjectUnknownAndFalseWithoutChangingAuthoredIds() {
        var choice = conditionalChoice();
        var unknown = DialogueChoiceView.project(choice, null, Map.of(), null);
        assertEquals(List.of("disabled", "fallback", "other"), unknown.options().stream().map(DialogueChoiceView.Option::id).toList());
        assertEquals(ConditionExpression.Truth.UNKNOWN, unknown.options().getFirst().availability());
        assertEquals("Requires companion", unknown.options().getFirst().reason());
        assertEquals("fallback", unknown.selectedId());
        var absent = DialogueChoiceView.project(choice, null, Map.of(), new EventMatcher.Resources(0, Map.of(), Set.of()));
        assertEquals(ConditionExpression.Truth.FALSE, absent.options().getFirst().availability());
        var present = DialogueChoiceView.project(choice, null, Map.of(), new EventMatcher.Resources(0, Map.of(), Set.of("char_b")));
        assertEquals(List.of("hidden", "disabled", "fallback", "other"), present.enabledIds());
        assertEquals("hidden", present.selectedId());
        assertEquals(4, choice.options().size());
    }

    @Test void movementSkipsDisabledAndHiddenAndOnlyCommitsSelectedId() {
        var choice = conditionalChoice();
        var e = event("options", "a", 1, Repeat.ONCE, LockScope.ALL, List.of(), choice);
        var ctx = new Context();
        ctx.resources = new EventMatcher.Resources(0, Map.of(), Set.of());
        var p = new GameProgress();
        var s = new EventScheduler(map("map", e), 1, p, ctx);
        s.admit(enter(1, "a"));
        s.drain();
        assertEquals("fallback", s.dialogueChoiceView().selectedId());
        assertTrue(s.moveDialogueChoice(-1));
        assertEquals("other", s.dialogueChoiceView().selectedId());
        assertTrue(s.moveDialogueChoice(1));
        assertEquals("fallback", s.dialogueChoiceView().selectedId());
        assertTrue(s.confirm());
        s.drain();
        assertEquals(Map.of("fallback", true), p.flags());
        assertTrue(ctx.locks.isEmpty());
        assertEquals(Set.of(new GameProgress.EventKey("map", "options")), p.completedOnce());
    }

    @Test void lossBeforeConfirmationAndBetweenConfirmationAndDrainNeverChoosesAnotherBranch() {
        for (boolean afterConfirm : List.of(false, true)) {
            var e = event("options", "a", 1, Repeat.ONCE, LockScope.ALL, List.of(), conditionalChoice());
            var ctx = new Context();
            ctx.resources = new EventMatcher.Resources(0, Map.of(), Set.of("char_b"));
            var p = new GameProgress();
            var s = new EventScheduler(map("map", e), 1, p, ctx);
            s.admit(enter(1, "a"));
            s.drain();
            assertEquals("hidden", s.dialogueChoiceView().selectedId());
            if (afterConfirm) {
                assertTrue(s.confirm());
            }
            ctx.resources = new EventMatcher.Resources(0, Map.of(), Set.of());
            if (!afterConfirm) {
                assertFalse(s.confirm());
            }
            s.drain();
            assertNotNull(s.active());
            assertEquals("fallback", s.dialogueChoiceView().selectedId());
            assertTrue(p.flags().isEmpty());
            assertTrue(p.completedOnce().isEmpty());
            assertTrue(s.cancelChoice());
            assertTrue(ctx.locks.isEmpty());
            s.admit(enter(1, "a"));
            s.drain();
            assertTrue(s.confirm());
            s.drain();
            assertEquals(Map.of("fallback", true), p.flags());
        }
    }
}
