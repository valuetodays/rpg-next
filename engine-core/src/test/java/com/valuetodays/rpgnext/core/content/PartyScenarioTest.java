package com.valuetodays.rpgnext.core.content;

import com.valuetodays.rpgnext.core.GridMovement.Direction;
import com.valuetodays.rpgnext.core.battle.BattleEngine;
import com.valuetodays.rpgnext.core.event.RuntimeCoordinator;
import org.junit.jupiter.api.Test;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;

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

    @Test void threeMemberRecruitmentAndWholeRoundCombat() throws Exception {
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
        g.resolveRound(List.of(BattleEngine.Command.skill("player", "bandit", "slash")));
        g.resolveRound(List.of(BattleEngine.Command.attack("player", "bandit")));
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
        assertEquals(List.of("player", "healer", "guard"), g.party().stream().map(a -> a.growth().id()).toList());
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
        g.resolveRound(List.of(BattleEngine.Command.skill("healer", "player", "heal"),
            BattleEngine.Command.skill("player", "pursuer1", "wind"),
            BattleEngine.Command.attack("guard", "pursuer1")));
        assertEquals(14, g.battle().combatant("healer").mp());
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
}
