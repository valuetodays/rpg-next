package com.valuetodays.rpgnext.gdx;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.HashSet;
import java.util.HexFormat;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.junit.jupiter.api.Assertions.*;

/** Frozen pack is independent from the current resource tree and pinned to the accepted Git blobs. */
class HistoricalV19Test {
    @TempDir Path directory;
    private static final Map<String, String> BLOBS = Map.ofEntries(
        Map.entry("content-pack.properties", "710fe63b9a3086c57d6cdc33e3b0b40edc51a1f6"),
        Map.entry("content/chapter-01-base.properties", "dd69c2c752c4ef16582d96eae815461c0e4fb5a2"),
        Map.entry("content/skills.json", "ae16878080de058b21d8dee29c2e8f2b6382db94"),
        Map.entry("content/growth.json", "20d3c9050e720570f91fd224e4f486971a9513ee"),
        Map.entry("content/items.json", "2003159213af3fd10d8e38f59952834531ff54cf"),
        Map.entry("content/encounters.json", "e3131a7ff682a80dc5233b6321776344d9eb2978"),
        Map.entry("content/chapter-01-map-content.properties", "185ac6c212b3d6531cfaba328cdb16706dd0a2cb"),
        Map.entry("content/chapter-01-story-art.properties", "10ecc1511fc13164e020bd9eb00caec4ba912600"),
        Map.entry("content/opening.properties", "2117628e5227df98f39902293246cdba9012cc30"),
        Map.entry("maps/chapter-01/m01-qingxi-village.tmj", "8b7d27d852f84fce05b2474f0d5a7a3f63402030"),
        Map.entry("maps/chapter-01/m02-linxi-inn.tmj", "75106660b9be7bb82edcb1eb5fe534b1139ba901"),
        Map.entry("maps/chapter-01/m03-pharmacy.tmj", "3e940b7ef5326e552bab68acbfcc51ee5b7e61cf"),
        Map.entry("maps/chapter-01/m04-east-bank.tmj", "b36862d1329a72585b680a597b6e056c3f4fc29b"),
        Map.entry("maps/chapter-01/m05-old-warehouse.tmj", "8128540555ac8cb3cfc290aace49495d1061463d"),
        Map.entry("maps/chapter-01/m07-inn-kitchen.tmj", "c811e48a1ea297efd1e0da4dfcb6066f93b125d9"),
        Map.entry("maps/chapter-01/m08-elder-home.tmj", "d4c57c3e1488ec5dc824fe566624e7bac77ab143"),
        Map.entry("tilesets/chapter-01-blockout.tsj", "4358a98423aa6586e6dcbf9c6a049bc62bb1a849"),
        Map.entry("tilesets/chapter-01-blockout.png", "33895d21e815faf444b9d3b010e623b5da616218"),
        Map.entry("actors/temporary-roles.png", "bc00a3874cd7490f91494e4d16cff9f310422f8a"));

    private static String gitBlobId(byte[] bytes) throws Exception {
        var digest = MessageDigest.getInstance("SHA-1");
        digest.update(("blob " + bytes.length + "\0").getBytes(StandardCharsets.US_ASCII));
        return HexFormat.of().formatHex(digest.digest(bytes));
    }

    @Test void frozenPackMatchesPinnedGitBlobsAndInstallsIndependently() throws Exception {
        var pack = HistoricalV19.load();
        assertEquals(HistoricalV19.REVISION, pack.manifest().revision());
        assertEquals(BLOBS.keySet(), new HashSet<>(pack.manifest().files()));
        assertEquals(19, BLOBS.size());
        assertEquals(7, pack.maps().maps().size());
        assertTrue(pack.maps().map("M01").actors().containsKey("equipment_vendor"));
        assertFalse(pack.maps().maps().containsKey("M09"));
        for (var entry : BLOBS.entrySet()) {
            try (var input = HistoricalV19.source().open(entry.getKey())) {
                byte[] bytes = input.readAllBytes();
                String actual = gitBlobId(bytes);
                // Git on Windows may check out text with CRLF. Never normalize binary assets.
                if (!actual.equals(entry.getValue()) && !entry.getKey().endsWith(".png")) {
                    actual = gitBlobId(new String(bytes, StandardCharsets.UTF_8).replace("\r\n", "\n")
                        .getBytes(StandardCharsets.UTF_8));
                }
                assertEquals(entry.getValue(), actual, entry.getKey());
            }
        }
        assertThrows(IOException.class, () -> HistoricalV19.source().open("maps/chapter-01/m09-equipment-shop.tmj"));
        Path home = directory.resolve("home");
        Path exported = directory.resolve("export");
        assertEquals(HistoricalV19.REVISION, HistoricalV19.installAndActivate(home, exported));
        Path installed = ContentInstallation.resolve(home);
        for (String path : BLOBS.keySet()) {
            assertArrayEquals(Files.readAllBytes(exported.resolve(path)), Files.readAllBytes(installed.resolve(path)), path);
        }
        assertEquals(pack.manifest(), StoryContentBundle.load(installed).manifest());
    }

    @Test void currentV20ContainsOnlyTheApprovedShopPromotion() throws Exception {
        var current = StoryContentBundle.bundled(getClass().getClassLoader());
        var manifest = StoryContentBundle.load(current).manifest();
        assertEquals("chapter-01-classified-v20", manifest.revision());
        var expected = new HashSet<>(BLOBS.keySet());
        expected.add("maps/chapter-01/m09-equipment-shop.tmj");
        assertEquals(expected, new HashSet<>(manifest.files()));
        assertEquals(20, manifest.files().size());
        var changed = Map.of(
            "content-pack.properties", "content-pack.properties",
            "maps/chapter-01/m01-qingxi-village.tmj", "m01-qingxi-village.tmj",
            "maps/chapter-01/m09-equipment-shop.tmj", "m09-equipment-shop.tmj",
            "content/chapter-01-map-content.properties", "chapter-01-map-content.properties",
            "content/chapter-01-story-art.properties", "chapter-01-story-art.properties");
        for (String path : expected) {
            try (var live = current.open(path)) {
                byte[] actual = live.readAllBytes();
                if (!changed.containsKey(path)) {
                    try (var old = HistoricalV19.source().open(path)) {
                        assertArrayEquals(old.readAllBytes(), actual, path);
                    }
                } else {
                    try (var input = getClass().getResourceAsStream("/fixtures/f10-07b1/" + changed.get(path))) {
                        assertNotNull(input, path);
                        String reference = new String(input.readAllBytes(), StandardCharsets.UTF_8).replace("\r\n", "\n");
                        if (path.equals("content-pack.properties")) {
                            reference = reference.replace("revision=fixture-f10-07b1", "revision=chapter-01-classified-v20");
                        } else if (path.equals("content/chapter-01-map-content.properties")) {
                            reference += "\n" + EquipmentShopInteriorCandidateTest.MIGRATION;
                        }
                        assertEquals(reference, new String(actual, StandardCharsets.UTF_8).replace("\r\n", "\n"), path);
                    }
                }
            }
        }
    }
}
