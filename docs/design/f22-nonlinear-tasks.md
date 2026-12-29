# F22 非线性任务设计与验证

## 1. F22.00–01 原型阶段边界

F22.00–01 非线性任务设计与隔离原型，见 docs/design/f22-nonlinear-tasks.md。新增 Core 7 项，双轮 FULL 验收见 §4。仅测试源集，不改变正式任务、存档、指令或战斗规则。

输入 main `dd7a965cdf0b6d662a8495882d5b44a24a965efa`，最近 FULL #893。现有 [StoryJournal](../../engine-core/src/main/java/com/valuetodays/rpgnext/core/content/StoryJournal.java) 按起始和步骤旗标推导 NOT_STARTED、ACTIVE、COMPLETE，拒绝跨步。[GameSession](../../engine-core/src/main/java/com/valuetodays/rpgnext/core/content/GameSession.java) 从同一日志生成目标，恢复时先迁移旗标再验证状态。TASK_STAGE 表示当前待完成步骤，TASK_STATE 只有原三态。现行逻辑继续适用于线性任务，不能直接取消跨步检查来支持并行目标。

本阶段研究的是**阶段内并行，阶段间有序**。例如先取得两条线索，顺序不限，再从两条路线中选择一条，最后交付。分支可以通过已有 when 条件安排不同事件，汇合后进入共同阶段。暂不设计任意循环任务图、自动发奖或跨任务级联。以下均为候选契约，不能据此编写正式配置。

## 2. F22.01 可执行契约

[TaskStages](../../engine-core/src/main/java/com/valuetodays/rpgnext/core/content/TaskStages.java) 和[测试](../../engine-core/src/test/java/com/valuetodays/rpgnext/core/content/TaskStagesTest.java) 只在测试源集中。以旗标为唯一持久事实，没有第二套任务进度。未声明起始旗标表示默认开始，未声明失败旗标则无失败入口。任务内起始、失败及所有目标旗标必须非空且互异。

| 阶段 | 满足条件 | 已写入的目标 |
| --- | --- | --- |
| ALL | 全部完成 | 可以任意顺序，也可在一次提交中完成多项 |
| ANY | 至少一项 | 同一次提交可满足多项 |
| ONE | 恰好一项 | 同时满足两项或直接换路均拒绝 |

仅 ACTIVE 返回从 1 起的当前阶段和按声明顺序排列的待完成目标。其他状态无待办。缺失旗标等同 false。状态检查与变化检查分开，读档能校验结果，无法由一张快照证明历史操作合法。

- 开始、推进、失败各自独立提交。只允许推进当前阶段。已经关闭的阶段不再补写目标，包括 ANY 其余选项。目标应使用任务专属旗标，避免锁死其他剧情。
- 失败只从进行中显式进入，保留已完成事实，不允许同批推进。失败与完成互斥。终态不再推进，无关旗标变化与重复读取不产生副作用。战败、逃跑和取消不自动判定任务失败。
- 拒绝清除进度、改选互斥分支及回退到前一阶段。读回旧存档整体快照属于恢复。若将来需要失败重试或放弃重接，须另定已消耗物品、已发奖励、ONCE 历史和任务目标的处理方式，不做隐式退款或复活。

## 3. 验证与接入顺序

测试用七位掩码从低到高依次为 start、a、b、east、west、done、failed。验证全部 128 种组合经现有 SaveFile 写入再读取，比较完整 GameSave 后再调用候选校验。预期 15 个可接受快照（未开始 1、进行中 6、失败 6、完成 2）。对 15 × 15 个有向状态对逐一对照手写边表，预期 16 条前进边、15 条不变边。另测 ANY、多目标顺序、错误定义和原版线性任务。使用 `./gradlew :engine-core:test --tests '*TaskStagesTest' --tests '*StoryJournalTest'`。这不代表生产 GameSession 已支持新任务。

| 阶段 | 接入条件及验证 |
| --- | --- |
| F22.02 定义与外置加载 | 优先从可选支线入手，保留旧格式，拒绝新旧定义混写、未声明旗标、障碍旗标及冲突写入。验证加载失败不污染当前内容 |
| F22.03 会话与持久化 | 梳理全部写入口，在提交之前验证前后状态，失败不得留下部分奖励或历史。当前版本实际存读档覆盖分支、失败和损坏状态，主线不得因失败失去结束路径 |
| F22.04 投影与工具 | 明确 TASK_STATE、TASK_STAGE、未完成目标列表、任务日志、依赖审查、重放与手册的一致语义。现有条件不能静默改变含义 |
| F22.05 隔离验收 | 覆盖两种顺序、互斥、失败、拒绝回退、读档重试、奖励一次性和旧包完整回归。正式启用与玩家验收单列 |

本次按用户同意继续时的推荐方案推进，范围见 §5。当前不修改 v22、综合试玩版、战斗公式、图片和延期项。

## 4. F22.00–01 工程验收

F22.00–01 [PR #332](https://github.com/valuetodays/rpg-next/pull/332) 已合并，[PR CI #896](https://github.com/valuetodays/rpg-next/actions/runs/52492836957) 和独立 [Main CI #897](https://github.com/valuetodays/rpg-next/actions/runs/52493761014) FULL SUCCESS。main `3f61e7d3a86528d5a2c6b7b126735e472ac1c627`，两轮各 178 XML、857/857（Core 377、GDX 480），零失败、错误及跳过。保留 #893 全部 850 个标识，新增 7 项。F15 205 行排序后相同，F21 九组输出保持一致。plan、五阶段、audit、build 和生产 GDX JAR 隔离检查通过，errors=[]。Unicode 自检通过，桌面启动因缺少 WGL/OpenGL 而 BLOCKED_ENVIRONMENT，未进行玩家验收。

两轮 TaskStagesTest 的 XML 均记录 128 份临时快照成功往返，原型校验 15 份有效、113 份无效。225 对状态变化接受 31 对（16 对推进、15 对不变），拒绝 194 对。拒绝发生在候选任务语义检查中。未验证生产会话接入，未新增外置指令。

base dd7a965cdf0b6d662a8495882d5b44a24a965efa，head a992b2ed798ae9d6f57c9cc581a6514fe7afaf9c，preview 1aa96e17daa2187d7c53f73c2c072ae91bf9f803。按 XML / plan / audit / desktop 顺序，PR 18132971946 / 18132147453 / 18133360935 / 18132118557，Main 18132044538 / 18133217380 / 18133607226 / 18132987449。两轮均校验 SHA-256 并独立执行 F21.09 检查器。

## 5. F22.02 外置定义与受保护的写入

F22.02 外置分阶段支线加载与写入校验。主线保留线性流程，支线可显式失败，互斥选择只可读旧档改选。实测见 §6。

原型移入生产 Core，保留 7 项枚举测试。沿用 GameSession 读档日志校验，不增加存档字段。仅支线可用 stages。可选 failure 只接受显式失败，不能重接。失败或互斥确认后只能恢复整份旧存档。详见[手册](engine-instruction-reference.md)。

每个写事件用完整 expected 和同值 conditions 声明前置状态。加载时验证提交前后状态，GameProgress 在提交前再核对守卫。仅允许末尾 COMMIT_FLAGS，之前仅可 SAY。禁止同时写其他旗标、直接发奖、共用日志物品、迁移、障碍或其他任务的旗标。一个阶段可同时完成多项。完整守卫配置量随并行目标增长，适合小型支线。存在写者不保证全部路线可达。

隔离副本验证两种收集顺序、两条路线、失败、重载与无效配置。不改 v22、综合试玩版或战斗数据。依赖分析与全链审查仍需后续核对。

## 6. F22.02 工程验收

F22.02 [PR #334](https://github.com/valuetodays/rpg-next/pull/334) 已合并，[PR CI #900](https://github.com/valuetodays/rpg-next/actions/runs/52500755067) 与独立 [Main CI #901](https://github.com/valuetodays/rpg-next/actions/runs/52501608351) FULL SUCCESS。main `aff9ab6b345382b32e161827de08972d464315cc`。每轮 178 XML、860/860（Core 377、GDX 483），失败、错误和跳过均为零。保留 857 个既有测试标识，新增 3 项。F15 排序后 205 行一致，F21 九组输出一致。Unicode 通过，WGL/OpenGL 缺失导致桌面启动 BLOCKED_ENVIRONMENT，未进行玩家验收。

base 6b0733c956b96d92896fd058e9eb10647d6028b8，head b474eb3bb8dac781cfde5053cb18fd5f1a9eaa9d，preview b219da6574f5a58d5cf7305d6496b6e808a09c3f。两轮已核对 plan 变更路径及提交、五阶段、audit errors=[]、生产 GDX JAR 隔离和 F21.09 检查器。按 XML / plan / audit / desktop 顺序，PR 18136227157 / 18136242334 / 18135918674 / 18136805725，Main 18137085814 / 18135004632 / 18137361056 / 18134649912。下载后逐份核验 SHA-256。

plan 共 11 个路径，TaskStages 从测试源集移入生产源集按删除和新增计。三个新增回归均在 StoryVerificationTest 中，XML 数保持 178。

## 7. F22.03A 恢复前验证任务历史

F22.03A 在恢复会话前校验分阶段任务的旗标与 ONCE 历史。新增 3 项 GDX 回归，两轮 FULL 结果见 §8。

旗标组合合法仍可能无法继续，例如已消费 ONCE 写事件但遗失目标旗标。每条已验证的提交只新增目标旗标，按前置真值数量排序即可沿定义中的边从空集推进，无需枚举全部旗标组合。每个可达状态记录路径覆盖的最多已完成 ONCE 写者数。只放行能解释全部本任务 ONCE 记录且到达保存状态的路径。可重复和每次入图一次的写者不要求永久记录。只检查本任务投影，不推断其他任务、场景、背包或玩家实际操作顺序。

隔离包覆盖磁盘损坏档（缺失、多余、互斥前置、丢失旗标、双选、完成兼失败）、拒绝后原会话快照、旧档改选及三种重复策略。保持当前存档结构。奖励原子性、工具投影和综合验收另行核查。

## 8. F22.03A 工程验收

F22.03A [PR #335](https://github.com/valuetodays/rpg-next/pull/335) 已合并，[PR CI #902](https://github.com/valuetodays/rpg-next/actions/runs/52502651372) 与独立 [Main CI #903](https://github.com/valuetodays/rpg-next/actions/runs/52503453245) FULL SUCCESS。main `9ec2617e8ac96152e902909c73f946cfa6020698`。每轮 178 XML、863/863（Core 377、GDX 486），失败、错误和跳过均为零。保留 860 个既有测试标识，新增 3 项。F15 排序后 205 行一致，F21 九组输出一致。Unicode 通过，WGL/OpenGL 缺失导致桌面启动 BLOCKED_ENVIRONMENT，未进行玩家验收。

base aff9ab6b345382b32e161827de08972d464315cc，head 8ec5eab240a5ab662539e86eb76aa96b400e101c，preview 8c7a9f86b3fea3993382b64c57633e6a037c9696。两轮已核对 plan 变更路径及提交、五阶段、audit errors=[]、生产 GDX JAR 隔离和 F21.09 检查器。按 XML / plan / audit / desktop 顺序，PR 18137930562 / 18137501000 / 18137406647 / 18136599100，Main 18136657924 / 18138115192 / 18138106339 / 18138275323。下载后逐份核验 SHA-256。

验证范围为 GameSession 同版本存读档及任务状态投影。六份逻辑损坏档均在替换会话前被拒绝。读回选择前的完整旧档后可以改选，旧路线的完成记录不残留。没有新增正式支线、发奖指令或存档字段。

下一步 F22.03B 复核写入失败时的资源和事件历史，随后按 §3 继续工具投影与隔离全链验收。正式内容 v22、chapter-01-integrated-01 和战斗公式保持原状。

## 9. F22.03B 奖励边界及 F22.04A 依赖与重放

任务进度写入保持单一职责。TaskStages.validateWriters 利用 writtenFlags 识别直接写入、选项子动作、资源守卫与 NPC 过图写入，仅放行独立的终止 COMMIT_FLAGS，其他动作仅可 SAY。障碍旗标在内容构建时隔离。GameProgress 先校验 expected 并预检投影再发布。事件失败保留 FAILED 诊断，不应消耗完成记录。

隔离包用独立 ONCE 事件读取 TASK_STATE:probe:COMPLETE，GAIN_MONEY 使用独立领取旗标。溢出时检查银两、背包、角色、旗标、永久与当次入图历史、成功回执。读回领取前正常快照后发放一次，再次存读档后重访。另将推进动作替换为直接带奖励的写入，要求加载拒绝。任务完成与领取是两个提交，领取失败不回退已完成任务。未引入自动发奖。

StoryIndex 对任务条件补齐失败来源。依赖为保守集合，不断言每条边都可达。重放新增 pending 指令，按声明顺序核对目标，含失败和完成后的空列表。后续继续核查浏览器、调试和内容审查。正式内容与战斗数值不变。

## 10. F22.03B / 04A 工程验收

F22.03B / 04A [PR #337](https://github.com/valuetodays/rpg-next/pull/337) 已合并，[PR CI #906](https://github.com/valuetodays/rpg-next/actions/runs/52521389773) 与独立 [Main CI #907](https://github.com/valuetodays/rpg-next/actions/runs/52522679732) FULL SUCCESS。main `1dc46c13d00d9153d83a96b29de75ba4f199ebf9`。每轮 178 XML、866/866（Core 377、GDX 489），失败、错误和跳过均为零。保留 863 个既有测试标识，新增 3 项。F15 排序后 205 行一致，F21 九组输出一致。Unicode 通过，WGL/OpenGL 缺失导致桌面启动 BLOCKED_ENVIRONMENT，未进行玩家验收。

base db8d8b7b7ba922a94d20b96f0634d54e5c122d6c，head 383cfd59bdb0cc7ed808e37ceab173d1c769c674，preview 2dca84bf3386d7b77cbd716b0b1bb77c9d85be95。两轮已核对 plan 变更路径及提交、五阶段、audit errors=[]、生产 GDX JAR 隔离和 F21.09 检查器。按 XML / plan / audit / desktop 顺序，PR 18145421948 / 18143864786 / 18145900476 / 18144664063，Main 18146395983 / 18146040219 / 18144448953 / 18146470665。下载后逐份核验 SHA-256。

## 11. F22.04B / 05 工具与隔离综合回归

浏览器按阶段展示有序目标和规则，失败旗标可追查。调试面板读取实际状态、当前阶段与待完成旗标，零表示无活跃阶段。审查从空旗标集合沿已声明的任务写入推进，对可达的活跃状态若无非失败出口给出 NO_PROGRESS。忽略其他任务、物品、地图及场景条件，不能证明完整剧情可达。只遍历已声明的提交和到达的状态。

综合用例覆盖两种收集顺序与两条互斥路线的四种组合、磁盘重载后领取、ANY 两条替代路线、拒绝回退、删除一条顺序所需的写入后定位断点、面板只读及支线失败后走完第一章再读结局档。沿用隔离内容，不改 v22、综合试玩版或正式数值。

## 12. F22.04B / 05 工程验收与阶段结论

F22.04B / 05 [PR #338](https://github.com/valuetodays/rpg-next/pull/338) 已合并，[PR CI #909](https://github.com/valuetodays/rpg-next/actions/runs/52524947671) 与独立 [Main CI #910](https://github.com/valuetodays/rpg-next/actions/runs/52525759506) FULL SUCCESS。main `0246de12e657c33df6480c51fad2eaef4845c0ae`。每轮 178 XML、871/871（Core 377、GDX 494），失败、错误和跳过均为零。保留 866 个既有测试标识，新增 5 项。F15 排序后 205 行一致，F21 九组输出一致。Unicode 通过，WGL/OpenGL 缺失导致桌面启动 BLOCKED_ENVIRONMENT，未进行玩家验收。

base 1dc46c13d00d9153d83a96b29de75ba4f199ebf9，head ae89d836fc98dc52c01252e06a205046de55953a，preview 5fa4cfd5c9ca72b48edaacc8e727df043e0f2aeb。两轮已核对 plan 变更路径及提交、五阶段、audit errors=[]、生产 GDX JAR 隔离和 F21.09 检查器。按 XML / plan / audit / desktop 顺序，PR 18145468887 / 18145972424 / 18145024439 / 18146248741，Main 18148275504 / 18147150377 / 18147890077 / 18146996366。下载后逐份核验 SHA-256。

首次 [PR CI #908](https://github.com/valuetodays/rpg-next/actions/runs/52523895178) 在 stagedBrowserAndLiveFactsPreserveGroupingAndOrder 失败。XML 记录 TriggerFact.Interaction 拒绝非相邻目标。测试改为读取刚交谈的相邻 NPC，保留相邻校验和全部断言。仅以修正后的 #909 和独立 #910 为验收依据。

F22.00–05 自动化工程验收完成。以 #893 的 850 项为起点，依次增加 7、3、3、3、5 项。隔离包实测两种收集顺序与两条路线的四种组合，任务失败后走完第一章并重读结局档，未领取奖励。验证了 ALL、ANY、ONE、拒绝回退、旧档改选、领取失败与成功、重访不重复发放、缺少第二顺序时定位到 probe_b。当前版本存档沿用原字段。保留旧任务和正式内容，未向 v22 或综合试玩版加入测试任务。

NO_PROGRESS 仅检查任务自身推进，其他条件仍可能影响真实可达性。调试面板和浏览器验证限于只读数据及 HTML 输出。未验收桌面显示、玩家体验或正式剧情接入。不发布 RC2，不关闭反馈 Issue，图片和其他延期项保持暂停。

## 13. F22.06 分阶段支线的条件与可达性复核

分阶段任务写入已要求 expected 覆盖本任务全部旗标，故可以确定提交前的状态和阶段。如果同一事件的直接 TASK_STATE 或 TASK_STAGE 要求本任务具有另一状态或阶段，加载时拒绝，并输出事件、任务和条件。只检查当前写入的任务。其他任务、when 内嵌分支和动态资源条件不能据此判定。

NO_PROGRESS 检查可到达的活跃状态是否还有非失败出口。新增 UNREACHABLE_TASK_WRITER 反查每个写入事件的前置状态是否从空集可达。沿用原审查遍历，按事件键排序报告。例子为移除先取乙的入口，保留先甲后乙的完整路线，此时仅在已取得乙后才能触发的取甲事件没有入口。另一条路线仍可完成，所以该项仅作诊断。

隔离回归覆盖三种矛盾条件、显式接取且无失败旗标的任务从未开始到完成的多次磁盘存读档、缺失入口的精确定位及剩余路线通关。正式 v22、综合试玩版、战斗参数和存档格式保持原状。

## 14. F22.06 自动化工程验收

F22.06 [PR #340](https://github.com/valuetodays/rpg-next/pull/340) 已合并，[PR CI #913](https://github.com/valuetodays/rpg-next/actions/runs/52532014211) 与独立 [Main CI #914](https://github.com/valuetodays/rpg-next/actions/runs/52533016063) FULL SUCCESS。main `d1613f24a49f120a03b96a8428ed6583a15c24bf`。两轮各 178 XML、874/874（Core 377、GDX 497），零失败、错误及跳过。保留 #910 全部 871 个标识，新增 3 项。F15 205 行排序后相同，F21 九组输出保持一致。Unicode 自检通过，桌面启动因 WGL/OpenGL 缺失而 BLOCKED_ENVIRONMENT，未进行玩家验收。

base 707d3c845707a2b934e2a421b239f7cc1ca1b283，head 96a50cfa942650c8898388634f97d00e114c7432，preview efce52cd1ba5d1529c799b38df0e95da6ed803e3。两轮 plan 8 个路径、提交与事件匹配，五阶段、build、生产 GDX JAR 隔离和 F21.09 检查器通过，audit errors=[]。按 XML / plan / audit / desktop 顺序，PR 18149980631 / 18149501013 / 18149860838 / 18148083541，Main 18149877632 / 18149831747 / 18149543674 / 18149259218。下载后逐份核验 SHA-256。

两个测试集的标识完全一致。StoryVerificationTest 新增 stagedWriterRejectsContradictoryDirectTaskConditions、stagedExplicitStartAndNoFailureRoundTripWithDirectConditions、unreachableWriterReportedEvenWhenAnotherRouteCompletes。实测显式接取前后、分步推进和选路完成均可存读档。缺失先取乙入口时，仅报告 M01/probe_a2 前置状态不可达，先取甲仍可完成。

仅校验本任务写入前的直接条件及本任务进度图。其他任务、资源、地图和 when 分支仍需实际重放验证。未改变正式 v22、综合试玩版、战斗数值或存档格式。
