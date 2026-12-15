package com.valuetodays.rpgnext.core.content;

import com.valuetodays.rpgnext.core.CollisionMap;
import com.valuetodays.rpgnext.core.TileMap;
import com.valuetodays.rpgnext.core.TilePosition;
import com.valuetodays.rpgnext.core.event.EventCatalog;
import com.valuetodays.rpgnext.core.event.EventDefinition;
import com.valuetodays.rpgnext.core.event.EventMap;
import com.valuetodays.rpgnext.core.event.GridRegion;
import com.valuetodays.rpgnext.core.battle.BattleEngine.Entry;
import com.valuetodays.rpgnext.core.battle.CombatantDefinition;
import com.valuetodays.rpgnext.core.battle.CombatantDefinition.Side;
import com.valuetodays.rpgnext.core.battle.SkillDefinition;
import com.valuetodays.rpgnext.core.character.Attributes;
import com.valuetodays.rpgnext.core.character.GrowthDefinition;
import com.valuetodays.rpgnext.core.item.Inventory;
import com.valuetodays.rpgnext.core.item.ItemDefinition;
import java.io.IOException;
import java.io.Reader;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static com.valuetodays.rpgnext.core.event.EventDefinition.*;

/** Strict versioned UTF-8 properties content format. Caller owns the Reader. */
public final class ContentLoader {
    private final Map<String, String> data = new HashMap<>();

    private ContentLoader() {}

    public static ContentPack load(Reader reader) throws IOException {
        var loader = new ContentLoader();
        // Deliberately a strict line-based subset: no escapes, continuations or implicit separators.
        var lines = new java.io.BufferedReader(reader);
        String line;
        int number = 0;
        while ((line = lines.readLine()) != null) {
            number++;
            if (line.isBlank() || line.stripLeading().startsWith("#")) {
                continue;
            }
            int separator = line.indexOf('=');
            if (separator < 1) {
                throw new IllegalArgumentException("Expected key=value at line " + number);
            }
            String key = line.substring(0, separator).strip();
            String value = line.substring(separator + 1).strip();
            if (!key.matches("[a-zA-Z0-9_.-]+")) {
                throw new IllegalArgumentException("Invalid content key at line " + number);
            }
            if (loader.data.putIfAbsent(key, value) != null) {
                throw new IllegalArgumentException("Duplicate content key: " + key);
            }
        }
        return loader.parse();
    }

    private ContentPack parse() {
        if (!take("format").equals("1")) {
            throw new IllegalArgumentException("Unsupported content format");
        }
        String title = take("title");
        String player = take("player.name");
        String initial = take("initialMap");
        var ending = new ContentPack.Ending(take("ending.flag"), take("ending.title"), take("ending.text"));
        var maps = new HashMap<String, EventMap>();
        var views = new HashMap<String, ContentPack.MapView>();
        for (String id : ids("maps")) {
            String prefix = "map." + id + ".";
            String name = take(prefix + "name");
            var dimensions = tile(take(prefix + "size"));
            var grid = new TileMap(dimensions.x(), dimensions.y(), 32);
            var collision = new CollisionMap(grid, tiles(take(prefix + "blocked")));
            var npcs = new HashMap<String, TilePosition>();
            var names = new HashMap<String, String>();
            for (String npc : ids(prefix + "actors")) {
                npcs.put(npc, tile(take(prefix + "actor." + npc + ".spawn")));
                names.put(npc, take(prefix + "actor." + npc + ".name"));
            }
            var regions = new HashMap<String, GridRegion>();
            for (String region : ids(prefix + "regions")) {
                regions.put(region, new GridRegion(region, tiles(take(prefix + "region." + region))));
            }
            var events = new ArrayList<EventDefinition>();
            for (String event : ids(prefix + "events")) {
                events.add(event(event, prefix + "event." + event + "."));
            }
            maps.put(id, new EventMap(id, collision, tile(take(prefix + "spawn")), npcs, regions, events));
            views.put(id, new ContentPack.MapView(name, names));
        }
        var objectives = new ArrayList<ContentPack.Objective>();
        for (String id : ids("objectives")) {
            String prefix = "objective." + id + ".";
            String map = take(prefix + "map");
            var conditions = new ArrayList<FlagCondition>();
            for (String value : list(take(prefix + "conditions"), ";")) {
                var pair = parts(value, ":", 2);
                conditions.add(switch (pair[0]) {
                    case "FLAG_TRUE" -> new FlagCondition(pair[1], true);
                    case "FLAG_FALSE" -> new FlagCondition(pair[1], false);
                    default -> throw new IllegalArgumentException("Invalid objective condition: " + value);
                });
            }
            objectives.add(new ContentPack.Objective(map.equals("*") ? null : map,
                conditions, take(prefix + "text")));
        }
        var battle = battle(player);
        var inventory = inventory(battle);
        if (!data.isEmpty()) {
            throw new IllegalArgumentException("Unknown content keys: " + data.keySet());
        }
        return new ContentPack(title, player, initial, new EventCatalog(maps), views, objectives, battle, inventory, ending);
    }

    private EventDefinition event(String id, String prefix) {
        var triggers = new ArrayList<Trigger>();
        for (String value : list(take(prefix + "triggers"), ";")) {
            var pair = parts(value, ":", 2);
            triggers.add(switch (pair[0]) {
                case "ENTER" -> new PositionTrigger(Transition.ENTER, pair[1]);
                case "LEAVE" -> new PositionTrigger(Transition.LEAVE, pair[1]);
                case "REGION" -> new RegionInteraction(pair[1]);
                case "ACTOR" -> new ActorInteraction(pair[1]);
                default -> throw new IllegalArgumentException("Unknown trigger: " + value);
            });
        }
        var conditions = new ArrayList<Condition>();
        for (String value : list(take(prefix + "conditions"), ";")) {
            var pair = parts(value, ":", 2);
            switch (pair[0]) {
                case "FLAG_TRUE" -> conditions.add(new FlagCondition(pair[1], true));
                case "FLAG_FALSE" -> conditions.add(new FlagCondition(pair[1], false));
                case "REGION" -> conditions.add(new ActorInRegion(pair[1]));
                default -> throw new IllegalArgumentException("Unknown condition: " + value);
            }
        }
        int count = Integer.parseInt(take(prefix + "actions"));
        if (count < 1 || count > 256) {
            throw new IllegalArgumentException("Invalid action count: " + prefix);
        }
        var actions = new ArrayList<Action>();
        for (int i = 1; i <= count; i++) {
            String key = prefix + "action." + i + ".";
            String type = take(key + "type");
            actions.add(switch (type) {
                case "SAY" -> new Say(take(key + "speaker"), take(key + "text"));
                case "SET_FLAG" -> new SetFlag(take(key + "flag"), bool(take(key + "value")));
                case "WAIT" -> new Wait(Double.parseDouble(take(key + "seconds")));
                case "BATTLE" -> new StartBattle(take(key + "encounter"));
                case "SHOP" -> new OpenShop(take(key + "shop"));
                case "REST" -> new RestParty(Long.parseLong(take(key + "price")));
                case "LOOT" -> new GrantLoot(quantities(key + "items"), Long.parseLong(take(key + "silver")));
                case "TRANSFER" -> new TransferMap(take(key + "map"), tile(take(key + "spawn")));
                default -> throw new IllegalArgumentException("Unknown action type: " + type);
            });
        }
        return new EventDefinition(id, triggers, conditions, actions, Eligibility.PLAYER,
            Repeat.valueOf(take(prefix + "repeat")), Integer.parseInt(take(prefix + "priority")),
            LockScope.valueOf(take(prefix + "lock")));
    }

    private BattleContent battle(String playerName) {
        var skills = new HashMap<String, SkillDefinition>();
        for (String id : ids("skills")) {
            String p = "skill." + id + ".";
            skills.put(id, new SkillDefinition(id, take(p + "name"), Integer.parseInt(take(p + "mp")),
                SkillDefinition.Effect.valueOf(take(p + "effect")), Integer.parseInt(take(p + "power"))));
        }
        var hero = growth("player", playerName, true, "hero.", skills);
        var companions = new ArrayList<BattleContent.Companion>();
        for (String id : ids("companions")) {
            String p = "companion." + id + ".";
            var definition = growth(id, take(p + "name"), bool(take(p + "controlled")), p, skills);
            companions.add(new BattleContent.Companion(definition, Integer.parseInt(take(p + "startLevel")),
                take(p + "flag")));
        }
        var encounters = new HashMap<String, BattleContent.Encounter>();
        for (String id : ids("encounters")) {
            String p = "encounter." + id + ".";
            var enemies = new ArrayList<Entry>();
            for (String enemy : ids(p + "enemies")) {
                String prefix = p + "enemy." + enemy + ".";
                enemies.add(Entry.full(combatant(enemy, take(prefix + "name"), prefix, Side.ENEMY), List.of()));
            }
            encounters.put(id, new BattleContent.Encounter(take(p + "name"), enemies,
                Integer.parseInt(take(p + "experience")), Integer.parseInt(take(p + "silver"))));
        }
        return new BattleContent(hero, encounters, companions);
    }

    private GrowthDefinition growth(String id, String name, boolean controlled, String prefix,
                                    Map<String, SkillDefinition> skills) {
        int count = Integer.parseInt(take(prefix + "levels"));
        if (count < 1 || count > 99) {
            throw new IllegalArgumentException("Invalid character level count");
        }
        var levels = new ArrayList<GrowthDefinition.Level>();
        for (int i = 1; i <= count; i++) {
            String p = prefix + "level." + i + ".";
            var stats = new Attributes(Integer.parseInt(take(p + "hp")), Integer.parseInt(take(p + "mp")),
                Integer.parseInt(take(p + "attack")), Integer.parseInt(take(p + "defense")),
                Integer.parseInt(take(p + "speed")));
            var learned = new ArrayList<SkillDefinition>();
            for (String skillId : ids(p + "learn")) {
                var skill = skills.get(skillId);
                if (skill == null) {
                    throw new IllegalArgumentException("Unknown growth skill: " + skillId);
                }
                learned.add(skill);
            }
            levels.add(new GrowthDefinition.Level(Long.parseLong(take(p + "xp")), stats, learned));
        }
        return new GrowthDefinition(id, name, controlled, levels);
    }

    private CombatantDefinition combatant(String id, String name, String p, Side side) {
        return new CombatantDefinition(id, name, side, side == Side.PARTY,
            Integer.parseInt(take(p + "hp")), Integer.parseInt(take(p + "mp")),
            Integer.parseInt(take(p + "attack")), Integer.parseInt(take(p + "defense")),
            Integer.parseInt(take(p + "speed")));
    }

    private InventoryContent inventory(BattleContent battle) {
        var items = new HashMap<String, ItemDefinition>();
        for (String id : ids("items")) {
            String p = "item." + id + ".";
            String name = take(p + "name");
            var item = switch (take(p + "type")) {
                case "MEDICINE" -> new ItemDefinition.Medicine(id, name,
                    Integer.parseInt(take(p + "hp")), Integer.parseInt(take(p + "mp")),
                    bool(take(p + "curePoison")), attributes(p + "permanent."));
                case "EQUIPMENT" -> new ItemDefinition.Equipment(id, name,
                    ItemDefinition.Slot.valueOf(take(p + "slot")), attributes(p + "bonus."),
                    Set.copyOf(ids(p + "allowed")));
                case "GOODS" -> new ItemDefinition.Goods(id, name, bool(take(p + "quest")));
                default -> throw new IllegalArgumentException("Unknown item type: " + id);
            };
            items.put(id, item);
        }
        var drops = new HashMap<String, Map<String, Integer>>();
        for (String encounter : battle.encounters().keySet()) {
            drops.put(encounter, quantities("encounter." + encounter + ".drops"));
        }
        var shops = new HashMap<String, InventoryContent.Shop>();
        for (String id : ids("shops")) {
            String p = "shop." + id + ".";
            var prices = new HashMap<String, InventoryContent.Price>();
            for (String item : ids(p + "items")) {
                prices.put(item, new InventoryContent.Price(Integer.parseInt(take(p + item + ".buy")),
                    Integer.parseInt(take(p + item + ".sell"))));
            }
            shops.put(id, new InventoryContent.Shop(take(p + "name"), prices));
        }
        return new InventoryContent(items, new Inventory(quantities("inventory.initial")), drops, shops);
    }

    private Attributes attributes(String p) {
        return new Attributes(Integer.parseInt(take(p + "hp")), Integer.parseInt(take(p + "mp")),
            Integer.parseInt(take(p + "attack")), Integer.parseInt(take(p + "defense")),
            Integer.parseInt(take(p + "speed")));
    }

    private Map<String, Integer> quantities(String key) {
        var result = new HashMap<String, Integer>();
        for (String value : list(take(key), ";")) {
            var pair = parts(value, ":", 2);
            if (result.putIfAbsent(pair[0], Integer.parseInt(pair[1])) != null) {
                throw new IllegalArgumentException("Duplicate item quantity: " + key);
            }
        }
        return result;
    }

    private String take(String key) {
        String value = data.remove(key);
        if (value == null) {
            throw new IllegalArgumentException("Missing content key: " + key);
        }
        return value;
    }

    private List<String> ids(String key) {
        var ids = list(take(key), ",");
        if (new HashSet<>(ids).size() != ids.size()) {
            throw new IllegalArgumentException("Duplicate IDs: " + key);
        }
        for (String id : ids) {
            if (!id.matches("[a-zA-Z0-9_-]+")) {
                throw new IllegalArgumentException("Invalid ID: " + id);
            }
        }
        return ids;
    }

    private static List<String> list(String value, String separator) {
        if (value.isBlank()) {
            return List.of();
        }
        var result = List.of(value.split(separator, -1)).stream().map(String::strip).toList();
        if (result.stream().anyMatch(String::isEmpty)) {
            throw new IllegalArgumentException("Empty list element: " + value);
        }
        return result;
    }

    private static String[] parts(String value, String separator, int count) {
        var result = value.split(separator, -1);
        if (result.length != count) {
            throw new IllegalArgumentException("Invalid content value: " + value);
        }
        for (int i = 0; i < count; i++) {
            result[i] = result[i].strip();
            if (result[i].isEmpty()) {
                throw new IllegalArgumentException("Empty content field: " + value);
            }
        }
        return result;
    }

    private static TilePosition tile(String value) {
        var xy = parts(value, ",", 2);
        return new TilePosition(Integer.parseInt(xy[0]), Integer.parseInt(xy[1]));
    }

    private static Set<TilePosition> tiles(String value) {
        var result = new HashSet<TilePosition>();
        for (String cell : list(value, ";")) {
            if (!result.add(tile(cell))) {
                throw new IllegalArgumentException("Duplicate tile: " + cell);
            }
        }
        return Set.copyOf(result);
    }

    private static boolean bool(String value) {
        return switch (value) {
            case "true" -> true;
            case "false" -> false;
            default -> throw new IllegalArgumentException("Invalid boolean: " + value);
        };
    }
}
