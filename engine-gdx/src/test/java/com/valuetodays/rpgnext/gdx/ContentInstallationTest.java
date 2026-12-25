package com.valuetodays.rpgnext.gdx;

import com.valuetodays.rpgnext.core.content.GameSession;
import com.valuetodays.rpgnext.core.content.SaveFile;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;

class ContentInstallationTest {
    @TempDir Path directory;

    private GameSession session(Path home) throws Exception {
        var bundle = StoryContentBundle.load(ContentInstallation.resolve(home));
        return GameSession.forChapter(bundle.base(), bundle.chapter());
    }

    @Test void updateAndRollbackKeepDiskSaveCompatibleAndOldContentUntouched() throws Exception {
        Path home = directory.resolve("game-content");
        String first = ContentInstallation.initialize(home);
        var old = session(home);
        old.newGame();
        var original = old.snapshot();
        Path save = directory.resolve("manual.sav");
        SaveFile.write(save, original);

        Path source = directory.resolve("new-pack");
        StoryContentBundle.exportBundled(source);
        Path manifest = source.resolve(StoryContentBundle.MANIFEST);
        Files.writeString(manifest, Files.readString(manifest).replace("revision=" + first, "revision=chapter-01-v2"));
        Path chapter = source.resolve(StoryContentBundle.load(source).manifest().chapter());
        Files.writeString(chapter, Files.readString(chapter).replace("map.M01.name=青溪村", "map.M01.name=新版青溪村"));
        assertEquals("chapter-01-v2", ContentInstallation.install(home, source));
        assertEquals(first, ContentInstallation.resolve(home).getFileName().toString());
        ContentInstallation.activate(home, "chapter-01-v2");
        var updated = session(home);
        updated.restore(SaveFile.read(save));
        assertEquals("新版青溪村", updated.mapView().name());
        assertEquals(original, updated.snapshot());
        SaveFile.write(save, updated.snapshot());
        ContentInstallation.activate(home, first);
        var restored = session(home);
        restored.restore(SaveFile.read(save));
        assertEquals("青溪村", restored.mapView().name());
        assertEquals(original, restored.snapshot());
        assertTrue(Files.isDirectory(home.resolve("versions/chapter-01-v2")));
        assertThrows(IOException.class, () -> ContentInstallation.install(home, source));
    }

    @Test void legacyToClassifiedAndRollbackPreserveDiskSaveAndImmutableRuleFiles() throws Exception {
        Path home = directory.resolve("migration-home");
        Path legacy = directory.resolve("legacy");
        ClassifiedRuleFilesTest.exportLegacy(legacy);
        String first = ContentInstallation.install(home, legacy);
        assertEquals("chapter-01-v1", first);
        ContentInstallation.activate(home, first);
        var old = session(home);
        old.newGame();
        var saved = old.snapshot();
        Path save = directory.resolve("migration.sav");
        SaveFile.write(save, saved);
        Path previous = ContentInstallation.resolve(home);
        byte[] original = Files.readAllBytes(previous.resolve("content/prologue.properties"));

        Path classified = directory.resolve("classified");
        StoryContentBundle.exportBundled(classified);
        var bundle = StoryContentBundle.load(classified);
        String revision = ContentInstallation.install(home, classified);
        assertEquals("chapter-01-classified-v13", revision);
        assertEquals(previous, ContentInstallation.resolve(home));
        ContentInstallation.activate(home, revision);
        var installed = ContentInstallation.resolve(home);
        for (String path : bundle.manifest().rules().values()) {
            assertArrayEquals(Files.readAllBytes(classified.resolve(path)), Files.readAllBytes(installed.resolve(path)));
        }
        var current = session(home);
        current.restore(SaveFile.read(save));
        assertEquals(saved, current.snapshot());
        SaveFile.write(save, current.snapshot());
        ContentInstallation.activate(home, first);
        var rolledBack = session(home);
        rolledBack.restore(SaveFile.read(save));
        assertEquals(saved, rolledBack.snapshot());
        assertArrayEquals(original, Files.readAllBytes(previous.resolve("content/prologue.properties")));

        Path bad = directory.resolve("missing-rule");
        StoryContentBundle.exportBundled(bad);
        Path manifest = bad.resolve(StoryContentBundle.MANIFEST);
        Files.writeString(manifest, Files.readString(manifest).replace("revision=" + revision, "revision=missing-rule"));
        Files.delete(bad.resolve(bundle.manifest().rules().get("skills")));
        assertThrows(IOException.class, () -> ContentInstallation.install(home, bad));
        assertFalse(Files.exists(home.resolve("versions/missing-rule")));
        assertEquals(previous, ContentInstallation.resolve(home));
    }

    @Test void failedInstallAndActivationNeverChangeActiveRevision() throws Exception {
        Path home = directory.resolve("game-content");
        String first = ContentInstallation.initialize(home);
        Path source = directory.resolve("bad-pack");
        StoryContentBundle.exportBundled(source);
        Path manifest = source.resolve(StoryContentBundle.MANIFEST);
        String original = Files.readString(manifest);
        Files.writeString(manifest, original.replace("revision=" + first, "revision=bad")
            .replace("engineApi=1", "engineApi=2"));
        assertThrows(IllegalArgumentException.class, () -> ContentInstallation.install(home, source));
        assertEquals(first, ContentInstallation.resolve(home).getFileName().toString());
        assertThrows(IOException.class, () -> ContentInstallation.activate(home, "missing"));
        assertThrows(IllegalArgumentException.class, () -> ContentInstallation.activate(home, ".."));
        assertThrows(IllegalArgumentException.class, () -> ContentInstallation.activate(home, "con"));
        Files.writeString(manifest, original.replace("revision=" + first, "revision=bad"));
        Files.delete(source.resolve("actors/temporary-roles.png"));
        assertThrows(IOException.class, () -> ContentInstallation.install(home, source));
        assertFalse(Files.exists(home.resolve("versions/bad")));
        assertEquals(first, ContentInstallation.resolve(home).getFileName().toString());
        assertThrows(IOException.class, () -> ContentInstallation.initialize(home));
    }

    @Test void invalidPointerNeverFallsBackAndInvalidInstalledRevisionCannotActivate() throws Exception {
        Path home = directory.resolve("game-content");
        String first = ContentInstallation.initialize(home);
        Path source = directory.resolve("new-pack");
        StoryContentBundle.exportBundled(source);
        Path manifest = source.resolve(StoryContentBundle.MANIFEST);
        Files.writeString(manifest, Files.readString(manifest).replace("revision=" + first, "revision=v2"));
        ContentInstallation.install(home, source);
        Files.delete(home.resolve("versions/v2/actors/temporary-roles.png"));
        assertThrows(IOException.class, () -> ContentInstallation.activate(home, "v2"));
        assertEquals(first, ContentInstallation.resolve(home).getFileName().toString());
        Files.writeString(home.resolve("active.txt"), "missing\n");
        assertThrows(IOException.class, () -> ContentInstallation.resolve(home));
    }
}
