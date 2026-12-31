package com.valuetodays.rpgnext.gdx;

import com.valuetodays.rpgnext.core.TilePosition;
import com.valuetodays.rpgnext.core.content.GameSession;
import com.valuetodays.rpgnext.core.event.*;
import java.util.*;
import static com.valuetodays.rpgnext.core.event.EventDefinition.*;

/** A read-only snapshot. A projection cannot promise a future dispatch. */
final class StoryDiagnosis {
    static EventMatcher.Resources resources(GameSession game) {
        return game.conditionResources();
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
                    case StoryStateCondition c -> c + " " + EventMatcher.evaluate(c, null, null, r.progress().flags(), res);
                    case VariableCondition c -> "variable " + c.id() + "=" + res.variables().get(c.id());
                    case When w -> "when failed " + w.source();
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

    static List<String> explain(GameSession game, When w) {
        var r = game.runtime();
        var res = resources(game);
        var flags = r.progress().flags();
        var pos = r.movement().position("player");
        var seen = new IdentityHashMap<Condition, String>();
        var value = w.expression().evaluate(c -> {
            var actual = EventMatcher.evaluate(c, r.map(), pos, flags, res);
            String detail = switch (c) {
                case FlagCondition f -> "actual=" + flags.getOrDefault(f.flagId(), false);
                case MoneyCondition m -> "silver=" + res.silver();
                case ItemCondition i -> "bag=" + res.bag().getOrDefault(i.itemId(), 0);
                case PartyMemberCondition p -> "active=" + res.activeParty().contains(p.characterId());
                case HeroEquipmentCondition h -> "hero=" + res.heroEquipment().contains(h.itemId());
                case ActorInRegion a -> "position=" + pos;
                case StoryStateCondition state -> "facts=" + stateFacts(state, res.storyFacts(), flags);
                case VariableCondition v -> "value=" + res.variables().get(v.id());
                case When nested -> throw new IllegalStateException();
            };
            seen.put(c, actual + " " + detail);
            return actual;
        });
        var lines = new ArrayList<String>();
        lines.add("when " + value + " " + w.source());
        w.expression().atoms().forEach(a -> lines.add("@" + a.column() + " " + a.condition()
            + " " + seen.getOrDefault(a.condition(), "SKIPPED")));
        return lines;
    }

    private static String stateFacts(StoryStateCondition state, StoryStateCondition.Facts facts,
                                     Map<String, Boolean> flags) {
        if (facts == null) {
            return "UNKNOWN";
        }
        return switch (state) {
            case StoryStateCondition.CharacterCondition c -> String.valueOf(facts.characters().get(c.characterId()));
            case StoryStateCondition.SkillCondition c -> {
                var member = facts.characters().get(c.characterId());
                yield member == null || member.skillIds() == null ? "UNKNOWN" : new java.util.TreeSet<>(member.skillIds()).toString();
            }
            case StoryStateCondition.LeaderCondition c -> String.valueOf(facts.leader());
            case StoryStateCondition.TaskStateCondition c -> String.valueOf(facts.tasks().get(c.taskId()).view(flags));
            case StoryStateCondition.TaskStageCondition c -> {
                var task = facts.tasks().get(c.taskId());
                if (task.plan() != null) {
                    yield task.view(flags).state() + " stage=" + task.activeStage(flags)
                        + " pending=" + task.pending(flags).stream().map(step -> step.doneFlag()).toList();
                }
                long done = task.steps().stream().filter(step -> flags.getOrDefault(step.doneFlag(), false)).count();
                yield task.view(flags).state() + " completedSteps=" + done;
            }
        };
    }

    static List<String> choices(GameSession game, EventDefinition event) {
        var flags = game.runtime().progress().flags();
        var res = resources(game);
        var rows = new ArrayList<String>();
        for (var action : event.actions()) {
            if (action instanceof DialogueChoice choice) {
                if (choice.options().stream().noneMatch(option -> option.when() != null)) {
                    continue;
                }
                var view = DialogueChoiceView.project(choice, null, flags, res);
                rows.add("choice " + choice.prompt() + " selected=" + view.selectedId());
                for (var option : choice.options()) {
                    var truth = option.when() == null ? ConditionExpression.Truth.TRUE
                        : EventMatcher.evaluate(option.when(), null, null, flags, res);
                    var state = truth == ConditionExpression.Truth.TRUE ? "ENABLED"
                        : option.unavailable().name();
                    rows.add("option " + option.id() + " " + truth + " " + state
                        + (option.reason() == null ? "" : " " + option.reason()));
                    if (option.when() != null) {
                        rows.addAll(explain(game, option.when()));
                    }
                }
            }
        }
        return rows;
    }

    /** Current facts only; this is not a second transaction executor or a promise of success. */
    static List<String> transactions(GameSession game, EventDefinition event) {
        if (event.actions().stream().noneMatch(ResourceTransaction.class::isInstance)) {
            return List.of();
        }
        var rows = new ArrayList<String>();
        var r = game.runtime();
        var res = resources(game);
        var flags = r.progress().flags();
        for (var step : StoryIndex.describe(r.map().id(), event).steps()) {
            if (!(step.action() instanceof ResourceTransaction tx)) {
                continue;
            }
            rows.add("RESOURCE_TRANSACTION " + step.path() + " SNAPSHOT_ONLY");
            if (tx.transition() != null) {
                new TreeMap<>(tx.transition().expected()).forEach((id, expected) ->
                    rows.add("guard " + id + "=" + flags.getOrDefault(id, false) + " expected=" + expected));
            }
            for (var operand : StoryIndex.resourceOperands(step)) {
                String facts = switch (operand.action()) {
                    case MoneyChange m -> "silver=" + res.silver();
                    case ItemChange i -> "bag=" + res.bag().getOrDefault(i.itemId(), 0)
                        + " owned=" + game.owned(i.itemId());
                    case LearnSkill l -> {
                        var c = new StoryStateCondition.SkillCondition(l.target(), l.skillId());
                        yield "active=" + game.isActiveIdentity(l.target()) + " learned="
                            + c.evaluate(res.storyFacts(), flags);
                    }
                    default -> "UNKNOWN";
                };
                rows.add(operand.path() + " " + operand.description() + " " + facts);
            }
            var trace = latestTransaction(game, event.id());
            if (trace != null) {
                rows.add("transaction trace " + trace.outcome() + " " + trace.detail());
            }
        }
        return List.copyOf(rows);
    }

    /** Trace is bounded and local to the current map load; absence is not a failure. */
    static EventScheduler.Trace latestTransaction(GameSession game, String eventId) {
        return latestAction(game, eventId, "RESOURCE_TRANSACTION");
    }

    static EventScheduler.Trace latestAction(GameSession game, String eventId, String type) {
        var r = game.runtime();
        return r.history().stream().filter(t -> t.eventId().equals(eventId)
            && t.fact().mapLoadId() == r.mapLoadId() && type.equals(t.actionType())
            && (t.outcome() == EventScheduler.Outcome.SUCCESS || t.outcome() == EventScheduler.Outcome.FAILED))
            .reduce((first, last) -> last).orElse(null);
    }

    static List<String> front(GameSession game, TilePosition target) {
        var r = game.runtime();
        var rows = new ArrayList<String>();
        if (game.mode() == GameSession.Mode.BATTLE) {
            var battle = game.battle();
            var pending = battle.pendingTransition();
            rows.add("Battle " + r.battleRequest().encounterId() + " round=" + battle.round()
                + " pending=" + (pending == null ? "-" : pending.phaseId()) + " result=" + battle.result()
                + " phase=" + battle.currentPhaseId() + " reward=" + game.reward() + " bag=" + new TreeMap<>(battle.bag().counts()));
            if (pending != null) {
                rows.add("Phase " + pending.phaseId() + " cause=" + battle.pendingCause());
            }
            for (var actorView : battle.combatants()) {
                rows.add("Combatant " + actorView.definition().id() + " hp=" + actorView.hp() + " mp=" + actorView.mp()
                    + " statuses=" + new TreeSet<>(actorView.statuses()) + " expiry=" + new TreeMap<>(actorView.statusExpiry())
                    + " modifiers=" + new TreeMap<>(actorView.modifiers()));
            }
            return rows;
        }
        var positions = r.movement().positions();
        var actor = positions.entrySet().stream().filter(e -> target.equals(e.getValue()))
            .map(Map.Entry::getKey).findFirst().orElse(null);
        var fact = new TriggerFact.Interaction(r.mapLoadId(), "player", positions.get("player"), target, actor);
        var candidates = EventMatcher.candidates(r.map(), fact);
        var branches = StoryPreview.actorBranches(candidates, fact);
        var eligible = StoryPreview.eligible(r, fact, resources(game));
        var flags = r.progress().flags();
        for (var task : game.conditionResources().storyFacts().tasks().values().stream()
                .filter(t -> t.plan() != null).sorted(java.util.Comparator.comparing(t -> t.id())).toList()) {
            rows.add("Task " + task.id() + " " + task.view(flags).state() + " stage=" + task.activeStage(flags)
                + " pending=" + task.pending(flags).stream().map(step -> step.doneFlag()).toList());
        }
        for (var group : r.map().obstacleGroups()) {
            rows.add("Obstacle " + group.id() + " " + (group.blocked(r.progress()::flag) ? "BLOCKED" : "OPEN")
                + " " + group.flag() + "=" + r.progress().flag(group.flag())
                + (group.tiles().contains(target) ? " AHEAD" : ""));
        }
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
            for (var condition : e.conditions()) {
                if (condition instanceof When w) {
                    rows.addAll(explain(game, w));
                }
            }
            rows.addAll(choices(game, e));
            rows.addAll(transactions(game, e));
            if (e.actions().getLast() instanceof SetObstacle change) {
                rows.add("SET_OBSTACLE " + change.obstacleId() + (change.blocked() ? " BLOCKED" : " OPEN"));
                var trace = latestAction(game, e.id(), "SET_OBSTACLE");
                if (trace != null) {
                    rows.add("obstacle trace " + trace.outcome() + " " + trace.detail());
                }
            }
        }
        return rows;
    }

    private static Set<TilePosition> occupied(RuntimeCoordinator r) {
        var positions = r.movement().positions();
        var occupied = new HashSet<>(positions.values());
        occupied.addAll(r.movement().reservations().keySet());
        occupied.remove(positions.get("player"));
        return occupied;
    }

    /** Walk from the live player tile. Frozen occupants and ENTER footprints are conservative. */
    static StoryAccess access(GameSession game, Set<TilePosition> opened) {
        var r = game.runtime();
        var map = r.map();
        var occupied = occupied(r);
        var player = r.movement().position("player");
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
        return new StoryAccess(Set.of(player),
            tile -> !occupied.contains(tile) && (r.movement().isWalkable(tile)
                || (opened.contains(tile) && map.collision().isWalkable(tile))), enter);
    }

    static Map<String, String> scan(GameSession game) {
        var r = game.runtime();
        var map = r.map();
        var positions = r.movement().positions();
        var occupied = occupied(r);
        var access = access(game, Set.of());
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
