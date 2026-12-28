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
import java.util.stream.Collectors;

import static com.valuetodays.rpgnext.gdx.BattleSimulation.End;

/** Developer CLI and CSV reports. Never writes inside an input pack or a product save slot. */
public final class BattleSim {
    private static final BattleSimulation.Policy POLICY = BattleSimulation.Policy.BASIC_V1;
    private BattleSim() {}

    record Options(Path pack, int samples, long firstSeed, int maxRounds) {
        Options {
            if (samples < 1 || samples > BattleObservations.MAX_SAMPLES
                || maxRounds < 1 || maxRounds > BattleSimulation.MAX_ROUNDS) {
                throw new IllegalArgumentException("Invalid sample or round count");
            }
            Math.addExact(firstSeed, samples - 1L);
        }

        static Options parse(String[] args) {
            if (args.length > 4) {
                throw new IllegalArgumentException("Expected [content-pack or -] [samples] [first-seed] [max-rounds]");
            }
            return new Options(args.length == 0 || args[0].equals("-") ? null : Path.of(args[0]),
                args.length > 1 ? Integer.parseInt(args[1]) : 100,
                args.length > 2 ? Long.parseLong(args[2]) : 0,
                args.length > 3 ? Integer.parseInt(args[3]) : 128);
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
            var catalog = BattleObservations.capture(bundle, work);
            writeReports(run, catalog, options, revision, source);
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
        var definitions = new ArrayList<>(List.of(row("encounter", "status", "trigger_sources", "route", "map", "event",
            "scenario", "escape_chance")));
        var summaries = new ArrayList<>(List.of(row("encounter", "scenario", "policy", "seed_first", "seed_last",
            "max_rounds", "n", "victory", "defeat", "escaped", "timeout", "victory_ratio", "defeat_ratio",
            "escaped_ratio", "timeout_ratio", "round_min", "round_median", "round_p95", "round_max",
            "hp_start", "hp_end_min", "hp_end_max", "mp_start", "mp_end_min", "mp_end_max", "fallen_max",
            "consumed_units", "first_victory_seed", "first_defeat_seed", "first_escaped_seed", "first_timeout_seed")));
        var samples = new ArrayList<>(List.of(row("encounter", "scenario", "policy", "seed", "end", "rounds",
            "hp_before", "hp_after", "mp_before", "mp_after", "fallen", "consumed")));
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
            var rows = batch.samples();
            summaries.add(row(id, scenario.id(), POLICY, rows.getFirst().seed(), rows.getLast().seed(), batch.maxRounds(),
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
                samples.add(row(id, scenario.id(), POLICY, sample.seed(), sample.end(), sample.rounds(),
                    sample.hpBefore(), sample.hpAfter(), sample.mpBefore(), sample.mpAfter(), sample.fallen(), consumed(sample)));
            }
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
}
