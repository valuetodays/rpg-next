package com.valuetodays.rpgnext.gdx;

import com.valuetodays.rpgnext.core.content.GameSave;
import com.valuetodays.rpgnext.core.content.GameSession;
import com.valuetodays.rpgnext.core.content.ResourceFeedback;
import com.valuetodays.rpgnext.core.event.EventScheduler;
import com.valuetodays.rpgnext.core.event.GameProgress.EventKey;
import com.valuetodays.rpgnext.gdx.ChapterOnePlaythroughTest.Playthrough;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;

class KiteRewardRetryTest {
    private static final EventKey RETURN = new EventKey("M01", "kite_child_return");
    @TempDir Path root;

    @Test
    void exactRoomAcceptsAllFiveImmediately() throws Exception {
        var p = ready(StoryContentBundle.load((Path) null), 5);
        claim(p, "aunt");
    }

    @Test
    void oneShortKeepsKiteAcrossReloadAndPurchase() throws Exception {
        retry(StoryContentBundle.load((Path) null), "aunt", 4);
    }

    @Test
    void integratedChildCanLeadAgainAfterFullWalletAndReload() throws Exception {
        retry(IntegratedPlaytestTest.assembled(root.resolve("trial")), "kite_child", 0);
    }

    private Playthrough ready(StoryContentBundle bundle, int room) throws Exception {
        var p = new Playthrough(bundle);
        p.openInvestigation();
        p.door("exit_to_m01", "M01", "from_pharmacy");
        p.talkActor("kite_child", "kite_child_request");
        p.door("east_exit", "M04", "player");
        p.retrieveKite();
        p.door("west_exit", "M01", "from_m04");
        var save = p.game.snapshot();
        p.game.restore(new GameSave(save.world(), save.characters(), save.bag(),
            GameSession.SILVER_LIMIT - room, save.leaderScopes()));
        p.speed();
        p.roundTrip(root.resolve("ready.sav"));
        pending(p);
        return p;
    }

    private void pending(Playthrough p) {
        p.flag("paper_kite_taken");
        assertFalse(p.game.runtime().progress().flag("paper_kite_returned"));
        assertFalse(p.game.runtime().progress().completedOnce().contains(RETURN));
        assertTrue(p.game.storyItems().stream().anyMatch(item -> item.id().equals("paper_kite")));
        assertTrue(p.game.taskMarkers().stream().anyMatch(m -> m.eventId().equals("kite_child_return")));
        assertTrue(p.game.canSave());
    }

    private void retry(StoryContentBundle bundle, String actor, int room) throws Exception {
        var p = ready(bundle, room);
        var before = p.game.snapshot();
        for (int attempt = 0; attempt < 2; attempt++) {
            p.talkActor(actor, "kite_child_return");
            assertEquals("银两超限，无法领取", p.game.notice());
            assertTrue(p.game.runtime().history().stream().anyMatch(t -> t.eventId().equals("kite_child_return")
                && t.state() == EventScheduler.State.FAILED));
            assertTrue(p.game.drainResourceFeedback().isEmpty());
            pending(p);
            p.roundTrip(root.resolve("rejected-" + attempt + ".sav"));
            pending(p);
            var after = p.game.snapshot();
            assertEquals(before.silver(), after.silver());
            assertEquals(before.bag(), after.bag());
            assertEquals(before.characters(), after.characters());
            assertEquals(before.world().flags(), after.world().flags());
            assertEquals(before.world().completedOnce(), after.world().completedOnce());
        }

        p.door("pharmacy_door", "M03", "player");
        p.interactRegion("pharmacy_shop");
        assertEquals(GameSession.Mode.SHOP, p.game.mode());
        int count = p.game.bag().count("herb");
        long cost = 2L * p.game.shop().prices().get("herb").buy();
        assertTrue(cost + room >= 5);
        p.game.trade("herb", true, 2);
        assertEquals(List.of(ResourceFeedback.money(-cost)), p.game.drainResourceFeedback());
        p.game.closeShop();
        p.door("exit_to_m01", "M01", "from_pharmacy");
        p.roundTrip(root.resolve("spent.sav"));
        pending(p);
        assertEquals(count + 2, p.game.bag().count("herb"));
        assertEquals(before.silver() - cost, p.game.silver());
        claim(p, actor);
        assertEquals(count + 2, p.game.bag().count("herb"));
        System.out.println("F23_RETRY " + bundle.manifest().revision() + " rejected=2 before=" + before.silver()
            + " spent=" + cost + " final=" + p.game.silver());
    }

    private void claim(Playthrough p, String actor) throws Exception {
        long expected = p.game.silver() + 5;
        p.talkActor(actor, "kite_child_return");
        assertEquals(expected, p.game.silver());
        assertEquals(List.of(ResourceFeedback.money(5)), p.game.drainResourceFeedback());
        p.roundTrip(root.resolve("paid.sav"));
        p.flag("paper_kite_returned");
        assertTrue(p.game.runtime().progress().completedOnce().contains(RETURN));
        assertTrue(p.game.storyItems().stream().noneMatch(item -> item.id().equals("paper_kite")));
        assertFalse(p.game.taskMarkers().stream().anyMatch(m -> m.eventId().equals("kite_child_return")));
        p.talkActor("kite_child", "npc_kite_child_returned");
        p.talkActor("aunt", "aunt_kite");
        p.flag("medicine_package_available");
        p.talkActor("zhou", "zhou_medicine");
        p.talkActor("aunt", "aunt_medicine_report");
        p.flag("medicine_reported");
        assertTrue(p.game.drainResourceFeedback().isEmpty());
        p.roundTrip(root.resolve("done.sav"));
        assertEquals(expected, p.game.silver());
        p.flag("medicine_reported");
    }
}
