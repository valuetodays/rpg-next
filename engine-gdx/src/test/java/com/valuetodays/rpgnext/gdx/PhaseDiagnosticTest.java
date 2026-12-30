package com.valuetodays.rpgnext.gdx;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;

class PhaseDiagnosticTest {
    private static final String PHASE = "encounter.ambush.phase.final_form.";
    private static final String ENEMY = PHASE + "enemy.last.";
    @TempDir Path root;
    private Path pack;
    private Path rules;
    private String original;

    @BeforeEach
    void prepare() throws Exception {
        pack = StoryVerificationTest.phasePack(root.resolve("trial"));
        rules = pack.resolve("content/encounters.json");
        original = Files.readString(rules);
    }

    private void reject(String from, String to, String... details) throws Exception {
        int start = original.indexOf(from);
        assertTrue(start >= 0);
        assertEquals(start, original.lastIndexOf(from));
        Files.writeString(rules, original.replace(from, to));
        var failure = assertThrows(IOException.class, () -> StoryContentBundle.load(pack));
        for (String detail : details) {
            assertTrue(failure.getMessage().contains(detail), failure::getMessage);
        }
        assertNotNull(failure.getCause());
    }

    @Test
    void missingOrRepeatedIdsUseZeroBasedArrayLocations() throws Exception {
        reject("\"id\":\"final_form\",", "", "encounters.json", "encounter.ambush.phases[1].id", "Missing JSON field");
        reject("\"final_form\"", "\"reinforce\"", "encounter.ambush.phases[1].id", "Duplicate IDs", "reinforce");
        reject("\"id\":\"last\",", "", PHASE + "enemies[0].id", "Missing JSON field");
    }

    @Test
    void nestedJsonTypeErrorsIdentifyThePreciseMember() throws Exception {
        reject("\"restoreMp\":1", "\"restoreMp\":\"1\"", "encounters.json", PHASE + "restoreMp", "JSON integer");
        reject("\"name\":\"Last\",\"hp\":2", "\"name\":\"Last\",\"hp\":false", ENEMY + "hp", "JSON integer");
        reject("\"name\":\"Last\"", "\"name\":\"Last\",\"speeed\":2", ENEMY, "speeed");
        reject("\"name\":\"Last\"", "\"name\":\"Last\",\"skills\":[1]", ENEMY + "skills", "JSON string");
    }

    @Test
    void enumsReportAllowedValuesAndOffendingInput() throws Exception {
        reject("\"REPLACE\"", "\"SWAP\"", PHASE + "trigger", "CLEAR", "ADD", "REPLACE", "SWAP");
        reject("\"TEMPORARY\"", "\"FOREVER\"", PHASE + "cleanse", "KEEP", "ALL", "FOREVER");
        reject("\"name\":\"Last\"", "\"name\":\"Last\",\"aiTarget\":\"NEAREST\"",
            ENEMY + "aiTarget", "RANDOM", "NEAREST");
    }

    @Test
    void numericOverflowAndDomainErrorsRetainFieldAndLimits() throws Exception {
        reject("\"restoreMp\":1", "\"restoreMp\":2147483648", PHASE + "restoreMp", "2147483648");
        reject("\"restoreMp\":1", "\"restoreMp\":-1", PHASE, "restoreMp", "nonnegative");
        reject("\"percent\":20", "\"percent\":100", PHASE, "percent", "1..99");
        reject("\"name\":\"Last\",\"hp\":2", "\"name\":\"Last\",\"hp\":2147483648", ENEMY + "hp", "2147483648");
    }

    @Test
    void referencesRetainContextAndFixedPackLoadsAgain() throws Exception {
        reject("\"name\":\"Last\"", "\"name\":\"Last\",\"skills\":[\"missing_skill\"]",
            ENEMY + "skills", "Unknown enemy skill: missing_skill");
        reject("\"trigger\":\"ADD\"", "\"trigger\":\"REPLACE\"",
            "encounter.ambush.phases", "final_form: unknown threshold target bandit");
        Files.writeString(rules, original);
        var bundle = StoryContentBundle.load(pack);
        StoryReplay.run("repaired.story", java.util.List.of("enter east_exit east_exit_locked", "drain",
            "battle ambush", "battlePhases reinforce@1,final_form@2", "drain", "saveReload"), root, bundle);
    }

    @Test
    void rosterConflictsNameOpeningEnemyOrPhaseAndCharacterSource() throws Exception {
        reject("\"pursuer1\"", "\"char_a\"", "encounter.roadblock.enemy.char_a.id", "hero.id");
        reject("\"zz_guard\"", "\"char_b\"", "encounter.ambush.phase.reinforce.enemy.char_b.id",
            "companions[0].id");
        reject("\"last\"", "\"char_a\"", PHASE + "enemy.char_a.id", "hero.id");
    }

    @Test
    void firstRosterConflictUsesEncounterIdOrderAcrossLoads() throws Exception {
        Files.writeString(rules, original.replace("\"last\"", "\"char_b\"").replace("\"pursuer1\"", "\"char_a\""));
        for (int attempt = 0; attempt < 3; attempt++) {
            var failure = assertThrows(IOException.class, () -> StoryContentBundle.load(pack));
            assertTrue(failure.getMessage().contains(PHASE + "enemy.char_b.id"), failure::getMessage);
        }
    }

    @Test
    void reinforcementsIdentifyTheStillActiveDefinition() throws Exception {
        reject("\"zz_guard\"", "\"bandit\"", "encounter.ambush.phases", "phase.reinforce.enemy.bandit.id",
            "conflicts with enemy.bandit.id");
        Files.writeString(rules, original.replace("\"trigger\":\"REPLACE\"", "\"trigger\":\"ADD\"")
            .replace("\"last\"", "\"zz_guard\""));
        var failure = assertThrows(IOException.class, () -> StoryContentBundle.load(pack));
        assertTrue(failure.getMessage().contains("phase.final_form.enemy.zz_guard.id"), failure::getMessage);
        assertTrue(failure.getMessage().contains("conflicts with phase.reinforce.enemy.zz_guard.id"), failure::getMessage);
    }

    @Test
    void missingTargetDistinguishesNeverIntroducedFromRemoved() throws Exception {
        reject("\"target\":\"bandit\",\"percent\":20", "\"target\":\"ghost\",\"percent\":20",
            "phase.final_form.target", "ghost", "not introduced before this phase");
        reject("\"trigger\":\"ADD\"", "\"trigger\":\"REPLACE\"",
            "phase.final_form.target", "bandit", "removed by REPLACE phase reinforce");
        reject("\"trigger\":\"ADD\",\"target\":\"bandit\",\"percent\":50", "\"trigger\":\"CLEAR\"",
            "phase.final_form.target", "bandit", "removed by CLEAR phase reinforce");
    }

    @Test
    void replacementMayReuseAnEnemyIdAfterRemovingTheOldLineup() throws Exception {
        Files.writeString(rules, original.replace("\"last\"", "\"bandit\""));
        var bundle = StoryContentBundle.load(pack);
        StoryReplay.run("reuse.story", java.util.List.of("enter east_exit east_exit_locked", "drain",
            "forcedBattle ambush SKILL_PROBE_V1 3", "battlePhases reinforce@1,final_form@2",
            "battleDelta REWARD silver 12", "drain", "saveReload", "silver 12"), root, bundle);
    }
}
