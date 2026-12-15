package com.valuetodays.rpgnext.core.content;

import com.valuetodays.rpgnext.core.battle.BattleEngine.Status;
import com.valuetodays.rpgnext.core.character.Attributes;
import com.valuetodays.rpgnext.core.character.CharacterState;
import com.valuetodays.rpgnext.core.event.RuntimeCoordinator;
import com.valuetodays.rpgnext.core.item.Inventory;
import com.valuetodays.rpgnext.core.item.ItemDefinition.Slot;
import java.util.Map;
import java.util.Set;
import java.util.Objects;
import java.util.HashMap;

/** Save DTO contains stable content IDs, not serialized Java objects or definitions. */
public record GameSave(RuntimeCoordinator.Snapshot world, Map<String, Person> characters,
                       Inventory bag, long silver) {
    public record Person(long experience, Attributes permanent, int hp, int mp,
                         Set<Status> statuses, Map<Slot, String> equipment) {
        public Person {
            Objects.requireNonNull(permanent);
            statuses = Set.copyOf(statuses);
            equipment = Map.copyOf(equipment);
            if (experience < 0 || hp < 0 || mp < 0) {
                throw new IllegalArgumentException("Invalid saved character resources");
            }
        }

        public static Person of(CharacterState character) {
            var equipment = new HashMap<Slot, String>();
            character.equipment().forEach((slot, gear) -> equipment.put(slot, gear.id()));
            return new Person(character.experience(), character.permanent(), character.hp(),
                character.mp(), character.statuses(), equipment);
        }
    }

    public GameSave {
        Objects.requireNonNull(world);
        Objects.requireNonNull(bag);
        characters = Map.copyOf(characters);
        if (silver < 0 || characters.isEmpty()) {
            throw new IllegalArgumentException("Invalid saved session");
        }
    }
}
