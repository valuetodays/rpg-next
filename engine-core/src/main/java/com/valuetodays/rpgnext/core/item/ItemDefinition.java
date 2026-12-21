package com.valuetodays.rpgnext.core.item;

import com.valuetodays.rpgnext.core.character.Attributes;
import java.util.Objects;
import java.util.Set;

/** Static item definitions. Equipment bonuses are separate from permanent gains. */
public sealed interface ItemDefinition permits ItemDefinition.Medicine, ItemDefinition.Equipment, ItemDefinition.Goods {
    String id();
    String name();
    enum Slot { WEAPON, ARMOR, SHOES, ACCESSORY }

    record Medicine(String id, String name, int hp, int mp, boolean curePoison,
                    Attributes permanent) implements ItemDefinition {
        public Medicine {
            identity(id, name);
            Objects.requireNonNull(permanent);
            if (hp < 0 || mp < 0 || (hp == 0 && mp == 0 && !curePoison && permanent.equals(Attributes.ZERO))) {
                throw new IllegalArgumentException("Invalid medicine");
            }
        }
    }

    record Equipment(String id, String name, Slot slot, Attributes bonus,
                     Set<String> allowedCharacters, Attributes percent) implements ItemDefinition {
        public Equipment(String id, String name, Slot slot, Attributes bonus, Set<String> allowedCharacters) {
            this(id, name, slot, bonus, allowedCharacters, Attributes.ZERO);
        }

        public Equipment {
            identity(id, name);
            Objects.requireNonNull(slot);
            Objects.requireNonNull(bonus);
            Objects.requireNonNull(percent);
            if (percent.hp() > 100 || percent.mp() > 100 || percent.attack() > 100
                || percent.defense() > 100 || percent.speed() > 100) {
                throw new IllegalArgumentException("Equipment percentage must be 0..100");
            }
            Objects.requireNonNull(allowedCharacters);
            allowedCharacters = Set.copyOf(allowedCharacters);
            if (slot == Slot.WEAPON && allowedCharacters.isEmpty()) {
                throw new IllegalArgumentException("Weapon requires compatible character IDs");
            }
        }

        public boolean allows(String characterId) {
            return allowedCharacters.isEmpty() || allowedCharacters.contains(characterId);
        }
    }

    record Goods(String id, String name, boolean quest) implements ItemDefinition {
        public Goods {
            identity(id, name);
        }
    }

    private static void identity(String id, String name) {
        if (id == null || id.isBlank() || name == null || name.isBlank()) {
            throw new IllegalArgumentException("Missing item identity");
        }
    }
}
