package com.valuetodays.rpgnext.core.event;

import com.valuetodays.rpgnext.core.CollisionMap;
import com.valuetodays.rpgnext.core.TileMap;
import com.valuetodays.rpgnext.core.TilePosition;
import org.junit.jupiter.api.Test;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import static com.valuetodays.rpgnext.core.event.EventDefinition.*;
import static org.junit.jupiter.api.Assertions.*;

class EventDefinitionsTest {
    private static TilePosition t(int x, int y) { return new TilePosition(x, y); }
    private static EventDefinition event(String id, Trigger... triggers) {
        return new EventDefinition(id, List.of(triggers), List.of(), List.of(new ShowMessage(id)));
    }
    private static EventMap map(List<EventDefinition> events) {
        return new EventMap("map", new CollisionMap(new TileMap(8, 8, 32), Set.of(t(4, 4))),
            t(0, 0), Map.of("npc", t(2, 2)), Map.of(
                "a", new GridRegion("a", Set.of(t(1, 1), t(2, 1))),
                "b", GridRegion.tile("b", t(1, 1)),
                "wall", GridRegion.tile("wall", t(4, 4))), events);
    }
    private static TriggerFact.Step step(String actor, TilePosition from, TilePosition to) {
        return new TriggerFact.Step(1, actor, from, to);
    }
    private static List<String> ids(EventMap m, TriggerFact fact) {
        return EventMatcher.candidates(m, fact).stream().map(EventDefinition::id).toList();
    }

    @Test void companionEntranceRequiresTemporarySlotWalkableTargetAndAllLock() {
        var entry = new EnterCompanion("npc", List.of(t(3, 3)), com.valuetodays.rpgnext.core.GridMovement.Direction.UP, 1);
        var triggers = List.<Trigger>of(new RegionInteraction("a"));
        assertThrows(IllegalArgumentException.class, () -> new EventDefinition("bad", triggers,
            List.of(), List.of(entry), Eligibility.PLAYER, Repeat.ONCE, 0, LockScope.PARTICIPANTS));
        var scene = new EventDefinition("bad", triggers, List.of(), List.of(entry),
            Eligibility.PLAYER, Repeat.ONCE, 0, LockScope.ALL);
        assertThrows(IllegalArgumentException.class, () -> map(List.of(scene)));
        var blocked = new EnterCompanion("npc", List.of(t(4, 4)), com.valuetodays.rpgnext.core.GridMovement.Direction.UP, 1);
        assertThrows(IllegalArgumentException.class, () -> new EventMap("map",
            new CollisionMap(new TileMap(8, 8, 32), Set.of(t(4, 4))), t(0, 0),
            Map.of("npc", t(2, 2)), Map.of("a", GridRegion.tile("a", t(1, 1))),
            List.of(new EventDefinition("bad", triggers, List.of(), List.of(blocked),
                Eligibility.PLAYER, Repeat.ONCE, 0, LockScope.ALL)), Map.of(), Set.of("npc")));
    }

    @Test void choiceValidationRejectsUnsafeOrNestedActionsAndAmbiguousOptions() {
        var a = new DialogueOption("a", "A", List.of(new Say("NPC", "First")));
        var b = new DialogueOption("b", "B", List.of(new SetFlag("second", true)));
        var choice = new DialogueChoice("Choose", List.of(a, b));
        assertEquals(Set.of("second"), writtenFlags(choice));
        assertThrows(IllegalArgumentException.class, () -> new DialogueChoice("Choose", List.of(a)));
        assertThrows(IllegalArgumentException.class, () -> new DialogueChoice("Choose", List.of(a, b, a)));
        assertThrows(IllegalArgumentException.class, () -> new DialogueChoice("Choose", List.of(a, b, a, b, a)));
        assertThrows(IllegalArgumentException.class, () -> new DialogueOption("a", "A", List.of(choice)));
        assertThrows(IllegalArgumentException.class, () -> new DialogueOption("bad id", "A", List.of(new Wait(0))));
        assertThrows(IllegalArgumentException.class, () -> new DialogueOption("a", "A", List.of(new StartBattle("battle"))));
        assertThrows(IllegalArgumentException.class, () -> new DialogueOption("a", "A", List.of(new Say("NPC", "line", "npc", null))));
        var trigger = List.<Trigger>of(new RegionInteraction("a"));
        assertThrows(IllegalArgumentException.class, () -> new EventDefinition("bad", trigger, List.of(),
            List.of(choice), Eligibility.PLAYER, Repeat.ONCE, 0, LockScope.PARTICIPANTS));
        assertThrows(IllegalArgumentException.class, () -> new EventDefinition("bad", trigger, List.of(),
            List.of(new SetFlag("before", true), choice), Eligibility.PLAYER, Repeat.ONCE, 0, LockScope.ALL));
        assertThrows(IllegalArgumentException.class, () -> new EventDefinition("bad", trigger, List.of(),
            List.of(choice, choice), Eligibility.PLAYER, Repeat.ONCE, 0, LockScope.ALL));
    }

    @Test void regionTransitionTruthTableAndOrDedup() {
        var m = map(List.of(event("enter", new PositionTrigger(Transition.ENTER, "a"),
            new PositionTrigger(Transition.ENTER, "b")),
            event("leave", new PositionTrigger(Transition.LEAVE, "a"))));
        assertEquals(List.of("enter"), ids(m, step("player", t(0, 1), t(1, 1))));
        assertEquals(List.of(), ids(m, step("player", t(1, 1), t(2, 1))));
        assertEquals(List.of("leave"), ids(m, step("player", t(2, 1), t(3, 1))));
        assertEquals(List.of(), ids(m, step("player", t(3, 1), t(4, 1))));
        assertEquals(List.of("enter"), ids(m, step("player", t(3, 1), t(2, 1))));
        assertEquals(List.of(), ids(m, step("npc", t(0, 1), t(1, 1))));
    }

    @Test void priorityThenIdAndNpcOptIn() {
        var tr = List.<Trigger>of(new PositionTrigger(Transition.ENTER, "a"));
        var acts = List.<Action>of(new ShowMessage("x"));
        var m = map(List.of(
            new EventDefinition("z", tr, List.of(), acts, Eligibility.ALL, Repeat.REPEATABLE, 1, LockScope.NONE),
            new EventDefinition("b", tr, List.of(), acts, Eligibility.ALL, Repeat.REPEATABLE, 4, LockScope.NONE),
            new EventDefinition("a", tr, List.of(), acts, Eligibility.NPC, Repeat.REPEATABLE, 4, LockScope.NONE)));
        assertEquals(List.of("a", "b", "z"), ids(m, step("npc", t(0, 1), t(1, 1))));
        assertEquals(List.of("b", "z"), ids(m, step("player", t(0, 1), t(1, 1))));
    }

    @Test void interactionCanMatchBlockedTileAndActor() {
        var m = map(List.of(event("wall", new RegionInteraction("wall")),
            event("talk", new ActorInteraction("npc"))));
        assertEquals(List.of("wall"), ids(m, new TriggerFact.Interaction(1, "player", t(3, 4), t(4, 4), null)));
        assertEquals(List.of("talk"), ids(m, new TriggerFact.Interaction(1, "player", t(1, 2), t(2, 2), "npc")));
        assertEquals(List.of(), ids(m, new TriggerFact.Interaction(1, "player", t(0, 0), t(-1, 0), null)));
    }

    @Test void conditionsAreAndAndUseCurrentPosition() {
        var e = new EventDefinition("conditional", List.of(new PositionTrigger(Transition.ENTER, "a")),
            List.of(new FlagCondition("gate", true), new ActorInRegion("a")), List.of(new ShowMessage("x")));
        var m = map(List.of(e));
        assertFalse(EventMatcher.conditionsHold(m, e, "player", Map.of("player", t(1, 1)), Map.of()));
        assertFalse(EventMatcher.conditionsHold(m, e, "player", Map.of("player", t(0, 1)), Map.of("gate", true)));
        assertTrue(EventMatcher.conditionsHold(m, e, "player", Map.of("player", t(1, 1)), Map.of("gate", true)));
        assertTrue(EventMatcher.conditionsHold(m, event("empty", new RegionInteraction("a")), "player", Map.of(), Map.of()));
    }

    @Test void invalidDefinitionsAndImmutableCollections() {
        assertThrows(IllegalArgumentException.class, () -> new Wait(Double.NaN));
        assertThrows(IllegalArgumentException.class, () -> new Wait(-1));
        assertThrows(IllegalArgumentException.class, () -> new GridRegion("empty", Set.of()));
        assertThrows(IllegalArgumentException.class, () -> map(List.of(event("bad", new RegionInteraction("missing")))));
        assertThrows(IllegalArgumentException.class, () -> map(List.of(event("bad", new ActorInteraction("missing")))));
        var e = event("x", new RegionInteraction("a"));
        assertThrows(IllegalArgumentException.class, () -> map(List.of(e, e)));
        var actions = new ArrayList<Action>(List.of(new ShowMessage("x")));
        var copied = new EventDefinition("copy", List.of(new RegionInteraction("a")), List.of(), actions);
        actions.clear();
        assertEquals(1, copied.actions().size());
        assertThrows(UnsupportedOperationException.class, () -> copied.actions().clear());
        assertThrows(IllegalArgumentException.class, () -> step("player", t(0, 0), t(1, 1)));
    }

    @Test void characterResourceActionsEnforceTerminalGuardAndRepeatContracts() {
        var trigger = List.<Trigger>of(new ActorInteraction("npc"));
        var gain = new AttributeGain("player", new com.valuetodays.rpgnext.core.character.Attributes(0, 0, 1, 0, 0), null);
        var heal = new Recovery("PARTY", 5, 0, false, false, null);
        assertThrows(IllegalArgumentException.class, () -> new AttributeGain("player",
            com.valuetodays.rpgnext.core.character.Attributes.ZERO, null));
        assertThrows(IllegalArgumentException.class, () -> new Recovery("PARTY", 0, 1, false, true, null));
        assertThrows(IllegalArgumentException.class, () -> new EventDefinition("gain", trigger, List.of(),
            List.of(gain), Eligibility.PLAYER, Repeat.REPEATABLE, 1, LockScope.ALL));
        assertThrows(IllegalArgumentException.class, () -> new EventDefinition("heal", trigger, List.of(),
            List.of(heal, new Say("npc", "later")), Eligibility.PLAYER, Repeat.ONCE, 1, LockScope.ALL));
        assertThrows(IllegalArgumentException.class, () -> new EventDefinition("heal", trigger, List.of(),
            List.of(heal), Eligibility.PLAYER, Repeat.ONCE, 1, LockScope.PARTICIPANTS));
        var guarded = new Recovery("player", 5, 0, false, false,
            new CommitFlags(Map.of("treated", false), Map.of("treated", true)));
        assertThrows(IllegalArgumentException.class, () -> new EventDefinition("heal", trigger, List.of(),
            List.of(guarded), Eligibility.PLAYER, Repeat.REPEATABLE, 1, LockScope.ALL));
        assertDoesNotThrow(() -> new EventDefinition("heal", trigger, List.of(),
            List.of(heal), Eligibility.PLAYER, Repeat.REPEATABLE, 1, LockScope.ALL));
        assertEquals(Set.of("treated"), writtenFlags(guarded));
    }

    @Test void transferMustBeFinalPlayerOnlyAndValidDestination() {
        var triggers = List.<Trigger>of(new RegionInteraction("a"));
        var transfer = new TransferMap("map", t(0, 0));
        assertThrows(IllegalArgumentException.class, () -> new EventDefinition("x", triggers, List.of(),
            List.of(transfer, new ShowMessage("later")), Eligibility.PLAYER, Repeat.ONCE, 0, LockScope.ALL));
        assertThrows(IllegalArgumentException.class, () -> new EventDefinition("x", triggers, List.of(),
            List.of(transfer), Eligibility.ALL, Repeat.ONCE, 0, LockScope.ALL));
        assertThrows(IllegalArgumentException.class, () -> new EventDefinition("x", triggers, List.of(),
            List.of(transfer)));
        var valid = new EventDefinition("x", triggers, List.of(), List.of(transfer),
            Eligibility.PLAYER, Repeat.ONCE, 0, LockScope.PARTICIPANTS);
        assertDoesNotThrow(() -> new EventCatalog(Map.of("map", map(List.of(valid)))));
        var bad = new EventDefinition("x", triggers, List.of(), List.of(new TransferMap("map", t(2, 2))),
            Eligibility.PLAYER, Repeat.ONCE, 0, LockScope.PARTICIPANTS);
        assertThrows(IllegalArgumentException.class, () -> new EventCatalog(Map.of("map", map(List.of(bad)))));
    }
}
