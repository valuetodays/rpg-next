package com.valuetodays.rpgnext.gdx;

import com.valuetodays.rpgnext.core.battle.BattleEngine;
import com.valuetodays.rpgnext.core.content.GameSession;
import com.valuetodays.rpgnext.core.event.RuntimeCoordinator;

/** Protects only the first authored SAY of the battle's own execution after victory. */
final class BattleReturnInput {
    private RuntimeCoordinator runtime;
    private long loadId;
    private long executionId;
    private boolean ready;

    void acknowledge(GameSession session) {
        clear();
        if (session.battle().result() == BattleEngine.Result.VICTORY) {
            var candidate = session.runtime();
            var execution = candidate.activeEvent();
            if (execution != null) {
                runtime = candidate;
                loadId = candidate.mapLoadId();
                executionId = execution.id();
            }
        }
        session.acknowledgeBattle();
        sameExecution(session);
    }

    boolean filterConfirm(GameSession session, boolean requested) {
        if (!sameExecution(session) || session.mode() != GameSession.Mode.EXPLORING
            || runtime.dialogue() == null) {
            return requested;
        }
        if (!ready) {
            return false;
        }
        if (requested) {
            clear();
        }
        return requested;
    }

    /** Called after the actual render batch, never by elapsed time alone. */
    void rendered(GameSession session, boolean unobscured, boolean confirmKeyActive) {
        if (!sameExecution(session)) {
            return;
        }
        if (session.mode() != GameSession.Mode.EXPLORING || !unobscured || runtime.dialogue() == null) {
            ready = false;
        } else if (!confirmKeyActive) {
            ready = true;
        }
    }

    private boolean sameExecution(GameSession session) {
        if (runtime == null) {
            return false;
        }
        if (session.runtime() != runtime || runtime.mapLoadId() != loadId
            || runtime.activeEvent() == null || runtime.activeEvent().id() != executionId) {
            clear();
            return false;
        }
        return true;
    }

    private void clear() {
        runtime = null;
        loadId = 0;
        executionId = 0;
        ready = false;
    }
}
