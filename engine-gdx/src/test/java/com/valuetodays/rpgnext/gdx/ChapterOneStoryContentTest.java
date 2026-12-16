package com.valuetodays.rpgnext.gdx;

import com.valuetodays.rpgnext.core.content.ContentLoader;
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
                action instanceof SetFlag flag && flag.flagId().equals("warehouse_resolved")));
        }
    }

    @Test
    void chapterEndingAndBattleRewardsMatchTheFirstChapterStory() throws Exception {
        try (InputStream input = ChapterOneStoryContentTest.class
            .getResourceAsStream("/content/prologue.properties")) {
            assertNotNull(input);
            try (var reader = new InputStreamReader(input, StandardCharsets.UTF_8)) {
                var base = ContentLoader.load(reader);
                assertEquals("第一章·青溪异闻", base.ending().title());
                assertEquals(0, base.battle().encounters().get("chapter_hired").silver());
                assertTrue(base.inventory().drops().get("chapter_hired").isEmpty());
                assertEquals("短刀受雇者",
                    base.battle().encounters().get("chapter_hired").enemies().getFirst().definition().name());
                assertEquals("棍棒受雇者",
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
