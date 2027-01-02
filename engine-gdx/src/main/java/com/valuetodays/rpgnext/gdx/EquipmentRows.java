package com.valuetodays.rpgnext.gdx;

import com.valuetodays.rpgnext.core.content.GameSession;
import com.valuetodays.rpgnext.core.item.ItemDefinition.Equipment;
import com.valuetodays.rpgnext.core.item.ItemDefinition.Slot;
import java.util.ArrayList;
import java.util.List;

/** The measured panel and the painter share exactly the same text rectangles. */
final class EquipmentRows {
    enum Mark {
        WEAPON("ffc18a", 3, 7, 14, 92, 56, 52, 64),
        ARMOR("8ec7ff", 54, 119, 127, 93, 28, 62, 54),
        SHOES("c4adff", 60, 36, 36, 38, 35, 63, 62),
        ACCESSORY("f4aad4", 34, 20, 8, 28, 42, 28, 8),
        LIFE("f48d89", 54, 127, 127, 62, 28, 8, 0),
        ENERGY("73cdeb", 8, 8, 28, 62, 62, 46, 28),
        ATTACK("ffbb79", 3, 7, 14, 92, 56, 36, 66),
        DEFENSE("8fbaff", 28, 127, 73, 73, 42, 28, 8),
        SPEED("85dab4", 0, 36, 18, 9, 18, 36, 0);

        final String color;
        final int[] pixels;

        Mark(String color, int... pixels) {
            this.color = color;
            this.pixels = pixels;
        }
    }

    static Mark slotMark(Slot slot) {
        return switch (slot) {
            case WEAPON -> Mark.WEAPON;
            case ARMOR -> Mark.ARMOR;
            case SHOES -> Mark.SHOES;
            case ACCESSORY -> Mark.ACCESSORY;
        };
    }

    record Cell(Mark mark, UiRichText text, String prefix) {
        Cell(Mark mark, UiRichText text) {
            this(mark, text, "");
        }
    }
    record Row(List<Cell> cells) {
        Row(Cell... cells) {
            this(List.of(cells));
        }
        float stride() {
            return 450f / cells.size();
        }
        float inset(int index, float scale) {
            return cells.get(index).mark() == null ? 0 : 24 * scale;
        }
        float width(int index, float scale) {
            return stride() - inset(index, scale) - (index + 1 < cells.size() ? 5 : 0);
        }
    }

    static Row plain(UiRichText text) {
        return new Row(new Cell(null, text));
    }

    private static Cell stat(Mark mark, String name, int value) {
        return new Cell(mark, UiRichText.line(UiRichText.plain(name + " " + (value >= 0 ? "+" : "") + value)));
    }

    static List<Row> details(GameSession session, Equipment gear, boolean selection) {
        var text = ItemPresentation.styledDetails(session, gear);
        var bonus = gear.bonus();
        var rows = new ArrayList<Row>();
        var header = text.getFirst().spans();
        rows.add(new Row(new Cell(slotMark(gear.slot()), UiRichText.line(header.get(1)), header.getFirst().text())));
        if (selection) {
            rows.add(plain(UiRichText.line(new UiRichText.Span("效果", UiRichText.Tone.YELLOW))));
        }
        rows.add(new Row(stat(Mark.LIFE, "最大生命", bonus.hp()), stat(Mark.ENERGY, "最大内力", bonus.mp())));
        rows.add(new Row(stat(Mark.ATTACK, "攻击", bonus.attack()), stat(Mark.DEFENSE, "防御", bonus.defense()),
            stat(Mark.SPEED, "速度", bonus.speed())));
        rows.add(plain(text.getLast()));
        return List.copyOf(rows);
    }

    private static Cell delta(Mark mark, UiRichText line, int offset) {
        var name = line.spans().get(offset);
        return new Cell(mark, UiRichText.line(UiRichText.plain(name.text().stripLeading()), line.spans().get(offset + 1)));
    }

    static List<Row> preview(List<UiRichText> lines) {
        return List.of(plain(lines.getFirst()),
            new Row(delta(Mark.LIFE, lines.get(1), 0), delta(Mark.ENERGY, lines.get(1), 2)),
            new Row(delta(Mark.ATTACK, lines.get(2), 0), delta(Mark.DEFENSE, lines.get(2), 2)),
            new Row(delta(Mark.SPEED, lines.get(3), 0)));
    }
}
