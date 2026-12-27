package com.valuetodays.rpgnext.core.event;

import java.util.List;

/** Test class path bridge to the same package-private rules as the scheduler. */
public final class StoryPreview {
    private StoryPreview() {}

    public static boolean available(RuntimeCoordinator runtime, EventDefinition event) {
        return EventMatcher.repeatable(runtime.map(), event, runtime.progress(), runtime.completedPerLoad());
    }

    public static List<EventDefinition> actorBranches(List<EventDefinition> candidates, TriggerFact.Interaction fact) {
        return EventMatcher.actorBranches(candidates, fact);
    }

    public static List<EventDefinition> eligible(RuntimeCoordinator r, TriggerFact.Interaction fact,
                                                 EventMatcher.Resources resources) {
        return EventMatcher.previewInteraction(r.map(), fact, r.movement().positions(), r.progress().flags(),
            resources, e -> available(r, e));
    }
}
