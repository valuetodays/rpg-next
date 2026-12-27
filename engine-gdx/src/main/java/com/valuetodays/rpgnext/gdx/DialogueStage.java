package com.valuetodays.rpgnext.gdx;

import com.valuetodays.rpgnext.core.event.EventCatalog;
import com.valuetodays.rpgnext.core.event.EventDefinition.Say;
import java.util.HashMap;
import java.util.Map;
import java.util.Properties;

/** Stateless projections of explicitly authored pairs. Each action can name a different listener. */
final class DialogueStage {
    record Cue(String map, String event, int index) {}
    record Pair(String left, String right) {}
    record Figure(CharacterArtPlan.SpeakerArt art, boolean speaking) {}
    record Frame(Figure left, Figure right) {}
    private final Map<Cue, Pair> cues;

    private DialogueStage(Map<Cue, Pair> cues) {
        this.cues = Map.copyOf(cues);
    }

    static DialogueStage parse(Properties p, EventCatalog catalog, CharacterArtPlan art, Map<String, String> aliases) {
        var cues = new HashMap<Cue, Pair>();
        for (String key : p.stringPropertyNames()) {
            if (!key.startsWith("dialoguePair.")) {
                continue;
            }
            String[] path = key.split("\\.", 3);
            if (path.length != 3 || !catalog.maps().containsKey(path[1])) {
                throw new IllegalArgumentException("Unknown dialogue map " + key);
            }
            var actions = catalog.map(path[1]).events().stream().filter(e -> e.id().equals(path[2]))
                .findFirst().orElseThrow(() -> new IllegalArgumentException("Unknown dialogue event " + key)).actions();
            for (String block : p.remove(key).toString().split(";", -1)) {
                String[] parts = block.split(":", -1);
                String[] actors = parts[0].split(",", -1);
                if (parts.length != 2 || actors.length != 2 || actors[0].equals(actors[1])
                    || !art.knowsActor(actors[0]) || !art.knowsActor(actors[1])
                    || aliases.containsKey(actors[0]) || aliases.containsKey(actors[1])) {
                    throw new IllegalArgumentException("Invalid dialogue identities " + key);
                }
                var pair = new Pair(actors[0], actors[1]);
                for (String number : parts[1].split(",", -1)) {
                    int index = Integer.parseInt(number) - 1;
                    if (index < 0 || index >= actions.size() || !(actions.get(index) instanceof Say line)
                        || line.portraitActor() == null) {
                        throw new IllegalArgumentException("Expected named SAY at " + key + " " + number);
                    }
                    String speaker = aliases.getOrDefault(line.portraitActor(), line.portraitActor());
                    if ((!speaker.equals(pair.left()) && !speaker.equals(pair.right()))
                        || cues.putIfAbsent(new Cue(path[1], path[2], index), pair) != null) {
                        throw new IllegalArgumentException("Mismatched or duplicate speaker cue " + key + " " + number);
                    }
                }
            }
        }
        return new DialogueStage(cues);
    }

    Frame frame(CharacterArtPlan art, Cue cue, String speaker, String expression) {
        var image = art.speaker(speaker, expression);
        if (image == null) {
            return null;
        }
        var active = new Figure(image, true);
        Pair pair = cue == null ? null : cues.get(cue);
        if (pair == null || (!speaker.equals(pair.left()) && !speaker.equals(pair.right()))) {
            return new Frame(active, null);
        }
        boolean onLeft = speaker.equals(pair.left());
        var listener = art.speaker(onLeft ? pair.right() : pair.left(), null);
        if (listener == null) {
            return new Frame(active, null);
        }
        var passive = new Figure(listener, false);
        return onLeft ? new Frame(active, passive) : new Frame(passive, active);
    }
}
