package com.valuetodays.rpgnext.core.content;

import com.valuetodays.rpgnext.core.TilePosition;
import com.valuetodays.rpgnext.core.event.RuntimeCoordinator;
import com.valuetodays.rpgnext.core.event.GameProgress.EventKey;
import org.junit.jupiter.api.Test;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static com.valuetodays.rpgnext.core.GridMovement.Direction.*;
import static com.valuetodays.rpgnext.core.battle.BattleEngine.*;
import static org.junit.jupiter.api.Assertions.*;

class BattleEscapeScenarioTest {
    private static String source() throws Exception {
        try (var stream = ContentLoader.class.getResourceAsStream("/content/prologue.properties")) {
            assertNotNull(stream);
            return new String(stream.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    private static String enabled(String source) {
        return source.replace("encounter.ambush.silver=12", "encounter.ambush.silver=12\nencounter.ambush.escapeChance=100");
    }

    @Test void escapePreservesResourcesAndEventCanRetriggerOnlyAfterNewEnter() throws Exception {
        var content = ContentLoader.load(new StringReader(enabled(source())));
        var game = new GameSession(content, n -> 0);
        game.newGame();
        var initial = game.snapshot();
        var world = new RuntimeCoordinator(content.catalog(), "trail").snapshot();
        var positions = new HashMap<>(world.positions());
        positions.put("player", new TilePosition(4, 3));
        var prepared = new RuntimeCoordinator.Snapshot("trail", positions, world.facing(),
            Map.of("prologue_complete", true), Set.of(), Set.of());
        var savedHero = initial.characters().get("char_a");
        var damaged = new GameSave.Person(savedHero.experience(), savedHero.permanent(), 20,
            savedHero.mp(), Set.of(Status.POISON), savedHero.equipment());
        game.restore(new GameSave(prepared, Map.of("char_a", damaged), initial.bag(), initial.silver()));
        game.assignMapLeader("travel", "char_a");
        game.update(0, RuntimeCoordinator.Input.NONE);
        game.update(.25, new RuntimeCoordinator.Input(RIGHT, null, false, false, List.of()));
        assertEquals(GameSession.Mode.BATTLE, game.mode());
        assertTrue(game.battle().escapeAllowed());
        var mapLoad = game.runtime().mapLoadId();
        var key = new EventKey("trail", "ambush");
        game.resolveRound(List.of(Command.item("char_a", "char_a", "herb")));
        game.resolveRound(List.of(Command.skill("char_a", "bandit", "slash")));
        assertEquals(Result.ONGOING, game.battle().result());
        var escaped = game.resolveRound(List.of(Command.escape("char_a")));
        assertEquals(Result.ESCAPED, escaped.result());
        assertNull(game.reward());
        var finalView = game.battle().combatant("char_a");
        assertEquals(initial.bag().count("herb") - 1, game.bag().count("herb"));
        assertEquals(savedHero.mp() - 3, finalView.mp());
        game.acknowledgeBattle();
        assertEquals(GameSession.Mode.EXPLORING, game.mode());
        assertEquals(mapLoad, game.runtime().mapLoadId());
        assertEquals(new TilePosition(5, 3), game.runtime().movement().position("player"));
        assertEquals(finalView.hp(), game.heroState().hp());
        assertEquals(finalView.mp(), game.heroState().mp());
        assertEquals(Set.of(Status.POISON), game.heroState().statuses());
        assertEquals(savedHero.experience(), game.experience());
        assertEquals(initial.silver(), game.silver());
        assertFalse(game.runtime().progress().flag("ambush_won"));
        assertFalse(game.runtime().progress().completedOnce().contains(key));
        assertNull(game.runtime().battleRequest());
        assertNull(game.runtime().activeEvent());
        assertEquals("char_a", game.mapLeaderIdentity().orElseThrow());
        assertTrue(game.canSave());
        assertEquals(List.of(new GameSave.LeaderScope("travel", "char_a")), game.snapshot().leaderScopes());
        game.releaseMapLeader("travel");
        assertTrue(game.canSave());
        var after = game.snapshot();
        game.restore(after);
        assertEquals(after, game.snapshot());
        game.update(0, RuntimeCoordinator.Input.NONE);
        game.update(1, RuntimeCoordinator.Input.NONE);
        assertEquals(GameSession.Mode.EXPLORING, game.mode());
        game.update(.25, new RuntimeCoordinator.Input(LEFT, null, false, false, List.of()));
        assertEquals(new TilePosition(4, 3), game.runtime().movement().position("player"));
        game.update(.25, new RuntimeCoordinator.Input(RIGHT, null, false, false, List.of()));
        assertEquals(GameSession.Mode.BATTLE, game.mode());
        assertEquals(23, game.battle().combatant("bandit").hp());
        assertEquals(after.bag(), game.bag());
    }

    @Test void escapeConfigurationDefaultsClosedAndRejectsInvalidChanceOrPriorActions() throws Exception {
        String source = source();
        var ordinary = ContentLoader.load(new StringReader(source));
        assertEquals(0, ordinary.battle().encounter("chapter_hired").escapeChance());
        assertEquals(0, ordinary.battle().encounter("ambush").escapeChance());
        assertThrows(IllegalArgumentException.class, () -> ContentLoader.load(new StringReader(
            enabled(source).replace("escapeChance=100", "escapeChance=101"))));
        String unsafe = enabled(source).replace("map.trail.event.ambush.actions=2", "map.trail.event.ambush.actions=3")
            .replace("map.trail.event.ambush.action.1.type=BATTLE", "map.trail.event.ambush.action.1.type=WAIT\nmap.trail.event.ambush.action.1.seconds=0\nmap.trail.event.ambush.action.2.type=BATTLE")
            .replace("map.trail.event.ambush.action.1.encounter=ambush", "map.trail.event.ambush.action.2.encounter=ambush")
            .replace("map.trail.event.ambush.action.2.type=SET_FLAG", "map.trail.event.ambush.action.3.type=SET_FLAG")
            .replace("map.trail.event.ambush.action.2.flag=ambush_won", "map.trail.event.ambush.action.3.flag=ambush_won")
            .replace("map.trail.event.ambush.action.2.value=true", "map.trail.event.ambush.action.3.value=true");
        assertThrows(IllegalArgumentException.class, () -> ContentLoader.load(new StringReader(unsafe)));
    }
}

