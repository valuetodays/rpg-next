package com.valuetodays.rpgnext.gdx;

import com.valuetodays.rpgnext.core.battle.BattleEngine;
import com.valuetodays.rpgnext.core.battle.CombatantDefinition;
import com.valuetodays.rpgnext.core.content.GameSession.Mode;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import org.junit.jupiter.api.Test;
import static com.valuetodays.rpgnext.gdx.StoryAudioPlan.*;
import static com.valuetodays.rpgnext.core.battle.BattleEngine.*;
import static com.valuetodays.rpgnext.core.battle.CombatantDefinition.Side.*;
import static org.junit.jupiter.api.Assertions.*;

class StoryAudioTest {
    @Test void everyOriginalTrackAndCueIsBoundedDeterministicAndValidPcm() {
        var hashes = new HashSet<Integer>();
        for (var track : Track.values()) {
            byte[] wav = StoryWave.music(track);
            checkWav(wav);
            assertArrayEquals(wav, StoryWave.music(track));
            assertTrue(hashes.add(Arrays.hashCode(wav)));
        }
        for (var cue : Cue.values()) {
            byte[] wav = StoryWave.effect(cue);
            checkWav(wav);
            assertArrayEquals(wav, StoryWave.effect(cue));
            assertTrue(hashes.add(Arrays.hashCode(wav)));
        }
    }

    private static void checkWav(byte[] bytes) {
        var b = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN);
        assertEquals("RIFF", new String(bytes, 0, 4, java.nio.charset.StandardCharsets.US_ASCII));
        assertEquals(bytes.length - 8, b.getInt(4));
        assertEquals("WAVE", new String(bytes, 8, 4, java.nio.charset.StandardCharsets.US_ASCII));
        assertEquals(1, b.getShort(20));
        assertEquals(1, b.getShort(22));
        assertEquals(StoryWave.RATE, b.getInt(24));
        assertEquals(16, b.getShort(34));
        assertEquals(bytes.length - 44, b.getInt(40));
        assertTrue(bytes.length < 1_000_000);
        int peak = 0;
        for (int i = 44; i < bytes.length; i += 2) {
            peak = Math.max(peak, Math.abs((int) b.getShort(i)));
        }
        assertTrue(peak > 100 && peak < 32767);
        assertEquals(0, b.getShort(44));
        assertEquals(0, b.getShort(bytes.length - 2));
    }

    @Test void modalScreensKeepAreaMusicAndBattleEndingHaveOwnThemes() {
        var village = StoryArtPlan.Theme.VILLAGE;
        for (var mode : List.of(Mode.EXPLORING, Mode.SHOP, Mode.PAUSED, Mode.INVENTORY)) {
            assertEquals(Track.VILLAGE, track(mode, village));
        }
        assertEquals(Track.TITLE, track(Mode.TITLE, null));
        assertEquals(Track.BATTLE, track(Mode.BATTLE, village));
        assertEquals(Track.ENDING, track(Mode.ENDING, StoryArtPlan.Theme.SHRINE));
        assertEquals(Track.TRAIL, track(Mode.EXPLORING, StoryArtPlan.Theme.TRAIL));
        assertEquals(Track.TEMPLE, track(Mode.EXPLORING, StoryArtPlan.Theme.COURTYARD));
    }

    @Test void playbackEmitsImpactOnceAndSkipEmitsNothingFurther() {
        var b = new BattleEngine(List.of(
            Entry.full(new CombatantDefinition("hero", "Hero", PARTY, true, 20, 0, 6, 0, 10), List.of()),
            Entry.full(new CombatantDefinition("enemy", "Enemy", ENEMY, false, 10, 0, 3, 0, 5), List.of())), n -> 0);
        var initial = b.combatants();
        var result = b.resolve(List.of(Command.attack("hero", "enemy")));
        var p = new BattlePlayback(initial, result.actions(), b.combatants());
        assertTrue(p.advance(.31).isEmpty());
        var impact = p.advance(.02);
        assertEquals(1, impact.size());
        assertEquals(Cue.HIT, StoryAudioPlan.impact(impact.getFirst()));
        assertTrue(p.advance(.1).isEmpty());
        p.skip();
        assertTrue(p.advance(1).isEmpty());
        assertEquals(1, b.round());
    }
}
