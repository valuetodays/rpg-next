package com.valuetodays.rpgnext.core.content;

import com.valuetodays.rpgnext.core.battle.SkillDefinition;
import org.junit.jupiter.api.Test;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.*;

class SkillContentTest {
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
