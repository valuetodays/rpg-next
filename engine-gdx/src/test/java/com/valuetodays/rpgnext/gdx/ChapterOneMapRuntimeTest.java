package com.valuetodays.rpgnext.gdx;

import com.valuetodays.rpgnext.core.GridMovement.Direction;
import com.valuetodays.rpgnext.core.MovementConfig;
import com.valuetodays.rpgnext.core.TilePosition;
import com.valuetodays.rpgnext.core.content.ChapterOneMapContent;
import com.valuetodays.rpgnext.core.content.ContentLoader;
import com.valuetodays.rpgnext.core.event.EventDefinition.TransferMap;
import com.valuetodays.rpgnext.core.event.RuntimeCoordinator;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ChapterOneMapRuntimeTest {
    private static ChapterOneMapContent loadContent() throws Exception {
        var maps = ChapterOneTiledMaps.load();
        try (InputStream input = ChapterOneMapRuntimeTest.class
            .getResourceAsStream("/content/chapter-01-map-content.properties")) {
            assertNotNull(input);
            try (var reader = new InputStreamReader(input, StandardCharsets.UTF_8)) {
                return ContentLoader.loadChapterMaps(reader, maps.spatialCatalog());
            }
        }
    }

    @Test
    void javaMapContentBuildsEventCatalogFromTiledSpatialData() throws Exception {
        var content = loadContent();

        assertEquals("M01", content.initialMap());
        assertEquals(Set.of("M01", "M02", "M03", "M04", "M05", "M07", "M08", "M09"),
            content.catalog().maps().keySet());
        assertEquals("修补渔网的人",
            content.views().get("M01").npcNames().get("net_mender"));
        assertEquals(new TilePosition(10, 2),
            content.catalog().map("M02").defaultSpawn());
        assertFalse(content.catalog().map("M05").npcSpawns().containsKey("shen"));
        assertEquals(new TilePosition(26, 15), transferSpawn(content, "M05", "exit_warehouse"));
    }

    @Test
    void allTouchDoorsTransferAndReturnUsingNamedTiledSpawnPoints() throws Exception {
        var content = loadContent();
        var runtime = new RuntimeCoordinator(content.catalog(), content.initialMap());

        runtime = touch(content, runtime, "M01", new TilePosition(33, 19), Direction.UP);
        assertMapAndPlayer(runtime, "M02", new TilePosition(10, 2));

        runtime = touch(content, runtime, "M02", new TilePosition(10, 2), Direction.DOWN);
        assertMapAndPlayer(runtime, "M01", new TilePosition(33, 19));

        runtime = touch(content, runtime, "M01", new TilePosition(18, 19), Direction.UP);
        assertMapAndPlayer(runtime, "M03", new TilePosition(8, 2));

        runtime = touch(content, runtime, "M03", new TilePosition(8, 2), Direction.DOWN);
        assertMapAndPlayer(runtime, "M01", new TilePosition(18, 19));

        runtime = touch(content, runtime, "M04", new TilePosition(26, 15), Direction.UP);
        assertMapAndPlayer(runtime, "M05", new TilePosition(10, 2));

        runtime = touch(content, runtime, "M05", new TilePosition(10, 2), Direction.DOWN);
        assertMapAndPlayer(runtime, "M04", new TilePosition(26, 15));
    }

    @Test
    void villageAndEastBankEdgesTransferWhenThePlayerEntersTheirRegions() throws Exception {
        var content = loadContent();
        var runtime = new RuntimeCoordinator(content.catalog(), content.initialMap());
        runtime.setConfig(new MovementConfig(0.01));

        runtime.resetMap("M01", new TilePosition(43, 17));
        runtime = withFlag(content.catalog(), runtime, "investigation_open");
        runtime.setConfig(new MovementConfig(0.01));
        runtime.advanceFrame(0, RuntimeCoordinator.Input.NONE);
        runtime.advanceFrame(0.05, new RuntimeCoordinator.Input(
            Direction.RIGHT, Direction.RIGHT, false, false, List.of()));
        assertMapAndPlayer(runtime, "M04", new TilePosition(3, 14));
        assertEquals(Direction.RIGHT, runtime.facing("player"));

        runtime.resetMap("M04", new TilePosition(3, 14));
        runtime = withFlag(content.catalog(), runtime, "investigation_open");
        runtime.setConfig(new MovementConfig(0.01));
        runtime.advanceFrame(0, RuntimeCoordinator.Input.NONE);
        runtime.advanceFrame(0.05, new RuntimeCoordinator.Input(
            Direction.LEFT, Direction.LEFT, false, false, List.of()));
        assertMapAndPlayer(runtime, "M01", new TilePosition(43, 17));
        assertEquals(Direction.LEFT, runtime.facing("player"));
    }

    private static TilePosition transferSpawn(ChapterOneMapContent content, String mapId,
                                              String eventId) {
        var event = content.catalog().map(mapId).events().stream()
            .filter(candidate -> candidate.id().equals(eventId))
            .findFirst()
            .orElseThrow();
        return ((TransferMap) event.actions().getFirst()).spawn();
    }

    private static RuntimeCoordinator touch(ChapterOneMapContent content,
                                                RuntimeCoordinator runtime, String mapId,
                                                TilePosition playerPosition, Direction facing) {
        runtime.resetMap(mapId, playerPosition);
        if (mapId.equals("M04")) {
            runtime = withFlag(content.catalog(), runtime, "investigation_open");
        }
        runtime.setConfig(new MovementConfig(0.01));
        runtime.advanceFrame(0, RuntimeCoordinator.Input.NONE);
        runtime.advanceFrame(0.05, new RuntimeCoordinator.Input(
            facing, facing, false, false, List.of()));
        long arrived = runtime.mapLoadId();
        var arrival = runtime.movement().position("player");
        runtime.advanceFrame(0.05, new RuntimeCoordinator.Input(
            null, facing, false, false, List.of()));
        assertEquals(arrived, runtime.mapLoadId(), "Held key cannot bounce between portals");
        assertEquals(arrival, runtime.movement().position("player"));
        return runtime;
    }

    private static RuntimeCoordinator withFlag(
        com.valuetodays.rpgnext.core.event.EventCatalog catalog,
        RuntimeCoordinator runtime, String flagId) {
        var snapshot = runtime.snapshot();
        var flags = new java.util.HashMap<>(snapshot.flags());
        flags.put(flagId, true);
        var seeded = new RuntimeCoordinator.Snapshot(snapshot.mapId(), snapshot.positions(),
            snapshot.facing(), flags, snapshot.completedOnce(), snapshot.completedPerLoad(), snapshot.worldNpcs(), snapshot.localRoutines());
        return RuntimeCoordinator.restore(catalog, seeded);
    }

    private static void assertMapAndPlayer(RuntimeCoordinator runtime, String mapId,
                                           TilePosition playerPosition) {
        assertEquals(mapId, runtime.map().id());
        assertEquals(playerPosition, runtime.movement().position("player"));
    }
}
