package com.valuetodays.rpgnext.core.content;

import com.valuetodays.rpgnext.core.item.Inventory;
import com.valuetodays.rpgnext.core.item.ItemDefinition;
import java.util.Map;

/** Content-defined item catalog, starting bag and deterministic victory drops. */
public record InventoryContent(Map<String, ItemDefinition> items, Inventory initial,
                               Map<String, Map<String, Integer>> drops) {
    public InventoryContent {
        items = Map.copyOf(items);
        if (items.size() > Inventory.LIMIT) {
            throw new IllegalArgumentException("Too many item definitions");
        }
        for (var entry : items.entrySet()) {
            if (!entry.getKey().equals(entry.getValue().id())) {
                throw new IllegalArgumentException("Item key mismatch");
            }
        }
        var copy = new java.util.HashMap<String, Map<String, Integer>>();
        drops.forEach((id, quantities) -> copy.put(id, Map.copyOf(quantities)));
        drops = Map.copyOf(copy);
        if (!items.keySet().containsAll(initial.counts().keySet())) {
            throw new IllegalArgumentException("Unknown starting item");
        }
        for (var quantities : drops.values()) {
            if (!items.keySet().containsAll(quantities.keySet())) {
                throw new IllegalArgumentException("Unknown drop item");
            }
            new Inventory(quantities);
        }
    }

    public ItemDefinition item(String id) {
        var item = items.get(id);
        if (item == null) {
            throw new IllegalArgumentException("Unknown item: " + id);
        }
        return item;
    }

    public Map<String, Integer> drops(String encounterId) {
        return drops.getOrDefault(encounterId, Map.of());
    }
}
