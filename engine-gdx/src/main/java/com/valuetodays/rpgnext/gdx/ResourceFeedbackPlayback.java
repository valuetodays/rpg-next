package com.valuetodays.rpgnext.gdx;

import com.valuetodays.rpgnext.core.content.GameMessage;
import com.valuetodays.rpgnext.core.content.ResourceFeedback;
import com.valuetodays.rpgnext.core.event.RuntimeCoordinator;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;

/** Bounded visible stack. Overflow waits without consuming visible time. */
final class ResourceFeedbackPlayback {
    static final double DURATION_SECONDS = 2.0;
    static final double INPUT_HOLD_SECONDS = .5;
    static final int NORMAL_ROWS = 3;
    static final int URGENT_ROWS = 1;

    static final class Row {
        private final GameMessage message;
        private final ResourceFeedback receipt;
        private double remaining = DURATION_SECONDS;
        private long occurrences = 1;

        Row(GameMessage message, ResourceFeedback receipt) {
            this.message = message;
            this.receipt = receipt;
        }

        GameMessage message() { return message; }
        ResourceFeedback receipt() { return receipt; }
        long occurrences() { return occurrences; }
        String body() {
            return occurrences == 1 ? GameMessagePresentation.body(message)
                : GameMessagePresentation.body(message) + "  （" + occurrences + " 次）";
        }

        boolean matches(Row other) {
            return message.equals(other.message) && java.util.Objects.equals(receipt, other.receipt);
        }

        void merge(Row other) {
            occurrences = Math.addExact(occurrences, other.occurrences);
            remaining = DURATION_SECONDS;
        }
    }

    private static final class Lane {
        private final int capacity;
        private final ArrayList<Row> visible = new ArrayList<>();
        private final ArrayDeque<Row> pending = new ArrayDeque<>();

        Lane(int capacity) {
            this.capacity = capacity;
        }

        void advance(double seconds) {
            for (var row : visible) {
                row.remaining = Math.max(0, row.remaining - seconds);
            }
            visible.removeIf(row -> row.remaining <= 1e-9);
            while (visible.size() < capacity && !pending.isEmpty()) {
                visible.add(pending.removeFirst());
            }
        }

        void add(Row row) {
            if (visible.size() < capacity && pending.isEmpty()) {
                visible.add(row);
                return;
            }
            // At capacity, consolidate only identical adjacent pending entries, or an identical
            // visible entry if nothing is waiting. Distinct receipts never disappear or change order.
            if (!pending.isEmpty()) {
                var tail = pending.getLast();
                if (tail.matches(row)) {
                    tail.merge(row);
                } else {
                    pending.addLast(row);
                }
                return;
            }
            for (int i = visible.size() - 1; i >= 0; i--) {
                var existing = visible.get(i);
                if (existing.matches(row)) {
                    existing.merge(row);
                    return;
                }
            }
            pending.addLast(row);
        }

        void clear() {
            pending.clear();
            visible.clear();
        }
    }

    private final Lane normal = new Lane(NORMAL_ROWS);
    private final Lane urgent = new Lane(URGENT_ROWS);
    private double inputHold;

    List<Row> visibleRows() {
        var rows = new ArrayList<Row>(NORMAL_ROWS + URGENT_ROWS);
        rows.addAll(urgent.visible);
        rows.addAll(normal.visible);
        return List.copyOf(rows);
    }

    ResourceFeedback current() {
        return normal.visible.isEmpty() ? null : normal.visible.getFirst().receipt();
    }

    GameMessage message() {
        return normal.visible.isEmpty() ? null : normal.visible.getFirst().message();
    }

    GameMessage urgentMessage() {
        return urgent.visible.isEmpty() ? null : urgent.visible.getFirst().message();
    }

    boolean holdingPlayerInput() { return inputHold > 1e-9; }

    RuntimeCoordinator.Input explorationInput(RuntimeCoordinator.Input input, boolean scripted) {
        if (!holdingPlayerInput() || scripted) {
            return input;
        }
        return new RuntimeCoordinator.Input(input.pressed(), input.held(), false, input.confirm(),
            input.npcMoves(), input.cancel(), true);
    }

    void advance(double seconds, List<ResourceFeedback> fresh) {
        advance(seconds, fresh, List.of(), false);
    }

    void advance(double seconds, List<ResourceFeedback> fresh, List<GameMessage> messages) {
        advance(seconds, fresh, messages, false);
    }

    void advance(double seconds, List<ResourceFeedback> fresh, List<GameMessage> messages, boolean exploring) {
        if (!Double.isFinite(seconds) || seconds < 0) {
            throw new IllegalArgumentException("Invalid feedback elapsed time");
        }
        normal.advance(seconds);
        urgent.advance(seconds);
        inputHold = exploring ? Math.max(0, inputHold - seconds) : 0;
        boolean normalArrived = !fresh.isEmpty();
        for (var receipt : fresh) {
            var message = receipt.gain() ? GameMessage.success(receipt.text()) : GameMessage.info(receipt.text());
            normal.add(new Row(message, receipt));
        }
        for (var message : messages) {
            boolean important = message.level() == GameMessage.Level.WARN || message.level() == GameMessage.Level.ERROR;
            (important ? urgent : normal).add(new Row(message, null));
            normalArrived |= !important;
        }
        if (exploring && normalArrived) {
            inputHold = INPUT_HOLD_SECONDS;
        }
    }

    void clear() {
        normal.clear();
        urgent.clear();
        inputHold = 0;
    }
}
