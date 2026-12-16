package com.valuetodays.rpgnext.core.content;

import com.valuetodays.rpgnext.core.event.EventMap;
import com.valuetodays.rpgnext.core.event.EventDefinition.FlagCondition;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/** Read-only presentation policy derived from committed story state and the active scene. */
public record SceneEnvironment(Set<String> outdoorMaps, List<Rule> rules) {
    public enum Weather { CLEAR, LIGHT_RAIN, RAIN }
    public enum Light { DAY, NIGHT }

    public record State(Weather weather, Light light, boolean outdoors) {
        public State {
            Objects.requireNonNull(weather);
            Objects.requireNonNull(light);
        }

        public Weather visibleWeather() {
            return outdoors ? weather : Weather.CLEAR;
        }
    }

    /** Optional event scope is a map/event pair; ordered rules use the first match. */
    public record Rule(String id, String mapId, String eventId, List<FlagCondition> conditions,
                       Weather weather, Light light, int fromAction) {
        public Rule(String id, String mapId, String eventId, List<FlagCondition> conditions,
                    Weather weather, Light light) {
            this(id, mapId, eventId, conditions, weather, light, 1);
        }

        public Rule {
            if (fromAction < 1 || (mapId == null && fromAction != 1)) {
                throw new IllegalArgumentException("Invalid environment action threshold: " + id);
            }
            if (id == null || id.isBlank() || (mapId == null) != (eventId == null)
                || (mapId != null && (mapId.isBlank() || eventId.isBlank()))) {
                throw new IllegalArgumentException("Invalid environment rule identity");
            }
            conditions = List.copyOf(conditions);
            if (conditions.stream().map(FlagCondition::flagId).distinct().count() != conditions.size()) {
                throw new IllegalArgumentException("Duplicate environment condition: " + id);
            }
            Objects.requireNonNull(weather);
            Objects.requireNonNull(light);
        }

        boolean matches(String activeMap, String activeEvent, int activeAction, Map<String, Boolean> flags) {
            return (mapId == null || (mapId.equals(activeMap) && eventId.equals(activeEvent)
                && activeAction >= fromAction))
                && conditions.stream().allMatch(c -> flags.getOrDefault(c.flagId(), false) == c.expected());
        }
    }

    public SceneEnvironment {
        outdoorMaps = Set.copyOf(outdoorMaps);
        rules = List.copyOf(rules);
        var ids = new HashSet<String>();
        for (int i = 0; i < rules.size(); i++) {
            var rule = rules.get(i);
            if (!ids.add(rule.id()) || (rule.mapId() == null && rule.conditions().isEmpty() && i != rules.size() - 1)) {
                throw new IllegalArgumentException("Duplicate or unreachable environment rule: " + rule.id());
            }
        }
    }

    public static SceneEnvironment empty() {
        return new SceneEnvironment(Set.of(), List.of());
    }

    public State resolve(String mapId, String eventId, Map<String, Boolean> flags) {
        return resolve(mapId, eventId, eventId == null ? 0 : 1, flags);
    }

    public State resolve(String mapId, String eventId, int activeAction, Map<String, Boolean> flags) {
        boolean outdoors = outdoorMaps.contains(mapId);
        for (var rule : rules) {
            if (rule.matches(mapId, eventId, activeAction, flags)) {
                return new State(rule.weather(), rule.light(), outdoors);
            }
        }
        return new State(Weather.CLEAR, Light.DAY, outdoors);
    }

    public void validateReferences(Map<String, EventMap> maps, Set<String> flags) {
        if (!maps.keySet().containsAll(outdoorMaps)) {
            throw new IllegalArgumentException("Unknown outdoor environment map");
        }
        for (var rule : rules) {
            if (rule.mapId() != null && (!maps.containsKey(rule.mapId())
                || maps.get(rule.mapId()).events().stream().noneMatch(e -> e.id().equals(rule.eventId())))) {
                throw new IllegalArgumentException("Unknown environment event: " + rule.id());
            }
            if (rule.mapId() != null && maps.get(rule.mapId()).events().stream()
                .filter(event -> event.id().equals(rule.eventId()))
                .noneMatch(event -> event.actions().size() >= rule.fromAction())) {
                throw new IllegalArgumentException("Environment action threshold outside event: " + rule.id());
            }
            for (var condition : rule.conditions()) {
                if (!flags.contains(condition.flagId())) {
                    throw new IllegalArgumentException("Unknown environment flag: " + condition.flagId());
                }
            }
        }
    }
}
