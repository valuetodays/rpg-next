package com.valuetodays.rpgnext.core.event;

import com.valuetodays.rpgnext.core.CollisionMap;
import com.valuetodays.rpgnext.core.DynamicObstacles;
import com.valuetodays.rpgnext.core.TilePosition;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

import static com.valuetodays.rpgnext.core.event.EventDefinition.*;

/** Immutable map definition; runtime state is deliberately not stored here. */
public record EventMap(String id, CollisionMap collision, TilePosition defaultSpawn,
                       Map<String, TilePosition> npcSpawns, Map<String, GridRegion> regions,
                       List<EventDefinition> events,
                       Map<String, List<FlagCondition>> npcPresence, Set<String> sceneOnly,
                       Map<String, NpcRoutine> npcRoutines, Set<TilePosition> routineAvoid,
                       Map<String, WorldNpc.Slot> worldNpcs,
                       List<DynamicObstacles.Group> obstacleGroups) {
    public static final String PLAYER_ID = "player";

    public EventMap(String id, CollisionMap collision, TilePosition defaultSpawn,
                    Map<String, TilePosition> npcSpawns, Map<String, GridRegion> regions,
                    List<EventDefinition> events) {
        this(id, collision, defaultSpawn, npcSpawns, regions, events, Map.of(), Set.of());
    }

    public EventMap(String id, CollisionMap collision, TilePosition defaultSpawn,
                    Map<String, TilePosition> npcSpawns, Map<String, GridRegion> regions,
                    List<EventDefinition> events, Map<String, List<FlagCondition>> npcPresence) {
        this(id, collision, defaultSpawn, npcSpawns, regions, events, npcPresence, Set.of());
    }

    public EventMap(String id, CollisionMap collision, TilePosition defaultSpawn,
                    Map<String, TilePosition> npcSpawns, Map<String, GridRegion> regions,
                    List<EventDefinition> events, Map<String, List<FlagCondition>> npcPresence,
                    Set<String> sceneOnly) {
        this(id, collision, defaultSpawn, npcSpawns, regions, events, npcPresence, sceneOnly, Map.of());
    }

    public EventMap(String id, CollisionMap collision, TilePosition defaultSpawn,
                    Map<String, TilePosition> npcSpawns, Map<String, GridRegion> regions,
                    List<EventDefinition> events, Map<String, List<FlagCondition>> npcPresence,
                    Set<String> sceneOnly, Map<String, NpcRoutine> npcRoutines) {
        this(id, collision, defaultSpawn, npcSpawns, regions, events, npcPresence, sceneOnly, npcRoutines, Set.of());
    }

    public EventMap(String id, CollisionMap collision, TilePosition defaultSpawn,
                    Map<String, TilePosition> npcSpawns, Map<String, GridRegion> regions,
                    List<EventDefinition> events, Map<String, List<FlagCondition>> npcPresence,
                    Set<String> sceneOnly, Map<String, NpcRoutine> npcRoutines, Set<TilePosition> routineAvoid) {
        this(id, collision, defaultSpawn, npcSpawns, regions, events, npcPresence, sceneOnly, npcRoutines,
            routineAvoid, Map.of());
    }

    public EventMap(String id, CollisionMap collision, TilePosition defaultSpawn,
                    Map<String, TilePosition> npcSpawns, Map<String, GridRegion> regions,
                    List<EventDefinition> events, Map<String, List<FlagCondition>> npcPresence,
                    Set<String> sceneOnly, Map<String, NpcRoutine> npcRoutines, Set<TilePosition> routineAvoid,
                    Map<String, WorldNpc.Slot> worldNpcs) {
        this(id, collision, defaultSpawn, npcSpawns, regions, events, npcPresence, sceneOnly,
            npcRoutines, routineAvoid, worldNpcs, List.of());
    }

    public EventMap {
        requireId(id);
        Objects.requireNonNull(collision);
        Objects.requireNonNull(defaultSpawn);
        npcSpawns = Map.copyOf(npcSpawns);
        regions = Map.copyOf(regions);
        events = List.copyOf(events);
        obstacleGroups = List.copyOf(obstacleGroups);
        try {
            new DynamicObstacles(collision, obstacleGroups);
        } catch (IllegalArgumentException ex) {
            throw new IllegalArgumentException("map." + id + ".obstacles: " + ex.getMessage(), ex);
        }
        requireObstacleFree(id, obstacleGroups, defaultSpawn, "default spawn");
        for (var entry : npcSpawns.entrySet()) {
            requireObstacleFree(id, obstacleGroups, entry.getValue(), "NPC anchor " + entry.getKey());
        }
        var presence = new HashMap<String, List<FlagCondition>>();
        for (var entry : npcPresence.entrySet()) {
            if (!npcSpawns.containsKey(entry.getKey())) {
                throw new IllegalArgumentException("Presence references unknown NPC: " + entry.getKey());
            }
            var conditions = List.copyOf(entry.getValue());
            var expected = new HashMap<String, Boolean>();
            for (var condition : conditions) {
                Boolean previous = expected.putIfAbsent(condition.flagId(), condition.expected());
                if (previous != null && previous != condition.expected()) {
                    throw new IllegalArgumentException("Contradictory NPC presence: " + entry.getKey());
                }
            }
            presence.put(entry.getKey(), conditions);
        }
        npcPresence = Map.copyOf(presence);
        sceneOnly = Set.copyOf(sceneOnly);
        if (!npcSpawns.keySet().containsAll(sceneOnly)
            || !java.util.Collections.disjoint(sceneOnly, npcPresence.keySet())) {
            throw new IllegalArgumentException("Scene-only NPC cannot have ordinary presence rules");
        }
        worldNpcs = Map.copyOf(worldNpcs);
        var worldIds = new HashSet<String>();
        for (var entry : worldNpcs.entrySet()) {
            if (!npcSpawns.containsKey(entry.getKey()) || sceneOnly.contains(entry.getKey())
                || npcPresence.containsKey(entry.getKey()) || !worldIds.add(entry.getValue().identity())) {
                throw new IllegalArgumentException("World NPC requires unique ordinary unconditional actor: " + entry.getKey());
            }
        }
        routineAvoid = Set.copyOf(routineAvoid);
        if (routineAvoid.stream().anyMatch(tile -> !collision.isWalkable(tile))) {
            throw new IllegalArgumentException("Invalid NPC routine avoid tile: " + id);
        }
        npcRoutines = Map.copyOf(npcRoutines);
        for (var entry : npcRoutines.entrySet()) {
            if (!npcSpawns.containsKey(entry.getKey()) || sceneOnly.contains(entry.getKey())) {
                throw new IllegalArgumentException("Routine requires ordinary NPC: " + entry.getKey());
            }
            for (var step : entry.getValue().steps()) {
                if (step instanceof NpcRoutine.Move move && !collision.isWalkable(move.target())) {
                    throw new IllegalArgumentException("Blocked NPC routine target: " + entry.getKey() + "/" + move.target());
                }
            }
        }
        var occupied = new HashSet<TilePosition>();
        if (!collision.isWalkable(defaultSpawn)) {
            throw new IllegalArgumentException("Invalid default spawn");
        }
        occupied.add(defaultSpawn);
        for (var entry : npcSpawns.entrySet()) {
            requireId(entry.getKey());
            if (PLAYER_ID.equals(entry.getKey()) || !collision.isWalkable(entry.getValue())
                || !occupied.add(entry.getValue())) {
                throw new IllegalArgumentException("Invalid NPC spawn: " + entry.getKey());
            }
        }
        for (var entry : regions.entrySet()) {
            if (!entry.getKey().equals(entry.getValue().id())) {
                throw new IllegalArgumentException("Region key mismatch");
            }
            for (var tile : entry.getValue().tiles()) {
                if (!collision.grid().contains(tile.x(), tile.y())) {
                    throw new IllegalArgumentException("Region outside map: " + entry.getKey());
                }
            }
        }
        var ids = new HashSet<String>();
        var regionIndex = regions;
        for (var event : events) {
            if (!ids.add(event.id())) {
                throw new IllegalArgumentException("Duplicate event: " + event.id());
            }
            for (var trigger : event.triggers()) {
                switch (trigger) {
                    case SceneContinuation ignored -> {}
                    case PositionTrigger t -> requireRegion(regions, t.regionId());
                    case RegionInteraction t -> requireRegion(regions, t.regionId());
                    case ActorInteraction t -> {
                        if (!PLAYER_ID.equals(t.actorId()) && !npcSpawns.containsKey(t.actorId())) {
                            throw new IllegalArgumentException("Unknown actor: " + t.actorId());
                        }
                    }
                }
            }
            var spawned = new HashMap<String, TilePosition>();
            var dynamic = new HashSet<String>();
            for (var action : EventDefinition.expandedActions(event.actions())) {
                if (action instanceof SpawnActor spawn) {
                    requireObstacleFree(id, obstacleGroups, spawn.tile(), "scene spawn " + spawn.actorId());
                    dynamic.remove(spawn.actorId());
                    if ((!sceneOnly.contains(spawn.actorId()) && !npcPresence.containsKey(spawn.actorId()))
                        || !collision.isWalkable(spawn.tile()) || spawned.putIfAbsent(spawn.actorId(), spawn.tile()) != null) {
                        throw new IllegalArgumentException("Invalid scene spawn: " + spawn.actorId());
                    }
                }
                if (action instanceof EnterCompanion entry) {
                    if ((!sceneOnly.contains(entry.actorId()) && !npcPresence.containsKey(entry.actorId()))
                        || entry.targets().stream().anyMatch(tile -> !collision.isWalkable(tile))
                        || spawned.putIfAbsent(entry.actorId(), entry.targets().getFirst()) != null) {
                        throw new IllegalArgumentException("Invalid companion entrance: " + entry.actorId());
                    }
                    dynamic.add(entry.actorId());
                }
                if (action instanceof Say line) {
                    for (String actor : line.gaze()) {
                        if (!PLAYER_ID.equals(actor) && !npcSpawns.containsKey(actor)) {
                            throw new IllegalArgumentException("Unknown gaze actor: " + actor);
                        }
                    }
                }
                if (action instanceof WalkTo walk) {
                    if (walk.targets().stream().anyMatch(tile -> !collision.isWalkable(tile))) {
                        throw new IllegalArgumentException("Blocked scene destination: " + walk.actorId());
                    }
                    dynamic.add(walk.actorId());
                }
                if (action instanceof MoveActor move && spawned.containsKey(move.actorId())
                    && !dynamic.contains(move.actorId())) {
                    var tile = spawned.get(move.actorId());
                    for (int step = 0; step < move.steps(); step++) {
                        tile = switch (move.direction()) {
                            case LEFT -> new TilePosition(tile.x() - 1, tile.y());
                            case RIGHT -> new TilePosition(tile.x() + 1, tile.y());
                            case UP -> new TilePosition(tile.x(), tile.y() + 1);
                            case DOWN -> new TilePosition(tile.x(), tile.y() - 1);
                        };
                        if (!collision.isWalkable(tile)) {
                            throw new IllegalArgumentException("Blocked authored scene path: " + id + "/"
                                + event.id() + "/" + move.actorId() + " at " + tile);
                        }
                    }
                    spawned.put(move.actorId(), tile);
                }
                if (action instanceof DespawnActor despawn && spawned.remove(despawn.actorId()) == null) {
                    throw new IllegalArgumentException("Scene despawn requires earlier spawn: " + despawn.actorId());
                }
                if (action instanceof FocusTile focus
                    && !collision.grid().contains(focus.tile().x(), focus.tile().y())) {
                    throw new IllegalArgumentException("Camera tile outside map: " + id + "/" + event.id());
                }
                if (action instanceof PlayEffect effect && effect.tile() != null
                    && !collision.grid().contains(effect.tile().x(), effect.tile().y())) {
                    throw new IllegalArgumentException("Effect tile outside map: " + id + "/" + event.id());
                }
                String actorId = switch (action) {
                    case FaceActor face -> face.actorId();
                    case MoveActor move -> move.actorId();
                    case WalkTo walk -> walk.actorId();
                    case SpawnActor spawn -> spawn.actorId();
                    case EnterCompanion entry -> entry.actorId();
                    case DespawnActor despawn -> despawn.actorId();
                    case PoseActor pose -> pose.actorId();
                    case PlayAnimation animation -> animation.actorId();
                    case FocusCamera focus -> focus.actorId();
                    case PlayEffect effect -> effect.actorId();
                    default -> null;
                };
                if (actorId != null && !PLAYER_ID.equals(actorId) && !npcSpawns.containsKey(actorId)) {
                    throw new IllegalArgumentException("Unknown scene actor: " + actorId);
                }
            }
            event.validateConditions(condition -> {
                if (condition instanceof ActorInRegion c) {
                    requireRegion(regionIndex, c.regionId());
                }
            });
        }
    }

    private static void requireRegion(Map<String, GridRegion> regions, String id) {
        if (!regions.containsKey(id)) {
            throw new IllegalArgumentException("Unknown region: " + id);
        }
    }

    /** Authored NPC anchors are not necessarily live actors. Absent flag values are false. */
    public Map<String, TilePosition> activeNpcSpawns(Map<String, Boolean> flags) {
        var active = new HashMap<String, TilePosition>();
        for (var entry : npcSpawns.entrySet()) {
            if (!sceneOnly.contains(entry.getKey()) && !worldNpcs.containsKey(entry.getKey())
                && npcPresence.getOrDefault(entry.getKey(), List.of()).stream().allMatch(condition ->
                flags.getOrDefault(condition.flagId(), false) == condition.expected())) {
                active.put(entry.getKey(), entry.getValue());
            }
        }
        return Map.copyOf(active);
    }

    /** Build the immutable indexed geometry for use by a map runtime. */
    public DynamicObstacles dynamicObstacles() {
        return new DynamicObstacles(collision, obstacleGroups);
    }

    public void requireObstacleFree(TilePosition tile, String role) {
        requireObstacleFree(id, obstacleGroups, tile, role);
    }

    private static void requireObstacleFree(String mapId, List<DynamicObstacles.Group> groups,
                                            TilePosition tile, String role) {
        for (var group : groups) {
            if (group.tiles().contains(tile)) {
                throw new IllegalArgumentException("Obstacle covers protected tile: " + mapId + "/"
                    + group.id() + "/" + tile + " (" + role + ")");
            }
        }
    }

    /** Conservative static spawn validation includes every authored NPC anchor. */
    public Map<String, TilePosition> initialPositions(TilePosition playerSpawn) {
        Objects.requireNonNull(playerSpawn);
        if (!collision.isWalkable(playerSpawn) || npcSpawns.containsValue(playerSpawn)) {
            throw new IllegalArgumentException("Invalid player spawn: " + playerSpawn);
        }
        var positions = new HashMap<>(npcSpawns);
        positions.put(PLAYER_ID, playerSpawn);
        return Map.copyOf(positions);
    }

    public Map<String, TilePosition> initialPositions(TilePosition playerSpawn, Map<String, Boolean> flags) {
        initialPositions(playerSpawn);
        var positions = new HashMap<>(activeNpcSpawns(flags));
        positions.put(PLAYER_ID, playerSpawn);
        return Map.copyOf(positions);
    }
}
