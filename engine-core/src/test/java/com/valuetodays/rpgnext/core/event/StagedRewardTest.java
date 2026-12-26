package com.valuetodays.rpgnext.core.event;

import com.valuetodays.rpgnext.core.TilePosition;
import com.valuetodays.rpgnext.core.event.EventDefinition.*;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class StagedRewardTest {
    private void scene(MoneyChange change, Repeat repeat) {
        new EventDefinition("reward", List.of(new ActorInteraction("guide")), List.of(),
            List.of(new WalkTo("guide", List.of(new TilePosition(2, 1)), 1), change),
            Eligibility.PLAYER, repeat, 1, LockScope.ALL);
    }

    @Test void movementBeforePaymentRequiresGuardedOneTimeGain() {
        var guard = new CommitFlags(Map.of("paid", false), Map.of("paid", true));
        var reward = new MoneyChange(true, 1, guard);
        scene(reward, Repeat.ONCE);
        assertThrows(IllegalArgumentException.class, () -> scene(reward, Repeat.REPEATABLE));
        assertThrows(IllegalArgumentException.class, () -> scene(new MoneyChange(false, 1, guard), Repeat.ONCE));
        assertThrows(IllegalArgumentException.class, () -> scene(new MoneyChange(true, 1, null), Repeat.ONCE));
    }
}
