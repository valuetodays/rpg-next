package com.valuetodays.rpgnext.gdx;

import com.valuetodays.rpgnext.core.battle.BattleEngine.ActionRecord;
import com.valuetodays.rpgnext.core.battle.BattleEngine.View;
import java.util.List;
import java.util.Objects;

/** Read-only playback of an already resolved round. Time never drives game rules. */
final class BattlePlayback {
    enum Phase { WINDUP, TRAVEL, RECOVERY, FINISHED }
    private static final double EPSILON = 1e-9;
    private final BattlePresentationPlan plan;
    private final List<View> initial;
    private final List<ActionRecord> actions;
    private final List<View> finalViews;
    private int index;
    private double elapsed;

    BattlePlayback(List<View> initial, List<ActionRecord> actions, List<View> finalViews) {
        this(initial, actions, finalViews, BattlePresentationPlan.DEFAULT);
    }

    BattlePlayback(List<View> initial, List<ActionRecord> actions, List<View> finalViews,
                   BattlePresentationPlan plan) {
        this.plan = Objects.requireNonNull(plan);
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
    BattlePresentationPlan.Profile profile() {
        if (finished()) {
            throw new IllegalStateException("No active playback");
        }
        return plan.profile(active());
    }
    double actionElapsed() { return finished() ? 0 : elapsed; }
    double recoveryElapsed() { return impacted() ? Math.max(0, elapsed - profile().impact()) : 0; }
    double progress() { return finished() ? 1 : Math.min(1, elapsed / profile().duration()); }
    boolean impacted() { return !finished() && elapsed + EPSILON >= profile().impact(); }

    Phase phase() {
        if (finished()) {
            return Phase.FINISHED;
        }
        if (impacted()) {
            return Phase.RECOVERY;
        }
        return elapsed + EPSILON < profile().windup() ? Phase.WINDUP : Phase.TRAVEL;
    }

    double phaseProgress() {
        if (finished()) {
            return 1;
        }
        var p = profile();
        double fraction = switch (phase()) {
            case WINDUP -> elapsed / p.windup();
            case TRAVEL -> (elapsed - p.windup()) / (p.impact() - p.windup());
            case RECOVERY -> (elapsed - p.impact()) / (p.duration() - p.impact());
            case FINISHED -> 1;
        };
        return Math.max(0, Math.min(1, fraction));
    }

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
            double needed = profile().duration() - elapsed;
            if (remaining + EPSILON >= needed) {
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
