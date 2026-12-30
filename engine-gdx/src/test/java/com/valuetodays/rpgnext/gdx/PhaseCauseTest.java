package com.valuetodays.rpgnext.gdx;

import com.valuetodays.rpgnext.core.battle.BattleEngine;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.function.UnaryOperator;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;

class PhaseCauseTest {
    @TempDir Path root;
    private static final String ENTER = "enter east_exit east_exit_locked";
    private static final String REMOVED = "battleCauses reinforce=LETHAL,final_form=REMOVED";

    private StoryContentBundle lethalPack(UnaryOperator<String> edit) throws Exception {
        var pack = StoryVerificationTest.phasePack(root.resolve("trial"));
        var rules = pack.resolve("content/encounters.json");
        var source = Files.readString(rules);
        var lethal = source.replaceFirst("\"hp\": 23", "\"hp\": 10");
        assertNotEquals(source, lethal);
        Files.writeString(rules, edit.apply(lethal));
        return StoryContentBundle.load(pack);
    }

    @Test
    void lethalReinforcementStillReachesFinalFormAndSettlesOnce() throws Exception {
        StoryReplay.run("lethal.story", List.of(ENTER, "drain", "forcedBattle ambush SKILL_PROBE_V1 3",
            "battlePhases reinforce@1,final_form@2", REMOVED, "battleDelta REWARD silver 12",
            "battleDelta REWARD xp/char_a 20", "battleDelta REWARD bag/herb 1", "drain",
            REMOVED, "saveReload", "silver 12"), root, lethalPack(UnaryOperator.identity()));
    }

    @Test
    void livingThresholdAndLethalAreDistinctAndScopedToBattle() throws Exception {
        var bundle = StoryContentBundle.load(StoryVerificationTest.phasePack(root.resolve("trial")));
        String causes = "battleCauses reinforce=THRESHOLD,final_form=LETHAL";
        StoryReplay.run("threshold.story", List.of(ENTER, "drain", "battle ambush", causes, "drain"), root, bundle);
        var wrong = assertThrows(AssertionError.class, () -> StoryReplay.run("wrong.story",
            List.of(ENTER, "drain", "battle ambush", REMOVED), root, bundle));
        assertTrue(wrong.getMessage().contains("wrong.story:4"), wrong::getMessage);
        var stale = assertThrows(AssertionError.class, () -> StoryReplay.run("expired.story",
            List.of(ENTER, "drain", "battle ambush", "drain", "saveReload", causes), root, bundle));
        assertTrue(stale.getMessage().contains("Expected adjacent battle"), stale::getMessage);
    }

    @Test
    void clearUsesTheConfiguredTriggerEvenOnALethalHit() throws Exception {
        var bundle = lethalPack(json -> json.replace("\"trigger\":\"REPLACE\",\"target\":\"bandit\",\"percent\":20",
            "\"trigger\":\"CLEAR\""));
        StoryReplay.run("clear.story", List.of(ENTER, "drain", "battle ambush",
            "battleCauses reinforce=LETHAL,final_form=CLEAR", "drain"), root, bundle);
    }

    @Test
    void removedTargetIsDiagnosedWithoutClearingTheGuardOrAdvancing() throws Exception {
        var bundle = lethalPack(json -> json.replace("\"name\":\"Guard\",\"hp\":2", "\"name\":\"Guard\",\"hp\":60"));
        var p = new ChapterOnePlaythroughTest.Playthrough(bundle);
        p.enter("east_exit");
        p.expectEvent("east_exit_locked");
        p.drain();
        var game = p.game;
        var battle = game.battle();
        assertNull(battle.pendingCause());
        game.resolveRound(List.of(BattleEngine.Command.skill("char_a", "bandit", "slash")));
        assertEquals(BattleEngine.PhaseCause.LETHAL, battle.pendingCause());
        game.confirmBattlePhase(battle.pendingTransition());
        assertNull(battle.pendingCause());
        game.resolveRound(List.of(BattleEngine.Command.defend("char_a")));
        var token = battle.pendingTransition();
        assertEquals(BattleEngine.PhaseCause.REMOVED, battle.pendingCause());
        assertEquals(60, battle.combatant("zz_guard").hp());
        var before = battle.combatants();
        var rows = StoryDiagnosis.front(game, game.runtime().movement().position("player"));
        assertTrue(rows.contains("Phase final_form cause=REMOVED"), rows::toString);
        assertSame(token, battle.pendingTransition());
        assertEquals(before, battle.combatants());
        assertFalse(game.canSave());
        game.confirmBattlePhase(token);
        assertNull(battle.pendingCause());
        assertEquals(2, battle.combatant("last").hp());
    }

    @Test
    void escapeAndReentryResetTheCauseTrace() throws Exception {
        var bundle = lethalPack(json -> json.replace("\"id\": \"ambush\"", "\"id\": \"ambush\", \"escapeChance\": 100"));
        StoryReplay.run("escape-causes.story", List.of(ENTER, "drain", "escapeAfter ambush SKILL_PROBE_V1",
            "battleCauses reinforce=LETHAL", "drain", ENTER, "drain", "escape ambush",
            "battleCauses -", "drain", "silver 0"), root, bundle);
    }
}
