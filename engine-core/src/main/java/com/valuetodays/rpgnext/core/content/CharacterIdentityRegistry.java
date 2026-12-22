package com.valuetodays.rpgnext.core.content;

import java.util.HashSet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * Permanent authored character identities, separate from existing growth/save keys.
 * Empty bindings are valid for old content; never infer an identity from a display name.
 */
public record CharacterIdentityRegistry(Map<String, String> growthKeys) {
    public CharacterIdentityRegistry {
        growthKeys = Map.copyOf(growthKeys);
        var seen = new HashSet<String>();
        for (var entry : growthKeys.entrySet()) {
            if (!entry.getKey().matches("char_[a-z]+") || !entry.getValue().matches("[A-Za-z0-9_-]+")
                || !seen.add(entry.getValue())) {
                throw new IllegalArgumentException("Invalid or duplicate character identity binding: " + entry.getKey());
            }
        }
    }

    public static CharacterIdentityRegistry empty() {
        return new CharacterIdentityRegistry(Map.of());
    }

    void validateAgainst(Set<String> rosterKeys) {
        for (var entry : growthKeys.entrySet()) {
            if (!rosterKeys.contains(entry.getValue())
                || rosterKeys.contains(entry.getKey()) && !entry.getKey().equals(entry.getValue())) {
                throw new IllegalArgumentException("Unknown or conflicting character identity: " + entry.getKey());
            }
        }
    }

    public Optional<String> growthKey(String identity) {
        return Optional.ofNullable(growthKeys.get(identity));
    }

    public Optional<String> identity(String growthKey) {
        return growthKeys.entrySet().stream()
            .filter(entry -> entry.getValue().equals(growthKey))
            .map(Map.Entry::getKey).findFirst();
    }
}
