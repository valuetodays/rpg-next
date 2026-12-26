package com.valuetodays.rpgnext.gdx;

import com.badlogic.gdx.Input.Keys;
import com.valuetodays.rpgnext.core.MovementConfig;
import com.valuetodays.rpgnext.core.event.RuntimeCoordinator;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class DebugWalkLauncherTest {
    @Test
    void onlyLeftShiftRequestsDoubleNormalPace() {
        assertNull(DebugWalkLauncher.timing(key -> false));
        assertNull(DebugWalkLauncher.timing(key -> key == Keys.SHIFT_RIGHT));
        var pace = DebugWalkLauncher.timing(key -> key == Keys.SHIFT_LEFT);
        assertEquals(MovementConfig.NORMAL.secondsPerTile() / 2, pace.secondsPerTile());
        assertNull(RuntimeCoordinator.Input.NONE.manualStepTiming());
    }

    @Test
    void debugRoomStillRejectsOverridesAndWalkLauncherRejectsExtraArguments() {
        assertThrows(IllegalArgumentException.class, () -> DebugRoomLauncher.main(new String[]{"pack"}));
        assertThrows(IllegalArgumentException.class,
            () -> DebugWalkLauncher.main(new String[]{"pack", "save-directory"}));
    }
}
