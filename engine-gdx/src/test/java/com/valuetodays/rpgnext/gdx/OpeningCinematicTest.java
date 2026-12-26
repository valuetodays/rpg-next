package com.valuetodays.rpgnext.gdx;

import com.valuetodays.rpgnext.core.GridMovement.Direction;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class OpeningCinematicTest {
    private static OpeningCinematic opening() throws Exception {
        return new OpeningCinematic(StoryContentBundle.load((java.nio.file.Path) null).opening());
    }
    @Test void timelineMovesFromRainyVillageToInnThenMorningCard() throws Exception {
        var opening = opening();

        var start = opening.frame();
        assertEquals("rainy_approach", start.shot());
        assertEquals("M01", start.mapId());
        assertTrue(start.outdoors());
        assertTrue(start.walking());
        assertEquals(Direction.LEFT, start.facing());
        assertEquals(.48f, start.rainVolume(), .0001f);
        assertFalse(start.titleCard());
        assertEquals(39.5f * 32, start.heroX());
        assertEquals(20.5f * 32, start.heroY());
        assertEquals(start.heroX(), start.cameraX());
        assertEquals(start.heroY(), start.cameraY());
        assertEquals(StoryAudioPlan.Track.TRAIL, start.music());

        var approach = opening.advance(4.2, false);
        assertTrue(approach.cues().isEmpty());
        var shadow = opening.frame();
        assertEquals("lightning_shadow", shadow.shot());
        assertEquals("M01", shadow.mapId());
        assertFalse(shadow.walking());
        assertEquals(start.mapVisit(), shadow.mapVisit());
        assertEquals(34f * 32, shadow.heroX());
        assertEquals(41.8f * 32, shadow.shadowX());
        assertEquals(Direction.LEFT, shadow.facing());

        var flash = opening.advance(.35, false);
        assertEquals(java.util.List.of(StoryAudioPlan.Cue.THUNDER), flash.cues());
        assertTrue(opening.frame().lightningAlpha() > 0);
        assertTrue(opening.frame().shadowAlpha() > 0);
        assertTrue(opening.frame().shadowX() > shadow.shadowX());

        opening.advance(2.3 - .35, false);
        var inn = opening.frame();
        assertEquals("inn_entry", inn.shot());
        assertEquals("M02", inn.mapId());
        assertFalse(inn.outdoors());
        assertNotEquals(start.mapVisit(), inn.mapVisit());
        assertEquals(10.5f * 32, inn.heroX());
        assertEquals(1.5f * 32, inn.heroY());
        assertEquals(Direction.UP, inn.facing());
        assertEquals(.168f, inn.rainVolume(), .0001f);
        assertTrue(inn.fadeAlpha() > .99f);

        opening.advance(3.2, false);
        var morning = opening.frame();
        assertEquals("morning_card", morning.shot());
        assertTrue(morning.titleCard());
        assertNull(morning.mapId());
        assertEquals("次日清晨", morning.subtitle());
        assertEquals(0f, morning.rainVolume(), .0001f);

        var done = opening.advance(2.3, false);
        assertTrue(done.completed());
        assertTrue(opening.completed());
    }

    @Test void rainyApproachCyclesEachTravelledTileWithoutChangingShotMotion() throws Exception {
        var opening = opening();
        double previous = 0;
        double[] distances = { .125, .375, .625, .875, 1.125, 2.625, 4.875 };
        int[] expected = { 1, 0, 2, 0, 1, 2, 0 };
        for (int i = 0; i < distances.length; i++) {
            double time = distances[i] * 4.2 / 5.5;
            opening.advance(time - previous, false);
            previous = time;
            var frame = opening.frame();
            assertEquals("rainy_approach", frame.shot());
            assertEquals((39.5 - distances[i]) * 32, frame.heroX(), .001);
            assertEquals(20.5 * 32, frame.heroY(), .001);
            assertEquals(expected[i], StoryArtPlan.walkFrame(frame.walking(), frame.walkProgress()));
        }
        opening.advance(4.2 - previous + .00001, false);
        var stopped = opening.frame();
        assertEquals("lightning_shadow", stopped.shot());
        assertFalse(stopped.walking());
        assertEquals(0f, stopped.walkProgress());
        assertEquals(0, StoryArtPlan.walkFrame(stopped.walking(), stopped.walkProgress()));
    }

    @Test void innGaitRemainsDistanceBasedAndIndependentOfFrameSize() throws Exception {
        var oneDelta = opening();
        var manyDeltas = opening();
        double elapsed = 4.2 + 2.3 + 3.2 * 1.625 / 1.8;
        oneDelta.advance(elapsed, false);
        double remaining = elapsed;
        while (remaining > .017) {
            manyDeltas.advance(.017, false);
            remaining -= .017;
        }
        manyDeltas.advance(remaining, false);
        var first = oneDelta.frame();
        var second = manyDeltas.frame();
        assertEquals("inn_entry", first.shot());
        assertEquals(first.shot(), second.shot());
        assertEquals((1.5 + 1.625) * 32, first.heroY(), .001);
        assertEquals(first.heroY(), second.heroY(), .001);
        assertEquals(.625, first.walkProgress(), .0001);
        assertEquals(first.walkProgress(), second.walkProgress(), .0001);
        assertEquals(2, StoryArtPlan.walkFrame(first.walking(), first.walkProgress()));
        assertEquals(2, StoryArtPlan.walkFrame(second.walking(), second.walkProgress()));
    }

    @Test void thunderIsEmittedExactlyOnceAndSkipDoesNotEmitIt() throws Exception {
        var opening = opening();
        assertEquals(java.util.List.of(StoryAudioPlan.Cue.THUNDER), opening.advance(4.45, false).cues());
        assertTrue(opening.advance(.01, false).cues().isEmpty());

        var skipped = opening();
        var result = skipped.advance(0, true);
        assertTrue(result.cues().isEmpty());
        assertTrue(result.completed());
        assertTrue(skipped.frame().titleCard());
        assertTrue(skipped.advance(1, false).completed());
    }

    @Test void distantMovingShadowPreservesLegacyTimingAndOtherShots() throws Exception {
        var bundle = StoryContentBundle.load((java.nio.file.Path) null);
        var legacy = OpeningPlan.load(null, path -> { throw new java.io.IOException("No fallback read"); }, bundle.maps());
        assertEquals(legacy.totalSeconds(), bundle.opening().totalSeconds());
        assertEquals(12, bundle.opening().totalSeconds(), 1e-9);
        var player = new OpeningCinematic(bundle.opening());
        var previous = new OpeningCinematic(legacy);
        for (int i = 0; i < 121; i++) {
            var frame = player.frame();
            if (frame.shot().equals("lightning_shadow")) {
                assertEquals(38.5f * 32, previous.frame().shadowX());
                assertEquals(previous.frame().heroX(), frame.heroX());
                assertEquals(previous.frame().lightningAlpha(), frame.lightningAlpha());
                double distance = Math.hypot(frame.heroX() - frame.shadowX(), frame.heroY() - frame.shadowY()) / 32;
                assertTrue(distance >= 8 && distance <= 10);
            } else {
                assertEquals(previous.frame(), frame);
            }
            assertEquals(previous.advance(.1, false), player.advance(.1, false));
        }
        var large = new OpeningCinematic(bundle.opening());
        assertEquals(java.util.List.of(StoryAudioPlan.Cue.THUNDER), large.advance(120, false).cues());
        assertTrue(large.completed());
        assertTrue(large.advance(1, false).cues().isEmpty());
    }

    @Test void rejectsInvalidTimeAndKeepsAllFramesWithinVisualRanges() throws Exception {
        var opening = opening();
        assertThrows(IllegalArgumentException.class, () -> opening.advance(-.1, false));
        assertThrows(IllegalArgumentException.class, () -> opening.advance(Double.NaN, false));

        for (int i = 0; i < 130; i++) {
            var frame = opening.frame();
            assertTrue(frame.walkProgress() >= 0 && frame.walkProgress() <= 1);
            assertTrue(frame.shadowAlpha() >= 0 && frame.shadowAlpha() <= 1);
            assertTrue(frame.lightningAlpha() >= 0 && frame.lightningAlpha() <= 1);
            assertTrue(frame.fadeAlpha() >= 0 && frame.fadeAlpha() <= 1);
            assertTrue(frame.rainVolume() >= 0 && frame.rainVolume() <= .48f);
            opening.advance(.1, false);
        }
        assertTrue(opening.completed());
    }
}
