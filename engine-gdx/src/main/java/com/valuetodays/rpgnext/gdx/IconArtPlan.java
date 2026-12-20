package com.valuetodays.rpgnext.gdx;

import com.valuetodays.rpgnext.core.battle.BattleEngine;
import com.valuetodays.rpgnext.core.content.ContentPack;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Properties;
import java.util.Set;

/** Display-only icon bindings. Item and skill IDs have separate namespaces. */
record IconArtPlan(Map<String, String> items, Map<String, String> skills) {
    IconArtPlan {
        items = Map.copyOf(items);
        skills = Map.copyOf(skills);
    }

    static IconArtPlan parse(Properties p, ContentPack pack, Map<String, StaticImageAssets.Definition> images) {
        var knownSkills = new HashSet<String>();
        pack.battle().heroGrowth().levels().forEach(l -> l.learn().forEach(s -> knownSkills.add(s.id())));
        pack.battle().companions().forEach(c -> c.growth().levels()
            .forEach(l -> l.learn().forEach(s -> knownSkills.add(s.id()))));
        pack.battle().encounters().values().forEach(e -> e.enemies()
            .forEach(a -> a.skills().forEach(s -> knownSkills.add(s.id()))));
        return new IconArtPlan(bindings(p, "itemIcon.", pack.inventory().items().keySet(), images),
            bindings(p, "skillIcon.", knownSkills, images));
    }

    private static Map<String, String> bindings(Properties p, String prefix, Set<String> known,
                                                Map<String, StaticImageAssets.Definition> images) {
        var result = new HashMap<String, String>();
        for (String key : p.stringPropertyNames()) {
            if (!key.startsWith(prefix)) {
                continue;
            }
            String id = key.substring(prefix.length());
            String image = p.remove(key).toString();
            if (!known.contains(id)) {
                throw new IllegalArgumentException("Unknown icon subject: " + key);
            }
            if (!images.containsKey(image)) {
                throw new IllegalArgumentException("Unknown icon image: " + image);
            }
            result.put(id, image);
        }
        return result;
    }

    String item(String id) {
        return id == null ? null : items.get(id);
    }

    String skill(String id) {
        return id == null ? null : skills.get(id);
    }

    String ability(BattleEngine.Kind kind, String id) {
        if (kind == BattleEngine.Kind.SKILL) {
            return skill(id);
        }
        if (kind == BattleEngine.Kind.ITEM) {
            return item(id);
        }
        return null;
    }

    String command(BattleEngine.Command command) {
        return ability(command.kind(), command.kind() == BattleEngine.Kind.SKILL
            ? command.skillId() : command.itemId());
    }
}
