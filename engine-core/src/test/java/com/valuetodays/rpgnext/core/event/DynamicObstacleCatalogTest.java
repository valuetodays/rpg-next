package com.valuetodays.rpgnext.core.event;

import com.valuetodays.rpgnext.core.CollisionMap;
import com.valuetodays.rpgnext.core.DynamicObstacles;
import com.valuetodays.rpgnext.core.TileMap;
import com.valuetodays.rpgnext.core.TilePosition;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;
import static com.valuetodays.rpgnext.core.GridMovement.Direction.*;
import static com.valuetodays.rpgnext.core.event.EventDefinition.*;
import static org.junit.jupiter.api.Assertions.*;

class DynamicObstacleCatalogTest {
    private static TilePosition t(int x, int y) {
        return new TilePosition(x, y);
    }

    private static final CollisionMap COLLISION = new CollisionMap(new TileMap(8, 8, 32), Set.of(t(7, 7)));
    private static final String FLAG = "gate_open";
    private static final TilePosition GATE = t(3, 3);
    private static final Map<String, GridRegion> REGIONS = Map.of("gate", GridRegion.tile("gate", GATE));

    private static DynamicObstacles.Group group(String flag, TilePosition tile) {
        return new DynamicObstacles.Group("gate", List.of(tile), flag, false);
    }

    private static EventMap map(String id, List<DynamicObstacles.Group> groups, List<EventDefinition> events) {
        return new EventMap(id, COLLISION, t(0, 0), Map.of(), REGIONS, events,
            Map.of(), Set.of(), Map.of(), Set.of(), Map.of(), groups);
    }

    private static EventDefinition interaction(String id, List<Action> actions) {
        return new EventDefinition(id, List.of(new RegionInteraction("gate")), List.of(), actions,
            Eligibility.PLAYER, Repeat.ONCE, 0, LockScope.ALL);
    }

    private static EventCatalog catalog(EventMap a, EventMap b) {
        return new EventCatalog(Map.of(a.id(), a, b.id(), b));
    }

    @Test void immutableMapMetadataAndExistingConstructorRemainValueEquivalent() {
        var groups = new ArrayList<>(List.of(group(FLAG, GATE)));
        var a = map("a", groups, List.of());
        groups.clear();
        assertEquals(List.of(group(FLAG, GATE)), a.obstacleGroups());
        assertThrows(UnsupportedOperationException.class, () -> a.obstacleGroups().clear());
        assertEquals(COLLISION, a.dynamicObstacles().collision());
        assertTrue(a.dynamicObstacles().isBlocked(GATE, ignored -> false));
        assertEquals(a, map("a", List.of(group(FLAG, GATE)), List.of()));
        var old = new EventMap("a", COLLISION, t(0, 0), Map.of(), REGIONS, List.of());
        assertEquals(old, map("a", List.of(), List.of()));
        assertTrue(old.obstacleGroups().isEmpty());
        assertThrows(IllegalArgumentException.class, () -> map("a", List.of(group(FLAG, t(7, 7))), List.of()));
    }

    @Test void protectsPlayerNpcAndExplicitTemporarySpawnEvenWhenNormallyOpen() {
        var openAtSpawn = new DynamicObstacles.Group("gate", List.of(t(0, 0)), FLAG, true);
        assertThrows(IllegalArgumentException.class, () -> map("a", List.of(openAtSpawn), List.of()));
        assertThrows(IllegalArgumentException.class, () -> new EventMap("a", COLLISION, t(0, 0),
            Map.of("npc", GATE), REGIONS, List.of(), Map.of(), Set.of("npc"), Map.of(), Set.of(), Map.of(),
            List.of(group(FLAG, GATE))));
        var scene = interaction("scene", List.of(new SpawnActor("npc", GATE, DOWN), new DespawnActor("npc")));
        var failure = assertThrows(IllegalArgumentException.class, () -> new EventMap("a", COLLISION, t(0, 0),
            Map.of("npc", t(2, 2)), REGIONS, List.of(scene), Map.of(), Set.of("npc"), Map.of(), Set.of(), Map.of(),
            List.of(group(FLAG, GATE))));
        assertTrue(failure.getMessage().contains("scene spawn"));
    }

    @Test void flagIsUniqueAcrossMapsAndCannotBeIntegerVariableOrPresenceRule() {
        var a = map("a", List.of(group(FLAG, GATE)), List.of());
        var b = map("b", List.of(group("other_gate_open", GATE)), List.of());
        assertEquals(Set.of(FLAG, "other_gate_open"), catalog(a, b).obstacleFlags());
        assertThrows(IllegalArgumentException.class, () -> catalog(a, map("b", List.of(group(FLAG, GATE)), List.of())));
        assertThrows(IllegalArgumentException.class, () -> new EventCatalog(Map.of("a", a),
            new StoryVariables(Map.of(FLAG, new StoryVariables.Definition(0, 0, 1)))));
        var presence = new EventMap("b", COLLISION, t(0, 0), Map.of("npc", t(2, 2)), REGIONS, List.of(),
            Map.of("npc", List.of(new FlagCondition(FLAG, true))));
        var failure = assertThrows(IllegalArgumentException.class, () -> catalog(a, presence));
        assertTrue(failure.getMessage().contains("NPC presence"));
    }

    @Test void ordinaryDirectNestedAndTransactionalWritersAreRejectedAcrossMaps() {
        var a = map("a", List.of(group(FLAG, GATE)), List.of());
        var transition = new CommitFlags(Map.of(FLAG, false), Map.of(FLAG, true));
        var choice = new DialogueChoice("Choose", List.of(
            new DialogueOption("yes", "Yes", List.of(new SetFlag(FLAG, true))),
            new DialogueOption("no", "No", List.of(new Wait(0)))));
        var txn = new ResourceTransaction(new ResourceTransactionSpec(List.of(new MoneyChange(true, 1, null)),
            transition));
        for (var action : List.<Action>of(new SetFlag(FLAG, true), choice, transition,
            new MoneyChange(true, 1, transition), txn)) {
            var b = map("b", List.of(), List.of(interaction("write", List.of(action))));
            var failure = assertThrows(IllegalArgumentException.class, () -> catalog(a, b));
            assertTrue(failure.getMessage().contains("Ordinary action cannot write obstacle flag"));
        }
    }

    @Test void conditionsAndOrdinaryRegionAndRoutineWaypointRemainLegal() {
        var reader = new EventDefinition("read", List.of(new RegionInteraction("gate")),
            List.of(new FlagCondition(FLAG, true)), List.of(new ShowMessage("Open")));
        var routine = new NpcRoutine(List.of(new NpcRoutine.Move(GATE), new NpcRoutine.Wait(.1)));
        var a = new EventMap("a", COLLISION, t(0, 0), Map.of("npc", t(2, 2)), REGIONS, List.of(reader),
            Map.of(), Set.of(), Map.of("npc", routine), Set.of(), Map.of(), List.of(group(FLAG, GATE)));
        assertEquals(Set.of(FLAG), new EventCatalog(Map.of("a", a)).obstacleFlags());
    }

    @Test void protectsTransferArrivalAndDirectedEntryButNotOrdinaryInteractionRegion() {
        var target = map("b", List.of(group(FLAG, GATE)), List.of());
        var arriving = interaction("transfer", List.of(new TransferMap("b", GATE)));
        var a = map("a", List.of(), List.of(arriving));
        var blockedArrival = assertThrows(IllegalArgumentException.class, () -> catalog(a, target));
        assertTrue(blockedArrival.getMessage().contains("transfer arrival"));

        var door = new EventDefinition("door", List.of(new PositionTrigger(Transition.ENTER, "gate")),
            List.of(), List.of(new TransferMap("b", t(0, 0), null, false, false, UP)),
            Eligibility.PLAYER, Repeat.REPEATABLE, 0, LockScope.PARTICIPANTS);
        var source = map("a", List.of(group(FLAG, GATE)), List.of(door));
        var blockedEntry = assertThrows(IllegalArgumentException.class,
            () -> catalog(source, map("b", List.of(), List.of())));
        assertTrue(blockedEntry.getMessage().contains("directed door entry"));
        assertDoesNotThrow(() -> catalog(map("a", List.of(group(FLAG, GATE)),
            List.of(interaction("transfer", List.of(new TransferMap("b", t(0, 0)))))),
            map("b", List.of(), List.of())));
    }

    @Test void protectsBothWorldNpcPassageEndpointsIncludingRoutineCrossings() {
        var crossing = new WorldNpc.Crossing("a", GATE, "b", t(4, 4), UP);
        var routine = new NpcRoutine(List.of(new NpcRoutine.Wait(.1), new NpcRoutine.Cross(crossing)));
        var a = new EventMap("a", COLLISION, t(0, 0), Map.of("worker", t(2, 2)), REGIONS, List.of(),
            Map.of(), Set.of(), Map.of("worker", routine), Set.of(), Map.of("worker", new WorldNpc.Slot("char_z", true)),
            List.of());
        var b = new EventMap("b", COLLISION, t(0, 0), Map.of("worker", t(2, 2)), REGIONS, List.of(),
            Map.of(), Set.of(), Map.of(), Set.of(), Map.of("worker", new WorldNpc.Slot("char_z", false)),
            List.of());
        assertDoesNotThrow(() -> catalog(a, b));
        var blockedExit = new EventMap("a", COLLISION, t(0, 0), a.npcSpawns(), REGIONS, List.of(),
            Map.of(), Set.of(), a.npcRoutines(), Set.of(), a.worldNpcs(), List.of(group(FLAG, GATE)));
        var blockedArrival = new EventMap("b", COLLISION, t(0, 0), b.npcSpawns(), REGIONS, List.of(),
            Map.of(), Set.of(), Map.of(), Set.of(), b.worldNpcs(), List.of(group(FLAG, crossing.arrival())));
        assertTrue(assertThrows(IllegalArgumentException.class, () -> catalog(blockedExit, b))
            .getMessage().contains("world NPC passage"));
        assertTrue(assertThrows(IllegalArgumentException.class, () -> catalog(a, blockedArrival))
            .getMessage().contains("world NPC passage"));
    }

    @Test void runtimeRejectsUnwiredMetadataRatherThanSilentlyIgnoringCollision() {
        var a = map("a", List.of(group(FLAG, GATE)), List.of());
        var catalog = new EventCatalog(Map.of("a", a));
        assertEquals("Dynamic obstacle runtime is not enabled",
            assertThrows(IllegalArgumentException.class, () -> new RuntimeCoordinator(catalog, "a")).getMessage());
        var legacy = new EventCatalog(Map.of("a", map("a", List.of(), List.of())));
        assertDoesNotThrow(() -> new RuntimeCoordinator(legacy, "a"));
    }
}
