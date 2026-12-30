package com.valuetodays.rpgnext.core.battle;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Test-only phase decisions at action boundaries, without mutating the live combat engine. */
final class PhaseProbe {
    enum Operation { START, CLEAR, ADD, REPLACE }
    enum State { ACTIVE, WAITING, WON, LOST, ESCAPED, SETTLED }
    enum Cleanse { KEEP, TEMPORARY, ALL }
    record Carry(int hp, int mp, Set<BattleEngine.Status> statuses, Map<BattleEngine.Status, Long> statusExpiry,
                 Map<String, BattleEngine.Modifier> modifiers) {}
    record Recovery(int hp, int mp, Cleanse cleanse) {
        Recovery {
            if (hp < 0 || mp < 0) {
                throw new IllegalArgumentException("Negative recovery");
            }
        }

        Carry apply(BattleEngine.View member) {
            var definition = member.definition();
            var statuses = switch (cleanse) {
                case KEEP -> member.statuses();
                case TEMPORARY -> member.statuses().contains(BattleEngine.Status.POISON)
                    ? Set.of(BattleEngine.Status.POISON) : Set.<BattleEngine.Status>of();
                case ALL -> Set.<BattleEngine.Status>of();
            };
            boolean keep = cleanse == Cleanse.KEEP;
            int nextHp = member.hp() == 0 ? 0 : (int) Math.min(definition.maxHp(), (long) member.hp() + hp);
            int nextMp = member.hp() == 0 ? member.mp() : (int) Math.min(definition.maxMp(), (long) member.mp() + mp);
            return new Carry(nextHp, nextMp, statuses,
                keep ? member.statusExpiry() : Map.of(), keep ? member.modifiers() : Map.of());
        }
    }
    record Step(String id, Operation operation, String target, int percent, String enemy, Recovery recovery) {}
    record Health(int hp, int max) {
        Health {
            if (max <= 0 || hp < 0 || hp > max) {
                throw new IllegalArgumentException("Invalid HP");
            }
        }
    }

    private final List<Step> steps;
    private Set<String> enemies;
    private Set<String> pending;
    private State state = State.ACTIVE;
    private int index;

    PhaseProbe(String source, String data, Set<String> catalogue) {
        var parsed = new ArrayList<Step>();
        var ids = new HashSet<String>();
        var possible = new HashSet<String>();
        for (String line : data.lines().toList()) {
            String location = source + ":" + (parsed.size() + 1) + " [" + line + "]";
            String[] fields = line.strip().split("\\s+");
            if (fields.length != 8 || !ids.add(fields[0])) {
                throw new IllegalArgumentException(location + " fields or duplicate phase");
            }
            Step step;
            try {
                step = new Step(fields[0], Operation.valueOf(fields[1]), fields[2],
                    Integer.parseInt(fields[3]), fields[4], new Recovery(Integer.parseInt(fields[5]),
                        Integer.parseInt(fields[6]), Cleanse.valueOf(fields[7])));
            } catch (IllegalArgumentException invalid) {
                throw new IllegalArgumentException(location + " operation, percent or recovery", invalid);
            }
            if (parsed.isEmpty() != (step.operation() == Operation.START)) {
                throw new IllegalArgumentException(location + " START must be first and unique");
            }
            if (parsed.isEmpty() && !step.recovery().equals(new Recovery(0, 0, Cleanse.KEEP))) {
                throw new IllegalArgumentException(location + " initial recovery");
            }
            switch (step.operation()) {
                case START, CLEAR -> {
                    if (!step.target().equals("-") || step.percent() != 0) {
                        throw new IllegalArgumentException(location + " unexpected target or percent");
                    }
                    possible.clear();
                }
                case ADD, REPLACE -> {
                    if (!possible.contains(step.target()) || step.percent() < 1 || step.percent() > 99) {
                        throw new IllegalArgumentException(location + " target or percent");
                    }
                    if (step.operation() == Operation.REPLACE) {
                        possible.clear();
                    }
                }
            }
            if (!catalogue.contains(step.enemy()) || !possible.add(step.enemy())) {
                throw new IllegalArgumentException(location + " unknown or duplicate enemy");
            }
            parsed.add(step);
        }
        if (parsed.isEmpty()) {
            throw new IllegalArgumentException(source + " empty chain");
        }
        steps = List.copyOf(parsed);
        enemies = Set.of(steps.getFirst().enemy());
    }

    Recovery recovery() { return steps.get(index).recovery(); }
    State state() { return state; }
    String phase() { return steps.get(index).id(); }
    Set<String> enemies() { return enemies; }

    State observe(boolean partyAlive, boolean escaped, Map<String, Health> snapshot) {
        require(State.ACTIVE);
        if (!snapshot.keySet().equals(enemies)) {
            throw new IllegalArgumentException(phase() + " unexpected lineup");
        }
        if (escaped || !partyAlive) {
            state = escaped ? State.ESCAPED : State.LOST;
            return state;
        }
        var living = new HashSet<String>();
        snapshot.forEach((id, health) -> {
            if (health.hp() > 0) {
                living.add(id);
            }
        });
        if (index + 1 == steps.size()) {
            if (living.isEmpty()) {
                state = State.WON;
            }
            return state;
        }
        Step next = steps.get(index + 1);
        if (next.operation() == Operation.CLEAR) {
            if (!living.isEmpty()) {
                return state;
            }
        } else {
            Health target = snapshot.get(next.target());
            // A previously declared target removed by ADD was already defeated.
            if (target != null && 100L * target.hp() > (long) next.percent() * target.max()) {
                return state;
            }
        }
        if (next.operation() != Operation.ADD) {
            living.clear();
        }
        living.add(next.enemy());
        pending = Set.copyOf(living);
        state = State.WAITING;
        return state;
    }

    void confirm(String expectedPhase) {
        require(State.WAITING);
        if (!phase().equals(expectedPhase)) {
            throw new IllegalStateException("Stale phase " + expectedPhase);
        }
        enemies = pending;
        pending = null;
        index++;
        state = State.ACTIVE;
    }

    void settle() {
        require(State.WON);
        state = State.SETTLED;
    }

    private void require(State expected) {
        if (state != expected) {
            throw new IllegalStateException(phase() + " " + state);
        }
    }
}
