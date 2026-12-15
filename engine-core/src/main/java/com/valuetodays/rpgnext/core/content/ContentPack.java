package com.valuetodays.rpgnext.core.content;

import com.valuetodays.rpgnext.core.event.EventCatalog;
import java.util.Map;
import java.util.Objects;

/** Static content bundle; display names are separate from stable logical IDs. */
public record ContentPack(String title, String playerName, String initialMap,
                          EventCatalog catalog, Map<String, MapView> views) {
    public record MapView(String name, Map<String, String> npcNames) {
        public MapView {
            requireText(name);
            npcNames = Map.copyOf(npcNames);
            npcNames.values().forEach(ContentPack::requireText);
        }
    }

    public ContentPack {
        requireText(title);
        requireText(playerName);
        requireText(initialMap);
        Objects.requireNonNull(catalog);
        catalog.map(initialMap);
        views = Map.copyOf(views);
        if (!views.keySet().equals(catalog.maps().keySet())) {
            throw new IllegalArgumentException("Map presentation keys differ from catalog");
        }
        for (var entry : views.entrySet()) {
            if (!entry.getValue().npcNames().keySet().equals(catalog.map(entry.getKey()).npcSpawns().keySet())) {
                throw new IllegalArgumentException("NPC presentation keys differ: " + entry.getKey());
            }
        }
    }

    private static void requireText(String value) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("Missing content text");
        }
    }
}
