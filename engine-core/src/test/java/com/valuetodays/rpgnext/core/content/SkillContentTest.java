package com.valuetodays.rpgnext.core.content;

import com.valuetodays.rpgnext.core.battle.SkillDefinition;
import org.junit.jupiter.api.Test;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.*;

class SkillContentTest {
    @Test void timedModifiersLoadStrictlyAndOldContentStaysCompatible() throws Exception {
        String source;
        try (var stream = ContentLoader.class.getResourceAsStream("/content/prologue.properties")) {
            assertNotNull(stream);
            source = new String(stream.readAllBytes(), StandardCharsets.UTF_8);
        }
        String changed = source.replace("skill.slash.effect=DAMAGE", "skill.slash.effect=BUFF")
            .replace("skill.slash.power=7", "skill.slash.power=0\nskill.slash.target=SELF\nskill.slash.turns=2\nskill.slash.attackPercent=25");
        var content = ContentLoader.load(new StringReader(changed));
        var skill = content.battle().heroGrowth().skills(0).getFirst();
        assertEquals(SkillDefinition.Effect.BUFF, skill.effect());
        assertEquals(2, skill.turns());
        assertEquals(25, skill.attackPercent());
        assertThrows(IllegalArgumentException.class, () -> ContentLoader.load(new StringReader(
            changed.replace("skill.slash.attackPercent=25", "skill.slash.attackPercent=-25"))));
        assertThrows(IllegalArgumentException.class, () -> ContentLoader.load(new StringReader(
            changed.replace("skill.slash.turns=2", "skill.slash.turns=0"))));
    }

    @Test void oldAndExplicitScopeContentLoadAndInvalidScopeRejected() throws Exception {
        String source;
        try (var stream = ContentLoader.class.getResourceAsStream("/content/prologue.properties")) {
            assertNotNull(stream);
            source = new String(stream.readAllBytes(), StandardCharsets.UTF_8);
        }
        assertTrue(source.contains("skill.slash.power=7"));
        var old = ContentLoader.load(new StringReader(source));
        assertEquals(SkillDefinition.Target.SINGLE_ENEMY, old.battle().heroGrowth().skills(0).getFirst().target());
        var explicit = ContentLoader.load(new StringReader(source.replace("skill.slash.power=7",
            "skill.slash.power=7\nskill.slash.target=ALL_ENEMIES")));
        assertEquals(SkillDefinition.Target.ALL_ENEMIES, explicit.battle().heroGrowth().skills(0).getFirst().target());
        assertThrows(IllegalArgumentException.class, () -> ContentLoader.load(new StringReader(
            source.replace("skill.slash.power=7", "skill.slash.power=7\nskill.slash.target=ALL_ALLIES"))));
        assertThrows(IllegalArgumentException.class, () -> ContentLoader.load(new StringReader(
            source.replace("skill.slash.power=7", "skill.slash.power=7\nskill.slash.target=UNKNOWN"))));
        var revived = ContentLoader.load(new StringReader(source.replace("skill.heal.effect=HEAL", "skill.heal.effect=REVIVE")));
        assertTrue(revived.battle().companions().stream().flatMap(c -> c.growth().skills(0).stream())
            .anyMatch(s -> s.id().equals("heal") && s.effect() == SkillDefinition.Effect.REVIVE
                && s.target() == SkillDefinition.Target.SINGLE_ALLY));
    }
}
