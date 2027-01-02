package com.valuetodays.rpgnext.gdx;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.utils.Align;
import java.nio.file.Path;
import java.util.TreeMap;
import java.util.TreeSet;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static com.valuetodays.rpgnext.core.event.EventDefinition.*;
import static org.junit.jupiter.api.Assertions.*;

/** Boundaries in logical units. Synthetic advances make the CPU probe independent of installed fonts. */
class TextFitAuditTest {
    private static final class Audit implements AutoCloseable {
        final BitmapFont font;
        final int advance;
        final TreeMap<String, Integer> counts = new TreeMap<>();
        final TreeSet<String> risks = new TreeSet<>();

        Audit(int advance) {
            this.advance = advance;
            var data = new BitmapFont.BitmapFontData();
            data.lineHeight = 26;
            data.capHeight = 20;
            data.down = -26;
            data.spaceXadvance = 10;
            font = new BitmapFont(data, new TextureRegion(), false);
        }

        GlyphLayout measure(String value, int width, boolean rich) {
            var data = font.getData();
            data.markupEnabled = rich;
            String text = rich ? UiRichText.dialogue(value).markup() : value;
            for (char ch : text.toCharArray()) {
                if (data.getGlyph(ch) == null) {
                    var glyph = new BitmapFont.Glyph();
                    glyph.id = ch;
                    glyph.width = ch < 128 ? 12 : advance;
                    glyph.xadvance = glyph.width;
                    glyph.height = 20;
                    data.setGlyph(ch, glyph);
                }
            }
            return new GlyphLayout(font, text, Color.WHITE, width, Align.left, true);
        }

        void check(String area, String id, String text, int width, int height) {
            counts.merge(area, 1, Integer::sum);
            var result = measure(text, width, area.equals("say"));
            if (result.height > height || result.width > width) {
                risks.add(area + "/" + id + " actual=" + result.width + "x" + result.height
                    + " budget=" + width + "x" + height);
            }
        }

        void scan(StoryContentBundle bundle) {
            for (var node : StoryIndex.from(bundle).nodes().values()) {
                for (var step : node.steps()) {
                    String id = node.key() + "#" + step.path();
                    switch (step.action()) {
                        case Say say -> {
                            check("speaker", id, say.speaker(), 872, 28);
                            check("say", id, say.text(), 872, 124);
                        }
                        case ShowProp prop -> {
                            counts.merge("prop", 1, Integer::sum);
                            float natural = Math.max(measure(prop.title(), 16000, false).width,
                                measure(prop.text(), 16000, false).width);
                            for (int pass = 0; pass <= 2; pass++) {
                                int w = (int) PropPanelLayout.textWidth(natural, pass);
                                var panel = PropPanelLayout.measure(w,
                                    Math.max(26, measure(prop.title(), w, false).height),
                                    Math.max(26, measure(prop.text(), w, false).height));
                                if (panel.height() <= 360) {
                                    break;
                                }
                                if (pass == 2) {
                                    risks.add("prop/" + id + " requires scaling");
                                }
                            }
                        }
                        case DialogueChoice choice -> {
                            check("prompt", id, choice.prompt(), 872, 28);
                            for (var option : choice.options()) {
                                check("option", id + "/" + option.id(), " > " + option.label(), 872, 28);
                                if (option.reason() != null) {
                                    check("reason", id + "/" + option.id(), option.reason(), 844, 28);
                                }
                            }
                        }
                        case ConfirmChoice choice -> check("prompt", id, choice.prompt(), 872, 28);
                        default -> { }
                    }
                }
            }
            for (var task : bundle.chapter().journal().tasks()) {
                int index = 0;
                for (var step : task.steps()) {
                    check("task", task.name() + "/" + (++index), "支线：" + step.objective(), 872, 28);
                }
            }
            var pack = bundle.base();
            pack.inventory().items().forEach((id, item) -> check("inventory", id, item.name() + " x99", 370, 28));
            pack.inventory().shops().forEach((shopId, shop) -> shop.prices().forEach((id, price) ->
                check("shop", shopId + "/" + id, "购买 " + pack.inventory().item(id).name()
                    + " " + price.buy() + " 两", 370, 28)));
            pack.battle().encounters().forEach((id, battle) -> battle.enemies().forEach(enemy ->
                check("battle", id, enemy.definition().name(), 210, 28)));
            pack.battle().heroGrowth().levels().forEach(level -> level.learn().forEach(skill ->
                check("skill", skill.name(), skill.name(), 210, 28)));
            pack.battle().companions().forEach(member -> member.growth().levels().forEach(level ->
                level.learn().forEach(skill -> check("skill", skill.name(), skill.name(), 210, 28))));
        }

        public void close() {
            font.dispose();
        }
    }

    @Test void bundledAndTrialTextBudgets(@TempDir Path root) throws Exception {
        for (var bundle : java.util.List.of(StoryContentBundle.load((Path) null), IntegratedPlaytestTest.assembled(root))) {
            for (int width : new int[]{22, 26}) {
                try (var audit = new Audit(width)) {
                    audit.scan(bundle);
                    assertTrue(audit.counts.get("say") > 100);
                    assertTrue(audit.counts.get("prop") > 0);
                    System.out.printf("F38 %s advance=%d fields=%s risks=%d%n", bundle.manifest().revision(),
                        width, audit.counts, audit.risks.size());
                    audit.risks.forEach(risk -> System.out.println("F38_REVIEW " + risk));
                }
            }
        }
    }

    @Test void detectOverflowWhileIgnoringMarkup() {
        try (var audit = new Audit(22)) {
            assertEquals(audit.measure("重要", 100, false).width, audit.measure("<y>重要</y>", 100, true).width);
            audit.check("option", "long", "选".repeat(100), 872, 28);
            audit.check("reason", "locked", "缺少道具".repeat(20), 844, 28);
            audit.check("equipment", "preview", "最大内力 99999999 → 100000000 (+1)", 180, 28);
            audit.check("battle", "damage", "-9999999999", 72, 28);
            audit.check("say", "line", "甲\n乙\n丙\n丁\n戊\n己", 872, 124);
            assertEquals(5, audit.risks.size());
        }
    }
}
