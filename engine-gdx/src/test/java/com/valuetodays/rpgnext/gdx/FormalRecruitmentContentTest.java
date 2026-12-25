package com.valuetodays.rpgnext.gdx;

import com.valuetodays.rpgnext.core.GridMovement.Direction;
import com.valuetodays.rpgnext.core.TilePosition;
import com.valuetodays.rpgnext.core.content.SaveFile;
import com.valuetodays.rpgnext.core.event.RuntimeCoordinator;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;
import static com.valuetodays.rpgnext.gdx.RecruitmentCandidateTest.*;

/** F10.11C: production v22, exact frozen v21, installed pack and genuine disk-save round trips. */
class FormalRecruitmentContentTest {
    private static final String V22 = "chapter-01-classified-v22";
    private static final String PREFIX = "map.M03.event.next_day_visit.";
    private static final String CHAPTER = "content/chapter-01-map-content.properties";
    private static final String LIU = "那我就放心些了。许兄说的渡口，我也想去看看。一起走吧。";
    private static final String SHEN = "好。先去渡口，回来再看许兄。";
    private static final Map<String, String> V21_BLOBS = Map.ofEntries(
        Map.entry("content-pack.properties", "298bdc1e40ec51373154f2b09a8e99f346efa1cf"),
        Map.entry("content/chapter-01-base.properties", "dd69c2c752c4ef16582d96eae815461c0e4fb5a2"),
        Map.entry("content/skills.json", "ae16878080de058b21d8dee29c2e8f2b6382db94"),
        Map.entry("content/growth.json", "20d3c9050e720570f91fd224e4f486971a9513ee"),
        Map.entry("content/items.json", "2003159213af3fd10d8e38f59952834531ff54cf"),
        Map.entry("content/encounters.json", "e3131a7ff682a80dc5233b6321776344d9eb2978"),
        Map.entry("content/chapter-01-map-content.properties", "75f63e470bd8c9175fa96c5cfe07b2f8d7f64626"),
        Map.entry("content/chapter-01-story-art.properties", "90c37316d3ce4ee0860bab6179b3e3ddaca2e7f0"),
        Map.entry("content/opening.properties", "2117628e5227df98f39902293246cdba9012cc30"),
        Map.entry("maps/chapter-01/m01-qingxi-village.tmj", "1b0f1551e1af502cca21e3cff99246f78013711f"),
        Map.entry("maps/chapter-01/m02-linxi-inn.tmj", "75106660b9be7bb82edcb1eb5fe534b1139ba901"),
        Map.entry("maps/chapter-01/m03-pharmacy.tmj", "3e940b7ef5326e552bab68acbfcc51ee5b7e61cf"),
        Map.entry("maps/chapter-01/m04-east-bank.tmj", "b36862d1329a72585b680a597b6e056c3f4fc29b"),
        Map.entry("maps/chapter-01/m05-old-warehouse.tmj", "a28d772e6d5e9aff4e989337c5469fbf7594e2f3"),
        Map.entry("maps/chapter-01/m07-inn-kitchen.tmj", "c811e48a1ea297efd1e0da4dfcb6066f93b125d9"),
        Map.entry("maps/chapter-01/m08-elder-home.tmj", "d4c57c3e1488ec5dc824fe566624e7bac77ab143"),
        Map.entry("maps/chapter-01/m09-equipment-shop.tmj", "3ad461841fc9edcaf1fbb089a28b3e29cb8cc1d2"),
        Map.entry("tilesets/chapter-01-blockout.tsj", "4358a98423aa6586e6dcbf9c6a049bc62bb1a849"),
        Map.entry("tilesets/chapter-01-blockout.png", "33895d21e815faf444b9d3b010e623b5da616218"),
        Map.entry("actors/temporary-roles.png", "bc00a3874cd7490f91494e4d16cff9f310422f8a"));
    @TempDir Path directory;

    private static String gitBlob(byte[] bytes) throws Exception {
        var digest = MessageDigest.getInstance("SHA-1");
        digest.update(("blob " + bytes.length + "\0").getBytes(StandardCharsets.US_ASCII));
        return HexFormat.of().formatHex(digest.digest(bytes));
    }

    private static String text(byte[] bytes) {
        return new String(bytes, StandardCharsets.UTF_8).replace("\r\n", "\n");
    }

    @Test void frozenV21AndProductionV22DifferOnlyByExactApprovedEventAndRevision() throws Exception {
        var old = HistoricalV21.load();
        var current = StoryContentBundle.load((Path) null);
        assertEquals(HistoricalV21.REVISION, old.manifest().revision());
        assertEquals(V22, current.manifest().revision());
        assertEquals(V21_BLOBS.keySet(), new HashSet<>(old.manifest().files()));
        assertEquals(V21_BLOBS.keySet(), new HashSet<>(current.manifest().files()));
        String approved;
        try (var input = getClass().getResourceAsStream("/fixtures/f10-11b/next-day-visit.properties")) {
            assertNotNull(input);
            approved = text(input.readAllBytes()).stripTrailing();
        }
        var source = StoryContentBundle.bundled(getClass().getClassLoader());
        for (var entry : V21_BLOBS.entrySet()) {
            try (var before = HistoricalV21.source().open(entry.getKey()); var after = source.open(entry.getKey())) {
                byte[] raw = before.readAllBytes();
                byte[] live = after.readAllBytes();
                String hash = gitBlob(raw);
                if (!hash.equals(entry.getValue()) && !entry.getKey().endsWith(".png")) {
                    hash = gitBlob(text(raw).getBytes(StandardCharsets.UTF_8));
                }
                assertEquals(entry.getValue(), hash, entry.getKey());
                if (entry.getKey().equals(StoryContentBundle.MANIFEST)) {
                    assertEquals(text(raw).replace("revision=" + HistoricalV21.REVISION, "revision=" + V22), text(live));
                } else if (entry.getKey().equals(CHAPTER)) {
                    String original = text(raw);
                    int start = original.indexOf(PREFIX + "triggers=");
                    int end = original.indexOf(PREFIX + "lock=ALL", start) + (PREFIX + "lock=ALL").length();
                    assertTrue(start >= 0 && end > start);
                    assertTrue(original.substring(start, end).contains(PREFIX + "actions=15\n"));
                    assertEquals(original.substring(0, start) + approved + original.substring(end), text(live));
                } else {
                    assertArrayEquals(raw, live, entry.getKey());
                }
            }
        }
    }

    @Test void installedV21BeforeAndAfterRecruitmentUpgradeAndV22SaveRollsBack() throws Exception {
        Path home = directory.resolve("home");
        assertEquals(HistoricalV21.REVISION, HistoricalV21.installAndActivate(home, directory.resolve("old-source")));
        var old = new ChapterOnePlaythroughTest.Playthrough(StoryContentBundle.load(ContentInstallation.resolve(home)));
        beforeInterview(old);
        Path before = directory.resolve("before-v21.sav");
        SaveFile.write(before, old.game.snapshot());
        byte[] beforeBytes = Files.readAllBytes(before);
        assertEquals(Set.of("char_a"), SaveFile.read(before).characters().keySet());
        old.talkActor("xuyan", "xuyan_interview");
        joined(old);
        Path after = directory.resolve("after-v21.sav");
        SaveFile.write(after, old.game.snapshot());
        byte[] afterBytes = Files.readAllBytes(after);

        Path root = directory.resolve("new-source");
        StoryContentBundle.exportBundled(root);
        assertEquals(V22, ContentInstallation.install(home, root));
        ContentInstallation.activate(home, V22);
        var installed = StoryContentBundle.load(ContentInstallation.resolve(home));
        assertEquals(V22, installed.manifest().revision());
        var p = new ChapterOnePlaythroughTest.Playthrough(installed);
        read(p, before);
        unjoined(p);
        var lines = new ArrayList<String>();
        p.interactActor("xuyan");
        p.expectEvent("xuyan_interview");
        p.drain(runtime -> {
            unjoined(p);
            assertFalse(p.game.canSave());
            var dialogue = runtime.dialogue();
            if (dialogue == null || !Set.of(LIU, SHEN).contains(dialogue.text())) {
                return;
            }
            lines.add(dialogue.text());
            assertEquals("M03", runtime.map().id());
            assertEquals(dialogue.text().equals(LIU) ? "柳清禾" : "沈舟", dialogue.speaker());
            assertEquals(new TilePosition(8, 3), runtime.movement().position("liuqinghe"));
            assertEquals(new TilePosition(8, 2), runtime.movement().position("player"));
            assertEquals(Direction.DOWN, runtime.facing("liuqinghe"));
            assertEquals(Direction.UP, runtime.facing("player"));
            assertEquals("player", runtime.cameraActor());
        });
        assertEquals(List.of(LIU, SHEN), lines);
        joined(p);
        assertEquals("char_a", p.game.mapLeaderIdentity().orElseThrow());
        var prior = SaveFile.read(after);
        var upgraded = p.game.snapshot();
        assertEquals(prior.characters(), upgraded.characters());
        assertEquals(prior.bag(), upgraded.bag());
        assertEquals(prior.silver(), upgraded.silver());
        assertEquals(prior.leaderScopes(), upgraded.leaderScopes());
        assertEquals(prior.world().flags(), upgraded.world().flags());
        assertEquals(prior.world().completedOnce(), upgraded.world().completedOnce());
        assertEquals(prior.world().positions(), upgraded.world().positions());
        Path newSave = directory.resolve("after-v22.sav");
        p.roundTrip(newSave);
        joined(p);
        read(p, after);
        joined(p);
        p.game.update(1, RuntimeCoordinator.Input.NONE);
        joined(p);
        p.repeatDialogue("child_family", "npc_child_family_treated", "谢谢姑娘的药");
        joined(p);

        // Rollback is safe for these saves: no new stable event keys, flags or schema fields.
        ContentInstallation.activate(home, HistoricalV21.REVISION);
        var rollback = new ChapterOnePlaythroughTest.Playthrough(StoryContentBundle.load(ContentInstallation.resolve(home)));
        read(rollback, newSave);
        joined(rollback);
        rollback.repeatDialogue("child_family", "npc_child_family_treated", "谢谢姑娘的药");
        joined(rollback);
        read(rollback, after);
        joined(rollback);
        read(rollback, before);
        unjoined(rollback);
        rollback.talkActor("xuyan", "xuyan_interview");
        joined(rollback);
        assertEquals(prior, rollback.game.snapshot());
        assertArrayEquals(beforeBytes, Files.readAllBytes(before));
        assertArrayEquals(afterBytes, Files.readAllBytes(after));
    }
}
