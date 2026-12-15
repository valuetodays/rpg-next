package com.valuetodays.rpgnext.core.item;

import java.util.HashMap;
import java.util.Map;

/** Immutable shared bag, excluding items currently equipped. */
public record Inventory(Map<String, Integer> counts) {
    public static final int LIMIT = 99;

    public Inventory {
        counts = Map.copyOf(counts);
        if (counts.size() > LIMIT || counts.values().stream().anyMatch(n -> n < 1 || n > LIMIT)) {
            throw new IllegalArgumentException("Invalid bag quantity");
        }
    }

    public static Inventory empty() { return new Inventory(Map.of()); }
    public int count(String id) { return counts.getOrDefault(id, 0); }

    public Inventory add(String id, int amount) {
        if (amount < 0 || amount > LIMIT - count(id)) {
            throw new IllegalArgumentException("Bag quantity overflow: " + id);
        }
        if (amount == 0) {
            return this;
        }
        var next = new HashMap<>(counts);
        next.put(id, count(id) + amount);
        return new Inventory(next);
    }

    public Inventory remove(String id, int amount) {
        if (amount < 1 || amount > count(id)) {
            throw new IllegalArgumentException("Insufficient item quantity: " + id);
        }
        var next = new HashMap<>(counts);
        int remaining = count(id) - amount;
        if (remaining == 0) {
            next.remove(id);
        } else {
            next.put(id, remaining);
        }
        return new Inventory(next);
    }
}
