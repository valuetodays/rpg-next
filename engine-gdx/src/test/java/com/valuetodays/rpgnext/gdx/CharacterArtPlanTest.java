package com.valuetodays.rpgnext.gdx;

import com.valuetodays.rpgnext.core.event.EventDefinition.Say;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;

class CharacterArtPlanTest {
    @TempDir Path directory;

    private static final String JSON = """
        {"format":1,"staticImages":{
          "hero_neutral":{"image":"actors/temporary-roles.png","size":[96,2304],
                          "region":[0,0,32,32],"drawSize":[64,64],"anchor":[32,0]},
          "hero_happy":{"image":"actors/temporary-roles.png","size":[96,2304],
                        "region":[32,0,32,32],"drawSize":[64,64],"anchor":[32,0]},
          "hero_full":{"image":"actors/temporary-roles.png","size":[96,2304],
                       "region":[0,0,32,64],"drawSize":[224,336],"anchor":[112,0]},
          "npc_neutral":{"image":"actors/temporary-roles.png","size":[96,2304],
                         "region":[0,768,32,32],"drawSize":[64,64],"anchor":[32,0]}
        },"characterArt":{
          "player":{"portraits":{"NEUTRAL":"hero_neutral","HAPPY":"hero_happy"},"illustration":"hero_full"},
          "net_mender":{"portraits":{"NEUTRAL":"npc_neutral"}},
          "healer":{"illustration":"hero_full"}
        }}
        """;
    private static final String EVENT = "map.M01.event.net_mender_chat.action.";
    private static Say dialogue(StoryContentBundle bundle, int index) {
        var event = bundle.chapter().catalog().map("M01").events().stream()
            .filter(e -> e.id().equals("net_mender_chat")).findFirst().orElseThrow();
        return (Say) event.actions().get(index);
    }

    private static Path configure(Path root) throws Exception {
        StoryContentBundle.exportBundled(root);
        Path manifest = root.resolve(StoryContentBundle.MANIFEST);
        Files.writeString(manifest, Files.readString(manifest).stripTrailing()
            + "\npresentation=content/presentation.json\n");
        Files.writeString(root.resolve("content/presentation.json"), JSON);
        return root;
    }

    @Test void explicitIdentitySelectsExpressionAndFallsBackPerCharacter() throws Exception {
        Path root = configure(directory.resolve("pack"));
        var before = StoryContentBundle.load(root);
        var oldLine = dialogue(before, 0);
        assertNull(oldLine.portraitActor());
        assertNull(oldLine.expression());
        assertNull(before.art().characterArt().portrait(oldLine.portraitActor(), oldLine.expression()));

        Path chapter = root.resolve(before.manifest().chapter());
        Files.writeString(chapter, Files.readString(chapter)
            + "\n" + EVENT + "1.portraitActor=player\n" + EVENT + "1.expression=HAPPY\n"
            + EVENT + "2.portraitActor=net_mender\n" + EVENT + "2.expression=WORRIED\n"
            + EVENT + "3.portraitActor=player\n");
        var after = StoryContentBundle.load(root);
        var art = after.art().characterArt();
        assertEquals(oldLine.speaker(), dialogue(after, 0).speaker());
        assertEquals(oldLine.text(), dialogue(after, 0).text());
        assertEquals("hero_happy", art.portrait(dialogue(after, 0).portraitActor(), dialogue(after, 0).expression()));
        assertEquals("npc_neutral", art.portrait(dialogue(after, 1).portraitActor(), dialogue(after, 1).expression()));
        assertEquals("hero_neutral", art.portrait(dialogue(after, 2).portraitActor(), dialogue(after, 2).expression()));
        assertNull(art.portrait(dialogue(after, 3).portraitActor(), dialogue(after, 3).expression()));
        assertEquals("hero_neutral", art.portrait("player", "CUSTOM_EXPRESSION"));
        assertEquals("hero_neutral", art.portrait("player", null));
        assertNull(art.portrait("net_mender_display_name", null));
        assertNull(art.portrait("healer", null));
        assertNull(art.portrait("merchant", null));
        assertEquals("hero_full", art.illustration("player"));
        assertEquals("hero_full", art.illustration("healer"));
        assertNull(art.illustration("net_mender"));
        assertEquals("hero_happy", art.portrait("player", "HAPPY"));
        assertEquals(1, after.staticImages().images().size());
        assertEquals(64f, after.staticImages().contain(art.portrait("player", "HAPPY"), 44, 45, 64, 64).height());
        var illustration = after.staticImages().contain(art.illustration("player"), 368, 104, 224, 336);
        assertEquals(168f, illustration.width());
        assertEquals(336f, illustration.height());
        assertEquals(before.base().battle(), after.base().battle());

        Path home = directory.resolve("home");
        String revision = ContentInstallation.install(home, root);
        ContentInstallation.activate(home, revision);
        var reloaded = StoryContentBundle.load(ContentInstallation.resolve(home));
        assertEquals(dialogue(after, 0), dialogue(reloaded, 0));
        assertEquals("hero_happy", reloaded.art().characterArt().portrait("player", "HAPPY"));
    }

    @Test void rejectsInvalidExplicitIdentityAssetAndExpressionReferences() throws Exception {
        var root = configure(directory.resolve("pack"));
        var bundle = StoryContentBundle.load(root);
        Path file = root.resolve("content/presentation.json");
        for (String invalid : List.of(
            JSON.replace("\"player\"", "\"unknown_actor\""),
            JSON.replace("\"NEUTRAL\":\"hero_neutral\",", ""),
            JSON.replace("\"HAPPY\":\"hero_happy\"", "\"HAPPY\":\"unknown_image\""),
            JSON.replace("\"HAPPY\"", "\"BAD EXPRESSION\""),
            JSON.replace("\"illustration\":\"hero_full\"", "\"illustration\":\"unknown_image\""),
            JSON.replace("\"illustration\":\"hero_full\"", "\"unknown_field\":\"hero_full\""))) {
            assertNotEquals(JSON, invalid);
            Files.writeString(file, invalid);
            assertThrows(IOException.class, () -> StoryContentBundle.load(root));
        }
        Files.writeString(file, JSON);
        Path chapter = root.resolve(bundle.manifest().chapter());
        String original = Files.readString(chapter);
        for (String invalid : List.of(
            EVENT + "1.portraitActor=not_a_character",
            EVENT + "1.expression=HAPPY",
            EVENT + "1.portraitActor=player\n" + EVENT + "1.expression=BAD EXPRESSION")) {
            Files.writeString(chapter, original + "\n" + invalid + "\n");
            assertThrows(IOException.class, () -> StoryContentBundle.load(root));
        }

        // A known character may have no portrait configured. That is a valid, intentionally blank selection.
        Files.writeString(chapter, original + "\n" + EVENT + "1.portraitActor=merchant\n");
        var valid = StoryContentBundle.load(root);
        assertNull(valid.art().characterArt().portrait(dialogue(valid, 0).portraitActor(), null));
    }
}
