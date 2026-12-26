package com.valuetodays.rpgnext.gdx;

import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonWriter;
import com.valuetodays.rpgnext.core.TilePosition;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;

/** Replay the B2 delta on top of B1b2 without distributing the external art pack. */
class InteriorDoorCandidateTest {
    @TempDir Path directory;

    static StoryContentBundle candidate(Path root) throws IOException {
        var original = VillageBankSeamTest.exportSeam(root);
        String patch;
        try (var input = Objects.requireNonNull(InteriorDoorCandidateTest.class.getResourceAsStream("/b2/doors.csv"))) {
            patch = new String(input.readAllBytes(), StandardCharsets.UTF_8);
        }
        int changes = 0;
        int removed = 0;
        for (String id : List.of("M02", "M03", "M05", "M08", "M09")) {
            Path path = root.resolve(original.manifest().maps().get(id));
            var map = new JsonReader().parse(Files.readString(path));
            for (var layer = map.get("layers").child; layer != null; layer = layer.next) {
                String name = layer.getString("name");
                if ("M03".equals(id) && "Collision".equals(name)) {
                    var objects = layer.get("objects");
                    for (int i = objects.size - 1; i >= 0; i--) {
                        String object = objects.get(i).getString("name");
                        if (Set.of("shop-counter-front-left", "shop-counter-front-right").contains(object)) {
                            objects.remove(i);
                            removed++;
                        }
                    }
                }
                for (String row : patch.lines().skip(1).toList()) {
                    String[] fields = row.split(",");
                    if (!id.equals(fields[0]) || !name.equals(fields[1])) {
                        continue;
                    }
                    int index = Integer.parseInt(fields[3]) * map.getInt("width") + Integer.parseInt(fields[2]);
                    var cell = layer.get("data").get(index);
                    assertEquals(Integer.parseInt(fields[4]), cell.asInt(), row);
                    cell.set(Long.parseLong(fields[5]), null);
                    changes++;
                }
            }
            Files.writeString(path, map.toJson(JsonWriter.OutputType.json));
        }
        assertEquals(19, changes);
        assertEquals(2, removed);
        return StoryContentBundle.load(root);
    }

    @Test
    void onlyFourCounterFrontCellsBecomeWalkable() throws Exception {
        var original = StoryContentBundle.load((Path) null);
        var next = candidate(directory.resolve("pack"));
        assertEquals(original.portals(), next.portals());
        for (String id : original.maps().maps().keySet()) {
            var a = original.maps().map(id);
            var b = next.maps().map(id);
            assertEquals(a.triggers(), b.triggers());
            assertEquals(a.regions(), b.regions());
            assertEquals(a.spawns(), b.spawns());
            assertEquals(a.actors(), b.actors());
            for (int y = 0; y < a.height(); y++) {
                for (int x = 0; x < a.width(); x++) {
                    var tile = new TilePosition(x, y);
                    if (id.equals("M03") && y == 8 && Set.of(12, 13, 15, 16).contains(x)) {
                        assertFalse(a.collision().isWalkable(tile));
                        assertTrue(b.collision().isWalkable(tile));
                    } else {
                        assertEquals(a.collision().isWalkable(tile), b.collision().isWalkable(tile));
                    }
                }
            }
        }
    }

    @Test
    void walkThroughAllInteriorsWithOriginalArrivals() throws Exception {
        var p = new ChapterOnePlaythroughTest.Playthrough(candidate(directory.resolve("pack")));
        p.door("inn_door", "M02", "player");
        p.door("exit_to_kitchen", "M07", "player");
        p.door("exit_to_inn", "M02", "from_kitchen");
        p.door("exit_to_m01", "M01", "from_inn");
        p.door("equipment_shop_door", "M09", "player");
        p.door("exit_equipment_shop", "M01", "from_equipment_shop");
        p.enterElderHome();
        p.leaveElderHome();
        p.openInvestigation();
        p.door("exit_to_m01", "M01", "from_pharmacy");
        p.door("east_exit", "M04", "player");
        p.door("warehouse_door", "M05", "player");
        p.door("exit_to_m04", "M04", "from_warehouse");
    }
}
