package com.valuetodays.rpgnext.gdx;

import com.valuetodays.rpgnext.core.battle.BattleEngine;
import com.valuetodays.rpgnext.core.battle.BattleEngine.Command;
import com.valuetodays.rpgnext.core.content.GameSession;
import com.valuetodays.rpgnext.gdx.ChapterOnePlaythroughTest.Playthrough;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;

class FallenPartyPhaseTest {
    private static final Command STRIKE = Command.skill("char_a", "bandit", "slash");
    private static final Command RAISE = Command.skill("char_a", "char_b", "raise");
    private static final Command FINISH = Command.attack("char_a", "last");
    @TempDir Path root;

    private Playthrough start(int xp) throws Exception {
        var pack = StoryVerificationTest.phasePack(root.resolve("party"));
        var chapter = pack.resolve("content/chapter-01-map-content.properties");
        Files.writeString(chapter, Files.readString(chapter)
            .replace("kite_tree.action.14.encounter=kite_robbery", "kite_tree.action.14.encounter=ambush"));
        var rules = pack.resolve("content/encounters.json");
        Files.writeString(rules, Files.readString(rules)
            .replaceFirst("\"speed\": 6", "\"speed\": 16")
            .replaceFirst("\"attack\": 8", "\"attack\": 34")
            .replaceFirst("\"experience\": 20", "\"experience\": " + xp)
            .replace("\"restoreMp\":1", "\"restoreMp\":1,\"restoreHp\":5"));
        var skills = pack.resolve("content/skills.json");
        Files.writeString(skills, Files.readString(skills).replace("\"skills\": [", """
            "skills": [
                {"id":"raise","name":"Raise","mp":2,"effect":"REVIVE","power":11},
            """));
        var growth = pack.resolve("content/growth.json");
        Files.writeString(growth, Files.readString(growth).replaceFirst("\"slash\"", "\"slash\", \"raise\""));
        var bundle = StoryContentBundle.load(pack);
        var p = new Playthrough(bundle);
        // Choose the second party member when both are alive.
        p.game = GameSession.forChapter(bundle.base(), bundle.chapter(), bound -> bound - 1);
        p.game.newGame();
        p.speed();
        p.openInvestigation();
        p.door("exit_to_m01", "M01", "from_pharmacy");
        p.talkActor("kite_child", "kite_child_request");
        p.door("east_exit", "M04", "player");
        p.interactRegion("kite_tree");
        p.expectEvent("kite_tree");
        p.drain();
        var game = p.game;
        assertEquals("ambush", game.runtime().battleRequest().encounterId());
        assertEquals(List.of("char_a", "char_b"), game.battle().awaitingCommands());
        assertTrue(game.battle().skillTargets("char_a", "raise").isEmpty());
        var round = game.resolveRound(List.of(STRIKE, Command.item("char_b", "char_a", "tonic")));
        assertEquals(List.of(BattleEngine.Outcome.ATTACK, BattleEngine.Outcome.SKIPPED, BattleEngine.Outcome.SKILL),
            round.actions().stream().map(BattleEngine.ActionRecord::outcome).toList());
        assertEquals(1, game.bag().count("tonic"));
        confirm(game, "reinforce", 1);
        return p;
    }

    private void confirm(GameSession game, String phase, int round) {
        var battle = game.battle();
        var token = battle.pendingTransition();
        assertEquals(new BattleEngine.Transition(phase, round), token);
        assertFalse(game.canSave());
        assertEquals(0, battle.combatant("char_b").hp());
        game.confirmBattlePhase(token);
        assertEquals(0, battle.combatant("char_b").hp());
        assertEquals(List.of("char_a"), battle.awaitingCommands());
        assertEquals(List.of("char_b"), battle.skillTargets("char_a", "raise"));
        var choices = game.selection().options().stream().map(o -> o.command()).toList();
        assertTrue(choices.contains(RAISE));
        assertFalse(choices.contains(Command.item("char_a", "char_b", "herb")));
    }

    private void replace(GameSession game) {
        game.resolveRound(List.of(STRIKE));
        assertEquals(17, game.battle().combatant("char_a").hp());
        confirm(game, "final_form", 2);
        assertEquals(22, game.battle().combatant("char_a").hp());
        assertEquals(7, game.battle().combatant("char_a").mp());
    }

    private void settle(Playthrough p, int xp, int hp, int level) throws Exception {
        var game = p.game;
        assertEquals(BattleEngine.Result.VICTORY, game.battle().result());
        assertFalse(game.runtime().progress().flag("paper_kite_taken"));
        game.acknowledgeBattle();
        assertThrows(IllegalStateException.class, game::acknowledgeBattle);
        p.drain();
        p.roundTrip(root.resolve("after.sav"));
        p.flag("paper_kite_taken");
        var ally = p.game.characterByIdentity("char_b").orElseThrow();
        assertEquals(xp, ally.experience());
        assertEquals(level, ally.level());
        assertEquals(hp, ally.hp());
        assertEquals(xp, p.game.characterByIdentity("char_a").orElseThrow().experience());
        assertEquals(12, p.game.silver());
        assertEquals(1, p.game.bag().count("tonic"));
        assertEquals(3, p.game.bag().count("herb"));
        System.out.println("F23_FALLEN xp=" + ally.experience() + " level=" + ally.level() + " hp=" + ally.hp());
    }

    @Test
    void phaseRecoveryAndVictoryKeepFallenMemberDown() throws Exception {
        var p = start(20);
        replace(p.game);
        p.game.resolveRound(List.of(FINISH));
        settle(p, 20, 0, 1);
    }

    @Test
    void levelUpWhileDownDoesNotReviveOnReload() throws Exception {
        var p = start(25);
        replace(p.game);
        p.game.resolveRound(List.of(FINISH));
        settle(p, 25, 0, 2);
    }

    @Test
    void explicitRevivalRestoresCommandSlotOnNextRound() throws Exception {
        var p = start(20);
        var game = p.game;
        replace(game);
        var round = game.resolveRound(List.of(RAISE));
        assertTrue(round.actions().getFirst().impacts().getFirst().revived());
        assertTrue(round.actions().stream().noneMatch(a -> a.actorId().equals("char_b")));
        var battle = game.battle();
        assertEquals(11, battle.combatant("char_b").hp());
        assertEquals(5, battle.combatant("char_a").mp());
        assertTrue(battle.skillTargets("char_a", "raise").isEmpty());
        assertEquals(List.of("char_a", "char_b"), battle.awaitingCommands());
        assertThrows(IllegalArgumentException.class, () -> game.resolveRound(List.of(FINISH)));
        var last = game.resolveRound(List.of(FINISH, Command.skill("char_b", "char_a", "heal")));
        assertEquals("char_b", last.actions().getFirst().actorId());
        assertEquals(14, battle.combatant("char_b").mp());
        settle(p, 20, 11, 1);
    }

    @Test
    void staleOrderMedicineAndWrongRevivalTargetLeaveRoundUntouched() throws Exception {
        var game = start(20).game;
        var battle = game.battle();
        var before = battle.combatants();
        var bag = game.bag();
        for (var commands : List.of(List.of(STRIKE, Command.defend("char_b")),
                List.of(Command.item("char_a", "char_b", "herb")),
                List.of(Command.skill("char_a", "char_a", "raise")))) {
            assertThrows(IllegalArgumentException.class, () -> game.resolveRound(commands));
            assertEquals(before, battle.combatants());
            assertEquals(bag, battle.bag());
            assertEquals(1, battle.round());
        }
        replace(game);
    }
}
