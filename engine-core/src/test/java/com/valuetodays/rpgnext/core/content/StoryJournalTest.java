package com.valuetodays.rpgnext.core.content;

import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class StoryJournalTest {
    private final StoryJournal journal = new StoryJournal(
        List.of(new StoryJournal.Item("parcel", "Parcel", StoryJournal.Kind.ITEM, "taken", "delivered"),
            new StoryJournal.Item("fund", "Custody", StoryJournal.Kind.CUSTODY, "taken", "delivered")),
        List.of(new StoryJournal.Task("main", "Main", true, null,
            List.of(new StoryJournal.Step("taken", "Find parcel"), new StoryJournal.Step("delivered", "Deliver parcel"))),
            new StoryJournal.Task("side", "Side", false, "started",
                List.of(new StoryJournal.Step("side_done", "Talk to villager")))));

    @Test void independentCustodyAndTasksAreDerivedFromStableFlags() {
        assertTrue(journal.held(Map.of()).isEmpty());
        assertEquals(StoryJournal.TaskState.NOT_STARTED, journal.taskViews(Map.of()).get(1).state());
        assertEquals("Find parcel", journal.taskViews(Map.of()).getFirst().objective());
        var acquired = Map.of("taken", true);
        assertEquals(2, journal.held(acquired).size());
        assertEquals("Deliver parcel", journal.taskViews(acquired).getFirst().objective());
        var delivered = Map.of("taken", true, "delivered", true);
        assertTrue(journal.held(delivered).isEmpty());
        assertEquals(StoryJournal.TaskState.COMPLETE, journal.taskViews(delivered).getFirst().state());
        assertEquals(StoryJournal.TaskState.NOT_STARTED, journal.taskViews(delivered).get(1).state());
    }

    @Test void migrationOnlyFillsAbsentFlagsWithoutOverwritingExplicitState() {
        var migrated = new StoryJournal(journal.items(), journal.tasks(),
            List.of(new StoryJournal.Migration("delivered", "taken")));
        assertEquals(Map.of("delivered", true, "taken", true), migrated.migrate(Map.of("delivered", true)));
        assertEquals(Map.of("delivered", true, "taken", false),
            migrated.migrate(Map.of("delivered", true, "taken", false)));
        assertThrows(IllegalArgumentException.class, () ->
            migrated.validateState(migrated.migrate(Map.of("delivered", true, "taken", false))));
    }

    @Test void rejectUnknownReferencesAndImpossibleRestoredState() {
        journal.validateReferences(Set.of("taken", "delivered", "started", "side_done"));
        assertThrows(IllegalArgumentException.class, () -> journal.validateReferences(Set.of("taken")));
        assertThrows(IllegalArgumentException.class, () -> journal.validateState(Map.of("delivered", true)));
        assertThrows(IllegalArgumentException.class, () -> journal.validateState(Map.of("side_done", true)));
    }
}
