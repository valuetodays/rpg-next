package com.valuetodays.rpgnext.gdx;

import com.valuetodays.rpgnext.gdx.PlaytestAudit.Door;
import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;

class PlaytestAuditTest {
    @Test void physicalRoutesCoverBundledAndIntegratedContent(@TempDir Path root) throws Exception {
        var bundled = StoryContentBundle.load((Path) null);
        var integrated = IntegratedPlaytestTest.assembled(root);
        for (var bundle : List.of(bundled, integrated)) {
            var report = PlaytestAudit.inspect(bundle);
            assertEquals(8, report.maps());
            assertEquals(14, report.doors());
            assertTrue(report.events() > report.doors());
        }
        PlaytestAudit.matchImages(integrated.manifest().assets(), IntegratedPlaytest.inventory());
        assertEquals(51, PlaytestAudit.inspect(integrated).images());
    }

    @Test void brokenAndOneWayLinksIdentifyTheEventOrAffectedMap() {
        var maps = Set.of("home", "inn", "yard");
        var bad = assertThrows(IllegalArgumentException.class, () -> PlaytestAudit.checkRoutes("home", maps,
            List.of(new Door("home", "shop_door", "unknown"))));
        assertTrue(bad.getMessage().contains("shop_door"));
        assertTrue(bad.getMessage().contains("unknown"));
        var trapped = assertThrows(IllegalArgumentException.class, () -> PlaytestAudit.checkRoutes("home", maps,
            List.of(new Door("home", "to_inn", "inn"), new Door("yard", "back", "home"))));
        assertTrue(trapped.getMessage().contains("unreachable=[yard]"));
        assertTrue(trapped.getMessage().contains("no return=[inn]"));
    }

    @Test void rejectsAmbiguousNamesAndUnlistedOrMissingImagesBeforeInstallation() {
        String digest = "a".repeat(64) + " ";
        for (String name : List.of("../asset.png", "x/../y.png", "/bad.png", "x//y.png", "c:/bad.png", "x.zip")) {
            assertThrows(IOException.class, () -> PlaytestAudit.inventory(List.of(digest + name)));
        }
        assertThrows(IOException.class, () -> PlaytestAudit.inventory(List.of("truncated")));
        assertThrows(IOException.class, () -> PlaytestAudit.inventory(List.of(digest + "a.png", digest + "A.png")));
        var error = assertThrows(IOException.class, () -> PlaytestAudit.matchImages(
            List.of("tiles.tsj", "missing.png"), List.of(digest + "extra.png")));
        assertTrue(error.getMessage().contains("missing.png"));
        assertTrue(error.getMessage().contains("extra.png"));
    }
}
