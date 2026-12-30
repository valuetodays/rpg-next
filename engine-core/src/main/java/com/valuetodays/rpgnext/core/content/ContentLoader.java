package com.valuetodays.rpgnext.core.content;

import com.valuetodays.rpgnext.core.CollisionMap;
import com.valuetodays.rpgnext.core.DynamicObstacles;
import com.valuetodays.rpgnext.core.MapSpatialCatalog;
import com.valuetodays.rpgnext.core.MapSpatialData;
import com.valuetodays.rpgnext.core.TileMap;
import com.valuetodays.rpgnext.core.TilePosition;
import com.valuetodays.rpgnext.core.event.EventCatalog;
import com.valuetodays.rpgnext.core.event.StoryVariables;
import com.valuetodays.rpgnext.core.event.EventDefinition;
import com.valuetodays.rpgnext.core.event.EventMap;
import com.valuetodays.rpgnext.core.event.GridRegion;
import com.valuetodays.rpgnext.core.event.NpcRoutine;
import com.valuetodays.rpgnext.core.event.SceneAnimation;
import com.valuetodays.rpgnext.core.battle.BattleEngine.Entry;
import com.valuetodays.rpgnext.core.battle.BattleEngine.AiTarget;
import com.valuetodays.rpgnext.core.battle.BattlePhase;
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
import java.util.Objects;
import java.util.Set;

import static com.valuetodays.rpgnext.core.event.EventDefinition.*;

/** Strict versioned UTF-8 properties content format. Caller owns the Reader. */
public final class ContentLoader {
    private final Map<String, String> data = new HashMap<>();
    private final Map<String, SceneAnimation> animations = new HashMap<>();

    private StoryVariables variables = StoryVariables.EMPTY;
    private String source = "base.properties";

    private ContentLoader() {}

    public static ContentPack load(Reader reader) throws IOException {
        var pack = loadChapterBase(reader);
        pack.validateMembershipReferences(pack.catalog());
        return pack;
    }

    /** Defer membership-reference checks until the complete chapter catalog is available. */
    public static ContentPack loadChapterBase(Reader reader) throws IOException {
        var loader = new ContentLoader();
        loader.read(reader);
        return loader.parse();
    }

    /** Classified files replace the rule sections, never overlay them. The same parser validates both formats. */
    public static ContentPack loadClassified(Reader reader, Map<String, String> rules) throws IOException {
        var loader = new ContentLoader();
        loader.read(reader);
        if (loader.data.keySet().stream().anyMatch(ContentLoader::classifiedRuleKey)) {
            throw new IllegalArgumentException("Classified and legacy rule keys cannot be mixed");
        }
        for (var entry : rules.entrySet()) {
            if (!classifiedRuleKey(entry.getKey()) || entry.getValue() == null
                || loader.data.putIfAbsent(entry.getKey(), entry.getValue()) != null) {
                throw new IllegalArgumentException("Invalid classified rule key: " + entry.getKey());
            }
        }
        return loader.parse();
    }

    public static boolean classifiedRuleKey(String key) {
        return Set.of("skills", "companions", "items", "shops", "encounters").contains(key)
            || key.startsWith("skill.") || key.startsWith("hero.") || key.startsWith("companion.")
            || key.startsWith("item.") || key.startsWith("shop.") || key.startsWith("inventory.")
            || key.startsWith("encounter.");
    }

    /** Load map identities and events while taking all spatial facts from Tiled. */
    public static ChapterOneMapContent loadChapterMaps(Reader reader,
                                                       MapSpatialCatalog spatialCatalog) throws IOException {
        return loadChapterMaps(reader, spatialCatalog, "chapter-map-content.properties");
    }

    public static ChapterOneMapContent loadChapterMaps(Reader reader, MapSpatialCatalog spatialCatalog,
                                                       String source) throws IOException {
        var loader = new ContentLoader();
        loader.source = source;
        loader.read(reader);
        return loader.parseChapterMaps(spatialCatalog);
    }

    private void read(Reader reader) throws IOException {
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
            if (data.putIfAbsent(key, value) != null) {
                throw new IllegalArgumentException("Duplicate content key: " + key);
            }
        }
    }

    private ContentPack parse() {
        if (!take("format").equals("1")) {
            throw new IllegalArgumentException("Unsupported content format");
        }
        String title = take("title");
        String player = take("player.name");
        String initial = take("initialMap");
        var ending = new ContentPack.Ending(take("ending.flag"), take("ending.title"), take("ending.text"));
        readAnimations();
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
            maps.put(id, new EventMap(id, collision, tile(take(prefix + "spawn")), npcs, regions, events,
                Map.of(), Set.of(), routines(prefix, npcs.keySet()), routineAvoid(prefix), worldNpcs(prefix, npcs.keySet()),
                obstacles(prefix)));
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

    private List<DynamicObstacles.Group> obstacles(String prefix) {
        String index = prefix + "obstacles";
        if (!data.containsKey(index)) {
            return List.of();
        }
        var result = new ArrayList<DynamicObstacles.Group>();
        String key = index;
        try {
            var names = ids(index);
            if (names.size() > DynamicObstacles.MAX_GROUPS) {
                throw new IllegalArgumentException("Too many obstacle groups");
            }
            for (var id : names) {
                key = prefix + "obstacle." + id + ".";
                var cells = list(take(key + "tiles"), ";").stream().map(ContentLoader::tile).toList();
                String flag = take(key + "flag");
                if (!flag.matches("[a-zA-Z0-9_-]+")) {
                    throw new IllegalArgumentException("Invalid obstacle flag: " + flag);
                }
                result.add(new DynamicObstacles.Group(id, cells, flag, bool(take(key + "blockedWhen"))));
            }
        } catch (IllegalArgumentException ex) {
            throw new IllegalArgumentException(source + " " + key + ": " + ex.getMessage(), ex);
        }
        return List.copyOf(result);
    }

    private StoryVariables readVariables() {
        if (!data.containsKey("variables")) {
            return StoryVariables.EMPTY;
        }
        var names = ids("variables");
        if (names.isEmpty() || names.size() > StoryVariables.LIMIT) {
            throw new IllegalArgumentException("Expected 1.." + StoryVariables.LIMIT + " variables");
        }
        var definitions = new HashMap<String, StoryVariables.Definition>();
        for (var id : names) {
            StoryVariables.requireId(id);
            String key = "variable." + id + ".";
            try {
                definitions.put(id, new StoryVariables.Definition(integer(take(key + "initial")),
                    integer(take(key + "min")), integer(take(key + "max"))));
            } catch (IllegalArgumentException ex) {
                throw new IllegalArgumentException(source + " " + key + ": " + ex.getMessage(), ex);
            }
        }
        return new StoryVariables(definitions);
    }

    static int integer(String value) {
        if (!value.matches("-?[0-9]+")) {
            throw new IllegalArgumentException("Expected signed decimal integer: " + value);
        }
        return Integer.parseInt(value);
    }

    private ChapterOneMapContent parseChapterMaps(MapSpatialCatalog spatialCatalog) {
        Objects.requireNonNull(spatialCatalog);
        variables = readVariables();
        if (!take("format").equals("1")) {
            throw new IllegalArgumentException("Unsupported chapter map content format");
        }
        String title = take("title");
        String player = take("player.name");
        String initial = take("initialMap");
        readAnimations();
        var mapIds = ids("maps");
        if (!new HashSet<>(mapIds).equals(spatialCatalog.maps().keySet())) {
            throw new IllegalArgumentException("Chapter map IDs differ from Tiled spatial catalog");
        }

        var maps = new HashMap<String, EventMap>();
        var views = new HashMap<String, ContentPack.MapView>();
        var objects = new ArrayList<MapObjectCatalog.Definition>();
        for (String id : mapIds) {
            String prefix = "map." + id + ".";
            MapSpatialData spatial = spatialCatalog.map(id);
            String name = take(prefix + "name");
            objects.addAll(mapObjects(id, prefix));
            var npcs = new HashMap<String, TilePosition>();
            var names = new HashMap<String, String>();
            for (String npc : ids(prefix + "actors")) {
                npcs.put(npc, spatial.actorAnchor(npc));
                names.put(npc, take(prefix + "actor." + npc + ".name"));
            }
            var events = new ArrayList<EventDefinition>();
            for (String eventId : ids(prefix + "events")) {
                events.add(event(eventId, prefix + "event." + eventId + ".", spatialCatalog));
            }
            var presence = new HashMap<String, List<FlagCondition>>();
            var sceneOnly = new HashSet<String>();
            for (String npc : npcs.keySet()) {
                String raw = data.remove(prefix + "actor." + npc + ".presence");
                if (raw == null) {
                    continue;
                }
                if (raw.equals("SCENE_ONLY")) {
                    sceneOnly.add(npc);
                    continue;
                }
                var conditions = new ArrayList<FlagCondition>();
                for (String value : list(raw, ";")) {
                    var pair = parts(value, ":", 2);
                    conditions.add(switch (pair[0]) {
                        case "FLAG_TRUE" -> new FlagCondition(pair[1], true);
                        case "FLAG_FALSE" -> new FlagCondition(pair[1], false);
                        default -> throw new IllegalArgumentException("Invalid NPC presence condition: " + value);
                    });
                }
                presence.put(npc, conditions);
            }
            validateSpatialEvents(spatial, events);
            validateNpcDialogues(id, npcs.keySet(), events);
            maps.put(id, new EventMap(id, spatial.collision(), spatial.defaultSpawn(),
                npcs, spatial.regions(), events, presence, sceneOnly, routines(prefix, npcs.keySet()), routineAvoid(prefix), worldNpcs(prefix, npcs.keySet()),
                obstacles(prefix)));
            views.put(id, new ContentPack.MapView(name, names));
        }
        var journal = storyJournal(spatialCatalog);
        var environment = environment();
        var relocations = staticNpcRelocations();
        if (!data.isEmpty()) {
            throw new IllegalArgumentException("Unknown chapter map content keys: " + data.keySet());
        }
        var catalog = new EventCatalog(maps, variables);
        var declaredFlags = new HashSet<>(catalog.obstacleFlags());
        for (var map : maps.values()) {
            for (var event : map.events()) {
                for (var action : event.actions()) {
                    declaredFlags.addAll(EventDefinition.writtenFlags(action));
                }
            }
        }
        for (var map : maps.values()) {
            for (var entry : map.npcPresence().entrySet()) {
                for (var condition : entry.getValue()) {
                    if (!declaredFlags.contains(condition.flagId())) {
                        throw new IllegalArgumentException("Unknown NPC presence flag: "
                            + map.id() + "/" + entry.getKey() + "/" + condition.flagId());
                    }
                }
            }
        }
        journal.validateReferences(declaredFlags);
        environment.validateReferences(maps, declaredFlags);
        for (var map : maps.values()) {
            for (var event : map.events()) {
                for (var c : event.conditions()) {
                    if (c instanceof When w) {
                        w.expression().atoms().forEach(a -> {
                            if (a.condition() instanceof FlagCondition f && !declaredFlags.contains(f.flagId())) {
                                throw new IllegalArgumentException(w.key() + " column " + a.column()
                                    + ": unknown flag " + f.flagId());
                            }
                        });
                    }
                }
                event.validateOptionConditions(c -> {
                    if (c instanceof FlagCondition f && !declaredFlags.contains(f.flagId())) {
                        throw new IllegalArgumentException("Unknown option flag: " + f.flagId());
                    }
                });
                for (var action : event.actions()) {
                    CommitFlags commit = guardedTransition(action);
                    if (commit != null && !declaredFlags.containsAll(commit.expected().keySet())) {
                        throw new IllegalArgumentException("Unknown story transition guard: " + event.id());
                    }
                }
            }
        }
        return new ChapterOneMapContent(title, player, initial, catalog, views, journal, environment,
            com.valuetodays.rpgnext.core.event.SceneActorIdentities.empty(), new MapObjectCatalog(objects), relocations);
    }

    private StaticNpcRelocations staticNpcRelocations() {
        if (!data.containsKey("save.staticNpcRelocations")) {
            return StaticNpcRelocations.empty();
        }
        var rules = new ArrayList<StaticNpcRelocations.Rule>();
        for (String id : ids("save.staticNpcRelocations")) {
            String key = "save.staticNpcRelocation." + id + ".";
            rules.add(new StaticNpcRelocations.Rule(take(key + "fromMap"), take(key + "actor"),
                tile(take(key + "fromTile")), take(key + "toMap"), tiles(take(key + "formerBlocked"))));
        }
        return new StaticNpcRelocations(rules);
    }

    private List<MapObjectCatalog.Definition> mapObjects(String mapId, String prefix) {
        if (!data.containsKey(prefix + "objects")) {
            return List.of();
        }
        var objects = new ArrayList<MapObjectCatalog.Definition>();
        for (String id : ids(prefix + "objects")) {
            String key = prefix + "object." + id + ".";
            var conditions = new ArrayList<FlagCondition>();
            String raw = data.remove(key + "conditions");
            if (raw != null) {
                for (String value : list(raw, ";")) {
                    var pair = parts(value, ":", 2);
                    conditions.add(switch (pair[0]) {
                        case "FLAG_TRUE" -> new FlagCondition(pair[1], true);
                        case "FLAG_FALSE" -> new FlagCondition(pair[1], false);
                        default -> throw new IllegalArgumentException("Invalid map object presence condition: " + value);
                    });
                }
            }
            String kind = data.remove(key + "kind");
            objects.add(new MapObjectCatalog.Definition(mapId, id, tile(take(key + "tile")),
                data.remove(key + "image"), data.remove(key + "event"), conditions,
                MapObjectCatalog.Collision.valueOf(take(key + "collision")),
                kind == null ? MapObjectCatalog.Kind.OBJECT : MapObjectCatalog.Kind.valueOf(kind),
                data.remove(key + "openedImage")));
        }
        return List.copyOf(objects);
    }

    private Map<String, com.valuetodays.rpgnext.core.event.WorldNpc.Slot> worldNpcs(String prefix, Set<String> actors) {
        var result = new HashMap<String, com.valuetodays.rpgnext.core.event.WorldNpc.Slot>();
        for (String actor : actors) {
            String raw = data.remove(prefix + "actor." + actor + ".worldNpc");
            if (raw != null) {
                var pair = parts(raw, ":", 2);
                boolean home = switch (pair[1]) {
                    case "HOME" -> true;
                    case "VISIT" -> false;
                    default -> throw new IllegalArgumentException("Invalid world NPC slot kind: " + pair[1]);
                };
                result.put(actor, new com.valuetodays.rpgnext.core.event.WorldNpc.Slot(pair[0], home));
            }
        }
        return Map.copyOf(result);
    }

    private Set<TilePosition> routineAvoid(String prefix) {
        String raw = data.remove(prefix + "routineAvoid");
        return raw == null ? Set.of() : tiles(raw);
    }

    private Map<String, NpcRoutine> routines(String prefix, Set<String> actors) {
        var result = new HashMap<String, NpcRoutine>();
        for (String actor : actors) {
            String raw = data.remove(prefix + "actor." + actor + ".routine");
            if (raw == null) {
                continue;
            }
            var steps = new ArrayList<NpcRoutine.Step>();
            for (String command : list(raw, ";")) {
                var pair = parts(command, ":", 2);
                steps.add(switch (pair[0]) {
                    case "MOVE" -> new NpcRoutine.Move(tile(pair[1]));
                    case "CROSS" -> new NpcRoutine.Cross(npcCrossing(pair[1]));
                    case "CROSS_RETURN" -> new NpcRoutine.Cross(npcCrossing(pair[1]), true);
                    case "WAIT" -> new NpcRoutine.Wait(Double.parseDouble(pair[1]));
                    case "FACE" -> new NpcRoutine.Face(com.valuetodays.rpgnext.core.GridMovement.Direction.valueOf(pair[1]));
                    default -> throw new IllegalArgumentException("Unknown NPC routine command: " + command);
                });
            }
            result.put(actor, new NpcRoutine(steps));
        }
        return Map.copyOf(result);
    }

    private static com.valuetodays.rpgnext.core.event.WorldNpc.Crossing npcCrossing(String raw) {
        var fields = parts(raw, "/", 5);
        return new com.valuetodays.rpgnext.core.event.WorldNpc.Crossing(fields[0], tile(fields[1]),
            fields[2], tile(fields[3]), com.valuetodays.rpgnext.core.GridMovement.Direction.valueOf(fields[4]));
    }

    private SceneEnvironment environment() {
        if (!data.containsKey("environment.rules") && !data.containsKey("environment.outdoors")) {
            return SceneEnvironment.empty();
        }
        var outdoors = new HashSet<>(ids("environment.outdoors"));
        var rules = new ArrayList<SceneEnvironment.Rule>();
        for (String id : ids("environment.rules")) {
            String prefix = "environment.rule." + id + ".";
            String scope = take(prefix + "event");
            String mapScope = data.remove(prefix + "map");
            String[] pair = scope.isEmpty() ? null : parts(scope, ":", 2);
            if (pair != null && mapScope != null) {
                throw new IllegalArgumentException("Environment rule cannot combine event and map scopes: " + id);
            }
            var conditions = new ArrayList<FlagCondition>();
            for (String value : list(take(prefix + "conditions"), ";")) {
                var condition = parts(value, ":", 2);
                conditions.add(switch (condition[0]) {
                    case "FLAG_TRUE" -> new FlagCondition(condition[1], true);
                    case "FLAG_FALSE" -> new FlagCondition(condition[1], false);
                    default -> throw new IllegalArgumentException("Invalid environment condition: " + value);
                });
            }
            String fromAction = data.remove(prefix + "fromAction");
            rules.add(new SceneEnvironment.Rule(id, pair == null ? mapScope : pair[0], pair == null ? null : pair[1],
                conditions, SceneEnvironment.Weather.valueOf(take(prefix + "weather")),
                SceneEnvironment.Light.valueOf(take(prefix + "light")),
                fromAction == null ? 1 : Integer.parseInt(fromAction),
                optionalEnvironmentAudio(prefix + "music"), optionalEnvironmentAudio(prefix + "ambience")));
        }
        return new SceneEnvironment(outdoors, rules);
    }

    private String optionalEnvironmentAudio(String key) {
        String value = data.remove(key);
        return value == null ? SceneEnvironment.AUTO : value;
    }

    private void readAnimations() {
        if (!data.containsKey("animations")) {
            return;
        }
        for (String id : ids("animations")) {
            String p = "animation." + id + ".";
            var frames = new ArrayList<SceneAnimation.Frame>();
            for (String value : list(take(p + "frames"), ";")) {
                var pair = parts(value, ":", 2);
                frames.add(new SceneAnimation.Frame(Pose.valueOf(pair[0]), Integer.parseInt(pair[1])));
            }
            var clip = new SceneAnimation(id, frames, Double.parseDouble(take(p + "frameSeconds")),
                SceneAnimation.Mode.valueOf(take(p + "mode")), Integer.parseInt(take(p + "cycles")));
            if (animations.putIfAbsent(id, clip) != null) {
                throw new IllegalArgumentException("Duplicate animation: " + id);
            }
        }
    }

    private SceneAnimation animation(String id) {
        var clip = animations.get(id);
        if (clip == null) {
            throw new IllegalArgumentException("Unknown scene animation: " + id);
        }
        return clip;
    }

    private StoryJournal storyJournal(MapSpatialCatalog spatialCatalog) {
        if (!data.containsKey("story.items") && !data.containsKey("story.tasks")) {
            return StoryJournal.empty();
        }
        var items = new ArrayList<StoryJournal.Item>();
        for (String id : ids("story.items")) {
            String p = "story.item." + id + ".";
            String name = take(p + "name");
            var kind = StoryJournal.Kind.valueOf(take(p + "kind"));
            String acquired = take(p + "acquired");
            String released = take(p + "released");
            items.add(new StoryJournal.Item(id, name, kind, acquired, released.isEmpty() ? null : released));
        }
        var tasks = new ArrayList<StoryJournal.Task>();
        for (String id : ids("story.tasks")) {
            String p = "story.task." + id + ".";
            String name = take(p + "name");
            boolean main = bool(take(p + "main"));
            String start = take(p + "start");
            var steps = new ArrayList<StoryJournal.Step>();
            if (data.containsKey(p + "stages")) {
                if (main || data.containsKey(p + "steps")) {
                    throw new IllegalArgumentException("Staged tasks require a side task without steps: " + id);
                }
                var groups = new ArrayList<TaskStages.Stage>();
                for (String group : ids(p + "stages")) {
                    String prefix = p + "stage." + group + ".";
                    var rule = TaskStages.Rule.valueOf(take(prefix + "rule"));
                    var flags = new ArrayList<String>();
                    for (String target : ids(prefix + "targets")) {
                        String key = prefix + target + ".";
                        String done = take(key + "done");
                        flags.add(done);
                        steps.add(new StoryJournal.Step(done, take(key + "objective")));
                    }
                    groups.add(new TaskStages.Stage(rule, flags));
                }
                var plan = new TaskStages(start.isEmpty() ? null : start, data.remove(p + "failure"), groups);
                tasks.add(new StoryJournal.Task(id, name, false, plan.start(), steps, plan));
                continue;
            }
            for (String step : ids(p + "steps")) {
                steps.add(new StoryJournal.Step(take(p + step + ".done"), take(p + step + ".objective")));
            }
            tasks.add(new StoryJournal.Task(id, name, main, start.isEmpty() ? null : start, steps));
        }
        var migrations = new ArrayList<StoryJournal.Migration>();
        String raw = data.remove("story.migrations");
        if (raw != null) {
            for (String value : list(raw, ";")) {
                var pair = parts(value, ":", 2);
                migrations.add(new StoryJournal.Migration(pair[0], pair[1]));
            }
        }
        var entries = new ArrayList<ChapterRoute.Entry>();
        var mains = tasks.stream().filter(StoryJournal.Task::main).toList();
        for (int i = 1; i < mains.size(); i++) {
            var task = mains.get(i);
            String prefix = "story.task." + task.id() + ".entry.";
            String map = take(prefix + "map");
            var spawn = spatialCatalog.map(map).spawnPoint(take(prefix + "spawn"));
            entries.add(new ChapterRoute.Entry(task, new TransferMap(map, spawn, take(prefix + "event"))));
        }
        var route = entries.isEmpty() ? ChapterRoute.single()
            : new ChapterRoute(entries, take("story.endingMessage"));
        return new StoryJournal(items, tasks, migrations, route);
    }

    /** All authored chapter NPCs need one side-effect-free unconditional fallback. */
    private static void validateNpcDialogues(String mapId, Set<String> npcs, List<EventDefinition> events) {
        for (String npc : npcs) {
            var branches = events.stream().filter(event -> event.triggers().stream().anyMatch(trigger ->
                trigger instanceof ActorInteraction actor && actor.actorId().equals(npc))).toList();
            var defaults = branches.stream().filter(event -> event.priority() == 0
                && event.conditions().isEmpty() && event.repeat() == Repeat.REPEATABLE
                && event.eligibility() == Eligibility.PLAYER
                && event.lockScope() == LockScope.PARTICIPANTS
                && event.triggers().size() == 1
                && event.actions().stream().allMatch(Say.class::isInstance)).toList();
            if (defaults.size() != 1) {
                throw new IllegalArgumentException("NPC requires exactly one default dialogue: " + mapId + "/" + npc);
            }
            for (var branch : branches) {
                if (branch != defaults.getFirst() && branch.priority() <= 0) {
                    throw new IllegalArgumentException("NPC dialogue must outrank default: " + mapId + "/" + branch.id());
                }
            }
        }
    }

    private static void validateSpatialEvents(MapSpatialData spatialMap,
                                              List<EventDefinition> events) {
        var triggersByRegion = new HashMap<String, MapSpatialData.TriggerRegion>();
        for (var trigger : spatialMap.triggers()) {
            triggersByRegion.putIfAbsent(trigger.regionId(), trigger);
        }
        for (var event : events) {
            for (var eventTrigger : event.triggers()) {
                switch (eventTrigger) {
                    case PositionTrigger position -> requireSpatialTrigger(triggersByRegion,
                        spatialMap.id(), position.regionId(), MapSpatialData.TriggerMode.POSITION);
                    case RegionInteraction interaction -> requireSpatialTrigger(triggersByRegion,
                        spatialMap.id(), interaction.regionId(), MapSpatialData.TriggerMode.INTERACT);
                    case ActorInteraction ignored -> {
                    }
                    case SceneContinuation ignored -> {
                    }
                }
            }
            for (var action : event.actions()) {
                if (action instanceof TransferMap transfer && transfer.nextEvent() == null) {
                    boolean mapped = event.triggers().stream().anyMatch(eventTrigger -> {
                        String regionId = switch (eventTrigger) {
                            case PositionTrigger position -> position.regionId();
                            case RegionInteraction interaction -> interaction.regionId();
                            case ActorInteraction ignored -> null;
                            case SceneContinuation ignored -> null;
                        };
                        if (regionId == null) {
                            return false;
                        }
                        var trigger = triggersByRegion.get(regionId);
                        return trigger != null && transfer.mapId().equals(trigger.targetMapId());
                    });
                    if (!mapped) {
                        throw new IllegalArgumentException("Transfer action has no matching Tiled targetMap: "
                            + spatialMap.id() + "/" + event.id());
                    }
                }
            }
        }
        for (var trigger : spatialMap.triggers()) {
            if (trigger.targetMapId() != null) {
                boolean mapped = events.stream().anyMatch(event ->
                    event.triggers().stream().anyMatch(eventTrigger ->
                        referencesRegion(eventTrigger, trigger.regionId()))
                    && event.actions().stream().anyMatch(action ->
                        action instanceof TransferMap transfer
                            && transfer.mapId().equals(trigger.targetMapId())));
                if (!mapped) {
                    throw new IllegalArgumentException("Tiled targetMap has no Java transfer event: "
                        + spatialMap.id() + "/" + trigger.objectName());
                }
            }
        }
    }

    private static void requireSpatialTrigger(
        Map<String, MapSpatialData.TriggerRegion> triggersByRegion,
        String mapId,
        String regionId,
        MapSpatialData.TriggerMode expectedMode) {
        var trigger = triggersByRegion.get(regionId);
        if (trigger == null || trigger.mode() != expectedMode) {
            throw new IllegalArgumentException("Tiled trigger mode mismatch: "
                + mapId + "/" + regionId + ", expected " + expectedMode);
        }
    }

    private static boolean referencesRegion(EventDefinition.Trigger trigger, String regionId) {
        return switch (trigger) {
            case PositionTrigger position -> position.regionId().equals(regionId);
            case RegionInteraction interaction -> interaction.regionId().equals(regionId);
            case ActorInteraction ignored -> false;
            case SceneContinuation ignored -> false;
        };
    }

    private EventDefinition event(String id, String prefix) {
        return event(id, prefix, null);
    }

    private EventDefinition event(String id, String prefix, MapSpatialCatalog spatialCatalog) {
        var triggers = new ArrayList<Trigger>();
        for (String value : list(take(prefix + "triggers"), ";")) {
            var pair = parts(value, ":", 2);
            triggers.add(switch (pair[0]) {
                case "ENTER" -> new PositionTrigger(Transition.ENTER, pair[1]);
                case "LEAVE" -> new PositionTrigger(Transition.LEAVE, pair[1]);
                case "REGION" -> new RegionInteraction(pair[1]);
                case "ACTOR" -> new ActorInteraction(pair[1]);
                case "CONTINUATION" -> new SceneContinuation(pair[1]);
                default -> throw new IllegalArgumentException("Unknown trigger: " + value);
            });
        }
        var conditions = new ArrayList<Condition>();
        for (String value : list(take(prefix + "conditions"), ";")) {
            conditions.add(condition(value));
        }
        String expression = data.remove(prefix + "when");
        if (expression != null) {
            String key = source + " " + prefix + "when";
            conditions.add(new When(key, expression, WhenParser.parse(key, expression, variables)));
        }
        int count = Integer.parseInt(take(prefix + "actions"));
        if (count < 1 || count > 256) {
            throw new IllegalArgumentException("Invalid action count: " + prefix);
        }
        var actions = new ArrayList<Action>();
        for (int i = 1; i <= count; i++) {
            String key = prefix + "action." + i + ".";
            actions.add(action(key, spatialCatalog));
        }
        String hint = data.remove(prefix + "taskHint");
        return new EventDefinition(id, triggers, conditions, actions, Eligibility.PLAYER,
            Repeat.valueOf(take(prefix + "repeat")), Integer.parseInt(take(prefix + "priority")),
            LockScope.valueOf(take(prefix + "lock")), hint == null ? TaskHint.NONE : TaskHint.valueOf(hint));
    }

    static Condition condition(String value) {
        switch (value.split(":", 2)[0]) {
            case "CHARACTER_LEVEL_AT_LEAST", "CHARACTER_LEVEL_BELOW", "CHARACTER_ALIVE", "CHARACTER_FALLEN",
                "CHARACTER_STATUS", "CHARACTER_HAS_SKILL", "LEADER_IS", "TASK_STATE", "TASK_STAGE" -> {
                return com.valuetodays.rpgnext.core.event.StoryStateCondition.parse(value);
            }
            default -> { }
        }
        if (value.startsWith("ifequip ") || value.startsWith("ifitem ")) {
            var words = parts(value, "\\s+", 2);
            if (words[0].equals("ifequip")) {
                return new HeroEquipmentCondition(words[1]);
            } else {
                return new ItemCondition(words[1], 1, true);
            }
        }
        if (value.startsWith("ITEM_AT_LEAST:") || value.startsWith("ITEM_BELOW:")) {
            var fields = parts(value, ":", 3);
            return new ItemCondition(fields[1], Integer.parseInt(fields[2]), fields[0].equals("ITEM_AT_LEAST"));
        }
        var pair = parts(value, ":", 2);
        return switch (pair[0]) {
            case "IFEQUIP" -> new HeroEquipmentCondition(pair[1]);
            case "IFITEM" -> new ItemCondition(pair[1], 1, true);
            case "FLAG_TRUE" -> new FlagCondition(pair[1], true);
            case "FLAG_FALSE" -> new FlagCondition(pair[1], false);
            case "REGION" -> new ActorInRegion(pair[1]);
            case "PARTY_HAS", "PARTY_LACKS" ->
                new PartyMemberCondition(pair[1], pair[0].equals("PARTY_HAS"));
            case "MONEY_AT_LEAST", "MONEY_BELOW" ->
                new MoneyCondition(Long.parseLong(pair[1]), pair[0].equals("MONEY_AT_LEAST"));
            default -> throw new IllegalArgumentException("Unknown condition: " + value);
        };
    }

    private Action action(String key, MapSpatialCatalog spatialCatalog) {
        String type = take(key + "type");
        return switch (type) {
                case "PARALLEL" -> {
                    int count = Integer.parseInt(take(key + "count"));
                    if (count < 2 || count > 32) {
                        throw new IllegalArgumentException("Invalid parallel action count: " + key);
                    }
                    String skip = data.remove(key + "skippable");
                    var steps = new ArrayList<ParallelStep>();
                    for (int i = 1; i <= count; i++) {
                        String child = key + "parallel." + i + ".";
                        double delay = Double.parseDouble(take(child + "delay"));
                        // Reject nesting before recursion, including maliciously deep content.
                        if ("PARALLEL".equals(data.get(child + "type"))) {
                            throw new IllegalArgumentException("Nested parallel group: " + child);
                        }
                        steps.add(new ParallelStep(delay, action(child, spatialCatalog)));
                    }
                    yield new Parallel(steps, skip != null && bool(skip));
                }
                case "SAY" -> new Say(take(key + "speaker"), take(key + "text"),
                    data.remove(key + "portraitActor"), data.remove(key + "expression"),
                    data.containsKey(key + "gaze") ? ids(key + "gaze") : List.of());
                case "SET_VAR", "ADD_VAR", "SUB_VAR" -> {
                    try {
                        var change = new StoryVariables.Change(take(key + "id"),
                            StoryVariables.Operation.valueOf(type), integer(take(key + "value")));
                        variables.validate(change);
                        yield new ChangeVariable(change);
                    } catch (IllegalArgumentException ex) {
                        throw new IllegalArgumentException(source + " " + key + ": " + ex.getMessage(), ex);
                    }
                }
                case "SET_OBSTACLE" -> new SetObstacle(take(key + "obstacle"), bool(take(key + "blocked")));
                case "SET_FLAG" -> new SetFlag(take(key + "flag"), bool(take(key + "value")));
                case "COMMIT_FLAGS" -> new CommitFlags(flagValues(take(key + "expected")), flagValues(take(key + "updates")));
                case "WAIT" -> new Wait(Double.parseDouble(take(key + "seconds")));
                case "PLAY_ANIMATION" -> new PlayAnimation(take(key + "actor"), animation(take(key + "clip")));
                case "PLAY_SOUND" -> new PlaySound(take(key + "sound"));
                case "SET_ENVIRONMENT" -> {
                    String weather = data.remove(key + "weather");
                    String light = data.remove(key + "light");
                    String reset = data.remove(key + "reset");
                    yield new EnvironmentCue(weather == null ? null : SceneEnvironment.Weather.valueOf(weather),
                        light == null ? null : SceneEnvironment.Light.valueOf(light), data.remove(key + "music"),
                        data.remove(key + "ambience"), reset != null && bool(reset));
                }
                case "SCREEN_CUE" -> new ScreenCue(ScreenCueKind.valueOf(take(key + "kind")),
                    Double.parseDouble(take(key + "seconds")), Double.parseDouble(take(key + "strength")));
                case "PLAY_EFFECT" -> {
                    String actor = data.remove(key + "actor");
                    String at = data.remove(key + "at");
                    String screen = data.remove(key + "screen");
                    yield new PlayEffect(take(key + "effect"), actor, at == null ? null : tile(at),
                        screen != null && bool(screen), Double.parseDouble(take(key + "seconds")));
                }
                case "FOCUS_CAMERA" -> new FocusCamera(take(key + "actor"));
                case "FOCUS_TILE" -> new FocusTile(tile(take(key + "at")));
                case "POSE" -> new PoseActor(take(key + "actor"), Pose.valueOf(take(key + "pose")));
                case "SHOW_PROP" -> new ShowProp(PropStyle.valueOf(take(key + "style")),
                    take(key + "title"), take(key + "text"), data.remove(key + "image"));
                case "SPAWN_ACTOR" -> new SpawnActor(take(key + "actor"), tile(take(key + "at")),
                    com.valuetodays.rpgnext.core.GridMovement.Direction.valueOf(take(key + "direction")));
                case "ENTER_COMPANION" -> new EnterCompanion(take(key + "actor"),
                    list(take(key + "targets"), ";").stream().map(ContentLoader::tile).toList(),
                    com.valuetodays.rpgnext.core.GridMovement.Direction.valueOf(take(key + "direction")), sceneSpeed(key));
                case "DESPAWN_ACTOR" -> new DespawnActor(take(key + "actor"));
                case "FACE" -> new FaceActor(take(key + "actor"),
                    com.valuetodays.rpgnext.core.GridMovement.Direction.valueOf(take(key + "direction")));
                case "MOVE" -> new MoveActor(take(key + "actor"),
                    com.valuetodays.rpgnext.core.GridMovement.Direction.valueOf(take(key + "direction")),
                    Integer.parseInt(take(key + "steps")), sceneSpeed(key));
                case "MOVE_TO" -> new WalkTo(take(key + "actor"),
                    list(take(key + "targets"), ";").stream().map(ContentLoader::tile).toList(), sceneSpeed(key));
                case "NPC_CROSS" -> new CrossNpc(take(key + "identity"), npcCrossing(take(key + "route")));
                case "NPC_CROSS_COMMIT" -> {
                    String dialogueTail = data.remove(key + "dialogueTail");
                    String sceneTail = data.remove(key + "sceneTail");
                    yield new CrossNpc(take(key + "identity"), npcCrossing(take(key + "route")),
                        new CommitFlags(flagValues(take(key + "expected")), flagValues(take(key + "updates"))),
                        dialogueTail != null && bool(dialogueTail), sceneTail != null && bool(sceneTail));
                }
                case "CHOICE" -> {
                    String prompt = take(key + "prompt");
                    int count = Integer.parseInt(take(key + "count"));
                    if (count < 2 || count > 4) {
                        throw new IllegalArgumentException("Invalid dialogue option count: " + key);
                    }
                    var options = new ArrayList<DialogueOption>();
                    for (int i = 1; i <= count; i++) {
                        String option = key + "option." + i + ".";
                        String id = take(option + "id");
                        String label = take(option + "label");
                        int actions = Integer.parseInt(take(option + "actions"));
                        if (actions < 1 || actions > 16) {
                            throw new IllegalArgumentException("Invalid dialogue option action count: " + option);
                        }
                        var children = new ArrayList<Action>();
                        for (int j = 1; j <= actions; j++) {
                            String child = option + "action." + j + ".";
                            String childType = data.get(child + "type");
                            if (!"SAY".equals(childType) && !"WAIT".equals(childType) && !"SET_FLAG".equals(childType)) {
                                throw new IllegalArgumentException("Unsupported dialogue option action: " + child);
                            }
                            children.add(action(child, spatialCatalog));
                        }
                        String expression = data.remove(option + "when");
                        String policy = data.remove(option + "unavailable");
                        String reason = data.remove(option + "reason");
                        if (expression == null && (policy != null || reason != null)) {
                            throw new IllegalArgumentException("Option availability requires when: " + option);
                        }
                        String conditionKey = source + " " + option + "when";
                        When gate = expression == null ? null
                            : new When(conditionKey, expression, WhenParser.parse(conditionKey, expression, variables));
                        options.add(new DialogueOption(id, label, children, gate,
                            policy == null ? ChoiceUnavailable.HIDE : ChoiceUnavailable.valueOf(policy), reason));
                    }
                    yield new DialogueChoice(prompt, options, data.remove(key + "default"));
                }
                case "CONFIRM" -> new ConfirmChoice(take(key + "prompt"));
                case "BATTLE" -> {
                    String encounter = take(key + "encounter");
                    if (!data.containsKey(key + "excluded")) {
                        yield new StartBattle(encounter);
                    }
                    var excluded = ids(key + "excluded");
                    if (excluded.isEmpty()) {
                        throw new IllegalArgumentException("Empty battle exclusion list: " + key);
                    }
                    yield new StartBattle(encounter, excluded);
                }
                case "SHOP" -> new OpenShop(take(key + "shop"));
                case "REST" -> new RestParty(Long.parseLong(take(key + "price")));
                case "SET_MAP_LEADER" -> new SetMapLeader(take(key + "scope"), take(key + "target"));
                case "RESTORE_MAP_LEADER" -> new RestoreMapLeader(take(key + "scope"));
                case "GAIN_MONEY", "SPEND_MONEY" -> new MoneyChange(type.equals("GAIN_MONEY"),
                    Long.parseLong(take(key + "amount")), optionalTransition(key));
                case "GAIN_ITEM", "TAKE_ITEM" -> new ItemChange(type.equals("GAIN_ITEM"), take(key + "item"),
                    Integer.parseInt(take(key + "quantity")), optionalTransition(key));
                case "GAIN_EXP" -> new ExperienceGain(take(key + "target"),
                    Long.parseLong(take(key + "amount")), optionalTransition(key));
                case "RECOVER" -> new Recovery(take(key + "target"),
                    Integer.parseInt(take(key + "hp")), Integer.parseInt(take(key + "mp")),
                    bool(take(key + "curePoison")), bool(take(key + "revive")), optionalTransition(key));
                case "GAIN_ATTRIBUTE" -> new AttributeGain(take(key + "target"),
                    attributes(key), optionalTransition(key));
                case "LEARN_SKILL" -> new LearnSkill(take(key + "target"), take(key + "skill"), optionalTransition(key));
                case "RESOURCE_TRANSACTION" -> resourceTransaction(key);
                case "LOOT" -> new GrantLoot(quantities(key + "items"), Long.parseLong(take(key + "silver")));
                case "TRANSFER", "SCENE_TRANSFER" -> {
                    String mapId = take(key + "map");
                    String spawnName = take(key + "spawn");
                    TilePosition spawn;
                    if (spatialCatalog == null) {
                        spawn = tile(spawnName);
                    } else {
                        spawn = spatialCatalog.map(mapId).spawnPoint(spawnName);
                    }
                    String nextEvent = type.equals("SCENE_TRANSFER") ? take(key + "nextEvent") : null;
                    boolean carryBlackout = nextEvent != null && data.containsKey(key + "carryBlackout")
                        && bool(take(key + "carryBlackout"));
                    boolean carryEnvironment = nextEvent != null && data.containsKey(key + "carryEnvironment")
                        && bool(take(key + "carryEnvironment"));
                    var arrivalFacing = data.containsKey(key + "arrivalFacing")
                        ? com.valuetodays.rpgnext.core.GridMovement.Direction.valueOf(take(key + "arrivalFacing"))
                        : null;
                    yield new TransferMap(mapId, spawn, nextEvent, carryBlackout, carryEnvironment, arrivalFacing);
                }
                default -> throw new IllegalArgumentException("Unknown action type: " + type);
        };
    }

    private ResourceTransaction resourceTransaction(String key) {
        var operations = new ArrayList<ResourceChange>();
        String prefix = key + "operation.";
        // The operands are deliberately parsed without recursing into action().
        for (int i = 1; i <= com.valuetodays.rpgnext.core.event.ResourceTransactionSpec.MAX_OPERATIONS; i++) {
            String child = prefix + i + ".";
            if (!data.containsKey(child + "type")) {
                break;
            }
            String type = take(child + "type");
            ResourceChange operation = switch (type) {
                case "GAIN_MONEY", "SPEND_MONEY" -> new MoneyChange(type.equals("GAIN_MONEY"),
                    Long.parseLong(take(child + "amount")), null);
                case "GAIN_ITEM", "TAKE_ITEM" -> new ItemChange(type.equals("GAIN_ITEM"), take(child + "item"),
                    Integer.parseInt(take(child + "quantity")), null);
                case "LEARN_SKILL" -> new LearnSkill(take(child + "target"), take(child + "skill"), null);
                default -> throw new IllegalArgumentException("Unsupported transaction operation: " + child + type);
            };
            operations.add(operation);
        }
        if (data.keySet().stream().anyMatch(field -> field.startsWith(prefix))) {
            throw new IllegalArgumentException("Unexpected, noncontiguous or excess transaction operand: " + prefix);
        }
        return new ResourceTransaction(new com.valuetodays.rpgnext.core.event.ResourceTransactionSpec(operations,
            optionalTransition(key)));
    }

    private CommitFlags optionalTransition(String key) {
        if (data.containsKey(key + "expected") || data.containsKey(key + "updates")) {
            return new CommitFlags(flagValues(take(key + "expected")), flagValues(take(key + "updates")));
        }
        return null;
    }

    private BattleContent battle(String playerName) {
        var skills = new HashMap<String, SkillDefinition>();
        for (String id : ids("skills")) {
            String p = "skill." + id + ".";
            String name = take(p + "name");
            int mp = Integer.parseInt(take(p + "mp"));
            var effect = SkillDefinition.Effect.valueOf(take(p + "effect"));
            int power = Integer.parseInt(take(p + "power"));
            String target = data.remove(p + "target");
            int turns = Integer.parseInt(data.getOrDefault(p + "turns", "0"));
            int attackPercent = Integer.parseInt(data.getOrDefault(p + "attackPercent", "0"));
            int defensePercent = Integer.parseInt(data.getOrDefault(p + "defensePercent", "0"));
            int speedPercent = Integer.parseInt(data.getOrDefault(p + "speedPercent", "0"));
            data.remove(p + "turns");
            data.remove(p + "attackPercent");
            data.remove(p + "defensePercent");
            data.remove(p + "speedPercent");
            var skill = new SkillDefinition(id, name, mp, effect, power,
                target == null ? SkillDefinition.defaultTarget(effect) : SkillDefinition.Target.valueOf(target),
                turns, attackPercent, defensePercent, speedPercent);
            if (skills.putIfAbsent(id, skill) != null) {
                throw new IllegalArgumentException("Duplicate skill definition: " + id);
            }
        }
        var hero = growth(take("hero.id"), playerName, true, "hero.", skills);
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
            var enemies = enemies(p, skills);
            var phases = new ArrayList<BattlePhase>();
            if (data.containsKey(p + "phases")) {
                var phaseIds = ids(p + "phases");
                if (phaseIds.isEmpty()) {
                    throw new IllegalArgumentException(p + "phases is empty");
                }
                for (String phaseId : phaseIds) {
                    String key = p + "phase." + phaseId + ".";
                    var trigger = ruleEnum(key + "trigger", BattlePhase.Trigger.class);
                    String targetId = trigger == BattlePhase.Trigger.CLEAR ? null : take(key + "target");
                    int percent = trigger == BattlePhase.Trigger.CLEAR ? 0 : ruleNumber(key + "percent");
                    var cleanse = data.containsKey(key + "cleanse")
                        ? ruleEnum(key + "cleanse", BattlePhase.Cleanse.class) : BattlePhase.Cleanse.KEEP;
                    var lineup = enemies(key, skills);
                    int hp = data.containsKey(key + "restoreHp") ? ruleNumber(key + "restoreHp") : 0;
                    int mp = data.containsKey(key + "restoreMp") ? ruleNumber(key + "restoreMp") : 0;
                    try {
                        phases.add(new BattlePhase(phaseId, trigger, targetId, percent, lineup,
                            hp, mp, cleanse, data.remove(key + "message")));
                    } catch (IllegalArgumentException invalid) {
                        throw new IllegalArgumentException(key + " " + invalid.getMessage(), invalid);
                    }
                }
                try {
                    BattlePhase.validate(enemies, phases);
                } catch (IllegalArgumentException invalid) {
                    throw new IllegalArgumentException(p + "phases: " + invalid.getMessage(), invalid);
                }
            }
            if (encounters.putIfAbsent(id, new BattleContent.Encounter(take(p + "name"), enemies,
                Integer.parseInt(take(p + "experience")), Integer.parseInt(take(p + "silver")), optionalInt(p + "escapeChance"), phases)) != null) {
                throw new IllegalArgumentException("Duplicate encounter definition: " + id);
            }
        }
        return new BattleContent(hero, encounters, companions, skills);
    }

    private int ruleNumber(String key) {
        String value = take(key);
        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException invalid) {
            throw new IllegalArgumentException(key + ": expected 32-bit integer, got " + value, invalid);
        }
    }

    private <E extends Enum<E>> E ruleEnum(String key, Class<E> type) {
        String value = take(key);
        try {
            return Enum.valueOf(type, value);
        } catch (IllegalArgumentException invalid) {
            throw new IllegalArgumentException(key + ": expected " + java.util.Arrays.toString(type.getEnumConstants())
                + ", got " + value, invalid);
        }
    }

    private List<Entry> enemies(String p, Map<String, SkillDefinition> skills) {
        var enemies = new ArrayList<Entry>();
        for (String enemy : ids(p + "enemies")) {
            String prefix = p + "enemy." + enemy + ".";
            var learned = new ArrayList<SkillDefinition>();
            if (data.containsKey(prefix + "skills")) {
                for (String skillId : ids(prefix + "skills")) {
                    var skill = skills.get(skillId);
                    if (skill == null) {
                        throw new IllegalArgumentException(prefix + "skills: Unknown enemy skill: " + skillId);
                    }
                    learned.add(skill);
                }
            }
            var strategy = data.containsKey(prefix + "aiTarget")
                ? ruleEnum(prefix + "aiTarget", AiTarget.class) : AiTarget.RANDOM;
            enemies.add(Entry.full(combatant(enemy, take(prefix + "name"), prefix, Side.ENEMY), learned, strategy));
        }
        return enemies;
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
            ruleNumber(p + "hp"), ruleNumber(p + "mp"),
            ruleNumber(p + "attack"), ruleNumber(p + "defense"),
            ruleNumber(p + "speed"));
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
                    Set.copyOf(ids(p + "allowed")), optionalAttributes(p + "percent."));
                case "GOODS" -> new ItemDefinition.Goods(id, name, bool(take(p + "quest")));
                default -> throw new IllegalArgumentException("Unknown item type: " + id);
            };
            if (items.putIfAbsent(id, item) != null) {
                throw new IllegalArgumentException("Duplicate item definition: " + id);
            }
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

    private int optionalInt(String key) {
        String value = data.remove(key);
        return value == null ? 0 : Integer.parseInt(value);
    }

    private Attributes optionalAttributes(String p) {
        return new Attributes(optionalInt(p + "hp"), optionalInt(p + "mp"),
            optionalInt(p + "attack"), optionalInt(p + "defense"), optionalInt(p + "speed"));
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

    private double sceneSpeed(String key) {
        String value = data.remove(key + "speed");
        return value == null ? 1 : Double.parseDouble(value);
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

    private static Map<String, Boolean> flagValues(String value) {
        var result = new HashMap<String, Boolean>();
        for (String entry : list(value, ";")) {
            var pair = parts(entry, ":", 2);
            if (result.putIfAbsent(pair[0], bool(pair[1])) != null) {
                throw new IllegalArgumentException("Duplicate transition flag: " + pair[0]);
            }
        }
        return result;
    }

    private static boolean bool(String value) {
        return switch (value) {
            case "true" -> true;
            case "false" -> false;
            default -> throw new IllegalArgumentException("Invalid boolean: " + value);
        };
    }
}
