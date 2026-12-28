package com.valuetodays.rpgnext.core.character;

import com.valuetodays.rpgnext.core.battle.BattleEngine;
import com.valuetodays.rpgnext.core.battle.CombatantDefinition;
import com.valuetodays.rpgnext.core.battle.SkillDefinition;
import com.valuetodays.rpgnext.core.item.ItemDefinition.Equipment;
import com.valuetodays.rpgnext.core.item.ItemDefinition.Medicine;
import com.valuetodays.rpgnext.core.item.ItemDefinition.Slot;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/** Immutable persistent character state. Equipment and permanent bonuses remain separate. */
public record CharacterState(GrowthDefinition growth, long experience, Attributes permanent,
                             int hp, int mp, Set<BattleEngine.Status> statuses,
                             Map<Slot, Equipment> equipment, List<SkillDefinition> learnedSkills) {
    public static final int MAX_LEARNED_SKILLS = 99;

    public CharacterState(GrowthDefinition growth, long experience, Attributes permanent,
                          int hp, int mp, Set<BattleEngine.Status> statuses) {
        this(growth, experience, permanent, hp, mp, statuses, Map.of(), List.of());
    }

    public CharacterState(GrowthDefinition growth, long experience, Attributes permanent,
                          int hp, int mp, Set<BattleEngine.Status> statuses, Map<Slot, Equipment> equipment) {
        this(growth, experience, permanent, hp, mp, statuses, equipment, List.of());
    }

    public CharacterState {
        Objects.requireNonNull(growth);
        Objects.requireNonNull(permanent);
        statuses = Set.copyOf(statuses);
        equipment = Map.copyOf(equipment);
        learnedSkills = List.copyOf(learnedSkills);
        if (learnedSkills.size() > MAX_LEARNED_SKILLS) {
            throw new IllegalArgumentException("Too many independently learned skills");
        }
        if (!learnedSkills.isEmpty()) {
            var growthSkills = new HashMap<String, SkillDefinition>();
            for (var skill : growth.skills(Long.MAX_VALUE)) {
                growthSkills.put(skill.id(), skill);
            }
            var ids = new HashSet<String>();
            for (var skill : learnedSkills) {
                var growthSkill = growthSkills.get(skill.id());
                if (!ids.add(skill.id()) || (growthSkill != null && !growthSkill.equals(skill))) {
                    throw new IllegalArgumentException("Duplicate or conflicting learned skill: " + skill.id());
                }
            }
        }
        for (var entry : equipment.entrySet()) {
            if (entry.getKey() != entry.getValue().slot() || !entry.getValue().allows(growth.id())) {
                throw new IllegalArgumentException("Incompatible equipment");
            }
        }
        var d = definition(growth, experience, permanent, equipment);
        if (hp < 0 || hp > d.maxHp() || mp < 0 || mp > d.maxMp()
            || statuses.stream().anyMatch(s -> s != BattleEngine.Status.POISON)) {
            throw new IllegalArgumentException("Invalid persistent character state");
        }
    }

    private static Attributes base(GrowthDefinition growth, long xp, Attributes permanent) {
        return growth.levels().get(growth.level(xp) - 1).attributes().plus(permanent);
    }

    private static Attributes fixed(Map<Slot, Equipment> equipment) {
        var result = Attributes.ZERO;
        for (var gear : equipment.values()) {
            result = result.plus(gear.bonus());
        }
        return result;
    }

    private static Attributes percent(Map<Slot, Equipment> equipment) {
        var result = Attributes.ZERO;
        for (var gear : equipment.values()) {
            result = result.plus(gear.percent());
        }
        return result;
    }

    private static CombatantDefinition definition(GrowthDefinition growth, long xp, Attributes permanent,
                                                   Map<Slot, Equipment> equipment) {
        var a = AttributeMath.persistent(base(growth, xp, permanent), fixed(equipment), percent(equipment));
        return new CombatantDefinition(growth.id(), growth.name(), CombatantDefinition.Side.PARTY,
            growth.playerControlled(), a.hp(), a.mp(), a.attack(), a.defense(), a.speed());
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

    /** Growth order stays first; independent learning order is stable, with no duplicate skill IDs. */
    public List<SkillDefinition> skills() {
        if (learnedSkills.isEmpty()) {
            return growth.skills(experience);
        }
        var result = new ArrayList<>(growth.skills(experience));
        var ids = new HashSet<String>();
        result.forEach(skill -> ids.add(skill.id()));
        for (var skill : learnedSkills) {
            if (ids.add(skill.id())) {
                result.add(skill);
            }
        }
        return List.copyOf(result);
    }

    public boolean hasSkill(String skillId) {
        return skills().stream().anyMatch(skill -> skill.id().equals(skillId));
    }

    /** Independent learning changes no resources or progression. The session owns catalog validation. */
    public CharacterState learnSkill(SkillDefinition skill) {
        Objects.requireNonNull(skill);
        if (hasSkill(skill.id())) {
            throw new IllegalArgumentException("Skill already known: " + skill.id());
        }
        var next = new ArrayList<>(learnedSkills);
        next.add(skill);
        return new CharacterState(growth, experience, permanent, hp, mp, statuses, equipment, next);
    }

    public BattleEngine.Entry battleEntry() {
        return new BattleEngine.Entry(definition(growth, experience, permanent, equipment), hp, mp,
            statuses, skills(), base(growth, experience, permanent), fixed(equipment), percent(equipment));
    }

    public CharacterState afterBattle(BattleEngine.View view) {
        var expected = battleEntry();
        if (!expected.definition().equals(view.definition()) || !expected.skills().equals(view.skills())) {
            throw new IllegalArgumentException("Battle view does not match character");
        }
        var retained = view.statuses().contains(BattleEngine.Status.POISON)
            ? Set.of(BattleEngine.Status.POISON) : Set.<BattleEngine.Status>of();
        return new CharacterState(growth, experience, permanent, view.hp(), view.mp(), retained, equipment, learnedSkills);
    }

    public CharacterState gainExperience(long amount) {
        if (amount < 0) {
            throw new IllegalArgumentException("Negative XP reward");
        }
        return recalculate(Math.addExact(experience, amount), permanent, equipment);
    }

    public CharacterState gainPermanent(Attributes bonus) {
        return recalculate(experience, permanent.plus(bonus), equipment);
    }

    public CharacterState equip(Equipment gear) {
        if (!gear.allows(growth.id())) {
            throw new IllegalArgumentException("Incompatible equipment");
        }
        var next = new HashMap<>(equipment);
        next.put(gear.slot(), gear);
        return recalculate(experience, permanent, next);
    }

    public CharacterState unequip(Slot slot) {
        if (!equipment.containsKey(slot)) {
            throw new IllegalArgumentException("Empty equipment slot");
        }
        var next = new HashMap<>(equipment);
        next.remove(slot);
        return recalculate(experience, permanent, next);
    }

    /** Safe camp recovery also revives fallen party members; no XP or equipment changes. */
    public CharacterState restoredAtCamp() {
        var d = battleEntry().definition();
        return new CharacterState(growth, experience, permanent, d.maxHp(), d.maxMp(), Set.of(), equipment, learnedSkills);
    }

    /** Scripted recovery never revives implicitly; resource gains saturate at effective maxima. */
    public CharacterState recover(int hpGain, int mpGain, boolean curePoison, boolean revive) {
        if (hpGain < 0 || mpGain < 0 || revive && hpGain == 0
            || hpGain == 0 && mpGain == 0 && !curePoison) {
            throw new IllegalArgumentException("Invalid recovery");
        }
        if (hp == 0 && !revive) {
            return this;
        }
        var d = battleEntry().definition();
        return new CharacterState(growth, experience, permanent,
            (int) Math.min(d.maxHp(), (long) hp + hpGain),
            (int) Math.min(d.maxMp(), (long) mp + mpGain),
            curePoison ? Set.of() : statuses, equipment, learnedSkills);
    }

    public CharacterState use(Medicine medicine) {
        if (hp == 0) {
            throw new IllegalArgumentException("Medicine does not revive");
        }
        var bonus = permanent.plus(medicine.permanent());
        var d = definition(growth, experience, bonus, equipment);
        var next = new CharacterState(growth, experience, bonus,
            (int) Math.min(d.maxHp(), (long) hp + medicine.hp()),
            (int) Math.min(d.maxMp(), (long) mp + medicine.mp()),
            medicine.curePoison() ? Set.of() : statuses, equipment, learnedSkills);
        if (equals(next)) {
            throw new IllegalArgumentException("Medicine has no effect");
        }
        return next;
    }

    private CharacterState recalculate(long xp, Attributes bonus, Map<Slot, Equipment> gear) {
        var d = definition(growth, xp, bonus, gear);
        return new CharacterState(growth, xp, bonus, Math.min(hp, d.maxHp()),
            Math.min(mp, d.maxMp()), statuses, gear, learnedSkills);
    }
}
