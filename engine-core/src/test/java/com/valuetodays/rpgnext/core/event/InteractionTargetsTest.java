package com.valuetodays.rpgnext.core.event;

import com.valuetodays.rpgnext.core.CollisionMap;
import com.valuetodays.rpgnext.core.TileMap;
import com.valuetodays.rpgnext.core.TilePosition;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

import static com.valuetodays.rpgnext.core.event.EventDefinition.*;
import static org.junit.jupiter.api.Assertions.*;

class InteractionTargetsTest {
    private static final TilePosition LEFT = new TilePosition(1, 2);
    private static final TilePosition RIGHT = new TilePosition(3, 2);
    private static final TilePosition ORIGIN = new TilePosition(1, 3);
    private static final EventMatcher.Resources EMPTY = new EventMatcher.Resources(0, Map.of(), Set.of("char_a"));
    private static final RuntimeCoordinator.Input E = new RuntimeCoordinator.Input(null, null, true, false, List.of());

    private static EventDefinition event(String id, List<Trigger> triggers, List<Condition> conditions,
                                         Repeat repeat, int priority) {
        return new EventDefinition(id, triggers, conditions, List.of(new Say("NPC", id)),
            Eligibility.PLAYER, repeat, priority, LockScope.ALL);
    }

    @Test void multipleActorTriggersFollowActualWinningBranchAndExplicitSelection() {
        List<Trigger> actors = List.of(new ActorInteraction("left"), new ActorInteraction("right"));
        var task = event("task", actors, List.of(new FlagCondition("known", true)), Repeat.ONCE, 10);
        var ordinary = event("ordinary", actors, List.of(), Repeat.REPEATABLE, 0);
        var blocker = event("blocker", List.of(new ActorInteraction("left")),
            List.of(new FlagCondition("blocked", true)), Repeat.REPEATABLE, 20);
        var map = new EventMap("test", new CollisionMap(new TileMap(5, 5, 32), Set.of()),
            ORIGIN, Map.of("left", LEFT, "right", RIGHT), Map.of(), List.of(task, ordinary, blocker));
        var r = new RuntimeCoordinator(new EventCatalog(Map.of("test", map)), "test");
        assertTrue(InteractionTargets.collect(r, EMPTY, task::equals).isEmpty());
        r.progress().setFlag("known", true);
        var before = r.snapshot();
        var history = r.history();
        var marker = InteractionTargets.collect(r, EMPTY, task::equals).getFirst();
        assertEquals(Set.of(LEFT, RIGHT), marker.tiles());
        assertEquals(LEFT, marker.readyTile());
        assertTrue(InteractionTargets.collect(r, EMPTY, event -> false).isEmpty());
        assertEquals(before, r.snapshot());
        assertEquals(history, r.history());

        r.progress().setFlag("blocked", true);
        var restricted = InteractionTargets.collect(r, EMPTY, task::equals).getFirst();
        assertEquals(Set.of(RIGHT), restricted.tiles());
        assertNull(restricted.readyTile());
        r.advanceFrame(0, E);
        assertEquals("blocker", r.dialogue().text());
        assertTrue(InteractionTargets.collect(r, EMPTY, task::equals).isEmpty());
    }

    @Test void multipleRegionsRequireSpatialResourcesAndUnambiguousCurrentEligibility() {
        var task = event("task", List.of(new RegionInteraction("left"), new RegionInteraction("right")),
            List.of(new FlagCondition("known", true), new ActorInRegion("approach"),
                new MoneyCondition(2, true), new ItemCondition("token", 1, true),
                new PartyMemberCondition("char_b", true)), Repeat.REPEATABLE, 10);
        var competitor = event("other", List.of(new RegionInteraction("right")),
            List.of(new FlagCondition("blocked", true)), Repeat.REPEATABLE, 0);
        var step = event("step", List.of(new PositionTrigger(Transition.ENTER, "approach")),
            List.of(), Repeat.REPEATABLE, 0);
        var map = new EventMap("test", new CollisionMap(new TileMap(5, 5, 32), Set.of(LEFT, RIGHT)),
            ORIGIN, Map.of(), Map.of("left", GridRegion.tile("left", LEFT),
                "right", GridRegion.tile("right", RIGHT),
                "approach", new GridRegion("approach", Set.of(ORIGIN, new TilePosition(3, 3)))),
            List.of(task, competitor, step));
        var r = new RuntimeCoordinator(new EventCatalog(Map.of("test", map)), "test");
        var resources = new EventMatcher.Resources(2, Map.of("token", 1), Set.of("char_a", "char_b"));
        assertTrue(InteractionTargets.collect(r, resources, task::equals).isEmpty());
        r.progress().setFlag("known", true);
        assertTrue(InteractionTargets.collect(r, EMPTY, task::equals).isEmpty());
        assertTrue(InteractionTargets.collect(r, resources, step::equals).isEmpty());
        var ready = InteractionTargets.collect(r, resources, task::equals).getFirst();
        assertEquals(Set.of(LEFT, RIGHT), ready.tiles());
        assertEquals(LEFT, ready.readyTile());
        r.progress().setFlag("blocked", true);
        var restricted = InteractionTargets.collect(r, resources, task::equals).getFirst();
        assertEquals(Set.of(LEFT), restricted.tiles());
        r.resetMap("test", new TilePosition(3, 3));
        assertNull(InteractionTargets.collect(r, resources, task::equals).getFirst().readyTile());
    }
}
