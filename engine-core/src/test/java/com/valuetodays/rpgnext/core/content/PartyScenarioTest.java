package com.valuetodays.rpgnext.core.content;

import com.valuetodays.rpgnext.core.GridMovement.Direction;
import com.valuetodays.rpgnext.core.battle.BattleEngine;
import com.valuetodays.rpgnext.core.event.RuntimeCoordinator;
import org.junit.jupiter.api.Test;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.nio.file.Path;
import org.junit.jupiter.api.io.TempDir;

import static com.valuetodays.rpgnext.core.GridMovement.Direction.*;
import static org.junit.jupiter.api.Assertions.*;

class PartyScenarioTest {
    private static void input(GameSession g, Direction d, boolean interact, boolean confirm) {
        g.update(d == null ? 0 : .2, new RuntimeCoordinator.Input(d, null, interact, confirm, List.of()));
    }
    private static void step(GameSession g, Direction d) { input(g, d, false, false); }
    private static void talk(GameSession g, int count) {
        input(g, null, true, false);
        for (int i = 0; i < count; i++) {
            assertNotNull(g.runtime().dialogue());
            input(g, null, false, true);
        }
        input(g, null, false, false);
    }

    private static GameSession throughRoadblock() throws Exception {
        GameSession g;
        try (var stream = ContentLoader.class.getResourceAsStream("/content/prologue.properties")) {
            assertNotNull(stream);
            g = new GameSession(ContentLoader.load(new InputStreamReader(stream, StandardCharsets.UTF_8)), n -> 0);
        }
        g.newGame();
        assertEquals(1, g.party().size());
        step(g, RIGHT);
        talk(g, 3);
        step(g, UP);
        for (int i = 0; i < 4; i++) {
            step(g, RIGHT);
        }
        step(g, DOWN);
        input(g, null, false, false);
        step(g, RIGHT);
        talk(g, 2);
        step(g, UP);
        for (int i = 0; i < 3; i++) {
            step(g, RIGHT);
        }
        assertEquals(GameSession.Mode.BATTLE, g.mode());
        g.resolveRound(List.of(BattleEngine.Command.skill("char_a", "bandit", "slash")));
        g.resolveRound(List.of(BattleEngine.Command.attack("char_a", "bandit")));
        g.acknowledgeBattle();
        input(g, null, false, false);
        step(g, RIGHT);
        step(g, RIGHT);
        step(g, RIGHT); // occupied healer, facing right
        talk(g, 1);
        assertEquals(2, g.party().size());
        step(g, UP);
        step(g, RIGHT);
        step(g, RIGHT); // occupied guard
        talk(g, 1);
        assertEquals(List.of("char_a", "char_b", "char_d"), g.party().stream().map(a -> a.growth().id()).toList());
        assertEquals(List.of(2, 1, 2), g.party().stream().map(a -> a.level()).toList());
        step(g, UP);
        step(g, RIGHT);
        assertEquals(GameSession.Mode.BATTLE, g.mode());
        assertEquals(3, g.battle().awaitingCommands().size());
        var selection = g.selection();
        assertThrows(IllegalStateException.class, selection::commands);
        selection.choose();
        assertEquals(0, g.battle().round());
        selection.undo();
        assertTrue(selection.chosen().isEmpty());
        while (!selection.ready()) {
            selection.choose();
        }
        assertEquals(3, selection.commands().size());
        assertEquals(0, g.battle().round());
        // Resolve a deliberate complete round with healing and two attackers.
        g.resolveRound(List.of(BattleEngine.Command.skill("char_b", "char_a", "heal"),
            BattleEngine.Command.skill("char_a", "pursuer1", "wind"),
            BattleEngine.Command.attack("char_d", "pursuer1")));
        assertEquals(14, g.battle().combatant("char_b").mp());
        for (int round = 0; round < 10 && g.battle().result() == BattleEngine.Result.ONGOING; round++) {
            var enemy = g.battle().combatants().stream().filter(v ->
                v.definition().side() == com.valuetodays.rpgnext.core.battle.CombatantDefinition.Side.ENEMY && v.hp() > 0)
                .findFirst().orElseThrow().definition().id();
            g.resolveRound(g.battle().awaitingCommands().stream().map(id -> BattleEngine.Command.attack(id, enemy)).toList());
        }
        assertEquals(BattleEngine.Result.VICTORY, g.battle().result());
        g.acknowledgeBattle();
        assertEquals(List.of(50L, 30L, 45L), g.party().stream().map(a -> a.experience()).toList());
        assertEquals(List.of(3, 2, 3), g.party().stream().map(a -> a.level()).toList());
        assertEquals(30, g.silver());
        assertTrue(g.runtime().progress().flag("roadblock_won"));
        return g;
    }

    @Test void permanentIdentitiesSurviveRenameAndCurrentSaveRoundTrip(@TempDir Path directory) throws Exception {
        var original = throughRoadblock();
        var expected = original.snapshot();
        var oldFile = directory.resolve("before-rename.sav");
        SaveFile.write(oldFile, expected);
        String source;
        try (var stream = ContentLoader.class.getResourceAsStream("/content/prologue.properties")) {
            assertNotNull(stream);
            source = new String(stream.readAllBytes(), StandardCharsets.UTF_8);
        }
        String configured = source.replace("companion.char_b.name=柳清禾", "companion.char_b.name=改名测试");
        var game = new GameSession(ContentLoader.load(new java.io.StringReader(configured)), n -> 0);
        game.newGame();
        assertTrue(game.isActiveIdentity("char_a"));
        assertFalse(game.isActiveIdentity("char_b"));
        game.restore(SaveFile.read(oldFile));
        assertEquals(expected, game.snapshot());
        assertEquals("改名测试", game.characterByIdentity("char_b").orElseThrow().growth().name());
        assertEquals("char_b", game.characterByIdentity("char_b").orElseThrow().growth().id());
        assertTrue(game.isActiveIdentity("char_b"));
        assertTrue(game.characterByIdentity("char_c").isEmpty());
        assertTrue(game.characterByIdentity("healer").isEmpty());
        assertFalse(game.isActiveIdentity("player"));
        assertEquals(java.util.Set.of("char_a", "char_b", "char_d"), game.snapshot().characters().keySet());
        assertTrue(game.snapshot().world().positions().containsKey("player"));
        assertEquals(List.of("char_a", "char_b", "char_d"), game.party().stream().map(a -> a.growth().id()).toList());
        var newFile = directory.resolve("current.sav");
        SaveFile.write(newFile, game.snapshot());
        assertArrayEquals(java.nio.file.Files.readAllBytes(oldFile), java.nio.file.Files.readAllBytes(newFile));
        original.restore(SaveFile.read(newFile));
        assertEquals(expected, original.snapshot());
        game.newGame();
        assertFalse(game.isActiveIdentity("char_b"));
        assertTrue(game.characterByIdentity("char_b").isEmpty());
    }

    @Test void mapLeaderScopesLeavePartyAndControlPositionUnchanged(@TempDir Path directory) throws Exception {
        var g = throughRoadblock();
        var original = g.snapshot();
        var party = g.party();
        var chars = g.characters();
        assertEquals("char_a", g.mapLeaderIdentity().orElseThrow());

        g.assignMapLeader("collect", "char_b");
        assertEquals("char_b", g.mapLeaderIdentity().orElseThrow());
        g.assignMapLeader("interlude", "char_d");
        assertEquals("char_d", g.mapLeaderIdentity().orElseThrow());
        g.assignMapLeader("main", "char_a");
        assertEquals("char_a", g.mapLeaderIdentity().orElseThrow());
        g.releaseMapLeader("interlude");
        g.releaseMapLeader("main");
        assertEquals("char_b", g.mapLeaderIdentity().orElseThrow());
        assertThrows(IllegalArgumentException.class, () -> g.assignMapLeader("bad", "player"));
        assertThrows(IllegalArgumentException.class, () -> g.assignMapLeader("bad", "char_c"));
        assertEquals("char_b", g.mapLeaderIdentity().orElseThrow());

        assertEquals(party, g.party());
        assertEquals(chars, g.characters());
        assertEquals(original.world(), g.runtime().snapshot());
        assertEquals(original.bag(), g.bag());
        assertEquals(original.silver(), g.silver());
        g.assignMapLeader("interlude", "char_d");
        g.assignMapLeader("main", "char_a");
        // Same-scope replacement is promoted to the newest position; serialize order, not a sorted map.
        g.assignMapLeader("collect", "char_b");
        assertTrue(g.canSave());
        var scoped = g.snapshot();
        assertEquals(List.of(new GameSave.LeaderScope("interlude", "char_d"),
            new GameSave.LeaderScope("main", "char_a"), new GameSave.LeaderScope("collect", "char_b")),
            scoped.leaderScopes());
        var path = directory.resolve("nested-leaders.sav");
        SaveFile.write(path, scoped);
        var bytes = java.nio.file.Files.readAllBytes(path);
        g.newGame();
        g.restore(SaveFile.read(path));
        assertEquals(scoped, g.snapshot());
        assertEquals("char_b", g.mapLeaderIdentity().orElseThrow());
        SaveFile.write(path, g.snapshot());
        assertArrayEquals(bytes, java.nio.file.Files.readAllBytes(path));
        g.releaseMapLeader("collect");
        assertEquals("char_a", g.mapLeaderIdentity().orElseThrow());
        g.releaseMapLeader("main");
        assertEquals("char_d", g.mapLeaderIdentity().orElseThrow());
        g.releaseMapLeader("interlude");
        assertEquals("char_a", g.mapLeaderIdentity().orElseThrow());
        assertEquals(original, g.snapshot());

        g.assignMapLeader("collect", "char_b");
        g.restore(original);
        assertEquals("char_a", g.mapLeaderIdentity().orElseThrow());
        assertEquals(original, g.snapshot());
        g.assignMapLeader("collect", "char_b");
        g.newGame();
        assertEquals("char_a", g.mapLeaderIdentity().orElseThrow());
        assertFalse(g.isActiveIdentity("char_b"));
        assertThrows(IllegalArgumentException.class, () -> g.assignMapLeader("collect", "char_b"));
    }

    @Test void threeMemberRecruitmentAndWholeRoundCombat() throws Exception {
        var g = throughRoadblock();
        var saved = g.snapshot();
        g.newGame();
        g.restore(saved);
        assertEquals(saved, g.snapshot());
        assertEquals(List.of(3, 2, 3), g.party().stream().map(a -> a.level()).toList());
        assertTrue(g.markers().isEmpty());
        g.newGame();
        assertEquals(1, g.party().size());
        assertEquals(1, g.characters().size());
    }
    @Test void completeStoryWithDiskSaveReloadBossDefeatAndEnding(@TempDir Path directory) throws Exception {
        var g = throughRoadblock();
        assertFalse(g.completed());
        input(g, null, false, false);
        step(g, UP);
        step(g, RIGHT);
        assertEquals("courtyard", g.runtime().map().id());
        input(g, null, false, false);
        step(g, RIGHT);
        talk(g, 4);
        assertTrue(g.runtime().progress().flag("truth_known"));
        step(g, UP);
        for (int i = 0; i < 6; i++) {
            step(g, RIGHT);
        }
        step(g, DOWN);
        assertEquals("cellar", g.runtime().map().id());
        input(g, null, false, false);
        assertFalse(g.runtime().progress().flag("ledger_known"));
        assertTrue(g.investigationMarkers().isEmpty());
        step(g, UP);
        input(g, null, true, false); // free rest before the mandatory encounter
        input(g, null, false, false);
        for (int i = 0; i < 3; i++) {
            step(g, RIGHT);
        }
        assertEquals(GameSession.Mode.BATTLE, g.mode());
        for (int i = 0; i < 8 && g.battle().result() == BattleEngine.Result.ONGOING; i++) {
            g.resolveRound(g.battle().awaitingCommands().stream()
                .map(id -> BattleEngine.Command.attack(id, "keeper")).toList());
        }
        assertEquals(BattleEngine.Result.VICTORY, g.battle().result());
        g.acknowledgeBattle();
        assertTrue(g.runtime().progress().flag("cellar_won"));
        assertEquals(List.of("ledger"), g.investigationMarkers().stream().map(GameSession.Marker::id).toList());
        input(g, null, false, false);
        step(g, RIGHT);
        talk(g, 3);
        assertTrue(g.runtime().progress().flag("ledger_known"));
        assertTrue(g.investigationMarkers().isEmpty());
        for (int i = 0; i < 3; i++) {
            step(g, RIGHT);
        }
        assertEquals("shrine", g.runtime().map().id());
        input(g, null, false, false);
        var path = directory.resolve("manual.sav");
        SaveFile.write(path, g.snapshot());
        var checkpoint = SaveFile.read(path);
        // Defeat abandons the session, but the checkpoint remains available.
        g.assignMapLeader("travel", "char_b");
        enterBoss(g);
        for (int i = 0; i < 100 && g.battle().result() == BattleEngine.Result.ONGOING; i++) {
            g.resolveRound(g.battle().awaitingCommands().stream().map(BattleEngine.Command::waitTurn).toList());
        }
        assertEquals(BattleEngine.Result.DEFEAT, g.battle().result());
        g.acknowledgeBattle();
        assertEquals(GameSession.Mode.TITLE, g.mode());
        assertTrue(g.mapLeaderIdentity().isEmpty());
        g.restore(SaveFile.read(path));
        assertEquals(checkpoint, g.snapshot());
        g.openInventory();
        g.equip("sword", "char_a");
        g.equip("coat", "char_d");
        if (g.hero().mp() < g.hero().definition().maxMp()) {
            g.useItem("tonic", "char_a");
        }
        g.closeInventory();
        g.assignMapLeader("travel", "char_b");
        enterBoss(g);
        for (int i = 0; i < 12 && g.battle().result() == BattleEngine.Result.ONGOING; i++) {
            var b = g.battle();
            var commands = new java.util.ArrayList<BattleEngine.Command>();
            for (String actor : b.awaitingCommands()) {
                var view = b.combatant(actor);
                if (actor.equals("char_b") && view.mp() >= 4 && b.combatant("char_d").hp() > 0
                    && b.combatant("char_d").hp() <= 25) {
                    commands.add(BattleEngine.Command.skill(actor, "char_d", "heal"));
                } else if (actor.equals("char_a") && view.mp() >= 5) {
                    commands.add(BattleEngine.Command.skill(actor, "wei", "wind"));
                } else if (actor.equals("char_d") && view.mp() >= 3) {
                    commands.add(BattleEngine.Command.skill(actor, "wei", "thrust"));
                } else {
                    commands.add(BattleEngine.Command.attack(actor, "wei"));
                }
            }
            g.resolveRound(commands);
        }
        assertEquals(BattleEngine.Result.VICTORY, g.battle().result());
        g.acknowledgeBattle();
        assertTrue(g.runtime().progress().flag("boss_won"));
        assertEquals("char_b", g.mapLeaderIdentity().orElseThrow());
        assertEquals(List.of("ending"), g.investigationMarkers().stream().map(GameSession.Marker::id).toList());
        assertNotNull(g.runtime().dialogue());
        input(g, null, false, true);
        input(g, null, false, false);
        assertTrue(g.canSave());
        assertEquals(List.of(new GameSave.LeaderScope("travel", "char_b")), g.snapshot().leaderScopes());
        assertTrue(g.markers().isEmpty());
        step(g, RIGHT);
        talk(g, 3);
        assertEquals(GameSession.Mode.ENDING, g.mode());
        assertEquals("char_a", g.mapLeaderIdentity().orElseThrow());
        assertTrue(g.canSave());
        assertTrue(g.completed());
        assertTrue(g.investigationMarkers().isEmpty());
        assertEquals(66, g.silver());
        assertEquals(1, g.bag().count("pill"));
        var completed = directory.resolve("completed.sav");
        SaveFile.write(completed, g.snapshot());
        g.leaveEnding();
        assertEquals(GameSession.Mode.TITLE, g.mode());
        g.restore(SaveFile.read(completed));
        assertEquals(GameSession.Mode.ENDING, g.mode());
        assertEquals(66, g.silver());
        g.leaveEnding();
        g.newGame();
        assertFalse(g.completed());
    }

    private static void enterBoss(GameSession g) {
        input(g, null, false, false);
        for (int i = 0; i < 3; i++) {
            step(g, RIGHT);
        }
        assertNotNull(g.runtime().dialogue());
        input(g, null, false, true);
        assertEquals(GameSession.Mode.BATTLE, g.mode());
        assertFalse(g.canSave());
    }

    @Test void optionalBambooQuestAndCampRecoveryPreserveMainRoute(@TempDir Path directory) throws Exception {
        var g = throughRoadblock();
        // The optional exit is at (10,2) after the roadblock at (9,5).
        input(g, null, false, false);
        step(g, RIGHT);
        for (int i = 0; i < 3; i++) {
            step(g, DOWN);
        }
        assertEquals("bamboo", g.runtime().map().id());
        assertFalse(g.runtime().progress().flag("herbalist_help"));
        assertTrue(g.markers().isEmpty());
        assertTrue(g.lootMarkers().isEmpty());
        input(g, null, false, false);
        step(g, RIGHT);
        talk(g, 2);
        assertTrue(g.runtime().progress().flag("herbalist_help"));
        step(g, UP);
        for (int i = 0; i < 3; i++) {
            step(g, RIGHT);
        }
        assertEquals(GameSession.Mode.BATTLE, g.mode());
        for (int i = 0; i < 12 && g.battle().result() == BattleEngine.Result.ONGOING; i++) {
            var target = g.battle().combatants().stream().filter(v -> v.hp() > 0
                && v.definition().side() == com.valuetodays.rpgnext.core.battle.CombatantDefinition.Side.ENEMY)
                .findFirst().orElseThrow().definition().id();
            g.resolveRound(g.battle().awaitingCommands().stream().map(id -> BattleEngine.Command.attack(id, target)).toList());
        }
        assertEquals(BattleEngine.Result.VICTORY, g.battle().result());
        g.acknowledgeBattle();
        assertTrue(g.runtime().progress().flag("herbalist_saved"));
        assertEquals(38, g.silver());
        input(g, null, false, false);
        step(g, RIGHT);
        input(g, null, true, false);
        input(g, null, false, false);
        assertEquals(1, g.bag().count("charm"));
        assertEquals(1, g.bag().count("antidote"));
        assertTrue(g.lootMarkers().isEmpty());
        input(g, null, true, false);
        input(g, null, false, false);
        assertEquals(1, g.bag().count("charm"));
        var path = directory.resolve("side.sav");
        SaveFile.write(path, g.snapshot());
        g.newGame();
        g.restore(SaveFile.read(path));
        assertTrue(g.runtime().progress().flag("herbalist_saved"));
        assertTrue(g.lootMarkers().isEmpty());
        assertEquals(1, g.bag().count("charm"));
        // Return to trail, then to courtyard recovery point.
        input(g, null, false, false);
        for (int i = 0; i < 5; i++) {
            step(g, LEFT);
        }
        step(g, DOWN);
        assertEquals("trail", g.runtime().map().id());
        input(g, null, false, false);
        step(g, UP); // (9,3)
        step(g, RIGHT); // (10,3), avoid guard at (9,4)
        for (int i = 0; i < 3; i++) {
            step(g, UP);
        }
        assertEquals("courtyard", g.runtime().map().id());
        input(g, null, false, false);
        var before = g.party();
        step(g, UP); // (2,3), facing rest at (2,4)
        input(g, null, true, false);
        input(g, null, false, false);
        assertEquals(38, g.silver());
        for (int i = 0; i < g.party().size(); i++) {
            var member = g.party().get(i);
            assertEquals(before.get(i).experience(), member.experience());
            assertEquals(member.battleEntry().definition().maxHp(), member.hp());
            assertEquals(member.battleEntry().definition().maxMp(), member.mp());
            assertTrue(member.statuses().isEmpty());
        }
        assertFalse(g.completed());
        assertFalse(g.runtime().progress().flag("truth_known"));
    }

}


