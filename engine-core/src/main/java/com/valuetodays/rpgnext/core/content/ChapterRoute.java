package com.valuetodays.rpgnext.core.content;

import com.valuetodays.rpgnext.core.event.EventCatalog;
import com.valuetodays.rpgnext.core.event.EventDefinition.*;
import com.valuetodays.rpgnext.core.event.GameProgress.EventKey;
import com.valuetodays.rpgnext.core.event.RuntimeCoordinator;
import java.util.HashSet;
import java.util.List;

/** Main tasks in author order. Each later task owns one persisted ONCE opening. */
public record ChapterRoute(List<Entry> entries, String endingMessage) {
    public record Entry(StoryJournal.Task task, TransferMap transfer) {
        EventKey key() {
            return new EventKey(transfer.mapId(), transfer.nextEvent());
        }
    }

    public ChapterRoute {
        entries = List.copyOf(entries);
        if (!entries.isEmpty() && (endingMessage == null || endingMessage.isBlank())) {
            throw new IllegalArgumentException("Missing story.endingMessage");
        }
    }

    public static ChapterRoute single() {
        return new ChapterRoute(List.of(), "");
    }

    private static String finish(StoryJournal.Task task) {
        return task.steps().getLast().doneFlag();
    }

    void validateTasks(List<StoryJournal.Task> tasks) {
        var mains = tasks.stream().filter(StoryJournal.Task::main).toList();
        if (tasks.isEmpty() && entries.isEmpty()) {
            return;
        }
        if (mains.size() != entries.size() + 1) {
            throw new IllegalArgumentException("Invalid main task count");
        }
        var keys = new HashSet<EventKey>();
        var flags = new HashSet<String>();
        for (int i = 0; i < mains.size() && !entries.isEmpty(); i++) {
            var task = mains.get(i);
            for (var step : task.steps()) {
                if (!flags.add(step.doneFlag())) {
                    throw new IllegalArgumentException("Reused chapter step: " + step.doneFlag());
                }
            }
            if (i > 0) {
                var entry = entries.get(i - 1);
                if (!entry.task().equals(task) || !finish(mains.get(i - 1)).equals(task.startFlag())
                    || !keys.add(entry.key())) {
                    throw new IllegalArgumentException("Invalid chapter link: " + task.id());
                }
            }
        }
    }

    void validateCatalog(EventCatalog catalog) {
        for (var entry : entries) {
            var transfer = entry.transfer();
            var map = catalog.map(transfer.mapId());
            map.initialPositions(transfer.spawn());
            map.requireObstacleFree(transfer.spawn(), "chapter entry " + entry.key());
            var opener = map.events().stream().filter(e -> e.id().equals(transfer.nextEvent()))
                .findFirst().orElseThrow(() -> new IllegalArgumentException("Unknown opener: " + entry.key()));
            if (opener.repeat() != Repeat.ONCE || !(opener.triggers().getFirst() instanceof SceneContinuation)
                || !opener.conditions().isEmpty() || opener.actions().stream().anyMatch(action ->
                    !(action instanceof Say || action instanceof Wait || action instanceof PlaySound))) {
                throw new IllegalArgumentException("Expected unconditional ONCE presentation: " + entry.key());
            }
            for (var source : catalog.maps().values()) {
                for (var event : source.events()) {
                    for (var action : event.actions()) {
                        if (action instanceof TransferMap other && other.mapId().equals(map.id())
                            && opener.id().equals(other.nextEvent())) {
                            throw new IllegalArgumentException("Shared chapter opener: " + entry.key());
                        }
                    }
                }
            }
        }
    }

    String endingFlag(String original) {
        if (entries.isEmpty()) {
            return original;
        }
        if (!entries.getFirst().task().startFlag().equals(original)) {
            throw new IllegalArgumentException("First chapter must preserve ending flag: " + original);
        }
        return finish(entries.getLast().task());
    }

    boolean hasPendingEntry(RuntimeCoordinator.Snapshot world) {
        return entries.stream().anyMatch(entry -> world.flags().getOrDefault(entry.task().startFlag(), false)
            && !world.completedOnce().contains(entry.key()));
    }

    /** Validate the whole persisted prefix before publishing a new map. */
    String resume(RuntimeCoordinator world, String terminal) {
        var progress = world.progress();
        var completed = progress.completedOnce();
        Entry pending = null;
        String next = entries.isEmpty() ? terminal : entries.getFirst().task().startFlag();
        for (var entry : entries) {
            boolean unlocked = progress.flag(entry.task().startFlag());
            boolean entered = completed.contains(entry.key());
            if (entered && !unlocked || !entered && entry.task().steps().stream()
                .anyMatch(step -> progress.flag(step.doneFlag()))) {
                throw new IllegalArgumentException("Inconsistent chapter history: " + entry.task().id());
            }
            if (unlocked) {
                if (pending != null || !next.equals(entry.task().startFlag())) {
                    throw new IllegalArgumentException("Skipped chapter: " + entry.task().id());
                }
                next = finish(entry.task());
                if (!entered) {
                    pending = entry;
                }
            }
        }
        if (pending != null) {
            world.enterChapter(pending.transfer());
        }
        return next;
    }
}

