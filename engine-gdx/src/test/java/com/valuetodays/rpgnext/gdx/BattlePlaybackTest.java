package com.valuetodays.rpgnext.gdx;

import com.valuetodays.rpgnext.core.battle.BattleEngine;
import com.valuetodays.rpgnext.core.battle.CombatantDefinition;
import org.junit.jupiter.api.Test;
import java.util.List;

import static com.valuetodays.rpgnext.core.battle.BattleEngine.*;
import static com.valuetodays.rpgnext.core.battle.CombatantDefinition.Side.*;
import static org.junit.jupiter.api.Assertions.*;

class BattlePlaybackTest {
    private static BattleEngine battle() {
        return new BattleEngine(List.of(
            Entry.full(new CombatantDefinition("hero", "Hero", PARTY, true, 20, 0, 6, 0, 10), List.of()),
            Entry.full(new CombatantDefinition("enemy", "Enemy", ENEMY, false, 10, 0, 3, 0, 5), List.of())), n -> 0);
    }

    private static int hp(List<View> views, String id) {
        return views.stream().filter(v -> v.definition().id().equals(id)).findFirst().orElseThrow().hp();
    }

    @Test void showsActualStateAtImpactAndNeverChangesDomain() {
        var b = battle();
        var initial = b.combatants();
        var round = b.resolve(List.of(Command.attack("hero", "enemy")));
        var finalViews = b.combatants();
        var p = new BattlePlayback(initial, round.actions(), finalViews);
        assertEquals(10, hp(p.visible(), "enemy"));
        p.advance(.31);
        assertEquals(10, hp(p.visible(), "enemy"));
        p.advance(.02);
        assertEquals(4, hp(p.visible(), "enemy"));
        assertEquals(-6, p.hpDelta("enemy"));
        assertEquals(20, hp(p.visible(), "hero"));
        p.advance(.4);
        assertEquals("enemy", p.active().actorId());
        assertEquals(20, hp(p.visible(), "hero"));
        p.advance(.33);
        assertEquals(17, hp(p.visible(), "hero"));
        assertEquals(-3, p.hpDelta("hero"));
        p.advance(10);
        assertTrue(p.finished());
        assertEquals(finalViews, p.visible());
        assertEquals(finalViews, b.combatants());
        assertEquals(1, b.round());
    }

    @Test void framePartitionAndSkipReachExactlyTheSameResult() {
        var b = battle();
        var initial = b.combatants();
        var r = b.resolve(List.of(Command.attack("hero", "enemy")));
        var end = b.combatants();
        var a = new BattlePlayback(initial, r.actions(), end);
        var many = new BattlePlayback(initial, r.actions(), end);
        a.advance(1.1);
        for (int i = 0; i < 110; i++) {
            many.advance(.01);
        }
        assertEquals(a.index(), many.index());
        assertEquals(a.progress(), many.progress(), 1e-8);
        assertEquals(a.visible(), many.visible());
        a.skip();
        many.advance(1);
        assertTrue(a.finished());
        assertEquals(a.visible(), many.visible());
        assertEquals(end, b.combatants());
        assertThrows(IllegalArgumentException.class, () -> many.advance(Double.NaN));
    }

    @Test void terminalRoundReplayDoesNotReexecuteVictory() {
        var b = battle();
        b.resolve(List.of(Command.attack("hero", "enemy")));
        var initial = b.combatants();
        var r = b.resolve(List.of(Command.attack("hero", "enemy")));
        var p = new BattlePlayback(initial, r.actions(), b.combatants());
        assertEquals(Result.VICTORY, b.result());
        assertEquals(4, hp(p.visible(), "enemy"));
        p.advance(.33);
        assertEquals(0, hp(p.visible(), "enemy"));
        p.skip();
        assertEquals(2, b.round());
        assertEquals(Result.VICTORY, b.result());
        assertEquals(b.combatants(), p.visible());
    }
}
