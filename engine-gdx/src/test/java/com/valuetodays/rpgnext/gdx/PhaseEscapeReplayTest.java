package com.valuetodays.rpgnext.gdx;

import com.valuetodays.rpgnext.core.battle.BattleEngine;
import com.valuetodays.rpgnext.core.content.GameSession;
import com.valuetodays.rpgnext.core.content.SaveFile;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;

class PhaseEscapeReplayTest {
    private static final String ENTER = "enter east_exit east_exit_locked";
    private static final String ESCAPE = "escapeAfter ambush ";
    private static final String SKILL = "SKILL_PROBE_V1";
    private static final String PLAN = SKILL + ",ITEM_PROBE_V1," + SKILL;
    @TempDir Path root;

    private StoryContentBundle encounter(boolean optional) throws Exception {
        var pack = StoryVerificationTest.phasePack(root.resolve("trial"));
        var rules = pack.resolve("content/encounters.json");
        var data = Files.readString(rules).replaceFirst("\"speed\": 6", "\"speed\": 16");
        if (optional) {
            data = data.replace("\"id\": \"ambush\"", "\"id\": \"ambush\", \"escapeChance\": 100");
        } else {
            data = data.replace("\"name\":\"Last\",\"hp\":2,\"mp\":0,\"attack\":1,\"defense\":0,\"speed\":1",
                "\"name\":\"Last\",\"hp\":2,\"mp\":0,\"attack\":100,\"defense\":0,\"speed\":20");
        }
        Files.writeString(rules, data);
        return StoryContentBundle.load(pack);
    }

    @Test
    void medicinePersistsAfterFinalFormEscapeAndReentryPaysOnlyOnVictory() throws Exception {
        StoryReplay.run("withdraw.story", List.of(ENTER, "drain", ESCAPE + PLAN,
            "battlePhases reinforce@1,final_form@3", "battleDelta FIGHT bag/herb -1",
            "battleDelta FIGHT mp/char_a -5", "battleDelta FIGHT hp/char_a -6",
            "battleDelta REWARD silver 0", "battleDelta REWARD xp/char_a 0",
            "battleDelta REWARD bag/herb 0", "battleDelta REWARD bag/coat 0",
            "drain", "battleDelta STORY bag/herb 0", "saveReload", "bag herb 1", "silver 0",
            "vitals char_a 1 42 7", ENTER, "drain", "battle ambush",
            "battlePhases reinforce@1,final_form@2", "battleDelta REWARD silver 12",
            "battleDelta REWARD xp/char_a 20", "battleDelta REWARD bag/herb 1",
            "battleDelta REWARD bag/coat 1", "drain", "saveReload", "silver 12", "bag herb 2", "bag coat 1"),
            root, encounter(true));
    }

    @Test
    void immediateEscapeDoesNotInheritPreviousPhaseTrace() throws Exception {
        StoryReplay.run("again.story", List.of(ENTER, "drain", ESCAPE + SKILL, "battlePhases reinforce@1",
            "drain", ENTER, "drain", "escape ambush", "battlePhases -", "battleDelta FIGHT mp/char_a 0",
            "drain", "saveReload", "silver 0", "bag herb 2"), root, encounter(true));
    }

    @Test
    void defeatDiscardsConsumedMedicineOnlyWhenRestoringTheEarlierSave() throws Exception {
        var p = new ChapterOnePlaythroughTest.Playthrough(encounter(false));
        var game = p.game;
        var before = game.snapshot();
        var slot = root.resolve("before.sav");
        SaveFile.write(slot, before);
        var bytes = Files.readAllBytes(slot);
        p.enter("east_exit");
        p.expectEvent("east_exit_locked");
        p.drain();
        var battle = game.battle();
        for (var name : PLAN.split(",")) {
            game.resolveRound(BattleSimulation.commands(battle, BattleSimulation.Policy.valueOf(name)));
            var transition = battle.pendingTransition();
            if (transition != null) {
                assertFalse(game.canSave());
                p.phaseTrace.add(transition.phaseId() + "@" + transition.round());
                game.confirmBattlePhase(transition);
            }
        }
        assertEquals(List.of("reinforce@1", "final_form@3"), p.phaseTrace);
        assertEquals(1, battle.bag().count("herb"));
        game.resolveRound(BattleSimulation.commands(battle, BattleSimulation.Policy.BASIC_V1));
        assertEquals(BattleEngine.Result.DEFEAT, battle.result());
        assertEquals(1, battle.bag().count("herb"));
        assertFalse(game.canSave());
        assertNull(game.reward());
        assertTrue(game.pendingDrops().isEmpty());
        game.acknowledgeBattle();
        assertEquals(GameSession.Mode.TITLE, game.mode());
        assertArrayEquals(bytes, Files.readAllBytes(slot));
        game.restore(SaveFile.read(slot));
        assertEquals(before, game.snapshot());
        assertEquals(2, game.bag().count("herb"));
    }

    private void reject(StoryContentBundle bundle, String plan, String reason) {
        var failure = assertThrows(AssertionError.class, () -> StoryReplay.run("bad.story",
            List.of(ENTER, "drain", ESCAPE + plan), root, bundle));
        assertTrue(failure.getMessage().contains("bad.story:3"), failure::getMessage);
        assertTrue(failure.getMessage().contains(reason), failure::getMessage);
    }

    @Test
    void earlyVictoryMalformedAndPrematureEscapePlansFailOnTheirOwnLine() throws Exception {
        var bundle = encounter(true);
        reject(bundle, SKILL + "," + SKILL + "," + SKILL, "Battle ended before escape at round 3");
        reject(bundle, SKILL + ",ESCAPE_PROBE_V1", "Escape belongs to the final round");
        reject(bundle, SKILL + ",", "Empty strategy at round 2");
        reject(bundle, String.join(",", java.util.Collections.nCopies(BattleSimulation.MAX_ROUNDS, SKILL)),
            "Reserve one round for escape");
    }

    @Test
    void nonEscapableBattleRejectsDelayedEscape() throws Exception {
        reject(encounter(false), PLAN, "Escape disabled");
    }
}
