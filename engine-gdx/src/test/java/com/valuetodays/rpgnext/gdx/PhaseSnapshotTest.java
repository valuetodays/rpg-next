package com.valuetodays.rpgnext.gdx;

import com.valuetodays.rpgnext.core.battle.BattleEngine;
import com.valuetodays.rpgnext.core.battle.BattleEngine.Status;
import com.valuetodays.rpgnext.core.battle.CombatantDefinition;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;

class PhaseSnapshotTest {
    @TempDir Path root;
    private static final String ENTER = "enter east_exit east_exit_locked";
    private static final String FIRST = "phaseActor reinforce BEFORE char_a 48 9 - -";

    private StoryContentBundle trial() throws Exception {
        return StoryContentBundle.load(StoryVerificationTest.phasePack(root.resolve("trial")));
    }

    @Test
    void normalReplaySeparatesRestorationFromSkillCostsAndRewards() throws Exception {
        StoryReplay.run("restore.story", List.of(ENTER, "drain", "battle ambush", FIRST,
            "phaseRoster reinforce AFTER bandit,char_a,zz_guard",
            "phaseActor final_form BEFORE char_a 48 6 - -",
            "phaseActor final_form AFTER char_a 48 7 - -",
            "phaseRoster final_form AFTER char_a,last", "phaseActor final_form AFTER last 2 0 - -",
            "battleDelta FIGHT mp/char_a -8", "battleDelta REWARD silver 12", "drain",
            FIRST, "saveReload", "silver 12"), root, trial());
    }

    @Test
    void forcedBattleKeepsDefeatedSlotsOnlyUntilRemoval() throws Exception {
        var pack = StoryVerificationTest.phasePack(root.resolve("lethal"));
        var rules = pack.resolve("content/encounters.json");
        Files.writeString(rules, Files.readString(rules).replaceFirst("\"hp\": 23", "\"hp\": 10"));
        StoryReplay.run("slots.story", List.of(ENTER, "drain", "forcedBattle ambush SKILL_PROBE_V1 3",
            "phaseRoster reinforce BEFORE bandit,char_a", "phaseRoster reinforce AFTER char_a,zz_guard",
            "phaseActor reinforce AFTER zz_guard 2 0 - -", "phaseActor final_form BEFORE zz_guard 0 0 - -",
            "battleCauses reinforce=LETHAL,final_form=REMOVED", "drain"), root, StoryContentBundle.load(pack));
    }

    @Test
    void wrongSnapshotReportsScriptLineAndField() throws Exception {
        var bundle = trial();
        var errors = Map.of("phaseRoster missing BEFORE char_a", "Unconfirmed phase",
            "phaseRoster reinforce LATER char_a", "Expected BEFORE or AFTER",
            "phaseRoster reinforce BEFORE char_a", "Phase roster",
            "phaseActor reinforce BEFORE last 2 0 - -", "Unknown phase actor",
            FIRST.replace("48", "47"), "Phase HP", FIRST.replace(" 9 ", " 8 "), "Phase MP",
            FIRST.replace("- -", "SEAL@3 -"), "Phase statuses",
            FIRST.replace("- -", "- up@3"), "Phase modifiers");
        for (var entry : errors.entrySet()) {
            var failure = assertThrows(AssertionError.class, () -> StoryReplay.run("bad.story",
                List.of(ENTER, "drain", "battle ambush", entry.getKey()), root, bundle));
            assertTrue(failure.getMessage().contains("bad.story:4"), failure::getMessage);
            assertTrue(failure.getMessage().contains(entry.getValue()), failure::getMessage);
        }
    }

    @Test
    void reloadAndImmediateEscapeCannotReadEarlierSnapshots() throws Exception {
        var pack = StoryVerificationTest.phasePack(root.resolve("escape"));
        var rules = pack.resolve("content/encounters.json");
        Files.writeString(rules, Files.readString(rules).replace("\"id\": \"ambush\"", "\"id\": \"ambush\", \"escapeChance\": 100"));
        var bundle = StoryContentBundle.load(pack);
        var expired = assertThrows(AssertionError.class, () -> StoryReplay.run("expired.story",
            List.of(ENTER, "drain", "battle ambush", "drain", "saveReload", FIRST), root, bundle));
        assertTrue(expired.getMessage().contains("Expected adjacent battle"), expired::getMessage);
        var empty = assertThrows(AssertionError.class, () -> StoryReplay.run("reenter.story",
            List.of(ENTER, "drain", "escapeAfter ambush SKILL_PROBE_V1", FIRST, "drain",
                ENTER, "drain", "escape ambush", FIRST), root, bundle));
        assertTrue(empty.getMessage().contains("reenter.story:9"), empty::getMessage);
        assertTrue(empty.getMessage().contains("Unconfirmed phase"), empty::getMessage);
    }

    @Test
    void timedEffectsPrintSortedAbsoluteExpiryWithoutInventingPoisonDuration() {
        var hero = new CombatantDefinition("hero", "Hero", CombatantDefinition.Side.PARTY, true, 50, 0, 10, 0, 10);
        var view = new BattleEngine.View(hero, 40, 0, Set.of(Status.SLEEP, Status.POISON, Status.SEAL),
            List.of(), Map.of(Status.SEAL, 4L, Status.SLEEP, 3L),
            Map.of("up", new BattleEngine.Modifier("up", 20, 0, 0, 5L),
                "down", new BattleEngine.Modifier("down", 0, -20, 0, 3L)));
        assertEquals("POISON,SEAL@4,SLEEP@3", StoryReplay.statusTrace(view));
        assertEquals("down@3,up@5", StoryReplay.modifierTrace(view));
    }
}
