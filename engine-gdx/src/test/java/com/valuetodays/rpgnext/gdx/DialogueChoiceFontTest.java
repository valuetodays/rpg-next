package com.valuetodays.rpgnext.gdx;

import com.valuetodays.rpgnext.core.event.EventDefinition.DialogueChoice;
import com.valuetodays.rpgnext.core.event.EventDefinition.DialogueOption;
import com.valuetodays.rpgnext.core.event.EventDefinition.Say;
import java.util.LinkedHashSet;
import java.util.List;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class DialogueChoiceFontTest {
    @Test void includesEveryOptionAndBranchDialogueGlyphWithoutRendering() {
        var chars = new LinkedHashSet<Character>();
        StoryFont.addAction(chars, new DialogueChoice("猜谜", List.of(
            new DialogueOption("first", "玉坠", List.of(new Say("甲", "碧玺")),
                new com.valuetodays.rpgnext.core.event.EventDefinition.When("key", "FLAG_TRUE:f",
                    new com.valuetodays.rpgnext.core.event.ConditionExpression.Atom(
                        new com.valuetodays.rpgnext.core.event.EventDefinition.FlagCondition("f", true), 1)),
                com.valuetodays.rpgnext.core.event.EventDefinition.ChoiceUnavailable.DISABLE, "需钥匙"),
            new DialogueOption("second", "竹笛", List.of(new Say("乙", "箫声"))))));
        for (char glyph : "猜谜玉坠甲碧玺竹笛乙箫声需钥匙".toCharArray()) {
            assertTrue(chars.contains(glyph), "Missing glyph: " + glyph);
        }
    }
}
