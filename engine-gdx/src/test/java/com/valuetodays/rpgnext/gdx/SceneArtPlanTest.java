package com.valuetodays.rpgnext.gdx;

import com.valuetodays.rpgnext.core.TilePosition;
import com.valuetodays.rpgnext.core.GroundAnchor;
import com.valuetodays.rpgnext.core.content.GameSession;
import com.valuetodays.rpgnext.core.content.SaveFile;
import com.valuetodays.rpgnext.core.event.EventDefinition.PlayEffect;
import com.valuetodays.rpgnext.core.event.EventDefinition.ShowProp;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;

class SceneArtPlanTest {
    @TempDir Path directory;
    private static final String JSON = """
        {"format":1,"staticImages":{
          "prop":{"image":"actors/temporary-roles.png","size":[96,2304],
                  "region":[0,0,32,64],"drawSize":[32,64],"anchor":[16,0]},
          "spark1":{"image":"actors/temporary-roles.png","size":[96,2304],
                    "region":[32,0,32,32],"drawSize":[64,64],"anchor":[32,16]},
          "spark2":{"image":"actors/temporary-roles.png","size":[96,2304],
                    "region":[64,0,32,32],"drawSize":[64,64],"anchor":[32,16]}
        },"storyItemIcons":{"paper_kite":"prop","medical_compensation":"spark1"},
          "mapProps":{"M04":{
            "kite":{"image":"prop","tile":[4,4],"offset":[-2,8],"layer":"BELOW_ACTORS",
                    "visibleWhen":{"flag":"paper_kite_taken","expected":false}},
            "decoration":{"image":"spark1","tile":[1,1],"offset":[0,0],"layer":"ABOVE_ACTORS"}
          }},
          "sceneEffects":{
            "spark":{"frames":[{"image":"spark1","ms":100},{"image":"spark2","ms":150}],
                     "loop":true,"layer":"ABOVE_ACTORS","offset":[0,16]},
            "flash":{"frames":[{"image":"spark2","ms":100}],"loop":false,"layer":"SCREEN","offset":[0,0]}
          }
        }
        """;
    private static final String PRESENTATION = "content/presentation.json";
    private static final String EVENT = "map.M01.event.net_mender_chat.";
    private static final String PROP = "map.M04.event.kite_tree.action.3.";
    private static final String ACTIONS = """
        map.M01.event.net_mender_chat.action.5.type=PLAY_EFFECT
        map.M01.event.net_mender_chat.action.5.effect=spark
        map.M01.event.net_mender_chat.action.5.actor=net_mender
        map.M01.event.net_mender_chat.action.5.seconds=0.5
        map.M01.event.net_mender_chat.action.6.type=PLAY_EFFECT
        map.M01.event.net_mender_chat.action.6.effect=flash
        map.M01.event.net_mender_chat.action.6.screen=true
        map.M01.event.net_mender_chat.action.6.seconds=0.2
        map.M01.event.net_mender_chat.action.7.type=PLAY_EFFECT
        map.M01.event.net_mender_chat.action.7.effect=spark
        map.M01.event.net_mender_chat.action.7.at=1,1
        map.M01.event.net_mender_chat.action.7.seconds=0.25
        map.M04.event.kite_tree.action.3.image=prop
        """;

    private static Path configure(Path source, String revision) throws Exception {
        StoryContentBundle.exportBundled(source);
        var bundled = StoryContentBundle.load(source);
        Path manifest = source.resolve(StoryContentBundle.MANIFEST);
        Files.writeString(manifest, Files.readString(manifest).replace("revision=" + bundled.manifest().revision(),
            "revision=" + revision).stripTrailing() + "\npresentation=" + PRESENTATION + "\n");
        Files.writeString(source.resolve(PRESENTATION), JSON);
        Path chapter = source.resolve(bundled.manifest().chapter());
        Files.writeString(chapter, Files.readString(chapter).replace(EVENT + "actions=4", EVENT + "actions=7")
            .replace(EVENT + "lock=PARTICIPANTS", EVENT + "lock=ALL").stripTrailing() + "\n" + ACTIONS);
        return source;
    }

    @Test void screenCueLoadsFromExternalScriptAndRejectsInvalidStrength() throws Exception {
        var source = configure(directory.resolve("pack"), "screen-cue");
        var bundle = StoryContentBundle.load(source);
        var chapter = source.resolve(bundle.manifest().chapter());
        var script = Files.readString(chapter).replace(EVENT + "actions=7", EVENT + "actions=8") + """
            map.M01.event.net_mender_chat.action.8.type=SCREEN_CUE
            map.M01.event.net_mender_chat.action.8.kind=SHAKE
            map.M01.event.net_mender_chat.action.8.seconds=0.5
            map.M01.event.net_mender_chat.action.8.strength=4
            """;
        Files.writeString(chapter, script);
        var updated = StoryContentBundle.load(source);
        var dialogue = updated.chapter().catalog().map("M01").events().stream()
            .filter(e -> e.id().equals("net_mender_chat")).findFirst().orElseThrow();
        var cue = (com.valuetodays.rpgnext.core.event.EventDefinition.ScreenCue) dialogue.actions().getLast();
        assertEquals("SHAKE", cue.kind().name());
        assertEquals(4d, cue.strength());
        Files.writeString(chapter, script.replace("action.8.strength=4", "action.8.strength=17"));
        assertThrows(IOException.class, () -> StoryContentBundle.load(source));
    }

    @Test void externalClipPlacementsAndStoryIconsReuseValidSharedImageRegions() throws Exception {
        var bundle = StoryContentBundle.load(configure(directory.resolve("pack"), "scene-art"));
        var art = bundle.art().sceneArt();
        assertEquals(1, bundle.staticImages().images().size());
        assertEquals("prop", art.storyIcon("paper_kite"));
        assertEquals("spark1", art.storyIcon("medical_compensation"));
        assertNull(art.storyIcon("letter"));
        assertNull(art.storyIcon("herb"));
        var props = art.placements("M04");
        assertEquals(List.of("decoration", "kite"), props.stream().map(SceneArtPlan.Placement::id).toList());
        var kite = props.getLast();
        assertEquals(new TilePosition(4, 4), kite.tile());
        assertTrue(kite.visible(Map.of()));
        assertFalse(kite.visible(Map.of("paper_kite_taken", true)));
        assertTrue(props.getFirst().visible(Map.of("paper_kite_taken", true)));
        assertTrue(art.placements("M01").isEmpty());
        var grid = bundle.chapter().catalog().map("M04").collision().grid();
        var anchor = GroundAnchor.atTile(grid, 4, 4);
        var draw = bundle.staticImages().anchored(kite.image(), anchor.x() + kite.offsetX(), anchor.y() + kite.offsetY());
        assertEquals(anchor.x() - 18, draw.x());
        assertEquals(anchor.y() + 8, draw.y());
        assertEquals(32f, draw.width());
        assertEquals(64f, draw.height());
        var loop = art.effect("spark");
        assertEquals(250, loop.durationMillis());
        assertEquals("spark1", loop.frameAt(0));
        assertEquals("spark1", loop.frameAt(.099));
        assertEquals("spark2", loop.frameAt(.100));
        assertEquals("spark2", loop.frameAt(.249));
        assertEquals("spark1", loop.frameAt(.250));
        assertEquals("spark2", loop.frameAt(.350));
        var flash = art.effect("flash");
        assertEquals("spark2", flash.frameAt(.099));
        assertNull(flash.frameAt(.1));
        assertNull(flash.frameAt(.2));
        var event = bundle.chapter().catalog().map("M01").events().stream()
            .filter(e -> e.id().equals("net_mender_chat")).findFirst().orElseThrow();
        assertEquals(new PlayEffect("spark", "net_mender", null, false, .5), event.actions().get(4));
        assertEquals(new PlayEffect("flash", null, null, true, .2), event.actions().get(5));
        assertEquals(new PlayEffect("spark", null, new TilePosition(1, 1), false, .25), event.actions().get(6));
        var investigation = bundle.chapter().catalog().map("M04").events().stream()
            .filter(e -> e.id().equals("kite_tree")).findFirst().orElseThrow();
        assertEquals("prop", ((ShowProp) investigation.actions().get(2)).imageId());
        var held = bundle.chapter().journal().held(Map.of("paper_kite_taken", true));
        assertEquals(List.of("paper_kite"), held.stream().map(item -> item.id()).toList());
        assertTrue(bundle.chapter().journal().held(Map.of("paper_kite_taken", true, "paper_kite_returned", true)).isEmpty());
    }

    @Test void installAndRollbackPreserveTheOriginalDiskSaveAndDefaultArt() throws Exception {
        Path home = directory.resolve("home");
        String first = ContentInstallation.initialize(home);
        var before = StoryContentBundle.load(ContentInstallation.resolve(home));
        assertNull(before.art().sceneArt().storyIcon("paper_kite"));
        assertTrue(before.art().sceneArt().placements("M04").isEmpty());
        var original = GameSession.forChapter(before.base(), before.chapter());
        original.newGame();
        var snapshot = original.snapshot();
        Path save = directory.resolve("save.dat");
        SaveFile.write(save, snapshot);

        Path source = configure(directory.resolve("pack"), "scene-v2");
        assertEquals("scene-v2", ContentInstallation.install(home, source));
        assertEquals(first, ContentInstallation.resolve(home).getFileName().toString());
        ContentInstallation.activate(home, "scene-v2");
        var after = StoryContentBundle.load(ContentInstallation.resolve(home));
        var updated = GameSession.forChapter(after.base(), after.chapter());
        updated.restore(SaveFile.read(save));
        assertEquals(snapshot, updated.snapshot());
        assertEquals(before.base().inventory(), after.base().inventory());
        assertEquals(before.base().battle(), after.base().battle());
        assertEquals("prop", after.art().sceneArt().storyIcon("paper_kite"));

        ContentInstallation.activate(home, first);
        var rollback = StoryContentBundle.load(ContentInstallation.resolve(home));
        var restored = GameSession.forChapter(rollback.base(), rollback.chapter());
        restored.restore(SaveFile.read(save));
        assertEquals(snapshot, restored.snapshot());
        assertNull(rollback.art().sceneArt().storyIcon("paper_kite"));
    }

    @Test void legacySceneKeysWorkAndCannotMixWithIndependentPresentation() throws Exception {
        Path source = configure(directory.resolve("pack"), "legacy-scene");
        var bundle = StoryContentBundle.load(source);
        Path art = source.resolve(bundle.manifest().art());
        Files.writeString(art, Files.readString(art).stripTrailing() + "\nstoryItemIcon.paper_kite=prop\n");
        assertThrows(IOException.class, () -> StoryContentBundle.load(source));
        Path manifest = source.resolve(StoryContentBundle.MANIFEST);
        Files.writeString(manifest, Files.readString(manifest).replace("presentation=" + PRESENTATION + "\n", ""));
        Files.writeString(art, """
            staticImages=prop
            staticImage.prop.image=actors/temporary-roles.png
            staticImage.prop.size=96,2304
            staticImage.prop.region=0,0,32,64
            staticImage.prop.drawSize=32,64
            staticImage.prop.anchor=16,0
            sceneEffect.spark.frames=prop:100
            sceneEffect.spark.loop=true
            sceneEffect.spark.layer=ABOVE_ACTORS
            sceneEffect.spark.offset=0,16
            sceneEffect.flash.frames=prop:100
            sceneEffect.flash.loop=false
            sceneEffect.flash.layer=SCREEN
            sceneEffect.flash.offset=0,0
            mapProp.M04.kite.image=prop
            mapProp.M04.kite.tile=4,4
            mapProp.M04.kite.offset=0,0
            mapProp.M04.kite.layer=BELOW_ACTORS
            """, java.nio.file.StandardOpenOption.APPEND);
        var legacy = StoryContentBundle.load(source);
        assertEquals("prop", legacy.art().sceneArt().storyIcon("paper_kite"));
        assertEquals("prop", legacy.art().sceneArt().effect("spark").frameAt(.2));
        assertEquals("prop", legacy.art().sceneArt().placements("M04").getFirst().image());
    }

    @Test void invalidReferencesFramesAndTargetsFailBeforeInstallation() throws Exception {
        Path home = directory.resolve("home");
        String first = ContentInstallation.initialize(home);
        Path source = configure(directory.resolve("pack"), "bad-scene");
        Path file = source.resolve(PRESENTATION);
        for (String invalid : List.of(
            JSON.replace("\"paper_kite\":\"prop\"", "\"unknown_item\":\"prop\""),
            JSON.replace("\"paper_kite\":\"prop\"", "\"paper_kite\":\"unknown_image\""),
            JSON.replace("\"ms\":100", "\"ms\":0"),
            JSON.replace("\"image\":\"spark2\",\"ms\"", "\"image\":\"absent\",\"ms\""),
            JSON.replace("\"tile\":[4,4]", "\"tile\":[999,4]"),
            JSON.replace("\"M04\"", "\"M99\""),
            JSON.replace("\"flag\":\"paper_kite_taken\"", "\"flag\":\"unknown_flag\""),
            JSON.replace("\"expected\":false", "\"expected\":\"false\""),
            JSON.replace("\"layer\":\"BELOW_ACTORS\"", "\"layer\":\"SCREEN\""),
            JSON.replace("\"layer\":\"SCREEN\",\"offset\":[0,0]", "\"layer\":\"ABOVE_ACTORS\",\"offset\":[0,0]"),
            JSON.replace("\"loop\":true", "\"loop\":\"true\""))) {
            assertNotEquals(JSON, invalid);
            Files.writeString(file, invalid);
            assertThrows(IOException.class, () -> StoryContentBundle.load(source));
        }
        Files.writeString(file, JSON);
        var valid = StoryContentBundle.load(source);
        Path chapter = source.resolve(valid.manifest().chapter());
        String original = Files.readString(chapter);
        for (String invalid : List.of(
            original.replace(EVENT + "action.5.effect=spark", EVENT + "action.5.effect=unknown"),
            original.replace(EVENT + "action.5.actor=net_mender", EVENT + "action.5.actor=missing"),
            original.replace(EVENT + "action.7.at=1,1", EVENT + "action.7.at=999,999"),
            original.replace(EVENT + "action.6.screen=true", EVENT + "action.6.actor=player"),
            original.replace(PROP + "image=prop", PROP + "image=unknown"))) {
            assertNotEquals(original, invalid);
            Files.writeString(chapter, invalid);
            assertThrows(IOException.class, () -> StoryContentBundle.load(source));
            assertThrows(IOException.class, () -> ContentInstallation.install(home, source));
            assertEquals(first, ContentInstallation.resolve(home).getFileName().toString());
            assertFalse(Files.exists(home.resolve("versions/bad-scene")));
        }
    }
}
