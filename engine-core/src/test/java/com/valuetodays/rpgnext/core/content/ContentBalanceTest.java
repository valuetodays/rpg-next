package com.valuetodays.rpgnext.core.content;

import com.valuetodays.rpgnext.core.battle.BattleEngine;
import com.valuetodays.rpgnext.core.battle.SkillDefinition;
import com.valuetodays.rpgnext.core.character.CharacterState;
import com.valuetodays.rpgnext.core.item.ItemDefinition.Equipment;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import static com.valuetodays.rpgnext.core.battle.BattleEngine.*;
import static com.valuetodays.rpgnext.core.battle.CombatantDefinition.Side.*;
import static org.junit.jupiter.api.Assertions.*;

/** Deterministic content balance matrix, independent of the full map/input scenario. */
class ContentBalanceTest {
    private enum Policy { BASIC, TACTICAL }
    private record Fight(String id, int rounds, int survivors, int remainingHp) {}

    @Test void noGrindingRoutesAndOptionalDetourRemainWinnable() throws Exception {
        try (var in = ContentLoader.class.getResourceAsStream("/content/prologue.properties")) {
            assertNotNull(in);
            var content = ContentLoader.load(new InputStreamReader(in, StandardCharsets.UTF_8));
            int cases = 0;
            for (boolean optional : List.of(false, true)) {
                for (boolean equipped : List.of(false, true)) {
                    var basic = run(content, Policy.BASIC, optional, equipped);
                    var tactical = run(content, Policy.TACTICAL, optional, equipped);
                    assertTrue(basic.getLast().rounds() >= 3, "Boss should take several basic rounds");
                    assertTrue(tactical.getLast().rounds() <= basic.getLast().rounds(),
                        "Tactical play should not take longer than basic attacks against boss");
                    assertTrue(basic.getLast().rounds() <= 10);
                    assertTrue(tactical.getLast().rounds() <= 10);
                    System.out.println("BALANCE optional=" + optional + " equipped=" + equipped
                        + " BASIC=" + basic + " TACTICAL=" + tactical);
                    cases += 2;
                }
            }
            assertEquals(8, cases);
        }
    }

    private static List<Fight> run(ContentPack content, Policy policy, boolean optional, boolean equipped) {
        var party = new LinkedHashMap<String, CharacterState>();
        var hero = CharacterState.start(content.battle().heroGrowth(), 1);
        if (equipped) {
            hero = hero.equip((Equipment) content.inventory().item("sword"));
        }
        party.put(hero.growth().id(), hero);
        var reports = new ArrayList<Fight>();
        reports.add(fight(content, party, "ambush", policy));
        for (var companion : content.battle().companions()) {
            var member = CharacterState.start(companion.growth(), companion.startingLevel());
            party.put(member.growth().id(), member);
        }
        if (equipped) {
            party.compute("char_d", (id, member) -> member.equip((Equipment) content.inventory().item("coat")));
        }
        reports.add(fight(content, party, "roadblock", policy));
        if (optional) {
            reports.add(fight(content, party, "thieves", policy));
            if (equipped) {
                party.compute("char_a", (id, member) -> member.equip((Equipment) content.inventory().item("charm")));
            }
            reports.add(fight(content, party, "patrol", policy));
        }
        // Explicitly use the free cellar rest. No repeat battles, bought gear, consumables or artificial XP.
        party.replaceAll((id, member) -> member.restoredAtCamp());
        reports.add(fight(content, party, "cellar_guard", policy));
        reports.add(fight(content, party, "boss", policy));
        return List.copyOf(reports);
    }

    private static Fight fight(ContentPack content, Map<String, CharacterState> party, String id, Policy policy) {
        var encounter = content.battle().encounter(id);
        var entries = new ArrayList<Entry>();
        party.values().stream().map(CharacterState::battleEntry).forEach(entries::add);
        entries.addAll(encounter.enemies());
        var battle = new BattleEngine(entries, n -> 0);
        for (int i = 0; i < 20 && battle.result() == Result.ONGOING; i++) {
            var target = battle.combatants().stream().filter(v -> v.definition().side() == ENEMY && v.hp() > 0)
                .findFirst().orElseThrow();
            var commands = battle.awaitingCommands().stream()
                .map(actor -> command(battle, actor, target.definition().id(), policy)).toList();
            battle.resolve(commands);
        }
        assertEquals(Result.VICTORY, battle.result(), policy + " failed " + id);
        party.replaceAll((actor, state) -> state.afterBattle(battle.combatant(actor)).gainExperience(encounter.experience()));
        int alive = (int) party.values().stream().filter(member -> member.hp() > 0).count();
        int hp = party.values().stream().mapToInt(CharacterState::hp).sum();
        assertTrue(alive > 0);
        return new Fight(id, battle.round(), alive, hp);
    }

    private static Command command(BattleEngine battle, String id, String target, Policy policy) {
        var actor = battle.combatant(id);
        if (policy == Policy.TACTICAL) {
            var healTarget = battle.combatants().stream()
                .filter(v -> v.definition().side() == PARTY && v.hp() > 0
                    && v.hp() * 2 <= v.definition().maxHp())
                .min(Comparator.comparingDouble(v -> (double) v.hp() / v.definition().maxHp())).orElse(null);
            if (healTarget != null) {
                var heal = actor.skills().stream().filter(skill -> skill.effect() == SkillDefinition.Effect.HEAL
                    && skill.mpCost() <= actor.mp()).findFirst().orElse(null);
                if (heal != null) {
                    return Command.skill(id, healTarget.definition().id(), heal.id());
                }
            }
            var damage = actor.skills().stream().filter(skill -> skill.effect() == SkillDefinition.Effect.DAMAGE
                && skill.mpCost() <= actor.mp()).max(Comparator.comparingInt(SkillDefinition::power)).orElse(null);
            if (damage != null) {
                return Command.skill(id, target, damage.id());
            }
        }
        return Command.attack(id, target);
    }
}
