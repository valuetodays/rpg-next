package com.valuetodays.rpgnext.core.event;

import java.util.*;
import java.util.regex.Pattern;

/** Immutable chapter schema. Values belong to a single GameProgress. */
public record StoryVariables(Map<String, Definition> definitions) {
    public static final int LIMIT = 4096;
    private static final Pattern ID = Pattern.compile("[a-z][a-z0-9_]{0,63}");
    public static final StoryVariables EMPTY = new StoryVariables(Map.of());

    public StoryVariables {
        definitions = Map.copyOf(definitions);
        if (definitions.size() > LIMIT) {
            throw new IllegalArgumentException("Too many story variables");
        }
        definitions.keySet().forEach(StoryVariables::requireId);
    }

    public static void requireId(String id) {
        if (id == null || !ID.matcher(id).matches()) {
            throw new IllegalArgumentException("Invalid story variable ID: " + id);
        }
    }

    public record Definition(int initial, int min, int max) {
        public Definition {
            if (initial < min || initial > max) {
                throw new IllegalArgumentException("Variable needs min <= initial <= max");
            }
        }
    }

    public enum Comparison {
        EQ("=="), NE("!="), LT("<"), LE("<="), GT(">"), GE(">=");

        private final String symbol;

        Comparison(String symbol) {
            this.symbol = symbol;
        }

        public static Comparison parse(String token) {
            for (var op : values()) {
                if (op.symbol.equals(token)) {
                    return op;
                }
            }
            throw new IllegalArgumentException("Invalid variable comparison: " + token);
        }

        public boolean test(int value, int threshold) {
            return switch (this) {
                case EQ -> value == threshold;
                case NE -> value != threshold;
                case LT -> value < threshold;
                case LE -> value <= threshold;
                case GT -> value > threshold;
                case GE -> value >= threshold;
            };
        }

        public boolean constant(Definition def, int threshold) {
            if (this == EQ || this == NE) {
                return def.min() == def.max() || threshold < def.min() || threshold > def.max();
            }
            return test(def.min(), threshold) == test(def.max(), threshold);
        }
    }

    public enum Operation { SET_VAR, ADD_VAR, SUB_VAR }

    public record Change(String id, Operation op, int operand) {
        public Change {
            requireId(id);
            Objects.requireNonNull(op);
            if (op != Operation.SET_VAR && operand < 0) {
                throw new IllegalArgumentException("Negative variable delta: " + id);
            }
        }
    }

    public Definition require(String id) {
        var definition = definitions.get(id);
        if (definition == null) {
            throw new IllegalArgumentException("Unknown story variable: " + id);
        }
        return definition;
    }

    private int checked(String id, long value) {
        var def = require(id);
        if (value < def.min() || value > def.max()) {
            throw new IllegalArgumentException("Variable " + id + " outside [" + def.min() + ", "
                + def.max() + "]: " + value);
        }
        return (int) value;
    }

    public void validate(Change change) {
        if (change.op() == Operation.SET_VAR) {
            checked(change.id(), change.operand());
        } else {
            require(change.id());
        }
    }

    public Map<String, Integer> restore(Map<String, Integer> saved) {
        var values = new HashMap<String, Integer>();
        definitions.forEach((id, def) -> values.put(id, def.initial()));
        saved.forEach((id, value) -> values.put(id, checked(id, value)));
        return Map.copyOf(values);
    }

    Map<String, Integer> apply(Map<String, Integer> current, Change change) {
        var id = change.id();
        validate(change);
        long previous = current.get(id);
        int candidate = checked(id, switch (change.op()) {
            case SET_VAR -> (long) change.operand();
            case ADD_VAR -> previous + change.operand();
            case SUB_VAR -> previous - change.operand();
        });
        if (candidate == previous) {
            return current;
        }
        var next = new HashMap<>(current);
        next.put(id, candidate);
        return Map.copyOf(next);
    }
}
