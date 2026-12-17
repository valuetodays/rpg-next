package com.valuetodays.rpgnext.gdx;

import com.valuetodays.rpgnext.core.content.ContentLoader;
import com.valuetodays.rpgnext.core.content.GameSession;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

class ClassifiedRuleFilesTest {
    @TempDir Path directory;

    private static void split(Path root) throws Exception {
        var manifest = StoryContentBundle.load(root).manifest();
        Path base = root.resolve(manifest.base());
        var retained = new ArrayList<String>();
        for (String line : Files.readAllLines(base)) {
            int separator = line.indexOf('=');
            if (separator < 1 || !ContentLoader.classifiedRuleKey(line.substring(0, separator).strip())) {
                retained.add(line);
            }
        }
        Files.write(base, retained);
        Path manifestPath = root.resolve(StoryContentBundle.MANIFEST);
        var extra = new StringBuilder("\n");
        for (String category : ClassifiedRuleFiles.CATEGORIES) {
            String path = "content/classified/" + category + ".json";
            Path target = root.resolve(path);
            Files.createDirectories(target.getParent());
            try (var input = ClassifiedRuleFilesTest.class.getResourceAsStream("/" + path)) {
                assertNotNull(input);
                Files.copy(input, target);
            }
            extra.append("rules.").append(category).append('=').append(path).append('\n');
        }
        Files.writeString(manifestPath, Files.readString(manifestPath) + extra);
    }

    @Test void equivalentClassifiedFilesRetainEveryRuleAndSaveIdentity() throws Exception {
        Path root = directory.resolve("classified");
        StoryContentBundle.exportBundled(root);
        var legacy = StoryContentBundle.load(root);
        var originalBase = Files.readString(root.resolve(legacy.manifest().base()));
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
        split(root);
        var loaded = StoryContentBundle.load(root);
        assertEquals(4, loaded.manifest().rules().size());
        assertEquals(old, ClassifiedRuleFiles.load(loaded.manifest().rules(), StoryContentBundle.directory(root)));
        assertEquals(legacy.base().battle(), loaded.base().battle());
        assertEquals(legacy.base().inventory(), loaded.base().inventory());
        assertEquals(legacy.base().objectives(), loaded.base().objectives());
        var before = GameSession.forChapter(legacy.base(), legacy.chapter());
        before.newGame();
        var after = GameSession.forChapter(loaded.base(), loaded.chapter());
        after.restore(before.snapshot());
        assertEquals(before.snapshot(), after.snapshot());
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

    @Test void classifiedRulesRejectMissingDuplicateMixedUnknownAndInvalidReferences() throws Exception {
        Path root = directory.resolve("invalid");
        StoryContentBundle.exportBundled(root);
        split(root);
        var manifest = StoryContentBundle.load(root).manifest();
        Path manifestPath = root.resolve(StoryContentBundle.MANIFEST);
        String manifestText = Files.readString(manifestPath);
        Files.writeString(manifestPath, manifestText.replace("rules.skills=content/classified/skills.json\n", ""));
        assertThrows(IOException.class, () -> StoryContentBundle.load(root));
        Files.writeString(manifestPath, manifestText.replace("rules.skills=content/classified/skills.json",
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
