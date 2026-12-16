package com.valuetodays.rpgnext.gdx;

import com.valuetodays.rpgnext.core.content.GameSession;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;

class StoryContentBundleTest {
    @TempDir Path directory;

    @Test void exportedContentCanChangeWithoutRecompilingAndDoesNotChangeBundledContent() throws Exception {
        var original = StoryContentBundle.load((Path) null);
        Path root = directory.resolve("外置 content");
        StoryContentBundle.exportBundled(root);
        var copy = StoryContentBundle.load(root);
        assertEquals(original.manifest(), copy.manifest());
        assertEquals(original.chapter().catalog().maps().keySet(), copy.chapter().catalog().maps().keySet());
        assertEquals(original.chapter().views(), copy.chapter().views());
        var content = root.resolve(copy.manifest().chapter());
        String old = Files.readString(content);
        String changed = old.replace("map.M01.name=青溪村", "map.M01.name=外置测试村");
        assertNotEquals(old, changed);
        Files.writeString(content, changed);
        var reloaded = StoryContentBundle.load(root);
        var game = GameSession.forChapter(reloaded.base(), reloaded.chapter());
        game.newGame();
        assertEquals("外置测试村", game.mapView().name());
        assertEquals("青溪村", StoryContentBundle.load((Path) null).chapter().views().get("M01").name());
        assertThrows(IOException.class, () -> StoryContentBundle.exportBundled(root));
    }

    @Test void missingExternalFileNeverFallsBackToBundledResources() throws Exception {
        Path root = directory.resolve("external");
        StoryContentBundle.exportBundled(root);
        var manifest = StoryContentBundle.load(root).manifest();
        Files.delete(root.resolve(manifest.chapter()));
        assertThrows(IOException.class, () -> StoryContentBundle.load(root));
    }

    @Test void incompatibleVersionDuplicateKeysAndTraversalAreRejected() throws Exception {
        Path root = directory.resolve("external");
        StoryContentBundle.exportBundled(root);
        Path file = root.resolve(StoryContentBundle.MANIFEST);
        String valid = Files.readString(file);
        for (String invalid : new String[]{
            valid.replace("engineApi=1", "engineApi=2"),
            valid + "\nformat=1\n",
            valid.replace("base=content/prologue.properties", "base=../prologue.properties"),
            valid.replace("base=content/prologue.properties", "base=C:/prologue.properties"),
            valid.replace("map.M01=maps/chapter-01/m01-qingxi-village.tmj",
                "map.M01=maps/chapter-01/m02-linxi-inn.tmj")}) {
            assertNotEquals(valid, invalid);
            Files.writeString(file, invalid);
            assertThrows(IOException.class, () -> StoryContentBundle.load(root));
        }
    }

    @Test void externalBattleReferencesAreCheckedBeforeStartingGame() throws Exception {
        Path root = directory.resolve("external");
        StoryContentBundle.exportBundled(root);
        Path file = root.resolve(StoryContentBundle.load(root).manifest().chapter());
        String valid = Files.readString(file);
        String invalid = valid.replace("encounter=chapter_hired", "encounter=missing_encounter");
        assertNotEquals(valid, invalid);
        Files.writeString(file, invalid);
        var error = assertThrows(IOException.class, () -> StoryContentBundle.load(root));
        assertTrue(error.getMessage().contains("Unknown encounter"), error.getMessage());
    }
}
