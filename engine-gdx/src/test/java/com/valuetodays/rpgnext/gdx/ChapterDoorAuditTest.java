package com.valuetodays.rpgnext.gdx;

import com.valuetodays.rpgnext.core.GridMovement.Direction;
import com.valuetodays.rpgnext.core.MapSpatialData.TriggerMode;
import com.valuetodays.rpgnext.core.TilePosition;
import com.valuetodays.rpgnext.core.event.EventDefinition.*;
import com.valuetodays.rpgnext.core.event.NpcRoutine;
import com.valuetodays.rpgnext.core.event.RuntimeCoordinator;
import com.valuetodays.rpgnext.core.event.WorldNpc;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;

/** F10.03B1: verify ten promoted directions while retaining the legacy M08 pair until B2. */
class ChapterDoorAuditTest {
    @TempDir Path directory;

    private record Door(String source, String region, String target, String spawn,
                        TilePosition trigger, TilePosition arrival, boolean touch, Direction inward) {
        String key() {
            return source + "/" + region;
        }
        boolean migrated() {
            return !source.equals("M08") && !target.equals("M08");
        }
        Direction expectedFacing() {
            return migrated() ? inward : Direction.DOWN;
        }
    }

    private static Door door(String source, String region, String target, String spawn,
                             int x, int y, int ax, int ay, boolean touch, Direction inward) {
        return new Door(source, region, target, spawn, new TilePosition(x, y),
            new TilePosition(ax, ay), touch, inward);
    }

    private static final List<Door> DOORS = List.of(
        door("M01", "inn_door", "M02", "player", 33, 20, 10, 2, true, Direction.UP),
        door("M02", "exit_to_m01", "M01", "from_inn", 10, 1, 33, 19, true, Direction.DOWN),
        door("M01", "pharmacy_door", "M03", "player", 18, 20, 8, 2, true, Direction.UP),
        door("M03", "exit_to_m01", "M01", "from_pharmacy", 8, 1, 18, 19, true, Direction.DOWN),
        door("M01", "east_exit", "M04", "player", 44, 17, 3, 14, true, Direction.RIGHT),
        door("M04", "west_exit", "M01", "from_m04", 2, 14, 43, 17, true, Direction.LEFT),
        door("M04", "warehouse_door", "M05", "player", 26, 16, 10, 2, true, Direction.UP),
        door("M05", "exit_to_m04", "M04", "from_warehouse", 10, 1, 26, 15, true, Direction.DOWN),
        door("M02", "exit_to_kitchen", "M07", "player", 19, 14, 9, 2, true, Direction.UP),
        door("M07", "exit_to_inn", "M02", "from_kitchen", 9, 1, 20, 14, true, Direction.RIGHT),
        door("M01", "elder_home_door", "M08", "player", 10, 9, 1, 3, true, Direction.RIGHT),
        door("M08", "exit_elder_home", "M01", "from_elder_home", 0, 2, 9, 9, false, Direction.LEFT));

    private StoryContentBundle installed() throws Exception {
        var root = directory.resolve("pack");
        StoryContentBundle.exportBundled(root);
        return StoryContentBundle.load(root);
    }

    @Test void accountsForEveryPhysicalTransferAndSeparatesScriptedTransfersAndEnding() throws Exception {
        var bundle = installed();
        assertEquals(7, bundle.manifest().maps().size());
        var spatial = bundle.maps().spatialCatalog();
        var actual = new HashSet<String>();
        int scripted = 0;
        for (var map : bundle.chapter().catalog().maps().values()) {
            for (var event : map.events()) {
                for (var action : event.actions()) {
                    if (action instanceof TransferMap transfer) {
                        if (transfer.nextEvent() != null) {
                            scripted++;
                            continue;
                        }
                        assertEquals(1, event.triggers().size());
                        var trigger = event.triggers().getFirst();
                        String region = switch (trigger) {
                            case PositionTrigger position -> position.regionId();
                            case RegionInteraction interaction -> interaction.regionId();
                            default -> throw new AssertionError("Unexpected portal trigger " + trigger);
                        };
                        var d = DOORS.stream().filter(door -> door.source().equals(map.id())
                            && door.region().equals(region)).findFirst().orElseThrow();
                        assertTrue(actual.add(d.key()), d.key());
                        assertEquals(d.target(), transfer.mapId(), d.key());
                        assertEquals(d.arrival(), transfer.spawn(), d.key());
                        assertEquals(d.migrated() ? d.inward() : null, transfer.arrivalFacing(), d.key());
                        var source = spatial.map(d.source());
                        var target = spatial.map(d.target());
                        assertEquals(d.arrival(), target.spawnPoint(d.spawn()), d.key());
                        assertEquals(Set.of(d.trigger()), source.regions().get(region).tiles(), d.key());
                        assertEquals(d.touch(), source.collision().isWalkable(d.trigger()), d.key());
                        assertEquals(d.touch() ? new PositionTrigger(Transition.ENTER, region)
                            : new RegionInteraction(region), trigger, d.key());
                        var metadata = source.triggers().stream().filter(t -> t.regionId().equals(region)).toList();
                        assertEquals(1, metadata.size(), d.key());
                        assertEquals(d.touch() ? TriggerMode.POSITION : TriggerMode.INTERACT,
                            metadata.getFirst().mode(), d.key());
                        assertTrue(target.collision().isWalkable(d.arrival()), d.key());
                        assertFalse(target.actorAnchors().containsValue(d.arrival()), d.key());
                        assertTrue(bundle.portals().get(d.source()).contains(new ChapterPortals.Marker(
                            region, d.trigger(), bundle.chapter().views().get(d.target()).name(), false)), d.key());
                        assertTrue(bundle.portals().get(d.target()).stream().noneMatch(m -> m.tile().equals(d.arrival())),
                            d.key());
                    }
                }
            }
        }
        assertEquals(12, actual.size());
        assertEquals(10, DOORS.stream().filter(Door::migrated).count());
        assertEquals(3, scripted);
        assertEquals(13, bundle.portals().values().stream().mapToInt(List::size).sum());
        assertEquals(1, bundle.portals().values().stream().flatMap(List::stream)
            .filter(ChapterPortals.Marker::ending).count());

        // Only the M08 wall-door pair remains unpromoted in this step.
        var nonAdjacent = new HashSet<String>();
        for (var d : DOORS) {
            var reverse = DOORS.stream().filter(other -> other.source().equals(d.target())
                && other.target().equals(d.source())).toList();
            assertEquals(1, reverse.size(), d.key());
            var exit = reverse.getFirst().trigger();
            int dx = d.arrival().x() - exit.x();
            int dy = d.arrival().y() - exit.y();
            var expected = switch (d.inward()) {
                case UP -> new TilePosition(0, 1);
                case DOWN -> new TilePosition(0, -1);
                case LEFT -> new TilePosition(-1, 0);
                case RIGHT -> new TilePosition(1, 0);
            };
            if (dx != expected.x() || dy != expected.y()) {
                nonAdjacent.add(d.key());
            }
        }
        assertEquals(Set.of("M01/elder_home_door"), nonAdjacent);
    }

    @Test void sixNpcCrossingsAreSeparateFromPlayerMarkersAndArrivalTiles() throws Exception {
        var bundle = installed();
        var passages = new ArrayList<WorldNpc.Crossing>();
        for (var map : bundle.chapter().catalog().maps().values()) {
            for (var event : map.events()) {
                for (var action : com.valuetodays.rpgnext.core.event.EventDefinition.expandedActions(event.actions())) {
                    if (action instanceof CrossNpc cross) {
                        passages.add(cross.passage());
                    }
                }
            }
            for (var routine : map.npcRoutines().values()) {
                for (var step : routine.steps()) {
                    if (step instanceof NpcRoutine.Cross cross) {
                        passages.add(cross.passage());
                    }
                }
            }
        }
        assertEquals(6, passages.size());
        for (var passage : passages) {
            assertTrue(bundle.maps().spatialCatalog().map(passage.fromMap()).collision().isWalkable(passage.exit()));
            assertTrue(bundle.maps().spatialCatalog().map(passage.toMap()).collision().isWalkable(passage.arrival()));
            for (var d : DOORS) {
                assertFalse(d.source().equals(passage.fromMap()) && d.trigger().equals(passage.exit()));
                assertFalse(d.source().equals(passage.toMap()) && d.trigger().equals(passage.arrival()));
                assertFalse(d.target().equals(passage.fromMap()) && d.arrival().equals(passage.exit()));
                assertFalse(d.target().equals(passage.toMap()) && d.arrival().equals(passage.arrival()));
            }
        }
        // Moving the old M08 wall marker straight onto the adjacent floor would collide with char_g.
        var floor = new TilePosition(1, 2);
        assertEquals(2, passages.stream().filter(p -> p.fromMap().equals("M08") && p.exit().equals(floor)
            || p.toMap().equals("M08") && p.arrival().equals(floor)).count());
    }

    @Test void allSixPairsUseRealInputAndSaveRestoreWithoutImmediateReverseTransfer() throws Exception {
        var bundle = installed();
        var p = new ChapterOnePlaythroughTest.Playthrough(bundle);
        var exercised = new HashSet<String>();
        cross(p, "inn_door", exercised);
        cross(p, "exit_to_kitchen", exercised);
        cross(p, "exit_to_inn", exercised);
        cross(p, "exit_to_m01", exercised);
        cross(p, "pharmacy_door", exercised);
        cross(p, "exit_to_m01", exercised);
        cross(p, "elder_home_door", exercised);
        cross(p, "exit_elder_home", exercised);

        // Unlock the two gated outdoor routes through the existing real main-story path, not seeded flags.
        p = new ChapterOnePlaythroughTest.Playthrough(bundle);
        p.openInvestigation();
        p.door("exit_to_m01", "M01", "from_pharmacy");
        cross(p, "east_exit", exercised);
        cross(p, "warehouse_door", exercised);
        cross(p, "exit_to_m04", exercised);
        cross(p, "west_exit", exercised);
        assertEquals(DOORS.stream().map(Door::key).collect(java.util.stream.Collectors.toSet()), exercised);
    }

    private void cross(ChapterOnePlaythroughTest.Playthrough p, String region, Set<String> exercised) throws Exception {
        var d = DOORS.stream().filter(door -> door.source().equals(p.map()) && door.region().equals(region))
            .findFirst().orElseThrow();
        if (d.touch()) {
            p.door(region, d.target(), d.spawn());
            assertTrue(p.game.runtime().suppressingArrows(), d.key());
            var loadId = p.game.runtime().mapLoadId();
            var reverse = switch (d.inward()) {
                case UP -> Direction.DOWN;
                case DOWN -> Direction.UP;
                case LEFT -> Direction.RIGHT;
                case RIGHT -> Direction.LEFT;
            };
            p.game.update(0, new RuntimeCoordinator.Input(null, reverse, false, false, List.of()));
            assertEquals(loadId, p.game.runtime().mapLoadId(), d.key());
            assertTrue(p.game.runtime().suppressingArrows(), d.key());
            assertNull(p.game.runtime().movement().process("player"), d.key());
        } else {
            p.approachInteractionTiles(Set.of(d.trigger()));
            assertEquals(d.source(), p.map());
            p.interactRegion(region);
            p.drain();
        }
        p.assertSpawn(d.target(), d.spawn());
        // Migrated directions must preserve explicit facing; only the M08 pair still uses the legacy default.
        assertEquals(d.expectedFacing(), p.game.runtime().facing("player"), d.key());
        p.game.update(0, RuntimeCoordinator.Input.NONE);
        p.assertSpawn(d.target(), d.spawn());
        p.roundTrip(directory.resolve(d.source() + "-" + d.region() + ".sav"));
        p.assertSpawn(d.target(), d.spawn());
        assertEquals(d.expectedFacing(), p.game.runtime().facing("player"), d.key());
        p.game.update(.01, RuntimeCoordinator.Input.NONE);
        p.assertSpawn(d.target(), d.spawn());
        for (int i = 0; i < 1500 && !p.game.canSave(); i++) {
            p.game.update(.01, RuntimeCoordinator.Input.NONE);
            p.assertSpawn(d.target(), d.spawn());
        }
        assertTrue(p.game.canSave(), d.key());
        assertTrue(exercised.add(d.key()), d.key());
    }
}
