package com.valuetodays.rpgnext.core.content;

import com.valuetodays.rpgnext.core.event.EventDefinition.DialogueChoice;
import com.valuetodays.rpgnext.core.event.EventDefinition.SetFlag;
import com.valuetodays.rpgnext.core.event.EventDefinition.Say;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import java.util.List;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class DialogueChoiceContentTest {
    @Test void externalChoiceParsesThroughRealLoaderAndRejectsMalformedOptions() throws Exception {
        String source;
        try (var input = ContentLoader.class.getResourceAsStream("/content/prologue.properties")) {
            assertNotNull(input);
            source = new String(input.readAllBytes(), StandardCharsets.UTF_8);
        }
        String prefix = "map.village.event.briefing.";
        int start = source.indexOf(prefix + "lock=");
        int end = source.indexOf("map.village.event.gate_closed.triggers=", start);
        assertTrue(start >= 0 && end > start);
        String base = prefix + "action.1.";
        String replacement = prefix + "lock=ALL\n" + prefix + "actions=1\n"
            + base + "type=CHOICE\n" + base + "prompt=你要找什么？\n" + base + "count=2\n"
            + base + "option.1.id=first\n" + base + "option.1.label=线索\n"
            + base + "option.1.actions=2\n"
            + base + "option.1.action.1.type=SAY\n"
            + base + "option.1.action.1.speaker=老人\n"
            + base + "option.1.action.1.text=请仔细听。\n"
            + base + "option.1.action.2.type=SET_FLAG\n"
            + base + "option.1.action.2.flag=briefed\n"
            + base + "option.1.action.2.value=true\n"
            + base + "option.2.id=second\n" + base + "option.2.label=再想想\n"
            + base + "option.2.actions=1\n"
            + base + "option.2.action.1.type=SAY\n"
            + base + "option.2.action.1.speaker=老人\n"
            + base + "option.2.action.1.text=好。\n";
        String candidate = source.substring(0, start) + replacement + source.substring(end);
        var catalog = ContentLoader.load(new StringReader(candidate)).catalog();
        var event = catalog.map("village").events().stream()
            .filter(e -> e.id().equals("briefing")).findFirst().orElseThrow();
        var choice = assertInstanceOf(DialogueChoice.class, event.actions().getFirst());
        assertEquals(List.of("first", "second"), choice.options().stream().map(o -> o.id()).toList());
        assertEquals("请仔细听。", assertInstanceOf(Say.class, choice.options().getFirst().actions().getFirst()).text());
        assertEquals(new SetFlag("briefed", true), choice.options().getFirst().actions().getLast());
        String conditional = candidate + "\n" + base + "option.1.when=FLAG_TRUE:briefed\n"
            + base + "option.1.unavailable=DISABLE\n" + base + "option.1.reason=需要先完成交谈\n"
            + base + "default=first\n";
        var changed = ContentLoader.load(new StringReader(conditional)).catalog().map("village").events().stream()
            .filter(e -> e.id().equals("briefing")).findFirst().orElseThrow();
        var gated = assertInstanceOf(DialogueChoice.class, changed.actions().getFirst());
        assertEquals("first", gated.defaultId());
        assertEquals("需要先完成交谈", gated.options().getFirst().reason());
        assertNotNull(gated.options().getFirst().when());
        for (String invalid : List.of(
            conditional.replace("FLAG_TRUE:briefed", "FLAG_TRUE:briefed OR FLAG_TRUE:missing"),
            conditional.replace("FLAG_TRUE:briefed", "REGION:missing"),
            conditional.replace("FLAG_TRUE:briefed", "PARTY_HAS:char_zzz"),
            conditional.replace("FLAG_TRUE:briefed", "ifvar nonexistent > 0"),
            conditional.replace("default=first", "default=missing"),
            conditional.replace("option.1.reason=需要先完成交谈", "option.1.reason="),
            conditional + base + "option.2.when=FLAG_TRUE:briefed\n",
            candidate + "\n" + base + "option.1.unavailable=HIDE\n",
            candidate.replace(base + "count=2", base + "count=5"),
            candidate.replace("option.2.id=second", "option.2.id=first"),
            candidate.replace("option.2.actions=1", "option.2.actions=0"),
            candidate.replace("option.2.action.1.type=SAY", "option.2.action.1.type=CHOICE"),
            candidate.replace("option.2.action.1.type=SAY", "option.2.action.1.type=TRANSFER"),
            candidate + "\n" + base + "option.3.id=extra\n")) {
            assertThrows(IllegalArgumentException.class, () -> ContentLoader.load(new StringReader(invalid)));
        }
    }
}
