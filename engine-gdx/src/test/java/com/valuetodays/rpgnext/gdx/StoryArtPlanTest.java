package com.valuetodays.rpgnext.gdx;

import com.valuetodays.rpgnext.core.content.ContentLoader;
import org.junit.jupiter.api.Test;
import java.io.InputStreamReader;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import static org.junit.jupiter.api.Assertions.*;

class StoryArtPlanTest {
    @Test void everyMapActorAndEncounterHasAnArtRole() throws Exception {
        try (var game = ContentLoader.class.getResourceAsStream("/content/prologue.properties");
             var art = StoryArtPlan.class.getResourceAsStream("/content/story-art.properties")) {
            assertNotNull(game);
            assertNotNull(art);
            var content = ContentLoader.load(new InputStreamReader(game, StandardCharsets.UTF_8));
            var source = new String(art.readAllBytes(), StandardCharsets.UTF_8);
            var plan = StoryArtPlan.load(content, new StringReader(source));
            for (var map : content.catalog().maps().values()) {
                assertNotNull(plan.theme(map.id()));
                map.npcSpawns().keySet().forEach(id -> assertNotNull(plan.role(id)));
            }
            assertEquals(StoryArtPlan.Role.BOSS, plan.role("encounter.boss"));
            assertThrows(IllegalArgumentException.class, () -> StoryArtPlan.load(content,
                new StringReader(source.replace("map.shrine=SHRINE", "map.shrine=INVALID"))));
            assertThrows(IllegalArgumentException.class, () -> StoryArtPlan.load(content,
                new StringReader(source.replace("actor.wei=BOSS", "actor.extra=BOSS"))));
        }
    }

    @Test void frameChoiceDependsOnLogicalStepNotFrameRate() {
        assertEquals(0, StoryArtPlan.walkFrame(false, 0));
        assertEquals(1, StoryArtPlan.walkFrame(true, 0));
        assertEquals(0, StoryArtPlan.walkFrame(true, .25));
        assertEquals(2, StoryArtPlan.walkFrame(true, .5));
        assertEquals(0, StoryArtPlan.walkFrame(true, .75));
        assertEquals(0, StoryArtPlan.walkFrame(true, 1));
        assertThrows(IllegalArgumentException.class, () -> StoryArtPlan.walkFrame(true, Double.NaN));
    }
}
