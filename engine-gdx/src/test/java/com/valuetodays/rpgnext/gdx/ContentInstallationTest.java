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
