package com.valuetodays.rpgnext.gdx;

import com.valuetodays.rpgnext.core.battle.BattleEngine.Entry;
import com.valuetodays.rpgnext.core.battle.CombatantDefinition;
import com.valuetodays.rpgnext.gdx.BattleTempoTest.Mode;
import com.valuetodays.rpgnext.gdx.DamageStressTest.Gear;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;

/** Change only the synthetic opponent's attack and HP. Keep the authored slice as a control. */
class BossTempoTest {
    @Test void scanAttackAndHpForEachStandardLoadout() throws Exception {
        var bundle = StoryContentBundle.load((Path) null);
        var window = new BattleTempoTest.Window("boss", 7, 10);
        var source = bundle.base().battle().encounter(window.encounter()).enemies().getFirst();
        var d = source.definition();
        assertEquals(16, d.attack());
        var rows = new ArrayList<String>();
        for (int attack : List.of(8, 10, 12, 14, 16)) {
            var enemy = Entry.full(new CombatantDefinition(d.id(), d.name(), d.side(), d.playerControlled(),
                d.maxHp(), d.maxMp(), attack, d.defense(), d.speed()), source.skills(), source.aiTarget());
            if (attack == d.attack()) {
                assertEquals(source, enemy);
            }
            for (int level = 1; level <= 3; level++) {
                for (var gear : Gear.values()) {
                    var hero = DamageStressTest.hero(bundle, level, gear, -1);
                    for (var mode : List.of(Mode.BASIC, Mode.TACTICAL)) {
                        rows.add(attack + "," + BattleTempoTest.scan(window, enemy, level, gear, hero, mode));
                    }
                }
            }
        }
        assertEquals(120, rows.size());
        System.out.println("F21_BOSS synthetic rows=120 battles=24000");
        System.out.println("attack," + BattleTempoTest.HEADER);
        rows.forEach(System.out::println);
    }
}
