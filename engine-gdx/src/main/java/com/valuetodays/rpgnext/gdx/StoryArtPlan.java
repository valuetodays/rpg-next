package com.valuetodays.rpgnext.gdx;

import com.valuetodays.rpgnext.core.GridMovement.Direction;
import com.valuetodays.rpgnext.core.content.ContentPack;
import com.valuetodays.rpgnext.core.content.ChapterOneMapContent;
import com.valuetodays.rpgnext.core.content.StoryJournal;
import com.valuetodays.rpgnext.core.event.EventCatalog;
import java.io.IOException;
import java.io.Reader;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Properties;

/** Pure presentation metadata; tests do not need a GL context. */
final class StoryArtPlan {
    enum Theme { VILLAGE, TRAIL, COURTYARD, SHRINE }
    enum Role { SWORD, HEALER, GUARD, ELDER, MERCHANT, WATCHER, CHILD, ENEMY, BOSS }

    private final Map<String, Theme> themes;
    private final Map<String, Role> roles;
    private final Map<String, String> actorIdentities;
    private final Map<String, String> actorNames;
    private final ActorSpriteAssets.Plan spritePlan;
    private final BattlePresentationPlan battlePresentation;
    private final Map<String, BattleEffectAssets.Clip> battleEffects;
    private final StoryAudioAssets.Plan audioPlan;
    private final Map<BattleActorAssets.Key, BattleActorAssets.Clip> battleActors;
    private final Map<String, StaticImageAssets.Definition> staticImages;
    private final CharacterArtPlan characterArt;
    private final IconArtPlan iconArt;
    private final SceneArtPlan sceneArt;
    private final DialogueStage dialogueStage;

    private StoryArtPlan(Map<String, Theme> themes, Map<String, Role> roles, Map<String, String> actorIdentities, Map<String, String> actorNames,
                         ActorSpriteAssets.Plan spritePlan,
                         BattlePresentationPlan battlePresentation, Map<String, BattleEffectAssets.Clip> battleEffects,
                         StoryAudioAssets.Plan audioPlan, Map<BattleActorAssets.Key, BattleActorAssets.Clip> battleActors,
                         Map<String, StaticImageAssets.Definition> staticImages, CharacterArtPlan characterArt,
                         IconArtPlan iconArt, SceneArtPlan sceneArt, DialogueStage dialogueStage) {
        this.themes = Map.copyOf(themes);
        this.roles = Map.copyOf(roles);
        this.actorIdentities = Map.copyOf(actorIdentities);
        this.actorNames = Map.copyOf(actorNames);
        this.spritePlan = spritePlan;
        this.battlePresentation = battlePresentation;
        this.battleEffects = Map.copyOf(battleEffects);
        this.audioPlan = audioPlan;
        this.battleActors = Map.copyOf(battleActors);
        this.staticImages = Map.copyOf(staticImages);
        this.characterArt = characterArt;
        this.iconArt = iconArt;
        this.sceneArt = sceneArt;
        this.dialogueStage = dialogueStage;
    }

    static StoryArtPlan load(ContentPack pack, Reader reader) throws IOException {
        return load(pack, pack.catalog(), StoryJournal.empty(), reader, null);
    }

    static StoryArtPlan load(ContentPack pack, ChapterOneMapContent chapter, Reader reader)
        throws IOException {
        return load(pack, chapter.catalog(), chapter.journal(), reader, null);
    }

    static StoryArtPlan load(ContentPack pack, ChapterOneMapContent chapter, Reader reader,
                             Map<String, String> presentation) throws IOException {
        return load(pack, chapter.catalog(), chapter.journal(), reader, presentation);
    }

    private static StoryArtPlan load(ContentPack pack, EventCatalog catalog, StoryJournal journal,
                                     Reader reader, Map<String, String> presentation) throws IOException {
        var p = new Properties() {
            @Override public synchronized Object put(Object key, Object value) {
                if (containsKey(key)) {
                    throw new IllegalArgumentException("Duplicate art key: " + key);
                }
                return super.put(key, value);
            }
        };
        p.load(reader);
        if (presentation != null) {
            if (p.stringPropertyNames().stream().anyMatch(PresentationFile::isPresentationKey)) {
                throw new IllegalArgumentException("Legacy and independent presentation keys cannot be mixed");
            }
            presentation.forEach(p::setProperty);
        }
        if (!"1".equals(p.remove("format"))) {
            throw new IllegalArgumentException("Unsupported art plan");
        }
        var themes = new HashMap<String, Theme>();
        var roles = new HashMap<String, Role>();
        var localActors = new java.util.HashSet<String>();
        localActors.add(com.valuetodays.rpgnext.core.event.EventMap.PLAYER_ID);
        for (var map : catalog.maps().values()) {
            themes.put(map.id(), Theme.valueOf(required(p, "map." + map.id())));
            localActors.addAll(map.npcSpawns().keySet());
        }
        var characterNames = new HashMap<String, String>();
        characterNames.put(pack.battle().heroGrowth().id(), pack.battle().heroGrowth().name());
        for (var member : pack.battle().companions()) {
            characterNames.put(member.growth().id(), member.growth().name());
        }
        var characterIds = characterNames.keySet();
        for (String character : characterIds) {
            readRole(p, roles, character);
        }
        var actorIdentities = new HashMap<String, String>();
        var actorNames = new HashMap<String, String>();
        for (String actor : localActors) {
            Object binding = p.remove("actorIdentity." + actor);
            if (binding == null) {
                readRole(p, roles, actor);
            } else {
                String identity = binding.toString();
                if (!characterIds.contains(identity) || characterIds.contains(actor)) {
                    throw new IllegalArgumentException("Invalid local actor identity: " + actor + " -> " + identity);
                }
                actorIdentities.put(actor, identity);
                actorNames.put(actor, characterNames.get(identity));
                roles.put(actor, roles.get(identity));
            }
        }
        if (!pack.battle().heroGrowth().id().equals(actorIdentities.get(com.valuetodays.rpgnext.core.event.EventMap.PLAYER_ID))) {
            throw new IllegalArgumentException("Map control actor must bind to the default hero identity");
        }
        for (var encounter : pack.battle().encounters().entrySet()) {
            readRole(p, roles, "encounter." + encounter.getKey());
            for (var enemy : encounter.getValue().enemies()) {
                readRole(p, roles, enemy.definition().id());
            }
        }
        var rawSprites = ActorSpriteAssets.Plan.parse(p, roles);
        var actorSprites = new HashMap<>(rawSprites.actorSprites());
        actorIdentities.forEach((actor, identity) -> {
            String sprite = rawSprites.actorSprites().get(identity);
            if (sprite != null) {
                actorSprites.putIfAbsent(actor, sprite);
            }
        });
        var spritePlan = new ActorSpriteAssets.Plan(rawSprites.definitions(), actorSprites, rawSprites.roleSprites());
        var battleEffects = BattleEffectAssets.parse(p);
        var battlePresentation = BattlePresentationPlan.parse(p, pack, battleEffects);
        var audioPlan = StoryAudioAssets.Plan.parse(p, pack);
        var battleActors = BattleActorAssets.parse(p, pack);
        var staticImages = StaticImageAssets.parse(p);
        var known = new java.util.HashSet<String>(roles.keySet());
        known.removeIf(id -> id.startsWith("encounter."));
        // A legacy base map may also introduce a valid identity; no display name inference.
        pack.catalog().maps().values().forEach(map -> known.addAll(map.npcSpawns().keySet()));
        var characterArt = CharacterArtPlan.parse(p, known, staticImages);
        var dialogueStage = DialogueStage.parse(p, catalog, characterArt, actorIdentities, staticImages);
        var iconArt = IconArtPlan.parse(p, pack, staticImages);
        var sceneArt = SceneArtPlan.parse(p, catalog, journal, staticImages);
        if (!p.isEmpty()) {
            throw new IllegalArgumentException("Unreferenced art keys: " + p.keySet());
        }
        // Phase-only IDs can reach the same strict role lookup as the opening lineup.
        // Resolve them last so required bindings stay required and shared IDs keep their role.
        for (var encounter : pack.battle().encounters().values()) {
            for (var phase : encounter.phases()) {
                for (var enemy : phase.enemies()) {
                    roles.putIfAbsent(enemy.definition().id(), Role.ENEMY);
                }
            }
        }
        return new StoryArtPlan(themes, roles, actorIdentities, actorNames, spritePlan, battlePresentation, battleEffects, audioPlan,
            battleActors, staticImages, characterArt, iconArt, sceneArt, dialogueStage);
    }

    private static void readRole(Properties p, Map<String, Role> roles, String id) {
        if (!roles.containsKey(id)) {
            roles.put(id, Role.valueOf(required(p, "actor." + id)));
        }
    }

    private static String required(Properties p, String key) {
        var value = p.remove(key);
        if (value == null) {
            throw new IllegalArgumentException("Missing art key: " + key);
        }
        return value.toString();
    }

    ActorSpriteAssets.Plan spritePlan() { return spritePlan; }
    BattlePresentationPlan battlePresentation() { return battlePresentation; }
    Map<String, BattleEffectAssets.Clip> battleEffects() { return battleEffects; }
    StoryAudioAssets.Plan audioPlan() { return audioPlan; }
    Map<BattleActorAssets.Key, BattleActorAssets.Clip> battleActors() { return battleActors; }
    Map<String, StaticImageAssets.Definition> staticImages() { return staticImages; }
    CharacterArtPlan characterArt() { return characterArt; }
    IconArtPlan iconArt() { return iconArt; }
    DialogueStage dialogueStage() { return dialogueStage; }
    SceneArtPlan sceneArt() { return sceneArt; }

    Map<String, String> actorIdentities() { return actorIdentities; }

    String identityForActor(String actor) {
        return actor == null ? null : actorIdentities.getOrDefault(actor, actor);
    }

    String actorName(String actor, String fallback) {
        return actorNames.getOrDefault(actor, fallback);
    }

    Theme theme(String id) { return Objects.requireNonNull(themes.get(id), id); }
    Role role(String id) { return Objects.requireNonNull(roles.get(id), id); }

    /** Idle frame is 0; moving frames alternate within one logical tile step. */
    static int walkFrame(boolean moving, double progress) {
        if (!Double.isFinite(progress) || progress < 0 || progress > 1) {
            throw new IllegalArgumentException("Invalid step progress");
        }
        if (!moving) {
            return 0;
        }
        return switch (Math.min(3, (int) (progress * 4))) {
            case 0 -> 1;
            case 1, 3 -> 0;
            default -> 2;
        };
    }

    record SpriteKey(Role role, Direction direction, int frame) {
        SpriteKey {
            Objects.requireNonNull(role);
            Objects.requireNonNull(direction);
            if (frame < 0 || frame > 2) {
                throw new IllegalArgumentException("Invalid sprite frame");
            }
        }
    }
}
