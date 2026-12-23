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
                        List<MoveInput> npcMoves, boolean cancel) {
        public static final Input NONE = new Input(null, null, false, false, List.of());

        public Input(Direction pressed, Direction held, boolean interact, boolean confirm,
                     List<MoveInput> npcMoves) {
            this(pressed, held, interact, confirm, npcMoves, false);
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

    private final EventCatalog catalog;
    private final GameProgress progress;
    private final PreparationCheck preparationCheck;
    private final java.util.function.Supplier<EventMatcher.Resources> resources;
    private final SceneActorIdentities actorIdentities;
    private final java.util.function.Supplier<String> mapLeader;
    private final java.util.function.Consumer<Boolean> eventFinished;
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
            movement = new GridMovement(map.collision(), positions);
            movement.setConfig(config);
            for (String id : movement.positions().keySet()) {
                facing.put(id, Direction.DOWN);
            }
            scheduler = new EventScheduler(map, loadId, progress, this);
            routines = new NpcRoutineRuntime(map, catalog);
        }

        /** Reconcile only outside an event, never erase a participating actor mid-scene. */
        void reconcileNpcPresence() {
            if ((map.npcPresence().isEmpty() && map.sceneOnly().isEmpty() && actorIdentities.bindings().isEmpty()) || scheduler.closed()
                || scheduler.active() != null || !scheduler.pending().isEmpty()) {
                return;
            }
            var desired = actorIdentities.activeNpcSpawns(map, progress.flags(), mapLeader.get());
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
                }
            }
        }

        boolean npcPresenceSettled() {
            if (map.npcPresence().isEmpty() && map.sceneOnly().isEmpty() && actorIdentities.bindings().isEmpty()) {
                return true;
            }
            var desired = new HashSet<>(actorIdentities.activeNpcSpawns(map, progress.flags(), mapLeader.get()).keySet());
            desired.add(PLAYER_ID);
            return desired.equals(movement.positions().keySet());
        }

        @Override
        public Map<String, TilePosition> positions() {
            return movement.positions();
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
            var desired = actorIdentities.activeNpcSpawns(map, progress.flags(), mapLeader.get());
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
                if (!map.collision().isWalkable(tile) || movement.occupantAt(tile) != null
                    || action.targets().contains(tile)) {
                    continue;
                }
                var proposed = new HashMap<>(movement.positions());
                proposed.put(id, tile);
                java.util.ArrayDeque<EventDefinition.MoveActor> route;
                try {
                    route = SceneBlocking.plan(map, proposed,
                        new EventDefinition.WalkTo(id, action.targets(), action.speed()));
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
            if (!sceneSpawned.contains(id) || actorIdentities.activeNpcSpawns(map, progress.flags(), mapLeader.get()).containsKey(id)) {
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

        @Override
        public PreparedTransfer prepareTransfer(EventDefinition.TransferMap action) {
            var next = prepare(action.mapId(), action.spawn());
            if (action.nextEvent() != null) {
                next.scheduler.prepareContinuation(action.nextEvent(), action.carryBlackout() || action.carryEnvironment(),
                    action.carryBlackout() ? scheduler.screenView().blackout() : 0,
                    action.carryEnvironment() ? scheduler.environmentCue() : null);
                next.scriptedArrival = action.carryBlackout();
            }
            return () -> publish(this, next);
        }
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
        this.eventFinished = Objects.requireNonNull(eventFinished);
        this.actorIdentities = Objects.requireNonNull(actorIdentities);
        this.mapLeader = Objects.requireNonNull(mapLeader);
        actorIdentities.validateCatalog(catalog);
        this.progress = new GameProgress(beforeFlagCommit);
        this.catalog = Objects.requireNonNull(catalog);
        this.preparationCheck = Objects.requireNonNull(preparationCheck);
        this.resources = Objects.requireNonNull(resources);
        current = prepare(initialMapId, catalog.map(initialMapId).defaultSpawn());
    }

    private Map<String, TilePosition> initialPositionsForLeader(EventMap map, TilePosition spawn) {
        var positions = new HashMap<>(map.initialPositions(spawn, progress.flags()));
        positions.keySet().removeIf(actor -> actorIdentities.representsLeader(actor, mapLeader.get()));
        return positions;
    }

    public boolean canRepresentLeader(String identity) {
        return !actorIdentities.conflicts(identity, current.movement.positions().keySet());
    }

    /** Event-created actors are removed by releaseLocks if the restored leader represents them. */
    public boolean canRepresentLeaderAfterScene(String identity) {
        return current.movement.positions().keySet().stream()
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
                           Set<String> completedPerLoad) {
        public Snapshot {
            EventDefinition.requireId(mapId);
            positions = Map.copyOf(positions);
            facing = Map.copyOf(facing);
            flags = Map.copyOf(flags);
            completedOnce = Set.copyOf(completedOnce);
            completedPerLoad = Set.copyOf(completedPerLoad);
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
        return new Snapshot(map().id(), movement().positions(), current.facing, progress.flags(),
            progress.completedOnce(), current.scheduler.completedPerLoad());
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
        var map = catalog.map(saved.mapId());
        var actors = new HashSet<>(actorIdentities.activeNpcSpawns(map, saved.flags(), mapLeader.get()).keySet());
        actors.add(PLAYER_ID);
        var authoredActors = new HashSet<>(map.npcSpawns().keySet());
        authoredActors.removeAll(map.sceneOnly());
        authoredActors.add(PLAYER_ID);
        var savedActors = saved.positions().keySet();
        // Older format-1 saves contained every static anchor. Accept that exact legacy
        // shape and remove inactive actors; reject unknown/missing active actor IDs.
        if (!savedActors.equals(saved.facing().keySet())
            || actorIdentities.conflicts(mapLeader.get(), savedActors)
            || (!actors.equals(savedActors) && !authoredActors.equals(savedActors))) {
            throw new IllegalArgumentException("Saved actor IDs differ from map presence");
        }
        var flags = new HashSet<String>();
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
        var result = new RuntimeCoordinator(catalog, saved.mapId(), (destination, spawn) -> {}, resources, beforeFlagCommit, actorIdentities, mapLeader, eventFinished);
        result.progress.restore(saved.flags(), saved.completedOnce());
        var positions = new HashMap<>(saved.positions());
        var directions = new HashMap<>(saved.facing());
        if (!actors.equals(savedActors)) {
            // Validate the legacy occupancy before pruning actors no longer present.
            new GridMovement(map.collision(), saved.positions());
            positions.keySet().retainAll(actors);
            directions.keySet().retainAll(actors);
        }
        var restored = result.new MapRuntime(map, positions, result.nextLoadId++);
        restored.facing.putAll(directions);
        restored.scheduler.restorePerLoad(saved.completedPerLoad());
        restored.suppressArrows = true;
        result.current = restored;
        return result;
    }

    private MapRuntime prepare(String mapId, TilePosition spawn) {
        var destination = catalog.map(mapId);
        preparationCheck.check(destination, spawn);
        return new MapRuntime(destination, spawn, nextLoadId++);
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
    public EventDefinition.StartBattle battleRequest() { return current.scheduler.battleRequest(); }
    public void completeBattle(boolean victory) {
        current.scheduler.completeBattle(victory);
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

    private void request(MapRuntime r, String actorId, Direction direction) {
        if (!r.facing.containsKey(actorId) || r.locks.contains(actorId)) {
            return;
        }
        if (r.idle(actorId)) {
            r.facing.put(actorId, direction);
        }
        r.requests.put(actorId, r.movement.move(actorId, direction));
    }

    private void playerInput(MapRuntime r, Direction pressed, Direction held) {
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
            request(r, PLAYER_ID, direction);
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
        boolean wasChoice = r.scheduler.choicePrompt() != null;
        if (input.cancel() && wasChoice) {
            r.scheduler.cancelChoice();
        } else if (input.confirm()) {
            r.scheduler.confirm();
        }
        r.scheduler.drain();
        if (current != r || (r.scheduler.battleRequest() != null || r.scheduler.sessionRequest() != null)) {
            return;
        }
        r.reconcileNpcPresence();
        if (input.interact() && !wasChoice) {
            interact(r);
            r.scheduler.drain();
        }
        if (current != r || (r.scheduler.battleRequest() != null || r.scheduler.sessionRequest() != null)) {
            return;
        }
        r.reconcileNpcPresence();
        playerInput(r, input.pressed(), input.held());
        for (var move : input.npcMoves()) {
            if (!r.routineActor(move.actorId()) || (r.scheduler.active() == null && r.scheduler.pending().isEmpty())) {
                request(r, move.actorId(), move.direction());
            }
        }

        double remaining = seconds;
        while (remaining > 0 && current == r) {
            // Routines use the shared logical timeline and yield to every active/pending scene.
            boolean dailyAllowed = r.scheduler.active() == null && r.scheduler.pending().isEmpty()
                && r.locks.isEmpty() && !r.scheduler.closed();
            if (dailyAllowed) {
                r.routines.startReady(r.movement, r.facing);
            }
            var routineWaiting = dailyAllowed ? r.routines.waiting(r.movement) : List.<String>of();
            double offered = Math.min(Math.min(remaining, r.scheduler.remainingWait()),
                r.routines.remainingWait(routineWaiting));
            var advance = r.movement.advanceToNextCompletion(offered);
            double elapsed = offered - advance.remainingSeconds();
            // Only the wait that existed during this slice receives elapsed time.
            r.scheduler.advanceWait(elapsed);
            r.routines.advanceWait(routineWaiting, elapsed);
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
                if (next != null && !r.suppressArrows && !r.locks.contains(PLAYER_ID)) {
                    request(r, PLAYER_ID, next);
                }
            }
            if (elapsed == 0 && advance.completions().isEmpty()) {
                throw new IllegalStateException("No logical timeline progress");
            }
        }
    }
}


