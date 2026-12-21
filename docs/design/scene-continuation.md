# 连续场景调度 D22.03.03

使用现有事件调度器。普通 TRANSFER 保持原有行为；SCENE_TRANSFER 是终止动作，指定目标 map、命名 spawn、nextEvent（目标地图事件 ID）。必须 PLAYER + ALL 锁。

```properties
map.M02.event.example.action.2.type=SCENE_TRANSFER
map.M02.event.example.action.2.map=M03
map.M02.event.example.action.2.spawn=player
map.M02.event.example.action.2.nextEvent=visit
map.M03.event.visit.triggers=CONTINUATION:visit
map.M03.event.visit.lock=ALL
```

目标事件只允许单一 CONTINUATION 触发器，其 ID 必须与事件 ID 相同。静态校验目标地图、出生点、目标类型及链路无环。剧情转移不要求 Tiled 门口 targetMap；普通 TRANSFER 仍需要 Tiled 门口映射。目的事件在转移准备期检查重复资格及条件，失败保留源地图且不消耗源 ONCE；源已执行的动作不回滚。成功则完成源事件、丢弃旧地图队列并发布已入队的目的事件；下一次 update 只启动目的事件，不继承旧时间、输入或镜头。中间待执行队列禁止存档及背包装备操作。普通转移、初始进入、读档、诊断 reset 不产生接续事实。目的事件执行失败时按现有事件失败语义清理并恢复控制，不全链回滚；重要剧情标记应尽量由最终段 COMMIT_FLAGS 提交，中间段可重试。中间场景不可存档，退出或读档回到此前稳定快照。

当前无运行中热加载、并行场景或任意跳转脚本；视觉仍是现有短淡入与临时素材。测试覆盖三地图连续演出、输入隔离、稳定存档、普通 reset 不触发、目标条件不符、缺失和循环引用。第一章回访和结尾实际编排下一增量实施，CI 待核验。


## 表现层集成补充

SCENE_TRANSFER 不是探索地面传送点。ChapterPortals 只从 nextEvent 为空的普通 TRANSFER 生成六芒星标记，保留独立章节结束事件；剧情自动切图不得要求 ENTER 或额外生成地面标记。D22.03.04 CI 49844866320 中 engine-gdx 72 项测试仅 ChapterPortalsTest 失败，根因为标记收集未区分两种切图。修复过滤并增加真实内容断言，保留八处普通传送点与一处章节结束标记。新 CI 待核验。

## E02.04 表现接续

可选 carryBlackout/carryEnvironment，默认为 false，详见 [E02.04](obj-01-e02-04-cross-map-presentation.md)。
