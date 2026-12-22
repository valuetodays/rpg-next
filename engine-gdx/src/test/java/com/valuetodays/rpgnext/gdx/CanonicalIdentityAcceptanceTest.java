package com.valuetodays.rpgnext.gdx;

import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonWriter;
import com.valuetodays.rpgnext.core.content.ContentLoader;
import com.valuetodays.rpgnext.core.content.GameSave;
import com.valuetodays.rpgnext.core.content.GameSession;
import com.valuetodays.rpgnext.core.content.SaveFile;
import com.valuetodays.rpgnext.core.item.ItemDefinition.Equipment;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;

class CanonicalIdentityAcceptanceTest {
    @TempDir Path directory;

    @Test void realChapterSaveSurvivesExternalCharacterRenameAndRollback() throws Exception {
        Path home = directory.resolve("home");
        String originalRevision = ContentInstallation.initialize(home);
        Path originalRoot = ContentInstallation.resolve(home);
        var originalBundle = StoryContentBundle.load(originalRoot);
        var playthrough = new ChapterOnePlaythroughTest.Playthrough(originalBundle);
        new ChapterOnePlaythroughTest().playToExit(playthrough, false, false, false, false);
        var saved = playthrough.game.snapshot();
        assertEquals(Set.of("char_a", "char_b"), saved.characters().keySet());
        assertTrue(saved.world().positions().containsKey("player"));
        assertFalse(saved.world().positions().containsKey("char_a"));
        Path originalSave = directory.resolve("chapter.sav");
        SaveFile.write(originalSave, saved);
        assertEquals(saved, SaveFile.read(originalSave));

        // Test-only names, not changes to the authored story or character design.
        Path source = directory.resolve("renamed");
        StoryContentBundle.exportBundled(source);
        replaceRequired(source.resolve(StoryContentBundle.MANIFEST),
            "revision=" + originalRevision, "revision=identity-rename-fixture");
        replaceRequired(source.resolve(originalBundle.manifest().base()), "player.name=沈舟", "player.name=沈远");
        replaceRequired(source.resolve(originalBundle.manifest().rules().get("growth")),
            "\"name\": \"柳清禾\"", "\"name\": \"柳知秋\"");
        assertEquals("identity-rename-fixture", ContentInstallation.install(home, source));
        assertEquals(originalRoot, ContentInstallation.resolve(home));
        ContentInstallation.activate(home, "identity-rename-fixture");
        var updatedBundle = StoryContentBundle.load(ContentInstallation.resolve(home));
        var updated = restore(updatedBundle, originalSave);
        assertNames(updatedBundle, updated, "沈远", "柳知秋");
        assertEquals(saved, updated.snapshot());
        var sword = (Equipment) updated.content().inventory().item("sword");
        assertTrue(sword.allows("char_a"));
        assertFalse(sword.allows("char_b"));
        assertFalse(sword.allows("player"));

        Path newSave = directory.resolve("renamed.sav");
        SaveFile.write(newSave, updated.snapshot());
        assertArrayEquals(Files.readAllBytes(originalSave), Files.readAllBytes(newSave));

        // Valid file framing/checksum, but incompatible character keys.
        var wrong = new HashMap<>(saved.characters());
        wrong.put("player", wrong.remove("char_a"));
        Path badSave = directory.resolve("wrong-identity.sav");
        SaveFile.write(badSave, new GameSave(saved.world(), wrong, saved.bag(), saved.silver()));
        assertThrows(IllegalArgumentException.class, () -> updated.restore(SaveFile.read(badSave)));
        assertEquals(saved, updated.snapshot());

        ContentInstallation.activate(home, originalRevision);
        assertEquals(originalRoot, ContentInstallation.resolve(home));
        var rollbackBundle = StoryContentBundle.load(originalRoot);
        var rolledBack = restore(rollbackBundle, newSave);
        assertNames(rollbackBundle, rolledBack, "沈舟", "柳清禾");
        assertEquals(saved, rolledBack.snapshot());
    }

    @Test void realE05RuleFixtureValidatesDuringOrdinaryBuild() throws Exception {
        Path source = directory.resolve("e05-preflight");
        StoryContentBundle.exportBundled(source);
        var manifest = StoryContentBundle.load(source).manifest();
        var reader = new JsonReader();
        var fixture = reader.parse(resourceText("/e05/rules.json"));
        for (var entry : Map.of("skills", "skills", "growth", "companions",
            "items", "items", "encounters", "encounters").entrySet()) {
            String file = manifest.rules().get(entry.getKey());
            var root = ClassifiedRuleFiles.readJson(file, StoryContentBundle.directory(source));
            for (var extra : fixture.get(entry.getValue())) {
                root.get(entry.getValue()).addChild(reader.parse(extra.toJson(JsonWriter.OutputType.json)));
            }
            Files.writeString(source.resolve(file), root.toJson(JsonWriter.OutputType.json));
        }
        // Full event/reference integration is exercised by the existing native E05 run.
        var rules = ClassifiedRuleFiles.load(manifest.rules(), StoryContentBundle.directory(source));
        try (var base = Files.newBufferedReader(source.resolve(manifest.base()))) {
            var pack = ContentLoader.loadClassified(base, rules);
            var ally = pack.battle().companions().stream()
                .filter(c -> c.membershipFlag().equals("trial_joined")).findFirst().orElseThrow();
            assertEquals("char_z", ally.growth().id());
            assertEquals(List.of("trial_hit1", "trial_hit2", "trial_hit3"),
                ally.growth().skills(0).stream().map(skill -> skill.id()).toList());
            var art = new Properties();
            art.load(new java.io.StringReader(resourceText("/e05/art.properties")));
            assertEquals("GUARD", art.getProperty("actor." + ally.growth().id()));
        }
    }

    private static String resourceText(String path) throws Exception {
        try (var stream = CanonicalIdentityAcceptanceTest.class.getResourceAsStream(path)) {
            assertNotNull(stream, path);
            return new String(stream.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    private static void replaceRequired(Path file, String before, String after) throws Exception {
        String text = Files.readString(file);
        assertTrue(text.contains(before), file.toString());
        Files.writeString(file, text.replace(before, after));
    }

    private static GameSession restore(StoryContentBundle bundle, Path save) throws Exception {
        var session = GameSession.forChapter(bundle.base(), bundle.chapter());
        session.newGame();
        session.restore(SaveFile.read(save));
        return session;
    }

    private static void assertNames(StoryContentBundle bundle, GameSession session, String first, String second) {
        assertEquals(first, session.playerName());
        assertEquals(second, session.characterByIdentity("char_b").orElseThrow().growth().name());
        assertEquals(first, bundle.art().actorName("player", "fallback"));
        assertEquals(second, bundle.art().actorName("liuqinghe", "fallback"));
        assertEquals("char_a", bundle.art().identityForActor("player"));
        assertEquals("char_b", bundle.art().identityForActor("liuqinghe"));
        assertEquals(List.of("char_a", "char_b"),
            session.party().stream().map(c -> c.growth().id()).toList());
    }
}
