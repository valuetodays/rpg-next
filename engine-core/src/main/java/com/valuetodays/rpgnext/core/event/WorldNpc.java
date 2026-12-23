package com.valuetodays.rpgnext.core.event;

import com.valuetodays.rpgnext.core.GridMovement.Direction;
import com.valuetodays.rpgnext.core.TilePosition;
import java.util.Objects;

/** A permanent ordinary NPC may have authored local slots in several maps, but one world position. */
public final class WorldNpc {
    private WorldNpc() {}

    public static void requireIdentity(String identity) {
        if (identity == null || !identity.matches("char_[a-z]+")) {
            throw new IllegalArgumentException("Invalid permanent world NPC identity: " + identity);
        }
    }

    public record Slot(String identity, boolean home) {
        public Slot {
            requireIdentity(identity);
        }
    }

    /** Committed tile and local routine progress. A blocked appearance keeps this state off-grid. */
    public record State(String mapId, TilePosition tile, Direction facing, NpcRoutine.CursorState cursor) {
        public State {
            EventDefinition.requireId(mapId);
            Objects.requireNonNull(tile);
            Objects.requireNonNull(facing);
            Objects.requireNonNull(cursor);
        }
    }
}
