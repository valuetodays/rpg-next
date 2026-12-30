package com.valuetodays.rpgnext.core.content;

import com.valuetodays.rpgnext.core.battle.BattleEngine.Entry;
import com.valuetodays.rpgnext.core.battle.BattlePhase;
import com.valuetodays.rpgnext.core.battle.CombatantDefinition.Side;
import com.valuetodays.rpgnext.core.battle.SkillDefinition;
import com.valuetodays.rpgnext.core.character.GrowthDefinition;
import com.valuetodays.rpgnext.core.character.CharacterState;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.HashSet;
import java.util.HashMap;

/** Initial party and encounter definitions, independent of session HP/MP and reward totals. */
public record BattleContent(GrowthDefinition heroGrowth, Map<String, Encounter> encounters, List<Companion> companions,
                            Map<String, SkillDefinition> skills) {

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

    public record Encounter(String name, List<Entry> enemies, int experience, int silver, int escapeChance,
                            List<BattlePhase> phases) {
        public Encounter(String name, List<Entry> enemies, int experience, int silver, int escapeChance) {
            this(name, enemies, experience, silver, escapeChance, List.of());
        }

        private java.util.stream.Stream<Entry> allEnemies() {
            return java.util.stream.Stream.concat(enemies.stream(), phases.stream().flatMap(p -> p.enemies().stream()));
        }

        public Encounter(String name, List<Entry> enemies, int experience, int silver) {
            this(name, enemies, experience, silver, 0);
        }

        public Encounter {
            if (name == null || name.isBlank() || experience < 0 || silver < 0 || escapeChance < 0 || escapeChance > 100) {
                throw new IllegalArgumentException("Invalid encounter");
            }
            enemies = List.copyOf(enemies);
            phases = List.copyOf(phases);
            BattlePhase.validate(enemies, phases);
            var ids = new HashSet<String>();
            if (enemies.isEmpty() || enemies.stream().anyMatch(e -> e.definition().side() != Side.ENEMY
                || e.hp() <= 0 || !ids.add(e.definition().id()))) {
                throw new IllegalArgumentException("Invalid enemies");
            }
        }
    }

    /** Direct construction retains the catalog of referenced definitions. Loaded content supplies the full catalog. */
    public BattleContent(GrowthDefinition heroGrowth, Map<String, Encounter> encounters, List<Companion> companions) {
        this(heroGrowth, encounters, companions, referencedSkills(heroGrowth, encounters, companions));
    }

    public BattleContent {
        Objects.requireNonNull(heroGrowth);
        var hero = CharacterState.start(heroGrowth, 1).battleEntry();
        encounters = Map.copyOf(encounters);
        companions = List.copyOf(companions);
        skills = Map.copyOf(skills);
        for (var entry : skills.entrySet()) {
            if (!entry.getKey().equals(entry.getValue().id())) {
                throw new IllegalArgumentException("Mismatched skill catalog ID: " + entry.getKey());
            }
        }
        for (var entry : referencedSkills(heroGrowth, encounters, companions).entrySet()) {
            if (!entry.getValue().equals(skills.get(entry.getKey()))) {
                throw new IllegalArgumentException("Missing or conflicting referenced skill: " + entry.getKey());
            }
        }
        if (companions.size() >= MAX_ROSTER) {
            throw new IllegalArgumentException("Character roster exceeds " + MAX_ROSTER);
        }
        var roster = new HashMap<String, String>();
        requireCharacterId(heroGrowth.id());
        roster.put(heroGrowth.id(), "hero.id");
        var flags = new HashSet<String>();
        for (int index = 0; index < companions.size(); index++) {
            var companion = companions.get(index);
            String id = companion.growth().id();
            requireCharacterId(id);
            if (roster.putIfAbsent(id, "companions[" + index + "].id") != null
                || !flags.add(companion.membershipFlag())) {
                throw new IllegalArgumentException("Duplicate companion or membership flag");
            }
        }
        if (hero.definition().side() != Side.PARTY || !hero.definition().playerControlled() || hero.hp() <= 0) {
            throw new IllegalArgumentException("Invalid initial hero");
        }
        // Map.copyOf does not preserve declaration order. Keep the first diagnostic reproducible.
        for (String id : encounters.keySet().stream().sorted().toList()) {
            var encounter = encounters.get(id);
            String path = "encounter." + id + ".";
            checkRoster(path, encounter.enemies(), roster);
            for (var phase : encounter.phases()) {
                checkRoster(path + "phase." + phase.id() + ".", phase.enemies(), roster);
            }
        }
    }

    private static void checkRoster(String path, List<Entry> enemies, Map<String, String> roster) {
        for (var enemy : enemies) {
            String id = enemy.definition().id();
            String source = roster.get(id);
            if (source != null) {
                throw new IllegalArgumentException(path + "enemy." + id + ".id: conflicts with " + source);
            }
        }
    }

    private static Map<String, SkillDefinition> referencedSkills(GrowthDefinition hero, Map<String, Encounter> encounters,
                                                                 List<Companion> companions) {
        var result = new HashMap<String, SkillDefinition>();
        hero.levels().forEach(level -> level.learn().forEach(skill -> addSkill(result, skill)));
        companions.forEach(companion -> companion.growth().levels()
            .forEach(level -> level.learn().forEach(skill -> addSkill(result, skill))));
        encounters.values().forEach(encounter -> encounter.allEnemies()
            .forEach(enemy -> enemy.skills().forEach(skill -> addSkill(result, skill))));
        return result;
    }

    private static void addSkill(Map<String, SkillDefinition> catalog, SkillDefinition skill) {
        var existing = catalog.putIfAbsent(skill.id(), skill);
        if (existing != null && !existing.equals(skill)) {
            throw new IllegalArgumentException("Conflicting skill definitions: " + skill.id());
        }
    }

    public SkillDefinition skill(String id) {
        var found = skills.get(id);
        if (found == null) {
            throw new IllegalArgumentException("Unknown skill: " + id);
        }
        return found;
    }

    private static void requireCharacterId(String id) {
        if (!id.matches("char_[a-z]+")) {
            throw new IllegalArgumentException("Invalid permanent character ID: " + id);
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
