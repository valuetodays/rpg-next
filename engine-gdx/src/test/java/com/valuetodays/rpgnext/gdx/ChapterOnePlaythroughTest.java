package com.valuetodays.rpgnext.gdx;

import com.valuetodays.rpgnext.core.GridMovement.Direction;
import com.valuetodays.rpgnext.core.MovementConfig;
import com.valuetodays.rpgnext.core.TilePosition;
import com.valuetodays.rpgnext.core.battle.BattleEngine;
import com.valuetodays.rpgnext.core.battle.CombatantDefinition;
import com.valuetodays.rpgnext.core.content.ChapterOneMapContent;
import com.valuetodays.rpgnext.core.content.ContentPack;
import com.valuetodays.rpgnext.core.content.GameSession;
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
        run(false, false, false);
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
            flags, completed, world.completedPerLoad());
        p.game.restore(new com.valuetodays.rpgnext.core.content.GameSave(
            legacy, save.characters(), save.bag(), save.silver()));
        p.flag("interview_discussed");
        p.flag("child_revisited");
        p.flag("investigation_open");
        assertEquals(List.of("player", "healer"), p.game.party().stream().map(c -> c.growth().id()).toList());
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
        p.fight(false);
        assertEquals(GameSession.Mode.TITLE, p.game.mode());
        assertFalse(runtime.progress().flag("warehouse_resolved"));
        assertFalse(runtime.progress().flag("story_finished"));
        assertFalse(runtime.progress().completedOnce().contains(new EventKey("M05", "warehouse_battle_none")));
    }

    @Test void paperKiteAndAccessibleShopAndEquipment() throws Exception {
        var p = new Playthrough();
        p.game.openInventory();
        p.game.equip("sword", "player");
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
        p.talkRegion("kite_tree", "kite_tree");
        p.flag("paper_kite_taken");
        p.enter("west_exit");
        assertTrue(p.game.storyItems().stream().anyMatch(item -> item.id().equals("paper_kite")));
        p.roundTrip(directory.resolve("kite-held.sav"));
        p.talkActor("aunt", "kite_child_return");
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
        p.drain();
        sideCheckpoint(p, "requested", "到东边旧仓房外找回纸鸢。", Set.of());
        p.repeatDialogue("kite_child", "npc_kite_child_waiting", "树");
        p.repeatDialogue("aunt", "npc_aunt_default", "屋檐");
        p.repeatDialogue("zhou", "npc_zhou_default", "修东西");

        p.enter("east_exit");
        p.interactRegion("kite_tree");
        p.expectEvent("kite_tree");
        assertFalse(p.game.canSave());
        assertFalse(p.game.runtime().progress().flag("paper_kite_taken"));
        p.drain(runtime -> assertFalse(runtime.progress().flag("paper_kite_taken")));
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
        p.drain();
        sideCheckpoint(p, "returned-kite", "听听梁婶还有什么事。", Set.of());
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
        p.repeatDialogue("zhou", "npc_zhou_medicine_received", "收下");
        p.repeatDialogue("kite_child", "npc_kite_child_returned", "谢谢");
        assertSide(p, TaskState.COMPLETE, "", Set.of());
        assertEquals(mainObjective, p.game.objective());
        assertEquals(bag, p.game.bag());
        assertEquals(silver, p.game.silver());
        assertEquals(experience, p.game.experience());
        assertFalse(p.game.runtime().progress().flag("warehouse_resolved"));
        for (var key : List.of(new EventKey("M01", "kite_child_request"),
            new EventKey("M04", "kite_tree"), new EventKey("M01", "kite_child_return"),
            new EventKey("M01", "aunt_kite"), new EventKey("M01", "zhou_medicine"),
            new EventKey("M01", "aunt_medicine_report"))) {
            assertTrue(p.game.runtime().progress().completedOnce().contains(key), key.toString());
        }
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

    private void run(Playthrough p, boolean dock, boolean pharmacy, boolean checkpoints) throws Exception {
        run(p, dock, pharmacy, checkpoints, false);
    }

    private void run(Playthrough p, boolean dock, boolean pharmacy, boolean checkpoints, boolean lateSideQuest) throws Exception {
        assertEquals("在青溪村落脚，去药铺看看。", p.game.objective());
        assertTrue(p.game.storyItems().isEmpty());
        if (checkpoints) {
            p.touchEvent("chapter_exit", "chapter_exit_locked_warehouse");
            assertFalse(p.game.completed());
            p.game.update(1, RuntimeCoordinator.Input.NONE);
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
        assertTrue(p.game.objective().contains("旧仓房"));
        if (checkpoints) {
            p.roundTrip(directory.resolve("interview.sav"));
            p.flag("night_scene_done");
            p.flag("xuyan_interviewed");
            p.flag("healer_joined");
            p.flag("investigation_open");
            assertEquals(List.of("player", "healer"), p.game.party().stream().map(c -> c.growth().id()).toList());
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
        assertTrue(p.game.runtime().movement().positions().containsKey("shortknife"));
        assertTrue(p.game.runtime().movement().positions().containsKey("club"));
        assertFalse(p.game.runtime().movement().positions().containsKey("liuqinghe"));
        assertEquals(dock, p.game.runtime().progress().flag("dock_investigated"));
        assertEquals(pharmacy, p.game.runtime().progress().flag("pharmacy_investigated"));
        String branch = "warehouse_battle_" + (dock ? (pharmacy ? "both" : "dock") : (pharmacy ? "pharmacy" : "none"));
        p.enter("warehouse_battle");
        p.expectEvent(branch);
        p.drain();
        assertEquals(GameSession.Mode.BATTLE, p.game.mode());
        assertEquals("chapter_hired", p.game.runtime().battleRequest().encounterId());
        assertFalse(p.game.runtime().progress().flag("warehouse_resolved"));
        assertFalse(p.game.canSave());
        long silver = p.game.silver();
        var bag = p.game.bag();
        p.fight(true);
        p.drain();
        p.flag("warehouse_resolved");
        p.flag("copper_token_acquired");
        p.flag("compensation_held");
        assertEquals(Set.of("copper_token", "medical_compensation"), p.game.storyItems().stream()
            .map(item -> item.id()).collect(java.util.stream.Collectors.toSet()));
        assertFalse(p.game.runtime().movement().positions().containsKey("shortknife"));
        assertFalse(p.game.runtime().movement().positions().containsKey("club"));
        assertEquals(silver, p.game.silver());
        assertEquals(bag, p.game.bag());
        assertEquals(12, p.game.experience());
        assertTrue(p.game.runtime().progress().completedOnce().contains(new EventKey("M05", branch)));
        assertEquals(1, p.game.runtime().progress().completedOnce().stream()
            .filter(e -> e.mapId().equals("M05") && e.eventId().startsWith("warehouse_battle_")).count());
        if (checkpoints) {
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
        p.talkActor("xuyan", "compensation_delivery");
        p.flag("compensation_delivered");
        assertEquals(Set.of("copper_token"), p.game.storyItems().stream()
            .map(item -> item.id()).collect(java.util.stream.Collectors.toSet()));
        assertEquals(silver, p.game.silver());
        if (checkpoints) {
            p.roundTrip(directory.resolve("compensation-delivered.sav"));
        }
        p.interactActor("xuyan");
        p.expectEvent("package_transfer");
        for (int i = 0; i < 32 && p.game.runtime().prop() == null; i++) {
            assertNotNull(p.game.runtime().dialogue());
            p.game.update(0, new RuntimeCoordinator.Input(null, null, false, true, List.of()));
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
        assertEquals(Set.of("copper_token", "letter"), p.game.storyItems().stream()
            .map(item -> item.id()).collect(java.util.stream.Collectors.toSet()));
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
        if (lateSideQuest) {
            String objective = p.game.objective();
            assertSide(p, TaskState.NOT_STARTED, "", Set.of());
            p.talkActor("kite_child", "kite_child_request");
            p.enter("east_exit");
            p.talkRegion("kite_tree", "kite_tree");
            p.enter("west_exit");
            assertSide(p, TaskState.ACTIVE, "把旧纸鸢交还梁婶。", Set.of("paper_kite"));
            assertEquals(objective, p.game.objective());
        }
        if (checkpoints) {
            p.enter("chapter_exit");
            p.expectEvent("chapter_finish");
            for (int i = 0; i < 32 && p.game.runtime().choicePrompt() == null; i++) {
                assertNotNull(p.game.runtime().dialogue());
                p.game.update(0, new RuntimeCoordinator.Input(null, null, false, true, List.of()));
            }
            assertNotNull(p.game.runtime().choicePrompt());
            p.game.update(0, new RuntimeCoordinator.Input(null, null, false, false, List.of(), true));
            assertEquals(GameSession.Mode.EXPLORING, p.game.mode());
            assertFalse(p.game.completed());
            assertTrue(p.game.canSave());
            assertFalse(p.game.runtime().progress().completedOnce().contains(new EventKey("M01", "chapter_finish")));
            assertEquals(new TilePosition(44, 14), p.player());
            assertFalse(p.game.runtime().movement().positions().containsKey("liuqinghe"));
            assertEquals(com.valuetodays.rpgnext.core.content.SceneEnvironment.Weather.LIGHT_RAIN,
                p.game.environment().weather());
        }
        p.enter("chapter_exit");
        p.expectEvent("chapter_finish");
        var shots = new ArrayList<TilePosition>();
        p.drain(runtime -> {
            assertFalse(p.game.canSave());
            assertFalse(p.game.completed());
            var tile = runtime.cameraTile();
            if (tile != null && (shots.isEmpty() || !shots.getLast().equals(tile))) {
                shots.add(tile);
                assertEquals(new TilePosition(46, 14), p.player());
                assertEquals(new TilePosition(45, 14), runtime.movement().position("liuqinghe"));
                assertEquals(com.valuetodays.rpgnext.core.content.SceneEnvironment.Weather.CLEAR,
                    p.game.environment().weather());
            }
        });
        assertEquals(List.of(new TilePosition(36, 24), new TilePosition(46, 14)), shots);
        assertFalse(p.game.runtime().movement().positions().containsKey("liuqinghe"));
        assertNull(p.game.runtime().cameraTile());
        assertTrue(p.game.canSave());
        assertEquals(GameSession.Mode.ENDING, p.game.mode());
        assertTrue(p.game.completed());
        p.flag("story_finished");
        assertEquals(lateSideQuest, p.game.runtime().progress().flag("paper_kite_requested"));
        assertEquals(Set.of("M01", "M02", "M03", "M04", "M05"), p.visited);
    }

    private static final class Playthrough {
        private static final double STEP = 0.01;
        // 0.01 s logical frames: a 120 s legal clip alone can require 12,000 updates.
        private static final int MAX_SCENE_UPDATES = 16_384;
        private final ChapterOneTiledMaps maps;
        private final ContentPack base;
        private final ChapterOneMapContent chapter;
        private final Set<String> visited = new HashSet<>();
        private GameSession game;

        private record Pose(TilePosition tile, Direction facing) {}
        private record Previous(Pose pose, Direction input) {}

        Playthrough() throws Exception {
            this(StoryContentBundle.load((Path) null));
        }

        Playthrough(StoryContentBundle bundle) {
            maps = bundle.maps();
            base = bundle.base();
            chapter = bundle.chapter();
            game = newSession();
            game.newGame();
            speed();
            visited.add(map());
            assertSpawn("M01", "player");
        }

        private GameSession newSession() {
            return GameSession.forChapter(base, chapter, bound -> 0);
        }

        private void speed() {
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
        }

        void flag(String flag) {
            assertTrue(game.runtime().progress().flag(flag), flag + " in " + map());
        }

        void expectEvent(String event) {
            assertNotNull(game.runtime().activeEvent(), event + " in " + map() + " at " + player());
            assertEquals(event, game.runtime().activeEvent().eventId());
        }

        void openInvestigation() {
            door("pharmacy_door", "M03", "player");
            assertTrue(game.runtime().movement().positions().containsKey("liuqinghe"));
            talkRegion("patient_area", "patient_scene");
            flag("child_helped");
            assertFalse(game.runtime().movement().positions().containsKey("liuqinghe"));
            door("exit_to_m01", "M01", "from_pharmacy");
            door("inn_door", "M02", "player");
            assertTrue(game.runtime().movement().positions().containsKey("liuqinghe"));
            assertFalse(game.runtime().movement().positions().containsKey("xuyan"));
            interactActor("innkeeper");
            expectEvent("night_scene");
            assertEquals(com.valuetodays.rpgnext.core.content.SceneEnvironment.Light.NIGHT, game.environment().light());
            assertEquals(com.valuetodays.rpgnext.core.content.SceneEnvironment.Weather.CLEAR, game.environment().visibleWeather());
            assertTrue(game.runtime().movement().positions().containsKey("xuyan"));
            assertTrue(game.runtime().locked("xuyan"));
            assertFalse(game.runtime().progress().flag("night_scene_done"));
            var collapseFrames = new HashSet<SceneAnimation.Frame>();
            var careFrames = new HashSet<SceneAnimation.Frame>();
            drain(runtime -> {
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
            assertEquals(List.of("player", "healer"), game.party().stream().map(c -> c.growth().id()).toList());
        }

        void door(String region, String destination, String spawn) {
            enter(region);
            assertSpawn(destination, spawn);
            assertTrue(game.canSave(), "Unstable door transfer " + region);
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

        void talkActor(String actor, String event) {
            interactActor(actor);
            expectEvent(event);
            drain();
        }

        void interactActor(String actor) {
            assertTrue(game.runtime().movement().positions().containsKey(actor),
                "Actor " + actor + " is not present on " + map());
            approach(Set.of(game.runtime().movement().position(actor)), false, true);
            interact();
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

        private void interact() {
            release();
            game.update(0, new RuntimeCoordinator.Input(null, null, true, false, List.of()));
        }

        private void release() {
            game.update(0, RuntimeCoordinator.Input.NONE);
        }

        private void press(Direction direction) {
            release();
            game.update(STEP, new RuntimeCoordinator.Input(direction, null, false, false, List.of()));
        }

        private static TilePosition front(TilePosition tile, Direction facing) {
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
            return runtime.map().collision().isWalkable(tile)
                && (occupant == null || occupant.equals("player"));
        }

        /** Find an actual reachable facing/position, avoiding incidental automatic transitions. */
        private void approach(Set<TilePosition> targets, boolean entering, boolean actorTarget) {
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
                if (!targets.contains(target) || entering && (targets.contains(pose.tile()) || !free(target))) {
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
                observe.accept(runtime);
                if (runtime.activeEvent() == null) {
                    game.update(0, RuntimeCoordinator.Input.NONE);
                } else if (runtime.dialogue() != null || runtime.choicePrompt() != null || runtime.prop() != null) {
                    game.update(0, new RuntimeCoordinator.Input(null, null, false, true, List.of()));
                } else {
                    assertTrue(runtime.activeEvent().phase() == com.valuetodays.rpgnext.core.event.EventScheduler.Phase.MOVE_WAIT
                        || runtime.activeEvent().phase() == com.valuetodays.rpgnext.core.event.EventScheduler.Phase.TIMED_WAIT,
                        "Unexpected event wait: " + runtime.activeEvent());
                    game.update(STEP, RuntimeCoordinator.Input.NONE);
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
        }

        void fight(boolean win) {
            for (int i = 0; i < 128 && game.battle().result() == BattleEngine.Result.ONGOING; i++) {
                var battle = game.battle();
                var enemy = battle.combatants().stream()
                    .filter(c -> c.definition().side() == CombatantDefinition.Side.ENEMY && c.hp() > 0)
                    .findFirst().orElseThrow().definition().id();
                var commands = new ArrayList<BattleEngine.Command>();
                for (String actor : battle.awaitingCommands()) {
                    if (!win) {
                        commands.add(BattleEngine.Command.defend(actor));
                    } else if (actor.equals("player") && battle.combatant(actor).mp() >= 3) {
                        commands.add(BattleEngine.Command.skill(actor, enemy, "slash"));
                    } else {
                        commands.add(BattleEngine.Command.attack(actor, enemy));
                    }
                }
                game.resolveRound(commands);
            }
            assertEquals(win ? BattleEngine.Result.VICTORY : BattleEngine.Result.DEFEAT, game.battle().result());
            game.acknowledgeBattle();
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
            speed();
        }
    }
}
