package com.valuetodays.rpgnext.core.content;

import com.valuetodays.rpgnext.core.TilePosition;
import com.valuetodays.rpgnext.core.character.CharacterState;
import com.valuetodays.rpgnext.core.event.EventDefinition.StartBattle;
import com.valuetodays.rpgnext.core.event.EventDefinition;
import com.valuetodays.rpgnext.core.event.EventCatalog;
import com.valuetodays.rpgnext.core.event.EventMap;
import com.valuetodays.rpgnext.core.event.GameProgress.EventKey;
import com.valuetodays.rpgnext.core.event.RuntimeCoordinator;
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

class RestrictedBattleScenarioTest {
    private static final String KEY = "map.trail.event.ambush.action.1.encounter=ambush";
    private static final EventKey AMBUSH = new EventKey("trail", "ambush");

    private static String source() throws Exception {
        try (var stream = ContentLoader.class.getResourceAsStream("/content/prologue.properties")) {
            assertNotNull(stream);
            return new String(stream.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    private static String restricted(String source, String ids) {
        assertTrue(source.contains(KEY));
        return source.replace(KEY, KEY + "\nmap.trail.event.ambush.action.1.excluded=" + ids);
    }

    private static GameSession prepared(String source, boolean joined, boolean heroDown) throws Exception {
        var content = ContentLoader.load(new StringReader(source));
        var game = new GameSession(content, n -> 0);
        game.newGame();
        var initial = game.snapshot();
        var world = new RuntimeCoordinator(content.catalog(), "trail").snapshot();
        var positions = new HashMap<>(world.positions());
        positions.put("player", new TilePosition(4, 3));
        var flags = new HashMap<String, Boolean>();
        flags.put("prologue_complete", true);
        if (joined) {
            flags.put("healer_joined", true);
        }
        var roster = new HashMap<>(initial.characters());
        var hero = roster.get("char_a");
        if (heroDown) {
            roster.put("char_a", new GameSave.Person(hero.experience(), hero.permanent(), 0,
                hero.mp(), hero.statuses(), hero.equipment()));
        }
        // Always known in the permanent roster, but not necessarily in the active party.
        var companion = CharacterState.start(content.battle().companions().getFirst().growth(), 1);
        var person = GameSave.Person.of(companion);
        roster.put("char_b", new GameSave.Person(person.experience(), person.permanent(), 17,
            9, Set.of(Status.POISON), person.equipment()));
        var snapshot = new RuntimeCoordinator.Snapshot("trail", positions, world.facing(),
            flags, Set.of(), Set.of());
        game.restore(new GameSave(snapshot, roster, initial.bag(), initial.silver()));
        game.update(0, RuntimeCoordinator.Input.NONE);
        return game;
    }

    private static void step(GameSession game, com.valuetodays.rpgnext.core.GridMovement.Direction direction) {
        game.update(.25, new RuntimeCoordinator.Input(direction, null, false, false, List.of()));
    }

    @Test void excludedCompanionStaysInPartyAndUnchangedThroughVictoryAndNextBattle() throws Exception {
        String fixture = restricted(source(), "char_b").replace(
            "FLAG_TRUE:healer_joined;FLAG_TRUE:guard_joined;REGION:roadblock",
            "FLAG_TRUE:healer_joined;REGION:roadblock");
        var game = prepared(fixture, true, false);
        var before = game.snapshot();
        var companion = before.characters().get("char_b");
        step(game, RIGHT);
        assertEquals(GameSession.Mode.BATTLE, game.mode());
        assertEquals(List.of("char_a", "char_b"), game.party().stream().map(m -> m.growth().id()).toList());
        assertEquals(List.of("char_a"), game.battle().awaitingCommands());
        assertThrows(IllegalArgumentException.class, () -> game.battle().combatant("char_b"));
        assertThrows(IllegalArgumentException.class, () -> game.resolveRound(
            List.of(Command.item("char_a", "char_b", "herb"))));
        assertEquals(0, game.battle().round());
        assertFalse(game.canSave());
        game.resolveRound(List.of(Command.skill("char_a", "bandit", "slash")));
        game.resolveRound(List.of(Command.attack("char_a", "bandit")));
        assertEquals(Result.VICTORY, game.battle().result());
        game.acknowledgeBattle();
        assertEquals(GameSession.Mode.EXPLORING, game.mode());
        assertEquals(20, game.experience());
        assertEquals(before.silver() + 12, game.silver());
        assertEquals(before.bag().count("herb") + 1, game.bag().count("herb"));
        assertTrue(game.runtime().progress().completedOnce().contains(AMBUSH));
        assertThrows(IllegalStateException.class, game::acknowledgeBattle);
        var saved = game.snapshot();
        assertEquals(companion, saved.characters().get("char_b"));
        game.restore(saved);
        assertEquals(saved, game.snapshot());

        // Move the fixture's stable save to the approach of another ordinary encounter.
        var w = saved.world();
        var positions = new HashMap<>(w.positions());
        positions.put("player", new TilePosition(8, 5));
        game.restore(new GameSave(new RuntimeCoordinator.Snapshot(w.mapId(), positions, w.facing(),
            w.flags(), w.completedOnce(), w.completedPerLoad()), saved.characters(), saved.bag(), saved.silver()));
        game.update(0, RuntimeCoordinator.Input.NONE);
        step(game, RIGHT);
        assertEquals(GameSession.Mode.BATTLE, game.mode());
        assertEquals(Set.of("char_a", "char_b"), Set.copyOf(game.battle().awaitingCommands()));
        assertEquals(companion.hp(), game.battle().combatant("char_b").hp());
        assertEquals(companion.mp(), game.battle().combatant("char_b").mp());
        assertEquals(companion.statuses(), game.battle().combatant("char_b").statuses());
    }

    @Test void escapeDoesNotMutateExcludedMemberOrConsumeEncounter() throws Exception {
        var game = prepared(restricted(source(), "char_b").replace("encounter.ambush.silver=12",
            "encounter.ambush.silver=12\nencounter.ambush.escapeChance=100"), true, false);
        var before = game.snapshot();
        step(game, RIGHT);
        assertEquals(GameSession.Mode.BATTLE, game.mode());
        assertEquals(Result.ESCAPED, game.resolveRound(List.of(Command.escape("char_a"))).result());
        assertNull(game.reward());
        game.acknowledgeBattle();
        assertEquals(GameSession.Mode.EXPLORING, game.mode());
        assertEquals(before.characters().get("char_b"), game.snapshot().characters().get("char_b"));
        assertEquals(before.silver(), game.silver());
        assertEquals(before.bag(), game.bag());
        assertFalse(game.runtime().progress().completedOnce().contains(AMBUSH));
        assertFalse(game.runtime().progress().flag("ambush_won"));
        game.update(0, RuntimeCoordinator.Input.NONE);
        step(game, LEFT);
        step(game, RIGHT);
        assertEquals(GameSession.Mode.BATTLE, game.mode());
        assertEquals(List.of("char_a"), game.battle().awaitingCommands());
    }

    @Test void missingActiveCompanionOrNoLivingParticipantRejectsWithoutConsumingEvent() throws Exception {
        var fixture = restricted(source(), "char_b");
        for (var game : List.of(prepared(fixture, false, false), prepared(fixture, true, true))) {
            var before = game.snapshot();
            step(game, RIGHT);
            assertEquals(GameSession.Mode.EXPLORING, game.mode());
            assertNull(game.battle());
            assertNull(game.runtime().battleRequest());
            assertNull(game.runtime().activeEvent());
            assertFalse(game.runtime().locked("player"));
            assertFalse(game.runtime().progress().completedOnce().contains(AMBUSH));
            assertFalse(game.runtime().progress().flag("ambush_won"));
            assertEquals(before.characters(), game.snapshot().characters());
            assertEquals(before.silver(), game.silver());
            assertEquals(before.bag(), game.bag());
            assertEquals("无法开始战斗：参战队员不符合要求", game.notice());
        }
    }

    @Test void defeatUsesOnlyLivingParticipantsAndRetainsOriginalDefeatSemantics() throws Exception {
        var game = prepared(restricted(source(), "char_b"), true, false);
        step(game, RIGHT);
        var runtime = game.runtime();
        for (int i = 0; i < 30 && game.battle().result() == Result.ONGOING; i++) {
            game.resolveRound(List.of(Command.waitTurn("char_a")));
        }
        assertEquals(Result.DEFEAT, game.battle().result());
        game.acknowledgeBattle();
        assertEquals(GameSession.Mode.TITLE, game.mode());
        assertFalse(runtime.progress().flag("ambush_won"));
        game.newGame();
        assertEquals(List.of("char_a"), game.party().stream().map(m -> m.growth().id()).toList());
    }

    @Test void regionInteractionRequiresFirstBattleAndKeepsEscapableEnterGuard() throws Exception {
        var original = restricted(source(), "char_b");
        var content = ContentLoader.load(new StringReader(original));
        var map = content.catalog().map("trail");
        var event = map.events().stream().filter(e -> e.id().equals("ambush")).findFirst().orElseThrow();
        var region = new EventDefinition.RegionInteraction("ambush");
        var enter = new EventDefinition.PositionTrigger(EventDefinition.Transition.ENTER, "ambush");
        assertDoesNotThrow(() -> validateRestrictedEvent(content, event, List.of(region), event.actions()));
        // The legacy base scenario still requires guarded, walkable ENTER; only the chapter
        // resource validator supports interaction encounters (exercised by the real debug bundle).
        assertThrows(IllegalArgumentException.class, () -> ContentLoader.load(new StringReader(
            original.replace("triggers=ENTER:ambush", "triggers=REGION:ambush"))));
        var escapable = ContentLoader.load(new StringReader(original.replace("encounter.ambush.silver=12",
            "encounter.ambush.silver=12\nencounter.ambush.escapeChance=100")));
        assertThrows(IllegalArgumentException.class, () ->
            validateRestrictedEvent(escapable, event, List.of(region), event.actions()));
        assertThrows(IllegalArgumentException.class, () -> validateRestrictedEvent(content, event,
            List.of(new EventDefinition.PositionTrigger(EventDefinition.Transition.LEAVE, "ambush")), event.actions()));
        assertThrows(IllegalArgumentException.class, () ->
            validateRestrictedEvent(content, event, List.of(enter, region), event.actions()));
        assertThrows(IllegalArgumentException.class, () ->
            validateRestrictedEvent(content, event, List.of(region), event.actions().reversed()));
    }

    private static void validateRestrictedEvent(ContentPack content, EventDefinition event,
                                                List<EventDefinition.Trigger> triggers,
                                                List<EventDefinition.Action> actions) {
        var map = content.catalog().map("trail");
        var candidate = new EventDefinition(event.id(), triggers, event.conditions(), actions,
            event.eligibility(), event.repeat(), event.priority(), event.lockScope());
        var fixture = new EventMap(map.id(), map.collision(), map.defaultSpawn(),
            Map.of(), map.regions(), List.of(candidate));
        ContentPack.validateResourceReferences(new EventCatalog(Map.of(fixture.id(), fixture)),
            content.battle(), content.inventory());
    }

    @Test void configurationDefaultsUnrestrictedAndRejectsUnknownHeroDuplicateAndEmptyIds() throws Exception {
        assertEquals(List.of(), new StartBattle("ambush").excluded());
        assertThrows(IllegalArgumentException.class, () -> new StartBattle("ambush", List.of("char_b", "char_b")));
        var original = source();
        for (String value : List.of("unknown", "char_a", "char_b,char_b", "", "char_b,")) {
            assertThrows(IllegalArgumentException.class,
                () -> ContentLoader.load(new StringReader(restricted(original, value))), value);
        }
        assertDoesNotThrow(() -> ContentLoader.load(new StringReader(restricted(original, "char_b,char_d"))));
    }
}
