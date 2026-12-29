package com.valuetodays.rpgnext.core.content;

import com.valuetodays.rpgnext.core.event.EventCatalog;
import com.valuetodays.rpgnext.core.event.SceneActorIdentities;
import java.util.Map;
import java.util.Objects;

/** Map/event portion of a chapter content pack, before battle and inventory composition. */
public record ChapterOneMapContent(String title, String playerName, String initialMap,
                                   EventCatalog catalog, Map<String, ContentPack.MapView> views, StoryJournal journal,
                                   SceneEnvironment environment, SceneActorIdentities actorIdentities,
                                   MapObjectCatalog objects, StaticNpcRelocations staticNpcRelocations) {
    public ChapterOneMapContent(String title, String playerName, String initialMap,
                               EventCatalog catalog, Map<String, ContentPack.MapView> views, StoryJournal journal,
                               SceneEnvironment environment, SceneActorIdentities actorIdentities, MapObjectCatalog objects) {
        this(title, playerName, initialMap, catalog, views, journal, environment, actorIdentities, objects,
            StaticNpcRelocations.empty());
    }
    public ChapterOneMapContent(String title, String playerName, String initialMap,
                               EventCatalog catalog, Map<String, ContentPack.MapView> views,
                               StoryJournal journal, SceneEnvironment environment, SceneActorIdentities actorIdentities) {
        this(title, playerName, initialMap, catalog, views, journal, environment, actorIdentities, MapObjectCatalog.empty());
    }
    public ChapterOneMapContent(String title, String playerName, String initialMap,
                               EventCatalog catalog, Map<String, ContentPack.MapView> views) {
        this(title, playerName, initialMap, catalog, views, StoryJournal.empty(), SceneEnvironment.empty());
    }

    public ChapterOneMapContent(String title, String playerName, String initialMap,
                               EventCatalog catalog, Map<String, ContentPack.MapView> views, StoryJournal journal) {
        this(title, playerName, initialMap, catalog, views, journal, SceneEnvironment.empty());
    }

    public ChapterOneMapContent(String title, String playerName, String initialMap,
                               EventCatalog catalog, Map<String, ContentPack.MapView> views,
                               StoryJournal journal, SceneEnvironment environment) {
        this(title, playerName, initialMap, catalog, views, journal, environment, SceneActorIdentities.empty());
    }

    public ChapterOneMapContent withActorIdentities(Map<String, String> bindings) {
        return new ChapterOneMapContent(title, playerName, initialMap, catalog, views, journal,
            environment, new SceneActorIdentities(bindings), objects, staticNpcRelocations);
    }

    public ChapterOneMapContent {
        requireText(title);
        requireText(playerName);
        requireText(initialMap);
        Objects.requireNonNull(catalog);
        Objects.requireNonNull(journal);
        Objects.requireNonNull(environment);
        Objects.requireNonNull(actorIdentities).validateCatalog(catalog);
        Objects.requireNonNull(objects).validateCatalog(catalog);
        Objects.requireNonNull(staticNpcRelocations).validateCatalog(catalog, actorIdentities);
        views = Map.copyOf(views);
        catalog.map(initialMap);
        journal.route().validateCatalog(catalog);
        journal.validateObstacleFlags(catalog.obstacleFlags());
        for (var task : journal.tasks()) {
            if (task.plan() != null) {
                task.plan().validateWriters(catalog, task);
            }
        }
        if (!views.keySet().equals(catalog.maps().keySet())) {
            throw new IllegalArgumentException("Chapter map presentation keys differ from catalog");
        }
    }

    private static void requireText(String value) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("Missing chapter map content text");
        }
    }
}
