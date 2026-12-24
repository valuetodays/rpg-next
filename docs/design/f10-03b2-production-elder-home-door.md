# F10.03B2 · 老人小屋正式触碰门迁移与全章门契约

2026-12-24。F10.03B1 PR #148 / [PR CI #499](https://github.com/valuetodays/rpg-next/actions/runs/51601500911) / [main CI #500](https://github.com/valuetodays/rpg-next/actions/runs/51602047445) FULL SUCCESS，main `a0997ee0d830bf3328820a6c66570e5130f96e25`，实际 XML 两次 487/487（238 core、249 gdx），零 failure/error/skip，audit errors=[]，桌面 BLOCKED_ENVIRONMENT。 按 [A2b 隔离验证](f10-03a2b-elder-home-directed-door.md) 与 [B1](f10-03b1-production-touch-doors.md)，仅把经过独立验证的两方向正式迁移。

| 方向 | 触发格 | 目标落点 | 朝向 |
|---|---|---|---|
| M01 → M08 | (10,9) | (2,2) | RIGHT |
| M08 → M01 | (1,2) | (9,9) | LEFT |

M08 墙体 (0,2) 仍不可走；玩家触碰 (1,2) ，不使用 E 传送。NPC char_g passage 改为 (1,3)，移入/移出使用原守卫与原子提交，M01 两端不改。仅 M08 地图标记、玩家 spawn、exit_home 触发与区域条件、两方向 arrivalFacing、3 个 passage 相关配置值和正式 revision v11 发生变化。无运行时 Java、存档格式、图块、美术、CI 变更。保留 F08 样板及冻结的 M08 v10 原图作为独立基线。

## 门禁

保留 487 项测试，A2b 四项转为正式导出包真实回归，F08 原 overlay 仅对三条具体新 passage 配置更新期望，其他逐行不变；原墙体负面测试保留且增加定向门阻塞断言；完整 Q03、四方位交付、两端守卫拒绝与重试、磁盘存档、图块/家具/碰撞/锚点对比均保留。全章门审计要求 12 方向 ENTER、显式朝向、落点内侧相邻、反向长按不回跳、真实磁盘读档，6 条 NPC passage 保持独立，3 脚本转场和章节出口不变。待完整 PR/main CI，不能把 A2b 隔离或 B1 已通过作为 B2 通过。桌面视觉集中验收，不关闭 #118 或其他问题。

F10.09B 图标、#122、正式美术、第二章、RC2 继续暂缓。