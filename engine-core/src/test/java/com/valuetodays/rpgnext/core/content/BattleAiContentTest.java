package com.valuetodays.rpgnext.core.content;

import com.valuetodays.rpgnext.core.battle.BattleEngine;
import com.valuetodays.rpgnext.core.character.CharacterState;
import org.junit.jupiter.api.Test;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Collectors;

import static com.valuetodays.rpgnext.core.battle.BattleEngine.*;
import static org.junit.jupiter.api.Assertions.*;

class BattleAiContentTest {
    private static String source() throws Exception {
        try (var stream = ContentLoader.class.getResourceAsStream("/content/prologue.properties")) {
            assertNotNull(stream);
            return new String(stream.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    @Test void realWarehouseEnemiesCanAttackBothActualPartyMembers() throws Exception {
        var content = ContentLoader.load(new StringReader(source()));
        var entries = new ArrayList<Entry>();
        entries.add(content.battle().hero());
        var healer = content.battle().companions().stream()
            .filter(c -> c.growth().id().equals("char_b")).findFirst().orElseThrow();
        entries.add(CharacterState.start(healer.growth(), healer.startingLevel()).battleEntry());
        var enemies = content.battle().encounter("chapter_hired").enemies();
        assertTrue(enemies.stream().allMatch(e -> e.aiTarget() == AiTarget.RANDOM && e.skills().isEmpty()));
        entries.addAll(enemies);
        var choice = new AtomicInteger();
        var b = new BattleEngine(entries, n -> choice.getAndIncrement() % n);
        var round = b.resolve(b.awaitingCommands().stream().map(Command::waitTurn).toList());
        assertEquals(Set.of("char_b", "char_a"), round.actions().stream()
            .filter(action -> action.outcome() == Outcome.ATTACK)
            .map(ActionRecord::targetId).collect(Collectors.toSet()));
        assertEquals(2, choice.get());
    }

    @Test void enemySkillReferencesAndTargetPolicyAreStrictOptionalConfiguration() throws Exception {
        String old = source();
        String changed = old.replace("encounter.chapter_hired.enemy.chapter_shortknife.mp=0",
            "encounter.chapter_hired.enemy.chapter_shortknife.mp=3\n"
            + "encounter.chapter_hired.enemy.chapter_shortknife.skills=slash\n"
            + "encounter.chapter_hired.enemy.chapter_shortknife.aiTarget=LOWEST_HP");
        var entry = ContentLoader.load(new StringReader(changed)).battle().encounter("chapter_hired")
            .enemies().stream().filter(e -> e.definition().id().equals("chapter_shortknife")).findFirst().orElseThrow();
        assertEquals(AiTarget.LOWEST_HP, entry.aiTarget());
        assertEquals("slash", entry.skills().getFirst().id());
        assertEquals(3, entry.mp());
        assertThrows(IllegalArgumentException.class, () -> ContentLoader.load(new StringReader(
            changed.replace("skills=slash\nencounter.chapter_hired.enemy.chapter_shortknife.aiTarget",
                "skills=unknown\nencounter.chapter_hired.enemy.chapter_shortknife.aiTarget"))));
        assertThrows(IllegalArgumentException.class, () -> ContentLoader.load(new StringReader(
            changed.replace("aiTarget=LOWEST_HP", "aiTarget=UNKNOWN"))));
    }
}
