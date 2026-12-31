package com.valuetodays.rpgnext.core.content;

import com.valuetodays.rpgnext.core.TilePosition;
import com.valuetodays.rpgnext.core.GridMovement.Direction;
import com.valuetodays.rpgnext.core.battle.BattleEngine.Status;
import com.valuetodays.rpgnext.core.character.Attributes;
import com.valuetodays.rpgnext.core.character.CharacterState;
import com.valuetodays.rpgnext.core.event.GameProgress.EventKey;
import com.valuetodays.rpgnext.core.event.RuntimeCoordinator;
import com.valuetodays.rpgnext.core.event.WorldNpc;
import com.valuetodays.rpgnext.core.event.NpcRoutine;
import com.valuetodays.rpgnext.core.item.Inventory;
import com.valuetodays.rpgnext.core.item.ItemDefinition.Slot;
import java.io.*;
import java.nio.file.*;
import java.nio.channels.FileChannel;
import java.nio.ByteBuffer;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.*;

/** Versioned, bounded binary file with SHA-256 integrity, no Java deserialization.
 * Atomic replacement only: unsupported atomic moves fail rather than overwrite non-atomically.
 */
public final class SaveFile {
    private static final int MAGIC = 0x5250474e;
    private static final int WITH_BATTLE_RECEIPTS = 7;
    public static final int VERSION = WITH_BATTLE_RECEIPTS;
    private static final int WITH_SKILLS = 6;
    private static final int WITH_VARIABLES = 5;
    private static final int WITHOUT_VARIABLES = 4;
    private static final int MAX_BYTES = 1024 * 1024;
    private static final int MAX_ENTRIES = 4096;

    private SaveFile() {}

    /** Separate variable slots leave the original v4 file available for rollback.
     * Never silently replace an unreadable v5 with a fallback v4. */
    public static Path slot(Path directory, boolean automatic, boolean variables, boolean writing) {
        String name = automatic ? "auto" : "manual";
        Path upgraded = directory.resolve(name + "-v5.sav");
        if (variables && (writing || !Files.notExists(upgraded, LinkOption.NOFOLLOW_LINKS))) {
            return upgraded;
        }
        return directory.resolve(name + ".sav");
    }

    public static void write(Path target, GameSave save) throws IOException {
        var bytes = new ByteArrayOutputStream();
        try (var out = new DataOutputStream(bytes)) {
            out.writeInt(MAGIC);
            int version;
            if (!save.paidBattles().isEmpty()) {
                version = VERSION;
            } else if (save.characters().values().stream().anyMatch(person -> !person.learnedSkillIds().isEmpty())) {
                version = WITH_SKILLS;
            } else {
                version = save.world().variables().isEmpty() ? WITHOUT_VARIABLES : WITH_VARIABLES;
            }
            out.writeInt(version);
            encode(out, save, version);
        }
        byte[] payload = bytes.toByteArray();
        if (payload.length > MAX_BYTES - 32) {
            throw new IOException("Save exceeds size limit");
        }
        Path absolute = target.toAbsolutePath();
        Files.createDirectories(absolute.getParent());
        Path temp = Files.createTempFile(absolute.getParent(), ".rpg-save-", ".tmp");
        try {
            try (var channel = FileChannel.open(temp, StandardOpenOption.WRITE, StandardOpenOption.TRUNCATE_EXISTING)) {
                for (byte[] part : new byte[][]{payload, digest(payload)}) {
                    var buffer = ByteBuffer.wrap(part);
                    while (buffer.hasRemaining()) {
                        channel.write(buffer);
                    }
                }
                channel.force(true);
            }
            Files.move(temp, absolute, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
        } finally {
            Files.deleteIfExists(temp);
        }
    }

    public static GameSave read(Path source) throws IOException {
        byte[] all;
        try (var in = Files.newInputStream(source)) {
            all = in.readNBytes(MAX_BYTES + 1);
        }
        if (all.length < 40 || all.length > MAX_BYTES) {
            throw new IOException("Invalid save length");
        }
        byte[] payload = Arrays.copyOf(all, all.length - 32);
        if (!MessageDigest.isEqual(digest(payload), Arrays.copyOfRange(all, payload.length, all.length))) {
            throw new IOException("Save integrity check failed");
        }
        try (var in = new DataInputStream(new ByteArrayInputStream(payload))) {
            int magic = in.readInt();
            int version = in.readInt();
            if (magic != MAGIC || version < WITHOUT_VARIABLES || version > VERSION) {
                throw new IOException("Unsupported save format");
            }
            var save = decode(in, version);
            if (in.read() != -1) {
                throw new IOException("Trailing save data");
            }
            return save;
        } catch (IllegalArgumentException | ArithmeticException invalid) {
            throw new IOException("Invalid save data", invalid);
        }
    }

    private static byte[] digest(byte[] bytes) {
        try {
            return MessageDigest.getInstance("SHA-256").digest(bytes);
        } catch (NoSuchAlgorithmException impossible) {
            throw new IllegalStateException(impossible);
        }
    }

    private static void encode(DataOutputStream out, GameSave save, int version) throws IOException {
        var w = save.world();
        out.writeUTF(w.mapId());
        out.writeInt(w.positions().size());
        for (var e : new TreeMap<>(w.positions()).entrySet()) {
            out.writeUTF(e.getKey());
            out.writeInt(e.getValue().x());
            out.writeInt(e.getValue().y());
            out.writeUTF(w.facing().get(e.getKey()).name());
        }
        out.writeInt(w.flags().size());
        for (var e : new TreeMap<>(w.flags()).entrySet()) {
            out.writeUTF(e.getKey());
            out.writeBoolean(e.getValue());
        }
        out.writeInt(w.completedOnce().size());
        for (var key : w.completedOnce().stream().sorted(Comparator.comparing(EventKey::mapId)
            .thenComparing(EventKey::eventId)).toList()) {
            out.writeUTF(key.mapId());
            out.writeUTF(key.eventId());
        }
        out.writeInt(w.completedPerLoad().size());
        for (var id : new TreeSet<>(w.completedPerLoad())) {
            out.writeUTF(id);
        }
        if (w.worldNpcs().size() > MAX_ENTRIES || w.localRoutines().size() > MAX_ENTRIES) {
            throw new IOException("Too many NPC states");
        }
        out.writeInt(w.worldNpcs().size());
        for (var entry : new TreeMap<>(w.worldNpcs()).entrySet()) {
            var state = entry.getValue();
            out.writeUTF(entry.getKey());
            out.writeUTF(state.mapId());
            out.writeInt(state.tile().x());
            out.writeInt(state.tile().y());
            out.writeUTF(state.facing().name());
            writeCursor(out, state.cursor());
        }
        out.writeInt(w.localRoutines().size());
        for (var entry : new TreeMap<>(w.localRoutines()).entrySet()) {
            out.writeUTF(entry.getKey());
            writeCursor(out, entry.getValue());
        }
        out.writeInt(save.characters().size());
        for (var e : new TreeMap<>(save.characters()).entrySet()) {
            out.writeUTF(e.getKey());
            var p = e.getValue();
            out.writeLong(p.experience());
            attributes(out, p.permanent());
            out.writeInt(p.hp());
            out.writeInt(p.mp());
            out.writeInt(p.statuses().size());
            for (var status : new TreeSet<>(p.statuses())) {
                out.writeUTF(status.name());
            }
            out.writeInt(p.equipment().size());
            for (var gear : new TreeMap<>(p.equipment()).entrySet()) {
                out.writeUTF(gear.getKey().name());
                out.writeUTF(gear.getValue());
            }
        }
        out.writeInt(save.bag().counts().size());
        for (var e : new TreeMap<>(save.bag().counts()).entrySet()) {
            out.writeUTF(e.getKey());
            out.writeInt(e.getValue());
        }
        out.writeLong(save.silver());
        if (save.leaderScopes().size() > MAX_ENTRIES) {
            throw new IOException("Too many leader scopes");
        }
        out.writeInt(save.leaderScopes().size());
        for (var assignment : save.leaderScopes()) {
            out.writeUTF(assignment.scope());
            out.writeUTF(assignment.identity());
        }
        if (version >= WITH_VARIABLES) {
            out.writeInt(w.variables().size());
            for (var entry : new TreeMap<>(w.variables()).entrySet()) {
                out.writeUTF(entry.getKey());
                out.writeInt(entry.getValue());
            }
        }
        if (version >= WITH_SKILLS) {
            var learned = new TreeMap<String, GameSave.Person>();
            save.characters().forEach((id, person) -> {
                if (!person.learnedSkillIds().isEmpty()) {
                    learned.put(id, person);
                }
            });
            if (learned.size() > BattleContent.MAX_ROSTER) {
                throw new IOException("Too many learned skill characters");
            }
            out.writeInt(learned.size());
            for (var entry : learned.entrySet()) {
                out.writeUTF(entry.getKey());
                out.writeInt(entry.getValue().learnedSkillIds().size());
                for (var id : entry.getValue().learnedSkillIds()) {
                    out.writeUTF(id);
                }
            }
        }
        if (version >= WITH_BATTLE_RECEIPTS) {
            if (save.paidBattles().size() > MAX_ENTRIES) {
                throw new IOException("Too many battle receipts");
            }
            out.writeInt(save.paidBattles().size());
            for (var key : save.paidBattles().keySet().stream().sorted(Comparator.comparing(EventKey::mapId)
                .thenComparing(EventKey::eventId)).toList()) {
                out.writeUTF(key.mapId());
                out.writeUTF(key.eventId());
                out.writeUTF(save.paidBattles().get(key));
            }
        }
    }

    private static GameSave decode(DataInputStream in, int version) throws IOException {
        String map = in.readUTF();
        var positions = new HashMap<String, TilePosition>();
        var facing = new HashMap<String, Direction>();
        for (int n = count(in); n > 0; n--) {
            String id = in.readUTF();
            unique(positions, id, new TilePosition(in.readInt(), in.readInt()));
            unique(facing, id, Direction.valueOf(in.readUTF()));
        }
        var flags = new HashMap<String, Boolean>();
        for (int n = count(in); n > 0; n--) {
            unique(flags, in.readUTF(), in.readBoolean());
        }
        var once = new HashSet<EventKey>();
        for (int n = count(in); n > 0; n--) {
            unique(once, new EventKey(in.readUTF(), in.readUTF()));
        }
        var perLoad = new HashSet<String>();
        for (int n = count(in); n > 0; n--) {
            unique(perLoad, in.readUTF());
        }
        var worldNpcs = new HashMap<String, WorldNpc.State>();
        for (int n = count(in); n > 0; n--) {
            unique(worldNpcs, in.readUTF(), new WorldNpc.State(in.readUTF(),
                new TilePosition(in.readInt(), in.readInt()), Direction.valueOf(in.readUTF()), readCursor(in)));
        }
        var localRoutines = new HashMap<String, NpcRoutine.CursorState>();
        for (int n = count(in); n > 0; n--) {
            unique(localRoutines, in.readUTF(), readCursor(in));
        }
        var people = new HashMap<String, GameSave.Person>();
        for (int n = count(in); n > 0; n--) {
            String id = in.readUTF();
            long xp = in.readLong();
            var permanent = attributes(in);
            int hp = in.readInt();
            int mp = in.readInt();
            var statuses = EnumSet.noneOf(Status.class);
            for (int k = count(in); k > 0; k--) {
                unique(statuses, Status.valueOf(in.readUTF()));
            }
            var equipment = new EnumMap<Slot, String>(Slot.class);
            for (int k = count(in); k > 0; k--) {
                unique(equipment, Slot.valueOf(in.readUTF()), in.readUTF());
            }
            unique(people, id, new GameSave.Person(xp, permanent, hp, mp, statuses, equipment));
        }
        var bag = new HashMap<String, Integer>();
        for (int n = count(in); n > 0; n--) {
            unique(bag, in.readUTF(), in.readInt());
        }
        long silver = in.readLong();
        var scopes = new ArrayList<GameSave.LeaderScope>();
        for (int n = count(in); n > 0; n--) {
            scopes.add(new GameSave.LeaderScope(in.readUTF(), in.readUTF()));
        }
        var variables = new HashMap<String, Integer>();
        if (version >= WITH_VARIABLES) {
            int size = count(in);
            if (version == WITH_VARIABLES && size == 0) {
                throw new IOException("Empty variable table");
            }
            for (int i = 0; i < size; i++) {
                unique(variables, in.readUTF(), in.readInt());
            }
        }
        if (version >= WITH_SKILLS) {
            int size = count(in);
            if ((version == WITH_SKILLS && size == 0) || size > BattleContent.MAX_ROSTER) {
                throw new IOException("Invalid learned skill character count");
            }
            var seen = new HashSet<String>();
            for (int i = 0; i < size; i++) {
                String who = in.readUTF();
                unique(seen, who);
                var person = people.get(who);
                int skills = count(in);
                if (person == null || skills == 0 || skills > CharacterState.MAX_LEARNED_SKILLS) {
                    throw new IOException("Invalid learned skill record");
                }
                var ids = new ArrayList<String>();
                for (int k = 0; k < skills; k++) {
                    ids.add(in.readUTF());
                }
                people.put(who, new GameSave.Person(person.experience(), person.permanent(), person.hp(),
                    person.mp(), person.statuses(), person.equipment(), ids));
            }
        }
        var paid = new HashMap<EventKey, String>();
        if (version >= WITH_BATTLE_RECEIPTS) {
            int size = count(in);
            if (size == 0) {
                throw new IOException("Empty battle receipt table");
            }
            for (int i = 0; i < size; i++) {
                unique(paid, new EventKey(in.readUTF(), in.readUTF()), in.readUTF());
            }
        }
        return new GameSave(new RuntimeCoordinator.Snapshot(map, positions, facing, flags, once, perLoad,
            worldNpcs, localRoutines, variables),
            people, new Inventory(bag), silver, scopes, paid);
    }

    private static void writeCursor(DataOutputStream out, NpcRoutine.CursorState cursor) throws IOException {
        out.writeInt(cursor.index());
        out.writeDouble(cursor.remaining());
    }

    private static NpcRoutine.CursorState readCursor(DataInputStream in) throws IOException {
        return new NpcRoutine.CursorState(in.readInt(), in.readDouble());
    }

    private static int count(DataInputStream in) throws IOException {
        int n = in.readInt();
        if (n < 0 || n > MAX_ENTRIES) {
            throw new IOException("Invalid save entry count");
        }
        return n;
    }

    private static <K, V> void unique(Map<K, V> map, K key, V value) throws IOException {
        if (map.putIfAbsent(key, value) != null) {
            throw new IOException("Duplicate save key");
        }
    }

    private static <T> void unique(Set<T> set, T value) throws IOException {
        if (!set.add(value)) {
            throw new IOException("Duplicate save entry");
        }
    }

    private static void attributes(DataOutputStream out, Attributes a) throws IOException {
        out.writeInt(a.hp());
        out.writeInt(a.mp());
        out.writeInt(a.attack());
        out.writeInt(a.defense());
        out.writeInt(a.speed());
    }

    private static Attributes attributes(DataInputStream in) throws IOException {
        return new Attributes(in.readInt(), in.readInt(), in.readInt(), in.readInt(), in.readInt());
    }
}

