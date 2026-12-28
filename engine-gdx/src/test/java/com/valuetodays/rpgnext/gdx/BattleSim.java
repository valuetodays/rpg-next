package com.valuetodays.rpgnext.gdx;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

import static com.valuetodays.rpgnext.gdx.BattleSimulation.End;

/** Developer CLI and CSV reports. Never writes inside an input pack or a product save slot. */
public final class BattleSim {
    private static final BattleSimulation.Policy POLICY = BattleSimulation.Policy.BASIC_V1;
    private BattleSim() {}

    enum Mode { SINGLE, COMPARE }

    record Options(Path pack, int samples, long firstSeed, int maxRounds, Mode mode) {
        Options(Path pack, int samples, long firstSeed, int maxRounds) {
            this(pack, samples, firstSeed, maxRounds, Mode.SINGLE);
        }

        Options {
            if (samples < 1 || samples > BattleObservations.MAX_SAMPLES
                || maxRounds < 1 || maxRounds > BattleSimulation.MAX_ROUNDS) {
                throw new IllegalArgumentException("Invalid sample or round count");
            }
            Objects.requireNonNull(mode);
            Math.addExact(firstSeed, samples - 1L);
        }

        static Options parse(String[] args) {
            if (args.length > 5) {
                throw new IllegalArgumentException("Expected [content-pack or -] [samples] [first-seed] [max-rounds] [single|compare]");
            }
            Mode mode = args.length < 5 ? Mode.SINGLE : switch (args[4]) {
                case "single" -> Mode.SINGLE;
                case "compare" -> Mode.COMPARE;
                default -> throw new IllegalArgumentException("Unknown report mode: " + args[4]);
            };
            return new Options(args.length == 0 || args[0].equals("-") ? null : Path.of(args[0]),
                args.length > 1 ? Integer.parseInt(args[1]) : 100,
                args.length > 2 ? Long.parseLong(args[2]) : 0,
                args.length > 3 ? Integer.parseInt(args[3]) : 128, mode);
        }
    }

    record Revision(String commit, boolean dirty) {
        Revision {
            if (commit == null || !commit.matches("[0-9a-f]{40}")) {
                throw new IllegalArgumentException("Expected full Git commit SHA");
            }
        }
    }

    private static String git(Path project, String... args) throws IOException, InterruptedException {
        var command = new ArrayList<>(List.of("git", "-C", project.toString()));
        command.addAll(List.of(args));
        var process = new ProcessBuilder(command).redirectErrorStream(true).start();
        String output;
        try (var in = process.getInputStream()) {
            output = new String(in.readAllBytes(), StandardCharsets.UTF_8).strip();
        }
        if (process.waitFor() != 0) {
            throw new IOException("Git provenance failed: " + output);
        }
        return output;
    }

    public static void main(String[] args) throws Exception {
        var options = Options.parse(args);
        var project = Path.of("").toRealPath();
        long start = System.nanoTime();
        System.out.println("START " + Instant.now());
        try {
            var revision = new Revision(git(project, "rev-parse", "HEAD"),
                !git(project, "status", "--porcelain", "--untracked-files=normal").isEmpty());
            var result = run(project, options, revision);
            System.out.println("BATTLE_SIM=" + result);
        } finally {
            System.out.println("END " + Instant.now() + " elapsed=" + (System.nanoTime() - start) / 1_000_000 + "ms");
        }
    }

    static Path outputRoot(Path project, Path source) throws IOException {
        Path root = project.toRealPath();
        Path desired = root.resolve("engine-gdx").resolve("build").resolve("reports").resolve("battle-sim");
        // Reject existing redirected components before creating anything, including Windows junctions.
        Path cursor = root;
        for (Path segment : root.relativize(desired)) {
            cursor = cursor.resolve(segment);
            if (Files.exists(cursor, LinkOption.NOFOLLOW_LINKS)
                && (!Files.isDirectory(cursor) || !cursor.toRealPath().equals(cursor))) {
                throw new IOException("Refusing redirected report directory: " + cursor);
            }
        }
        if (source != null && (desired.startsWith(source) || source.startsWith(desired))) {
            throw new IOException("Refusing overlapping input pack and report directory");
        }
        return desired;
    }

    static Path run(Path project, Options options, Revision revision) throws Exception {
        Path source = options.pack() == null ? null : options.pack().toRealPath();
        Path output = outputRoot(project, source);
        var bundle = StoryContentBundle.load(source);
        Files.createDirectories(output);
        if (!output.toRealPath().equals(output)) {
            throw new IOException("Refusing redirected report directory");
        }
        Path run = Files.createTempDirectory(output, "run-");
        Path work = run.resolve("route-work");
        boolean complete = false;
        try {
            if (options.mode() == Mode.COMPARE) {
                var catalogs = BattleObservations.captureEachRoute(bundle, work);
                writeComparison(run, catalogs, options, revision, source);
            } else {
                var catalog = BattleObservations.capture(bundle, work);
                writeReports(run, catalog, options, revision, source);
            }
            deleteTree(work);
            complete = true;
            return run;
        } finally {
            if (!complete) {
                deleteTree(run);
            }
        }
    }

    private static void deleteTree(Path root) throws IOException {
        if (Files.exists(root, LinkOption.NOFOLLOW_LINKS)) {
            try (var paths = Files.walk(root)) {
                for (var path : paths.sorted(Comparator.reverseOrder()).toList()) {
                    Files.deleteIfExists(path);
                }
            }
        }
    }

    static String row(Object... values) {
        var cells = new ArrayList<String>();
        for (var value : values) {
            String s = String.valueOf(value);
            // Prevent textual external data from becoming spreadsheet formulas. Numeric values remain numeric.
            if (value instanceof String && !s.isEmpty() && "=+-@\t\r\n".indexOf(s.charAt(0)) >= 0) {
                s = "'" + s;
            }
            cells.add("\"" + s.replace("\"", "\"\"") + "\"");
        }
        return String.join(",", cells);
    }

    private static String consumed(BattleObservations.Sample sample) {
        return sample.consumed().entrySet().stream()
            .map(e -> e.getKey() + "=" + e.getValue()).collect(Collectors.joining(";"));
    }

    private static Object first(BattleObservations.Batch batch, End end) {
        return batch.firstSeed().containsKey(end) ? batch.firstSeed().get(end) : "";
    }

    private static List<String> definitionRows() {
        return new ArrayList<>(List.of(row("encounter", "status", "trigger_sources", "route", "map", "event",
            "scenario", "escape_chance")));
    }

    private static List<String> summaryRows() {
        return new ArrayList<>(List.of(row("encounter", "scenario", "policy", "seed_first", "seed_last",
            "max_rounds", "n", "victory", "defeat", "escaped", "timeout", "victory_ratio", "defeat_ratio",
            "escaped_ratio", "timeout_ratio", "round_min", "round_median", "round_p95", "round_max",
            "hp_start", "hp_end_min", "hp_end_max", "mp_start", "mp_end_min", "mp_end_max", "fallen_max",
            "consumed_units", "first_victory_seed", "first_defeat_seed", "first_escaped_seed", "first_timeout_seed")));
    }

    private static List<String> sampleRows() {
        return new ArrayList<>(List.of(row("encounter", "scenario", "policy", "seed", "end", "rounds",
            "hp_before", "hp_after", "mp_before", "mp_after", "fallen", "consumed")));
    }

    private static void appendBatch(String id, String scenarioId, BattleObservations.Batch batch,
                                    List<String> summaries, List<String> samples) {
        var rows = batch.samples();
        summaries.add(row(id, scenarioId, batch.policy(), rows.getFirst().seed(), rows.getLast().seed(), batch.maxRounds(),
            rows.size(), batch.counts().get(End.VICTORY), batch.counts().get(End.DEFEAT),
            batch.counts().get(End.ESCAPED), batch.counts().get(End.TIMEOUT),
            batch.ratio(End.VICTORY), batch.ratio(End.DEFEAT), batch.ratio(End.ESCAPED), batch.ratio(End.TIMEOUT),
            batch.min(), batch.median(), batch.p95(), batch.max(), rows.getFirst().hpBefore(),
            rows.stream().mapToLong(BattleObservations.Sample::hpAfter).min().orElseThrow(),
            rows.stream().mapToLong(BattleObservations.Sample::hpAfter).max().orElseThrow(),
            rows.getFirst().mpBefore(), rows.stream().mapToLong(BattleObservations.Sample::mpAfter).min().orElseThrow(),
            rows.stream().mapToLong(BattleObservations.Sample::mpAfter).max().orElseThrow(),
            rows.stream().mapToLong(BattleObservations.Sample::fallen).max().orElseThrow(),
            rows.stream().flatMap(s -> s.consumed().values().stream()).mapToLong(Integer::longValue).sum(),
            first(batch, End.VICTORY), first(batch, End.DEFEAT), first(batch, End.ESCAPED), first(batch, End.TIMEOUT)));
        for (var sample : rows) {
            samples.add(row(id, scenarioId, batch.policy(), sample.seed(), sample.end(), sample.rounds(),
                sample.hpBefore(), sample.hpAfter(), sample.mpBefore(), sample.mpAfter(), sample.fallen(), consumed(sample)));
        }
    }

    private static void writeReports(Path run, BattleObservations.Catalog catalog, Options options,
                                     Revision revision, Path source) throws IOException {
        var metadata = new ArrayList<>(List.of(row("key", "value"),
            row("format", "battle-sim-v1"), row("commit", revision.commit()), row("worktree_dirty", revision.dirty()),
            row("revision", catalog.revision()), row("source", source == null ? "bundled" : source.toString()),
            row("routes", String.join(";", catalog.routes())), row("policy", POLICY),
            row("samples_per_observed", options.samples()), row("first_seed", options.firstSeed()),
            row("last_seed", Math.addExact(options.firstSeed(), options.samples() - 1L)), row("max_rounds", options.maxRounds()),
            row("median", "mean of two middle values"), row("p95", "nearest rank"),
            row("scope", "One observed starting state per encounter; not player win probability")));
        var definitions = definitionRows();
        var summaries = summaryRows();
        var samples = sampleRows();
        for (var entry : catalog.triggers().entrySet()) {
            String id = entry.getKey();
            var observed = catalog.observed().get(id);
            if (observed == null) {
                definitions.add(row(id, catalog.status(id), String.join(";", entry.getValue()), "", "", "", "", ""));
                System.out.println("F15_UNOBSERVED " + id + " " + catalog.status(id));
                continue;
            }
            var scenario = observed.scenario();
            definitions.add(row(id, catalog.status(id), String.join(";", entry.getValue()), observed.route(),
                observed.map(), observed.event(), scenario.id(), scenario.escapeChance()));
            var batch = BattleObservations.simulate(scenario, POLICY, options.firstSeed(), options.samples(), options.maxRounds());
            appendBatch(id, scenario.id(), batch, summaries, samples);
            System.out.println(BattleObservations.summary(catalog, id, batch));
        }
        metadata.add(row("loaded", catalog.triggers().size()));
        metadata.add(row("observed", catalog.observed().size()));
        metadata.add(row("sample_rows", samples.size() - 1));
        // Only emit a complete report after all simulations succeeded.
        Files.write(run.resolve("encounters.csv"), definitions, StandardCharsets.UTF_8);
        Files.write(run.resolve("summary.csv"), summaries, StandardCharsets.UTF_8);
        Files.write(run.resolve("samples.csv"), samples, StandardCharsets.UTF_8);
        Files.write(run.resolve("metadata.csv"), metadata, StandardCharsets.UTF_8);
        System.out.println("F15_EXPORT loaded=" + catalog.triggers().size() + " observed=" + catalog.observed().size()
            + " rows=" + (samples.size() - 1));
    }

    private static long units(BattleObservations.Sample sample) {
        return sample.consumed().values().stream().mapToLong(Integer::longValue).sum();
    }

    private static void writeComparison(Path run, List<BattleObservations.Catalog> catalogs, Options options,
                                        Revision revision, Path source) throws IOException {
        var tactical = BattleSimulation.Policy.TACTICAL_V1;
        var routes = catalogs.stream().flatMap(c -> c.routes().stream()).toList();
        var metadata = new ArrayList<>(List.of(row("key", "value"),
            row("format", "battle-sim-compare-v1"), row("commit", revision.commit()), row("worktree_dirty", revision.dirty()),
            row("revision", catalogs.getFirst().revision()), row("source", source == null ? "bundled" : source.toString()),
            row("routes", String.join(";", routes)), row("baseline_policy", POLICY), row("comparison_policy", tactical),
            row("samples_per_observed_per_policy", options.samples()), row("first_seed", options.firstSeed()),
            row("last_seed", Math.addExact(options.firstSeed(), options.samples() - 1L)), row("max_rounds", options.maxRounds()),
            row("median", "mean of two middle values"), row("p95", "nearest rank"),
            row("scope", "First observed starting state per route and encounter; not player win probability"),
            row("delta", "comparison minus baseline; same seed need not consume the same random draws")));
        var definitions = definitionRows();
        var summaries = summaryRows();
        var samples = sampleRows();
        var pairSummaries = new ArrayList<>(List.of(row("encounter", "scenario", "baseline_policy", "comparison_policy",
            "n", "changed_end", "mean_round_delta", "mean_hp_end_delta", "mean_mp_end_delta",
            "mean_fallen_delta", "consumed_units_delta")));
        var pairRows = new ArrayList<>(List.of(row("encounter", "scenario", "baseline_policy", "comparison_policy",
            "seed", "baseline_end", "comparison_end", "round_delta", "hp_end_delta", "mp_end_delta",
            "fallen_delta", "consumed_units_delta")));
        int observedCount = 0;
        for (var catalog : catalogs) {
            String route = catalog.routes().getFirst();
            for (var entry : catalog.triggers().entrySet()) {
                String id = entry.getKey();
                var observed = catalog.observed().get(id);
                if (observed == null) {
                    definitions.add(row(id, catalog.status(id), String.join(";", entry.getValue()), route, "", "", "", ""));
                    continue;
                }
                observedCount++;
                var scenario = observed.scenario();
                definitions.add(row(id, catalog.status(id), String.join(";", entry.getValue()), route,
                    observed.map(), observed.event(), scenario.id(), scenario.escapeChance()));
                var basic = BattleObservations.simulate(scenario, POLICY, options.firstSeed(), options.samples(), options.maxRounds());
                var other = BattleObservations.simulate(scenario, tactical, options.firstSeed(), options.samples(), options.maxRounds());
                appendBatch(id, scenario.id(), basic, summaries, samples);
                appendBatch(id, scenario.id(), other, summaries, samples);
                var pairs = BattleObservations.pair(observed, basic, observed, other);
                long changed = pairs.stream().filter(p -> p.baseline().end() != p.comparison().end()).count();
                pairSummaries.add(row(id, scenario.id(), POLICY, tactical, pairs.size(), changed,
                    pairs.stream().mapToInt(p -> p.comparison().rounds() - p.baseline().rounds()).average().orElseThrow(),
                    pairs.stream().mapToLong(p -> p.comparison().hpAfter() - p.baseline().hpAfter()).average().orElseThrow(),
                    pairs.stream().mapToLong(p -> p.comparison().mpAfter() - p.baseline().mpAfter()).average().orElseThrow(),
                    pairs.stream().mapToLong(p -> p.comparison().fallen() - p.baseline().fallen()).average().orElseThrow(),
                    pairs.stream().mapToLong(p -> units(p.comparison()) - units(p.baseline())).sum()));
                for (var pair : pairs) {
                    var a = pair.baseline();
                    var b = pair.comparison();
                    if (a.hpBefore() != b.hpBefore() || a.mpBefore() != b.mpBefore()) {
                        throw new IllegalStateException("Strategy initial state mismatch for " + scenario.id());
                    }
                    pairRows.add(row(id, scenario.id(), POLICY, tactical, a.seed(), a.end(), b.end(),
                        b.rounds() - a.rounds(), b.hpAfter() - a.hpAfter(), b.mpAfter() - a.mpAfter(),
                        b.fallen() - a.fallen(), units(b) - units(a)));
                }
            }
        }
        metadata.add(row("loaded", catalogs.getFirst().triggers().size()));
        metadata.add(row("definition_rows", definitions.size() - 1));
        metadata.add(row("observed_sources", observedCount));
        metadata.add(row("sample_rows", samples.size() - 1));
        metadata.add(row("pair_rows", pairRows.size() - 1));
        Files.write(run.resolve("encounters.csv"), definitions, StandardCharsets.UTF_8);
        Files.write(run.resolve("summary.csv"), summaries, StandardCharsets.UTF_8);
        Files.write(run.resolve("samples.csv"), samples, StandardCharsets.UTF_8);
        Files.write(run.resolve("pair-summary.csv"), pairSummaries, StandardCharsets.UTF_8);
        Files.write(run.resolve("pair-samples.csv"), pairRows, StandardCharsets.UTF_8);
        Files.write(run.resolve("metadata.csv"), metadata, StandardCharsets.UTF_8);
        System.out.println("F15_COMPARE_EXPORT routes=" + routes.size() + " definitions=" + (definitions.size() - 1)
            + " sources=" + observedCount + " samples=" + (samples.size() - 1) + " pairs=" + (pairRows.size() - 1));
    }
}
