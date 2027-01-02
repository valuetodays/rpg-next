# RPG Next — AI Engineering Instructions

## Current decision · F21 damage model research · test only

**2026-12-28 用户确认 F21 战斗伤害模型研究计划。** F19 → F20 → F21，前两阶段全部工程验收后方可启动 F21 实验；仅比较候选公式、复用 F15 的真实路线与固定 seed 模拟，不改变正式伤害公式、战斗数值、剧情及资产。正式模型/数值调整必须另经用户确认。复合武学等原待选能力保留为未排期候选。 [正式计划](docs/design/f21-combat-damage-model-research.md)。

## Current decision · pre-0.0.1 save policy

**2026-12-28 用户重新确认：0.0.1 发布前暂不考虑跨版本存档兼容。** 此决策优先于历次交接、F11/F13/F14 的旧兼容性设计与门禁表述。新功能不以读取历史开发档、旧版互读、迁移方案或跨版本兼容专项回归为前置条件；必要时允许有意调整存档结构，记录变更及旧开发档可能不可读，不为旧格式额外引入兼容层。已有代码、测试、历史验收证据先保留，不主动删除或跳过既有测试；如未来有意改变格式，须明确相应测试契约变化并验证当前版本正常存读档、数据完整性、损坏档处理。剧情内容、外置配置、同版本行为和 CI/Ruleset 门禁不因此放宽。首次正式发布前另行评估正式存档兼容策略。

## Current handoff · F44 第一章装备购买力实验

[实验与验收记录](docs/design/f44-chapter-01-equipment-economy.md) · [PR #421](https://github.com/valuetodays/rpg-next/pull/421) · [PR #422](https://github.com/valuetodays/rpg-next/pull/422) 合并至 `8ded537b2b758195588d6302d9e14e38930210ed`。[Main #1088](https://github.com/valuetodays/rpg-next/actions/runs/53296824601) FULL 219 XML、1061/1061。保留 #1082 全部 1056 项。F42 full 曾卖剑购履，通关余 4 两，逐笔收入 16 两、支出 12 两。完成 144 次变卖组合购买、336 次隔离预算扫描和修理补药验证。正式玩法、物价、奖励、M0、v22 和图片不变。

#1085 与 #1086 的 F37 客栈避让前相交数差 1，旧数据根因未定。#1086～#1088 共 71 组归一化输出一致。#1087 与 #1088 的 250 帧逐帧核对一致，候选保持零重叠、零未放置。人工试玩暂缓，01–06 PLAYER_PASS，07 银针暂停，08 和 F36 待复验。托管桌面 BLOCKED_ENVIRONMENT。F17.B 其余图片、第二章和 RC2 继续暂停。

## Historical handoff · F37–F43 第一章自动化实验

[研发范围和证据](docs/design/f37-f43-playtest-engineering.md) · [PR #419](https://github.com/valuetodays/rpg-next/pull/419) 合并于 `c9a3d86af2132b6af48edaf03f66054026a98488`。[Main CI #1082](https://github.com/valuetodays/rpg-next/actions/runs/53288668200) FULL 218 XML、1056/1056。保留 #1077 全部 1047 项和 64 组稳定输出。地图名称避让仅为隔离候选，文本为估算。8 条经济路线和无图形压力数据见实测。正式 v22、M0、剧情与图片不变。

人工试玩暂缓，01–06 PLAYER_PASS，07 银针暂停，08 和 F36 待复验。F17.B 其余图片、第二章、RC2 不启动。托管桌面 BLOCKED_ENVIRONMENT，保留未验收反馈。

## Historical handoff · F35 反馈总表与 F36 试玩对白修订

[第一章反馈总表](docs/design/f35-chapter-01-feedback-register.md)汇总 26 个开放 Issue、C3 和 01–08，按各自实际验收范围处理。01–06 玩家通过，07 银针暂缓。未关闭反馈。[F36 台词、复验和工程证据](docs/design/f36-playtest-dialogue.md) · [PR #417](https://github.com/valuetodays/rpg-next/pull/417) 合并于 `f0d8ca2136282d10e6c206bd617a3e3c1335b3de`。[Main CI #1077](https://github.com/valuetodays/rpg-next/actions/runs/53274655392) FULL 212 XML、1047/1047，保留 #1071 全部 1044 项，PR 和 Main 的 64 组稳定输出一致。

仅综合试玩临时副本修订五句十处文字，入口 03 可一并复验复诊、仓房、08 高亮和照料。控制台标识 PLAYTEST_WORDING=F36。正式 v22、历史候选、M0、19 项未观测清单与暂停事项均保留。Windows 托管桌面 BLOCKED_ENVIRONMENT，08 和 F36 待玩家复验。没有产品发布或正式迁移决定。

## Historical handoff · F31–F34 剧情改稿与分派实验完成自动化工程验收

[方法、审稿清单、重放命令和结果](docs/design/f31-f34-story-safety-and-dispatch.md) · [PR #414](https://github.com/valuetodays/rpg-next/pull/414) 合并于 `f71d9d64573280514e48b213373d04feb8dc80f0`。[Main CI #1071](https://github.com/valuetodays/rpg-next/actions/runs/53263540761) FULL 211 XML、1044/1044，保留 #1067 全部 1035 项。与 PR CI #1070 的 63 组稳定输出一致。

storyCompose 另出 references.txt，外部候选需作者核对。第一章四线认知次序已测，渡口时点、包装纸等意见待审稿，未改正式台词。仓房另外三条路线可从新局独立重放。15 组压力实验暂不支持为第一章新增索引。保留 v22、M0、19 项未观测清单和暂停事项。01–06 玩家通过，07 银针暂缓，08 高亮待实机复验。Windows 托管桌面 BLOCKED_ENVIRONMENT。未关闭反馈，未批准发布。

## Historical handoff · F30 第一章六项显示整改通过玩家验收

[整改、制品及集中复验清单](docs/design/f30-playtest-presentation.md) · [PR #408](https://github.com/valuetodays/rpg-next/pull/408) 已合并，代码基线 `f7e6dce84e9a048fe9dfc9b556fc28d8570db4e4`。[Main CI #1059](https://github.com/valuetodays/rpg-next/actions/runs/53253289751) FULL 206 XML、1032/1032，保留 #1045 全部标识。PR 与主干 59 组输出一致。

[集中反馈 01–06](docs/design/chapter-01-integrated-playtest.md) 于 2027-01-02 全部通过玩家集中验收（PLAYER_PASS 6/6）。对白仅左侧当前发言人，方形表情头像不进入对白。四槽常驻图标、道具框自适应、综合副本撤回五处门槛叠层。运行 ./gradlew playtest 后检查 PLAYTEST_PRESENTATION=F30。新增反馈 07 银针暂缓开发，08 仓房线索高亮在综合试玩版通过自动化工程验收，待玩家复验。两项均不计入前述 6/6。Windows 托管桌面 BLOCKED_ENVIRONMENT。保留正式 v22、M0、原图与历史候选，F17.B 其余工作、第二章、RC2 继续暂停，未验收反馈不关闭。

[PR #412](https://github.com/valuetodays/rpg-next/pull/412) 仅在综合试玩组包时为仓房四线标注“重新去找那些藏起来的人”。[Main CI #1067](https://github.com/valuetodays/rpg-next/actions/runs/53260231761) FULL 207 XML、1035/1035，代码基线 `1ab3af254cbe10f7ffc227e9e45256a906076b6a`。复验可从 08 仓房战前开始，双线索第 65 步。详见 [F30 反馈 08 的工程证据](docs/design/f30-playtest-presentation.md)。

## Historical handoff · F29 共享剧情片段与离线改稿通过自动化工程验收

[F29 用法、边界与实测](docs/design/f29-shared-story-composition.md) · PR #402 合并于 [6e2d8f79](https://github.com/valuetodays/rpg-next/commit/6e2d8f79ad57acb94d26a37acea1bbb965c9b0a8)。FULL [Main CI #1045](https://github.com/valuetodays/rpg-next/actions/runs/53094392744) 204 XML、1026/1026（Core 419、GDX 607），保留 #1038 全部 1022 项，PR 与主干 58 组输出一致。开发工具 storyCompose 原样往返逐文件一致，插句后四线真实战斗与结章通过，原 304 次对白摘要不变。

仅向临时目录展开，未迁移正式内容或改引擎。需复核外部步号引用和共同改稿的文意。保留正式 v22、综合试玩版、M0、19 项正式未观察清单及暂停事项。Windows CI 桌面仍为 BLOCKED_ENVIRONMENT。2027-01-02 已开始收集[第一章集中试玩反馈](docs/design/chapter-01-integrated-playtest.md)，按该页编号续记。仅记录反馈，尚未完成玩家验收。

## Historical handoff · F28 引擎能力与内容制作成本评估

[F28 制作矩阵与复算方法](docs/design/f28-engine-capability-assessment.md) · 基于 PR #400 后的 DOCS Main #1040 和 FULL Main #1038（203 XML，1022/1022）。按 18 项制作问题区分正式样本、隔离证据和有限支持，另列 6 项超出当前契约的需求。仓房四线 320 步按现有布局归为 7 段 86 步，内存重组核对全部 964 个动作字段。仅为重复维护规模，未测工时或提速。

优先候选 F29 离线共享片段改稿实验，尚未立项，保留独立剧本核对。未改引擎、正式 v22、综合试玩版、M0 或验收规则。正式 19 项未观察清单、渡口措辞复核和暂停事项保留。Windows 桌面 BLOCKED_ENVIRONMENT，玩家集中试玩暂缓。

## Historical handoff · F27.04 仓房对白一致性通过自动化工程验收

[F27 研究与验收](docs/design/f27-warehouse-dialogue.md) · PR #398、#399 已合并。FULL [Main CI #1038](https://github.com/valuetodays/rpg-next/actions/runs/53085075277) 基线 `239d0e97fbe10c4bf162a61765980d4a3a2bbda5`，203 XML、1022/1022（Core 419、GDX 603）。保留 #1032 全部 1020 个标识。仓房四线 12 句条件对白现已有正式 v22 实际运行证据，四条路线共观察 304 次对白，三种外置错配均定位。F26 的“仅静态”描述为当时状态。

渡口割绳时点的肯定措辞留作剧本复核，未改正式台词。暂不增加角色知识系统。后续候选 F28 引擎能力与内容制作成本评估。保留 v22、综合试玩版、M0、19 项正式未观察清单及暂停事项。Windows 桌面 BLOCKED_ENVIRONMENT，玩家集中试玩暂缓。

## Historical handoff · F26.02 跨地图剧情中断与恢复完成自动化工程验收

[F26 研究与验收](docs/design/f26-scene-recovery.md) · PR #395、#396 已合并。FULL [Main CI #1032](https://github.com/valuetodays/rpg-next/actions/runs/53081441409) 的代码基线 `3d62f1fd6394886e4f358107119503caf57d4541`，202 XML、1020/1020（Core 419、GDX 601），保留 #1024 全部 1013 项。新增开发重放 sceneTalk。两处隔离补救均在原会话和磁盘读档后恢复，并走完药铺线索仓房战。发布前失败保留问询 ONCE，发布后失败已消费问询 ONCE，复诊只在成功后消费。

未发现正式包软锁实证。F12 正式清单仍有 19 项未观察，仓房四线 12 句仍是静态证据。保留 v22、综合试玩版、M0、暂停事项及反馈状态。Windows 桌面 BLOCKED_ENVIRONMENT，玩家集中试玩暂缓。

## Historical handoff · F25.03 整体自动化工程验收与第一章制作复核

[F25 第 11–12 节](docs/design/f25-engine-capability-review.md) 汇总 PR #389–393。两项开发工具完成自动化验收，角色知识只做仓房四线静态核对。五组预合并和主线文件树逐组一致。最新代码基线 `18e7d19fcde5ebd6969c524b67dc7f5c42562b25` 的 [Main CI #1024](https://github.com/valuetodays/rpg-next/actions/runs/52977541800) 为 FULL，201 XML、1013/1013（Core 419、GDX 594），相对 #1013 净增 9 项。仅文档归档不新增测试。

后续优先候选为客栈问询转药铺复诊的中断恢复，先区分目的地图发布前后两种情况。未发现正式剧情卡关实证。保留 v22、综合试玩版、M0 和所有暂缓项，不关闭未验收反馈。Windows 桌面 BLOCKED_ENVIRONMENT，玩家集中验收暂缓。

## Historical handoff · F25.02 交互预览与实际分派完成自动化工程验收

[PR #392](https://github.com/valuetodays/rpg-next/pull/392) 的 PR CI [#1023](https://github.com/valuetodays/rpg-next/actions/runs/52976625798) 与独立 Main CI [#1024](https://github.com/valuetodays/rpg-next/actions/runs/52977541800) 均 FULL SUCCESS。代码基线 `18e7d19fcde5ebd6969c524b67dc7f5c42562b25`。每轮 201 份 XML，1013/1013（Core 419、GDX 594），零失败、错误和跳过。保留 #1019 全部 1008 个测试标识并新增 5 项。

新增 faceAt、frontCheck、dispatchHere 开发重放指令。药铺 33 步重放、演员优先与条件变化对照通过。仓房条件对白另做四线静态核对，未引入通用角色知识系统。正式内容、M0、暂缓范围及反馈状态不变。Unicode 自检通过，Windows 桌面 BLOCKED_ENVIRONMENT，未进行玩家验收。

[F25 §8–10 失败修正、验收和候选复核](docs/design/f25-engine-capability-review.md)

## Historical handoff · F25.01 同包剧情分段比较完成自动化工程验收

[PR #390](https://github.com/valuetodays/rpg-next/pull/390) 的 PR CI [#1018](https://github.com/valuetodays/rpg-next/actions/runs/52949668741) 与独立 Main CI [#1019](https://github.com/valuetodays/rpg-next/actions/runs/52950660440) 均 FULL SUCCESS。代码基线 `c978d2c90cb66251817d4763731333af49c6b60c`。每轮 200 份 XML，1008/1008（Core 419、GDX 589），零失败、错误和跳过。保留 #1013 全部 1004 个测试标识并新增 4 项。

开发工具 storyDiff 新增 --segments。外置对应表核对仓房四线七段，内置与综合包均为零差异，隔离副本准确定位说话人、道具样式及标记提交差异。同步漏改仍须通关断言。后续候选为区域交互分派复核，保留预览和实际执行的区别。正式 v22、综合试玩版、M0 及暂停事项不变。Unicode 自检通过，桌面 BLOCKED_ENVIRONMENT，未进行玩家验收。

[F25 调研、使用与制品](docs/design/f25-engine-capability-review.md)

## Historical handoff · F25.00 第一章剧情制作与引擎能力复审

[调研及隔离对照](docs/design/f25-engine-capability-review.md) 基于主线 283b412e。M05 仓房四线共 320 步，每线共享 74 步，按线索分段比较未发现现有差异。优先验证作者指定段的只读比较，其次复核区域交互分派。角色知识保留现场观察与调查的区分。未改玩法或正式内容。

复核 #1012 / #1013 FULL 各 199 XML、1004/1004（Core 419、GDX 585），#1014 / #1015 DOCS 通过。本次为研究记录，未新增运行时能力。桌面 BLOCKED_ENVIRONMENT，玩家集中验收暂缓。

## Historical handoff · F24.04 浏览器重放入口与 F24 三项候选复核

[PR #387](https://github.com/valuetodays/rpg-next/pull/387) 的 PR CI [#1012](https://github.com/valuetodays/rpg-next/actions/runs/52941330815) 和独立 Main CI [#1013](https://github.com/valuetodays/rpg-next/actions/runs/52942422255) 均 FULL SUCCESS。代码基线 `ebfe1277e64785c9bc555fe36ecc8c55fa30d1a5`。每轮 199 XML、1004/1004（Core 419、GDX 585），零失败、错误和跳过。保留 #1009 的 1000 个测试标识，新增 4 项。F15 的 205 行、F21 九组及 F23、F24.00–03 既有实验均与基线一致。

内置剧情浏览器关联纸鸢与双线索仓房重放，Chrome DOM 操作通过。已复核 F24 三项候选的自动化工程证据，#996 以来净增 17 项。routeCheck 限定稳定探索时的单演员交互，内置样例只覆盖两处事件。正式 v22、chapter-01-integrated-01、M0 和暂缓项不变。Unicode 自检通过，游戏桌面 BLOCKED_ENVIRONMENT，玩家集中验收暂缓。

[F24.04 实验及制品](docs/design/f24-replay-examples.md) · [F24 范围与结论](docs/design/post-f23-engine-review.md)

## Historical handoff · F24.03 任务、资源与地图条件联合诊断完成自动化工程验收

[PR #385](https://github.com/valuetodays/rpg-next/pull/385) 的 PR CI [#1008](https://github.com/valuetodays/rpg-next/actions/runs/52933758648) 和独立 Main CI [#1009](https://github.com/valuetodays/rpg-next/actions/runs/52934614303) 均 FULL SUCCESS。代码基线 `52db07716f2befb39eb3506efdfc22b17f7c4513`。每轮 198 XML、1000/1000（Core 419、GDX 581），零失败、错误和跳过。保留 #1005 的 996 个测试标识，新增 4 项。F15 的 205 行、F21 九组及 F23、F24.02 既有实验均与基线一致。

开发重放 routeCheck 检查当前图单个演员交互。隔离东线 42 步验证支付后开门交付，少一两的 38 步对照由西线完成。无法确认时标记 REPLAY，不判整条任务不可达。仅测试工具与文档变更。正式 v22、chapter-01-integrated-01、存档、M0 和暂缓项不变。Unicode 自检通过，桌面 BLOCKED_ENVIRONMENT，玩家集中验收暂缓。

[F24.03 结果、边界及制品](docs/design/f24-route-diagnosis.md)

## Historical handoff · F24.02 一次性战斗首胜结算完成自动化工程验收

[PR #383](https://github.com/valuetodays/rpg-next/pull/383) 的 PR CI [#1004](https://github.com/valuetodays/rpg-next/actions/runs/52925373990) 和独立 Main CI [#1005](https://github.com/valuetodays/rpg-next/actions/runs/52926394681) 均 FULL SUCCESS。代码基线 `ebb389344afd49416942827bdf97fc9aff8e47c8`。每轮 197 XML、996/996（Core 419、GDX 577），零失败、错误和跳过。保留 #1000 的 992 个测试标识，新增 4 项。F15 的 205 行、F21 九组及 F23 既有实验均与基线一致。

ONCE 战后取消或失败可重入再战，经验、银两和掉落只结算首胜。重战保留实际战斗消耗。仅有已领奖且未完成的事件时写 v7，完成后沿用 ONCE 标记。正式 v22、chapter-01-integrated-01 和 M0 不变。Unicode 自检通过，桌面 BLOCKED_ENVIRONMENT，玩家集中验收暂缓。

[F24 §5–6 行为及证据](docs/design/f24-post-battle-reentry.md)

## Historical handoff · F24.00–01 完成战后中断与重入研究

[PR #381](https://github.com/valuetodays/rpg-next/pull/381) 的 PR CI [#999](https://github.com/valuetodays/rpg-next/actions/runs/52907120976) 和独立 Main CI [#1000](https://github.com/valuetodays/rpg-next/actions/runs/52908018672) 均 FULL SUCCESS。代码基线 `3bddd818ea02b58f407a9951480adbb37189d396`。每轮 197 XML、992/992（Core 419、GDX 573），零失败、错误和跳过。保留 #996 全部 987 个测试标识，新增 5 项。F15 的 205 行、F21 九组与既有 F23 输出保持一致。

外置隔离包复现 ONCE 事件胜利后取消或最终守卫拒绝，重入再胜可再次获得奖励。正式 v22 五个战斗入口尚未发现相同路径。下一步待用户确定重入与领奖规则。本批仅新增测试与文档，正式内容、chapter-01-integrated-01、M0 和存档格式未变。Unicode 自检通过，桌面 BLOCKED_ENVIRONMENT，玩家集中验收暂缓。

[实验、边界和验收制品](docs/design/f24-post-battle-reentry.md)

## Historical handoff · F23.23 多阶段战斗自动化工程验收完成

F23.21 [#378](https://github.com/valuetodays/rpg-next/pull/378) 的 #993 / #994 均 FULL SUCCESS，984/984。F23.22 [#379](https://github.com/valuetodays/rpg-next/pull/379) 的 [PR CI #995](https://github.com/valuetodays/rpg-next/actions/runs/52885286242) 和独立 [Main CI #996](https://github.com/valuetodays/rpg-next/actions/runs/52886247845) 均 FULL SUCCESS，代码基线 `09c3c8d8883bf26ac347d05a89bd1acbec6dd3b8`。两轮各 196 XML、987/987（Core 419、GDX 568），零失败、错误和跳过。F23 共 21 组 FULL，复核 #914 以来全部标识，净增 113 项。F15 的 205 行、F21 九组和既有 F23 实验保持一致。

已验证实战状态与到期、战败重试、带毒逃跑重入和最终结算，修复后续阶段独有敌人 ID 的角色分类查找。正式 v22、chapter-01-integrated-01、M0 和暂缓项不变。Unicode 自检通过，桌面 BLOCKED_ENVIRONMENT，玩家集中验收暂缓。F24 仅完成复审，优先建议检查战后事件中断及重入，等用户确定方向再正式研发。

[F23 §41–45](docs/design/f23-multi-stage-battles.md) · [F24 候选与研究结论](docs/design/post-f23-engine-review.md)

## Historical handoff · F23.20 战场快照重放

[PR #376](https://github.com/valuetodays/rpg-next/pull/376) 已合并。PR CI [#988](https://github.com/valuetodays/rpg-next/actions/runs/52784809497) 和独立 Main CI [#989](https://github.com/valuetodays/rpg-next/actions/runs/52786040104) 均 FULL SUCCESS。代码基线 c9c4f7b000c00a2586eca33c71edb845b1ae7641。两轮各 193 XML、979/979（Core 417、GDX 562），零失败、错误和跳过。保留 #985 全部 974 个测试标识，新增 5 项。F15 的 205 行、F21 九组和 F23 既有实验结果保持一致。

phaseRoster 和 phaseActor 可核对阶段确认前后状态。详见 docs/design/f23-multi-stage-battles.md §39–40。正式 v22、综合试玩版、M0 和暂缓项不变。Unicode 自检通过，桌面 BLOCKED_ENVIRONMENT，未进行玩家验收。

## Historical handoff · F23.19 敌方毒伤与阶段切换

[PR #374](https://github.com/valuetodays/rpg-next/pull/374) 已合并。PR CI [#984](https://github.com/valuetodays/rpg-next/actions/runs/52772033665) 和独立 Main CI [#985](https://github.com/valuetodays/rpg-next/actions/runs/52773325580) 均 FULL SUCCESS。代码基线 a94808b1d75d094c5c88760fbbf70f39826edf29。两轮各 192 XML、974/974（Core 417、GDX 557），零失败、错误和跳过。保留 #981 全部 970 个测试标识，新增 4 项。F15 的 205 行、F21 九组和 F23 既有实验结果保持一致。

12,672 组隔离对照均符合预期。详见 docs/design/f23-multi-stage-battles.md §37–38。正式 v22、综合试玩版、M0 和暂缓项不变。Unicode 自检通过，桌面 BLOCKED_ENVIRONMENT，未进行玩家验收。

## Historical handoff · F23.18 强制战斗失败诊断

[PR #372](https://github.com/valuetodays/rpg-next/pull/372) 已合并。PR CI [#980](https://github.com/valuetodays/rpg-next/actions/runs/52765656082) 和独立 Main CI [#981](https://github.com/valuetodays/rpg-next/actions/runs/52766732802) 均 FULL SUCCESS。代码基线 54a003d83384bc7ca71c358280f908c716381b5e。两轮各 191 XML、970/970（Core 413、GDX 557），零失败、错误和跳过。保留 #977 全部 966 个测试标识，新增 4 项。F15 的 205 行、F21 九组和 F23 既有实验结果保持一致。

两轮风险诊断原始输出一致。详见 docs/design/f23-multi-stage-battles.md §35–36。正式 v22、综合试玩版、M0 和暂缓项不变。Unicode 自检通过，桌面 BLOCKED_ENVIRONMENT，未进行玩家验收。

## Historical handoff · F23.17 战败阶段重放与模拟

[PR #370](https://github.com/valuetodays/rpg-next/pull/370) 已合并。PR CI [#976](https://github.com/valuetodays/rpg-next/actions/runs/52747892640) 和独立 Main CI [#977](https://github.com/valuetodays/rpg-next/actions/runs/52749098251) 均 FULL SUCCESS。代码基线 b2dd3d665d657cc88d3eff4b782c467dd9809f88。两轮各 191 XML、966/966（Core 413、GDX 553），零失败、错误和跳过。保留 #973 全部 961 个测试标识，新增 5 项。F15 的 205 行、F21 九组和 F23 既有实验结果保持一致。

标题下可只读核对战败阶段，retryLoad 后旧记录失效。详见 docs/design/f23-multi-stage-battles.md §33–34。正式 v22、综合试玩版、M0 和暂缓项不变。Unicode 自检通过，桌面 BLOCKED_ENVIRONMENT，未进行玩家验收。

## Historical handoff · F23.16 阶段触发原因

[PR #368](https://github.com/valuetodays/rpg-next/pull/368) 已合并。PR CI [#972](https://github.com/valuetodays/rpg-next/actions/runs/52731666711) 和独立 Main CI [#973](https://github.com/valuetodays/rpg-next/actions/runs/52732890518) 均 FULL SUCCESS。代码基线 df0eb224fde803e963a87a06a3015fcbcfe9d40f。两轮各 191 XML、961/961（Core 413、GDX 548），零失败、错误和跳过。保留 #969 全部 956 个测试标识，新增 5 项。F15 的 205 行、F21 九组和 F23 既有实验输出保持一致。

调试面板与 battleCauses 已覆盖四类触发原因。详见 docs/design/f23-multi-stage-battles.md §31–32。正式 v22、综合试玩版、M0 和暂缓项不变。Unicode 自检通过，桌面 BLOCKED_ENVIRONMENT，未进行玩家验收。

## Historical handoff · F23.15 战斗 ID 冲突与阶段目标来源

[PR #366](https://github.com/valuetodays/rpg-next/pull/366) 已合并。PR CI [#968](https://github.com/valuetodays/rpg-next/actions/runs/52724945228) 和独立 Main CI [#969](https://github.com/valuetodays/rpg-next/actions/runs/52726037248) 均 FULL SUCCESS。代码基线 facbd5ff1512defa6819b0d521951b9a483cc917。两轮各 190 XML、956/956（Core 413、GDX 543），零失败、错误和跳过。保留 #965 全部 951 个标识，新增 5 项。F15 205 行、F21 九组及 F23 既有实验输出保持一致。

已验证名册冲突、增援冲突、失效目标来源及替换后的合法 ID 复用。详见 docs/design/f23-multi-stage-battles.md §29–30。正式 v22、综合试玩版、M0 和暂缓项不变。Unicode 自检通过，桌面 BLOCKED_ENVIRONMENT，未进行玩家验收。

## Historical handoff · F23.14 外置遭遇配置诊断

[PR #364](https://github.com/valuetodays/rpg-next/pull/364) 已合并。PR CI [#964](https://github.com/valuetodays/rpg-next/actions/runs/52713702951) 和独立 Main CI [#965](https://github.com/valuetodays/rpg-next/actions/runs/52714801264) 均 FULL SUCCESS。代码基线 deb2f0710de03d92ba5ed844b43b48032c3fea22。两轮各 190 XML、951/951（Core 413、GDX 538），零失败、错误和跳过。保留 #961 全部 946 个标识，新增 5 项。F15 205 行、F21 九组及 F23 既有阶段、逃跑、双人菜单与倒地实验输出保持一致。

16 个隔离错误样本均已拒绝，修复后重放与存读档通过。详见 docs/design/f23-multi-stage-battles.md §27–28。正式 v22、综合试玩版、M0 和暂缓项不变。Unicode 自检通过，桌面 BLOCKED_ENVIRONMENT，未进行玩家验收。

## Historical handoff · F23.13 倒地队员跨阶段行动与结算

[PR #362](https://github.com/valuetodays/rpg-next/pull/362) 已合并。PR CI [#960](https://github.com/valuetodays/rpg-next/actions/runs/52707263014) 和独立 Main CI [#961](https://github.com/valuetodays/rpg-next/actions/runs/52708301112) 均 FULL SUCCESS。代码基线 469182d26b7875b24722458e93d3f3ed108c4fd3。两轮各 189 XML、946/946（Core 413、GDX 533），零失败、错误和跳过。保留 #957 全部 942 个标识，新增 4 项。F15 205 行、F21 九组及 F23 既有阶段、逃跑与双人菜单实验输出保持一致。

隔离验证倒地者升级、复活时点、目标合法性和战后读档。详见 docs/design/f23-multi-stage-battles.md §25–26。正式 v22、综合试玩版、M0 和暂缓项不变。Unicode 自检通过，桌面 BLOCKED_ENVIRONMENT，未进行玩家验收。

## Historical handoff · F23.12 双人菜单与阶段中断

[PR #360](https://github.com/valuetodays/rpg-next/pull/360) 已合并。PR CI [#956](https://github.com/valuetodays/rpg-next/actions/runs/52702235418) 和独立 Main CI [#957](https://github.com/valuetodays/rpg-next/actions/runs/52702964447) 均 FULL SUCCESS。代码基线 1e8271dc492b8d007b3dcb152357f844a1e63961。两轮各 188 XML、942/942（Core 413、GDX 529），零失败、错误和跳过。保留 #952 全部 938 个标识，新增 4 项。F15 205 行、F21 九组及 F23 既有阶段与逃跑实验输出保持一致。

已验证双人菜单、先后手与同速、资源预留和战后读档。首次 #955 临时成长数据定位错误已修正。详见 docs/design/f23-multi-stage-battles.md §23–24。正式 v22、综合试玩版、M0 和暂缓项不变。Unicode 自检通过，桌面 BLOCKED_ENVIRONMENT，未进行玩家验收。

## Historical handoff · F23.11 逃跑概率与失败重试

[PR #358](https://github.com/valuetodays/rpg-next/pull/358) 已合并。PR CI [#951](https://github.com/valuetodays/rpg-next/actions/runs/52696735567) 和独立 Main CI [#952](https://github.com/valuetodays/rpg-next/actions/runs/52697679485) 均 FULL SUCCESS。代码基线 c0f942cec8f49adce1a05deea799febb71623f6e。两轮各 187 XML、938/938（Core 413、GDX 525），零失败、错误和跳过。保留 #948 全部 933 个标识，新增 5 项。F15 205 行、F21 九组及 F23 两项既有实验输出保持一致。

已穷举逃跑整数判定，验证逃跑失败、用药、换形与再次尝试。固定种子抽样仅核对判定。详见 docs/design/f23-multi-stage-battles.md §21–22。正式 v22、综合试玩版、M0 和暂缓项不变。Unicode 自检通过，桌面 BLOCKED_ENVIRONMENT，未进行玩家验收。

## Historical handoff · F23.10 用药后的逃跑与战败

[PR #356](https://github.com/valuetodays/rpg-next/pull/356) 已合并。PR CI [#947](https://github.com/valuetodays/rpg-next/actions/runs/52688603412) 和独立 Main CI [#948](https://github.com/valuetodays/rpg-next/actions/runs/52689246258) 均 FULL SUCCESS。代码基线 091f8ea3a77f8aa2a02de0ac4585f9f95cc31fda。两轮各 185 XML、933/933（Core 410、GDX 523），零失败、错误和跳过。保留 #944 全部 928 个标识，新增 5 项。F15 205 行、F21 九组及 F23 两项既有实验输出保持一致。

开发重放支持 escapeAfter。隔离验证用药后逃跑保留消耗、再入战结算及战败后读取战前档。详见 docs/design/f23-multi-stage-battles.md §19–20。正式 v22、综合试玩版、M0 和暂缓项不变。Unicode 自检通过，桌面 BLOCKED_ENVIRONMENT，未进行玩家验收。

## Historical handoff · F23.09 指定策略战败重放

[PR #354](https://github.com/valuetodays/rpg-next/pull/354) 已合并。PR CI [#943](https://github.com/valuetodays/rpg-next/actions/runs/52683939611) 和独立 Main CI [#944](https://github.com/valuetodays/rpg-next/actions/runs/52685009393) 均 FULL SUCCESS。代码基线 317fdb4fde0ff5d35ecd90d90f0ea44c4c93e006。两轮各 184 XML、928/928（Core 410、GDX 518），零失败、错误和跳过。保留 #940 全部 924 个标识，新增 4 项。F15 205 行、F21 九组及 F23 两项既有实验输出保持一致。

开发重放支持 forcedDefeat。隔离实验已验证最终形态战败后读档换策略获胜，以及连续战斗恢复最近战前档。详见 docs/design/f23-multi-stage-battles.md §17–18。正式 v22、综合试玩版、M0 和暂缓项不变。Unicode 自检通过，桌面 BLOCKED_ENVIRONMENT，未进行玩家验收。

## Historical handoff · F23.08 纸鸢奖励重试

[PR #352](https://github.com/valuetodays/rpg-next/pull/352) 已合并。PR CI [#939](https://github.com/valuetodays/rpg-next/actions/runs/52674784717) 和独立 Main CI [#940](https://github.com/valuetodays/rpg-next/actions/runs/52675781795) 均 FULL SUCCESS。代码基线 2ea17c1f1fde24be15d82f0d5615ba378a008fce。两轮各 183 XML、924/924（Core 410、GDX 514），零失败、错误和跳过。保留 #936 全部 921 个标识，新增 3 项。F15 205 行、F21 九组及 F23 两项实验输出保持一致。

正式 v22 与综合试玩版实测余额空间不足时保留纸鸢，读档和药铺消费后可重试，只入账一次并能完成送药。仅在测试快照设置极端余额。详见 docs/design/f23-multi-stage-battles.md §15–16。正式内容、综合试玩版、M0、银两上限和暂缓项不变。Unicode 自检通过，桌面 BLOCKED_ENVIRONMENT，未进行玩家验收。

## Historical handoff · F23.07 外置内容审查与连续强制战

[PR #350](https://github.com/valuetodays/rpg-next/pull/350) 已合并。PR CI [#935](https://github.com/valuetodays/rpg-next/actions/runs/52665203702) 和独立 Main CI [#936](https://github.com/valuetodays/rpg-next/actions/runs/52666170755) 均 FULL SUCCESS。代码基线 6e6cf285c4af74d9ab65b00b4e17abb5399760ce。两轮各 182 XML、921/921（Core 410、GDX 511），零失败、错误和跳过。保留 #932 全部 914 个标识，新增 7 项。F15 205 行、F21 九组和 F23 两项实验输出保持一致。

正式 v22 仅提示 M01/kite_child_return 的 5 两奖励在余额超过 9,999,994 时缺少空间。连续战败风险仅在隔离实验复现。详见 docs/design/f23-multi-stage-battles.md §13–14。银两上限 9,999,999 与既有结算规则不变。正式内容、综合试玩版、M0 和全部暂缓项不变。Unicode 自检通过，桌面 BLOCKED_ENVIRONMENT，未进行玩家验收。

## Historical handoff · F23.06 结算和模拟器

F23.06A–C [#348](https://github.com/valuetodays/rpg-next/pull/348) 已合并。PR CI [#931](https://github.com/valuetodays/rpg-next/actions/runs/52661788274) 与独立 Main CI [#932](https://github.com/valuetodays/rpg-next/actions/runs/52662867054) 均 FULL SUCCESS。main a2ee1f36ecbad25ef57ad524e7fea5320cc2077d。两轮各 181 XML、914/914（Core 410、GDX 504），零失败、错误及跳过。保留 #924 全部 899 个标识，新增 15 项。F15 205 行、F21 九组与 F23 两项实验输出保持一致。Unicode 自检 PASS，WGL/OpenGL 不可用，桌面 BLOCKED_ENVIRONMENT。未进行玩家验收。

2026-12-30 用户决定设置共享银两上限，采用 9,999,999 两。胜利按剩余空间发放，宝箱、出售与可重试资源奖励保持整笔原子性。超过上限的旧开发档不迁移。F15 已支持全阶段模拟。详见 docs/design/f23-multi-stage-battles.md §9–12。正式 v22、综合试玩版、M0、基础奖励和剧情不变，保留全部延期项。

## Historical handoff · F23 多阶段战斗隔离工程验收

F23.00–05 [PR #344](https://github.com/valuetodays/rpg-next/pull/344) 已合并，[PR CI #923](https://github.com/valuetodays/rpg-next/actions/runs/52651811219) 与独立 [Main CI #924](https://github.com/valuetodays/rpg-next/actions/runs/52652628930) FULL SUCCESS。main 71f4c10227cfd42c70c0a7038c23fb1dbab2d703。两轮各 181 XML、899/899（Core 399、GDX 500），零失败、错误及跳过。保留 #914 全部 874 个标识，合计新增 25 项。F15 205 行、F21 九组基线未变。Unicode 自检通过，桌面缺少 WGL/OpenGL 驱动，BLOCKED_ENVIRONMENT。未进行玩家验收。

用户确认致死越阈值必进下一形态、超额伤害不带入，换形和增援结束本轮，下一轮全队重选，按阶段配置恢复与清除。多阶段战斗仅在隔离内容启用。详见 docs/design/f23-multi-stage-battles.md §8。正式 v22、综合试玩版、M0、存档格式及延期项保持不变。

## Historical handoff · F22.06 自动化工程验收完成

F22.06 [PR #340](https://github.com/valuetodays/rpg-next/pull/340) 已合并，[PR CI #913](https://github.com/valuetodays/rpg-next/actions/runs/52532014211) 与独立 [Main CI #914](https://github.com/valuetodays/rpg-next/actions/runs/52533016063) FULL SUCCESS。main `d1613f24a49f120a03b96a8428ed6583a15c24bf`。两轮各 178 XML、874/874（Core 377、GDX 497），零失败、错误及跳过。保留 #910 全部 871 个标识，新增 3 项。F15 205 行排序后相同，F21 九组输出保持一致。Unicode 自检通过，桌面启动因 WGL/OpenGL 缺失而 BLOCKED_ENVIRONMENT，未进行玩家验收。

详见 docs/design/f22-nonlinear-tasks.md §14。保留正式内容和数值，其他玩法候选未排期。

## Historical handoff · F22.06

F22.06 分阶段任务直接条件校验与不可达写入诊断。新增 GDX 3 项，双轮 FULL 通过。见 docs/design/f22-nonlinear-tasks.md §13–14。

## Historical handoff · F22.00–05 自动化工程验收完成

F22.04B / 05 [PR #338](https://github.com/valuetodays/rpg-next/pull/338) 已合并，[PR CI #909](https://github.com/valuetodays/rpg-next/actions/runs/52524947671) 与独立 [Main CI #910](https://github.com/valuetodays/rpg-next/actions/runs/52525759506) FULL SUCCESS。main `0246de12e657c33df6480c51fad2eaef4845c0ae`。每轮 178 XML、871/871（Core 377、GDX 494），失败、错误和跳过均为零。保留 866 个既有测试标识，新增 5 项。F15 排序后 205 行一致，F21 九组输出一致。Unicode 通过，WGL/OpenGL 缺失导致桌面启动 BLOCKED_ENVIRONMENT，未进行玩家验收。

证据与范围见 docs/design/f22-nonlinear-tasks.md §12。正式内容 v22、chapter-01-integrated-01 及战斗公式不变。未启用正式剧情，人工集中试玩继续暂缓。

## Historical handoff · F22.04B / 05

F22.04B / 05 工具展示、缺失推进审查及隔离综合回归。新增 GDX 5 项，双轮 FULL 已通过。见 docs/design/f22-nonlinear-tasks.md §11。

F22.03B / 04A [PR #337](https://github.com/valuetodays/rpg-next/pull/337) 已合并，[PR CI #906](https://github.com/valuetodays/rpg-next/actions/runs/52521389773) 与独立 [Main CI #907](https://github.com/valuetodays/rpg-next/actions/runs/52522679732) FULL SUCCESS。main `1dc46c13d00d9153d83a96b29de75ba4f199ebf9`。每轮 178 XML、866/866（Core 377、GDX 489），失败、错误和跳过均为零。保留 863 个既有测试标识，新增 3 项。F15 排序后 205 行一致，F21 九组输出一致。Unicode 通过，WGL/OpenGL 缺失导致桌面启动 BLOCKED_ENVIRONMENT，未进行玩家验收。

## Historical handoff · F22.03B / 04A

F22.03B / 04A 支线发奖边界、失败依赖及未完成目标重放。新增 GDX 3 项，已通过双轮 FULL，详见 §10。

## Historical handoff · F22.03A 已验收

F22.03A [PR #335](https://github.com/valuetodays/rpg-next/pull/335) 已合并，[PR CI #902](https://github.com/valuetodays/rpg-next/actions/runs/52502651372) 与独立 [Main CI #903](https://github.com/valuetodays/rpg-next/actions/runs/52503453245) FULL SUCCESS。main `9ec2617e8ac96152e902909c73f946cfa6020698`。每轮 178 XML、863/863（Core 377、GDX 486），失败、错误和跳过均为零。保留 860 个既有测试标识，新增 3 项。F15 排序后 205 行一致，F21 九组输出一致。Unicode 通过，WGL/OpenGL 缺失导致桌面启动 BLOCKED_ENVIRONMENT，未进行玩家验收。

详见 docs/design/f22-nonlinear-tasks.md §8。下一步核查写入失败时的资源和事件历史。

## Historical handoff · F22.03A

F22.03A 在恢复会话前校验分阶段任务的旗标与 ONCE 历史。新增 3 项 GDX 回归，两轮 FULL 已通过。

F22.02 [PR #334](https://github.com/valuetodays/rpg-next/pull/334) 已合并，[PR CI #900](https://github.com/valuetodays/rpg-next/actions/runs/52500755067) 与独立 [Main CI #901](https://github.com/valuetodays/rpg-next/actions/runs/52501608351) FULL SUCCESS。main `aff9ab6b345382b32e161827de08972d464315cc`。每轮 178 XML、860/860（Core 377、GDX 483），失败、错误和跳过均为零。保留 857 个既有测试标识，新增 3 项。F15 排序后 205 行一致，F21 九组输出一致。Unicode 通过，WGL/OpenGL 缺失导致桌面启动 BLOCKED_ENVIRONMENT，未进行玩家验收。

## Historical handoff · F22.02

F22.02 外置分阶段支线加载与写入校验。主线保留线性流程，支线可显式失败，互斥选择只可读旧档改选。实际 178 XML / 860 项，双轮 FULL 通过。见 docs/design/f22-nonlinear-tasks.md。

## Historical handoff · F22.00–01 原型已验收

F22.00–01 [PR #332](https://github.com/valuetodays/rpg-next/pull/332) 已合并，[PR CI #896](https://github.com/valuetodays/rpg-next/actions/runs/52492836957) 和独立 [Main CI #897](https://github.com/valuetodays/rpg-next/actions/runs/52493761014) FULL SUCCESS。main `3f61e7d3a86528d5a2c6b7b126735e472ac1c627`，两轮各 178 XML、857/857（Core 377、GDX 480），零失败、错误及跳过。保留 #893 全部 850 个标识，新增 7 项。F15 205 行排序后相同，F21 九组输出保持一致。plan、五阶段、audit、build 和生产 GDX JAR 隔离检查通过，errors=[]。Unicode 自检通过，桌面启动因缺少 WGL/OpenGL 而 BLOCKED_ENVIRONMENT，未进行玩家验收。

非线性任务设计与测试原型见 docs/design/f22-nonlinear-tasks.md。未修改生产引擎、正式剧情、战斗数值、存档格式或延期项。失败范围、重接及互斥改选规则仍需产品确认。

## Historical handoff · F22.00–01

F22.00–01 非线性任务设计与隔离原型，见 docs/design/f22-nonlinear-tasks.md。新增 Core 7 项，预计 178 XML / 857 项，待双轮 FULL。仅测试源集，不改变正式任务、存档、指令或战斗规则。

## Historical handoff · F13 战败、恢复与逃跑已验收

F13 战败、恢复与逃跑 [PR #330](https://github.com/valuetodays/rpg-next/pull/330) 已合并，[PR CI #892](https://github.com/valuetodays/rpg-next/actions/runs/52489413155) 和独立 [Main CI #893](https://github.com/valuetodays/rpg-next/actions/runs/52490630025) FULL SUCCESS。main `e36e19dd04118765bd2d3e59c6c26ccd5b8451d7`，两轮各 177 XML、850/850（Core 370、GDX 480），零失败、错误及跳过。保留 #889 全部 846 个标识，新增 4 项。F15 205 行排序后相同，F21 九组输出与基线一致。plan、五阶段、audit、build 和生产 JAR 隔离检查通过，errors=[]。Unicode 自检通过，桌面启动因缺少 WGL/OpenGL 而 BLOCKED_ENVIRONMENT。未进行玩家验收。

storyReplay 新增 retrySave、defeat、retryLoad 和 escape。见 docs/design/post-f21-engine-review.md。仅测试工具和文档，未修改生产逻辑、v22、综合试玩版、战斗数值、存档格式或延期项。

## Historical handoff · F13 战败与逃跑

F13 战败、读档重试和逃跑重放，新增 GDX 四项，预计 177 XML / 850，待独立双轮 FULL。只改测试和文档。

## Historical handoff · F13 战斗资源差额已验收

F13 战斗差额 [PR #328](https://github.com/valuetodays/rpg-next/pull/328) 已合并，[PR CI #888](https://github.com/valuetodays/rpg-next/actions/runs/52480060479) 和独立 [Main CI #889](https://github.com/valuetodays/rpg-next/actions/runs/52481100786) FULL SUCCESS。main `e6c9e9444f6b48e4d4b36924bc8cbf69c4fadab1`，两轮各 177 XML、846/846（Core 370、GDX 476），零失败、错误及跳过。保留 #884 全部 842 项，新增 4 项。F15 205 行排序后相同，F21 九组输出与基线一致。plan、五阶段、audit、build 和生产 JAR 隔离检查通过，errors=[]。Unicode 自检通过，桌面启动因缺少 WGL/OpenGL 而 BLOCKED_ENVIRONMENT。未进行玩家验收。

storyReplay 的 battleDelta 核对胜利重放中的战斗、结算及紧接剧情的净变化，详见 docs/design/post-f21-engine-review.md。未修改生产代码、v22、综合试玩版、数值、存档格式及延期项。

## Historical handoff · F13 战斗资源差额

F13 剧情重放新增 battleDelta，区分战斗、胜利结算和紧随其后的剧情净变化。新增 GDX 四项，预计 177 XML / 846，待双轮 FULL。仅改测试和文档。

## Historical handoff · F13 角色重放断言已验收

F13 角色重放断言 [PR #326](https://github.com/valuetodays/rpg-next/pull/326) 已合并，[PR CI #883](https://github.com/valuetodays/rpg-next/actions/runs/52471560108) 和独立 [Main CI #884](https://github.com/valuetodays/rpg-next/actions/runs/52472709773) FULL SUCCESS。main `e345c52622bdc716d4ec29692ea2a0c000d0e246`，每轮 177 XML，842/842（Core 370、GDX 472），零失败、错误及跳过。保留 #880 全部 838 个测试标识，新增 4 项。F15 205 行排序后相同，F21 九组输出与基线一致。plan、五阶段、audit、build 和生产 JAR 隔离检查通过，errors=[]。Unicode 自检通过，桌面启动因 WGL/OpenGL 缺失而 BLOCKED_ENVIRONMENT，未进行玩家验收。

storyReplay 新增 vitals、knows、poisoned，只读取已取得角色。详见 docs/design/post-f21-engine-review.md。非线性任务、多阶段战斗和复合武学仍为未排期候选。正式内容、存档格式、战斗参数、图片和延期项不变。

## Historical handoff · F13 角色重放断言

F13 剧情重放补充角色等级、HP、MP、武学及中毒只读断言。新增 GDX 四项，预计 177 XML / 842 项，待两轮 FULL。见 docs/design/post-f21-engine-review.md。仅测试工具，不改产品或存档。

## Historical handoff · F21.09 已验收

F21.09 [PR #324](https://github.com/valuetodays/rpg-next/pull/324) 已合并，[PR CI #879](https://github.com/valuetodays/rpg-next/actions/runs/52466318444) 和独立 [Main CI #880](https://github.com/valuetodays/rpg-next/actions/runs/52467173923) FULL SUCCESS。main `0bd1e077f697a5e183c9890409f6ac664ecbef3f`，每轮 177 XML、838/838（Core 370、GDX 468），零失败、错误及跳过。#876 的全部测试标识、F15 205 行统计及 F21 九组实验输出保持一致。plan、五阶段、audit、build 和生产 JAR 隔离检查通过，errors=[]。Unicode 自检通过，桌面启动因 WGL/OpenGL 缺失而 BLOCKED_ENVIRONMENT，未进行玩家验收。

F21.01–09 研究工程验收完成，综合评估与独立回归工具见 F21 §26–27。保留 M0。仅有两种真实路线遭遇，合成结果不作为正式平衡目标。未改战斗数值、AI、正式内容 v22、综合试玩版、图片、CI 或 Ruleset。正式调整需另行产品决策。

## Historical handoff · F21.09

F21.09 综合评估与自动化回归基线见 §26。新增独立 Python 核验工具及 6 项自测。Java 仍为 838 项，待两轮 FULL 验证。保留 M0，不改正式公式、内容或 CI。

## Historical handoff · F21.08 已验收

F21.08 [PR #322](https://github.com/valuetodays/rpg-next/pull/322) 已合并，[PR CI #875](https://github.com/valuetodays/rpg-next/actions/runs/52457809302) 和独立 [Main CI #876](https://github.com/valuetodays/rpg-next/actions/runs/52458660469) FULL SUCCESS。main `2614d13ffbf0ab7d4342ad2bd61a9a4ace48a176`，每轮 177 XML、838/838（Core 370、GDX 468），零失败、错误及跳过。原 837 个标识全部保留，F15 205 行排序后相同，八份既有 F21 输出不变。plan、五阶段、audit、build 和生产 JAR 隔离检查通过，errors=[]。Unicode 自检通过，桌面启动因 WGL/OpenGL 缺失而 BLOCKED_ENVIRONMENT，未进行玩家验收。

F21 §25 归档 1280 条合成序列，共 6060 场。双人队无休整时在末战前耗尽金疮药。暂不改变 M0、正式数值、AI、剧情、v22 或综合试玩版。正式调整需另行决策。

## Historical handoff · F21.08

F21.08 连续遭遇和资源消耗。新增一项 GDX 测试，预计 177 XML、838 项，待精确 PR 和独立 Main FULL。仅隔离研究，正式 M0、v22 和综合试玩版不变。

## Historical handoff · F21.07 已验收

F21.07 [PR #320](https://github.com/valuetodays/rpg-next/pull/320) 已合并，[PR CI #871](https://github.com/valuetodays/rpg-next/actions/runs/52454530485) 和独立 [Main CI #872](https://github.com/valuetodays/rpg-next/actions/runs/52455357303) FULL SUCCESS。main `c441e0f9be869dd81f81e4e0b127459b62956015`，每轮 176 XML、837/837（Core 370、GDX 467），零失败、错误及跳过。原 836 个标识全部保留，F15 205 行排序后相同，七份既有 F21 实验输出不变。plan、五阶段、audit、build 和生产 JAR 隔离检查通过，errors=[]。Unicode 自检通过，桌面启动因 WGL/OpenGL 缺失而 BLOCKED_ENVIRONMENT，未进行玩家验收。

F21 §23 已归档多敌人、集火与先手实验。固定总 HP 不能保证相同难度。保留 M0、正式参数与 AI、v22 和综合试玩版。正式调整需另行决策。

## Historical handoff · F21.07

F21.07 多敌人、集火与先手对照。新增 1 项 GDX 测试，预计 176 XML、837 项，等待精确 PR 和独立 Main FULL。仅隔离研究，沿用 M0、v22 与 F15 策略。

## Historical handoff · F21.06 已验收

F21.06 [PR #318](https://github.com/valuetodays/rpg-next/pull/318) 已合并，[PR CI #867](https://github.com/valuetodays/rpg-next/actions/runs/52451652874) 和独立 [Main CI #868](https://github.com/valuetodays/rpg-next/actions/runs/52452439103) FULL SUCCESS。main `fb69f0af3b89ff8217a0b6e59b65b3a6dce029f5`，每轮 175 XML、836/836（Core 370、GDX 466），零失败、错误及跳过。保留原 835 个测试标识，F15 205 行排序后相同，六份既有 F21 实验输出不变。plan、五阶段、audit、build 和生产 JAR 隔离检查通过，errors=[]。Unicode 自检通过，桌面启动因 WGL/OpenGL 缺失而 BLOCKED_ENVIRONMENT，未进行玩家验收。

F21 §21 已归档 8640 组隔离对照。双人组治疗改善胜负，三人组主要减少倒地。正式 M0、v22、综合试玩版及战斗数值不变，正式调整需另行决策。

## Historical handoff · F21.06

F21.06 合成队伍对照。新增 1 项 GDX 测试，预计 175 XML、836 项，等待精确 PR 和独立 Main FULL。沿用 v22、M0 与 F15 合法指令，不改变正式剧情、战斗数值或试玩版。

## Historical handoff · F21.05B accepted

F21.05B [PR #316](https://github.com/valuetodays/rpg-next/pull/316) 已合并，[PR CI #863](https://github.com/valuetodays/rpg-next/actions/runs/52448104801) 和独立 [Main CI #864](https://github.com/valuetodays/rpg-next/actions/runs/52448966765) FULL SUCCESS。main `a989fb7d23227530a0081e9d4371a81cf1eb5c38`，每轮 174 XML、835/835（Core 370、GDX 465），零失败、错误及跳过。保留 #862 全部 834 个测试标识，F15 205 行排序后相同，既有 F21 实验输出不变。plan、五阶段、audit、build 和生产 JAR 隔离检查通过，errors=[]。Unicode 自检通过，桌面启动因 WGL/OpenGL 不可用而 BLOCKED_ENVIRONMENT，未进行玩家验收。

F21.05B 仅为合成单挑研究，见 F21 §19。五档攻击和 HP 1–200 中，同一组敌方参数最多让 13/24 组配置在第 7–10 回合取胜。保留正式 M0、数值、v22 和综合试玩版，任何正式调整需另行决策。

## Historical handoff · F21.05B

F21.05 [PR #315](https://github.com/valuetodays/rpg-next/pull/315) 已合并，[PR CI #861](https://github.com/valuetodays/rpg-next/actions/runs/52446055975) 和独立 [Main CI #862](https://github.com/valuetodays/rpg-next/actions/runs/52446980421) FULL SUCCESS。main 460b848901251c097f2301eb327c073af5339561，两轮各 173 XML / 834/834（Core 370、GDX 464），零失败、错误及跳过，原测试标识全部保留，F15 205 行排序后相同，F21 旧实验统计输出不变。plan、五阶段、audit、build 和生产 GDX JAR 隔离检查通过，errors=[]。桌面 WGL/OpenGL BLOCKED_ENVIRONMENT，Unicode self-check PASS，未进行玩家验收。

F21.05B 合成单挑攻击力对照新增一项 GDX 测试，预计 174 XML / 835，待两轮 FULL。仅研究，不改正式内容与数值。

## Historical handoff · F21.05

F21.05 战斗节奏候选。正式 M0 下扫描 120 个组合、24000 次合成单挑，复用真实成长、装备和合法命令，单独导出真实路线统计。新增 2 项 GDX，预计 173 XML / 834，待精确 PR 与独立 Main FULL。目标区间均为研究假设，未修改正式公式、数值、剧情、图片或延期项。

## Historical handoff · F21.04B accepted

F21.04B [PR #313](https://github.com/valuetodays/rpg-next/pull/313) 已合并，[PR CI #857](https://github.com/valuetodays/rpg-next/actions/runs/52440907439) 和独立 [Main CI #858](https://github.com/valuetodays/rpg-next/actions/runs/52441754061) FULL SUCCESS。main `783b8b9c40c9df747976768fd22d9c3a9203dd5d`，两轮各 172 XML / 832/832（Core 370、GDX 462），零失败、错误及跳过，原测试标识全部保留，F15 205 行排序后相同，F21.01、F21.03 XML 统计输出不变。plan、五阶段、audit、build 和生产 GDX JAR 隔离检查通过，errors=[]。桌面 WGL/OpenGL BLOCKED_ENVIRONMENT，Unicode self-check PASS，未进行玩家验收。

F21.04 和补充实验已完成。189 场未决延长后 84 胜、105 负，全部前缀一致。合成单挑结果见 F21 §15。保留 M0，未修改正式数值、剧情、美术及其他延期项。更换公式仍需单独产品决策。

## Historical handoff · F21.04B

F21.04 [PR #312](https://github.com/valuetodays/rpg-next/pull/312) 已合并，[PR CI #855](https://github.com/valuetodays/rpg-next/actions/runs/52439299642) 和独立 [Main CI #856](https://github.com/valuetodays/rpg-next/actions/runs/52439906007) FULL SUCCESS。main `f339ca69ce378b212ff6cfb6496335beb9493384`，两轮各 171 XML / 831/831（Core 370、GDX 461），零失败、错误及跳过，原测试标识全部保留，F15 205 行排序后相同，F21.01、F21.03 XML 统计输出不变。plan、五阶段、audit、build 和生产 GDX JAR 隔离检查通过，errors=[]。桌面 WGL/OpenGL BLOCKED_ENVIRONMENT，Unicode self-check PASS，未进行玩家验收。

F21.04B 候选。原 32 回合下 M0 有 189/960 场未决，保留全部原样本并在相同输入下重跑这 189 场至最多 128 回合，核对前 32 回合完整命令及结果，另验完整隔离 M0。新增一项 GDX，预计 172 XML / 832，待精确 PR 和独立 Main FULL。正式 M0、数值、剧情、图片及延期项均不变。

## Historical handoff · F21.04

F21.04 候选。对主角三级成长、四种装备、四档 MP 和两档敌攻、五档敌防执行隔离单挑，960 组 M0 报告全等后比较六个模型/参数。新增 2 项 GDX，预计 171 XML / 831，待精确 PR 与独立 Main FULL。合成压力实验单独计数，维持正式 M0、数值、剧情、图片及延期项不变。

## Historical handoff · F21.01–03 accepted

F21.03 [PR #310](https://github.com/valuetodays/rpg-next/pull/310) 已合并，[PR CI #850](https://github.com/valuetodays/rpg-next/actions/runs/52432036782) 和独立 [Main CI #851](https://github.com/valuetodays/rpg-next/actions/runs/52432874947) FULL SUCCESS。main `696211cf540c4682beb5b472a2eb50e49626885c`，两轮各 170 XML / 829/829（Core 370、GDX 459），零失败、错误及跳过，原测试标识全部保留，F15 205 行排序后相同。plan、五阶段、audit、build 成功，errors=[]。桌面 WGL/OpenGL BLOCKED_ENVIRONMENT，Unicode self-check PASS，未进行玩家验收。

F21.01–03 本轮研究工程完成。仅两种真实遭遇，12 个路线场景对应 5 组不同输入。480 对 M0 完整报告相等，2880 行结果两轮一致。保留现行 M0 和全部正式数值。未进行玩家验收，不自动调整公式或开启新的产品功能。详见 F21 §11。

## Historical handoff · F21.03

F21.02 [PR #309](https://github.com/valuetodays/rpg-next/pull/309) 已合并，[PR CI #848](https://github.com/valuetodays/rpg-next/actions/runs/52430233619) 和独立 [Main CI #849](https://github.com/valuetodays/rpg-next/actions/runs/52431026229) FULL SUCCESS。main `5410eb9828ab09a86567e50ff801347a2a739889`，两轮各 170 XML / 828/828（Core 370、GDX 458），零失败、错误及跳过，原测试标识全部保留，F15 205 行排序后相同。plan、五阶段、audit、build 成功，errors=[]。桌面 WGL/OpenGL BLOCKED_ENVIRONMENT，Unicode self-check PASS，未进行玩家验收。

F21.03 候选：按战前输入去重，补充伤害武学 MP 与实扣统计、CSV/JSON 导出、直接伤害曲线数据及生产 GDX JAR 隔离检查。预计 170 XML / 829，待精确 PR 和独立 Main FULL、制品复算。保持正式公式、内容和所有延期项不变。

## Historical handoff · F21.02

F21.02 候选。测试侧复用 F15 真实路线快照、命令选择与策略，仅在临时类加载器替换直接伤害。480 个 M0 完整报告全部相等后才进入五个候选；预计 170 XML / 828，待精确 PR 与独立 Main FULL 核验，正式公式、数值、剧情与资源不变。

## Historical handoff · F21.01 accepted

F21.01 [PR #307](https://github.com/valuetodays/rpg-next/pull/307) 已合并，精确 [PR CI #844](https://github.com/valuetodays/rpg-next/actions/runs/52426835137) 与独立 [Main CI #845](https://github.com/valuetodays/rpg-next/actions/runs/52427704183) 均 FULL SUCCESS，main `35a0754d7d1ba7dfd3d07f0d1bfd08f0fb28790b`。两轮各 169 XML、827/827（Core 370、GDX 457），零失败、错误、跳过，原 824 个测试标识全部保留，新增 3 项。PR/Main 标识一致，F15 共 205 条输出排序后与基线一致。plan、Windows 五阶段、scope audit、build 成功，errors=[]。两种路径的桌面验证均受 WGL/OpenGL 限制 BLOCKED_ENVIRONMENT，Unicode self-check PASS，未执行玩家验收。

F20 全部工程验收完成。F21.01 合成单次命中实验完成，M0 实扣与真实引擎 640/640 一致，六组共 3840 行，未调整正式公式、数值、剧情、图片或存档。下一阶段 F21.02 先设计隔离及 M0 trace 全等检查，尚未进行整场候选战斗或实际玩家验收。

## Historical handoff · F20.04 工程验收 / F21.01 候选

F20.04 [PR #306](https://github.com/valuetodays/rpg-next/pull/306) 已合并，精确 [PR CI #842](https://github.com/valuetodays/rpg-next/actions/runs/52424929699) 与独立 [Main CI #843](https://github.com/valuetodays/rpg-next/actions/runs/52425854237) 均 FULL SUCCESS，main `d58b665c5a1c3de8c8d33d40ed29ef5e9cfadde8`。两轮各 168 XML、824/824（Core 370、GDX 454），零失败、错误、跳过，原 821 个测试标识全部保留，新增 3 项。PR/Main 标识一致，F15 共 205 条输出排序后与基线一致。plan、Windows 五阶段、scope audit、build 成功，errors=[]。两种路径的桌面验证均受 WGL/OpenGL 限制 BLOCKED_ENVIRONMENT，Unicode self-check PASS，未执行玩家验收。

F19 及 F20 已通过自动化工程验收。F21.01 启动，纯测试侧 DamageResearchTest 对照正式引擎 640 组合成单次命中，记录六种模型/参数的 3840 行 CSV。新增 3 项 GDX 测试，预计 169 XML / 827，待精确 PR 和独立 Main FULL。F21.02 真实路线配对及 F21.03 报告尚未实施。正式公式、内容 v22、综合试玩版、数值、图片及延期项不变。

## Historical handoff · F20.03 工程验收 / F20.04 候选

F20.03 [PR #305](https://github.com/valuetodays/rpg-next/pull/305) 已合并，精确 [PR CI #840](https://github.com/valuetodays/rpg-next/actions/runs/52423095297) 与独立 [Main CI #841](https://github.com/valuetodays/rpg-next/actions/runs/52424011893) 均 FULL SUCCESS，main `2f27c61e998855efc519260ae481e6c7f3bf0a94`。两轮各 167 XML、821/821（Core 370、GDX 451），零失败、错误、跳过，原 817 个测试标识全部保留，新增 4 项。PR/Main 标识一致，F15 共 205 条输出排序后与基线一致。plan、Windows 五阶段、scope audit、build 成功，errors=[]。两种路径的桌面验证均受 WGL/OpenGL 限制 BLOCKED_ENVIRONMENT，Unicode self-check PASS，未执行玩家验收。

F20.04 候选：隔离章节加载真实输入、绕行、确认取消、ONCE 重试、整组 NPC 预留稳定后拒绝关闭、移出重试、站在开放格实际磁盘存读、非法关闭存档拒绝且原会话不变、换图及新局。回放分离跨图持久状态与单次加载动作历史。结合既有 Core 预留、路线、闭门邻格交互及世界 NPC 回归，新增 3 项 GDX 测试，预计 168 XML / 824，待精确 PR 和独立 Main FULL。工程验收后才启动 F21，正式内容、图片、数值、人工试玩及既定延期项不变。

## Historical handoff · F20.02B2b 工程验收 / F20.03 候选

F20.02B2b [PR #304](https://github.com/valuetodays/rpg-next/pull/304) 已合并，精确 [PR CI #838](https://github.com/valuetodays/rpg-next/actions/runs/52421380032) 与独立 [Main CI #839](https://github.com/valuetodays/rpg-next/actions/runs/52422109228) 均 FULL SUCCESS，main `4d709196422eb9f50be5ec1fad584daf1b02f5c5`。两轮各 166 XML、817/817（Core 370、GDX 447），零失败、错误、跳过，原 812 个测试标识全部保留，新增 5 项。PR/Main 标识一致，F15 共 205 条输出排序后与基线一致。plan、Windows 五阶段、scope audit、build 成功，errors=[]。两种路径的桌面验证均受 WGL/OpenGL 限制 BLOCKED_ENVIRONMENT，Unicode self-check PASS，未执行玩家验收。

F20.03 候选：按本地图组和 blockedWhen 解析动作可能写入值，关联依赖及浏览器，审查缺少开启动作的初始关闭组，区分静态潜在通路与实时 scan。V 面板读取状态及最近实际动作，回放新增 obstacle 和 obstacleResult 只读断言，自动寻路使用有效通行。新增 4 项 GDX 隔离测试，预计 167 XML / 821，待精确 PR 和独立 Main FULL。F20.04 综合回归验收后才可启动 F21。正式内容、数值、图片及延期项保持不变。

## Historical handoff · F20.02B2a accepted / F20.02B2b candidate

F20.02B2a [PR #303](https://github.com/valuetodays/rpg-next/pull/303) 已合并。[PR CI #835](https://github.com/valuetodays/rpg-next/actions/runs/52329353368) 与独立 [Main CI #836](https://github.com/valuetodays/rpg-next/actions/runs/52336114832) 均 FULL SUCCESS，main `d1a927634f81e6d638df4177b4002373cfb87eaf`。两轮各 165 XML、812/812（Core 61 XML / 365，GDX 104 XML / 447），零失败、错误及跳过。对照 #833 保留全部 805 个测试标识，新增 7 个 Core，两轮标识相同，三轮 F15 205 条输出按行排序完全一致。plan、Windows 五阶段、audit、build 成功，errors=[]。空格及中文路径桌面均因 WGL/OpenGL 缺失 BLOCKED_ENVIRONMENT，Unicode self-check PASS，未执行玩家验收。 [验收记录](https://github.com/valuetodays/rpg-next/pull/303#issuecomment-8169679709)。

F20.02B2b 候选：基础内容和章节地图共用障碍组解析及 SET_OBSTACLE，保留声明顺序与严格布尔值，目录提供只读旗标引用，复用既有全局写入隔离及保护格校验，补充独立章节入口保护。新增 5 项 Core 隔离测试，预计 166 XML / 817（370 + 447），待精确 PR 与独立 Main FULL、标识和 F15 比对。正式 v22、综合试玩版、图片、数值及延期项不变。下一阶段 F20.03 工具与手册，F20.04 综合回归后才启动 F21。

## Historical handoff · F20.02B1 accepted / F20.02B2a obstacle action candidate

F20.02B1 [PR #302](https://github.com/valuetodays/rpg-next/pull/302) 已合并，精确 [PR CI #832](https://github.com/valuetodays/rpg-next/actions/runs/52323572433) 与独立 [Main CI #833](https://github.com/valuetodays/rpg-next/actions/runs/52327002319) FULL SUCCESS；实际 main `f857f9a8fd97e663fc0b2f24912c24a0d97b7d29`，两轮实际 165 XML / 805/805（Core 61 XML/358、GDX 104 XML/447），零失败、错误、跳过；保留旧 800 个 test IDs，新五项，PR/Main 805 IDs 与 F15 205 条输出完全一致，scope audit errors=[]。[PR 实证](https://github.com/valuetodays/rpg-next/pull/302#issuecomment-8155318247) / [Main 实证](https://github.com/valuetodays/rpg-next/pull/302#issuecomment-8155494234)。桌面 WGL/OpenGL BLOCKED_ENVIRONMENT，Unicode self-check PASS，非玩家验收。 F20.02B2a 候选：内部 Java SetObstacle 专用终止动作、当前地图/PLAYER/ALL 独占校验、实际占用与预留保护、off-grid NPC ledger 检查、显式开关及幂等、失败和取消不消耗 ONCE、终止动作 trace、旗标角色隔离（任务/物品/迁移、会话成员与结局）。仍不开放外置配置，普通旗标写入门禁不变。新增七项 Core 隔离回归，预计 165 XML / 812（Core365、GDX447），未本地运行；待精确 PR 和独立 Main FULL 实测。F20.02B2b 扩展严格外置解析、完整内容引用和跨图路线保护；F20.03 工具、F20.04 综合后才启动 F21 实验。正式 v22、数值、图片、剧情、人工集中试玩及既定延期项不变。 [详细设计](docs/design/f20-dynamic-obstacles.md) §15–16。

## Historical handoff · F20.02A accepted / F20.02B1 runtime projection candidate

F20.02A [PR #301](https://github.com/valuetodays/rpg-next/pull/301) 已合并，精确 [PR CI #830](https://github.com/valuetodays/rpg-next/actions/runs/52309546600) 与独立 [Main CI #831](https://github.com/valuetodays/rpg-next/actions/runs/52319667596) FULL SUCCESS，实际 main `fa28c86a0568c97b945b0410d7bab9283d0bb8fc`。两轮实际 165 XML / 800/800（Core 61 XML/353、GDX 104 XML/447），零失败、错误、跳过；全部 test IDs 及 F15 205 条输出一致，scope audit errors=[]。[独立实证](https://github.com/valuetodays/rpg-next/pull/301#issuecomment-8154645939)。桌面 WGL/OpenGL BLOCKED_ENVIRONMENT，Unicode self-check PASS，非玩家验收。 F20.02B1 候选：内部构造的障碍地图接通 GameProgress 有效碰撞、脚本 WalkTo、队员入场、NPC 日程、交互站位、跨图与同版本 runtime snapshot（含 off-map NPC、静态重定位入档校验）。不开放外置解析或专用旗标动作，普通旗标写入限制保持。原 A 临时 fail-closed 测试 ID 保留，契约改为运行时实际阻挡及非法落点拒绝；增加五项 Core 隔离回归，预计 165 XML / 805（Core358、GDX447），未本地运行，待精确 PR 与独立 Main FULL 实测。F20.02B2 补齐 SET_OBSTACLE、角色/旗标冲突校验、外置配置及原子关闭后方可开放作者功能；F20.03 工具、F20.04 综合回归后才启动 F21 实验。正式 v22、数值、图片、剧情、人工集中试玩和既定延期项不变。 [详细设计](docs/design/f20-dynamic-obstacles.md) §13–14.

## Historical handoff · F20.01 accepted / F20.02A metadata validation candidate

F20.01 [PR #300](https://github.com/valuetodays/rpg-next/pull/300) 已合并，精确 [PR CI #828](https://github.com/valuetodays/rpg-next/actions/runs/52288349854) 与独立 [Main CI #829](https://github.com/valuetodays/rpg-next/actions/runs/52289557650) FULL SUCCESS，实际 main `4f3229e5de9299c236ec654668e9e213880168b9`。两轮实际 164 XML / 792/792（Core 60 XML/345、GDX 104 XML/447），零失败、错误、跳过；保留 785 个旧 test IDs、新增 7，PR/Main IDs 与 205 条 F15 输出完全一致，scope audit errors=[]。[PR 实证](https://github.com/valuetodays/rpg-next/pull/300#issuecomment-8149371874) / [Main 实证](https://github.com/valuetodays/rpg-next/pull/300#issuecomment-8152438219)。桌面 WGL/OpenGL BLOCKED_ENVIRONMENT，Unicode self-check PASS，非玩家验收。 F20.02A 候选：EventMap 不可变障碍组元数据与既有构造、EventCatalog 全局专用旗标（禁止普通/嵌套/资源事务写入、整数变量和 NPC presence 冲突）、默认/NPC/显式临时出生格、地图跨图落点、定向门入口及世界 NPC 跨图双端保护。普通交互区域、普通条件与巡逻 waypoint 仍允许。为避免未接通的动态状态被忽略，本批 RuntimeCoordinator 对非空障碍目录 fail closed；不解析外置障碍和 SET_OBSTACLE。8 项 Core 隔离回归，预计 165 XML / 800（Core353、GDX447），未本地编译运行（当前环境无 JDK 编译器），以两轮 FULL 实际 XML 为准。F20.02B 接通有效碰撞/全部运行时路线、存档和专用旗标事务后方可开放外置配置；F20.03 工具、F20.04 综合后才启动 F21 实验。正式 v22、战斗数值、图片、剧情、人工集中试玩及既定延期项不变。 [设计](docs/design/f20-dynamic-obstacles.md)。

## Historical handoff · F20.00 accepted / F20.01 core candidate

F20.00 [PR #299](https://github.com/valuetodays/rpg-next/pull/299) 已合并，精确 [PR CI #826](https://github.com/valuetodays/rpg-next/actions/runs/52286812136) 与独立 [Main CI #827](https://github.com/valuetodays/rpg-next/actions/runs/52286997137) DOCS SUCCESS，实际 main `9eb51c71fa31e3cb7e0ce1cf22cc36433d15fffd`，plan/audit 无错误、仅四 Markdown、Windows 按 DOCS 跳过。[实际验收](https://github.com/valuetodays/rpg-next/pull/299#issuecomment-8148998727)。最近 FULL Main #825 仍为 163 XML / 785/785（Core338、GDX447）。 F20.01 候选：不可变 DynamicObstacles 地图目录和旗标投影，GridMovement 有效地形、动态阻挡结果与初始/新增演员校验、纯 prepareObstacleChange 整组占用/预留预检，返回 PREPARED/UNCHANGED/OCCUPIED/RESERVED；PREPARED 才授权同线程立即提交旗标，不保存另一份状态。旧构造和静态碰撞不变，本批无外置配置或实际会话接入。新增 7 项 Core 测试，本地 Java25 定向编译及 JUnit 11/11（含原 GridMovementTest 4 项），非全量；预计 164 XML / 792（Core345、GDX447），待精确 PR / 独立 Main FULL 实测及 F15 输出比较。F20.02 接入内容与完整安全路线，F21 等 F20.04 验收；正式 v22、战斗数值、图片、剧情、人工集中试玩及既定延期项不变。 [设计](docs/design/f20-dynamic-obstacles.md)。

## Historical handoff · F19 accepted / F20.00 design candidate

F19.01–04 已完成工程验收。[PR #298](https://github.com/valuetodays/rpg-next/pull/298) 已合并；精确 [PR CI #824](https://github.com/valuetodays/rpg-next/actions/runs/52284263117) 与独立 [Main CI #825](https://github.com/valuetodays/rpg-next/actions/runs/52285303401) FULL SUCCESS，实际 main `cefa8d051f5f8defa540c22e980f96a4260b6486`。两轮实际 163 XML、785/785（Core 59 XML / 338，GDX 104 XML / 447），零失败、错误、跳过；原 780 项全部保留，PR/Main 全部 785 test IDs 及 F15 205 条输出一致，scope audit errors=[]。[PR 实证](https://github.com/valuetodays/rpg-next/pull/298#issuecomment-8148715352) / [Main 实证](https://github.com/valuetodays/rpg-next/pull/298#issuecomment-8148886727)。实际桌面 BLOCKED_ENVIRONMENT（WGL/OpenGL），Unicode self-check PASS；不等同玩家验收。 F20.00 [详细设计](docs/design/f20-dynamic-obstacles.md) 候选仅文档，待精确 PR 与独立 Main DOCS SUCCESS；再按 F20.01 纯动态碰撞、F20.02 外置配置与安全运行时、F20.03 作者工具、F20.04 综合回归实施。F21 实验待 F20 完整工程验收。正式 v22、战斗数值、图片、剧情、人工集中试玩及既定延期项不变。

## Historical handoff · F19.03 accepted / F19.04 integration candidate

F19.03 已完成工程验收：[PR #297](https://github.com/valuetodays/rpg-next/pull/297)，精确 [PR CI #822](https://github.com/valuetodays/rpg-next/actions/runs/52279481720) 与独立 [Main CI #823](https://github.com/valuetodays/rpg-next/actions/runs/52283160103) FULL SUCCESS，实际 main `b7d6b1b4c87c4b5c8ff326f8094e6540c839857f`。两轮各 162 XML、780/780（Core335、GDX445），零失败、错误、跳过；原 778 项全部保留，F15 205 条输出一致，scope audit errors=[]。[实际验收](https://github.com/valuetodays/rpg-next/pull/297#issuecomment-8148522583)。 F19.04 候选仅新增/扩展隔离自动化测试，三项 Core 回归（第四队员超限守卫、多个技能后项失败、含装备拥有量 99 的奖励拒绝），两项 GDX 回归（外置普通秘籍/武学/任务的多资源奖励、费用不足后真实重试、确认取消、只执行一次、条件选项、真实战斗、同版本磁盘存读档、新游戏清理；StoryReplay 验证选项及成功/失败结果）。预计 163 XML / 785（Core338、GDX447），待两轮 FULL。F19.01–03 既有所有回归保留，正式 v22、数值、图片、剧情、存档格式、人工集中试玩与既定延期项不变。F20 在 F19 完整工程验收后，F21 在 F20 后。

## Historical handoff · F19.02 accepted / F19.03 author tools candidate

F19.02 已完成工程验收：[PR #296](https://github.com/valuetodays/rpg-next/pull/296)，精确 [PR CI #819](https://github.com/valuetodays/rpg-next/actions/runs/52274203947) 与独立 [Main CI #820](https://github.com/valuetodays/rpg-next/actions/runs/52277015310) FULL SUCCESS，实际 main `ee093bde4928508eb2871d58e2a543161be98347`。两轮 162 XML、778/778（Core335、GDX443），零失败、错误、跳过；原 772 项全部保留，F15 205 条输出相同，scope audit errors=[]。[验收记录](https://github.com/valuetodays/rpg-next/pull/296#issuecomment-8147622514)。 F19.03 候选：开发工具识别组合事务的子操作路径（非独立执行步）、旗标生产与习武／银两／物品可能来源；内容审查识别事务奖励、缺少物品费用来源，可能资源依赖不计入循环；剧情浏览器展示子操作、守卫和更新；即时诊断仅展示当前事实和当前 map load 最新终止 trace；StoryReplay 增加 transaction event SUCCESS|FAILED 断言，复用现有资源与技能断言。新增两项隔离回归，预计 162 XML / 780（Core335、GDX445），待精确 PR 与独立 Main FULL；F19.04 仍执行综合回归。正式 v22、战斗数值、图片、人工试玩、既定延期项不变。

## Historical handoff · F19.01 accepted / F19.02 execution candidate

F19.01 已通过 [PR #294](https://github.com/valuetodays/rpg-next/pull/294)（PR CI #814 / Main CI #815 FULL SUCCESS），实际 161 XML、772/772（Core329、GDX443），零失败、错误、跳过；F15 205 条输出一致，scope audit errors=[]。[实际验收](https://github.com/valuetodays/rpg-next/pull/294#issuecomment-8146336480)。F21 计划 PR #295 已通过 PR #816 / Main #817 DOCS SUCCESS，当前候选基线 `787ebd71f51a87070d9598239e9ef4535b5bf2c2`。[实际记录](https://github.com/valuetodays/rpg-next/pull/295#issuecomment-8146361180)。 F19.02 候选接入 RESOURCE_TRANSACTION、严格连续子操作解析、引用校验、真实 GameSession 同步提交、失败提示与原有 trace；六项隔离测试覆盖确认取消、成功只一次、费用不足、后续武学/守卫拒绝、溢出/容量、无效配置与终止边界。预计 162 XML / 778（Core335、GDX443），待精确 PR 与独立 Main FULL。工具扩展在 F19.03，综合回归在 F19.04；正式内容 v22、数值、图片、人工集中试玩及既定延期项不变。

## Historical handoff · F19 design accepted / F19.01 pure preparation candidate

F19.00 详细设计已通过 PR #812 / Main #813 DOCS SUCCESS，实际 main 4b3ea6c1d49f1317488a2049aa256e9ca4ca46be，scope audit errors=[]。[验收证据](https://github.com/valuetodays/rpg-next/pull/293#issuecomment-8145960281)。最近 FULL #811 762/762（Core319、GDX443）。F19.01 候选新增 ResourceTransactionSpec 与纯 ResourceTransactionPreparation，白名单/上限/重复/守卫层级、只读状态投影、结构化失败及十项回归，预计 772，待精确 PR 和独立 Main FULL。未接入实际事件执行；正式 v22、图片、剧情、数值及人工试玩延期不变。

## Historical handoff · F18 accepted / F19 detailed design candidate

F18.01–04 工程验收完成：PR #292 / PR #810 / Main #811 FULL SUCCESS，实际 main 97924c42213be3042273e5a557ec7f5d84c001f6，两轮各 160 XML 762/762（Core319、GDX443），原 759 项全保留，F15 205 条输出一致，scope audit errors=[]。[实际验收证据](https://github.com/valuetodays/rpg-next/pull/292#issuecomment-8145890525)。F19 详细设计候选（§18）：首期银两、普通物品、独立习武和 guarded flags 一次提交；F19.01 纯准备器，02 外置指令和执行，03 工具，04 隔离综合回归。先验收设计 DOCS 门禁；不改变正式 v22、综合版 01、图片、数值、人工试玩和既定延期项。

## Historical handoff · F18.03B accepted / F18.04 isolated integration candidate

PR #291 / PR #808 / Main #809 FULL SUCCESS，实际 main 1b73da42db991ef965db3ecf2c480a3f9293330e，两轮各 159 XML 759/759（Core319、GDX440），原 756 项全保留，F15 205 条输出一致，审计无错误。[实际验收证据](https://github.com/valuetodays/rpg-next/pull/291#issuecomment-8145496827)。F18.04 候选新增三项外置隔离综合回归：真实游玩学习/战斗/成长/同版存读档，队员离队及重入，条件化选项和剧情工具；预计 762，待精确 PR 与独立 Main FULL。正式 v22、综合版 01、人工试玩、图片、数值及既定延期项不变。

## Historical handoff · F18.03A accepted / F18.03B skill condition candidate

PR #290 / PR #806 / Main #807 FULL SUCCESS，实际 main abf02c8474e340debc8333f8129cb1e5256fef67，两轮各 159 XML 756/756（Core317、GDX439），原 753 项全保留，F15 205 条输出一致，审计无错误。[实际验收证据](https://github.com/valuetodays/rpg-next/pull/290#issuecomment-8145172308)。#805 编译失败仅修正测试括号；正式 v22、综合版 01、人工试玩、图片、数值及既定延期项不变。 F18.03B 候选增加 CHARACTER_HAS_SKILL（在队有效武学、缺上下文 UNKNOWN）、事件/选项参考校验、诊断/重放、可能来源依赖及手册，新增三项回归，待精确 PR 和独立 Main FULL。F18.04 再做隔离完整游玩链路及工具细项复查。

## Historical handoff · F18.02B accepted / F18.03A learn action candidate

[F18–F20 计划及验收](docs/design/f18-f20-engine-capabilities.md)：F18.02B 工程验收完成：PR #289 / PR #803 / Main #804 FULL SUCCESS，实际 main 9bfe9cc766b2112cd2d63447a933388a7b53bec1，两轮各 158 XML 753/753（Core314、GDX439），原 748 项全保留，F15 205 条输出一致，审计无错误。[实际验收证据](https://github.com/valuetodays/rpg-next/pull/289#issuecomment-8144754965)。#802 首轮失败记录保留，修正仅测试读档后输入释放。F18.03A 候选增加 LEARN_SKILL 终止资源动作、在队角色/武学引用验证、剧情事务及内容审查分类，新增三项测试，待两轮 FULL；F18.03B 后接武学持有条件及工具。正式 v22、综合版 01、人工测试、图片/美术、数值及既定延期项不变。

## Historical handoff · F18.02A accepted / F18.02B save candidate

[F18–F20 计划及验收](docs/design/f18-f20-engine-capabilities.md)：F18.02A 工程验收完成：PR #288 / PR #800 / Main #801 FULL SUCCESS，实际 main aad0db8d891a66f58195661c49104c0004694db5，两轮各 157 XML 748/748（Core309、GDX439），原 745 项全保留、F15 205 条输出一致，审计无错误。[实际验收证据](https://github.com/valuetodays/rpg-next/pull/288#issuecomment-8144158744)。本轮 F18.02B 增加独立习得武学 ID 的同版本持久化，v6 仅用于有独立学习记录的角色存档；既有 v4/v5 契约保留，不新增跨版迁移，新增五项候选测试，待两轮 FULL。F18.03 再接剧情指令/条件及工具。正式 v22、综合版 01、图片、数值、人工集中试玩及延期项不变。

## Historical handoff · F18.01 accepted / F18.02A catalog candidate

[F18–F20 计划及验收](docs/design/f18-f20-engine-capabilities.md)：F18.01 工程验收完成：PR #287 / PR #798 / Main #799 FULL SUCCESS，实际 main ffa01a0dc3d622e2e350463c22d0112d353d52b6，两轮各 156 XML 745/745（Core 306、GDX 439），保留原 741 项、F15 205 条输出一致，审计无错误。[实际验收证据](https://github.com/valuetodays/rpg-next/pull/287#issuecomment-8143874745)。本轮 F18.02A 保留完整全局武学目录（包括未分配技能），新增三项测试候选，待两轮 FULL；02B 再接同版本存档。正式 v22、综合版 01、人工集中试玩、F17.B/图片及既定延期项不变。0.0.1 前不要求跨版本存档兼容。

## Historical handoff · F18.01 independent skill domain candidate

[F18–F20 计划及 F18.01 内核候选](docs/design/f18-f20-engine-capabilities.md)：计划 PR #286 / PR CI #796 / Main #797 DOCS SUCCESS。F18.01 CharacterState 独立武学列表、有效武学顺序/去重及不可变状态转换，新增四项测试，待 FULL PR/main；不接入外置脚本/存档/正式内容。F18.02 再做分类武学目录和同版本持久化。最近已通过 FULL #789 741/741，F17.B 与所有图片相关研发、人工集中试玩、正式内容和数值、全部延期项保持。

## Historical handoff · F18–F20 non-art engine gaps

[F18–F20 引擎补缺实施计划](docs/design/f18-f20-engine-capabilities.md)：用户暂停 F17.B 及图片相关研发，授权按 F18 独立武学习得→F19 组合事务→F20 动态地图障碍顺序研发；F21–23 后续评估。先 DOCS 计划，再 F18.01 纯状态/02 内容与存档/03 脚本工具/04 隔离真实回归。F17.A PR #285 / CI #794 / Main #795 DOCS SUCCESS，最近 FULL #789 156 XML 741/741。正式 v22、综合版 01、人工集中试玩及延期项保持，不改正式剧情数值、图片、母稿、旧候选或反馈 Issue。0.0.1 前不要求跨版本存档兼容。

## Historical handoff · F17.A candidate provenance lock

[F17.A 候选锁定与来源对照](docs/design/f17-a-candidate-provenance.md)：F17 盘点 PR #284 / CI #792 / Main #793 DOCS SUCCESS。用户授权 F17.A；实际重读 10 个独立美术源包（454条目、366 PNG 解码），D 的 48/51 PNG 与独立导出字节一致，另 3 与 Git 两正式占位及 B4 白沿草夹具一致；45 首期复用候选、4 char_d 未登场保留、2 占位回退。本轮 DOCS 候选，不更改美术/代码/测试/正式内容，下一阶段 F17.B 先纸鸢支线 B1a–d 隔离制作。最近 FULL #789 741/741；人工集中试玩、正式迁移、全部延期项保持。跨版本存档政策不变。

## Historical handoff · F17 resource readiness audit and plan

[F17 资源准备度审查与制作顺序](docs/design/f17-chapter-01-asset-readiness.md)：F17.00/01 真实静态盘点及 F17.02 计划形成，待本轮 DOCS PR/main。正式 v22 实际两张占位 PNG；历史 D/B3 真实 ZIP 已复核，D 71/71 内容、51/51 PNG 与当前摘要清单相符，B3 70/70 内容、50/50 PNG；未将候选当成正式成品或最新玩家验收。优先复用、补当前可达人物及纸鸢敌人、场景物件、视听，实施前须确认方向。本轮只改文档。F16.02 PR #283 / PR CI #790 / Main CI #791 DOCS SUCCESS；最近 FULL Main #789 156 XML、741/741（Core 302、GDX 439，零失败、错误及跳过）。人工集中试玩及全部延期项不变，26 个开放 Issue 不关闭。0.0.1 前不要求跨版本存档兼容。

## Historical handoff · F16.01 工程验收完成 / F16.02 集中验收清单

[F16 工程证据与集中验收入口](docs/design/f16-chapter-01-product-readiness.md) §7–8：PR #282 / PR #788、Main #789 FULL SUCCESS，工程 main a1237ac0319b0f2f702e5cf38b9c77ae0587a864，两轮各 156 XML、741/741（Core 302、GDX 439），原 740 项和 F15 205 条统计均保留一致，审计无错误；desktop BLOCKED_ENVIRONMENT。F16.02 整理一次集中试玩、正式/综合/小屋入口、真实反馈边界，待 DOCS PR/main；F16.03 暂无新的通用引擎缺口证据。正式 v22、综合版 01、存档政策及全部延期项不变，人工集中试玩继续暂缓，26 个开放 Issue 不关闭。

## Historical handoff · F16.00 评估完成 / F16.01A 失败恢复候选

[F16 评估与证据](docs/design/f16-chapter-01-product-readiness.md) §5–6：PR #281 / PR #786、Main #787 DOCS SUCCESS，工程基线 #783 FULL 740/740。新增 1 项真实仓房失败、标题同版本磁盘档恢复、重新胜利及原结局回归，待两轮 FULL；不改变生产代码、正式内容、存档政策及延期范围。集中试玩暂缓。

## Historical handoff · F16.00 第一章产品化准备度复查 / F16.01 待实施

[F16 评估及研发顺序](docs/design/f16-chapter-01-product-readiness.md)：基线 22b6bf6f，Main #785 DOCS，工程 #783 FULL 740/740。核查 26 个开放 Issue，保留状态。F16.01 先复用并评估真实战斗失败后当前版本磁盘档恢复及重新胜利/结局路径，缺口才补测试，不新增产品机制；F16.02 集中验收清单收口，不要求立即实际试玩。正式 v22、综合版 01、F12.08 隔离、存档政策、全部延期项和母稿不变。F16.00 仅文档候选，待 DOCS PR/main。

## Historical handoff · F15.01–04 综合工程验收完成

[F15 最终工程证据](docs/design/f15-battle-simulation-and-balance.md) §7.14–7.15：PR #279 / PR #782、Main #783 FULL 各 156 XML、740/740（Core 302、GDX 438），F14 719 个测试全部保留，F15 新增 21；205 条统计输出一致，范围审计无错误，桌面 BLOCKED_ENVIRONMENT。03C 八条真实路线冻结战前状态、960 样本、640 配对，单因素隔离候选仅临时包；正式攻击值仍为 8。04 综合回归采用最终 FULL 及跨阶段 Git 差异，归档仅文档，不新增测试或产品代码。正式 v22、综合版 01、存档政策及延期项、反馈 Issue 不变。人工集中试玩继续暂缓；不以模拟统计决定正式战斗数值，后续新阶段先评估现状。

## Historical handoff · F15.03B2 工程验收完成 / F15.03C 隔离数值候选

[F15 实施及工程证据](docs/design/f15-battle-simulation-and-balance.md)。F15 §7.12–7.13：PR #278 / PR #780、Main #781 FULL 各 156 XML、738/738（Core 302、GDX 436），旧 736 项全部保留，PR/main 标识及 168 条 F15 统计输出一致，范围审计无错误。03C 两个独立临时包单因素攻击值候选、八条真实路线固定战前状态与双策略同 seed 配对，2 项新增回归待两轮 FULL；不修改正式 v22、综合版 01、剧情、数值、生产代码、存档政策及延期项；人工集中试玩暂缓。

## Historical handoff · F15.03B1 工程验收完成 / F15.03B2 比较报告候选

[F15 实施及工程证据](docs/design/f15-battle-simulation-and-balance.md)。F15 §7.10–7.11：PR #277 / PR #778、Main #779 FULL 各 156 XML、736/736（Core 302、GDX 434），旧 733 项全部保留，12 个实际来源、240 配对、480 样本统计完全一致。03B2 显式 compare 模式、六份 CSV、2 项新增回归候选，待两轮 FULL；默认 battleSim 不变，03C 隔离候选待实施。正式 v22、综合版 01、存档政策及延期项保持不变；不调整正式战斗数值、剧情、生产代码，人工集中试玩暂缓。

## Historical handoff · F15.03A 工程验收完成 / F15.03B1 策略对照候选

[F15 实施及工程证据](docs/design/f15-battle-simulation-and-balance.md)。F15 §7.8–7.9：PR #276 / PR #776、Main #777 FULL 各 156 XML、733/733（Core 302、GDX 431），旧 731 项全部保留，八条完整路线、12 个观测来源、10 组配对、240 样本统计一致，范围审计无错误。03B1 新增测试侧 TACTICAL_V1 与 BASIC_V1 同状态同 seed 比较，3 项回归候选，待两轮 FULL。03B2 再接开发报告入口，03C 隔离候选；正式 v22、综合版 01、存档政策及延期项不变，不调整正式战斗数值、剧情或生产代码，人工集中试玩暂缓。

## Historical handoff · F15.02B 工程验收完成 / F15.03A 路线对照候选

[F15 实施及工程证据](docs/design/f15-battle-simulation-and-balance.md)。F15 §7.6–7.7：PR #275 / PR #774、Main #775 FULL 各 156 XML、731/731（Core 302、GDX 429），旧 728 项全部保留，PR/main 标识及模拟统计一致，范围审计无错误。03A 仅开发侧八条实际完成路线的独立战前观测及配对 seed，2 项新增测试候选，待两轮 FULL；策略对照与隔离候选数值实验留后续。正式 v22、综合版 01、存档政策及延期项不变；不调整正式战斗数值、剧情或生产代码，人工集中试玩暂缓。

## Historical handoff · F15.02A 工程验收完成 / F15.02B 候选

[F15 实施及工程证据](docs/design/f15-battle-simulation-and-balance.md) §7.4–7.5：PR #274、PR #771 和 Main #772 FULL，各 155 XML、728/728（Core 302、GDX 426），旧 726 项全部保留，范围审计无错误，200 个样本统计输出一致。02B 仅开发 battleSim 与四份 CSV 报告，待两轮 FULL。维持正式 v22、综合版 01、存档政策、所有延期项及反馈 Issue，不调整正式战斗数值或生产代码，人工集中试玩暂缓。

## Historical handoff · F15.01 工程验收完成 / F15.02A 候选

[F15 实施及工程证据](docs/design/f15-battle-simulation-and-balance.md) §7.2–7.3：PR #273、PR #769 和 Main #770 FULL，各 154 XML、726/726（Core 302、GDX 424），旧 719 项全部保留，范围审计无错误。F15.02A 真实路线捕获与 100 seed 独立样本统计候选，待两轮 FULL；02B 才接开发导出入口。维持正式 v22、综合版 01、存档政策、所有延期项及反馈 Issue，未调整正式战斗数值或生产代码，人工集中试玩暂缓。

## Historical handoff · F14 工程验收完成 / F15 观测计划

[F14 正式验收](docs/design/f14-story-conditions-and-variables.md) · [F15 实施计划](docs/design/f15-battle-simulation-and-balance.md)。F14.01–06 工程验收完成，代码基线 051a05367de1f00b081be8546d10808a902cd678，PR #270 / CI #763、Main #764 FULL 实测各 153 XML、719/719（Core 302、GDX 417），审计无错误，保留 #747 的全部 706 项。详见 F14 §9.11。正式 v22、综合版 01、F12.08 隔离候选、既定延期项与反馈 Issue 不变。0.0.1 前不要求跨版本存档兼容，保留同版本存读档正确性。下一步 F15.01 开发侧战斗模拟基础，先观测、不调正式数值；玩家集中试玩仍暂缓。

## Historical handoff · F14.03 / 04 · 工程完成，F14.06 综合回归

[F14 剧情条件、整数变量与存档设计](docs/design/f14-story-conditions-and-variables.md)。工程基线 bc19218ac63ac4d12afe2233a2c0dabb22a1491f，PR #269 的 #761 与 Main #762 FULL 各 718/718，153 XML，审计无错误。F14.01–05 工程完成；第二批 F14.06 综合验收尚待独立 CI。正式 v22、综合版 01、F12.08 隔离候选、旧 v4 和变量 v5 存档不变，玩家集中试玩暂缓，既定延期项和反馈 Issue 不变。F14 完成后评估 F15，不直接调整正式数值。

## Historical handoff · F14.01 / 02 / 05 / 06 · 工程验收完成

[F14 剧情条件、整数变量与存档设计](docs/design/f14-story-conditions-and-variables.md)。工程基线 97ce12c5，PR #263 的 CI #746 与 Main #747 FULL 各 706/706，审计无错误。when、ifvar 与三种变量写入已接入，旧包 v4 保留，变量包用独立 v5 槽。F14.03 和 04 尚未实施，F12.08 仍隔离。 正式 v22、综合版 01 和既定延期项保持不变。人工集中试玩暂缓。

## Historical handoff · F14.02B / 05B / 06 · 外置变量、持久化与回归

[F14 剧情条件、整数变量与存档设计](docs/design/f14-story-conditions-and-variables.md)。02A / 05A 已通过 PR #744、Main #745 FULL 各 695/695。外置章节接入 ifvar 与 SET_VAR、ADD_VAR、SUB_VAR，工具支持比较、诊断和只读重放。真实交互和存档迁移仅用隔离测试包。 正式 v22、综合版 01 和既定延期项保持不变。人工集中试玩暂缓。

## Historical handoff · F14.02A / 05A · 整数模型与存档编解码

[F14 剧情条件、整数变量与存档设计](docs/design/f14-story-conditions-and-variables.md)。01B 已通过 PR #742、Main #743 FULL 各 685/685，旧版写入器产出的固定 v4 样本已核对。新增整数声明模型、比较、范围校验和按变量表选用 v4 或 v5 的存档读写。无变量包继续使用原存档。尚未开放变量脚本。 正式 v22、综合版 01 和既定延期项保持不变。人工集中试玩暂缓。

## Historical handoff · F14.01B · 事件、提示与内容工具

[F14 剧情条件、整数变量与存档设计](docs/design/f14-story-conditions-and-variables.md)。01A 已通过 #739 / #740 FULL 各 677/677。when 接入事件、投影和预览，调试 V 展示短路原因，剧情索引区分必需和可选依赖。新增隔离 NPC、队列复查和固定 v4 字节样本。后续先做变量模型和编解码。 正式 v22、综合版 01 和既定延期项保持不变。人工集中试玩暂缓。

## Historical handoff · F14.01A · 组合条件解析与纯求值

[F14 剧情条件、整数变量与存档设计](docs/design/f14-story-conditions-and-variables.md)。抽取旧条件解码器，增加不可变表达式树、三值短路求值和全叶子遍历。覆盖优先级、别名、非法输入、列号、深度与数量边界。只在内核测试使用，外置 when 留至 01B，ifvar 继续拒绝。 正式 v22、综合版 01 和既定延期项保持不变。人工集中试玩暂缓。

## Historical handoff · F14 · 剧情条件、整数变量与存档详细设计

[F14 剧情条件、整数变量与存档设计](docs/design/f14-story-conditions-and-variables.md)。已记录设计，尚未实现。下一步 F14.01A 旧条件组合与纯求值。F13 工程基线 6695c14a，Main #734 FULL 671/671。当前正式 v22、综合版 01 和存档 v4 保持不变。人工集中试玩及既定延期项继续暂缓。

## Historical handoff · F13.01–08 · 工程完成，集中试玩暂缓

[F13 剧情模拟与内容生产验证](docs/design/f13-story-verification.md)。代码基线 6695c14a，PR #733、Main #734 FULL 各 671/671，审计无错误。storyDiff、storyCompatibility、storyReplay 和 storyBrowser 仅用于开发。七组磁盘档验证通过。保持正式 v22、综合版 01 及 F12.08 隔离候选。玩家实机暂缓，保留反馈 Issue 和全部延期项。

## Historical handoff · F13.04–08 · 场景重放与触发诊断

[F13 剧情模拟与内容生产验证](docs/design/f13-story-verification.md)。01–03 的 #731 与 #732 第 2 次 FULL 各 665/665，七组存档互读通过。开发工具扩展 V、storyBrowser 和 storyReplay。正式 v22、历史美术和默认综合版维持原状，人工集中试玩暂缓。

## Historical handoff · F13.01–03 · 版本与存档验证

[F13 剧情模拟与内容生产验证](docs/design/f13-story-verification.md)。计划已通过 #728 / #729。storyDiff 比较定义与绑定，storyCompatibility 重放隔离的版本矩阵。保持 v22 和综合版 01，未正式迁移。后续 04–08，人工集中试玩暂缓。

## Historical handoff · F13 · 实施计划

[F13 剧情模拟与内容生产验证](docs/design/f13-story-verification.md)。先做 01–03，使用隔离候选验证差异、演出和存档。后续 04–08。正式 v22 与默认综合版不变，人工试玩暂缓，保留反馈。

## Historical handoff · F12.08 · 可达性检查与隔离候选工程验收完成

[F12.08 可达性与候选验收](docs/design/f12-story-authoring.md)。工程基线 0cd35d69（#253，PR #724、Main #725 FULL，各 660/660，审计无错误）。地图交互检查已接入 storyAudit 与 storyBrowser。正式 v22 及默认综合版不变。隔离候选 chapter-01-f12-08-candidate 移除 3 个在场冲突，112 个完成事件的来源不变。未授权正式迁移。第一章及 F11 人工体验暂缓，保留反馈 Issue。

## Historical handoff · F12.08 · 地图交互复查与冗余对白候选

[F12.08 可达性与候选验收](docs/design/f12-story-authoring.md)。在 #252 基线上加入通用地图交互检查及隔离候选，逐条比对正式版与候选版的路线回执。默认正式 v22 和综合试玩不变。未经授权不迁移候选，人工集中试玩暂缓。

## Historical handoff · F12.07 · 复查完成

[F12.07 复查与验收](docs/design/f12-story-authoring.md)。工程基线 80acf1ab（#251，PR #720、Main #721 FULL，各 657/657，范围审计无错误）。八条通关与八个独立片段观测到 112/131 事件、21/30 交互演员。10 条循环提示有完成证据，3 条在场冲突保留。原 61 个缺口已按 ID 归档，余 19 项未观测。./gradlew storyBrowser 可查回执。v22 及综合版不变，第一章和 F11 集中试玩继续暂缓，未关闭反馈。

## Historical handoff · F12.07 · 剧情提示和覆盖复查

[F12.07 复查与验收](docs/design/f12-story-authoring.md)。以 #715 的 13 条提示及 61 个未观测事件为基线。八条通关与独立片段分开标识，完成以调度回执为准。保持 v22 和综合版不变，人工试玩暂缓，反馈 Issue 保留。

## Historical handoff · F12 工程完成 · 保留集中试玩

[F12 剧情编排与验收](docs/design/f12-story-authoring.md)。代码基线 2cec4c6e，#249 / PR #714 / Main #715 FULL 657/657，八路线、Chrome DOM 交互和产品 JAR 隔离通过。ifequip 检查主角穿戴，ifitem 检查背包。./gradlew storyBrowser 生成离线剧情浏览器，./gradlew storyAudit 查询与审查。13 条复查提示待内容评估，未覆盖不等同不可达。F11 与第一章人工试玩暂缓，保持正式 v22、历史美术和反馈 Issue，未授权后续新阶段。

## Historical handoff · F12.06 · 离线剧情浏览器

[F12 剧情编排与验收](docs/design/f12-story-authoring.md)。F12.05 #248 / PR #712 / Main #713 FULL 655/655，正式版八路线均通关。根目录 ./gradlew storyBrowser 生成 engine-gdx/build/reports/story/index.html。报告限定实际观测范围，外置包不借用覆盖。新增纸鸢付款取消重试样本。第一章与 F11 玩家实机暂缓。

## Historical handoff · F12.05 · 多路线剧情覆盖

[F12 剧情编排与验收](docs/design/f12-story-authoring.md)。F12.02–04 #247 / PR #710 / Main #711 FULL 653/653。正式与综合各 131 事件、255 关联、13 条复查提示。F12.05 在正式包记录八条完整路线；下一步离线浏览器。玩家暂缓实机。

## Historical handoff · F12.02–04 · 事件索引、依赖与审查

[F12 剧情编排与验收](docs/design/f12-story-authoring.md)。F12.01 #246 / PR #708 / Main #709 FULL 649/649。./gradlew storyAudit 可审查正式包或外置包，冲突阻断，潜在风险提示。后续多路线覆盖与离线浏览器，集中试玩暂缓。

## Historical handoff · F12.01 · 事件条件和指令手册

[F12 剧情编排与验收](docs/design/f12-story-authoring.md)。计划 #245 / #706、#707 DOCS 通过。ifequip 检查主角穿戴，ifitem 检查共享背包，保留数量语法。见指令手册最新索引。后续为事件索引、依赖分析与逻辑审查，人工集中试玩暂缓。

## Historical handoff · F12 · 剧情编排与内容生产工具计划

[F12 剧情编排与验收](docs/design/f12-story-authoring.md)。第一章与 F11 人工验收暂缓。用户授权按 01–06 推进，新增主角装备与共享背包事件条件。保留 v22、综合试玩、现有 CI 及未验收 Issue。

## Historical handoff · F11.06 · 工程完成，待集中试玩

[F11 实施与验收](docs/design/f11-playtest-and-content-quality.md)。工程基线 a403f02d（#243，PR #702 / Main #703 FULL，644/644，审计无错误，产品 JAR 隔离通过）。正式 v22、综合版 chapter-01-integrated-01。根目录 ./gradlew playtest，01 正常流程，02–10 实际剧情档，11 调试小屋。V 事件、B/N 翻页、G 地图、左 Shift 加速。F11 与此前第一章综合体验仅一次集中验收。托管图形受限，实机待确认，未关闭反馈。交易与当铺、村西出口、轻功、第二章、正式美术迁移、RC2 继续暂缓。

## Historical handoff · F11.04–05 · 资源审查与存档兼容

[F11 实施与验收](docs/design/f11-playtest-and-content-quality.md)。F11.02–03 #242 / PR #700 / Main #701 FULL 639/639。增加试玩包清单和物理门往返审查、D 到综合版的存档回归和产品 JAR 隔离检查。后续 F11.06 归档并交付集中验收。

## Historical handoff · F11.02–03 · 剧情面板与地图视图

[F11 实施与验收](docs/design/f11-playtest-and-content-quality.md)。F11.01 #241 / PR #698 / Main #699 FULL 637/637。试玩窗口 V 事件、B/N 翻页、G 地图，默认关闭。下一步内容审查和存档回归；第一章与 F11 集中试玩待确认。

## Historical handoff · F11.01 · 剧情检查点

[F11 实施与验收](docs/design/f11-playtest-and-content-quality.md)。计划 #240 / PR #696 / Main #697 DOCS 成功。单命令提供 11 个入口，02–10 真实通关存档，07 实际晚于 09。下一步只读事件调试。产品体验保留集中验收。

## Historical handoff · F11 研发效率与内容质量保障 · 计划

[F11 实施与验收](docs/design/f11-playtest-and-content-quality.md)。第一章综合版 #239，PR #694 / Main #695 FULL 635/635。玩家授权按 01–06 连续研发，计划合并并核验 main 后实施。仅在隔离试玩中开放调试，沿用真实剧情与存读档。全阶段结束再与第一章综合体验一起集中验收，保留未验收 Issue 和暂缓范围。

## Historical handoff · 第一章综合体验完善 02–06

[阶段计划与集中验收](docs/design/chapter-01-integrated-playtest.md)。入口 #238 / Main #692 FULL 631/631。综合版 chapter-01-integrated-01 集成 F10.12 与 C3-19，沿用 C24 和 D。仅需一次阶段末试玩。暂缓事项不变。

## Historical handoff · 第一章综合体验完善 01

[阶段计划与集中验收](docs/design/chapter-01-integrated-playtest.md)。计划 #237 / Main #688 DOCS SUCCESS。使用根目录 ./gradlew playtest 自动复用 D、C24、C 或 B5a 美术。继续实施 F10.12、C3-19、自查和整合，不单独要求玩家验收。

## Historical handoff · 第一章综合体验完善 计划

[阶段计划与集中验收](docs/design/chapter-01-integrated-playtest.md)。用户授权按计划持续实施，先简化试玩。每项自动回归后继续，阶段末仅一次集中试玩，C3-24 与 D 一起验收。普通缺陷不要求玩家重复操作。

## Historical handoff · D26.09C3 D

[关键人物与战斗样板](docs/design/d26-09c3-d-presentation.md) 在 #235 / Main #683 FULL 623/623 的 C24 基础上增加对白身份绑定。C3-05、09、13 与 C3-24 待集中试玩。保留 v22 与历史包，F10.12 多人舞台未启动。

## Historical handoff · D26.09C3 C3-24

2026-12-27 玩家确认 A 补充和 C 原四项通过（#234 / Main #681 FULL 620/620）。[跨图演出原则与 C24 候选](docs/design/d26-09c3-c-handoff.md) 待集中复验。保留正式 v22 与原 C。

**剧情 NPC 跨图原则**：主角触发事件后，可在源图演出 NPC 走向出口并消失。主角切图后，NPC 从第一帧起已在剧情目标位置并面向预定方向，不补走入场路线。读档、再次进图同样适用。独立日常巡逻不受影响。

## Historical handoff · D26.09C3 C 批次

[C3-16、C3-17 与 A 补充集中试玩](docs/design/d26-09c3-c-handoff.md)。A 补充 #233 / Main #678 FULL 616/616。使用独立 C 外置包，正式 v22、B5a 保持原样。待玩家复验。

## Historical handoff · D26.09C3 A 补充批次

[C3-01a、C3-18](docs/design/d26-09c3-playtest-feedback.md) 处理缺少受伤帧的倾斜回退与装备名单剧透。前基线 #674 FULL 614/614。下一步 C3-16、17，完成后一起试玩。正式 v22 与原 B5a 保留。

## Historical handoff · D26.09C3 C3-22、C3-23 玩家复验通过

[镜头变更与复验](docs/design/d26-09c3-b1-neighbor-projection.md) 承接反馈 #230 / Main #672。横向居中，纵向缺口延伸邻图边缘地表。沿用已解压 B5a，更新引擎即可。2026-12-27 玩家确认沿岸视野、人物居中和左 Shift 加速跟随均正常。#231 / Main #674 FULL 614/614。C3-10 暂缓，西侧道路、地图与正式资源不变。

## Historical handoff · D26.09C3 B5a 试玩反馈收毕

[本轮反馈](docs/design/d26-09c3-playtest-feedback.md) 仅新增 C3-22、C3-23 两项镜头问题。下一步统一处理纵向视野突变与横向偏心，保留半屏上限。C3-10 要求实际连接西部地图，暂缓且未解决，保留现有水岸。基线 #229 / Main #670 FULL 612/612。

## Historical handoff · D26.09C3 B5a 外置包修正

[手动解压与启动](docs/design/d26-09c3-b5-playtest.md)。原 B5 在 Windows 报错，旧夹具未覆盖独立展示文件。B5a 保留原加载器校验，白沿草只在 presentation.json 注册。测试用候选配置回放八图，非草图美术使用同尺寸占位。实机待复验，原 B5 停用，正式内容不变。

## Historical handoff · D26.09C3 B5 集中试玩

[B5 累计候选及验收路线](docs/design/d26-09c3-b5-playtest.md) 包含东桥、室内门槛、药铺、村西和白沿草。B4 #227 / Main #666 FULL 610/610。B5 新增累计候选八图至结局回归，工程证据见关联 PR。玩家集中试玩待反馈，左 Shift 仅调试。保留 v22 和历史候选，不关反馈，不启动后续批次。

## Historical handoff · D26.09C3 B4 白沿草

[B4 白沿草地图物件](docs/design/d26-09c3-b4-herb.md) 在村西候选上复用静态图与一次性采集事件。仅测试资源使用 32×32 成品，不改 v22。基线 #664 FULL 606/606。B5 综合回归后集中试玩。

## Historical handoff · D26.09C3 B3 村西岔路

[村西候选](docs/design/d26-09c3-b3-west.md) 承接 B2 #225（Main #662 FULL 604/604），只在原有可走地面铺两条回村小路，用水面表示原有西界。独立候选 b3-west 与历史美术包 d26-09b3 分开。没有新增地图、传送或剧情。B2、村西与调试步速待集中试玩，后续 B4 白沿草。

## Historical handoff · D26.09C3 B2 室内出口与药铺

[B2 独立候选](docs/design/d26-09c3-b2-interior-doors.md) 累积已验收的 B1b2 木桥。审查六张室内图，调整五张门槛和药铺四格家具。原基线 #660 FULL 600/600，本次测试与审计见关联 PR。B2 和 C3-20 左 Shift 调试步速均待集中试玩。正式 v22、原美术 B3、B1b2 与存档不变。后续按 B 计划处理村西边界，不添加新去向。

## Historical handoff · C3-20 development walking

C3-20 已明确为调试专用。测试类路径的 debugWalk（第一章）及 debugRoom（调试小屋）按住左 Shift 以常规两倍步速手动行走，松开从下一步恢复。普通启动器及外置包正常启动不绑定此键。独立记录 C3-21 未来主角轻功影响地图步速，仅设计意向，未开发。 [说明与回归](docs/design/d26-09c3-playtest-feedback.md)。原工程 #656 FULL 595/595，新增测试的实际结果见关联 PR。没有修改正式内容、B3/B1b2、美术或存档结构。

## Historical handoff · B1b2 bridge accepted

2026-12-26 玩家确认 [B1b2 木桥视觉修正](docs/design/d26-09c3-b1b-village-bank.md) 通过。工程 #656 FULL 595/595。新增 [C3-20](docs/design/d26-09c3-playtest-feedback.md) 行走时按左 Shift 快速移动，仅记录，未开发。此次验收范围为木桥，未扩大到整个 B 批次。

## Historical handoff · Future village pilot, design only (2026-12-26)

用户确认后续章节选一个村庄试点同一张室外大地图。A、B 两个明示传送点之间的道路永久仅供观景，禁止玩家进入，跨区只走传送。候选技术方案与规模待验证。本轮只记录，不启动试点、第二章或第一章迁移，B1b 暂停。B1a 工程基线仍为 #648 FULL 591/591，原 B3 与正式 v22 保持不变。 [设计记录](docs/design/regional-map-village-pilot.md)。

## Historical handoff · D26.09C3 B1a engineering PASS (2026-12-26)

B1a ENGINEERING_PASS，B1b 未完成：可选互逆横向静态邻图投影、最大半视口上限、接缝 look-ahead，旧地图与序章不变。正式 v22、原 B3、碰撞/传送/剧情、CI/Ruleset 无改动，不关 Issue、不启动 B2 或其它批次。下一步独立 B1b 候选，用户暂不需操作。

PR #218 / [PR CI #647](https://github.com/valuetodays/rpg-next/actions/runs/51942895206) / [Main CI #648](https://github.com/valuetodays/rpg-next/actions/runs/51943271734) FULL SUCCESS。工程 main `01ca9e3ea48a30fd2ae3b54bcdb956ed87474dc6`，PR head `760777fa1389dcb94151814ccc4ee4f90aa02c1c`，base `66b344652b607edae3d4a08b7a46a7df72290011`，PR checkout `64240c55a6e93c21da1641b259f9df7883caab9e`；实际合并 tree `8ad607e0c8bd728462268e87c431fd68e30cfd95` 与候选一致。两次实际 XML artifact 17910615636 / 17909494903 CRC 正常，591/591（265 core、326 gdx），0 failure/error/skip；NeighborMapProjectionTest 6/6。audit 17910163011 / 17909274918 CRC 正常、FULL、精确 checkout/head/base、五阶段 success、errors=[]、required build success、desktop BLOCKED_ENVIRONMENT、delivery skipped。[实际证据](https://github.com/valuetodays/rpg-next/pull/218#issuecomment-8092287567)。

原 B3 ZIP 已从独立归档只读重新验证，SHA-256 `14b40b126616ddd0697239fff24e34cb80875a160614e4d97326470732e35815` 完全一致；原 70/70 内容文件路径、字节数、SHA-256 与 B3 §5 完全一致。静态取景（非实际 GDX）确认双方原港路、屋顶、真实图集：双侧 GID13 木墙阻断视觉；原 M04 x10–13,row17–18 GID16 实际图形为金色标记而非木板，需 B1b 复用现有木板 GID4；可见木板只有视口边缘，需谨慎延展码头静态地表。原 M01 east_exit_locked 仅 SAY，不回推玩家，不能用隐形墙取代原碰撞。B1b 独立候选、实际视效与 C3-11/15 均尚未验收；先解决清晰边界，保留原事件区域、门禁、坐标，若确实需要改变逻辑坐标/范围另行评估，不擅自改变。

[设计与验证](docs/design/d26-09c3-b1-neighbor-projection.md)。

## Historical handoff · D26.09C3 B0 map continuity plan (2026-12-26)

用户同意继续 B 批次规划，B0 完成实际 main 源审：现有 ExplorationCamera clamp 当前逻辑范围，StoryGame 仅当前 map 静态图层，M01/M04 真实接缝道路/河道 row 偏移5，原出口/门禁和锚点不动；M03 下排4家具与原交互 region 有重叠，C3-12 既有 linked map object 仅缺明确 imageId。B1 双向静态视觉投影样板优先（可选配置、最大半视口、无邻区交互），B2 门/家具、B3 西侧边界、B4 白沿草，B5 集中回归。B0 文档-only，不宣称功能已实现；真实视效待独立候选。A 五项实际 PASS、原工程585/585、正式 v22/B3 不变，C/D/E、C3-01a/18/19、C3-07、第二章、RC2 暂缓。 [Plan](docs/design/d26-09c3-b-map-continuity-plan.md). Historical A handoff follows.

## Historical handoff · D26.09C3 A player acceptance 5/5 PASS with followups (2026-12-26)

用户最终明确「全部验收了」：A 批次原定五项 5/5 玩家复验 PASS（A_ENGINEERING_AND_PLAYER_PASS_WITH_FOLLOWUPS）；C3-01 通过的是原目标柳清禾诊脉/治疗，许砚客栈姿态残留独立记录 C3-01a，不宣称所有姿态通过。新增 C3-18（装备适用人物提前暴露陆衡）、C3-19（属性与装备部位图标，很低优先级）。三项均待处理，不合并到已验收五项、不关 Issue、不擅自修复；不视为 C3 全反馈、F10 18站、22项美术矩阵、所有 DPI/四分支/存读档等全部通过。B/C/D/E、C3-07、正式美术迁移、第二章、RC2 继续暂缓，等待下一轮明确授权。

2026-12-26 用户在真实 Windows Git Bash 运行：控制台显示 main 从 `ed26137` fast-forward 到 `24df0ef`（完整 SHA `24df0ef865b8420b6c5853de19c48cf90996e4c2`，PR #215 仅 Markdown；工程 SHA `de27d89506ec37775817547cd5f211d2c186a3fd`，Main #640 实际 FULL 585/585，0 failure/error/skip）。`:launcher-desktop:installDist` BUILD SUCCESSFUL in 20s，10任务（7执行、3 up-to-date）。首次 `--content-dir` 指向 B3 外层目录缺 `content-pack.properties` 而失败；搜索实际 manifest，确认 `chapter-01-art-d26-09b3/content-pack` 才是内容根，使用新的隔离 user.home 再启动并完成真实试玩；用户随后通过 `:engine-gdx:debugRoom` 复查装备。Gradle 弃用及 LWJGL/JNI 警告仍存在，未阻止本次试玩。没有收到新的完整 Windows CI XML/audit/自动 GPU smoke ZIP 或 B3 当前重新哈希证据；本次是实际人工试玩和构建日志，不移植旧 C2 自动证据。

[A acceptance](docs/design/d26-09c3-a-fixes.md)；[new feedback](docs/design/d26-09c3-playtest-feedback.md)。下列待验收记录为历史。

## Historical handoff · D26.09C3 A engineering PASS; consolidated player acceptance pending (2026-12-26)

PR #214 / [PR CI #639](https://github.com/valuetodays/rpg-next/actions/runs/51927699542) / [Main CI #640](https://github.com/valuetodays/rpg-next/actions/runs/51928108567) FULL SUCCESS；工程 main `de27d89506ec37775817547cd5f211d2c186a3fd`，PR head `f9e849d810afa860775835094fa880839f5b9216`，base `c7b5afe4bdc95463a3354867a2d56ea150cd1a78`，PR checkout `5f8fe383cddb7a31e8b6ab6ade1692c0ec1eb3ac`。两次实际 XML artifact 17903733071 / 17904054675，CRC 正常，585/585（265 core、320 gdx），0 failure/error/skip；ActorSpriteAssetsTest 6/6、OpeningCinematicTest 6/6、EquipmentPanelLayoutTest 3/3、ItemPresentationTest 6/6、EncounterMarkerProjectionTest 3/3、EncounterScenarioTest 5/5、ChapterOnePlaythroughTest 32/32。audit 17903289112 / 17904054735 CRC 正常，精确 checkout/head/base，FULL、五阶段 success、errors=[]、desktop BLOCKED_ENVIRONMENT，delivery 按原策略 skipped，required build success。合并 tree `46c2991f389adaa1ff466272382a14d2a9d6bf8d` 与候选完全一致。[实际证据](https://github.com/valuetodays/rpg-next/pull/214#issuecomment-8089769866)。

相对 A 起点 `265bac2d33979586a02383129ed3cd05aeb6cc08`，累积 17 文件差异（14 Java 生产/测试、3 Markdown），33 条受保护资源及 CI 路径 Git blob 完全一致；正式 v22、原 B3、母稿、ZIP、剧情/存档、CI/Ruleset 均保持边界。原 575 测试保留并增加 10 项。

A 五项工程 PASS（ENGINEERING_PASS_MANUAL_PENDING）；新工程实际 Windows/GPU 与集中玩家复查 NOT_TESTED，不视为 C3 全17项、F10 原18站或22项美术矩阵全部验收。原 B3 保持独立候选，不迁入正式资源。所有反馈 Issue 保持原状态；B/C/D/E、C3-07 交易/当铺、第二章、RC2 不启动；下一步仅待 A 集中实机复验/用户另行授权。 [A batch acceptance](docs/design/d26-09c3-a-fixes.md); [fixed regression entry](docs/design/f10-consolidated-playtest-regression.md). This supersedes historical stop/candidate sections below.

## Historical A3 candidate · D26.09C3 A3 actor treatment and opening gait (2026-12-26)

A2 C3-02/03 engineering PASS: PR #213 / PR CI #637 / Main CI #638 FULL SUCCESS; main `c7b5afe4bdc95463a3354867a2d56ea150cd1a78`; actual XML both 582/582 (265 core/317 gdx), zero failures/errors/skips; audit errors=[], desktop BLOCKED_ENVIRONMENT. [Evidence](https://github.com/valuetodays/rpg-next/pull/213#issuecomment-8089584680). A3 C3-01 then C3-04: treatment without an authored special frame falls back to identical upright standing art/foot anchor (procedural and atlas), explicit poses and other transforms intact; opening gait progresses per travelled tile rather than once per shot, preserving original 12s timeline and coordinates/sound/skip/ordinary movement. Three new tests expected 585 (265 core/320 gdx), then FULL PR/main actual XML/audit and A integrated evidence/acceptance record. No changes to formal v22/B3/raw art/ZIP, event logic, save, CI/Ruleset or feedback Issue. No B/C/D/E, C3-07, Chapter 02, RC2, or formal migration. Actual GPU/player checks after A only; [A matrix](docs/design/d26-09c3-a-fixes.md).

## Historical A2 candidate · D26.09C3 A2 equipment panel candidate (2026-12-26)

A1 C3-14 engineering PASS: PR #212, PR CI #635 and Main #636 FULL SUCCESS; main `bf539967782749723fa5347115a906111456991b`; both actual XML 578/578 (265 core, 313 gdx), zero failures/errors/skips, audit errors=[], desktop BLOCKED_ENVIRONMENT. [Evidence](https://github.com/valuetodays/rpg-next/pull/212#issuecomment-8089356038). A2 C3-02 then C3-03: one equipment choice panel uses actual wrapped glyph heights and adaptive 1–3 visible rows, explicit effects heading, preserves all rules, colors, removal and keyboard access, local font scale restored. Four new tests expected 582 (265 core, 317 gdx). Await FULL PR/main exact XML/audit before C3-01/04; v22, original B3/master art, all feedback, CI/Ruleset unchanged. Real GPU/player acceptance deferred to A batch. B/C/D/E, C3-07, Chapter 02, RC2, formal art migration remain deferred. [A record](docs/design/d26-09c3-a-fixes.md).

## Historical A1 candidate · D26.09C3 A batch authorized (2026-12-26)

The user explicitly resumed development after the documentation-only C3 checkpoint. Implement A only, in order C3-14, C3-02/03, C3-01/04, then integrated regression. [A fixes and evidence](docs/design/d26-09c3-a-fixes.md). First C3-14 candidate separates logical encounter tiles from the GDX visual projection, uses a single deterministic walkable anchor where no existing hostile-role actor occupies the region, and hides the completed battle during its active post-victory continuation. Actual PR/main FULL CI and audit required; expected 578 tests, retain all 575 historical tests. v22 and original B3 unchanged; all feedback stays open, no per-step manual acceptance, GPU/player acceptance deferred to combined playtest. No B/C/D/E, C3-07 transactions/pawnshop, Chapter 02, RC2, formal art migration, CI/Ruleset edits or master art/ZIP commits. This authorization supersedes the earlier documentation-only stop point below; verify exact main and CI before advancing.

## Historical C3 stop point · D26.09C3 player feedback recorded; development paused (2026-12-26)

Read [C3 complete playtest feedback and map continuity standard](docs/design/d26-09c3-playtest-feedback.md), [C2 evidence](docs/design/d26-09c-art-acceptance.md) and [progress](docs/PROGRESS.md). User completed the debug room and B3 Chapter 01 human playthrough, reported 17 findings, and explicitly requests documentation only. C3 PLAYTEST_COMPLETED_WITH_FINDINGS, not full acceptance or a completed per-item matrix; C2 independent automated PASS (exact SHA `65b69839c520404732c72132a437c57bdc520d7d`, original ZIP hash recorded) and historical FULL #588 575/575 remain distinct. C3-14 verified map encounter markers render every tile of a 10×7 trigger; preserve the trigger and real two enemies. C3-17 preserve actual NPC departure/quest, remove redundant visible arrival routine when player returns after dialogue. C3-15 visual-only neighbor extension max half viewport with shared landmarks and no neighbor events/markers/interaction, grouped with layout; C3-07 pawnshop/generic buy/sell explicitly deferred. All 17 feedback items and suggested sequencing in design. Verify actual main/CI and active Ruleset; documentation only, no Issue closure, Java, content, asset, save, CI/Ruleset changes or formal B3 migration, preserve raw art/ZIP externally. F10.12, Chapter 02, RC2 and final freeze remain deferred; do not start fixes or a new batch until the user explicitly resumes. This stop point supersedes earlier historical next steps.

## Current handoff · F10.11C engineering complete; consolidated player acceptance deferred

F10.11C [PR #188](https://github.com/valuetodays/rpg-next/pull/188) / [PR CI #587](https://github.com/valuetodays/rpg-next/actions/runs/51809640077) / [Main CI #588](https://github.com/valuetodays/rpg-next/actions/runs/51810180684) FULL SUCCESS；工程 main `59b11404ae0c8df5816fa3213a3552350dce9c5c`，PR head `a258357d888edcc7509f8329737f29d357742b8a`，base `84851e53e1da0940ee96709c91f2856eb8ad2bdc`，preview `27004f2247713e47fabff0ac199f9f95170b02bd`。两次下载实际 XML artifact 17857747167 / 17858905149，CRC 正常，均575/575（265 core、310 gdx），0 failure/error/skip；FormalRecruitmentContentTest 2/2、RecruitmentCandidateTest 3/3、FormalChestContentTest 3/3、ChapterOnePlaythroughTest 32/32。两次 audit artifact 17857593105 / 17856924884，精确 checkout/head/base、FULL、五阶段 success、errors=[]、desktop BLOCKED_ENVIRONMENT，delivery 按原策略 skipped，required build success。Git tree 验证20/20历史 v21 blob 相同且仅两处生产文件变化；Protect main active、no bypass。 [实际证据](https://github.com/valuetodays/rpg-next/pull/188#issuecomment-8070478366)。

正式 v22，M03 回访后双方相向对白，原技术入队时点不变；真实安装、v21 前/后入队磁盘档升级、v22 新档重读及回退 v21 均通过，保留原档字节，不保证任意历史 revision 互读。独立18站不变；当前 SHA 的实际本地 Windows/GPU/人类玩家体验 NOT_TESTED，旧 Windows 证据只对应旧 SHA。#122/#75/#124 刚核查均 open；既有其他反馈不关闭。F10.11D 集中实机待用户有时间，不要求单独验收；正式参战剧情、进一步宝箱分布、正式美术、第二章、RC2、最终冻结不启动。

[设计](docs/design/f10-11c-formal-recruitment.md)。

## Current handoff · F10.11C formal recruitment

F10.11B [PR #187](https://github.com/valuetodays/rpg-next/pull/187) / [PR CI #585](https://github.com/valuetodays/rpg-next/actions/runs/51806779824) / [Main CI #586](https://github.com/valuetodays/rpg-next/actions/runs/51807233905) FULL SUCCESS，工程 main `84851e53e1da0940ee96709c91f2856eb8ad2bdc`；实际 XML artifact 17856662014 / 17857765093 均573/573（265 core、308 gdx），0 failure/error/skip；audit 17857365881 / 17857571068 精确 checkout、FULL、五阶段 success、errors=[]，desktop BLOCKED_ENVIRONMENT，delivery 按策略 skipped。首轮 #584 单个重试断言误判同步传送，已修复并全量验证。[证据](https://github.com/valuetodays/rpg-next/pull/187#issuecomment-8070006522)。

F10.11C：用户同意把已通过的 A 候选迁入正式资源 v22，仅 M03 next_day_visit 末尾与 manifest revision 变化；20文件完整冻结 v21 的原 Git blob。原任务、战斗、成长、旗标/完成键/存档格式、静态地图、调试18站及生产 Java 不改。保留 F10.11B 独立候选和 V20→V21 历史宝箱回归，现行全章与主支线回归迁至 v22；新增2项（预计575：265 core、310 gdx），验证正式资源字节差异、实际安装下 v21 入队前后档和 v22 新档回退 v21。待 FULL PR/main XML/audit；实际画面及玩家验收仍 NOT_TESTED，#122/#75/#124 不关闭。正式参战剧情、正式美术、第二章、RC2、最终冻结暂缓。 [设计](docs/design/f10-11c-formal-recruitment.md)。

## Current handoff · F10.11B isolated recruitment candidate

F10.11B：按 A 实施隔离回访候选，正式 v21 完全不变；M03 次日回访末尾新增相向走位、明确双方决定，原 COMMIT_FLAGS、原 flag/任务/成长/战斗/存档格式不变。测试候选覆盖真实输入、守卫失败及既有 retry、磁盘互读与四线索组合原章末；保留570旧项，新增3项预计573（265 core、308 gdx），待 FULL PR/main XML 与 audit；玩家验收暂缓，#122/#75 不关闭。 [设计](docs/design/f10-11b-recruitment-candidate.md)。

## Current handoff · F10.11A recruitment design review

F10.11A：用户同意恢复 #122 设计审查；v21 实际技术入队是 M03 next_day_visit 最后 COMMIT_FLAGS，M02 初进客栈的柳清禾是尚未加入的独立演员，旧 v9 截图无法确认 roster 或重复生成。推荐 A：保持技术入队时机，以已有相识、共同救许砚、回访履约与明确双向决定强化叙事和视觉边界；B 仓房战后/C 章末实际推迟会牵连战斗、Q02/Q03、领队、旧档，暂缓。仅设计文档，未确定正式改稿，不改正式 v21、代码、测试或 CI；#122/#75 保持开放。 [候选设计](docs/design/f10-11a-party-recruitment-review.md)。

## Current handoff · F10.06E engineering complete; acceptance deferred

F10.06E [PR #184](https://github.com/valuetodays/rpg-next/pull/184) / [PR CI #578](https://github.com/valuetodays/rpg-next/actions/runs/51798535682) / [Main CI #579](https://github.com/valuetodays/rpg-next/actions/runs/51799074247) FULL SUCCESS；工程 main `6b0360497ced3300ee21e336248685b4cb9777d0`，base `8534147d29d7e1862e37033effef6c1c9880c7e8`。两次下载实际 XML artifact 17853554137 / 17854011186，均570/570（265 core、305 gdx），0 failure/error/skip；FormalChestContentTest 3/3、HistoricalV19Test 2/2、ChapterOnePlaythroughTest 32/32。两次 audit 17853647243 / 17854615194，精确 checkout、FULL、五阶段 success、errors=[]，desktop BLOCKED_ENVIRONMENT，delivery 非必需按原策略 skipped。[实际证据](https://github.com/valuetodays/rpg-next/pull/184#issuecomment-8068695489)。

正式 v21，仅 M05 (5,5) 一个宝箱，普通金疮药1，无银两/钥匙；静态碰撞和剧情保持，保留旧 v20 原档用于回退，已开 v21 档不能反向恢复到 v20。独立18站不变；新工程 SHA 本地及玩家正式首箱体验 NOT_TESTED，#124 不关闭。其余宝箱分布/奖励、#122、正式参战剧情、正式美术、第二章、RC2 暂缓。旧 Windows 证据只适用旧 SHA。

## Current handoff · F10.06E formal chest candidate (2026-12-25)

F10.06E 正式宝箱候选：用户同意先实现一只低价值、不影响主支线的样板。M05 (5,5) 将原 Entities 12 木箱格替换为通用 CHEST，原静态碰撞不变，新增单格 INTERACT REGION，E/ONCE/ALL/LOOT，金疮药1、银两0、无钥匙、无额外旗标或剧情条件，空箱保留。正式 v21，仅 manifest/章配置/M05 地图三处生产资源变更；20文件完整冻结 v20 原 Git blob，保留既有历史与现行回归，新增3项预计570（265 core、305 gdx）。实际 FULL PR/main 后方可工程完成；#124 保持 open，实际 GPU/玩家仍待集中，正式美术、#122、参战剧情、第二章、RC2 不改。 [设计](docs/design/f10-06e-formal-chest.md)。

## Current handoff · F10.09B engineering complete; consolidated player acceptance deferred (2026-12-25)

F10.09B [PR #182](https://github.com/valuetodays/rpg-next/pull/182) / [PR CI #574](https://github.com/valuetodays/rpg-next/actions/runs/51793941223) / [main CI #575](https://github.com/valuetodays/rpg-next/actions/runs/51794523366) FULL SUCCESS；工程 main `c0c1deaf6bff09feb9a94abff3623863b64d685e`。重新下载两次完整 XML（artifact 17851009850 / 17852430889）及 audit（17851739487 / 17852730261），ZIP CRC 正常，实际均567/567（265 core、302 gdx），0 failure/error/skip；DialogueIconTest 4/4、UiRichTextTest 4/4、StoryContentBundleTest 9/9、DebugRoomStationsTest 21/21、DebugRoomIsolationTest 4/4、ChapterOnePlaythroughTest 32/32。PR checkout `f7e27712d14b98d59df48666f8685fa417d55026`、head `758bc08624422a6a02c6b767e79fa3dd56d6ad4c`、base `e97f0000ad51e865bb471e2855b8fdfd934bffc3`，main checkout 与工程 SHA 一致。两份 audit FULL、plan/docs/windows/delivery success、五阶段 success、errors=[]、desktop BLOCKED_ENVIRONMENT。[实际证据](https://github.com/valuetodays/rpg-next/pull/182#issuecomment-8067935469)。

正式 v20、正式剧情/存档不变；独立 debug-room-f10-09b（18站，29×10），新增对白图标站 (26,1)，原17站保留。已有 Windows 实机冒烟 PASS 仅覆盖旧 SHA `75ee1144d54fe450d20ec830eca3e3e92bec3a83` 的553项；最新 SHA 的本地工程、GPU图标实际渲染及人工集中试玩仍 NOT_TESTED/DEFERRED。本轮重新核查 #118–134/#152 共18个反馈 Issue 均 open，不关闭。F10 当前获授权工程批次完成；正式宝箱位置/奖励/数量/钥匙、#122、正式参战剧情接入、正式美术/音效、第二章、RC2、第一章冻结均待决定或验收；不擅自启动。 [最新固定验收命令及18站矩阵](docs/design/f10-consolidated-playtest-regression.md)。

## Historical candidate · F10.09B inline dialogue icon (2026-12-25)

当前工程基线 `3886ff0fb7cc35bb18b2c774d28267fcad800a5d`，PR #180 / Main CI #571 FULL SUCCESS，实际 561/561（265 core、296 gdx），0 failure/error/skip；文档 main `e97f0000ad51e865bb471e2855b8fdfd934bffc3`，CI #572/#573 DOCS SUCCESS。用户本轮明确同意继续此前暂缓的 F10.09B。

F10.09B 候选仅 SAY 正文支持 `<icon:coin>`、`<icon:medicine>`、`<icon:quest>`，三种程序生成的独立纹理占位，沿用 GlyphLayout 同一排版和已有颜色，未知/不完整/内部保留字符拒绝；不依赖 emoji 或正式美术。仅需要图标时增加 StoryFont owning texture page，DPI 重建及退出随 font 释放；调试包增加(26,1)对白图标站，原17站不动，正式 v20 与剧情/存档不变。保留561项，新增6项预计567（265 core、302 gdx），待 FULL PR/main，实际桌面待集中验收；其它暂缓范围不改，反馈 Issue 不关闭。 [设计](docs/design/f10-09b-inline-dialogue-icons.md)。

## Current handoff · F10.10A/B engineering complete; player acceptance deferred (2026-12-25)

F10.10B [PR #180](https://github.com/valuetodays/rpg-next/pull/180) / [PR CI #570](https://github.com/valuetodays/rpg-next/actions/runs/51790074423) / [main CI #571](https://github.com/valuetodays/rpg-next/actions/runs/51790605675) FULL SUCCESS，工程 main `3886ff0fb7cc35bb18b2c774d28267fcad800a5d`，实际 XML 两次均561/561（265 core、296 gdx），0 failure/error/skip，RestrictedBattleScenarioTest 6/6、DebugRoomStationsTest 20/20、DebugRoomIsolationTest 4/4、ChapterOnePlaythroughTest 32/32。audit errors=[]、五阶段 success、desktop BLOCKED_ENVIRONMENT。[实际证据](https://github.com/valuetodays/rpg-next/pull/180#issuecomment-8067286470)。重新下载 Main #571 XML artifact 17850288072、audit artifact 17850882023 核对一致。

正式内容 v20、独立调试包 debug-room-f10-10b（17站），原 Windows 实机冒烟 PASS 仅对应旧 SHA `75ee1144d54fe450d20ec830eca3e3e92bec3a83`，新工程 SHA 的本地工程、桌面实机及人工集中试玩仍 NOT_TESTED/DEFERRED。实际复查 #118–134/#152 共18个 Issue 均 open；不关闭。已授权 F10 批次工程完成，无须逐项人工门禁；不擅自实施仍待决的正式宝箱、F10.09B、#122、正式参战限制剧情接入、正式美术/音效、第二章、RC2 或第一章冻结。 [集中验收与最新固定命令](docs/design/f10-consolidated-playtest-regression.md)。

## Current handoff · F10.10B debug-room candidate (2026-12-25)

F10.10A [PR #179](https://github.com/valuetodays/rpg-next/pull/179) / [PR CI #567](https://github.com/valuetodays/rpg-next/actions/runs/51780375904) / [main CI #568](https://github.com/valuetodays/rpg-next/actions/runs/51780872186) FULL SUCCESS；main `b246252d3518c1a5e20c5d9581a580286f736127`，两次实际 XML 558/558（264 core、294 gdx），0 failure/error/skip，audit errors=[]、desktop BLOCKED_ENVIRONMENT。[实际证据](https://github.com/valuetodays/rpg-next/pull/179#issuecomment-8065345381)。本轮重新下载 Main #568 XML 与 audit，核对 checkout、FULL 和五阶段成功。

F10.10B 候选：仅新增非逃跑 REGION 单一 PLAYER 首动作 BATTLE 使用 excluded 的通用入口，逃跑仍严格 ENTER；原14调试站不动，DEBUG_ROOM 扩为29×10、revision debug-room-f10-10b；新增入队、单人参战、全员参战三站，真实 E、相同 ambush、胜利/无资格拒绝、重复、磁盘恢复、R 隔离；正式 v20、剧情与存档格式不改。保留558项、新增3项（预计561：265 core、296 gdx），待 FULL PR/main；#152 及原反馈保持开放，实际试玩待集中。F10.09B、#122、正式美术、第二章、RC2 暂缓。 [设计](docs/design/f10-10b-debug-room-battle-participation.md)。

## Current handoff · F10.10A candidate; player acceptance deferred (2026-12-25)

2026-12-25 用户表示目前没有时间试玩，要求先记录并继续一批功能。F10 工程验收仍 PASS（固定 `75ee1144d54fe450d20ec830eca3e3e92bec3a83`、553/553、35 policy、真实桌面冒烟 PASS；[PR #178](https://github.com/valuetodays/rpg-next/pull/178) / CI #564/#565 DOCS SUCCESS），人工矩阵保持 NOT_TESTED/DEFERRED，反馈 Issue 不关闭。新批次优先 F10.10A 单场参战资格隔离引擎候选：BATTLE 可选 excluded，限定非主角在队永久 ID；只影响该次战斗快照，未参战无 XP/HP/MP/装备/持久状态变化；胜利、逃跑和拒绝不引入跨场标记，原 defeat 仍返回标题。正式 v20、存档格式、剧情、美术、第二章、RC2 不改；F10.09B 与 #122 暂缓。预计新增5项 JUnit（558：264 core、294 gdx），待 FULL PR/main，B 后续独立调试房。 [设计](docs/design/f10-10-story-battle-participation.md)。

## Current handoff · F10 Windows local evidence PASS (2026-12-25)

F10 Windows 本地完整工程验收 PASS（精确工程 SHA `75ee1144d54fe450d20ec830eca3e3e92bec3a83`）：2026-12-25 18:11:29–18:13:27 +08:00，117.382s，实际 JUnit 553/553（259 core、294 gdx），0 failure/error/skip，35 policy PASS，全部七阶段 exit 0，FULL scope/docs errors=[]，真实 Windows 桌面 PASS（空格/中文路径、8 张 1280×720 PNG、RTX 3070、OpenAL ASSETS_READY、合成输入、隔离存档往返），内容/native/E05 更新及回退 PASS。本人实际试玩、音频听感、功能 UI 细节仍未验收；下一步同一 worktree 先调试小屋再正式第一章。#118–134/#152 保持开放；F10.09B、F10.10、#122、正式美术、第二章、RC2、冻结暂缓。 [证据及试玩矩阵](docs/design/f10-consolidated-playtest-regression.md)。

## Current handoff · F10 consolidated acceptance (2026-12-25)

F10.08B [PR #176](https://github.com/valuetodays/rpg-next/pull/176) / [PR CI #560](https://github.com/valuetodays/rpg-next/actions/runs/51763042918) / [main CI #561](https://github.com/valuetodays/rpg-next/actions/runs/51764117138) FULL SUCCESS，main `75ee1144d54fe450d20ec830eca3e3e92bec3a83`，实际 XML 两次均553/553（259 core、294 gdx），0 failure/error/skip，ChapterOnePlaythroughTest 32/32、DebugRoomStationsTest 18/18、DebugRoomIsolationTest 4/4，audit errors=[]、desktop BLOCKED_ENVIRONMENT。[证据](https://github.com/valuetodays/rpg-next/pull/176#issuecomment-8062537749)。F10.08A/B 工程完成，正式 v20 不变。 下一步按 F10 正式计划集中本地工程验证、独立调试小屋和正式第一章实机验收，所有 #118–134/#152 仍 open。正式宝箱方案、F10.09B、F10.10、#122、正式美术、第二章、RC2 和最终冻结暂缓。 [验收计划](docs/design/f10-consolidated-playtest-regression.md)。

## Current handoff · F10.08B isolated dialogue choice stations (2026-12-25)

F10.08A [PR #175](https://github.com/valuetodays/rpg-next/pull/175) / [PR CI #558](https://github.com/valuetodays/rpg-next/actions/runs/51761008447) / [main CI #559](https://github.com/valuetodays/rpg-next/actions/runs/51762211259) FULL SUCCESS，main `5c3bc93ab55f8b6faaf6b6d869040254925942f5`，实际 XML 两次均551/551（259 core、292 gdx），0 failure/error/skip，audit errors=[]、desktop BLOCKED_ENVIRONMENT。[证据](https://github.com/valuetodays/rpg-next/pull/175#issuecomment-8062221128)。 B 候选：test-only DEBUG_ROOM 独立 revision debug-room-f10-08b，20×10→23×10，原12站坐标/规则保留，(20,1) 两项猜物（先普通对白）、(20,7) 四项选择，两者 ONCE/ALL，真实输入与分支/共同尾段、Esc不消费、重复 rearm、真实磁盘读档/回档与整会话 R 重置；旗标只属调试包，正式 v20/生产 Java/CI/Ruleset 不改。保留551项并新增2项（预计553：259 core、294 gdx），原站点及隔离回归加强；待 FULL PR/main。实际桌面、#131/#132 等仍待集中实机验收，不关 Issue；F10.09B、F10.10、#122、正式美术、第二章、RC2 暂缓。 [设计](docs/design/f10-08b-debug-room-dialogue-choices.md)。

## Current handoff · F10.08A dialogue choices (2026-12-25)

F10.07B2b2 [PR #174](https://github.com/valuetodays/rpg-next/pull/174) / [PR CI #556](https://github.com/valuetodays/rpg-next/actions/runs/51757596927) / [main CI #557](https://github.com/valuetodays/rpg-next/actions/runs/51759871426) FULL SUCCESS，main `dc031d30e934eb099693e787ce81993e8c09f342`，实际 XML 两次均546/546（255 core、291 gdx），0 failure/error/skip，EquipmentShopInteriorCandidateTest 8/8、EquipmentShopPlaythroughTest 2/2，audit errors=[]、desktop BLOCKED_ENVIRONMENT。[证据](https://github.com/valuetodays/rpg-next/pull/174#issuecomment-8061831379)。正式 v20 工程完成，不保证新档回退 v19；保留原档。 F10.08A 候选：外置 CHOICE 2–4 稳定 ID/短标签，单层每项1–16条普通 SAY/WAIT/SET_FLAG，前缀仅无副作用对白/等待，分支后汇合有限共同动作；沿用原 scheduler/输入/完成键，不另建解释器、不改存档 schema。方向键新边沿、确认与取消互斥（导航优先），只一次展开选中分支，Esc 不消费 ONCE；旧 CONFIRM 不变。真实 StoryGame 面板及 StoryFont 全选项字形收集。保留546项，新增5项（预计551：259 core、292 gdx），待 FULL PR/main；B 再接调试小屋、实际包/磁盘存读档回归。正式 v20 资源、剧本、CI、Ruleset 不改。#131 等不关闭；F10.09B、F10.10、#122、正式美术、第二章、RC2 暂缓。 [设计](docs/design/f10-08a-dialogue-choice.md)。

## Current handoff · F10.07B2b2 formal equipment shop (2026-12-25)

F10.07B2b1 [PR #173](https://github.com/valuetodays/rpg-next/pull/173) / [PR CI #554](https://github.com/valuetodays/rpg-next/actions/runs/51755029665) / [main CI #555](https://github.com/valuetodays/rpg-next/actions/runs/51756442647) FULL SUCCESS，main `fb6930d4893dcdb73b205da91acf248566cd81a4`，实际 XML 两次均544/544（255 core、289 gdx），0 failure/error/skip，audit errors=[]、desktop BLOCKED_ENVIRONMENT。[PR 证据](https://github.com/valuetodays/rpg-next/pull/173#issuecomment-8061192018)。B2b2 正式 v20 候选：原样采用 B1 的 M01/M09/art，manifest revision v20，章配置仅在 B1 上追加 B2a 迁移规则；M01 露天柜台退役，M09 室内独立交易、门与朝向不变，原台词/价格/任务保留。历史 v19 快照不变，现行地图、门、商店、整章回归更新，保留544旧测试并新增2项（预计546，255 core/291 gdx），真实安装/旧档正向迁移/新档重读/原档回退/不相关地图兼容/错误锚点拒绝。生产 Java、CI、Ruleset 不变；待 FULL PR/main，不保证 v20 新档反向读取 v19，保留更新前存档；实际桌面待集中验收，#121 等不关闭。F10.09B、F10.10、#122、正式美术、第二章、RC2 暂缓。 [设计](docs/design/f10-07b2b2-formal-equipment-shop.md)。

## Current handoff · F10.07B2b1 frozen v19 regression pack (2026-12-25)

F10.07B2a [PR #172](https://github.com/valuetodays/rpg-next/pull/172) / [PR CI #552](https://github.com/valuetodays/rpg-next/actions/runs/51752051625) / [main CI #553](https://github.com/valuetodays/rpg-next/actions/runs/51753795062) FULL SUCCESS，main `db88f9646a324bba2525ca05c69db9faa3fe7402`，两次实际 XML 均542/542（255 core、287 gdx），0 failure/error/skip；EquipmentShopInteriorCandidateTest 6/6，audit errors=[]、desktop BLOCKED_ENVIRONMENT。[证据](https://github.com/valuetodays/rpg-next/pull/172#issuecomment-8060905449)。B2b1 候选冻结正式 v19 完整19个 manifest 文件的原 Git blob（包括图块/人物占位 PNG），只在 gdx 测试资源中；HistoricalV19 不回退当前资源，历史 B1/B2a、A2/A3/A4/A4b、规则/旧安装回归改用固定包，原断言保留。新增2项（预计544，core255/gdx289），检查全部 blob 指纹、真实安装及当前 v19 字节同一性。不改生产资源、生产 Java、CI；FULL PR/main 通过后 B2b2 才升级正式 v20、调整受影响的现行商店/门/地图/整章测试并增加 v20 回归。仍待真实桌面验收，#121 等不关闭；F10.09B、F10.10、#122、正式美术、第二章、RC2 暂缓。 [设计](docs/design/f10-07b2b1-frozen-v19-regression-pack.md)。

## Current handoff · F10.07B2a static NPC relocation (2026-12-25)

F10.07B1 [PR #171](https://github.com/valuetodays/rpg-next/pull/171) / [PR CI #549](https://github.com/valuetodays/rpg-next/actions/runs/51740163503) / [main CI #550](https://github.com/valuetodays/rpg-next/actions/runs/51745482665) FULL SUCCESS，main `8889555c2c9ca4afd2e66570586b269b101bb524`，两次实际 XML 均539/539（255 core、284 gdx），0 failure/error/skip，EquipmentShopInteriorCandidateTest 3/3，audit errors=[]、desktop BLOCKED_ENVIRONMENT。[证据](https://github.com/valuetodays/rpg-next/pull/171#issuecomment-8059855988)。 B2a 隔离候选：可选外置固定本地 NPC 迁移规则，专门识别旧 M01 equipment_vendor (31,13) 并仅移除其位置/朝向，校验旧完整占用及原3格柜台、目标 M09 固定唯一 NPC；剩余存档继续原严格 restore。无规则原有拒绝行为不变，存档格式4不变、无版本来源证明、无需手改档，旧档原文件不改。正式 v19 不变；保留539旧测试，新增3项（预计542）；待 FULL PR/main 后 B2b 正式迁移。反向读取新 M01/M09 档不保证兼容，保留更新前存档；真实桌面待集中验收。F10.09B、F10.10、#122、正式美术、第二章、RC2 暂缓，不关闭反馈。 [设计](docs/design/f10-07b2a-static-npc-save-relocation.md)。

## Current handoff · F10.07B1 equipment shop interior (2026-12-25)

F10.07A4b [PR #170](https://github.com/valuetodays/rpg-next/pull/170) / [PR CI #547](https://github.com/valuetodays/rpg-next/actions/runs/51733397598) / [main CI #548](https://github.com/valuetodays/rpg-next/actions/runs/51733941125) FULL SUCCESS，main `aaa3353c68e448c5b6a4a52eafd0d6e8adc50d4e`，实际 XML 两次均536/536（255 core、281 gdx），0 failure/error/skip；VillageLivingSpaceMigrationTest 2/2，audit errors=[]、desktop BLOCKED_ENVIRONMENT。[证据](https://github.com/valuetodays/rpg-next/pull/170#issuecomment-8058408188)。 B1 隔离候选：M01 东南既有建筑西侧单格门 (34,8)、回村 (33,8) LEFT，M09 10×8 独立室内入口 (1,3)、落点 (2,3) RIGHT。原露天3格柜台移除，不新增室外阻挡；同一 equipment_vendor、equipment_shop 与原台词/价格迁至室内，柜台 (5..7,4)、唯一交易 (6,4)、掌柜 (6,5)；墙侧三处剑/刀/甲陈列占位无交互。正式 v19 完全不动，零生产 Java/CI 变更，保留536旧测试、预计新增3项（539），含旧 M01 存档角色不匹配安全拒绝与原版本回退；正式迁移前须决定/验证旧档策略，不放宽校验。待 FULL PR/main；不把占位当真实武器图、不关闭反馈。F10.09B、F10.10、#122、正式美术、第二章、RC2 暂缓。 [设计](docs/design/f10-07b1-equipment-shop-interior.md)。

## Current handoff · F10.07A4b zero-new-collision migration (2026-12-25)

F10.07A4 [PR #169](https://github.com/valuetodays/rpg-next/pull/169) / [PR CI #545](https://github.com/valuetodays/rpg-next/actions/runs/51732084065) / [main CI #546](https://github.com/valuetodays/rpg-next/actions/runs/51732644418) FULL SUCCESS，main `40eb2c40c08da36730e41726a84a0f07f404f470`，两次实际 XML 均534/534（255 core、279 gdx），0 failure/error/skip，VillageLivingSpaceCandidateTest 3/3，audit errors=[]、desktop BLOCKED_ENVIRONMENT。[合并后证据](https://github.com/valuetodays/rpg-next/pull/169#issuecomment-8057327229)。 A4b 正式 v19 候选：不采用 A4 新增12阻挡格方案，改利用西南原民居东侧 (7,6..9) 及四处既有外墙，32个 Entities 格（均原阻挡），零新增阻挡/零可达变化、所有对象层及其他资源/事件/朝向/经济不变。保留 A4 fixture、v17/v18 历史资源及全部534旧测试，新增2项（预计536）验证正式包逐格、原12格的真实 v18 磁盘存档逐个加载 v19、回退及再激活，不放宽恢复校验。周师傅站位不动，归属仍为作者外观规划，未实现可进室内或玩家可识别房主标识，实际视觉待集中验收。零生产 Java/CI 改动。待 FULL PR/main 后 F10.07B；#133/#125/#121/#123/#124/#132 不关闭，F10.09B、F10.10、#122、正式美术、第二章、RC2 暂缓。 [设计](docs/design/f10-07a4b-formal-living-space.md)。

## Current handoff · F10.07A4 living space candidate (2026-12-25)

F10.07A3 [PR #168](https://github.com/valuetodays/rpg-next/pull/168) / [PR CI #543](https://github.com/valuetodays/rpg-next/actions/runs/51730158846) / [main CI #544](https://github.com/valuetodays/rpg-next/actions/runs/51730764981) FULL SUCCESS，main `7d85b91af3a4afde8bb6ce90fb3fd28e57c14d1c`，实际 XML 两次均531/531（255 core、276 gdx），0 failure/error/skip，NaturalBoundaryCandidateTest 6/6，audit errors=[]，desktop BLOCKED_ENVIRONMENT。[合并后证据](https://github.com/valuetodays/rpg-next/pull/168#issuecomment-8057091608)。 A4 隔离 M01 候选：西岸南侧 (19..22,8..10) 4×3 周师傅居所兼修补空间，(23,8..12) 可走生活小路，四处既有民居外墙/窗占位；新增12格阻挡，静态可达1110→1098（仅扣除建筑12格），原门/演员/脚本/经济、M08 和正式 v18 不变。保留531旧测试、新增3项（预计534），待 FULL PR/main；旧存档若位于新增占地则有兼容风险，正式迁移前须处理，不宣称已兼容。外观占位，归属为此候选作者设计，非正式可进室内或真实视觉验收。#133/#125/#121/#123/#124/#132 仍开放；F10.09B、F10.10、#122、正式美术、第二章、RC2 暂缓。 [设计](docs/design/f10-07a4-village-living-space-candidate.md)。

## Current handoff · F10.07A3 formal natural boundary (2026-12-25)

F10.07A2 [PR #167](https://github.com/valuetodays/rpg-next/pull/167) / [PR CI #541](https://github.com/valuetodays/rpg-next/actions/runs/51728664086) / [main CI #542](https://github.com/valuetodays/rpg-next/actions/runs/51729099611) FULL SUCCESS，main `8cace76a295bff0f3f4b896dc317d64aa6befd51`，实际 XML 两次 529/529（255 core、274 gdx），0 failure/error/skip；NaturalBoundaryCandidateTest 4/4，audit errors=[]、desktop BLOCKED_ENVIRONMENT。[证据](https://github.com/valuetodays/rpg-next/pull/167#issuecomment-8056777751)。 A3 正式候选 v18：将 A2 两张已通过 TMJ 精确复制至正式路径，只改视觉图层与 manifest revision，完整碰撞/对象层/可达/剧情/门守卫均不改；保留 A2 fixture 与 v17 两张原样 fixture，旧四项继续验证；新增正式安装同字节/接缝/空间、真实原门往返及 v18→v17→v18 存档切换回归两项（预计531，255 core/276 gdx）。零生产 Java、新美术及 CI 变化，待 FULL PR/main。保留图内传送点、边缘仍自然阻挡；道路底层对齐不代表真正开放无缝道路或半树像素，实际桌面待集中验收。#125/#133/#121/#123/#124/#132 仍开放；A4 生活空间外观候选后续，F10.09B、F10.10、#122、正式美术、第二章、RC2 暂缓。 [设计](docs/design/f10-07a3-formal-natural-boundary.md)。

## Current handoff · F10.07A2 natural boundary candidate (2026-12-25)

F10.07A1 [PR #166](https://github.com/valuetodays/rpg-next/pull/166) / [PR CI #539](https://github.com/valuetodays/rpg-next/actions/runs/51727296973) / [main CI #540](https://github.com/valuetodays/rpg-next/actions/runs/51727431613) DOCS SUCCESS，main `e04a40d172b882b4fac49d3902b492fc159d6cfa`，audit errors=[]，[证据](https://github.com/valuetodays/rpg-next/pull/166#issuecomment-8056391795)。纯文档未新跑 JUnit，工程基线 PR #165 / CI #537/#538 FULL 实际 525/525（255 core、270 gdx）零 failure/error/skip，desktop BLOCKED_ENVIRONMENT。 A2 隔离候选：两张 test TMJ 边界绘制既有水/树干占位，M01/M04 裸阻挡边界 150/105→0，原碰撞、地图尺寸、全部对象层、正式 v17 完全不变；以世界偏移 (48,3) 匹配 28 行底层水岸/道路/森林，以及同一 grove 双片段、可走树冠；原触碰入口、锁定对白、方向、真实步行及磁盘恢复回归。候选仍保留整条边界碰撞（接缝道路底层匹配但被树林遮挡，不宣称真正可走边缘路或实际半树图片），后续 A3 需确认入口与视觉方案。新增4 gdx（预计529），零生产 Java/资源，待 FULL PR/main。#125/#133/#121/#123/#124/#132 仍开放，F10.09B、F10.10、#122、正式美术、第二章、RC2 暂缓。 [设计](docs/design/f10-07a2-natural-boundary-candidate.md)。

## Current handoff · F10.07A1 spatial audit (2026-12-25)

F10.06D [PR #165](https://github.com/valuetodays/rpg-next/pull/165) / [PR CI #537](https://github.com/valuetodays/rpg-next/actions/runs/51722812855) / [main CI #538](https://github.com/valuetodays/rpg-next/actions/runs/51726704016) FULL SUCCESS，main `54069170a1cdd407b78a58888bf5e58ea619d66c`；实际 XML 两次均 525/525（255 core、270 gdx），0 failure/error/skip，audit errors=[]，desktop BLOCKED_ENVIRONMENT。[证据](https://github.com/valuetodays/rpg-next/pull/165#issuecomment-8056340002)。 F10.07A1 纯文档：正式7图静态碰撞/可达/边界审计，M01/M04 150/105 个边界阻挡格仅有基础地面；地理接缝候选 M04 原点 (48,3)，单格门守卫保留；常住/经营/来客空间规划及 A2/A3/A4/B 分批。[设计](docs/design/f10-07a1-map-spatial-audit.md)。零生产资源/Java/测试变化，待 DOCS PR/main；A2 才隔离资源+自动化，正式 v17 仍不变。#125/#133/#121 与 #123/#124/#132 保持开放；F10.09B、F10.10、#122、正式美术、第二章、RC2 暂缓。

## Current handoff · F10.06D debug-room map objects (2026-12-25)

F10.06C [PR #164](https://github.com/valuetodays/rpg-next/pull/164) / [PR CI #535](https://github.com/valuetodays/rpg-next/actions/runs/51718855075) / [main CI #536](https://github.com/valuetodays/rpg-next/actions/runs/51719308535) FULL SUCCESS，main `c00b1c4fd814383783eb53aaba4365dd7241dad2`；实际 XML 两次均 523/523（255 core、268 gdx），0 failure/error/skip，audit errors=[]，desktop BLOCKED_ENVIRONMENT。[证据](https://github.com/valuetodays/rpg-next/pull/164#issuecomment-8055115066)。 D 候选：调试包 revision debug-room-f10-06d，原 12 站点中 gain_item 普通物件、chest/batch_receipts CHEST，保持原地图、奖励和隔离重触发；真实 ONCE、磁盘存读档、容量失败与重试、正式隔离回归，保留523项并新增2项（预计525）。零生产 Java/资源改动，正式 v17 不变；待 FULL PR/main 和集中桌面视觉验收。#123/#124/#132 仍开放，正式宝箱位置/数量/奖励待决；随后 F10.07A 先空间审计与规划。F10.09B、F10.10、#122、正式美术、第二章、RC2 暂缓。 [设计](docs/design/f10-06d-debug-room-map-objects.md)。

## Current handoff · F10.06C isolated chest lifecycle (2026-12-25)

F10.06B [PR #163](https://github.com/valuetodays/rpg-next/pull/163) / [PR CI #533](https://github.com/valuetodays/rpg-next/actions/runs/51713981182) / [main CI #534](https://github.com/valuetodays/rpg-next/actions/runs/51714490239) FULL SUCCESS，main `1123d4d3d0fe20d3b435d63f4328960f78cf2337`；实际 XML 两次均 518/518（253 core、265 gdx），0 failure/error/skip，audit errors=[]，desktop BLOCKED_ENVIRONMENT。[证据](https://github.com/valuetodays/rpg-next/pull/163#issuecomment-8054310546)。C 候选：通用物件 kind=CHEST、可选 openedImage，绑定唯一单格 ONCE LOOT，成功后保留空箱外观，复用 completedOnce、奖励原子事务和已有提示；无独立存档字段。旧 LOOT/药草语义不变，正式 v17 零资源改动；新增5项（预计523），待 FULL PR/main。#124 正式宝箱位置/数量/奖励待决，#123/#124 仍开放；D 调试小屋后续，F10.09B、F10.10、#122、正式美术、第二章、RC2 暂缓。 [Design](docs/design/f10-06c-chest-object-lifecycle.md).

## Current handoff · F10.06B formal white-edge herb (2026-12-25)

F10.06A [PR #162](https://github.com/valuetodays/rpg-next/pull/162) / [PR CI #530](https://github.com/valuetodays/rpg-next/actions/runs/51711148739) / [main CI #531](https://github.com/valuetodays/rpg-next/actions/runs/51711601916) FULL SUCCESS，main `30f595162e4bf2c0ceaace80fd318006edf8ee95`；实际 XML 两次均 517/517（253 core、264 gdx），0 failure/error/skip，audit errors=[]，desktop BLOCKED_ENVIRONMENT。[证据](https://github.com/valuetodays/rpg-next/pull/162#issuecomment-8053868498)。F10.06B 正式 v17 候选：M04 (17,8) 白沿草物件绑定现有 q02_collect，复用原任务、队伍、完成与保存状态，显示单格物件及既有 SIDE 标记，采集成功立即消失；占位样式、不制作正式草药图。零生产 Java、零地图/剧情事件改动，保留517旧测试，再新增1项（预计518）并增强缺队员及旧无物件配置回归。待 FULL PR/main。#123 保留实机验收，#124 C 隔离宝箱，D 调试小屋；正式奖励待决。F10.09B、F10.10、#122、正式美术、第二章、RC2 暂缓。 [Design](docs/design/f10-06b-formal-herb-object.md).

## Current handoff · F10.06A map object lifecycle (2026-12-25)

F10.05B2 [PR #161](https://github.com/valuetodays/rpg-next/pull/161) / [PR CI #528](https://github.com/valuetodays/rpg-next/actions/runs/51708830927) / [main CI #529](https://github.com/valuetodays/rpg-next/actions/runs/51709220279) FULL SUCCESS，main `be2d89c7b011d314b23933e7c97051c31e0e0a94`；实际 XML 两次均 513/513（251 core、262 gdx），0 failure/error/skip，audit errors=[]，desktop BLOCKED_ENVIRONMENT。[证据](https://github.com/valuetodays/rpg-next/pull/161#issuecomment-8053473904)。F10.06A 候选：外置地图物件、地图局部 ID/固定锚点/可选静态图像、MAP 碰撞策略；复用 ONCE REGION 事件非空间资格及成功完成状态，纯装饰可用旗标；不另建存档状态，不改正式 v16、剧情、奖励。保留513旧测试，新增4项（预计517），待 FULL PR/main。B 接入正式白沿草，C 隔离宝箱，D 调试小屋；#123/#124 保留，正式奖励待决。F10.09B、F10.10、#122、正式美术、第二章、RC2 暂缓。 [Design](docs/design/f10-06a-map-object-lifecycle.md).

## Current handoff · F10.05B2 formal task markers (2026-12-25)

F10.05B1 [PR #160](https://github.com/valuetodays/rpg-next/pull/160) / [PR CI #525](https://github.com/valuetodays/rpg-next/actions/runs/51705965160) / [main CI #526](https://github.com/valuetodays/rpg-next/actions/runs/51706523930) FULL SUCCESS，main `6c594c5290273722e05db82b418b39516b642adf`；实际 XML 两次均509/509（249 core、260 gdx），0 failure/error/skip，audit errors=[]、desktop BLOCKED_ENVIRONMENT。[合并后证据](https://github.com/valuetodays/rpg-next/pull/160#issuecomment-8052999038)。B2 正式 v16 候选：事件可选 taskHint（MAIN/SIDE/DISCOVERY），39 个显式标记，复用 B1 真实资格、单个固定合法锚点、独立 E 准备状态；HUD 菱形/三角/圆点及图例，保留六芒星与交易、旧资源无标识时保留旧调查 UI。原剧情/地图/存档不改；保留509旧测试，新增4项（预计513），加强 Q02 真实回归，待 FULL PR/main。#120/#126 保留实机集中验收；F10.09B、F10.10、#122、正式美术、第二章、RC2 暂缓。 [Design](docs/design/f10-05b2-formal-task-markers.md).

## Current handoff · F10.05B1 interaction target projection (2026-12-25)

F10.05A2 [PR #159](https://github.com/valuetodays/rpg-next/pull/159) / [PR CI #523](https://github.com/valuetodays/rpg-next/actions/runs/51703959822) / [main CI #524](https://github.com/valuetodays/rpg-next/actions/runs/51704373308) FULL SUCCESS，main `41fcda74aad5d7a98948a09fb1ba80ffa15084a4`；实际 XML 两次均 506/506（247 core、259 gdx），0 failure/error/skip，audit errors=[]、desktop BLOCKED_ENVIRONMENT。B1 候选：统一商店和显式任务事件的只读交互目标投影，真实 NPC 优先级、重复/资源/空间守卫、当前面向、动态占用；保持调度区域队列语义，保留旧 HUD 和调查 API、正式 v15 不变。新增3项回归（预计509），待 FULL PR/main；B2 再接入正式主支线与传送图标。#120/#126 不关闭；F10.09B、F10.10、#122、正式美术、第二章、RC2 暂缓。 [Design](docs/design/f10-05b1-interaction-target-projection.md).

## Current handoff · F10.05A2 single-cell formal shop counters (2026-12-25)

F10.05A1 [PR #158](https://github.com/valuetodays/rpg-next/pull/158) / [PR CI #520](https://github.com/valuetodays/rpg-next/actions/runs/51701672872) / [main CI #521](https://github.com/valuetodays/rpg-next/actions/runs/51702100046) FULL SUCCESS，main `1df848f4a7e222fab2c1012b3138e6c125258d05`；实际 XML 两次均504/504（247 core、257 gdx），0 failure/error/skip，audit errors=[]、desktop BLOCKED_ENVIRONMENT。A2 正式 v15 候选，M01 (31,12) 与 M03 (14,9) 单格交易；M03 顾客侧前排中心开凹位 (14,8)，经营者原坐标 (14,10) 不变。主线左列、右列加原右端列，6 格不减；Q02 两个区域及实际接近路径原样，事件/台词/价格/守卫不改，零生产 Java。保留504旧测试（A1 多格用隔离实包），新增2项真实回归（预计506），待 FULL PR/main。#120 实机仍待集中验收，不关闭。F10.09B、F10.10、#122、正式美术、第二章、RC2 暂缓。 [Design](docs/design/f10-05a2-single-cell-shop-counters.md).

## Current handoff · F10.05A1 fixed shop marker anchor (2026-12-25)

F10.04C [PR #157](https://github.com/valuetodays/rpg-next/pull/157) / [PR CI #517](https://github.com/valuetodays/rpg-next/actions/runs/51699568189) / [main CI #518](https://github.com/valuetodays/rpg-next/actions/runs/51700124988) FULL SUCCESS，main `d73d9f8cf4d795b63afeb258ad6336fc37275919`；实际 XML 502/502（246 core、256 gdx），0 failure/error/skip，audit errors=[]、desktop BLOCKED_ENVIRONMENT。F10.05A1 候选将商店固定标签与动态合法目标、即时 E 交易分离；静态可接近目标中心及确定性平局规则，原 EventMatcher 资格/优先级不变。正式 v14、地图/剧情/价格不变，新增两项回归（预计504），待 FULL PR/main。A2 再迁移正前方单格交易及核查主支线；#120 未关闭，实际桌面待集中验收。F10.09B、F10.10、#122、正式美术、第二章、RC2 暂缓。 [Design](docs/design/f10-05a1-fixed-shop-marker-anchor.md).

## Current handoff · F10.04C Q01 character readability (2026-12-25)

F10.04B [PR #156](https://github.com/valuetodays/rpg-next/pull/156) / [PR CI #515](https://github.com/valuetodays/rpg-next/actions/runs/51698127838) / [main CI #516](https://github.com/valuetodays/rpg-next/actions/runs/51698634751) FULL SUCCESS，main `55d3f236d3b385eecc3cb38f2e233ce979443447`；实际 XML 两次均501/501（246 core、255 gdx），零 failure/error/skip，audit errors=[]、desktop BLOCKED_ENVIRONMENT。C 正式 v14 候选：#119 纸鸢孩子展示名和九处说话人统一「爱玩的小孩子」，同步地图元数据；#134 首次提及梁平原句加入「我儿子」，保留人物、后续台词、任务守卫/物品/银两/存档，零生产 Java。保留501旧测试，新增一项资源一致性回归（预计502），加强真实 Q01 逐帧对白断言。待 FULL PR/main；实际玩家集中验收、#119/#134 不关闭；F10.09B、F10.10、#122、正式美术、第二章、RC2 继续暂缓。 [Design](docs/design/f10-04c-character-readability.md).

## Current handoff · F10.04B elder return before private dialogue (2026-12-25)

F10.04A2c [PR #155](https://github.com/valuetodays/rpg-next/pull/155) / [PR CI #513](https://github.com/valuetodays/rpg-next/actions/runs/51622529497) / [main CI #514](https://github.com/valuetodays/rpg-next/actions/runs/51623079647) FULL SUCCESS，main `0349740e9813400cee5ec5ef3cccebd3b9f34cdd`；本轮重新下载实际 XML 两次各 500/500（246 core、254 gdx），0 failure/error/skip，audit errors=[]、desktop BLOCKED_ENVIRONMENT。B 正式 v13 候选：Q03 原三步走到 M01(10,10) 后先安全跨图进入 M08(1,3)，再播放原私下对白及清理，保留身份 char_g、台词、朝向、任务守卫、银两、存档结构；保留全部旧测试，新增一项非法尾段与当前版本存档重试（预计 501），待 FULL PR/main。F10.09B、F10.10、#122、正式美术、第二章、RC2 暂缓，不关闭反馈。 [Design](docs/design/f10-04b-elder-return-before-private-dialogue.md).

## Current handoff · F10.04A2c production pharmacy lifecycle (2026-12-25)

F10.04A2b [PR #154](https://github.com/valuetodays/rpg-next/pull/154) / [PR CI #510](https://github.com/valuetodays/rpg-next/actions/runs/51618879479) / [main CI #511](https://github.com/valuetodays/rpg-next/actions/runs/51619600019) FULL SUCCESS，main `ae6ccafd3daa2453361b0eecb9be551a125e7ade`，实际 XML 各 500/500（246 core、254 gdx），0 failure/error/skip，audit errors=[]、desktop BLOCKED_ENVIRONMENT。A2c 正式内容 v12：妇人 char_h 绑定 M01 HOME/M03 VISIT、两端独立 passage，先实际离场再私下对白，领队作用域、既有任务守卫、原文及经济不变。保留 500 项测试（A2a 终末跨图变体单独测试，A2b 正式副本直接回归），更新原正式交付时点与门审计契约，待 FULL PR/main。F10.04B 再处理老人；F10.10、F10.09B、#122、正式美术、第二章、RC2 暂缓，不关闭反馈。 [Design](docs/design/f10-04a2c-production-pharmacy-lifecycle.md).

## Current handoff · F10.04A2b preflighted guarded scene tail (2026-12-24)

F10.04A2a PR #151 / [PR CI #506](https://github.com/valuetodays/rpg-next/actions/runs/51612883785) / [main CI #507](https://github.com/valuetodays/rpg-next/actions/runs/51613377602) FULL SUCCESS，495/495（243 core、252 gdx），0 failure/error/skip，audit errors=[]、desktop BLOCKED_ENVIRONMENT。F10.10 仅文档 PR #153 / main #509 DOCS SUCCESS，基线 main `5b294b356930677ecd1ef92ee0c6614fb26676ee`。A2b 显式 sceneTail=true 候选：跨图前预检后续 FACE、普通 SAY/WAIT、末尾临时 DESPAWN 与 RESTORE scope，限制不变更队伍；隔离 Q02 实际离场后私下对白，保留原台词/朝向/剧情和外层领队。新增 5 项（预计 500），旧测试不变，待 FULL PR/main。A2c 才迁移正式 v11。F10.10、F10.09B、#122、正式美术、第二章、RC2 不实施；不关闭反馈。 [Design](docs/design/f10-04a2b-guarded-scene-tail.md).

## Current handoff · F10.10 requested battle participation restriction (documentation only)

F10.04A2a [PR #151](https://github.com/valuetodays/rpg-next/pull/151) / [PR CI #506](https://github.com/valuetodays/rpg-next/actions/runs/51612883785) / [main CI #507](https://github.com/valuetodays/rpg-next/actions/runs/51613377602) FULL SUCCESS，main `911a22e95f62149210570a52f6cb84bae16dedca`，两次 XML 495/495（243 core、252 gdx），0 failure/error/skip、audit errors=[]、desktop BLOCKED_ENVIRONMENT；A2a 已验证 runtime M01(19,20)/M03(9,1) 独立 passage，正式 v11 未改。2026-12-24 用户追加 [#152](https://github.com/valuetodays/rpg-next/issues/152) · **F10.10 剧情临时限制参战资格**：队员仍在队伍中，但可因伤或其他剧情原因不参加某场战斗，战后可恢复资格。独立通用引擎待办，先记录、不实施；不改变当前 F10.04A2b→A2c、F10.04B/C 顺序，详细设计/实施时机另行确认。 [Design](docs/design/f10-10-story-battle-participation.md). No F10.10 implementation or issue closure; continue F10.04A2b after docs gate.

## Current handoff · F10.04A2a pharmacy customer candidate (2026-12-24)

F10.04A1 PR #150 / [PR CI #503](https://github.com/valuetodays/rpg-next/actions/runs/51606552936) / [main CI #504](https://github.com/valuetodays/rpg-next/actions/runs/51607168702) FULL SUCCESS，main `3ea5cc5e55ce6b52c125f81f6ca9815ad7fea066`，两次 XML 492/492（243 core、249 gdx），0 failure/error/skip、audit errors=[]、desktop BLOCKED_ENVIRONMENT。A2a 先在真实外置包隔离候选绑定妇人 char_h，M01 HOME 22,20、M03 VISIT 10,7、双向独立 passage M01 19,20 / M03 9,1；保留原终结事务和对白次序，新增 3 项测试（预计 495）。不改正式 v11 或生产 Java。随后 A2b 完善离场后的朝向/伙伴清理/领队作用域，再迁移正式剧情。F10.09B、#122、正式美术、第二章、RC2 暂缓，不关闭反馈。 [Design](docs/design/f10-04a2a-pharmacy-customer-candidate.md).

## Current handoff · F10.04A1 guarded departure dialogue tail (2026-12-24)

F10.03B2 PR #149 / [PR CI #501](https://github.com/valuetodays/rpg-next/actions/runs/51603217306) / [main CI #502](https://github.com/valuetodays/rpg-next/actions/runs/51604061478) FULL SUCCESS，main `2bbc457a459c4c67911a6b680c84269ce4d5e723`，XML 两次 487/487（238 core、249 gdx），零 failure/error/skip，audit errors=[]，桌面 BLOCKED_ENVIRONMENT。F10.04A1 候选仅增加 opt-in NPC_CROSS_COMMIT dialogueTail=true，同一事件内原子离场后仅允许普通 SAY/WAIT，ONCE、PLAYER、ALL；保留原末尾守卫约束及 487 旧测试，新增 5 项。正式 v11 内容不变。待 FULL PR/main；A2 再解决妇人真实路线、临时领队/伙伴清理与原对白朝向后迁移。F10.09B、#122、正式美术、Chapter 02、RC2 暂缓，不关闭反馈。 [Design](docs/design/f10-04a1-guarded-departure-dialogue.md).

## Current handoff · F10.03B2 formal elder home door (2026-12-24)

F10.03B1 PR #148 / [PR CI #499](https://github.com/valuetodays/rpg-next/actions/runs/51601500911) / [main CI #500](https://github.com/valuetodays/rpg-next/actions/runs/51602047445) FULL SUCCESS，main `a0997ee0d830bf3328820a6c66570e5130f96e25`，实际 XML 两次 487/487（238 core、249 gdx），零 failure/error/skip，audit errors=[]，桌面 BLOCKED_ENVIRONMENT。 B2 正式迁移 M08：触碰标记 (1,2)、玩家落点 (2,2) RIGHT、村庄落点 (9,9) LEFT、老人 passage (1,3)，正式 revision v11。保持墙体/家具/锚点/剧本/旗标/守卫，旧 487 项测试全部保留，迁移 A2b 正式包验收并保留旧墙门负面测试。待 FULL PR/main gate，最终 12 方向统一；F10.09B、#122、美术、Chapter 02、RC2 继续暂缓。 [B2 design](docs/design/f10-03b2-production-elder-home-door.md). No visual PASS or issue closure.

## Current handoff · F10.03B1 ten existing touch doors (2026-12-24)

F10.03A2b PR #147 / [PR CI #496](https://github.com/valuetodays/rpg-next/actions/runs/51594955237) / [main CI #497](https://github.com/valuetodays/rpg-next/actions/runs/51597593274) FULL SUCCESS，main `81337bdd3d22eae86c600a6668d331b413425718`，实际 XML 两次 487/487（238 core、249 gdx；4 个新场景均通过），零 failure/error/skip，audit errors=[]，桌面 BLOCKED_ENVIRONMENT，未宣称视觉验收。 B1 先正式迁移已有十个触碰方向（客栈、药铺、河道、仓房、厨房五对），显式朝向，河道落点 (3,14) 与村庄返回落点 (43,17)，保持触发格、守卫、NPC passage 与剧情转场；正式内容 revision v10，原 487 用例均保留，更新实际契约相关断言。B2 再正式迁移 M08 两方向；F10.09B、#122、正式美术、第二章、RC2 暂缓。 [B1 design](docs/design/f10-03b1-production-touch-doors.md). Candidate awaits exact FULL PR/main gate, then B2. No feedback closure.

## Current handoff · F10.03A2b isolated elder door (2026-12-24)

F10.09A1 PR #146 / PR CI #492 / [main CI #493](https://github.com/valuetodays/rpg-next/actions/runs/51592172382) FULL SUCCESS，main `67522b6219f2bd337f84009c5223451f1020e20c`，实际 XML 各 483/483（238 core、245 gdx），零 failure/error/skip，audit errors=[]，桌面 BLOCKED_ENVIRONMENT。箭头实机仍待集中验证。用户明确暂缓 F10.09B 对白行内图标，保留独立后续待办，不实施；恢复 F10.03A2b。 M08 隔离候选：玩家触碰 (1,2)、落点 (2,2) 朝 RIGHT；老人独立 passage (1,3)，保留 8×7 室内、3×3 外观、原对白、守卫及存档。新增四项实际外置包回归，待 FULL PR/main；正式内容不迁移。见 [A2b](docs/design/f10-03a2b-elder-home-directed-door.md)。#122、正式美术、第二章、RC2 暂缓，不关闭反馈。

## Current handoff · F10.09A1 arrow and user acceptance (2026-12-24)

F10.09A PR #145 / #490 / main #491 FULL SUCCESS, main `bbf0d41d6767135c6d61fb1fed7acff9c0395569`, actual XML 482/482 each, audit errors=[], hosted desktop BLOCKED_ENVIRONMENT. User provided real screenshot and explicitly accepted equipment delta colors, shop 持有, category colors and dialogue highlight; dialogue inline icons alone remain unaccepted/deferred. User authorized replacement of > with → in equipment preview; A1 candidate central format and required font glyph, one added regression (expected 483), existing delta/color tests retained. [Design](docs/design/f10-09a-ui-color-and-dialogue-highlight.md). Exact FULL gate; arrow actual desktop pending; resume F10.03A2b after gate. No art/Chapter 02/RC2/#122 or other issue closure.

## Current handoff · F10.09A UI readability (2026-12-24)

F10.03A2a PR #144 / #488 / main #489 FULL SUCCESS, main `c3ff92cacb510951bafab93c704c5b1a78af8b30`, actual XML 476/476 each, audit errors=[], desktop BLOCKED_ENVIRONMENT. New user screenshots: equipment delta green/red, shop 持有, category accents, dialogue inline color (icons optional later); user authorizes independent implementation rather than copying old formatter. [F10.09A](docs/design/f10-09a-ui-color-and-dialogue-highlight.md) candidate, six added tests, actual debug dialogue fixture; production script/map/resources unchanged. Exact FULL gate then resume A2b. Inline icons, formal keyword selection and real desktop acceptance pending. #122/art/Chapter 02/RC2 deferred.

## Current handoff · F10.03A2a directed door candidate (2026-12-24)

F10.03A1 PR #143 / #486 / main #487 FULL SUCCESS, main `f54cd36d192b492e8927a40ebfe4a735d728a0e9`, actual XML 471/471 each, audit errors=[], desktop BLOCKED_ENVIRONMENT; evidence [PR comment](https://github.com/valuetodays/rpg-next/pull/143#issuecomment-8032784721). User authorized continued testing. [A2a](docs/design/f10-03a2a-directed-door-transfer.md) opt-in ordinary TRANSFER arrivalFacing, fail occupied arrival before publish, no legacy/script changes; five new tests, actual external inn pair isolated. No formal resource migration. Exact FULL gate, then A2b M08 candidate before B; no real desktop acceptance, #122/art/Chapter 02/RC2 deferred.

## Current handoff · F10.03A1 door audit (2026-12-24)

F10.02A PR #142 / PR #484 / main #485 FULL SUCCESS, main `bb9bf3e7ee2e685dc9d2448425d46073b33954ce`, actual XML 468/468 each, audit errors=[], desktop BLOCKED_ENVIRONMENT. User authorized further testing. F10.03A1 [door audit](docs/design/f10-03a1-door-transfer-audit.md) characterizes all 12 physical transfers and 6 NPC routes using the installed pack; three new regression cases, no production changes. Current facing and nonadjacent spawns are known gaps, not new contract acceptance. Exact FULL gate, then isolated F10.03A2 before production migration B; preserve prior tests, do not close feedback, #122/art/Chapter 02/RC2 deferred.

## Current handoff · F10.02A battle-return regression (2026-12-24)

F10.02B1 PR #141 / PR #482 / main #483 FULL SUCCESS, main `f79010828db9ee921d5c014bc5946d5a202e63a5`, actual XML 466/466 each (235 core, 231 gdx), audit errors=[], desktop BLOCKED_ENVIRONMENT. User authorizes continued testing other items. F10.02A candidate protects the returning victory event's first SAY until a clear rendered frame with real released confirmation keys and next fresh edge; no official script changes. Two new real route/debug tests plus existing defeat checks, see [F10.02A](docs/design/f10-02a-battle-return-input.md). Exact FULL PR/main gate; real pixels/player acceptance pending, #129/#130/#132 stay open; #122/art/Chapter 02/RC2 deferred.

## Current handoff · F10.02B1 stacked messages and brief input hold (2026-12-24)

B3 PR #140 / PR #479 / main #480 FULL SUCCESS, main `6d61d70c43b4a93cd00a80c066b790c3cf0e4053`, actual XML 461/461 each, audit errors=[], desktop BLOCKED_ENVIRONMENT. User reported delayed receipts while moving, approved short hold and stacking. Candidate: 3 normal + 1 urgent visible, each at least 2s; full identical feedback counted, distinct overflow FIFO; exploration normal message .5s player input gate, committed tile finishes, buffered command discarded, NPC/script/shop unaffected, no severity text. Shop footer reserved, actual pixels unverified. Five added regression tests; see [B1](docs/design/f10-01b-debug-room-stations.md). Exact FULL PR/main gate; #130/#132 remain open, F10.02A uncommitted, F10.02B not fully accepted; #122/art/Chapter 02/RC2 deferred.

## Current handoff · F10.01B3 message presentation (2026-12-24)

B2 PR #139 / PR #477 / main #478 FULL SUCCESS, main `1b02cd2a853f19e2bcc5b09d5842a0c8b535c0d1`, actual XML 459/459 both, audit errors=[], desktop BLOCKED_ENVIRONMENT. User screenshot confirms shop WARN and requests no severity words. B3 candidate shows unmodified message body with existing distinct accent/color stripe, no extra icon, two new presentation tests, same queue, duration, position and transactions. See [B3](docs/design/f10-01b-debug-room-stations.md). Exact FULL PR/main gate, no real desktop PASS claim; #130/#132 open, F10.02A not committed, F10.02B not fully accepted; #122/art/Chapter 02/RC2 deferred.

## Current handoff · F10.01B2 repeatable debug and typed messages (2026-12-24)

F10.01B1 PR #138 / PR #475 / main #476 FULL SUCCESS, main `cbd5fface5465b29bf6977dc1f049936c52d75f9`, actual XML both 455/455, audit errors=[], desktop BLOCKED_ENVIRONMENT; user screenshot shows actual spend and insufficient balance. User requests all debug stations repeat, +10000 / set1, future equipment testing, upper typed info/success/warn/error messages. B2 candidate uses isolated save re-arm only; no relaxation of normal ONCE, adds real equipment shop, exact debug-only balance and typed transient message lanes; 2s candidate, actual desktop not verified. See [B2](docs/design/f10-01b-debug-room-stations.md). F10.02A uncommitted; message foundation is explicit early F10.02B subtask only, not full player acceptance. Exact FULL PR/main gate, no issue closure, #122/art/Chapter 02/RC2 deferred.

## Current handoff · F10.01B1 debug station usability repair (2026-12-24)

F10.01B PR #137 merged at `79da79650ab9eb22afe3789206a23a886dc66f07`, PR #472/main #473 FULL SUCCESS, both actual XML 454/454 (235 core/219 gdx), audit errors=[], desktop BLOCKED_ENVIRONMENT; exact evidence in [B document](docs/design/f10-01b-debug-room-stations.md). User real screenshot reports five bottom stations inaccessible. Debug-region interaction checks faced tile not standing tile; B allowed stepping onto targets. B1 candidate makes all nine region targets solid counters, keeps production interaction unchanged, clarifies debug display and tests sustained direction input. F10.02A analysis paused, not committed; wait for FULL PR/main and user debug-room retest. #122, formal art/audio, Chapter 02, RC2 deferred. No issue closure or real desktop PASS claim.

## Current handoff · F10.01B explicitly resumed (2026-12-24)

User authorized continuation. F10.01A PR #136 merged at `38bf2ed6146ef7252d16127d2018e2316139e1e8`, PR #470/main #471 FULL SUCCESS; downloaded actual XML both 447/447 (235 core, 212 gdx), zero failures/errors/skips, exact audit errors=[], five stages plus plan/audit/build success, desktop BLOCKED_ENVIRONMENT. See [A evidence](docs/design/f10-01a-debug-room-infrastructure.md) and [B stations](docs/design/f10-01b-debug-room-stations.md). F10.01B candidate adds nine real isolated stations and seven regressions, GLFW DPI parity; official content unchanged; next exact FULL PR/main gate then F10.02A. No issue closures or player acceptance claim. #122, official art/audio, Chapter 02 and RC2 remain paused.

## Historical handoff · F10.01A explicitly resumed (2026-12-24)

User authorized F10.01A. Actual main `950bc8589fbb9eace03895f6e9827f1f17433536`, PR #135 merged, main #469 DOCS SUCCESS; Protect main active, no bypass. Read [F10.01A infrastructure](docs/design/f10-01a-debug-room-infrastructure.md) and formal F10 plan. Candidate implementation awaits exact FULL PR/main CI; debug room exists only in test scope, production content unchanged. F10.01B waits for FULL gate. Do not close #132 or other feedback before consolidated player acceptance. #122, official art/audio, Chapter 02 and RC2 remain paused.

## Historical handoff · F10 planning ONLY (2026-12-24)

Read [F10 second playtest feedback and staged plan](docs/design/f10-playtest-feedback-and-implementation-plan.md) first. F09.02 user playtest feedback #118–134 collected (17 open); engineering baseline v9 `2d7c150d8883debad8601bacc99e91c08ccdb174` 443 JUnit + 35 policy, exact local desktop PASS. Prior evidence doc main `e21253e12d4df8ffbc88fce8d33cf7980fa61307` / main #467 DOCS SUCCESS. User explicitly requests formal plan ONLY, debug room #132 first when authorized, #122 Shen/Liu party-joining narrative deferred; do not start F10.01 or change code/content/tests/assets until explicitly resumed. F09 human acceptance not passed; unverified observations remain pending. No official art/audio, Chapter 02, RC2, final freeze, or issue closure. Follow F10 plan and existing exact CI/ruleset gate; preserve all historical evidence below, latest stop overrides old next-step notes.

## Current handoff · F09 consolidated Chapter 01 regression (2026-12-24)

User explicitly resumed F08.01 after main CI #438 SUCCESS at `56af78406f60fb67c63eb817a868f49b838e49e6`. Read [F08.01 detailed design](docs/design/f08-01-elder-home-layout.md) and issue #78 first. Design PR #106 merged at f41cba57b902a5157e5a19e92960a7649c35c4e9; PR #439 and main #440 DOCS SUCCESS. Prototype PR #107 merged at 3a207833ab44763e2043009b88fa2bc9710b2bbc; PR #441 and main #442 FULL SUCCESS, both XML archives verified 429 tests (229 core/200 gdx), 0 failure/error/skipped, five new tests; audit errors=[]; actual desktop BLOCKED_ENVIRONMENT; no production manifest/map/content/Java changes in F08.01. Follow active Ruleset and exact hosted gate below. User confirmed smaller standalone 3x3 exterior and 8x7 indoor M08; F08.01 revision PR #109 merged at 587b0ca27ac95d8af501b661c2e80ec899966665, PR #445 and main #446 FULL SUCCESS, actual XML each 429 tests. Read [F08.02A guarded NPC departure](docs/design/f08-02a-guarded-npc-departure.md); PR #110 merged at 56cf82a50e8097a5e7bfdb68f23e4c2df7e30a92, PR #449 and main #450 FULL SUCCESS, both actual XML 435 tests, zero failure/error/skipped, exact audit and build success. [F08.02B1 interaction portal](docs/design/f08-02b1-interaction-portal.md) merged PR #111 at 721e9b97605ca1a5e800dc56161e1286ef0ce86e, PR #452 and main #453 FULL SUCCESS, actual XML both 438 tests, zero failure/error/skipped. [F08.02B2A lifecycle candidate](docs/design/f08-02b2a-elder-lifecycle-candidate.md) tests the whole external Q03 route with the original narrative and guard failures; B2A FULL passed. F08.02B2A [PR #112](https://github.com/valuetodays/rpg-next/pull/112) merged at `5e6f3af5bb5055c3b5ab912e2f16e51647f982c9`. [PR #455](https://github.com/valuetodays/rpg-next/actions/runs/51516512380) and [main #456](https://github.com/valuetodays/rpg-next/actions/runs/51518154679) FULL SUCCESS; actual JUnit XML archives each 440/440 (235 core, 205 gdx), 0 failure/error/skipped; five stages success, audit errors=[], final build success. Exact PR head `99d265dfb6f90d3648d296c5b3df4a00d5721d87`, base `721e9b97605ca1a5e800dc56161e1286ef0ce86e`, merge preview `97ca871466db9134a9256c76e6e81696e7f648a9` checked; Protect main active, no bypass. Delivery skipped by policy; desktop BLOCKED_ENVIRONMENT. Read [F08.02B2B production migration](docs/design/f08-02b2b-elder-home-production.md); formal v9 M08 and lifecycle, all prior tests migrated without weakening. F08.02B2B [PR #113](https://github.com/valuetodays/rpg-next/pull/113) merged at `4421afd12b53051f462ce847cd92199c45e5d9d5`. [PR CI #458](https://github.com/valuetodays/rpg-next/actions/runs/51519716850) and [main CI #459](https://github.com/valuetodays/rpg-next/actions/runs/51522370926) FULL SUCCESS; actual XML archives each 440/440 (235 core, 205 gdx), 0 failures/errors/skips; five stages success, audit errors=[], plan/audit/build success. Exact PR head `c2a6100faebd0a95c13d2fb928ded5f7bc0b3971`, base `5e6f3af5bb5055c3b5ab912e2f16e51647f982c9`, preview `db56fe20130e828a249e2434ce61f832b3583b95` checked immediately before merge. Delivery skipped by policy; actual desktop BLOCKED_ENVIRONMENT. Native E05 repair verified. [PR XML](https://github.com/valuetodays/rpg-next/actions/runs/51519716850/artifacts/17740064573), [main XML](https://github.com/valuetodays/rpg-next/actions/runs/51522370926/artifacts/17742631768). [F08.03](docs/design/f08-03-elder-home-integrated-regression.md) adds two independent real v9 input/save regressions. F08.03 [PR #114](https://github.com/valuetodays/rpg-next/pull/114) squash merged at `ffc78330777f5c4994dcc1c3748cc24c8d6d8f70`. [PR CI #460](https://github.com/valuetodays/rpg-next/actions/runs/51523122557) / [main CI #461](https://github.com/valuetodays/rpg-next/actions/runs/51525014481) FULL SUCCESS; downloaded actual JUnit XML each 442/442 (235 core, 207 gdx), 0 failures/errors/skips, ElderHomeIntegratedRegressionTest 2/2 each. Five stages success, audit errors=[], plan/audit/build success; exact head `181d53de445652ae774ee7fccee4e5714e94d744`, base `4421afd12b53051f462ce847cd92199c45e5d9d5`, merge preview `e492e15a7ad39a4174a010e13b4cd5f53520d4ef` rechecked before merge. [PR XML](https://github.com/valuetodays/rpg-next/actions/runs/51523122557/artifacts/17742541429), [main XML](https://github.com/valuetodays/rpg-next/actions/runs/51525014481/artifacts/17742149088). Delivery skipped by policy; actual desktop BLOCKED_ENVIRONMENT. [F09](docs/design/f09-consolidated-playtest-regression.md) adds one installed-v9 one-session full route across all six fixes. F09.01 [PR #115](https://github.com/valuetodays/rpg-next/pull/115) squash merged at `2d7c150d8883debad8601bacc99e91c08ccdb174`; [PR CI #462](https://github.com/valuetodays/rpg-next/actions/runs/51525762390) and [main CI #463](https://github.com/valuetodays/rpg-next/actions/runs/51530961115) FULL SUCCESS. Downloaded actual JUnit XML each 443/443 (235 core, 208 gdx), zero failures/errors/skips; new installed-v9 one-session regression 1/1 (PR 0.525s, main 0.516s). Five stages success, audit errors=[], plan/audit/build success. Exact PR head `5e4daf76dcc1fdc2e85adc4fffa6fd614f4819df`, base `ffc78330777f5c4994dcc1c3748cc24c8d6d8f70`, preview `852c4947632175bf930cbbab9f51fc29c4ae0f6d` rechecked before merge; main audit matches exact push checkout/head/base. [PR XML](https://github.com/valuetodays/rpg-next/actions/runs/51525762390/artifacts/17743603270), [main XML](https://github.com/valuetodays/rpg-next/actions/runs/51530961115/artifacts/17745487504), [PR audit](https://github.com/valuetodays/rpg-next/actions/runs/51525762390/artifacts/17743702316), [main audit](https://github.com/valuetodays/rpg-next/actions/runs/51530961115/artifacts/17745862148). Delivery skipped by policy; actual desktop BLOCKED_ENVIRONMENT. F09.01 engineering complete; hosted desktop was blocked and F09.02 local evidence subsequently passed (see current handoff). Human player acceptance pending. F09.02 Windows local automated evidence PASS on exact engineering SHA `2d7c150d8883debad8601bacc99e91c08ccdb174`; user ZIP `rpg-next-2d7c150d8883-20261224T071225016Z.zip`, SHA-256 `ffa2ad5aa3ae14d35e2c161fcf5d34e2b25b1a836cf39e01d0bcc39749214409`, 2026-12-24 15:12:25–15:15:24 +08:00 (179.883 s). Actual XML 443/443 (235 core, 208 gdx), zero failures/errors/skips; new consolidated test 1/1 (0.918s); five engineering stages and two supplementary scope stages exit 0, 35 policy tests PASS; FULL scope, docs errors=[]. Actual desktop PASS (spaces and Unicode paths; 8 valid PNGs, 1280×720, RTX 3070, OpenAL ASSETS_READY, synthetic input and isolated save roundtrip). Native/E05 and content rollback PASS; unchanged engine/JAR/Java hashes. LWJGL unsupported JNI and Unsafe deprecation warnings observed, not failures. Human playthrough/audio perception remains pending; no issue closure, formal art, Chapter 02, RC2 or freeze. Request one concentrated player playthrough on the same detached worktree; docs-only evidence commits do not change the test baseline. Historical F08 pause below is superseded for this scope; no formal art, Chapter 02 or RC2.

## Temporary verification policy · 2026-12-23

The user explicitly approved full local Windows CI PASS for an exact PR HEAD as a temporary merge gate while hosted Actions compute is exhausted. Preserve workflows and branch protection; do not represent local results as hosted CI success. Verify exact head, clean checkout, full five-step evidence ZIP, record its hash/results and actual main CI after merge; resume normal hosted CI gate when allowance returns. F06.05A PR #92 merged, main 34383453, local 421 tests and actual desktop PASS, hosted #404/#405 failure without steps. F06.05B PR #93 merged, main ce600dec, exact local 422 tests and all five steps PASS, hosted #408/#409 failure without steps. [F06.06 integrated kitchen regression](docs/design/f06-06-kitchen-integrated-regression.md) merged via PR #94 at bd223951. Exact PR HEAD b16f71c4 passed all 424 tests and five local stages. Hosted #413 and #414 failed without recorded steps. User paused new features; do not start F08.01 until explicitly resumed. For user-run Bash/PowerShell commands provide an estimated duration when possible. Keep all prior content and product constraints.

## Current handoff · CI-04B completed (2026-12-24)

Read [CI scope design](docs/design/ci-01-02-path-based-verification.md) section 8. PR #102 / #431 and main #432 FULL SUCCESS; PR #103 / #433 and main #434 DOCS SUCCESS, windows-full skipped with no steps/outputs/artifacts, audit errors=[] and build success. Main baseline `6f6e3dce658f51ca4676bee065bbcc42756e3096`. CI-04B hosted activation accepted; require successful plan, audit and final build for exact PR base/head/merge preview before merging. Only trusted DOCS may skip Windows; local entry remains FULL, and temporary local evidence must include real desktop PASS. Hosted desktop BLOCKED_ENVIRONMENT is not real desktop PASS. User imported [Protect main Ruleset #30390551](https://github.com/valuetodays/rpg-next/rules/30390551) on 2026-12-24. GitHub API verifies active, main protected, required GitHub Actions check build (app 15368), PR-only, deletion/force-push denied, no bypass including current user. Strict up-to-date status checks are disabled: independently recheck the actual current base, exact head and merge preview immediately before merging. Local full evidence is supplementary; the earlier temporary local-only merge policy is superseded while this Ruleset is active. If Actions is unavailable, leave the PR open until required build succeeds; never bypass, disable or modify protection without explicit user decision. See design section 9. No new feature work until explicitly resumed. F08, formal art, Chapter 02 and RC2 remain paused.

## Current handoff · CI-03 (2026-12-24)

CI-03 PR #97 merged at 9b226f7d9d26; exact head 49c04fd1 local full five-stage PASS (424 JUnit, both desktop paths), hosted #419 SUCCESS, main #420 in progress when recorded. Python scope policy 22 tests passed on Linux; standalone Windows policy log unavailable. Read [CI scope design](docs/design/ci-01-02-path-based-verification.md). Keep full verification until CI-04 is implemented and approved; use hosted CI where available and retain documented local evidence policy if blocked. Do not start F08, art, Chapter 02 or RC2 yet.

## Current handoff · F06–F09 consolidated playtest fixes (2026-12-23)

Read [the consolidated playtest implementation plan](docs/design/f06-f09-playtest-implementation-plan.md) first. F06.01 PR #74 / CI #366 SUCCESS and merged; main #367 pending at the time of writing. Check actual main, handoff PR/CI and Issues #75–79 including follow-up comments. F07.01 PR #81, CI #372/main #373 SUCCESS; main 6deeb532, 367 tests pass, Issue #76 pending integrated real playtest. F07.02A PR #82, CI #375/main #376 SUCCESS; main d3aadd59, 373 tests pass, visual verification pending. F07.02B PR #83, CI #378/main #379 SUCCESS; main 66992702, 375 tests pass, official content v5. F07.03 PR #84, PR CI #381/main #382 SUCCESS; main 7a088737, 379 tests passed. F07.04A PR #85, PR CI #384/main #385 SUCCESS; main 5136820f, 383 tests passed. F07.04B PR #86, PR CI #387/main #388 SUCCESS; main 86af4a19, 385 tests passed, 16 production companion entrances, content v6. F06.02 PR #87, PR CI #389/main #390 SUCCESS, main b1119c409, 391 tests passed; [NPC routine baseline](docs/design/f06-02-npc-routines.md), no production activation. F06.03 PR #88, PR CI #391/main #392 SUCCESS, main 1afb4b96, 401 tests. F06.04 split A [world NPC identity and persistence](docs/design/f06-04a-world-npc-state.md) PR #89, PR CI #393/main #394 SUCCESS, main f644313, 406 tests. B [independent NPC crossings](docs/design/f06-04b-npc-crossing.md) PR #90, PR CI #396/main #397 SUCCESS, main 36946ea, 414 tests. C [bounded opt-in offscreen return](docs/design/f06-04c-offscreen-return.md) implementation/test awaits CI; then F06.05–06 and F08 elderly-home staging, F09 regression. This ordering supersedes earlier F06/D26 next-step notes. No formal art, Chapter 02 or RC2; no per-increment user manual gates. Keep permanent IDs, current-version save tests and external content-first design.

## Current handoff · F06 kitchen and NPC routines (2026-12-23)

User playtest found the innkeeper's promise to boil water lacks a kitchen; user approved a real kitchen next to the counter, believable waiter access and reusable NPC daily routines. See [F06 plan](docs/design/f06-inn-kitchen-npc-routines.md). F06.01 is an isolated external layout prototype; no production changes until F06.05 after the general engine behavior is tested. Preserve the user's current F05 playtest baseline; D26 art discussion is deferred, no Chapter 02 or RC2. Verify actual main and CI before continuing.

## Current handoff · F02–F05 engineering closeout (2026-12-23)

F05 PR #72 merged at `f960d3a2c41db2b0652af944f9643c349094110e`; PR CI #362 and main CI #363 SUCCESS, 362 JUnit tests passed and E05 frozen-engine evidence passed. See [F05 final evidence](docs/design/f05-integrated-regression.md) and [production roadmap](docs/design/chapter-01-production-roadmap.md). F02–F05 engineering work is complete, not Chapter 01 final product acceptance. Next: review the stale D26.01 character-art proposal (open PR #25) against today's permanent IDs, actual NPC roster, resource contracts and confirmed script; discuss visual direction and sample scope before any formal art generation. Keep placeholders, no Chapter 02 production, RC2 or final freeze. Do not merge the old draft unchanged. Verify actual main and CI when resuming.

## Current priority · OBJ-01 (2026-12-18)

Read [the Chapter 01 engine handoff and acceptance plan](docs/design/obj-01-content-only-chapters.md) first. It supersedes earlier next-step notes on art production. The user paused image generation pending discussion. Keep existing placeholders. Ordinary Chapter 02 content should ship through external data and assets with unchanged Java, JARs and EXE, including continuation from a Chapter 01 completion save. The isolated E05 engineering probe passed; actual Chapter 02 content and final player acceptance remain pending. Verify actual main, PRs and CI before resuming. No Chapter 02 production, RC2 or final freeze.

## Current identity and pre-release save policy · F02.01A (2026-12-22)

The user confirmed permanent character IDs `char_a`, `char_b`, etc. and explicitly removed any requirement to load historical development saves before v0.0.1. Read [the identity standard](docs/design/character-identity-standard.md) and [F02–F05 plan](docs/design/f02-f05-implementation-plan.md). Prefer one canonical character ID for growth, battle, roster and new saves; retain separate map control entity `player` and explicit local scene bindings. Do not add permanent historical save migrations. Existing story, gameplay, current-version save round trips/integrity, and same-engine external content acceptance remain required. This supersedes older handoff notes requiring historical development-save compatibility, not the content-only chapter objective.

## Mission
Build a small, complete 2D Chinese wuxia RPG and reusable core RPG engine as an AI-led engineering experiment. Finish a playable game before expanding scope.

## Confirmed platform and stack
- Windows x64 desktop only in this phase.
- Java 25, Gradle 9.9.4, libGDX 1.14.2, LWJGL3; Gradle Kotlin DSL.
- Web, Android, iOS, Linux, and macOS are out of scope. Do not constrain Java features for hypothetical portability.

## Architecture
- engine-core must not depend on libGDX, graphics, or desktop APIs.
- engine-gdx owns rendering, input integration, audio, maps, animation, particles, and presentation.
- launcher-desktop owns LWJGL3 startup and packaging.
- Keep game content separate from reusable engine rules.
- All current character images, sprites and pose frames are temporary placeholders, not approved final art. Produce actual character artwork in a dedicated character-design phase; preserve stable character IDs and separate replaceable art references from gameplay. See docs/design/character-art-production-policy.md.
- Chapter 01 must establish reusable engine capabilities; Chapter 02 and later should be authorable by changing maps, events, animation, martial arts, skills and other data/assets, without new Java code for ordinary content. Plan external versioned content packages independent of the executable/classes, so content-only updates do not require rebuilding Java. External pack loading exists. Isolated cross-chapter continuation and E05 engineering checks passed; actual Chapter 02 content and final product acceptance remain pending.
- Scripted scene movement uses normal grid reservations and committed arrivals; FACE/MOVE/CONFIRM must be data-driven, never bypass collision or consume a cancelled ONCE. See docs/design/scene-actions.md.
- Authored NPC anchors are not live occupants. Flag-driven presence, collision occupancy, dialogue eligibility and saves must agree; defer blocked appearances and do not remove actors during an active event. See docs/design/npc-lifecycle.md.
- NPC interaction selects exactly one eligible priority branch; each authored chapter NPC must have an unconditional repeatable, side-effect-free daily dialogue. Completed plot events must never make an NPC permanently silent. See docs/design/npc-dialogue-dispatch.md.
- Separate static definitions from runtime state.
- Prefer composition/interfaces for variable behavior; inheritance for stable type relationships.
- Do not add ECS, Spring, databases, scripting VMs, or large frameworks without a concrete need.

## Confirmed gameplay rules
The canonical baseline is docs/design/README.md; research details are in docs/research/. Distinguish confirmed decisions, proposals, and open questions.
- Grid movement; character art provisionally two tiles tall.
- Turn-based combat collects round commands and executes in descending speed order; at most one action per combatant per round.
- Each growth-capable character has an independent fixed progression chain.
- Permanent attribute gains contribute to base attributes and survive save/load and level-ups.
- Base attribute = level-derived attribute + permanent attribute bonuses.
- Effective attribute = base attribute × (1 + sum of percentage modifiers) + sum of flat modifiers.
- Shared inventory/currency; weapon, armor, shoes, accessory equipment slots.
- Item catalogue cap 99 definitions; each stack cap 99.
- Poison persists between battles; sleep/confusion clear after battle. Battle statuses do not tick during map movement.
- Manual and automatic saves intended; scripts may prohibit saves in special scenes.

## Engineering
- Java control flow: every `if`, `else if`, and `else` body must use braces and a multiline block, even when it contains only one statement. Never write `if (condition) return true;` or a one-line braced block. Use:
  ```java
  if (condition) {
      return true;
  }
  ```
- Avoid F1–F12 function keys for experiment shortcuts; prefer non-conflicting letter or number keys.
- Work in small, verifiable engineering increments, but do not turn those increments into mandatory user acceptance gates. Prefer automated unit, integration, regression and end-to-end tests; retain manual procedures for evidence gaps without claiming they passed.
- Domain rules need JUnit tests; inject deterministic random sources for random rules.
- Rendering FPS must not affect game rules or combat outcomes.
- Never block the render loop waiting for dialogue, animation, scripts, asset loading, or input.
- Dispose GPU/audio resources deterministically; avoid large per-frame allocations.
- Keep asset IDs stable and validate content references where practical.
- Do not add unlicensed assets. Record author, source, license, attribution, modifications, and redistribution terms in ASSET-LICENSES.md.
- Never claim tests, builds, performance, or visual behavior passed without executing and observing them.

## Current Chapter 01 continuation
Read `docs/design/chapter-01-engine-handoff.md` and `docs/PROGRESS.md` before resuming Chapter 01 work. Verify actual main HEAD and CI; the handoff is a baseline, not a substitute for current repository evidence. D24.04 PR #3 merged into main; CI #197–199 SUCCESS. User confirmed six real desktop opening checks PASS including natural M01 handoff, skip, visuals/audio and normal gameplay; loading a pre-intro save is NOT TESTED. Preserve this distinction. Next: defer Issue #1 pending observation on other maps; implement Issue #2 dialogue/exit clarity without changing opening or quest conditions, then consolidated side-quest acceptance. See docs/release/chapter-01-acceptance.md. D23.01–D23.03B including native EXE update/rollback verified by CI #185. D24.01 production content source playthrough verified by CI #186. D24.02A CI #188 found two issues: hosted Windows runner has no WGL/OpenGL driver; jpackage launcher fails to locate java.dll from a CJK path. D24.02B added activeCodePage=UTF-8 to the main jpackage launcher manifest. CI #190 verified build, JAR update/rollback and native EXE update/rollback, but the desktop workflow step was accidentally absent in that run; it did not verify the Unicode path. CI #191 restored the desktop chain and passed Unicode self-check; hosted WGL remains BLOCKED_ENVIRONMENT. User-provided real Windows desktop evidence on RTX 3070 passed both paths, 8 PNGs and isolated saves; see D24 acceptance doc. D24.02C fixes the observed audio WAV file lock using in-memory generated WAV streams and captures restored screenshot on the next rendered frame. CI #192 passed build/test and headless native/Unicode regression; hosted WGL remains BLOCKED_ENVIRONMENT. Next: D24.03 consolidated real desktop regression and full player acceptance. Do not claim audio fix verified on Windows until observed. Do not repeat completed stages. Temporary native app-image experiments are engineering evidence only, not RC2 releases. Read docs/design/external-content-pack.md and docs/design/character-art-production-policy.md. Current character images remain temporary, not final character design. Do not start Chapter 02 content or package RC2 unless requested.

## Workflow
1. Inspect repository and relevant docs.
2. State the smallest objective and acceptance criteria.
3. Implement code, tests, and docs together.
4. Run checks and report exact results/limitations.
5. Resolve ordinary technical decisions, verification and defects within the AI-led engineering workflow. Do not require the user to approve every technical decision or manually test each small feature.
6. Update progress only when evidence supports it; distinguish automated verification, outstanding manual/visual evidence and product acceptance.
7. Deliver an integrated, playable game for user-level acceptance rather than a sequence of technical demonstrations. Ask for user input on material gameplay/product decisions or genuine blockers that cannot be resolved through available tools; consolidate unavoidable manual checks and explain their limitations.

## Product-level acceptance policy — 2026-12-15

The user explicitly rejected step-by-step manual acceptance of small features and requested acceptance based on the finished product. Engineering interpretation: continue incremental implementation, CI, automated tests and honest evidence collection internally; do not make remaining per-feature manual checks a prerequisite for each subsequent development stage. Defer ordinary user visual/interaction checks to an integrated playable product. A successful CI run is not proof of visual quality or final acceptance. Preserve existing evidence and record unverified coverage as pending/deferred. A complete playable game remains the mission; exact content scope and release criteria should be established from the confirmed product direction, not silently expanded. No claim of unattended background development.

## Scope discipline
Do not implement the full RPG, asset pipeline, map editor, or advanced combat in V01. First establish a reliable desktop runtime and repeatable build/test workflow.


D24.04 protection rule: the rain-night opening is presentation-only before new-game initialization. Preserve the existing M01 opening, initial spawn, story events, NPC dialogue, flags and save format. Do not construct a GameSession runtime until the cinematic completes or is skipped; both paths must call the existing session.newGame() exactly once. See docs/design/opening-cinematic.md.

D24.04 user verification: six of seven checks PASS, old-save title loading NOT TESTED. Do not require a standalone manual rerun; include it in the next consolidated acceptance. Issue #1 deferred at user request.


## Historical handoff entry (D24.05)
Read [D24.05 dialogue and exit handoff](docs/design/d24-05-dialogue-and-exit-handoff.md) for the current implementation scope and next steps. For a new conversation, persist the handoff in GitHub and give the user only the repository URL and handoff link; do not require copying long context prompts. Latest explicit decisions supersede historical entries. Issue #1 is deferred; Issue #2 is next. D24.04 6/7 manual PASS; old-save check remains NOT TESTED.

## Narrative knowledge boundary (2026-12-17)
All characters and player-facing guidance must follow the user-confirmed rule 「未经历的事情不要猜」. Use only character-specific acquired knowledge and current evidence; grounded inference and ordinary planning are allowed, but no author-only foresight or unsupported guesses about future events, including indirect hints. Flags do not imply universal knowledge. Apply to main/side stories, NPC dialogue, quest objectives and map/system hints. See docs/design/character-creation-principles.md §8.1.

Dialogue must be natural character-to-character communication, not author narration or a recurring evidence report. Let ordinary clues corroborate local facts without repeatedly steering players toward a hidden culprit or the final truth. See docs/design/character-creation-principles.md §8.2.

## Historical handoff entry (D24.06)
Read [D24.06 side quest acceptance](docs/design/d24-06-side-quest-acceptance.md) and verify actual main/PR/CI before continuing. PR #4 merged; Issue #1 remains deferred. Do not start Chapter 02 or RC2; D24.07 is final first-chapter acceptance and freeze only after evidence and explicit pending-item disposition. Consolidate real player checks.

## Historical handoff entry (D24.07)
Read [D24.07 engine readiness](docs/design/d24-07-engine-readiness.md). PR #5 merged; confirm exact CI results. The content-only extension probe is test-only, not Chapter 02. Do not claim final freeze until the acceptance boundary and remaining real-player checks are resolved or explicitly deferred by the user. Do not modify the deferred Issue #1, publish RC2, or begin Chapter 02 without approval.

## Historical handoff entry (D24.08)
Read [D24.08 instruction audit](docs/design/d24-08-instruction-audit.md) and confirm actual main/PR/CI. PR #6 merged; audit is a documentation-only decision proposal, not implementation of all candidate commands. Prioritize only necessary content primitives; D24.09 is the reference manual and D24.10 consolidated acceptance/freeze. Keep Issue #1 deferred; no RC2 or Chapter 02 without approval. Do not claim player acceptance or final freeze from CI.

## Historical handoff entry (D24.08A)
Read [resource primitives](docs/design/d24-08a-resource-primitives.md) and [Chapter 01 production roadmap](docs/design/chapter-01-production-roadmap.md). Verify exact main/PR/CI first. User confirmed character images, martial-arts effects and story effects must be completed before Chapter 02. The engineering baseline is not the finished chapter. Keep Chapter 02/RC2 paused, Issue #1 deferred, temporary art explicitly temporary. Consolidate player acceptance; no final freeze claim from CI alone.

## Historical handoff entry (D24.08B)
Read [character primitives](docs/design/d24-08b-character-primitives.md), [resource primitives](docs/design/d24-08a-resource-primitives.md), and [Chapter 01 production roadmap](docs/design/chapter-01-production-roadmap.md). Verify main/PR/CI; P1 merged. Do not begin Chapter 02, RC2 or final-art production before agreed stage. D24.09 reference manual follows necessary instruction work; battle rules and presentation remain distinct. Keep Issue #1 deferred; consolidate actual player acceptance.

## Historical handoff entry (D24.09)
Read [engine instruction reference](docs/design/engine-instruction-reference.md) before authoring events, and [Chapter 01 production roadmap](docs/design/chapter-01-production-roadmap.md). Verify actual main/PR/CI. P2 merged with CI #218 SUCCESS. D24.09 is documentation-only; next review battle rules and martial arts against confirmed product decisions before implementation. Chapter 02 stays paused until Chapter 01 character art, martial-arts effects, story effects and finished presentation are completed and accepted. No RC2 or final freeze claim from CI; Issue #1 deferred, consolidate player checks.

## Historical handoff entry (D25.01)
Read [battle and skill audit](docs/design/d25-01-battle-rules-audit.md), [engine instruction reference](docs/design/engine-instruction-reference.md), and [Chapter 01 production roadmap](docs/design/chapter-01-production-roadmap.md). Verify main/PR/CI. D24.09 merged, CI #220 SUCCESS. D25.01 is audit/proposal only, D25.02 target/cast/revival and structured result next. Preserve existing first-chapter narrative, old skill behavior and pure-rule/playback separation. User requires finished character art, martial-arts effects and story effects before Chapter 02. No Chapter 02, RC2 or final freeze; Issue #1 deferred, consolidate player acceptance.

## Historical handoff entry (D25.02)
Read [skill targeting and structured casts](docs/design/d25-02-skill-targets.md), [battle rules audit](docs/design/d25-01-battle-rules-audit.md) and [Chapter 01 production roadmap](docs/design/chapter-01-production-roadmap.md). Verify main/PR/CI; D25.01 merged, D25.02 implementation awaits verification. Preserve old single-target content and no rule mutation from playback. Next D25.03 state lifecycle and attribute modifiers. No Chapter 02, RC2, final freeze or final art until the appropriate production stage; Issue #1 deferred.

## Historical handoff entry (D25.03A)
Read [battle statuses and modifiers](docs/design/d25-03a-battle-status-modifiers.md), [skill targets](docs/design/d25-02-skill-targets.md), and [Chapter 01 production roadmap](docs/design/chapter-01-production-roadmap.md). Verify actual main/PR/CI. D25.02 merged; D25.03A implementation awaits verification. Next D25.03B equipment percentage and integration. D25.04 must track Issue #13 enemy targeting, do not change early. Keep Issue #1 deferred, Chapter 02/RC2 paused, no final freeze; consolidated player acceptance.

## Historical handoff entry (D25.03B)
Read [equipment percentages](docs/design/d25-03b-equipment-percent.md), [battle status rules](docs/design/d25-03a-battle-status-modifiers.md), and [Chapter 01 production roadmap](docs/design/chapter-01-production-roadmap.md). Verify actual main/PR/CI. A merged with CI #226 SUCCESS; B implementation awaits CI. Next D25.04 prioritize Issue #13 enemy targeting, then skill AI/menu/escape. Do not start Chapter 02, RC2 or claim final freeze; Issue #1 deferred, consolidated player acceptance.

## Historical handoff entry (D25.04A)
Read [battle AI](docs/design/d25-04a-battle-ai.md), [equipment percentages](docs/design/d25-03b-equipment-percent.md), and [Chapter 01 production roadmap](docs/design/chapter-01-production-roadmap.md). Verify actual main/PR/CI. D25.03B merged; AI implementation awaits verification. Track Issue #13 until consolidated player acceptance; next D25.04B menu and escape, mandatory warehouse encounter not escapable. Keep Issue #1 deferred, no Chapter 02, RC2 or final freeze.

## Historical handoff entry (D25.04B1)
Read [layered battle menu](docs/design/d25-04b1-battle-menu.md), [battle AI](docs/design/d25-04a-battle-ai.md) and [Chapter 01 production roadmap](docs/design/chapter-01-production-roadmap.md). Verify actual main/PR/CI. B1 is layered menu only; B2 implements escape permission and outcome, preserves resources and cancels map event, no escaping mandatory warehouse. Issue #13 awaits consolidated player verification. No Chapter 02, RC2 or final freeze; Issue #1 deferred.

## Historical handoff entry (D25.04B2)
Read [battle escape](docs/design/d25-04b2-battle-escape.md), [layered battle menu](docs/design/d25-04b1-battle-menu.md), and [Chapter 01 production roadmap](docs/design/chapter-01-production-roadmap.md). Verify actual main/PR/CI; B1 merged, B2 implementation awaits CI. Default escape disabled, mandatory warehouse unchanged. Next D25.05 skill configuration and presentation bridge. Issue #13 awaits consolidated actual play; Issue #1 deferred. No Chapter 02, RC2 or final freeze.

## Historical handoff entry (D25.05A)
Read [battle presentation timeline](docs/design/d25-05a-battle-presentation.md), [battle escape](docs/design/d25-04b2-battle-escape.md) and [Chapter 01 production roadmap](docs/design/chapter-01-production-roadmap.md). Verify main/PR/CI. B2 merged, A awaits CI. Next external effect sprite assets and category-separated data contract, preserve old content and playback purity. No final art claim, Chapter 02, RC2 or final freeze. Issue #13 awaits consolidated actual play, Issue #1 deferred.

## Historical handoff entry (D25.05B)
Read [external battle effects](docs/design/d25-05b-battle-effects.md), [battle presentation](docs/design/d25-05a-battle-presentation.md) and [Chapter 01 production roadmap](docs/design/chapter-01-production-roadmap.md). Verify actual main/PR/CI. A merged, B awaits CI; next category-separated rule files and external audio. No formal asset completion or real GL acceptance claim. No Chapter 02, RC2 or final freeze; Issue #13 awaits concentrated actual play, Issue #1 deferred.

## Historical handoff entry (D25.05C1)
Read [classified JSON rules](docs/design/d25-05c1-classified-rules.md), [external battle effects](docs/design/d25-05b-battle-effects.md), and [Chapter 01 production roadmap](docs/design/chapter-01-production-roadmap.md). Verify actual main/PR/CI. B merged, C1 awaits CI. C2 migrate default template after adapting tests, verify install/rollback; later presentation JSON and external audio. No formal asset completion or real desktop acceptance claim. No Chapter 02, RC2 or final freeze; Issue #13 awaits consolidated actual play, Issue #1 deferred.

## Historical handoff entry (D25.05C2)
Read [production JSON migration](docs/design/d25-05c2-production-json.md), [classified JSON contract](docs/design/d25-05c1-classified-rules.md), [battle effects](docs/design/d25-05b-battle-effects.md), and [Chapter 01 production roadmap](docs/design/chapter-01-production-roadmap.md). Verify main/PR/CI. C1 merged; C2 awaits CI. Production rule edits use the four manifest JSON files; core prologue.properties is frozen legacy scenario baseline. Next presentation data and external audio, then formal art. No Chapter 02, RC2 or final freeze; Issue #13 awaits consolidated actual play, Issue #1 deferred.

## Historical handoff entry (D25.05D1)
Read [external audio](docs/design/d25-05d1-external-audio.md), [production JSON migration](docs/design/d25-05c2-production-json.md), [battle effects](docs/design/d25-05b-battle-effects.md) and [Chapter 01 production roadmap](docs/design/chapter-01-production-roadmap.md). Verify actual main/PR/CI. C2 CI #242 failed in fixture, #243 retest; D1 branch based on fixed C2. Next independent presentation config and scene/plot audio, then formal art. No final assets or actual playback acceptance claim. No Chapter 02, RC2 or final freeze. Issue #13 awaits consolidated actual play, Issue #1 deferred.

## Current handoff entry (D25.05D2)
Read [scene sound and presentation JSON](docs/design/d25-05d2-scene-presentation.md), [external audio](docs/design/d25-05d1-external-audio.md), [Chapter 01 production roadmap](docs/design/chapter-01-production-roadmap.md). Verify actual main/PR/CI. D1 merged; D2 awaits CI. Next D26 formal character design and animation specifications, and fill remaining presentation needs as needed. No formal asset or native playback acceptance claim. No Chapter 02, RC2 or final freeze. Issue #13 awaits consolidated actual play, Issue #1 deferred.
