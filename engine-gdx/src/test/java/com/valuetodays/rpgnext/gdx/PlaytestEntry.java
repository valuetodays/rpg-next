package com.valuetodays.rpgnext.gdx;

import com.valuetodays.rpgnext.core.content.GameSave;
import com.valuetodays.rpgnext.core.content.GameSession;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.concurrent.FutureTask;
import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;

/** Developer shell only. Numbers are stable shortcuts, independent of story order. */
record PlaytestEntry(String id, String title, String map) {
    static final List<PlaytestEntry> ALL = List.of(
        new PlaytestEntry("01", "正常新游戏 · 标题与开场", null),
        new PlaytestEntry("02", "药铺首次诊脉前 · 前往病人处", "M03"),
        new PlaytestEntry("03", "客栈雨夜救人前 · 找掌柜", "M02"),
        new PlaytestEntry("04", "沈柳正式组队后 · 药铺复诊结束", "M03"),
        new PlaytestEntry("05", "白沿草领取前 · 找村中妇人", "M01"),
        new PlaytestEntry("06", "风筝争夺战前 · 调查挂纸鸢的树", "M04"),
        new PlaytestEntry("07", "家书交付前 · 仓房战后找老人", "M01"),
        new PlaytestEntry("08", "旧仓房战斗前 · 进入遭遇区", "M05"),
        new PlaytestEntry("09", "旧仓房战斗后 · 现场调查", "M05"),
        new PlaytestEntry("10", "第一章结局前 · 走向出村点", "M01"),
        new PlaytestEntry("11", "调试小屋 · 独立测试台", null));

    @Override public String toString() {
        return id + "    " + title;
    }

    static PlaytestEntry parse(String[] args) {
        if (args.length == 1) {
            for (var entry : ALL) {
                if (args[0].equals("--checkpoint=" + entry.id())) {
                    return entry;
                }
            }
        }
        throw new IllegalArgumentException("Expected --checkpoint=01 through --checkpoint=11 or --check");
    }

    static PlaytestEntry choose() throws Exception {
        var task = new FutureTask<PlaytestEntry>(() -> (PlaytestEntry) JOptionPane.showInputDialog(null,
            "选择试玩入口    Left Shift ×2", "RPG Next · 青溪异闻",
            JOptionPane.PLAIN_MESSAGE, null, ALL.toArray(), ALL.getFirst()));
        SwingUtilities.invokeAndWait(task);
        return task.get();
    }

    static Map<Integer, GameSave> prepare(StoryContentBundle content, Path work) throws Exception {
        var saves = ChapterOnePlaythroughTest.replayCheckpoints(content, work);
        for (var entry : ALL) {
            if (entry.map != null) {
                var point = saves.get(Integer.parseInt(entry.id));
                if (point == null || !entry.map.equals(point.world().mapId())) {
                    throw new IllegalStateException("Missing or misplaced checkpoint " + entry);
                }
            }
        }
        return saves;
    }

    static void resume(GameSession session, GameSave point) {
        if (session == null || session.mode() != GameSession.Mode.TITLE) {
            throw new IllegalStateException("Expected fresh chapter session");
        }
        session.restore(point);
        if (session.mode() != GameSession.Mode.EXPLORING || !point.equals(session.snapshot())) {
            throw new IllegalStateException("Playtest checkpoint restore mismatch");
        }
    }
}
