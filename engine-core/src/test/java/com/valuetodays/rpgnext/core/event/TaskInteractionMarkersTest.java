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

class TaskInteractionMarkersTest {
    private static final TilePosition LEFT = new TilePosition(1, 2);
    private static final TilePosition RIGHT = new TilePosition(3, 2);
    private static final TilePosition ORIGIN = new TilePosition(1, 3);
    private static final EventMatcher.Resources EMPTY = new EventMatcher.Resources(0, Map.of(), Set.of("char_a"));

    @Test void markerAnchorsOneEligibleTileAndDoesNotFollowReadyTile() {
        List<Trigger> actors = List.of(new ActorInteraction("left"), new ActorInteraction("right"));
        var task = new EventDefinition("task", actors, List.of(), List.of(new Say("NPC", "task")),
            Eligibility.PLAYER, Repeat.ONCE, 10, LockScope.ALL, TaskHint.SIDE);
        var normal = new EventDefinition("normal", actors, List.of(), List.of(new Say("NPC", "normal")),
            Eligibility.PLAYER, Repeat.REPEATABLE, 0, LockScope.ALL);
        var blocker = new EventDefinition("blocker", List.of(new ActorInteraction("left")),
            List.of(new FlagCondition("blocked", true)), List.of(new Say("NPC", "blocked")),
            Eligibility.PLAYER, Repeat.REPEATABLE, 20, LockScope.ALL);
        var map = new EventMap("test", new CollisionMap(new TileMap(5, 5, 32), Set.of()),
            ORIGIN, Map.of("left", LEFT, "right", RIGHT), Map.of(), List.of(task, normal, blocker));
        var r = new RuntimeCoordinator(new EventCatalog(Map.of("test", map)), "test");
        var m = TaskInteractionMarkers.collect(r, EMPTY);
        assertEquals(List.of(new TaskInteractionMarkers.Marker("task", TaskHint.SIDE, LEFT, true, LEFT)), m);
        r.resetMap("test", new TilePosition(3, 3));
        assertEquals(List.of(new TaskInteractionMarkers.Marker("task", TaskHint.SIDE, LEFT, true, RIGHT)),
            TaskInteractionMarkers.collect(r, EMPTY));
        r.progress().setFlag("blocked", true);
        assertEquals(List.of(new TaskInteractionMarkers.Marker("task", TaskHint.SIDE, RIGHT, true, RIGHT)),
            TaskInteractionMarkers.collect(r, EMPTY));
        r.advanceFrame(0, new RuntimeCoordinator.Input(null, null, true, false, List.of()));
        assertTrue(TaskInteractionMarkers.collect(r, EMPTY).isEmpty());
    }

    @Test void invalidAutomaticAndShopHintsAreRejectedAndLegacyDefaultsToNone() {
        var action = List.<Action>of(new Say("NPC", "text"));
        var trigger = List.<Trigger>of(new ActorInteraction("npc"));
        assertEquals(TaskHint.NONE, new EventDefinition("legacy", trigger, List.of(), action,
            Eligibility.PLAYER, Repeat.REPEATABLE, 0, LockScope.ALL).taskHint());
        var automatic = assertThrows(IllegalArgumentException.class, () -> new EventDefinition("automatic",
            List.of(new PositionTrigger(Transition.ENTER, "region")), List.of(), action,
            Eligibility.PLAYER, Repeat.REPEATABLE, 0, LockScope.ALL, TaskHint.MAIN));
        assertTrue(automatic.getMessage().contains("Task hint requires a player interaction"));
        var shop = assertThrows(IllegalArgumentException.class, () -> new EventDefinition("shop",
            List.of(new RegionInteraction("region")), List.of(), List.of(new OpenShop("shop")),
            Eligibility.PLAYER, Repeat.REPEATABLE, 0, LockScope.ALL, TaskHint.SIDE));
        assertTrue(shop.getMessage().contains("Task hint requires a player interaction"));
    }
}
