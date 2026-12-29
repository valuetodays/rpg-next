package com.valuetodays.rpgnext.core.content;

import com.valuetodays.rpgnext.core.TilePosition;
import com.valuetodays.rpgnext.core.event.EventDefinition.SetObstacle;
import com.valuetodays.rpgnext.core.event.EventDefinition.TransferMap;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import java.util.List;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class DynamicObstacleContentTest {
    private static final String ACTION = "map.village.event.rest.action.1.";
    private static final String GROUP = """
        map.village.obstacles=gate
        map.village.obstacle.gate.tiles=8,4;7,4
        map.village.obstacle.gate.flag=gate_open
        map.village.obstacle.gate.blockedWhen=false
        """;

    private static String candidate() throws Exception {
        try (var input = ContentLoader.class.getResourceAsStream("/content/prologue.properties")) {
            assertNotNull(input);
            return new String(input.readAllBytes(), StandardCharsets.UTF_8)
                .replace(ACTION + "type=REST", ACTION + "type=SET_OBSTACLE")
                .replace(ACTION + "price=0", ACTION + "obstacle=gate\n" + ACTION + "blocked=false")
                .replace("objective.travel.conditions=FLAG_TRUE:briefed", "objective.travel.conditions=FLAG_TRUE:gate_open")
                + "\n" + GROUP;
        }
    }

    private static ContentPack read(String source) throws Exception {
        return ContentLoader.load(new StringReader(source));
    }

    @Test void loaderPreservesGroupOrderPolarityActionAndObjectiveReads() throws Exception {
        var pack = read(candidate());
        var map = pack.catalog().map("village");
        var group = map.dynamicObstacles().group("gate");
        assertEquals(List.of(new TilePosition(8, 4), new TilePosition(7, 4)), group.tiles());
        assertTrue(group.blocked(flag -> false));
        assertFalse(group.blocked(flag -> true));
        assertEquals(new SetObstacle("gate", false), map.events().stream()
            .filter(e -> e.id().equals("rest")).findFirst().orElseThrow().actions().getFirst());
        assertTrue(pack.objectives().stream().flatMap(o -> o.conditions().stream())
            .anyMatch(f -> f.flagId().equals("gate_open")));
    }

    @Test void strictFieldsAndLocalReferencesRejectMalformedContent() throws Exception {
        String valid = candidate();
        for (String source : List.of(valid.replace("obstacles=gate", "obstacles=gate,gate"),
            valid.replace("8,4;7,4", "8,4;8,4"), valid.replace("8,4;7,4", ""),
            valid.replace("flag=gate_open", "flag=bad id"), valid.replace("blockedWhen=false", "blockedWhen=False"),
            valid.replace(ACTION + "blocked=false", ACTION + "blocked=0"),
            valid.replace(ACTION + "obstacle=gate", ACTION + "obstacle=missing"),
            valid.replace("map.village.obstacles=gate", ""), valid + "map.village.obstacle.gate.extra=true\n",
            valid.replace("map.village.event.rest.lock=ALL", "map.village.event.rest.lock=NONE"))) {
            assertThrows(IllegalArgumentException.class, () -> read(source));
        }
    }

    @Test void rejectsStaticSpawnNpcAndIncomingTransferEvenWhenInitiallyOpen() throws Exception {
        String valid = candidate().replace("blockedWhen=false", "blockedWhen=true");
        read(valid);
        for (String tile : List.of("0,0", "12,1", "2,2", "3,2", "5,2")) {
            assertThrows(IllegalArgumentException.class, () -> read(valid.replace("8,4;7,4", tile)), tile);
        }
    }

    @Test void reservedFlagsRejectOrdinaryWritersAndOtherMaps() throws Exception {
        String valid = candidate();
        assertThrows(IllegalArgumentException.class, () -> read(valid.replace("flag=gate_open", "flag=briefed")
            .replace("FLAG_TRUE:gate_open", "FLAG_TRUE:briefed")));
        assertThrows(IllegalArgumentException.class, () -> read(valid + GROUP.replace("map.village.", "map.trail.")
            .replace("8,4;7,4", "4,2")));
    }

    @Test void chapterEntryProtectsItsOwnLandingBeforeResolvingOpener() throws Exception {
        var catalog = read(candidate()).catalog();
        var task = new StoryJournal.Task("next", "下一段", true, "ready",
            List.of(new StoryJournal.Step("done", "到达")));
        var entry = new ChapterRoute.Entry(task, new TransferMap("village", new TilePosition(7, 4), "intro"));
        var route = new ChapterRoute(List.of(entry), "结束");
        var error = assertThrows(IllegalArgumentException.class, () -> route.validateCatalog(catalog));
        assertTrue(error.getMessage().contains("chapter entry"), error::getMessage);
    }
}
