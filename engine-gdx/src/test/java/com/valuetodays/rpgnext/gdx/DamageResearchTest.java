package com.valuetodays.rpgnext.gdx;

import com.valuetodays.rpgnext.core.battle.BattleEngine;
import com.valuetodays.rpgnext.core.battle.BattleEngine.Command;
import com.valuetodays.rpgnext.core.battle.BattleEngine.Entry;
import com.valuetodays.rpgnext.core.battle.CombatantDefinition;
import com.valuetodays.rpgnext.core.battle.CombatantDefinition.Side;
import com.valuetodays.rpgnext.core.battle.SkillDefinition;
import java.math.BigInteger;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.List;
import java.util.TreeSet;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

/** F21.01. Test-only, direct single hits. No production formula injection or balance changes. */
class DamageResearchTest {
    enum Model { M0, M1_HALF_D, M2_K7, M2_K14, M3, M4_M150_SUB }
    record Input(int attack, int power, int defense, int hp, boolean guard) {
        Input {
            if (attack < 0 || power < 0 || defense < 0 || hp < 1) {
                throw new IllegalArgumentException("Invalid direct hit");
            }
        }
    }
    record Hit(long theoretical, int loss, long excess) {}

    static Hit evaluate(Model model, Input in) {
        long a = in.attack(), d = in.defense(), base = a + in.power();
        long raw = switch (model) {
            case M0 -> base - d;
            case M1_HALF_D -> Math.floorDiv(2 * base - d, 2L);
            case M2_K7 -> base * 7 / (7 + d);
            case M2_K14 -> base * 14 / (14 + d);
            case M3 -> base == 0 ? 0 : BigInteger.valueOf(base).pow(2)
                .divide(BigInteger.valueOf(base + d)).longValueExact();
            case M4_M150_SUB -> 3 * a / 2 + in.power() - d;
        };
        long bounded = Math.max(1L, raw);
        long theoretical = in.guard() ? Math.max(1L, bounded / 2) : bounded;
        int loss = (int) Math.min(in.hp(), theoretical);
        return new Hit(theoretical, loss, theoretical - loss);
    }

    // A faster player either defends or waits before the opponent's legal attack.
    private static int engineLoss(Input in) {
        var target = Entry.full(new CombatantDefinition("target", "T", Side.PARTY, true,
            in.hp(), 0, 1, in.defense(), 2), List.of());
        List<SkillDefinition> skills = in.power() == 0 ? List.of()
            : List.of(new SkillDefinition("probe", "P", 1, SkillDefinition.Effect.DAMAGE, in.power()));
        var source = Entry.full(new CombatantDefinition("source", "S", Side.ENEMY, false,
            10, 1, in.attack(), 0, 1), skills);
        var engine = new BattleEngine(List.of(target, source), n -> 0);
        engine.resolve(List.of(in.guard() ? Command.defend("target") : Command.waitTurn("target")));
        assertEquals(in.power() == 0 ? 1 : 0, engine.combatant("source").mp());
        return in.hp() - engine.combatant("target").hp();
    }

    @Test void goldenReferenceRoundingAndHpCap() {
        var anchor = new Input(10, 0, 3, 48, false);
        assertEquals(7, engineLoss(anchor));
        assertEquals(new Hit(7, 7, 0), evaluate(Model.M0, anchor));
        assertEquals(evaluate(Model.M0, anchor), evaluate(Model.M2_K7, anchor));
        assertEquals(8, evaluate(Model.M1_HALF_D, anchor).theoretical());
        assertEquals(7, evaluate(Model.M3, anchor).theoretical());
        assertEquals(12, evaluate(Model.M4_M150_SUB, anchor).theoretical());
        var guard = new Input(10, 6, 3, 4, true);
        assertEquals(new Hit(6, 4, 2), evaluate(Model.M0, guard));
        assertEquals(4, engineLoss(guard));
        assertEquals(1, engineLoss(new Input(5, 0, 6, 48, true)));
    }

    @Test void extremeArithmeticAndInvalidInputs() {
        int max = Integer.MAX_VALUE;
        assertThrows(IllegalArgumentException.class, () -> new Input(-1, 0, 0, 1, false));
        assertThrows(IllegalArgumentException.class, () -> new Input(0, -1, 0, 1, false));
        assertThrows(IllegalArgumentException.class, () -> new Input(1, 0, -1, 1, false));
        assertThrows(IllegalArgumentException.class, () -> new Input(1, 0, 0, 0, false));
        for (var model : Model.values()) {
            assertEquals(new Hit(1, 1, 0), evaluate(model, new Input(0, 0, 0, 1, false)));
            var high = evaluate(model, new Input(max, max, 0, max, false));
            assertEquals(max, high.loss());
            assertTrue(high.excess() >= max);
        }
        var extreme = new Input(max, max, max, max, true);
        assertEquals(max / 2, engineLoss(extreme));
        assertEquals(max / 2, evaluate(Model.M0, extreme).loss());
        assertEquals(1431655764L, evaluate(Model.M3, extreme).theoretical());
    }

    private static String grid(List<Input> inputs) {
        var out = new StringBuilder("model,A,P,D,HP,guard,theoretical,loss,excess,deltaA,deltaD,deltaP\n");
        for (var model : Model.values()) {
            for (var in : inputs) {
                var hit = evaluate(model, in);
                int a = in.attack(), p = in.power(), d = in.defense(), hp = in.hp();
                boolean g = in.guard();
                long t = hit.theoretical();
                long da = evaluate(model, new Input(a + 1, p, d, hp, g)).theoretical() - t;
                long dd = evaluate(model, new Input(a, p, d + 1, hp, g)).theoretical() - t;
                long dp = evaluate(model, new Input(a, p + 1, d, hp, g)).theoretical() - t;
                assertTrue(t >= 1 && da >= 0 && dd <= 0 && dp >= 0);
                assertEquals(Math.min(t, hp), hit.loss());
                assertEquals(t, hit.loss() + hit.excess());
                out.append(model).append(',').append(a).append(',').append(p).append(',').append(d)
                    .append(',').append(hp).append(',').append(g).append(',').append(t)
                    .append(',').append(hit.loss()).append(',').append(hit.excess())
                    .append(',').append(da).append(',').append(dd).append(',').append(dp).append('\n');
            }
        }
        return out.toString();
    }

    @Test void deterministicSyntheticGridWithEveryBaselineHitCheckedByEngine() throws Exception {
        var bundle = StoryContentBundle.load((Path) null);
        assertEquals("chapter-01-classified-v22", bundle.manifest().revision());
        var rules = bundle.base().battle();
        var powers = new TreeSet<Integer>();
        powers.add(0);
        rules.skills().values().stream().filter(s -> s.effect() == SkillDefinition.Effect.DAMAGE)
            .forEach(s -> powers.add(s.power()));
        assertEquals(List.of(0, 6, 7, 12), List.copyOf(powers));
        var inputs = new java.util.ArrayList<Input>();
        for (int a : List.of(5, 8, 10, 14, 16)) {
            for (int d : List.of(1, 2, 3, 4, 5, 6, 10, 16)) {
                for (int p : powers) {
                    for (int hp : List.of(4, 48)) {
                        for (boolean guard : List.of(false, true)) {
                            var in = new Input(a, p, d, hp, guard);
                            assertEquals(engineLoss(in), evaluate(Model.M0, in).loss(), in::toString);
                            inputs.add(in);
                        }
                    }
                }
            }
        }
        assertEquals(640, inputs.size());
        String csv = grid(inputs);
        assertEquals(csv, grid(inputs));
        assertEquals(3841L, csv.lines().count());
        String digest = HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
            .digest(csv.getBytes(StandardCharsets.UTF_8)));
        System.out.println("F21_GRID synthetic v22 inputs=640 rows=3840 sha256=" + digest);
        System.out.print(csv);
    }
}
