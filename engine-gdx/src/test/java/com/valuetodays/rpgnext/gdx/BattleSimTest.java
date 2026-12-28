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


    @Test void comparisonCsvJoinsBothPoliciesByRealScenarioAndSeedAndIsRepeatable() throws Exception {
        var project = Files.createDirectory(root.resolve("repo"));
        var options = BattleSim.Options.parse(new String[]{"-", "2", "-1", "128", "compare"});
        assertEquals(BattleSim.Mode.COMPARE, options.mode());
        assertEquals(BattleSim.Mode.SINGLE, BattleSim.Options.parse(new String[]{"-", "2", "-1", "128", "single"}).mode());
        assertThrows(IllegalArgumentException.class, () -> BattleSim.Options.parse(new String[]{"-", "2", "0", "128", "compare", "extra"}));
        var a = BattleSim.run(project, options, REVISION);
        var b = BattleSim.run(project, options, REVISION);
        assertNotEquals(a, b);
        assertFalse(Files.exists(a.resolve("route-work")));
        for (String name : List.of("metadata.csv", "encounters.csv", "summary.csv", "samples.csv", "pair-summary.csv", "pair-samples.csv")) {
            assertEquals(Files.readString(a.resolve(name)), Files.readString(b.resolve(name)), name);
        }
        var definitions = data(a, "encounters.csv");
        var summaries = data(a, "summary.csv");
        var samples = data(a, "samples.csv");
        var pairSummaries = data(a, "pair-summary.csv");
        var pairs = data(a, "pair-samples.csv");
        var bundle = StoryContentBundle.load((Path) null);
        assertEquals(StoryCoverage.ROUTES.size() * bundle.base().battle().encounters().size(), definitions.size());
        assertEquals(StoryCoverage.ROUTES.keySet(), definitions.stream().map(r -> r.get(3)).collect(java.util.stream.Collectors.toSet()));
        var scenarios = definitions.stream().filter(r -> r.get(1).equals("OBSERVED")).map(r -> r.get(6))
            .collect(java.util.stream.Collectors.toSet());
        assertFalse(scenarios.isEmpty());
        assertEquals(scenarios.size() * 2, summaries.size());
        assertEquals(scenarios.size() * 4, samples.size());
        assertEquals(scenarios.size(), pairSummaries.size());
        assertEquals(scenarios.size() * 2, pairs.size());
        assertEquals(scenarios, samples.stream().map(r -> r.get(1)).collect(java.util.stream.Collectors.toSet()));
        var byKey = new java.util.HashMap<List<String>, List<String>>();
        for (var sample : samples) {
            assertNull(byKey.put(List.of(sample.get(1), sample.get(2), sample.get(3)), sample));
        }
        var pairKeys = new java.util.HashSet<List<String>>();
        for (var pair : pairs) {
            assertTrue(pairKeys.add(List.of(pair.get(1), pair.get(4))));
            assertEquals("BASIC_V1", pair.get(2));
            assertEquals("TACTICAL_V1", pair.get(3));
            var base = byKey.get(List.of(pair.get(1), pair.get(2), pair.get(4)));
            var other = byKey.get(List.of(pair.get(1), pair.get(3), pair.get(4)));
            assertNotNull(base);
            assertNotNull(other);
            assertEquals(base.get(4), pair.get(5));
            assertEquals(other.get(4), pair.get(6));
            assertEquals(base.get(6), other.get(6));
            assertEquals(base.get(8), other.get(8));
            assertEquals(Integer.parseInt(other.get(5)) - Integer.parseInt(base.get(5)), Integer.parseInt(pair.get(7)));
            assertEquals(Long.parseLong(other.get(7)) - Long.parseLong(base.get(7)), Long.parseLong(pair.get(8)));
            assertEquals(Long.parseLong(other.get(9)) - Long.parseLong(base.get(9)), Long.parseLong(pair.get(9)));
            assertEquals(Long.parseLong(other.get(10)) - Long.parseLong(base.get(10)), Long.parseLong(pair.get(10)));
            assertEquals(units(other.get(11)) - units(base.get(11)), Long.parseLong(pair.get(11)));
        }
        for (var summary : pairSummaries) {
            var rows = pairs.stream().filter(r -> r.get(1).equals(summary.get(1))).toList();
            assertEquals(2, rows.size());
            assertEquals(rows.size(), Integer.parseInt(summary.get(4)));
            assertEquals(rows.stream().filter(r -> !r.get(5).equals(r.get(6))).count(), Long.parseLong(summary.get(5)));
            for (int i = 6; i <= 9; i++) {
                final int column = i + 1;
                assertEquals(rows.stream().mapToLong(r -> Long.parseLong(r.get(column))).average().orElseThrow(),
                    Double.parseDouble(summary.get(i)), 1e-10);
            }
            assertEquals(rows.stream().mapToLong(r -> Long.parseLong(r.get(11))).sum(), Long.parseLong(summary.get(10)));
        }
        var metadata = Files.readAllLines(a.resolve("metadata.csv"));
        assertTrue(metadata.contains(BattleSim.row("format", "battle-sim-compare-v1")));
        assertTrue(metadata.contains(BattleSim.row("observed_sources", scenarios.size())));
        assertTrue(metadata.contains(BattleSim.row("sample_rows", samples.size())));
        assertTrue(metadata.contains(BattleSim.row("pair_rows", pairs.size())));
        System.out.println("F15_COMPARE_CSV definitions=" + definitions.size() + " sources=" + scenarios.size()
            + " samples=" + samples.size() + " pairs=" + pairs.size() + " joined=true repeated=identical");
    }

    @Test void comparisonExternalPackIsReadOnlyAndOverlapStillRejected() throws Exception {
        var project = Files.createDirectory(root.resolve("repo"));
        var pack = root.resolve("external compare pack");
        StoryContentBundle.exportBundled(pack);
        var before = snapshot(pack);
        var options = new BattleSim.Options(pack, 1, 0, 1, BattleSim.Mode.COMPARE);
        var result = BattleSim.run(project, options, REVISION);
        assertEquals(before, snapshot(pack));
        assertFalse(Files.exists(result.resolve("route-work")));
        assertFalse(data(result, "pair-samples.csv").isEmpty());
        assertTrue(Files.readAllLines(result.resolve("metadata.csv")).contains(BattleSim.row("source", pack.toRealPath().toString())));
        assertThrows(IOException.class, () -> BattleSim.run(pack, options, REVISION));
        assertEquals(before, snapshot(pack));
        System.out.println("F15_COMPARE_EXTERNAL files=" + before.size() + " unchanged=true overlap=rejected");
    }

    // The controlled bundled report uses plain identifiers and no embedded quote-delimiters;
    // general external data escaping has its own regression in optionsValidationAndCsvEscaping.
    private static List<List<String>> data(Path folder, String name) throws IOException {
        return Files.readAllLines(folder.resolve(name)).stream().skip(1)
            .map(line -> List.of(line.substring(1, line.length() - 1).split("\",\"", -1))).toList();
    }

    private static long units(String consumed) {
        if (consumed.isEmpty()) {
            return 0;
        }
        return java.util.Arrays.stream(consumed.split(";")).mapToLong(item -> Long.parseLong(item.substring(item.lastIndexOf('=') + 1))).sum();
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
