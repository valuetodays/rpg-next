package com.valuetodays.rpgnext.gdx;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.junit.jupiter.api.Assertions.*;

class BattleSimTest {
    @TempDir Path root;
    private static final BattleSim.Revision REVISION = new BattleSim.Revision("a".repeat(40), true);

    @Test void optionsValidationAndCsvEscaping() {
        assertEquals(new BattleSim.Options(null, 100, 0, 128), BattleSim.Options.parse(new String[0]));
        assertEquals(new BattleSim.Options(null, 3, -2, 1), BattleSim.Options.parse(new String[]{"-", "3", "-2", "1"}));
        assertThrows(IllegalArgumentException.class, () -> BattleSim.Options.parse(new String[]{"-", "0"}));
        assertThrows(IllegalArgumentException.class, () -> BattleSim.Options.parse(new String[]{"-", "1001"}));
        assertThrows(IllegalArgumentException.class, () -> BattleSim.Options.parse(new String[]{"-", "1", "0", "1001"}));
        assertThrows(IllegalArgumentException.class, () -> BattleSim.Options.parse(new String[]{"-", "1", "0", "0"}));
        assertThrows(ArithmeticException.class, () -> BattleSim.Options.parse(new String[]{"-", "2", Long.toString(Long.MAX_VALUE)}));
        assertThrows(IllegalArgumentException.class, () -> BattleSim.Options.parse(new String[]{"-", "1", "0", "1", "x"}));
        assertThrows(IllegalArgumentException.class, () -> new BattleSim.Revision("unknown", false));
        assertEquals("\"中文,字\"\"符\",\"'=1+1\",\"-2\"", BattleSim.row("中文,字\"符", "=1+1", -2));
    }

    @Test void formalCsvHasOneRowPerSeedAndUnobservedDefinitionsNeverGetSamples() throws Exception {
        var project = Files.createDirectory(root.resolve("repo"));
        var options = new BattleSim.Options(null, 3, -2, 1);
        var a = BattleSim.run(project, options, REVISION);
        var b = BattleSim.run(project, options, REVISION);
        assertNotEquals(a, b);
        var expectedRoot = project.resolve("engine-gdx/build/reports/battle-sim");
        assertTrue(Files.isSameFile(expectedRoot, a.getParent()), "Report must be a direct child of the expected directory");
        assertTrue(Files.isSameFile(expectedRoot, b.getParent()), "Repeated run must use the same report directory");
        assertFalse(Files.exists(a.resolve("route-work")));
        for (String name : List.of("metadata.csv", "encounters.csv", "summary.csv", "samples.csv")) {
            assertEquals(Files.readString(a.resolve(name)), Files.readString(b.resolve(name)), name);
        }
        var definitions = Files.readAllLines(a.resolve("encounters.csv"));
        var summaries = Files.readAllLines(a.resolve("summary.csv"));
        var samples = Files.readAllLines(a.resolve("samples.csv"));
        var bundle = StoryContentBundle.load((Path) null);
        assertEquals(bundle.base().battle().encounters().size() + 1, definitions.size());
        long observed = definitions.stream().filter(line -> line.contains(",\"OBSERVED\",")).count();
        assertTrue(observed > 0);
        assertEquals(observed + 1, summaries.size());
        assertEquals(observed * 3 + 1, samples.size());
        for (String id : bundle.base().battle().encounters().keySet()) {
            var prefix = "\"" + id + "\",";
            boolean captured = definitions.stream().anyMatch(line -> line.startsWith(prefix + "\"OBSERVED\","));
            assertEquals(captured ? 3 : 0, samples.stream().filter(line -> line.startsWith(prefix)).count());
        }
        assertTrue(samples.stream().anyMatch(line -> line.contains(",\"-2\",\"TIMEOUT\",\"1\",")));
        assertTrue(Files.readString(a.resolve("metadata.csv")).contains(BattleSim.row("commit", REVISION.commit())));
        assertTrue(Files.readString(a.resolve("metadata.csv")).contains(BattleSim.row("worktree_dirty", true)));
        System.out.println("F15_CSV formal definitions=" + (definitions.size() - 1) + " summary=" + observed
            + " samples=" + (samples.size() - 1) + " repeated=identical");
    }

    @Test void externalPackIsReadOnlyAndOverlapIsRejectedBeforeWrites() throws Exception {
        var project = Files.createDirectory(root.resolve("repo"));
        var pack = root.resolve("external pack");
        StoryContentBundle.exportBundled(pack);
        var before = snapshot(pack);
        var output = BattleSim.run(project, new BattleSim.Options(pack, 2, 17, 128), REVISION);
        assertEquals(before, snapshot(pack));
        assertTrue(Files.readString(output.resolve("metadata.csv")).contains(BattleSim.row("source", pack.toRealPath().toString())));
        assertFalse(Files.exists(output.resolve("route-work")));
        // No new directories or files may be made when the project is itself the input pack.
        assertThrows(IOException.class, () -> BattleSim.run(pack, new BattleSim.Options(pack, 1, 0, 1), REVISION));
        assertEquals(before, snapshot(pack));
        System.out.println("F15_CSV external files=" + before.size() + " unchanged=true overlap=rejected");
    }

    private static Map<String, String> snapshot(Path pack) throws Exception {
        var hashes = new TreeMap<String, String>();
        try (var paths = Files.walk(pack)) {
            for (var file : paths.toList()) {
                String key = pack.relativize(file).toString();
                hashes.put(key, Files.isDirectory(file) ? "directory" :
                    HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(Files.readAllBytes(file))));
            }
        }
        return hashes;
    }
}
