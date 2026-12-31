package com.valuetodays.rpgnext.gdx;

import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;
import com.badlogic.gdx.utils.JsonWriter;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.junit.jupiter.api.Assertions.*;

class PhaseChainReplayTest {
    @TempDir Path root;
    private static final String ENTER = "enter east_exit east_exit_locked";
    private static final String PHASES = "battlePhases wave@1,help@2,mask@3,reserve@4";
    private static final String CAUSES = "battleCauses wave=CLEAR,help=THRESHOLD,mask=LETHAL,reserve=CLEAR";

    // Same five lineups for both routes. Only the root escape permission changes.
    private StoryContentBundle chain(boolean optional) throws Exception {
        var dir = StoryVerificationTest.phasePack(root.resolve("chain"));
        var file = dir.resolve("content/skills.json");
        var reader = new JsonReader();
        var rules = reader.parse(Files.readString(file));
        rules.require("skills").addChild(reader.parse("""
            {"id":"sting","name":"Sting","mp":1,"effect":"POISON","power":0}
            """));
        Files.writeString(file, rules.toJson(JsonWriter.OutputType.json));

        file = dir.resolve("content/encounters.json");
        rules = reader.parse(Files.readString(file));
        var encounter = rules.require("encounters").get(0);
        assertEquals("ambush", encounter.getString("id"));
        encounter.remove("enemies");
        encounter.remove("phases");
        encounter.addChild("escapeChance", new JsonValue(optional ? 100L : 0L));
        encounter.addChild("enemies", reader.parse("""
            [{"id":"bandit","name":"Scout","hp":10,"mp":1,"attack":1,"defense":0,"speed":16,"skills":["sting"]}]
            """));
        encounter.addChild("phases", reader.parse("""
            [{"id":"wave","trigger":"CLEAR","message":"Second wave",
              "enemies":[{"id":"boss","name":"Boss","hp":20,"mp":0,"attack":1,"defense":0,"speed":5}]},
             {"id":"help","trigger":"ADD","target":"boss","percent":50,
              "enemies":[{"id":"keeper","name":"Guard","hp":30,"mp":0,"attack":100,"defense":0,"speed":1}]},
             {"id":"mask","trigger":"REPLACE","target":"boss","percent":10,"restoreMp":3,"cleanse":"TEMPORARY",
              "enemies":[{"id":"masker","name":"Mask","hp":11,"mp":0,"attack":100,"defense":0,"speed":5}]},
             {"id":"reserve","trigger":"CLEAR","restoreHp":10,"cleanse":"ALL",
              "enemies":[{"id":"bandit","name":"Reserve","hp":10,"mp":0,"attack":1,"defense":0,"speed":1}]}]
            """));
        Files.writeString(file, rules.toJson(JsonWriter.OutputType.json));
        return StoryContentBundle.load(dir);
    }

    @Test
    void phaseOnlyIdsResolveWithoutChangingExistingRolesOrAllowingUnknownActors() throws Exception {
        var bundle = chain(false);
        var rules = bundle.base().battle().encounter("ambush");
        var roles = bundle.art();
        var ids = rules.phases().stream().flatMap(phase -> phase.enemies().stream())
            .map(entry -> entry.definition().id()).toList();
        assertEquals(List.of("boss", "keeper", "masker", "bandit"), ids);
        assertEquals(List.of(StoryArtPlan.Role.ENEMY, StoryArtPlan.Role.GUARD,
            StoryArtPlan.Role.ENEMY, StoryArtPlan.Role.ENEMY), ids.stream().map(roles::role).toList());
        assertThrows(NullPointerException.class, () -> roles.role("not_in_any_lineup"));
    }

    @Test
    void defeatAfterReplacementRestoresThePrePoisonSaveAndRetrySettlesAfterReserve() throws Exception {
        StoryReplay.run("chain-retry.story", List.of("retrySave", ENTER, "drain",
            "forcedDefeat ambush BASIC_V1 4 wave@1,help@2,mask@3", "mode TITLE",
            "battleCauses wave=CLEAR,help=THRESHOLD,mask=LETHAL", "retryLoad",
            "vitals char_a 1 48 12", "poisoned char_a false", "bag herb 2", "silver 0",
            ENTER, "drain", "forcedBattle ambush SKILL_PROBE_V1 5", PHASES, CAUSES,
            "phaseActor wave AFTER char_a 36 9 POISON -", "phaseActor help AFTER boss 3 0 - -",
            "phaseRoster mask BEFORE boss,char_a,keeper", "phaseActor mask BEFORE keeper 30 0 - -",
            "phaseActor mask BEFORE char_a 21 3 POISON -", "phaseActor mask AFTER char_a 21 6 POISON -",
            "phaseRoster mask AFTER char_a,masker", "phaseActor mask AFTER masker 11 0 - -",
            "phaseActor reserve BEFORE char_a 16 3 POISON -", "phaseActor reserve AFTER char_a 26 3 - -",
            "phaseActor reserve AFTER bandit 10 0 - -", "battleDelta FIGHT mp/char_a -12",
            "battleDelta REWARD xp/char_a 20", "battleDelta REWARD silver 12", "battleDelta REWARD bag/herb 1",
            "drain", "battleDelta STORY silver 0", "saveReload", "silver 12", "bag herb 3",
            "bag coat 1", "poisoned char_a false"), root, chain(false));
    }

    @Test
    void escapeKeepsPoisonAndCostsAcrossDiskReloadButReentryRestartsAtScout() throws Exception {
        StoryReplay.run("chain-escape.story", List.of(ENTER, "drain",
            "escapeAfter ambush SKILL_PROBE_V1,ITEM_PROBE_V1,SKILL_PROBE_V1,SKILL_PROBE_V1",
            "battlePhases wave@1,help@3,mask@4", "battleCauses wave=CLEAR,help=THRESHOLD,mask=LETHAL",
            "phaseActor mask AFTER char_a 21 6 POISON -", "battleDelta FIGHT bag/herb -1",
            "battleDelta FIGHT mp/char_a -6", "battleDelta REWARD xp/char_a 0",
            "battleDelta REWARD silver 0", "battleDelta REWARD bag/herb 0", "drain", "saveReload",
            "vitals char_a 1 21 6", "poisoned char_a true", "bag herb 1", "silver 0",
            ENTER, "drain", "battle ambush", PHASES, CAUSES,
            "phaseActor wave BEFORE bandit 0 1 - -", "phaseActor wave AFTER char_a 15 3 POISON -",
            "phaseActor mask BEFORE char_a 9 0 POISON -", "phaseActor mask AFTER char_a 9 3 POISON -",
            "phaseActor reserve AFTER char_a 17 0 - -", "battleDelta REWARD xp/char_a 20",
            "battleDelta REWARD silver 12", "battleDelta REWARD bag/herb 1", "drain",
            "saveReload", "poisoned char_a false", "bag herb 2", "bag coat 1", "silver 12"),
            root, chain(true));
    }
}
