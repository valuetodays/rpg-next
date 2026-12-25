package com.valuetodays.rpgnext.core.event;

import com.valuetodays.rpgnext.core.CollisionMap;
import com.valuetodays.rpgnext.core.TileMap;
import com.valuetodays.rpgnext.core.TilePosition;
import com.valuetodays.rpgnext.core.content.MapObjectCatalog;
import com.valuetodays.rpgnext.core.content.MapObjectCatalog.Definition;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

import static com.valuetodays.rpgnext.core.event.EventDefinition.*;
import static com.valuetodays.rpgnext.core.content.MapObjectCatalog.Collision.MAP;
import static org.junit.jupiter.api.Assertions.*;

class MapObjectCatalogTest {
    private static final TilePosition TARGET = new TilePosition(2, 2);
    private static final TilePosition SPAWN = new TilePosition(2, 3);
    private static final TilePosition DECOR = new TilePosition(1, 1);
    private static final EventMatcher.Resources EMPTY = new EventMatcher.Resources(0, Map.of(), Set.of("char_a"));
    private static final RuntimeCoordinator.Input E = new RuntimeCoordinator.Input(null, null, true, false, List.of());

    private static EventCatalog catalog() {
        var collect = new EventDefinition("collect", List.of(new RegionInteraction("target")),
            List.of(new FlagCondition("known", true)), List.of(new ConfirmChoice("Collect?"), new SetFlag("done", true)),
            Eligibility.PLAYER, Repeat.ONCE, 0, LockScope.ALL);
        var ordinary = new EventDefinition("ordinary", List.of(new RegionInteraction("other")), List.of(),
            List.of(new Say("NPC", "Ordinary")), Eligibility.PLAYER, Repeat.REPEATABLE, 0, LockScope.ALL);
        var collision = new CollisionMap(new TileMap(5, 5, 32), Set.of(TARGET));
        var a = new EventMap("a", collision, SPAWN, Map.of(),
            Map.of("target", GridRegion.tile("target", TARGET), "other", GridRegion.tile("other", DECOR)),
            List.of(collect, ordinary));
        var b = new EventMap("b", collision, SPAWN, Map.of(), Map.of(), List.of());
        return new EventCatalog(Map.of("a", a, "b", b));
    }

    private static Definition object(String id, TilePosition tile, String event, List<FlagCondition> conditions) {
        return new Definition("a", id, tile, null, event, conditions, MAP);
    }

    @Test void visibilityUsesCommittedStateAndCancelledInteractionDoesNotConsumeObject() {
        var catalog = catalog();
        var collect = object("collectible", TARGET, "collect", List.of());
        var decor = object("decoration", DECOR, null, List.of(new FlagCondition("done", true)));
        var objects = new MapObjectCatalog(List.of(collect, decor));
        objects.validateCatalog(catalog);
        var r = new RuntimeCoordinator(catalog, "a");
        assertTrue(objects.visible(r, EMPTY).isEmpty());
        r.progress().setFlag("known", true);
        var before = r.snapshot();
        assertEquals(List.of(collect), objects.visible(r, EMPTY));
        assertEquals(before, r.snapshot());
        assertFalse(r.map().collision().isWalkable(TARGET));
        r.advanceFrame(0, E);
        assertNotNull(r.choicePrompt());
        assertEquals(List.of(collect), objects.visible(r, EMPTY));
        r.advanceFrame(0, new RuntimeCoordinator.Input(null, null, false, false, List.of(), true));
        assertFalse(r.progress().flag("done"));
        assertTrue(r.progress().completedOnce().isEmpty());
        assertEquals(List.of(collect), objects.visible(r, EMPTY));
        r.advanceFrame(0, RuntimeCoordinator.Input.NONE);
        r.advanceFrame(0, E);
        assertNotNull(r.choicePrompt());
        r.advanceFrame(0, new RuntimeCoordinator.Input(null, null, false, true, List.of()));
        assertTrue(r.progress().flag("done"));
        assertTrue(r.progress().completedOnce().contains(new GameProgress.EventKey("a", "collect")));
        assertEquals(List.of(decor), objects.visible(r, EMPTY));
        r.resetMap("b", SPAWN);
        assertTrue(objects.visible(r, EMPTY).isEmpty());
        r.resetMap("a", SPAWN);
        assertEquals(List.of(decor), objects.visible(r, EMPTY));
        assertTrue(r.map().collision().isWalkable(DECOR));
    }

    @Test void chestKeepsClosedOnFailureAndOpenedAfterSuccessfulOnceEvenIfGuardChanges() {
        var loot = new EventDefinition("loot", List.of(new RegionInteraction("target")),
            List.of(new FlagCondition("known", true)), List.of(new GrantLoot(Map.of("herb", 1), 5)),
            Eligibility.PLAYER, Repeat.ONCE, 0, LockScope.ALL);
        var collision = new CollisionMap(new TileMap(5, 5, 32), Set.of(TARGET));
        var a = new EventMap("a", collision, SPAWN, Map.of(),
            Map.of("target", GridRegion.tile("target", TARGET)), List.of(loot));
        var b = new EventMap("b", collision, SPAWN, Map.of(), Map.of(), List.of());
        var catalog = new EventCatalog(Map.of("a", a, "b", b));
        var chest = new Definition("a", "chest", TARGET, "closed", "loot", List.of(), MAP,
            MapObjectCatalog.Kind.CHEST, "opened");
        var objects = new MapObjectCatalog(List.of(chest));
        objects.validateCatalog(catalog);
        var r = new RuntimeCoordinator(catalog, "a");
        assertTrue(objects.visible(r, EMPTY).isEmpty());
        r.progress().setFlag("known", true);
        assertEquals(List.of(chest), objects.visible(r, EMPTY));
        assertFalse(MapObjectCatalog.isOpened(r, chest));
        assertEquals("closed", chest.imageFor(false));
        r.advanceFrame(0, E);
        assertInstanceOf(GrantLoot.class, r.sessionRequest());
        r.completeSessionAction(false);
        assertFalse(MapObjectCatalog.isOpened(r, chest));
        assertEquals(List.of(chest), objects.visible(r, EMPTY));
        r.advanceFrame(0, RuntimeCoordinator.Input.NONE);
        r.advanceFrame(0, E);
        assertInstanceOf(GrantLoot.class, r.sessionRequest());
        r.completeSessionAction(true);
        assertTrue(MapObjectCatalog.isOpened(r, chest));
        assertEquals("opened", chest.imageFor(true));
        r.progress().setFlag("known", false);
        assertEquals(List.of(chest), objects.visible(r, EMPTY));
        assertFalse(r.map().collision().isWalkable(TARGET));
        r.resetMap("b", SPAWN);
        assertTrue(objects.visible(r, EMPTY).isEmpty());
        assertFalse(MapObjectCatalog.isOpened(r, chest));
        r.resetMap("a", SPAWN);
        assertEquals(List.of(chest), objects.visible(r, EMPTY));
        assertTrue(MapObjectCatalog.isOpened(r, chest));
    }

    @Test void chestRequiresLootAndOnlyChestCanSpecifyOpenedImage() {
        assertThrows(IllegalArgumentException.class, () -> new Definition("a", "chest", TARGET, null,
            null, List.of(), MAP, MapObjectCatalog.Kind.CHEST, null));
        assertThrows(IllegalArgumentException.class, () -> new Definition("a", "decoration", DECOR, null,
            null, List.of(), MAP, MapObjectCatalog.Kind.OBJECT, "opened"));
        var invalid = new Definition("a", "chest", TARGET, null, "collect", List.of(), MAP,
            MapObjectCatalog.Kind.CHEST, null);
        assertThrows(IllegalArgumentException.class, () -> new MapObjectCatalog(List.of(invalid)).validateCatalog(catalog()));
    }

    @Test void invalidObjectsCannotEnterCatalog() {
        var catalog = catalog();
        var valid = object("collectible", TARGET, "collect", List.of());
        assertThrows(IllegalArgumentException.class, () -> new MapObjectCatalog(List.of(valid, valid)));
        assertThrows(IllegalArgumentException.class, () -> new MapObjectCatalog(List.of(valid,
            object("duplicate_tile", TARGET, null, List.of()))));
        for (var invalid : List.of(
            object("outside", new TilePosition(5, 0), null, List.of()),
            object("missing", TARGET, "missing", List.of()),
            object("wrong_tile", DECOR, "collect", List.of()),
            object("repeatable", DECOR, "ordinary", List.of()),
            object("unwritten_flag", DECOR, null, List.of(new FlagCondition("missing", true))))) {
            assertThrows(IllegalArgumentException.class, () -> new MapObjectCatalog(List.of(invalid)).validateCatalog(catalog));
        }
        assertThrows(IllegalArgumentException.class, () ->
            object("double_guard", TARGET, "collect", List.of(new FlagCondition("done", false))));
    }
}
