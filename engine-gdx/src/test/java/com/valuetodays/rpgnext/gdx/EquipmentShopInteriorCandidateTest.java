package com.valuetodays.rpgnext.gdx;

import com.valuetodays.rpgnext.core.GridMovement.Direction;
import com.valuetodays.rpgnext.core.TilePosition;
import com.valuetodays.rpgnext.core.content.GameSession;
import com.valuetodays.rpgnext.core.content.GameSave;
import com.valuetodays.rpgnext.core.content.ResourceFeedback;
import com.valuetodays.rpgnext.core.content.SaveFile;
import com.valuetodays.rpgnext.core.event.RuntimeCoordinator;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.junit.jupiter.api.Assertions.*;

/** F10.07B1: fully external, isolated shop layout; no official v19 content migration. */
class EquipmentShopInteriorCandidateTest {
    private static final String V19 = "chapter-01-classified-v19";
    private static final String REVISION = "fixture-f10-07b1";
    private static final String M01 = "maps/chapter-01/m01-qingxi-village.tmj";
    private static final String M09 = "maps/chapter-01/m09-equipment-shop.tmj";
    private static final String CHAPTER = "content/chapter-01-map-content.properties";
    private static final String ART = "content/chapter-01-story-art.properties";
    @TempDir Path directory;

    private Path candidateRoot() throws Exception {
        Path root = directory.resolve("candidate");
        var bundledBefore = StoryContentBundle.load((Path) null).manifest();
        HistoricalV19.export(root);
        var original = StoryContentBundle.load(root).manifest();
        assertEquals(V19, original.revision());
        Map<String, String> replacements = Map.of(
            StoryContentBundle.MANIFEST, "content-pack.properties",
            M01, "m01-qingxi-village.tmj", M09, "m09-equipment-shop.tmj",
            CHAPTER, "chapter-01-map-content.properties", ART, "chapter-01-story-art.properties");
        for (var entry : replacements.entrySet()) {
            try (var input = java.util.Objects.requireNonNull(getClass().getResourceAsStream(
                "/fixtures/f10-07b1/" + entry.getValue()))) {
                Files.copy(input, root.resolve(entry.getKey()), StandardCopyOption.REPLACE_EXISTING);
            }
        }
        for (String file : original.files()) {
            if (replacements.containsKey(file)) {
                continue;
            }
            try (var input = HistoricalV19.source().open(file)) {
                assertArrayEquals(input.readAllBytes(), Files.readAllBytes(root.resolve(file)), file);
            }
        }
        var loaded = StoryContentBundle.load(root);
        assertEquals(REVISION, loaded.manifest().revision());
        var expected = new HashSet<>(original.files());
        expected.add(M09);
        assertEquals(expected, new HashSet<>(loaded.manifest().files()));
        assertEquals(bundledBefore, StoryContentBundle.load((Path) null).manifest());
        return root;
    }

    private StoryContentBundle candidate() throws Exception {
        return StoryContentBundle.load(candidateRoot());
    }

    private static void interact(ChapterOnePlaythroughTest.Playthrough p) {
        p.game.update(0, RuntimeCoordinator.Input.NONE);
        p.game.update(0, new RuntimeCoordinator.Input(null, null, true, false, List.of()));
    }

    @Test void externalShopReusesFootprintAndExistingEconomyWithOneMerchantAndTwoPortals() throws Exception {
        var old = HistoricalV19.load();
        var pack = candidate();
        var village = pack.maps().map("M01");
        var before = old.maps().map("M01");
        var indoor = pack.maps().map("M09");
        assertEquals(7, old.maps().maps().size());
        assertEquals(8, pack.maps().maps().size());
        assertFalse(village.actors().containsKey("equipment_vendor"));
        assertFalse(village.regions().containsKey("equipment_shop"));
        var expected = new HashSet<>(before.collision().blocked());
        for (int x = 30; x <= 32; x++) {
            assertTrue(expected.remove(new TilePosition(x, 12)));
        }
        assertEquals(expected, village.collision().blocked());
        assertEquals(615, expected.size());
        assertEquals(Set.of(new TilePosition(34, 8)), village.regions().get("equipment_shop_door").tiles());
        assertEquals(new TilePosition(33, 8), village.spawns().get("from_equipment_shop"));
        assertTrue(village.collision().isWalkable(new TilePosition(34, 8)));
        assertFalse(village.collision().isWalkable(new TilePosition(35, 8)));
        assertEquals(10, indoor.width());
        assertEquals(8, indoor.height());
        assertEquals(38, indoor.collision().blocked().size());
        assertEquals(Map.of("equipment_vendor", new TilePosition(6, 5)), indoor.actors());
        assertEquals(Set.of("exit_equipment_shop", "equipment_shop"), indoor.regions().keySet());
        assertEquals(Set.of(new TilePosition(1, 3)), indoor.regions().get("exit_equipment_shop").tiles());
        assertEquals(new TilePosition(2, 3), indoor.spawns().get("player"));
        assertEquals(Set.of(new TilePosition(6, 4)), indoor.regions().get("equipment_shop").tiles());
        assertEquals(old.base().inventory().shop("equipment").prices(), pack.base().inventory().shop("equipment").prices());
        assertEquals(1, pack.portals().get("M09").size());
        assertEquals(new TilePosition(1, 3), pack.portals().get("M09").getFirst().tile());
        assertTrue(pack.portals().get("M01").stream().anyMatch(marker ->
            marker.regionId().equals("equipment_shop_door") && marker.tile().equals(new TilePosition(34, 8))));
        for (int x : List.of(2, 4, 7)) {
            assertFalse(indoor.collision().isWalkable(new TilePosition(x, 6)));
        }
        for (int x = 5; x <= 7; x++) {
            assertFalse(indoor.collision().isWalkable(new TilePosition(x, 4)));
        }
    }

    @Test void realDoorTradeDecorationsAndConsecutiveSaveReload() throws Exception {
        var p = new ChapterOnePlaythroughTest.Playthrough(candidate());
        assertTrue(p.game.shopMarkers().isEmpty());
        p.door("pharmacy_door", "M03", "player");
        p.interactRegion("pharmacy_shop");
        p.game.drainResourceFeedback();
        p.game.trade("herb", false, 1);
        assertEquals(List.of(ResourceFeedback.money(2)), p.game.drainResourceFeedback());
        p.game.closeShop();
        p.door("exit_to_m01", "M01", "from_pharmacy");
        assertTrue(p.game.shopMarkers().isEmpty());
        p.door("equipment_shop_door", "M09", "player");
        assertEquals(new TilePosition(2, 3), p.player());
        assertEquals(Direction.RIGHT, p.game.runtime().facing("player"));
        assertEquals(new TilePosition(6, 5), p.game.runtime().movement().position("equipment_vendor"));
        p.roundTrip(directory.resolve("inside.sav"));
        var target = new TilePosition(6, 4);
        assertEquals(target, p.game.shopMarkers().getFirst().labelTile());
        for (var side : List.of(new TilePosition(5, 4), new TilePosition(7, 4))) {
            p.approachInteractionTiles(Set.of(side));
            assertNull(p.game.shopMarkers().getFirst().readyTile());
            interact(p);
            assertEquals(GameSession.Mode.EXPLORING, p.game.mode());
            assertNull(p.game.runtime().activeEvent());
        }
        var bag = p.game.bag();
        for (int x : List.of(2, 4, 7)) {
            p.approachInteractionTiles(Set.of(new TilePosition(x, 6)));
            interact(p);
            assertNull(p.game.runtime().activeEvent());
            assertEquals(bag, p.game.bag());
            assertEquals(2, p.game.silver());
        }
        p.repeatDialogue("equipment_vendor", "npc_equipment_vendor_default", "柜前");
        p.approachInteractionTiles(Set.of(target));
        assertEquals(new TilePosition(6, 3), p.player());
        assertEquals(Direction.UP, p.game.runtime().facing("player"));
        assertEquals(target, p.game.shopMarkers().getFirst().readyTile());
        interact(p);
        assertEquals(GameSession.Mode.SHOP, p.game.mode());
        assertEquals("青溪装备铺", p.game.shop().name());
        assertEquals(Set.of("sword", "coat", "shoes", "charm"), p.game.shop().prices().keySet());
        assertThrows(IllegalArgumentException.class, () -> p.game.trade("herb", true, 1));
        assertTrue(p.game.drainResourceFeedback().isEmpty());
        p.game.trade("sword", false, 1);
        assertEquals(List.of(ResourceFeedback.money(9)), p.game.drainResourceFeedback());
        p.game.trade("shoes", true, 1);
        assertEquals(List.of(ResourceFeedback.money(-10)), p.game.drainResourceFeedback());
        assertEquals(1, p.game.silver());
        assertTrue(p.game.bag().count("shoes") >= 1);
        p.game.closeShop();
        p.roundTrip(directory.resolve("traded.sav"));
        p.door("exit_equipment_shop", "M01", "from_equipment_shop");
        assertEquals(new TilePosition(33, 8), p.player());
        assertEquals(Direction.LEFT, p.game.runtime().facing("player"));
        assertTrue(p.game.shopMarkers().isEmpty());
        assertFalse(p.game.runtime().movement().positions().containsKey("equipment_vendor"));
        p.roundTrip(directory.resolve("returned.sav"));
        p.door("equipment_shop_door", "M09", "player");
        assertEquals(1, p.game.silver());
        p.door("exit_equipment_shop", "M01", "from_equipment_shop");
        p.openInvestigation();
        p.door("exit_to_m01", "M01", "from_pharmacy");
        p.startFamily();
        p.roundTrip(directory.resolve("elder-home-still-works.sav"));
    }

    @Test void oldV19VillageSaveIsRejectedAtomicallyAndReadableAfterRollback() throws Exception {
        Path home = directory.resolve("content-home");
        assertEquals(V19, HistoricalV19.installAndActivate(home, directory.resolve("frozen-v19-source")));
        var old = new ChapterOnePlaythroughTest.Playthrough(StoryContentBundle.load(ContentInstallation.resolve(home)));
        var oldState = old.game.snapshot();
        assertTrue(oldState.world().positions().containsKey("equipment_vendor"));
        Path save = directory.resolve("old-v19.sav");
        SaveFile.write(save, oldState);
        assertEquals(REVISION, ContentInstallation.install(home, candidateRoot()));
        ContentInstallation.activate(home, REVISION);
        var next = new ChapterOnePlaythroughTest.Playthrough(StoryContentBundle.load(ContentInstallation.resolve(home)));
        var nextState = next.game.snapshot();
        assertFalse(nextState.world().positions().containsKey("equipment_vendor"));
        assertThrows(IllegalArgumentException.class, () -> next.game.restore(SaveFile.read(save)));
        assertEquals(nextState, next.game.snapshot());
        assertEquals(oldState, SaveFile.read(save));
        next.door("equipment_shop_door", "M09", "player");
        next.roundTrip(directory.resolve("new-shop.sav"));
        ContentInstallation.activate(home, V19);
        var restored = new ChapterOnePlaythroughTest.Playthrough(StoryContentBundle.load(ContentInstallation.resolve(home)));
        restored.game.restore(SaveFile.read(save));
        assertEquals(oldState, restored.game.snapshot());
        assertThrows(IllegalArgumentException.class, () ->
            restored.game.restore(SaveFile.read(directory.resolve("new-shop.sav"))));
        assertEquals(oldState, restored.game.snapshot());
        // This is an isolated candidate, not a migration or a promise of cross-revision save compatibility.
    }

    static final String MIGRATION = """
        save.staticNpcRelocations=equipment
        save.staticNpcRelocation.equipment.fromMap=M01
        save.staticNpcRelocation.equipment.actor=equipment_vendor
        save.staticNpcRelocation.equipment.fromTile=31,13
        save.staticNpcRelocation.equipment.toMap=M09
        save.staticNpcRelocation.equipment.formerBlocked=30,12;31,12;32,12
        """;

    private Path migrationRoot(String rule) throws Exception {
        var root = candidateRoot();
        var manifest = root.resolve(StoryContentBundle.MANIFEST);
        Files.writeString(manifest, Files.readString(manifest).replace(REVISION, "fixture-f10-07b2a"));
        var chapter = root.resolve(CHAPTER);
        Files.writeString(chapter, Files.readString(chapter) + "\n" + rule);
        return root;
    }

    @Test void installedFormalV20MigratesV19VillageAndPreservesOriginalSaveForRollback() throws Exception {
        Path home = directory.resolve("formal-home");
        assertEquals(V19, HistoricalV19.installAndActivate(home, directory.resolve("frozen-v19-source")));
        var old = new ChapterOnePlaythroughTest.Playthrough(StoryContentBundle.load(ContentInstallation.resolve(home)));
        old.door("pharmacy_door", "M03", "player");
        old.interactRegion("pharmacy_shop");
        old.game.trade("herb", false, 1);
        old.game.closeShop();
        old.door("exit_to_m01", "M01", "from_pharmacy");
        var original = old.game.snapshot();
        Path save = directory.resolve("original-v19.sav");
        SaveFile.write(save, original);
        byte[] bytes = Files.readAllBytes(save);
        Path root = directory.resolve("formal-export");
        StoryContentBundle.exportBundled(root);
        String revision = ContentInstallation.install(home, root);
        assertEquals("chapter-01-classified-v20", revision);
        assertEquals(V19, ContentInstallation.resolve(home).getFileName().toString());
        ContentInstallation.activate(home, revision);
        var migrated = new ChapterOnePlaythroughTest.Playthrough(StoryContentBundle.load(ContentInstallation.resolve(home)));
        migrated.game.restore(SaveFile.read(save));
        migrated.speed();
        var positions = new java.util.HashMap<>(original.world().positions());
        var facing = new java.util.HashMap<>(original.world().facing());
        assertEquals(new TilePosition(31, 13), positions.remove("equipment_vendor"));
        assertNotNull(facing.remove("equipment_vendor"));
        assertEquals(changedOccupancy(original, positions, facing), migrated.game.snapshot());
        migrated.roundTrip(directory.resolve("formal-v20-village.sav"));
        migrated.door("equipment_shop_door", "M09", "player");
        assertEquals(Direction.RIGHT, migrated.game.runtime().facing("player"));
        migrated.interactRegion("equipment_shop");
        migrated.game.trade("sword", false, 1);
        migrated.game.trade("shoes", true, 1);
        migrated.game.closeShop();
        assertEquals(1, migrated.game.silver());
        assertEquals(1, migrated.game.bag().count("shoes"));
        Path newSave = directory.resolve("formal-v20-shop.sav");
        migrated.roundTrip(newSave);
        migrated.door("exit_equipment_shop", "M01", "from_equipment_shop");
        assertEquals(Direction.LEFT, migrated.game.runtime().facing("player"));
        assertTrue(migrated.game.shopMarkers().isEmpty());
        assertArrayEquals(bytes, Files.readAllBytes(save));

        ContentInstallation.activate(home, V19);
        var rollback = new ChapterOnePlaythroughTest.Playthrough(StoryContentBundle.load(ContentInstallation.resolve(home)));
        rollback.game.restore(SaveFile.read(save));
        assertEquals(original, rollback.game.snapshot());
        assertThrows(IllegalArgumentException.class, () -> rollback.game.restore(SaveFile.read(newSave)));
        assertEquals(original, rollback.game.snapshot());
        assertArrayEquals(bytes, Files.readAllBytes(save));
        ContentInstallation.activate(home, revision);
        var again = new ChapterOnePlaythroughTest.Playthrough(StoryContentBundle.load(ContentInstallation.resolve(home)));
        again.game.restore(SaveFile.read(newSave));
        assertEquals(SaveFile.read(newSave), again.game.snapshot());
    }

    @Test void formalV20RetainsUnchangedMapSaveAndStrictRelocationRejection() throws Exception {
        var old = new ChapterOnePlaythroughTest.Playthrough(HistoricalV19.load());
        old.door("pharmacy_door", "M03", "player");
        var pharmacy = old.game.snapshot();
        Path save = directory.resolve("v19-pharmacy.sav");
        SaveFile.write(save, pharmacy);
        var current = new ChapterOnePlaythroughTest.Playthrough();
        current.game.restore(SaveFile.read(save));
        assertEquals(pharmacy, current.game.snapshot());
        current.roundTrip(directory.resolve("v20-pharmacy.sav"));
        old.door("exit_to_m01", "M01", "from_pharmacy");
        var original = old.game.snapshot();
        var positions = new java.util.HashMap<>(original.world().positions());
        var facing = new java.util.HashMap<>(original.world().facing());
        positions.put("equipment_vendor", new TilePosition(34, 8));
        var before = current.game.snapshot();
        assertThrows(IllegalArgumentException.class, () -> current.game.restore(changedOccupancy(original, positions, facing)));
        assertEquals(before, current.game.snapshot());
    }

    private static GameSave changedOccupancy(GameSave save, Map<String, TilePosition> positions,
                                             Map<String, Direction> facing) {
        var w = save.world();
        return new GameSave(new RuntimeCoordinator.Snapshot(w.mapId(), positions, facing, w.flags(),
            w.completedOnce(), w.completedPerLoad(), w.worldNpcs(), w.localRoutines()),
            save.characters(), save.bag(), save.silver(), save.leaderScopes());
    }

    @Test void declaredRelocationMigratesOldVillageSaveWithoutChangingOtherState() throws Exception {
        Path home = directory.resolve("migration-home");
        assertEquals(V19, HistoricalV19.installAndActivate(home, directory.resolve("frozen-v19-source")));
        var old = new ChapterOnePlaythroughTest.Playthrough(StoryContentBundle.load(ContentInstallation.resolve(home)));
        old.door("pharmacy_door", "M03", "player");
        old.interactRegion("pharmacy_shop");
        old.game.trade("herb", false, 1);
        old.game.closeShop();
        old.door("exit_to_m01", "M01", "from_pharmacy");
        var original = old.game.snapshot();
        assertEquals(2, original.silver());
        assertEquals(new TilePosition(31, 13), original.world().positions().get("equipment_vendor"));
        Path save = directory.resolve("before-relocation.sav");
        SaveFile.write(save, original);
        byte[] bytes = Files.readAllBytes(save);
        assertEquals("fixture-f10-07b2a", ContentInstallation.install(home, migrationRoot(MIGRATION)));
        ContentInstallation.activate(home, "fixture-f10-07b2a");
        var migrated = new ChapterOnePlaythroughTest.Playthrough(StoryContentBundle.load(ContentInstallation.resolve(home)));
        migrated.game.restore(SaveFile.read(save));
        var positions = new java.util.HashMap<>(original.world().positions());
        var facing = new java.util.HashMap<>(original.world().facing());
        positions.remove("equipment_vendor");
        facing.remove("equipment_vendor");
        assertEquals(changedOccupancy(original, positions, facing), migrated.game.snapshot());
        assertArrayEquals(bytes, Files.readAllBytes(save));
        migrated.roundTrip(directory.resolve("migrated-village.sav"));
        migrated.door("equipment_shop_door", "M09", "player");
        assertEquals(new TilePosition(6, 5), migrated.game.runtime().movement().position("equipment_vendor"));
        assertEquals(2, migrated.game.silver());
        migrated.roundTrip(directory.resolve("migrated-shop.sav"));
        ContentInstallation.activate(home, V19);
        var rollback = new ChapterOnePlaythroughTest.Playthrough(StoryContentBundle.load(ContentInstallation.resolve(home)));
        rollback.game.restore(SaveFile.read(save));
        assertEquals(original, rollback.game.snapshot());
    }

    @Test void declaredRelocationStillRejectsWrongAnchorCollisionFormerCounterAndOtherActor() throws Exception {
        var old = new ChapterOnePlaythroughTest.Playthrough(HistoricalV19.load());
        var original = old.game.snapshot();
        var migrated = new ChapterOnePlaythroughTest.Playthrough(StoryContentBundle.load(migrationRoot(MIGRATION)));
        var initial = migrated.game.snapshot();
        var positions = new java.util.HashMap<>(original.world().positions());
        var facing = new java.util.HashMap<>(original.world().facing());
        positions.put("equipment_vendor", new TilePosition(34, 8));
        assertThrows(IllegalArgumentException.class, () -> migrated.game.restore(changedOccupancy(original, positions, facing)));
        positions.put("equipment_vendor", new TilePosition(31, 13));
        positions.put("player", new TilePosition(31, 13));
        assertThrows(IllegalArgumentException.class, () -> migrated.game.restore(changedOccupancy(original, positions, facing)));
        positions.put("player", new TilePosition(30, 12));
        assertThrows(IllegalArgumentException.class, () -> migrated.game.restore(changedOccupancy(original, positions, facing)));
        positions.put("player", original.world().positions().get("player"));
        positions.put("unexpected_actor", new TilePosition(34, 8));
        facing.put("unexpected_actor", Direction.UP);
        assertThrows(IllegalArgumentException.class, () -> migrated.game.restore(changedOccupancy(original, positions, facing)));
        positions.remove("unexpected_actor");
        facing.remove("unexpected_actor");
        facing.remove("equipment_vendor");
        assertThrows(IllegalArgumentException.class, () -> migrated.game.restore(changedOccupancy(original, positions, facing)));
        facing.put("equipment_vendor", original.world().facing().get("equipment_vendor"));
        String missing = positions.keySet().stream().filter(id -> !id.equals("player") && !id.equals("equipment_vendor"))
            .findFirst().orElseThrow();
        positions.remove(missing);
        facing.remove(missing);
        assertThrows(IllegalArgumentException.class, () -> migrated.game.restore(changedOccupancy(original, positions, facing)));
        assertEquals(initial, migrated.game.snapshot());
    }

    @Test void malformedRelocationConfigurationFailsBeforeRuntime() throws Exception {
        Path root = migrationRoot(MIGRATION.replace("toMap=M09", "toMap=M03"));
        assertInvalidRelocation(root);
        var chapter = root.resolve(CHAPTER);
        Files.writeString(chapter, Files.readString(chapter).replace("toMap=M03", "toMap=M09")
            .replace("fromTile=31,13", "fromTile=35,8"));
        assertInvalidRelocation(root);
    }

    private static void assertInvalidRelocation(Path root) {
        var failure = assertThrows(java.io.IOException.class, () -> StoryContentBundle.load(root));
        assertTrue(failure.getMessage().startsWith("Invalid content pack at "));
        var cause = assertInstanceOf(IllegalArgumentException.class, failure.getCause());
        assertEquals("Invalid static NPC relocation target: equipment_vendor", cause.getMessage());
    }
}
