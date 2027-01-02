package com.valuetodays.rpgnext.gdx;

import com.valuetodays.rpgnext.core.event.EventCatalog;
import com.valuetodays.rpgnext.core.event.EventDefinition.Say;
import java.util.HashMap;
import java.util.Map;
import java.util.Properties;

/** Only the current illustration reaches the painter. Validate old pair declarations on import. */
final class DialogueStage {
    record Cue(String map, String event, int index) {}
    record Pair(String left, String right) {}
    private final Map<Cue, Pair> cues;
    private final Map<String, StaticImageAssets.Draw> busts;

    private DialogueStage(Map<Cue, Pair> cues, Map<String, StaticImageAssets.Draw> busts) {
        this.cues = Map.copyOf(cues);
        this.busts = Map.copyOf(busts);
    }

    static DialogueStage parse(Properties p, EventCatalog catalog, CharacterArtPlan art,
                               Map<String, String> aliases, Map<String, StaticImageAssets.Definition> images) {
        var busts = new HashMap<String, StaticImageAssets.Draw>();
        for (var id : art.illustrations()) {
            var image = images.get(id);
            var region = crop(image.region(), (String) p.remove("dialogueCrop." + id));
            float scale = Math.min(216f / region.width(), 240f / region.height());
            busts.put(id, new StaticImageAssets.Draw(image.path(), region, 24, 0,
                region.width() * scale, region.height() * scale));
        }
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
        return new DialogueStage(cues, busts);
    }

    Pair legacyPair(Cue cue) {
        return cues.get(cue);
    }

    // Square menu portraits, including expression variants, are never dialogue art.
    StaticImageAssets.Draw speaker(CharacterArtPlan art, String actor) {
        String id = art.illustration(actor);
        return id == null ? null : busts.get(id);
    }

    static StaticImageAssets.Rect crop(StaticImageAssets.Rect region, String value) {
        int height = Math.max(1, Math.round(region.height() * .24f));
        int width = Math.min(region.width(), Math.max(1, Math.round(height * .88f)));
        int x = (region.width() - width) / 2;
        int y = 0;
        if (value != null) {
            String[] fields = value.split(",", -1);
            if (fields.length != 4) {
                throw new IllegalArgumentException("Expected dialogue crop x,y,width,height: " + value);
            }
            x = Integer.parseInt(fields[0]);
            y = Integer.parseInt(fields[1]);
            width = Integer.parseInt(fields[2]);
            height = Integer.parseInt(fields[3]);
            if (x < 0 || y < 0 || width < 1 || height < 1
                    || (long) x + width > region.width() || (long) y + height > region.height()) {
                throw new IllegalArgumentException("Dialogue crop outside illustration: " + value);
            }
        }
        return new StaticImageAssets.Rect(region.x() + x, region.y() + y, width, height);
    }
}
