package com.valuetodays.rpgnext.core.content;

import com.valuetodays.rpgnext.core.event.RuntimeCoordinator;
import org.junit.jupiter.api.Test;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;

import static com.valuetodays.rpgnext.core.GridMovement.Direction.RIGHT;
import static org.junit.jupiter.api.Assertions.*;

class GameSessionTest {
    private static String fixtureId(int index) {
        return "char_t" + (char) ('a' + index / 26) + (char) ('a' + index % 26);
    }

    @Test void rosterCapacityIsIndependentOfTheActivePartyLimit() throws Exception {
        try (var stream = ContentLoader.class.getResourceAsStream("/content/prologue.properties")) {
            assertNotNull(stream);
            var base = ContentLoader.load(new InputStreamReader(stream, StandardCharsets.UTF_8)).battle();
            var roster = new java.util.ArrayList<BattleContent.Companion>();
            var template = base.companions().getFirst().growth();
            for (int i = 1; i < BattleContent.MAX_ROSTER; i++) {
                var growth = new com.valuetodays.rpgnext.core.character.GrowthDefinition(
                    fixtureId(i), template.name(), template.playerControlled(), template.levels());
                roster.add(new BattleContent.Companion(growth, 1, "joined_" + i));
            }
            var battle = new BattleContent(base.heroGrowth(), base.encounters(), roster);
            assertEquals(98, battle.companions().size());
            assertEquals(List.of("char_a", fixtureId(5), fixtureId(98)),
                battle.activePartyIds(java.util.Map.of("joined_98", true, "joined_5", true)));
            assertThrows(IllegalArgumentException.class, () ->
                battle.activePartyIds(java.util.Map.of("joined_5", true, "joined_6", true, "joined_98", true)));
            roster.add(new BattleContent.Companion(new com.valuetodays.rpgnext.core.character.GrowthDefinition(
                fixtureId(99), template.name(), template.playerControlled(), template.levels()), 1, "joined_99"));
            assertThrows(IllegalArgumentException.class, () -> new BattleContent(base.heroGrowth(), base.encounters(), roster));
            assertThrows(IllegalArgumentException.class, () -> new BattleContent(base.heroGrowth(), base.encounters(),
                List.of(roster.getFirst(), roster.getFirst())));
        }
    }

    @Test void menuPauseResumeAndNewGameUseFreshSessionState() throws Exception {
        try (var stream = ContentLoader.class.getResourceAsStream("/content/prologue.properties")) {
            assertNotNull(stream);
            var game = new GameSession(ContentLoader.load(new InputStreamReader(stream, StandardCharsets.UTF_8)));
            assertEquals(GameSession.Mode.TITLE, game.mode());
            assertNull(game.runtime());
            game.update(5, RuntimeCoordinator.Input.NONE);
            game.newGame();
            var r = game.runtime();
            assertEquals(GameSession.Mode.EXPLORING, game.mode());
            game.update(.2, new RuntimeCoordinator.Input(RIGHT, null, false, false, List.of()));
            game.update(0, new RuntimeCoordinator.Input(null, null, true, false, List.of()));
            assertNotNull(r.dialogue());
            var first = r.dialogue();
            game.pause();
            game.update(60, new RuntimeCoordinator.Input(null, null, false, true, List.of()));
            assertEquals(first, r.dialogue());
            game.resume();
            game.update(0, new RuntimeCoordinator.Input(null, null, false, true, List.of()));
            assertNotEquals(first, r.dialogue());
            game.newGame();
            assertNotSame(r, game.runtime());
            assertNull(game.runtime().dialogue());
            assertTrue(game.runtime().progress().flags().isEmpty());
        }
    }
}
