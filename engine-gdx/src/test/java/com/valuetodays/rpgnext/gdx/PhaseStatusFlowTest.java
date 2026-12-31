package com.valuetodays.rpgnext.gdx;

import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonWriter;
import com.valuetodays.rpgnext.core.battle.BattleEngine;
import com.valuetodays.rpgnext.core.battle.BattleEngine.Command;
import com.valuetodays.rpgnext.core.battle.BattleEngine.Outcome;
import com.valuetodays.rpgnext.core.battle.BattleEngine.Status;
import com.valuetodays.rpgnext.core.battle.BattlePhase.Cleanse;
import com.valuetodays.rpgnext.core.content.GameSession;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.junit.jupiter.api.Assertions.*;

class PhaseStatusFlowTest {
    @TempDir Path root;
    private static final String HERO = "char_a";
    private static final String ENTER = "enter east_exit east_exit_locked";
    private static final String ROSTER = "bandit,char_a,keeper,pursuer1,pursuer2,sentinel,thief1,thief2";
    private static final String STACK = "char_a 48 0 CONFUSE@2,POISON,SEAL@3,SLEEP@2 ash@3,mist@2";

    // All six casters act after the hero but before the poisoned boss. Each can cast only once.
    private StoryContentBundle pack(Cleanse cleanse) throws Exception {
        var pack = StoryVerificationTest.phasePack(root.resolve(cleanse.name()));
        var reader = new JsonReader();
        var file = pack.resolve("content/skills.json");
        var rules = reader.parse(Files.readString(file));
        var skills = rules.require("skills");
        assertEquals("slash", skills.remove(0).getString("id"));
        skills.addChild(reader.parse("""
            {"id":"slash","name":"Venom","mp":12,"effect":"POISON","power":0}
            """));
        skills.addChild(reader.parse("""
            {"id":"ward","name":"Ward","mp":1,"effect":"BUFF","power":0,"target":"SELF",
             "turns":3,"attackPercent":50,"defensePercent":50,"speedPercent":50}
            """));
        var enemies = reader.parse("""
            [{"id":"bandit","name":"Boss","hp":16,"mp":1,"attack":2,"defense":2,"speed":2,"skills":["ward"]}]
            """);
        var spells = reader.parse("""
            [{"id":"venom","name":"Venom","mp":1,"power":0,"effect":"POISON"},
             {"id":"rest","name":"Rest","mp":1,"power":0,"effect":"SLEEP","turns":1},
             {"id":"daze","name":"Daze","mp":1,"power":0,"effect":"CONFUSE","turns":1},
             {"id":"lock","name":"Lock","mp":1,"power":0,"effect":"SEAL","turns":2},
             {"id":"mist","name":"Mist","mp":1,"power":0,"effect":"DEBUFF","turns":1,
              "attackPercent":-10,"defensePercent":-10,"speedPercent":-10},
             {"id":"ash","name":"Ash","mp":1,"power":0,"effect":"DEBUFF","turns":2,
              "attackPercent":-20,"defensePercent":-20,"speedPercent":-20}]
            """);
        // Opening actors need existing role bindings. Their combat rules are local to this encounter.
        var casters = List.of("keeper", "pursuer1", "pursuer2", "sentinel", "thief1", "thief2");
        assertEquals(casters.size(), spells.size);
        for (int i = 0; i < spells.size; i++) {
            var spell = reader.parse(spells.get(i).toJson(JsonWriter.OutputType.json));
            skills.addChild(spell);
            enemies.addChild(reader.parse("""
                {"id":"%s","name":"Mage","hp":10,"mp":1,"attack":1,"defense":0,"speed":5,"skills":["%s"]}
                """.formatted(casters.get(i), spell.getString("id"))));
        }
        Files.writeString(file, rules.toJson(JsonWriter.OutputType.json));
        file = pack.resolve("content/encounters.json");
        rules = reader.parse(Files.readString(file));
        var encounter = rules.require("encounters").get(0);
        assertEquals("ambush", encounter.getString("id"));
        encounter.remove("enemies");
        encounter.addChild("enemies", enemies);
        encounter.remove("phases");
        encounter.addChild("phases", reader.parse("""
            [{"id":"help","trigger":"ADD","target":"bandit","percent":75,"cleanse":"%s",
              "enemies":[{"id":"zz","name":"Guard","hp":5,"mp":0,"attack":1,"defense":0,"speed":1}]},
             {"id":"mask","trigger":"REPLACE","target":"bandit","percent":60,
              "enemies":[{"id":"bandit","name":"Mask","hp":20,"mp":4,"attack":1,"defense":0,"speed":1}]},
             {"id":"end","trigger":"REPLACE","target":"bandit","percent":70,"cleanse":"ALL",
              "enemies":[{"id":"last","name":"Last","hp":2,"mp":0,"attack":1,"defense":0,"speed":1}]}]
            """.formatted(cleanse)));
        Files.writeString(file, rules.toJson(JsonWriter.OutputType.json));
        return StoryContentBundle.load(pack);
    }

    private GameSession start(Cleanse cleanse) throws Exception {
        var p = new ChapterOnePlaythroughTest.Playthrough(pack(cleanse));
        p.enter("east_exit");
        p.expectEvent("east_exit_locked");
        p.drain();
        p.game.resolveRound(List.of(Command.skill(HERO, "bandit", "slash")));
        return p.game;
    }

    private static void stats(BattleEngine.View view, int attack, int defense, int speed) {
        var d = view.definition();
        assertEquals(List.of(attack, defense, speed), List.of(d.attack(), d.defense(), d.speed()));
    }

    private static void confirm(GameSession game, String phase, int round) {
        var b = game.battle();
        var token = b.pendingTransition();
        assertEquals(new BattleEngine.Transition(phase, round), token);
        var before = b.combatants();
        assertTrue(b.awaitingCommands().isEmpty());
        assertFalse(game.canSave());
        assertNull(game.reward());
        assertThrows(IllegalStateException.class, () -> game.resolveRound(List.of()));
        for (int i = 0; i < 3; i++) {
            StoryDiagnosis.front(game, game.runtime().movement().position("player"));
            assertSame(token, b.pendingTransition());
            assertEquals(before, b.combatants());
        }
        game.confirmBattlePhase(token);
        assertThrows(IllegalStateException.class, () -> game.confirmBattlePhase(token));
        assertEquals(round, b.round());
        assertEquals(List.of(HERO), b.awaitingCommands());
    }

    @Test
    void cleanseOnlyChangesPartyAndNeverTicksTheSurvivingBoss() throws Exception {
        for (var rule : Cleanse.values()) {
            var game = start(rule);
            var b = game.battle();
            var hero = b.combatant(HERO);
            assertEquals(Set.of(Status.POISON, Status.SLEEP, Status.SEAL, Status.CONFUSE), hero.statuses());
            assertEquals(Map.of(Status.SLEEP, 2L, Status.CONFUSE, 2L, Status.SEAL, 3L), hero.statusExpiry());
            assertEquals("ash@3,mist@2", StoryReplay.modifierTrace(hero));
            stats(hero, 7, 2, 7);
            var boss = b.combatant("bandit");
            stats(boss, 3, 3, 3);
            assertEquals(12, boss.hp());
            assertEquals(Set.of(Status.POISON), boss.statuses());
            assertEquals("ward@4", StoryReplay.modifierTrace(boss));
            confirm(game, "help", 1);
            assertEquals(boss, b.combatant("bandit"));
            var after = b.combatant(HERO);
            if (rule == Cleanse.KEEP) {
                assertEquals(hero, after);
            } else {
                assertEquals(rule == Cleanse.ALL ? Set.of() : Set.of(Status.POISON), after.statuses());
                assertTrue(after.statusExpiry().isEmpty());
                assertTrue(after.modifiers().isEmpty());
                stats(after, 10, 3, 10);
            }
        }
    }

    @Test
    void expiryFollowsSkippedTurnAndPoisonButPrecedesConfirmation() throws Exception {
        var game = start(Cleanse.KEEP);
        var b = game.battle();
        confirm(game, "help", 1);
        var second = game.resolveRound(List.of(Command.attack(HERO, "bandit"))).actions();
        assertEquals("sleep", second.getFirst().detail());
        assertEquals(Outcome.SKIPPED, second.getFirst().outcome());
        assertEquals(Outcome.POISON, second.get(1).outcome());
        assertEquals(12, second.get(1).amount());
        assertEquals(Outcome.POISON, second.get(second.size() - 2).outcome());
        assertEquals("bandit", second.get(second.size() - 2).actorId());
        assertTrue(second.stream().noneMatch(a -> a.actorId().equals("zz")));
        assertEquals(1, second.stream().filter(a -> a.outcome() == Outcome.STATUS_EXPIRED).count());
        assertEquals(Outcome.STATUS_EXPIRED, second.getLast().outcome());
        assertEquals(b.combatants(), second.getLast().after());
        var mid = b.combatant(HERO);
        assertEquals(Set.of(Status.POISON, Status.SEAL), mid.statuses());
        assertEquals(Map.of(Status.SEAL, 3L), mid.statusExpiry());
        stats(mid, 8, 2, 8);
        confirm(game, "mask", 2);
        assertEquals(mid, b.combatant(HERO));
        var fresh = b.combatant("bandit");
        assertTrue(fresh.modifiers().isEmpty());
        assertTrue(fresh.statuses().isEmpty());
        assertTrue(fresh.statusExpiry().isEmpty());
        stats(fresh, 1, 0, 1);
        var third = game.resolveRound(List.of(Command.attack(HERO, "bandit"))).actions();
        assertEquals(List.of(Outcome.ATTACK, Outcome.POISON, Outcome.STATUS_EXPIRED),
            third.stream().map(BattleEngine.ActionRecord::outcome).toList());
        assertEquals(8, third.getFirst().amount());
        stats(b.combatant(HERO), 10, 3, 10);
        assertEquals(Set.of(Status.POISON), b.combatant(HERO).statuses());
        confirm(game, "end", 3);
        assertTrue(b.combatant(HERO).statuses().isEmpty());
        assertEquals(second.getLast().after().stream().filter(v -> v.definition().id().equals(HERO))
            .findFirst().orElseThrow(), mid);
    }

    @Test
    void replayChecksRealStacksAndTheSameIdInADifferentForm() throws Exception {
        StoryReplay.run("effects.story", List.of(ENTER, "drain", "forcedBattle ambush SKILL_PROBE_V1 4",
            "battlePhases help@1,mask@2,end@3", "battleCauses help=THRESHOLD,mask=THRESHOLD,end=THRESHOLD",
            "phaseRoster help BEFORE " + ROSTER, "phaseRoster help AFTER " + ROSTER + ",zz",
            "phaseActor help BEFORE " + STACK, "phaseActor help AFTER " + STACK,
            "phaseActor help AFTER bandit 12 0 POISON ward@4",
            "phaseActor mask BEFORE bandit 9 0 POISON ward@4",
            "phaseActor mask BEFORE char_a 29 0 POISON,SEAL@3 ash@3",
            "phaseRoster mask AFTER bandit,char_a", "phaseActor mask AFTER bandit 20 4 - -",
            "phaseActor mask AFTER char_a 29 0 POISON,SEAL@3 ash@3",
            "phaseActor end BEFORE bandit 12 4 - -", "phaseActor end BEFORE char_a 22 0 POISON -",
            "phaseActor end AFTER char_a 22 0 - -", "battleDelta REWARD silver 12", "drain",
            "phaseActor help BEFORE " + STACK, "saveReload", "poisoned char_a false", "silver 12"),
            root, pack(Cleanse.KEEP));
    }
}
