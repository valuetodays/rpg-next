# OBJ-01 · E04 线性章节续接与完成档继承

## 内容约定

沿用一个 manifest.chapter 和一份合并的地图、事件及任务目录。保留历史地图、任务、事件、角色、物品和 Flag ID。story.tasks 中 main=true 的任务按出现顺序构成章节链，任务 ID 即章节 ID。支线可穿插，未完成支线不阻止换章。单主线原配置保持兼容。

第一条主线的最后一步沿用基础 ending.flag（现为 story_finished），因此旧完成档和金色出口仍能识别。每条后续主线的 start 必须等于前一条主线最后一步的 done。主线步骤标记不可重用。只有最后一条主线完成才进入 ENDING。更新包应同时设置基础 ending 的标题、正文和章节文件的 story.endingMessage。章节出口仍显示「章节出口」。

在原任务列表末尾添加 trial 后，示例配置如下。仅用于测试。

```properties
story.endingMessage=测试结束
story.task.trial.name=续接测试
story.task.trial.main=true
story.task.trial.start=story_finished
story.task.trial.steps=finish
story.task.trial.finish.done=trial_finished
story.task.trial.finish.objective=与客栈老板交谈。
story.task.trial.entry.map=M02
story.task.trial.entry.spawn=player
story.task.trial.entry.event=arrival
```

目标地图须注册同名 CONTINUATION 事件，使用 ONCE、ALL、空条件，入口仅接受 SAY、WAIT、PLAY_SOUND 对应的表现动作。不得作为其他 SCENE_TRANSFER 的目的事件。交互、奖励及战斗由到达后的普通事件处理。后续章节出口若使用触碰事件，额外图标展示仍需单独验证。旧地图是否可回访由外置传送事件和条件决定，任务进度与当前地图解耦。

## 运行及验证

在可安全存档的时点或恢复旧存档时，以前章完成 Flag 和目标入口的地图 ID + 事件 ID 判断是否需要切换。复用已有转场准备、队列和 ONCE 完成记录。开场队列未结束前禁止保存。恢复时在替换会话前检查入口历史并准备转场。保留存档格式 1，切图重建目标地图、朝向和每次加载记录。继续保留人物、背包、银两、历史剧情标记与全局一次性事件。不能删除历史定义来缩小更新包。

ChapterOnePlaythroughTest 在临时外置目录复用现有地图，比较连续通关和从旧完成档继续的快照，覆盖回访、再次读档、最终结局及无效入口。未制作第二章。独立多文件章节、分支章节及同一 EXE/JAR 下完整更新回退演练不在本次覆盖范围，后者留给 E05。
