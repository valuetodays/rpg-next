package com.valuetodays.rpgnext.gdx;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.Set;
import java.util.stream.Collectors;
import static com.valuetodays.rpgnext.core.event.EventDefinition.*;

/** An isolated v22 proposal. No arbitrary input, installation or changes to the playtest pack. */
final class StoryCleanup {
    static final String REVISION = "chapter-01-f12-08-candidate";
    static final Set<String> REMOVED = Set.of("M03/npc_liuqinghe_treated",
        "M05/npc_shortknife_defeated", "M05/npc_club_defeated");

    static StoryContentBundle candidate(Path destination) throws IOException {
        StoryContentBundle.exportBundled(destination);
        var source = StoryContentBundle.load(destination);
        if (!source.manifest().revision().equals("chapter-01-classified-v22")) {
            throw new IllegalStateException("Revisit F12.08 for " + source.manifest().revision());
        }
        return pruneCopy(destination, source, REVISION);
    }

    // Called only on the fresh bundled export or the temporary integrated fixture.
    static StoryContentBundle pruneCopy(Path destination, StoryContentBundle source, String revision) throws IOException {
        var original = StoryIndex.from(source);
        var expected = new LinkedHashMap<>(original.nodes());
        var conflicts = StoryAudit.check(source, original).stream().filter(w -> w.code().equals("NPC"))
            .map(StoryAudit.Finding::event).collect(Collectors.toSet());
        if (!conflicts.equals(REMOVED)) {
            throw new IllegalStateException("Recheck actor conflicts " + conflicts);
        }
        var chapter = destination.resolve(source.manifest().chapter());
        var lines = new ArrayList<>(Files.readAllLines(chapter));
        for (var key : REMOVED) {
            var node = expected.remove(key);
            var event = node.event();
            if (event.repeat() != Repeat.REPEATABLE || event.triggers().size() != 1
                || !(event.triggers().getFirst() instanceof ActorInteraction)
                || event.actions().size() != 1 || !(event.actions().getFirst() instanceof Say)) {
                throw new IllegalStateException("Unsafe removal " + key);
            }
            String prefix = "map." + node.map() + ".";
            String list = prefix + "events=";
            lines.replaceAll(line -> line.startsWith(list)
                ? list + Arrays.stream(line.substring(list.length()).split(","))
                    .filter(id -> !id.equals(event.id())).collect(Collectors.joining(","))
                : line);
            lines.removeIf(line -> line.startsWith(prefix + "event." + event.id() + "."));
        }
        Files.write(chapter, lines);
        var manifest = destination.resolve(StoryContentBundle.MANIFEST);
        Files.writeString(manifest, Files.readString(manifest)
            .replace("revision=" + source.manifest().revision(), "revision=" + revision));
        var candidate = StoryContentBundle.load(destination);
        var actual = StoryIndex.from(candidate);
        if (!candidate.manifest().revision().equals(revision)
            || !new ArrayList<>(expected.values()).equals(new ArrayList<>(actual.nodes().values()))) {
            throw new IllegalStateException("Unexpected candidate changes");
        }
        return candidate;
    }
}
