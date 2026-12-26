package com.valuetodays.rpgnext.gdx;

import com.valuetodays.rpgnext.core.GridMovement.Direction;
import com.valuetodays.rpgnext.core.TilePosition;
import com.valuetodays.rpgnext.core.event.GameProgress.EventKey;
import com.valuetodays.rpgnext.core.event.RuntimeCoordinator;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.HexFormat;
import java.util.List;
import java.util.Objects;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;

class QuestHandoffTest {
    @TempDir Path directory;

    static StoryContentBundle candidate(Path root) throws Exception {
        var base = ExternalPresentationCandidateTest.candidate(root).manifest();
        Path manifest = root.resolve("content-pack.properties");
        String updated = Files.readString(manifest).replace("\r\n", "\n")
            .replace("chapter-01-art-d26-09c3-b5a", "chapter-01-art-d26-09c3-c");
        assertEquals("43080a80f186e278037a0e2898e16776e72526dad034e03465a3dff7a5006904", digest(updated));
        Files.writeString(manifest, updated);
        Path chapter = root.resolve(base.chapter());
        List<String> changes;
        try (var stream = Objects.requireNonNull(QuestHandoffTest.class.getResourceAsStream("/c3-c/handoff.properties"))) {
            changes = new String(stream.readAllBytes(), StandardCharsets.UTF_8).lines().toList();
        }
        var keys = new HashSet<String>();
        for (String line : changes) {
            assertTrue(keys.add(line.split("=", 2)[0]), line);
        }
        // The B5a fixture inserts an extra separator before its presentation-only additions.
        var lines = new ArrayList<>(Files.readString(chapter).replace("\r\n", "\n")
            .replace("\n\n\n# D26.09B0", "\n\n# D26.09B0").lines().toList());
        lines.removeIf(line -> line.startsWith("map.M01.event.kite_child_return.")
            || keys.contains(line.split("=", 2)[0]));
        lines.addAll(changes);
        String script = String.join("\n", lines) + "\n";
        assertEquals("deba194a9d5e64f37e4818a04b0dfbb31938303d037aa3d7fea9bdb30319c55f", digest(script));
        Files.writeString(chapter, script);
        return StoryContentBundle.load(root);
    }

    private static String digest(String text) throws Exception {
        return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(text.getBytes(StandardCharsets.UTF_8)));
    }

    @Test void childLeadsFromEveryReachableSideAndOnlyOneRewardSurvivesReload() throws Exception {
        var bundle = candidate(directory.resolve("kite"));
        // South of the child is a tree.
        for (var side : List.of(Direction.LEFT, Direction.RIGHT, Direction.DOWN)) {
            var p = new ChapterOnePlaythroughTest.Playthrough(bundle);
            p.openInvestigation();
            p.door("exit_to_m01", "M01", "from_pharmacy");
            p.talkActor("kite_child", "kite_child_request");
            p.door("east_exit", "M04", "player");
            p.retrieveKite();
            p.door("west_exit", "M01", "from_m04");
            var silver = p.game.silver();
            p.repeatDialogue("aunt", "npc_kite_child_found", "那孩子");
            assertEquals(silver, p.game.silver());
            assertEquals("带着旧纸鸢回青溪村找爱玩的小孩子。", p.game.storyTasks().stream()
                .filter(t -> t.id().equals("kite")).findFirst().orElseThrow().objective());
            assertTrue(p.game.storyItems().stream().anyMatch(i -> i.id().equals("paper_kite")));
            p.roundTrip(directory.resolve("held-" + side + ".sav"));
            var hint = p.game.taskMarkers().stream().filter(m -> m.eventId().equals("kite_child_return"))
                .findFirst().orElseThrow();
            assertEquals(new TilePosition(15, 13), hint.anchor());
            p.interactActorFrom("kite_child", side);
            p.expectEvent("kite_child_return");
            var evidence = new HashSet<String>();
            p.drain(r -> {
                assertFalse(p.game.canSave());
                if (r.movement().process("kite_child") != null) {
                    evidence.add("lead");
                }
                if (r.movement().process("player") != null) {
                    assertEquals(new TilePosition(19, 13), r.movement().position("kite_child"));
                    evidence.add("follow");
                }
                if (r.dialogue() != null && r.dialogue().text().contains("对不起")) {
                    evidence.add("apology");
                }
                if (r.dialogue() != null && r.dialogue().text().contains("儿子梁平")) {
                    evidence.add("owner");
                }
            });
            assertEquals(java.util.Set.of("lead", "follow", "apology", "owner"), evidence);
            assertEquals(new TilePosition(20, 14), p.player());
            p.flag("paper_kite_returned");
            assertTrue(p.game.runtime().progress().completedOnce().contains(new EventKey("M01", "kite_child_return")));
            assertTrue(p.game.storyItems().stream().noneMatch(i -> i.id().equals("paper_kite")));
            p.roundTrip(directory.resolve("returned-" + side + ".sav"));
            p.repeatDialogue("kite_child", "npc_kite_child_returned", "谢谢");
            assertEquals(silver + 5, p.game.silver());
            p.talkActor("aunt", "aunt_kite");
            p.flag("medicine_package_available");
        }
    }

    @Test void motherWaitsAtHomeOnFirstOutdoorFrameAndAfterRestoring() throws Exception {
        var bundle = candidate(directory.resolve("medicine"));
        var p = new ChapterOnePlaythroughTest.Playthrough(bundle);
        p.openInvestigation();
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
        p.interactRegion("q02_counter");
        p.expectEvent("q02_deliver");
        var tail = new ArrayList<String>();
        p.drain(r -> {
            if (r.progress().flag("q02_delivered") && r.dialogue() != null) {
                assertFalse(r.movement().positions().containsKey("q02_customer_inside"));
                tail.add(r.dialogue().speaker());
            }
        });
        assertEquals(List.of("沈舟", "柳清禾"), tail);
        var home = new TilePosition(22, 20);
        var mother = p.game.snapshot().world().worldNpcs().get("char_h");
        assertEquals("M01", mother.mapId());
        assertEquals(home, mother.tile());
        p.roundTrip(directory.resolve("inside.sav"));
        // Bypass door(), which normally advances the NPC routine until it settles.
        p.enter("exit_to_m01");
        p.assertSpawn("M01", "from_pharmacy");
        for (int i = 0; i < 120; i++) {
            var movement = p.game.runtime().movement();
            assertEquals(home, movement.position("q02_customer"));
            assertNull(movement.process("q02_customer"));
            p.game.update(.05, RuntimeCoordinator.Input.NONE);
        }
        p.roundTrip(directory.resolve("outside.sav"));
        assertEquals(home, p.game.runtime().movement().position("q02_customer"));
        p.talkActor("q02_customer", "q02_thanks");
        p.flag("q02_thanked");
        p.repeatDialogue("q02_customer", "npc_q02_customer_delivered", "药拿到了");
    }
}
