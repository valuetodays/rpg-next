package com.valuetodays.rpgnext.gdx;

import java.util.HashMap;
import java.util.Map;
import java.util.Properties;
import java.util.Set;

/** Stable character identities bind optional static images; never infer from a display name. */
final class CharacterArtPlan {
    static final String DEFAULT_EXPRESSION = "NEUTRAL";

    record Definition(Map<String, String> portraits, String illustration) {
        Definition {
            portraits = Map.copyOf(portraits);
            if (!portraits.isEmpty() && !portraits.containsKey(DEFAULT_EXPRESSION)) {
                throw new IllegalArgumentException("Character portrait variants require NEUTRAL");
            }
            if (portraits.isEmpty() && illustration == null) {
                throw new IllegalArgumentException("Empty character art binding");
            }
        }
    }

    private final Set<String> known;
    private final Map<String, Definition> definitions;

    private CharacterArtPlan(Set<String> known, Map<String, Definition> definitions) {
        this.known = Set.copyOf(known);
        this.definitions = Map.copyOf(definitions);
    }

    static CharacterArtPlan parse(Properties p, Set<String> known,
                                  Map<String, StaticImageAssets.Definition> images) {
        var definitions = new HashMap<String, Definition>();
        Object list = p.remove("characterArt");
        if (list == null) {
            return new CharacterArtPlan(known, definitions);
        }
        for (String actor : list.toString().split(",", -1)) {
            if (!actor.matches("[A-Za-z0-9_-]{1,80}") || !known.contains(actor) || definitions.containsKey(actor)) {
                throw new IllegalArgumentException("Unknown or duplicate character art identity: " + actor);
            }
            String prefix = "characterArt." + actor + ".";
            String portraitPrefix = prefix + "portrait.";
            var portraits = new HashMap<String, String>();
            for (String key : p.stringPropertyNames()) {
                if (!key.startsWith(portraitPrefix)) {
                    continue;
                }
                String expression = key.substring(portraitPrefix.length());
                if (!expression.matches("[A-Za-z0-9_-]{1,80}") || portraits.size() >= 64) {
                    throw new IllegalArgumentException("Invalid character portrait expression: " + expression);
                }
                portraits.put(expression, requireImage(images, p.remove(key).toString()));
            }
            Object illustration = p.remove(prefix + "illustration");
            definitions.put(actor, new Definition(portraits,
                illustration == null ? null : requireImage(images, illustration.toString())));
        }
        return new CharacterArtPlan(known, definitions);
    }

    private static String requireImage(Map<String, StaticImageAssets.Definition> images, String id) {
        if (!images.containsKey(id)) {
            throw new IllegalArgumentException("Unknown character static image: " + id);
        }
        return id;
    }

    boolean knowsActor(String actor) {
        return actor != null && known.contains(actor);
    }

    String portrait(String actor, String expression) {
        var definition = actor == null ? null : definitions.get(actor);
        if (definition == null || definition.portraits().isEmpty()) {
            return null;
        }
        String neutral = definition.portraits().get(DEFAULT_EXPRESSION);
        return expression == null ? neutral : definition.portraits().getOrDefault(expression, neutral);
    }

    record SpeakerArt(String image, boolean bust) {}

    SpeakerArt speaker(String actor, String expression) {
        String full = illustration(actor);
        var definition = actor == null ? null : definitions.get(actor);
        boolean expressive = expression != null && !DEFAULT_EXPRESSION.equals(expression)
            && definition != null && definition.portraits().containsKey(expression);
        if (full != null && !expressive) {
            return new SpeakerArt(full, true);
        }
        String image = portrait(actor, expression);
        return image == null ? null : new SpeakerArt(image, false);
    }

    String illustration(String actor) {
        var definition = actor == null ? null : definitions.get(actor);
        return definition == null ? null : definition.illustration();
    }
}
