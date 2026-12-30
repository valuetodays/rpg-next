package com.valuetodays.rpgnext.gdx;

import com.valuetodays.rpgnext.core.battle.BattleEngine;
import com.valuetodays.rpgnext.core.content.GameSession;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;

class EscapeRetryTest {
    @TempDir Path root;
    private static final List<BattleEngine.Command> ESCAPE = List.of(BattleEngine.Command.escape("char_a"));

    private ChapterOnePlaythroughTest.Playthrough enter(boolean lethal, ArrayDeque<Integer> rolls) throws Exception {
        var pack = StoryVerificationTest.phasePack(root.resolve("trial"));
        var rules = pack.resolve("content/encounters.json");
        var data = Files.readString(rules).replace("\"id\": \"ambush\"",
            "\"id\": \"ambush\", \"escapeChance\": 37");
        if (lethal) {
            data = data.replaceFirst("\"speed\": 6", "\"speed\": 16")
                .replaceFirst("\"attack\": 8", "\"attack\": 100");
        }
        Files.writeString(rules, data);
        var bundle = StoryContentBundle.load(pack);
        var p = new ChapterOnePlaythroughTest.Playthrough(bundle);
        p.game = GameSession.forChapter(bundle.base(), bundle.chapter(), bound -> {
            if (bound == 100) {
                return rolls.removeFirst();
            }
            assertEquals(1, bound);
            return 0;
        });
        p.game.newGame();
        p.speed();
        p.enter("east_exit");
        p.expectEvent("east_exit_locked");
        p.drain();
        assertTrue(p.game.battle().escapeAllowed());
        return p;
    }

    private void change(GameSession game, String phase, int round) {
        var battle = game.battle();
        game.resolveRound(BattleSimulation.commands(battle, BattleSimulation.Policy.SKILL_PROBE_V1));
        var token = battle.pendingTransition();
        assertEquals(new BattleEngine.Transition(phase, round), token);
        assertThrows(IllegalStateException.class, () -> game.resolveRound(ESCAPE));
        assertFalse(game.canSave());
        game.confirmBattlePhase(token);
    }

    @Test
    void failedAttemptLeavesEnemiesActiveAndNextPhaseCanEscapeWithSpentItems() throws Exception {
        var rolls = new ArrayDeque<>(List.of(37, 36));
        var p = enter(false, rolls);
        var game = p.game;
        change(game, "reinforce", 1);
        var failure = game.resolveRound(ESCAPE);
        assertEquals(BattleEngine.Result.ONGOING, failure.result());
        assertEquals(List.of(BattleEngine.Outcome.ESCAPE_FAILED, BattleEngine.Outcome.ATTACK,
            BattleEngine.Outcome.ATTACK), failure.actions().stream().map(BattleEngine.ActionRecord::outcome).toList());
        assertEquals(42, game.battle().combatant("char_a").hp());
        assertEquals(List.of(36), List.copyOf(rolls));
        assertFalse(game.canSave());
        assertThrows(IllegalStateException.class, game::acknowledgeBattle);
        assertNull(game.reward());
        assertTrue(game.pendingDrops().isEmpty());

        game.resolveRound(List.of(BattleEngine.Command.item("char_a", "char_a", "herb")));
        assertEquals(1, game.bag().count("herb"));
        change(game, "final_form", 4);
        var success = game.resolveRound(ESCAPE);
        assertEquals(5, success.round());
        assertEquals(BattleEngine.Result.ESCAPED, success.result());
        assertEquals(1, success.actions().size());
        assertEquals(BattleEngine.Outcome.ESCAPE_SUCCEEDED, success.actions().getFirst().outcome());
        assertTrue(rolls.isEmpty());
        assertNull(game.reward());
        assertTrue(game.pendingDrops().isEmpty());
        game.acknowledgeBattle();
        p.drain();
        p.roundTrip(root.resolve("escaped.sav"));
        var member = p.game.characterByIdentity("char_a").orElseThrow();
        assertEquals(42, member.hp());
        assertEquals(7, member.mp());
        assertEquals(0, member.experience());
        assertEquals(0, p.game.silver());
        assertEquals(1, p.game.bag().count("herb"));
        assertEquals(0, p.game.bag().count("coat"));
        System.out.println("F23_ESCAPE chance=37 failed@2 roll=37 escaped@5 roll=36 hp="
            + member.hp() + " mp=" + member.mp() + " herb=" + p.game.bag().count("herb"));
    }

    @Test
    void lethalFasterEnemyPreventsEscapeDraw() throws Exception {
        var rolls = new ArrayDeque<>(List.of(0));
        var p = enter(true, rolls);
        var result = p.game.resolveRound(ESCAPE);
        assertEquals(BattleEngine.Result.DEFEAT, result.result());
        assertEquals(List.of(0), List.copyOf(rolls));
        assertTrue(result.actions().stream().noneMatch(a -> a.outcome() == BattleEngine.Outcome.ESCAPE_SUCCEEDED
            || a.outcome() == BattleEngine.Outcome.ESCAPE_FAILED));
        assertNull(p.game.reward());
        assertTrue(p.game.pendingDrops().isEmpty());
        p.game.acknowledgeBattle();
        assertEquals(GameSession.Mode.TITLE, p.game.mode());
    }
}
