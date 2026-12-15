package com.valuetodays.rpgnext.core.content;

import com.valuetodays.rpgnext.core.item.Inventory;
import com.valuetodays.rpgnext.core.item.ItemDefinition;
import java.util.Map;

/** Content-defined item catalog, starting bag and deterministic victory drops. */
public record InventoryContent(Map<String, ItemDefinition> items, Inventory initial,
                               Map<String, Map<String, Integer>> drops, Map<String, Shop> shops) {
    public record Price(int buy, int sell) {
        public Price {
            if (buy <= 0 || sell < 0 || sell > buy) {
                throw new IllegalArgumentException("Invalid shop price");
            }
        }
    }

    public record Shop(String name, Map<String, Price> prices) {
        public Shop {
            if (name == null || name.isBlank()) {
                throw new IllegalArgumentException("Missing shop name");
            }
            prices = Map.copyOf(prices);
            if (prices.isEmpty()) {
                throw new IllegalArgumentException("Empty shop");
            }
        }
    }

    public InventoryContent {
        items = Map.copyOf(items);
        shops = Map.copyOf(shops);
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
        for (var shop : shops.values()) {
            for (String id : shop.prices().keySet()) {
                var item = items.get(id);
                if (item == null || item instanceof ItemDefinition.Goods goods && goods.quest()) {
                    throw new IllegalArgumentException("Unknown or quest shop item: " + id);
                }
            }
        }
        for (var quantities : drops.values()) {
            if (!items.keySet().containsAll(quantities.keySet())) {
                throw new IllegalArgumentException("Unknown drop item");
            }
            new Inventory(quantities);
        }
    }

    public Shop shop(String id) {
        var shop = shops.get(id);
        if (shop == null) {
            throw new IllegalArgumentException("Unknown shop: " + id);
        }
        return shop;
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
