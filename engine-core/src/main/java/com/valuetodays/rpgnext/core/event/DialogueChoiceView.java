package com.valuetodays.rpgnext.core.event;

import java.util.List;
import java.util.Map;

import com.valuetodays.rpgnext.core.event.ConditionExpression.Truth;
import static com.valuetodays.rpgnext.core.event.EventDefinition.*;

/** Immutable read-only player projection; never indexes the authored list by a visible row. */
public record DialogueChoiceView(String prompt, List<Option> options, String selectedId) {
    public record Option(String id, String label, Truth availability, String reason) {
        public boolean enabled() {
            return availability == Truth.TRUE;
        }
    }

    public DialogueChoiceView {
        options = List.copyOf(options);
    }

    public static DialogueChoiceView project(DialogueChoice choice, String preferredId,
                                             Map<String, Boolean> flags, EventMatcher.Resources resources) {
        var visible = new java.util.ArrayList<Option>();
        for (var option : choice.options()) {
            Truth truth = option.when() == null ? Truth.TRUE
                : EventMatcher.evaluate(option.when(), null, null, flags, resources);
            if (truth == Truth.TRUE || option.unavailable() == ChoiceUnavailable.DISABLE) {
                visible.add(new Option(option.id(), option.label(), truth,
                    truth == Truth.TRUE ? null : option.reason()));
            }
        }
        var enabled = visible.stream().filter(Option::enabled).map(Option::id).toList();
        String selected = preferredId != null && enabled.contains(preferredId) ? preferredId : null;
        if (selected == null && choice.defaultId() != null && enabled.contains(choice.defaultId())) {
            selected = choice.defaultId();
        }
        if (selected == null && !enabled.isEmpty()) {
            selected = enabled.getFirst();
        }
        return new DialogueChoiceView(choice.prompt(), visible, selected);
    }

    public List<String> enabledIds() {
        return options.stream().filter(Option::enabled).map(Option::id).toList();
    }
}
