package com.valuetodays.rpgnext.core.battle;

/** Authored skill rule, independent of any presentation resource. */
public record SkillDefinition(String id, String name, int mpCost, Effect effect, int power, Target target,
                              int turns, int attackPercent, int defensePercent, int speedPercent) {
    public enum Effect { DAMAGE, HEAL, REVIVE, POISON, SLEEP, SEAL, CONFUSE, CLEANSE, BUFF, DEBUFF }
    public enum Target {
        SINGLE_ENEMY, ALL_ENEMIES, SINGLE_ALLY, ALL_ALLIES, SELF;
        public boolean group() { return this == ALL_ENEMIES || this == ALL_ALLIES; }
        public boolean friendly() { return this == SINGLE_ALLY || this == ALL_ALLIES || this == SELF; }
    }

    public static Target defaultTarget(Effect effect) {
        return friendlyEffect(effect) ? Target.SINGLE_ALLY : Target.SINGLE_ENEMY;
    }

    private static boolean friendlyEffect(Effect effect) {
        return effect == Effect.HEAL || effect == Effect.REVIVE || effect == Effect.CLEANSE || effect == Effect.BUFF;
    }

    /** Existing content defaults to the original single-target behavior. */
    public SkillDefinition(String id, String name, int mpCost, Effect effect, int power) {
        this(id, name, mpCost, effect, power, defaultTarget(effect));
    }

    public SkillDefinition(String id, String name, int mpCost, Effect effect, int power, Target target) {
        this(id, name, mpCost, effect, power, target, 0, 0, 0, 0);
    }

    public SkillDefinition {
        if (id == null || id.isBlank() || name == null || name.isBlank()
            || effect == null || target == null || mpCost < 0 || power < 0 || turns < 0 || turns > 99) {
            throw new IllegalArgumentException("Invalid skill");
        }
        if (target.friendly() != friendlyEffect(effect) || effect == Effect.REVIVE && target != Target.SINGLE_ALLY) {
            throw new IllegalArgumentException("Invalid skill target scope");
        }
        if (effect == Effect.REVIVE && power == 0) {
            throw new IllegalArgumentException("Revival requires positive HP");
        }
        if (effect != Effect.DAMAGE && effect != Effect.HEAL && effect != Effect.REVIVE && power != 0) {
            throw new IllegalArgumentException("Status skill has no direct power");
        }
        boolean modifier = effect == Effect.BUFF || effect == Effect.DEBUFF;
        if (modifier) {
            int sign = effect == Effect.BUFF ? 1 : -1;
            if (turns == 0 || attackPercent == 0 && defensePercent == 0 && speedPercent == 0
                || !validPercent(attackPercent, sign) || !validPercent(defensePercent, sign)
                || !validPercent(speedPercent, sign)) {
                throw new IllegalArgumentException("Invalid timed attribute modifier");
            }
        } else if (attackPercent != 0 || defensePercent != 0 || speedPercent != 0
            || turns != 0 && effect != Effect.SLEEP && effect != Effect.SEAL && effect != Effect.CONFUSE) {
            throw new IllegalArgumentException("Unexpected duration or modifier parameters");
        }
    }

    private static boolean validPercent(int value, int sign) {
        return sign > 0 ? value >= 0 && value <= 100 : value >= -100 && value <= 0;
    }
}
