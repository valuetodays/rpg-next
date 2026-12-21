package com.valuetodays.rpgnext.gdx;

import com.valuetodays.rpgnext.core.battle.BattleEngine;
import com.valuetodays.rpgnext.core.content.GameSave;
import com.valuetodays.rpgnext.core.content.GameSession;
import com.valuetodays.rpgnext.core.content.SaveFile;
import com.valuetodays.rpgnext.core.content.StoryJournal.TaskState;
import com.valuetodays.rpgnext.core.event.GameProgress.EventKey;
import com.valuetodays.rpgnext.gdx.ChapterOnePlaythroughTest.Playthrough;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Set;
import static org.junit.jupiter.api.Assertions.*;

/** Separate test JVM for each phase. No production classes or resources in the driver JAR. */
public final class E05Acceptance {
    private final Path saves;
    private final Playthrough p;

    private E05Acceptance(Path home, Path saves, String revision) throws Exception {
        this.saves = saves;
        var bundle = StoryContentBundle.load(ContentInstallation.resolve(home));
        assertEquals(revision, bundle.manifest().revision());
        p = new Playthrough(bundle);
    }

    public static void main(String[] args) throws Exception {
        Path app = Path.of(args[3]).toRealPath();
        for (var type : new Class<?>[]{StoryContentBundle.class, GameSession.class}) {
            Path jar = Path.of(type.getProtectionDomain().getCodeSource().getLocation().toURI()).toRealPath();
            assertEquals(app, jar.getParent());
            System.out.println("E05_ENGINE " + jar);
        }
        var test = new E05Acceptance(app.getParent().resolve("game-content"), Path.of(args[1]), args[2]);
        switch (args[0]) {
            case "baseline" -> test.baseline();
            case "live", "upgrade" -> test.begin(args[0]);
            case "live-restart", "upgrade-restart" -> test.finish(args[0].split("-")[0]);
            case "rollback" -> test.rollback();
            default -> throw new IllegalArgumentException(args[0]);
        }
        System.out.println("E05_PASS " + args[0] + " revision=" + args[2]);
    }

    private void save(String id) throws Exception {
        var file = saves.resolve(id + ".sav");
        var state = p.game.snapshot();
        SaveFile.write(file, state);
        assertEquals(state, SaveFile.read(file));
    }

    private GameSave read(String id) throws Exception {
        return SaveFile.read(saves.resolve(id + ".sav"));
    }

    private void restore(String id) throws Exception {
        p.game.restore(read(id));
        p.speed();
    }

    private void leaveVillage() {
        p.enter("chapter_exit");
        p.expectEvent("chapter_finish");
        p.drain();
    }

    private void baseline() throws Exception {
        new ChapterOnePlaythroughTest().playToExit(p, false, false, false, false);
        assertFalse(p.game.completed());
        save("before");
        leaveVillage();
        assertEquals(GameSession.Mode.ENDING, p.game.mode());
        save("ending");
    }

    private void begin(String path) throws Exception {
        boolean live = path.equals("live");
        if (live) {
            new ChapterOnePlaythroughTest().playToExit(p, false, false, false, false);
            assertEquals(read("before"), p.game.snapshot());
            leaveVillage();
        } else {
            restore("ending");
            assertFalse(p.game.canSave());
            p.drain();
        }
        p.assertSpawn("M06", "player");
        assertFalse(p.game.completed());
        assertEquals("邀请演练伙伴。", p.game.objective());
        var old = read("ending");
        var arrived = p.game.snapshot();
        assertEquals(old.characters(), arrived.characters());
        assertEquals(old.silver(), arrived.silver());
        assertEquals(old.bag(), arrived.bag());
        assertEquals(old.world().flags(), arrived.world().flags());
        var once = new HashSet<>(old.world().completedOnce());
        once.add(new EventKey("M06", "trial_intro"));
        assertEquals(once, arrived.world().completedOnce());
        if (live) {
            save("arrival");
        } else {
            assertEquals(read("arrival"), arrived);
        }
        p.talkActor("tutor", "join");
        assertTrue(p.game.party().stream().anyMatch(c -> c.growth().id().equals("trial_ally")));
        if (live) {
            p.talkActor("clerk", "take");
            p.talkActor("clerk", "clerk_daily");
            assertEquals(1, p.game.bag().count("sample5"));
        }
        p.door("exit_to_m01", "M07", "player");
        fight(false);
        save(path);
    }

    private void fight(boolean boss) {
        String actor = boss ? "master" : "scout";
        String enemy = boss ? "trial_chief" : "trial_foe";
        long silver = p.game.silver();
        p.talkActor(actor, boss ? "chief" : "duel");
        assertEquals(GameSession.Mode.BATTLE, p.game.mode());
        assertFalse(p.game.canSave());
        var skills = new HashSet<String>();
        for (int i = 0; i < 12 && p.game.battle().result() == BattleEngine.Result.ONGOING; i++) {
            var commands = new ArrayList<BattleEngine.Command>();
            for (String id : p.game.battle().awaitingCommands()) {
                if (id.equals("trial_ally")) {
                    commands.add(BattleEngine.Command.skill(id, enemy, "trial_hit" + (boss ? 2 + i % 2 : 1)));
                } else {
                    commands.add(BattleEngine.Command.defend(id));
                }
            }
            for (var action : p.game.resolveRound(commands).actions()) {
                if (action.actorId().equals("trial_ally") && action.outcome() == BattleEngine.Outcome.SKILL) {
                    assertTrue(action.amount() > 0);
                    skills.add(action.skillId());
                }
            }
        }
        assertEquals(boss ? Set.of("trial_hit2", "trial_hit3") : Set.of("trial_hit1"), skills);
        assertEquals(BattleEngine.Result.VICTORY, p.game.battle().result());
        p.game.acknowledgeBattle();
        p.drain();
        p.flag(boss ? "trial_cleared" : "trial_won");
        assertEquals(silver + (boss ? 21 : 11), p.game.silver());
        System.out.println("E05_BATTLE " + enemy + " skills=" + skills + " silver=" + p.game.silver());
    }

    private void finish(String path) throws Exception {
        restore(path);
        assertEquals(read(path), p.game.snapshot());
        p.talkActor("scout", "scout_daily");
        p.talkActor("judge", "judge_daily");
        assertEquals(read(path).silver(), p.game.silver());
        p.door("exit_to_m01", "M08", "player");
        fight(true);
        p.talkActor("master", "master_daily");
        p.door("exit_to_m01", "M01", "from_inn");
        assertEquals("回村交谈。", p.game.objective());
        p.talkActor("net_mender", "trial_finish");
        assertEquals(GameSession.Mode.ENDING, p.game.mode());
        assertEquals(read("ending").silver() + 32, p.game.silver());
        for (int i = 1; i <= 4; i++) {
            assertEquals(1, p.game.bag().count("sample" + i));
        }
        assertEquals(path.equals("live") ? 1 : 0, p.game.bag().count("sample5"));
        assertEquals(path.equals("live") ? TaskState.COMPLETE : TaskState.ACTIVE,
            p.game.storyTasks().stream().filter(t -> t.id().equals("parcel")).findFirst().orElseThrow().state());
        save(path + "-final");
        restore(path + "-final");
        assertEquals(GameSession.Mode.ENDING, p.game.mode());
        assertEquals(read(path + "-final"), p.game.snapshot());
    }

    private void rollback() throws Exception {
        restore("before");
        assertEquals(read("before"), p.game.snapshot());
        leaveVillage();
        assertEquals(read("ending"), p.game.snapshot());
        restore("ending");
        assertEquals(GameSession.Mode.ENDING, p.game.mode());
        assertEquals(read("ending"), p.game.snapshot());
    }
}
