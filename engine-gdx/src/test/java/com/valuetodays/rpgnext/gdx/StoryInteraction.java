package com.valuetodays.rpgnext.gdx;

import com.valuetodays.rpgnext.core.content.GameSession;
import com.valuetodays.rpgnext.core.event.EventDefinition;
import com.valuetodays.rpgnext.core.event.EventMatcher;
import com.valuetodays.rpgnext.core.event.EventScheduler.Outcome;
import com.valuetodays.rpgnext.core.event.EventScheduler.State;
import com.valuetodays.rpgnext.core.event.EventScheduler.Trace;
import com.valuetodays.rpgnext.core.event.StoryPreview;
import com.valuetodays.rpgnext.core.event.TriggerFact;
import com.valuetodays.rpgnext.gdx.ChapterOnePlaythroughTest.Playthrough;
import java.util.ArrayList;
import java.util.List;

/** Separate the current snapshot from executions admitted by one real interaction. */
final class StoryInteraction {
    record Front(TriggerFact.Interaction fact, String branch, String candidates, String eligible) {}

    private StoryInteraction() {}

    private static String ids(List<EventDefinition> events) {
        return events.isEmpty() ? "-" : String.join(",", events.stream().map(EventDefinition::id).toList());
    }

    static Front inspect(Playthrough p) {
        if (p.game.mode() != GameSession.Mode.EXPLORING || !p.game.canSave()) {
            throw new IllegalStateException("Expected stable exploration");
        }
        var r = p.game.runtime();
        var target = Playthrough.front(p.player(), r.facing("player"));
        if (!r.map().collision().grid().contains(target.x(), target.y())) {
            throw new IllegalArgumentException("Outside map: " + target);
        }
        var fact = new TriggerFact.Interaction(r.mapLoadId(), "player", p.player(), target,
            r.movement().occupantAt(target));
        var candidates = EventMatcher.candidates(r.map(), fact);
        String branch = candidates.isEmpty() ? "NONE" :
            StoryPreview.actorBranches(candidates, fact).isEmpty() ? "REGION" : "ACTOR";
        return new Front(fact, branch, ids(candidates), ids(StoryPreview.eligible(r, fact, p.game.conditionResources())));
    }

    /** One actor interaction, one published continuation, no inference from a map name alone. */
    static void sceneTalk(Playthrough p, String actor, String source, String map, String target, String result) {
        State expected = State.valueOf(result);
        if (expected != State.COMPLETED && expected != State.FAILED) {
            throw new IllegalArgumentException("Expected COMPLETED or FAILED");
        }
        p.approachActor(actor);
        var fact = inspect(p).fact();
        var r = p.game.runtime();
        if (!actor.equals(fact.targetActorId())) {
            throw new IllegalStateException("Expected actor " + actor);
        }
        long last = r.history().stream().mapToLong(Trace::executionId).max().orElse(0);
        p.interact();
        // An immediate transfer can have already replaced the source before interact returns.
        var admission = (r.mapLoadId() == fact.mapLoadId() ? r.history() : r.previousHistory()).stream()
            .filter(t -> t.state() == State.PENDING && t.executionId() > last && t.fact().equals(fact)
                && t.eventId().equals(source)).findFirst()
            .orElseThrow(() -> new IllegalStateException("Missing actor admission " + source));
        p.drain();
        if (p.game.runtime() != r || r.mapLoadId() == fact.mapLoadId() || !map.equals(p.map())
            || p.game.mode() != GameSession.Mode.EXPLORING || !p.game.canSave()) {
            throw new IllegalStateException("Expected stable arrival on a new load of " + map);
        }
        var previous = r.previousHistory().stream().filter(t -> t.executionId() == admission.executionId()
            && t.fact().equals(fact) && t.eventId().equals(source)).toList();
        if (previous.stream().noneMatch(t -> t.state() == State.COMPLETED)
            || previous.stream().noneMatch(t -> "TRANSFER_MAP".equals(t.actionType())
                && t.outcome() == Outcome.SUCCESS)) {
            throw new IllegalStateException("Missing completed transfer " + source);
        }
        var continuation = new TriggerFact.Continuation(r.mapLoadId(), target);
        var queue = r.history().stream()
            .filter(t -> t.state() == State.PENDING && t.fact().equals(continuation) && t.eventId().equals(target))
            .findFirst().orElseThrow(() -> new IllegalStateException("Missing continuation " + target));
        if (r.history().stream().noneMatch(t -> t.executionId() == queue.executionId()
            && t.fact().equals(continuation) && t.eventId().equals(target) && t.state() == expected)) {
            throw new IllegalStateException("Missing " + expected + " for " + target);
        }
    }

    static String dispatch(Playthrough p) {
        var fact = inspect(p).fact();
        var r = p.game.runtime();
        var before = r.history();
        p.interact();
        var history = r.history();
        // A stable boundary has no pending work. Never reuse an older execution of the same event.
        int start = 0;
        if (!before.isEmpty()) {
            start = history.lastIndexOf(before.getLast()) + 1;
            if (start == 0) {
                throw new IllegalStateException("Interaction trace truncated at admission");
            }
        } else if (!history.isEmpty() && (history.getFirst().executionId() != 1
            || history.getFirst().state() != State.PENDING)) {
            throw new IllegalStateException("Missing first admission");
        }
        var admitted = history.subList(start, history.size()).stream()
            .filter(t -> t.state() == State.PENDING && t.fact() instanceof TriggerFact.Interaction).toList();
        p.drain();
        if (p.game.mode() != GameSession.Mode.EXPLORING || p.game.runtime() != r
            || r.mapLoadId() != fact.mapLoadId() || !p.game.canSave()) {
            throw new IllegalStateException("Expected interaction to settle on the same map load");
        }
        var result = new ArrayList<String>();
        var traces = r.history();
        for (var entry : admitted) {
            var interaction = (TriggerFact.Interaction) entry.fact();
            if (!interaction.origin().equals(fact.origin()) || !interaction.target().equals(fact.target())
                || !interaction.actorId().equals(fact.actorId())) {
                throw new IllegalStateException("Unexpected interaction " + interaction);
            }
            Trace end = traces.stream().filter(t -> t.executionId() == entry.executionId())
                .filter(t -> t.state() == State.COMPLETED || t.state() == State.CANCELLED || t.state() == State.FAILED)
                .findFirst().orElseThrow(() -> new IllegalStateException("Missing terminal trace for " + entry.eventId()));
            result.add(end.eventId() + ":" + end.state());
        }
        return result.isEmpty() ? "-" : String.join(",", result);
    }
}
