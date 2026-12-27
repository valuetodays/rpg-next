package com.valuetodays.rpgnext.gdx;

import com.valuetodays.rpgnext.core.event.EventMatcher;
import com.valuetodays.rpgnext.core.item.ItemDefinition.Equipment;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;

class PossessionGateTest {
    @TempDir Path root;

    private StoryContentBundle chapter(String check) throws Exception {
        Path pack = Files.createTempDirectory(root, "fixture").resolve("pack");
        StoryContentBundle.exportBundled(pack);
        var original = StoryContentBundle.load(pack);
        var path = pack.resolve(original.manifest().chapter());
        if (check.equals("ifequip coat")) {
            var items = pack.resolve("content/items.json");
            Files.writeString(items, Files.readString(items).replace("\"initial\": {", "\"initial\": {\"coat\":1,"));
        }
        String source = Files.readString(path).replace("map.M01.events=", "map.M01.events=gear_probe,");
        Files.writeString(path, source + """

            map.M01.event.gear_probe.triggers=ACTOR:zhou
            map.M01.event.gear_probe.conditions=%s
            map.M01.event.gear_probe.actions=1
            map.M01.event.gear_probe.action.1.type=SAY
            map.M01.event.gear_probe.action.1.speaker=周师傅
            map.M01.event.gear_probe.action.1.text=好剑。
            map.M01.event.gear_probe.repeat=REPEATABLE
            map.M01.event.gear_probe.priority=900
            map.M01.event.gear_probe.lock=PARTICIPANTS
            """.formatted(check));
        return StoryContentBundle.load(pack);
    }

    private void branch(ChapterOnePlaythroughTest.Playthrough p, boolean expected) {
        var game = p.game;
        var bag = game.bag();
        var worn = game.heroState().equipment();
        assertEquals(expected, !game.eventInteractionTargets(Set.of("gear_probe")).isEmpty());
        p.talkActor("zhou", expected ? "gear_probe" : "npc_zhou_default");
        assertEquals(bag, game.bag());
        assertEquals(worn, game.heroState().equipment());
    }

    @Test void heroGearAndBagDriveOppositeBranchesAcrossRealSaves() throws Exception {
        for (String rule : new String[] {"ifequip sword", "ifitem sword", "IFEQUIP:sword;IFITEM:herb",
                "ITEM_AT_LEAST:sword:1", "ITEM_BELOW:sword:1"}) {
            var p = new ChapterOnePlaythroughTest.Playthrough(chapter(rule));
            boolean inBag = rule.equals("ifitem sword") || rule.startsWith("ITEM_AT_LEAST");
            assertEquals(1, p.game.bag().count("sword"));
            branch(p, inBag);
            p.game.openInventory();
            p.game.equip("sword", "char_a");
            p.game.closeInventory();
            assertEquals(0, p.game.bag().count("sword"));
            p.roundTrip(root.resolve("equipped.sav"));
            branch(p, !inBag);
            p.game.openInventory();
            p.game.unequip("char_a", ((Equipment) p.game.content().inventory().item("sword")).slot());
            p.game.closeInventory();
            branch(p, inBag);
        }
    }

    @Test void companionEquipmentDoesNotUnlockHeroBranch() throws Exception {
        var p = new ChapterOnePlaythroughTest.Playthrough(chapter("ifequip coat"));
        p.openInvestigation();
        p.door("exit_to_m01", "M01", "from_pharmacy");
        p.game.openInventory();
        p.game.equip("coat", "char_b");
        p.game.closeInventory();
        branch(p, false);
        p.game.openInventory();
        p.game.unequip("char_b", ((Equipment) p.game.content().inventory().item("coat")).slot());
        p.game.equip("coat", "char_a");
        p.game.closeInventory();
        branch(p, true);
    }

    @Test void partyPresenceDoesNotSubstituteForProtagonistGearAndExtraCopyCounts() throws Exception {
        var bundle = chapter("ifequip sword;ifitem sword");
        var event = bundle.chapter().catalog().map("M01").events().stream()
            .filter(e -> e.id().equals("gear_probe")).findFirst().orElseThrow();
        var roster = Set.of("char_b", "char_a");
        var spare = Map.of("sword", 1);
        assertFalse(EventMatcher.nonSpatialConditionsHold(event, Map.of(), null));
        assertFalse(EventMatcher.nonSpatialConditionsHold(event, Map.of(), new EventMatcher.Resources(0, spare, roster)));
        assertFalse(EventMatcher.nonSpatialConditionsHold(event, Map.of(),
            new EventMatcher.Resources(0, Map.of(), roster, Set.of("sword"))));
        assertTrue(EventMatcher.nonSpatialConditionsHold(event, Map.of(),
            new EventMatcher.Resources(0, spare, roster, Set.of("sword"))));
    }

    @Test void badIdsWrongKindsAndMissingArgumentsFailBeforePlay() {
        for (String rule : new String[] {"ifequip herb", "ifequip missing_gear", "ifitem missing_item",
                "IFEQUIP:", "ifequip", "ifitem sword extra", "ITEM_AT_LEAST:herb:0"}) {
            assertThrows(IOException.class, () -> chapter(rule), rule);
        }
    }
}
