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

## 3. 实验结果

同一份外置包起点为两人经验各 0、0 两、草药 2。下表按「每人累计经验 / 银两余额 / 草药总数」记录，初始草药也在总数内。所有组均通过内容加载、实际进入战斗并获胜。尚未确认胜利时仍为 0 / 0 / 2。首次确认奖励后仍在剧情对白中，禁止存档，再次调用确认接口被拒绝。

| 战后路径 | 首次结束及读档 | ONCE / 取得纸鸢 | 重入结果 | 第二次读档 |
| --- | --- | --- | --- | --- |
| 原尾段 | COMPLETED，20 / 7 / 4 | 是 / 是 | 交互不再启动该事件 | 无第二次结算 |
| 新增确认，先取消 | CANCELLED，20 / 7 / 4 | 否 / 否 | 重战后同意，COMPLETED | 40 / 14 / 6，两项均为是 |
| 最终守卫被拒 | FAILED，20 / 7 / 4 | 否 / 否 | 重战后仍 FAILED | 40 / 14 / 6，两项均为否 |

三个尾段都已恢复 char_a，领队作用域为空，涉事演员退出，事件结束后允许存档。拒绝组的运行时回执定位到 investigation_open。独立的 50 步 tail-reentry.story 先取消后同意，在同一会话内检查两次战斗的两人经验、银两、草药增量，最后才存读档。重入无需先读档。每场战斗只确认一次，第二笔奖励来自第二场胜利。

### 正式内容的可达性

M04 入场的两个纸鸢旗标条件和尾段提交前提相同。M05 四条路线都要求正在调查且仓房未解决，战后对白和道具展示不改旗标。检查正式事件的写入点，铜牌、代管赔款的取得均与解决仓房一起提交。五处均没有实验插入的取消点，也未发现正常路线能产生实验中的守卫冲突。正式纸鸢战本身没有战利品，仓房战只有经验。以上证据限定在所查配置、路线和中断方式内，不保证任意移动失败、任意外置包或未来剧情都安全。

### 规则选择及影响

- 首胜记账，重入仍战。需要区分地图、事件和战斗步骤，不能仅按遭遇 ID 去重。保留战斗成本和失败风险，奖励预览、实际发放和存读档都需要识别已领取状态。
- 首胜记账，重入跳过已胜战斗。可避免重复支出，但会改变事件控制流，需要明确战前演出及战后脚本如何衔接。
- 只提示剧情作者。保持现有存档和结算行为，静态提示无法覆盖所有运行时中断，仍可通过再次胜利获得奖励。

上述实验记录研究基线的行为。重复到账不是玩法验收标准。

以上为 #381 时的历史基线。后续规则见 §5。

## 4. F24.00–01 自动化工程验收

[PR #381](https://github.com/valuetodays/rpg-next/pull/381) 的 PR CI [#999](https://github.com/valuetodays/rpg-next/actions/runs/52907120976) 和独立 Main CI [#1000](https://github.com/valuetodays/rpg-next/actions/runs/52908018672) 均 FULL SUCCESS。代码基线 `3bddd818ea02b58f407a9951480adbb37189d396`。每轮 197 XML、992/992（Core 419、GDX 573），零失败、错误和跳过。保留 #996 全部 987 个测试标识，新增 5 项。F15 的 205 行、F21 九组与既有 F23 输出保持一致。

- PR base `203448988570e135d50dfe4a7da922ea60bf528f`，head `4fbbee6c2c63eddc6c097abcf49af8f19f417ad9`，合并预览 `52c25f67e51b9919ed0670080c8b821838ebcfec`。主线 push 的 base 同上，head 与 checkout 均为代码基线。两次差异均只有本文及 BattleTailTest。
- 两次 plan、windows-full、scope-audit-shadow、build 成功，审计零错误，五阶段均成功。核验试玩隔离、内容升级与回退、原生启动器升级与回退。Unicode 自检通过。空格及 Unicode 路径的桌面启动均因 WGL/OpenGL 驱动不可用而 BLOCKED_ENVIRONMENT，实机与玩家验收未完成。
- 逐份校验制品归属、字节数、SHA-256 和 ZIP 完整性，逐项核对 XML 套件、测试标识及输出。按模块、类、用例名以制表符连接、排序、逐行 LF 的 SHA-256 均为 `64a1db31939675b3c675bba4019a9b5d297b4bc819287e77be756830e3c5c830`。

| 制品 | PR CI #999 | Main CI #1000 |
| --- | ---: | ---: |
| ci-scope-audit | 18305908859 | 18306203464 |
| desktop-evidence | 18305883911 | 18305958692 |
| test-reports | 18305529760 | 18307265316 |
| native-content-evidence | 18305194330 | 18306931201 |
| content-update-evidence | 18305194241 | 18307175219 |
| ci-scope-plan | 18304824970 | 18305972446 |

## 5. F24.02 一次性战斗首胜结算

沿用方案 A。ONCE 事件中的 BATTLE 首次胜利确认即结算。若后续取消或失败，重入仍要战斗，重战获胜不再发放经验、银两和掉落。战斗消耗、伤势和持续中毒照常保留。初次战败或逃跑不记领奖，重战逃跑也不清除已领取记录。不同事件可共用遭遇，各自结算。REPEATABLE 和 ONCE_PER_MAP_LOAD 的入场及发奖规则不变。

### 实现边界

- EventDefinition 限制一个事件最多一条 BATTLE。按地图 ID 和事件 ID 记账，另存遭遇 ID 用于加载时核对。若将来开放单事件多场独立战斗，需先引入稳定的战斗步骤标识。多阶段遭遇只有一次最终胜利。
- GameSession 在胜利确认、经验和背包准备成功后，同步提交参战状态、奖励和记录，再继续事件。银两或掉落因上限截断也算本次已经结算。重战胜利显示已领取，不显示银两上限警告，掉落预览为空。独立剧情奖励不在本次范围内。
- 永久完成的 ONCE 由原完成标记阻止重入。只把尚未完成的已领奖事件写入 GameSave.paidBattles。存在此类记录时 SaveFile 写 v7，沿用变量和习武段，增加按地图和事件排序的非空记录表。无记录时保持原有 v4/v5/v6 写入条件。旧开发档没有此记录，不推断历史胜利。未承诺跨版本兼容。
- 解码限制数量并拒绝重复键。恢复时拒绝与完成标记冲突、地图或事件不存在、事件非 ONCE、无战斗或遭遇不匹配。新游戏不沿用旧记录。结构检查无法从存档独立重建全部剧情历史。

### 回归判据

保留 §2–3 原五项测试标识，更新取消、守卫拒绝及同会话重放的第二次奖励预期。重战后两人经验应各为 20、银两 7、草药 4，战后正常完成和再次失败分别核对完成标记与存档。另测可重复战斗、共用遭遇的独立事件、无效记录与新游戏、重新计算校验和后的损坏档。正式配置、M0、战斗数值和试玩版不变。

## 6. F24.02 实验及验收证据

[PR #383](https://github.com/valuetodays/rpg-next/pull/383) 的 PR CI [#1004](https://github.com/valuetodays/rpg-next/actions/runs/52925373990) 和独立 Main CI [#1005](https://github.com/valuetodays/rpg-next/actions/runs/52926394681) 均 FULL SUCCESS。代码基线 `ebb389344afd49416942827bdf97fc9aff8e47c8`。每轮 197 XML、996/996（Core 419、GDX 577），零失败、错误和跳过。保留 #1000 的 992 个测试标识，新增 4 项。F15 的 205 行、F21 九组及 F23 既有实验均与基线一致。

本轮沿用 §3 的外置包起点和统计方式，数字依次为每人累计经验、银两余额、草药总数。

| 路径 | 首次胜利后 | 重入再胜后 | 事件及读档 |
| --- | --- | --- | --- |
| ONCE 正常完成 | 20 / 7 / 4 | 无重战 | 完成标记阻止重入，无额外记录 |
| ONCE 先取消再同意 | 20 / 7 / 4 | 20 / 7 / 4 | 取消后读档保留记录，完成后只留 ONCE |
| ONCE 最终守卫两次拒绝 | 20 / 7 / 4 | 20 / 7 / 4 | 两次均未完成，二次读档仍保留记录 |
| REPEATABLE 两次取消 | 20 / 7 / 4 | 40 / 14 / 6 | 两次均无领奖记录，第二场仍正常给奖 |

50 步同会话重放分别断言两人经验、银两和草药在第二次胜利确认时增量为零。读档重战还核对了主角的战后角色状态、零奖励预览、无掉落且不误报银两上限。共用遭遇组在隔离配置中给仓房入口和纸鸢入口指定同一遭遇，向存档放入仓房记录，实际打完纸鸢战后仍能领取纸鸢奖励，仓房记录保留。这一组没有实际通关两处事件。

验证了 v7 文件重复写入字节一致、已完成与未完成记录互斥、遭遇错配和不存在的事件被拒绝、无效恢复保留当前会话、新游戏清除记录。构造有效校验和的负数、空表、重复键和超限计数，均被读取端拒绝。旧开发档不回填首胜记录。正式内容中仍未发现 §3 的可利用路线，本次覆盖引擎允许的外置配置。

### CI 与制品

- 首轮 [#1003](https://github.com/valuetodays/rpg-next/actions/runs/52924147441) 的 head `7fd45e03cf1278009df755881bfbde174dc7e9aa`，合并预览 `65b9de192553313f9717af1c684539a47034b2e6`。197 XML 共 996 项，1 项失败。无效记录用例在构造时使用了已完成的 kite_child_request，早于预定的 restore 检查被正确拒绝。Windows 后四阶段跳过，审计及 build 失败。保留完成冲突的单独断言，另用未完成的 kite_child_return 检查非战斗事件，并补充可重复事件校验。修正提交只改 BattleTailTest。
- 通过轮 PR base `d607ebc77b0b79991ca52c992b46019bd7d98748`，head `32e1930baa982790e5a2c940a84c8baaebe9c4e6`，合并预览 `e4a39b89f9e0db7b606582b993207290ecf10245`。独立 push 的 base 同上，head 与 checkout 均为代码基线。逐项核对变更范围，两次各 8 个文件。
- plan-shadow、windows-full、scope-audit-shadow 和 build 均通过，五个 Windows 阶段全部成功，范围审计零错误。核对试玩隔离、内容升级与回退、原生启动器升级与回退、Unicode 自检。空格及 Unicode 路径桌面启动均因 CI 缺少可用 WGL/OpenGL 驱动而 BLOCKED_ENVIRONMENT。新提示未实机目视验证，玩家验收暂缓。
- 两轮制品均校验归属、大小、SHA-256 与 ZIP 完整性。逐项对比 XML，按模块、类、用例名以制表符连接、排序、逐行 LF 的 SHA-256 均为 `26a5ffae627e511579e9f8fb6986cabfd19b7130620b1e912db57fd7e4b3d440`。相较 #1000，本次对照的 20 组输出只有 BattleTailTest 按新契约变化。

| 制品 | PR CI #1004 | Main CI #1005 |
| --- | ---: | ---: |
| ci-scope-audit | 18313761242 | 18314460598 |
| native-content-evidence | 18313463508 | 18314360690 |
| test-reports | 18313402263 | 18314575276 |
| desktop-evidence | 18313189058 | 18312779400 |
| content-update-evidence | 18312574856 | 18313674004 |
| ci-scope-plan | 18312059326 | 18312519368 |
