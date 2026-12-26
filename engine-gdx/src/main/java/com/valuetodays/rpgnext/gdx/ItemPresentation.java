package com.valuetodays.rpgnext.gdx;

import com.valuetodays.rpgnext.core.character.Attributes;
import com.valuetodays.rpgnext.core.character.CharacterState;
import com.valuetodays.rpgnext.core.content.GameSession;
import com.valuetodays.rpgnext.core.item.ItemDefinition;
import com.valuetodays.rpgnext.core.item.ItemDefinition.*;
import java.util.ArrayList;
import java.util.List;
import static com.valuetodays.rpgnext.gdx.UiRichText.*;

/** Read-only item descriptions and previews, derived from the actual rules and data. */
final class ItemPresentation {
    private ItemPresentation() {}

    record Row(String itemId, int quantity) {}

    /** Backpack only; equipped objects are deliberately excluded. */
    static List<Row> rows(GameSession session) {
        return session.bag().counts().entrySet().stream().sorted(java.util.Map.Entry.comparingByKey())
            .map(e -> new Row(e.getKey(), e.getValue())).toList();
    }

    static List<GameSession.ItemOption> actions(GameSession session, Row row) {
        if (!(session.content().inventory().item(row.itemId()) instanceof Medicine)) {
            return List.of();
        }
        return session.itemOptions().stream().filter(option -> option.itemId().equals(row.itemId())
            && !option.unequip()).toList();
    }

    /** Candidates for one character and one slot, including the explicit remove action. */
    static List<GameSession.ItemOption> equipmentActions(GameSession session, String actorId, Slot slot) {
        if (!session.canManageEquipment()) {
            return List.of();
        }
        return session.itemOptions().stream().filter(option -> option.actorId().equals(actorId)
            && session.content().inventory().item(option.itemId()) instanceof Equipment gear
            && gear.slot() == slot).toList();
    }

    static String slot(Slot slot) {
        return switch (slot) {
            case WEAPON -> "武器";
            case ARMOR -> "防具";
            case SHOES -> "鞋履";
            case ACCESSORY -> "饰品";
        };
    }

    private static String knownWearers(GameSession session, Equipment gear) {
        if (gear.allowedCharacters().isEmpty()) {
            return "全员";
        }
        var battle = session.content().battle();
        var names = new ArrayList<String>();
        var hero = battle.heroGrowth();
        if (gear.allows(hero.id())) {
            names.add(hero.name());
        }
        for (var companion : battle.companions()) {
            var growth = companion.growth();
            if (gear.allows(growth.id()) && session.characterByIdentity(growth.id()).isPresent()) {
                names.add(growth.name());
            }
        }
        return names.isEmpty() ? "暂无已知人选" : String.join(" / ", names);
    }

    static List<String> details(GameSession session, ItemDefinition item) {
        var lines = new ArrayList<String>();
        switch (item) {
            case Equipment gear -> {
                lines.add("装备部位：" + slot(gear.slot()));
                lines.add("最大生命 +" + gear.bonus().hp() + "  最大内力 +" + gear.bonus().mp());
                lines.add("攻击 +" + gear.bonus().attack() + "  防御 +" + gear.bonus().defense() + "  速度 +" + gear.bonus().speed());
                lines.add("适用人物：" + knownWearers(session, gear));
            }
            case Medicine medicine -> {
                lines.add("类型：药品");
                if (medicine.hp() > 0 || medicine.mp() > 0) {
                    lines.add("恢复生命 " + medicine.hp() + "  内力 " + medicine.mp());
                }
                if (medicine.curePoison()) {
                    lines.add("解除中毒");
                }
                Attributes a = medicine.permanent();
                if (!a.equals(Attributes.ZERO)) {
                    lines.add("永久最大生命 +" + a.hp() + "  最大内力 +" + a.mp());
                    lines.add("永久攻击 +" + a.attack() + "  防御 +" + a.defense() + "  速度 +" + a.speed());
                    lines.add("仅可在地图使用");
                } else {
                    lines.add("地图与战斗均可使用");
                }
                lines.add("不能复活倒下人物");
            }
            case Goods goods -> lines.add(goods.quest() ? "任务物品，不可出售" : "普通物品");
        }
        return List.copyOf(lines);
    }

    /** Shared category accent in shop, bag and character detail panels. */
    static Tone categoryTone(ItemDefinition item) {
        return switch (item) {
            case Medicine ignored -> Tone.MEDICINE;
            case Goods goods -> goods.quest() ? Tone.QUEST : Tone.GOODS;
            case Equipment gear -> switch (gear.slot()) {
                case WEAPON -> Tone.WEAPON;
                case ARMOR -> Tone.ARMOR;
                case SHOES -> Tone.SHOES;
                case ACCESSORY -> Tone.ACCESSORY;
            };
        };
    }

    static List<UiRichText> styledDetails(GameSession session, ItemDefinition item) {
        var lines = details(session, item);
        var result = new ArrayList<UiRichText>();
        String label = switch (item) {
            case Equipment gear -> slot(gear.slot());
            case Medicine ignored -> "药品";
            case Goods goods -> goods.quest() ? "任务物品" : "普通物品";
        };
        String prefix = switch (item) {
            case Equipment ignored -> "装备部位：";
            case Medicine ignored -> "类型：";
            case Goods ignored -> "";
        };
        String suffix = item instanceof Goods goods && goods.quest() ? "，不可出售" : "";
        result.add(line(plain(prefix), new Span(label, categoryTone(item)), plain(suffix)));
        for (String other : lines.subList(1, lines.size())) {
            result.add(line(plain(other)));
        }
        return List.copyOf(result);
    }

    /** Equipment selection adds an explicit effects label without altering the shared detail text. */
    static List<UiRichText> equipmentSelectionDetails(GameSession session, Equipment gear) {
        var shared = styledDetails(session, gear);
        var rows = new ArrayList<UiRichText>();
        rows.add(shared.getFirst());
        rows.add(line(new Span("效果", Tone.YELLOW)));
        rows.addAll(shared.subList(1, shared.size()));
        return List.copyOf(rows);
    }

    static String shopQuantity(long price, int count) {
        return "价格 " + price + " 银两  持有 " + count;
    }

    static List<String> equipmentPreview(CharacterState member, Equipment gear, boolean unequip) {
        return styledEquipmentPreview(member, gear, unequip).stream().map(UiRichText::plainText).toList();
    }

    static List<UiRichText> styledEquipmentPreview(CharacterState member, Equipment gear, boolean unequip) {
        var old = member.equipment().get(gear.slot());
        var next = unequip ? member.unequip(gear.slot()) : member.equip(gear);
        var before = member.battleEntry().definition();
        var after = next.battleEntry().definition();
        return List.of(line(plain("当前：" + (old == null ? "未装备" : old.name()) + "  更换：" + (unequip ? "未装备" : gear.name()))),
            line(change("最大生命", before.maxHp(), after.maxHp()), delta(before.maxHp(), after.maxHp()),
                change("  内力", before.maxMp(), after.maxMp()), delta(before.maxMp(), after.maxMp())),
            line(change("攻击", before.attack(), after.attack()), delta(before.attack(), after.attack()),
                change("  防御", before.defense(), after.defense()), delta(before.defense(), after.defense())),
            line(change("速度", before.speed(), after.speed()), delta(before.speed(), after.speed())));
    }

    private static Span change(String label, int before, int after) {
        return plain(label + " " + before + " → " + after + " ");
    }

    private static Span delta(int before, int after) {
        int delta = after - before;
        return new Span("(" + (delta > 0 ? "+" : "") + delta + ")",
            delta > 0 ? Tone.POSITIVE : delta < 0 ? Tone.NEGATIVE : Tone.ZERO);
    }
}
