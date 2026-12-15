package com.valuetodays.rpgnext.core.content;

import com.valuetodays.rpgnext.core.battle.BattleEngine.Entry;
import com.valuetodays.rpgnext.core.battle.CombatantDefinition.Side;
import com.valuetodays.rpgnext.core.character.GrowthDefinition;
import com.valuetodays.rpgnext.core.character.CharacterState;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.HashSet;

/** Initial party and encounter definitions, independent of session HP/MP and reward totals. */
public record BattleContent(GrowthDefinition heroGrowth, Map<String, Encounter> encounters) {
    public record Encounter(String name, List<Entry> enemies, int experience, int silver) {
        public Encounter {
            if (name == null || name.isBlank() || experience < 0 || silver < 0) {
                throw new IllegalArgumentException("Invalid encounter");
            }
            enemies = List.copyOf(enemies);
            var ids = new HashSet<String>();
            if (enemies.isEmpty() || enemies.stream().anyMatch(e -> e.definition().side() != Side.ENEMY
                || e.hp() <= 0 || !ids.add(e.definition().id()))) {
                throw new IllegalArgumentException("Invalid enemies");
            }
        }
    }

    public BattleContent {
        Objects.requireNonNull(heroGrowth);
        var hero = CharacterState.start(heroGrowth, 1).battleEntry();
        encounters = Map.copyOf(encounters);
        if (hero.definition().side() != Side.PARTY || !hero.definition().playerControlled() || hero.hp() <= 0) {
            throw new IllegalArgumentException("Invalid initial hero");
        }
        for (var encounter : encounters.values()) {
            if (encounter.enemies().stream().anyMatch(e -> e.definition().id().equals(hero.definition().id()))) {
                throw new IllegalArgumentException("Enemy and hero ID collision");
            }
        }
    }

    public Entry hero() { return CharacterState.start(heroGrowth, 1).battleEntry(); }

    public Encounter encounter(String id) {
        var found = encounters.get(id);
        if (found == null) {
            throw new IllegalArgumentException("Unknown encounter: " + id);
        }
        return found;
    }
}
