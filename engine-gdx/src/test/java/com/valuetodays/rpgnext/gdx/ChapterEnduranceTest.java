package com.valuetodays.rpgnext.gdx;

import com.valuetodays.rpgnext.core.content.GameSession;
import com.valuetodays.rpgnext.core.content.SaveFile;
import java.lang.management.ManagementFactory;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.junit.jupiter.api.Assertions.*;

class ChapterEnduranceTest {
    private static long collections() {
        return ManagementFactory.getGarbageCollectorMXBeans().stream()
            .mapToLong(bean -> Math.max(0, bean.getCollectionCount())).sum();
    }

    private static long heap() {
        return ManagementFactory.getMemoryMXBean().getHeapMemoryUsage().getUsed();
    }

    @Test void repeatWorldAndCheckpointCycles(@TempDir Path root) throws Exception {
        var bundle = StoryContentBundle.load((Path) null);
        var p = new ChapterOnePlaythroughTest.Playthrough(bundle);
        Path points = root.resolve("points");
        ChapterOnePlaythroughTest.recordedRoute(bundle, points, "full", (game, restored) -> {});
        Path slot = points.resolve("point-8.sav");
        var before = SaveFile.read(slot);
        long started = System.nanoTime();
        long gc = collections();
        long baseline = heap();
        for (int i = 1; i <= 1000; i++) {
            p.door("pharmacy_door", "M03", "player");
            p.door("exit_to_m01", "M01", "from_pharmacy");
            p.game.openInventory();
            assertEquals(GameSession.Mode.INVENTORY, p.game.mode());
            p.game.closeInventory();
            assertEquals(GameSession.Mode.EXPLORING, p.game.mode());
            if (i % 10 == 0) {
                p.roundTrip(root.resolve("repeat.sav"));
            }
        }
        long afterTravel = heap();
        for (int i = 0; i < 200; i++) {
            p.game.restore(SaveFile.read(slot));
            assertEquals(before, p.game.snapshot());
            p.speed();
            long xp = p.game.experience();
            long silver = p.game.silver();
            p.enter("warehouse_battle");
            p.expectEvent("warehouse_battle_both");
            p.drain();
            assertEquals(GameSession.Mode.BATTLE, p.game.mode());
            p.fight(true);
            p.drain();
            p.flag("warehouse_resolved");
            assertEquals(silver, p.game.silver());
            assertEquals(xp + 12, p.game.experience());
            assertTrue(p.game.canSave());
            assertFalse(p.game.runtime().movement().positions().containsKey("club"));
        }
        assertEquals(before, SaveFile.read(slot));
        try (var files = Files.walk(root)) {
            assertFalse(files.anyMatch(f -> f.getFileName().toString().startsWith(".rpg-save-")));
        }
        System.out.println("F43 doors=2000 inventory=1000 roundTrips=100 warehouse=200 dirty=0");
        System.err.printf("F43 elapsedMs=%d heapBytes=%d,%d,%d gc=%d%n",
            (System.nanoTime() - started) / 1_000_000, baseline, afterTravel, heap(), collections() - gc);
    }
}
