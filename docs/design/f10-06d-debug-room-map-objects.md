# F10.06D · 调试小屋地图物件接入

日期：2026-12-25。状态：工程完成；桌面体验待集中验收。

## 工程验收

F10.06D [PR #165](https://github.com/valuetodays/rpg-next/pull/165) / [PR CI #537](https://github.com/valuetodays/rpg-next/actions/runs/51722812855) / [main CI #538](https://github.com/valuetodays/rpg-next/actions/runs/51726704016) FULL SUCCESS，main `54069170a1cdd407b78a58888bf5e58ea619d66c`；实际 XML 两次均 525/525（255 core、270 gdx），0 failure/error/skip，audit errors=[]，desktop BLOCKED_ENVIRONMENT。[证据](https://github.com/valuetodays/rpg-next/pull/165#issuecomment-8056340002)。

## 1. 基线与范围

F10.06C [PR #164](https://github.com/valuetodays/rpg-next/pull/164) / [PR CI #535](https://github.com/valuetodays/rpg-next/actions/runs/51718855075) / [main CI #536](https://github.com/valuetodays/rpg-next/actions/runs/51719308535) FULL SUCCESS，main `c00b1c4fd814383783eb53aaba4365dd7241dad2`；实际 XML 两次均 523/523（255 core、268 gdx），0 failure/error/skip，audit errors=[]，desktop BLOCKED_ENVIRONMENT。[证据](https://github.com/valuetodays/rpg-next/pull/164#issuecomment-8055115066)。

在已经存在的 12 个站点中接入以下三项，仅编辑隔离包外置配置及 test Java：

| 站点 | 锚点 | 物件 | 原有奖励 |
| --- | --- | --- | --- |
| gain_item | (17,1) | OBJECT | 金疮药 1 |
| chest | (2,7) | CHEST | 金疮药 1 |
| batch_receipts | (5,7) | CHEST | 金疮药 1、回气丹 1、银两 5 |

保持单格 REGION/E、ONCE、ALL、静态 MAP 碰撞、地图与站点标签。药品物件成功消失；宝箱成功显示已开空箱，原未开 LOOT 标记移除；占位图形来自 A/C，不制作美术。不新增站点、地图、按键、奖励、物品或存档字段。隔离 revision 为 debug-room-f10-06d，正式 chapter-01-classified-v17 不变。

## 2. 两种执行路径

- 通用 GameSession：真实 ONCE 成功完成后不再领取，普通物件消失、空箱留存。真实 SaveFile 保持完成键，R（调试重置）恢复初始状态、清除隔离存档。
- 调试专属 IsolatedStoryRun：沿用此前用户要求的反复 E，安全状态下只移除所选已完成事件的完成键，再交给真实事件执行。成功后仍显示已开/已采集，下一次 E 可重试。其他站点完成状态不变。容量不足时无奖励、无收据，所选物件恢复可见/未开且可重试。不是正式游戏的重复领奖规则。
- 现有收据、两秒显示、静态碰撞、资源失败事务不变，不增加生产 Java 或生产内容。

## 3. 自动化与验收

保留 523 旧 JUnit，新增 2 gdx（预计总525，255 core/270 gdx）。真实方向移动、持续按键、E、收据、物件种类/锚点/碰撞、真实 ONCE、已开读档、防重复、R 重置；以合法快照填满库存后验证三个站点失败、未选宝箱仍保留原状态、组合奖励无部分提交、消耗后真实 E 重试。增强既有正式导出隔离回归，正式只含 q02_herb，不含 debug 物件或地图。FULL CI 及实际 XML/audit 按既有 Ruleset 门禁。

实际画面仍需在集中试玩中验证，使用既有 Gradle :engine-gdx:debugRoom 入口。#123/#124/#132 不提前关闭；正式宝箱的位置、数量及奖励另行决定。F10.07A 下一步先全图自然障碍/空间拓扑审计，不擅自调整周师傅居所或店屋布局。
