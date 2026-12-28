package com.valuetodays.rpgnext.core.event;

import com.valuetodays.rpgnext.core.TilePosition;
import java.util.Map;
import java.util.Set;

/** Narrow runtime port. No dependency on movement implementation or presentation. */
public interface EventContext {
    Map<String, TilePosition> positions();
    boolean idle(String actorId);

    /** Additional effective terrain constraint; static geometry is checked by the planner. */
    default boolean terrainAllows(TilePosition tile) { return true; }

    /** An admitted event freezes new routine work and settles every accepted routine step. */
    default boolean routineStepsSettled() { return true; }

    /** A mobile ordinary actor needs a stable interaction boundary even for lock-scope NONE. */
    default boolean routineActor(String actorId) { return false; }

    /** Read-only session snapshot; standalone map runtimes have no wallet or bag. */
    default EventMatcher.Resources resources() { return null; }

    /** Revalidate original tile, facing, and original actor target if present.
     * Ignore the execution's own movement lock when checking interaction validity. */
    boolean interactionValid(TriggerFact.Interaction interaction);

    /** Called once on acquisition, including for immediately completed events. */
    void acquireLocks(Set<String> actorIds);
    void releaseLocks(Set<String> actorIds);

    /** Terminal event notification before temporary actors and locks are released. */
    default void eventFinished(boolean completed) {}

    /** Logical, non-blocking presentation notification; headless contexts may ignore it. */
    default void playSound(EventDefinition.PlaySound action) {}

    /** Preflight and commit a map-local obstacle state at the settled, locked boundary. */
    default String setObstacle(EventDefinition.SetObstacle action) {
        throw new UnsupportedOperationException("Dynamic obstacle change unavailable");
    }

    /** Scene actions use the same movement and occupancy as ordinary exploration. */
    default void faceActor(EventDefinition.FaceActor action) {
        throw new UnsupportedOperationException("Scene facing unavailable");
    }

    default void startSceneStep(EventDefinition.MoveActor action) {
        throw new UnsupportedOperationException("Scene movement unavailable");
    }

    /** Spawn an absent authored actor and acquire its scene lock atomically. */
    default void spawnSceneActor(EventDefinition.SpawnActor action) {
        throw new UnsupportedOperationException("Scene spawn unavailable");
    }

    /** Atomically stage a companion and return its preflighted, nonempty ordinary movement route. */
    default java.util.ArrayDeque<EventDefinition.MoveActor> enterCompanion(EventDefinition.EnterCompanion action) {
        throw new UnsupportedOperationException("Companion entrance unavailable");
    }

    default void despawnSceneActor(EventDefinition.DespawnActor action) {
        throw new UnsupportedOperationException("Scene despawn unavailable");
    }

    /** Cross one permanent NPC; returns the affected local slot for scene lock/camera bookkeeping. */
    default String crossNpc(EventDefinition.CrossNpc action) {
        throw new UnsupportedOperationException("NPC crossing unavailable");
    }

    /** Preflight the entire opt-in scene tail before publishing crossing/flags. */
    default String crossNpc(EventDefinition.CrossNpc action, java.util.List<EventDefinition.Action> tail) {
        if (action.sceneTail()) {
            throw new UnsupportedOperationException("Guarded NPC scene tail unavailable");
        }
        return crossNpc(action);
    }

    /** Prepare and validate without mutating the active map; failures throw RuntimeException.
     * A successful preparation returns a non-failing commit operation. */
    PreparedTransfer prepareTransfer(EventDefinition.TransferMap action);

    @FunctionalInterface
    interface PreparedTransfer {
        /** Only publish already prepared state; no fallible work here. */
        void commit();
    }
}

