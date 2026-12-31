package com.valuetodays.rpgnext.core.content;

import com.valuetodays.rpgnext.core.battle.BattleEngine.Status;
import com.valuetodays.rpgnext.core.battle.SkillDefinition;
import com.valuetodays.rpgnext.core.character.Attributes;
import com.valuetodays.rpgnext.core.character.CharacterState;
import com.valuetodays.rpgnext.core.event.GameProgress.EventKey;
import com.valuetodays.rpgnext.core.event.RuntimeCoordinator;
import com.valuetodays.rpgnext.core.item.Inventory;
import com.valuetodays.rpgnext.core.item.ItemDefinition.Slot;
import java.util.Map;
import java.util.List;
import java.util.HashSet;
import java.util.Set;
import java.util.Objects;
import java.util.HashMap;

/** Save DTO contains stable content IDs, not serialized Java objects or definitions. */
public record GameSave(RuntimeCoordinator.Snapshot world, Map<String, Person> characters,
                       Inventory bag, long silver, List<LeaderScope> leaderScopes,
                       Map<EventKey, String> paidBattles) {
    public GameSave(RuntimeCoordinator.Snapshot world, Map<String, Person> characters,
                    Inventory bag, long silver, List<LeaderScope> leaderScopes) {
        this(world, characters, bag, silver, leaderScopes, Map.of());
    }

    /** Oldest to newest assignment; the last active assignment has priority. */
    public record LeaderScope(String scope, String identity) {
        public LeaderScope {
            // Share the same validation as the authored SET_MAP_LEADER instruction.
            new com.valuetodays.rpgnext.core.event.EventDefinition.SetMapLeader(scope, identity);
        }
    }

    public GameSave(RuntimeCoordinator.Snapshot world, Map<String, Person> characters,
                    Inventory bag, long silver) {
        this(world, characters, bag, silver, List.of());
    }

    public record Person(long experience, Attributes permanent, int hp, int mp,
                         Set<Status> statuses, Map<Slot, String> equipment, List<String> learnedSkillIds) {
        public Person(long experience, Attributes permanent, int hp, int mp,
                      Set<Status> statuses, Map<Slot, String> equipment) {
            this(experience, permanent, hp, mp, statuses, equipment, List.of());
        }

        public Person {
            Objects.requireNonNull(permanent);
            statuses = Set.copyOf(statuses);
            equipment = Map.copyOf(equipment);
            learnedSkillIds = List.copyOf(learnedSkillIds);
            if (learnedSkillIds.size() > CharacterState.MAX_LEARNED_SKILLS
                || learnedSkillIds.stream().anyMatch(String::isBlank)
                || new HashSet<>(learnedSkillIds).size() != learnedSkillIds.size()) {
                throw new IllegalArgumentException("Invalid saved learned skill IDs");
            }
            if (experience < 0 || hp < 0 || mp < 0) {
                throw new IllegalArgumentException("Invalid saved character resources");
            }
        }

        public static Person of(CharacterState character) {
            var equipment = new HashMap<Slot, String>();
            character.equipment().forEach((slot, gear) -> equipment.put(slot, gear.id()));
            return new Person(character.experience(), character.permanent(), character.hp(),
                character.mp(), character.statuses(), equipment,
                character.learnedSkills().stream().map(SkillDefinition::id).toList());
        }
    }

    public GameSave {
        Objects.requireNonNull(world);
        Objects.requireNonNull(bag);
        characters = Map.copyOf(characters);
        leaderScopes = List.copyOf(leaderScopes);
        paidBattles = Map.copyOf(paidBattles);
        for (var entry : paidBattles.entrySet()) {
            if (world.completedOnce().contains(entry.getKey()) || entry.getValue().isBlank()) {
                throw new IllegalArgumentException("Invalid unfinished battle receipt");
            }
        }
        var names = new HashSet<String>();
        for (var assignment : leaderScopes) {
            if (!names.add(assignment.scope()) || !characters.containsKey(assignment.identity())) {
                throw new IllegalArgumentException("Duplicate scope or missing saved leader character");
            }
        }
        if (silver < 0 || silver > GameSession.SILVER_LIMIT || characters.isEmpty()) {
            throw new IllegalArgumentException("Invalid saved session");
        }
    }
}

