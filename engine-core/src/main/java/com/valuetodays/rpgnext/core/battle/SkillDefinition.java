package com.valuetodays.rpgnext.core.battle;

/** Authored skill rule, independent of any presentation resource. */
public record SkillDefinition(String id, String name, int mpCost, Effect effect, int power, Target target) {
    public enum Effect { DAMAGE, HEAL, REVIVE, POISON, SLEEP, SEAL, CONFUSE }
    public enum Target {
        SINGLE_ENEMY, ALL_ENEMIES, SINGLE_ALLY, ALL_ALLIES, SELF;
        public boolean group() { return this == ALL_ENEMIES || this == ALL_ALLIES; }
        public boolean friendly() { return this == SINGLE_ALLY || this == ALL_ALLIES || this == SELF; }
    }

    /** Existing content defaults to the original single-target behavior. */
    public SkillDefinition(String id, String name, int mpCost, Effect effect, int power) {
        this(id, name, mpCost, effect, power,
            effect == Effect.HEAL || effect == Effect.REVIVE ? Target.SINGLE_ALLY : Target.SINGLE_ENEMY);
    }

    public SkillDefinition {
        if (id == null || id.isBlank() || name == null || name.isBlank()
            || effect == null || target == null || mpCost < 0 || power < 0) {
            throw new IllegalArgumentException("Invalid skill");
        }
        boolean friendly = effect == Effect.HEAL || effect == Effect.REVIVE;
        if (target.friendly() != friendly || effect == Effect.REVIVE && target != Target.SINGLE_ALLY) {
            throw new IllegalArgumentException("Invalid skill target scope");
        }
        if (effect == Effect.REVIVE && power == 0) {
            throw new IllegalArgumentException("Revival requires positive HP");
        }
        if (effect != Effect.DAMAGE && effect != Effect.HEAL && effect != Effect.REVIVE && power != 0) {
            throw new IllegalArgumentException("Status skill has no direct power");
        }
    }
}
