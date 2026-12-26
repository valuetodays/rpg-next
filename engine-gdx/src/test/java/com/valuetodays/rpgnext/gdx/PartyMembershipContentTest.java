package com.valuetodays.rpgnext.gdx;

import com.valuetodays.rpgnext.core.event.GameProgress.EventKey;
import com.valuetodays.rpgnext.core.character.Attributes;
import com.valuetodays.rpgnext.core.item.ItemDefinition.Equipment;
import com.valuetodays.rpgnext.core.item.ItemDefinition.Slot;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.junit.jupiter.api.Assertions.*;

/** Real exported chapter and map input: party membership is not leader or acquired-roster history. */
class PartyMembershipContentTest {
    @TempDir Path directory;

    private static final String ONCE = "fixture_party_once";
    private static final EventKey ONCE_KEY = new EventKey("M01", ONCE);
    private static final String ACTIVE = "PARTY_HAS:char_a;PARTY_HAS:char_b;PARTY_LACKS:char_d";
    private static final String EVENTS = """
        map.M01.event.fixture_party_once.triggers=ACTOR:net_mender
        map.M01.event.fixture_party_once.conditions=PARTY_HAS:char_a;PARTY_HAS:char_b;PARTY_LACKS:char_d
        map.M01.event.fixture_party_once.actions=1
        map.M01.event.fixture_party_once.action.1.type=SAY
        map.M01.event.fixture_party_once.action.1.speaker=测试
        map.M01.event.fixture_party_once.action.1.text=在队的一次性事件。
        map.M01.event.fixture_party_once.repeat=ONCE
        map.M01.event.fixture_party_once.priority=1001
        map.M01.event.fixture_party_once.lock=ALL

        map.M01.event.fixture_party_present.triggers=ACTOR:net_mender
        map.M01.event.fixture_party_present.conditions=PARTY_HAS:char_b
        map.M01.event.fixture_party_present.actions=1
        map.M01.event.fixture_party_present.action.1.type=SAY
        map.M01.event.fixture_party_present.action.1.speaker=测试
        map.M01.event.fixture_party_present.action.1.text=同伴在队。
        map.M01.event.fixture_party_present.repeat=REPEATABLE
        map.M01.event.fixture_party_present.priority=1000
        map.M01.event.fixture_party_present.lock=ALL

        map.M01.event.fixture_party_absent.triggers=ACTOR:net_mender
        map.M01.event.fixture_party_absent.conditions=PARTY_LACKS:char_b
        map.M01.event.fixture_party_absent.actions=1
        map.M01.event.fixture_party_absent.action.1.type=SAY
        map.M01.event.fixture_party_absent.action.1.speaker=测试
        map.M01.event.fixture_party_absent.action.1.text=同伴不在队。
        map.M01.event.fixture_party_absent.repeat=REPEATABLE
        map.M01.event.fixture_party_absent.priority=1000
        map.M01.event.fixture_party_absent.lock=ALL

        map.M01.event.fixture_party_leave.triggers=ACTOR:aunt
        map.M01.event.fixture_party_leave.conditions=PARTY_HAS:char_b
        map.M01.event.fixture_party_leave.actions=2
        map.M01.event.fixture_party_leave.action.1.type=SAY
        map.M01.event.fixture_party_leave.action.1.speaker=测试
        map.M01.event.fixture_party_leave.action.1.text=同伴离队。
        map.M01.event.fixture_party_leave.action.2.type=SET_FLAG
        map.M01.event.fixture_party_leave.action.2.flag=healer_joined
        map.M01.event.fixture_party_leave.action.2.value=false
        map.M01.event.fixture_party_leave.repeat=REPEATABLE
        map.M01.event.fixture_party_leave.priority=1000
        map.M01.event.fixture_party_leave.lock=ALL

        map.M01.event.fixture_party_rejoin.triggers=ACTOR:zhou
        map.M01.event.fixture_party_rejoin.conditions=PARTY_LACKS:char_b;FLAG_TRUE:investigation_open
        map.M01.event.fixture_party_rejoin.actions=2
        map.M01.event.fixture_party_rejoin.action.1.type=SAY
        map.M01.event.fixture_party_rejoin.action.1.speaker=测试
        map.M01.event.fixture_party_rejoin.action.1.text=同伴重新入队。
        map.M01.event.fixture_party_rejoin.action.2.type=SET_FLAG
        map.M01.event.fixture_party_rejoin.action.2.flag=healer_joined
        map.M01.event.fixture_party_rejoin.action.2.value=true
        map.M01.event.fixture_party_rejoin.repeat=REPEATABLE
        map.M01.event.fixture_party_rejoin.priority=1000
        map.M01.event.fixture_party_rejoin.lock=ALL
        """;

    @Test void actualPartyChangesAndDiskRestoresSelectEligibleBranchWithoutConsumingOnce() throws Exception {
        Path source = directory.resolve("external-party");
        fixture(source);
        var p = new ChapterOnePlaythroughTest.Playthrough(StoryContentBundle.load(source));
        assertFalse(p.game.isActiveIdentity("char_b"));
        var gear = new Equipment("shared", "衣", Slot.ARMOR, Attributes.ZERO, java.util.Set.of("char_a", "char_b", "char_d"));
        assertEquals("适用人物：沈舟", ItemPresentation.details(p.game, gear).getLast());
        p.talkActor("net_mender", "fixture_party_absent");
        assertFalse(p.game.runtime().progress().completedOnce().contains(ONCE_KEY));

        p.openInvestigation();
        p.door("exit_to_m01", "M01", "from_pharmacy");
        assertTrue(p.game.isActiveIdentity("char_b"));
        assertEquals("char_a", p.game.mapLeaderIdentity().orElseThrow());
        p.roundTrip(directory.resolve("joined.sav"));
        assertEquals("适用人物：沈舟 / 柳清禾", ItemPresentation.details(p.game, gear).getLast());
        p.talkActor("net_mender", ONCE);
        assertTrue(p.game.runtime().progress().completedOnce().contains(ONCE_KEY));
        p.talkActor("net_mender", "fixture_party_present");

        p.talkActor("aunt", "fixture_party_leave");
        assertFalse(p.game.isActiveIdentity("char_b"));
        assertTrue(p.game.characterByIdentity("char_b").isPresent());
        p.roundTrip(directory.resolve("departed.sav"));
        assertEquals("适用人物：沈舟 / 柳清禾", ItemPresentation.details(p.game, gear).getLast());
        assertFalse(p.game.isActiveIdentity("char_b"));
        p.talkActor("net_mender", "fixture_party_absent");

        p.talkActor("zhou", "fixture_party_rejoin");
        assertTrue(p.game.isActiveIdentity("char_b"));
        p.talkActor("net_mender", "fixture_party_present");
        assertTrue(p.game.runtime().progress().completedOnce().contains(ONCE_KEY));
        assertTrue(p.game.canSave());
    }

    @Test void rejectsUnknownAndDisplayNameAtExternalLoad() throws Exception {
        Path source = directory.resolve("invalid-party");
        Path chapter = fixture(source);
        String valid = Files.readString(chapter);
        assertTrue(valid.contains(ACTIVE));
        for (String bad : List.of("char_zzzz", "liuqinghe", "柳清禾")) {
            Files.writeString(chapter, valid.replace(ACTIVE, "PARTY_HAS:" + bad));
            assertThrows(IOException.class, () -> StoryContentBundle.load(source), bad);
        }
        Files.writeString(chapter, valid);
        assertNotNull(StoryContentBundle.load(source));
    }

    private static Path fixture(Path source) throws Exception {
        StoryContentBundle.exportBundled(source);
        var manifest = StoryContentBundle.load(source).manifest();
        Path chapter = source.resolve(manifest.chapter());
        String original = Files.readString(chapter);
        String list = original.lines().filter(line -> line.startsWith("map.M01.events=")).findFirst().orElseThrow();
        var ids = EVENTS.lines().filter(line -> line.startsWith("map.M01.event.") && line.contains(".triggers="))
            .map(line -> line.substring("map.M01.event.".length(), line.indexOf(".triggers="))).toList();
        assertEquals(5, ids.size());
        Files.writeString(chapter, original.replace(list, list + "," + String.join(",", ids)).stripTrailing() + "\n" + EVENTS);
        return chapter;
    }
}
