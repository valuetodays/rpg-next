# F10.03A1 · 第一章物理门盘点与现状回归

2026-12-24 · 基线 `bb9bf3e7ee2e685dc9d2448425d46073b33954ce`，F10.02A PR #142 / PR CI #484 / main CI #485 FULL SUCCESS；实际 XML 两次 468/468（235 core、233 gdx），零 failure/error/skipped，audit errors=[]，desktop BLOCKED_ENVIRONMENT。用户授权继续测试其他项目。依据 [F10 §4.3](f10-playtest-feedback-and-implementation-plan.md)。

## 1. 实际外置 v9 普通门清单
坐标为引擎格坐标（Y 向上）；当前普通传送新建 player 默认 DOWN，TransferMap 不包含朝向。目标朝向为迁移要求，不是本轮已实现能力。

| 来源门/格 | 目标落点 | 当前触发 | 目标朝向 | 距离 |
|---|---|---|---|---|
| M01 inn_door (33,20) | M02 player (10,2) | ENTER | UP | 1 |
| M02 exit_to_m01 (10,1) | M01 from_inn (33,19) | ENTER | DOWN | 1 |
| M01 pharmacy_door (18,20) | M03 player (8,2) | ENTER | UP | 1 |
| M03 exit_to_m01 (8,1) | M01 from_pharmacy (18,19) | ENTER | DOWN | 1 |
| M01 east_exit (44,17) | M04 player (4,14) | ENTER | RIGHT | 2 |
| M04 west_exit (2,14) | M01 from_m04 (42,17) | ENTER | LEFT | 2 |
| M04 warehouse_door (26,16) | M05 player (10,2) | ENTER | UP | 1 |
| M05 exit_to_m04 (10,1) | M04 from_warehouse (26,15) | ENTER | DOWN | 1 |
| M02 exit_to_kitchen (19,14) | M07 player (9,2) | ENTER | UP | 1 |
| M07 exit_to_inn (9,1) | M02 from_kitchen (20,14) | ENTER | RIGHT | 1 |
| M01 elder_home_door (10,9) | M08 player (1,3) | ENTER | RIGHT | 斜向 |
| M08 exit_elder_home (0,2) | M01 from_elder_home (9,9) | REGION / E | LEFT | 1 |

12 个物理方向，6 对双向门；11 触碰、1 墙体交互，9 个落点满足旧反向格的轴向相邻，2 个距离 2，1 个斜向。当前默认 DOWN 仅符合 3/12 目标方向。保留 east_exit 和 enter_warehouse 的 investigation_open 守卫。3 个 SCENE_TRANSFER 与章节出口独立，不迁移确认语义。

## 2. NPC 独立 passage
- char_e M02 (19,13) ↔ M07 (10,2) 两个脚本方向。
- waiter M02 (18,14) ↔ M07 (8,2) 两个例行方向（含离屏返回）。
- char_g M08 (1,2) → M01 (10,8)，M01 (10,10) → M08 (1,2) 两个有守卫脚本方向。
- 当前 6 条 passage 端点与玩家标记/普通落点分离。但 M08 (0,2) 墙体标记若简单右移到 (1,2)，将与 char_g 双向 passage 冲突。不能只把 REGION 改成 ENTER，也不能凭直接平移认定安全。

## 3. 回归和后续
新增 `ChapterDoorAuditTest` 三项：实际导出并加载完整外置 pack，逐事件核对触发、格、真实落点、标记和隔离剧情；逐 route 核对 NPC passage 与玩家格的分离；通过真实移动/E、存档写读恢复、保持按键与恢复后无自动反向，覆盖全部 12 方向，经真实主线打开受限道路，不注入任务旗标。基线 DOWN 和非相邻清单是迁移前的刻画，属于已知缺口，不是新契约通过，不可在正式迁移时保留为目标断言。

本轮仅测试/文档，无生产 Java、地图、manifest、脚本或 CI 变动。候选待 FULL PR/main CI；此前回归不删减。下一小步 F10.03A2 独立候选验证：明确 M08 合法新标记、落点及 NPC passage 迁移方案；引擎方向与占用失败/恢复测试，包含持键反向、交叉 NPC、原守卫与老人回访。通过后再 F10.03B 正式迁移；实际桌面与用户验收仍待集中，不关闭反馈。#122、正式美术、第二章、RC2 暂缓。
