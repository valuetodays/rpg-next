package com.valuetodays.rpgnext.core.event;

import com.valuetodays.rpgnext.core.CollisionMap;
import com.valuetodays.rpgnext.core.MovementState;
import com.valuetodays.rpgnext.core.TileMap;
import com.valuetodays.rpgnext.core.TilePosition;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

import static com.valuetodays.rpgnext.core.GridMovement.Direction.*;
import static com.valuetodays.rpgnext.core.event.EventDefinition.*;
import static org.junit.jupiter.api.Assertions.*;

class ShopInteractionMarkersTest {
    private static final TilePosition ORIGIN = new TilePosition(2, 3);
    private static final TilePosition COUNTER = new TilePosition(2, 2);
    private static final EventMatcher.Resources EMPTY = new EventMatcher.Resources(0, Map.of(), Set.of("char_a"));
    private static final RuntimeCoordinator.Input E = new RuntimeCoordinator.Input(null, null, true, false, List.of());

    private static EventDefinition shop(Trigger trigger, Repeat repeat, List<Condition> conditions) {
        return new EventDefinition("vendor", List.of(trigger), conditions, List.of(new OpenShop("goods")),
            Eligibility.PLAYER, repeat, 0, LockScope.ALL);
    }

    private static RuntimeCoordinator runtime(boolean actor, EventDefinition... events) {
        var map = new EventMap("test", new CollisionMap(new TileMap(5, 5, 32), actor ? Set.of() : Set.of(COUNTER)),
            ORIGIN, actor ? Map.of("merchant", COUNTER) : Map.of(), Map.of(
                "counter", GridRegion.tile("counter", COUNTER),
                "approach", GridRegion.tile("approach", ORIGIN)), List.of(events));
        return new RuntimeCoordinator(new EventCatalog(Map.of("test", map)), "test");
    }

    @Test void conditionsAndSpatialApproachProduceReadOnlyProjection() {
        var r = runtime(false, shop(new RegionInteraction("counter"), Repeat.REPEATABLE,
            List.of(new FlagCondition("known", true), new PartyMemberCondition("char_b", true),
                new MoneyCondition(2, true), new ItemCondition("token", 1, true), new ActorInRegion("approach"))));
        var eligible = new EventMatcher.Resources(2, Map.of("token", 1), Set.of("char_a", "char_b"));
        assertTrue(ShopInteractionMarkers.collect(r, eligible).isEmpty());
        r.progress().setFlag("known", true);
        assertTrue(ShopInteractionMarkers.collect(r, EMPTY).isEmpty());
        assertTrue(ShopInteractionMarkers.collect(r,
            new EventMatcher.Resources(2, Map.of("token", 1), Set.of("char_a"))).isEmpty());
        assertTrue(ShopInteractionMarkers.collect(r,
            new EventMatcher.Resources(2, Map.of(), Set.of("char_a", "char_b"))).isEmpty());
        assertTrue(ShopInteractionMarkers.collect(r,
            new EventMatcher.Resources(1, Map.of("token", 1), Set.of("char_a", "char_b"))).isEmpty());
        var before = r.snapshot();
        var history = r.history();
        assertEquals(List.of(new ShopInteractionMarkers.Marker("vendor", Set.of(COUNTER), COUNTER, COUNTER)),
            ShopInteractionMarkers.collect(r, eligible));
        assertEquals(before, r.snapshot());
        assertEquals(history, r.history());
    }

    @Test void repeatableRegionShopHidesDuringRequestAndReturnsAfterClose() {
        var r = runtime(false, shop(new RegionInteraction("counter"), Repeat.REPEATABLE, List.of()));
        assertEquals(COUNTER, ShopInteractionMarkers.collect(r, EMPTY).getFirst().readyTile());
        r.advanceFrame(0, E);
        assertEquals(new OpenShop("goods"), r.sessionRequest());
        assertTrue(ShopInteractionMarkers.collect(r, EMPTY).isEmpty());
        r.completeSessionAction(true);
        assertEquals(COUNTER, ShopInteractionMarkers.collect(r, EMPTY).getFirst().readyTile());
        // Release arrows after the modal lock before pressing a new direction.
        r.advanceFrame(0, RuntimeCoordinator.Input.NONE);
        r.advanceFrame(.01, new RuntimeCoordinator.Input(RIGHT, null, false, false, List.of()));
        assertEquals(MovementState.MOVING, r.movement().state(EventMap.PLAYER_ID));
        var marker = ShopInteractionMarkers.collect(r, EMPTY).getFirst();
        assertEquals(Set.of(COUNTER), marker.tiles());
        assertNull(marker.readyTile());
        assertEquals(COUNTER, marker.labelTile());
    }

    @Test void regionLabelStaysFixedAcrossFacingAndChangingEligibleTiles() {
        var left = new TilePosition(1, 2);
        var right = new TilePosition(3, 2);
        var targets = Set.of(left, COUNTER, right);
        var competing = new EventDefinition("plot", List.of(new RegionInteraction("center")),
            List.of(new FlagCondition("plot", true)), List.of(new Say("Merchant", "Plot")),
            Eligibility.PLAYER, Repeat.REPEATABLE, 10, LockScope.ALL);
        var map = new EventMap("test", new CollisionMap(new TileMap(5, 5, 32), targets),
            ORIGIN, Map.of(), Map.of("counter", new GridRegion("counter", targets),
                "center", GridRegion.tile("center", COUNTER)),
            List.of(shop(new RegionInteraction("counter"), Repeat.REPEATABLE, List.of()), competing));
        var r = new RuntimeCoordinator(new EventCatalog(Map.of("test", map)), "test");
        var initial = ShopInteractionMarkers.collect(r, EMPTY).getFirst();
        assertEquals(targets, initial.tiles());
        assertEquals(COUNTER, initial.readyTile());
        assertEquals(COUNTER, initial.labelTile());

        r.progress().setFlag("plot", true);
        var restricted = ShopInteractionMarkers.collect(r, EMPTY).getFirst();
        assertEquals(Set.of(left, right), restricted.tiles());
        assertNull(restricted.readyTile());
        assertEquals(COUNTER, restricted.labelTile());

        r.resetMap("test", new TilePosition(1, 3));
        var approaching = ShopInteractionMarkers.collect(r, EMPTY).getFirst();
        assertEquals(Set.of(left, right), approaching.tiles());
        assertEquals(left, approaching.readyTile());
        assertEquals(COUNTER, approaching.labelTile());
        r.advanceFrame(0, E);
        assertEquals(new OpenShop("goods"), r.sessionRequest());
        assertTrue(ShopInteractionMarkers.collect(r, EMPTY).isEmpty());
        r.completeSessionAction(true);
        assertEquals(approaching, ShopInteractionMarkers.collect(r, EMPTY).getFirst());
    }

    @Test void onceAndPerLoadConsumptionDoNotAdvertiseExhaustedShops() {
        for (var repeat : List.of(Repeat.ONCE, Repeat.ONCE_PER_MAP_LOAD)) {
            var r = runtime(false, shop(new RegionInteraction("counter"), repeat, List.of()));
            assertFalse(ShopInteractionMarkers.collect(r, EMPTY).isEmpty());
            r.advanceFrame(0, E);
            assertEquals(new OpenShop("goods"), r.sessionRequest());
            r.completeSessionAction(true);
            assertTrue(ShopInteractionMarkers.collect(r, EMPTY).isEmpty());
            r.resetMap("test", ORIGIN);
            assertEquals(repeat == Repeat.ONCE, ShopInteractionMarkers.collect(r, EMPTY).isEmpty());
        }
    }

    @Test void actorPriorityAndRegionAmbiguityNeverAdvertiseCompetingDialogue() {
        var actorShop = shop(new ActorInteraction("merchant"), Repeat.REPEATABLE, List.of());
        var dialogue = new EventDefinition("plot", List.of(new ActorInteraction("merchant")),
            List.of(new FlagCondition("plot", true)), List.of(new Say("Merchant", "Plot")),
            Eligibility.PLAYER, Repeat.REPEATABLE, 10, LockScope.ALL);
        var actor = runtime(true, actorShop, dialogue);
        assertEquals(COUNTER, ShopInteractionMarkers.collect(actor, EMPTY).getFirst().readyTile());
        actor.progress().setFlag("plot", true);
        assertTrue(ShopInteractionMarkers.collect(actor, EMPTY).isEmpty());
        actor.advanceFrame(0, E);
        assertEquals("Plot", actor.dialogue().text());
        assertTrue(ShopInteractionMarkers.collect(actor, EMPTY).isEmpty());

        // An actor branch suppresses region dispatch even when the actor branch is ineligible.
        var actorOverRegion = runtime(true, shop(new RegionInteraction("counter"), Repeat.REPEATABLE, List.of()), dialogue);
        assertTrue(ShopInteractionMarkers.collect(actorOverRegion, EMPTY).isEmpty());

        var otherRegion = new EventDefinition("also", List.of(new RegionInteraction("counter")),
            List.of(new FlagCondition("plot", true)), List.of(new Say("Merchant", "Other")),
            Eligibility.PLAYER, Repeat.REPEATABLE, -1, LockScope.ALL);
        var region = runtime(false, shop(new RegionInteraction("counter"), Repeat.REPEATABLE, List.of()), otherRegion);
        assertFalse(ShopInteractionMarkers.collect(region, EMPTY).isEmpty());
        region.progress().setFlag("plot", true);
        assertTrue(ShopInteractionMarkers.collect(region, EMPTY).isEmpty());
    }

    @Test void absentActorAndUnapproachableRegionHaveNoMarker() {
        var actor = runtime(true, shop(new ActorInteraction("merchant"), Repeat.REPEATABLE, List.of()));
        actor.movement().removeIdleActor("merchant");
        assertTrue(ShopInteractionMarkers.collect(actor, EMPTY).isEmpty());
        var map = new EventMap("test", new CollisionMap(new TileMap(5, 5, 32),
            Set.of(COUNTER, new TilePosition(1, 2), new TilePosition(3, 2), new TilePosition(2, 1),
                new TilePosition(2, 3))), new TilePosition(0, 0), Map.of(),
            Map.of("counter", GridRegion.tile("counter", COUNTER)),
            List.of(shop(new RegionInteraction("counter"), Repeat.REPEATABLE, List.of())));
        var isolated = new RuntimeCoordinator(new EventCatalog(Map.of("test", map)), "test");
        assertTrue(ShopInteractionMarkers.collect(isolated, EMPTY).isEmpty());
    }
}
