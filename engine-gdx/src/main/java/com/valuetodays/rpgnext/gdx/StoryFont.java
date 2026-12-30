package com.valuetodays.rpgnext.gdx;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.freetype.FreeTypeFontGenerator;
import com.valuetodays.rpgnext.core.content.ContentPack;
import com.valuetodays.rpgnext.core.content.ChapterOneMapContent;
import com.valuetodays.rpgnext.core.event.EventDefinition.Action;
import com.valuetodays.rpgnext.core.event.EventDefinition.DialogueChoice;
import com.valuetodays.rpgnext.core.event.EventDefinition.Say;
import com.valuetodays.rpgnext.core.event.EventDefinition.ConfirmChoice;
import com.valuetodays.rpgnext.core.event.EventDefinition.ShowProp;
import java.nio.file.Path;
import java.util.LinkedHashSet;

/** Uses installed Windows fonts; never bundles proprietary system font files. */
final class StoryFont {
    private StoryFont() {}

    static final String UI_TEXT = "→开始新游戏继续游戏暂停退出游戏方向键移动交谈交互确认返回菜单"
        + "序章探索尚未完待续线索已获前往山道村口返回请先与长对话当前"
        + "剧情暂告一段落按继续新游戏将重置当前进度"
        + "目标调查失踪的送药队伍寻找下一步消息地图开发中的占位画面"
        + "进入下一阶段战斗回合胜利失败胜败乃兵家常事生命内力攻击武学防御等待受到伤害恢复跳过中毒睡眠封印混乱经验银两获得敌我方不足等级全体队友敌人影响复活增强削弱状态效果结束普攻选择指令目标不可用逃跑成功失败"
        + "无法开始战斗：参战队员不符合要求"
        + "指令已选执行整轮撤回上下选择队伍伙伴共享背包装备卸下使用没有可用操作速度"
        + "宝箱领取整理满商店交易购买出售成功持有上限数量不足或已达离开一件超限支付花费交付人物不在队伍中人物已在场景中×永久属性提升"
        + "读取手自动存档失败成功当前无法重新开始主线完成倒下行动演出休整状态良好无需音频不可用静音声音开启"
        + "全员暂无已知人选人物物品设置游戏菜单取消确认退出未保存进度可能丢失切换声音当前无法使用物品武器防具鞋履饰品部位最大适用类型永久仅可复活普通任务不可出售价格更换无左右请当前无法更换装备没有可用装备查看可用装备"
        + "信息成功警告错误次银两已重置为 1 两交易失败：银两、物品不足或超限"
        + "Enter Space Esc E N Q P / ·：，。！？（）0123456789触碰六芒星切换地图立绘查看J剧情物品托管不可交易"
        + ChapterPortals.ENDING_LABEL + ChapterPortals.ENDING_MESSAGE;

    static BitmapFont create(ContentPack pack, float scale) {
        return create(pack, null, scale);
    }

    static BitmapFont create(ContentPack pack, ChapterOneMapContent chapter, float scale) {
        return create(pack, chapter, scale, java.util.List.of());
    }

    static BitmapFont create(ContentPack pack, ChapterOneMapContent chapter, float scale,
                             java.util.List<String> isolatedLabels) {
        var chars = new LinkedHashSet<Character>();
        add(chars, FreeTypeFontGenerator.DEFAULT_CHARS);
        add(chars, UI_TEXT);
        isolatedLabels.forEach(label -> add(chars, label));
        if (!isolatedLabels.isEmpty()) {
            add(chars, IsolatedStoryRun.GUIDE);
        }
        add(chars, pack.title());
        add(chars, pack.ending().title());
        add(chars, pack.ending().text());
        add(chars, pack.playerName());
        pack.inventory().items().values().forEach(item -> add(chars, item.name()));
        pack.inventory().shops().values().forEach(shop -> add(chars, shop.name()));
        pack.objectives().forEach(objective -> add(chars, objective.text()));
        pack.battle().heroGrowth().levels().forEach(level -> level.learn().forEach(skill -> add(chars, skill.name())));
        for (var companion : pack.battle().companions()) {
            add(chars, companion.growth().name());
            companion.growth().levels().forEach(level -> level.learn().forEach(skill -> add(chars, skill.name())));
        }
        for (var encounter : pack.battle().encounters().values()) {
            add(chars, encounter.name());
            encounter.enemies().forEach(enemy -> add(chars, enemy.definition().name()));
            for (var phase : encounter.phases()) {
                phase.enemies().forEach(enemy -> add(chars, enemy.definition().name()));
                if (phase.message() != null) {
                    add(chars, phase.message());
                }
            }
        }
        for (var map : pack.views().values()) {
            add(chars, map.name());
            map.npcNames().values().forEach(name -> add(chars, name));
        }
        for (var map : pack.catalog().maps().values()) {
            for (var event : map.events()) {
                for (var action : event.actions()) {
                    addAction(chars, action);
                }
            }
        }
        if (chapter != null) {
            add(chars, chapter.title());
            add(chars, chapter.journal().route().endingMessage());
            for (var task : chapter.journal().tasks()) {
                add(chars, task.name());
                task.steps().forEach(step -> add(chars, step.objective()));
            }
            add(chars, chapter.playerName());
            chapter.views().values().forEach(map -> {
                add(chars, map.name());
                map.npcNames().values().forEach(name -> add(chars, name));
            });
            for (var map : chapter.catalog().maps().values()) {
                for (var event : map.events()) {
                    for (var action : event.actions()) {
                        addAction(chars, action);
                    }
                }
            }
        }
        var required = new StringBuilder();
        var icons = java.util.Arrays.stream(DialogueIcon.values())
            .filter(icon -> chars.contains(icon.glyph())).toList();
        chars.stream().filter(ch -> DialogueIcon.forGlyph(ch) == null).forEach(required::append);
        String windows = System.getenv("WINDIR");
        if (windows == null || windows.isBlank()) {
            throw new IllegalStateException("Windows font directory unavailable");
        }
        for (String name : new String[]{"msyh.ttc", "msyh.ttf", "simhei.ttf", "simsun.ttc", "Deng.ttf"}) {
            var source = Gdx.files.absolute(Path.of(windows, "Fonts", name).toString());
            if (!source.exists()) {
                continue;
            }
            FreeTypeFontGenerator generator = null;
            BitmapFont font = null;
            boolean retained = false;
            try {
                generator = new FreeTypeFontGenerator(source);
                var params = new FreeTypeFontGenerator.FreeTypeFontParameter();
                params.characters = required.toString();
                params.size = Math.round(23 * scale);
                params.minFilter = Texture.TextureFilter.Linear;
                params.magFilter = Texture.TextureFilter.Linear;
                font = generator.generateFont(params);
                boolean complete = true;
                for (char ch : chars) {
                    if (DialogueIcon.forGlyph(ch) == null && !Character.isWhitespace(ch) && font.getData().getGlyph(ch) == null) {
                        complete = false;
                        break;
                    }
                }
                if (complete) {
                    DialogueIconAtlas.attach(font, icons);
                    font.getData().setScale(1f / scale);
                    retained = true;
                    return font;
                }
            } catch (RuntimeException failure) {
                Gdx.app.log("StoryFont", name + ": " + failure.getMessage());
            } finally {
                if (font != null && !retained) {
                    font.dispose();
                }
                if (generator != null) {
                    generator.dispose();
                }
            }
        }
        throw new IllegalStateException("No installed Chinese font covers the current content");
    }

    static void addAction(LinkedHashSet<Character> chars, Action action) {
        if (action instanceof Say line) {
            add(chars, line.speaker());
            add(chars, line.text());
            for (var span : UiRichText.dialogue(line.text()).spans()) {
                if (span.icon() != null) {
                    chars.add(span.icon().glyph());
                }
            }
        } else if (action instanceof ShowProp prop) {
            add(chars, prop.title());
            add(chars, prop.text());
        } else if (action instanceof ConfirmChoice choice) {
            add(chars, choice.prompt());
        } else if (action instanceof DialogueChoice choice) {
            add(chars, choice.prompt());
            for (var option : choice.options()) {
                add(chars, option.label());
                if (option.reason() != null) {
                    add(chars, option.reason());
                }
                option.actions().forEach(child -> addAction(chars, child));
            }
        }
    }

    private static void add(LinkedHashSet<Character> chars, String value) {
        for (char ch : value.toCharArray()) {
            if (!Character.isISOControl(ch)) {
                chars.add(ch);
            }
        }
    }
}
