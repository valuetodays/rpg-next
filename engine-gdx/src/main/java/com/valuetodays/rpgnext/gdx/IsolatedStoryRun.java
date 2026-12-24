package com.valuetodays.rpgnext.gdx;

import com.valuetodays.rpgnext.core.content.GameSession;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Objects;
import java.util.List;
import java.util.Map;
import java.util.LinkedHashMap;
import com.valuetodays.rpgnext.core.TilePosition;

/** A disposable presentation session. Never resolves user.home, installed content or existing saves. */
final class IsolatedStoryRun implements AutoCloseable {
    static final String GUIDE = "靠近测试台，面向后按 E 交互    R 重置";
    private final StoryContentBundle content;
    private final Path saveDirectory;
    private final Map<String, Station> stations;
    record Station(TilePosition tile, String label) {}
    private GameSession session;
    private boolean closed;

    IsolatedStoryRun(StoryContentBundle content) throws IOException {
        this.content = Objects.requireNonNull(content);
        stations = readStations(content);
        session = freshSession();
        saveDirectory = Files.createTempDirectory("rpg-next-debug-room-");
    }

    StoryContentBundle content() { return content; }
    Path saveDirectory() { return saveDirectory; }
    GameSession session() { return session; }
    Map<String, Station> stations() { return stations; }

    /** Dedicated authoring labels are read from the actual Tiled trigger regions. */
    private static Map<String, Station> readStations(StoryContentBundle content) {
        String mapId = content.chapter().initialMap();
        var map = content.chapter().catalog().map(mapId);
        var result = new LinkedHashMap<String, Station>();
        for (var object : content.maps().map(mapId).objectLayers().get("Triggers")) {
            String label = object.properties().get("debugLabel");
            if (label == null) {
                continue;
            }
            String region = object.properties().get("regionId");
            var tiles = map.regions().get(region).tiles();
            if (label.isBlank() || tiles.size() != 1
                || result.putIfAbsent(region, new Station(tiles.iterator().next(), label)) != null) {
                throw new IllegalArgumentException("Invalid isolated station: " + region);
            }
        }
        if (!result.keySet().equals(map.regions().keySet())
            || result.values().stream().map(Station::tile).distinct().count() != result.size()) {
            throw new IllegalArgumentException("Isolated stations must label distinct single-tile regions");
        }
        for (var station : result.values()) {
            var tile = station.tile();
            if (map.collision().isWalkable(tile)) {
                throw new IllegalArgumentException("Isolated station must be a solid interaction target: " + tile);
            }
            var approach = new TilePosition(tile.x(), tile.y() + (tile.y() < map.collision().grid().rows() / 2 ? 1 : -1));
            if (!map.collision().isWalkable(approach)) {
                throw new IllegalArgumentException("Isolated station requires a walkable aisle approach: " + tile);
            }
        }
        return Map.copyOf(result);
    }


    private GameSession freshSession() {
        var fresh = GameSession.forChapter(content.base(), content.chapter());
        fresh.newGame();
        return fresh;
    }

    GameSession reset() throws IOException {
        if (closed || session.mode() != GameSession.Mode.EXPLORING || !session.canSave()) {
            throw new IllegalStateException("Reset requires a live, stable exploration session");
        }
        var fresh = freshSession();
        clearSlots();
        session = fresh;
        return session;
    }

    private void clearSlots() throws IOException {
        Files.deleteIfExists(saveDirectory.resolve("manual.sav"));
        Files.deleteIfExists(saveDirectory.resolve("auto.sav"));
    }

    @Override public void close() throws IOException {
        if (!closed) {
            clearSlots();
            Files.delete(saveDirectory);
            closed = true;
        }
    }
}
