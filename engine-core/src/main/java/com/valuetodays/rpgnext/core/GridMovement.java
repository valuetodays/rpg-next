package com.valuetodays.rpgnext.core;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;
import java.util.function.Predicate;

/** Shared cardinal grid movement, independent of input and rendering. */
public final class GridMovement {
    public enum Direction {
        LEFT(-1, 0), RIGHT(1, 0), UP(0, 1), DOWN(0, -1);

        private final int dx;
        private final int dy;

        Direction(int dx, int dy) {
            this.dx = dx;
            this.dy = dy;
        }
    }

    public record Attempt(String entityId, Direction direction, TilePosition from,
                          TilePosition target, MovementResult result, String blockingEntity) {}

    /** All simultaneous arrivals, and time left for the caller to start another step. */
    public record Advance(List<Attempt> completions, double remainingSeconds) {
        public Advance {
            completions = List.copyOf(completions);
        }
    }

    public enum ObstacleChangeStatus {
        PREPARED, UNCHANGED, OCCUPIED, RESERVED
    }

    /** Pure preflight; only PREPARED authorizes the caller to publish the flag synchronously. */
    public record ObstacleChange(ObstacleChangeStatus status, String flag, boolean value,
                                 TilePosition blockingTile, String blockingEntity) {}

    private final CollisionMap collision;
    private final DynamicObstacles obstacles;
    private final Predicate<String> flags;
    private final EntityOccupancy occupancy;
    private final Map<String, MovementProcess> processes = new TreeMap<>();
    private MovementConfig config = MovementConfig.NORMAL;

    public GridMovement(CollisionMap collision, Map<String, TilePosition> initial) {
        this(new DynamicObstacles(collision, List.of()), initial, ignored -> false);
    }

    /**
     * The flag reader must reflect current state on the movement owner thread.
     * All later obstacle flag writes must use the preflight below on that same thread.
     */
    public GridMovement(DynamicObstacles obstacles, Map<String, TilePosition> initial,
                        Predicate<String> flags) {
        this.obstacles = Objects.requireNonNull(obstacles);
        this.collision = obstacles.collision();
        this.flags = Objects.requireNonNull(flags);
        occupancy = new EntityOccupancy(collision, initial);
        for (var entry : initial.entrySet()) {
            if (obstacles.isBlocked(entry.getValue(), flags)) {
                throw new IllegalArgumentException("Initial occupant on dynamic obstacle: " + entry.getKey());
            }
        }
    }

    /** Effective terrain only; entity occupancy and reservations are queried separately. */
    public boolean isWalkable(TilePosition tile) {
        return collision.isWalkable(tile) && !obstacles.isBlocked(tile, flags);
    }

    public boolean obstacleBlocked(String id) {
        return obstacles.group(id).blocked(flags);
    }

    /**
     * Does not mutate flags, actors or reservations. A PREPARED result must be committed
     * immediately on the owner thread, before any other movement or flag operation.
     */
    public ObstacleChange prepareObstacleChange(String id, boolean blocked) {
        var group = obstacles.group(id);
        boolean value = blocked == group.blockedWhen();
        if (group.blocked(flags) == blocked) {
            return new ObstacleChange(ObstacleChangeStatus.UNCHANGED, group.flag(), value, null, null);
        }
        if (blocked) {
            for (var tile : group.tiles()) {
                String occupant = occupancy.occupantAt(tile);
                if (occupant != null) {
                    return new ObstacleChange(ObstacleChangeStatus.OCCUPIED, group.flag(), value, tile, occupant);
                }
                String reserved = occupancy.reservedBy(tile);
                if (reserved != null) {
                    return new ObstacleChange(ObstacleChangeStatus.RESERVED, group.flag(), value, tile, reserved);
                }
            }
        }
        return new ObstacleChange(ObstacleChangeStatus.PREPARED, group.flag(), value, null, null);
    }

    public void setConfig(MovementConfig config) {
        this.config = Objects.requireNonNull(config);
    }

    public MovementConfig config() {
        return config;
    }

    /** Runtime lifecycle operation. False means the authored anchor is blocked, occupied or reserved. */
    public boolean tryAddIdleActor(String id, TilePosition tile) {
        if (id == null || id.isBlank() || tile == null || !collision.isWalkable(tile)) {
            throw new IllegalArgumentException("Invalid actor anchor: " + id);
        }
        if (obstacles.isBlocked(tile, flags)) {
            if (occupancy.hasActor(id)) {
                throw new IllegalArgumentException("Duplicate occupant: " + id);
            }
            return false;
        }
        return occupancy.add(id, tile);
    }

    /** Runtime lifecycle operation; existing movement must finish first. */
    public void removeIdleActor(String id) {
        if (processes.containsKey(id)) {
            throw new IllegalStateException("Cannot remove a moving actor: " + id);
        }
        occupancy.removeIdle(id);
    }

    public TilePosition position(String id) {
        return occupancy.position(id);
    }

    public String occupantAt(TilePosition tile) {
        return occupancy.occupantAt(tile);
    }

    public String reservedBy(TilePosition tile) {
        return occupancy.reservedBy(tile);
    }

    public Map<TilePosition, String> reservations() {
        return occupancy.reservations();
    }

    public Map<String, TilePosition> positions() {
        return occupancy.snapshot();
    }

    public MovementProcess process(String id) {
        position(id);
        return processes.get(id);
    }

    public MovementState state(String id) {
        return process(id) == null ? MovementState.IDLE : MovementState.MOVING;
    }

    public GroundAnchor renderAnchor(String id) {
        var process = process(id);
        if (process != null) {
            return process.anchor(collision.grid());
        }
        var tile = position(id);
        return GroundAnchor.atTile(collision.grid(), tile.x(), tile.y());
    }

    public Attempt move(String id, Direction direction) {
        return move(id, direction, config);
    }

    /** A duration override belongs only to this reservation. */
    public Attempt move(String id, Direction direction, MovementConfig timing) {
        Objects.requireNonNull(timing);
        Objects.requireNonNull(direction);
        var from = position(id);
        var target = new TilePosition(from.x() + direction.dx, from.y() + direction.dy);
        if (processes.containsKey(id)) {
            return new Attempt(id, direction, from, target, MovementResult.ALREADY_MOVING, null);
        }
        MovementResult result;
        String blocker = null;
        if (!collision.grid().contains(target.x(), target.y())) {
            result = MovementResult.OUT_OF_BOUNDS;
        } else if (!collision.isWalkable(target)) {
            result = MovementResult.STATIC_BLOCKED;
        } else if (obstacles.isBlocked(target, flags)) {
            result = MovementResult.DYNAMIC_BLOCKED;
        } else if ((blocker = occupancy.occupantAt(target)) != null) {
            result = MovementResult.ENTITY_BLOCKED;
        } else if ((blocker = occupancy.reservedBy(target)) != null) {
            result = MovementResult.RESERVED_BLOCKED;
        } else {
            occupancy.reserve(id, target);
            processes.put(id, new MovementProcess(from, target, direction, 0, timing.secondsPerTile()));
            result = MovementResult.ACCEPTED;
        }
        return new Attempt(id, direction, from, target, result, blocker);
    }

    /**
     * Advance every active actor by the same time slice, stopping at the first arrival.
     * The caller must consume remainingSeconds after handling arrivals/new requests.
     * If nobody is moving, the whole supplied interval is consumed.
     */
    public Advance advanceToNextCompletion(double seconds) {
        if (!Double.isFinite(seconds) || seconds < 0) {
            throw new IllegalArgumentException("Invalid elapsed time");
        }
        if (processes.isEmpty() || seconds == 0) {
            return new Advance(List.of(), 0);
        }
        double slice = seconds;
        for (var process : processes.values()) {
            slice = Math.min(slice, process.durationSeconds() - process.elapsedSeconds());
        }
        var completions = new ArrayList<Attempt>();
        var iterator = processes.entrySet().iterator();
        while (iterator.hasNext()) {
            var entry = iterator.next();
            String id = entry.getKey();
            var p = entry.getValue();
            double remaining = p.durationSeconds() - p.elapsedSeconds();
            // Only absorb floating-point roundoff, never a meaningful fraction of a frame.
            if (remaining - slice <= Math.ulp(p.durationSeconds()) * 8) {
                occupancy.complete(id, p.target());
                iterator.remove();
                completions.add(new Attempt(id, p.direction(), p.from(), p.target(),
                    MovementResult.SUCCESS, null));
            } else {
                entry.setValue(new MovementProcess(p.from(), p.target(), p.direction(),
                    p.elapsedSeconds() + slice, p.durationSeconds()));
            }
        }
        return new Advance(completions, seconds - slice);
    }
}
