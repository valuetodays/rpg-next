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

    @Test void groupCastReplaysAllTargetsAtOneImpactAndSkipsWithoutMutation() {
        var sweep = new com.valuetodays.rpgnext.core.battle.SkillDefinition("sweep", "Sweep", 3,
            com.valuetodays.rpgnext.core.battle.SkillDefinition.Effect.DAMAGE, 2,
            com.valuetodays.rpgnext.core.battle.SkillDefinition.Target.ALL_ENEMIES);
        var b = new BattleEngine(List.of(
            Entry.full(new CombatantDefinition("hero", "Hero", PARTY, true, 20, 10, 6, 0, 10), List.of(sweep)),
            Entry.full(new CombatantDefinition("a", "A", ENEMY, false, 5, 0, 3, 0, 5), List.of()),
            Entry.full(new CombatantDefinition("z", "Z", ENEMY, false, 5, 0, 3, 0, 5), List.of())), n -> 0);
        var initial = b.combatants();
        var round = b.resolve(List.of(Command.skill("hero", null, "sweep")));
        var end = b.combatants();
        assertEquals(Result.VICTORY, round.result());
        assertEquals(1, round.actions().size());
        var p = new BattlePlayback(initial, round.actions(), end);
        assertTrue(p.advance(.31).isEmpty());
        assertEquals(5, hp(p.visible(), "a"));
        assertEquals(5, hp(p.visible(), "z"));
        var impacts = p.advance(.02);
        assertEquals(1, impacts.size());
        assertEquals(2, impacts.getFirst().impacts().size());
        assertEquals(-5, p.hpDelta("a"));
        assertEquals(-5, p.hpDelta("z"));
        assertEquals(-3, p.mpDelta("hero"));
        assertEquals(StoryAudioPlan.Cue.SKILL, StoryAudioPlan.impact(impacts.getFirst()));
        p.skip();
        assertTrue(p.advance(1).isEmpty());
        assertEquals(end, p.visible());
        assertEquals(end, b.combatants());
        assertEquals(1, b.round());
    }

    @Test void authoredTimingDelaysAllGroupImpactsAndPreservesMixedRound() {
        var sweep = new com.valuetodays.rpgnext.core.battle.SkillDefinition("sweep", "Sweep", 3,
            com.valuetodays.rpgnext.core.battle.SkillDefinition.Effect.DAMAGE, 2,
            com.valuetodays.rpgnext.core.battle.SkillDefinition.Target.ALL_ENEMIES);
        var b = new BattleEngine(List.of(
            Entry.full(new CombatantDefinition("hero", "Hero", PARTY, true, 30, 10, 6, 0, 10), List.of(sweep)),
            Entry.full(new CombatantDefinition("a", "A", ENEMY, false, 20, 0, 3, 0, 5), List.of()),
            Entry.full(new CombatantDefinition("z", "Z", ENEMY, false, 20, 0, 3, 0, 5), List.of())), n -> 0);
        var initial = b.combatants();
        var round = b.resolve(List.of(Command.skill("hero", null, "sweep")));
        var end = b.combatants();
        var plan = new BattlePresentationPlan(java.util.Map.of("sweep",
            new BattlePresentationPlan.Profile(200, 500, 300, BattlePresentationPlan.Motion.STATIONARY,
                BattlePresentationPlan.Cue.HEAL)));
        var p = new BattlePlayback(initial, round.actions(), end, plan);
        assertEquals(BattlePlayback.Phase.WINDUP, p.phase());
        assertEquals(BattlePresentationPlan.Motion.STATIONARY, p.profile().motion());
        assertTrue(p.advance(.2).isEmpty());
        assertEquals(BattlePlayback.Phase.TRAVEL, p.phase());
        assertTrue(p.advance(.25).isEmpty());
        assertEquals(.5, p.phaseProgress(), 1e-8);
        assertEquals(20, hp(p.visible(), "a"));
        assertEquals(20, hp(p.visible(), "z"));
        assertTrue(p.advance(.249).isEmpty());
        var impact = p.advance(.001);
        assertEquals(1, impact.size());
        assertEquals(BattlePlayback.Phase.RECOVERY, p.phase());
        assertEquals(0, p.phaseProgress(), 1e-8);
        assertEquals(-8, p.hpDelta("a"));
        assertEquals(-8, p.hpDelta("z"));
        assertEquals(-3, p.mpDelta("hero"));
        assertEquals(StoryAudioPlan.Cue.HEAL, plan.impactCue(impact.getFirst()));
        assertTrue(p.advance(.3).isEmpty());
        assertEquals("a", p.active().actorId());
        assertEquals(.72, p.profile().duration(), 1e-8);
        var many = new BattlePlayback(initial, round.actions(), end, plan);
        var coarse = new BattlePlayback(initial, round.actions(), end, plan);
        int count = 0;
        for (int i = 0; i < 150; i++) {
            count += many.advance(.01).size();
        }
        assertEquals(coarse.advance(1.5).size(), count);
        assertEquals(coarse.index(), many.index());
        assertEquals(coarse.phase(), many.phase());
        assertEquals(coarse.progress(), many.progress(), 1e-8);
        assertEquals(coarse.visible(), many.visible());
        p.skip();
        many.advance(5);
        assertEquals(end, p.visible());
        assertEquals(end, many.visible());
        assertEquals(end, b.combatants());
        assertEquals(1, b.round());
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
