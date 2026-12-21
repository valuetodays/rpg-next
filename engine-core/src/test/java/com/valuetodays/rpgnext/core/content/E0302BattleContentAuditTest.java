package com.valuetodays.rpgnext.core.content;

import com.valuetodays.rpgnext.core.battle.SkillDefinition;
import com.valuetodays.rpgnext.core.item.ItemDefinition;
import org.junit.jupiter.api.Test;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

class E0302BattleContentAuditTest {
    private static String source() throws Exception {
        try (var input = ContentLoader.class.getResourceAsStream("/content/prologue.properties")) {
            assertNotNull(input);
            return new String(input.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    @Test void externalSkillKindsAndTargetsAreResolvedByExistingParser() throws Exception {
        String base = source();
        for (var change : List.of(
            "skill.slash.effect=DAMAGE",
            "skill.slash.effect=POISON",
            "skill.slash.effect=SLEEP",
            "skill.slash.effect=SEAL",
            "skill.slash.effect=CONFUSE",
            "skill.slash.effect=DEBUFF")) {
            String effect = change.substring(change.indexOf('=') + 1);
            String mutated = base.replace("skill.slash.effect=DAMAGE", change)
                .replace("skill.slash.power=7", "skill.slash.power=" + ("DAMAGE".equals(effect) ? 7 : 0));
            if ("DEBUFF".equals(effect)) {
                mutated = mutated.replace("skill.slash.power=0",
                    "skill.slash.power=0\nskill.slash.turns=2\nskill.slash.attackPercent=-20");
            }
            var loaded = ContentLoader.load(new StringReader(mutated));
            assertEquals(SkillDefinition.Effect.valueOf(effect),
                loaded.battle().heroGrowth().skills(0).getFirst().effect());
        }
    }

    @Test void illegalExtraFieldsAndReferencesFailClosed() throws Exception {
        String base = source();
        assertThrows(IllegalArgumentException.class, () -> ContentLoader.load(new StringReader(
            base.replace("skill.slash.effect=DAMAGE", "skill.slash.effect=DAMAGE\nskill.slash.unknown=3"))));
        assertThrows(IllegalArgumentException.class, () -> ContentLoader.load(new StringReader(
            base.replace("skill.slash.effect=DAMAGE", "skill.slash.effect=UNKNOWN"))));
        assertThrows(IllegalArgumentException.class, () -> ContentLoader.load(new StringReader(
            base.replace("skill.slash.power=7", "skill.slash.power=7\nskill.slash.target=ALL_ALLIES"))));
    }

    @Test void equipmentCompatibilityAndStatPercentBoundsRemainStrict() {
        assertThrows(IllegalArgumentException.class, () -> new ItemDefinition.Equipment(
            "bad", "Bad", ItemDefinition.Slot.WEAPON,
            com.valuetodays.rpgnext.core.character.Attributes.ZERO, java.util.Set.of()));
        assertThrows(IllegalArgumentException.class, () -> new ItemDefinition.Equipment(
            "bad", "Bad", ItemDefinition.Slot.ACCESSORY,
            com.valuetodays.rpgnext.core.character.Attributes.ZERO, java.util.Set.of(),
            new com.valuetodays.rpgnext.core.character.Attributes(101, 0, 0, 0, 0)));
    }
}
