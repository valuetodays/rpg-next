package com.valuetodays.rpgnext.core.event;

import com.valuetodays.rpgnext.core.GridMovement;
import com.valuetodays.rpgnext.core.GridMovement.Attempt;
import com.valuetodays.rpgnext.core.GridMovement.Direction;
import com.valuetodays.rpgnext.core.MovementConfig;
import com.valuetodays.rpgnext.core.MovementState;
import com.valuetodays.rpgnext.core.TilePosition;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

import static com.valuetodays.rpgnext.core.event.EventMap.PLAYER_ID;

/** Owns the active map, input gates, and a shared movement/action logical timeline. */
public final class RuntimeCoordinator {
    public record MoveInput(String actorId, Direction direction) {
        public MoveInput {
            EventDefinition.requireId(actorId);
            Objects.requireNonNull(direction);
            if (PLAYER_ID.equals(actorId)) {
                throw new IllegalArgumentException("Use player directional input");
            }
        }
    }

    /** Sample once at the frame boundary. NPC requests are discrete, not patrol AI. */
    public record Input(Direction pressed, Direction held, boolean interact, boolean confirm,
                        List<MoveInput> npcMoves, boolean cancel, boolean blockPlayerControl,
                        MovementConfig manualStepTiming) {
        // A null override inherits the configured pace. Only new manual steps sample it.
        public Input(Direction pressed, Direction held, boolean interact, boolean confirm,
                     List<MoveInput> npcMoves, boolean cancel, boolean blockPlayerControl) {
            this(pressed, held, interact, confirm, npcMoves, cancel, blockPlayerControl, null);
        }

        public Input withManualStepTiming(MovementConfig timing) {
            return new Input(pressed, held, interact, confirm, npcMoves, cancel, blockPlayerControl, timing);
        }

        public static final Input NONE = new Input(null, null, false, false, List.of());

        public Input(Direction pressed, Direction held, boolean interact, boolean confirm,
                     List<MoveInput> npcMoves) {
            this(pressed, held, interact, confirm, npcMoves, false);
        }

        public Input(Direction pressed, Direction held, boolean interact, boolean confirm,
                     List<MoveInput> npcMoves, boolean cancel) {
            this(pressed, held, interact, confirm, npcMoves, cancel, false);
        }

        public Input {
            npcMoves = List.copyOf(npcMoves);
        }
    }

    /** Optional deterministic preparation failure seam for integration tests. */
    @FunctionalInterface
    public interface PreparationCheck {
        void check(EventMap destination, TilePosition spawn);
    }

    /** Read-only session preflight for an already projected guarded scene tail. */
    @FunctionalInterface
    public interface SceneTailCheck {
        void validate(Map<String, Boolean> projectedFlags, Set<String> remainingActors, List<String> restoreScopes);
    }

    private static void standaloneSceneTailCheck(Map<String, Boolean> flags, Set<String> actors, List<String> scopes) {
        if (!scopes.isEmpty()) {
            throw new IllegalStateException("Scene tail leader restoration requires a game session");
        }
    }

    private final EventCatalog catalog;
    private final Map<String, WorldNpc.State> worldNpcs = new HashMap<>();
    private final GameProgress progress;
    private final PreparationCheck preparationCheck;
    private final java.util.function.Supplier<EventMatcher.Resources> resources;
    private final SceneActorIdentities actorIdentities;
    private final java.util.function.Supplier<String> mapLeader;
    private final java.util.function.Consumer<Boolean> eventFinished;
    private final SceneTailCheck sceneTailCheck;
    private long nextLoadId = 1;
    private MapRuntime current;
    private MovementConfig config = MovementConfig.NORMAL;
    private List<EventScheduler.Trace> previousHistory = List.of();
    private final java.util.ArrayList<String> sceneSounds = new java.util.ArrayList<>();

    /** Consume transient requests in execution order. Not part of the save snapshot. */
    public List<String> drainSceneSounds() {
        var result = List.copyOf(sceneSounds);
        sceneSounds.clear();
        return result;
    }

    private final class MapRuntime implements EventContext {
        @Override public EventMatcher.Resources resources() { return RuntimeCoordinator.this.resources.get(); }
        @Override public void playSound(EventDefinition.PlaySound action) {
            if (sceneSounds.size() < 256) {
                sceneSounds.add(action.soundId());
            }
        }
        final EventMap map;
        final long loadId;
        final GridMovement movement;
        final EventScheduler scheduler;
        final NpcRoutineRuntime routines;
        final List<RemoteReturn> remoteReturns;
        final Map<String, Direction> facing = new HashMap<>();
        final Map<String, Attempt> requests = new HashMap<>();
        final Map<String, Attempt> completions = new HashMap<>();
        final Set<String> locks = new HashSet<>();
        final Set<String> sceneSteps = new HashSet<>();
        final Set<String> sceneSpawned = new HashSet<>();
        Direction buffered;
        boolean suppressArrows;
        boolean scriptedArrival;

        MapRuntime(EventMap map, TilePosition spawn, long loadId) {
            this(map, initialPositionsForLeader(map, spawn), loadId);
        }

        MapRuntime(EventMap map, Map<String, TilePosition> positions, long loadId) {
            this.map = map;
            this.loadId = loadId;
            if (actorIdentities.conflicts(mapLeader.get(), positions.keySet())) {
                throw new IllegalArgumentException("Duplicate map leader representation");
            }
            movement = new GridMovement(map.dynamicObstacles(), positions, progress::flag);
            movement.setConfig(config);
            for (String id : movement.positions().keySet()) {
                facing.put(id, Direction.DOWN);
            }
            scheduler = new EventScheduler(map, loadId, progress, this);
            routines = new NpcRoutineRuntime(map, catalog);
            remoteReturns = returnsTo(map.id());
            for (String id : positions.keySet()) {
                restoreWorldActor(id);
            }
        }

        private void restoreWorldActor(String actor) {
            var slot = map.worldNpcs().get(actor);
            if (slot != null) {
                var state = worldNpcs.get(slot.identity());
                facing.put(actor, state.facing());
                routines.restoreCursor(actor, state.cursor());
            }
        }

        /** Reconcile only outside an event, never erase a participating actor mid-scene. */
        void reconcileNpcPresence() {
            if ((map.npcPresence().isEmpty() && map.sceneOnly().isEmpty() && map.worldNpcs().isEmpty() && actorIdentities.bindings().isEmpty()) || scheduler.closed()
                || scheduler.active() != null || !scheduler.pending().isEmpty()) {
                return;
            }
            var desired = desiredNpcPositions(map, progress.flags());
            for (String id : movement.positions().keySet().stream().sorted().toList()) {
                if (!PLAYER_ID.equals(id) && !desired.containsKey(id) && idle(id)) {
                    movement.removeIdleActor(id);
                    routines.removed(id);
                    facing.remove(id);
                    requests.remove(id);
                    completions.remove(id);
                }
            }
            for (String id : desired.keySet().stream().sorted().toList()) {
                if (!facing.containsKey(id) && movement.tryAddIdleActor(id, desired.get(id))) {
                    facing.put(id, Direction.DOWN);
                    restoreWorldActor(id);
                }
            }
        }

        boolean npcPresenceSettled() {
            if (map.npcPresence().isEmpty() && map.sceneOnly().isEmpty() && map.worldNpcs().isEmpty() && actorIdentities.bindings().isEmpty()) {
                return true;
            }
            var desired = desiredNpcPositions(map, progress.flags());
            var live = movement.positions();
            var expected = new HashSet<>(desired.keySet());
            expected.add(PLAYER_ID);
            // A tracked arrival may remain safely off-grid while its exact tile is occupied.
            expected.removeIf(id -> map.worldNpcs().containsKey(id) && !live.containsKey(id)
                && movement.occupantAt(desired.get(id)) != null);
            return expected.equals(live.keySet());
        }

        @Override
        public Map<String, TilePosition> positions() {
            return movement.positions();
        }

        @Override
        public boolean terrainAllows(TilePosition tile) {
            return movement.isWalkable(tile);
        }

        @Override
        public boolean idle(String actorId) {
            return movement.state(actorId) == MovementState.IDLE;
        }

        @Override
        public boolean routineStepsSettled() {
            return routines.settled();
        }

        @Override
        public boolean routineActor(String actorId) {
            return map.npcRoutines().containsKey(actorId);
        }

        @Override
        public boolean interactionValid(TriggerFact.Interaction fact) {
            if (!facing.containsKey(fact.actorId()) || !idle(fact.actorId())) {
                return false;
            }
            var tile = movement.position(fact.actorId());
            if (!front(tile, facing.get(fact.actorId())).equals(fact.target())) {
                return false;
            }
            return fact.targetActorId() == null
                || fact.targetActorId().equals(movement.occupantAt(fact.target()));
        }

        @Override
        public void acquireLocks(Set<String> actorIds) {
            locks.addAll(actorIds);
            if (actorIds.contains(PLAYER_ID)) {
                buffered = null;
                suppressArrows = true;
            }
        }

        @Override
        public void eventFinished(boolean completed) {
            RuntimeCoordinator.this.eventFinished.accept(completed);
        }

        @Override
        public void releaseLocks(Set<String> actorIds) {
            var desired = desiredNpcPositions(map, progress.flags());
            for (String id : Set.copyOf(sceneSpawned)) {
                if (!desired.containsKey(id) && idle(id)) {
                    removeSceneActor(id);
                }
            }
            sceneSpawned.clear();
            locks.removeAll(actorIds);
        }

        private void removeSceneActor(String id) {
            movement.removeIdleActor(id);
            routines.removed(id);
            facing.remove(id);
            requests.remove(id);
            completions.remove(id);
            sceneSteps.remove(id);
            sceneSpawned.remove(id);
        }

        @Override
        public String setObstacle(EventDefinition.SetObstacle action) {
            if (current != this || !locks.containsAll(movement.positions().keySet())
                || !movement.positions().keySet().stream().allMatch(this::idle)) {
                throw new IllegalStateException("Obstacle change requires the active settled ALL lock");
            }
            var change = movement.prepareObstacleChange(action.obstacleId(), action.blocked());
            if (change.status() == GridMovement.ObstacleChangeStatus.UNCHANGED) {
                return "obstacle " + action.obstacleId() + " blocked=" + action.blocked() + " unchanged";
            }
            if (change.status() != GridMovement.ObstacleChangeStatus.PREPARED) {
                throw new IllegalStateException("Obstacle " + action.obstacleId() + " " + change.status()
                    + " at " + change.blockingTile() + " by " + change.blockingEntity());
            }
            if (action.blocked()) {
                var group = map.dynamicObstacles().group(action.obstacleId());
                // A committed off-grid world NPC owns its ledger tile even while not rendered.
                // Live actors are already checked by movement; their ledger position may be stale.
                for (var entry : map.worldNpcs().entrySet()) {
                    var state = worldNpcs.get(entry.getValue().identity());
                    if (!movement.positions().containsKey(entry.getKey()) && state.mapId().equals(map.id())
                        && group.tiles().contains(state.tile())) {
                        throw new IllegalStateException("Obstacle " + action.obstacleId()
                            + " OCCUPIED by off-grid world NPC " + entry.getValue().identity());
                    }
                }
            }
            progress.setFlag(change.flag(), change.value());
            return "obstacle " + action.obstacleId() + " blocked=" + action.blocked();
        }

        @Override
        public void spawnSceneActor(EventDefinition.SpawnActor action) {
            String id = action.actorId();
            if (!locks.contains(PLAYER_ID) || !map.npcSpawns().containsKey(id)
                || actorIdentities.representsLeader(id, mapLeader.get())
                || facing.containsKey(id) || !movement.tryAddIdleActor(id, action.tile())) {
                throw new IllegalStateException("Scene spawn blocked or actor already present: " + id);
            }
            facing.put(id, action.direction());
            locks.add(id);
            sceneSpawned.add(id);
        }

        @Override
        public java.util.ArrayDeque<EventDefinition.MoveActor> enterCompanion(EventDefinition.EnterCompanion action) {
            String id = action.actorId();
            String identity = actorIdentities.bindings().get(id);
            String leader = mapLeader.get();
            var snapshot = resources();
            if (!locks.contains(PLAYER_ID) || !idle(PLAYER_ID) || !map.npcSpawns().containsKey(id)
                || identity == null || leader == null || identity.equals(leader)
                || snapshot == null || snapshot.activeParty() == null
                || !snapshot.activeParty().contains(identity) || !snapshot.activeParty().contains(leader)
                || facing.containsKey(id) || !movement.reservations().isEmpty()) {
                throw new IllegalStateException("Unavailable companion: " + id);
            }
            var leaderTile = movement.position(PLAYER_ID);
            var approach = facing.get(PLAYER_ID);
            var candidates = switch (approach) {
                case UP -> List.of(Direction.DOWN, Direction.LEFT, Direction.RIGHT, Direction.UP);
                case DOWN -> List.of(Direction.UP, Direction.RIGHT, Direction.LEFT, Direction.DOWN);
                case LEFT -> List.of(Direction.RIGHT, Direction.DOWN, Direction.UP, Direction.LEFT);
                case RIGHT -> List.of(Direction.LEFT, Direction.UP, Direction.DOWN, Direction.RIGHT);
            };
            for (Direction side : candidates) {
                var tile = front(leaderTile, side);
                if (!movement.isWalkable(tile) || movement.occupantAt(tile) != null
                    || action.targets().contains(tile)) {
                    continue;
                }
                var proposed = new HashMap<>(movement.positions());
                proposed.put(id, tile);
                java.util.ArrayDeque<EventDefinition.MoveActor> route;
                try {
                    route = SceneBlocking.plan(map, proposed,
                        new EventDefinition.WalkTo(id, action.targets(), action.speed()), Set.of(), movement::isWalkable);
                } catch (IllegalStateException blocked) {
                    continue;
                }
                // All actors are settled and locked; the first step uses the existing reservation API.
                spawnSceneActor(new EventDefinition.SpawnActor(id, tile, route.getFirst().direction()));
                return route;
            }
            throw new IllegalStateException("No adjacent companion entrance route: " + id);
        }

        @Override
        public void despawnSceneActor(EventDefinition.DespawnActor action) {
            String id = action.actorId();
            requireSceneActor(id);
            if (!sceneSpawned.contains(id) || desiredNpcPositions(map, progress.flags()).containsKey(id)) {
                throw new IllegalStateException("Scene despawn requires temporary actor: " + id);
            }
            removeSceneActor(id);
        }

        private void requireSceneActor(String id) {
            if (!facing.containsKey(id) || !locks.contains(id) || !idle(id)) {
                throw new IllegalStateException("Scene actor must exist, be locked and idle: " + id);
            }
        }

        @Override
        public void faceActor(EventDefinition.FaceActor action) {
            requireSceneActor(action.actorId());
            facing.put(action.actorId(), action.direction());
        }

        @Override
        public void startSceneStep(EventDefinition.MoveActor action) {
            String id = action.actorId();
            requireSceneActor(id);
            var timing = new MovementConfig(movement.config().secondsPerTile() / action.speed());
            var result = movement.move(id, action.direction(), timing);
            if (result.result() != com.valuetodays.rpgnext.core.MovementResult.ACCEPTED) {
                throw new IllegalStateException("Scene step blocked: " + id + "/" + result.result());
            }
            facing.put(id, action.direction());
            sceneSteps.add(id);
            requests.put(id, result);
        }

        /** A routine can only depart from its currently materialized local slot. */
        private boolean crossRoutine(String actor, WorldNpc.Crossing passage) {
            var slot = map.worldNpcs().get(actor);
            return slot != null && map.id().equals(passage.fromMap())
                && tryCross(slot.identity(), passage, false);
        }

        @Override
        public String crossNpc(EventDefinition.CrossNpc action) {
            var passage = action.passage();
            if (!locks.contains(PLAYER_ID) || !tryCross(action.identity(), passage, true, action.transition())) {
                throw new IllegalStateException("NPC crossing blocked or wrong source: " + action.identity());
            }
            return catalog.worldNpcSlot(map.id(), action.identity());
        }

        @Override
        public String crossNpc(EventDefinition.CrossNpc action, List<EventDefinition.Action> tail) {
            if (action.sceneTail()) {
                preflightSceneTail(action, tail);
            }
            return crossNpc(action);
        }

        private void preflightSceneTail(EventDefinition.CrossNpc action, List<EventDefinition.Action> tail) {
            if (!map.id().equals(action.passage().fromMap())) {
                throw new IllegalStateException("Guarded scene tail requires an active departure");
            }
            String source = catalog.worldNpcSlot(map.id(), action.identity());
            var projected = new HashMap<>(progress.flags());
            projected.putAll(action.transition().updates());
            var remaining = new HashSet<>(positions().keySet());
            remaining.remove(source);
            var desired = desiredNpcPositions(map, projected);
            var scopes = new java.util.ArrayList<String>();
            for (var step : tail) {
                if (step instanceof EventDefinition.FaceActor face) {
                    requireSceneActor(face.actorId());
                    if (!remaining.contains(face.actorId())) {
                        throw new IllegalStateException("Tail facing actor will not remain: " + face.actorId());
                    }
                } else if (step instanceof EventDefinition.DespawnActor despawn) {
                    String actor = despawn.actorId();
                    requireSceneActor(actor);
                    if (!remaining.remove(actor) || !sceneSpawned.contains(actor) || desired.containsKey(actor)) {
                        throw new IllegalStateException("Tail despawn requires a remaining temporary actor: " + actor);
                    }
                } else if (step instanceof EventDefinition.RestoreMapLeader restore) {
                    scopes.add(restore.scope());
                }
            }
            // No writes here. The ordinary guarded crossing still validates occupancy and flag guards.
            sceneTailCheck.validate(Map.copyOf(projected), Set.copyOf(remaining), List.copyOf(scopes));
        }

        /** A configured remote return is eligible only from its committed exact door-side tile. */
        private WorldNpc.State remoteState(RemoteReturn route) {
            var state = worldNpcs.get(route.identity());
            return state.mapId().equals(route.passage().fromMap()) && state.tile().equals(route.passage().exit())
                ? state : null;
        }

        private void primeRemoteWaits() {
            for (var route : remoteReturns) {
                var state = remoteState(route);
                if (state != null && state.cursor().index() == 0) {
                    setRemoteWait(route, state, route.seconds());
                }
            }
        }

        private void startReadyRemoteReturns() {
            primeRemoteWaits();
            for (var route : remoteReturns) {
                var state = remoteState(route);
                if (state != null && state.cursor().remaining() == 0
                    && !tryCross(route.identity(), route.passage(), false)) {
                    setRemoteWait(route, state, .25);
                }
            }
        }

        private void setRemoteWait(RemoteReturn route, WorldNpc.State state, double remaining) {
            worldNpcs.put(route.identity(), new WorldNpc.State(state.mapId(), state.tile(), state.facing(),
                new NpcRoutine.CursorState(1, remaining)));
        }

        private List<RemoteReturn> waitingReturns() {
            return remoteReturns.stream().filter(route -> {
                var state = remoteState(route);
                return state != null && state.cursor().remaining() > 0;
            }).toList();
        }

        private double remainingRemoteWait(List<RemoteReturn> waiting) {
            return waiting.stream().mapToDouble(route -> remoteState(route).cursor().remaining()).min()
                .orElse(Double.POSITIVE_INFINITY);
        }

        private void advanceRemoteWait(List<RemoteReturn> waiting, double elapsed) {
            for (var route : waiting) {
                var state = remoteState(route);
                setRemoteWait(route, state, Math.max(0, state.cursor().remaining() - elapsed));
            }
        }

        /** Preflight both ends before changing the ledger or active occupancy. */
        private boolean tryCross(String identity, WorldNpc.Crossing passage, boolean scene) {
            return tryCross(identity, passage, scene, null);
        }

        private boolean tryCross(String identity, WorldNpc.Crossing passage, boolean scene,
                                 EventDefinition.CommitFlags transition) {
            boolean departing = map.id().equals(passage.fromMap());
            boolean arriving = map.id().equals(passage.toMap());
            var state = worldNpcs.get(identity);
            if (transition != null && (!scene || !departing)) {
                return false;
            }
            if ((!departing && !arriving) || state == null || !state.mapId().equals(passage.fromMap())) {
                return false;
            }
            if (catalog.map(passage.fromMap()).dynamicObstacles().isBlocked(passage.exit(), progress::flag)
                || catalog.map(passage.toMap()).dynamicObstacles().isBlocked(passage.arrival(), progress::flag)) {
                return false;
            }
            String source = catalog.worldNpcSlot(passage.fromMap(), identity);
            String target = catalog.worldNpcSlot(passage.toMap(), identity);
            if (departing) {
                if (!movement.positions().containsKey(source) || !idle(source)
                    || !movement.position(source).equals(passage.exit())
                    || (scene && !locks.contains(source))) {
                    return false;
                }
            } else if (!state.tile().equals(passage.exit())) {
                return false;
            }
            // A pending off-grid arrival owns its exact intended tile just like a committed remote actor.
            for (var other : worldNpcs.entrySet()) {
                if (other.getKey().equals(identity) || !other.getValue().mapId().equals(passage.toMap())) {
                    continue;
                }
                var occupied = other.getValue().tile();
                if (arriving) {
                    String local = catalog.worldNpcSlot(map.id(), other.getKey());
                    occupied = movement.positions().getOrDefault(local, occupied);
                }
                if (occupied.equals(passage.arrival())) {
                    return false;
                }
            }
            var next = new WorldNpc.State(passage.toMap(), passage.arrival(), passage.facing(), NpcRoutine.CursorState.START);
            if (arriving) {
                // The occupancy API checks both committed position and in-flight reservation.
                if (movement.positions().containsKey(target) || !movement.tryAddIdleActor(target, passage.arrival())) {
                    return false;
                }
                worldNpcs.put(identity, next);
                restoreWorldActor(target);
                if (scene) {
                    locks.add(target);
                }
            } else {
                // All passage checks are complete. Only the active, settled source can use a
                // guarded departure. A rejected prospective flag state leaves the NPC in place;
                // after flag publication, removing that preflighted actor and updating its ledger
                // are synchronous, with no intervening frame or input.
                if (transition != null) {
                    progress.commitFlags(transition);
                }
                removeSceneActor(source);
                worldNpcs.put(identity, next);
            }
            return true;
        }

        @Override
        public PreparedTransfer prepareTransfer(EventDefinition.TransferMap action) {
            var next = prepare(action.mapId(), action.spawn(), action.arrivalFacing());
            if (action.nextEvent() != null) {
                next.scheduler.prepareContinuation(action.nextEvent(), action.carryBlackout() || action.carryEnvironment(),
                    action.carryBlackout() ? scheduler.screenView().blackout() : 0,
                    action.carryEnvironment() ? scheduler.environmentCue() : null);
                next.scriptedArrival = action.carryBlackout();
            }
            return () -> publish(this, next);
        }
    }

    /** Only authored return-only routes targeting the active map are scheduled, in stable identity order. */
    private record RemoteReturn(String identity, WorldNpc.Crossing passage, double seconds) {}

    private List<RemoteReturn> returnsTo(String mapId) {
        var routes = new java.util.ArrayList<RemoteReturn>();
        for (var source : catalog.maps().values()) {
            for (var entry : source.npcRoutines().entrySet()) {
                if (entry.getValue().steps().getLast() instanceof NpcRoutine.Cross cross
                    && cross.offscreenReturn() && cross.passage().toMap().equals(mapId)) {
                    var wait = (NpcRoutine.Wait) entry.getValue().steps().getFirst();
                    routes.add(new RemoteReturn(source.worldNpcs().get(entry.getKey()).identity(),
                        cross.passage(), wait.seconds()));
                }
            }
        }
        routes.sort(java.util.Comparator.comparing(RemoteReturn::identity)
            .thenComparing(route -> route.passage().fromMap()));
        return List.copyOf(routes);
    }

    public RuntimeCoordinator(EventCatalog catalog, String initialMapId) {
        this(catalog, initialMapId, (destination, spawn) -> {});
    }

    public RuntimeCoordinator(EventCatalog catalog, String initialMapId, PreparationCheck preparationCheck) {
        this(catalog, initialMapId, preparationCheck, () -> null);
    }

    public RuntimeCoordinator(EventCatalog catalog, String initialMapId, PreparationCheck preparationCheck,
                              java.util.function.Supplier<EventMatcher.Resources> resources) {
        this(catalog, initialMapId, preparationCheck, resources, flags -> {});
    }

    public RuntimeCoordinator(EventCatalog catalog, String initialMapId, PreparationCheck preparationCheck,
                              java.util.function.Supplier<EventMatcher.Resources> resources,
                              java.util.function.Consumer<Map<String, Boolean>> beforeFlagCommit) {
        this(catalog, initialMapId, preparationCheck, resources, beforeFlagCommit,
            SceneActorIdentities.empty(), () -> null);
    }

    public RuntimeCoordinator(EventCatalog catalog, String initialMapId, PreparationCheck preparationCheck,
                              java.util.function.Supplier<EventMatcher.Resources> resources,
                              java.util.function.Consumer<Map<String, Boolean>> beforeFlagCommit,
                              SceneActorIdentities actorIdentities, java.util.function.Supplier<String> mapLeader) {
        this(catalog, initialMapId, preparationCheck, resources, beforeFlagCommit, actorIdentities, mapLeader,
            completed -> {});
    }

    public RuntimeCoordinator(EventCatalog catalog, String initialMapId, PreparationCheck preparationCheck,
                              java.util.function.Supplier<EventMatcher.Resources> resources,
                              java.util.function.Consumer<Map<String, Boolean>> beforeFlagCommit,
                              SceneActorIdentities actorIdentities, java.util.function.Supplier<String> mapLeader,
                              java.util.function.Consumer<Boolean> eventFinished) {
        this(catalog, initialMapId, preparationCheck, resources, beforeFlagCommit, actorIdentities,
            mapLeader, eventFinished, RuntimeCoordinator::standaloneSceneTailCheck);
    }

    public RuntimeCoordinator(EventCatalog catalog, String initialMapId, PreparationCheck preparationCheck,
                              java.util.function.Supplier<EventMatcher.Resources> resources,
                              java.util.function.Consumer<Map<String, Boolean>> beforeFlagCommit,
                              SceneActorIdentities actorIdentities, java.util.function.Supplier<String> mapLeader,
                              java.util.function.Consumer<Boolean> eventFinished, SceneTailCheck sceneTailCheck) {
        this.eventFinished = Objects.requireNonNull(eventFinished);
        this.sceneTailCheck = Objects.requireNonNull(sceneTailCheck);
        this.actorIdentities = Objects.requireNonNull(actorIdentities);
        this.mapLeader = Objects.requireNonNull(mapLeader);
        actorIdentities.validateCatalog(catalog);
        this.progress = new GameProgress(beforeFlagCommit, catalog.variables());
        this.catalog = Objects.requireNonNull(catalog);
        worldNpcs.putAll(catalog.worldNpcHomes());
        if (mapLeader.get() != null && worldNpcs.containsKey(mapLeader.get())) {
            throw new IllegalArgumentException("World NPC cannot be the map leader");
        }
        this.preparationCheck = Objects.requireNonNull(preparationCheck);
        this.resources = Objects.requireNonNull(resources);
        current = prepare(initialMapId, catalog.map(initialMapId).defaultSpawn());
    }

    private Map<String, TilePosition> desiredNpcPositions(EventMap map, Map<String, Boolean> flags) {
        var desired = new HashMap<>(actorIdentities.activeNpcSpawns(map, flags, mapLeader.get()));
        for (var entry : map.worldNpcs().entrySet()) {
            var state = worldNpcs.get(entry.getValue().identity());
            if (state.mapId().equals(map.id())) {
                desired.put(entry.getKey(), state.tile());
            }
        }
        return desired;
    }

    private Map<String, TilePosition> initialPositionsForLeader(EventMap map, TilePosition spawn) {
        var positions = new HashMap<>(map.initialPositions(spawn, progress.flags()));
        positions.keySet().removeIf(actor -> actorIdentities.representsLeader(actor, mapLeader.get()));
        var desired = desiredNpcPositions(map, progress.flags());
        for (String actor : map.worldNpcs().keySet().stream().sorted().toList()) {
            var tile = desired.get(actor);
            if (tile != null && !positions.containsValue(tile)) {
                positions.put(actor, tile);
            }
        }
        return positions;
    }

    private void captureWorldNpcs(MapRuntime runtime) {
        var positions = runtime.movement.positions();
        for (var entry : runtime.map.worldNpcs().entrySet()) {
            String actor = entry.getKey();
            if (positions.containsKey(actor)) {
                worldNpcs.put(entry.getValue().identity(), new WorldNpc.State(runtime.map.id(),
                    positions.get(actor), runtime.facing.get(actor), runtime.routines.cursor(actor)));
            }
        }
    }

    public boolean canRepresentLeader(String identity) {
        return (identity == null || !worldNpcs.containsKey(identity))
            && !actorIdentities.conflicts(identity, current.movement.positions().keySet());
    }

    /** Event-created actors are removed by releaseLocks if the restored leader represents them. */
    public boolean canRepresentLeaderAfterScene(String identity) {
        return (identity == null || !worldNpcs.containsKey(identity)) && current.movement.positions().keySet().stream()
            .filter(actor -> !current.sceneSpawned.contains(actor))
            .noneMatch(actor -> actorIdentities.representsLeader(actor, identity));
    }

    /** Only a stable idle boundary may change the leader outside a scene. */
    public void reconcileLeaderAtBoundary() {
        if (current.scheduler.active() != null || !current.scheduler.pending().isEmpty()
            || !current.locks.isEmpty() || current.movement.positions().keySet().stream().anyMatch(actor -> !current.idle(actor))) {
            throw new IllegalStateException("Leader reconciliation requires an idle map");
        }
        current.reconcileNpcPresence();
    }

    public record Snapshot(String mapId, Map<String, TilePosition> positions, Map<String, Direction> facing,
                           Map<String, Boolean> flags, Set<GameProgress.EventKey> completedOnce,
                           Set<String> completedPerLoad, Map<String, WorldNpc.State> worldNpcs,
                           Map<String, NpcRoutine.CursorState> localRoutines,
                           Map<String, Integer> variables) {
        public Snapshot(String mapId, Map<String, TilePosition> positions, Map<String, Direction> facing,
                        Map<String, Boolean> flags, Set<GameProgress.EventKey> completedOnce,
                        Set<String> completedPerLoad, Map<String, WorldNpc.State> worldNpcs,
                        Map<String, NpcRoutine.CursorState> localRoutines) {
            this(mapId, positions, facing, flags, completedOnce, completedPerLoad, worldNpcs, localRoutines, Map.of());
        }

        public Snapshot(String mapId, Map<String, TilePosition> positions, Map<String, Direction> facing,
                        Map<String, Boolean> flags, Set<GameProgress.EventKey> completedOnce,
                        Set<String> completedPerLoad) {
            this(mapId, positions, facing, flags, completedOnce, completedPerLoad, Map.of(), Map.of());
        }

        public Snapshot {
            EventDefinition.requireId(mapId);
            positions = Map.copyOf(positions);
            facing = Map.copyOf(facing);
            flags = Map.copyOf(flags);
            completedOnce = Set.copyOf(completedOnce);
            completedPerLoad = Set.copyOf(completedPerLoad);
            worldNpcs = Map.copyOf(worldNpcs);
            localRoutines = Map.copyOf(localRoutines);
            variables = Map.copyOf(variables);
            if (variables.size() > StoryVariables.LIMIT) {
                throw new IllegalArgumentException("Too many saved variables");
            }
            variables.keySet().forEach(StoryVariables::requireId);
            worldNpcs.keySet().forEach(WorldNpc::requireIdentity);
        }
    }

    public boolean canSnapshot() {
        return !current.scheduler.closed() && current.scheduler.active() == null
            && current.scheduler.pending().isEmpty() && current.locks.isEmpty()
            && current.npcPresenceSettled()
            && current.movement.positions().keySet().stream().allMatch(current::idle);
    }

    public Snapshot snapshot() {
        if (!canSnapshot()) {
            throw new IllegalStateException("Map is not at a stable save boundary");
        }
        captureWorldNpcs(current);
        var localRoutines = new HashMap<String, NpcRoutine.CursorState>();
        for (String actor : current.map.npcRoutines().keySet()) {
            if (!current.map.worldNpcs().containsKey(actor) && current.movement.positions().containsKey(actor)) {
                localRoutines.put(actor, current.routines.cursor(actor));
            }
        }
        return new Snapshot(map().id(), movement().positions(), current.facing, progress.flags(),
            progress.completedOnce(), current.scheduler.completedPerLoad(), worldNpcs, localRoutines, progress.variables());
    }

    public static RuntimeCoordinator restore(EventCatalog catalog, Snapshot saved) {
        return restore(catalog, saved, () -> null);
    }

    public static RuntimeCoordinator restore(EventCatalog catalog, Snapshot saved,
                                             java.util.function.Supplier<EventMatcher.Resources> resources) {
        return restore(catalog, saved, resources, flags -> {});
    }

    public static RuntimeCoordinator restore(EventCatalog catalog, Snapshot saved,
                                             java.util.function.Supplier<EventMatcher.Resources> resources,
                                             java.util.function.Consumer<Map<String, Boolean>> beforeFlagCommit) {
        return restore(catalog, saved, resources, beforeFlagCommit, SceneActorIdentities.empty(), () -> null);
    }

    public static RuntimeCoordinator restore(EventCatalog catalog, Snapshot saved,
                                             java.util.function.Supplier<EventMatcher.Resources> resources,
                                             java.util.function.Consumer<Map<String, Boolean>> beforeFlagCommit,
                                             SceneActorIdentities actorIdentities,
                                             java.util.function.Supplier<String> mapLeader) {
        return restore(catalog, saved, resources, beforeFlagCommit, actorIdentities, mapLeader, completed -> {});
    }

    public static RuntimeCoordinator restore(EventCatalog catalog, Snapshot saved,
                                             java.util.function.Supplier<EventMatcher.Resources> resources,
                                             java.util.function.Consumer<Map<String, Boolean>> beforeFlagCommit,
                                             SceneActorIdentities actorIdentities,
                                             java.util.function.Supplier<String> mapLeader,
                                             java.util.function.Consumer<Boolean> eventFinished) {
        return restore(catalog, saved, resources, beforeFlagCommit, actorIdentities, mapLeader, eventFinished,
            RuntimeCoordinator::standaloneSceneTailCheck);
    }

    public static RuntimeCoordinator restore(EventCatalog catalog, Snapshot saved,
                                             java.util.function.Supplier<EventMatcher.Resources> resources,
                                             java.util.function.Consumer<Map<String, Boolean>> beforeFlagCommit,
                                             SceneActorIdentities actorIdentities,
                                             java.util.function.Supplier<String> mapLeader,
                                             java.util.function.Consumer<Boolean> eventFinished,
                                             SceneTailCheck sceneTailCheck) {
        var map = catalog.map(saved.mapId());
        catalog.validateWorldNpcs(saved.worldNpcs(), saved.flags());
        var actors = new HashSet<>(actorIdentities.activeNpcSpawns(map, saved.flags(), mapLeader.get()).keySet());
        actors.add(PLAYER_ID);
        for (var entry : map.worldNpcs().entrySet()) {
            var state = saved.worldNpcs().get(entry.getValue().identity());
            String actor = entry.getKey();
            if (!state.mapId().equals(map.id())) {
                if (saved.positions().containsKey(actor)) {
                    throw new IllegalArgumentException("World NPC represented on wrong map: " + actor);
                }
                continue;
            }
            if (saved.positions().containsKey(actor)) {
                if (!state.tile().equals(saved.positions().get(actor)) || state.facing() != saved.facing().get(actor)) {
                    throw new IllegalArgumentException("World NPC occupancy differs from saved state: " + actor);
                }
                actors.add(actor);
            } else if (!saved.positions().containsValue(state.tile())) {
                throw new IllegalArgumentException("Missing unblocked world NPC: " + actor);
            }
        }
        var authoredActors = new HashSet<>(map.npcSpawns().keySet());
        authoredActors.removeAll(map.sceneOnly());
        authoredActors.add(PLAYER_ID);
        var savedActors = saved.positions().keySet();
        // Older format-1 saves contained every static anchor. Accept that exact legacy
        // shape and remove inactive actors; reject unknown/missing active actor IDs.
        if (!savedActors.equals(saved.facing().keySet())
            || actorIdentities.conflicts(mapLeader.get(), savedActors)
            || (!actors.equals(savedActors) && !(saved.worldNpcs().isEmpty() && map.npcRoutines().isEmpty()
                && authoredActors.equals(savedActors)))) {
            throw new IllegalArgumentException("Saved actor IDs differ from map presence");
        }
        var localActors = new HashSet<>(map.npcRoutines().keySet());
        localActors.retainAll(savedActors);
        localActors.removeAll(map.worldNpcs().keySet());
        if (!localActors.equals(saved.localRoutines().keySet())) {
            throw new IllegalArgumentException("Saved local routine actors differ from map");
        }
        saved.localRoutines().forEach((actor, cursor) -> NpcRoutine.validateCursor(map.npcRoutines().get(actor), cursor));
        var flags = new HashSet<>(catalog.obstacleFlags());
        var once = new HashSet<GameProgress.EventKey>();
        var perLoad = new HashSet<String>();
        for (var definition : catalog.maps().values()) {
            for (var event : definition.events()) {
                for (var action : event.actions()) {
                    flags.addAll(EventDefinition.writtenFlags(action));
                }
                if (event.repeat() == EventDefinition.Repeat.ONCE) {
                    once.add(new GameProgress.EventKey(definition.id(), event.id()));
                } else if (definition.id().equals(saved.mapId())
                    && event.repeat() == EventDefinition.Repeat.ONCE_PER_MAP_LOAD) {
                    perLoad.add(event.id());
                }
            }
        }
        if (!flags.containsAll(saved.flags().keySet()) || !once.containsAll(saved.completedOnce())
            || !perLoad.containsAll(saved.completedPerLoad())) {
            throw new IllegalArgumentException("Unknown saved flag or event");
        }
        var result = new RuntimeCoordinator(catalog, saved.mapId(), (destination, spawn) -> {}, resources,
            beforeFlagCommit, actorIdentities, mapLeader, eventFinished, sceneTailCheck);
        result.progress.restore(saved.flags(), saved.completedOnce(), saved.variables());
        result.worldNpcs.clear();
        result.worldNpcs.putAll(saved.worldNpcs());
        var positions = new HashMap<>(saved.positions());
        var directions = new HashMap<>(saved.facing());
        if (!actors.equals(savedActors)) {
            // Validate the legacy occupancy before pruning actors no longer present.
            new GridMovement(map.dynamicObstacles(), saved.positions(), result.progress::flag);
            positions.keySet().retainAll(actors);
            directions.keySet().retainAll(actors);
        }
        var restored = result.new MapRuntime(map, positions, result.nextLoadId++);
        restored.facing.putAll(directions);
        saved.localRoutines().forEach(restored.routines::restoreCursor);
        restored.scheduler.restorePerLoad(saved.completedPerLoad());
        restored.suppressArrows = true;
        result.current = restored;
        return result;
    }

    private MapRuntime prepare(String mapId, TilePosition spawn) {
        return prepare(mapId, spawn, null);
    }

    private MapRuntime prepare(String mapId, TilePosition spawn, Direction arrivalFacing) {
        var destination = catalog.map(mapId);
        preparationCheck.check(destination, spawn);
        if (current != null) {
            captureWorldNpcs(current);
        }
        // A directed ordinary door must not hide or relocate a committed NPC at its landing tile.
        // Legacy transfers and scripted continuations retain their existing off-grid semantics.
        if (arrivalFacing != null && desiredNpcPositions(destination, progress.flags()).containsValue(spawn)) {
            throw new IllegalStateException("Door arrival occupied: " + mapId + "/" + spawn);
        }
        var next = new MapRuntime(destination, spawn, nextLoadId++);
        if (arrivalFacing != null) {
            next.facing.put(PLAYER_ID, arrivalFacing);
        }
        return next;
    }

    private void publish(MapRuntime old, MapRuntime next) {
        previousHistory = old.scheduler.history();
        next.suppressArrows = true;
        current = next;
    }

    public EventMap map() { return current.map; }
    public long mapLoadId() { return current.loadId; }
    /** Rendering and diagnostics only; all movement requests must pass through the coordinator. */
    public GridMovement movement() { return current.movement; }
    public GameProgress progress() { return progress; }
    public EventScheduler.ExecutionView activeEvent() { return current.scheduler.active(); }
    public EventScheduler.ExecutionView presentationEvent() { return current.scheduler.presentationEvent(); }
    public boolean scriptedArrival() { return current.scriptedArrival; }
    public EventDefinition.Say dialogue() { return current.scheduler.dialogue(); }
    public EventDefinition.Pose pose(String actorId) { return current.scheduler.pose(actorId); }
    public SceneAnimation.Frame animationFrame(String actorId) { return current.scheduler.animationFrame(actorId); }
    public String cameraActor() { return current.scheduler.cameraActor(); }
    public TilePosition cameraTile() { return current.scheduler.cameraTile(); }

    public com.valuetodays.rpgnext.core.GroundAnchor cameraAnchor() {
        var tile = cameraTile();
        if (tile != null) {
            return com.valuetodays.rpgnext.core.GroundAnchor.atTile(map().collision().grid(), tile.x(), tile.y());
        }
        return movement().renderAnchor(cameraActor());
    }
    public EventDefinition.ShowProp prop() { return current.scheduler.prop(); }
    public EventDefinition.EnvironmentCue environmentCue() { return current.scheduler.environmentCue(); }
    public EventScheduler.ScreenView screenView() { return current.scheduler.screenView(); }
    public boolean canSkipParallel() { return current.scheduler.canSkipParallel(); }
    public EventScheduler.EffectView sceneEffect() { return current.scheduler.sceneEffect(); }
    public EventDefinition.ConfirmChoice choicePrompt() { return current.scheduler.choicePrompt(); }
    public EventDefinition.DialogueChoice dialogueChoice() { return current.scheduler.dialogueChoice(); }
    public int dialogueChoiceIndex() { return current.scheduler.dialogueChoiceIndex(); }
    public DialogueChoiceView dialogueChoiceView() { return current.scheduler.dialogueChoiceView(); }
    public EventDefinition.StartBattle battleRequest() { return current.scheduler.battleRequest(); }
    public void completeBattle(boolean victory) {
        current.scheduler.completeBattle(victory);
        current.reconcileNpcPresence();
    }
    public void rejectBattle() {
        current.scheduler.rejectBattle();
        current.buffered = null;
        current.suppressArrows = true;
        current.reconcileNpcPresence();
    }
    public void escapeBattle() {
        current.scheduler.escapeBattle();
        current.buffered = null;
        current.suppressArrows = true;
        current.reconcileNpcPresence();
    }
    public EventDefinition.Action sessionRequest() { return current.scheduler.sessionRequest(); }
    public void completeSessionAction(boolean success) {
        current.scheduler.completeSessionAction(success);
        current.reconcileNpcPresence();
    }
    public List<EventScheduler.ExecutionView> pendingEvents() { return current.scheduler.pending(); }
    public List<EventScheduler.Trace> history() { return current.scheduler.history(); }
    public List<EventScheduler.Trace> previousHistory() { return previousHistory; }
    public Set<String> completedPerLoad() { return current.scheduler.completedPerLoad(); }
    public Direction facing(String actorId) { return current.facing.get(actorId); }
    public Direction buffered() { return current.buffered; }
    public boolean locked(String actorId) {
        return current.locks.contains(actorId) || current.scheduler.continuationPending()
            && current.movement.positions().containsKey(actorId);
    }
    public boolean suppressingArrows() { return current.suppressArrows; }
    public Attempt lastRequest(String actorId) { return current.requests.get(actorId); }
    public Attempt lastCompletion(String actorId) { return current.completions.get(actorId); }

    public void setConfig(MovementConfig config) {
        this.config = Objects.requireNonNull(config);
        current.movement.setConfig(config);
    }

    /** Enqueue a chapter opener using the same prepare/commit boundary as a scene transfer. */
    public void enterChapter(EventDefinition.TransferMap entry) {
        if (!canSnapshot() || entry.nextEvent() == null) {
            throw new IllegalStateException("Chapter entry requires an idle world and a continuation");
        }
        var prepared = current.prepareTransfer(entry);
        current.scheduler.close("chapter completed");
        prepared.commit();
    }

    /** Diagnostic replacement is not a gameplay transfer. Prepare before cancelling old work. */
    public void resetMap(String mapId, TilePosition spawn) {
        var old = current;
        var next = prepare(mapId, spawn);
        old.scheduler.close("diagnostic reset");
        // Cancellation may restore a preceding leader after preparation. Reconcile the idle destination
        // before publishing it, rather than exposing an actor with the restored leader's identity.
        next.reconcileNpcPresence();
        publish(old, next);
    }

    private static TilePosition front(TilePosition tile, Direction direction) {
        return switch (direction) {
            case LEFT -> new TilePosition(tile.x() - 1, tile.y());
            case RIGHT -> new TilePosition(tile.x() + 1, tile.y());
            case UP -> new TilePosition(tile.x(), tile.y() + 1);
            case DOWN -> new TilePosition(tile.x(), tile.y() - 1);
        };
    }

    private void request(MapRuntime r, String actorId, Direction direction, MovementConfig timing) {
        if (!r.facing.containsKey(actorId) || r.locks.contains(actorId)) {
            return;
        }
        if (r.idle(actorId)) {
            r.facing.put(actorId, direction);
        }
        r.requests.put(actorId, r.movement.move(actorId, direction, timing == null ? r.movement.config() : timing));
    }

    private void playerInput(MapRuntime r, Direction pressed, Direction held, MovementConfig timing) {
        if (r.locks.contains(PLAYER_ID) || r.suppressArrows) {
            return;
        }
        if (!r.idle(PLAYER_ID)) {
            if (pressed != null) {
                r.buffered = pressed;
            }
            return;
        }
        Direction direction = held != null ? held : pressed;
        if (direction != null) {
            request(r, PLAYER_ID, direction, timing);
        }
    }

    private void interact(MapRuntime r) {
        if (r.locks.contains(PLAYER_ID) || !r.idle(PLAYER_ID)) {
            return;
        }
        var tile = r.movement.position(PLAYER_ID);
        var target = front(tile, r.facing.get(PLAYER_ID));
        if (!r.map.collision().grid().contains(target.x(), target.y())) {
            return;
        }
        String actor = r.movement.occupantAt(target);
        if (actor == null) {
            String arriving = r.movement.reservedBy(target);
            if (arriving != null && r.routines.inFlight(arriving)) {
                actor = arriving;
            }
        }
        r.scheduler.admit(new TriggerFact.Interaction(r.loadId, PLAYER_ID, tile, target, actor));
    }

    /** All controls are sampled at the start of an update, not generated per sub-slice. */
    public void advanceFrame(double seconds, Input input) {
        if (!Double.isFinite(seconds) || seconds < 0) {
            throw new IllegalArgumentException("Invalid elapsed time");
        }
        Objects.requireNonNull(input);
        sceneSounds.clear();
        var r = current;
        if (input.blockPlayerControl()) {
            // Let a committed tile step finish, but do not carry a buffered player command into another tile.
            r.buffered = null;
        }
        if ((r.scheduler.battleRequest() != null || r.scheduler.sessionRequest() != null) || r.scheduler.closed()) {
            return;
        }
        // Do not replay source-map input or accept a new input edge on the continuation's first frame.
        if (r.scheduler.continuationPending()) {
            r.scheduler.drain();
            if (current == r) {
                r.reconcileNpcPresence();
            }
            return;
        }
        // Observe a real all-up sample before accepting any future press.
        if (r.suppressArrows && !r.locks.contains(PLAYER_ID)
            && input.held() == null && input.pressed() == null) {
            r.suppressArrows = false;
        }

        // A confirmation edge applies only to the action already waiting at sampling.
        boolean wasDialogueChoice = r.scheduler.dialogueChoice() != null;
        boolean wasChoice = r.scheduler.choicePrompt() != null || wasDialogueChoice;
        if (input.cancel() && wasChoice) {
            r.scheduler.cancelChoice();
        } else if (wasDialogueChoice && input.pressed() != null) {
            if (input.pressed() == Direction.UP) {
                r.scheduler.moveDialogueChoice(-1);
            } else if (input.pressed() == Direction.DOWN) {
                r.scheduler.moveDialogueChoice(1);
            }
        } else if (input.confirm()) {
            r.scheduler.confirm();
        }
        r.scheduler.drain();
        if (current != r || (r.scheduler.battleRequest() != null || r.scheduler.sessionRequest() != null)) {
            return;
        }
        r.reconcileNpcPresence();
        if (input.interact() && !wasChoice && !input.blockPlayerControl()) {
            interact(r);
            r.scheduler.drain();
        }
        if (current != r || (r.scheduler.battleRequest() != null || r.scheduler.sessionRequest() != null)) {
            return;
        }
        r.reconcileNpcPresence();
        if (!input.blockPlayerControl() && !wasDialogueChoice) {
            playerInput(r, input.pressed(), input.held(), input.manualStepTiming());
        }
        for (var move : input.npcMoves()) {
            if (!r.routineActor(move.actorId()) || (r.scheduler.active() == null && r.scheduler.pending().isEmpty())) {
                request(r, move.actorId(), move.direction(), null);
            }
        }

        double remaining = seconds;
        while (remaining > 0 && current == r) {
            // Routines use the shared logical timeline and yield to every active/pending scene.
            boolean dailyAllowed = r.scheduler.active() == null && r.scheduler.pending().isEmpty()
                && r.locks.isEmpty() && !r.scheduler.closed();
            if (dailyAllowed) {
                // Return before local starts so new arrivals participate at this same boundary.
                r.startReadyRemoteReturns();
                r.routines.startReady(r.movement, r.facing, r::crossRoutine);
                // A newly departed local actor begins its remote wait without losing this time slice.
                r.primeRemoteWaits();
            }
            var remoteWaiting = dailyAllowed ? r.waitingReturns() : List.<RemoteReturn>of();
            var routineWaiting = dailyAllowed ? r.routines.waiting(r.movement) : List.<String>of();
            double offered = Math.min(Math.min(remaining, r.scheduler.remainingWait()),
                Math.min(r.routines.remainingWait(routineWaiting), r.remainingRemoteWait(remoteWaiting)));
            var advance = r.movement.advanceToNextCompletion(offered);
            double elapsed = offered - advance.remainingSeconds();
            // Only the wait that existed during this slice receives elapsed time.
            r.scheduler.advanceWait(elapsed);
            r.routines.advanceWait(routineWaiting, elapsed);
            r.advanceRemoteWait(remoteWaiting, elapsed);
            remaining -= elapsed;
            boolean playerArrived = false;
            for (var completion : advance.completions()) {
                r.completions.put(completion.entityId(), completion);
                boolean sceneStep = r.sceneSteps.remove(completion.entityId());
                boolean routineStep = r.routines.completed(completion.entityId());
                if (!sceneStep && !routineStep) {
                    r.scheduler.admit(new TriggerFact.Step(r.loadId, completion.entityId(),
                        completion.from(), completion.target()));
                    if (PLAYER_ID.equals(completion.entityId())) {
                        playerArrived = true;
                    }
                }
            }
            // All same-boundary arrivals are already committed; admit the whole batch first.
            r.scheduler.drain();
            if (current != r || (r.scheduler.battleRequest() != null || r.scheduler.sessionRequest() != null)) {
                return;
            }
            r.reconcileNpcPresence();
            if (playerArrived) {
                Direction next = r.buffered != null ? r.buffered : input.held();
                r.buffered = null;
                if (next != null && !input.blockPlayerControl() && !r.suppressArrows && !r.locks.contains(PLAYER_ID)) {
                    request(r, PLAYER_ID, next, input.manualStepTiming());
                }
            }
            if (elapsed == 0 && advance.completions().isEmpty()) {
                throw new IllegalStateException("No logical timeline progress");
            }
        }
    }
}


