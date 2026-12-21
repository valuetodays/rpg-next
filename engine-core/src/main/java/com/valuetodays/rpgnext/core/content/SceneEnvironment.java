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

    public static final String AUTO = "AUTO";
    public static final String SILENT = "SILENT";

    public static String audioId(String id) {
        if (id == null || !id.matches("[A-Za-z0-9_-]{1,80}")) {
            throw new IllegalArgumentException("Invalid environment audio ID: " + id);
        }
        return id;
    }

    public record State(Weather weather, Light light, boolean outdoors, String music, String ambience) {
        public State(Weather weather, Light light, boolean outdoors) {
            this(weather, light, outdoors, AUTO, AUTO);
        }

        public State apply(com.valuetodays.rpgnext.core.event.EventDefinition.EnvironmentCue cue) {
            if (cue == null || cue.reset()) {
                return this;
            }
            return new State(cue.weather() == null ? weather : cue.weather(),
                cue.light() == null ? light : cue.light(), outdoors,
                cue.music() == null ? music : cue.music(), cue.ambience() == null ? ambience : cue.ambience());
        }

        public State {
            Objects.requireNonNull(weather);
            Objects.requireNonNull(light);
            audioId(music);
            audioId(ambience);
        }

        public Weather visibleWeather() {
            return outdoors ? weather : Weather.CLEAR;
        }
    }

    /** Optional map or event scope; ordered rules use the first match. */
    public record Rule(String id, String mapId, String eventId, List<FlagCondition> conditions,
                       Weather weather, Light light, int fromAction, String music, String ambience) {
        public Rule(String id, String mapId, String eventId, List<FlagCondition> conditions,
                    Weather weather, Light light) {
            this(id, mapId, eventId, conditions, weather, light, 1, AUTO, AUTO);
        }

        public Rule(String id, String mapId, String eventId, List<FlagCondition> conditions,
                    Weather weather, Light light, int fromAction) {
            this(id, mapId, eventId, conditions, weather, light, fromAction, AUTO, AUTO);
        }

        public Rule {
            if (fromAction < 1 || (eventId == null && fromAction != 1)) {
                throw new IllegalArgumentException("Invalid environment action threshold: " + id);
            }
            if (id == null || id.isBlank() || (eventId != null && mapId == null)
                || (mapId != null && mapId.isBlank()) || (eventId != null && eventId.isBlank())) {
                throw new IllegalArgumentException("Invalid environment rule identity");
            }
            conditions = List.copyOf(conditions);
            if (conditions.stream().map(FlagCondition::flagId).distinct().count() != conditions.size()) {
                throw new IllegalArgumentException("Duplicate environment condition: " + id);
            }
            Objects.requireNonNull(weather);
            Objects.requireNonNull(light);
            audioId(music);
            audioId(ambience);
        }

        boolean matches(String activeMap, String activeEvent, int activeAction, Map<String, Boolean> flags) {
            return (mapId == null || mapId.equals(activeMap))
                && (eventId == null || (eventId.equals(activeEvent) && activeAction >= fromAction))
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
                return new State(rule.weather(), rule.light(), outdoors, rule.music(), rule.ambience());
            }
        }
        return new State(Weather.CLEAR, Light.DAY, outdoors);
    }

    public void validateReferences(Map<String, EventMap> maps, Set<String> flags) {
        if (!maps.keySet().containsAll(outdoorMaps)) {
            throw new IllegalArgumentException("Unknown outdoor environment map");
        }
        for (var rule : rules) {
            if (rule.mapId() != null && !maps.containsKey(rule.mapId())) {
                throw new IllegalArgumentException("Unknown environment map: " + rule.id());
            }
            if (rule.eventId() != null && maps.get(rule.mapId()).events().stream().noneMatch(e -> e.id().equals(rule.eventId()))) {
                throw new IllegalArgumentException("Unknown environment event: " + rule.id());
            }
            if (rule.eventId() != null && maps.get(rule.mapId()).events().stream()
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
