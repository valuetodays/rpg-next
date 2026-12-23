# F06.04C · 受限 NPC 离屏返程

2026-12-23 · [F06 方案](f06-inn-kitchen-npc-routines.md)。F06.04B [PR #90](https://github.com/valuetodays/rpg-next/pull/90) / [CI #396](https://github.com/valuetodays/rpg-next/actions/runs/51329136346) / [main #397](https://github.com/valuetodays/rpg-next/actions/runs/51329915857) SUCCESS，main `36946ea384fecea5fd0023fd123b0261cd4039a3`；两次 414 JUnit（223 core、191 gdx）0 failure/error/skipped，E05/native rollback/Unicode 自检 PASS，桌面 WGL BLOCKED_ENVIRONMENT。

## 目标与配置

满足玩家在大厅等待时伙计仍可从厨房返回，不运行全世界地图的碰撞、寻路和事件。A/B 的普通 CROSS 及无配置人物默认离屏冻结不变。正式 v6 资源本轮不更改。

在远端槽的 routine 显式写 `WAIT:1;CROSS_RETURN:b/4,2/a/3,2/LEFT`。必须恰好由一个正 WAIT 与一个 CROSS_RETURN 组成（0.05..60 秒），不能配置额外离屏 MOVE/FACE、循环或任意第三地图跳转。CROSS_RETURN 在该源地图可见时等同普通 CROSS，可正常格移至源门侧格；远端推进仅限账本位置等于精确源格且目标就是玩家当前地图，不会离屏寻路、跳过中间路径或改变 NPC 朝向以假装移动。若 NPC 在离屏源图其他位置，保留进度并等待玩家访问源图。

## 时间、占用、存档

- 当前地图缓存仅针对本图的显式返程配置，按永久 ID、源地图排序，避免依赖 Map 迭代顺序。目标为非当前地图时完全冻结。当前场景 active/pending/锁、战斗/商店/菜单时与普通日常相同暂停，非墙钟时间，无后台线程。
- 返程等待复用 V4 日常游标：START 表示尚未开始等待，index=1 表示 CROSS_RETURN，remaining 是 WAIT 或 0.25 秒阻塞重试。校验游标范围及剩余值；不增存档字段。
- 远端就绪与本地日常共用移动/事件时间轴；先处理原有远端到达，再处理本地日常，继而给刚离开的 NPC 创建等待，确保同一逻辑切片不会丢失等待时间。正秒数更新开始处提交到期动作，与原有 routine 边界一致。
- 目标使用 NPC_CROSS 既有精确格及占用/预留验证；被占不挤玩家、不产生同身份重复槽，原远端状态保留并按 0.25 秒逻辑时间重试。成功后新地图 routine 从 START 开始；自治返回不加入剧情锁，不触发玩家/普通 NPC ENTER/LEAVE。剧情可在锁内明确接管跨图，保持 B 非事务式已提交移动语义。
- 玩家访问源地图时同一等待游标由本地 routine 接管，不把同一秒同时计给两个调度器。玩家转至无关地图冻结，再回目标或源恢复；存读档不计离线时间。旧 V1–V3 开发档仍不迁移。

## 工程门禁

实际双图往返、单/多帧时间分割一致、剧情确认/取消暂停、远端 WAIT 磁盘往返、目的预留/占位及重试、源图接管、无关图冻结、错源格不瞬移、严格配置/游标拒绝；真实旧 properties 装载、GameSession 背包暂停、磁盘存读档与恢复返程。既有 B 默认跨图冻结及全部整章、E05、原生/Unicode 继续回归。实际窗口仍待集中验收。CI 通过再启用 F06.05 正式 M02/M07 厨房和伙计，不做正式美术或第二章、RC2。
