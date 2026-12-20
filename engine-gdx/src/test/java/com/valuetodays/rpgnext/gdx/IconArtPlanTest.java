package com.valuetodays.rpgnext.gdx;

import com.valuetodays.rpgnext.core.battle.BattleEngine;
import com.valuetodays.rpgnext.core.battle.CombatantDefinition;
import com.valuetodays.rpgnext.core.content.BattleCommandSelection;
import com.valuetodays.rpgnext.core.content.GameSession;
import com.valuetodays.rpgnext.core.content.SaveFile;
import com.valuetodays.rpgnext.core.item.ItemDefinition.Medicine;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;

class IconArtPlanTest {
    @TempDir Path directory;
    private static final String JSON = """
        {"format":1,"staticImages":{
          "medicine":{"image":"actors/temporary-roles.png","size":[96,2304],
                      "region":[0,0,32,32],"drawSize":[32,32],"anchor":[16,0]},
          "equipment":{"image":"actors/temporary-roles.png","size":[96,2304],
                       "region":[32,0,32,64],"drawSize":[32,32],"anchor":[16,0]},
          "technique":{"image":"actors/temporary-roles.png","size":[96,2304],
                       "region":[64,0,32,32],"drawSize":[32,32],"anchor":[16,0]}
        },"itemIcons":{"herb":"medicine","sword":"equipment","letter":"medicine"},
          "skillIcons":{"slash":"technique","wind":"technique","heal":"medicine"}
        }
        """;
    private static final String PRESENTATION = "content/presentation.json";

    private static Path configure(Path root, String revision) throws Exception {
        StoryContentBundle.exportBundled(root);
        Path manifest = root.resolve(StoryContentBundle.MANIFEST);
        var old = StoryContentBundle.load(root);
        Files.writeString(manifest, Files.readString(manifest).replace("revision=" + old.manifest().revision(),
            "revision=" + revision).stripTrailing() + "\npresentation=" + PRESENTATION + "\n");
        Files.writeString(root.resolve(PRESENTATION), JSON);
        return root;
    }

    @Test void contentOnlyIconsPreserveRulesSaveAndRollback() throws Exception {
        Path home = directory.resolve("home");
        String first = ContentInstallation.initialize(home);
        var before = StoryContentBundle.load(ContentInstallation.resolve(home));
        var original = GameSession.forChapter(before.base(), before.chapter());
        original.newGame();
        var saved = original.snapshot();
        Path save = directory.resolve("save.dat");
        SaveFile.write(save, saved);
        assertTrue(before.art().iconArt().items().isEmpty());
        assertTrue(before.art().iconArt().skills().isEmpty());

        Path source = configure(directory.resolve("pack"), "icons-v1");
        assertEquals("icons-v1", ContentInstallation.install(home, source));
        assertEquals(first, ContentInstallation.resolve(home).getFileName().toString());
        ContentInstallation.activate(home, "icons-v1");
        var after = StoryContentBundle.load(ContentInstallation.resolve(home));
        var art = after.art().iconArt();
        assertEquals("medicine", art.item("herb"));
        assertEquals("equipment", art.item("sword"));
        assertEquals("medicine", art.item("letter"));
        assertEquals("technique", art.skill("slash"));
        assertEquals("technique", art.skill("wind")); // not yet learned
        assertEquals("medicine", art.skill("heal")); // different character
        assertNull(art.item("tonic"));
        assertNull(art.item("slash"));
        assertNull(art.skill("herb"));
        assertNull(art.skill("thrust"));
        assertNull(art.item(null));
        assertNull(art.skill(null));
        assertEquals(1, after.staticImages().images().size());
        var rowIcon = after.staticImages().contain(art.item("sword"), 44, 100, 32, 32);
        assertEquals(16f, rowIcon.width());
        assertEquals(32f, rowIcon.height());
        assertEquals(52f, rowIcon.x());
        var detailIcon = after.staticImages().contain(art.item("herb"), 854, 120, 64, 64);
        assertEquals(64f, detailIcon.width());
        assertEquals(64f, detailIcon.height());
        assertEquals(before.base().battle(), after.base().battle());
        assertEquals(before.base().inventory(), after.base().inventory());
        var updated = GameSession.forChapter(after.base(), after.chapter());
        updated.restore(SaveFile.read(save));
        assertEquals(saved, updated.snapshot());

        ContentInstallation.activate(home, first);
        var rollback = StoryContentBundle.load(ContentInstallation.resolve(home));
        assertTrue(rollback.art().iconArt().items().isEmpty());
        var restored = GameSession.forChapter(rollback.base(), rollback.chapter());
        restored.restore(SaveFile.read(save));
        assertEquals(saved, restored.snapshot());
    }

    @Test void actualBattleMenuUsesStableAbilityIdentityWithoutChangingCommands() throws Exception {
        var bundle = StoryContentBundle.load(configure(directory.resolve("pack"), "menu-icons"));
        var pack = bundle.base();
        var icon = bundle.art().iconArt();
        var enemy = BattleEngine.Entry.full(new CombatantDefinition("test_enemy", "Test",
            CombatantDefinition.Side.ENEMY, false, 40, 0, 2, 1, 1), List.of());
        var battle = new BattleEngine(List.of(pack.battle().hero(), enemy), n -> 0,
            pack.inventory().initial(), Map.of("herb", (Medicine) pack.inventory().item("herb")));
        var before = battle.combatants();
        var menu = new BattleCommandSelection(battle);
        assertNull(icon.ability(menu.menuEntries().getFirst().abilityKind(),
            menu.menuEntries().getFirst().abilityId()));
        menu.menuMove(1);
        assertTrue(menu.menuChoose());
        var skill = menu.menuEntries().getFirst();
        assertEquals("slash", skill.abilityId());
        assertEquals("technique", icon.ability(skill.abilityKind(), skill.abilityId()));
        assertTrue(menu.menuChoose());
        assertTrue(menu.menuChoose());
        assertEquals("technique", icon.command(menu.commands().getFirst()));
        assertEquals("slash", menu.commands().getFirst().skillId());
        menu.menuBack();
        menu.menuMove(2);
        assertTrue(menu.menuChoose());
        var item = menu.menuEntries().getFirst();
        assertEquals("herb", item.abilityId());
        assertEquals("medicine", icon.ability(item.abilityKind(), item.abilityId()));
        assertTrue(menu.menuChoose());
        assertTrue(menu.menuChoose());
        assertEquals("medicine", icon.command(menu.commands().getFirst()));
        assertEquals("herb", menu.commands().getFirst().itemId());
        assertEquals(before, battle.combatants());
        assertEquals(0, battle.round());
        assertEquals(pack.inventory().initial().count("herb"), battle.bag().count("herb"));
    }

    @Test void contentCanReuseAnIdAcrossIndependentItemAndSkillNamespaces() throws Exception {
        Path source = configure(directory.resolve("pack"), "same-id");
        var bundle = StoryContentBundle.load(source);
        Path items = source.resolve(bundle.manifest().rules().get("items"));
        Files.writeString(items, Files.readString(items).replace("\"items\": [",
            "\"items\": [{\"id\":\"slash\",\"name\":\"Test goods\",\"type\":\"GOODS\",\"quest\":false},"));
        Files.writeString(source.resolve(PRESENTATION), JSON.replace("\"itemIcons\":{",
            "\"itemIcons\":{\"slash\":\"equipment\","));
        var icons = StoryContentBundle.load(source).art().iconArt();
        assertEquals("equipment", icons.item("slash"));
        assertEquals("technique", icons.skill("slash"));
    }

    @Test void wrongReferencesDuplicateFieldsAndTypesRejectInstallation() throws Exception {
        Path home = directory.resolve("home");
        String first = ContentInstallation.initialize(home);
        Path source = configure(directory.resolve("pack"), "bad-icons");
        Path presentation = source.resolve(PRESENTATION);
        for (String invalid : List.of(
            JSON.replace("\"herb\":\"medicine\"", "\"unknown_item\":\"medicine\""),
            JSON.replace("\"slash\":\"technique\"", "\"unknown_skill\":\"technique\""),
            JSON.replace("\"herb\":\"medicine\"", "\"herb\":\"absent\""),
            JSON.replace("\"slash\":\"technique\"", "\"slash\":\"absent\""),
            JSON.replace("\"herb\":\"medicine\"", "\"herb\":null"),
            JSON.replace("\"herb\":\"medicine\"", "\"herb\":\"medicine\",\"herb\":\"equipment\""),
            JSON.replace("\"itemIcons\"", "\"itemIconz\""),
            JSON.replace("\"letter\":\"medicine\"", "\"letter\":{}"))) {
            assertNotEquals(JSON, invalid);
            Files.writeString(presentation, invalid);
            assertThrows(IOException.class, () -> StoryContentBundle.load(source));
            assertThrows(IOException.class, () -> ContentInstallation.install(home, source));
            assertEquals(first, ContentInstallation.resolve(home).getFileName().toString());
            assertFalse(Files.exists(home.resolve("versions/bad-icons")));
        }
    }

    @Test void legacyArtKeysAreEquivalentAndCannotMixWithIndependentPresentation() throws Exception {
        Path source = configure(directory.resolve("pack"), "legacy-icons");
        var bundle = StoryContentBundle.load(source);
        Path art = source.resolve(bundle.manifest().art());
        Files.writeString(art, Files.readString(art).stripTrailing() + """
            
            itemIcon.herb=medicine
            """);
        assertThrows(IOException.class, () -> StoryContentBundle.load(source));
        Path manifest = source.resolve(StoryContentBundle.MANIFEST);
        Files.writeString(manifest, Files.readString(manifest).replace("presentation=" + PRESENTATION + "\n", ""));
        Files.writeString(art, """
            
            staticImages=medicine
            staticImage.medicine.image=actors/temporary-roles.png
            staticImage.medicine.size=96,2304
            staticImage.medicine.region=0,0,32,32
            staticImage.medicine.drawSize=32,32
            staticImage.medicine.anchor=16,0
            skillIcon.slash=medicine
            """, java.nio.file.StandardOpenOption.APPEND);
        var old = StoryContentBundle.load(source);
        assertEquals("medicine", old.art().iconArt().item("herb"));
        assertEquals("medicine", old.art().iconArt().skill("slash"));
    }
}
