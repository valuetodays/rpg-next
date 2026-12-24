# F10.03B1 · 十个既有触碰方向正式迁移

2026-12-24。F10.03A2b PR #147 / [PR CI #496](https://github.com/valuetodays/rpg-next/actions/runs/51594955237) / [main CI #497](https://github.com/valuetodays/rpg-next/actions/runs/51597593274) FULL SUCCESS，main `81337bdd3d22eae86c600a6668d331b413425718`，实际 XML 两次 487/487（238 core、249 gdx；4 个新场景均通过），零 failure/error/skip，audit errors=[]，桌面 BLOCKED_ENVIRONMENT，未宣称视觉验收。 依据 [A1 审计](f10-03a1-door-transfer-audit.md)、[A2a 契约](f10-03a2a-directed-door-transfer.md)、[A2b 隔离验证](f10-03a2b-elder-home-directed-door.md)。

B 分两小步，便于定位正式包回归：先五对已有 ENTER，B2 独立迁移 M08 的两方向及 char_g passage。两步均 FULL PR/main gate；不可凭候选测试宣称正式迁移已完成。

| 来源 → 目标 | 目标落点 | 显式方向 |
|---|---|---|
| M01 → M02 | (10,2) | UP |
| M02 → M01 | (33,19) | DOWN |
| M01 → M03 | (8,2) | UP |
| M03 → M01 | (18,19) | DOWN |
| M01 → M04 | (3,14)（原 4,14） | RIGHT |
| M04 → M01 | (43,17)（原 42,17） | LEFT |
| M04 → M05 | (10,2) | UP |
| M05 → M04 | (26,15) | DOWN |
| M02 → M07 | (9,2) | UP |
| M07 → M02 | (20,14) | RIGHT |

仅加十个 arrivalFacing 属性，移动两个 named spawn，保留已有触发格、investigation_open 守卫、NPC passage、剧情 SCENE_TRANSFER 及结束事件。其他地图与正式 M08 不动；内容 revision v10（前 v9），不改 Java 运行时、存档格式或 CI。F08 冻结样板文件不修改，正式 M01 的唯一允许差异是新的 from_m04 坐标。

## 验证

保持原 487 项测试。ChapterDoorAuditTest 对十方向新增显式方向与邻接检查、真实移动及磁盘存档中反向按键不回跳；仍保留 M08 未迁移特征、12 方向、6 NPC passage、3 脚本转场、章节出口。Inn 真实包测试不再重复注入配置，非法方向和剧情转场拒绝检查保留；底层运行时、实际河道近邻格可达性、独立 F08 fixture 差异与版本安装/回滚断言同步。预期 487/487，实际结果以 FULL PR/main XML 和 audit 为准。视觉验收仍待集中，不关闭反馈。

F10.09B 对白行内图标、#122、正式美术、第二章、RC2 继续暂缓。