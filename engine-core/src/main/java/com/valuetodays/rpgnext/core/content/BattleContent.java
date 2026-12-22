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
public record BattleContent(GrowthDefinition heroGrowth, Map<String, Encounter> encounters, List<Companion> companions,
                            CharacterIdentityRegistry identities) {
    public BattleContent(GrowthDefinition heroGrowth, Map<String, Encounter> encounters, List<Companion> companions) {
        this(heroGrowth, encounters, companions, CharacterIdentityRegistry.empty());
    }

    /** The roster is independent of the existing three-person battle layout. */
    public static final int MAX_ROSTER = 99;
    public static final int MAX_ACTIVE_PARTY = 3;

    public record Companion(GrowthDefinition growth, int startingLevel, String membershipFlag) {
        public Companion {
            Objects.requireNonNull(growth);
            if (membershipFlag == null || membershipFlag.isBlank()) {
                throw new IllegalArgumentException("Missing membership flag");
            }
            CharacterState.start(growth, startingLevel);
        }
    }

    public record Encounter(String name, List<Entry> enemies, int experience, int silver, int escapeChance) {
        public Encounter(String name, List<Entry> enemies, int experience, int silver) {
            this(name, enemies, experience, silver, 0);
        }

        public Encounter {
            if (name == null || name.isBlank() || experience < 0 || silver < 0 || escapeChance < 0 || escapeChance > 100) {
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
        Objects.requireNonNull(identities);
        var hero = CharacterState.start(heroGrowth, 1).battleEntry();
        encounters = Map.copyOf(encounters);
        companions = List.copyOf(companions);
        if (companions.size() >= MAX_ROSTER) {
            throw new IllegalArgumentException("Character roster exceeds " + MAX_ROSTER);
        }
        var ids = new HashSet<String>();
        ids.add(heroGrowth.id());
        var flags = new HashSet<String>();
        for (var companion : companions) {
            if (!ids.add(companion.growth().id()) || !flags.add(companion.membershipFlag())) {
                throw new IllegalArgumentException("Duplicate companion or membership flag");
            }
        }
        identities.validateAgainst(ids);
        if (hero.definition().side() != Side.PARTY || !hero.definition().playerControlled() || hero.hp() <= 0) {
            throw new IllegalArgumentException("Invalid initial hero");
        }
        for (var encounter : encounters.values()) {
            if (encounter.enemies().stream().anyMatch(e -> (ids.contains(e.definition().id()) || identities.growthKeys().containsKey(e.definition().id())))) {
                throw new IllegalArgumentException("Enemy and hero ID collision");
            }
        }
    }

    /** Stable order: hero first, then active companions in authored roster order. */
    public List<String> activePartyIds(Map<String, Boolean> flags) {
        var ids = new java.util.ArrayList<String>();
        ids.add(heroGrowth.id());
        for (var companion : companions) {
            if (flags.getOrDefault(companion.membershipFlag(), false)) {
                ids.add(companion.growth().id());
            }
        }
        if (ids.size() > MAX_ACTIVE_PARTY) {
            throw new IllegalArgumentException("Active party exceeds " + MAX_ACTIVE_PARTY);
        }
        return List.copyOf(ids);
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
