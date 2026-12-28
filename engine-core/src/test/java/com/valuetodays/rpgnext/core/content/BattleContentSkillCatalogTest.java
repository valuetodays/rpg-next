package com.valuetodays.rpgnext.core.content;

import com.valuetodays.rpgnext.core.battle.SkillDefinition;
import org.junit.jupiter.api.Test;

import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;

import static org.junit.jupiter.api.Assertions.*;

class BattleContentSkillCatalogTest {
    private static String prologue() throws Exception {
        try (var stream = ContentLoader.class.getResourceAsStream("/content/prologue.properties")) {
            assertNotNull(stream);
            return new String(stream.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    private static BattleContent base() throws Exception {
        return ContentLoader.load(new StringReader(prologue())).battle();
    }

    @Test void loadedCatalogIncludesUnassignedSkillsWithoutGrantingThem() throws Exception {
        var source = prologue().replace("skills=slash,wind,heal,thrust", "skills=slash,wind,heal,thrust,trial_study")
            + "\nskill.trial_study.name=测试武学\nskill.trial_study.mp=1\nskill.trial_study.effect=DAMAGE\nskill.trial_study.power=2\n";
        var battle = ContentLoader.load(new StringReader(source)).battle();
        // The classified rule reader converges on the same catalog parser.
        var rules = new HashMap<String, String>();
        var remaining = new StringBuilder();
        for (var line : source.lines().toList()) {
            int separator = line.indexOf('=');
            if (separator > 0 && ContentLoader.classifiedRuleKey(line.substring(0, separator).strip())) {
                rules.put(line.substring(0, separator).strip(), line.substring(separator + 1).strip());
            } else {
                remaining.append(line).append('\n');
            }
        }
        var classified = ContentLoader.loadClassified(new StringReader(remaining.toString()), rules).battle();
        assertEquals(battle, classified);
        var trial = battle.skill("trial_study");
        assertEquals("trial_study", trial.id());
        assertEquals(5, battle.skills().size());
        assertFalse(battle.heroGrowth().skills(Long.MAX_VALUE).contains(trial));
        assertTrue(battle.companions().stream().noneMatch(c -> c.growth().skills(Long.MAX_VALUE).contains(trial)));
        assertTrue(battle.encounters().values().stream().flatMap(e -> e.enemies().stream())
            .noneMatch(e -> e.skills().contains(trial)));
        assertThrows(IllegalArgumentException.class, () -> battle.skill("missing"));
        assertThrows(UnsupportedOperationException.class, () -> battle.skills().clear());
    }

    @Test void directConstructionDerivesReferencesAndValidatesExplicitDirectory() throws Exception {
        var original = base();
        var derived = new BattleContent(original.heroGrowth(), original.encounters(), original.companions());
        assertEquals(original.skills(), derived.skills());
        var missing = new HashMap<>(original.skills());
        missing.remove("slash");
        assertThrows(IllegalArgumentException.class, () -> new BattleContent(original.heroGrowth(),
            original.encounters(), original.companions(), missing));
        var conflict = new HashMap<>(original.skills());
        conflict.put("slash", new SkillDefinition("slash", "other", 1, SkillDefinition.Effect.DAMAGE, 1));
        assertThrows(IllegalArgumentException.class, () -> new BattleContent(original.heroGrowth(),
            original.encounters(), original.companions(), conflict));
        var mismatch = new HashMap<>(original.skills());
        mismatch.put("wrong_key", original.skill("slash"));
        assertThrows(IllegalArgumentException.class, () -> new BattleContent(original.heroGrowth(),
            original.encounters(), original.companions(), mismatch));
    }

    @Test void explicitDirectoryIsDefensivelyCopied() throws Exception {
        var original = base();
        var mutable = new HashMap<>(original.skills());
        var extra = new SkillDefinition("trial_extra", "extra", 1, SkillDefinition.Effect.DAMAGE, 2);
        mutable.put(extra.id(), extra);
        var battle = new BattleContent(original.heroGrowth(), original.encounters(), original.companions(), mutable);
        mutable.clear();
        assertEquals(extra, battle.skill(extra.id()));
        assertEquals(original.skills().size() + 1, battle.skills().size());
        assertEquals(original.hero(), battle.hero());
    }
}
