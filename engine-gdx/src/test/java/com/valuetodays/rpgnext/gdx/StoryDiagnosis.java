package com.valuetodays.rpgnext.gdx;

import com.valuetodays.rpgnext.core.TilePosition;
import com.valuetodays.rpgnext.core.content.GameSession;
import com.valuetodays.rpgnext.core.event.*;
import java.util.*;
import java.util.stream.Collectors;
import static com.valuetodays.rpgnext.core.event.EventDefinition.*;

/** A read-only snapshot. A projection cannot promise a future dispatch. */
final class StoryDiagnosis {
    static EventMatcher.Resources resources(GameSession game) {
        var worn = new HashSet<String>();
        var hero = game.heroState();
        if (hero != null) {
            hero.equipment().values().forEach(item -> worn.add(item.id()));
        }
        return new EventMatcher.Resources(game.silver(), game.bag().counts(),
            game.party().stream().map(c -> c.growth().id()).collect(Collectors.toSet()), worn);
    }

    static List<String> blockers(GameSession game, EventDefinition event) {
        var r = game.runtime();
        var res = resources(game);
        var reasons = new ArrayList<String>();
        if (game.mode() != GameSession.Mode.EXPLORING || r.locked("player") || r.activeEvent() != null
            || !r.pendingEvents().isEmpty()) {
            reasons.add("BUSY");
        }
        if (!event.eligibility().allows(true)) {
            reasons.add("NPC_ONLY");
        }
        if (!StoryPreview.available(r, event)) {
            reasons.add("USED " + event.repeat());
        }
        for (var condition : event.conditions()) {
            var single = new EventDefinition(event.id(), event.triggers(), List.of(condition), event.actions(),
                event.eligibility(), event.repeat(), event.priority(), event.lockScope(), event.taskHint());
            if (!EventMatcher.conditionsHold(r.map(), single, "player", r.movement().positions(), r.progress().flags(), res)) {
                reasons.add(switch (condition) {
                    case FlagCondition c -> c.flagId() + "=" + r.progress().flag(c.flagId()) + " need " + c.expected();
                    case MoneyCondition c -> "silver=" + res.silver() + (c.atLeast() ? " need >= " : " need < ") + c.amount();
                    case ItemCondition c -> c.itemId() + "=" + res.bag().getOrDefault(c.itemId(), 0)
                        + (c.atLeast() ? " need >= " : " need < ") + c.quantity();
                    case PartyMemberCondition c -> c.characterId() + " active=" + !c.expected() + " need " + c.expected();
                    case HeroEquipmentCondition c -> "hero missing " + c.itemId();
                    case ActorInRegion c -> "outside " + c.regionId();
                });
            }
        }
        return reasons;
    }

    static List<String> front(GameSession game, TilePosition target) {
        var r = game.runtime();
        var positions = r.movement().positions();
        var actor = positions.entrySet().stream().filter(e -> target.equals(e.getValue()))
            .map(Map.Entry::getKey).findFirst().orElse(null);
        var fact = new TriggerFact.Interaction(r.mapLoadId(), "player", positions.get("player"), target, actor);
        var candidates = EventMatcher.candidates(r.map(), fact);
        var branches = StoryPreview.actorBranches(candidates, fact);
        var eligible = StoryPreview.eligible(r, fact, resources(game));
        var rows = new ArrayList<String>();
        var winner = branches.isEmpty() || eligible.isEmpty() ? null : eligible.getFirst();
        for (var e : candidates) {
            var why = blockers(game, e);
            if (!branches.isEmpty() && !branches.contains(e)) {
                why.add("NPC branch first");
            } else if (winner != null && !winner.equals(e)) {
                why.add("behind " + winner.id());
            }
            if (why.isEmpty() && eligible.contains(e)) {
                if (branches.isEmpty()) {
                    why.add("region preview");
                } else {
                    why.add("NPC preview");
                }
            }
            rows.add("? " + e.id());
            rows.addAll(why);
        }
        return rows;
    }

    /** Walk from the live player tile. Frozen occupants and ENTER footprints are conservative. */
    static Map<String, String> scan(GameSession game) {
        var r = game.runtime();
        var map = r.map();
        var positions = r.movement().positions();
        var occupied = new HashSet<>(positions.values());
        var player = positions.get("player");
        occupied.addAll(r.movement().reservations().keySet());
        occupied.remove(player);
        var enter = new HashSet<TilePosition>();
        var res = resources(game);
        for (var e : map.events()) {
            if (!e.eligibility().allows(true) || !StoryPreview.available(r, e)
                || !EventMatcher.nonSpatialConditionsHold(e, r.progress().flags(), res)) {
                continue;
            }
            for (var t : e.triggers()) {
                if (t instanceof PositionTrigger p && p.transition() == Transition.ENTER) {
                    enter.addAll(map.regions().get(p.regionId()).tiles());
                }
            }
        }
        enter.remove(player);
        var access = new StoryAccess(Set.of(player),
            tile -> map.collision().isWalkable(tile) && !occupied.contains(tile), enter);
        var results = new TreeMap<String, String>();
        for (var e : map.events()) {
            for (var t : e.triggers()) {
                String status;
                if (t instanceof ActorInteraction a) {
                    var pos = positions.get(a.actorId());
                    status = pos == null ? "ABSENT" : access.approach(Set.of(pos)).name();
                } else if (t instanceof RegionInteraction area) {
                    var tiles = new HashSet<>(map.regions().get(area.regionId()).tiles());
                    tiles.removeAll(occupied);
                    status = tiles.isEmpty() ? "OCCUPIED" : access.approach(tiles).name();
                } else {
                    continue;
                }
                results.put(map.id() + "/" + e.id() + " " + t, status + " " + blockers(game, e));
            }
        }
        return results;
    }
}
