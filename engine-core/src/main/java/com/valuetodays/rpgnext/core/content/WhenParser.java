package com.valuetodays.rpgnext.core.content;

import com.valuetodays.rpgnext.core.event.ConditionExpression;
import com.valuetodays.rpgnext.core.event.EventDefinition.VariableCondition;
import com.valuetodays.rpgnext.core.event.StoryVariables;
import static com.valuetodays.rpgnext.core.event.ConditionExpression.*;

/** Bounded recursive descent for a single event. Old semicolon lists never enter this parser. */
final class WhenParser {
    private final String key;
    private final String text;
    private int offset;
    private int nodes;

    private final StoryVariables variables;

    private WhenParser(String key, String text, StoryVariables variables) {
        this.variables = variables;
        this.key = key;
        this.text = text;
    }

    static ConditionExpression parse(String key, String text) {
        return parse(key, text, StoryVariables.EMPTY);
    }

    static ConditionExpression parse(String key, String text, StoryVariables variables) {
        var parser = new WhenParser(key, text, variables);
        if (text.length() > 4096) {
            throw parser.error(4096, "expression exceeds 4096 characters");
        }
        var result = parser.or(0);
        parser.spaces();
        if (parser.offset != text.length()) {
            throw parser.error(parser.offset, "unexpected token");
        }
        return result;
    }

    private ConditionExpression or(int depth) {
        var result = and(depth);
        while (binary("OR")) {
            result = new Binary(result, Operator.OR, and(depth));
        }
        return result;
    }

    private ConditionExpression and(int depth) {
        var result = unary(depth);
        while (binary("AND")) {
            result = new Binary(result, Operator.AND, unary(depth));
        }
        return result;
    }

    private boolean binary(String word) {
        int before = offset;
        spaces();
        int end = offset + word.length();
        if (offset > before && text.startsWith(word, offset) && end < text.length()
                && Character.isWhitespace(text.charAt(end))) {
            node();
            offset = end;
            return true;
        }
        offset = before;
        return false;
    }

    private ConditionExpression unary(int depth) {
        spaces();
        boolean group = text.startsWith("(", offset);
        boolean negate = text.startsWith("NOT(", offset) || text.startsWith("NOT", offset)
            && offset + 3 < text.length() && Character.isWhitespace(text.charAt(offset + 3));
        if ((group || negate) && depth >= 32) {
            throw error(offset, "nesting exceeds 32");
        }
        if (group) {
            offset++;
            var inner = or(depth + 1);
            spaces();
            if (!text.startsWith(")", offset)) {
                throw error(offset, "missing ')'");
            }
            offset++;
            return inner;
        }
        node();
        if (negate) {
            offset += 3;
            return new Not(unary(depth + 1));
        }
        int start = offset;
        String token = word();
        if (token.equals("ifvar")) {
            String id = argument();
            int opStart = offset;
            spaces();
            while (offset < text.length() && "=!<>".indexOf(text.charAt(offset)) >= 0) {
                offset++;
            }
            String op = text.substring(opStart, offset).strip();
            String number = argument();
            try {
                variables.require(id);
                return new Atom(new VariableCondition(id, StoryVariables.Comparison.parse(op),
                    ContentLoader.integer(number)), start + 1);
            } catch (IllegalArgumentException ex) {
                throw error(start, ex.getMessage());
            }
        }
        if (token.equals("ifequip") || token.equals("ifitem")) {
            spaces();
            token += " " + word();
        }
        try {
            return new Atom(ContentLoader.condition(token), start + 1);
        } catch (IllegalArgumentException ex) {
            throw error(start, ex.getMessage());
        }
    }

    private String argument() {
        if (offset >= text.length() || !Character.isWhitespace(text.charAt(offset))) {
            throw error(offset, "expected whitespace");
        }
        spaces();
        return word();
    }

    private String word() {
        int start = offset;
        while (offset < text.length()) {
            char c = text.charAt(offset);
            if (Character.isWhitespace(c) || c == '(' || c == ')') {
                break;
            }
            if (c == ';' || c == '=' || c == '!' || c == '<' || c == '>' || c == '&' || c == '|') {
                throw error(offset, "invalid character '" + c + "'");
            }
            offset++;
        }
        if (start == offset) {
            throw error(offset, "expected condition or argument");
        }
        return text.substring(start, offset);
    }

    private void spaces() {
        while (offset < text.length() && Character.isWhitespace(text.charAt(offset))) {
            offset++;
        }
    }

    private void node() {
        if (++nodes > 256) {
            throw error(offset, "expression exceeds 256 nodes");
        }
    }

    private IllegalArgumentException error(int at, String reason) {
        return new IllegalArgumentException(key + " column " + (at + 1) + ": " + reason);
    }
}
