package com.valuetodays.rpgnext.gdx;

import com.valuetodays.rpgnext.core.battle.BattleEngine.Entry;
import com.valuetodays.rpgnext.core.battle.BattleEngine.Outcome;
import com.valuetodays.rpgnext.core.battle.BattleEngine.View;
import com.valuetodays.rpgnext.core.character.CharacterState;
import com.valuetodays.rpgnext.core.item.Inventory;
import com.valuetodays.rpgnext.core.item.ItemDefinition.Medicine;
import com.valuetodays.rpgnext.gdx.BattleSimulation.End;
import com.valuetodays.rpgnext.gdx.BattleSimulation.Policy;
import com.valuetodays.rpgnext.gdx.BattleSimulation.Scenario;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

/** Synthetic sequence with frozen growth and no drops. Inventory is never replenished. */
class EnduranceTest {
    private static final List<String> ROUTE = List.of("chapter_hired", "roadblock", "cellar_guard",
        "roadblock", "boss");
    private enum Rest { NONE, HP, MP, CAMP }

    private static CharacterState recover(CharacterState actor, Rest rest) {
        var d = actor.battleEntry().definition();
        var next = switch (rest) {
            case NONE -> actor;
            case HP -> actor.recover(d.maxHp(), 0, false, false);
            case MP -> actor.recover(0, d.maxMp(), false, false);
            case CAMP -> actor.restoredAtCamp();
        };
        boolean alive = actor.hp() > 0;
        assertEquals(rest == Rest.CAMP || alive && rest == Rest.HP ? d.maxHp() : actor.hp(), next.hp());
        assertEquals(rest == Rest.CAMP || alive && rest == Rest.MP ? d.maxMp() : actor.mp(), next.mp());
        return next;
    }

    private static View find(List<View> views, CharacterState actor) {
        return views.stream().filter(v -> v.definition().id().equals(actor.growth().id())).findFirst().orElseThrow();
    }

    private static String state(List<CharacterState> party, Inventory bag) {
        return party.stream().mapToInt(CharacterState::hp).sum() + ","
            + party.stream().mapToInt(CharacterState::mp).sum() + ","
            + party.stream().filter(c -> c.hp() == 0).count() + "," + bag.count("herb");
    }

    private static void sequence(StoryContentBundle bundle, List<CharacterState> start, int herbs,
                                 Policy policy, Rest rest, int seed, List<String> rows) {
        var party = List.copyOf(start);
        var bag = Inventory.empty().add("herb", herbs);
        var medicine = (Medicine) bundle.base().inventory().item("herb");
        int used = 0;
        for (int wave = 0; wave < ROUTE.size(); wave++) {
            String id = ROUTE.get(wave);
            var entries = new ArrayList<Entry>();
            party.forEach(c -> entries.add(c.battleEntry()));
            entries.addAll(bundle.base().battle().encounter(id).enemies());
            var scenario = new Scenario(id, entries, bag, Map.of("herb", medicine), 0);
            long battleSeed = seed * 100L + wave;
            var report = BattleSimulation.run(scenario, policy, battleSeed, 128);
            assertEquals(report, BattleSimulation.run(scenario, policy, battleSeed, 128));
            assertEquals(bag, report.initialBag());
            int items = 0, cost = 0;
            for (var turn : report.turns()) {
                for (var action : turn.result().actions()) {
                    if (action.outcome() == Outcome.ITEM) {
                        items++;
                    } else if (action.outcome() == Outcome.SKILL) {
                        cost += bundle.base().battle().skills().get(action.skillId()).mpCost();
                    }
                }
            }
            assertEquals(items, report.consumed().getOrDefault("herb", 0).intValue());
            used += items;
            assertEquals(herbs - used, report.terminalBag().count("herb"));
            if (policy == Policy.BASIC_V1) {
                assertEquals(0, used);
                assertEquals(0, cost);
            }
            var after = new ArrayList<CharacterState>();
            int spent = 0;
            for (var actor : party) {
                var initial = find(report.initial(), actor);
                assertEquals(actor.hp(), initial.hp());
                assertEquals(actor.mp(), initial.mp());
                var terminal = find(report.terminal(), actor);
                var next = actor.afterBattle(terminal);
                assertEquals(terminal.hp(), next.hp());
                assertEquals(terminal.mp(), next.mp());
                spent += actor.mp() - next.mp();
                after.add(next);
            }
            assertEquals(cost, spent);
            rows.add(start.getFirst().level() + "," + party.size() + "," + herbs + "," + policy + "," + rest
                + "," + seed + "," + (wave + 1) + "," + id + "," + report.end() + "," + report.rounds()
                + "," + state(party, bag) + "," + state(after, report.terminalBag()) + "," + items + "," + cost);
            if (report.end() != End.VICTORY) {
                break;
            }
            bag = report.terminalBag();
            party = after.stream().map(c -> recover(c, rest)).toList();
        }
    }

    @Test void compareFiveEncounterResourceCarryOver() throws Exception {
        var bundle = StoryContentBundle.load((Path) null);
        assertEquals("chapter-01-classified-v22", bundle.manifest().revision());
        var battle = bundle.base().battle();
        var allies = battle.companions().stream()
            .map(c -> CharacterState.start(c.growth(), c.startingLevel()).restoredAtCamp()).toList();
        assertEquals("char_b", allies.getFirst().growth().id());
        var rows = new ArrayList<String>();
        int sequences = 0;
        for (int level : List.of(1, 3)) {
            for (int size : List.of(2, 3)) {
                var party = new ArrayList<CharacterState>();
                party.add(CharacterState.start(battle.heroGrowth(), level).restoredAtCamp());
                party.addAll(allies.subList(0, size - 1));
                for (int herbs : List.of(0, 3)) {
                    for (var policy : List.of(Policy.BASIC_V1, Policy.TACTICAL_V1)) {
                        for (var rest : Rest.values()) {
                            for (int seed = 0; seed < 20; seed++) {
                                sequence(bundle, party, herbs, policy, rest, seed, rows);
                                sequences++;
                            }
                        }
                    }
                }
            }
        }
        assertEquals(1280, sequences);
        System.out.println("F21_ENDURANCE sequences=1280 rows=" + rows.size());
        System.out.println("level,size,herbs,policy,rest,seed,wave,id,end,rounds,hpIn,mpIn,downIn,bagIn,"
            + "hpOut,mpOut,downOut,bagOut,items,spentMP");
        rows.forEach(System.out::println);
    }
}
