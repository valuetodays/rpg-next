package com.valuetodays.rpgnext.core.character;

import com.valuetodays.rpgnext.core.battle.SkillDefinition;
import com.valuetodays.rpgnext.core.battle.CombatantDefinition;
import com.valuetodays.rpgnext.core.battle.CombatantDefinition.Side;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;

/** A character's independent, fixed, cumulative XP progression. */
public record GrowthDefinition(String id, String name, boolean playerControlled, List<Level> levels) {
    public record Level(long experience, Attributes attributes, List<SkillDefinition> learn) {
        public Level {
            Objects.requireNonNull(attributes);
            learn = List.copyOf(learn);
            if (experience < 0 || attributes.hp() < 1) {
                throw new IllegalArgumentException("Invalid growth level");
            }
        }
    }

    public GrowthDefinition {
        if (id == null || id.isBlank() || name == null || name.isBlank()) {
            throw new IllegalArgumentException("Missing character identity");
        }
        levels = List.copyOf(levels);
        if (levels.isEmpty() || levels.size() > 99 || levels.getFirst().experience() != 0) {
            throw new IllegalArgumentException("Growth needs level one at zero XP and at most 99 levels");
        }
        long previous = -1;
        var learned = new HashSet<String>();
        for (var level : levels) {
            if (level.experience() <= previous) {
                throw new IllegalArgumentException("Growth XP thresholds must strictly increase");
            }
            previous = level.experience();
            for (var skill : level.learn()) {
                if (!learned.add(skill.id())) {
                    throw new IllegalArgumentException("Skill learned twice: " + skill.id());
                }
            }
        }
    }

    public int level(long experience) {
        if (experience < 0) {
            throw new IllegalArgumentException("Negative experience");
        }
        int result = 1;
        while (result < levels.size() && levels.get(result).experience() <= experience) {
            result++;
        }
        return result;
    }

    public CombatantDefinition combatant(long experience, Attributes permanent) {
        var a = levels.get(level(experience) - 1).attributes().plus(permanent);
        return new CombatantDefinition(id, name, Side.PARTY, playerControlled,
            a.hp(), a.mp(), a.attack(), a.defense(), a.speed());
    }

    public List<SkillDefinition> skills(long experience) {
        var result = new ArrayList<SkillDefinition>();
        for (int i = 0; i < level(experience); i++) {
            result.addAll(levels.get(i).learn());
        }
        return List.copyOf(result);
    }
}
