package com.valuetodays.rpgnext.gdx;

import com.valuetodays.rpgnext.core.battle.BattleEngine.Entry;
import com.valuetodays.rpgnext.core.battle.CombatantDefinition;
import com.valuetodays.rpgnext.core.item.Inventory;
import com.valuetodays.rpgnext.gdx.BattleSimulation.Policy;
import com.valuetodays.rpgnext.gdx.BattleSimulation.Scenario;
import com.valuetodays.rpgnext.gdx.DamageStressTest.Gear;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

/** Synthetic duels on the unchanged engine. Window membership is measured, never required. */
class BattleTempoTest {
    static final String HEADER = "encounter,level,gear,mode,low,high,sourceHP,end,rounds,spentMP,slashCommands,windCommands,"
            + "wins,defeats,timeouts,firstHP,lastHP,inWindow,trace";
    private static final int MAX_HP = 200;
    record Window(String encounter, int low, int high) {}
    private static final List<Window> WINDOWS = List.of(new Window("ambush", 2, 3),
        new Window("cellar_guard", 4, 6), new Window("boss", 7, 10));
    enum Mode { BASIC, TACTICAL, SLASH_ONLY, WIND_ONLY }

    private static Entry loadout(Entry actor, Mode mode) {
        if (mode == Mode.BASIC || mode == Mode.TACTICAL) {
            return actor;
        }
        String id = mode == Mode.SLASH_ONLY ? "slash" : "wind";
        var skill = actor.skills().stream().filter(s -> s.id().equals(id)).findFirst().orElseThrow();
        return new Entry(actor.definition(), actor.hp(), actor.mp(), actor.statuses(), List.of(skill),
            actor.baseAttributes(), actor.fixedAttributes(), actor.equipmentPercent(), actor.aiTarget());
    }

    private static Entry resize(Entry source, int hp) {
        var d = source.definition();
        return Entry.full(new CombatantDefinition(d.id(), d.name(), d.side(), d.playerControlled(),
            hp, d.maxMp(), d.attack(), d.defense(), d.speed()), source.skills(), source.aiTarget());
    }

    private static BattleSimulation.Report fight(Entry hero, Entry enemy, Mode mode) {
        var scenario = new Scenario("tempo", List.of(hero, enemy), new Inventory(Map.of()), Map.of(), 0);
        return BattleSimulation.run(scenario, mode == Mode.BASIC ? Policy.BASIC_V1 : Policy.TACTICAL_V1, 0, 128);
    }

    @Test void resizingAtAuthoredHpPreservesEntriesAndFullReports() throws Exception {
        var bundle = StoryContentBundle.load((Path) null);
        for (var window : WINDOWS) {
            var enemies = bundle.base().battle().encounter(window.encounter()).enemies();
            assertEquals(1, enemies.size());
            var enemy = enemies.getFirst();
            assertTrue(enemy.skills().isEmpty());
            assertEquals(enemy, resize(enemy, enemy.hp()));
            for (int level = 1; level <= 3; level++) {
                var hero = DamageStressTest.hero(bundle, level, Gear.NONE, -1);
                for (var mode : List.of(Mode.BASIC, Mode.TACTICAL)) {
                    assertEquals(fight(hero, enemy, mode), fight(hero, resize(enemy, enemy.hp()), mode));
                }
            }
        }
    }

    @Test void scanEveryHpRecordingVictoriesDefeatsAndTimeoutsSeparately() throws Exception {
        var bundle = StoryContentBundle.load((Path) null);
        assertEquals("chapter-01-classified-v22", bundle.manifest().revision());
        var rows = new ArrayList<String>();
        for (var window : WINDOWS) {
            var enemy = bundle.base().battle().encounter(window.encounter()).enemies().getFirst();
            for (int level = 1; level <= 3; level++) {
                for (var gear : Gear.values()) {
                    var actor = DamageStressTest.hero(bundle, level, gear, -1);
                    for (var mode : Mode.values()) {
                        if (level == 1 && (mode == Mode.SLASH_ONLY || mode == Mode.WIND_ONLY)) {
                            continue;
                        }
                        rows.add(scan(window, enemy, level, gear, loadout(actor, mode), mode));
                    }
                }
            }
        }
        assertEquals(120, rows.size());
        System.out.println("F21_TEMPO synthetic rows=120 battles=24000");
        System.out.println(HEADER);
        rows.forEach(System.out::println);
    }

    static String scan(Window window, Entry enemy, int level, Gear gear, Entry hero, Mode mode) {
        int wins = 0, defeats = 0, timeouts = 0, first = 0, last = 0, matched = 0;
        var trace = new ArrayList<String>();
        String anchor = null;
        for (int hp = 1; hp <= MAX_HP; hp++) {
            var report = fight(hero, resize(enemy, hp), mode);
            switch (report.end()) {
                case VICTORY -> {
                    wins++;
                    if (report.rounds() >= window.low() && report.rounds() <= window.high()) {
                        if (first == 0) {
                            first = hp;
                        }
                        last = hp;
                        matched++;
                    }
                }
                case DEFEAT -> defeats++;
                case TIMEOUT -> timeouts++;
                case ESCAPED -> fail("Escape disabled");
            }
            trace.add(report.end().name().substring(0, 1) + report.rounds());
            if (hp == enemy.hp()) {
                int spent = hero.mp() - report.terminal().stream()
                    .filter(v -> v.definition().id().equals(hero.definition().id())).findFirst().orElseThrow().mp();
                var casts = report.turns().stream().flatMap(turn -> turn.commands().stream()).toList();
                long slash = casts.stream().filter(c -> "slash".equals(c.skillId())).count();
                long wind = casts.stream().filter(c -> "wind".equals(c.skillId())).count();
                anchor = report.end() + "," + report.rounds() + "," + spent + "," + slash + "," + wind;
            }
        }
        assertNotNull(anchor);
        assertEquals(MAX_HP, wins + defeats + timeouts);
        if (matched != 0) {
            assertEquals(last - first + 1, matched, "Non-contiguous result requires interval lists");
        }
        return window.encounter() + "," + level + "," + gear + "," + mode + "," + window.low() + ","
            + window.high() + "," + enemy.hp() + "," + anchor + "," + wins + "," + defeats + "," + timeouts
            + "," + first + "," + last + "," + matched + "," + String.join(";", trace);
    }
}
