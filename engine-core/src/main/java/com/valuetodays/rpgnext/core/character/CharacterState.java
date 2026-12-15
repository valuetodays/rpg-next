package com.valuetodays.rpgnext.core.character;

import com.valuetodays.rpgnext.core.battle.BattleEngine;
import java.util.Objects;
import java.util.Set;

/** Immutable persistent character state. Effective battle views are derived, not stored. */
public record CharacterState(GrowthDefinition growth, long experience, Attributes permanent,
                             int hp, int mp, Set<BattleEngine.Status> statuses) {
    public CharacterState {
        Objects.requireNonNull(growth);
        Objects.requireNonNull(permanent);
        statuses = Set.copyOf(statuses);
        var d = growth.combatant(experience, permanent);
        if (hp < 0 || hp > d.maxHp() || mp < 0 || mp > d.maxMp()
            || statuses.stream().anyMatch(s -> s != BattleEngine.Status.POISON)) {
            throw new IllegalArgumentException("Invalid persistent character state");
        }
    }

    public static CharacterState start(GrowthDefinition growth, int level) {
        if (level < 1 || level > growth.levels().size()) {
            throw new IllegalArgumentException("Invalid starting level");
        }
        long xp = growth.levels().get(level - 1).experience();
        var d = growth.combatant(xp, Attributes.ZERO);
        return new CharacterState(growth, xp, Attributes.ZERO, d.maxHp(), d.maxMp(), Set.of());
    }

    public int level() { return growth.level(experience); }

    public BattleEngine.Entry battleEntry() {
        return new BattleEngine.Entry(growth.combatant(experience, permanent), hp, mp,
            statuses, growth.skills(experience));
    }

    public CharacterState afterBattle(BattleEngine.View view) {
        var expected = battleEntry();
        if (!expected.definition().equals(view.definition()) || !expected.skills().equals(view.skills())) {
            throw new IllegalArgumentException("Battle view does not match character");
        }
        var retained = view.statuses().contains(BattleEngine.Status.POISON)
            ? Set.of(BattleEngine.Status.POISON) : Set.<BattleEngine.Status>of();
        return new CharacterState(growth, experience, permanent, view.hp(), view.mp(), retained);
    }

    /** Preserve current resources on upgrade, clamping to new maxima; no free healing. */
    public CharacterState gainExperience(long amount) {
        if (amount < 0) {
            throw new IllegalArgumentException("Negative XP reward");
        }
        return recalculate(Math.addExact(experience, amount), permanent);
    }

    public CharacterState gainPermanent(Attributes bonus) {
        return recalculate(experience, permanent.plus(bonus));
    }

    private CharacterState recalculate(long xp, Attributes bonus) {
        var d = growth.combatant(xp, bonus);
        return new CharacterState(growth, xp, bonus, Math.min(hp, d.maxHp()),
            Math.min(mp, d.maxMp()), statuses);
    }
}
