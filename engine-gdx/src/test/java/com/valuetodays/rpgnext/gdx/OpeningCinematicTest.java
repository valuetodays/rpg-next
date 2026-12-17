package com.valuetodays.rpgnext.gdx;

import com.valuetodays.rpgnext.core.GridMovement.Direction;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class OpeningCinematicTest {
    @Test void timelineMovesFromRainyVillageToInnThenMorningCard() {
        var opening = new OpeningCinematic();

        var start = opening.frame();
        assertEquals(OpeningCinematic.Shot.RAINY_APPROACH, start.shot());
        assertEquals("M01", start.mapId());
        assertTrue(start.outdoors());
        assertTrue(start.walking());
        assertEquals(Direction.LEFT, start.facing());
        assertEquals(.48f, start.rainVolume(), .0001f);
        assertFalse(start.titleCard());

        var approach = opening.advance(OpeningCinematic.RAINY_APPROACH_SECONDS, false);
        assertFalse(approach.thunder());
        var shadow = opening.frame();
        assertEquals(OpeningCinematic.Shot.LIGHTNING_SHADOW, shadow.shot());
        assertEquals("M01", shadow.mapId());
        assertFalse(shadow.walking());

        var flash = opening.advance(.35, false);
        assertTrue(flash.thunder());
        assertTrue(opening.frame().lightningAlpha() > 0);
        assertTrue(opening.frame().shadowAlpha() > 0);

        opening.advance(OpeningCinematic.LIGHTNING_SHADOW_SECONDS - .35, false);
        var inn = opening.frame();
        assertEquals(OpeningCinematic.Shot.INN_ENTRY, inn.shot());
        assertEquals("M02", inn.mapId());
        assertFalse(inn.outdoors());
        assertEquals(Direction.UP, inn.facing());
        assertEquals(.168f, inn.rainVolume(), .0001f);
        assertTrue(inn.fadeAlpha() > .99f);

        opening.advance(OpeningCinematic.INN_ENTRY_SECONDS, false);
        var morning = opening.frame();
        assertEquals(OpeningCinematic.Shot.MORNING_CARD, morning.shot());
        assertTrue(morning.titleCard());
        assertNull(morning.mapId());
        assertEquals("次日清晨", morning.subtitle());
        assertEquals(0f, morning.rainVolume(), .0001f);

        var done = opening.advance(OpeningCinematic.MORNING_CARD_SECONDS, false);
        assertTrue(done.completed());
        assertTrue(opening.completed());
    }

    @Test void thunderIsEmittedExactlyOnceAndSkipDoesNotEmitIt() {
        var opening = new OpeningCinematic();
        assertTrue(opening.advance(OpeningCinematic.THUNDER_AT_SECONDS, false).thunder());
        assertFalse(opening.advance(.01, false).thunder());

        var skipped = new OpeningCinematic();
        var result = skipped.advance(0, true);
        assertFalse(result.thunder());
        assertTrue(result.completed());
        assertTrue(skipped.frame().titleCard());
        assertTrue(skipped.advance(1, false).completed());
    }

    @Test void rejectsInvalidTimeAndKeepsAllFramesWithinVisualRanges() {
        var opening = new OpeningCinematic();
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
