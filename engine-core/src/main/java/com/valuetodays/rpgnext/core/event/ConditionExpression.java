package com.valuetodays.rpgnext.core.event;

import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Stream;
import com.valuetodays.rpgnext.core.event.EventDefinition.Condition;

/** Compiled once. Validation visits all atoms, execution visits only required branches. */
public sealed interface ConditionExpression {
    enum Truth {
        TRUE, FALSE, UNKNOWN;

        public Truth not() {
            return switch (this) {
                case TRUE -> FALSE;
                case FALSE -> TRUE;
                case UNKNOWN -> UNKNOWN;
            };
        }

        public static Truth of(boolean result) {
            return result ? TRUE : FALSE;
        }
    }

    record Atom(Condition condition, int column) implements ConditionExpression {
        public Atom {
            Objects.requireNonNull(condition);
        }
    }

    record Not(ConditionExpression operand) implements ConditionExpression {
        public Not {
            Objects.requireNonNull(operand);
        }
    }

    record Binary(ConditionExpression left, Operator operator, ConditionExpression right)
            implements ConditionExpression {
        public Binary {
            Objects.requireNonNull(left);
            Objects.requireNonNull(operator);
            Objects.requireNonNull(right);
        }
    }

    enum Operator { AND, OR }

    default Stream<Atom> atoms() {
        return switch (this) {
            case Atom a -> Stream.of(a);
            case Not n -> n.operand().atoms();
            case Binary b -> Stream.concat(b.left().atoms(), b.right().atoms());
        };
    }

    default Truth evaluate(Function<Condition, Truth> read) {
        return switch (this) {
            case Atom a -> Objects.requireNonNull(read.apply(a.condition()));
            case Not n -> n.operand().evaluate(read).not();
            case Binary b -> {
                Truth decisive = b.operator() == Operator.AND ? Truth.FALSE : Truth.TRUE;
                Truth left = b.left().evaluate(read);
                if (left == decisive) {
                    yield left;
                }
                Truth right = b.right().evaluate(read);
                yield left == Truth.UNKNOWN && right != decisive ? Truth.UNKNOWN : right;
            }
        };
    }
}
