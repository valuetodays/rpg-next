package com.valuetodays.rpgnext.gdx;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Objects;
import java.util.TreeSet;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class InstructionReferenceTest {
    private static String read(String name) throws IOException {
        try (var in = Objects.requireNonNull(InstructionReferenceTest.class
                .getResourceAsStream("/instruction-contract/" + name))) {
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    @Test void everyExternalSwitchLabelHasExactlyOneCurrentReferenceRow() throws Exception {
        String source = read("ContentLoader.java");
        String doc = read("engine-instruction-reference.md").split("## 历史契约与增量示例", 2)[0];
        int triggers = source.indexOf("var triggers = new ArrayList<Trigger>();");
        int conditions = source.indexOf("var conditions = new ArrayList<Condition>();", triggers);
        verify("触发", source.substring(triggers, conditions), doc);
        verify("条件", source.substring(conditions, source.indexOf("Unknown condition:", conditions)), doc);
        verify("动作", source.substring(source.indexOf("private Action action("), source.indexOf("Unknown action type:")), doc);
    }

    @Test void expressionOnlyAtomAndOperatorsAreDocumentedSeparately() throws Exception {
        String doc = read("engine-instruction-reference.md").split("## 历史契约与增量示例", 2)[0];
        assertEquals(1, doc.lines().filter(row -> row.startsWith("| 表达式 | `ifvar` |")).count());
        for (String op : java.util.List.of("==", "!=", "<", "<=", ">", ">=")) {
            assertNotNull(com.valuetodays.rpgnext.core.event.StoryVariables.Comparison.parse(op));
            assertTrue(doc.contains("`" + op + "`"), op);
        }
        for (var op : com.valuetodays.rpgnext.core.event.StoryVariables.Operation.values()) {
            assertTrue(doc.contains("| 动作 | `" + op.name() + "` |"));
        }
    }

    private static void verify(String category, String parser, String doc) {
        var actual = new TreeSet<String>();
        var literals = Pattern.compile("\"([A-Z_]+):?\"").matcher(parser);
        while (literals.find()) {
            actual.add(literals.group(1));
        }
        assertFalse(actual.isEmpty(), category);
        var listed = new TreeSet<String>();
        for (String row : doc.lines().filter(s -> s.startsWith("| " + category + " | ")).toList()) {
            assertTrue(listed.add(row.split("`")[1]), row);
        }
        assertEquals(actual, listed, category);
    }
}
