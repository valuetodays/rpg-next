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
                        List<MoveInput> npcMoves) {
        public static final Input NONE = new Input(null, null, false, false, List.of());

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
    private final GameProgress progress = new GameProgress();
    private final PreparationCheck preparationCheck;
    private long nextLoadId = 1;
    private MapRuntime current;
    private MovementConfig config = MovementConfig.NORMAL;
    private List<EventScheduler.Trace> previousHistory = List.of();

    private final class MapRuntime implements EventContext {
        final EventMap map;
        final long loadId;
        final GridMovement movement;
        final EventScheduler scheduler;
        final Map<String, Direction> facing = new HashMap<>();
        final Map<String, Attempt> requests = new HashMap<>();
        final Map<String, Attempt> completions = new HashMap<>();
        final Set<String> locks = new HashSet<>();
        Direction buffered;
        boolean suppressArrows;

        MapRuntime(EventMap map, TilePosition spawn, long loadId) {
            this(map, map.initialPositions(spawn), loadId);
        }

        MapRuntime(EventMap map, Map<String, TilePosition> positions, long loadId) {
            this.map = map;
            this.loadId = loadId;
            movement = new GridMovement(map.collision(), positions);
            movement.setConfig(config);
            for (String id : movement.positions().keySet()) {
                facing.put(id, Direction.DOWN);
            }
            scheduler = new EventScheduler(map, loadId, progress, this);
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
        public void releaseLocks(Set<String> actorIds) {
            locks.removeAll(actorIds);
        }

        @Override
        public PreparedTransfer prepareTransfer(EventDefinition.TransferMap action) {
            var next = prepare(action.mapId(), action.spawn());
            return () -> publish(this, next);
        }
    }

    public RuntimeCoordinator(EventCatalog catalog, String initialMapId) {
        this(catalog, initialMapId, (destination, spawn) -> {});
    }

    public RuntimeCoordinator(EventCatalog catalog, String initialMapId, PreparationCheck preparationCheck) {
        this.catalog = Objects.requireNonNull(catalog);
        this.preparationCheck = Objects.requireNonNull(preparationCheck);
        current = prepare(initialMapId, catalog.map(initialMapId).defaultSpawn());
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
        var map = catalog.map(saved.mapId());
        var actors = new HashSet<>(map.npcSpawns().keySet());
        actors.add(PLAYER_ID);
        if (!actors.equals(saved.positions().keySet()) || !actors.equals(saved.facing().keySet())) {
            throw new IllegalArgumentException("Saved actor IDs differ from map definition");
        }
        var flags = new HashSet<String>();
        var once = new HashSet<GameProgress.EventKey>();
        var perLoad = new HashSet<String>();
        for (var definition : catalog.maps().values()) {
            for (var event : definition.events()) {
                for (var action : event.actions()) {
                    if (action instanceof EventDefinition.SetFlag flag) {
                        flags.add(flag.flagId());
                    }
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
        var result = new RuntimeCoordinator(catalog, saved.mapId());
        var restored = result.new MapRuntime(map, saved.positions(), result.nextLoadId++);
        restored.facing.putAll(saved.facing());
        restored.scheduler.restorePerLoad(saved.completedPerLoad());
        result.progress.restore(saved.flags(), saved.completedOnce());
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
    public EventDefinition.Say dialogue() { return current.scheduler.dialogue(); }
    public EventDefinition.StartBattle battleRequest() { return current.scheduler.battleRequest(); }
    public void completeBattle(boolean victory) { current.scheduler.completeBattle(victory); }
    public EventDefinition.Action sessionRequest() { return current.scheduler.sessionRequest(); }
    public void completeSessionAction(boolean success) { current.scheduler.completeSessionAction(success); }
    public List<EventScheduler.ExecutionView> pendingEvents() { return current.scheduler.pending(); }
    public List<EventScheduler.Trace> history() { return current.scheduler.history(); }
    public List<EventScheduler.Trace> previousHistory() { return previousHistory; }
    public Set<String> completedPerLoad() { return current.scheduler.completedPerLoad(); }
    public Direction facing(String actorId) { return current.facing.get(actorId); }
    public Direction buffered() { return current.buffered; }
    public boolean locked(String actorId) { return current.locks.contains(actorId); }
    public boolean suppressingArrows() { return current.suppressArrows; }
    public Attempt lastRequest(String actorId) { return current.requests.get(actorId); }
    public Attempt lastCompletion(String actorId) { return current.completions.get(actorId); }

    public void setConfig(MovementConfig config) {
        this.config = Objects.requireNonNull(config);
        current.movement.setConfig(config);
    }

    /** Diagnostic replacement is not a gameplay transfer. Prepare before cancelling old work. */
    public void resetMap(String mapId, TilePosition spawn) {
        var old = current;
        var next = prepare(mapId, spawn);
        old.scheduler.close("diagnostic reset");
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
        r.scheduler.admit(new TriggerFact.Interaction(r.loadId, PLAYER_ID, tile, target,
            r.movement.occupantAt(target)));
    }

    /** All controls are sampled at the start of an update, not generated per sub-slice. */
    public void advanceFrame(double seconds, Input input) {
        if (!Double.isFinite(seconds) || seconds < 0) {
            throw new IllegalArgumentException("Invalid elapsed time");
        }
        Objects.requireNonNull(input);
        var r = current;
        if ((r.scheduler.battleRequest() != null || r.scheduler.sessionRequest() != null) || r.scheduler.closed()) {
            return;
        }
        // Observe a real all-up sample before accepting any future press.
        if (r.suppressArrows && !r.locks.contains(PLAYER_ID)
            && input.held() == null && input.pressed() == null) {
            r.suppressArrows = false;
        }

        // A confirmation edge applies only to the action already waiting at sampling.
        if (input.confirm()) {
            r.scheduler.confirm();
        }
        r.scheduler.drain();
        if (current != r || (r.scheduler.battleRequest() != null || r.scheduler.sessionRequest() != null)) {
            return;
        }
        if (input.interact()) {
            interact(r);
            r.scheduler.drain();
        }
        if (current != r || (r.scheduler.battleRequest() != null || r.scheduler.sessionRequest() != null)) {
            return;
        }
        playerInput(r, input.pressed(), input.held());
        for (var move : input.npcMoves()) {
            request(r, move.actorId(), move.direction());
        }

        double remaining = seconds;
        while (remaining > 0 && current == r) {
            double offered = Math.min(remaining, r.scheduler.remainingWait());
            var advance = r.movement.advanceToNextCompletion(offered);
            double elapsed = offered - advance.remainingSeconds();
            // Only the wait that existed during this slice receives elapsed time.
            r.scheduler.advanceWait(elapsed);
            remaining -= elapsed;
            boolean playerArrived = false;
            for (var completion : advance.completions()) {
                r.completions.put(completion.entityId(), completion);
                r.scheduler.admit(new TriggerFact.Step(r.loadId, completion.entityId(),
                    completion.from(), completion.target()));
                if (PLAYER_ID.equals(completion.entityId())) {
                    playerArrived = true;
                }
            }
            // All same-boundary arrivals are already committed; admit the whole batch first.
            r.scheduler.drain();
            if (current != r || (r.scheduler.battleRequest() != null || r.scheduler.sessionRequest() != null)) {
                return;
            }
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
