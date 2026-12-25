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

    @Test void externalDialogueIconTagsLoadAndRejectUnknownWithoutChangingBundledContent() throws Exception {
        Path root = directory.resolve("inline-dialogue-icons");
        StoryContentBundle.exportBundled(root);
        Path file = root.resolve(StoryContentBundle.load(root).manifest().chapter());
        String original = Files.readString(file);
        var lines = original.lines().toList();
        String authored = lines.stream().filter(line -> line.startsWith("map.") && line.contains(".text="))
            .findFirst().orElseThrow();
        String changed = original.replace(authored, authored + "<icon:coin><g><icon:medicine></g>");
        assertNotEquals(original, changed);
        Files.writeString(file, changed);
        assertDoesNotThrow(() -> StoryContentBundle.load(root));
        for (String invalid : java.util.List.of("<icon:unknown>", "<icon:coin", "</icon:coin>")) {
            Files.writeString(file, original.replace(authored, authored + invalid));
            assertThrows(IOException.class, () -> StoryContentBundle.load(root), invalid);
        }
        assertFalse(StoryContentBundle.load((Path) null).chapter().catalog().maps().values().stream()
            .flatMap(map -> map.events().stream()).flatMap(event -> event.actions().stream())
            .anyMatch(action -> action instanceof com.valuetodays.rpgnext.core.event.EventDefinition.Say say
                && UiRichText.dialogue(say.text()).spans().stream().anyMatch(span -> span.icon() != null)));
    }

    @Test void exportedContentCanChangeWithoutRecompilingAndDoesNotChangeBundledContent() throws Exception {
        var original = StoryContentBundle.load((Path) null);
        Path root = directory.resolve("外置 content");
        StoryContentBundle.exportBundled(root);
        var copy = StoryContentBundle.load(root);
        assertEquals(original.manifest(), copy.manifest());
        assertEquals(java.util.Map.of("player", "char_a", "liuqinghe", "char_b"),
            copy.chapter().actorIdentities().bindings());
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

    @Test void environmentRulesAndTimelineAudioReferencesLoadWithoutChangingBundledContent() throws Exception {
        Path root = directory.resolve("environment");
        StoryContentBundle.exportBundled(root);
        var before = StoryContentBundle.load(root);
        Path file = root.resolve(before.manifest().chapter());
        Path manifest = root.resolve(StoryContentBundle.MANIFEST);
        Path art = root.resolve(before.manifest().art());
        Files.createDirectories(root.resolve("audio"));
        Files.write(root.resolve("audio/loop.wav"), StoryWave.effect(StoryAudioPlan.Cue.HIT));
        Files.writeString(manifest, Files.readString(manifest).stripTrailing() + ",audio/loop.wav\n");
        Files.writeString(art, Files.readString(art) + "\naudio.music.night=audio/loop.wav\naudio.ambience.wind=audio/loop.wav\n");
        String original = Files.readString(file);
        String prefix = "map.M02.event.night_scene.action.6.";
        String replacement = prefix + "type=PARALLEL\n"
            + prefix + "count=2\n"
            + prefix + "parallel.1.delay=0\n"
            + prefix + "parallel.1.type=WAIT\n"
            + prefix + "parallel.1.seconds=0.3\n"
            + prefix + "parallel.2.delay=0.1\n"
            + prefix + "parallel.2.type=SET_ENVIRONMENT\n"
            + prefix + "parallel.2.light=NIGHT\n"
            + prefix + "parallel.2.music=night\n"
            + prefix + "parallel.2.ambience=wind";
        String changed = original.replace(prefix + "type=WAIT", replacement).replace(prefix + "seconds=0.3", "")
            .replace("environment.rules=ending,", "environment.rules=map_test,ending,")
            + "\nenvironment.rule.map_test.event=\nenvironment.rule.map_test.map=M04\n"
            + "environment.rule.map_test.conditions=\nenvironment.rule.map_test.weather=CLEAR\n"
            + "environment.rule.map_test.light=NIGHT\nenvironment.rule.map_test.music=night\n"
            + "environment.rule.map_test.ambience=wind\n";
        Files.writeString(file, changed);
        var loaded = StoryContentBundle.load(root);
        var env = loaded.chapter().environment().resolve("M04", null, java.util.Map.of());
        assertEquals("night", env.music());
        assertEquals("wind", env.ambience());
        assertEquals("AUTO", before.chapter().environment().resolve("M04", null, java.util.Map.of()).music());
        for (String invalid : java.util.List.of(changed.replace("parallel.2.music=night", "parallel.2.music=unknown"),
            changed.replace("environment.rule.map_test.ambience=wind", "environment.rule.map_test.ambience=unknown"),
            changed.replace("environment.rule.map_test.map=M04", "environment.rule.map_test.map=M99"))) {
            assertNotEquals(changed, invalid);
            Files.writeString(file, invalid);
            assertThrows(IOException.class, () -> StoryContentBundle.load(root));
        }
    }

    @Test void externalParallelGroupLoadsAndRejectsNestedOrUnknownReferences() throws Exception {
        Path root = directory.resolve("external-parallel");
        StoryContentBundle.exportBundled(root);
        Path file = root.resolve(StoryContentBundle.load(root).manifest().chapter());
        String original = Files.readString(file);
        String prefix = "map.M02.event.night_scene.action.6.";
        String old = prefix + "type=WAIT";
        String replacement = prefix + "type=PARALLEL\n"
            + prefix + "count=2\n"
            + prefix + "skippable=true\n"
            + prefix + "parallel.1.delay=0\n"
            + prefix + "parallel.1.type=WAIT\n"
            + prefix + "parallel.1.seconds=0.3\n"
            + prefix + "parallel.2.delay=0.1\n"
            + prefix + "parallel.2.type=SCREEN_CUE\n"
            + prefix + "parallel.2.kind=FLASH\n"
            + prefix + "parallel.2.seconds=0.2\n"
            + prefix + "parallel.2.strength=0.4";
        String changed = original.replace(old, replacement).replace(prefix + "seconds=0.3", "");
        assertNotEquals(original, changed);
        Files.writeString(file, changed);
        var loaded = StoryContentBundle.load(root);
        var action = loaded.chapter().catalog().map("M02").events().stream()
            .filter(event -> event.id().equals("night_scene")).findFirst().orElseThrow().actions().get(5);
        assertInstanceOf(com.valuetodays.rpgnext.core.event.EventDefinition.Parallel.class, action);
        String invalid = changed.replace(prefix + "parallel.2.type=SCREEN_CUE",
            prefix + "parallel.2.type=PARALLEL");
        Files.writeString(file, invalid);
        assertThrows(IOException.class, () -> StoryContentBundle.load(root));
        invalid = changed.replace(prefix + "parallel.2.type=SCREEN_CUE",
            prefix + "parallel.2.type=PLAY_SOUND")
            .replace(prefix + "parallel.2.kind=FLASH", prefix + "parallel.2.sound=missing_sound")
            .replace(prefix + "parallel.2.seconds=0.2", "")
            .replace(prefix + "parallel.2.strength=0.4", "");
        Files.writeString(file, invalid);
        var error = assertThrows(IOException.class, () -> StoryContentBundle.load(root));
        assertTrue(error.getMessage().contains("Unknown scene sound"), error.getMessage());
    }

    @Test void openingTimelineIsExternalAndCannotMutateNewGameState() throws Exception {
        var baseline = StoryContentBundle.load((Path) null);
        Path root = directory.resolve("opening");
        StoryContentBundle.exportBundled(root);
        var original = StoryContentBundle.load(root);
        assertEquals(baseline.opening(), original.opening());
        Path opening = root.resolve(original.manifest().opening());
        String valid = Files.readString(opening);
        // Arbitrary shot order, map, camera, subtitle, timing and cue, without editing Java.
        String replacement = """
            format=1
            shots=other,card
            shot.other.seconds=1
            shot.other.map=M03
            shot.other.hero=3,3,1,0
            shot.other.camera=4,4,0,1
            shot.other.cameraCut=true
            shot.other.facing=RIGHT
            shot.other.walking=true
            shot.other.weather=CLEAR
            shot.other.light=DAY
            shot.other.outdoors=false
            shot.other.rain=0,0
            shot.other.fade=0.2,0.2
            shot.other.sound=SELECT,0.25
            shot.other.music=VILLAGE
            shot.other.subtitle=测试镜头
            shot.card.seconds=2
            shot.card.music=TITLE
            shot.card.sound=CONFIRM,0.5
            shot.card.subtitle=测试字幕
            """;
        Files.writeString(opening, replacement);
        var loaded = StoryContentBundle.load(root);
        var game = GameSession.forChapter(loaded.base(), loaded.chapter());
        assertEquals(GameSession.Mode.TITLE, game.mode());
        assertNull(game.runtime());
        var player = new OpeningCinematic(loaded.opening());
        var frame = player.frame();
        assertEquals("M03", frame.mapId());
        assertEquals("测试镜头", frame.subtitle());
        assertEquals(StoryAudioPlan.Track.VILLAGE, frame.music());
        int size = loaded.maps().map("M03").collision().grid().tileSize();
        assertEquals(3f * size, frame.heroX());
        assertEquals(4f * size, frame.cameraX());
        assertEquals(1f, frame.fadeAlpha());
        assertEquals(java.util.List.of(StoryAudioPlan.Cue.SELECT),
            player.advance(.5, false).cues());
        assertEquals(3.5f * size, player.frame().heroX());
        assertEquals(4.5f * size, player.frame().cameraY());
        assertEquals(0f, player.frame().fadeAlpha());
        assertTrue(player.advance(.5, false).cues().isEmpty());
        assertEquals("测试字幕", player.frame().subtitle());
        assertTrue(player.frame().titleCard());
        assertEquals(java.util.List.of(StoryAudioPlan.Cue.CONFIRM), player.advance(2, false).cues());
        assertTrue(player.completed());
        assertNull(game.runtime());
        game.newGame();
        var before = GameSession.forChapter(baseline.base(), baseline.chapter());
        before.newGame();
        assertEquals(before.snapshot(), game.snapshot());
        assertEquals(baseline.opening(), StoryContentBundle.load((Path) null).opening());

        for (String invalid : java.util.List.of(
            replacement.replace("map=M03", "map=M99"),
            replacement.replace("hero=3,3,1,0", "hero=3,3,10000,0"),
            replacement.replace("seconds=1", "seconds=NaN"),
            replacement.replace("sound=SELECT,0.25", "sound=UNKNOWN,0.25"),
            replacement.replace("sound=SELECT,0.25", "sound=SELECT,2"),
            replacement.replace("fade=0.2,0.2", "fade=0.8,0.8"),
            replacement.replace("walking=true", "walking=maybe"),
            replacement + "shot.card.unknown=1\n",
            replacement + "shot.card.seconds=3\n")) {
            Files.writeString(opening, invalid);
            assertThrows(IOException.class, () -> StoryContentBundle.load(root));
        }
        Files.writeString(opening, valid.replace("shadowOffset=1.5,0.9", "shadowOffset=90,0"));
        assertThrows(IOException.class, () -> StoryContentBundle.load(root));
        Files.delete(opening);
        assertThrows(IOException.class, () -> StoryContentBundle.load(root));
        Path manifest = root.resolve(StoryContentBundle.MANIFEST);
        Files.writeString(manifest, Files.readString(manifest).lines()
            .filter(line -> !line.startsWith("opening="))
            .collect(java.util.stream.Collectors.joining("\n", "", "\n")));
        var legacy = StoryContentBundle.load(root);
        assertEquals(OpeningPlan.load(null, ignored -> {
            throw new IOException("Unexpected external file read");
        }, legacy.maps()), legacy.opening());
        assertEquals(baseline.opening().totalSeconds(), legacy.opening().totalSeconds(), 1e-9);
        assertEquals(0f, legacy.opening().shots().get(1).shadow().motion().dx());
        assertEquals(1.5f, baseline.opening().shots().get(1).shadow().motion().dx());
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
            valid.replace("base=content/chapter-01-base.properties", "base=../prologue.properties"),
            valid.replace("base=content/chapter-01-base.properties", "base=C:/prologue.properties"),
            valid.replace("map.M01=maps/chapter-01/m01-qingxi-village.tmj",
                "map.M01=maps/chapter-01/m02-linxi-inn.tmj")}) {
            assertNotEquals(valid, invalid);
            Files.writeString(file, invalid);
            assertThrows(IOException.class, () -> StoryContentBundle.load(root));
        }
    }

    @Test void externalSkillPresentationIsOptionalStrictAndDoesNotChangeRules() throws Exception {
        Path root = directory.resolve("external-presentation");
        StoryContentBundle.exportBundled(root);
        var before = StoryContentBundle.load(root);
        Path file = root.resolve(before.manifest().art());
        String original = Files.readString(file);
        String profile = "\nbattleSkill.slash.windupMs=200\nbattleSkill.slash.travelMs=500\n"
            + "battleSkill.slash.recoveryMs=300\nbattleSkill.slash.motion=STATIONARY\nbattleSkill.slash.cue=SILENT\n";
        Files.writeString(file, original + profile);
        var changed = StoryContentBundle.load(root);
        var action = new com.valuetodays.rpgnext.core.battle.BattleEngine.ActionRecord(1, "player", "enemy",
            com.valuetodays.rpgnext.core.battle.BattleEngine.Outcome.SKILL, 1, "damage", java.util.List.of(),
            "slash", com.valuetodays.rpgnext.core.battle.SkillDefinition.Effect.DAMAGE, java.util.List.of());
        assertEquals(.72, before.art().battlePresentation().profile(action).duration(), 1e-8);
        assertEquals(1, changed.art().battlePresentation().profile(action).duration(), 1e-8);
        assertNull(changed.art().battlePresentation().impactCue(action));
        assertEquals(before.base().battle(), changed.base().battle());
        assertEquals(.72, StoryContentBundle.load((Path) null).art().battlePresentation().profile(action).duration(), 1e-8);
        for (String invalid : java.util.List.of(profile.replace("slash", "unknown_skill"),
            profile.replace("travelMs=500", "travelMs=-1"), profile.replace("cue=SILENT", "cue=UNKNOWN"),
            profile.replace("battleSkill.slash.recoveryMs=300\n", ""), profile + "battleSkill.slash.extra=1\n",
            profile + "battleSkill.slash.windupMs=100\n")) {
            Files.writeString(file, original + invalid);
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
