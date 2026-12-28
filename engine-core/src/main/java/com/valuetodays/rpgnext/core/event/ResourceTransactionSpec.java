package com.valuetodays.rpgnext.core.event;

import com.valuetodays.rpgnext.core.event.EventDefinition.CommitFlags;
import com.valuetodays.rpgnext.core.event.EventDefinition.ItemChange;
import com.valuetodays.rpgnext.core.event.EventDefinition.LearnSkill;
import com.valuetodays.rpgnext.core.event.EventDefinition.MoneyChange;
import com.valuetodays.rpgnext.core.event.EventDefinition.ResourceChange;
import java.util.HashSet;
import java.util.List;

/** Bounded transaction operands; not itself an executable event action. */
public record ResourceTransactionSpec(List<ResourceChange> operations, CommitFlags transition) {
    public static final int MAX_OPERATIONS = 16;

    private record SkillKey(String target, String skillId) {}

    public ResourceTransactionSpec {
        operations = List.copyOf(operations);
        if (operations.isEmpty() || operations.size() > MAX_OPERATIONS
            || operations.size() == 1 && transition == null) {
            throw new IllegalArgumentException("Resource transaction requires 2..16 operations, or one with a guarded transition");
        }
        boolean moneySeen = false;
        var items = new HashSet<String>();
        var skills = new HashSet<SkillKey>();
        for (var operation : operations) {
            if (operation.transition() != null) {
                throw new IllegalArgumentException("Only the outer resource transaction may have a guarded transition");
            }
            if (operation instanceof MoneyChange) {
                if (moneySeen) {
                    throw new IllegalArgumentException("Duplicate money operation");
                }
                moneySeen = true;
            } else if (operation instanceof ItemChange item) {
                if (!items.add(item.itemId())) {
                    throw new IllegalArgumentException("Duplicate item operation: " + item.itemId());
                }
            } else if (operation instanceof LearnSkill learn) {
                if (!skills.add(new SkillKey(learn.target(), learn.skillId()))) {
                    throw new IllegalArgumentException("Duplicate skill operation: " + learn.target() + ":" + learn.skillId());
                }
            } else {
                throw new IllegalArgumentException("Unsupported resource transaction operation");
            }
        }
    }
}
