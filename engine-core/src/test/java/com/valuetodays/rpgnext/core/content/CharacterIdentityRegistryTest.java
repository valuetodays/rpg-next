package com.valuetodays.rpgnext.core.content;

import org.junit.jupiter.api.Test;
import java.util.Map;
import java.util.Set;
import static org.junit.jupiter.api.Assertions.*;

class CharacterIdentityRegistryTest {
    @Test void resolvesOnlyExplicitIdentitiesAndPreservesLegacyKeys() {
        var registry = new CharacterIdentityRegistry(Map.of("char_a", "player", "char_b", "healer"));
        registry.validateAgainst(Set.of("player", "healer", "guard"));
        assertEquals("player", registry.growthKey("char_a").orElseThrow());
        assertEquals("char_b", registry.identity("healer").orElseThrow());
        assertTrue(registry.growthKey("player").isEmpty());
        assertTrue(registry.identity("guard").isEmpty());
        assertTrue(CharacterIdentityRegistry.empty().identity("player").isEmpty());
        var future = new CharacterIdentityRegistry(Map.of("char_aa", "char_aa"));
        future.validateAgainst(Set.of("player", "char_aa"));
        assertEquals("char_aa", future.identity("char_aa").orElseThrow());
    }

    @Test void rejectsNamesNumbersDuplicateAliasesAndConflictingKeys() {
        for (String invalid : Set.of("char_1", "char_A", "柳清禾", "healer", "char_")) {
            assertThrows(IllegalArgumentException.class,
                () -> new CharacterIdentityRegistry(Map.of(invalid, "healer")));
        }
        assertThrows(IllegalArgumentException.class,
            () -> new CharacterIdentityRegistry(Map.of("char_a", "player", "char_b", "player")));
        var registry = new CharacterIdentityRegistry(Map.of("char_a", "player"));
        assertThrows(IllegalArgumentException.class, () -> registry.validateAgainst(Set.of("healer")));
        assertThrows(IllegalArgumentException.class, () -> registry.validateAgainst(Set.of("char_a", "player")));
    }
}
