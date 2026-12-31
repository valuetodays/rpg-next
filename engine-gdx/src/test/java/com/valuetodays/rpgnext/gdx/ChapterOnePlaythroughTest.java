package com.valuetodays.rpgnext.gdx;

import com.valuetodays.rpgnext.core.GridMovement.Direction;
import com.valuetodays.rpgnext.core.MovementConfig;
import com.valuetodays.rpgnext.core.TilePosition;
import com.valuetodays.rpgnext.core.battle.BattleEngine;
import com.valuetodays.rpgnext.core.battle.CombatantDefinition;
import com.valuetodays.rpgnext.core.content.ChapterOneMapContent;
import com.valuetodays.rpgnext.core.content.ContentPack;
import com.valuetodays.rpgnext.core.content.GameSave;
import com.valuetodays.rpgnext.core.content.GameSession;
import com.valuetodays.rpgnext.core.content.ResourceFeedback;
import com.valuetodays.rpgnext.core.content.SaveFile;
import com.valuetodays.rpgnext.core.content.StoryJournal.TaskState;
import com.valuetodays.rpgnext.core.event.EventDefinition;
import com.valuetodays.rpgnext.core.event.EventDefinition.PositionTrigger;
import com.valuetodays.rpgnext.core.event.SceneAnimation;
import com.valuetodays.rpgnext.core.event.GameProgress.EventKey;
import com.valuetodays.rpgnext.core.event.RuntimeCoordinator;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Predicate;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;

/** Real chapter input, authored maps, scheduler, combat and on-disk saves; no seeded plot state. */
class ChapterOnePlaythroughTest {
    @TempDir Path directory;

    @Test void bothCluesAndSaveRestoreAndAllEndingGates() throws Exception {
        run(true, true, true);
    }

    @Test void dockOnly() throws Exception {
        run(true, false, false);
    }

    @Test void pharmacyOnly() throws Exception {
        run(false, true, false);
    }

    @Test void noCluesAndNoSideQuest() throws Exception {
        var p = new Playthrough();
        run(p, false, false, false);
        assertMedicineStage(p, MedicineStage.NONE);
        assertFamilyStage(p, FamilyStage.NONE);
        assertSide(p, TaskState.NOT_STARTED, "", Set.of());
        assertTrue(p.game.snapshot().leaderScopes().isEmpty());
    }

    @Test void npcDialogueRemainsAvailableAndChangesAfterStoryAndSaveRestore() throws Exception {
        var p = new Playthrough();
        p.talkActor("net_mender", "net_mender_chat");
        p.talkActor("net_mender", "npc_net_mender_default");
        p.talkActor("net_mender", "npc_net_mender_default");
        p.openInvestigation();
        p.door("exit_to_m01", "M01", "from_pharmacy");
        p.door("inn_door", "M02", "player");
        p.talkActor("xuyan", "npc_xuyan_investigation");
        p.talkActor("xuyan", "npc_xuyan_investigation");
        p.roundTrip(directory.resolve("npc-dialogue.sav"));
        p.talkActor("xuyan", "npc_xuyan_investigation");
        p.door("exit_to_m01", "M01", "from_inn");
        p.talkActor("net_mender", "npc_net_mender_default");
        p.talkActor("kite_child", "kite_child_request");
        p.talkActor("kite_child", "npc_kite_child_waiting");
        assertTrue(p.game.canSave());
    }

    @Test void innkeeperReturnsToHisPermanentHomeAndRemainsAvailableAfterDiskRestore() throws Exception {
        var p = new Playthrough();
        p.openInvestigation();
        var keeper = p.game.snapshot().world().worldNpcs().get("char_e");
        assertNotNull(keeper);
        assertEquals("M02", keeper.mapId());
        assertEquals(new TilePosition(17, 12), keeper.tile());
        // The subsequent interview includes two original innkeeper gaze cues toward the beds.
        assertEquals(Direction.LEFT, keeper.facing());
        p.roundTrip(directory.resolve("innkeeper-returned.sav"));
        assertEquals(keeper, p.game.snapshot().world().worldNpcs().get("char_e"));
        p.door("exit_to_m01", "M01", "from_pharmacy");
        p.door("inn_door", "M02", "player");
        assertEquals(new TilePosition(17, 12), p.game.runtime().movement().position("innkeeper"));
        assertEquals(keeper, p.game.snapshot().world().worldNpcs().get("char_e"));
        p.repeatDialogue("innkeeper", "npc_innkeeper_after_interview", "旧仓房");
        p.roundTrip(directory.resolve("innkeeper-revisited.sav"));
        p.repeatDialogue("innkeeper", "npc_innkeeper_after_interview", "旧仓房");
        p.flag("night_scene_done");
    }

    @Test void repeatedKitchenVisitsBeforeNightSceneDoNotUnlockOrBlockMainStory() throws Exception {
        var p = new Playthrough();
        p.door("inn_door", "M02", "player");
        for (int visit = 0; visit < 2; visit++) {
            kitchenRoundTrip(p, directory.resolve("kitchen-before-night-" + visit + ".sav"));
            assertFalse(p.game.runtime().progress().flag("night_scene_done"));
            p.talkActor("innkeeper", "night_scene_locked");
        }
        p.door("exit_to_m01", "M01", "from_inn");
        p.openInvestigation();
        p.flag("night_scene_done");
        p.flag("investigation_open");
        assertEquals("M02", p.game.snapshot().world().worldNpcs().get("char_e").mapId());
        p.roundTrip(directory.resolve("investigation-after-kitchen-visits.sav"));
    }

    private static void kitchenRoundTrip(Playthrough p, Path path) throws Exception {
        assertEquals("M02", p.map());
        var before = p.game.snapshot();
        var leader = p.game.mapLeaderIdentity();
        var items = storyItemIds(p);
        String objective = p.game.objective();
        p.door("exit_to_kitchen", "M07", "player");
        assertFalse(p.game.runtime().movement().positions().containsKey("innkeeper"));
        assertEquals(before.world().worldNpcs().get("char_e"),
            p.game.snapshot().world().worldNpcs().get("char_e"));
        assertEquals(leader, p.game.mapLeaderIdentity());
        assertEquals(before.leaderScopes(), p.game.snapshot().leaderScopes());
        p.roundTrip(path);
        p.door("exit_to_inn", "M02", "from_kitchen");
        var after = p.game.snapshot();
        assertEquals(before.world().flags(), after.world().flags());
        assertEquals(before.world().completedOnce(), after.world().completedOnce());
        assertEquals(before.world().worldNpcs().get("char_e"), after.world().worldNpcs().get("char_e"));
        assertEquals(new TilePosition(17, 12), p.game.runtime().movement().position("innkeeper"));
        assertEquals(before.characters(), after.characters());
        assertEquals(before.bag(), after.bag());
        assertEquals(before.silver(), after.silver());
        assertEquals(before.leaderScopes(), after.leaderScopes());
        assertEquals(leader, p.game.mapLeaderIdentity());
        assertEquals(items, storyItemIds(p));
        assertEquals(objective, p.game.objective());
    }

    @Test void preVisitSaveMigrationPreservesJoinedPartyWithoutReplayingVisit() throws Exception {
        var p = new Playthrough();
        p.openInvestigation();
        var save = p.game.snapshot();
        var world = save.world();
        var flags = new HashMap<>(world.flags());
        flags.remove("interview_discussed");
        flags.remove("child_revisited");
        var completed = new HashSet<>(world.completedOnce());
        completed.remove(new EventKey("M03", "next_day_visit"));
        var legacy = new RuntimeCoordinator.Snapshot(world.mapId(), world.positions(), world.facing(),
            flags, completed, world.completedPerLoad(), world.worldNpcs(), world.localRoutines());
        p.game.restore(new com.valuetodays.rpgnext.core.content.GameSave(
            legacy, save.characters(), save.bag(), save.silver()));
        p.flag("interview_discussed");
        p.flag("child_revisited");
        p.flag("investigation_open");
        assertEquals(List.of("char_a", "char_b"), p.game.party().stream().map(c -> c.growth().id()).toList());
        assertNull(p.game.runtime().activeEvent());
        assertTrue(p.game.runtime().pendingEvents().isEmpty());
        assertTrue(p.game.canSave());
        assertFalse(p.game.runtime().progress().flag("pharmacy_investigated"));
    }

    @Test void genuineDefeatAbandonsWarehouseEvent() throws Exception {
        var p = new Playthrough();
        p.openInvestigation();
        p.door("exit_to_m01", "M01", "from_pharmacy");
        p.enter("east_exit");
        p.door("warehouse_door", "M05", "player");
        p.enter("warehouse_battle");
        p.expectEvent("warehouse_battle_none");
        p.drain();
        assertEquals(GameSession.Mode.BATTLE, p.game.mode());
        var runtime = p.game.runtime();
        p.resolveFight(false);
        var input = new BattleReturnInput();
        input.acknowledge(p.game);
        assertTrue(input.filterConfirm(p.game, true));
        assertEquals(GameSession.Mode.TITLE, p.game.mode());
        assertFalse(runtime.progress().flag("warehouse_resolved"));
        assertFalse(runtime.progress().flag("story_finished"));
        assertFalse(runtime.progress().completedOnce().contains(new EventKey("M05", "warehouse_battle_none")));
    }

    @Test void warehouseDefeatReloadsCurrentDiskSaveAndCanFinishChapter() throws Exception {
        var p = new Playthrough();
        Path slot = directory.resolve("warehouse-before-defeat.sav");
        playToExit(p, false, false, true, false, ignored -> {}, trial -> assertDoesNotThrow(() -> {
            assertEquals("M05", trial.map());
            assertTrue(trial.game.canSave());
            var before = trial.game.snapshot();
            SaveFile.write(slot, before);
            byte[] saved = Files.readAllBytes(slot);
            assertEquals(before, SaveFile.read(slot));

            trial.enter("warehouse_battle");
            trial.expectEvent("warehouse_battle_none");
            trial.drain();
            assertEquals(GameSession.Mode.BATTLE, trial.game.mode());
            assertEquals("chapter_hired", trial.game.runtime().battleRequest().encounterId());
            assertFalse(trial.game.canSave());
            var defeatedRuntime = trial.game.runtime();
            trial.resolveFight(false);
            assertEquals(BattleEngine.Result.DEFEAT, trial.game.battle().result());
            assertNull(trial.game.reward());
            var input = new BattleReturnInput();
            input.acknowledge(trial.game);
            assertTrue(input.filterConfirm(trial.game, true));
            assertEquals(GameSession.Mode.TITLE, trial.game.mode());
            assertNull(trial.game.runtime());
            assertNull(trial.game.battle());
            assertFalse(defeatedRuntime.progress().flag("warehouse_resolved"));
            assertFalse(defeatedRuntime.progress().flag("story_finished"));
            assertFalse(defeatedRuntime.progress().flag("copper_token_acquired"));
            assertFalse(defeatedRuntime.progress().completedOnce()
                .contains(new EventKey("M05", "warehouse_battle_none")));
            assertArrayEquals(saved, Files.readAllBytes(slot));

            // Restore through the very same session from TITLE; no flag or resource injection.
            trial.game.restore(SaveFile.read(slot));
            assertEquals(GameSession.Mode.EXPLORING, trial.game.mode());
            assertEquals(before, trial.game.snapshot());
            assertArrayEquals(saved, Files.readAllBytes(slot));
            trial.speed();
        }));
        // Existing full route assertions cover exactly-once XP, no reward duplication on revisit,
        // handoffs and ending guards after the second real fight.
        finishChapter(p, false);
        assertTrue(p.game.completed());
        p.roundTrip(directory.resolve("warehouse-recovery-ending.sav"));
        assertEquals(GameSession.Mode.ENDING, p.game.mode());
        assertTrue(p.game.completed());
        System.out.println("F16_RECOVERY encounter=chapter_hired defeat=TITLE restore=EXPLORING retry=VICTORY ending=RESTORED");
    }

    @Test void kiteVictoryRequiresClearRenderedDialogueAndFreshConfirmationBeforeSprint() throws Exception {
        var p = new Playthrough();
        p.openInvestigation();
        p.door("exit_to_m01", "M01", "from_pharmacy");
        p.talkActor("kite_child", "kite_child_request");
        p.enter("east_exit");
        p.interactRegion("kite_tree");
        p.expectEvent("kite_tree");
        p.drain();
        assertEquals(GameSession.Mode.BATTLE, p.game.mode());
        assertEquals("kite_robbery", p.game.runtime().battleRequest().encounterId());
        long silver = p.game.silver();
        var bag = p.game.bag();
        p.resolveFight(true);

        var input = new BattleReturnInput();
        input.acknowledge(p.game);
        assertEquals(GameSession.Mode.EXPLORING, p.game.mode());
        var runtime = p.game.runtime();
        assertEquals("算你们厉害！", runtime.dialogue().text());
        var tile = runtime.movement().position("kite_thug");
        int action = runtime.activeEvent().actionIndex();
        // An edge during the fade, release during the fade, or another held key on
        // the first clear frame cannot count as a fresh confirmation.
        for (int frame = 0; frame < 4; frame++) {
            boolean confirm = input.filterConfirm(p.game, true);
            assertFalse(confirm);
            p.game.update(.1, new RuntimeCoordinator.Input(null, null, false, confirm, List.of()));
            input.rendered(p.game, frame == 3, frame != 1);
            assertEquals(action, runtime.activeEvent().actionIndex());
            assertEquals("算你们厉害！", runtime.dialogue().text());
            assertEquals(tile, runtime.movement().position("kite_thug"));
            assertNull(runtime.movement().process("kite_thug"));
            assertFalse(runtime.progress().flag("paper_kite_taken"));
            assertFalse(p.game.canSave());
        }
        assertFalse(input.filterConfirm(p.game, true));
        input.rendered(p.game, true, false);
        assertFalse(input.filterConfirm(p.game, false));
        assertTrue(input.filterConfirm(p.game, true));
        p.game.update(0, new RuntimeCoordinator.Input(null, null, false, true, List.of()));
        assertNull(runtime.dialogue());

        var evidence = new HashSet<String>();
        p.drain(scene -> {
            assertFalse(scene.progress().flag("paper_kite_taken"));
            if (scene.movement().positions().containsKey("kite_thug")) {
                var move = scene.movement().process("kite_thug");
                if (move != null) {
                    assertEquals(Playthrough.STEP / 3, move.durationSeconds(), 1e-9);
                    assertEquals(Direction.RIGHT, move.direction());
                    evidence.add("sprint");
                }
            } else {
                evidence.add("gone");
                if (scene.dialogue() != null && scene.dialogue().text().equals("跑得倒快。")) {
                    evidence.add("reply");
                }
            }
        });
        assertEquals(Set.of("sprint", "gone", "reply"), evidence);
        p.flag("paper_kite_taken");
        assertEquals(Set.of("paper_kite"), storyItemIds(p));
        assertEquals(silver, p.game.silver());
        assertEquals(bag, p.game.bag());
        assertTrue(p.game.runtime().progress().completedOnce().contains(new EventKey("M04", "kite_tree")));
        p.roundTrip(directory.resolve("battle-return-kite.sav"));
        p.interactRegion("kite_tree");
        assertNull(p.game.runtime().activeEvent());
        assertEquals(Set.of("paper_kite"), storyItemIds(p));
    }

    @Test void paperKiteAndAccessibleShopAndEquipment() throws Exception {
        var p = new Playthrough();
        p.game.openInventory();
        p.game.equip("sword", "char_a");
        p.game.closeInventory();
        assertEquals(13, p.game.hero().definition().attack());
        p.door("pharmacy_door", "M03", "player");
        p.interactRegion("pharmacy_shop");
        assertEquals(GameSession.Mode.SHOP, p.game.mode());
        assertEquals("青溪药铺", p.game.shop().name());
        p.game.trade("herb", false, 1);
        assertEquals(2, p.game.silver());
        assertEquals(1, p.game.bag().count("herb"));
        p.game.closeShop();
        p.door("exit_to_m01", "M01", "from_pharmacy");
        p.openInvestigation();
        p.door("exit_to_m01", "M01", "from_pharmacy");
        p.talkActor("kite_child", "kite_child_request");
        p.flag("paper_kite_requested");
        p.enter("east_exit");
        p.retrieveKite();
        p.flag("paper_kite_taken");
        p.enter("west_exit");
        assertTrue(p.game.storyItems().stream().anyMatch(item -> item.id().equals("paper_kite")));
        p.roundTrip(directory.resolve("kite-held.sav"));
        p.talkActor("aunt", "kite_child_return");
        assertEquals(7, p.game.silver());
        assertFalse(p.game.storyItems().stream().anyMatch(item -> item.id().equals("paper_kite")));
        p.flag("paper_kite_returned");
        p.talkActor("aunt", "aunt_kite");
        p.flag("medicine_package_available");
        assertTrue(p.game.storyItems().stream().anyMatch(item -> item.id().equals("medicine_package")));
        p.talkActor("zhou", "zhou_medicine");
        assertFalse(p.game.storyItems().stream().anyMatch(item -> item.id().equals("medicine_package")));
        p.flag("medicine_delivered");
        p.roundTrip(directory.resolve("side.sav"));
        p.flag("medicine_delivered");
        p.talkActor("zhou", "npc_zhou_medicine_received");
        p.talkActor("zhou", "npc_zhou_medicine_received");
        p.talkActor("aunt", "aunt_medicine_report");
        p.flag("medicine_reported");
        assertEquals(com.valuetodays.rpgnext.core.content.StoryJournal.TaskState.COMPLETE,
            p.game.storyTasks().stream().filter(task -> !task.main()).findFirst().orElseThrow().state());
        p.roundTrip(directory.resolve("side-complete.sav"));
        p.talkActor("aunt", "npc_aunt_medicine_sent");
        assertEquals(7, p.game.silver());
        assertFalse(p.game.runtime().progress().flag("kite_repair_paid"));
        assertTrue(p.game.canSave());
    }

    @Test void sideQuestOrderCustodyRepeatInteractionsAndEveryStableSave() throws Exception {
        var p = new Playthrough();
        assertSide(p, TaskState.NOT_STARTED, "", Set.of());
        p.repeatDialogue("kite_child", "npc_kite_child_default", "雨停");
        p.repeatDialogue("aunt", "npc_aunt_default", "屋檐");
        p.repeatDialogue("zhou", "npc_zhou_default", "修东西");
        p.roundTrip(directory.resolve("side-not-started.sav"));
        p.openInvestigation();
        p.door("exit_to_m01", "M01", "from_pharmacy");
        String mainObjective = p.game.objective();
        var bag = p.game.bag();
        long silver = p.game.silver();
        long experience = p.game.experience();

        // Reach the destination without a request. The item cannot be collected.
        p.enter("east_exit");
        p.assertSpawn("M04", "player");
        p.interactRegion("kite_tree");
        assertNull(p.game.runtime().activeEvent());
        assertSide(p, TaskState.NOT_STARTED, "", Set.of());
        p.enter("west_exit");
        p.assertSpawn("M01", "from_m04");

        p.interactActor("kite_child");
        p.expectEvent("kite_child_request");
        assertFalse(p.game.canSave());
        assertFalse(p.game.runtime().progress().flag("paper_kite_requested"));
        var requestSpeakers = new ArrayList<String>();
        p.drain(runtime -> {
            if (runtime.dialogue() != null) {
                assertFalse(runtime.dialogue().text().contains("梁平"));
                requestSpeakers.add(runtime.dialogue().speaker());
            }
        });
        assertEquals(List.of("爱玩的小孩子", "沈舟", "爱玩的小孩子", "沈舟",
            "爱玩的小孩子", "沈舟", "爱玩的小孩子"), requestSpeakers);
        sideCheckpoint(p, "requested", "到东边旧仓房外找回纸鸢。", Set.of());
        p.repeatDialogue("kite_child", "npc_kite_child_waiting", "树");
        p.repeatDialogue("aunt", "npc_aunt_default", "屋檐");
        p.repeatDialogue("zhou", "npc_zhou_default", "修东西");

        p.enter("east_exit");
        p.interactRegion("kite_tree");
        p.expectEvent("kite_tree");
        assertFalse(p.game.canSave());
        assertFalse(p.game.runtime().progress().flag("paper_kite_taken"));
        p.finishKiteEncounter();
        sideCheckpoint(p, "held-kite", "把旧纸鸢交还梁婶。", Set.of("paper_kite"));
        p.interactRegion("kite_tree");
        assertNull(p.game.runtime().activeEvent());
        assertSide(p, TaskState.ACTIVE, "把旧纸鸢交还梁婶。", Set.of("paper_kite"));
        p.enter("west_exit");
        p.enter("east_exit");
        p.interactRegion("kite_tree");
        assertNull(p.game.runtime().activeEvent(), "Map reload must not duplicate the kite");
        p.enter("west_exit");
        p.repeatDialogue("kite_child", "npc_kite_child_found", "找到了");
        p.repeatDialogue("zhou", "npc_zhou_default", "修东西");

        p.interactActor("aunt");
        p.expectEvent("kite_child_return");
        assertFalse(p.game.canSave());
        assertSide(p, TaskState.ACTIVE, "把旧纸鸢交还梁婶。", Set.of("paper_kite"));
        var mentions = new ArrayList<String>();
        p.drain(runtime -> {
            if (runtime.dialogue() != null && runtime.dialogue().text().contains("梁平")) {
                mentions.add(runtime.dialogue().speaker() + "：" + runtime.dialogue().text());
            }
        });
        assertEquals(List.of("梁婶：下次先告诉我，别独自爬树。这只纸鸢，是我儿子梁平少年时给我糊的。",
            "沈舟：梁平这些年有消息吗？"), mentions);
        assertEquals(silver + 5, p.game.silver());
        sideCheckpoint(p, "returned-kite", "听听梁婶还有什么事。", Set.of());
        assertEquals(silver + 5, p.game.silver());
        p.repeatDialogue("kite_child", "npc_kite_child_returned", "谢谢");
        p.repeatDialogue("zhou", "npc_zhou_default", "修东西");

        p.interactActor("aunt");
        p.expectEvent("aunt_kite");
        assertFalse(p.game.canSave());
        p.drain(runtime -> assertFalse(runtime.progress().flag("medicine_package_available")));
        sideCheckpoint(p, "held-medicine", "将梁婶托付的药包交给周师傅。", Set.of("medicine_package"));
        p.repeatDialogue("aunt", "npc_aunt_medicine_waiting", "药");
        p.door("inn_door", "M02", "player");
        p.roundTrip(directory.resolve("side-held-medicine-other-map.sav"));
        p.door("exit_to_m01", "M01", "from_inn");
        assertSide(p, TaskState.ACTIVE, "将梁婶托付的药包交给周师傅。", Set.of("medicine_package"));

        p.interactActor("zhou");
        p.expectEvent("zhou_medicine");
        assertFalse(p.game.canSave());
        assertSide(p, TaskState.ACTIVE, "将梁婶托付的药包交给周师傅。", Set.of("medicine_package"));
        p.drain();
        sideCheckpoint(p, "delivered", "回去告诉梁婶，周师傅已经收下药包。", Set.of());
        p.repeatDialogue("zhou", "npc_zhou_medicine_received", "收下");
        p.interactActor("aunt");
        p.expectEvent("aunt_medicine_report");
        assertFalse(p.game.canSave());
        assertFalse(p.game.runtime().progress().flag("medicine_reported"));
        p.drain();
        assertSide(p, TaskState.COMPLETE, "", Set.of());
        p.roundTrip(directory.resolve("side-complete-all-stages.sav"));
        p.repeatDialogue("aunt", "npc_aunt_medicine_sent", "收下");
        p.repeatDialogue("kite_child", "npc_kite_child_returned", "谢谢");
        assertSide(p, TaskState.COMPLETE, "", Set.of());
        assertEquals(mainObjective, p.game.objective());
        assertEquals(bag, p.game.bag());
        assertEquals(silver + 5, p.game.silver());
        assertEquals(experience, p.game.experience());
        assertFalse(p.game.runtime().progress().flag("warehouse_resolved"));
        for (var key : List.of(new EventKey("M01", "kite_child_request"),
            new EventKey("M04", "kite_tree"), new EventKey("M01", "kite_child_return"),
            new EventKey("M01", "aunt_kite"), new EventKey("M01", "zhou_medicine"),
            new EventKey("M01", "aunt_medicine_report"))) {
            assertTrue(p.game.runtime().progress().completedOnce().contains(key), key.toString());
        }
    }

    @Test void realSideQuestMoneyRewardAndOptionalRepairPayment() throws Exception {
        var p = new Playthrough();
        p.openInvestigation();
        p.door("exit_to_m01", "M01", "from_pharmacy");
        assertEquals(0, p.game.silver());
        p.game.drainResourceFeedback();
        p.talkActor("kite_child", "kite_child_request");
        p.enter("east_exit");
        p.retrieveKite();
        p.enter("west_exit");
        p.interactActor("aunt");
        p.expectEvent("kite_child_return");
        p.drain(runtime -> {
            assertEquals(0, p.game.silver());
            assertTrue(p.game.drainResourceFeedback().isEmpty());
            assertFalse(runtime.progress().flag("paper_kite_returned"));
            assertFalse(p.game.canSave());
        });
        assertEquals(5, p.game.silver());
        p.flag("paper_kite_returned");
        assertEquals(List.of(ResourceFeedback.money(5)), p.game.drainResourceFeedback());
        assertTrue(p.game.drainResourceFeedback().isEmpty());
        p.roundTrip(directory.resolve("kite-reward.sav"));
        assertTrue(p.game.drainResourceFeedback().isEmpty());
        p.talkActor("aunt", "aunt_kite");
        p.talkActor("zhou", "zhou_medicine");
        p.talkActor("aunt", "aunt_medicine_report");
        assertSide(p, TaskState.COMPLETE, "", Set.of());
        assertEquals(5, p.game.silver());
        assertEquals(TaskState.NOT_STARTED, repairTask(p).state());
        String mainObjective = p.game.objective();
        var beforePayment = p.game.snapshot();

        // Real shop purchase leaves no money; the optional service must remain retryable.
        p.door("pharmacy_door", "M03", "player");
        p.interactRegion("pharmacy_shop");
        assertEquals(GameSession.Mode.SHOP, p.game.mode());
        p.game.trade("herb", true, 1);
        assertEquals(List.of(ResourceFeedback.money(-5)), p.game.drainResourceFeedback());
        assertEquals(0, p.game.silver());
        p.game.closeShop();
        p.door("exit_to_m01", "M01", "from_pharmacy");
        p.talkActor("zhou", "kite_repair_pay");
        assertEquals("银两不足，无法支付", p.game.notice());
        assertTrue(p.game.drainResourceFeedback().isEmpty());
        assertEquals(0, p.game.silver());
        assertRepairUnpaid(p);
        assertSide(p, TaskState.COMPLETE, "", Set.of());
        p.roundTrip(directory.resolve("kite-payment-insufficient.sav"));
        assertRepairUnpaid(p);

        // Restore a real pre-payment snapshot and cancel the choice before spending.
        p.game.restore(beforePayment);
        p.speed();
        cancelRepair(p, 5);
        p.talkActor("zhou", "kite_repair_pay");
        assertEquals(3, p.game.silver());
        p.flag("kite_repair_paid");
        assertEquals(List.of(ResourceFeedback.money(-2)), p.game.drainResourceFeedback());
        assertTrue(p.game.drainResourceFeedback().isEmpty());
        assertTrue(p.game.runtime().progress().completedOnce().contains(new EventKey("M01", "kite_repair_pay")));
        assertEquals(TaskState.ACTIVE, repairTask(p).state());
        assertEquals("告诉梁婶，周师傅可以修补纸鸢。", repairTask(p).objective());
        p.roundTrip(directory.resolve("kite-repair-paid.sav"));
        assertTrue(p.game.drainResourceFeedback().isEmpty());
        p.repeatDialogue("zhou", "npc_zhou_kite_repair_paid", "料钱");
        assertEquals(3, p.game.silver());
        assertFalse(p.game.runtime().progress().flag("kite_repair_told"));
        p.talkActor("aunt", "kite_repair_tell");
        assertEquals(TaskState.COMPLETE, repairTask(p).state());
        p.roundTrip(directory.resolve("kite-repair-complete.sav"));
        p.repeatDialogue("aunt", "npc_aunt_kite_repair_arranged", "纸鸢");
        p.repeatDialogue("zhou", "npc_zhou_kite_repair_paid", "料钱");
        assertEquals(3, p.game.silver());
        assertEquals(mainObjective, p.game.objective());
        assertTrue(p.game.drainResourceFeedback().isEmpty());
        assertSide(p, TaskState.COMPLETE, "", Set.of());
    }

    private static com.valuetodays.rpgnext.core.content.StoryJournal.TaskView repairTask(Playthrough p) {
        return p.game.storyTasks().stream().filter(view -> view.id().equals("kite_repair")).findFirst().orElseThrow();
    }

    private static void cancelRepair(Playthrough p, long expectedSilver) {
        p.interactActor("zhou");
        p.expectEvent("kite_repair_pay");
        for (int i = 0; i < 8 && p.game.runtime().choicePrompt() == null; i++) {
            assertNotNull(p.game.runtime().dialogue());
            p.update(0, new RuntimeCoordinator.Input(null, null, false, true, List.of()));
        }
        assertNotNull(p.game.runtime().choicePrompt());
        assertTrue(p.game.drainResourceFeedback().isEmpty());
        assertEquals(expectedSilver, p.game.silver());
        assertFalse(p.game.canSave());
        p.update(0, new RuntimeCoordinator.Input(null, null, false, false, List.of(), true));
        assertEquals(expectedSilver, p.game.silver());
        assertTrue(p.game.drainResourceFeedback().isEmpty());
        assertRepairUnpaid(p);
    }

    private static void assertRepairUnpaid(Playthrough p) {
        assertFalse(p.game.runtime().progress().flag("kite_repair_paid"));
        assertFalse(p.game.runtime().progress().completedOnce().contains(new EventKey("M01", "kite_repair_pay")));
        assertEquals(TaskState.NOT_STARTED, repairTask(p).state());
        assertTrue(p.game.canSave());
    }

    @Test void lateSideQuestWithHeldKiteDoesNotBlockEndingOrEndingSave() throws Exception {
        var p = new Playthrough();
        run(p, false, false, false, true);
        assertSide(p, TaskState.ACTIVE, "把旧纸鸢交还梁婶。", Set.of("paper_kite"));
        p.roundTrip(directory.resolve("ending-unfinished-side.sav"));
        assertEquals(GameSession.Mode.ENDING, p.game.mode());
        assertTrue(p.game.completed());
        assertSide(p, TaskState.ACTIVE, "把旧纸鸢交还梁婶。", Set.of("paper_kite"));
    }

    private void sideCheckpoint(Playthrough p, String name, String objective, Set<String> items) throws Exception {
        assertSide(p, TaskState.ACTIVE, objective, items);
        p.roundTrip(directory.resolve("side-" + name + ".sav"));
        assertSide(p, TaskState.ACTIVE, objective, items);
    }

    private static void assertSide(Playthrough p, TaskState state, String objective, Set<String> items) {
        var task = p.game.storyTasks().stream().filter(view -> view.id().equals("kite")).findFirst().orElseThrow();
        assertFalse(task.main());
        assertEquals(state, task.state());
        assertEquals(objective, task.objective());
        var actual = p.game.storyItems().stream()
            .map(item -> item.id()).filter(id -> id.equals("paper_kite") || id.equals("medicine_package")).toList();
        assertEquals(items.size(), actual.size());
        assertEquals(items, Set.copyOf(actual));
    }

    @Test void externalContentCanCarryPresentationAcrossExistingSceneTransfer() throws Exception {
        Path source = directory.resolve("cross-map-presentation-fixture");
        StoryContentBundle.exportBundled(source);
        var manifest = StoryContentBundle.load(source).manifest();
        Path chapter = source.resolve(manifest.chapter());
        String data = Files.readString(chapter);
        String from = "map.M02.event.xuyan_interview.";
        String to = "map.M03.event.next_day_visit.";
        data = replaceFixture(data, from + "actions=41", from + "actions=43");
        data = data.replace(from + "action.41.", from + "action.43.");
        data = replaceFixture(data, to + "actions=20", to + "actions=21");
        for (int n = 20; n >= 3; n--) {
            data = data.replace(to + "action." + n + ".", to + "action." + (n + 1) + ".");
        }
        data += "\n" + from + "action.41.type=SET_ENVIRONMENT\n"
            + from + "action.41.music=SILENT\n" + from + "action.41.ambience=SILENT\n"
            + from + "action.42.type=SCREEN_CUE\n" + from + "action.42.kind=FADE_TO_BLACK\n"
            + from + "action.42.seconds=0.2\n" + from + "action.42.strength=1\n"
            + from + "action.43.carryBlackout=true\n" + from + "action.43.carryEnvironment=true\n"
            + to + "action.3.type=SCREEN_CUE\n" + to + "action.3.kind=FADE_FROM_BLACK\n"
            + to + "action.3.seconds=0.3\n" + to + "action.3.strength=1\n";
        Files.writeString(chapter, data);
        var p = new Playthrough(StoryContentBundle.load(source));
        var evidence = new HashSet<String>();
        p.openInvestigation(runtime -> {
            if (runtime.map().id().equals("M03")) {
                assertEquals("SILENT", p.game.environment().music());
                assertEquals("SILENT", p.game.environment().ambience());
                double blackout = runtime.screenView().blackout();
                if (runtime.activeEvent() == null) {
                    assertEquals(1, blackout, 1e-9);
                    assertTrue(runtime.scriptedArrival());
                    evidence.add("pending");
                } else if (blackout > 0 && blackout < 1) {
                    evidence.add("fade");
                } else if (runtime.dialogue() != null) {
                    assertEquals(0, blackout, 1e-9);
                    evidence.add("dialogue");
                }
            }
        });
        assertEquals(Set.of("pending", "fade", "dialogue"), evidence);
        assertNull(p.game.runtime().environmentCue());
        assertTrue(p.game.canSave());
        p.roundTrip(directory.resolve("cross-map.sav"));
        assertNull(p.game.runtime().environmentCue());
        assertEquals(0, p.game.runtime().screenView().blackout(), 1e-9);
        Files.writeString(chapter, data.replace("carryBlackout=true", "carryBlackout=invalid"));
        var invalid = assertThrows(java.io.IOException.class, () -> StoryContentBundle.load(source));
        assertTrue(invalid.getMessage().contains("Invalid boolean: invalid"));
    }

    @Test void externalRosterSupportsMoreThanTwoCompanionsAndRetainsDepartedState() throws Exception {
        Path source = directory.resolve("roster-fixture");
        HistoricalV19.export(source);
        var manifest = StoryContentBundle.load(source).manifest();
        Path growth = source.resolve(manifest.rules().get("growth"));
        String json = Files.readString(growth);
        var extras = new ArrayList<String>();
        for (String id : List.of("char_za", "char_zb", "char_zc", "char_zd")) {
            extras.add("""
                {"id":"%s","name":"测试伙伴 %s","controlled":true,"startLevel":2,"flag":"fixture_%s",
                 "levels":[{"xp":0,"hp":30,"mp":10,"attack":5,"defense":2,"speed":5,"learn":["thrust"]},
                           {"xp":10,"hp":40,"mp":12,"attack":7,"defense":3,"speed":6,"learn":["wind"]},
                           {"xp":30,"hp":50,"mp":15,"attack":8,"defense":4,"speed":7,"learn":[]}]}
                """.formatted(id, id, id));
        }
        int close = json.lastIndexOf(']');
        Files.writeString(growth, json.substring(0, close) + "," + String.join(",", extras) + json.substring(close));
        Path art = source.resolve(manifest.art());
        Files.writeString(art, Files.readString(art) + "\nactor.char_za=GUARD\nactor.char_zb=GUARD\nactor.char_zc=GUARD\nactor.char_zd=GUARD\n");
        Path chapter = source.resolve(manifest.chapter());
        String original = Files.readString(chapter);
        var events = new LinkedHashMap<String, String>();
        events.put("fixture_join_a", rosterEvent("net_mender", "FLAG_FALSE:fixture_char_za;FLAG_FALSE:fixture_left", 90,
            "SET_FLAG", "flag=fixture_char_za", "value=true"));
        events.put("fixture_train_a", rosterEvent("net_mender", "FLAG_TRUE:fixture_char_za;FLAG_FALSE:fixture_trained", 100,
            "GAIN_EXP", "target=char_za", "amount=20", "expected=fixture_trained:false", "updates=fixture_trained:true"));
        events.put("fixture_attribute_a", rosterEvent("net_mender", "FLAG_TRUE:fixture_trained;FLAG_FALSE:fixture_bonus", 99,
            "GAIN_ATTRIBUTE", "target=char_za", "hp=2", "mp=1", "attack=1", "defense=0", "speed=0",
            "expected=fixture_bonus:false", "updates=fixture_bonus:true"));
        events.put("fixture_item_a", rosterEvent("net_mender", "FLAG_TRUE:fixture_bonus;FLAG_FALSE:fixture_coat", 98,
            "GAIN_ITEM", "item=coat", "quantity=1", "expected=fixture_coat:false", "updates=fixture_coat:true"));
        events.put("fixture_temp", """
            triggers=ACTOR:merchant
            conditions=FLAG_TRUE:fixture_char_za
            actions=3
            action.1.type=SAY
            action.1.speaker=测试
            action.1.text=短暂入队后离开。
            action.2.type=SET_FLAG
            action.2.flag=fixture_char_zd
            action.2.value=true
            action.3.type=SET_FLAG
            action.3.flag=fixture_char_zd
            action.3.value=false
            repeat=ONCE
            priority=120
            lock=ALL
            """);
        events.put("fixture_join_b", rosterEvent("merchant", "FLAG_TRUE:fixture_char_za;FLAG_FALSE:fixture_char_zb", 90,
            "SET_FLAG", "flag=fixture_char_zb", "value=true"));
        events.put("fixture_overflow", rosterEvent("porter", "FLAG_TRUE:fixture_char_zb;FLAG_FALSE:fixture_char_zc", 90,
            "SET_FLAG", "flag=fixture_char_zc", "value=true"));
        events.put("fixture_paid_overflow", rosterEvent("equipment_vendor", "FLAG_TRUE:fixture_char_zb;FLAG_FALSE:fixture_char_zc;FLAG_FALSE:fixture_left", 90,
            "GAIN_MONEY", "amount=9", "expected=fixture_char_zc:false;fixture_paid:false", "updates=fixture_char_zc:true;fixture_paid:true"));
        events.put("fixture_swap", rosterEvent("net_mender", "FLAG_TRUE:fixture_coat;FLAG_TRUE:fixture_char_zb;FLAG_FALSE:fixture_left", 110,
            "COMMIT_FLAGS", "expected=fixture_char_za:true;fixture_char_zc:false;fixture_left:false",
            "updates=fixture_char_za:false;fixture_char_zc:true;fixture_left:true"));
        events.put("fixture_train_party", rosterEvent("merchant", "FLAG_TRUE:fixture_left;FLAG_TRUE:fixture_char_zc;FLAG_FALSE:fixture_party_xp", 110,
            "GAIN_EXP", "target=PARTY", "amount=5", "expected=fixture_party_xp:false", "updates=fixture_party_xp:true"));
        events.put("fixture_rejoin", rosterEvent("equipment_vendor", "FLAG_TRUE:fixture_left;FLAG_TRUE:fixture_char_zc;FLAG_TRUE:fixture_party_xp", 120,
            "COMMIT_FLAGS", "expected=fixture_char_za:false;fixture_char_zc:true",
            "updates=fixture_char_za:true;fixture_char_zc:false"));
        events.put("fixture_last_living", rosterEvent("porter", "FLAG_TRUE:fixture_left;FLAG_TRUE:fixture_char_za;FLAG_FALSE:fixture_char_zc", 100,
            "SET_FLAG", "flag=fixture_char_za", "value=false"));
        String eventLine = original.lines().filter(line -> line.startsWith("map.M01.events=")).findFirst().orElseThrow();
        String changed = replaceFixture(original, eventLine, eventLine + "," + String.join(",", events.keySet()));
        var chapterText = new StringBuilder(changed);
        events.forEach((id, fields) -> {
            for (String line : fields.lines().toList()) {
                chapterText.append("\nmap.M01.event.").append(id).append('.').append(line);
            }
        });
        Files.writeString(chapter, chapterText + "\n");
        var bundle = StoryContentBundle.load(source);
        assertEquals(6, bundle.base().battle().companions().size());
        var p = new Playthrough(bundle);
        var old = new Playthrough(HistoricalV19.load());
        p.game.restore(old.game.snapshot());
        p.speed();
        assertEquals(old.game.snapshot(), p.game.snapshot());
        assertEquals(Set.of("char_a"), p.game.characters().keySet());
        assertStoryState(p, "CHARACTER_ALIVE:char_za", "UNKNOWN");
        assertStoryState(p, "LEADER_IS:char_a", "TRUE");
        p.talkActor("net_mender", "fixture_join_a");
        assertEquals(2, p.game.characters().get("char_za").level());
        assertStoryState(p, "CHARACTER_LEVEL_AT_LEAST:char_za:3", "FALSE");
        assertStoryState(p, "CHARACTER_LEVEL_BELOW:char_za:3", "TRUE");
        assertEquals(10, p.game.characters().get("char_za").experience());
        p.talkActor("net_mender", "fixture_train_a");
        assertEquals(3, p.game.characters().get("char_za").level());
        assertStoryState(p, "CHARACTER_LEVEL_AT_LEAST:char_za:3", "TRUE");
        assertStoryState(p, "CHARACTER_LEVEL_BELOW:char_za:3", "FALSE");
        p.talkActor("net_mender", "fixture_attribute_a");
        p.talkActor("net_mender", "fixture_item_a");
        p.game.openInventory();
        p.game.equip("coat", "char_za");
        p.game.closeInventory();
        p.talkActor("merchant", "fixture_temp");
        assertFalse(p.game.runtime().progress().flag("fixture_char_zd"));
        assertEquals(2, p.game.characters().get("char_zd").level(), "A same-frame join/leave still creates persistent state");
        p.talkActor("merchant", "fixture_join_b");
        assertEquals(List.of("char_a", "char_za", "char_zb"), partyIds(p));
        var full = p.game.snapshot();
        p.talkActor("porter", "fixture_overflow");
        assertFalse(p.game.runtime().progress().flag("fixture_char_zc"));
        assertFalse(p.game.characters().containsKey("char_zc"));
        assertFalse(p.game.runtime().progress().completedOnce().contains(new EventKey("M01", "fixture_overflow")));
        long silver = p.game.silver();
        p.game.drainResourceFeedback();
        p.talkActor("equipment_vendor", "fixture_paid_overflow");
        assertTrue(p.game.drainResourceFeedback().isEmpty());
        assertEquals(silver, p.game.silver());
        assertFalse(p.game.runtime().progress().flag("fixture_paid"));
        assertFalse(p.game.runtime().progress().completedOnce().contains(new EventKey("M01", "fixture_paid_overflow")));
        // A malformed over-capacity save is rejected before changing the live session.
        var flags = new HashMap<>(full.world().flags());
        flags.put("fixture_char_zc", true);
        var world = full.world();
        var overfull = new RuntimeCoordinator.Snapshot(world.mapId(), world.positions(), world.facing(),
            flags, world.completedOnce(), world.completedPerLoad(), world.worldNpcs(), world.localRoutines());
        var stable = p.game.snapshot();
        assertThrows(IllegalArgumentException.class, () -> p.game.restore(new com.valuetodays.rpgnext.core.content.GameSave(
            overfull, full.characters(), full.bag(), full.silver())));
        assertEquals(stable, p.game.snapshot());
        // Seed a valid injured/poisoned checkpoint to exercise persisted resources (not battle outcomes).
        var people = new HashMap<>(stable.characters());
        var char_za = people.get("char_za");
        var injured = new com.valuetodays.rpgnext.core.content.GameSave.Person(char_za.experience(), char_za.permanent(),
            char_za.hp() - 3, char_za.mp() - 2, Set.of(BattleEngine.Status.POISON), char_za.equipment());
        people.put("char_za", injured);
        p.game.restore(new com.valuetodays.rpgnext.core.content.GameSave(stable.world(), people, stable.bag(), stable.silver()));
        p.speed();
        assertStoryState(p, "CHARACTER_STATUS:char_za:POISON", "TRUE");
        assertStoryState(p, "CHARACTER_ALIVE:char_za", "TRUE");
        p.talkActor("net_mender", "fixture_swap");
        assertEquals(List.of("char_a", "char_zb", "char_zc"), partyIds(p));
        assertEquals(injured, p.game.snapshot().characters().get("char_za"));
        assertEquals(0, p.game.bag().count("coat"));
        assertStoryState(p, "CHARACTER_STATUS:char_za:POISON", "UNKNOWN");
        p.roundTrip(directory.resolve("inactive-roster.sav"));
        assertEquals(injured, p.game.snapshot().characters().get("char_za"));
        assertStoryState(p, "CHARACTER_LEVEL_AT_LEAST:char_za:3", "UNKNOWN");
        p.talkActor("merchant", "fixture_train_party");
        assertEquals(injured, p.game.snapshot().characters().get("char_za"));
        p.talkActor("equipment_vendor", "fixture_rejoin");
        assertEquals(List.of("char_a", "char_za", "char_zb"), partyIds(p));
        assertEquals(injured, p.game.snapshot().characters().get("char_za"));
        assertEquals(2, p.game.characters().get("char_zc").level());
        p.roundTrip(directory.resolve("rejoined-roster.sav"));
        assertStoryState(p, "CHARACTER_STATUS:char_za:POISON", "TRUE");
        assertStoryState(p, "CHARACTER_LEVEL_AT_LEAST:char_za:3", "TRUE");
        assertEquals(5, p.game.characters().size());
        assertEquals(1, p.game.characters().get("char_za").equipment().size());
        assertEquals(List.of("thrust", "wind"), p.game.characters().get("char_za").battleEntry().skills().stream()
            .map(com.valuetodays.rpgnext.core.battle.SkillDefinition::id).toList());
        var beforeLeave = p.game.snapshot();
        var fallen = new HashMap<>(beforeLeave.characters());
        for (String id : List.of("char_a", "char_zb")) {
            var person = fallen.get(id);
            fallen.put(id, new com.valuetodays.rpgnext.core.content.GameSave.Person(person.experience(),
                person.permanent(), 0, person.mp(), person.statuses(), person.equipment()));
        }
        p.game.restore(new com.valuetodays.rpgnext.core.content.GameSave(
            beforeLeave.world(), fallen, beforeLeave.bag(), beforeLeave.silver()));
        p.speed();
        assertStoryState(p, "CHARACTER_ALIVE:char_a", "FALSE");
        assertStoryState(p, "CHARACTER_FALLEN:char_a", "TRUE");
        assertStoryState(p, "CHARACTER_ALIVE:char_za", "TRUE");
        p.talkActor("porter", "fixture_last_living");
        assertEquals(List.of("char_a", "char_za", "char_zb"), partyIds(p));
        assertFalse(p.game.runtime().progress().completedOnce().contains(new EventKey("M01", "fixture_last_living")));
        p.roundTrip(directory.resolve("last-living.sav"));
        p.game.newGame();
        assertEquals(Set.of("char_a"), p.game.characters().keySet());

        // Chapter-only flag references are required; the legacy base remains byte-for-byte unchanged.
        Files.writeString(growth, Files.readString(growth).replace("fixture_char_zd", "unknown_roster_flag"));
        assertThrows(java.io.IOException.class, () -> StoryContentBundle.load(source));
    }

    private static void assertStoryState(Playthrough p, String atom, String expected) {
        var condition = com.valuetodays.rpgnext.core.event.StoryStateCondition.parse(atom);
        var before = p.game.snapshot();
        var resources = p.game.conditionResources();
        assertEquals(com.valuetodays.rpgnext.core.event.ConditionExpression.Truth.valueOf(expected),
            com.valuetodays.rpgnext.core.event.EventMatcher.evaluate(condition, null, null,
                p.game.runtime().progress().flags(), resources), atom);
        assertEquals(before, p.game.snapshot(), "Condition must not write state: " + atom);
    }

    private static List<String> partyIds(Playthrough p) {
        return p.game.party().stream().map(member -> member.growth().id()).toList();
    }

    private static String rosterEvent(String actor, String conditions, int priority, String type, String... params) {
        var text = new StringBuilder("triggers=ACTOR:" + actor + "\nconditions=" + conditions
            + "\nactions=2\naction.1.type=SAY\naction.1.speaker=测试\naction.1.text=测试伙伴名册。"
            + "\naction.2.type=" + type + "\nrepeat=ONCE\npriority=" + priority + "\nlock=ALL\n");
        for (String param : params) {
            text.append("action.2.").append(param).append('\n');
        }
        return text.toString();
    }

    @Test void externalContentCanAddMapNpcTaskAnimationItemAndSkillWithoutEngineChanges() throws Exception {
        Path home = directory.resolve("engine-readiness-home");
        String first = ContentInstallation.initialize(home);
        var original = new Playthrough(StoryContentBundle.load(ContentInstallation.resolve(home)));
        var initial = original.game.snapshot();
        Path baselineSave = directory.resolve("engine-readiness-baseline.sav");
        SaveFile.write(baselineSave, initial);

        Path source = directory.resolve("engine-readiness-fixture");
        StoryContentBundle.exportBundled(source);
        var manifest = StoryContentBundle.load(source).manifest();
        Path manifestFile = source.resolve(StoryContentBundle.MANIFEST);
        String fixtureMapPath = "maps/chapter-01/m06-test-fixture.tmj";
        editFixture(manifestFile, "revision=" + first, "revision=engine-readiness-fixture");
        editFixture(manifestFile, "maps=M01,M02,M03,M04,M05,M07,M08,M09", "maps=M01,M02,M03,M04,M05,M07,M08,M09,M06");
        Files.writeString(manifestFile, Files.readString(manifestFile) + "\nmap.M06=" + fixtureMapPath + "\n");

        // Test-only extra map. Retarget the existing inn door only in this isolated fixture.
        Path village = source.resolve(manifest.maps().get("M01"));
        editFixture(village, "\"M02\"", "\"M06\"");
        String room;
        try (var input = ChapterOnePlaythroughTest.class.getResourceAsStream("/fixtures/e05/inn-template.tmj")) {
            assertNotNull(input);
            room = new String(input.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8);
        }
        room = replaceFixture(room, "\"M02\"", "\"M06\"");
        room = replaceFixture(room, "\"临溪客栈\"", "\"测试小屋\"");
        room = replaceFixture(room, "\"innkeeper\"", "\"fixture_keeper\"");
        room = replaceFixture(room, "\"临溪客栈老板\"", "\"试验守屋人\"");
        Files.writeString(source.resolve(fixtureMapPath), room);

        Path chapter = source.resolve(manifest.chapter());
        editFixture(chapter, "maps=M01,M02,M03,M04,M05,M07,M08,M09", "maps=M01,M02,M03,M04,M05,M07,M08,M09,M06");
        editFixture(chapter, "map.M01.event.enter_inn.action.1.map=M02",
            "map.M01.event.enter_inn.action.1.map=M06");
        editFixture(chapter, "animations=collapse,medical_care,offer", "animations=collapse,medical_care,offer,fixture_offer");
        editFixture(chapter, "story.items=letter,copper_token,paper_kite,medicine_package,medical_compensation",
            "story.items=letter,copper_token,paper_kite,medicine_package,medical_compensation,fixture_parcel");
        editFixture(chapter, "story.tasks=main,kite,kite_repair", "story.tasks=main,kite,kite_repair,fixture_task");
        Files.writeString(chapter, Files.readString(chapter) + """

            animation.fixture_offer.frames=STANDING:0;OFFERING:1;OFFERING:0
            animation.fixture_offer.frameSeconds=0.12
            animation.fixture_offer.mode=ONCE
            animation.fixture_offer.cycles=1
            map.M06.name=测试小屋
            map.M06.actors=fixture_keeper
            map.M06.actor.fixture_keeper.name=试验守屋人
            map.M06.events=fixture_exit,fixture_take,fixture_return,fixture_reward,fixture_gain,fixture_pay,fixture_take_item,fixture_item_short,fixture_money_short,fixture_gain_item,fixture_guard_mismatch,fixture_exp,fixture_recover,fixture_attribute,fixture_default
            map.M06.event.fixture_exit.triggers=ENTER:exit_to_m01
            map.M06.event.fixture_exit.conditions=REGION:exit_to_m01
            map.M06.event.fixture_exit.actions=1
            map.M06.event.fixture_exit.action.1.type=TRANSFER
            map.M06.event.fixture_exit.action.1.map=M01
            map.M06.event.fixture_exit.action.1.spawn=from_inn
            map.M06.event.fixture_exit.repeat=REPEATABLE
            map.M06.event.fixture_exit.priority=100
            map.M06.event.fixture_exit.lock=PARTICIPANTS
            map.M06.event.fixture_take.triggers=ACTOR:fixture_keeper
            map.M06.event.fixture_take.conditions=FLAG_FALSE:fixture_taken
            map.M06.event.fixture_take.actions=3
            map.M06.event.fixture_take.action.1.type=SAY
            map.M06.event.fixture_take.action.1.speaker=试验守屋人
            map.M06.event.fixture_take.action.1.text=请拿着这包东西。
            map.M06.event.fixture_take.action.2.type=PLAY_ANIMATION
            map.M06.event.fixture_take.action.2.actor=fixture_keeper
            map.M06.event.fixture_take.action.2.clip=fixture_offer
            map.M06.event.fixture_take.action.3.type=COMMIT_FLAGS
            map.M06.event.fixture_take.action.3.expected=fixture_taken:false
            map.M06.event.fixture_take.action.3.updates=fixture_taken:true
            map.M06.event.fixture_take.repeat=ONCE
            map.M06.event.fixture_take.priority=80
            map.M06.event.fixture_take.lock=ALL
            map.M06.event.fixture_return.triggers=ACTOR:fixture_keeper
            map.M06.event.fixture_return.conditions=FLAG_TRUE:fixture_taken;FLAG_FALSE:fixture_returned
            map.M06.event.fixture_return.actions=2
            map.M06.event.fixture_return.action.1.type=SAY
            map.M06.event.fixture_return.action.1.speaker=试验守屋人
            map.M06.event.fixture_return.action.1.text=谢谢，还给我就好。
            map.M06.event.fixture_return.action.2.type=COMMIT_FLAGS
            map.M06.event.fixture_return.action.2.expected=fixture_taken:true;fixture_returned:false
            map.M06.event.fixture_return.action.2.updates=fixture_returned:true
            map.M06.event.fixture_return.repeat=ONCE
            map.M06.event.fixture_return.priority=80
            map.M06.event.fixture_return.lock=ALL
            map.M06.event.fixture_reward.triggers=ACTOR:fixture_keeper
            map.M06.event.fixture_reward.conditions=FLAG_TRUE:fixture_returned
            map.M06.event.fixture_reward.actions=1
            map.M06.event.fixture_reward.action.1.type=LOOT
            map.M06.event.fixture_reward.action.1.items=fixture_herb:1
            map.M06.event.fixture_reward.action.1.silver=0
            map.M06.event.fixture_reward.repeat=ONCE
            map.M06.event.fixture_reward.priority=70
            map.M06.event.fixture_reward.lock=ALL
            map.M06.event.fixture_gain.triggers=REGION:rest_point
            map.M06.event.fixture_gain.conditions=FLAG_TRUE:fixture_returned
            map.M06.event.fixture_gain.actions=1
            map.M06.event.fixture_gain.action.1.type=GAIN_MONEY
            map.M06.event.fixture_gain.action.1.amount=10
            map.M06.event.fixture_gain.action.1.expected=fixture_funded:false
            map.M06.event.fixture_gain.action.1.updates=fixture_funded:true
            map.M06.event.fixture_gain.repeat=ONCE
            map.M06.event.fixture_gain.priority=80
            map.M06.event.fixture_gain.lock=ALL
            map.M06.event.fixture_pay.triggers=ACTOR:fixture_keeper
            map.M06.event.fixture_pay.conditions=FLAG_TRUE:fixture_returned;FLAG_FALSE:fixture_paid
            map.M06.event.fixture_pay.actions=3
            map.M06.event.fixture_pay.action.1.type=SAY
            map.M06.event.fixture_pay.action.1.speaker=试验守屋人
            map.M06.event.fixture_pay.action.1.text=付六两银子即可。
            map.M06.event.fixture_pay.action.2.type=CONFIRM
            map.M06.event.fixture_pay.action.2.prompt=支付六两？
            map.M06.event.fixture_pay.action.3.type=SPEND_MONEY
            map.M06.event.fixture_pay.action.3.amount=6
            map.M06.event.fixture_pay.action.3.expected=fixture_returned:true;fixture_paid:false
            map.M06.event.fixture_pay.action.3.updates=fixture_paid:true
            map.M06.event.fixture_pay.repeat=ONCE
            map.M06.event.fixture_pay.priority=60
            map.M06.event.fixture_pay.lock=ALL
            map.M06.event.fixture_take_item.triggers=ACTOR:fixture_keeper
            map.M06.event.fixture_take_item.conditions=FLAG_TRUE:fixture_paid;FLAG_FALSE:fixture_item_taken;MONEY_AT_LEAST:4;ITEM_AT_LEAST:fixture_herb:1
            map.M06.event.fixture_take_item.actions=3
            map.M06.event.fixture_take_item.action.1.type=SAY
            map.M06.event.fixture_take_item.action.1.speaker=试验守屋人
            map.M06.event.fixture_take_item.action.1.text=请交给我一份测试药物。
            map.M06.event.fixture_take_item.action.2.type=CONFIRM
            map.M06.event.fixture_take_item.action.2.prompt=交付药物？
            map.M06.event.fixture_take_item.action.3.type=TAKE_ITEM
            map.M06.event.fixture_take_item.action.3.item=fixture_herb
            map.M06.event.fixture_take_item.action.3.quantity=1
            map.M06.event.fixture_take_item.action.3.expected=fixture_paid:true;fixture_item_taken:false
            map.M06.event.fixture_take_item.action.3.updates=fixture_item_taken:true
            map.M06.event.fixture_take_item.repeat=ONCE
            map.M06.event.fixture_take_item.priority=55
            map.M06.event.fixture_take_item.lock=ALL
            map.M06.event.fixture_item_short.triggers=ACTOR:fixture_keeper
            map.M06.event.fixture_item_short.conditions=FLAG_TRUE:fixture_paid;FLAG_FALSE:fixture_item_taken;MONEY_AT_LEAST:4;ITEM_BELOW:fixture_herb:1
            map.M06.event.fixture_item_short.actions=1
            map.M06.event.fixture_item_short.action.1.type=SAY
            map.M06.event.fixture_item_short.action.1.speaker=试验守屋人
            map.M06.event.fixture_item_short.action.1.text=药物不够。
            map.M06.event.fixture_item_short.repeat=REPEATABLE
            map.M06.event.fixture_item_short.priority=54
            map.M06.event.fixture_item_short.lock=PARTICIPANTS
            map.M06.event.fixture_money_short.triggers=ACTOR:fixture_keeper
            map.M06.event.fixture_money_short.conditions=FLAG_TRUE:fixture_paid;FLAG_FALSE:fixture_item_taken;MONEY_BELOW:4
            map.M06.event.fixture_money_short.actions=1
            map.M06.event.fixture_money_short.action.1.type=SAY
            map.M06.event.fixture_money_short.action.1.speaker=试验守屋人
            map.M06.event.fixture_money_short.action.1.text=银两不够。
            map.M06.event.fixture_money_short.repeat=REPEATABLE
            map.M06.event.fixture_money_short.priority=56
            map.M06.event.fixture_money_short.lock=PARTICIPANTS
            map.M06.event.fixture_gain_item.triggers=REGION:inn_counter
            map.M06.event.fixture_gain_item.conditions=FLAG_TRUE:fixture_item_taken
            map.M06.event.fixture_gain_item.actions=1
            map.M06.event.fixture_gain_item.action.1.type=GAIN_ITEM
            map.M06.event.fixture_gain_item.action.1.item=fixture_herb
            map.M06.event.fixture_gain_item.action.1.quantity=2
            map.M06.event.fixture_gain_item.action.1.expected=fixture_item_gained:false
            map.M06.event.fixture_gain_item.action.1.updates=fixture_item_gained:true
            map.M06.event.fixture_gain_item.repeat=ONCE
            map.M06.event.fixture_gain_item.priority=80
            map.M06.event.fixture_gain_item.lock=ALL
            map.M06.event.fixture_guard_mismatch.triggers=REGION:rest_point
            map.M06.event.fixture_guard_mismatch.conditions=FLAG_TRUE:fixture_item_gained
            map.M06.event.fixture_guard_mismatch.actions=1
            map.M06.event.fixture_guard_mismatch.action.1.type=GAIN_MONEY
            map.M06.event.fixture_guard_mismatch.action.1.amount=999
            map.M06.event.fixture_guard_mismatch.action.1.expected=fixture_paid:false;fixture_guard_done:false
            map.M06.event.fixture_guard_mismatch.action.1.updates=fixture_guard_done:true
            map.M06.event.fixture_guard_mismatch.repeat=ONCE
            map.M06.event.fixture_guard_mismatch.priority=80
            map.M06.event.fixture_guard_mismatch.lock=ALL
            map.M06.event.fixture_exp.triggers=ACTOR:fixture_keeper
            map.M06.event.fixture_exp.conditions=FLAG_TRUE:fixture_item_gained;FLAG_FALSE:fixture_exp_gained
            map.M06.event.fixture_exp.actions=2
            map.M06.event.fixture_exp.action.1.type=SAY
            map.M06.event.fixture_exp.action.1.speaker=试验守屋人
            map.M06.event.fixture_exp.action.1.text=这次学到了不少。
            map.M06.event.fixture_exp.action.2.type=GAIN_EXP
            map.M06.event.fixture_exp.action.2.target=PARTY
            map.M06.event.fixture_exp.action.2.amount=20
            map.M06.event.fixture_exp.action.2.expected=fixture_exp_gained:false
            map.M06.event.fixture_exp.action.2.updates=fixture_exp_gained:true
            map.M06.event.fixture_exp.repeat=ONCE
            map.M06.event.fixture_exp.priority=55
            map.M06.event.fixture_exp.lock=ALL
            map.M06.event.fixture_recover.triggers=ACTOR:fixture_keeper
            map.M06.event.fixture_recover.conditions=FLAG_TRUE:fixture_exp_gained;FLAG_FALSE:fixture_recovered
            map.M06.event.fixture_recover.actions=2
            map.M06.event.fixture_recover.action.1.type=SAY
            map.M06.event.fixture_recover.action.1.speaker=试验守屋人
            map.M06.event.fixture_recover.action.1.text=先恢复一下。
            map.M06.event.fixture_recover.action.2.type=RECOVER
            map.M06.event.fixture_recover.action.2.target=PARTY
            map.M06.event.fixture_recover.action.2.hp=5
            map.M06.event.fixture_recover.action.2.mp=3
            map.M06.event.fixture_recover.action.2.curePoison=true
            map.M06.event.fixture_recover.action.2.revive=false
            map.M06.event.fixture_recover.action.2.expected=fixture_recovered:false
            map.M06.event.fixture_recover.action.2.updates=fixture_recovered:true
            map.M06.event.fixture_recover.repeat=ONCE
            map.M06.event.fixture_recover.priority=55
            map.M06.event.fixture_recover.lock=ALL
            map.M06.event.fixture_attribute.triggers=ACTOR:fixture_keeper
            map.M06.event.fixture_attribute.conditions=FLAG_TRUE:fixture_recovered;FLAG_FALSE:fixture_attribute_gained
            map.M06.event.fixture_attribute.actions=3
            map.M06.event.fixture_attribute.action.1.type=SAY
            map.M06.event.fixture_attribute.action.1.speaker=试验守屋人
            map.M06.event.fixture_attribute.action.1.text=再试一次基本功。
            map.M06.event.fixture_attribute.action.2.type=CONFIRM
            map.M06.event.fixture_attribute.action.2.prompt=接受训练？
            map.M06.event.fixture_attribute.action.3.type=GAIN_ATTRIBUTE
            map.M06.event.fixture_attribute.action.3.target=char_a
            map.M06.event.fixture_attribute.action.3.hp=3
            map.M06.event.fixture_attribute.action.3.mp=2
            map.M06.event.fixture_attribute.action.3.attack=1
            map.M06.event.fixture_attribute.action.3.defense=1
            map.M06.event.fixture_attribute.action.3.speed=1
            map.M06.event.fixture_attribute.action.3.expected=fixture_attribute_gained:false
            map.M06.event.fixture_attribute.action.3.updates=fixture_attribute_gained:true
            map.M06.event.fixture_attribute.repeat=ONCE
            map.M06.event.fixture_attribute.priority=55
            map.M06.event.fixture_attribute.lock=ALL
            map.M06.event.fixture_default.triggers=ACTOR:fixture_keeper
            map.M06.event.fixture_default.conditions=
            map.M06.event.fixture_default.actions=1
            map.M06.event.fixture_default.action.1.type=SAY
            map.M06.event.fixture_default.action.1.speaker=试验守屋人
            map.M06.event.fixture_default.action.1.text=慢走。
            map.M06.event.fixture_default.repeat=REPEATABLE
            map.M06.event.fixture_default.priority=0
            map.M06.event.fixture_default.lock=PARTICIPANTS
            story.item.fixture_parcel.name=测试包裹
            story.item.fixture_parcel.kind=ITEM
            story.item.fixture_parcel.acquired=fixture_taken
            story.item.fixture_parcel.released=fixture_returned
            story.task.fixture_task.name=测试委托
            story.task.fixture_task.main=false
            story.task.fixture_task.start=fixture_taken
            story.task.fixture_task.steps=return
            story.task.fixture_task.return.done=fixture_returned
            story.task.fixture_task.return.objective=归还测试包裹。
            """);
        Path art = source.resolve(manifest.art());
        Files.writeString(art, Files.readString(art) + "\nmap.M06=COURTYARD\nactor.fixture_keeper=MERCHANT\n");
        // Author new rule data in the production JSON files, without touching Java rules.
        Path skills = source.resolve(manifest.rules().get("skills"));
        var skillJson = new com.badlogic.gdx.utils.JsonReader().parse(Files.readString(skills));
        skillJson.get("skills").addChild(new com.badlogic.gdx.utils.JsonReader().parse("""
            {"id":"fixture_skill","name":"测试剑法","mp":3,"effect":"DAMAGE","power":7}
            """));
        Files.writeString(skills, skillJson.toJson(com.badlogic.gdx.utils.JsonWriter.OutputType.json));
        Path growth = source.resolve(manifest.rules().get("growth"));
        var growthJson = new com.badlogic.gdx.utils.JsonReader().parse(Files.readString(growth));
        growthJson.get("hero").get("levels").get(0).get("learn")
            .addChild(new com.badlogic.gdx.utils.JsonValue("fixture_skill"));
        Files.writeString(growth, growthJson.toJson(com.badlogic.gdx.utils.JsonWriter.OutputType.json));
        Path items = source.resolve(manifest.rules().get("items"));
        var itemJson = new com.badlogic.gdx.utils.JsonReader().parse(Files.readString(items));
        itemJson.get("items").addChild(new com.badlogic.gdx.utils.JsonReader().parse("""
            {"id":"fixture_herb","type":"MEDICINE","name":"测试药物","hp":18,"mp":0,
             "curePoison":false,"permanent":{"hp":0,"mp":0,"attack":0,"defense":0,"speed":0}}
            """));
        Files.writeString(items, itemJson.toJson(com.badlogic.gdx.utils.JsonWriter.OutputType.json));

        assertEquals("engine-readiness-fixture", ContentInstallation.install(home, source));
        assertEquals(first, ContentInstallation.resolve(home).getFileName().toString());
        ContentInstallation.activate(home, "engine-readiness-fixture");
        var bundle = StoryContentBundle.load(ContentInstallation.resolve(home));
        assertEquals(9, bundle.maps().maps().size());
        assertEquals(StoryArtPlan.Role.MERCHANT, bundle.art().role("fixture_keeper"));
        assertTrue(bundle.base().battle().heroGrowth().skills(0).stream()
            .anyMatch(skill -> skill.id().equals("fixture_skill")));
        assertTrue(bundle.base().inventory().items().containsKey("fixture_herb"));
        var p = new Playthrough(bundle);
        assertEquals(initial, p.game.snapshot(), "New content must preserve the initial old-save state");
        p.game.restore(SaveFile.read(baselineSave));
        p.speed();
        assertEquals(TaskState.NOT_STARTED, fixtureTask(p).state());
        String mainObjective = p.game.objective();
        p.door("inn_door", "M06", "player");
        assertEquals("测试小屋", p.game.mapView().name());
        assertEquals("试验守屋人", p.game.mapView().npcNames().get("fixture_keeper"));
        p.interactActor("fixture_keeper");
        p.expectEvent("fixture_take");
        var frames = new HashSet<SceneAnimation.Frame>();
        p.drain(runtime -> {
            var frame = runtime.animationFrame("fixture_keeper");
            if (frame != null) {
                frames.add(frame);
                assertFalse(p.game.canSave());
            }
        });
        assertFalse(frames.isEmpty(), "Externally authored animation must actually run");
        assertEquals(TaskState.ACTIVE, fixtureTask(p).state());
        assertEquals("归还测试包裹。", fixtureTask(p).objective());
        assertTrue(p.game.storyItems().stream().anyMatch(item -> item.id().equals("fixture_parcel")));
        p.roundTrip(directory.resolve("fixture-held.sav"));
        p.door("exit_to_m01", "M01", "from_inn");
        p.door("inn_door", "M06", "player");
        p.talkActor("fixture_keeper", "fixture_return");
        assertEquals(TaskState.COMPLETE, fixtureTask(p).state());
        assertTrue(p.game.storyItems().isEmpty());
        assertEquals(0, p.game.bag().count("fixture_herb"));
        p.roundTrip(directory.resolve("fixture-returned-before-reward.sav"));
        // Single-action LOOT is serviced and completed by the same GameSession.update.
        p.interactActor("fixture_keeper");
        assertNull(p.game.runtime().activeEvent());
        assertEquals(1, p.game.bag().count("fixture_herb"));
        assertEquals(List.of(ResourceFeedback.item(p.game.content().inventory().item("fixture_herb").name(), 1)),
            p.game.drainResourceFeedback());
        assertTrue(p.game.runtime().progress().completedOnce().contains(new EventKey("M06", "fixture_reward")));

        var payKey = new EventKey("M06", "fixture_pay");
        var gainKey = new EventKey("M06", "fixture_gain");
        long beforeMoney = p.game.silver();
        assertEquals(0, beforeMoney);
        p.talkActor("fixture_keeper", "fixture_pay");
        assertEquals(0, p.game.silver());
        assertEquals("银两不足，无法支付", p.game.notice());
        assertTrue(p.game.drainResourceFeedback().isEmpty());
        assertFalse(p.game.runtime().progress().flag("fixture_paid"));
        assertFalse(p.game.runtime().progress().completedOnce().contains(payKey));
        assertTrue(p.game.canSave());

        // Inject a valid balance at the gameplay ceiling through a save DTO.
        var beforeGain = p.game.snapshot();
        var max = new com.valuetodays.rpgnext.core.content.GameSave(beforeGain.world(),
            beforeGain.characters(), beforeGain.bag(), GameSession.SILVER_LIMIT);
        p.game.restore(max);
        p.speed();
        p.interactRegion("rest_point");
        assertEquals(GameSession.SILVER_LIMIT, p.game.silver());
        assertTrue(p.game.drainResourceFeedback().isEmpty());
        assertFalse(p.game.runtime().progress().flag("fixture_funded"));
        assertFalse(p.game.runtime().progress().completedOnce().contains(gainKey));
        p.game.restore(beforeGain);
        p.speed();
        p.interactRegion("rest_point");
        assertEquals(10, p.game.silver());
        assertEquals(List.of(ResourceFeedback.money(10)), p.game.drainResourceFeedback());
        p.flag("fixture_funded");
        assertTrue(p.game.runtime().progress().completedOnce().contains(gainKey));
        p.roundTrip(directory.resolve("fixture-money-held.sav"));
        p.interactRegion("rest_point");
        assertEquals(10, p.game.silver());
        assertTrue(p.game.drainResourceFeedback().isEmpty());

        p.interactActor("fixture_keeper");
        p.expectEvent("fixture_pay");
        p.game.update(0, new RuntimeCoordinator.Input(null, null, false, true, List.of()));
        assertNotNull(p.game.runtime().choicePrompt());
        p.game.update(0, new RuntimeCoordinator.Input(null, null, false, false, List.of(), true));
        assertEquals(10, p.game.silver());
        assertTrue(p.game.drainResourceFeedback().isEmpty());
        assertFalse(p.game.runtime().progress().flag("fixture_paid"));
        assertFalse(p.game.runtime().progress().completedOnce().contains(payKey));
        p.talkActor("fixture_keeper", "fixture_pay");
        assertEquals(4, p.game.silver());
        // Leave the receipt unread to prove successful restore clears it instead of replaying it.
        p.flag("fixture_paid");
        assertTrue(p.game.runtime().progress().completedOnce().contains(payKey));
        var paidSnapshot = p.game.snapshot();
        p.game.restore(paidSnapshot);
        p.speed();
        assertTrue(p.game.drainResourceFeedback().isEmpty());
        p.roundTrip(directory.resolve("fixture-money-done.sav"));

        var resourceBaseline = p.game.snapshot();
        var lowMoney = new com.valuetodays.rpgnext.core.content.GameSave(resourceBaseline.world(),
            resourceBaseline.characters(), resourceBaseline.bag(), 3);
        p.game.restore(lowMoney);
        p.speed();
        p.repeatDialogue("fixture_keeper", "fixture_money_short", "银两不够");
        assertFalse(p.game.runtime().progress().flag("fixture_item_taken"));
        var noItem = new com.valuetodays.rpgnext.core.content.GameSave(resourceBaseline.world(),
            resourceBaseline.characters(), resourceBaseline.bag().remove("fixture_herb", 1), 4);
        p.game.restore(noItem);
        p.speed();
        p.repeatDialogue("fixture_keeper", "fixture_item_short", "药物不够");
        assertFalse(p.game.runtime().progress().flag("fixture_item_taken"));

        p.game.restore(resourceBaseline);
        p.speed();
        p.interactActor("fixture_keeper");
        p.expectEvent("fixture_take_item");
        p.game.update(0, new RuntimeCoordinator.Input(null, null, false, true, List.of()));
        assertNotNull(p.game.runtime().choicePrompt());
        p.game.update(0, new RuntimeCoordinator.Input(null, null, false, false, List.of(), true));
        assertEquals(1, p.game.bag().count("fixture_herb"));
        assertFalse(p.game.runtime().progress().flag("fixture_item_taken"));
        assertFalse(p.game.runtime().progress().completedOnce().contains(new EventKey("M06", "fixture_take_item")));
        p.talkActor("fixture_keeper", "fixture_take_item");
        assertEquals(0, p.game.bag().count("fixture_herb"));
        p.flag("fixture_item_taken");
        assertEquals(List.of(ResourceFeedback.item(p.game.content().inventory().item("fixture_herb").name(), -1)),
            p.game.drainResourceFeedback());
        p.roundTrip(directory.resolve("fixture-item-taken.sav"));

        var emptyBag = p.game.snapshot();
        var fullBag = new com.valuetodays.rpgnext.core.content.GameSave(emptyBag.world(), emptyBag.characters(),
            emptyBag.bag().add("fixture_herb", 99), emptyBag.silver());
        p.game.restore(fullBag);
        p.speed();
        p.interactRegion("inn_counter");
        assertEquals(99, p.game.bag().count("fixture_herb"));
        assertTrue(p.game.drainResourceFeedback().isEmpty());
        assertFalse(p.game.runtime().progress().flag("fixture_item_gained"));
        assertFalse(p.game.runtime().progress().completedOnce().contains(new EventKey("M06", "fixture_gain_item")));
        p.game.restore(emptyBag);
        p.speed();
        p.interactRegion("inn_counter");
        assertEquals(2, p.game.bag().count("fixture_herb"));
        p.flag("fixture_item_gained");
        assertEquals(List.of(ResourceFeedback.item(p.game.content().inventory().item("fixture_herb").name(), 2)),
            p.game.drainResourceFeedback());
        p.roundTrip(directory.resolve("fixture-item-gained.sav"));
        p.interactRegion("inn_counter");
        assertEquals(2, p.game.bag().count("fixture_herb"));
        assertTrue(p.game.drainResourceFeedback().isEmpty());
        // Separate trigger from item gain: region dispatch can queue all matching events.
        p.interactRegion("rest_point");
        assertEquals(4, p.game.silver());
        assertEquals("当前无法交易", p.game.notice());
        assertTrue(p.game.drainResourceFeedback().isEmpty());
        assertFalse(p.game.runtime().progress().flag("fixture_guard_done"));
        assertFalse(p.game.runtime().progress().completedOnce().contains(new EventKey("M06", "fixture_guard_mismatch")));

        long beforeXp = p.game.experience();
        assertEquals(0, beforeXp);
        p.talkActor("fixture_keeper", "fixture_exp");
        assertEquals(20, p.game.experience());
        assertEquals(2, p.game.heroState().level());
        p.flag("fixture_exp_gained");
        var trained = p.game.snapshot();
        var person = trained.characters().get("char_a");
        var damagedPeople = new java.util.HashMap<>(trained.characters());
        damagedPeople.put("char_a", new com.valuetodays.rpgnext.core.content.GameSave.Person(
            person.experience(), person.permanent(), 1, 0, Set.of(BattleEngine.Status.POISON), person.equipment()));
        p.game.restore(new com.valuetodays.rpgnext.core.content.GameSave(trained.world(),
            damagedPeople, trained.bag(), trained.silver()));
        p.speed();
        assertStoryState(p, "CHARACTER_STATUS:char_a:POISON", "TRUE");
        p.talkActor("fixture_keeper", "fixture_recover");
        p.flag("fixture_recovered");
        assertEquals(6, p.game.heroState().hp());
        assertEquals(3, p.game.heroState().mp());
        assertTrue(p.game.heroState().statuses().isEmpty());
        assertStoryState(p, "CHARACTER_STATUS:char_a:POISON", "FALSE");
        p.roundTrip(directory.resolve("fixture-recovered.sav"));
        assertStoryState(p, "CHARACTER_STATUS:char_a:POISON", "FALSE");
        var beforeTraining = p.game.heroState();
        p.interactActor("fixture_keeper");
        p.expectEvent("fixture_attribute");
        p.game.update(0, new RuntimeCoordinator.Input(null, null, false, true, List.of()));
        assertNotNull(p.game.runtime().choicePrompt());
        p.game.update(0, new RuntimeCoordinator.Input(null, null, false, false, List.of(), true));
        assertEquals(beforeTraining, p.game.heroState());
        assertFalse(p.game.runtime().progress().flag("fixture_attribute_gained"));
        assertFalse(p.game.runtime().progress().completedOnce().contains(new EventKey("M06", "fixture_attribute")));
        p.talkActor("fixture_keeper", "fixture_attribute");
        p.flag("fixture_attribute_gained");
        var improved = p.game.heroState();
        assertEquals(beforeTraining.permanent().plus(new com.valuetodays.rpgnext.core.character.Attributes(3, 2, 1, 1, 1)), improved.permanent());
        assertEquals(beforeTraining.hp(), improved.hp());
        assertEquals(beforeTraining.mp(), improved.mp());
        assertEquals(beforeTraining.battleEntry().definition().maxHp() + 3, improved.battleEntry().definition().maxHp());
        assertEquals(beforeTraining.battleEntry().definition().maxMp() + 2, improved.battleEntry().definition().maxMp());
        assertEquals(beforeTraining.battleEntry().definition().attack() + 1, improved.battleEntry().definition().attack());
        p.roundTrip(directory.resolve("fixture-done.sav"));
        p.repeatDialogue("fixture_keeper", "fixture_default", "慢走");
        assertEquals(improved, p.game.heroState());
        assertEquals(20, p.game.experience());
        assertEquals(2, p.game.bag().count("fixture_herb"));
        assertEquals(4, p.game.silver());
        assertEquals(mainObjective, p.game.objective());
        p.door("exit_to_m01", "M01", "from_inn");

        // Roll back the content with the original compatible save, not a fixture-only save.
        ContentInstallation.activate(home, first);
        var oldBundle = StoryContentBundle.load(ContentInstallation.resolve(home));
        var old = new Playthrough(oldBundle);
        old.game.restore(SaveFile.read(baselineSave));
        assertEquals(initial, old.game.snapshot());
        assertEquals(8, oldBundle.maps().maps().size());
        assertFalse(oldBundle.base().inventory().items().containsKey("fixture_herb"));
        assertFalse(oldBundle.base().battle().heroGrowth().skills(0).stream()
            .anyMatch(skill -> skill.id().equals("fixture_skill")));
    }

    private static com.valuetodays.rpgnext.core.content.StoryJournal.TaskView fixtureTask(Playthrough p) {
        return p.game.storyTasks().stream().filter(task -> task.id().equals("fixture_task")).findFirst().orElseThrow();
    }

    private static String replaceFixture(String source, String before, String after) {
        assertTrue(source.contains(before), before);
        assertEquals(source.indexOf(before), source.lastIndexOf(before), before);
        return source.replace(before, after);
    }

    private static void editFixture(Path path, String before, String after) throws Exception {
        Files.writeString(path, replaceFixture(Files.readString(path), before, after));
    }

    @Test void installedContentCompletesFullChapterWithDiskCheckpoints() throws Exception {
        Path home = directory.resolve("安装内容 pack");
        String revision = ContentInstallation.initialize(home);
        Path active = ContentInstallation.resolve(home);
        assertEquals(revision, active.getFileName().toString());
        var bundle = StoryContentBundle.load(active);
        assertFalse(bundle.actorSprites().images().isEmpty());
        var playthrough = new Playthrough(bundle);
        run(playthrough, true, true, true);
        assertEquals(GameSession.Mode.ENDING, playthrough.game.mode());
        Path endingSave = directory.resolve("ending.sav");
        playthrough.roundTrip(endingSave);
        assertEquals(GameSession.Mode.ENDING, playthrough.game.mode());
        assertTrue(playthrough.game.completed());
        assertEquals(revision, Files.readString(home.resolve("active.txt")).strip());
    }

    private void run(boolean dock, boolean pharmacy, boolean checkpoints) throws Exception {
        run(new Playthrough(), dock, pharmacy, checkpoints);
    }

    void run(Playthrough p, boolean dock, boolean pharmacy, boolean checkpoints) throws Exception {
        run(p, dock, pharmacy, checkpoints, false);
    }

    private void run(Playthrough p, boolean dock, boolean pharmacy, boolean checkpoints, boolean lateSideQuest) throws Exception {
        playToExit(p, dock, pharmacy, checkpoints, lateSideQuest);
        finishChapter(p, lateSideQuest);
    }

    void playToExit(Playthrough p, boolean dock, boolean pharmacy, boolean checkpoints, boolean lateSideQuest) throws Exception {
        playToExit(p, dock, pharmacy, checkpoints, lateSideQuest, ignored -> {});
    }

    private void playToExit(Playthrough p, boolean dock, boolean pharmacy, boolean checkpoints,
                            boolean lateSideQuest, Consumer<Playthrough> afterInvestigation) throws Exception {
        playToExit(p, dock, pharmacy, checkpoints, lateSideQuest, afterInvestigation, ignored -> {});
    }

    private void playToExit(Playthrough p, boolean dock, boolean pharmacy, boolean checkpoints,
                            boolean lateSideQuest, Consumer<Playthrough> afterInvestigation,
                            Consumer<Playthrough> beforeWarehouseBattle) throws Exception {
        assertEquals("在青溪村落脚，去药铺看看。", p.game.objective());
        assertTrue(p.game.storyItems().isEmpty());
        if (checkpoints) {
            p.touchEvent("chapter_exit", "chapter_exit_locked_warehouse");
            assertFalse(p.game.completed());
            p.update(1, RuntimeCoordinator.Input.NONE);
            assertNull(p.game.runtime().activeEvent(), "Standing on ending tile must not retrigger");
            p.touchEvent("chapter_exit", "chapter_exit_locked_warehouse");
            assertFalse(p.game.completed());
            p.enter("east_exit");
            p.expectEvent("east_exit_locked");
            p.drain();
            assertEquals("M01", p.map());
            p.door("inn_door", "M02", "player");
            p.talkActor("innkeeper", "night_scene_locked");
            p.door("exit_to_m01", "M01", "from_inn");
        }
        p.openInvestigation();
        p.checkpoint(4);
        afterInvestigation.accept(p);
        assertEquals("M03", p.map(), "Side-quest hook returns to the original main route");
        assertTrue(p.game.objective().contains("旧仓房"));
        var sideItems = storyItemIds(p);
        assertTrue(Set.of("paper_kite", "medicine_package", "q02_herb", "q03_letter").containsAll(sideItems));
        var priorScopes = p.game.snapshot().leaderScopes();
        long priorExperience = p.game.experience();
        if (checkpoints) {
            p.roundTrip(directory.resolve("interview.sav"));
            p.flag("night_scene_done");
            p.flag("xuyan_interviewed");
            p.flag("healer_joined");
            p.flag("investigation_open");
            assertEquals(List.of("char_a", "char_b"), p.game.party().stream().map(c -> c.growth().id()).toList());
            p.door("exit_to_m01", "M01", "from_pharmacy");
            p.door("inn_door", "M02", "player");
            p.talkActor("innkeeper", "npc_innkeeper_after_interview");
            p.talkActor("xuyan", "npc_xuyan_investigation");
            p.door("exit_to_m01", "M01", "from_inn");
            p.door("pharmacy_door", "M03", "player");
        }
        if (pharmacy) {
            p.talkRegion("pharmacy_counter", "pharmacy_evidence_before");
            p.flag("pharmacy_investigated");
        }
        p.door("exit_to_m01", "M01", "from_pharmacy");
        p.enter("east_exit");
        p.assertSpawn("M04", "player");
        assertFalse(p.game.runtime().movement().positions().containsKey("liuqinghe"));
        if (dock) {
            p.talkRegion("dock_investigation", "dock_evidence_before");
            p.flag("dock_investigated");
        }
        p.door("warehouse_door", "M05", "player");
        assertEquals(priorScopes, p.game.snapshot().leaderScopes());
        assertTrue(p.game.runtime().movement().positions().containsKey("shortknife"));
        assertTrue(p.game.runtime().movement().positions().containsKey("club"));
        assertFalse(p.game.runtime().movement().positions().containsKey("liuqinghe"));
        assertEquals(dock, p.game.runtime().progress().flag("dock_investigated"));
        assertEquals(pharmacy, p.game.runtime().progress().flag("pharmacy_investigated"));
        p.checkpoint(8);
        beforeWarehouseBattle.accept(p);
        var encounterRegion = p.game.runtime().map().regions().get("warehouse_battle").tiles();
        assertEquals(70, encounterRegion.size());
        assertEquals(List.of(new GameSession.Marker("chapter_hired", "仓房里的两名男子", encounterRegion)),
            p.game.markers());
        assertTrue(EncounterMarkerProjection.collect(p.game, p.art).isEmpty());
        String branch = "warehouse_battle_" + (dock ? (pharmacy ? "both" : "dock") : (pharmacy ? "pharmacy" : "none"));
        p.enter("warehouse_battle");
        p.expectEvent(branch);
        p.drain(runtime -> assertTrue(EncounterMarkerProjection.collect(p.game, p.art).isEmpty()));
        assertEquals(GameSession.Mode.BATTLE, p.game.mode());
        assertEquals("chapter_hired", p.game.runtime().battleRequest().encounterId());
        assertFalse(p.game.runtime().progress().flag("warehouse_resolved"));
        assertFalse(p.game.canSave());
        long silver = p.game.silver();
        var bag = p.game.bag();
        p.fight(true);
        assertEquals(GameSession.Mode.EXPLORING, p.game.mode());
        assertFalse(p.game.runtime().progress().flag("warehouse_resolved"));
        assertNotNull(p.game.runtime().dialogue());
        assertTrue(p.game.markers().isEmpty(), "Battle cue must not reappear in post-victory dialogue");
        p.drain(runtime -> assertTrue(EncounterMarkerProjection.collect(p.game, p.art).isEmpty()));
        p.flag("warehouse_resolved");
        assertTrue(p.game.markers().isEmpty());
        p.flag("copper_token_acquired");
        p.flag("compensation_held");
        assertMainAndSideItems(p, sideItems, "copper_token", "medical_compensation");
        assertEquals(priorScopes, p.game.snapshot().leaderScopes());
        assertFalse(p.game.runtime().movement().positions().containsKey("shortknife"));
        assertFalse(p.game.runtime().movement().positions().containsKey("club"));
        assertEquals(silver, p.game.silver());
        assertEquals(bag, p.game.bag());
        assertEquals(priorExperience + 12, p.game.experience());
        assertTrue(p.game.runtime().progress().completedOnce().contains(new EventKey("M05", branch)));
        assertEquals(1, p.game.runtime().progress().completedOnce().stream()
            .filter(e -> e.mapId().equals("M05") && e.eventId().startsWith("warehouse_battle_")).count());
        if (checkpoints) {
            p.checkpoint(9);
            p.roundTrip(directory.resolve("warehouse.sav"));
            p.flag("warehouse_resolved");
            p.door("exit_to_m04", "M04", "from_warehouse");
            p.door("warehouse_door", "M05", "player");
            assertFalse(p.game.runtime().movement().positions().containsKey("shortknife"));
            assertFalse(p.game.runtime().movement().positions().containsKey("club"));
            p.enter("warehouse_battle");
            assertEquals(GameSession.Mode.EXPLORING, p.game.mode());
            assertNull(p.game.runtime().activeEvent());
            p.talkRegion("red_stamp_paper", "packaging_paper");
            p.flag("warehouse_packaging_investigated");
        }
        p.door("exit_to_m04", "M04", "from_warehouse");
        p.enter("west_exit");
        p.assertSpawn("M01", "from_m04");
        if (checkpoints) {
            p.touchEvent("chapter_exit", "chapter_exit_locked_package");
            assertFalse(p.game.completed());
        }
        p.door("inn_door", "M02", "player");
        assertFalse(p.game.runtime().movement().positions().containsKey("liuqinghe"));
        p.repeatDialogue("innkeeper", "npc_innkeeper_after_warehouse", "仓房");
        if (checkpoints) {
            verifyBedsidePositions(p);
        }
        p.interactActor("xuyan");
        p.expectEvent("compensation_delivery");
        var speakers = new HashSet<String>();
        p.drain(runtime -> {
            var line = runtime.dialogue();
            if (line != null && !line.speaker().equals("许砚")) {
                assertTrue(runtime.locked("liuqinghe"));
                var who = runtime.movement().position(line.speaker().equals("沈舟") ? "player" : "liuqinghe");
                assertEquals(1, Math.abs(who.x() - 6) + Math.abs(who.y() - 12));
                assertEquals(who.x() == 6 ? Direction.DOWN : who.x() < 6 ? Direction.LEFT : Direction.RIGHT,
                    runtime.facing("xuyan"));
                speakers.add(line.speaker());
            }
        });
        assertEquals(Set.of("沈舟", "柳清禾"), speakers);
        assertFalse(p.game.runtime().movement().positions().containsKey("liuqinghe"));
        p.flag("compensation_delivered");
        assertMainAndSideItems(p, sideItems, "copper_token");
        assertEquals(priorScopes, p.game.snapshot().leaderScopes());
        assertEquals(silver, p.game.silver());
        if (checkpoints) {
            p.roundTrip(directory.resolve("compensation-delivered.sav"));
        }
        p.interactActor("xuyan");
        p.expectEvent("package_transfer");
        for (int i = 0; i < 32 && p.game.runtime().prop() == null; i++) {
            if (p.game.runtime().dialogue() == null) {
                p.update(Playthrough.STEP, RuntimeCoordinator.Input.NONE);
                continue;
            }
            assertNotNull(p.game.runtime().dialogue());
            p.update(0, new RuntimeCoordinator.Input(null, null, false, true, List.of()));
        }
        assertNotNull(p.game.runtime().prop());
        assertEquals("信件", p.game.runtime().prop().title());
        assertFalse(p.game.runtime().progress().flag("package_transferred"));
        assertFalse(p.game.canSave());
        p.drain();
        p.flag("package_transferred");
        assertFalse(p.game.runtime().progress().flag("urgent_report_received"));
        assertEquals("回临溪客栈，到询问桌旁按 E，与柳清禾商议行程。", p.game.objective());
        p.repeatDialogue("xuyan", "npc_xuyan_letter_entrusted", "信就拜托二位了。往后的路，你们商量着走吧。");
        p.repeatDialogue("innkeeper", "npc_innkeeper_waiting_report", "那边桌子空着，二位坐下慢慢商量吧。");
        assertMainAndSideItems(p, sideItems, "copper_token", "letter");
        assertEquals(priorScopes, p.game.snapshot().leaderScopes());
        assertEquals(silver, p.game.silver());
        if (checkpoints) {
            p.door("exit_to_m01", "M01", "from_inn");
            p.enter("chapter_exit");
            p.expectEvent("chapter_exit_locked_report");
            assertEquals("临走前，先回客栈商量一下接下来的行程吧。", p.game.runtime().dialogue().text());
            p.drain();
            assertFalse(p.game.completed());
            p.door("inn_door", "M02", "player");
        }
        assertFalse(p.game.runtime().movement().positions().containsKey("messenger"));
        p.interactRegion("inquiry_table");
        p.expectEvent("urgent_report");
        assertTrue(p.game.runtime().movement().positions().containsKey("messenger"));
        assertTrue(p.game.runtime().locked("messenger"));
        p.drain();
        p.flag("urgent_report_received");
        p.flag("package_transferred");
        assertTrue(p.game.objective().contains("与许砚交谈"));
        p.repeatDialogue("innkeeper", "npc_innkeeper_after_report", "许砚");
        assertFalse(p.game.runtime().movement().positions().containsKey("messenger"));
        assertFalse(p.game.runtime().locked("messenger"));
        if (checkpoints) {
            p.door("exit_to_m01", "M01", "from_inn");
            p.touchEvent("chapter_exit", "chapter_exit_locked_care");
            assertFalse(p.game.completed());
            p.door("inn_door", "M02", "player");
        }
        p.talkActor("xuyan", "care_arrangement");
        p.flag("care_arranged");
        p.repeatDialogue("xuyan", "npc_xuyan_after_care", "叶掌门");
        p.repeatDialogue("innkeeper", "npc_innkeeper_after_care", "照料");
        if (checkpoints) {
            p.roundTrip(directory.resolve("care-arranged.sav"));
            p.repeatDialogue("xuyan", "npc_xuyan_after_care", "叶掌门");
            p.repeatDialogue("innkeeper", "npc_innkeeper_after_care", "照料");
        }
        p.door("exit_to_m01", "M01", "from_inn");
        assertMainAndSideItems(p, sideItems, "copper_token", "letter");
        assertEquals(priorScopes, p.game.snapshot().leaderScopes());
        if (lateSideQuest) {
            String objective = p.game.objective();
            assertSide(p, TaskState.NOT_STARTED, "", Set.of());
            p.talkActor("kite_child", "kite_child_request");
            p.enter("east_exit");
            p.retrieveKite();
            p.enter("west_exit");
            assertSide(p, TaskState.ACTIVE, "把旧纸鸢交还梁婶。", Set.of("paper_kite"));
            assertEquals(objective, p.game.objective());
        }
        if (checkpoints) {
            p.enter("chapter_exit");
            p.expectEvent("chapter_finish");
            for (int i = 0; i < 32 && p.game.runtime().choicePrompt() == null; i++) {
                assertNotNull(p.game.runtime().dialogue());
                p.update(0, new RuntimeCoordinator.Input(null, null, false, true, List.of()));
            }
            assertNotNull(p.game.runtime().choicePrompt());
            p.update(0, new RuntimeCoordinator.Input(null, null, false, false, List.of(), true));
            assertEquals(GameSession.Mode.EXPLORING, p.game.mode());
            assertFalse(p.game.completed());
            assertTrue(p.game.canSave());
            assertFalse(p.game.runtime().progress().completedOnce().contains(new EventKey("M01", "chapter_finish")));
            p.assertTrialLeader();
            assertEquals(priorScopes, p.game.snapshot().leaderScopes());
            assertEquals(new TilePosition(44, 14), p.player());
            assertFalse(p.game.runtime().movement().positions().containsKey("liuqinghe"));
            assertEquals(com.valuetodays.rpgnext.core.content.SceneEnvironment.Weather.LIGHT_RAIN,
                p.game.environment().weather());
        }
    }

    /** F09: all six playtest fixes coexist in one installed current journey, with real input and disk saves. */
    @Test void installedV22CompletesConsolidatedPlaytestRouteAndEnding() throws Exception {
        Path home = directory.resolve("F09 安装内容");
        String revision = ContentInstallation.initialize(home);
        assertEquals("chapter-01-classified-v22", revision);
        consolidatedRoute(new Playthrough(StoryContentBundle.load(ContentInstallation.resolve(home))), false, false);
        assertEquals(revision, Files.readString(home.resolve("active.txt")).strip());
    }

    @Test void b5ConsolidatedRouteAndEnding() throws Exception {
        String external = System.getenv("RPG_NEXT_B5_PACK");
        StoryContentBundle bundle;
        if (external == null || external.isBlank()) {
            bundle = ExternalPresentationCandidateTest.candidate(directory.resolve("B5a 累计候选"));
        } else {
            bundle = StoryContentBundle.load(Path.of(external));
        }
        assertEquals("chapter-01-art-d26-09c3-b5a", bundle.manifest().revision());
        assertEquals("objects/white-edge.png", bundle.staticImages().require("white_edge_herb").path());
        consolidatedRoute(new Playthrough(bundle), true, false);
        System.out.println("B5_ROUTE_PASS " + bundle.manifest().revision());
    }

    @Test void integratedChapterFromLocalArtToEnding() throws Exception {
        var bundle = IntegratedPlaytestTest.assembled(directory);
        consolidatedRoute(new Playthrough(bundle), true, true);
        System.out.println("INTEGRATED_ROUTE_PASS " + bundle.manifest().revision());
    }

    @Test void presentationCandidateCompletesConsolidatedRouteAndEnding() throws Exception {
        String external = System.getenv("RPG_NEXT_D_PACK");
        var bundle = external == null || external.isBlank()
            ? QuestHandoffTest.presentationCandidate(directory.resolve("D 表现候选"))
            : StoryContentBundle.load(Path.of(external));
        assertEquals("chapter-01-art-d26-09c3-d", bundle.manifest().revision());
        consolidatedRoute(new Playthrough(bundle), true, true);
        System.out.println("D_ROUTE_PASS " + bundle.manifest().revision());
    }

    @Test void arrivalCandidateCompletesConsolidatedRouteAndEnding() throws Exception {
        String external = System.getenv("RPG_NEXT_C24_PACK");
        var bundle = external == null || external.isBlank()
            ? QuestHandoffTest.arrivalCandidate(directory.resolve("C24 跨图候选"))
            : StoryContentBundle.load(Path.of(external));
        assertEquals("chapter-01-art-d26-09c3-c24", bundle.manifest().revision());
        consolidatedRoute(new Playthrough(bundle), true, true);
        System.out.println("C24_ROUTE_PASS " + bundle.manifest().revision());
    }

    @Test void cCandidateCompletesConsolidatedRouteAndEnding() throws Exception {
        String external = System.getenv("RPG_NEXT_C_PACK");
        var bundle = external == null || external.isBlank()
            ? QuestHandoffTest.candidate(directory.resolve("C 累计候选"))
            : StoryContentBundle.load(Path.of(external));
        assertEquals("chapter-01-art-d26-09c3-c", bundle.manifest().revision());
        consolidatedRoute(new Playthrough(bundle), true, true);
        System.out.println("C_ROUTE_PASS " + bundle.manifest().revision());
    }

    static Map<Integer, GameSave> replayCheckpoints(StoryContentBundle bundle, Path work) throws Exception {
        var route = new ChapterOnePlaythroughTest();
        route.directory = Files.createDirectory(work);
        var player = new Playthrough(bundle);
        player.checkpointDirectory = route.directory;
        route.consolidatedRoute(player, true, true);
        return Map.copyOf(player.checkpointSaves);
    }

    private void consolidatedRoute(Playthrough p, boolean candidate, boolean childFirst) throws Exception {
        playToExit(p, true, true, true, false, trial -> {
            assertFalse(trial.game.runtime().progress().flag("pharmacy_investigated"));
            assertEquals(0, trial.game.silver());
            trial.game.drainResourceFeedback();
            trial.door("exit_to_m01", "M01", "from_pharmacy");
            trial.checkpoint(5);
            trial.interactActorFrom("q02_customer", Direction.UP);
            trial.expectEvent("q02_start");
            var walked = new ArrayList<TilePosition>();
            var firstLine = new boolean[1];
            var goal = new TilePosition(23, 20);
            trial.drain(runtime -> {
                var companion = runtime.movement().positions().get("liuqinghe");
                if (companion != null && !firstLine[0]) {
                    if (walked.isEmpty()) {
                        var leader = trial.player();
                        assertEquals(1, Math.abs(leader.x() - companion.x()) + Math.abs(leader.y() - companion.y()));
                        assertNotEquals(goal, companion);
                        assertNull(runtime.dialogue());
                    } else {
                        var previous = walked.getLast();
                        assertTrue(Math.abs(previous.x() - companion.x()) + Math.abs(previous.y() - companion.y()) <= 1);
                    }
                    walked.add(companion);
                }
                if (runtime.dialogue() != null && !firstLine[0]) {
                    assertEquals("前些日子还只要三十文，怎么今日就要五十文了？", runtime.dialogue().text());
                    assertEquals(goal, companion);
                    assertNull(runtime.movement().process("liuqinghe"));
                    assertEquals(Direction.RIGHT, runtime.facing("liuqinghe"));
                    firstLine[0] = true;
                }
            });
            assertTrue(firstLine[0]);
            assertTrue(walked.stream().distinct().count() >= 2);
            assertMedicineStage(trial, MedicineStage.STARTED);
            assertFalse(trial.game.runtime().movement().positions().containsKey("liuqinghe"));

            // The pending left-hand dialogue must not steal the separate right-hand shop.
            trial.door("pharmacy_door", "M03", "player");
            assertEquals(List.of("herbalist_shop"), trial.game.shopMarkers().stream().map(m -> m.eventId()).toList());
            trial.approachInteractionTiles(trial.game.shopMarkers().getFirst().tiles());
            assertNotNull(trial.game.shopMarkers().getFirst().readyTile());
            trial.interactRegion("pharmacy_shop");
            assertEquals(GameSession.Mode.SHOP, trial.game.mode());
            assertEquals("青溪药铺", trial.game.shop().name());
            assertEquals(Set.of("herb", "tonic", "antidote"), trial.game.shop().prices().keySet());
            assertTrue(trial.game.shopMarkers().isEmpty());
            assertThrows(IllegalArgumentException.class, () -> trial.game.trade("sword", false, 1));
            assertTrue(trial.game.drainResourceFeedback().isEmpty());
            trial.game.trade("herb", false, 1);
            assertEquals(List.of(ResourceFeedback.money(2)), trial.game.drainResourceFeedback());
            trial.game.closeShop();
            trial.door("exit_to_m01", "M01", "from_pharmacy");
            assertTrue(trial.game.shopMarkers().isEmpty());
            trial.door("equipment_shop_door", "M09", "player");
            assertEquals(List.of("equipment_shop"), trial.game.shopMarkers().stream().map(m -> m.eventId()).toList());
            trial.interactRegion("equipment_shop");
            assertEquals("青溪装备铺", trial.game.shop().name());
            assertEquals(Set.of("sword", "coat", "shoes", "charm"), trial.game.shop().prices().keySet());
            assertThrows(IllegalArgumentException.class, () -> trial.game.trade("herb", true, 1));
            assertTrue(trial.game.drainResourceFeedback().isEmpty());
            trial.game.trade("sword", false, 1);
            assertEquals(List.of(ResourceFeedback.money(9)), trial.game.drainResourceFeedback());
            trial.game.trade("shoes", true, 1);
            assertEquals(List.of(ResourceFeedback.money(-10)), trial.game.drainResourceFeedback());
            assertEquals(1, trial.game.silver());
            trial.game.closeShop();
            trial.door("exit_equipment_shop", "M01", "from_equipment_shop");

            trial.door("pharmacy_door", "M03", "player");
            assertDoesNotThrow(() -> f09LeftCounter(trial, false, false, "q02_confirm"));
            assertTrue(trial.game.shopMarkers().isEmpty());
            trial.drain();
            assertMedicineStage(trial, MedicineStage.CONFIRMED);
            assertFalse(trial.game.runtime().progress().flag("pharmacy_investigated"));
            trial.door("exit_to_m01", "M01", "from_pharmacy");
            trial.talkActor("net_mender", "q02_clue");
            trial.door("east_exit", "M04", "player");
            if (candidate) {
                assertEquals(1, trial.game.visibleMapObjects().size());
                assertEquals("white_edge_herb", trial.game.visibleMapObjects().getFirst().imageId());
            }
            trial.talkRegion("q02_herb", "q02_collect");
            assertTrue(trial.game.visibleMapObjects().isEmpty());
            trial.door("west_exit", "M01", "from_m04");
            trial.door("pharmacy_door", "M03", "player");
            assertMedicineStage(trial, MedicineStage.COLLECTED);
            assertRealGuide(trial);

            advanceFamilyFromPharmacy(trial, FamilyStage.HELD);
            assertEquals(List.of(MEDICINE_SCOPE, FAMILY_SCOPE), trial.game.snapshot().leaderScopes());
            trial.door("exit_to_m01", "M01", "from_pharmacy");
            trial.enterElderHome();
            assertFalse(trial.game.runtime().movement().positions().containsKey("elder"));
            assertEquals(Set.of("q02_herb", "q03_letter"), storyItemIds(trial));
            assertDoesNotThrow(() -> trial.roundTrip(directory.resolve("f09-empty-home.sav")));
            trial.leaveElderHome();
            trial.talkActor("kite_child", "kite_child_request");
            trial.door("east_exit", "M04", "player");
            trial.checkpoint(6);
            trial.retrieveKite();
            trial.door("west_exit", "M01", "from_m04");
            trial.door("inn_door", "M02", "player");
            assertDoesNotThrow(() -> kitchenRoundTrip(trial, directory.resolve("f09-three-items-kitchen.sav")));
            assertEquals(Set.of("q02_herb", "q03_letter", "paper_kite"), storyItemIds(trial));
            trial.door("exit_to_m01", "M01", "from_inn");
            trial.game.drainResourceFeedback();
            trial.talkActor(childFirst ? "kite_child" : "aunt", "kite_child_return");
            assertEquals(List.of(ResourceFeedback.money(5)), trial.game.drainResourceFeedback());
            assertEquals(6, trial.game.silver());
            trial.talkActor("aunt", "aunt_kite");
            trial.door("pharmacy_door", "M03", "player");
        });
        assertMainAndSideItems(p, Set.of("q02_herb", "q03_letter", "medicine_package"), "copper_token", "letter");
        assertEquals(List.of(MEDICINE_SCOPE, FAMILY_SCOPE), p.game.snapshot().leaderScopes());
        p.roundTrip(directory.resolve("f09-post-main.sav"));
        p.talkActor("zhou", "zhou_medicine");
        p.talkActor("aunt", "aunt_medicine_report");
        assertSide(p, TaskState.COMPLETE, "", Set.of());
        p.game.drainResourceFeedback();
        if (p.observer != null) {
            cancelRepair(p, 6);
        }
        p.talkActor("zhou", "kite_repair_pay");
        assertEquals(4, p.game.silver());
        assertEquals(List.of(ResourceFeedback.money(-2)), p.game.drainResourceFeedback());
        p.roundTrip(directory.resolve("f09-repair-paid.sav"));
        assertTrue(p.game.drainResourceFeedback().isEmpty());
        p.talkActor("aunt", "kite_repair_tell");
        assertEquals(TaskState.COMPLETE, repairTask(p).state());

        p.door("pharmacy_door", "M03", "player");
        f09LeftCounter(p, true, candidate, "q02_deliver");
        p.drain();
        assertMedicineStage(p, MedicineStage.DELIVERED);
        p.door("exit_to_m01", "M01", "from_pharmacy");
        p.talkActor("q02_customer", "q02_thanks");
        assertMedicineStage(p, MedicineStage.THANKED);
        assertEquals(List.of(FAMILY_SCOPE), p.game.snapshot().leaderScopes());
        p.checkpoint(7);
        deliverAndReportFamily(p, true);
        assertTrue(p.game.snapshot().leaderScopes().isEmpty());
        assertEquals("char_a", p.game.mapLeaderIdentity().orElseThrow());
        assertEquals(4, p.game.silver());
        assertMainAndSideItems(p, Set.of(), "copper_token", "letter");
        p.checkpoint(10);
        finishChapter(p, true, Set.of("M01", "M02", "M03", "M04", "M05", "M07", "M08", "M09"));
        p.roundTrip(directory.resolve("f09-ending.sav"));
        assertEquals(GameSession.Mode.ENDING, p.game.mode());
        assertTrue(p.game.completed());
        assertMedicineStage(p, MedicineStage.THANKED);
        assertFamilyStage(p, FamilyStage.REPORTED);
        assertSide(p, TaskState.COMPLETE, "", Set.of());
        assertEquals(TaskState.COMPLETE, repairTask(p).state());
        assertEquals(4, p.game.silver());
        assertMainAndSideItems(p, Set.of(), "copper_token", "letter");
        assertTrue(p.game.drainResourceFeedback().isEmpty());
    }

    // Natural left-side floor and solid edge input, not invisible region-guided navigation.
    private void f09LeftCounter(Playthrough p, boolean edge, boolean cleared, String event) throws Exception {
        assertEquals(new TilePosition(8, 2), p.player());
        for (int i = 0; i < 3; i++) {
            p.press(Direction.RIGHT);
        }
        for (int i = 0; i < (edge ? 6 : 5); i++) {
            p.press(Direction.UP);
        }
        if (edge) {
            p.press(Direction.RIGHT);
            if (cleared) {
                p.press(Direction.UP);
            }
        }
        var origin = edge ? new TilePosition(cleared ? 12 : 11, 8) : new TilePosition(11, 7);
        var facing = edge && !cleared ? Direction.RIGHT : Direction.UP;
        assertEquals(origin, p.player());
        assertEquals(facing, p.game.runtime().facing("player"));
        p.roundTrip(directory.resolve("f09-before-" + event + ".sav"));
        assertEquals(origin, p.player());
        assertEquals(facing, p.game.runtime().facing("player"));
        p.interact();
        p.expectEvent(event);
    }

    private enum MedicineStage { NONE, STARTED, CONFIRMED, CLUE, COLLECTED, DELIVERED, THANKED }

    @Test void onlyKiteQuestThenMainChapterFinishes() throws Exception {
        runCompletedSideOrder(true, false, false);
    }

    @Test void onlyMedicineQuestThenMainChapterFinishes() throws Exception {
        runCompletedSideOrder(false, true, false);
    }

    @Test void medicineThenKiteThenMainChapterFinishes() throws Exception {
        runCompletedSideOrder(true, true, false);
    }

    @Test void kiteThenMedicineThenMainChapterFinishes() throws Exception {
        runCompletedSideOrder(true, true, true);
    }

    private void runCompletedSideOrder(boolean kite, boolean medicine, boolean kiteFirst) throws Exception {
        var p = new Playthrough();
        playToExit(p, true, true, true, false, trial -> {
            var bag = trial.game.bag();
            long silver = trial.game.silver();
            long xp = trial.game.experience();
            String mainGoal = trial.game.objective();
            if (kite && kiteFirst) {
                completeKiteFromPharmacy(trial);
            }
            if (medicine) {
                long before = trial.game.silver();
                advanceMedicineFromPharmacy(trial, MedicineStage.THANKED);
                assertEquals(before, trial.game.silver());
            }
            if (kite && !kiteFirst) {
                completeKiteFromPharmacy(trial);
            }
            assertEquals(mainGoal, trial.game.objective());
            assertEquals(bag, trial.game.bag());
            assertEquals(xp, trial.game.experience());
            assertEquals(silver + (kite ? 5 : 0), trial.game.silver());
            assertEquals(Set.of(), storyItemIds(trial));
            assertMedicineStage(trial, medicine ? MedicineStage.THANKED : MedicineStage.NONE);
            assertSide(trial, kite ? TaskState.COMPLETE : TaskState.NOT_STARTED, "", Set.of());
            assertTrue(trial.game.snapshot().leaderScopes().isEmpty());
            assertDoesNotThrow(() -> trial.roundTrip(directory.resolve("completed-sides.sav")));
        });
        finishChapter(p, kite);
        assertMedicineStage(p, medicine ? MedicineStage.THANKED : MedicineStage.NONE);
        assertSide(p, kite ? TaskState.COMPLETE : TaskState.NOT_STARTED, "", Set.of());
        assertMainAndSideItems(p, Set.of(), "copper_token", "letter");
        assertTrue(p.game.snapshot().leaderScopes().isEmpty());
        p.roundTrip(directory.resolve("complete-ending.sav"));
        assertEquals(GameSession.Mode.ENDING, p.game.mode());
        assertMedicineStage(p, medicine ? MedicineStage.THANKED : MedicineStage.NONE);
    }

    @Test void interleavedKiteMedicineAndMainBattleRetainBothItemsAndGuideUntilDelivery() throws Exception {
        var p = new Playthrough();
        playToExit(p, true, true, true, false, trial -> {
            var bag = trial.game.bag();
            long silver = trial.game.silver();
            long xp = trial.game.experience();
            String mainGoal = trial.game.objective();
            advanceMedicineFromPharmacy(trial, MedicineStage.CLUE);
            assertMedicineStage(trial, MedicineStage.CLUE);
            trial.door("exit_to_m01", "M01", "from_pharmacy");
            trial.talkActor("kite_child", "kite_child_request");
            assertRealGuide(trial);
            trial.door("east_exit", "M04", "player");
            trial.talkRegion("q02_herb", "q02_collect");
            assertRealGuide(trial);
            trial.retrieveKite();
            assertRealGuide(trial);
            assertMedicineStage(trial, MedicineStage.COLLECTED);
            assertEquals(Set.of("paper_kite", "q02_herb"), storyItemIds(trial));
            assertDoesNotThrow(() -> trial.roundTrip(directory.resolve("both-held-east-bank.sav")));
            trial.door("west_exit", "M01", "from_m04");
            trial.talkActor("aunt", "kite_child_return");
            assertEquals(silver + 5, trial.game.silver());
            trial.talkActor("aunt", "aunt_kite");
            assertEquals(Set.of("medicine_package", "q02_herb"), storyItemIds(trial));
            assertRealGuide(trial);
            assertSide(trial, TaskState.ACTIVE, "将梁婶托付的药包交给周师傅。", Set.of("medicine_package"));
            trial.door("pharmacy_door", "M03", "player");
            assertEquals(mainGoal, trial.game.objective());
            assertEquals(bag, trial.game.bag());
            assertEquals(xp, trial.game.experience());
            assertDoesNotThrow(() -> trial.roundTrip(directory.resolve("both-held-before-main.sav")));
        });
        // Neither side quest is finished, including through the actual warehouse battle and inn scenes.
        assertRealGuide(p);
        assertMedicineStage(p, MedicineStage.COLLECTED);
        assertSide(p, TaskState.ACTIVE, "将梁婶托付的药包交给周师傅。", Set.of("medicine_package"));
        assertMainAndSideItems(p, Set.of("medicine_package", "q02_herb"), "copper_token", "letter");
        p.roundTrip(directory.resolve("both-held-after-main.sav"));
        var bag = p.game.bag();
        long silver = p.game.silver();
        long xp = p.game.experience();
        String mainGoal = p.game.objective();
        p.talkActor("zhou", "zhou_medicine");
        p.talkActor("aunt", "aunt_medicine_report");
        assertSide(p, TaskState.COMPLETE, "", Set.of());
        assertRealGuide(p);
        p.talkActor("zhou", "kite_repair_pay");
        p.talkActor("aunt", "kite_repair_tell");
        assertEquals(TaskState.COMPLETE, repairTask(p).state());
        assertEquals(silver - 2, p.game.silver());
        assertRealGuide(p);
        p.door("pharmacy_door", "M03", "player");
        p.talkRegion("q02_counter", "q02_deliver");
        assertMedicineStage(p, MedicineStage.DELIVERED);
        assertTrue(p.game.snapshot().leaderScopes().isEmpty());
        p.door("exit_to_m01", "M01", "from_pharmacy");
        p.talkActor("q02_customer", "q02_thanks");
        assertMedicineStage(p, MedicineStage.THANKED);
        assertMainAndSideItems(p, Set.of(), "copper_token", "letter");
        assertEquals(bag, p.game.bag());
        assertEquals(silver - 2, p.game.silver());
        assertEquals(xp, p.game.experience());
        assertEquals(mainGoal, p.game.objective());
        p.repeatDialogue("q02_customer", "npc_q02_customer_delivered", "药拿到了");
        p.repeatDialogue("q02_clerk", "npc_q02_clerk_delivered", "货还在路上");
        p.repeatDialogue("aunt", "npc_aunt_kite_repair_arranged", "纸鸢");
        finishChapter(p, true);
        p.roundTrip(directory.resolve("interleaved-ending.sav"));
        assertEquals(GameSession.Mode.ENDING, p.game.mode());
        assertMedicineStage(p, MedicineStage.THANKED);
        assertSide(p, TaskState.COMPLETE, "", Set.of());
    }

    @Test void unfinishedMedicineAtEveryStableStageDoesNotBlockEndingOrConsumeQuestItem() throws Exception {
        for (var stop : List.of(MedicineStage.STARTED, MedicineStage.CONFIRMED, MedicineStage.CLUE,
                MedicineStage.COLLECTED, MedicineStage.DELIVERED)) {
            var p = new Playthrough();
            playToExit(p, false, false, true, false, trial -> {
                advanceMedicineFromPharmacy(trial, stop);
                assertMedicineStage(trial, stop);
                assertDoesNotThrow(() -> trial.roundTrip(directory.resolve("unfinished-" + stop + ".sav")));
                assertMedicineStage(trial, stop);
            });
            assertMedicineStage(p, stop);
            if (stop == MedicineStage.CLUE || stop == MedicineStage.COLLECTED) {
                assertRealGuide(p);
            }
            var expected = stop == MedicineStage.COLLECTED ? Set.of("q02_herb") : Set.<String>of();
            assertMainAndSideItems(p, expected, "copper_token", "letter");
            // The ending confirmation was cancelled once by playToExit; no scope/item changed.
            finishChapter(p, false);
            assertMedicineStage(p, stop);
            assertMainAndSideItems(p, expected, "copper_token", "letter");
            assertTrue(p.game.snapshot().leaderScopes().isEmpty());
            assertEquals("char_a", p.game.mapLeaderIdentity().orElseThrow());
            p.roundTrip(directory.resolve("unfinished-ending-" + stop + ".sav"));
            assertEquals(GameSession.Mode.ENDING, p.game.mode());
            assertMedicineStage(p, stop);
            assertMainAndSideItems(p, expected, "copper_token", "letter");
            assertTrue(p.game.snapshot().leaderScopes().isEmpty());
        }
    }

    /** Real A–F input, stopped only at an authored stable boundary; returns to M03. */
    private static void advanceMedicineFromPharmacy(Playthrough p, MedicineStage stop) {
        assertEquals("M03", p.map());
        assertNotEquals(MedicineStage.NONE, stop);
        p.door("exit_to_m01", "M01", "from_pharmacy");
        p.talkActor("q02_customer", "q02_start");
        assertMedicineStage(p, MedicineStage.STARTED);
        p.door("pharmacy_door", "M03", "player");
        if (stop == MedicineStage.STARTED) {
            return;
        }
        p.talkRegion("q02_counter", "q02_confirm");
        assertMedicineStage(p, MedicineStage.CONFIRMED);
        if (stop == MedicineStage.CONFIRMED) {
            return;
        }
        p.door("exit_to_m01", "M01", "from_pharmacy");
        p.talkActor("net_mender", "q02_clue");
        assertMedicineStage(p, MedicineStage.CLUE);
        assertRealGuide(p);
        if (stop != MedicineStage.CLUE) {
            p.door("east_exit", "M04", "player");
            p.talkRegion("q02_herb", "q02_collect");
            assertMedicineStage(p, MedicineStage.COLLECTED);
            assertRealGuide(p);
            p.door("west_exit", "M01", "from_m04");
        }
        p.door("pharmacy_door", "M03", "player");
        if (stop == MedicineStage.CLUE || stop == MedicineStage.COLLECTED) {
            return;
        }
        p.talkRegion("q02_counter", "q02_deliver");
        assertMedicineStage(p, MedicineStage.DELIVERED);
        assertTrue(p.game.snapshot().leaderScopes().isEmpty());
        if (stop == MedicineStage.THANKED) {
            p.door("exit_to_m01", "M01", "from_pharmacy");
            p.talkActor("q02_customer", "q02_thanks");
            assertMedicineStage(p, MedicineStage.THANKED);
            p.door("pharmacy_door", "M03", "player");
        }
    }

    private static void completeKiteFromPharmacy(Playthrough p) {
        p.door("exit_to_m01", "M01", "from_pharmacy");
        p.talkActor("kite_child", "kite_child_request");
        p.door("east_exit", "M04", "player");
        p.retrieveKite();
        p.door("west_exit", "M01", "from_m04");
        p.talkActor("aunt", "kite_child_return");
        p.talkActor("aunt", "aunt_kite");
        p.talkActor("zhou", "zhou_medicine");
        p.talkActor("aunt", "aunt_medicine_report");
        assertSide(p, TaskState.COMPLETE, "", Set.of());
        p.door("pharmacy_door", "M03", "player");
    }

    private static void assertMedicineStage(Playthrough p, MedicineStage stage) {
        String[] flags = {"q02_started", "q02_confirmed", "q02_clue", "q02_collected", "q02_delivered", "q02_thanked"};
        EventKey[] events = {new EventKey("M01", "q02_start"), new EventKey("M03", "q02_confirm"),
            new EventKey("M01", "q02_clue"), new EventKey("M04", "q02_collect"),
            new EventKey("M03", "q02_deliver"), new EventKey("M01", "q02_thanks")};
        for (int i = 0; i < flags.length; i++) {
            assertEquals(stage.ordinal() > i, p.game.runtime().progress().flag(flags[i]), flags[i]);
            assertEquals(stage.ordinal() > i, p.game.runtime().progress().completedOnce().contains(events[i]), events[i].toString());
        }
        assertEquals(stage.ordinal() >= MedicineStage.COLLECTED.ordinal(), p.game.runtime().progress().flag("q02_identified"));
        assertEquals(stage != MedicineStage.NONE && stage.ordinal() < MedicineStage.DELIVERED.ordinal(),
            p.game.runtime().progress().flag("q02_customer_waiting_inside"));
        var task = p.game.storyTasks().stream().filter(t -> t.id().equals("q02")).findFirst().orElseThrow();
        assertFalse(task.main());
        assertEquals(stage == MedicineStage.NONE ? TaskState.NOT_STARTED
            : stage == MedicineStage.THANKED ? TaskState.COMPLETE : TaskState.ACTIVE, task.state());
        assertEquals(switch (stage) {
            case NONE, THANKED -> "";
            case STARTED -> "去药铺柜台左边询问掌柜。";
            case CONFIRMED -> "向修网村民询问白沿草的下落。";
            case CLUE -> "前往旧渡口东边寻找白沿草。";
            case COLLECTED -> "带白沿草回药铺柜台左边交给掌柜。";
            case DELIVERED -> "到药铺外与妇人告别。";
        }, task.objective());
        assertEquals(stage == MedicineStage.COLLECTED ? 1L : 0L,
            p.game.storyItems().stream().filter(item -> item.id().equals("q02_herb")).count());
    }

    private static void assertRealGuide(Playthrough p) {
        assertEquals("char_b", p.game.mapLeaderIdentity().orElseThrow());
        assertEquals(List.of(new com.valuetodays.rpgnext.core.content.GameSave.LeaderScope(
            "chapter01.q02.guide", "char_b")), p.game.snapshot().leaderScopes());
        assertFalse(p.game.runtime().movement().positions().containsKey("liuqinghe"));
    }

    private static Set<String> storyItemIds(Playthrough p) {
        var ids = p.game.storyItems().stream().map(item -> item.id()).toList();
        var unique = Set.copyOf(ids);
        assertEquals(ids.size(), unique.size(), "Duplicate story item");
        return unique;
    }

    private static void assertMainAndSideItems(Playthrough p, Set<String> sideItems, String... mainItems) {
        var expected = new HashSet<>(sideItems);
        expected.addAll(List.of(mainItems));
        assertEquals(expected, storyItemIds(p));
    }

    private enum FamilyStage { NONE, STARTED, INQUIRED, HELD, DELIVERED, REPORTED }

    private static final com.valuetodays.rpgnext.core.content.GameSave.LeaderScope FAMILY_SCOPE =
        new com.valuetodays.rpgnext.core.content.GameSave.LeaderScope("chapter01.q03.delivery", "char_a");
    private static final com.valuetodays.rpgnext.core.content.GameSave.LeaderScope MEDICINE_SCOPE =
        new com.valuetodays.rpgnext.core.content.GameSave.LeaderScope("chapter01.q02.guide", "char_b");

    @Test void familyLetterAloneAndDifferentCompletedSideOrdersFinishChapter() throws Exception {
        for (int order = 0; order < 3; order++) {
            final int route = order;
            var p = new Playthrough();
            playToExit(p, true, true, true, false, trial -> {
                var bag = trial.game.bag();
                long silver = trial.game.silver();
                long xp = trial.game.experience();
                String mainGoal = trial.game.objective();
                if (route == 2) {
                    completeKiteFromPharmacy(trial);
                    advanceMedicineFromPharmacy(trial, MedicineStage.THANKED);
                }
                advanceFamilyFromPharmacy(trial, FamilyStage.REPORTED);
                if (route == 1) {
                    advanceMedicineFromPharmacy(trial, MedicineStage.THANKED);
                    completeKiteFromPharmacy(trial);
                }
                assertFamilyStage(trial, FamilyStage.REPORTED);
                assertMedicineStage(trial, route == 0 ? MedicineStage.NONE : MedicineStage.THANKED);
                assertSide(trial, route == 0 ? TaskState.NOT_STARTED : TaskState.COMPLETE, "", Set.of());
                assertEquals(Set.of(), storyItemIds(trial));
                assertEquals(bag, trial.game.bag());
                assertEquals(silver + (route == 0 ? 0 : 5), trial.game.silver());
                assertEquals(xp, trial.game.experience());
                assertEquals(mainGoal, trial.game.objective());
                assertTrue(trial.game.snapshot().leaderScopes().isEmpty());
                assertDoesNotThrow(() -> trial.roundTrip(directory.resolve("family-order-" + route + ".sav")));
            });
            assertFamilyStage(p, FamilyStage.REPORTED);
            assertMainAndSideItems(p, Set.of(), "copper_token", "letter");
            finishChapter(p, route != 0);
            p.roundTrip(directory.resolve("family-order-ending-" + route + ".sav"));
            assertEquals(GameSession.Mode.ENDING, p.game.mode());
            assertFamilyStage(p, FamilyStage.REPORTED);
            assertMedicineStage(p, route == 0 ? MedicineStage.NONE : MedicineStage.THANKED);
            assertSide(p, route == 0 ? TaskState.NOT_STARTED : TaskState.COMPLETE, "", Set.of());
            assertMainAndSideItems(p, Set.of(), "copper_token", "letter");
            assertTrue(p.game.snapshot().leaderScopes().isEmpty());
        }
    }

    @Test void familyAndMedicineScopesOverlapInBothOrdersThroughMainAndKiteBattles() throws Exception {
        for (boolean familyFirst : List.of(true, false)) {
            var p = new Playthrough();
            var scopes = familyFirst ? List.of(FAMILY_SCOPE, MEDICINE_SCOPE) : List.of(MEDICINE_SCOPE, FAMILY_SCOPE);
            playToExit(p, true, true, true, false, trial -> {
                var bag = trial.game.bag();
                long silver = trial.game.silver();
                long xp = trial.game.experience();
                String mainGoal = trial.game.objective();
                if (familyFirst) {
                    advanceFamilyFromPharmacy(trial, FamilyStage.HELD);
                    assertEquals(List.of(FAMILY_SCOPE), trial.game.snapshot().leaderScopes());
                    collectMedicineWhileFamilyHeld(trial);
                } else {
                    advanceMedicineFromPharmacy(trial, MedicineStage.COLLECTED);
                    advanceFamilyFromPharmacy(trial, FamilyStage.HELD);
                }
                assertFamilyStage(trial, FamilyStage.HELD);
                assertMedicineStage(trial, MedicineStage.COLLECTED);
                assertEquals(scopes, trial.game.snapshot().leaderScopes());
                assertEquals(scopes.getLast().identity(), trial.game.mapLeaderIdentity().orElseThrow());
                trial.door("exit_to_m01", "M01", "from_pharmacy");
                trial.talkActor("kite_child", "kite_child_request");
                trial.door("east_exit", "M04", "player");
                trial.retrieveKite();
                assertEquals(Set.of("q03_letter", "q02_herb", "paper_kite"), storyItemIds(trial));
                assertEquals(scopes, trial.game.snapshot().leaderScopes());
                assertDoesNotThrow(() -> trial.roundTrip(directory.resolve("three-held-" + familyFirst + ".sav")));
                trial.door("west_exit", "M01", "from_m04");
                trial.door("inn_door", "M02", "player");
                assertDoesNotThrow(() -> kitchenRoundTrip(trial, directory.resolve("three-held-kitchen-" + familyFirst + ".sav")));
                assertEquals(Set.of("q03_letter", "q02_herb", "paper_kite"), storyItemIds(trial));
                assertEquals(scopes, trial.game.snapshot().leaderScopes());
                trial.door("exit_to_m01", "M01", "from_inn");
                trial.talkActor("aunt", "kite_child_return");
                trial.talkActor("aunt", "aunt_kite");
                assertEquals(Set.of("q03_letter", "q02_herb", "medicine_package"), storyItemIds(trial));
                assertEquals(silver + 5, trial.game.silver());
                assertEquals(bag, trial.game.bag());
                assertEquals(xp, trial.game.experience());
                assertEquals(mainGoal, trial.game.objective());
                trial.door("pharmacy_door", "M03", "player");
            });
            assertEquals(scopes, p.game.snapshot().leaderScopes());
            assertMainAndSideItems(p, Set.of("q03_letter", "q02_herb", "medicine_package"), "copper_token", "letter");
            p.roundTrip(directory.resolve("three-held-after-main-" + familyFirst + ".sav"));
            var bag = p.game.bag();
            long silver = p.game.silver();
            long xp = p.game.experience();
            String mainGoal = p.game.objective();
            p.talkActor("zhou", "zhou_medicine");
            p.talkActor("aunt", "aunt_medicine_report");
            assertSide(p, TaskState.COMPLETE, "", Set.of());
            assertEquals(scopes, p.game.snapshot().leaderScopes());
            // Deliberately remove the older, non-top scope first in both orders.
            if (familyFirst) {
                deliverAndReportFamily(p, true);
                assertRealGuide(p);
                finishMedicineFromVillage(p);
            } else {
                finishMedicineFromVillage(p);
                assertEquals(List.of(FAMILY_SCOPE), p.game.snapshot().leaderScopes());
                assertEquals("char_a", p.game.mapLeaderIdentity().orElseThrow());
                deliverAndReportFamily(p, true);
            }
            assertFamilyStage(p, FamilyStage.REPORTED);
            assertMedicineStage(p, MedicineStage.THANKED);
            assertTrue(p.game.snapshot().leaderScopes().isEmpty());
            assertEquals("char_a", p.game.mapLeaderIdentity().orElseThrow());
            assertMainAndSideItems(p, Set.of(), "copper_token", "letter");
            assertEquals(bag, p.game.bag());
            assertEquals(silver, p.game.silver());
            assertEquals(xp, p.game.experience());
            assertEquals(mainGoal, p.game.objective());
            p.roundTrip(directory.resolve("three-delivered-" + familyFirst + ".sav"));
            finishChapter(p, true, Set.of("M01", "M02", "M03", "M04", "M05", "M07", "M08"));
            p.roundTrip(directory.resolve("three-ending-" + familyFirst + ".sav"));
            assertEquals(GameSession.Mode.ENDING, p.game.mode());
            assertFamilyStage(p, FamilyStage.REPORTED);
            assertMedicineStage(p, MedicineStage.THANKED);
            assertSide(p, TaskState.COMPLETE, "", Set.of());
            assertMainAndSideItems(p, Set.of(), "copper_token", "letter");
        }
    }

    @Test void familyAtEveryStableStageCanFinishChapterWithoutInventingCompletion() throws Exception {
        for (var stop : List.of(FamilyStage.STARTED, FamilyStage.INQUIRED, FamilyStage.HELD, FamilyStage.DELIVERED)) {
            var p = new Playthrough();
            playToExit(p, false, false, true, false, trial -> {
                advanceFamilyFromPharmacy(trial, stop);
                assertFamilyStage(trial, stop);
                assertDoesNotThrow(() -> trial.roundTrip(directory.resolve("family-unfinished-" + stop + ".sav")));
            });
            assertFamilyStage(p, stop);
            var held = stop == FamilyStage.HELD ? Set.of("q03_letter") : Set.<String>of();
            assertMainAndSideItems(p, held, "copper_token", "letter");
            assertEquals(stop == FamilyStage.HELD ? List.of(FAMILY_SCOPE) : List.of(), p.game.snapshot().leaderScopes());
            finishChapter(p, false);
            assertFamilyStage(p, stop);
            assertMainAndSideItems(p, held, "copper_token", "letter");
            assertTrue(p.game.snapshot().leaderScopes().isEmpty());
            p.roundTrip(directory.resolve("family-unfinished-ending-" + stop + ".sav"));
            assertEquals(GameSession.Mode.ENDING, p.game.mode());
            assertFamilyStage(p, stop);
            assertMainAndSideItems(p, held, "copper_token", "letter");
            assertTrue(p.game.snapshot().leaderScopes().isEmpty());
        }
    }

    private static void advanceFamilyFromPharmacy(Playthrough p, FamilyStage stop) {
        assertEquals("M03", p.map());
        assertNotEquals(FamilyStage.NONE, stop);
        p.door("exit_to_m01", "M01", "from_pharmacy");
        p.startFamily();
        if (stop == FamilyStage.STARTED) {
            // Consume the two optional clues before the main driver's normal innkeeper reminders.
            p.talkActor("porter", "q03_porter_clue");
            p.door("inn_door", "M02", "player");
            p.talkActor("innkeeper", "q03_innkeeper_clue");
            p.door("exit_to_m01", "M01", "from_inn");
            p.flag("q03_porter_clue");
            p.flag("q03_innkeeper_clue");
        } else {
            p.talkActor("merchant", "q03_inquire");
            if (stop.ordinal() >= FamilyStage.HELD.ordinal()) {
                p.talkActor("merchant", "q03_accept");
                p.talkActor("merchant", "merchant_chat");
                p.repeatDialogue("merchant", "npc_q03_merchant_waiting", "信就托付给你们了");
            }
            if (stop.ordinal() >= FamilyStage.DELIVERED.ordinal()) {
                deliverAndReportFamily(p, stop == FamilyStage.REPORTED);
            }
        }
        assertFamilyStage(p, stop);
        p.door("pharmacy_door", "M03", "player");
    }

    private static void deliverAndReportFamily(Playthrough p, boolean report) {
        p.talkActor("elder", "q03_deliver");
        p.enterElderHome();
        p.talkActor("elder", "elder_chat");
        p.repeatDialogue("elder", "npc_q03_elder_delivered", "信我收着呢");
        p.leaveElderHome();
        assertFamilyStage(p, FamilyStage.DELIVERED);
        if (report) {
            p.talkActor("merchant", "q03_merchant_report");
            p.repeatDialogue("merchant", "npc_merchant_default", "受潮");
            assertFamilyStage(p, FamilyStage.REPORTED);
        }
    }

    private static void collectMedicineWhileFamilyHeld(Playthrough p) {
        assertFamilyStage(p, FamilyStage.HELD);
        assertEquals(List.of(FAMILY_SCOPE), p.game.snapshot().leaderScopes());
        p.door("exit_to_m01", "M01", "from_pharmacy");
        p.talkActor("q02_customer", "q02_start");
        p.door("pharmacy_door", "M03", "player");
        p.talkRegion("q02_counter", "q02_confirm");
        p.door("exit_to_m01", "M01", "from_pharmacy");
        p.talkActor("net_mender", "q02_clue");
        p.door("east_exit", "M04", "player");
        p.talkRegion("q02_herb", "q02_collect");
        p.door("west_exit", "M01", "from_m04");
        p.door("pharmacy_door", "M03", "player");
        assertMedicineStage(p, MedicineStage.COLLECTED);
        assertEquals(List.of(FAMILY_SCOPE, MEDICINE_SCOPE), p.game.snapshot().leaderScopes());
    }

    private static void finishMedicineFromVillage(Playthrough p) {
        p.door("pharmacy_door", "M03", "player");
        p.talkRegion("q02_counter", "q02_deliver");
        assertMedicineStage(p, MedicineStage.DELIVERED);
        p.door("exit_to_m01", "M01", "from_pharmacy");
        p.talkActor("q02_customer", "q02_thanks");
        assertMedicineStage(p, MedicineStage.THANKED);
    }

    private static void assertFamilyStage(Playthrough p, FamilyStage stage) {
        String[] flags = {"q03_started", "q03_inquired", "q03_letter_received", "q03_delivered", "q03_merchant_informed"};
        String[] events = {"q03_start", "q03_inquire", "q03_accept", "q03_deliver", "q03_merchant_report"};
        for (int i = 0; i < flags.length; i++) {
            assertEquals(stage.ordinal() > i, p.game.runtime().progress().flag(flags[i]), flags[i]);
            assertEquals(stage.ordinal() > i, p.game.runtime().progress().completedOnce()
                .contains(new EventKey(i == 0 ? "M08" : "M01", events[i])), events[i]);
        }
        assertEquals(stage.ordinal() >= FamilyStage.DELIVERED.ordinal(), p.game.runtime().progress().flag("q03_completed"));
        var task = p.game.storyTasks().stream().filter(t -> t.id().equals("q03")).findFirst().orElseThrow();
        assertFalse(task.main());
        assertEquals(stage == FamilyStage.NONE ? TaskState.NOT_STARTED
            : stage.ordinal() >= FamilyStage.DELIVERED.ordinal() ? TaskState.COMPLETE : TaskState.ACTIVE, task.state());
        assertEquals(switch (stage) {
            case NONE, DELIVERED, REPORTED -> "";
            case STARTED -> "向村内来往商旅打听老人的儿子。";
            case INQUIRED -> "再与商人交谈。";
            case HELD -> "把家书送给老人。";
        }, task.objective());
        assertEquals(stage == FamilyStage.HELD ? 1L : 0L,
            p.game.storyItems().stream().filter(item -> item.id().equals("q03_letter")).count());
    }

    private enum SideRoute { KITE, MEDICINE, FAMILY }

    @Test void remainingThreeQuestPermutationsAndPairOrdersFinishFullChapter() throws Exception {
        var routes = List.of(
            List.of(SideRoute.KITE, SideRoute.FAMILY, SideRoute.MEDICINE),
            List.of(SideRoute.MEDICINE, SideRoute.KITE, SideRoute.FAMILY),
            List.of(SideRoute.MEDICINE, SideRoute.FAMILY, SideRoute.KITE),
            List.of(SideRoute.FAMILY, SideRoute.KITE, SideRoute.MEDICINE),
            List.of(SideRoute.KITE, SideRoute.FAMILY),
            List.of(SideRoute.FAMILY, SideRoute.KITE),
            List.of(SideRoute.MEDICINE, SideRoute.FAMILY),
            List.of(SideRoute.FAMILY, SideRoute.MEDICINE));
        for (var route : routes) {
            var p = new Playthrough();
            String label = route.stream().map(Enum::name).collect(java.util.stream.Collectors.joining("-"));
            playToExit(p, true, true, true, false, trial -> {
                var done = new HashSet<SideRoute>();
                var bag = trial.game.bag();
                long silver = trial.game.silver();
                long xp = trial.game.experience();
                String mainGoal = trial.game.objective();
                for (var side : route) {
                    switch (side) {
                        case KITE -> completeKiteFromPharmacy(trial);
                        case MEDICINE -> advanceMedicineFromPharmacy(trial, MedicineStage.THANKED);
                        case FAMILY -> advanceFamilyFromPharmacy(trial, FamilyStage.REPORTED);
                    }
                    assertTrue(done.add(side));
                    assertCompletedSides(trial, done);
                    assertTrue(trial.game.snapshot().leaderScopes().isEmpty());
                    assertEquals("char_a", trial.game.mapLeaderIdentity().orElseThrow());
                    assertEquals(Set.of(), storyItemIds(trial));
                    assertEquals(bag, trial.game.bag());
                    assertEquals(silver + (done.contains(SideRoute.KITE) ? 5 : 0), trial.game.silver());
                    assertEquals(xp, trial.game.experience());
                    assertEquals(mainGoal, trial.game.objective());
                    assertDoesNotThrow(() -> trial.roundTrip(directory.resolve(label + "-" + side + ".sav")));
                }
            });
            var done = Set.copyOf(route);
            assertCompletedSides(p, done);
            assertMainAndSideItems(p, Set.of(), "copper_token", "letter");
            finishChapter(p, done.contains(SideRoute.KITE));
            p.roundTrip(directory.resolve(label + "-ending.sav"));
            assertEquals(GameSession.Mode.ENDING, p.game.mode());
            assertCompletedSides(p, done);
            assertMainAndSideItems(p, Set.of(), "copper_token", "letter");
            assertTrue(p.game.snapshot().leaderScopes().isEmpty());
        }
    }

    private static void assertCompletedSides(Playthrough p, Set<SideRoute> done) {
        assertSide(p, done.contains(SideRoute.KITE) ? TaskState.COMPLETE : TaskState.NOT_STARTED, "", Set.of());
        assertMedicineStage(p, done.contains(SideRoute.MEDICINE) ? MedicineStage.THANKED : MedicineStage.NONE);
        assertFamilyStage(p, done.contains(SideRoute.FAMILY) ? FamilyStage.REPORTED : FamilyStage.NONE);
    }

    @Test void installedCurrentEndingWithThreePendingSidesContinuesAndAllowsRealRevisit() throws Exception {
        Path home = directory.resolve("三支线 install");
        String revision = ContentInstallation.initialize(home);
        var installed = ContentInstallation.resolve(home);
        assertEquals(revision, installed.getFileName().toString());
        var old = new Playthrough(StoryContentBundle.load(installed));
        playToExit(old, true, true, true, false, ChapterOnePlaythroughTest::prepareThreePendingSides);
        assertThreePendingSides(old);
        assertEquals(List.of(FAMILY_SCOPE, MEDICINE_SCOPE), old.game.snapshot().leaderScopes());
        assertEquals("char_b", old.game.mapLeaderIdentity().orElseThrow());
        old.roundTrip(directory.resolve("three-pending-before-ending.sav"));
        finishChapter(old, true);
        assertEquals(GameSession.Mode.ENDING, old.game.mode());
        assertThreePendingSides(old);
        assertTrue(old.game.snapshot().leaderScopes().isEmpty());
        old.roundTrip(directory.resolve("three-pending-current-ending.sav"));
        var ending = old.game.snapshot();

        // Test-only continuation probe, not actual Chapter 02 or an update of the installed resource directory.
        Path source = directory.resolve("three-pending-continuation-probe");
        StoryContentBundle.exportBundled(source);
        Path chapter = source.resolve(StoryContentBundle.load(source).manifest().chapter());
        Files.writeString(chapter, continuationProbe(Files.readString(chapter)));
        var bundle = StoryContentBundle.load(source);
        var resumed = new Playthrough(bundle);
        resumed.game.restore(SaveFile.read(directory.resolve("three-pending-current-ending.sav")));
        resumed.speed();
        resumed.assertSpawn("M02", "player");
        assertFalse(resumed.game.canSave());
        resumed.drain();
        var arrived = resumed.game.snapshot();
        assertEquals(ending.characters(), arrived.characters());
        assertEquals(ending.bag(), arrived.bag());
        assertEquals(ending.silver(), arrived.silver());
        assertEquals(ending.world().flags(), arrived.world().flags());
        var history = new HashSet<>(ending.world().completedOnce());
        history.add(new EventKey("M02", "arrival"));
        assertEquals(history, arrived.world().completedOnce());
        assertThreePendingSides(resumed);
        assertTrue(arrived.leaderScopes().isEmpty());
        assertEquals("char_a", resumed.game.mapLeaderIdentity().orElseThrow());

        var live = new Playthrough(bundle);
        playToExit(live, true, true, true, false, ChapterOnePlaythroughTest::prepareThreePendingSides);
        finishChapter(live, true);
        assertEquals(arrived, live.game.snapshot());
        resumed.roundTrip(directory.resolve("three-pending-arrived.sav"));
        resumed.door("exit_to_m01", "M01", "from_inn");
        long silver = resumed.game.silver();
        long xp = resumed.game.experience();
        var bag = resumed.game.bag();
        var party = resumed.game.snapshot().characters();
        String mainGoal = resumed.game.objective();
        // Both long scopes were cleared by Chapter 01 completion; delivery must not revive them.
        deliverAndReportFamily(resumed, true);
        finishMedicineFromVillage(resumed);
        resumed.talkActor("aunt", "kite_child_return");
        resumed.talkActor("aunt", "aunt_kite");
        resumed.talkActor("zhou", "zhou_medicine");
        resumed.talkActor("aunt", "aunt_medicine_report");
        assertCompletedSides(resumed, Set.of(SideRoute.KITE, SideRoute.MEDICINE, SideRoute.FAMILY));
        assertMainAndSideItems(resumed, Set.of(), "copper_token", "letter");
        assertEquals(silver + 5, resumed.game.silver());
        assertEquals(xp, resumed.game.experience());
        assertEquals(bag, resumed.game.bag());
        assertEquals(party, resumed.game.snapshot().characters());
        assertEquals(mainGoal, resumed.game.objective());
        assertTrue(resumed.game.snapshot().leaderScopes().isEmpty());
        resumed.roundTrip(directory.resolve("three-pending-revisited.sav"));
        resumed.door("inn_door", "M02", "player");
        resumed.talkActor("innkeeper", "trial_end");
        assertEquals(GameSession.Mode.ENDING, resumed.game.mode());
        resumed.roundTrip(directory.resolve("three-pending-probe-ending.sav"));
        assertCompletedSides(resumed, Set.of(SideRoute.KITE, SideRoute.MEDICINE, SideRoute.FAMILY));
        assertMainAndSideItems(resumed, Set.of(), "copper_token", "letter");
        assertTrue(resumed.game.snapshot().leaderScopes().isEmpty());
        assertEquals(revision, Files.readString(home.resolve("active.txt")).strip());
    }

    private static void prepareThreePendingSides(Playthrough p) {
        advanceFamilyFromPharmacy(p, FamilyStage.HELD);
        collectMedicineWhileFamilyHeld(p);
        p.door("exit_to_m01", "M01", "from_pharmacy");
        p.talkActor("kite_child", "kite_child_request");
        p.door("east_exit", "M04", "player");
        p.retrieveKite();
        assertEquals(Set.of("paper_kite", "q02_herb", "q03_letter"), storyItemIds(p));
        assertEquals(List.of(FAMILY_SCOPE, MEDICINE_SCOPE), p.game.snapshot().leaderScopes());
        p.door("west_exit", "M01", "from_m04");
        p.door("pharmacy_door", "M03", "player");
    }

    private static void assertThreePendingSides(Playthrough p) {
        assertSide(p, TaskState.ACTIVE, "把旧纸鸢交还梁婶。", Set.of("paper_kite"));
        assertMedicineStage(p, MedicineStage.COLLECTED);
        assertFamilyStage(p, FamilyStage.HELD);
        assertMainAndSideItems(p, Set.of("paper_kite", "q02_herb", "q03_letter"), "copper_token", "letter");
        assertEquals(List.of("char_a", "char_b"), p.game.party().stream().map(c -> c.growth().id()).toList());
    }

    private static void verifyBedsidePositions(Playthrough p) {
        var saved = p.game.snapshot();
        var world = saved.world();
        var approaches = Map.of(new TilePosition(5, 12), Direction.RIGHT,
            new TilePosition(7, 12), Direction.LEFT, new TilePosition(6, 11), Direction.UP);
        for (var entry : approaches.entrySet()) {
            var positions = new HashMap<>(world.positions());
            positions.put("player", entry.getKey());
            var facing = new HashMap<>(world.facing());
            facing.put("player", entry.getValue());
            var staged = new RuntimeCoordinator.Snapshot(world.mapId(), positions, facing,
                world.flags(), world.completedOnce(), world.completedPerLoad(), world.worldNpcs(), world.localRoutines());
            p.game.restore(new com.valuetodays.rpgnext.core.content.GameSave(staged,
                saved.characters(), saved.bag(), saved.silver(), saved.leaderScopes()));
            p.speed();
            p.interact();
            p.expectEvent("compensation_delivery");
            p.drain(runtime -> {
                assertFalse(p.game.canSave());
                if (runtime.dialogue() != null) {
                    var liu = runtime.movement().position("liuqinghe");
                    assertNotEquals(entry.getKey(), liu);
                    assertEquals(1, Math.abs(liu.x() - 6) + Math.abs(liu.y() - 12));
                }
            });
            p.flag("compensation_delivered");
            assertFalse(p.game.runtime().movement().positions().containsKey("liuqinghe"));
            assertEquals(entry.getValue(), p.game.runtime().facing("player"));
        }
        p.game.restore(saved);
        p.speed();
        assertEquals(saved, p.game.snapshot());
    }

    private void finishChapter(Playthrough p, boolean lateSideQuest) {
        var expected = new HashSet<>(Set.of("M01", "M02", "M03", "M04", "M05"));
        if (p.game.runtime().progress().flag("q03_started")) {
            expected.add("M08");
        }
        finishChapter(p, lateSideQuest, expected);
    }

    private void finishChapter(Playthrough p, boolean lateSideQuest, Set<String> expectedMaps) {
        p.enter("chapter_exit");
        p.expectEvent("chapter_finish");
        var shots = new ArrayList<TilePosition>();
        var faded = new boolean[1];
        p.drain(runtime -> {
            assertFalse(p.game.canSave());
            assertFalse(p.game.completed());
            var tile = runtime.cameraTile();
            if (tile != null && (shots.isEmpty() || !shots.getLast().equals(tile))) {
                shots.add(tile);
            }
            if (runtime.screenView().blackout() > .95) {
                faded[0] = true;
                assertEquals(new TilePosition(46, 14), p.player());
                assertEquals(new TilePosition(46, 13), runtime.movement().position("liuqinghe"));
                assertEquals(com.valuetodays.rpgnext.core.content.SceneEnvironment.Weather.CLEAR,
                    p.game.environment().weather());
            }
        });
        assertEquals(List.of(new TilePosition(44, 14)), shots);
        assertTrue(faded[0]);
        if (!p.chapter.journal().route().entries().isEmpty()) {
            p.assertSpawn("M02", "player");
            assertEquals(GameSession.Mode.EXPLORING, p.game.mode());
            assertFalse(p.game.completed());
            assertEquals("与客栈老板交谈。", p.game.objective());
            return;
        }
        assertFalse(p.game.runtime().movement().positions().containsKey("liuqinghe"));
        assertNull(p.game.runtime().cameraTile());
        assertTrue(p.game.canSave());
        assertEquals(GameSession.Mode.ENDING, p.game.mode());
        assertTrue(p.game.completed());
        p.flag("story_finished");
        assertEquals(lateSideQuest, p.game.runtime().progress().flag("paper_kite_requested"));
        assertEquals(expectedMaps, p.visited);
    }

    @Test void chapterWithPersistentCompanionLeaderSurvivesEveryExistingSceneAndEndingCancellation() throws Exception {
        Path source = directory.resolve("chapter-leader-regression");
        StoryContentBundle.exportBundled(source);
        var manifest = StoryContentBundle.load(source).manifest();
        Path chapterFile = source.resolve(manifest.chapter());
        String chapterData = Files.readString(chapterFile);
        String events = chapterData.lines().filter(line -> line.startsWith("map.M03.events="))
            .findFirst().orElseThrow();
        chapterData = replaceFixture(chapterData, events, events + ",fixture_chapter_leader");
        Files.writeString(chapterFile, chapterData.stripTrailing() + """

            map.M03.event.fixture_chapter_leader.triggers=ACTOR:child_family
            map.M03.event.fixture_chapter_leader.conditions=FLAG_TRUE:investigation_open
            map.M03.event.fixture_chapter_leader.actions=2
            map.M03.event.fixture_chapter_leader.action.1.type=SAY
            map.M03.event.fixture_chapter_leader.action.1.speaker=测试
            map.M03.event.fixture_chapter_leader.action.1.text=持续领队试验。
            map.M03.event.fixture_chapter_leader.action.2.type=SET_MAP_LEADER
            map.M03.event.fixture_chapter_leader.action.2.scope=fixture.chapter
            map.M03.event.fixture_chapter_leader.action.2.target=char_b
            map.M03.event.fixture_chapter_leader.repeat=ONCE
            map.M03.event.fixture_chapter_leader.priority=1000
            map.M03.event.fixture_chapter_leader.lock=ALL
            """);
        var p = new Playthrough(StoryContentBundle.load(source));
        playToExit(p, true, true, true, true, trial -> {
            trial.talkActor("child_family", "fixture_chapter_leader");
            trial.persistentLeaderTrial = true;
            trial.assertTrialLeader();
        });
        p.assertTrialLeader();
        p.roundTrip(directory.resolve("before-ending-retry.sav"));
        assertStoryState(p, "LEADER_IS:char_b", "TRUE");
        assertStoryState(p, "LEADER_IS:char_a", "FALSE");
        finishChapter(p, true);
        assertStoryState(p, "LEADER_IS:char_a", "TRUE");
        assertEquals("char_a", p.game.mapLeaderIdentity().orElseThrow());
        assertTrue(p.game.snapshot().leaderScopes().isEmpty());
        p.roundTrip(directory.resolve("chapter-leader-ending.sav"));
        assertEquals(GameSession.Mode.ENDING, p.game.mode());
        assertEquals("char_a", p.game.mapLeaderIdentity().orElseThrow());
        assertTrue(p.game.snapshot().leaderScopes().isEmpty());
    }

    /** Isolated continuation data only, never part of the production content pack. */
    private static String continuationProbe(String data) {
        data = replaceFixture(data, "story.tasks=main,kite,kite_repair,q02,q03",
            "story.tasks=main,kite,kite_repair,q02,q03,trial");
        data = replaceFixture(data, "map.M02.events=exit_inn,", "map.M02.events=arrival,trial_end,exit_inn,");
        data += """

            story.endingMessage=测试结束
            story.task.trial.name=续接测试
            story.task.trial.main=true
            story.task.trial.start=story_finished
            story.task.trial.steps=finish
            story.task.trial.finish.done=trial_finished
            story.task.trial.finish.objective=与客栈老板交谈。
            story.task.trial.entry.map=M02
            story.task.trial.entry.spawn=player
            story.task.trial.entry.event=arrival
            map.M02.event.arrival.triggers=CONTINUATION:arrival
            map.M02.event.arrival.conditions=
            map.M02.event.arrival.actions=1
            map.M02.event.arrival.action.1.type=SAY
            map.M02.event.arrival.action.1.speaker=测试
            map.M02.event.arrival.action.1.text=续接成功。
            map.M02.event.arrival.repeat=ONCE
            map.M02.event.arrival.priority=100
            map.M02.event.arrival.lock=ALL
            map.M02.event.trial_end.triggers=ACTOR:innkeeper
            map.M02.event.trial_end.conditions=FLAG_TRUE:story_finished
            map.M02.event.trial_end.actions=2
            map.M02.event.trial_end.action.1.type=SAY
            map.M02.event.trial_end.action.1.speaker=测试
            map.M02.event.trial_end.action.1.text=结束测试。
            map.M02.event.trial_end.action.2.type=SET_FLAG
            map.M02.event.trial_end.action.2.flag=trial_finished
            map.M02.event.trial_end.action.2.value=true
            map.M02.event.trial_end.repeat=ONCE
            map.M02.event.trial_end.priority=1000
            map.M02.event.trial_end.lock=ALL
            """;
        return data;
    }

    @Test void chapterRouteContinuesLiveAndFromLegacyEndingWithoutReplaying() throws Exception {
        Path source = directory.resolve("chapter-route");
        StoryContentBundle.exportBundled(source);
        Path chapter = source.resolve(StoryContentBundle.load(source).manifest().chapter());
        String data = continuationProbe(Files.readString(chapter));
        for (String invalid : List.of(data.replace("entry.spawn=player", "entry.spawn=missing"),
            data.replace("entry.event=arrival", "entry.event=exit_inn"),
            data.replace("arrival.repeat=ONCE", "arrival.repeat=REPEATABLE"),
            data.replace("trial.start=story_finished", "trial.start=child_helped"))) {
            Files.writeString(chapter, invalid);
            assertThrows(java.io.IOException.class, () -> StoryContentBundle.load(source));
        }
        Files.writeString(chapter, data);
        var bundle = StoryContentBundle.load(source);
        var old = new Playthrough();
        run(old, false, false, false);
        var ending = old.game.snapshot();
        Path save = directory.resolve("legacy-ending.sav");
        SaveFile.write(save, ending);
        var resumed = new Playthrough(bundle);
        var initial = resumed.game.snapshot();
        var world = initial.world();
        var impossible = new RuntimeCoordinator.Snapshot(world.mapId(), world.positions(), world.facing(),
            world.flags(), Set.of(new EventKey("M02", "arrival")), world.completedPerLoad(), world.worldNpcs(), world.localRoutines());
        assertThrows(IllegalArgumentException.class, () -> resumed.game.restore(
            new com.valuetodays.rpgnext.core.content.GameSave(impossible, initial.characters(),
                initial.bag(), initial.silver())));
        assertEquals(initial, resumed.game.snapshot());
        resumed.game.restore(SaveFile.read(save));
        resumed.speed();
        resumed.assertSpawn("M02", "player");
        assertFalse(resumed.game.canSave());
        resumed.drain();
        var arrived = resumed.game.snapshot();
        assertEquals(ending.characters(), arrived.characters());
        assertEquals(ending.silver(), arrived.silver());
        assertEquals(ending.bag(), arrived.bag());
        assertEquals(ending.world().flags(), arrived.world().flags());
        var history = new HashSet<>(ending.world().completedOnce());
        history.add(new EventKey("M02", "arrival"));
        assertEquals(history, arrived.world().completedOnce());
        var live = new Playthrough(bundle);
        run(live, false, false, false);
        assertEquals(arrived, live.game.snapshot());
        resumed.door("exit_to_m01", "M01", "from_inn");
        resumed.roundTrip(directory.resolve("revisit.sav"));
        assertEquals("与客栈老板交谈。", resumed.game.objective());
        resumed.door("inn_door", "M02", "player");
        resumed.talkActor("innkeeper", "trial_end");
        assertEquals(GameSession.Mode.ENDING, resumed.game.mode());
        resumed.roundTrip(directory.resolve("terminal.sav"));
        assertTrue(resumed.game.completed());
        assertEquals(GameSession.Mode.ENDING, resumed.game.mode());
    }

    /** Named routes for the developer report, with the same assertions as the playthrough suite. */
    static void recordedRoute(StoryContentBundle bundle, Path work, String route,
                              java.util.function.BiConsumer<GameSession, String> observer) throws Exception {
        var suite = new ChapterOnePlaythroughTest();
        suite.directory = Files.createDirectory(work);
        var p = new Playthrough(bundle);
        p.observer = observer;
        p.observe("");
        switch (route) {
            case "none" -> {
                suite.playToExit(p, false, false, true, false);
                revisitAfterVictory(p, work);
                suite.finishChapter(p, false);
            }
            case "dock", "pharmacy", "both" ->
                suite.run(p, route.equals("dock") || route.equals("both"),
                    route.equals("pharmacy") || route.equals("both"), true);
            case "kite-first", "medicine-first", "family-first" -> {
                var order = switch (route) {
                    case "kite-first" -> List.of(SideRoute.KITE, SideRoute.FAMILY, SideRoute.MEDICINE);
                    case "medicine-first" -> List.of(SideRoute.MEDICINE, SideRoute.KITE, SideRoute.FAMILY);
                    default -> List.of(SideRoute.FAMILY, SideRoute.KITE, SideRoute.MEDICINE);
                };
                suite.playToExit(p, true, true, true, false, trial -> {
                    var done = new HashSet<SideRoute>();
                    for (var side : order) {
                        switch (side) {
                            case KITE -> completeKiteFromPharmacy(trial);
                            case MEDICINE -> advanceMedicineFromPharmacy(trial, MedicineStage.THANKED);
                            case FAMILY -> advanceFamilyFromPharmacy(trial, FamilyStage.REPORTED);
                        }
                        done.add(side);
                        assertCompletedSides(trial, done);
                        assertDoesNotThrow(() -> trial.roundTrip(work.resolve(side + ".sav")));
                    }
                });
                suite.finishChapter(p, true);
            }
            case "full" -> {
                p.checkpointDirectory = work;
                suite.consolidatedRoute(p, false, false);
            }
            default -> throw new IllegalArgumentException("Unknown route " + route);
        }
        p.observe("");
        assertEquals(GameSession.Mode.ENDING, p.game.mode());
        assertTrue(p.game.completed());
    }

    // Each focused observation starts a fresh session and uses the same controls as a complete run.
    static void recordedProbe(StoryContentBundle bundle, String probe,
                              java.util.function.BiConsumer<GameSession, String> observer) {
        var p = new Playthrough(bundle);
        p.observer = observer;
        p.observe("");
        switch (probe) {
            case "village" -> {
                p.talkActor("net_mender", "net_mender_chat");
                p.talkActor("porter", "porter_chat");
                for (var actor : List.of("net_mender", "porter", "aunt", "zhou", "kite_child",
                        "q02_clerk", "q02_customer")) {
                    p.talkActor(actor, "npc_" + actor + "_default");
                }
                p.enterElderHome();
                p.talkActor("elder", "elder_chat");
                p.talkActor("elder", "npc_elder_default");
                p.leaveElderHome();
                p.door("equipment_shop_door", "M09", "player");
                p.talkActor("equipment_vendor", "npc_equipment_vendor_default");
            }
            case "rescue" -> {
                p.door("pharmacy_door", "M03", "player");
                p.talkActor("child_family", "npc_child_family_default");
                p.talkActor("fever_child", "npc_fever_child_default");
                // The counter provides a shop even when collision separates the NPC from the floor.
                assertSeparatedByCollision(p, "herbalist");
                p.interactRegion("pharmacy_shop");
                assertEquals(GameSession.Mode.SHOP, p.game.mode());
                p.game.closeShop();
                p.observe("");
                p.talkActor("liuqinghe", "patient_scene");
                p.talkActor("child_family", "npc_child_family_treated");
                p.talkActor("fever_child", "npc_fever_child_treated");
                p.door("exit_to_m01", "M01", "from_pharmacy");
                p.door("inn_door", "M02", "player");
                p.talkActor("liuqinghe", "npc_liuqinghe_default");
                p.talkActor("innkeeper", "night_scene");
                p.talkActor("innkeeper", "npc_innkeeper_after_rescue");
                p.interactRegion("rest_point");
                p.drain();
                assertEquals(0, p.game.silver());
            }
            case "waiter" -> {
                p.door("inn_door", "M02", "player");
                p.talkActor("waiter", "npc_waiter");
                for (int i = 0; i < 2000 && p.game.runtime().movement().positions().containsKey("waiter"); i++) {
                    p.update(.01, RuntimeCoordinator.Input.NONE);
                }
                assertFalse(p.game.runtime().movement().positions().containsKey("waiter"));
                p.door("exit_to_kitchen", "M07", "player");
                p.talkActor("waiter", "npc_waiter");
            }
            case "family-clues" -> {
                p.openInvestigation();
                advanceFamilyFromPharmacy(p, FamilyStage.STARTED);
                p.door("exit_to_m01", "M01", "from_pharmacy");
                p.settleElder(new TilePosition(10, 7));
                p.talkActor("elder", "npc_elder_default");
            }
            case "herb-visit" -> {
                p.openInvestigation();
                advanceMedicineFromPharmacy(p, MedicineStage.STARTED);
                p.talkActor("q02_customer_inside", "npc_q02_customer_inside_default");
            }
            case "herb-return" -> {
                p.openInvestigation();
                advanceMedicineFromPharmacy(p, MedicineStage.THANKED);
                p.door("exit_to_m01", "M01", "from_pharmacy");
                p.talkActor("q02_clerk", "npc_q02_clerk_delivered");
                p.talkActor("q02_customer", "npc_q02_customer_delivered");
            }
            case "kite-return" -> {
                p.openInvestigation();
                p.door("exit_to_m01", "M01", "from_pharmacy");
                p.talkActor("kite_child", "kite_child_request");
                p.talkActor("kite_child", "npc_kite_child_waiting");
                p.door("east_exit", "M04", "player");
                p.retrieveKite();
                p.door("west_exit", "M01", "from_m04");
                p.talkActor("kite_child", "npc_kite_child_found");
                p.talkActor("aunt", "kite_child_return");
                p.talkActor("kite_child", "npc_kite_child_returned");
                p.talkActor("aunt", "aunt_kite");
                p.talkActor("aunt", "npc_aunt_medicine_waiting");
                p.talkActor("zhou", "zhou_medicine");
                p.talkActor("zhou", "npc_zhou_medicine_received");
                p.talkActor("aunt", "aunt_medicine_report");
                p.talkActor("aunt", "npc_aunt_medicine_sent");
                p.talkActor("zhou", "kite_repair_pay");
                p.talkActor("zhou", "npc_zhou_kite_repair_paid");
                p.talkActor("aunt", "kite_repair_tell");
                p.talkActor("aunt", "npc_aunt_kite_repair_arranged");
                assertEquals(3, p.game.silver());
            }
            case "perimeter" -> {
                p.openInvestigation();
                p.door("exit_to_m01", "M01", "from_pharmacy");
                p.door("east_exit", "M04", "player");
                p.door("warehouse_door", "M05", "player");
                var zone = p.game.runtime().map().regions().get("warehouse_battle").tiles();
                var knife = p.game.runtime().movement().position("shortknife");
                for (var direction : Direction.values()) {
                    assertTrue(zone.contains(Playthrough.front(knife, direction)));
                }
                p.talkActor("club", "npc_club_default");
                assertFalse(zone.contains(p.player()));
                assertFalse(p.game.runtime().progress().flag("warehouse_resolved"));
            }
            default -> throw new IllegalArgumentException("Unknown probe " + probe);
        }
        p.observe("");
        assertTrue(p.game.canSave(), probe);
    }

    private static void assertSeparatedByCollision(Playthrough p, String actor) {
        // Ignore other actors and automatic triggers, allowing even more tiles than normal movement.
        var runtime = p.game.runtime();
        var target = runtime.movement().position(actor);
        var seen = new HashSet<TilePosition>();
        var queue = new ArrayDeque<TilePosition>();
        seen.add(p.player());
        queue.add(p.player());
        while (!queue.isEmpty()) {
            var tile = queue.removeFirst();
            for (var direction : Direction.values()) {
                var next = Playthrough.front(tile, direction);
                assertNotEquals(target, next, "Review reachable actor " + actor + " from " + tile);
                if (runtime.map().collision().isWalkable(next) && seen.add(next)) {
                    queue.addLast(next);
                }
            }
        }
    }

    private static void revisitAfterVictory(Playthrough p, Path work) throws Exception {
        p.flag("warehouse_resolved");
        p.door("pharmacy_door", "M03", "player");
        p.talkRegion("pharmacy_counter", "pharmacy_evidence_after");
        // Region candidates share one interaction. The follow-up runs after the evidence sets its flag.
        p.flag("pharmacy_followup_seen");
        p.door("exit_to_m01", "M01", "from_pharmacy");
        p.door("east_exit", "M04", "player");
        p.talkRegion("dock_investigation", "dock_evidence_after");
        p.flag("dock_followup_seen");
        p.door("warehouse_door", "M05", "player");
        p.talkRegion("rope_knot", "rope_knot");
        p.talkRegion("broken_cobweb", "broken_cobweb");
        var expected = p.game.bag().add("herb", 1);
        p.interactRegion("warehouse_supply_chest");
        p.drain();
        assertEquals(expected, p.game.bag());
        p.roundTrip(work.resolve("revisit.sav"));
        p.interactRegion("warehouse_supply_chest");
        assertEquals(expected, p.game.bag());
        p.door("exit_to_m04", "M04", "from_warehouse");
        p.door("west_exit", "M01", "from_m04");
    }

    static final class Playthrough {
        private static final double STEP = 0.01;
        // 0.01 s logical frames: a 120 s legal clip alone can require 12,000 updates.
        private static final int MAX_SCENE_UPDATES = 16_384;
        private final ChapterOneTiledMaps maps;
        private final ContentPack base;
        private final ChapterOneMapContent chapter;
        private final StoryArtPlan art;
        private final Set<String> visited = new HashSet<>();
        private java.util.function.BiConsumer<GameSession, String> observer;

        void observe(String restored) {
            if (observer != null) {
                observer.accept(game, restored);
            }
        }

        void update(double elapsed, RuntimeCoordinator.Input input) {
            game.update(elapsed, input);
            observe("");
        }

        private Path checkpointDirectory;
        private final Map<Integer, GameSave> checkpointSaves = new HashMap<>();

        // Opt-in only. The rest of the integrated route runs from each real disk restore.
        private void checkpoint(int number) {
            if (checkpointDirectory == null) {
                return;
            }
            assertEquals(GameSession.Mode.EXPLORING, game.mode());
            assertTrue(game.canSave(), "Unsafe playtest checkpoint " + number + " in " + map());
            assertDoesNotThrow(() -> roundTrip(checkpointDirectory.resolve("point-" + number + ".sav")));
            observe("point-" + number);
            assertNull(checkpointSaves.putIfAbsent(number, game.snapshot()), "Duplicate checkpoint " + number);
        }

        private boolean persistentLeaderTrial;
        GameSession game;

        void assertTrialLeader() {
            if (persistentLeaderTrial && game.mode() == GameSession.Mode.EXPLORING && game.canSave()) {
                assertEquals("char_b", game.mapLeaderIdentity().orElseThrow());
                assertEquals(List.of(new com.valuetodays.rpgnext.core.content.GameSave.LeaderScope(
                    "fixture.chapter", "char_b")), game.snapshot().leaderScopes());
                assertEquals(List.of("char_a", "char_b"), game.party().stream().map(c -> c.growth().id()).toList());
                assertFalse(game.runtime().movement().positions().containsKey("liuqinghe"));
            }
        }

        private record Pose(TilePosition tile, Direction facing) {}
        private record Previous(Pose pose, Direction input) {}

        Playthrough() throws Exception {
            this(StoryContentBundle.load((Path) null));
        }

        Playthrough(StoryContentBundle bundle) {
            maps = bundle.maps();
            base = bundle.base();
            chapter = bundle.chapter();
            art = bundle.art();
            game = newSession();
            game.newGame();
            speed();
            visited.add(map());
            assertSpawn("M01", "player");
        }

        private GameSession newSession() {
            return GameSession.forChapter(base, chapter, bound -> 0);
        }

        void speed() {
            game.runtime().setConfig(new MovementConfig(STEP));
        }

        String map() {
            return game.runtime().map().id();
        }

        TilePosition player() {
            return game.runtime().movement().position("player");
        }

        void assertSpawn(String map, String spawn) {
            assertEquals(map, map());
            assertEquals(maps.spatialCatalog().map(map).spawnPoint(spawn), player());
            visited.add(map);
            assertTrialLeader();
        }

        void flag(String flag) {
            assertTrue(game.runtime().progress().flag(flag), flag + " in " + map());
        }

        void expectEvent(String event) {
            assertNotNull(game.runtime().activeEvent(), event + " in " + map() + " at " + player());
            assertEquals(event, game.runtime().activeEvent().eventId());
        }

        void openInvestigation() {
            openInvestigation(runtime -> {});
        }

        void openInvestigation(Consumer<RuntimeCoordinator> observeVisit) {
            door("pharmacy_door", "M03", "player");
            assertTrue(game.runtime().movement().positions().containsKey("liuqinghe"));
            checkpoint(2);
            talkRegion("patient_area", "patient_scene");
            flag("child_helped");
            assertFalse(game.runtime().movement().positions().containsKey("liuqinghe"));
            door("exit_to_m01", "M01", "from_pharmacy");
            door("inn_door", "M02", "player");
            assertTrue(game.runtime().movement().positions().containsKey("liuqinghe"));
            assertFalse(game.runtime().movement().positions().containsKey("xuyan"));
            checkpoint(3);
            interactActor("innkeeper");
            expectEvent("night_scene");
            assertEquals(com.valuetodays.rpgnext.core.content.SceneEnvironment.Light.NIGHT, game.environment().light());
            assertEquals(com.valuetodays.rpgnext.core.content.SceneEnvironment.Weather.CLEAR, game.environment().visibleWeather());
            assertTrue(game.runtime().movement().positions().containsKey("xuyan"));
            assertTrue(game.runtime().locked("xuyan"));
            assertFalse(game.runtime().progress().flag("night_scene_done"));
            var escort = new HashSet<TilePosition>();
            var collapseFrames = new HashSet<SceneAnimation.Frame>();
            var careFrames = new HashSet<SceneAnimation.Frame>();
            var keeperJourney = new ArrayList<String>();
            drain(runtime -> {
                assertEquals("M02", runtime.map().id());
                // Cross-map removal is intentional: position()/process() require a live occupant.
                var keeper = runtime.movement().positions().get("innkeeper");
                boolean keeperMoving = keeper != null && runtime.movement().process("innkeeper") != null;
                var dialogue = runtime.dialogue();
                if (keeperMoving && !keeperJourney.contains("out")) {
                    keeperJourney.add("out");
                    assertEquals("innkeeper", runtime.cameraActor());
                }
                if (dialogue != null && dialogue.text().equals("油布包放在他手边，别扯到伤口。")) {
                    assertNull(keeper);
                    assertEquals("liuqinghe", runtime.cameraActor());
                    assertFalse(runtime.progress().flag("night_scene_done"));
                    assertFalse(game.canSave());
                    keeperJourney.add("away");
                }
                if (keeperMoving && keeperJourney.contains("away")
                    && !keeperJourney.contains("back")) {
                    keeperJourney.add("back");
                    assertEquals("innkeeper", runtime.cameraActor());
                }
                if (runtime.movement().process("xuyan") != null && runtime.movement().process("player") != null) {
                    escort.add(player());
                }
                var collapse = runtime.animationFrame("xuyan");
                if (collapse != null) {
                    collapseFrames.add(collapse);
                    assertEquals("xuyan", runtime.cameraActor());
                    assertFalse(game.canSave());
                }
                var care = runtime.animationFrame("liuqinghe");
                if (care != null) {
                    careFrames.add(care);
                    assertEquals("liuqinghe", runtime.cameraActor());
                    assertFalse(game.canSave());
                }
            });
            assertEquals(List.of("out", "away", "back"), keeperJourney);
            assertEquals(new TilePosition(17, 12), game.runtime().movement().position("innkeeper"));
            var keeper = game.snapshot().world().worldNpcs().get("char_e");
            assertEquals("M02", keeper.mapId());
            assertEquals(new TilePosition(17, 12), keeper.tile());
            assertEquals(Direction.DOWN, keeper.facing(), "Night scene return faces south before the interview");
            assertTrue(escort.contains(new TilePosition(8, 6)));
            assertEquals(Set.of(
                new SceneAnimation.Frame(
                    EventDefinition.Pose.WOUNDED, 0),
                new SceneAnimation.Frame(
                    EventDefinition.Pose.WOUNDED, 1),
                new SceneAnimation.Frame(
                    EventDefinition.Pose.COLLAPSED, 0)), collapseFrames);
            assertEquals(Set.of(
                new SceneAnimation.Frame(
                    EventDefinition.Pose.TREATING, 0),
                new SceneAnimation.Frame(
                    EventDefinition.Pose.TREATING, 1),
                new SceneAnimation.Frame(
                    EventDefinition.Pose.TREATING, 2)), careFrames);
            assertEquals("player", game.runtime().cameraActor());
            assertNull(game.runtime().animationFrame("xuyan"));
            assertNull(game.runtime().animationFrame("liuqinghe"));
            flag("night_scene_done");
            assertEquals(new TilePosition(6, 12), game.runtime().movement().position("xuyan"));
            assertFalse(game.runtime().locked("xuyan"));
            assertTrue(game.runtime().movement().positions().containsKey("xuyan"));
            interactActor("xuyan");
            expectEvent("xuyan_interview");
            var visitFrames = new HashSet<SceneAnimation.Frame>();
            var visitDialogue = new HashSet<String>();
            var sawPending = new boolean[1];
            drain(runtime -> {
                observeVisit.accept(runtime);
                assertFalse(game.canSave());
                assertFalse(runtime.progress().flag("investigation_open"));
                assertFalse(runtime.progress().flag("healer_joined"));
                assertFalse(runtime.progress().flag("pharmacy_investigated"));
                if (map().equals("M03")) {
                    assertEquals(com.valuetodays.rpgnext.core.content.SceneEnvironment.Light.DAY, game.environment().light());
                    if (runtime.activeEvent() == null) {
                        sawPending[0] = true;
                        assertEquals("next_day_visit", runtime.pendingEvents().getFirst().eventId());
                    } else {
                        assertEquals("next_day_visit", runtime.activeEvent().eventId());
                        var frame = runtime.animationFrame("liuqinghe");
                        if (frame != null) {
                            visitFrames.add(frame);
                            assertEquals("liuqinghe", runtime.cameraActor());
                            assertEquals(new TilePosition(5, 8), runtime.movement().position("liuqinghe"));
                        }
                        if (runtime.dialogue() != null) {
                            visitDialogue.add(runtime.dialogue().speaker());
                        }
                    }
                }
            });
            assertTrue(sawPending[0]);
            assertEquals(3, visitFrames.size());
            assertTrue(visitDialogue.containsAll(Set.of("发烧的孩子", "孩子家人", "药铺经营者", "柳清禾")));
            assertSpawn("M03", "player");
            flag("interview_discussed");
            flag("child_revisited");
            assertFalse(game.runtime().progress().flag("pharmacy_investigated"));
            assertTrue(game.runtime().progress().completedOnce().contains(new EventKey("M03", "next_day_visit")));
            assertFalse(game.runtime().movement().positions().containsKey("liuqinghe"));
            flag("xuyan_interviewed");
            flag("investigation_open");
            assertEquals(com.valuetodays.rpgnext.core.content.SceneEnvironment.Light.DAY, game.environment().light());
            assertEquals(com.valuetodays.rpgnext.core.content.SceneEnvironment.Weather.LIGHT_RAIN, game.environment().weather());
            assertEquals(List.of("char_a", "char_b"), game.party().stream().map(c -> c.growth().id()).toList());
        }

        void door(String region, String destination, String spawn) {
            enter(region);
            assertSpawn(destination, spawn);
            assertTrue(game.canSave(), "Unstable door transfer " + region);
            // Ordinary gameplay walks from the independent NPC door to the authored anchor.
            if (destination.equals("M03")) {
                settleMedicineCustomer("q02_customer_inside", new TilePosition(10, 7));
            } else if (destination.equals("M01")) {
                settleMedicineCustomer("q02_customer", new TilePosition(22, 20));
            }
        }

        private void settleMedicineCustomer(String actor, TilePosition anchor) {
            if (!game.runtime().movement().positions().containsKey(actor)) {
                return;
            }
            for (int i = 0; i < 1500; i++) {
                if (game.canSave() && anchor.equals(game.runtime().movement().positions().get(actor))) {
                    return;
                }
                update(.01, RuntimeCoordinator.Input.NONE);
            }
            fail("Medicine customer did not settle on " + map() + "/" + anchor);
        }

        void touchEvent(String region, String event) {
            enter(region);
            expectEvent(event);
            drain();
        }

        void talkRegion(String region, String event) {
            interactRegion(region);
            expectEvent(event);
            drain();
        }

        void repeatDialogue(String actor, String event, String expectedText) {
            var flags = Map.copyOf(game.runtime().progress().flags());
            var completed = Set.copyOf(game.runtime().progress().completedOnce());
            for (int i = 0; i < 2; i++) {
                interactActor(actor);
                expectEvent(event);
                assertNotNull(game.runtime().dialogue());
                assertTrue(game.runtime().dialogue().text().contains(expectedText));
                if (actor.equals("kite_child")) {
                    assertEquals("爱玩的小孩子", game.runtime().dialogue().speaker());
                }
                if (!game.runtime().progress().flag("urgent_report_received")) {
                    String line = game.runtime().dialogue().text();
                    assertFalse(line.contains("急信") || line.contains("急报") || line.contains("报信弟子")
                        || line.contains("掌门失联") || line.contains("藏档阁"));
                }
                drain();
                assertEquals(flags, game.runtime().progress().flags());
                assertEquals(completed, game.runtime().progress().completedOnce());
            }
        }

        void enterElderHome() {
            door("elder_home_door", "M08", "player");
            if (game.runtime().movement().positions().containsKey("elder")) {
                settleElder(new TilePosition(4, 3));
            }
        }

        void leaveElderHome() {
            door("exit_elder_home", "M01", "from_elder_home");
            if (game.runtime().movement().positions().containsKey("elder")) {
                settleElder(new TilePosition(10, 7));
            }
        }

        void startFamily() {
            enterElderHome();
            talkActor("elder", "q03_start");
            assertFalse(game.runtime().movement().positions().containsKey("elder"));
            leaveElderHome();
        }

        void settleElder(TilePosition at) {
            for (int i = 0; i < 1500; i++) {
                if (game.canSave() && at.equals(game.runtime().movement().positions().get("elder"))) {
                    return;
                }
                update(.01, RuntimeCoordinator.Input.NONE);
            }
            fail("Elder did not settle on " + map() + "/" + at);
        }

        void talkActor(String actor, String event) {
            interactActor(actor);
            expectEvent(event);
            drain();
        }

        void approachActor(String actor) {
            assertTrue(game.runtime().movement().positions().containsKey(actor),
                "Actor " + actor + " is not present on " + map());
            approach(Set.of(game.runtime().movement().position(actor)), false, true);
        }

        void interactActor(String actor) {
            approachActor(actor);
            interact();
        }

        void interactActorFrom(String actor, Direction facing) {
            assertTrue(game.runtime().movement().positions().containsKey(actor));
            approach(Set.of(game.runtime().movement().position(actor)), false, true, facing);
            assertEquals(facing, game.runtime().facing("player"));
            interact();
        }

        void approachInteractionTiles(Set<TilePosition> targets) {
            approach(targets, false, false);
        }

        void interactRegion(String region) {
            approach(tiles(region), false, false);
            interact();
        }

        void enter(String region) {
            approach(tiles(region), true, false);
            var direction = game.runtime().facing("player");
            press(direction);
            if (game.mode() == GameSession.Mode.EXPLORING) {
                visited.add(map());
            }
        }

        private Set<TilePosition> tiles(String region) {
            var value = game.runtime().map().regions().get(region);
            assertNotNull(value, region);
            return value.tiles();
        }

        void faceAt(TilePosition origin, Direction facing) {
            // Allow occupied targets so the real actor/region policy decides what happens on E.
            approach(Set.of(front(origin, facing)), false, true, facing);
            assertEquals(origin, player());
            assertEquals(facing, game.runtime().facing("player"));
        }

        void interact() {
            release();
            update(0, new RuntimeCoordinator.Input(null, null, true, false, List.of()));
        }

        private void release() {
            update(0, RuntimeCoordinator.Input.NONE);
        }

        private void press(Direction direction) {
            release();
            update(STEP, new RuntimeCoordinator.Input(direction, null, false, false, List.of()));
        }

        static TilePosition front(TilePosition tile, Direction facing) {
            return switch (facing) {
                case LEFT -> new TilePosition(tile.x() - 1, tile.y());
                case RIGHT -> new TilePosition(tile.x() + 1, tile.y());
                case UP -> new TilePosition(tile.x(), tile.y() + 1);
                case DOWN -> new TilePosition(tile.x(), tile.y() - 1);
            };
        }

        private boolean free(TilePosition tile) {
            var runtime = game.runtime();
            String occupant = runtime.movement().occupantAt(tile);
            return runtime.movement().isWalkable(tile)
                && (occupant == null || occupant.equals("player"));
        }

        /** Find an actual reachable facing/position, avoiding incidental automatic transitions. */
        private void approach(Set<TilePosition> targets, boolean entering, boolean actorTarget) {
            approach(targets, entering, actorTarget, null);
        }

        private void approach(Set<TilePosition> targets, boolean entering, boolean actorTarget, Direction requiredFacing) {
            assertEquals(GameSession.Mode.EXPLORING, game.mode());
            assertTrue(game.canSave(), "Cannot plan while an event is active");
            var runtime = game.runtime();
            var avoid = new HashSet<TilePosition>();
            for (var event : runtime.map().events()) {
                for (var trigger : event.triggers()) {
                    if (trigger instanceof PositionTrigger position) {
                        if (position.regionId().equals("warehouse_battle")
                            && runtime.progress().flag("warehouse_resolved")) {
                            continue;
                        }
                        avoid.addAll(tiles(position.regionId()));
                    }
                }
            }
            if (entering) {
                avoid.addAll(targets);
            }
            var start = new Pose(player(), runtime.facing("player"));
            Predicate<Pose> goal = pose -> {
                var target = front(pose.tile(), pose.facing());
                if (requiredFacing != null && pose.facing() != requiredFacing
                        || !targets.contains(target) || entering && (targets.contains(pose.tile()) || !free(target))) {
                    return false;
                }
                // Region interaction should not accidentally target an unrelated NPC's event.
                if (!entering && !actorTarget) {
                    String occupant = runtime.movement().occupantAt(target);
                    return occupant == null || occupant.equals("player");
                }
                return true;
            };
            var queue = new ArrayDeque<Pose>();
            var previous = new HashMap<Pose, Previous>();
            queue.add(start);
            previous.put(start, null);
            Pose found = null;
            while (!queue.isEmpty()) {
                var pose = queue.removeFirst();
                if (goal.test(pose)) {
                    found = pose;
                    break;
                }
                for (var direction : Direction.values()) {
                    var target = front(pose.tile(), direction);
                    boolean walk = free(target);
                    if (walk && avoid.contains(target) && !avoid.contains(pose.tile())) {
                        continue;
                    }
                    // A blocked movement still changes the real player's facing.
                    var next = new Pose(walk ? target : pose.tile(), direction);
                    if (!previous.containsKey(next)) {
                        previous.put(next, new Previous(pose, direction));
                        queue.addLast(next);
                    }
                }
            }
            assertNotNull(found, "No reachable approach in " + map() + " from " + player() + " to " + targets);
            var route = new ArrayDeque<Direction>();
            for (Pose pose = found; !pose.equals(start); ) {
                var entry = previous.get(pose);
                route.addFirst(entry.input());
                pose = entry.pose();
            }
            String originalMap = map();
            for (var direction : route) {
                var target = front(player(), direction);
                var expected = free(target) ? target : player();
                press(direction);
                assertEquals(originalMap, map(), "Unexpected transfer during route");
                assertEquals(expected, player(), "Movement did not reach planned tile");
                assertEquals(direction, game.runtime().facing("player"));
                assertTrue(game.canSave(), "Unexpected event during route to " + targets);
            }
            assertEquals(found.tile(), player());
            assertEquals(found.facing(), game.runtime().facing("player"));
        }

        void drain() {
            drain(runtime -> {});
        }

        void drain(Consumer<RuntimeCoordinator> observe) {
            for (int i = 0; i < MAX_SCENE_UPDATES && game.mode() == GameSession.Mode.EXPLORING
                && (game.runtime().activeEvent() != null || !game.runtime().pendingEvents().isEmpty()); i++) {
                var runtime = game.runtime();
                if (persistentLeaderTrial && runtime.movement().positions().containsKey("liuqinghe")) {
                    assertEquals("char_a", game.mapLeaderIdentity().orElseThrow());
                }
                observe.accept(runtime);
                if (runtime.activeEvent() == null) {
                    update(0, RuntimeCoordinator.Input.NONE);
                } else if (runtime.dialogue() != null || runtime.choicePrompt() != null || runtime.prop() != null) {
                    update(0, new RuntimeCoordinator.Input(null, null, false, true, List.of()));
                } else {
                    assertTrue(runtime.activeEvent().phase() == com.valuetodays.rpgnext.core.event.EventScheduler.Phase.MOVE_WAIT
                        || runtime.activeEvent().phase() == com.valuetodays.rpgnext.core.event.EventScheduler.Phase.PARALLEL_WAIT
                        || runtime.activeEvent().phase() == com.valuetodays.rpgnext.core.event.EventScheduler.Phase.TIMED_WAIT
                        || (runtime.activeEvent().phase() == com.valuetodays.rpgnext.core.event.EventScheduler.Phase.SESSION_WAIT
                            && runtime.sessionRequest() instanceof EventDefinition.MapLeaderChange),
                        "Unexpected event wait: " + runtime.activeEvent());
                    update(STEP, RuntimeCoordinator.Input.NONE);
                }
            }
            if (game.mode() == GameSession.Mode.EXPLORING) {
                assertTrue(game.canSave(), () -> "Scene did not settle within " + MAX_SCENE_UPDATES + " updates: map=" + map()
                    + ", active=" + game.runtime().activeEvent()
                    + ", pending=" + game.runtime().pendingEvents()
                    + ", actors=" + game.runtime().movement().positions()
                    + ", flags=" + game.runtime().progress().flags()
                    + ", trace=" + game.runtime().history());
            }
            assertTrialLeader();
        }

        void retrieveKite() {
            interactRegion("kite_tree");
            expectEvent("kite_tree");
            finishKiteEncounter();
        }

        void finishKiteEncounter() {
            long silver = game.silver();
            var before = game.bag();
            drain(runtime -> assertFalse(runtime.progress().flag("paper_kite_taken")));
            assertEquals(GameSession.Mode.BATTLE, game.mode());
            assertEquals("kite_robbery", game.runtime().battleRequest().encounterId());
            assertFalse(game.canSave());
            fight(true);
            var evidence = new HashSet<String>();
            drain(runtime -> {
                assertFalse(game.canSave());
                assertFalse(runtime.progress().flag("paper_kite_taken"));
                if (runtime.movement().positions().containsKey("kite_thug")) {
                    var process = runtime.movement().process("kite_thug");
                    if (process != null) {
                        assertEquals(STEP / 3, process.durationSeconds(), 1e-9);
                        assertEquals(Direction.RIGHT, process.direction());
                        evidence.add("sprint");
                    }
                } else {
                    evidence.add("gone");
                }
            });
            assertEquals(Set.of("sprint", "gone"), evidence);
            flag("paper_kite_taken");
            assertEquals(STEP, game.runtime().movement().config().secondsPerTile());
            assertEquals(silver, game.silver());
            assertEquals(before, game.bag());
            assertFalse(game.runtime().movement().positions().containsKey("kite_thug"));
        }

        void fight(boolean win) {
            resolveFight(win);
            game.acknowledgeBattle();
            observe("");
        }

        final List<String> phaseTrace = new ArrayList<>();
        record PhaseActors(List<BattleEngine.View> before, List<BattleEngine.View> after) {}
        final Map<String, PhaseActors> phaseActors = new HashMap<>();
        final List<String> phaseCauses = new ArrayList<>();

        void resetPhaseTrace() {
            phaseTrace.clear();
            phaseCauses.clear();
            phaseActors.clear();
        }

        void confirmAndRecordPhase(BattleEngine.Transition token) {
            assertSame(token, game.battle().pendingTransition());
            var cause = game.battle().pendingCause();
            assertNotNull(cause);
            var before = game.battle().combatants();
            game.confirmBattlePhase(token);
            var actors = new PhaseActors(before, game.battle().combatants());
            assertNull(phaseActors.put(token.phaseId(), actors));
            phaseTrace.add(token.phaseId() + "@" + token.round());
            phaseCauses.add(token.phaseId() + "=" + cause);
        }

        void resolveFight(boolean win) {
            resetPhaseTrace();
            for (int i = 0; i < 128 && game.battle().result() == BattleEngine.Result.ONGOING; i++) {
                var battle = game.battle();
                var enemy = battle.combatants().stream()
                    .filter(c -> c.definition().side() == CombatantDefinition.Side.ENEMY && c.hp() > 0)
                    .findFirst().orElseThrow().definition().id();
                var commands = new ArrayList<BattleEngine.Command>();
                for (String actor : battle.awaitingCommands()) {
                    if (!win) {
                        commands.add(BattleEngine.Command.defend(actor));
                    } else if (actor.equals("char_a") && battle.combatant(actor).mp() >= 3) {
                        commands.add(BattleEngine.Command.skill(actor, enemy, "slash"));
                    } else {
                        commands.add(BattleEngine.Command.attack(actor, enemy));
                    }
                }
                game.resolveRound(commands);
                var pending = battle.pendingTransition();
                if (pending != null) {
                    assertFalse(game.canSave());
                    assertNull(game.reward());
                    assertTrue(game.pendingDrops().isEmpty());
                    confirmAndRecordPhase(pending);
                }
            }
            assertEquals(win ? BattleEngine.Result.VICTORY : BattleEngine.Result.DEFEAT, game.battle().result());
        }

        void roundTrip(Path path) throws Exception {
            assertTrue(game.canSave());
            var before = game.snapshot();
            SaveFile.write(path, before);
            assertEquals(before, SaveFile.read(path));
            var restored = newSession();
            restored.restore(SaveFile.read(path));
            assertEquals(before, restored.snapshot());
            game = restored;
            observe("");
            speed();
            assertTrialLeader();
        }
    }
}
