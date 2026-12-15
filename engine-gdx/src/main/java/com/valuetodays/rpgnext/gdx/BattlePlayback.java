package com.valuetodays.rpgnext.gdx;

import com.valuetodays.rpgnext.core.battle.BattleEngine.ActionRecord;
import com.valuetodays.rpgnext.core.battle.BattleEngine.View;
import java.util.List;
import java.util.Objects;

/** Read-only playback of an already resolved round. Time never drives game rules. */
final class BattlePlayback {
    private static final double IMPACT = .32;
    private static final double DURATION = .72;
    private final List<View> initial;
    private final List<ActionRecord> actions;
    private final List<View> finalViews;
    private int index;
    private double elapsed;

    BattlePlayback(List<View> initial, List<ActionRecord> actions, List<View> finalViews) {
        this.initial = List.copyOf(initial);
        this.actions = List.copyOf(actions);
        this.finalViews = List.copyOf(finalViews);
        for (var action : this.actions) {
            if (action.after().size() != this.initial.size()) {
                throw new IllegalArgumentException("Incomplete action snapshot");
            }
        }
    }

    boolean finished() { return index >= actions.size(); }
    int index() { return index; }
    int count() { return actions.size(); }
    ActionRecord active() { return finished() ? null : actions.get(index); }
    double progress() { return finished() ? 1 : elapsed / DURATION; }
    boolean impacted() { return !finished() && elapsed >= IMPACT; }

    List<View> beforeImpact() {
        return index == 0 ? initial : actions.get(index - 1).after();
    }

    List<View> visible() {
        if (finished()) {
            return finalViews;
        }
        return impacted() ? active().after() : beforeImpact();
    }

    int hpDelta(String id) {
        if (!impacted()) {
            return 0;
        }
        return hp(active().after(), id) - hp(beforeImpact(), id);
    }

    int mpDelta(String id) {
        if (!impacted()) {
            return 0;
        }
        return mp(active().after(), id) - mp(beforeImpact(), id);
    }

    private static View find(List<View> views, String id) {
        return views.stream().filter(v -> Objects.equals(v.definition().id(), id)).findFirst().orElseThrow();
    }

    private static int hp(List<View> views, String id) { return find(views, id).hp(); }
    private static int mp(List<View> views, String id) { return find(views, id).mp(); }

    List<ActionRecord> advance(double seconds) {
        if (!Double.isFinite(seconds) || seconds < 0) {
            throw new IllegalArgumentException("Invalid playback delta");
        }
        int previousImpacts = index + (impacted() ? 1 : 0);
        double remaining = seconds;
        while (!finished() && remaining > 0) {
            double needed = DURATION - elapsed;
            if (remaining + 1e-9 >= needed) {
                remaining = Math.max(0, remaining - needed);
                index++;
                elapsed = 0;
            } else {
                elapsed += remaining;
                remaining = 0;
            }
        }
        int currentImpacts = index + (impacted() ? 1 : 0);
        return actions.subList(previousImpacts, currentImpacts);
    }

    void skip() {
        index = actions.size();
        elapsed = 0;
    }
}
