# F24 战后事件中断与重入研究

2026-12-31 · 研究基线 `203448988570e135d50dfe4a7da922ea60bf528f`。承接[引擎复审](post-f23-engine-review.md)候选 1、[F23 §9、45](f23-multi-stage-battles.md)和[剧情指令手册](engine-instruction-reference.md)。本批只做正式配置盘点和隔离验证。

## 1. F24.00 结算时序与正式入口

[GameSession](../../engine-core/src/main/java/com/valuetodays/rpgnext/core/content/GameSession.java) 在胜利确认时提交队员、银两和背包，再调用 completeBattle(true) 继续事件。此后重复 acknowledgeBattle 被拒绝。[EventScheduler](../../engine-core/src/main/java/com/valuetodays/rpgnext/core/event/EventScheduler.java) 只在 COMPLETED 写入 ONCE。取消或失败会释放锁并结束事件，领队有单独的回退逻辑。[GameProgress](../../engine-core/src/main/java/com/valuetodays/rpgnext/core/event/GameProgress.java) 会在更新旗标前校验全部 expected。研究问题是已获奖励的事件若中断，在合法重入后再胜能否再次取得奖励。

| 正式入口 | BATTLE → 最终 COMMIT_FLAGS | 每位参战者经验 | 战后动作 |
| --- | --- | ---: | --- |
| M04/kite_tree | 14 → 23 | 0 | 对白、移动、两次退场、领队恢复、旗标提交 |
| M05/warehouse_battle_both | 27 → 86 | 12 | 对白、道具展示、旗标提交 |
| M05/warehouse_battle_dock | 23 → 80 | 12 | 同上 |
| M05/warehouse_battle_pharmacy | 23 → 80 | 12 | 同上 |
| M05/warehouse_battle_none | 19 → 74 | 12 | 同上 |

[正式事件](../../engine-core/src/main/resources/content/chapter-01-map-content.properties)均为 ONCE，五个尾段均无可主动取消的 CONFIRM。[两种遭遇](../../engine-gdx/src/main/resources/content/encounters.json)都没有直接发放银两或物品。归还纸鸢的 5 两来自另一事件。仓房四个入口共享 warehouse_resolved 守卫，铜牌和赔款标记的取得与该标记同步提交。未正常观测到战后守卫冲突。已有八条路线的战斗入口观测为 5/5，不能由此推断任意中断安全。

## 2. F24.01 隔离实验与判据

[BattleTailTest](../../engine-gdx/src/test/java/com/valuetodays/rpgnext/gdx/BattleTailTest.java) 通过临时目录导出外置包。纸鸢遭遇在各组均改为每位队员 20 经验、共享 7 两和 2 份草药，保留敌方、公式与真实地图输入。各组只改变胜利后尾段。

- 正常组使用原对白和提交。完成后存读档，再对同一位置交互，核对 ONCE 与奖励。
- 取消组在恢复领队后、提交前插入 CONFIRM。首次取消，读档后再入并同意。另用 StoryReplay 验证同一会话立即重入。
- 拒绝组在最后一次提交增加 investigation_open=false 的额外前提。真实路线已开启调查，要求定位运行时守卫拒绝，并区分加载拒绝、条件未命中、主动取消和战败。重载后再尝试一次。

分别检查战前、战斗已胜尚未确认、胜利确认后、尾段结束、稳定读档和再次交互。检查两人经验、银两、草药、纸鸢旗标、ONCE、事件回执、实际领队、作用域和演员清理。禁存时不构造中断档。重复到账若被复现，仅作为当前行为的实验记录，修复时需同步调整实验断言。任何影响奖励、事件重试或内容合法性的规则均单独决策。
