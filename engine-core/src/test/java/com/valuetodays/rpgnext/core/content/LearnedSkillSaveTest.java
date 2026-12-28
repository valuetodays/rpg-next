package com.valuetodays.rpgnext.core.content;

import com.valuetodays.rpgnext.core.character.CharacterState;
import com.valuetodays.rpgnext.core.GridMovement.Direction;
import com.valuetodays.rpgnext.core.event.RuntimeCoordinator;
import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.io.StringReader;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;

class LearnedSkillSaveTest {
    @TempDir Path root;

    private static ContentPack fixture() throws Exception {
        try (var stream = ContentLoader.class.getResourceAsStream("/content/prologue.properties")) {
            assertNotNull(stream);
            String raw = new String(stream.readAllBytes(), StandardCharsets.UTF_8);
            raw = raw.replace("skills=slash,wind,heal,thrust", "skills=slash,wind,heal,thrust,trial_study,trial_second")
                + "\nskill.trial_study.name=测试一\nskill.trial_study.mp=1\nskill.trial_study.effect=DAMAGE\nskill.trial_study.power=2\n"
                + "skill.trial_second.name=测试二\nskill.trial_second.mp=1\nskill.trial_second.effect=DAMAGE\nskill.trial_second.power=3\n";
            // Isolated briefing: rejoin the saved companion through the existing event system.
            String event = "map.village.event.briefing.";
            int start = raw.indexOf(event + "lock=");
            int end = raw.indexOf("map.village.event.gate_closed.triggers=", start);
            assertTrue(start >= 0 && end > start);
            String join = event + "lock=ALL\n" + event + "actions=2\n"
                + event + "action.1.type=SET_FLAG\n" + event + "action.1.flag=healer_joined\n"
                + event + "action.1.value=true\n" + event + "action.2.type=SET_FLAG\n"
                + event + "action.2.flag=briefed\n" + event + "action.2.value=true\n";
            return ContentLoader.load(new StringReader(raw.substring(0, start) + join + raw.substring(end)));
        }
    }

    private static GameSave.Person withIds(GameSave.Person p, List<String> ids) {
        return new GameSave.Person(p.experience(), p.permanent(), p.hp(), p.mp(), p.statuses(), p.equipment(), ids);
    }

    private static GameSave replacePeople(GameSave save, Map<String, GameSave.Person> people) {
        return new GameSave(save.world(), people, save.bag(), save.silver(), save.leaderScopes());
    }

    @Test void activeAndDepartedCharactersRestoreFromDiskAndNewGameClearsSkills() throws Exception {
        var content = fixture();
        var g = new GameSession(content);
        g.newGame();
        var original = g.snapshot();
        var hero = g.heroState().learnSkill(content.battle().skill("trial_second"))
            .learnSkill(content.battle().skill("trial_study"));
        var companion = content.battle().companions().stream()
            .filter(member -> member.membershipFlag().equals("healer_joined")).findFirst().orElseThrow();
        var departed = CharacterState.start(companion.growth(), companion.startingLevel())
            .learnSkill(content.battle().skill("trial_study"));
        var people = new HashMap<>(original.characters());
        people.put(hero.growth().id(), GameSave.Person.of(hero));
        people.put(departed.growth().id(), GameSave.Person.of(departed));
        var saved = replacePeople(original, people);
        var path = root.resolve("learned.sav");
        SaveFile.write(path, saved);
        assertEquals(6, ByteBuffer.wrap(Files.readAllBytes(path)).getInt(4));
        assertEquals(saved, SaveFile.read(path));
        g.restore(SaveFile.read(path));
        assertEquals(saved, g.snapshot());
        assertEquals(hero, g.heroState());
        assertEquals(hero.battleEntry(), g.hero());
        assertEquals(departed, g.characterByIdentity(departed.growth().id()).orElseThrow());
        assertFalse(g.isActiveIdentity(departed.growth().id()));
        assertEquals(List.of("trial_second", "trial_study"), g.snapshot().characters().get(hero.growth().id()).learnedSkillIds());
        var bytes = Files.readAllBytes(path);
        SaveFile.write(path, g.snapshot());
        assertArrayEquals(bytes, Files.readAllBytes(path));
        g.newGame();
        assertEquals(original, g.snapshot());
        assertTrue(g.heroState().learnedSkills().isEmpty());
        assertFalse(g.characterByIdentity(departed.growth().id()).isPresent());
        g.restore(SaveFile.read(path));
        assertEquals(saved, g.snapshot());
        // Restore deliberately suppresses directional input until a real all-up sample.
        assertTrue(g.runtime().suppressingArrows());
        g.update(0, RuntimeCoordinator.Input.NONE);
        assertFalse(g.runtime().suppressingArrows());
        g.update(.2, new RuntimeCoordinator.Input(Direction.RIGHT, null, false, false, List.of()));
        assertEquals(Direction.RIGHT, g.runtime().facing("player"));
        g.update(0, new RuntimeCoordinator.Input(null, null, true, false, List.of()));
        assertTrue(g.isActiveIdentity(departed.growth().id()));
        assertEquals(departed, g.characterByIdentity(departed.growth().id()).orElseThrow());
        assertTrue(g.canSave());
        SaveFile.write(path, g.snapshot());
        assertEquals(g.snapshot(), SaveFile.read(path));
    }

    @Test void v6ContainsVariablesAndStableOrderedIdsWithoutChangingEarlierPayload() throws Exception {
        var baseline = LegacySaveBytesTest.sample();
        var w = baseline.world();
        var world = new RuntimeCoordinator.Snapshot(w.mapId(), w.positions(), w.facing(), w.flags(),
            w.completedOnce(), w.completedPerLoad(), w.worldNpcs(), w.localRoutines(), Map.of("z", Integer.MIN_VALUE, "a", 0));
        var p = withIds(baseline.characters().get("char_a"), List.of("z", "a"));
        var saved = new GameSave(world, Map.of("char_a", p), baseline.bag(), baseline.silver());
        var path = root.resolve("variables-and-learning.sav");
        SaveFile.write(path, saved);
        assertEquals(saved, SaveFile.read(path));
        byte[] all = Files.readAllBytes(path);
        String hex = HexFormat.of().formatHex(all, 0, all.length - 32);
        String v4 = LegacySaveBytesTest.V4;
        assertEquals(v4.substring(0, 8) + "00000006" + v4.substring(16)
            + "000000020001610000000000017a80000000"
            + "000000010006636861725f610000000200017a000161", hex);
        SaveFile.write(path, SaveFile.read(path));
        assertArrayEquals(all, Files.readAllBytes(path));
    }

    @Test void learnedIdListsAreBoundedUniqueAndImmutable() throws Exception {
        var person = LegacySaveBytesTest.sample().characters().get("char_a");
        var ids = new ArrayList<String>();
        for (int i = 0; i < CharacterState.MAX_LEARNED_SKILLS; i++) {
            ids.add("skill_" + i);
        }
        var valid = withIds(person, ids);
        ids.add("overflow");
        assertEquals(CharacterState.MAX_LEARNED_SKILLS, valid.learnedSkillIds().size());
        assertThrows(UnsupportedOperationException.class, () -> valid.learnedSkillIds().clear());
        assertThrows(IllegalArgumentException.class, () -> withIds(person, ids));
        assertThrows(IllegalArgumentException.class, () -> withIds(person, List.of("a", "a")));
        assertThrows(IllegalArgumentException.class, () -> withIds(person, List.of(" ")));
        var path = root.resolve("limit.sav");
        var baseline = LegacySaveBytesTest.sample();
        var saved = replacePeople(baseline, Map.of("char_a", valid));
        SaveFile.write(path, saved);
        assertEquals(saved, SaveFile.read(path));
    }

    @FunctionalInterface
    private interface Tail {
        void write(DataOutputStream out) throws IOException;
    }

    private Path signed(Tail tail) throws Exception {
        byte[] prefix = HexFormat.of().parseHex(LegacySaveBytesTest.V4);
        ByteBuffer.wrap(prefix).putInt(4, 6);
        var bytes = new ByteArrayOutputStream();
        bytes.write(prefix);
        try (var out = new DataOutputStream(bytes)) {
            out.writeInt(0); // empty variable table is valid in v6
            tail.write(out);
        }
        byte[] payload = bytes.toByteArray();
        bytes.write(MessageDigest.getInstance("SHA-256").digest(payload));
        var path = root.resolve("signed.sav");
        Files.write(path, bytes.toByteArray());
        return path;
    }

    private static void writeRecord(DataOutputStream out, String who, List<String> ids) throws IOException {
        out.writeUTF(who);
        out.writeInt(ids.size());
        for (var id : ids) {
            out.writeUTF(id);
        }
    }

    @Test void checksummedMalformedTablesAndTrailingDataAreRejected() throws Exception {
        List<Tail> invalid = List.of(
            out -> {},
            out -> out.writeInt(0),
            out -> out.writeInt(-1),
            out -> out.writeInt(BattleContent.MAX_ROSTER + 1),
            out -> { out.writeInt(1); writeRecord(out, "missing", List.of("a")); },
            out -> { out.writeInt(1); writeRecord(out, "char_a", List.of()); },
            out -> { out.writeInt(1); writeRecord(out, "char_a", List.of("a", "a")); },
            out -> { out.writeInt(1); writeRecord(out, "char_a", List.of(" ")); },
            out -> { out.writeInt(2); writeRecord(out, "char_a", List.of("a")); writeRecord(out, "char_a", List.of("b")); },
            out -> { out.writeInt(1); out.writeUTF("char_a"); out.writeInt(CharacterState.MAX_LEARNED_SKILLS + 1); },
            out -> { out.writeInt(1); out.writeUTF("char_a"); out.writeInt(1); },
            out -> { out.writeInt(1); writeRecord(out, "char_a", List.of("a")); out.writeByte(1); }
        );
        for (var tail : invalid) {
            var path = signed(tail);
            var error = assertThrows(IOException.class, () -> SaveFile.read(path));
            assertNotEquals("Save integrity check failed", error.getMessage());
        }
    }

    @Test void unknownSkillWithValidChecksumCannotReplaceCurrentSession() throws Exception {
        var content = fixture();
        var g = new GameSession(content);
        g.newGame();
        var initial = g.snapshot();
        var hero = g.heroState().learnSkill(content.battle().skill("trial_study"));
        var goodPeople = new HashMap<>(initial.characters());
        goodPeople.put(hero.growth().id(), GameSave.Person.of(hero));
        g.restore(replacePeople(initial, goodPeople));
        var before = g.snapshot();
        var companion = content.battle().companions().stream()
            .filter(member -> member.membershipFlag().equals("healer_joined")).findFirst().orElseThrow();
        var departed = CharacterState.start(companion.growth(), companion.startingLevel());
        String id = hero.growth().id();
        var path = root.resolve("unknown.sav");
        for (String target : List.of(id, departed.growth().id())) {
            var people = new HashMap<>(before.characters());
            people.putIfAbsent(departed.growth().id(), GameSave.Person.of(departed));
            people.put(target, withIds(people.get(target), List.of("missing_skill")));
            SaveFile.write(path, replacePeople(before, people));
            var decoded = SaveFile.read(path); // structural parse cannot know the current catalog
            var error = assertThrows(IllegalArgumentException.class, () -> g.restore(decoded));
            assertTrue(error.getMessage().contains("Unknown skill"));
            assertEquals(before, g.snapshot());
            assertEquals(hero, g.heroState());
        }
    }
}
