package com.valuetodays.rpgnext.gdx;

import com.valuetodays.rpgnext.core.TilePosition;
import com.valuetodays.rpgnext.core.content.GameSession;
import com.valuetodays.rpgnext.core.content.TransactionPreview;
import com.valuetodays.rpgnext.core.event.ConditionExpression.Truth;
import com.valuetodays.rpgnext.core.event.EventDefinition;
import com.valuetodays.rpgnext.core.event.EventMatcher;
import com.valuetodays.rpgnext.core.event.StoryPreview;
import com.valuetodays.rpgnext.core.event.StoryStateCondition;
import com.valuetodays.rpgnext.core.event.TriggerFact;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;

import static com.valuetodays.rpgnext.core.event.EventDefinition.*;

/** A local snapshot for one actor interaction. CLEAR never promises that a script will finish. */
final class StoryRouteCheck {
    record Result(String code, String key, String detail) {}

    static Result inspect(GameSession game, String eventId) {
        if (game.mode() != GameSession.Mode.EXPLORING || !game.canSave()) {
            throw new IllegalStateException("Expected stable exploration");
        }
        var r = game.runtime();
        var event = r.map().events().stream().filter(e -> e.id().equals(eventId)).findFirst()
            .orElseThrow(() -> new IllegalArgumentException("Unknown event on current map: " + eventId));
        if (event.triggers().size() != 1 || !(event.triggers().getFirst() instanceof ActorInteraction actor)
            || !event.eligibility().allows(true)) {
            return new Result("REPLAY", "TRIGGER", "Expected one player ACTOR trigger");
        }
        if (!StoryPreview.available(r, event)) {
            return new Result("USED", event.repeat().name(), event.id());
        }
        var res = game.conditionResources();
        var flags = r.progress().flags();
        int index = 0;
        for (var c : event.conditions()) {
            index++;
            // Never substitute the current player position for a future interaction tile.
            var truth = EventMatcher.evaluate(c, null, null, flags, res);
            if (truth == Truth.UNKNOWN) {
                return new Result("REPLAY", "UNKNOWN", "condition " + index + " " + c);
            }
            if (truth == Truth.FALSE) {
                if (c instanceof StoryStateCondition.TaskStageCondition stage) {
                    var task = res.storyFacts().tasks().get(stage.taskId());
                    return new Result("TASK_STAGE", stage.taskId(), "stage=" + task.activeStage(flags)
                        + " need=" + stage.step() + " pending=" + task.pending(flags).stream()
                            .map(step -> step.doneFlag()).toList());
                }
                if (c instanceof StoryStateCondition.TaskStateCondition state) {
                    var task = res.storyFacts().tasks().get(state.taskId());
                    return new Result("TASK_STATE", state.taskId(), task.view(flags).state() + " need=" + state.expected());
                }
                if (c instanceof FlagCondition flag) {
                    return new Result("FLAG", flag.flagId(), "actual=" + r.progress().flag(flag.flagId())
                        + " need=" + flag.expected());
                }
                return new Result("CONDITION", Integer.toString(index), c.toString());
            }
        }
        var target = r.movement().positions().get(actor.actorId());
        if (target == null) {
            return new Result("REPLAY", "ABSENT", actor.actorId());
        }
        var access = StoryDiagnosis.access(game, Set.of());
        var sides = access.quietSides(target);
        if (sides.isEmpty()) {
            return separated(game, target, access);
        }
        var winners = new TreeSet<String>();
        for (var side : sides) {
            var fact = new TriggerFact.Interaction(r.mapLoadId(), "player", side, target, actor.actorId());
            var eligible = StoryPreview.atOrigin(r, fact, res);
            if (!eligible.isEmpty()) {
                winners.add(eligible.getFirst().id());
            }
        }
        if (!winners.contains(event.id())) {
            return winners.size() == 1 ? new Result("SHADOWED", winners.first(), actor.actorId())
                : new Result("REPLAY", "BRANCH", winners.toString());
        }
        return transaction(game, event);
    }

    private static Result separated(GameSession game, TilePosition target, StoryAccess access) {
        var r = game.runtime();
        var status = access.approach(Set.of(target));
        if (status == StoryAccess.Result.SEPARATED) {
            // Hold actors, reservations, flags and ENTER areas fixed. Vary only one collision group.
            var candidates = r.map().obstacleGroups().stream().filter(g -> g.blocked(r.progress()::flag))
                .filter(g -> !StoryDiagnosis.access(game, Set.copyOf(g.tiles())).quietSides(target).isEmpty())
                .toList();
            if (candidates.size() == 1) {
                var group = candidates.getFirst();
                return new Result("OBSTACLE", group.id(), group.flag() + "=" + r.progress().flag(group.flag())
                    + " blockedWhen=" + group.blockedWhen() + " projected=CLEAR");
            }
        }
        return new Result("REPLAY", status.name(), "No unique obstacle diagnosis");
    }

    private static Result transaction(GameSession game, EventDefinition event) {
        if (event.actions().getLast() instanceof ResourceTransaction tx) {
            if (tx.transition() != null) {
                for (var guard : new TreeMap<>(tx.transition().expected()).entrySet()) {
                    if (game.runtime().progress().flag(guard.getKey()) != guard.getValue()) {
                        return new Result("GUARD", guard.getKey(), "need=" + guard.getValue());
                    }
                }
            }
            var failure = TransactionPreview.rejection(game, tx);
            if (failure.isPresent()) {
                var rejected = failure.get();
                var operands = StoryIndex.describe(game.runtime().map().id(), event).resourceOperands();
                var operand = operands.get(rejected.operation() - 1);
                String facts = switch (operand.action()) {
                    case MoneyChange money -> "silver=" + game.silver();
                    case ItemChange item -> "bag=" + game.bag().count(item.itemId()) + " owned=" + game.owned(item.itemId());
                    case LearnSkill skill -> "active=" + game.isActiveIdentity(skill.target());
                    default -> throw new IllegalStateException("Unexpected transaction operand");
                };
                return new Result(rejected.reason(), operand.path(), operand.description() + " " + facts);
            }
        }
        return new Result("CLEAR", "-", "SNAPSHOT_ONLY");
    }
}
