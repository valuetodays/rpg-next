package com.valuetodays.rpgnext.gdx;

import com.valuetodays.rpgnext.core.content.ChapterOneMapContent;
import com.valuetodays.rpgnext.core.content.ContentLoader;
import com.valuetodays.rpgnext.core.content.ContentPack;
import com.valuetodays.rpgnext.core.content.GameSession;
import com.valuetodays.rpgnext.core.event.EventDefinition.*;
import static com.valuetodays.rpgnext.core.event.EventDefinition.writtenFlags;
import static com.valuetodays.rpgnext.core.event.EventDefinition.expandedActions;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/** One explicitly selected content source; never mixes external and bundled files. */
record StoryContentBundle(Manifest manifest, ContentPack base, ChapterOneMapContent chapter,
                          ChapterOneTiledMaps maps, StoryArtPlan art, TiledAtlasAssets atlases, ActorSpriteAssets actorSprites,
                          BattleEffectAssets battleEffects, StoryAudioAssets audioAssets, BattleActorAssets battleActors,
                          StaticImageAssets staticImages, OpeningPlan opening,
                          Map<String, List<ChapterPortals.Marker>> portals) {
    static final String MANIFEST = "content-pack.properties";

    @FunctionalInterface
    interface Source {
        InputStream open(String path) throws IOException;
    }

    record Manifest(String revision, String base, String chapter, String art,
                    Map<String, String> maps, List<String> assets, Map<String, String> rules, String presentation, String opening) {
        Manifest(String revision, String base, String chapter, String art,
                 Map<String, String> maps, List<String> assets) {
            this(revision, base, chapter, art, maps, assets, Map.of(), null, null);
        }

        Manifest(String revision, String base, String chapter, String art,
                 Map<String, String> maps, List<String> assets, Map<String, String> rules) {
            this(revision, base, chapter, art, maps, assets, rules, null, null);
        }

        Manifest {
            maps = java.util.Collections.unmodifiableMap(new LinkedHashMap<>(maps));
            assets = List.copyOf(assets);
            rules = Map.copyOf(rules);
        }

        List<String> files() {
            var paths = new ArrayList<>(List.of(MANIFEST, base, chapter, art));
            rules.entrySet().stream().sorted(Map.Entry.comparingByKey()).forEach(e -> paths.add(e.getValue()));
            if (presentation != null) {
                paths.add(presentation);
            }
            if (opening != null) {
                paths.add(opening);
            }
            paths.addAll(maps.values());
            paths.addAll(assets);
            return List.copyOf(paths);
        }
    }

    static Source bundled(ClassLoader loader) {
        Objects.requireNonNull(loader);
        return path -> {
            validatePath(path);
            var input = loader.getResourceAsStream(path);
            if (input == null) {
                throw new IOException("Missing bundled content: " + path);
            }
            return input;
        };
    }

    static Source directory(Path directory) throws IOException {
        Path root = directory.toRealPath();
        if (!Files.isDirectory(root)) {
            throw new IOException("Not a content directory: " + root);
        }
        return path -> {
            validatePath(path);
            Path file = root.resolve(path).toRealPath();
            if (!file.startsWith(root) || !Files.isRegularFile(file)) {
                throw new IOException("Content file outside root or not regular: " + path);
            }
            return Files.newInputStream(file);
        };
    }

    private static void validatePath(String path) {
        if (path == null || path.isEmpty()) {
            throw new IllegalArgumentException("Missing content path");
        }
        for (String segment : path.split("/", -1)) {
            if (!segment.matches("[A-Za-z0-9_.-]+") || segment.equals(".") || segment.equals("..")) {
                throw new IllegalArgumentException("Invalid relative content path: " + path);
            }
        }
    }

    private static String take(Map<String, String> values, String key) {
        String value = values.remove(key);
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("Missing manifest key: " + key);
        }
        return value;
    }

    static Manifest manifest(Source source) throws IOException {
        var values = new LinkedHashMap<String, String>();
        try (var reader = new BufferedReader(new InputStreamReader(source.open(MANIFEST), StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                if (line.isBlank() || line.stripLeading().startsWith("#")) {
                    continue;
                }
                int separator = line.indexOf('=');
                if (separator < 1) {
                    throw new IllegalArgumentException("Expected manifest key=value");
                }
                String key = line.substring(0, separator).strip();
                String value = line.substring(separator + 1).strip();
                if (!key.matches("[A-Za-z0-9_.-]+") || values.putIfAbsent(key, value) != null) {
                    throw new IllegalArgumentException("Invalid or duplicate manifest key: " + key);
                }
            }
        }
        if (!"1".equals(take(values, "format")) || !"1".equals(take(values, "engineApi"))) {
            throw new IllegalArgumentException("Unsupported content format or engine API");
        }
        if (!"rpg-next".equals(take(values, "packId"))) {
            throw new IllegalArgumentException("Unsupported game identity");
        }
        String revision = take(values, "revision");
        if (!revision.matches("[A-Za-z0-9_.-]{1,80}")) {
            throw new IllegalArgumentException("Invalid content revision");
        }
        String base = take(values, "base");
        String chapter = take(values, "chapter");
        String art = take(values, "art");
        String presentation = values.containsKey("presentation") ? take(values, "presentation") : null;
        String opening = values.containsKey("opening") ? take(values, "opening") : null;
        var maps = new LinkedHashMap<String, String>();
        for (String id : take(values, "maps").split(",", -1)) {
            if (!id.matches("[A-Za-z0-9_-]+") || maps.containsKey(id)) {
                throw new IllegalArgumentException("Invalid or duplicate map ID: " + id);
            }
            maps.put(id, take(values, "map." + id));
        }
        var assets = List.of(take(values, "assets").split(",", -1));
        var rules = new LinkedHashMap<String, String>();
        for (String category : ClassifiedRuleFiles.CATEGORIES) {
            String key = "rules." + category;
            if (values.containsKey(key)) {
                rules.put(category, take(values, key));
            }
        }
        if (!rules.isEmpty() && rules.size() != ClassifiedRuleFiles.CATEGORIES.size()) {
            throw new IllegalArgumentException("All classified rule files must be specified");
        }
        if (!values.isEmpty()) {
            throw new IllegalArgumentException("Unknown manifest keys: " + values.keySet());
        }
        var result = new Manifest(revision, base, chapter, art, maps, assets, rules, presentation, opening);
        var unique = new HashSet<String>();
        for (String path : result.files()) {
            validatePath(path);
            if (!unique.add(path.toLowerCase(java.util.Locale.ROOT))) {
                throw new IllegalArgumentException("Duplicate content path: " + path);
            }
        }
        return result;
    }

    static StoryContentBundle load(Path externalRoot) throws IOException {
        try {
            Source source = externalRoot == null
                ? bundled(StoryContentBundle.class.getClassLoader()) : directory(externalRoot);
            return load(source);
        } catch (IOException | RuntimeException failure) {
            throw new IOException("Invalid content pack at "
                + (externalRoot == null ? "bundled resources" : externalRoot.toAbsolutePath())
                + ": " + failure.getMessage(), failure);
        }
    }

    static StoryContentBundle load(Source source) throws IOException {
        var manifest = manifest(source);
        ContentPack base;
        try (var reader = new InputStreamReader(source.open(manifest.base()), StandardCharsets.UTF_8)) {
            base = manifest.rules().isEmpty() ? ContentLoader.loadChapterBase(reader)
                : ContentLoader.loadClassified(reader, ClassifiedRuleFiles.load(manifest.rules(), source));
        }
        var maps = ChapterOneTiledMaps.load(manifest.maps(), source);
        var opening = OpeningPlan.load(manifest.opening(), source, maps);
        ChapterOneMapContent chapter;
        try (var reader = new InputStreamReader(source.open(manifest.chapter()), StandardCharsets.UTF_8)) {
            chapter = ContentLoader.loadChapterMaps(reader, maps.spatialCatalog(), manifest.chapter());
        }
        StoryArtPlan art;
        try (var reader = new InputStreamReader(source.open(manifest.art()), StandardCharsets.UTF_8)) {
            art = manifest.presentation() == null ? StoryArtPlan.load(base, chapter, reader)
                : StoryArtPlan.load(base, chapter, reader, PresentationFile.load(manifest.presentation(), source));
        }
        // The same external bindings govern real map occupancy and sprite selection.
        chapter = chapter.withActorIdentities(art.actorIdentities());
        for (String path : manifest.assets()) {
            try (var input = source.open(path)) {
                if (input.read() == -1) {
                    throw new IOException("Empty content asset: " + path);
                }
            }
        }
        var atlases = TiledAtlasAssets.load(manifest, source, maps);
        var actorSprites = ActorSpriteAssets.load(art.spritePlan(), manifest, source);
        var battleEffects = BattleEffectAssets.load(art.battleEffects(), manifest, source);
        var audioAssets = StoryAudioAssets.load(art.audioPlan(), manifest, source);
        var battleActors = BattleActorAssets.load(art.battleActors(), manifest, source);
        var staticImages = StaticImageAssets.load(art.staticImages(), manifest, source);
        for (var object : chapter.objects().definitions()) {
            if (object.imageId() != null) {
                staticImages.require(object.imageId());
            }
            if (object.openedImageId() != null) {
                staticImages.require(object.openedImageId());
            }
        }
        validateReferences(base, chapter);
        for (var rule : chapter.environment().rules()) {
            validateEnvironmentAudio(art.audioPlan(), rule.music(), rule.ambience());
        }
        for (var catalog : List.of(base.catalog(), chapter.catalog())) {
            for (var map : catalog.maps().values()) {
                for (var event : map.events()) {
                    for (var action : expandedActions(event.actions())) {
                        if (action instanceof Say line) {
                            UiRichText.dialogue(line.text());
                        }
                        if (action instanceof Say line && line.portraitActor() != null
                            && !art.characterArt().knowsActor(line.portraitActor())) {
                            throw new IllegalArgumentException("Unknown dialogue portrait actor: " + line.portraitActor());
                        }
                        if (action instanceof ShowProp prop && prop.imageId() != null) {
                            staticImages.require(prop.imageId());
                        }
                        if (action instanceof PlayEffect effect) {
                            var clip = art.sceneArt().effect(effect.effectId());
                            if (effect.screen() != (clip.layer() == SceneArtPlan.Layer.SCREEN)) {
                                throw new IllegalArgumentException("Scene effect target/layer mismatch: " + effect.effectId());
                            }
                        }
                        if (action instanceof EnvironmentCue cue) {
                            validateEnvironmentAudio(art.audioPlan(), cue.music(), cue.ambience());
                        }
                        if (action instanceof PlaySound sound && !art.audioPlan().scenes().containsKey(sound.soundId())) {
                            throw new IllegalArgumentException("Unknown scene sound: " + sound.soundId());
                        }
                    }
                }
            }
        }
        var portals = ChapterPortals.collect(chapter, maps.spatialCatalog(), base.ending().flag());
        var session = GameSession.forChapter(base, chapter);
        session.newGame();
        if (session.mode() != GameSession.Mode.EXPLORING || !session.canSave()
            || !chapter.initialMap().equals(session.runtime().map().id())) {
            throw new IllegalArgumentException("Content failed new-game check");
        }
        return new StoryContentBundle(manifest, base, chapter, maps, art, atlases, actorSprites, battleEffects, audioAssets, battleActors, staticImages, opening, portals);
    }

    private static void validateEnvironmentAudio(StoryAudioAssets.Plan plan, String music, String ambience) {
        if (music != null && !music.equals("AUTO") && !music.equals("SILENT") && !plan.music().containsKey(music)) {
            throw new IllegalArgumentException("Unknown environment music: " + music);
        }
        if (ambience != null && !ambience.equals("AUTO") && !ambience.equals("SILENT") && !plan.ambience().containsKey(ambience)) {
            throw new IllegalArgumentException("Unknown environment ambience: " + ambience);
        }
    }

    private static void validateReferences(ContentPack base, ChapterOneMapContent chapter) {
        var flags = new HashSet<String>();
        for (var map : chapter.catalog().maps().values()) {
            for (var event : map.events()) {
                for (var action : event.actions()) {
                    if (action instanceof StartBattle battle) {
                        base.battle().encounter(battle.encounterId());
                    } else if (action instanceof OpenShop shop) {
                        base.inventory().shop(shop.shopId());
                    } else if (action instanceof GrantLoot loot) {
                        loot.items().keySet().forEach(base.inventory()::item);
                    }
                    flags.addAll(writtenFlags(action));
                }
            }
        }
        if (!flags.contains(base.ending().flag())) {
            throw new IllegalArgumentException("Missing chapter ending flag: " + base.ending().flag());
        }
    }

    /** Export a complete template, refusing to overwrite any existing directory. */
    static void exportBundled(Path destination) throws IOException {
        Source source = bundled(StoryContentBundle.class.getClassLoader());
        var manifest = manifest(source);
        // Validate before touching the destination.
        load(source);
        Path root = destination.toAbsolutePath().normalize();
        Files.createDirectory(root);
        try {
            for (String path : manifest.files()) {
                Path target = root.resolve(path);
                Files.createDirectories(target.getParent());
                try (var input = source.open(path)) {
                    Files.copy(input, target);
                }
            }
            load(root);
        } catch (IOException | RuntimeException failure) {
            try (var files = Files.walk(root)) {
                for (var path : files.sorted(java.util.Comparator.reverseOrder()).toList()) {
                    Files.deleteIfExists(path);
                }
            } catch (IOException cleanup) {
                failure.addSuppressed(cleanup);
            }
            throw failure;
        }
    }
}
