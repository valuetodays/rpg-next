package com.valuetodays.rpgnext.gdx;

import com.valuetodays.rpgnext.core.GridMovement.Direction;
import com.valuetodays.rpgnext.core.TilePosition;
import com.valuetodays.rpgnext.core.content.ContentLoader;
import com.valuetodays.rpgnext.core.event.NpcRoutine;
import com.valuetodays.rpgnext.core.event.WorldNpc;
import com.valuetodays.rpgnext.core.event.EventDefinition;
import com.valuetodays.rpgnext.core.event.EventDefinition.ActorInRegion;
import com.valuetodays.rpgnext.core.event.EventDefinition.PositionTrigger;
import com.valuetodays.rpgnext.core.event.EventDefinition.SetFlag;
import com.valuetodays.rpgnext.core.event.EventDefinition.StartBattle;
import com.valuetodays.rpgnext.core.event.EventDefinition.Transition;
import com.valuetodays.rpgnext.core.event.EventDefinition.LockScope;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ChapterOneStoryContentTest {
    @Test
    void kiteChildDisplayNamesAndFirstLiangPingIntroductionMatchProductionResources() throws Exception {
        var maps = ChapterOneTiledMaps.load();
        var chapter = loadChapter(maps);
        String childName = "爱玩的小孩子";
        var child = maps.map("M01").objectLayers().values().stream().flatMap(List::stream)
            .filter(object -> object.name().equals("kite_child")).toList();
        assertEquals(1, child.size());
        assertEquals(childName, child.getFirst().properties().get("displayName"));
        assertEquals(childName, chapter.views().get("M01").npcNames().get("kite_child"));
        assertEquals(maps.map("M01").actors().get("kite_child"),
            chapter.catalog().map("M01").npcSpawns().get("kite_child"));

        var expected = java.util.Map.of("kite_child_request", 4, "kite_child_return", 1,
            "npc_kite_child_default", 1, "npc_kite_child_waiting", 1,
            "npc_kite_child_found", 1, "npc_kite_child_returned", 1);
        var actual = new java.util.HashMap<String, Integer>();
        for (var location : chapter.catalog().maps().values()) {
            for (var event : location.events()) {
                for (var action : event.actions()) {
                    if (action instanceof EventDefinition.Say say) {
                        assertNotEquals("提及纸鸢的孩子", say.speaker());
                        if (childName.equals(say.speaker())) {
                            assertEquals("M01", location.id());
                            actual.merge(event.id(), 1, Integer::sum);
                        }
                    }
                }
            }
        }
        assertEquals(expected, actual);
        var delivery = chapter.catalog().map("M01").events().stream()
            .filter(event -> event.id().equals("kite_child_return")).findFirst().orElseThrow();
        var mentions = delivery.actions().stream().filter(EventDefinition.Say.class::isInstance)
            .map(EventDefinition.Say.class::cast).filter(say -> say.text().contains("梁平")).toList();
        assertEquals(2, mentions.size());
        assertEquals("梁婶", mentions.getFirst().speaker());
        assertEquals("下次先告诉我，别独自爬树。这只纸鸢，是我儿子梁平少年时给我糊的。", mentions.getFirst().text());
        assertEquals("梁平这些年有消息吗？", mentions.getLast().text());
    }

    @Test
    void externalNpcRoutineIsStrictAndOnlyDeclaredActorsHaveProductionRoutines() throws Exception {
        var maps = ChapterOneTiledMaps.load();
        var original = loadChapter(maps);
        for (var location : original.catalog().maps().values()) {
            var expected = switch (location.id()) {
                case "M01" -> java.util.Map.of("elder", new NpcRoutine(List.of(
                    new NpcRoutine.Move(new TilePosition(10, 7)), new NpcRoutine.Face(Direction.DOWN),
                    new NpcRoutine.Wait(4))), "q02_customer", new NpcRoutine(List.of(
                    new NpcRoutine.Move(new TilePosition(22, 20)), new NpcRoutine.Face(Direction.RIGHT),
                    new NpcRoutine.Wait(4))));
                case "M03" -> java.util.Map.of("q02_customer_inside", new NpcRoutine(List.of(
                    new NpcRoutine.Move(new TilePosition(10, 7)), new NpcRoutine.Face(Direction.UP),
                    new NpcRoutine.Wait(4))));
                case "M08" -> java.util.Map.of("elder", new NpcRoutine(List.of(
                    new NpcRoutine.Move(new TilePosition(4, 3)), new NpcRoutine.Face(Direction.UP),
                    new NpcRoutine.Wait(4))));
                case "M02" -> java.util.Map.of("waiter", new NpcRoutine(List.of(
                    new NpcRoutine.Move(new TilePosition(18, 10)), new NpcRoutine.Face(Direction.LEFT),
                    new NpcRoutine.Wait(4), new NpcRoutine.Cross(new WorldNpc.Crossing("M02",
                        new TilePosition(18, 14), "M07", new TilePosition(8, 2), Direction.UP)))));
                case "M07" -> java.util.Map.of("waiter", new NpcRoutine(List.of(new NpcRoutine.Wait(5),
                    new NpcRoutine.Cross(new WorldNpc.Crossing("M07", new TilePosition(8, 2),
                        "M02", new TilePosition(18, 14), Direction.DOWN), true))));
                default -> java.util.Map.<String, NpcRoutine>of();
            };
            assertEquals(expected, location.npcRoutines(), location.id());
        }
        var map = original.catalog().maps().get("M01");
        var anchor = map.npcSpawns().get("net_mender");
        assertNotNull(anchor);
        String raw;
        try (var input = ChapterOneStoryContentTest.class.getResourceAsStream("/content/chapter-01-map-content.properties")) {
            assertNotNull(input);
            raw = new String(input.readAllBytes(), StandardCharsets.UTF_8);
        }
        String key = "\nmap.M01.actor.net_mender.routine=";
        String move = "MOVE:" + anchor.x() + "," + anchor.y();
        var loaded = ContentLoader.loadChapterMaps(new java.io.StringReader(raw + key + move + ";FACE:UP;WAIT:0.25\n"),
            maps.spatialCatalog());
        var routine = loaded.catalog().maps().get("M01").npcRoutines().get("net_mender");
        assertEquals(new com.valuetodays.rpgnext.core.event.NpcRoutine.Move(anchor), routine.steps().getFirst());
        assertEquals(3, routine.steps().size());
        for (String invalid : List.of("", move, "WAIT:NaN", "WAIT:0", "WAIT:1;", "FACE:NE;WAIT:1",
            "MOVE:-1,-1;WAIT:1", "TRANSFER:M02;WAIT:1")) {
            assertThrows(IllegalArgumentException.class, () -> ContentLoader.loadChapterMaps(
                new java.io.StringReader(raw + key + invalid + "\n"), maps.spatialCatalog()), invalid);
        }
        for (String actor : List.of("unknown", "liuqinghe")) {
            assertThrows(IllegalArgumentException.class, () -> ContentLoader.loadChapterMaps(
                new java.io.StringReader(raw + "\nmap.M01.actor." + actor + ".routine=WAIT:1\n"), maps.spatialCatalog()));
        }
    }

    @Test
    void externalRoutineAvoidIsOptionalAndCannotOverlapRoutineWaypoint() throws Exception {
        var maps = ChapterOneTiledMaps.load();
        var original = loadChapter(maps);
        var map = original.catalog().maps().get("M01");
        assertTrue(map.routineAvoid().isEmpty());
        var anchor = map.npcSpawns().get("net_mender");
        String raw;
        try (var input = ChapterOneStoryContentTest.class.getResourceAsStream("/content/chapter-01-map-content.properties")) {
            assertNotNull(input);
            raw = new String(input.readAllBytes(), StandardCharsets.UTF_8);
        }
        String avoid = "\nmap.M01.routineAvoid=" + anchor.x() + "," + anchor.y() + "\n";
        var loaded = ContentLoader.loadChapterMaps(new java.io.StringReader(raw + avoid), maps.spatialCatalog());
        assertEquals(java.util.Set.of(anchor), loaded.catalog().maps().get("M01").routineAvoid());
        assertThrows(IllegalArgumentException.class, () -> ContentLoader.loadChapterMaps(
            new java.io.StringReader(raw + avoid + "map.M01.actor.net_mender.routine=WAIT:1\n"), maps.spatialCatalog()));
        assertThrows(IllegalArgumentException.class, () -> ContentLoader.loadChapterMaps(
            new java.io.StringReader(raw + "\nmap.M01.routineAvoid=-1,-1\n"), maps.spatialCatalog()));
    }

    @Test
    void productionCompanionEntrancesAndIndependentNpcSpawnsStayDistinct() throws Exception {
        var chapter = loadChapter(ChapterOneTiledMaps.load());
        var entrances = new java.util.HashSet<String>();
        var independent = new java.util.HashSet<String>();
        for (var map : chapter.catalog().maps().values()) {
            for (var event : map.events()) {
                for (var action : event.actions()) {
                    if (action instanceof EventDefinition.EnterCompanion entry) {
                        assertEquals("liuqinghe", entry.actorId());
                        assertEquals(LockScope.ALL, event.lockScope());
                        assertTrue(entrances.add(map.id() + ":" + event.id()));
                    } else if (action instanceof EventDefinition.SpawnActor spawn) {
                        independent.add(map.id() + ":" + event.id() + ":" + spawn.actorId());
                    }
                }
            }
        }
        assertEquals(java.util.Set.of("M01:q02_start", "M03:q02_confirm", "M01:q02_clue", "M03:q02_deliver",
            "M08:q03_start", "M01:q03_porter_clue", "M02:q03_innkeeper_clue", "M01:q03_inquire",
            "M01:q03_accept", "M01:q03_deliver", "M04:kite_tree", "M02:package_transfer",
            "M02:compensation_delivery", "M02:care_arrangement", "M02:urgent_report", "M01:chapter_finish"), entrances);
        assertEquals(java.util.Set.of("M02:night_scene:xuyan", "M02:urgent_report:messenger",
            "M03:next_day_visit:liuqinghe", "M04:kite_tree:kite_thug"), independent);
    }

    @Test
    void storyEnvironmentFollowsSceneAndCommittedFlagsWithoutIndoorRain() throws Exception {
        var env = loadChapter(ChapterOneTiledMaps.load()).environment();
        var arrival = env.resolve("M01", null, java.util.Map.of());
        assertEquals(com.valuetodays.rpgnext.core.content.SceneEnvironment.Weather.RAIN, arrival.visibleWeather());
        var night = env.resolve("M02", "night_scene", java.util.Map.of());
        assertEquals(com.valuetodays.rpgnext.core.content.SceneEnvironment.Light.NIGHT, night.light());
        assertEquals(com.valuetodays.rpgnext.core.content.SceneEnvironment.Weather.CLEAR, night.visibleWeather());
        var after = java.util.Map.of("night_scene_done", true);
        assertEquals(night.light(), env.resolve("M01", null, after).light());
        assertEquals(com.valuetodays.rpgnext.core.content.SceneEnvironment.Light.DAY,
            env.resolve("M02", "xuyan_interview", after).light());
        var visiting = env.resolve("M03", null, java.util.Map.of("night_scene_done", true, "interview_discussed", true));
        assertEquals(com.valuetodays.rpgnext.core.content.SceneEnvironment.Light.DAY, visiting.light());
        assertEquals(com.valuetodays.rpgnext.core.content.SceneEnvironment.Weather.LIGHT_RAIN, visiting.weather());
        var departureFlags = java.util.Map.of("investigation_open", true);
        assertEquals(com.valuetodays.rpgnext.core.content.SceneEnvironment.Weather.LIGHT_RAIN,
            env.resolve("M01", "chapter_finish", 15, departureFlags).weather());
        assertEquals(com.valuetodays.rpgnext.core.content.SceneEnvironment.Weather.CLEAR,
            env.resolve("M01", "chapter_finish", 16, departureFlags).weather());
        var next = env.resolve("M04", null, java.util.Map.of("night_scene_done", true, "investigation_open", true));
        assertEquals(com.valuetodays.rpgnext.core.content.SceneEnvironment.Weather.LIGHT_RAIN, next.visibleWeather());
        assertEquals(com.valuetodays.rpgnext.core.content.SceneEnvironment.Weather.CLEAR,
            env.resolve("M01", null, java.util.Map.of("story_finished", true, "investigation_open", true)).visibleWeather());
    }

    @Test
    void chapterStoryLoadsAllRequiredScenesOptionalEvidenceAndSideQuest() throws Exception {
        var maps = ChapterOneTiledMaps.load();
        var chapter = loadChapter(maps);

        assertTrue(chapter.catalog().map("M03").events().stream()
            .anyMatch(event -> event.id().equals("patient_scene")));
        assertTrue(chapter.catalog().map("M02").events().stream()
            .anyMatch(event -> event.id().equals("xuyan_interview")));
        assertTrue(chapter.catalog().map("M04").events().stream()
            .anyMatch(event -> event.id().equals("dock_evidence_before")));
        assertTrue(chapter.catalog().map("M03").events().stream()
            .anyMatch(event -> event.id().equals("pharmacy_evidence_before")));
        assertTrue(chapter.catalog().map("M01").events().stream()
            .anyMatch(event -> event.id().equals("chapter_finish")));
        assertTrue(chapter.catalog().map("M01").npcSpawns().containsKey("aunt"));
        assertTrue(chapter.catalog().map("M01").npcSpawns().containsKey("zhou"));
        assertTrue(chapter.catalog().map("M04").npcSpawns().containsKey("liuqinghe"));
    }

    @Test
    void evidenceFollowupDialogueRespondsToLocalFacts() throws Exception {
        var chapter = loadChapter(ChapterOneTiledMaps.load());
        var pharmacy = chapter.catalog().map("M03").events().stream()
            .filter(event -> event.id().equals("pharmacy_evidence_followup")).findFirst().orElseThrow();
        var dock = chapter.catalog().map("M04").events().stream()
            .filter(event -> event.id().equals("dock_evidence_after")).findFirst().orElseThrow();
        var pharmacyReply = assertInstanceOf(EventDefinition.Say.class, pharmacy.actions().get(1));
        var dockReply = assertInstanceOf(EventDefinition.Say.class, dock.actions().get(1));
        assertEquals("沈舟", pharmacyReply.speaker());
        assertEquals("看来他们确实来过这里买药。", pharmacyReply.text());
        assertEquals("沈舟", dockReply.speaker());
        assertEquals("这倒和他们说的对得上。", dockReply.text());
        assertInstanceOf(SetFlag.class, pharmacy.actions().getLast());
        assertInstanceOf(SetFlag.class, dock.actions().getLast());
    }

    @Test
    void authoredSceneActionsLoadAndEndingRequiresConfirmationBeforeCompletion() throws Exception {
        var chapter = loadChapter(ChapterOneTiledMaps.load());
        var finish = chapter.catalog().map("M01").events().stream()
            .filter(event -> event.id().equals("chapter_finish")).findFirst().orElseThrow();
        int confirmation = java.util.stream.IntStream.range(0, finish.actions().size())
            .filter(i -> finish.actions().get(i) instanceof EventDefinition.ConfirmChoice).findFirst().orElseThrow();
        assertEquals(14, confirmation);
        assertInstanceOf(EventDefinition.SetMapLeader.class, finish.actions().getFirst());
        assertTrue(finish.actions().subList(1, confirmation).stream().allMatch(EventDefinition.Say.class::isInstance));
        assertTrue(finish.actions().subList(confirmation + 1, finish.actions().size()).stream()
            .anyMatch(EventDefinition.FocusTile.class::isInstance));
        assertInstanceOf(EventDefinition.CommitFlags.class, finish.actions().getLast());
        var treatment = chapter.catalog().map("M03").events().stream()
            .filter(event -> event.id().equals("patient_scene")).findFirst().orElseThrow();
        assertInstanceOf(EventDefinition.FaceActor.class, treatment.actions().getFirst());
    }

    @Test
    void nextDayVisitIsExplicitContinuationAndCommitsBeforeInvestigation() throws Exception {
        var chapter = loadChapter(ChapterOneTiledMaps.load());
        var interview = chapter.catalog().map("M02").events().stream()
            .filter(e -> e.id().equals("xuyan_interview")).findFirst().orElseThrow();
        var transfer = assertInstanceOf(EventDefinition.TransferMap.class, interview.actions().getLast());
        assertEquals("M03", transfer.mapId());
        assertEquals("next_day_visit", transfer.nextEvent());
        var visit = chapter.catalog().map("M03").events().stream()
            .filter(e -> e.id().equals("next_day_visit")).findFirst().orElseThrow();
        assertEquals(List.of(new EventDefinition.SceneContinuation("next_day_visit")), visit.triggers());
        var commit = assertInstanceOf(EventDefinition.CommitFlags.class, visit.actions().getLast());
        assertEquals(java.util.Map.of("child_revisited", true, "xuyan_interviewed", true,
            "healer_joined", true, "investigation_open", true), commit.updates());
        assertFalse(commit.updates().containsKey("pharmacy_investigated"));
    }

    @Test
    void everyChapterNpcHasExactlyOneUnconditionalRepeatableDialogue() throws Exception {
        var chapter = loadChapter(ChapterOneTiledMaps.load());
        int actors = 0;
        for (var map : chapter.catalog().maps().values()) {
            for (String npc : map.npcSpawns().keySet()) {
                actors++;
                assertEquals(1, map.events().stream().filter(event ->
                    event.priority() == 0 && event.conditions().isEmpty()
                        && event.repeat() == EventDefinition.Repeat.REPEATABLE
                        && event.triggers().size() == 1
                        && event.triggers().getFirst() instanceof EventDefinition.ActorInteraction actor
                        && actor.actorId().equals(npc)
                        && event.actions().stream().allMatch(EventDefinition.Say.class::isInstance)).count(),
                    map.id() + "/" + npc);
            }
        }
        assertEquals(30, actors);
    }

    @Test
    void chapterLoaderRejectsMissingNpcFallback() throws Exception {
        var maps = ChapterOneTiledMaps.load();
        try (InputStream input = ChapterOneStoryContentTest.class
            .getResourceAsStream("/content/chapter-01-map-content.properties")) {
            assertNotNull(input);
            String source = new String(input.readAllBytes(), StandardCharsets.UTF_8);
            String invalid = source.replace(",npc_net_mender_default,", ",")
                .replaceAll("(?m)^map\\.M01\\.event\\.npc_net_mender_default\\..*\\R", "");
            var failure = assertThrows(IllegalArgumentException.class, () ->
                ContentLoader.loadChapterMaps(new java.io.StringReader(invalid), maps.spatialCatalog()));
            assertTrue(failure.getMessage().contains("M01/net_mender"), failure.getMessage());
        }
    }

    @Test
    void warehouseBattleHasFourExclusiveEvidenceVariantsAndLocksTheWholeScene() throws Exception {
        var maps = ChapterOneTiledMaps.load();
        var chapter = loadChapter(maps);
        var battleEvents = chapter.catalog().map("M05").events().stream()
            .filter(event -> event.actions().stream().anyMatch(StartBattle.class::isInstance))
            .toList();

        assertEquals(4, battleEvents.size());
        for (var event : battleEvents) {
            assertEquals(LockScope.ALL, event.lockScope());
            assertTrue(event.triggers().stream().anyMatch(trigger ->
                trigger instanceof PositionTrigger position
                    && position.transition() == Transition.ENTER
                    && position.regionId().equals("warehouse_battle")));
            assertTrue(event.conditions().stream().anyMatch(condition ->
                condition instanceof ActorInRegion region
                    && region.regionId().equals("warehouse_battle")));
            assertTrue(event.actions().stream().anyMatch(action ->
                action instanceof StartBattle battle && battle.encounterId().equals("chapter_hired")));
            assertTrue(event.actions().stream().anyMatch(action ->
                action instanceof EventDefinition.CommitFlags commit && commit.updates().containsKey("warehouse_resolved")));
        }
    }

    @Test
    void requiredNarrativeFactsAndEvidenceBoundariesAreAuthored() throws Exception {
        var chapter = loadChapter(ChapterOneTiledMaps.load());
        var warehouse = chapter.catalog().map("M05").events();
        for (String variant : List.of("both", "dock", "pharmacy", "none")) {
            var event = warehouse.stream().filter(e -> e.id().equals("warehouse_battle_" + variant))
                .findFirst().orElseThrow();
            var actions = event.actions();
            int battle = java.util.stream.IntStream.range(0, actions.size())
                .filter(i -> actions.get(i) instanceof StartBattle).findFirst().orElseThrow();
            String pre = dialogueText(actions.subList(0, battle));
            String post = dialogueText(actions.subList(battle + 1, actions.size()));
            assertEquals(variant.equals("dock") || variant.equals("both"), pre.contains("缆绳被人割断"));
            assertEquals(variant.equals("pharmacy") || variant.equals("both"), pre.contains("药铺的红印"));
            assertTrue(post.contains("没见过。我们只按交代办事"));
            assertTrue(pre.contains("昨晚是你们拦的他？"));
            assertFalse(pre.contains("谁让你们拦"));
            assertTrue(post.contains("后来怎么处理的伤口？"));
            assertTrue(post.contains("去了药铺，买了止血药。"));
            assertTrue(actions.stream().filter(EventDefinition.Say.class::isInstance)
                .map(EventDefinition.Say.class::cast).noneMatch(line -> line.speaker().contains("受雇者")));
            assertTrue(post.contains("拦住那封信可能是在保护别人"));
            assertTrue(post.contains("光凭样子，还认不准吧"));
            assertTrue(post.contains("原不原谅，由他自己决定"));
            assertInstanceOf(EventDefinition.CommitFlags.class, actions.getLast());
        }
        String interview = dialogueText(chapter.catalog().map("M02").events().stream()
            .filter(e -> e.id().equals("xuyan_interview")).findFirst().orElseThrow().actions());
        assertTrue(interview.contains("信是他亲手交给你的"));
        assertTrue(interview.contains("我没见过他的脸"));
        assertTrue(interview.contains("东边岔路有座旧仓房"));
        String report = dialogueText(chapter.catalog().map("M02").events().stream()
            .filter(e -> e.id().equals("urgent_report")).findFirst().orElseThrow().actions());
        assertTrue(report.contains("封缄没问题"));
        assertTrue(report.contains("是不是同一件，我说不准"));
        assertTrue(report.contains("不能凭一件东西就定罪"));
        String side = dialogueText(chapter.catalog().map("M01").events().stream()
            .filter(e -> e.id().equals("zhou_medicine")).findFirst().orElseThrow().actions());
        assertTrue(side.contains("确实救了人"));
        assertTrue(side.contains("不是原谅"));
    }

    private static String dialogueText(List<EventDefinition.Action> actions) {
        return actions.stream().filter(EventDefinition.Say.class::isInstance)
            .map(EventDefinition.Say.class::cast).map(EventDefinition.Say::text)
            .collect(java.util.stream.Collectors.joining("\n"));
    }

    @Test
    void chapterEndingAndBattleRewardsMatchTheFirstChapterStory() throws Exception {
        try (InputStream input = ChapterOneStoryContentTest.class
            .getResourceAsStream("/content/prologue.properties")) {
            assertNotNull(input);
            try (var reader = new InputStreamReader(input, StandardCharsets.UTF_8)) {
                var base = ContentLoader.load(reader);
                assertEquals("第一章《青溪异闻》完", base.ending().title());
                var robber = base.battle().encounter("kite_robbery");
                assertEquals(0, robber.experience());
                assertEquals(0, robber.silver());
                assertEquals(0, robber.escapeChance());
                assertTrue(base.inventory().drops().get("kite_robbery").isEmpty());
                assertEquals(0, base.battle().encounters().get("chapter_hired").silver());
                assertTrue(base.inventory().drops().get("chapter_hired").isEmpty());
                assertEquals("持短刀的男子",
                    base.battle().encounters().get("chapter_hired").enemies().getFirst().definition().name());
                assertEquals("持棍棒的男子",
                    base.battle().encounters().get("chapter_hired").enemies().getLast().definition().name());
                assertEquals(8, base.battle().encounters().get("thieves").silver());
                assertEquals(1, base.inventory().drops().get("thieves").get("herb"));
            }
        }
    }

    private static com.valuetodays.rpgnext.core.content.ChapterOneMapContent loadChapter(
        ChapterOneTiledMaps maps) throws Exception {
        try (InputStream input = ChapterOneStoryContentTest.class
            .getResourceAsStream("/content/chapter-01-map-content.properties")) {
            assertNotNull(input);
            try (var reader = new InputStreamReader(input, StandardCharsets.UTF_8)) {
                return ContentLoader.loadChapterMaps(reader, maps.spatialCatalog());
            }
        }
    }
}
