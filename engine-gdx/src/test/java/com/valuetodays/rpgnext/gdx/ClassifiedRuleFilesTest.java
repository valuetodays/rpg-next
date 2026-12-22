package com.valuetodays.rpgnext.gdx;

import com.valuetodays.rpgnext.core.content.ContentLoader;
import com.valuetodays.rpgnext.core.content.GameSession;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

class ClassifiedRuleFilesTest {
    @TempDir Path directory;

    /** Reconstruct the legacy revision using the frozen core scenario, not the new JSON. */
    static void exportLegacy(Path root) throws Exception {
        StoryContentBundle.exportBundled(root);
        var manifest = StoryContentBundle.load(root).manifest();
        Path oldBase = root.resolve("content/prologue.properties");
        try (var input = ContentLoader.class.getResourceAsStream("/content/prologue.properties")) {
            assertNotNull(input);
            Files.copy(input, oldBase);
        }
        Path manifestPath = root.resolve(StoryContentBundle.MANIFEST);
        String oldManifest = Files.readString(manifestPath)
            .replace("revision=" + manifest.revision(), "revision=chapter-01-v1")
            .replace("base=" + manifest.base(), "base=content/prologue.properties");
        oldManifest = oldManifest.lines().filter(line -> !line.startsWith("rules."))
            .collect(java.util.stream.Collectors.joining("\n", "", "\n"));
        Files.writeString(manifestPath, oldManifest);
        Files.delete(root.resolve(manifest.base()));
        for (String path : manifest.rules().values()) {
            Files.delete(root.resolve(path));
        }
    }

    @Test void equivalentClassifiedFilesRetainEveryRuleAndSaveIdentity() throws Exception {
        Path legacyRoot = directory.resolve("legacy");
        exportLegacy(legacyRoot);
        var legacy = StoryContentBundle.load(legacyRoot);
        var originalBase = Files.readString(legacyRoot.resolve(legacy.manifest().base()));
        Path root = directory.resolve("classified");
        StoryContentBundle.exportBundled(root);
        var old = new LinkedHashMap<String, String>();
        for (String line : originalBase.lines().toList()) {
            if (line.isBlank() || line.stripLeading().startsWith("#")) {
                continue;
            }
            int separator = line.indexOf('=');
            String key = line.substring(0, separator).strip();
            if (ContentLoader.classifiedRuleKey(key)) {
                old.put(key, line.substring(separator + 1).strip());
            }
        }
        var loaded = StoryContentBundle.load(root);
        assertTrue(legacy.manifest().rules().isEmpty());
        assertEquals("chapter-01-classified-v1", loaded.manifest().revision());
        assertEquals(290, old.size());
        assertEquals(4, loaded.manifest().rules().size());
        var classified = new LinkedHashMap<>(ClassifiedRuleFiles.load(loaded.manifest().rules(), StoryContentBundle.directory(root)));
        assertEquals("char_a", classified.remove("hero.characterId"));
        assertEquals("char_b", classified.remove("companion.healer.characterId"));
        assertEquals(old, classified);
        assertEquals(legacy.base().battle().heroGrowth(), loaded.base().battle().heroGrowth());
        assertEquals(legacy.base().battle().companions(), loaded.base().battle().companions());
        assertEquals(legacy.base().battle().encounters(), loaded.base().battle().encounters());
        assertTrue(legacy.base().battle().identities().growthKeys().isEmpty());
        assertEquals(java.util.Map.of("char_a", "player", "char_b", "healer"),
            loaded.base().battle().identities().growthKeys());
        assertEquals(legacy.base().inventory(), loaded.base().inventory());
        assertEquals(legacy.base().objectives(), loaded.base().objectives());
        var before = GameSession.forChapter(legacy.base(), legacy.chapter());
        before.newGame();
        var after = GameSession.forChapter(loaded.base(), loaded.chapter());
        after.restore(before.snapshot());
        assertEquals(before.snapshot(), after.snapshot());
        assertTrue(after.isActiveIdentity("char_a"));
        assertFalse(after.isActiveIdentity("char_b"));
        assertTrue(after.characterByIdentity("char_b").isEmpty());
        assertTrue(loaded.manifest().files().containsAll(loaded.manifest().rules().values()));

        Path skills = root.resolve(loaded.manifest().rules().get("skills"));
        String original = Files.readString(skills);
        String changed = original.replace("\"power\": 7", "\"power\": 9");
        assertNotEquals(original, changed);
        Files.writeString(skills, changed);
        var modified = StoryContentBundle.load(root);
        assertEquals(9, modified.base().battle().heroGrowth().skills(0).getFirst().power());
        assertEquals(7, legacy.base().battle().heroGrowth().skills(0).getFirst().power());
        assertEquals(7, StoryContentBundle.load((Path) null).base().battle().heroGrowth().skills(0).getFirst().power());
    }

    @Test void identityFieldsAreOptionalAndInvalidBindingsAreRejected() throws Exception {
        Path root = directory.resolve("identity");
        StoryContentBundle.exportBundled(root);
        var bundle = StoryContentBundle.load(root);
        Path file = root.resolve(bundle.manifest().rules().get("growth"));
        String original = Files.readString(file);
        for (String invalid : List.of(original.replace("char_b", "char_a"),
            original.replace("char_b", "char_2"), original.replace("char_b", "liuqinghe"))) {
            assertNotEquals(original, invalid);
            Files.writeString(file, invalid);
            assertThrows(IOException.class, () -> StoryContentBundle.load(root));
        }
        String old = original.lines().filter(line -> !line.contains("\"characterId\""))
            .collect(java.util.stream.Collectors.joining("\n", "", "\n"));
        Files.writeString(file, old);
        var legacy = StoryContentBundle.load(root);
        assertTrue(legacy.base().battle().identities().growthKeys().isEmpty());
        assertEquals(bundle.base().battle().heroGrowth(), legacy.base().battle().heroGrowth());
        assertEquals(bundle.base().battle().companions(), legacy.base().battle().companions());
    }

    @Test void classifiedRulesRejectMissingDuplicateMixedUnknownAndInvalidReferences() throws Exception {
        Path root = directory.resolve("invalid");
        StoryContentBundle.exportBundled(root);
        var manifest = StoryContentBundle.load(root).manifest();
        Path manifestPath = root.resolve(StoryContentBundle.MANIFEST);
        String manifestText = Files.readString(manifestPath);
        String missing = manifestText.lines().filter(line -> !line.startsWith("rules.skills="))
            .collect(java.util.stream.Collectors.joining("\n", "", "\n"));
        assertFalse(missing.lines().anyMatch(line -> line.startsWith("rules.skills=")));
        assertTrue(manifestText.lines().anyMatch(line -> line.startsWith("rules.skills=")));
        Files.writeString(manifestPath, missing);
        assertThrows(IOException.class, () -> StoryContentBundle.load(root));
        Files.writeString(manifestPath, manifestText.replace("rules.skills=content/skills.json",
            "rules.skills=../skills.json"));
        assertThrows(IOException.class, () -> StoryContentBundle.load(root));
        Files.writeString(manifestPath, manifestText);
        Path base = root.resolve(manifest.base());
        String baseText = Files.readString(base);
        Files.writeString(base, baseText + "\nskill.slash.target=SINGLE_ENEMY\n");
        assertThrows(IOException.class, () -> StoryContentBundle.load(root));
        Files.writeString(base, baseText);

        Path skills = root.resolve(manifest.rules().get("skills"));
        String original = Files.readString(skills);
        for (String invalid : List.of(original.replace("\"format\": 1", "\"format\": 2"),
            original.replace("\"power\": 7", "\"power\": \"7\""),
            original.replace("\"power\": 7", "\"power\": 7, \"power\": 8"),
            original.replace("\"power\": 7", "\"power\": 7, \"extra\": 8"),
            original.replace("\"power\": 7", "\"power\": 7, \"target\": \"ALL_ALLIES\""),
            original.replace("\"id\": \"slash\"", "\"id\": \"wind\""),
            original.replace("\"id\": \"slash\"", "\"id\": \"missing\""))) {
            assertNotEquals(original, invalid);
            Files.writeString(skills, invalid);
            assertThrows(IOException.class, () -> StoryContentBundle.load(root));
        }
        Files.writeString(skills, original);
        Files.delete(skills);
        assertThrows(IOException.class, () -> StoryContentBundle.load(root));
    }
}
