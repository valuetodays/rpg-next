package com.valuetodays.rpgnext.gdx;

import com.valuetodays.rpgnext.core.event.RuntimeCoordinator;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

final class ReplayCues {
    private record Cue(String key, String speaker, UiRichText text, String title) {}
    private final List<Cue> seen = new ArrayList<>();

    void clear() {
        seen.clear();
    }

    void observe(RuntimeCoordinator runtime) {
        var event = runtime.activeEvent();
        if (event == null) {
            return;
        }
        String key = event.eventId() + "#" + (event.actionIndex() + 1);
        var line = runtime.dialogue();
        if (line != null) {
            seen.add(new Cue(key, line.speaker(), UiRichText.dialogue(line.text()), null));
        } else if (runtime.prop() != null) {
            seen.add(new Cue(key, null, null, runtime.prop().title()));
        }
    }

    void check(String[] args) {
        var matches = seen.stream().filter(c -> c.key.equals(args[1])).toList();
        assertEquals(1, matches.size(), "Expected a unique wait from the preceding drain: " + args[1]);
        var cue = matches.getFirst();
        switch (args[0]) {
            case "expectSay" -> {
                assertNotNull(cue.text);
                assertEquals(args[2], cue.speaker);
                assertEquals(args[3], cue.text.plainText());
            }
            case "expectYellow" -> {
                assertNotNull(cue.text);
                assertTrue(cue.text.spans().contains(new UiRichText.Span(args[2], UiRichText.Tone.YELLOW)),
                    "Missing exact yellow span");
            }
            case "expectProp" -> assertEquals(args[2], cue.title);
            default -> throw new IllegalArgumentException(args[0]);
        }
    }
}
