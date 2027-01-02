package com.valuetodays.rpgnext.gdx;

import com.valuetodays.rpgnext.core.TilePosition;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;

class PlaytestPresentationTest {
    @TempDir Path root;

    @Test void worriedAndNeutralShareOneCropAcrossActualNightSceneLines() throws Exception {
        var bundle = IntegratedPlaytestTest.assembled(root);
        var art = bundle.art();
        var actions = bundle.chapter().catalog().map("M02").events().stream()
            .filter(e -> e.id().equals("night_scene")).findFirst().orElseThrow().actions();
        var draws = new HashMap<Integer, StaticImageAssets.Draw>();
        for (int number : new int[]{38, 39, 40, 47}) {
            var line = (com.valuetodays.rpgnext.core.event.EventDefinition.Say) actions.get(number - 1);
            var actor = art.identityForActor(line.portraitActor());
            var draw = art.dialogueStage().speaker(art.characterArt(), actor);
            assertEquals("illustrations/" + (number % 2 == 0 ? "char_b" : "char_a") + "_full.png", draw.path());
            assertEquals(24f, draw.x());
            assertEquals(240f, draw.height(), .001f);
            assertEquals(draw.width() / draw.height(), (float) draw.region().width() / draw.region().height(), .001f);
            if (number <= 40) {
                assertEquals("WORRIED", line.expression());
                assertTrue(art.characterArt().portrait(actor, line.expression()).endsWith("_worried"));
            }
            draws.put(number, draw);
        }
        assertSame(draws.get(38), draws.get(40));
        assertSame(draws.get(39), draws.get(47));
        var third = art.dialogueStage().speaker(art.characterArt(), "char_d");
        assertEquals(24f, third.x());
        assertEquals(240f, third.height(), .001f);
        assertNull(art.dialogueStage().speaker(art.characterArt(), "innkeeper"));
    }

    @Test void allEightMapsKeepPortalsAndOnlyFiveOverlayCellsChange() throws Exception {
        var before = QuestHandoffTest.presentationCandidate(root.resolve("original"));
        var after = IntegratedPlaytestTest.assembled(root);
        assertEquals(before.portals(), after.portals());
        assertEquals(8, after.maps().maps().size());
        assertEquals(15, after.portals().values().stream().mapToInt(java.util.List::size).sum());
        var changed = new HashSet<String>();
        for (String id : before.maps().maps().keySet()) {
            var a = before.maps().map(id);
            var b = after.maps().map(id);
            assertEquals(a.triggers(), b.triggers());
            assertEquals(a.regions(), b.regions());
            assertEquals(a.spawns(), b.spawns());
            assertEquals(a.objectLayers(), b.objectLayers());
            assertEquals(a.tileLayers().size(), b.tileLayers().size());
            for (int index = 0; index < a.width() * a.height(); index++) {
                int x = index % a.width();
                int row = index / a.width();
                var tile = new TilePosition(x, a.height() - row - 1);
                assertEquals(a.collision().isWalkable(tile), b.collision().isWalkable(tile));
                for (int i = 0; i < a.tileLayers().size(); i++) {
                    var old = a.tileLayers().get(i);
                    var now = b.tileLayers().get(i);
                    assertEquals(old.name(), now.name());
                    if (old.gidAt(index) != now.gidAt(index)) {
                        assertEquals("Ground Decoration", old.name());
                        assertEquals(4, old.gidAt(index));
                        assertEquals(0, now.gidAt(index));
                        assertTrue(after.portals().get(id).stream().anyMatch(m -> m.tile().equals(tile)));
                        assertTrue(changed.add(id + "/" + x + "/" + row));
                    }
                }
            }
        }
        assertEquals(Set.of("M02/10/14", "M03/8/12", "M05/10/14", "M08/1/4", "M09/1/4"), changed);
    }
}
