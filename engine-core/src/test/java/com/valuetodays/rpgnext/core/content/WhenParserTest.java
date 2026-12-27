package com.valuetodays.rpgnext.core.content;

import com.valuetodays.rpgnext.core.event.ConditionExpression;
import java.util.List;
import org.junit.jupiter.api.Test;
import static com.valuetodays.rpgnext.core.event.ConditionExpression.Truth.*;
import static com.valuetodays.rpgnext.core.event.EventDefinition.*;
import static org.junit.jupiter.api.Assertions.*;

class WhenParserTest {
    private static final String KEY = "chapter.properties map.M01.event.demo.when";

    private static ConditionExpression parse(String s) {
        return WhenParser.parse(KEY, s);
    }

    @Test void groupedNegationAndPrecedence() {
        var a = "FLAG_TRUE:a OR FLAG_TRUE:b AND NOT FLAG_TRUE:c";
        var b = "(FLAG_TRUE:a OR FLAG_TRUE:b) AND NOT(FLAG_TRUE:c)";
        assertEquals(TRUE, parse(a).evaluate(c -> TRUE));
        assertEquals(FALSE, parse(b).evaluate(c -> TRUE));
        assertEquals(TRUE, parse("NOT NOT FLAG_TRUE:OR").evaluate(c -> TRUE));
    }

    @Test void legacyAtomsShareOneDecoderAndRetainSourceLocations() {
        var expr = parse(" ifequip sword OR ifitem herb AND NOT REGION:exit");
        assertEquals(List.of(2, 19, 39), expr.atoms().map(a -> a.column()).toList());
        assertEquals(List.of(new HeroEquipmentCondition("sword"), new ItemCondition("herb", 1, true),
            new ActorInRegion("exit")), expr.atoms().map(a -> a.condition()).toList());
        for (String atom : List.of("IFEQUIP:sword", "IFITEM:herb", "ITEM_AT_LEAST:herb:2",
                "ITEM_BELOW:herb:1", "PARTY_HAS:char_b", "PARTY_LACKS:char_a",
                "FLAG_FALSE:test", "MONEY_AT_LEAST:2", "MONEY_BELOW:3")) {
            assertEquals(ContentLoader.condition(atom), parse(atom).atoms().findFirst().orElseThrow().condition());
        }
    }

    @Test void truthTablesIncludeMissingContext() {
        var and = parse("FLAG_TRUE:a AND FLAG_TRUE:b");
        var or = parse("FLAG_TRUE:a OR FLAG_TRUE:b");
        for (var a : ConditionExpression.Truth.values()) {
            for (var b : ConditionExpression.Truth.values()) {
                assertEquals(a == FALSE || b == FALSE ? FALSE : a == TRUE && b == TRUE ? TRUE : UNKNOWN,
                    and.evaluate(c -> ((FlagCondition) c).flagId().equals("a") ? a : b));
                assertEquals(a == TRUE || b == TRUE ? TRUE : a == FALSE && b == FALSE ? FALSE : UNKNOWN,
                    or.evaluate(c -> ((FlagCondition) c).flagId().equals("a") ? a : b));
            }
        }
        assertEquals(UNKNOWN, parse("NOT ifequip sword").evaluate(c -> UNKNOWN));
    }

    @Test void onlyEvaluationShortCircuits() {
        for (String op : List.of("AND", "OR")) {
            var expr = parse("FLAG_TRUE:a " + op + " ifitem herb");
            var decisive = op.equals("AND") ? FALSE : TRUE;
            assertEquals(decisive, expr.evaluate(c -> c instanceof FlagCondition ? decisive : fail()));
            assertEquals(2, expr.atoms().count());
            assertThrows(IllegalArgumentException.class, () -> parse("FLAG_TRUE:a " + op + " ITEM_BELOW:h:0"));
        }
    }

    @Test void rejectsMalformedExpressionsWithKeyAndColumn() {
        for (String s : List.of("", "()", "(FLAG_TRUE:a", "FLAG_TRUE:a)", "NOT", "ifitem",
                "ifvar visits < 2", "FLAG_TRUE:a AND", "FLAG_TRUE:a and FLAG_TRUE:b",
                "FLAG_TRUE:a OR(FLAG_TRUE:b)", "(FLAG_TRUE:a)AND FLAG_TRUE:b", "ifitem a ifitem b",
                "FLAG_TRUE:a;FLAG_TRUE:b", "FLAG_TRUE:a=b", "FLAG_TRUE:a||FLAG_TRUE:b", "foo()")) {
            var error = assertThrows(IllegalArgumentException.class, () -> parse(s), s);
            assertTrue(error.getMessage().startsWith(KEY + " column "), s);
        }
        assertTrue(assertThrows(IllegalArgumentException.class, () -> parse("FLAG_TRUE:a OR bad"))
            .getMessage().contains("column 16:"));
    }

    @Test void variableComparisonsRequireDeclaredIdsAndFourTokensEvenOnSkippedBranches() {
        var schema = new com.valuetodays.rpgnext.core.event.StoryVariables(java.util.Map.of(
            "visits", new com.valuetodays.rpgnext.core.event.StoryVariables.Definition(0, -1, 2)));
        for (var op : List.of("==", "!=", "<", "<=", ">", ">=")) {
            String expression = "NOT(ifvar visits " + op + " -1) OR ifvar visits == 2";
            var tree = WhenParser.parse(KEY, expression, schema);
            assertEquals(2, tree.atoms().count());
            var c = assertInstanceOf(VariableCondition.class, tree.atoms().findFirst().orElseThrow().condition());
            assertEquals(-1, c.threshold());
            assertEquals("visits", c.id());
        }
        for (var bad : List.of("ifvar visits=1", "ifvar visits = 1", "ifvar visits <2", "ifvar visits == 3.5",
                "ifvar visits < 1 + 2", "ifvar visits != 2147483648", "ifvar missing > 1")) {
            assertThrows(IllegalArgumentException.class,
                () -> WhenParser.parse(KEY, "FLAG_FALSE:a OR " + bad, schema), bad);
        }
    }

    @Test void limitsCheckedAtExactBoundaries() {
        String atom = "FLAG_TRUE:a";
        String full = atom + " ".repeat(4096 - atom.length());
        assertDoesNotThrow(() -> parse(full));
        assertThrows(IllegalArgumentException.class, () -> parse(full + " "));
        String nested = "NOT ".repeat(16) + "(".repeat(16) + atom + ")".repeat(16);
        assertDoesNotThrow(() -> parse(nested));
        assertThrows(IllegalArgumentException.class, () -> parse("NOT " + nested));
        String tree = "NOT " + (atom + " OR ").repeat(127) + atom;
        assertEquals(128, parse(tree).atoms().count());
        assertThrows(IllegalArgumentException.class, () -> parse("NOT " + tree));
    }
}
