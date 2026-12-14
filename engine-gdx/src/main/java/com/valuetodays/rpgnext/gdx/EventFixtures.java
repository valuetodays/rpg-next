package com.valuetodays.rpgnext.gdx;

import com.valuetodays.rpgnext.core.TilePosition;
import com.valuetodays.rpgnext.core.event.EventCatalog;
import com.valuetodays.rpgnext.core.event.EventDefinition;
import com.valuetodays.rpgnext.core.event.EventMap;
import com.valuetodays.rpgnext.core.event.GridRegion;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static com.valuetodays.rpgnext.core.event.EventDefinition.*;

/** Diagnostic content, separate from rendering geometry and reusable engine rules. */
final class EventFixtures {
    static final String LARGE = "large";
    static final String SMALL = "small";
    private final Map<String, ExperimentMap> visual = Map.of(
        LARGE, ExperimentMap.large(), SMALL, ExperimentMap.small());
    private final EventCatalog catalog = new EventCatalog(Map.of(
        LARGE, definition(LARGE, visual.get(LARGE), visual.get(SMALL), SMALL),
        SMALL, definition(SMALL, visual.get(SMALL), visual.get(LARGE), LARGE)));

    EventCatalog catalog() { return catalog; }
    ExperimentMap visual(String id) { return visual.get(id); }

    private static TilePosition t(int x, int y) {
        return new TilePosition(x, y);
    }

    private static TilePosition portal(ExperimentMap map) {
        return t(map.spawnX() - 3, map.spawnY() + 3);
    }

    private static EventDefinition enter(String id, String region, int priority, Repeat repeat,
                                         LockScope lock, List<Condition> conditions, Action... actions) {
        return new EventDefinition(id, List.of(new PositionTrigger(Transition.ENTER, region)),
            conditions, List.of(actions), Eligibility.PLAYER, repeat, priority, lock);
    }

    private static EventMap definition(String id, ExperimentMap map, ExperimentMap other, String otherId) {
        int x = map.spawnX();
        int y = map.spawnY();
        var regions = new LinkedHashMap<String, GridRegion>();
        var events = new ArrayList<EventDefinition>();
        regions.put("walk", new GridRegion("walk", Set.of(t(x - 1, y + 2), t(x, y + 2))));
        regions.put("overlap", GridRegion.tile("overlap", t(x - 1, y + 2)));
        regions.put("switch", GridRegion.tile("switch", t(x - 3, y + 1)));
        regions.put("once", GridRegion.tile("once", t(x - 3, y + 2)));
        regions.put("load", GridRegion.tile("load", t(x - 2, y + 2)));
        regions.put("all", GridRegion.tile("all", t(x + 1, y + 2)));
        regions.put("hold", GridRegion.tile("hold", t(x + 2, y + 2)));
        regions.put("wall", GridRegion.tile("wall", t(x + 2, y)));
        regions.put("portal", GridRegion.tile("portal", portal(map)));
        regions.put("timer", GridRegion.tile("timer", t(x, y + 3)));

        events.add(new EventDefinition("walk_enter", List.of(
            new PositionTrigger(Transition.ENTER, "walk"), new PositionTrigger(Transition.ENTER, "overlap")),
            List.of(), List.of(new ShowMessage("walk entered")), Eligibility.PLAYER,
            Repeat.REPEATABLE, 20, LockScope.NONE));
        events.add(new EventDefinition("walk_leave", List.of(new PositionTrigger(Transition.LEAVE, "walk")),
            List.of(), List.of(new ShowMessage("walk left"))));
        events.add(enter("walk_followup", "walk", 0, Repeat.REPEATABLE, LockScope.NONE,
            List.of(new FlagCondition("enabled", true)), new ShowMessage("enabled followup")));
        events.add(new EventDefinition("enable", List.of(new RegionInteraction("switch")), List.of(),
            List.of(new SetFlag("enabled", true), new ShowMessage("enabled=true"))));
        events.add(enter("once", "once", 0, Repeat.ONCE, LockScope.NONE,
            List.of(new FlagCondition("enabled", true)), new ShowMessage("once")));
        events.add(enter("per_load", "load", 0, Repeat.ONCE_PER_MAP_LOAD, LockScope.NONE,
            List.of(), new ShowMessage("per map load")));
        events.add(enter("all_wait", "all", 0, Repeat.REPEATABLE, LockScope.ALL,
            List.of(), new ShowMessage("ALL: confirm"), new WaitForConfirm()));
        events.add(enter("hold_wait", "hold", 0, Repeat.REPEATABLE, LockScope.PARTICIPANTS,
            List.of(), new ShowMessage("PARTICIPANTS: confirm"), new WaitForConfirm()));
        events.add(new EventDefinition("wall", List.of(new RegionInteraction("wall")), List.of(),
            List.of(new ShowMessage("blocked tile interaction"))));
        events.add(enter("timer", "timer", 0, Repeat.REPEATABLE, LockScope.NONE, List.of(),
            new ShowMessage("Timer started"), new Wait(1.5), new ShowMessage("Timer finished")));
        events.add(enter("transfer", "portal", 0, Repeat.REPEATABLE, LockScope.PARTICIPANTS,
            List.of(new ActorInRegion("portal")), new SetFlag("transfer_attempted", true),
            new TransferMap(otherId, portal(other))));

        for (var npc : map.npcSpawns().entrySet().stream().sorted(Map.Entry.comparingByKey()).toList()) {
            String npcId = npc.getKey();
            String regionId = npcId + "-step";
            var spawn = npc.getValue();
            regions.put(regionId, GridRegion.tile(regionId, t(spawn.x(), spawn.y() + 1)));
            events.add(new EventDefinition(npcId + "-talk", List.of(new ActorInteraction(npcId)), List.of(),
                List.of(new ShowMessage("Talking to " + npcId), new WaitForConfirm()),
                Eligibility.PLAYER, Repeat.REPEATABLE, 0, LockScope.PARTICIPANTS));
            events.add(new EventDefinition(npcId + "-enter", List.of(new PositionTrigger(Transition.ENTER, regionId)),
                List.of(), List.of(new ShowMessage(npcId + " entered")), Eligibility.NPC,
                Repeat.REPEATABLE, 0, LockScope.NONE));
        }

        return new EventMap(id, map.collision(), t(x, y), map.npcSpawns(), regions, events);
    }
}
