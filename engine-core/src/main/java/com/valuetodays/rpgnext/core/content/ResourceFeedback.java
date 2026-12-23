package com.valuetodays.rpgnext.core.content;

/** Transient receipt of a committed resource change, not a save field or an instruction. */
public record ResourceFeedback(Kind kind, String itemName, long delta) {
    public enum Kind { MONEY, ITEM }

    public ResourceFeedback {
        if (kind == null || delta == 0 || delta == Long.MIN_VALUE
            || kind == Kind.MONEY && itemName != null
            || kind == Kind.ITEM && (itemName == null || itemName.isBlank())) {
            throw new IllegalArgumentException("Invalid resource feedback");
        }
    }

    public static ResourceFeedback money(long delta) {
        return new ResourceFeedback(Kind.MONEY, null, delta);
    }

    public static ResourceFeedback item(String name, long delta) {
        return new ResourceFeedback(Kind.ITEM, name, delta);
    }

    public boolean gain() {
        return delta > 0;
    }

    public String text() {
        long amount = Math.abs(delta);
        return switch (kind) {
            case MONEY -> (gain() ? "获得 " : "花费 ") + amount + " 两银子";
            case ITEM -> (gain() ? "获得物品：" : "交付物品：") + itemName + " ×" + amount;
        };
    }
}
