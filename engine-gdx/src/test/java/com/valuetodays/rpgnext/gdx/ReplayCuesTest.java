package com.valuetodays.rpgnext.gdx;

import java.nio.file.Path;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.junit.jupiter.api.Assertions.*;

class ReplayCuesTest {
    @Test void checkPresentedWaitsAndFailureLocation(@TempDir Path root) throws Exception {
        var bundle = IntegratedPlaytestTest.assembled(root);
        var pharmacy = ReplayFileGuide.PHARMACY.lines();
        var lines = new ArrayList<>(pharmacy.subList(0, ReplayExample.lineOf(pharmacy, "door warehouse_door M05 player") - 1));
        lines.addAll(List.of("region dock_investigation dock_evidence_before", "drain",
            "complete dock_evidence_before", "door warehouse_door M05 player"));
        var warehouse = ReplayExample.WAREHOUSE.lines();
        lines.addAll(warehouse.subList(ReplayExample.lineOf(warehouse, "checkpoint 08"), warehouse.size()));
        int index = lines.lastIndexOf("drain") + 1;
        lines.addAll(index, List.of(
            "expectSay warehouse_battle_both#65 持棍棒的男子 交代这件事的人说，信若送到叶怀舟手里，就会有人重新去找那些藏起来的人。",
            "expectYellow warehouse_battle_both#65 重新去找那些藏起来的人",
            "expectProp warehouse_battle_both#84 旧式铜牌",
            "expectProp warehouse_battle_both#85 医药补偿"));
        StoryReplay.run("cues.story", lines, Files.createDirectory(root.resolve("good")), bundle);
        for (String bad : List.of("expectYellow warehouse_battle_both#65 叶怀舟",
                "expectSay warehouse_battle_both#65 持棍棒的男子 错误 台词",
                "expectProp warehouse_battle_both#85 旧式铜牌")) {
            lines.set(index, bad);
            var failure = assertThrows(AssertionError.class,
                () -> StoryReplay.run("bad.story", lines, Files.createTempDirectory(root, "bad"), bundle));
            assertTrue(failure.getMessage().startsWith("bad.story:" + (index + 1) + " [M05] " + bad), failure::getMessage);
        }
        lines.set(index, "map M05");
        var stale = assertThrows(AssertionError.class,
            () -> StoryReplay.run("stale.story", lines, Files.createDirectory(root.resolve("stale")), bundle));
        assertTrue(stale.getMessage().contains("stale.story:" + (index + 2) + " [M05] expectYellow"), stale::getMessage);
    }
}
