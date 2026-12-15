package com.valuetodays.rpgnext.core.battle;

/** Minimal single-target skill; power is a fixed addition to effective attack or healing. */
public record SkillDefinition(String id, String name, int mpCost, Effect effect, int power) {
    public enum Effect { DAMAGE, HEAL, POISON, SLEEP, SEAL, CONFUSE }

    public SkillDefinition {
        if (id == null || id.isBlank() || name == null || name.isBlank()
            || effect == null || mpCost < 0 || power < 0) {
            throw new IllegalArgumentException("Invalid skill");
        }
        if (effect != Effect.DAMAGE && effect != Effect.HEAL && power != 0) {
            throw new IllegalArgumentException("Status skill has no direct power");
        }
    }
}
