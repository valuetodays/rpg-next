package com.valuetodays.rpgnext.core.event;

import java.util.Map;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Set;
import com.valuetodays.rpgnext.core.TilePosition;

import static com.valuetodays.rpgnext.core.event.EventDefinition.*;

/** Validates cross-map references and destination spawn geometry before runtime use. */
public record EventCatalog(Map<String, EventMap> maps, StoryVariables variables) {
    public EventCatalog(Map<String, EventMap> maps) {
        this(maps, StoryVariables.EMPTY);
    }

    public EventCatalog {
        maps = Map.copyOf(maps);
        java.util.Objects.requireNonNull(variables);
        if (maps.isEmpty()) {
            throw new IllegalArgumentException("No maps");
        }
        var obstacleFlags = new HashSet<String>();
        for (var map : maps.values()) {
            for (var group : map.obstacleGroups()) {
                if (!obstacleFlags.add(group.flag()) || variables.definitions().containsKey(group.flag())) {
                    throw new IllegalArgumentException("Duplicate obstacle flag or variable: " + map.id() + "/" + group.flag());
                }
            }
        }
        var links = new HashMap<GameProgress.EventKey, GameProgress.EventKey>();
        for (var entry : maps.entrySet()) {
            if (!entry.getKey().equals(entry.getValue().id())) {
                throw new IllegalArgumentException("Map key mismatch");
            }
            for (var conditions : entry.getValue().npcPresence().values()) {
                for (var condition : conditions) {
                    if (obstacleFlags.contains(condition.flagId())) {
                        throw new IllegalArgumentException("Obstacle flag cannot control NPC presence: " + condition.flagId());
                    }
                }
            }
            for (var event : entry.getValue().events()) {
                for (var flag : event.actions().stream().flatMap(a -> EventDefinition.writtenFlags(a).stream()).toList()) {
                    if (variables.definitions().containsKey(flag)) {
                        throw new IllegalArgumentException("Duplicate flag/variable ID: " + flag);
                    }
                    if (obstacleFlags.contains(flag)) {
                        throw new IllegalArgumentException("Ordinary action cannot write obstacle flag: " + entry.getKey()
                            + "/" + event.id() + "/" + flag);
                    }
                }
                java.util.function.Consumer<Condition> check = c -> {
                    if (c instanceof VariableCondition v) {
                        variables.require(v.id());
                    } else if (c instanceof FlagCondition f && variables.definitions().containsKey(f.flagId())) {
                        throw new IllegalArgumentException("Variable used as flag: " + f.flagId());
                    }
                };
                event.validateConditions(check);
                event.validateOptionConditions(check);
                for (var action : event.actions()) {
                    if (action instanceof SetObstacle obstacle) {
                        entry.getValue().dynamicObstacles().group(obstacle.obstacleId());
                    }
                    if (action instanceof ChangeVariable write) {
                        variables.validate(write.change());
                    }
                    if (action instanceof CrossNpc cross) {
                        var passage = cross.passage();
                        if (cross.transition() != null && !entry.getKey().equals(passage.fromMap())) {
                            throw new IllegalArgumentException("Guarded NPC crossing must depart from the active scene map");
                        }
                        if (!entry.getKey().equals(passage.fromMap()) && !entry.getKey().equals(passage.toMap())) {
                            throw new IllegalArgumentException("NPC crossing scene must involve current map");
                        }
                        validateCrossing(maps, cross.identity(), passage);
                    }
                    if (action instanceof EventDefinition.TransferMap transfer) {
                        var destination = maps.get(transfer.mapId());
                        if (destination == null) {
                            throw new IllegalArgumentException("Unknown destination: " + transfer.mapId());
                        }
                        destination.initialPositions(transfer.spawn());
                        destination.requireObstacleFree(transfer.spawn(), "transfer arrival " + entry.getKey() + "/" + event.id());
                        if (transfer.arrivalFacing() != null) {
                            var position = (PositionTrigger) event.triggers().getFirst();
                            var source = entry.getValue();
                            var tiles = source.regions().get(position.regionId()).tiles();
                            if (source.id().equals(destination.id()) || tiles.size() != 1
                                || tiles.stream().anyMatch(tile -> !source.collision().isWalkable(tile))) {
                                throw new IllegalArgumentException("Directed door requires a walkable single-tile cross-map entry: "
                                    + source.id() + "/" + event.id());
                            }
                            source.requireObstacleFree(tiles.iterator().next(), "directed door entry " + event.id());
                        }
                        if (transfer.nextEvent() != null) {
                            var next = destination.events().stream()
                                .filter(candidate -> candidate.id().equals(transfer.nextEvent()))
                                .findFirst().orElseThrow(() -> new IllegalArgumentException(
                                    "Unknown scene continuation: " + transfer.mapId() + "/" + transfer.nextEvent()));
                            if (!(next.triggers().getFirst() instanceof EventDefinition.SceneContinuation)) {
                                throw new IllegalArgumentException("Target is not a scene continuation: " + next.id());
                            }
                            links.put(new GameProgress.EventKey(entry.getKey(), event.id()),
                                new GameProgress.EventKey(transfer.mapId(), next.id()));
                        }
                    }
                }
            }
        }
        for (var map : maps.values()) {
            for (var entry : map.npcRoutines().entrySet()) {
                for (var step : entry.getValue().steps()) {
                    if (step instanceof NpcRoutine.Cross cross) {
                        var slot = map.worldNpcs().get(entry.getKey());
                        if (slot == null || !map.id().equals(cross.passage().fromMap())) {
                            throw new IllegalArgumentException("NPC routine crossing requires its permanent source slot");
                        }
                        validateCrossing(maps, slot.identity(), cross.passage());
                    }
                }
                var avoid = routineKeepClear(maps, map, entry.getKey());
                if (avoid.contains(map.npcSpawns().get(entry.getKey()))
                    || entry.getValue().steps().stream().anyMatch(step ->
                        step instanceof NpcRoutine.Move move && avoid.contains(move.target()))) {
                    throw new IllegalArgumentException("NPC routine anchor or waypoint overlaps protected tile: "
                        + map.id() + "/" + entry.getKey());
                }
            }
        }
        worldNpcHomes(maps);
        // Every segment has at most one terminal link. Reject cycles before starting the game.
        var checked = new HashSet<GameProgress.EventKey>();
        for (var start : links.keySet()) {
            var chain = new HashSet<GameProgress.EventKey>();
            var cursor = start;
            while (cursor != null && !checked.contains(cursor)) {
                if (!chain.add(cursor)) {
                    throw new IllegalArgumentException("Cyclic scene continuation: " + cursor);
                }
                cursor = links.get(cursor);
            }
            checked.addAll(chain);
        }
    }

    private static void validateCrossing(Map<String, EventMap> maps, String identity, WorldNpc.Crossing passage) {
        validatePassageTile(maps, identity, passage.fromMap(), passage.exit());
        validatePassageTile(maps, identity, passage.toMap(), passage.arrival());
    }

    private static void validatePassageTile(Map<String, EventMap> maps, String identity, String mapId, TilePosition tile) {
        var map = maps.get(mapId);
        if (map == null) {
            throw new IllegalArgumentException("Unknown NPC passage map: " + mapId);
        }
        map.requireObstacleFree(tile, "world NPC passage " + identity);
        var slot = map.worldNpcs().entrySet().stream().filter(e -> e.getValue().identity().equals(identity))
            .map(Map.Entry::getKey).findFirst().orElseThrow(() ->
                new IllegalArgumentException("NPC passage requires a slot: " + mapId + "/" + identity));
        if (!map.collision().isWalkable(tile) || map.defaultSpawn().equals(tile)
            || routineKeepClear(maps, map, slot).contains(tile)) {
            throw new IllegalArgumentException("NPC passage tile conflicts with protected geometry: " + mapId + "/" + tile);
        }
    }

    public Set<String> obstacleFlags() {
        return maps.values().stream().flatMap(map -> map.obstacleGroups().stream())
            .map(group -> group.flag()).collect(java.util.stream.Collectors.toUnmodifiableSet());
    }

    public Map<String, WorldNpc.State> worldNpcHomes() {
        return worldNpcHomes(maps);
    }

    private static Map<String, WorldNpc.State> worldNpcHomes(Map<String, EventMap> maps) {
        var homes = new HashMap<String, WorldNpc.State>();
        var identities = new HashSet<String>();
        for (var map : maps.values()) {
            for (var entry : map.worldNpcs().entrySet()) {
                var slot = entry.getValue();
                identities.add(slot.identity());
                if (slot.home() && homes.putIfAbsent(slot.identity(), new WorldNpc.State(map.id(),
                    map.npcSpawns().get(entry.getKey()), com.valuetodays.rpgnext.core.GridMovement.Direction.DOWN,
                    NpcRoutine.CursorState.START)) != null) {
                    throw new IllegalArgumentException("Multiple homes for world NPC: " + slot.identity());
                }
            }
        }
        if (!identities.equals(homes.keySet())) {
            throw new IllegalArgumentException("World NPC requires exactly one home");
        }
        return Map.copyOf(homes);
    }

    String worldNpcSlot(String mapId, String identity) {
        return map(mapId).worldNpcs().entrySet().stream().filter(e -> e.getValue().identity().equals(identity))
            .map(Map.Entry::getKey).findFirst().orElseThrow(() ->
                new IllegalArgumentException("No world NPC slot: " + mapId + "/" + identity));
    }

    void validateWorldNpcs(Map<String, WorldNpc.State> states, Map<String, Boolean> flags) {
        if (!worldNpcHomes().keySet().equals(states.keySet())) {
            throw new IllegalArgumentException("Saved world NPC identities differ from content");
        }
        for (var entry : states.entrySet()) {
            var state = entry.getValue();
            var map = map(state.mapId());
            String slot = worldNpcSlot(map.id(), entry.getKey());
            if (!map.collision().isWalkable(state.tile())
                || map.dynamicObstacles().isBlocked(state.tile(), id -> flags.getOrDefault(id, false))) {
                throw new IllegalArgumentException("Invalid saved world NPC tile: " + entry.getKey());
            }
            NpcRoutine.validateCursor(map.npcRoutines().get(slot), state.cursor());
        }
    }

    Set<TilePosition> routineKeepClear(EventMap map, String actor) {
        return routineKeepClear(maps, map, actor);
    }

    private static Set<TilePosition> routineKeepClear(Map<String, EventMap> maps, EventMap map, String actor) {
        var result = new HashSet<>(map.routineAvoid());
        // Reserve even currently absent actors' anchors, not just their live occupancy.
        map.npcSpawns().forEach((id, tile) -> {
            if (!id.equals(actor)) {
                result.add(tile);
            }
        });
        for (var source : maps.values()) {
            for (var event : source.events()) {
                for (var action : EventDefinition.expandedActions(event.actions())) {
                    if (action instanceof TransferMap transfer && transfer.mapId().equals(map.id())) {
                        result.add(transfer.spawn());
                    }
                    if (!source.id().equals(map.id())) {
                        continue;
                    }
                    if (action instanceof TransferMap) {
                        for (var trigger : event.triggers()) {
                            if (trigger instanceof PositionTrigger position) {
                                result.addAll(map.regions().get(position.regionId()).tiles());
                            } else if (trigger instanceof RegionInteraction interaction) {
                                result.addAll(map.regions().get(interaction.regionId()).tiles());
                            }
                        }
                    } else if (action instanceof SpawnActor spawn && !spawn.actorId().equals(actor)) {
                        result.add(spawn.tile());
                    } else if (action instanceof EnterCompanion entry && !entry.actorId().equals(actor)) {
                        result.addAll(entry.targets());
                    } else if (action instanceof WalkTo walk && !walk.actorId().equals(actor)) {
                        result.addAll(walk.targets());
                    }
                }
            }
        }
        return Set.copyOf(result);
    }

    public EventMap map(String id) {
        var map = maps.get(id);
        if (map == null) {
            throw new IllegalArgumentException("Unknown map: " + id);
        }
        return map;
    }
}
