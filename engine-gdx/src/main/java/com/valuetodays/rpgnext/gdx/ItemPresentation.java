package com.valuetodays.rpgnext.gdx;

import com.valuetodays.rpgnext.core.character.Attributes;
import com.valuetodays.rpgnext.core.character.CharacterState;
import com.valuetodays.rpgnext.core.content.GameSession;
import com.valuetodays.rpgnext.core.content.ContentPack;
import com.valuetodays.rpgnext.core.item.ItemDefinition;
import com.valuetodays.rpgnext.core.item.ItemDefinition.*;
import java.util.ArrayList;
import java.util.List;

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

    static List<String> details(ContentPack content, ItemDefinition item) {
        var lines = new ArrayList<String>();
        switch (item) {
            case Equipment gear -> {
                lines.add("装备部位：" + slot(gear.slot()));
                lines.add("最大生命 +" + gear.bonus().hp() + "  最大内力 +" + gear.bonus().mp());
                lines.add("攻击 +" + gear.bonus().attack() + "  防御 +" + gear.bonus().defense() + "  速度 +" + gear.bonus().speed());
                var names = new ArrayList<String>();
                var hero = content.battle().heroGrowth();
                if (gear.allows(hero.id())) {
                    names.add(hero.name());
                }
                for (var companion : content.battle().companions()) {
                    if (gear.allows(companion.growth().id())) {
                        names.add(companion.growth().name());
                    }
                }
                lines.add("适用人物：" + String.join(" / ", names));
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

    static List<String> equipmentPreview(CharacterState member, Equipment gear, boolean unequip) {
        var old = member.equipment().get(gear.slot());
        var next = unequip ? member.unequip(gear.slot()) : member.equip(gear);
        var before = member.battleEntry().definition();
        var after = next.battleEntry().definition();
        return List.of("当前：" + (old == null ? "未装备" : old.name()) + "  更换：" + (unequip ? "未装备" : gear.name()),
            "最大生命 " + change(before.maxHp(), after.maxHp()) + "  内力 " + change(before.maxMp(), after.maxMp()),
            "攻击 " + change(before.attack(), after.attack()) + "  防御 " + change(before.defense(), after.defense()),
            "速度 " + change(before.speed(), after.speed()));
    }

    private static String change(int before, int after) {
        int delta = after - before;
        return before + " > " + after + " (" + (delta > 0 ? "+" : "") + delta + ")";
    }
}
