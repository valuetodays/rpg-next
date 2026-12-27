# F12 · 剧情编排与内容生产工具

2026-12-27。承接 [F11](f11-playtest-and-content-quality.md)，main 4beb4143，最近 FULL #703 为 644/644，归档 #705 DOCS。玩家授权实施以下六项，并要求支持由主角实际穿戴或背包持有决定的事件。第一章及 F11 集中试玩继续暂缓。

## 原则

以真实加载器、内容包和运行时为准。剧情事件使用地图 ID 与事件 ID 组成的键。内容工具仅在开发类路径运行，不增加游戏运行依赖。产物本地生成、离线只读，不上传母稿、候选和 ZIP，不生成第二章。保持正式 v22、综合试玩标识、战斗规则、存档格式和原有启动入口。保留交易与当铺、村西出口、轻功、正式美术迁移、RC2 等延期决定。

## 顺序、交付与验收

1. **F12.01 指令盘点和条件扩展**。逐项比对解析器与指令手册，区分内部动作、外部写法和历史能力。记录参数、组合、示例与保存语义，增加源码与文档一致性检查。完成下列新增条件，用真实内容夹具验证解析、错误拒绝、分支、提示、装备变更与读档。
2. **F12.02 事件索引**。从实际内容源构建地图、NPC、事件、触发器、条件、动作和对白索引，保留原始 ID 和顺序。支持按地图、演员、事件和标记定位，核验与运行时目录逐图一致。
3. **F12.03 依赖分析**。区分标记读写、真假要求、角色及物品前置、转场和剧情续接。支持双向追查。多来源和可选分支不得误作全部必须完成。静态关系图只表示可能依赖。
4. **F12.04 逻辑审查**。复用原有严格加载验证。补充条件冲突、无已知来源、无人读取、潜在循环、NPC 生命周期、物品来源、分支竞争、重复奖励和缺少后续等诊断。确定性错误带位置并失败，不能静态证明的风险仅提示。用正负例区分真实错误、可选路径与外部来源。
5. **F12.05 剧情覆盖和多路线回归**。复用真实输入通关与读档，记录实际访问的地图、NPC、事件、分支、任务阶段、战斗及恢复点。列分子、分母、未覆盖项与路线范围。无适用对象时明确标记，不将指令出现或测试数量当作执行。补足顺序、可选支线和主线线索的差异。
6. **F12.06 离线浏览器**。提供单命令生成的本地 HTML，支持筛选、事件详情、对白、依赖、审查和覆盖定位。无服务器、外部脚本和编辑写回。验证转义、可导航性及产物与实际数据一致，给出使用说明。桌面实机体验另记。

## 新增事件条件 · 玩家要求

- `ifequip sword11` 表示永久主角当前装备槽中存在该装备。按实际 heroGrowth 身份读取，地图领队、临时演员和同伴装备均不能替代主角。sword11 是示例 ID，不为示例添加正式道具。未知装备或非装备拒绝加载。
- `ifitem sword11` 表示共享背包中至少一份，复用 ITEM_AT_LEAST 语义。已经装备的部分不再计入背包。数量、低于阈值沿用原指令。剧情物品仍按原任务标记判断。
- 两条件可独立使用，分号组合沿用 AND。同件物品穿戴一件且背包另有一件时两者都为真。只读、不消耗、不修改 ONCE。缺少所需上下文时不触发。加载、运行时调度、事件发现和提示使用一致契约，存读档后由真实状态重新计算。
- 不改变现有角色、剧情和数值。验证条件不满足时普通分支可继续、装备和卸下后的动态变化、背包阈值及同伴隔离。

## 门禁

按顺序交付关联增量。计划先文档 PR，随后每个工程 PR 必须核对准确 head、base、合并预览、FULL、审计与实际 XML。合并后确认 push 对应的 Main CI 再推进，纯文档沿用 DOCS。保留现有测试和保护规则。更新 AGENTS、PROGRESS、指令参考和本页。无须逐项实机验收，未实际验收的反馈不关闭。

## F12.01 实施

计划 #245 合并于 29bb5556（PR #706、Main #707 DOCS 成功）。[当前指令手册](engine-instruction-reference.md)列出 5 个触发、11 个条件、39 个动作关键字。用 JUnit 比对 ContentLoader 各解析段的关键字与文档首表，保留历史清单。配置示例为 `conditions=ifequip sword11` 与 `conditions=ifitem sword11`，另支持 `IFEQUIP:sword11`、`IFITEM:sword11`。对无资源快照的旧调用保持安全拒绝。

隔离测试在正式包副本添加周师傅对白，实际走近交互、换装、读档与卸下；另用布衣验证同伴穿戴不算主角，背包副本与穿戴可同时满足。错误引用、非装备及错误参数拒绝。正式内容未添加 sword11。

## F12.02–04 事件查询、依赖与诊断

F12.01 #246 合并于 5de951a1（PR #708 / Main #709 FULL，XML 均为 649/649、审计无错误）。在仓库根目录 Git Bash 执行，首次含编译预计 15 秒至 2 分钟。

```bash
./gradlew storyAudit
```

默认正式包。查询首次诊脉设置的标记用 `./gradlew storyAudit --args="- child_helped"`。第一个参数也可替换为外置 content-pack 目录。第二个参数为区分大小写的子串，可用地图、事件、NPC、标记、物品、对白等。结果包含事件前置、提交守卫、动作、读写和 IN / OUT。选项按“动作序号.选项 ID.子序号”展开，并行按“动作序号.parallel.子序号”。中文发言名不推断为角色身份。

- 同值写入到读取连线，标记假值还可能来自初始缺省。明确转场续接使用 map/nextEvent。普通转场目的地保留在动作中。边只表明可能有关联；多个写入者不等于同时必需，分支、覆盖写和先后顺序需结合实际运行。
- 原有加载失败、同一事件标记或队员条件矛盾、钱和物品阈值空区间为错误。穿戴条件与背包条件分开计算。
- SOURCE、UNUSED、CYCLE、NPC、ITEM、PRIORITY、REWARD、FOLLOWUP 仅作排查提示。覆盖章内事件写入、任务与在场条件、初始物品和可见获取来源、同优先级同条件竞争、奖励重复及任务步骤写入。未建模跨章导入、全部时序和动态分支可达性。循环不证明死锁，无本章读取不代表可删。禁止据此自动改剧情。

## F12.05 业务覆盖口径

#247 合并于 5d770845，PR #710、Main #711 FULL 各 653/653，审计无错误。正式和综合包分别扫描到 131 个事件、255 条静态关系及 13 条复查提示。白沿草 5 条循环包含 waiting_inside 恢复假值和初始缺省值，仓房及调查 5 条循环包含战前、战后可选线索。不能据此判为死锁。另有 M03/npc_liuqinghe_treated 与 M05/npc_shortknife_defeated、npc_club_defeated 三处触发资格和演员在场标记相反。保留原对白与剧情，列作可达性复查，未作为正式缺陷处理。

在正式 v22 的实际加载结果上执行 8 条独立通关路线。四条无支线分别使用无、仅码头、仅药铺和双线索；三条先后次序为纸鸢→家书→白沿草、白沿草→纸鸢→家书、家书→纸鸢→白沿草；综合路线另做九个真实剧情存读档。使用原测试驱动及其断言，重放期间仅在测试类路径观察。未将综合试玩包的 C3 差异混入正式版覆盖，也不将其他未观测测试的结果推算进来。

- 地图按逻辑地图 ID 去重；NPC 按声明 ACTOR 触发的地图与局部演员去重，仅记实际交互完成。
- 事件按地图与事件 ID 去重，只记调度器 COMPLETED，取消、失败和仅进入不算。切图读取上张地图的收尾记录。对白按 CONFIRM 的确认/取消、CHOICE 选项与取消计，按实际动作回执记录。
- 任务按 task/完成步骤标记计，取事件完成时观测到的进度；战斗按事件与遭遇 ID 计，实际进入 BATTLE 才记。存读档只数 F11 的 02–10 读回及完整快照比对成功。
- 结果为这八条路线观测到的下限。调度历史为有限缓冲，未观测不能证明事件不可达。空分母显示 N/A。测试日志输出 STORY_ROUTE_PASS、STORY_COVERAGE、NOT_OBSERVED。

## F12.06 离线剧情浏览器

F12.05 #248 合并于 3104f0bf，PR #712 / Main #713 FULL 各 655/655，审计无错误。初次记录 8 张图、10/30 个可交互演员、70/131 个完成事件、3/4 个对白确认分支、24/24 个任务步骤、5/5 个战斗入口、9/9 个检查点。缺口包含纸鸢付款取消，因此在报告的综合路线中先取消、核对余额及一次性状态，再重试付款。保留原有单独取消测试。路线统计以当次实际输出为准。

在仓库根目录 Git Bash 执行，预计热缓存约 15–60 秒，冷缓存约 1–3 分钟。

```bash
./gradlew storyBrowser
```

打开终端 STORY_BROWSER 给出的路径，默认是 `engine-gdx/build/reports/story/index.html`。正式包使用内置资源，无需另取美术。报告会展示完整剧情，含剧透。文件可离线打开，clean 会清除生成目录，再运行即可重建。构建输出不提交 Git。可另用 `./gradlew storyBrowser --args="D:/trial/content-pack"` 指定已存在的外置包，输出 external.html，保留正式报告。外置包只加载、索引与分析，不假设它适用第一章通关脚本。

1. 事件与对白。按地图、演员、事件、标记或对白筛选，空格分隔词同时匹配。点击标记查看读写，点击上下游跳转。通过“只看对白和选择”略过动作明细。
2. 主线与支线。按日志的顺序显示任务目标、开始和完成标记、剧情物品取得与交出。点击追查关联事件。
3. 复查。由提示跳转事件，结合触发条件、可能写入与实际路线排查。静态分析不代替实机。
4. 路线覆盖。展开七项指标，查看实际路线，筛选未观测项，点击事件、选择或战斗返回详情。命令同时打印 STORY_ROUTE_PASS 和 STORY_COVERAGE。

页面只含内嵌样式、脚本与转义后的内容，不加载第三方资源，不写回剧本或存档。验证页面内部跳转目标、文本转义与外置包证据隔离。在托管 Windows 有 Chrome 时，用独立临时目录进行 headless DOM 回归，单独查看 STORY_DOM_PASS。该项与 LWJGL 游戏画面的桌面回执分开记录。

## 2026-12-27 工程验收

[最后代码提交 2cec4c6ec28e3b8bb716e617eb5d29d479e3a97d](https://github.com/valuetodays/rpg-next/commit/2cec4c6ec28e3b8bb716e617eb5d29d479e3a97d)。归档文档单独走 DOCS。每个工程 PR 均核对 head、base、合并预览和实际 push checkout；对应计划、审计与 required build 通过，errors 为空。表中数字来自两次 FULL 实际 XML，各次失败、错误、跳过均为零。

| 变更 | 合并提交 | PR CI | Main CI | 各次结果 |
| --- | --- | --- | --- | --- |
| [#245](https://github.com/valuetodays/rpg-next/pull/245) 计划 | 29bb5556 | [#706](https://github.com/valuetodays/rpg-next/actions/runs/52085180923) | [#707](https://github.com/valuetodays/rpg-next/actions/runs/52085272357) | DOCS |
| [#246](https://github.com/valuetodays/rpg-next/pull/246) 指令与装备条件 | 5de951a1 | [#708](https://github.com/valuetodays/rpg-next/actions/runs/52085643654) | [#709](https://github.com/valuetodays/rpg-next/actions/runs/52086252652) | 649/649 |
| [#247](https://github.com/valuetodays/rpg-next/pull/247) 索引、依赖、审查 | 5d770845 | [#710](https://github.com/valuetodays/rpg-next/actions/runs/52087155439) | [#711](https://github.com/valuetodays/rpg-next/actions/runs/52087828695) | 653/653 |
| [#248](https://github.com/valuetodays/rpg-next/pull/248) 多路线观测 | 3104f0bf | [#712](https://github.com/valuetodays/rpg-next/actions/runs/52088573629) | [#713](https://github.com/valuetodays/rpg-next/actions/runs/52089170089) | 655/655 |
| [#249](https://github.com/valuetodays/rpg-next/pull/249) 浏览器与取消付款 | 2cec4c6e | [#714](https://github.com/valuetodays/rpg-next/actions/runs/52090179292) | [#715](https://github.com/valuetodays/rpg-next/actions/runs/52090769483) | 657/657 |

#715 共 141 份 XML，engine-core 270 项、engine-gdx 387 项。相对 #703 增加 13 项，指令手册 1、物品条件 4、索引和审查 4、覆盖 2、浏览器 2。#714、#715 均实际记录 STORY_DOM_PASS 与 PLAYTEST_ISOLATION_PASS。Chrome 无头检查覆盖标记搜索、首诊跳转、仅对白、依赖跳转与覆盖缺口过滤。浏览器生成与交互已在测试中验证，未将 Gradle 启动命令或玩家电脑的实际操作当作已执行。LWJGL 桌面回执仍为 BLOCKED_ENVIRONMENT。

| 正式 v22 八条路线 | 实际观测 | 说明 |
| --- | --- | --- |
| 地图 | 8/8 | 全部到访 |
| 可交互演员 | 10/30 | 按地图局部身份统计，含场景限定演员 |
| 完成事件 | 70/131 | 61 项未观测，包含日常、补救、可选线索、调查和宝箱等 |
| 对白确认分支 | 4/4 | 结局和修理费的确认与取消。此处不包含独立小屋 |
| 任务步骤 | 24/24 | 观测到全部步骤完成标记 |
| 战斗入口 | 5/5 | 纸鸢及四种仓房线索组合 |
| 检查点读档 | 9/9 | 完整重建并继续 |

两版各 131 个事件、255 条关联、13 条静态复查提示。仓房四线索分支和白沿草均有实际通关证据；三处演员在场标记相反的对白均未在八条路线中观测到，暂不修改剧情。未观测项可在“路线覆盖”筛选，标记来源及后续可从“复查”或“主线与支线”追踪。

F11 及此前第一章人工集中体验按玩家决定继续暂缓。归档前复核 #1、#2、#13、#75–79、#118–134、#152 仍开放。未经实际确认不关闭。未动第一章正式内容、美术、存档格式和延期事项。

## F12.07 · 复查静态提示与未观测事件

以 #715 正式 v22 的 13 条静态提示、61 个未观测事件为起点。只扩展测试和开发报告，保持原有八条通关、内容规则、存档和外置包边界。使用 `./gradlew storyBrowser` 查看正式版，复查页并列显示静态提示和实际完成回执。外置包保留自身静态结果，不套用 v22 的观测。

1. 无线索路线先完成原有战斗，再回访药铺和码头，验证补查与追问，检查仓房绳结、蛛网、补给箱及读档后防重复领取，最后抵达原结局。
2. 从新游戏单独走访村民、病患、客栈及支线角色，检查跨图作息、前后对白和战斗区边界。每个片段单列来源，不计入通关条数。禁止拼标记、传送、注入背包或假造调度记录。
3. 保留审查规则，逐项核实循环提示是否有正常入口，在场冲突是否仍未触发。只认 COMPLETED 回执，地图声明、靠近和轮询均不算完成。未观测清单按事件标识回归，变化时复核实际原因。
4. 核验精确 PR、Main 的 FULL、范围审计、XML、浏览器交互和产品隔离。工程验收不替代人工体验。保持正式 v22、综合试玩版和反馈 Issue 状态。

### 复查结论与复现方法

正式版 v22 共 131 个事件。以 [Main CI #715](https://github.com/valuetodays/rpg-next/actions/runs/52090769483) 的 `NOT_OBSERVED EVENT` 为原始清单，新增观测 42 项，剩余 19 项。这里的新增指首次进入本报告的观测集合，家书旁证、修补、宝箱等已有独立测试。原通关路线继续检查结局，八个独立片段均从新游戏开始，各自以可存档状态结束。事件和交互演员按标识去重，同一世界角色在不同地图分别计数。

| 正式包指标 | #715 | F12.07 |
| --- | --- | --- |
| 完成事件 | 70/131 | 112/131 |
| 交互演员 | 10/30 | 21/30 |
| 地图、选择、任务步骤 | 8/8、4/4、24/24 | 8/8、4/4、24/24 |
| 战斗入口、检查点读档 | 5/5、9/9 | 5/5、9/9 |

从仓库根目录运行 `./gradlew storyBrowser`，打开 `engine-gdx/build/reports/story/index.html`。在“复查”看每条提示的完成路线，点事件看条件与关联。在“路线覆盖”仅看未观测项，按下表复核。自动回归可执行 `./gradlew :engine-gdx:test --tests '*StoryCoverageTest'`，原始记录见测试 XML 的 `STORY_ROUTE_PASS`、`STORY_PROBE_PASS`、`STORY_REVIEW` 与 `NOT_OBSERVED`。

#### 13 条静态提示

正式与综合包各有 10 条 CYCLE 和 3 条 NPC。下列动态证据仅来自正式包。静态检查保留全部提示，不降低规则等级。

| 组别 | 事件 | 解释与证据 |
| --- | --- | --- |
| 白沿草循环 5 | `M01/q02_start`、`M03/q02_confirm`、`M01/q02_clue`、`M04/q02_collect`、`M03/q02_deliver` | 领取要求妇人未进店，初始即满足该项。领取时将 q02_customer_waiting_inside 置真，交付后复位。复位形成静态回边，首次领取无需先交付。medicine-first 等路线实际完成五步。 |
| 仓房循环 3 | `M05/warehouse_battle_both`、`M05/warehouse_battle_dock`、`M05/warehouse_battle_pharmacy` | both、dock、pharmacy 分别在战前取得对应线索，战斗无需战后补查。 |
| 补查循环 2 | `M03/pharmacy_evidence_after`、`M04/dock_evidence_after` | none 先完成 warehouse_battle_none，再补查两处。区域事件按队列执行，补查写入标记后同次交互的追问也完成。 |
| 在场冲突 3 | `M03/npc_liuqinghe_treated`、`M05/npc_shortknife_defeated`、`M05/npc_club_defeated` | 前者要求 child_helped 为真，后两者要求 warehouse_resolved 为真，对应演员在场却要求这些标记为假。三者均无完成回执，保留为内容复核项。 |

10 个循环节点各有可执行路径。该证据只回答是否存在一条完成路线，未证明任意选择顺序都能完成。以下两表按事件 ID 分割原 61 项，和上面的静态提示有交集，不重复累计。

#### 42 项新增观测

| 来源 | 数量 | 事件 | 复现场景 |
| --- | --- | --- | --- |
| 村中走访 | 11 | `M01/net_mender_chat`、`M01/npc_aunt_default`、`M01/npc_kite_child_default`、`M01/npc_net_mender_default`、`M01/npc_porter_default`、`M01/npc_q02_clerk_default`、`M01/npc_q02_customer_default`、`M01/npc_zhou_default`、`M01/porter_chat`、`M08/npc_elder_default`、`M09/npc_equipment_vendor_default` | 调查开始前与村民交谈。补网人、脚夫和屋内老人先说一次性对白，再次交谈才会说日常对白。绕到装备铺柜台后与店主交谈。 |
| 诊脉与雨夜 | 7 | `M02/npc_innkeeper_after_rescue`、`M02/npc_liuqinghe_default`、`M02/rest_inn`、`M03/npc_child_family_default`、`M03/npc_child_family_treated`、`M03/npc_fever_child_default`、`M03/npc_fever_child_treated` | 分别在诊脉前后与孩子及家人交谈，从柜台打开药铺商店。以演员触发首诊，雨夜前与柳交谈，救人后、问询前找老板，再免费休息。 |
| 伙计跨图 | 2 | `M02/npc_waiter`、`M07/npc_waiter` | 在客栈交谈，等待伙计按日常路线离开，再进后厨与同一世界角色交谈。 |
| 家书旁证 | 3 | `M01/npc_elder_default`、`M01/q03_porter_clue`、`M02/q03_innkeeper_clue` | 接信前先向脚夫与客栈老板询问，再找已出门的老人。 |
| 白沿草候诊及送药回访 | 3 | `M01/npc_q02_clerk_delivered`、`M01/npc_q02_customer_delivered`、`M03/npc_q02_customer_inside_default` | 领任务后在药铺找到妇人。另一片段交药致谢后再找村中两人。 |
| 纸鸢与修补 | 8 | `M01/npc_aunt_kite_repair_arranged`、`M01/npc_aunt_medicine_sent`、`M01/npc_aunt_medicine_waiting`、`M01/npc_kite_child_found`、`M01/npc_kite_child_returned`、`M01/npc_kite_child_waiting`、`M01/npc_zhou_kite_repair_paid`、`M01/npc_zhou_medicine_received` | 分开核对领取、取回、归还、送药、回报、付费和告知以后的对话窗口。修理后剩 3 两。 |
| 仓房外围 | 1 | `M05/npc_club_default` | 持棍男子位于战斗区边缘。从区外对话，核对尚未完成战斗。 |
| 无线索通关回访 | 7 | `M03/pharmacy_evidence_after`、`M03/pharmacy_evidence_followup`、`M04/dock_evidence_after`、`M04/dock_evidence_followup`、`M05/broken_cobweb`、`M05/rope_knot`、`M05/warehouse_supply_chest` | 战后在药铺、码头各交互一次，补查和追问依次完成。检查绳结和蛛网，开箱获得一份金疮药，落盘读档后再次交互未重复发放，随后通关。 |

#### 19 项仍未观测

| 原因 | 数量 | 事件 | 证据与处理 |
| --- | --- | --- | --- |
| 在场条件相反 | 3 | `M03/npc_liuqinghe_treated`、`M05/npc_club_defeated`、`M05/npc_shortknife_defeated` | 对应 3 条 NPC 提示。首诊和仓房战后演员已退场。保留提示，后续决定应否改为离场前对白或清理冗余定义。 |
| 仅在演出中出现 | 4 | `M01/npc_liuqinghe_default`、`M02/npc_messenger_default`、`M04/thug_default`、`M08/npc_liuqinghe_default` | 在场配置为 SCENE_ONLY。演出占用输入，不能据此认定缺对白。 |
| 跨图演出 | 1 | `M07/npc_innkeeper_default` | 老板在雨夜第 44 步进后厨，第 56 步回客栈。玩家恢复行动后再进后厨，老板已经离开。 |
| 地图入口受前置条件限制 | 3 | `M04/enter_warehouse_locked`、`M04/npc_liuqinghe_default`、`M05/npc_liuqinghe_default` | 东出口需 investigation_open。正常复诊末步同步设置 healer_joined，河岸与仓房的柳要求该标记为假。仓房锁门分支要求调查尚未开启。 |
| 阶段对白优先 | 4 | `M02/npc_innkeeper_default`、`M02/npc_xuyan_after_report`、`M02/npc_xuyan_default`、`M03/npc_liuqinghe_default` | 老板、许砚、药铺的柳均有优先级更高的剧情或阶段对白。急报前包裹已交接，赔款已送达，急报后照料安排优先级 120 高于许砚提醒的 50。默认对白保留作兜底。 |
| 中断补救 | 2 | `M02/xuyan_interview_retry`、`M03/next_day_visit_retry` | 问询第 40 步写入 interview_discussed，第 41 步转场并接续复诊。正常完成即写入 child_revisited 和 investigation_open。无稳定交互窗口，不伪造中断档。 |
| 战斗区内部 | 1 | `M05/npc_shortknife_default` | 短刀男子在 (8,10)，四个相邻格均位于自动战斗区。战前走入即触发战斗，战后演员离场。 |
| 柜台隔断 | 1 | `M03/npc_herbalist_default` | 掌柜在 (14,10)。从药铺入口所在区域按四方向遍历，忽略所有 NPC 和自动事件也无法到达掌柜的任一相邻格。柜台 pharmacy_shop 仍可打开商店。 |

以上按 v22 正常流程归因。兜底或补救入口是否保留、角色离场前后如何表达属于内容判断。本次保持所有定义、碰撞与交互规则，未将未观测统一标记为缺陷，未关闭玩家反馈。

### F12.07 工程验收

[PR #251](https://github.com/valuetodays/rpg-next/pull/251) 合并至 `80acf1aba8c983c582458562d70ed6d21cbaf66b`。两轮均以 `e702c68c7df39c2e635f8eb77e179ccf814a0532` 为基线。

| FULL | 目标 | 范围审计 | 实际 XML |
| --- | --- | --- | --- |
| [PR #720](https://github.com/valuetodays/rpg-next/actions/runs/52113011771) | head `fe42a7068c3f71756fa2b8f7770e71f4b074d29f`，预合并 `c14b7a805543e31f35f3b3471e7b298baabe8339` | 通过，errors 为空 | 141 份，657/657 |
| [Main #721](https://github.com/valuetodays/rpg-next/actions/runs/52113605225) | push 与检出均为 `80acf1ab` | 通过，errors 为空 | 141 份，657/657 |

两轮各 engine-core 270、engine-gdx 387，零失败、错误、跳过。本次扩展既有回归用例，测试总数不变。两轮 StoryCoverageTest 输出一致，均记录 STORY_DOM_PASS 和 PLAYTEST_ISOLATION_PASS。LWJGL 桌面实际开窗仍为 BLOCKED_ENVIRONMENT，第一章与 F11 人工试玩继续暂缓。

早期 [#718](https://github.com/valuetodays/rpg-next/actions/runs/52111971931) 因假设追问需第二次按键失败，[#719](https://github.com/valuetodays/rpg-next/actions/runs/52112519667) 因假设可直接走近药铺掌柜失败。分别改为核对同次交互的两条完成回执，以及检测地图连通性并验证柜台可用。两次均未修改产品逻辑。

## F12.08 · 地图交互复查与冗余对白候选

### 目标与边界

承接 #251、#252，解决三个演员在场条件冲突，识别角色、柜台和战斗区的交互边界。正式 v22 与综合版保持原样，清理方案放进隔离候选，不改战斗、存档、地图碰撞、离场时机、默认试玩入口和历史美术绑定。其他 16 个未观测事件保留。

### 地图交互检查

`./gradlew storyAudit` 与 `./gradlew storyBrowser` 各自读取所选包。地图交互风险单列，原有静态检查仍独立执行。浏览器“复查”页可从风险跳转到事件。外置包不借用正式版的动态回执。

从地图声明的全部出生点出发，按四方向对静态可行走格做两次搜索，分别允许及避开所有 ENTER 区域。按演员锚点或交互区域的所有目标格，检查是否存在可接近的相邻格。任一目标可从普通路径接近，即不提示该入口。

- SEPARATED 表示静态碰撞将全部相邻格隔开。分别评估店主与柜台，不能从店主受阻推断交易失败。
- CROSSES_ENTER 表示有路径但需要经过自动触发区域，须结合当时剧情、战斗和已完成事件判断。
- 结果针对单个入口。忽略动态占位、演员走动、剧情传送到非出生点及事件是否满足条件，不证明全局可达性。动态回执按整个事件计数。

### 清理候选与验收

根目录运行 `./gradlew storyBrowser --args="--f12-08"`，独立报告位于 `engine-gdx/build/reports/story/f12-08.html`。临时导出内置 v22，标记为 `chapter-01-f12-08-candidate`，结束后删除临时包。默认报告仍为 `index.html`。

只允许删除 `M03/npc_liuqinghe_treated`、`M05/npc_shortknife_defeated`、`M05/npc_club_defeated`。三者均为退场后要求角色仍在场的单句、可重复对白。保留原有离场效果，避免令演员重新出现或把台词移到不合时宜的剧情节点。版本、冲突集合、触发方式或动作性质变化时停止生成。重新加载后逐条验证其余事件及次序。

- 以合成地图验证斜角、障碍、自动触发区、多格目标和多出生点，再对正式包、综合版核对药铺、装备铺和仓房。
- 正式版与候选版分别从新游戏运行八条通关与八个片段，逐项比较七类指标的来源集合。只允许移除上述三条无回执记录，保留其他提示。分母变化不计为新的剧情覆盖。
- PR 和 Main 依次核验 FULL、范围审计、XML、Chrome 交互与产品 JAR 隔离。玩家实机暂缓，未验收反馈保留。

### F12.08 工程验收结果

[PR #253](https://github.com/valuetodays/rpg-next/pull/253) 已合并。基线 `c39fc0cd43075201cd9edfd4fa626f3886a72afa`。两轮 FULL 的范围审计均通过，errors 为空。

| 工作流 | 核验提交 | 实测 |
| --- | --- | --- |
| [PR #724](https://github.com/valuetodays/rpg-next/actions/runs/52115045674) | head `5ea21bce3e503c860165d12dcad0882379b12fe0`，预合并 `99dd99845d78d02e88a4bd7efdb4ca3cfd219042` | 660/660 |
| [Main #725](https://github.com/valuetodays/rpg-next/actions/runs/52115590867) | push 与检出 `0cd35d69876e5b22ca02b01ca42c3d8bdfc5a7bd` | 660/660 |

两轮各 142 份 XML，engine-core 270、engine-gdx 390。新增 StoryAccessTest 三项，零失败、错误、跳过。两轮均见 STORY_CLEANUP_PASS、STORY_DOM_PASS 和 PLAYTEST_ISOLATION_PASS。Chrome 覆盖正式版离线浏览器，测试直接调用候选生成与路线方法。未单独执行候选 Gradle 命令。LWJGL 桌面仍为 BLOCKED_ENVIRONMENT，实机集中试玩暂缓。

| 对照项 | 正式 v22 | 隔离候选 |
| --- | --- | --- |
| 事件及关联 | 131、255 | 128、246 |
| 观测完成 / 未观测 | 112 / 19 | 112 / 16 |
| 在场冲突 / 循环提示 | 3 / 10 | 0 / 10 |
| 地图交互提示 | 5 | 4 |

两包各自通过八条通关和八个片段。除删除的三条空记录外，七类指标逐项来源完全一致。正式版 StoryCoverageTest 输出与 #721 一致。候选的覆盖分母变小，完成事件数未增加，正式版仍保留三条冲突定义。

正式与综合版的地图交互提示相同，以下按触发入口分列。它们和剧情条件提示可重叠，不能直接相加为缺陷数。

| 入口 | 结论 |
| --- | --- |
| M03/npc_herbalist_default | 掌柜静态位置与可行走区域隔开。柜台交互与角色交谈分开核对，商店可用。 |
| M05/packaging_paper | 调查点需经过战斗区，战后调查已有完成回执。 |
| M05/npc_liuqinghe_default | 锚点在战斗区内，正常流程入场时还受组队标记限制。 |
| M05/npc_shortknife_default | 战前四邻格均在战斗区内，战后演员离场。 |
| M05/npc_shortknife_defeated | 与上一项共用锚点，另有在场冲突。仅隔离候选删除该触发入口。 |

正式迁移仍需单独处理内容版本、综合版演出绑定和历史存档回归。未改正式资源和默认试玩流程，未关闭用户反馈。
