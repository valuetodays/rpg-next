package com.valuetodays.rpgnext.gdx;

import java.util.*;
import static com.valuetodays.rpgnext.core.event.EventDefinition.*;

/** Annotate the authored sequence. Never accumulate durations across alternatives or simultaneous tracks. */
final class StoryTimeline {
    record Report(Map<String, String> notes, List<String> review) {}

    static Report inspect(StoryIndex.Node node) {
        var notes = new TreeMap<String, String>();
        var review = new ArrayList<String>();
        var away = new TreeSet<String>();
        var poses = new TreeSet<String>();
        String camera = "player";
        boolean environment = false;
        boolean black = false;
        for (var step : node.steps()) {
            var path = step.path();
            var action = step.action();
            String hint = switch (action) {
                case Wait w -> "等待 " + w.seconds() + " s";
                case ScreenCue cue -> "画面 " + cue.seconds() + " s";
                case PlayEffect cue -> "特效 " + cue.seconds() + " s";
                case Say line -> "立绘 " + Objects.toString(line.portraitActor(), "未绑定")
                    + " · 表情 " + Objects.toString(line.expression(), "默认") + " · 等待输入";
                case DialogueChoice choice -> "分支独立 · 等待选择";
                case ConfirmChoice confirmation -> "等待确认或取消";
                default -> "";
            };
            if (!hint.isEmpty()) {
                notes.merge(path, hint, (a, b) -> a + " · " + b);
            }
            if (action instanceof Parallel parallel) {
                int i = 0;
                for (var track : parallel.steps()) {
                    notes.put(path + ".parallel." + (++i), "并行起点 +" + track.delay() + " s");
                }
            }
            if (path.contains(".")) {
                continue;
            }
            switch (action) {
                case DespawnActor gone -> away.add(gone.actorId());
                case SpawnActor spawn -> away.remove(spawn.actorId());
                case EnterCompanion join -> away.remove(join.actorId());
                case PoseActor pose -> {
                    if (pose.pose() == Pose.STANDING) {
                        poses.remove(pose.actorId());
                    } else {
                        poses.add(pose.actorId());
                    }
                }
                case FocusCamera focus -> camera = focus.actorId();
                case FocusTile focus -> camera = focus.tile().toString();
                case EnvironmentCue env -> environment = !env.reset();
                case ScreenCue cue -> {
                    if (cue.kind() == ScreenCueKind.FADE_TO_BLACK) {
                        black = true;
                    } else if (cue.kind() == ScreenCueKind.FADE_FROM_BLACK) {
                        black = false;
                    }
                }
                case Say line -> {
                    for (var id : away) {
                        if (id.equals(line.portraitActor()) || line.gaze().contains(id)) {
                            review.add("#" + path + " 离场后仍引用 " + id);
                        }
                    }
                    if (line.text().codePointCount(0, line.text().length()) > 40) {
                        review.add("#" + path + " 长对白，请复查换行");
                    }
                }
                default -> { }
            }
        }
        if (!poses.isEmpty()) {
            review.add("片段末姿态 " + poses);
        }
        if (!"player".equals(camera)) {
            review.add("片段末镜头 " + camera);
        }
        if (black || environment) {
            review.add("片段末检查跨图继承或自动恢复 · 黑屏 " + black + " · 环境 " + environment);
        }
        return new Report(Map.copyOf(notes), List.copyOf(review));
    }
}
