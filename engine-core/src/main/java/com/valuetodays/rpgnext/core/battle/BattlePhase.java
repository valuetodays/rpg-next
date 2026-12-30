package com.valuetodays.rpgnext.core.battle;

import com.valuetodays.rpgnext.core.battle.BattleEngine.Entry;
import com.valuetodays.rpgnext.core.battle.CombatantDefinition.Side;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;

/** One optional successor to the opening lineup. No event or reward ownership. */
public record BattlePhase(String id, Trigger trigger, String target, int percent,
                          List<Entry> enemies, int restoreHp, int restoreMp, Cleanse cleanse, String message) {
    public BattlePhase(String id, Trigger trigger, String target, int percent, List<Entry> enemies,
                       int restoreHp, int restoreMp, Cleanse cleanse) {
        this(id, trigger, target, percent, enemies, restoreHp, restoreMp, cleanse, null);
    }

    public enum Trigger { CLEAR, ADD, REPLACE }
    public enum Cleanse { KEEP, TEMPORARY, ALL }

    public BattlePhase {
        if (message != null && (message.isBlank() || message.length() > 28
            || message.chars().anyMatch(c -> Character.isISOControl(c) || Character.isSurrogate((char) c)))) {
            throw new IllegalArgumentException(id + ": expected a short, single-line phase message");
        }
        Objects.requireNonNull(trigger);
        Objects.requireNonNull(cleanse);
        enemies = List.copyOf(enemies);
        if (id == null || id.isBlank() || enemies.isEmpty()) {
            throw new IllegalArgumentException("Invalid phase or empty enemies: " + id);
        }
        if (restoreHp < 0 || restoreMp < 0) {
            String field = restoreHp < 0 ? "restoreHp" : "restoreMp";
            throw new IllegalArgumentException(id + ": " + field + " must be nonnegative");
        }
        if (trigger == Trigger.CLEAR) {
            if (target != null || percent != 0) {
                throw new IllegalArgumentException(id + ": CLEAR takes no HP condition");
            }
        } else if (target == null || target.isBlank() || percent < 1 || percent > 99) {
            throw new IllegalArgumentException(id + ": invalid HP condition (target required, percent must be 1..99)");
        }
        for (var entry : enemies) {
            if (entry.definition().side() != Side.ENEMY || entry.hp() == 0) {
                throw new IllegalArgumentException(id + ": expected living enemy " + entry.definition().id());
            }
        }
    }

    public static void validate(List<Entry> initial, List<BattlePhase> phases) {
        var party = new HashSet<String>();
        var possible = new HashMap<String, String>();
        var removedBy = new HashMap<String, String>();
        for (var entry : initial) {
            if (entry.definition().side() == Side.PARTY) {
                party.add(entry.definition().id());
            } else if (entry.hp() > 0) {
                String id = entry.definition().id();
                possible.put(id, "enemy." + id + ".id");
            }
        }
        var ids = new HashSet<String>();
        for (var phase : phases) {
            if (!ids.add(phase.id())) {
                throw new IllegalArgumentException("Repeated phase: " + phase.id());
            }
            String path = "phase." + phase.id() + ".";
            if (phase.trigger() != Trigger.CLEAR && !possible.containsKey(phase.target())) {
                String reason = removedBy.getOrDefault(phase.target(), "not introduced before this phase");
                throw new IllegalArgumentException(path + "target: " + phase.id() + ": unknown threshold target "
                    + phase.target() + " (" + reason + ")");
            }
            if (phase.trigger() != Trigger.ADD) {
                String reason = "removed by " + phase.trigger() + " phase " + phase.id();
                for (String id : possible.keySet()) {
                    removedBy.put(id, reason);
                }
                possible.clear();
            }
            for (var entry : phase.enemies()) {
                String enemy = entry.definition().id();
                String location = path + "enemy." + enemy + ".id";
                String previous = party.contains(enemy) ? "party member " + enemy : possible.putIfAbsent(enemy, location);
                if (previous != null) {
                    throw new IllegalArgumentException(location + ": combatant collision " + enemy
                        + " (conflicts with " + previous + ")");
                }
            }
        }
    }
}
