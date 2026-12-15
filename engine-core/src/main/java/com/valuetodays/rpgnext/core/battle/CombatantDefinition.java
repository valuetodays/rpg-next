package com.valuetodays.rpgnext.core.battle;

import java.util.Objects;

/** Effective battle statistics supplied by the future character/equipment system. */
public record CombatantDefinition(String id, String name, Side side, boolean playerControlled,
                                  int maxHp, int maxMp, int attack, int defense, int speed) {
    public enum Side { PARTY, ENEMY }

    public CombatantDefinition {
        if (id == null || id.isBlank() || name == null || name.isBlank()) {
            throw new IllegalArgumentException("Combatant identity is required");
        }
        Objects.requireNonNull(side);
        if (side == Side.ENEMY && playerControlled) {
            throw new IllegalArgumentException("Enemy cannot be player-controlled");
        }
        if (maxHp <= 0 || maxMp < 0 || attack < 0 || defense < 0 || speed < 0) {
            throw new IllegalArgumentException("Invalid battle statistics: " + id);
        }
    }
}
