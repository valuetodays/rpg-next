package com.valuetodays.rpgnext.core.content;

import java.util.List;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class MapLeaderStateTest {
    private static final List<String> PARTY = List.of("char_a", "char_b", "char_d");

    @Test void defaultsToConfiguredPrimaryNotHardcodedIdentity() {
        var state = new MapLeaderState();
        assertTrue(state.current(List.of()).isEmpty());
        assertEquals("char_d", state.current(List.of("char_d", "char_b")).orElseThrow());
        assertEquals("char_a", state.current(PARTY).orElseThrow());
        assertFalse(state.hasAssignments());
    }

    @Test void overlappingScopesRestoreInOrderAndCanEndOutOfOrder() {
        var state = new MapLeaderState().assign("medicine", "char_b", PARTY);
        var main = state.assign("main", "char_a", PARTY);
        var letter = main.assign("letter", "char_d", PARTY);
        assertEquals("char_d", letter.current(PARTY).orElseThrow());
        assertEquals("char_b", state.current(PARTY).orElseThrow()); // immutable previous state
        var afterMain = letter.release("main");
        assertEquals("char_d", afterMain.current(PARTY).orElseThrow());
        var afterLetter = afterMain.release("letter");
        assertEquals("char_b", afterLetter.current(PARTY).orElseThrow());
        var done = afterLetter.release("medicine").release("medicine");
        assertEquals("char_a", done.current(PARTY).orElseThrow());
        assertFalse(done.hasAssignments());
    }

    @Test void assigningSameScopeReplacesItAndMovesItToNewestPosition() {
        var state = new MapLeaderState().assign("medicine", "char_b", PARTY)
            .assign("main", "char_a", PARTY)
            .assign("medicine", "char_d", PARTY);
        assertEquals("char_d", state.current(PARTY).orElseThrow());
        state = state.release("medicine");
        assertEquals("char_a", state.current(PARTY).orElseThrow());
        assertFalse(state.release("main").hasAssignments());
    }

    @Test void departedCharacterLosesEveryScopeAndRejoiningDoesNotReviveThem() {
        var state = new MapLeaderState().assign("medicine", "char_b", PARTY)
            .assign("letter", "char_d", PARTY)
            .assign("other", "char_b", PARTY);
        var reduced = List.of("char_a", "char_d");
        state = state.retainActive(reduced);
        assertEquals("char_d", state.current(reduced).orElseThrow());
        state = state.release("letter");
        assertFalse(state.hasAssignments());
        assertEquals("char_a", state.current(PARTY).orElseThrow());
    }

    @Test void invalidRequestsNeverChangeState() {
        var state = new MapLeaderState().assign("medicine", "char_b", PARTY);
        assertThrows(IllegalArgumentException.class, () -> state.assign(" ", "char_a", PARTY));
        assertThrows(IllegalArgumentException.class, () -> state.assign(null, "char_a", PARTY));
        assertThrows(IllegalArgumentException.class, () -> state.assign("main", "player", PARTY));
        assertThrows(IllegalArgumentException.class, () -> state.assign("main", "char_c", PARTY));
        assertThrows(IllegalArgumentException.class, () -> state.assign("main", null, PARTY));
        assertThrows(IllegalArgumentException.class, () -> state.release(""));
        assertEquals("char_b", state.current(PARTY).orElseThrow());
    }
}
