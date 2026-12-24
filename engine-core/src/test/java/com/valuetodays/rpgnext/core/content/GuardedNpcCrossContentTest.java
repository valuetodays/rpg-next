package com.valuetodays.rpgnext.core.content;

import com.valuetodays.rpgnext.core.TilePosition;
import com.valuetodays.rpgnext.core.event.EventDefinition;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class GuardedNpcCrossContentTest {
    @Test void externalActionParsesGuardedDepartureThroughRealLoader() throws Exception {
        String source;
        try (var input = ContentLoader.class.getResourceAsStream("/content/prologue.properties")) {
            assertNotNull(input);
            source = new String(input.readAllBytes(), StandardCharsets.UTF_8);
        }
        String prefix = "map.village.event.briefing.";
        int start = source.indexOf(prefix + "lock=");
        int end = source.indexOf("map.village.event.gate_closed.triggers=", start);
        assertTrue(start >= 0 && end > start);
        String replacement = prefix + "lock=ALL\n"
            + prefix + "actions=1\n"
            + prefix + "action.1.type=NPC_CROSS_COMMIT\n"
            + prefix + "action.1.identity=char_zz\n"
            + prefix + "action.1.route=village/3,2/trail/4,2/UP\n"
            + prefix + "action.1.expected=briefed:false\n"
            + prefix + "action.1.updates=briefed:true\n";
        source = source.substring(0, start) + replacement + source.substring(end)
            + "\nmap.village.actor.elder.worldNpc=char_zz:HOME\n"
            + "map.trail.actor.watcher.worldNpc=char_zz:VISIT\n";
        var catalog = ContentLoader.load(new StringReader(source)).catalog();
        var event = catalog.map("village").events().stream()
            .filter(e -> e.id().equals("briefing")).findFirst().orElseThrow();
        var crossing = assertInstanceOf(EventDefinition.CrossNpc.class, event.actions().getFirst());
        assertEquals("char_zz", crossing.identity());
        assertEquals(new TilePosition(3, 2), crossing.passage().exit());
        assertEquals(new TilePosition(4, 2), crossing.passage().arrival());
        assertEquals(new EventDefinition.CommitFlags(Map.of("briefed", false), Map.of("briefed", true)),
            crossing.transition());
        assertEquals("village", catalog.worldNpcHomes().get("char_zz").mapId());
    }
}
