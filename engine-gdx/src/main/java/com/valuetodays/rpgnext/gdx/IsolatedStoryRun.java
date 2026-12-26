package com.valuetodays.rpgnext.gdx;

import com.valuetodays.rpgnext.core.content.GameSession;
import com.valuetodays.rpgnext.core.battle.BattleEngine;
import com.valuetodays.rpgnext.core.content.GameSave;
import com.valuetodays.rpgnext.core.content.GameMessage;
import com.valuetodays.rpgnext.core.event.EventDefinition;
import com.valuetodays.rpgnext.core.event.GameProgress.EventKey;
import com.valuetodays.rpgnext.core.event.RuntimeCoordinator;
import java.util.HashSet;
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
    static final String GUIDE = "靠近测试台，面向按 E 重复交互    R 全部重置";
    private final StoryContentBundle content;
    private final BattleEngine.Choice choice;
    private final Path saveDirectory;
    private final Map<String, Station> stations;
    record Station(TilePosition tile, String label, Long balanceTarget) {}
    record FrameResult(boolean rebuilt, GameMessage message) {}
    private GameSession session;
    private boolean closed;

    IsolatedStoryRun(StoryContentBundle content) throws IOException {
        this(content, bound -> java.util.concurrent.ThreadLocalRandom.current().nextInt(bound));
    }

    IsolatedStoryRun(StoryContentBundle content, BattleEngine.Choice choice) throws IOException {
        this.content = Objects.requireNonNull(content);
        this.choice = Objects.requireNonNull(choice);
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
            String balanceText = object.properties().get("debugBalance");
            Long balance = balanceText == null ? null : Long.valueOf(balanceText);
            if (balance != null && (!region.equals("balance_one") || balance != 1L)) {
                throw new IllegalArgumentException("Invalid isolated balance station: " + region);
            }
            if (label.isBlank() || tiles.size() != 1
                || result.putIfAbsent(region, new Station(tiles.iterator().next(), label, balance)) != null) {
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


    /**
     * Only the explicit isolated window can re-arm a previously committed test event.
     * Normal GameSession still enforces ONCE, including loot and guarded resource gains.
     * Restore through the real validated save contract; never change the production schema.
     */
    FrameResult update(double elapsed, RuntimeCoordinator.Input input) {
        boolean rebuilt = false;
        GameMessage message = null;
        if (!closed && input.interact() && !input.blockPlayerControl() && session.mode() == GameSession.Mode.EXPLORING && session.canSave()) {
            var runtime = session.runtime();
            var player = runtime.movement().position("player");
            var target = switch (runtime.facing("player")) {
                case UP -> new TilePosition(player.x(), player.y() + 1);
                case DOWN -> new TilePosition(player.x(), player.y() - 1);
                case LEFT -> new TilePosition(player.x() - 1, player.y());
                case RIGHT -> new TilePosition(player.x() + 1, player.y());
            };
            var entry = stations.entrySet().stream().filter(e -> e.getValue().tile().equals(target))
                .findFirst().orElse(null);
            if (entry != null && entry.getValue().balanceTarget() != null) {
                long balance = entry.getValue().balanceTarget();
                if (session.silver() != balance) {
                    rewrite(null, balance);
                    rebuilt = true;
                }
                message = GameMessage.info("银两已重置为 1 两");
                // This is a debug-only state setup, not a fabricated gain or spend receipt.
                input = new RuntimeCoordinator.Input(input.pressed(), input.held(), false,
                    input.confirm(), input.npcMoves(), input.cancel(), input.blockPlayerControl(), input.manualStepTiming());
            } else if (entry != null) {
                var key = new EventKey(runtime.map().id(), entry.getKey());
                boolean once = runtime.map().events().stream().anyMatch(event -> event.id().equals(key.eventId())
                    && event.repeat() == EventDefinition.Repeat.ONCE
                    && event.triggers().stream().anyMatch(trigger -> trigger instanceof EventDefinition.RegionInteraction region
                        && region.regionId().equals(entry.getKey())));
                if (once && runtime.progress().completedOnce().contains(key)) {
                    rewrite(key, session.silver());
                    rebuilt = true;
                }
            }
        }
        session.update(elapsed, input);
        return new FrameResult(rebuilt, message);
    }

    private void rewrite(EventKey rearm, long balance) {
        var save = session.snapshot();
        var world = save.world();
        var completed = new HashSet<>(world.completedOnce());
        if (rearm != null) {
            completed.remove(rearm);
        }
        var changed = new RuntimeCoordinator.Snapshot(world.mapId(), world.positions(), world.facing(),
            world.flags(), completed, world.completedPerLoad(), world.worldNpcs(), world.localRoutines());
        var config = session.runtime().movement().config();
        session.restore(new GameSave(changed, save.characters(), save.bag(), balance, save.leaderScopes()));
        session.runtime().setConfig(config);
    }

    private GameSession freshSession() {
        var fresh = GameSession.forChapter(content.base(), content.chapter(), choice);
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
