package com.valuetodays.rpgnext.gdx;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.junit.jupiter.api.Assertions.*;

class StorySegmentsTest {
    @TempDir Path root;

    private static List<String> layout() throws IOException {
        try (var stream = StorySegmentsTest.class.getResourceAsStream("/f13/warehouse.segments")) {
            assertNotNull(stream);
            return new String(stream.readAllBytes(), StandardCharsets.UTF_8).lines().toList();
        }
    }

    @Test void bothPacksMatchDespiteDifferentClueOrderAndBattleNumbers() throws Exception {
        var lines = layout();
        var file = Files.write(root.resolve("仓房 线路.txt"), lines);
        var standard = StoryIndex.from(StoryContentBundle.load((Path) null));
        var assembled = StoryIndex.from(IntegratedPlaytestTest.assembled(root));
        assertEquals(List.of(), StorySegments.compare(standard, lines));
        assertEquals(List.of(), StorySegments.compare(assembled, lines));
        StoryDiff.main(new String[]{"--segments", file.toString()});
        StoryDiff.main(new String[]{"--segments", file.toString(), root.resolve("new").toString()});
        assertEquals(lines, Files.readAllLines(file));
    }

    @Test void reportsTheOriginalLocationsForSpeakerPropAndCommitInAnExternalCopy() throws Exception {
        var pack = root.resolve("new");
        var file = pack.resolve(IntegratedPlaytestTest.assembled(root).manifest().chapter());
        String changed = Files.readString(file)
            .replace("warehouse_battle_both.action.53.speaker=沈舟", "warehouse_battle_both.action.53.speaker=柳清禾")
            .replace("warehouse_battle_dock.action.78.style=TOKEN", "warehouse_battle_dock.action.78.style=PARCEL")
            .replace("warehouse_battle_pharmacy.action.80.updates=warehouse_resolved:true;copper_token_acquired:true;compensation_held:true",
                "warehouse_battle_pharmacy.action.80.updates=warehouse_resolved:true;copper_token_acquired:true");
        Files.writeString(file, changed);
        var rows = StorySegments.compare(StoryIndex.from(StoryDiff.Pack.open(pack).bundle()), layout());
        assertEquals(3, rows.size(), rows::toString);
        var line = rows.getFirst();
        assertTrue(line.startsWith("SEGMENT ending#1 "));
        for (var key : List.of("both#53", "dock#47", "pharmacy#47", "none#41")) {
            assertTrue(line.contains("M05/warehouse_battle_" + key), line);
        }
        assertTrue(line.contains("柳清禾") && line.contains("沈舟"), line);
        assertTrue(rows.get(1).startsWith("SEGMENT ending#32 ") && rows.get(1).contains("dock#78"));
        assertTrue(rows.get(2).startsWith("SEGMENT ending#34 ") && rows.get(2).contains("pharmacy#80"));
        assertEquals(changed, Files.readString(file));
        System.out.println("F25_SEGMENTS mismatches=" + rows.size() + " offsets=1,32,34");
    }

    @Test void privateStepsStayPrivateAndOnlyTheRelevantPairIsCompared() throws Exception {
        var pack = root.resolve("new");
        var file = pack.resolve(IntegratedPlaytestTest.assembled(root).manifest().chapter());
        String left = "warehouse_battle_both.action.49.text=";
        String right = "warehouse_battle_pharmacy.action.45.text=";
        String changed = Files.readString(file).replace(left, left + "复查");
        Files.writeString(file, changed);
        var index = StoryIndex.from(StoryDiff.Pack.open(pack).bundle());
        var rows = StorySegments.compare(index, layout());
        assertEquals(1, rows.size());
        String line = rows.getFirst();
        assertTrue(line.startsWith("SEGMENT pharmacyReply#1 ") && line.contains("both#49")
            && line.contains("pharmacy#45") && !line.contains("dock#"), line);
        assertEquals(List.of(), StorySegments.compare(index, List.of(
            "M05/warehouse_battle_both -=52 tail=34",
            "M05/warehouse_battle_none -=40 tail=34")));
        Files.writeString(file, changed.replace(right, right + "复查"));
        assertEquals(List.of(), StorySegments.compare(StoryIndex.from(StoryDiff.Pack.open(pack).bundle()), layout()));
    }

    @Test void rejectsAmbiguousIncompleteAndOutOfBoundsComparisons() throws Exception {
        var index = StoryIndex.from(StoryContentBundle.load((Path) null));
        String a = "M05/warehouse_battle_none ";
        String b = "M05/warehouse_battle_both ";
        for (var lines : List.of(List.of("# empty"), List.of("M05/unknown shared=1"),
            List.of(a + "shared=74", a + "shared=74"), List.of(a + "s=37 s=37"),
            List.of(a + "s=74", b + "s=86"), List.of(a + "s=74", b + "other=86"),
            List.of(a + "s=73", b + "s=73 -=13"), List.of(a + "s=75", b + "s=75 -=11"),
            List.of(a + "-=74"), List.of(a + "s=0"), List.of(a + "s=9999999999"))) {
            assertThrows(IllegalArgumentException.class, () -> StorySegments.compare(index, lines), lines::toString);
        }
        assertThrows(IllegalArgumentException.class, () -> StoryDiff.main(new String[]{"--segments"}));
    }
}
