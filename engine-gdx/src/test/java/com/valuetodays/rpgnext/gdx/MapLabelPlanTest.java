package com.valuetodays.rpgnext.gdx;

import com.valuetodays.rpgnext.core.content.GameSession;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.TreeMap;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static com.valuetodays.rpgnext.gdx.MapLabelPlan.*;
import static org.junit.jupiter.api.Assertions.*;

class MapLabelPlanTest {
    @Test void edgesMotionPriorityAndCrowding() {
        var planner = new MapLabelPlan();
        var hero = new Label("hero", 0, 5, 45, 50, 20);
        var npc = new Label("visitor", 1, 22, 45, 80, 20);
        var pair = planner.layout(List.of(npc, hero), 160, 100);
        assertEquals(1, pair.collisions());
        assertEquals(2, pair.clipped());
        assertEquals(25f, pair.placed().get("hero").y());
        var moving = new Label("visitor", 1, 125, 45, 80, 20);
        var next = planner.layout(List.of(hero, moving), 160, 100);
        assertEquals(pair.placed().get("visitor").y(), next.placed().get("visitor").y());
        assertEquals(List.of("visitor"), planner.layout(List.of(npc, hero), 60, 45).unresolved());
        assertThrows(IllegalArgumentException.class, () -> planner.layout(List.of(npc, npc), 90, 45));
    }

    @Test void sampleMovingActorsAndMapMarkers(@TempDir Path root) throws Exception {
        var bundle = StoryContentBundle.load((Path) null);
        var totals = new TreeMap<String, int[]>();
        var plans = new java.util.HashMap<String, MapLabelPlan>();
        var reversePlans = new TreeMap<String, MapLabelPlan>();
        var cameras = new java.util.HashMap<String, ExplorationCamera>();
        ChapterOnePlaythroughTest.recordedRoute(bundle, root.resolve("route"), "both", (game, restored) -> {
            if (game.mode() != GameSession.Mode.EXPLORING) {
                return;
            }
            var r = game.runtime();
            String id = r.map().id();
            int[] counts = totals.computeIfAbsent(id, key -> new int[5]);
            if (counts[0]++ % 10 != 0) {
                return;
            }
            var grid = r.map().collision().grid();
            float size = grid.tileSize();
            var camera = cameras.computeIfAbsent(id, key -> new ExplorationCamera());
            camera.update(grid, r.cameraAnchor(), id, r.mapLoadId(), .1f, bundle.maps().neighbors(id));
            float w = ExplorationCamera.VIEW_WIDTH;
            float h = ExplorationCamera.VIEW_HEIGHT;
            float dx = w / 2 - camera.x();
            float dy = h / 2 - camera.y();
            var labels = new ArrayList<Label>();
            for (String actor : r.movement().positions().keySet()) {
                var anchor = r.movement().renderAnchor(actor);
                boolean leader = actor.equals("player");
                String name = leader ? MapLeaderAppearance.resolve(bundle.art(), game).name()
                    : bundle.art().actorName(actor, game.mapView().npcNames().get(actor));
                labels.add(new Label("actor/" + actor, leader ? 0 : 2, anchor.x() + dx,
                    anchor.y() + dy + size * 2.05f, Math.max(22, name.length() * 22), 24));
            }
            for (var marker : bundle.portals().getOrDefault(id, List.of())) {
                var p = marker.tile();
                labels.add(new Label("door/" + p + "/" + marker.label(), 1, (p.x() + .5f) * size + dx,
                    (p.y() + 1.4f) * size + dy, marker.label().length() * 22, 24));
            }
            for (var marker : game.shopMarkers()) {
                var p = marker.labelTile();
                labels.add(new Label("shop/" + p, 1, (p.x() + .5f) * size + dx,
                    (p.y() + 1) * size + 23 + dy, 88, 23));
            }
            for (var marker : game.lootMarkers()) {
                for (var p : marker.tiles()) {
                    labels.add(new Label("loot/" + marker.id() + "/" + p, 3, p.x() * size + 20 + dx,
                        (p.y() + 1.2f) * size + dy, marker.name().length() * 22, 24));
                }
            }
            labels.removeIf(l -> l.center() < 0 || l.center() > w || l.top() < 0 || l.top() > h + 76);
            var result = plans.computeIfAbsent(id, key -> new MapLabelPlan()).layout(labels, w, h);
            var reverse = reversePlans.computeIfAbsent(id, key -> new MapLabelPlan());
            assertEquals(result, reverse.layout(labels.reversed(), w, h), id + " sample " + counts[1]);
            trace(id, counts[1], r.activeEvent() == null ? "-" : r.activeEvent().eventId()
                + "#" + (r.activeEvent().actionIndex() + 1), dx, dy, labels, result);
            var boxes = new ArrayList<>(result.placed().values());
            assertEquals(labels.size(), boxes.size() + result.unresolved().size());
            for (int i = 0; i < boxes.size(); i++) {
                assertTrue(boxes.get(i).fits(w, h));
                for (int j = 0; j < i; j++) {
                    assertFalse(boxes.get(i).overlaps(boxes.get(j)));
                }
            }
            assertTrue(result.unresolved().isEmpty(), () -> id + result.unresolved());
            counts[1]++;
            counts[2] += result.collisions();
            counts[3] += result.clipped();
            counts[4] += result.unresolved().size();
        });
        assertTrue(totals.size() >= 4);
        totals.forEach((id, c) -> System.out.printf("F37 %s samples=%d pairs=%d edges=%d unresolved=%d%n",
            id, c[1], c[2], c[3], c[4]));
    }

    // Keep the original stdout summary intact. Exact float coordinates allow offline replay from XML.
    private static void trace(String map, int sample, String event, float dx, float dy,
                              List<Label> labels, Result result) {
        var sorted = labels.stream().sorted(java.util.Comparator.comparing(Label::id)).toList();
        var raw = new TreeMap<String, Box>();
        var pairs = new ArrayList<String>();
        var coordinates = new ArrayList<String>();
        for (var label : sorted) {
            var box = new Box(label.center() - label.width() / 2, label.top() - label.height(),
                label.width(), label.height());
            for (var other : raw.entrySet()) {
                if (other.getValue().overlaps(box)) {
                    pairs.add(other.getKey() + "+" + label.id());
                }
            }
            raw.put(label.id(), box);
            coordinates.add(label.id() + "=" + Float.toHexString(box.x()) + "," + Float.toHexString(box.y())
                + "," + box.w() + "," + box.h());
        }
        assertEquals(result.collisions(), pairs.size());
        System.err.println("F37_FRAME " + map + " " + sample + " " + event + " "
            + Float.toHexString(dx) + "," + Float.toHexString(dy) + " " + pairs.size() + " "
            + String.join(";", pairs) + " | " + String.join(";", coordinates));
    }
}
