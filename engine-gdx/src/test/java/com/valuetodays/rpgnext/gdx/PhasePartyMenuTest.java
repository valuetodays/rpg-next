package com.valuetodays.rpgnext.gdx;

import com.valuetodays.rpgnext.core.battle.BattleEngine;
import com.valuetodays.rpgnext.core.battle.BattleEngine.Command;
import com.valuetodays.rpgnext.core.content.BattleCommandSelection;
import com.valuetodays.rpgnext.core.content.GameSession;
import com.valuetodays.rpgnext.gdx.ChapterOnePlaythroughTest.Playthrough;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;

class PhasePartyMenuTest {
    @TempDir Path root;

    private Playthrough start(int speed) throws Exception {
        var pack = StoryVerificationTest.phasePack(root.resolve("party"));
        var chapter = pack.resolve("content/chapter-01-map-content.properties");
        Files.writeString(chapter, Files.readString(chapter)
            .replace("kite_tree.action.14.encounter=kite_robbery", "kite_tree.action.14.encounter=ambush"));
        var rules = pack.resolve("content/encounters.json");
        Files.writeString(rules, Files.readString(rules).replaceFirst("\"speed\": 6", "\"speed\": 16"));
        var growth = pack.resolve("content/growth.json");
        String data = Files.readString(growth);
        int ally = data.indexOf("\"id\": \"char_b\"");
        assertTrue(ally >= 0);
        String key = "\"speed\": 12";
        int at = data.indexOf(key, ally);
        assertTrue(at > ally && at < data.indexOf("\"learn\"", ally));
        Files.writeString(growth, data.substring(0, at) + "\"speed\": " + speed + data.substring(at + key.length()));
        var p = new Playthrough(StoryContentBundle.load(pack));
        p.openInvestigation();
        p.door("exit_to_m01", "M01", "from_pharmacy");
        p.talkActor("kite_child", "kite_child_request");
        p.door("east_exit", "M04", "player");
        p.interactRegion("kite_tree");
        p.expectEvent("kite_tree");
        p.drain();
        assertEquals("ambush", p.game.runtime().battleRequest().encounterId());
        assertEquals(List.of("char_a", "char_b"), p.game.battle().awaitingCommands());
        assertEquals(10, p.game.battle().combatant("char_a").definition().speed());
        assertEquals(speed, p.game.battle().combatant("char_b").definition().speed());
        assertEquals(1, p.game.bag().count("tonic"));
        return p;
    }

    private void choose(BattleCommandSelection menu, Command command) {
        assertEquals(BattleCommandSelection.Stage.CATEGORY, menu.stage());
        assertEquals(command.actorId(), menu.actorId());
        assertTrue(menu.options().stream().anyMatch(o -> o.command().equals(command)));
        menu.menuMove(command.kind() == BattleEngine.Kind.ITEM ? 2 : 1);
        assertTrue(menu.menuChoose());
        String id = command.itemId() == null ? command.skillId() : command.itemId();
        var ids = menu.menuEntries().stream().map(BattleCommandSelection.MenuEntry::abilityId).toList();
        assertTrue(ids.contains(id));
        menu.menuMove(ids.indexOf(id));
        assertTrue(menu.menuChoose());
        for (int i = 0; i < menu.menuEntries().size() && !command.targetId().equals(menu.highlightedTargetId()); i++) {
            menu.menuMove(1);
        }
        assertEquals(command.targetId(), menu.highlightedTargetId());
        assertTrue(menu.menuChoose());
        assertEquals(command, menu.chosen().getLast());
    }

    private void boundary(GameSession game, String phase, int round, Command support, boolean acted) {
        var menu = game.selection();
        choose(menu, Command.skill("char_a", "bandit", "slash"));
        choose(menu, support);
        assertTrue(menu.ready());
        var result = game.resolveRound(menu.commands());
        assertEquals(acted, result.actions().stream().anyMatch(a -> a.actorId().equals("char_b")));
        var token = game.battle().pendingTransition();
        assertEquals(new BattleEngine.Transition(phase, round), token);
        assertTrue(game.battle().awaitingCommands().isEmpty());
        assertTrue(game.selection().menuEntries().isEmpty());
        assertFalse(game.canSave());
        assertThrows(IllegalStateException.class, () -> game.resolveRound(menu.commands()));
        game.confirmBattlePhase(token);
        assertNotSame(menu, game.selection());
        assertTrue(game.selection().chosen().isEmpty());
        assertEquals("char_a", game.selection().actorId());
        assertEquals(0, game.selection().menuCursor());
        assertEquals(List.of("char_a", "char_b"), game.battle().awaitingCommands());
        assertThrows(IllegalStateException.class, () -> game.confirmBattlePhase(token));
    }

    private void verify(int speed, boolean acted) throws Exception {
        var p = start(speed);
        var game = p.game;
        var battle = game.battle();
        boundary(game, "reinforce", 1, Command.item("char_b", "char_a", "herb"), acted);
        int herbs = acted ? 1 : 2;
        assertEquals(herbs, game.bag().count("herb"));
        assertEquals(acted ? 48 : 43, battle.combatant("char_a").hp());
        assertEquals(9, battle.combatant("char_a").mp());
        boundary(game, "final_form", 2, Command.skill("char_b", "char_a", "heal"), acted);
        assertEquals(acted ? 15 : 18, battle.combatant("char_b").mp());
        assertEquals(7, battle.combatant("char_a").mp());
        var menu = game.selection();
        assertTrue(menu.options().stream().noneMatch(o -> "bandit".equals(o.command().targetId())
            || "zz_guard".equals(o.command().targetId())));
        choose(menu, Command.skill("char_a", "last", "slash"));
        choose(menu, Command.item("char_b", "char_a", "tonic"));
        assertEquals(BattleEngine.Result.VICTORY, game.resolveRound(menu.commands()).result());
        assertEquals(acted ? 9 : 4, battle.combatant("char_a").mp());
        assertEquals(acted ? 0 : 1, game.bag().count("tonic"));
        assertFalse(game.runtime().progress().flag("paper_kite_taken"));
        game.acknowledgeBattle();
        assertThrows(IllegalStateException.class, game::acknowledgeBattle);
        p.drain();
        p.roundTrip(root.resolve("settled.sav"));
        p.flag("paper_kite_taken");
        assertEquals(herbs + 1, p.game.bag().count("herb"));
        assertEquals(acted ? 0 : 1, p.game.bag().count("tonic"));
        assertEquals(12, p.game.silver());
        for (String id : List.of("char_a", "char_b")) {
            assertEquals(20, p.game.characterByIdentity(id).orElseThrow().experience());
        }
        System.out.println("F23_PARTY speed=" + speed + " support=" + acted + " herbs=" + p.game.bag().count("herb")
            + " tonic=" + p.game.bag().count("tonic") + " silver=" + p.game.silver());
    }

    @Test
    void slowerSupportLosesAllThreeQueuedActions() throws Exception {
        verify(9, false);
    }

    @Test
    void tiedSpeedUsesActorIdAndCancelsSupport() throws Exception {
        verify(10, false);
    }

    @Test
    void fasterSupportPaysEachCostExactlyOnce() throws Exception {
        verify(12, true);
    }

    @Test
    void lastSharedDoseIsReservedUntilUndoAndDoubleBookingRejectsWholeRound() throws Exception {
        var game = start(9).game;
        var menu = game.selection();
        var first = Command.item("char_a", "char_a", "tonic");
        var second = Command.item("char_b", "char_a", "tonic");
        choose(menu, first);
        assertFalse(menu.options().stream().anyMatch(o -> "tonic".equals(o.command().itemId())));
        var before = game.battle().combatants();
        assertThrows(IllegalArgumentException.class, () -> game.resolveRound(List.of(first, second)));
        assertEquals(0, game.battle().round());
        assertEquals(before, game.battle().combatants());
        assertSame(menu, game.selection());
        menu.menuBack();
        assertTrue(menu.chosen().isEmpty());
        choose(menu, Command.skill("char_a", "bandit", "slash"));
        choose(menu, second);
        assertEquals(1, game.bag().count("tonic"));
        assertEquals(2, menu.commands().size());
    }
}
