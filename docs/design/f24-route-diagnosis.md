# F24.03 任务、资源与地图条件联合诊断

2026-12-31 · 基线 `c3a01370fa629b8f338a7529b7e2a5a943a82982`。承接[引擎复审候选 2](post-f23-engine-review.md)、[F22 §13](f22-nonlinear-tasks.md) 和 [F19、F20](f18-f20-engine-capabilities.md)。

## 1. 已有能力及缺口

F22 可以从任务自身的进度旗标判断阶段矛盾和部分不可达写入。StoryDiagnosis.front 可以解释眼前事件、当前任务、事务参数和障碍，scan 可以报告当前地图交互通路。它们没有提供一条能在给定事件上同时断言阶段、交易拒绝位置和具体障碍组的重放指令。若任务已进入下一阶段，仍需分清交互受阻、分支被抢占和实际支付条件不足。

## 2. 只读检查

[routeCheck 语法及结果码](engine-instruction-reference.md) · [实现](../../engine-gdx/src/test/java/com/valuetodays/rpgnext/gdx/StoryRouteCheck.java) · [实验](../../engine-gdx/src/test/java/com/valuetodays/rpgnext/gdx/StoryRouteCheckTest.java)

- 在可保存的探索时刻点名当前图的单个演员交互。按固定检查顺序输出首个阻断。复用事件条件求值器，位置依赖无法确定时保留 UNKNOWN。阶段不符时列出当前阶段、要求阶段及未完成目标。
- 从实时玩家位置出发，冻结当前占用、预留和 ENTER 区域。只有完全分隔且仅一个关闭组单独解除碰撞后能恢复安静邻格时，才指明该组及开关极性。这个假设不写旗标，也不推断打开机关的事件一定可以执行。多个候选组、仅可穿过自动触发区等情况留待重放。
- 在可直接到达的邻格投影玩家位置，复用调度器的演员分支筛选。检查末尾资源事务的 expected，再通过测试类路径调用 F19 纯准备器，报告失败操作位置、要求和当前事实。没有执行提交、发布资源或写回执。
- 不搜索全局任务解。未覆盖复合触发、其他类型动作执行结果、未来 NPC 移动、剧情选择及事务导致的队伍变化。独立增减资源动作不在事务检查范围内。测试工具和文档之外不改代码、正式内容、存档及战斗规则。

## 3. 外置隔离对照

复用 F22 显式接取的两阶段任务。完成 ALL 收集后进入 ONE 互斥分支。东线需交银两和草药，支付成功后可找搬运者开门，再找周师傅交付。费用使用独立 F19 事务，开门使用 F20 动作。分阶段任务自身仍由带完整守卫的 COMMIT_FLAGS 推进。西线由另一名演员提供。

1. 玩家领取 10 两，持有草药 2。东线收 10 两、草药 1。要求观察阶段未到、尚无银两、缴费、闭门、开门、通行、东线完成和多次读档。
2. 仅将银两费用改为 11。要求定位到 2.operation.1，核对真实交易失败、没有扣款和消耗草药、读档后仍受阻，另走西线实际完成。
3. 单独将草药费用改为 3。检查第 2 项扣费拒绝、诊断前后存档及事件历史不变、真实失败时未扣第一项费用。
4. 核对不支持的入口、错误事件、断言值、定位键和参数数量。错误应报告脚本、行号、地图与原命令。

## 4. 实验及验收证据

[PR #385](https://github.com/valuetodays/rpg-next/pull/385) 的 PR CI [#1008](https://github.com/valuetodays/rpg-next/actions/runs/52933758648) 和独立 Main CI [#1009](https://github.com/valuetodays/rpg-next/actions/runs/52934614303) 均 FULL SUCCESS。代码基线 `52db07716f2befb39eb3506efdfc22b17f7c4513`。每轮 198 XML、1000/1000（Core 419、GDX 581），零失败、错误和跳过。保留 #1005 的 996 个测试标识，新增 4 项。F15 的 205 行、F21 九组及 F23、F24.02 既有实验均与基线一致。

| 实验 | 诊断及真实执行 |
| --- | --- |
| east.story，42 步 | 第一阶段还差 probe_b，缴费要求第二阶段。进入第二阶段并领取 10 两后支付成功，剩 0 两和 1 份草药。读档后定位到 trial 组，trial_open=false 时阻挡。实际开门动作成功，再读档后为 CLEAR，交付东线，任务完成。 |
| short.story，38 步 | 持有 10 两，要求 11 两。INSUFFICIENT_MONEY 定位到 2.operation.1。实际支付失败，读档后仍有 10 两和 2 份草药，门未开。商贩默认对话被缴费事件抢占。西线交付成功，任务完成。 |
| 第二项费用不足 | 持有 2 份草药，要求 3 份。INSUFFICIENT_ITEM 定位到 2.operation.2。检查前后快照和事件历史相同。实际交易失败，银两、背包、旗标及 ONCE 完成记录均未变。 |
| 边界与错误定位 | 自动进入型入口返回 REPLAY TRIGGER。错误事件、错误结果码、定位键不符和参数缺失均在 wrong.story 第 2 行报告 M01 及原命令。 |

本批达到复审候选 2 的停止条件。少一两是这条重放在该时刻的实际阻断。其他事件、其他任务以及未来资源变化可能提供新的路径。

### CI 与制品

- PR base `c3a01370fa629b8f338a7529b7e2a5a943a82982`，head `8d71965469c58fec08c331d8ac5db9cf21f19f9b`，合并预览 `ca083d55b5dd861ebcb27822e441bd5cbdf9c5ae`。独立 push 的 base 同上，head 与 checkout 均为代码基线。逐项核对变更范围，两次各 8 个测试源文件及 2 份文档。
- plan-shadow、windows-full、scope-audit-shadow 和 build 均通过，五个 Windows 阶段全部成功，审计零错误。核对试玩隔离、内容升级与回退、原生启动器升级与回退、Unicode 自检。空格及 Unicode 路径桌面启动均因 CI 缺少可用 WGL/OpenGL 驱动而 BLOCKED_ENVIRONMENT。实机验证和玩家验收仍待进行。
- 两轮制品均校验归属、大小、SHA-256 与 ZIP 完整性。逐项对比 XML，按模块、类、用例名以制表符连接、排序、逐行 LF 的 SHA-256 均为 `5fcda4d7dec9a0c0bdc67882e4abc0889616b909df03215f682f33f66144ba4b`。对照 #1005 的 24 组输出及 PR 与主线的 25 组输出，排序后仅归一化临时目录编号、StoryVerificationTest 的起止时间和执行耗时，业务输出一致。

| 制品 | PR CI #1008 | Main CI #1009 |
| --- | ---: | ---: |
| ci-scope-audit | 18317750661 | 18317457133 |
| ci-scope-plan | 18317640353 | 18317875004 |
| native-content-evidence | 18317392503 | 18317242954 |
| test-reports | 18316449840 | 18317715988 |
| desktop-evidence | 18316034079 | 18317287921 |
| content-update-evidence | 18315634319 | 18316817524 |

## 5. 下一候选的初查

[剧情浏览器](../../engine-gdx/src/test/java/com/valuetodays/rpgnext/gdx/StoryBrowser.java)能显示已观测完成路线和事件条件。[重放器](../../engine-gdx/src/test/java/com/valuetodays/rpgnext/gdx/StoryReplay.java)已有文件名、行号、地图和失败命令。纸鸢已有 [kite.story](../../engine-gdx/src/test/resources/f13/kite.story) 可直接复用。仓房战前已有检查点 08，但它来自 full 路线，不能代表四个调查组合。后续优先评估从事件详情定位到可运行样例及其前提，避免重复实现重放或自动猜测路线。此项仅做源码初查，尚未实现新的浏览器入口。
