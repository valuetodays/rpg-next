package com.valuetodays.rpgnext.gdx;

import com.valuetodays.rpgnext.core.GridMovement.Direction;
import com.valuetodays.rpgnext.core.battle.BattleEngine;
import com.valuetodays.rpgnext.core.battle.CombatantDefinition;
import com.valuetodays.rpgnext.core.event.EventDefinition.Pose;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import static com.valuetodays.rpgnext.core.battle.BattleEngine.*;
import static com.valuetodays.rpgnext.core.battle.CombatantDefinition.Side.*;
import static com.valuetodays.rpgnext.gdx.BattleActorAssets.Action.*;
import static org.junit.jupiter.api.Assertions.*;

class BattleActorAssetsTest {
    @TempDir Path directory;

    private static final String JSON = """
        {"format":1,"battleActors":{
          "char_a":{
            "ATTACK":{"image":"actors/temporary-roles.png","size":[96,2304],
                      "frames":[[0,128,32,64,100],[32,128,32,64,200]],
                      "drawSize":[40,60],"anchor":[12,4],"loop":false},
            "IDLE":{"image":"actors/temporary-roles.png","size":[96,2304],
                    "frames":[[0,128,32,64,100],[32,128,32,64,200]],
                    "drawSize":[40,60],"anchor":[12,4],"loop":true}
          }
        }}
        """;

    @Test void externalBundleUsesExistingPlaceholderAndPreservesMapAndRules() throws Exception {
        var root = directory.resolve("pack");
        StoryContentBundle.exportBundled(root);
        var before = StoryContentBundle.load(root);
        assertTrue(before.battleActors().images().isEmpty());
        var manifest = root.resolve(StoryContentBundle.MANIFEST);
        Files.writeString(manifest, Files.readString(manifest) + "\npresentation=content/presentation.json\n");
        var file = root.resolve("content/presentation.json");
        Files.writeString(file, JSON);
        var after = StoryContentBundle.load(root);
        assertEquals(before.base().battle(), after.base().battle());
        assertEquals(before.actorSprites().frame("player", before.art().role("player"), Direction.RIGHT, 0, Pose.STANDING),
            after.actorSprites().frame("player", after.art().role("player"), Direction.RIGHT, 0, Pose.STANDING));
        var assets = after.battleActors();
        assertEquals(1, assets.images().size());
        var right = assets.draw("char_a", new BattleActorAssets.State(ATTACK, .1), 100, 80, false);
        assertEquals(new BattleActorAssets.Frame(32, 128, 32, 64, 200), right.frame());
        assertEquals(88f, right.x());
        assertEquals(76f, right.y());
        assertFalse(right.flipX());
        var left = assets.draw("char_a", new BattleActorAssets.State(ATTACK, 8), 100, 80, true);
        assertEquals(right.frame(), left.frame());
        assertEquals(72f, left.x());
        assertEquals(76f, left.y());
        assertTrue(left.flipX());
        assertEquals(0, assets.draw("char_a", new BattleActorAssets.State(IDLE, .3), 0, 0, false).frame().x());
        assertEquals(32, assets.draw("char_a", new BattleActorAssets.State(IDLE, .41), 0, 0, false).frame().x());
        assertNull(assets.draw("char_a", new BattleActorAssets.State(CAST, 0), 0, 0, false));
        assertNull(assets.draw("chapter_shortknife", new BattleActorAssets.State(ATTACK, 0), 0, 0, true));

        var home = directory.resolve("installation");
        var installed = ContentInstallation.install(home, root);
        ContentInstallation.activate(home, installed);
        var reloaded = StoryContentBundle.load(ContentInstallation.resolve(home));
        assertEquals(right, reloaded.battleActors().draw("char_a",
            new BattleActorAssets.State(ATTACK, .1), 100, 80, false));

        for (String invalid : List.of(
            JSON.replace("\"char_a\"", "\"unknown\""),
            JSON.replace("\"ATTACK\"", "\"UNKNOWN\""),
            JSON.replace("\"ATTACK\"", "\"IDLE\""),
            JSON.replace("\"loop\":false", "\"loop\":\"false\""),
            JSON.replace("[0,128,32,64,100]", "[0,128,32,64,0]"),
            JSON.replace("[0,128,32,64,100]", "[90,128,32,64,100]"),
            JSON.replace("[96,2304]", "[96,2303]"),
            JSON.replace("[12,4]", "[41,4]"),
            JSON.replace("actors/temporary-roles.png", "actors/missing.png"))) {
            assertNotEquals(JSON, invalid);
            Files.writeString(file, invalid);
            assertThrows(IOException.class, () -> StoryContentBundle.load(root));
        }
    }

    private static View view(String id, int hp) {
        return new View(new CombatantDefinition(id, id, id.equals("hero") ? PARTY : ENEMY,
            id.equals("hero"), 20, 0, 6, 0, 10), hp, 0, Set.of(), List.of());
    }

    @Test void resolvedActionSelectsClipWithoutChangingTimelineOrSnapshots() {
        var before = List.of(view("hero", 20), view("enemy", 10));
        var after = List.of(view("hero", 20), view("enemy", 4));
        var attack = new ActionRecord(1, "hero", "enemy", Outcome.ATTACK, 6, "attack", after);
        var playback = new BattlePlayback(before, List.of(attack), after);
        assertEquals(ATTACK, BattleActorAssets.state(before.getFirst(), playback, 5).action());
        assertEquals(IDLE, BattleActorAssets.state(before.getLast(), playback, 5).action());
        playback.advance(.31);
        assertEquals(IDLE, BattleActorAssets.state(before.getLast(), playback, 5).action());
        playback.advance(.02);
        var hit = BattleActorAssets.state(playback.visible().getLast(), playback, 5);
        assertEquals(HIT, hit.action());
        assertEquals(.01, hit.seconds(), 1e-8);
        assertEquals(ATTACK, BattleActorAssets.state(playback.visible().getFirst(), playback, 5).action());
        assertEquals(after, playback.visible());
        playback.skip();
        assertEquals(IDLE, BattleActorAssets.state(after.getLast(), playback, 5).action());
        assertEquals(after, playback.visible());
    }

    @Test void defeatRevivalAndOtherActionTypesAreSelectedFromVisibleState() {
        var before = List.of(view("hero", 20), view("enemy", 6));
        var after = List.of(view("hero", 20), view("enemy", 0));
        var attack = new ActionRecord(1, "hero", "enemy", Outcome.ATTACK, 6, "attack", after);
        var playback = new BattlePlayback(before, List.of(attack), after);
        playback.advance(.32);
        assertEquals(DOWN, BattleActorAssets.state(playback.visible().getLast(), playback, 3).action());
        playback.skip();
        assertEquals(DOWN, BattleActorAssets.state(after.getLast(), playback, 3).action());

        for (var outcome : List.of(Outcome.SKILL, Outcome.ITEM, Outcome.DEFEND,
            Outcome.ESCAPE_SUCCEEDED, Outcome.ESCAPE_FAILED, Outcome.WAIT,
            Outcome.SKIPPED, Outcome.STATUS_EXPIRED)) {
            var record = new ActionRecord(1, "hero", null, outcome, 0, "action", before);
            var p = new BattlePlayback(before, List.of(record), before);
            var expected = switch (outcome) {
                case SKILL -> CAST;
                case ITEM -> ITEM;
                case DEFEND -> GUARD;
                case ESCAPE_SUCCEEDED, ESCAPE_FAILED -> ESCAPE;
                default -> IDLE;
            };
            assertEquals(expected, BattleActorAssets.state(before.getFirst(), p, 3).action());
        }
        var revive = new ActionRecord(1, "hero", "enemy", Outcome.SKILL, 6, "revive", before);
        var revival = new BattlePlayback(after, List.of(revive), before);
        assertEquals(DOWN, BattleActorAssets.state(after.getLast(), revival, 3).action());
        revival.advance(.32);
        assertEquals(IDLE, BattleActorAssets.state(revival.visible().getLast(), revival, 3).action());
    }

    @Test void actualBattleOutcomeIndependentOfPresentation() {
        var battle = new BattleEngine(List.of(
            Entry.full(view("hero", 20).definition(), List.of()),
            Entry.full(view("enemy", 20).definition(), List.of())), n -> 0);
        var initial = battle.combatants();
        var result = battle.resolve(List.of(Command.attack("hero", "enemy")));
        var end = battle.combatants();
        var playback = new BattlePlayback(initial, result.actions(), end);
        while (!playback.finished()) {
            for (var visible : playback.visible()) {
                BattleActorAssets.state(visible, playback, 2);
            }
            playback.advance(.05);
        }
        assertEquals(end, battle.combatants());
        assertEquals(end, playback.visible());
    }
}
