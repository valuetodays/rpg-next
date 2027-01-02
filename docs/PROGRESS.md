# RPG Next Progress

Updated: 2027-01-02

## 当前决策 · F21 战斗伤害模型研究（已满足 F19、F20 前置验收）

**2026-12-28 用户确认 F21 战斗伤害模型研究计划。** F19 → F20 → F21，前两阶段全部工程验收后方可启动 F21 实验；仅比较候选公式、复用 F15 的真实路线与固定 seed 模拟，不改变正式伤害公式、战斗数值、剧情及资产。正式模型/数值调整必须另经用户确认。复合武学等原待选能力保留为未排期候选。 [正式计划](design/f21-combat-damage-model-research.md)。

## 当前决策 · 0.0.1 前存档策略

**2026-12-28 用户重新确认：0.0.1 发布前暂不考虑跨版本存档兼容。** 此决策优先于历次交接、F11/F13/F14 的旧兼容性设计与门禁表述。新功能不以读取历史开发档、旧版互读、迁移方案或跨版本兼容专项回归为前置条件；必要时允许有意调整存档结构，记录变更及旧开发档可能不可读，不为旧格式额外引入兼容层。已有代码、测试、历史验收证据先保留，不主动删除或跳过既有测试；如未来有意改变格式，须明确相应测试契约变化并验证当前版本正常存读档、数据完整性、损坏档处理。剧情内容、外置配置、同版本行为和 CI/Ruleset 门禁不因此放宽。首次正式发布前另行评估正式存档兼容策略。

## 当前交接 · F44 第一章装备购买力实验

[实验与验收记录](design/f44-chapter-01-equipment-economy.md) · [PR #421](https://github.com/valuetodays/rpg-next/pull/421) · [PR #422](https://github.com/valuetodays/rpg-next/pull/422) 合并至 `8ded537b2b758195588d6302d9e14e38930210ed`。[Main #1088](https://github.com/valuetodays/rpg-next/actions/runs/53296824601) FULL 219 XML、1061/1061。保留 #1082 全部 1056 项。F42 full 曾卖剑购履，通关余 4 两，逐笔收入 16 两、支出 12 两。完成 144 次变卖组合购买、336 次隔离预算扫描和修理补药验证。正式玩法、物价、奖励、M0、v22 和图片不变。

#1085 与 #1086 的 F37 客栈避让前相交数差 1，旧数据根因未定。#1086～#1088 共 71 组归一化输出一致。#1087 与 #1088 的 250 帧逐帧核对一致，候选保持零重叠、零未放置。人工试玩暂缓，01–06 PLAYER_PASS，07 银针暂停，08 和 F36 待复验。托管桌面 BLOCKED_ENVIRONMENT。F17.B 其余图片、第二章和 RC2 继续暂停。

## 历史交接 · F37–F43 第一章自动化实验

[研发范围和证据](design/f37-f43-playtest-engineering.md) · [PR #419](https://github.com/valuetodays/rpg-next/pull/419) 合并于 `c9a3d86af2132b6af48edaf03f66054026a98488`。[Main CI #1082](https://github.com/valuetodays/rpg-next/actions/runs/53288668200) FULL 218 XML、1056/1056。保留 #1077 全部 1047 项和 64 组稳定输出。地图名称避让仅为隔离候选，文本为估算。8 条经济路线和无图形压力数据见实测。正式 v22、M0、剧情与图片不变。

人工试玩暂缓，01–06 PLAYER_PASS，07 银针暂停，08 和 F36 待复验。F17.B 其余图片、第二章、RC2 不启动。托管桌面 BLOCKED_ENVIRONMENT，保留未验收反馈。

## 历史交接 · F35 反馈总表与 F36 试玩对白修订

[第一章反馈总表](design/f35-chapter-01-feedback-register.md)汇总 26 个开放 Issue、C3 和 01–08，按各自实际验收范围处理。01–06 玩家通过，07 银针暂缓。未关闭反馈。[F36 台词、复验和工程证据](design/f36-playtest-dialogue.md) · [PR #417](https://github.com/valuetodays/rpg-next/pull/417) 合并于 `f0d8ca2136282d10e6c206bd617a3e3c1335b3de`。[Main CI #1077](https://github.com/valuetodays/rpg-next/actions/runs/53274655392) FULL 212 XML、1047/1047，保留 #1071 全部 1044 项，PR 和 Main 的 64 组稳定输出一致。

仅综合试玩临时副本修订五句十处文字，入口 03 可一并复验复诊、仓房、08 高亮和照料。控制台标识 PLAYTEST_WORDING=F36。正式 v22、历史候选、M0、19 项未观测清单与暂停事项均保留。Windows 托管桌面 BLOCKED_ENVIRONMENT，08 和 F36 待玩家复验。没有产品发布或正式迁移决定。

## 历史交接 · F31–F34 剧情改稿与分派实验完成自动化工程验收

[方法、审稿清单、重放命令和结果](design/f31-f34-story-safety-and-dispatch.md) · [PR #414](https://github.com/valuetodays/rpg-next/pull/414) 合并于 `f71d9d64573280514e48b213373d04feb8dc80f0`。[Main CI #1071](https://github.com/valuetodays/rpg-next/actions/runs/53263540761) FULL 211 XML、1044/1044，保留 #1067 全部 1035 项。与 PR CI #1070 的 63 组稳定输出一致。

storyCompose 另出 references.txt，外部候选需作者核对。第一章四线认知次序已测，渡口时点、包装纸等意见待审稿，未改正式台词。仓房另外三条路线可从新局独立重放。15 组压力实验暂不支持为第一章新增索引。保留 v22、M0、19 项未观测清单和暂停事项。01–06 玩家通过，07 银针暂缓，08 高亮待实机复验。Windows 托管桌面 BLOCKED_ENVIRONMENT。未关闭反馈，未批准发布。

## 历史交接 · F30 第一章六项显示整改通过玩家验收

[整改、制品及集中复验清单](design/f30-playtest-presentation.md) · [PR #408](https://github.com/valuetodays/rpg-next/pull/408) 已合并，代码基线 `f7e6dce84e9a048fe9dfc9b556fc28d8570db4e4`。[Main CI #1059](https://github.com/valuetodays/rpg-next/actions/runs/53253289751) FULL 206 XML、1032/1032，保留 #1045 全部标识。PR 与主干 59 组输出一致。

[集中反馈 01–06](design/chapter-01-integrated-playtest.md) 于 2027-01-02 全部通过玩家集中验收（PLAYER_PASS 6/6）。对白仅左侧当前发言人，方形表情头像不进入对白。四槽常驻图标、道具框自适应、综合副本撤回五处门槛叠层。运行 ./gradlew playtest 后检查 PLAYTEST_PRESENTATION=F30。新增反馈 07 银针暂缓开发，08 仓房线索高亮在综合试玩版通过自动化工程验收，待玩家复验。两项均不计入前述 6/6。Windows 托管桌面 BLOCKED_ENVIRONMENT。保留正式 v22、M0、原图与历史候选，F17.B 其余工作、第二章、RC2 继续暂停，未验收反馈不关闭。

[PR #412](https://github.com/valuetodays/rpg-next/pull/412) 仅在综合试玩组包时为仓房四线标注“重新去找那些藏起来的人”。[Main CI #1067](https://github.com/valuetodays/rpg-next/actions/runs/53260231761) FULL 207 XML、1035/1035，代码基线 `1ab3af254cbe10f7ffc227e9e45256a906076b6a`。复验可从 08 仓房战前开始，双线索第 65 步。详见 [F30 反馈 08 的工程证据](design/f30-playtest-presentation.md)。

## 历史交接 · F29 共享剧情片段与离线改稿通过自动化工程验收

[F29 用法、边界与实测](design/f29-shared-story-composition.md) · PR #402 合并于 [6e2d8f79](https://github.com/valuetodays/rpg-next/commit/6e2d8f79ad57acb94d26a37acea1bbb965c9b0a8)。FULL [Main CI #1045](https://github.com/valuetodays/rpg-next/actions/runs/53094392744) 204 XML、1026/1026（Core 419、GDX 607），保留 #1038 全部 1022 项，PR 与主干 58 组输出一致。开发工具 storyCompose 原样往返逐文件一致，插句后四线真实战斗与结章通过，原 304 次对白摘要不变。

仅向临时目录展开，未迁移正式内容或改引擎。需复核外部步号引用和共同改稿的文意。保留正式 v22、综合试玩版、M0、19 项正式未观察清单及暂停事项。Windows CI 桌面仍为 BLOCKED_ENVIRONMENT。2027-01-02 已开始收集[第一章集中试玩反馈](design/chapter-01-integrated-playtest.md)，按该页编号续记。仅记录反馈，尚未完成玩家验收。

## 历史交接 · F28 引擎能力与内容制作成本评估

[F28 制作矩阵与复算方法](design/f28-engine-capability-assessment.md) · 基于 PR #400 后的 DOCS Main #1040 和 FULL Main #1038（203 XML，1022/1022）。按 18 项制作问题区分正式样本、隔离证据和有限支持，另列 6 项超出当前契约的需求。仓房四线 320 步按现有布局归为 7 段 86 步，内存重组核对全部 964 个动作字段。仅为重复维护规模，未测工时或提速。

优先候选 F29 离线共享片段改稿实验，尚未立项，保留独立剧本核对。未改引擎、正式 v22、综合试玩版、M0 或验收规则。正式 19 项未观察清单、渡口措辞复核和暂停事项保留。Windows 桌面 BLOCKED_ENVIRONMENT，玩家集中试玩暂缓。

## 历史交接 · F27.04 仓房对白一致性通过自动化工程验收

[F27 研究与验收](design/f27-warehouse-dialogue.md) · PR #398、#399 已合并。FULL [Main CI #1038](https://github.com/valuetodays/rpg-next/actions/runs/53085075277) 基线 `239d0e97fbe10c4bf162a61765980d4a3a2bbda5`，203 XML、1022/1022（Core 419、GDX 603）。保留 #1032 全部 1020 个标识。仓房四线 12 句条件对白现已有正式 v22 实际运行证据，四条路线共观察 304 次对白，三种外置错配均定位。F26 的“仅静态”描述为当时状态。

渡口割绳时点的肯定措辞留作剧本复核，未改正式台词。暂不增加角色知识系统。后续候选 F28 引擎能力与内容制作成本评估。保留 v22、综合试玩版、M0、19 项正式未观察清单及暂停事项。Windows 桌面 BLOCKED_ENVIRONMENT，玩家集中试玩暂缓。

## 历史交接 · F26.02 跨地图剧情中断与恢复完成自动化工程验收

[F26 研究与验收](design/f26-scene-recovery.md) · PR #395、#396 已合并。FULL [Main CI #1032](https://github.com/valuetodays/rpg-next/actions/runs/53081441409) 的代码基线 `3d62f1fd6394886e4f358107119503caf57d4541`，202 XML、1020/1020（Core 419、GDX 601），保留 #1024 全部 1013 项。新增开发重放 sceneTalk。两处隔离补救均在原会话和磁盘读档后恢复，并走完药铺线索仓房战。发布前失败保留问询 ONCE，发布后失败已消费问询 ONCE，复诊只在成功后消费。

未发现正式包软锁实证。F12 正式清单仍有 19 项未观察，仓房四线 12 句仍是静态证据。保留 v22、综合试玩版、M0、暂停事项及反馈状态。Windows 桌面 BLOCKED_ENVIRONMENT，玩家集中试玩暂缓。

## 历史交接 · F25.03 整体自动化工程验收与第一章制作复核

[F25 第 11–12 节](design/f25-engine-capability-review.md) 汇总 PR #389–393。两项开发工具完成自动化验收，角色知识只做仓房四线静态核对。五组预合并和主线文件树逐组一致。最新代码基线 `18e7d19fcde5ebd6969c524b67dc7f5c42562b25` 的 [Main CI #1024](https://github.com/valuetodays/rpg-next/actions/runs/52977541800) 为 FULL，201 XML、1013/1013（Core 419、GDX 594），相对 #1013 净增 9 项。仅文档归档不新增测试。

后续优先候选为客栈问询转药铺复诊的中断恢复，先区分目的地图发布前后两种情况。未发现正式剧情卡关实证。保留 v22、综合试玩版、M0 和所有暂缓项，不关闭未验收反馈。Windows 桌面 BLOCKED_ENVIRONMENT，玩家集中验收暂缓。

## 历史交接 · F25.02 交互预览与实际分派完成自动化工程验收

[PR #392](https://github.com/valuetodays/rpg-next/pull/392) 的 PR CI [#1023](https://github.com/valuetodays/rpg-next/actions/runs/52976625798) 与独立 Main CI [#1024](https://github.com/valuetodays/rpg-next/actions/runs/52977541800) 均 FULL SUCCESS。代码基线 `18e7d19fcde5ebd6969c524b67dc7f5c42562b25`。每轮 201 份 XML，1013/1013（Core 419、GDX 594），零失败、错误和跳过。保留 #1019 全部 1008 个测试标识并新增 5 项。

新增 faceAt、frontCheck、dispatchHere 开发重放指令。药铺 33 步重放、演员优先与条件变化对照通过。仓房条件对白另做四线静态核对，未引入通用角色知识系统。正式内容、M0、暂缓范围及反馈状态不变。Unicode 自检通过，Windows 桌面 BLOCKED_ENVIRONMENT，未进行玩家验收。

[F25 §8–10 失败修正、验收和候选复核](design/f25-engine-capability-review.md)

## 历史交接 · F25.01 同包剧情分段比较完成自动化工程验收

[PR #390](https://github.com/valuetodays/rpg-next/pull/390) 的 PR CI [#1018](https://github.com/valuetodays/rpg-next/actions/runs/52949668741) 与独立 Main CI [#1019](https://github.com/valuetodays/rpg-next/actions/runs/52950660440) 均 FULL SUCCESS。代码基线 `c978d2c90cb66251817d4763731333af49c6b60c`。每轮 200 份 XML，1008/1008（Core 419、GDX 589），零失败、错误和跳过。保留 #1013 全部 1004 个测试标识并新增 4 项。

开发工具 storyDiff 新增 --segments。外置对应表核对仓房四线七段，内置与综合包均为零差异，隔离副本准确定位说话人、道具样式及标记提交差异。同步漏改仍须通关断言。后续候选为区域交互分派复核，保留预览和实际执行的区别。正式 v22、综合试玩版、M0 及暂停事项不变。Unicode 自检通过，桌面 BLOCKED_ENVIRONMENT，未进行玩家验收。

[F25 调研、使用与制品](design/f25-engine-capability-review.md)

## 历史交接 · F25.00 第一章剧情制作与引擎能力复审

[调研及隔离对照](design/f25-engine-capability-review.md) 基于主线 283b412e。M05 仓房四线共 320 步，每线共享 74 步，按线索分段比较未发现现有差异。优先验证作者指定段的只读比较，其次复核区域交互分派。角色知识保留现场观察与调查的区分。未改玩法或正式内容。

复核 #1012 / #1013 FULL 各 199 XML、1004/1004（Core 419、GDX 585），#1014 / #1015 DOCS 通过。本次为研究记录，未新增运行时能力。桌面 BLOCKED_ENVIRONMENT，玩家集中验收暂缓。

## 历史交接 · F24.04 浏览器重放入口与 F24 三项候选复核

[PR #387](https://github.com/valuetodays/rpg-next/pull/387) 的 PR CI [#1012](https://github.com/valuetodays/rpg-next/actions/runs/52941330815) 和独立 Main CI [#1013](https://github.com/valuetodays/rpg-next/actions/runs/52942422255) 均 FULL SUCCESS。代码基线 `ebfe1277e64785c9bc555fe36ecc8c55fa30d1a5`。每轮 199 XML、1004/1004（Core 419、GDX 585），零失败、错误和跳过。保留 #1009 的 1000 个测试标识，新增 4 项。F15 的 205 行、F21 九组及 F23、F24.00–03 既有实验均与基线一致。

内置剧情浏览器关联纸鸢与双线索仓房重放，Chrome DOM 操作通过。已复核 F24 三项候选的自动化工程证据，#996 以来净增 17 项。routeCheck 限定稳定探索时的单演员交互，内置样例只覆盖两处事件。正式 v22、chapter-01-integrated-01、M0 和暂缓项不变。Unicode 自检通过，游戏桌面 BLOCKED_ENVIRONMENT，玩家集中验收暂缓。

[F24.04 实验及制品](design/f24-replay-examples.md) · [F24 范围与结论](design/post-f23-engine-review.md)

## 历史交接 · F24.03 任务、资源与地图条件联合诊断完成自动化工程验收

[PR #385](https://github.com/valuetodays/rpg-next/pull/385) 的 PR CI [#1008](https://github.com/valuetodays/rpg-next/actions/runs/52933758648) 和独立 Main CI [#1009](https://github.com/valuetodays/rpg-next/actions/runs/52934614303) 均 FULL SUCCESS。代码基线 `52db07716f2befb39eb3506efdfc22b17f7c4513`。每轮 198 XML、1000/1000（Core 419、GDX 581），零失败、错误和跳过。保留 #1005 的 996 个测试标识，新增 4 项。F15 的 205 行、F21 九组及 F23、F24.02 既有实验均与基线一致。

开发重放 routeCheck 检查当前图单个演员交互。隔离东线 42 步验证支付后开门交付，少一两的 38 步对照由西线完成。无法确认时标记 REPLAY，不判整条任务不可达。仅测试工具与文档变更。正式 v22、chapter-01-integrated-01、存档、M0 和暂缓项不变。Unicode 自检通过，桌面 BLOCKED_ENVIRONMENT，玩家集中验收暂缓。

[F24.03 结果、边界及制品](design/f24-route-diagnosis.md)

## 历史交接 · F24.02 一次性战斗首胜结算完成自动化工程验收

[PR #383](https://github.com/valuetodays/rpg-next/pull/383) 的 PR CI [#1004](https://github.com/valuetodays/rpg-next/actions/runs/52925373990) 和独立 Main CI [#1005](https://github.com/valuetodays/rpg-next/actions/runs/52926394681) 均 FULL SUCCESS。代码基线 `ebb389344afd49416942827bdf97fc9aff8e47c8`。每轮 197 XML、996/996（Core 419、GDX 577），零失败、错误和跳过。保留 #1000 的 992 个测试标识，新增 4 项。F15 的 205 行、F21 九组及 F23 既有实验均与基线一致。

ONCE 战后取消或失败可重入再战，经验、银两和掉落只结算首胜。重战保留实际战斗消耗。仅有已领奖且未完成的事件时写 v7，完成后沿用 ONCE 标记。正式 v22、chapter-01-integrated-01 和 M0 不变。Unicode 自检通过，桌面 BLOCKED_ENVIRONMENT，玩家集中验收暂缓。

[F24 §5–6 行为及证据](design/f24-post-battle-reentry.md)

## 历史交接 · F24.00–01 完成战后中断与重入研究

[PR #381](https://github.com/valuetodays/rpg-next/pull/381) 的 PR CI [#999](https://github.com/valuetodays/rpg-next/actions/runs/52907120976) 和独立 Main CI [#1000](https://github.com/valuetodays/rpg-next/actions/runs/52908018672) 均 FULL SUCCESS。代码基线 `3bddd818ea02b58f407a9951480adbb37189d396`。每轮 197 XML、992/992（Core 419、GDX 573），零失败、错误和跳过。保留 #996 全部 987 个测试标识，新增 5 项。F15 的 205 行、F21 九组与既有 F23 输出保持一致。

外置隔离包复现 ONCE 事件胜利后取消或最终守卫拒绝，重入再胜可再次获得奖励。正式 v22 五个战斗入口尚未发现相同路径。下一步待用户确定重入与领奖规则。本批仅新增测试与文档，正式内容、chapter-01-integrated-01、M0 和存档格式未变。Unicode 自检通过，桌面 BLOCKED_ENVIRONMENT，玩家集中验收暂缓。

[实验、边界和验收制品](design/f24-post-battle-reentry.md)

## 历史交接 · F23.23 多阶段战斗自动化工程验收完成

F23.21 [#378](https://github.com/valuetodays/rpg-next/pull/378) 的 #993 / #994 均 FULL SUCCESS，984/984。F23.22 [#379](https://github.com/valuetodays/rpg-next/pull/379) 的 [PR CI #995](https://github.com/valuetodays/rpg-next/actions/runs/52885286242) 和独立 [Main CI #996](https://github.com/valuetodays/rpg-next/actions/runs/52886247845) 均 FULL SUCCESS，代码基线 `09c3c8d8883bf26ac347d05a89bd1acbec6dd3b8`。两轮各 196 XML、987/987（Core 419、GDX 568），零失败、错误和跳过。F23 共 21 组 FULL，复核 #914 以来全部标识，净增 113 项。F15 的 205 行、F21 九组和既有 F23 实验保持一致。

已验证实战状态与到期、战败重试、带毒逃跑重入和最终结算，修复后续阶段独有敌人 ID 的角色分类查找。正式 v22、chapter-01-integrated-01、M0 和暂缓项不变。Unicode 自检通过，桌面 BLOCKED_ENVIRONMENT，玩家集中验收暂缓。F24 仅完成复审，优先建议检查战后事件中断及重入，等用户确定方向再正式研发。

[F23 §41–45](design/f23-multi-stage-battles.md) · [F24 候选与研究结论](design/post-f23-engine-review.md)

## 历史交接 · F23.20 战场快照重放

[PR #376](https://github.com/valuetodays/rpg-next/pull/376) 已合并。PR CI [#988](https://github.com/valuetodays/rpg-next/actions/runs/52784809497) 和独立 Main CI [#989](https://github.com/valuetodays/rpg-next/actions/runs/52786040104) 均 FULL SUCCESS。代码基线 c9c4f7b000c00a2586eca33c71edb845b1ae7641。两轮各 193 XML、979/979（Core 417、GDX 562），零失败、错误和跳过。保留 #985 全部 974 个测试标识，新增 5 项。F15 的 205 行、F21 九组和 F23 既有实验结果保持一致。

phaseRoster 和 phaseActor 可核对阶段确认前后状态。详见 docs/design/f23-multi-stage-battles.md §39–40。正式 v22、综合试玩版、M0 和暂缓项不变。Unicode 自检通过，桌面 BLOCKED_ENVIRONMENT，未进行玩家验收。

## 历史交接 · F23.19 敌方毒伤与阶段切换

[PR #374](https://github.com/valuetodays/rpg-next/pull/374) 已合并。PR CI [#984](https://github.com/valuetodays/rpg-next/actions/runs/52772033665) 和独立 Main CI [#985](https://github.com/valuetodays/rpg-next/actions/runs/52773325580) 均 FULL SUCCESS。代码基线 a94808b1d75d094c5c88760fbbf70f39826edf29。两轮各 192 XML、974/974（Core 417、GDX 557），零失败、错误和跳过。保留 #981 全部 970 个测试标识，新增 4 项。F15 的 205 行、F21 九组和 F23 既有实验结果保持一致。

12,672 组隔离对照均符合预期。详见 docs/design/f23-multi-stage-battles.md §37–38。正式 v22、综合试玩版、M0 和暂缓项不变。Unicode 自检通过，桌面 BLOCKED_ENVIRONMENT，未进行玩家验收。

## 历史交接 · F23.18 强制战斗失败诊断

[PR #372](https://github.com/valuetodays/rpg-next/pull/372) 已合并。PR CI [#980](https://github.com/valuetodays/rpg-next/actions/runs/52765656082) 和独立 Main CI [#981](https://github.com/valuetodays/rpg-next/actions/runs/52766732802) 均 FULL SUCCESS。代码基线 54a003d83384bc7ca71c358280f908c716381b5e。两轮各 191 XML、970/970（Core 413、GDX 557），零失败、错误和跳过。保留 #977 全部 966 个测试标识，新增 4 项。F15 的 205 行、F21 九组和 F23 既有实验结果保持一致。

两轮风险诊断原始输出一致。详见 docs/design/f23-multi-stage-battles.md §35–36。正式 v22、综合试玩版、M0 和暂缓项不变。Unicode 自检通过，桌面 BLOCKED_ENVIRONMENT，未进行玩家验收。

## 历史交接 · F23.17 战败阶段重放与模拟

[PR #370](https://github.com/valuetodays/rpg-next/pull/370) 已合并。PR CI [#976](https://github.com/valuetodays/rpg-next/actions/runs/52747892640) 和独立 Main CI [#977](https://github.com/valuetodays/rpg-next/actions/runs/52749098251) 均 FULL SUCCESS。代码基线 b2dd3d665d657cc88d3eff4b782c467dd9809f88。两轮各 191 XML、966/966（Core 413、GDX 553），零失败、错误和跳过。保留 #973 全部 961 个测试标识，新增 5 项。F15 的 205 行、F21 九组和 F23 既有实验结果保持一致。

标题下可只读核对战败阶段，retryLoad 后旧记录失效。详见 docs/design/f23-multi-stage-battles.md §33–34。正式 v22、综合试玩版、M0 和暂缓项不变。Unicode 自检通过，桌面 BLOCKED_ENVIRONMENT，未进行玩家验收。

## 历史交接 · F23.16 阶段触发原因

[PR #368](https://github.com/valuetodays/rpg-next/pull/368) 已合并。PR CI [#972](https://github.com/valuetodays/rpg-next/actions/runs/52731666711) 和独立 Main CI [#973](https://github.com/valuetodays/rpg-next/actions/runs/52732890518) 均 FULL SUCCESS。代码基线 df0eb224fde803e963a87a06a3015fcbcfe9d40f。两轮各 191 XML、961/961（Core 413、GDX 548），零失败、错误和跳过。保留 #969 全部 956 个测试标识，新增 5 项。F15 的 205 行、F21 九组和 F23 既有实验输出保持一致。

调试面板与 battleCauses 已覆盖四类触发原因。详见 docs/design/f23-multi-stage-battles.md §31–32。正式 v22、综合试玩版、M0 和暂缓项不变。Unicode 自检通过，桌面 BLOCKED_ENVIRONMENT，未进行玩家验收。

## 历史交接 · F23.15 战斗 ID 冲突与阶段目标来源

[PR #366](https://github.com/valuetodays/rpg-next/pull/366) 已合并。PR CI [#968](https://github.com/valuetodays/rpg-next/actions/runs/52724945228) 和独立 Main CI [#969](https://github.com/valuetodays/rpg-next/actions/runs/52726037248) 均 FULL SUCCESS。代码基线 facbd5ff1512defa6819b0d521951b9a483cc917。两轮各 190 XML、956/956（Core 413、GDX 543），零失败、错误和跳过。保留 #965 全部 951 个标识，新增 5 项。F15 205 行、F21 九组及 F23 既有实验输出保持一致。

已验证名册冲突、增援冲突、失效目标来源及替换后的合法 ID 复用。详见 docs/design/f23-multi-stage-battles.md §29–30。正式 v22、综合试玩版、M0 和暂缓项不变。Unicode 自检通过，桌面 BLOCKED_ENVIRONMENT，未进行玩家验收。

## 历史交接 · F23.14 外置遭遇配置诊断

[PR #364](https://github.com/valuetodays/rpg-next/pull/364) 已合并。PR CI [#964](https://github.com/valuetodays/rpg-next/actions/runs/52713702951) 和独立 Main CI [#965](https://github.com/valuetodays/rpg-next/actions/runs/52714801264) 均 FULL SUCCESS。代码基线 deb2f0710de03d92ba5ed844b43b48032c3fea22。两轮各 190 XML、951/951（Core 413、GDX 538），零失败、错误和跳过。保留 #961 全部 946 个标识，新增 5 项。F15 205 行、F21 九组及 F23 既有阶段、逃跑、双人菜单与倒地实验输出保持一致。

16 个隔离错误样本均已拒绝，修复后重放与存读档通过。详见 docs/design/f23-multi-stage-battles.md §27–28。正式 v22、综合试玩版、M0 和暂缓项不变。Unicode 自检通过，桌面 BLOCKED_ENVIRONMENT，未进行玩家验收。

## 历史交接 · F23.13 倒地队员跨阶段行动与结算

[PR #362](https://github.com/valuetodays/rpg-next/pull/362) 已合并。PR CI [#960](https://github.com/valuetodays/rpg-next/actions/runs/52707263014) 和独立 Main CI [#961](https://github.com/valuetodays/rpg-next/actions/runs/52708301112) 均 FULL SUCCESS。代码基线 469182d26b7875b24722458e93d3f3ed108c4fd3。两轮各 189 XML、946/946（Core 413、GDX 533），零失败、错误和跳过。保留 #957 全部 942 个标识，新增 4 项。F15 205 行、F21 九组及 F23 既有阶段、逃跑与双人菜单实验输出保持一致。

隔离验证倒地者升级、复活时点、目标合法性和战后读档。详见 docs/design/f23-multi-stage-battles.md §25–26。正式 v22、综合试玩版、M0 和暂缓项不变。Unicode 自检通过，桌面 BLOCKED_ENVIRONMENT，未进行玩家验收。

## 历史交接 · F23.12 双人菜单与阶段中断

[PR #360](https://github.com/valuetodays/rpg-next/pull/360) 已合并。PR CI [#956](https://github.com/valuetodays/rpg-next/actions/runs/52702235418) 和独立 Main CI [#957](https://github.com/valuetodays/rpg-next/actions/runs/52702964447) 均 FULL SUCCESS。代码基线 1e8271dc492b8d007b3dcb152357f844a1e63961。两轮各 188 XML、942/942（Core 413、GDX 529），零失败、错误和跳过。保留 #952 全部 938 个标识，新增 4 项。F15 205 行、F21 九组及 F23 既有阶段与逃跑实验输出保持一致。

已验证双人菜单、先后手与同速、资源预留和战后读档。首次 #955 临时成长数据定位错误已修正。详见 docs/design/f23-multi-stage-battles.md §23–24。正式 v22、综合试玩版、M0 和暂缓项不变。Unicode 自检通过，桌面 BLOCKED_ENVIRONMENT，未进行玩家验收。

## 历史交接 · F23.11 逃跑概率与失败重试

[PR #358](https://github.com/valuetodays/rpg-next/pull/358) 已合并。PR CI [#951](https://github.com/valuetodays/rpg-next/actions/runs/52696735567) 和独立 Main CI [#952](https://github.com/valuetodays/rpg-next/actions/runs/52697679485) 均 FULL SUCCESS。代码基线 c0f942cec8f49adce1a05deea799febb71623f6e。两轮各 187 XML、938/938（Core 413、GDX 525），零失败、错误和跳过。保留 #948 全部 933 个标识，新增 5 项。F15 205 行、F21 九组及 F23 两项既有实验输出保持一致。

已穷举逃跑整数判定，验证逃跑失败、用药、换形与再次尝试。固定种子抽样仅核对判定。详见 docs/design/f23-multi-stage-battles.md §21–22。正式 v22、综合试玩版、M0 和暂缓项不变。Unicode 自检通过，桌面 BLOCKED_ENVIRONMENT，未进行玩家验收。

## 历史交接 · F23.10 用药后的逃跑与战败

[PR #356](https://github.com/valuetodays/rpg-next/pull/356) 已合并。PR CI [#947](https://github.com/valuetodays/rpg-next/actions/runs/52688603412) 和独立 Main CI [#948](https://github.com/valuetodays/rpg-next/actions/runs/52689246258) 均 FULL SUCCESS。代码基线 091f8ea3a77f8aa2a02de0ac4585f9f95cc31fda。两轮各 185 XML、933/933（Core 410、GDX 523），零失败、错误和跳过。保留 #944 全部 928 个标识，新增 5 项。F15 205 行、F21 九组及 F23 两项既有实验输出保持一致。

开发重放支持 escapeAfter。隔离验证用药后逃跑保留消耗、再入战结算及战败后读取战前档。详见 docs/design/f23-multi-stage-battles.md §19–20。正式 v22、综合试玩版、M0 和暂缓项不变。Unicode 自检通过，桌面 BLOCKED_ENVIRONMENT，未进行玩家验收。

## 历史交接 · F23.09 指定策略战败重放

[PR #354](https://github.com/valuetodays/rpg-next/pull/354) 已合并。PR CI [#943](https://github.com/valuetodays/rpg-next/actions/runs/52683939611) 和独立 Main CI [#944](https://github.com/valuetodays/rpg-next/actions/runs/52685009393) 均 FULL SUCCESS。代码基线 317fdb4fde0ff5d35ecd90d90f0ea44c4c93e006。两轮各 184 XML、928/928（Core 410、GDX 518），零失败、错误和跳过。保留 #940 全部 924 个标识，新增 4 项。F15 205 行、F21 九组及 F23 两项既有实验输出保持一致。

开发重放支持 forcedDefeat。隔离实验已验证最终形态战败后读档换策略获胜，以及连续战斗恢复最近战前档。详见 docs/design/f23-multi-stage-battles.md §17–18。正式 v22、综合试玩版、M0 和暂缓项不变。Unicode 自检通过，桌面 BLOCKED_ENVIRONMENT，未进行玩家验收。

## 历史交接 · F23.08 纸鸢奖励重试

[PR #352](https://github.com/valuetodays/rpg-next/pull/352) 已合并。PR CI [#939](https://github.com/valuetodays/rpg-next/actions/runs/52674784717) 和独立 Main CI [#940](https://github.com/valuetodays/rpg-next/actions/runs/52675781795) 均 FULL SUCCESS。代码基线 2ea17c1f1fde24be15d82f0d5615ba378a008fce。两轮各 183 XML、924/924（Core 410、GDX 514），零失败、错误和跳过。保留 #936 全部 921 个标识，新增 3 项。F15 205 行、F21 九组及 F23 两项实验输出保持一致。

正式 v22 与综合试玩版实测余额空间不足时保留纸鸢，读档和药铺消费后可重试，只入账一次并能完成送药。仅在测试快照设置极端余额。详见 docs/design/f23-multi-stage-battles.md §15–16。正式内容、综合试玩版、M0、银两上限和暂缓项不变。Unicode 自检通过，桌面 BLOCKED_ENVIRONMENT，未进行玩家验收。

## 历史交接 · F23.07 外置内容审查与连续强制战

[PR #350](https://github.com/valuetodays/rpg-next/pull/350) 已合并。PR CI [#935](https://github.com/valuetodays/rpg-next/actions/runs/52665203702) 和独立 Main CI [#936](https://github.com/valuetodays/rpg-next/actions/runs/52666170755) 均 FULL SUCCESS。代码基线 6e6cf285c4af74d9ab65b00b4e17abb5399760ce。两轮各 182 XML、921/921（Core 410、GDX 511），零失败、错误和跳过。保留 #932 全部 914 个标识，新增 7 项。F15 205 行、F21 九组和 F23 两项实验输出保持一致。

正式 v22 仅提示 M01/kite_child_return 的 5 两奖励在余额超过 9,999,994 时缺少空间。连续战败风险仅在隔离实验复现。详见 docs/design/f23-multi-stage-battles.md §13–14。银两上限 9,999,999 与既有结算规则不变。正式内容、综合试玩版、M0 和全部暂缓项不变。Unicode 自检通过，桌面 BLOCKED_ENVIRONMENT，未进行玩家验收。

## 历史交接 · F23.06 结算和模拟器

F23.06A–C [#348](https://github.com/valuetodays/rpg-next/pull/348) 已合并。PR CI [#931](https://github.com/valuetodays/rpg-next/actions/runs/52661788274) 与独立 Main CI [#932](https://github.com/valuetodays/rpg-next/actions/runs/52662867054) 均 FULL SUCCESS。main a2ee1f36ecbad25ef57ad524e7fea5320cc2077d。两轮各 181 XML、914/914（Core 410、GDX 504），零失败、错误及跳过。保留 #924 全部 899 个标识，新增 15 项。F15 205 行、F21 九组与 F23 两项实验输出保持一致。Unicode 自检 PASS，WGL/OpenGL 不可用，桌面 BLOCKED_ENVIRONMENT。未进行玩家验收。

2026-12-30 用户决定设置共享银两上限，采用 9,999,999 两。胜利按剩余空间发放，宝箱、出售与可重试资源奖励保持整笔原子性。超过上限的旧开发档不迁移。F15 已支持全阶段模拟。详见 docs/design/f23-multi-stage-battles.md §9–12。正式 v22、综合试玩版、M0、基础奖励和剧情不变，保留全部延期项。

## 历史交接 · F23 多阶段战斗隔离工程验收

F23.00–05 [PR #344](https://github.com/valuetodays/rpg-next/pull/344) 已合并，[PR CI #923](https://github.com/valuetodays/rpg-next/actions/runs/52651811219) 与独立 [Main CI #924](https://github.com/valuetodays/rpg-next/actions/runs/52652628930) FULL SUCCESS。main 71f4c10227cfd42c70c0a7038c23fb1dbab2d703。两轮各 181 XML、899/899（Core 399、GDX 500），零失败、错误及跳过。保留 #914 全部 874 个标识，合计新增 25 项。F15 205 行、F21 九组基线未变。Unicode 自检通过，桌面缺少 WGL/OpenGL 驱动，BLOCKED_ENVIRONMENT。未进行玩家验收。

用户确认致死越阈值必进下一形态、超额伤害不带入，换形和增援结束本轮，下一轮全队重选，按阶段配置恢复与清除。多阶段战斗仅在隔离内容启用。详见 docs/design/f23-multi-stage-battles.md §8。正式 v22、综合试玩版、M0、存档格式及延期项保持不变。

## 历史交接 · F22.06 自动化工程验收完成

F22.06 [PR #340](https://github.com/valuetodays/rpg-next/pull/340) 已合并，[PR CI #913](https://github.com/valuetodays/rpg-next/actions/runs/52532014211) 与独立 [Main CI #914](https://github.com/valuetodays/rpg-next/actions/runs/52533016063) FULL SUCCESS。main `d1613f24a49f120a03b96a8428ed6583a15c24bf`。两轮各 178 XML、874/874（Core 377、GDX 497），零失败、错误及跳过。保留 #910 全部 871 个标识，新增 3 项。F15 205 行排序后相同，F21 九组输出保持一致。Unicode 自检通过，桌面启动因 WGL/OpenGL 缺失而 BLOCKED_ENVIRONMENT，未进行玩家验收。

详见 docs/design/f22-nonlinear-tasks.md §14。保留正式内容和数值，其他玩法候选未排期。

## 历史交接 · F22.06

F22.06 分阶段任务直接条件校验与不可达写入诊断。新增 GDX 3 项，双轮 FULL 通过。见 docs/design/f22-nonlinear-tasks.md §13–14。

## 历史交接 · F22.00–05 自动化工程验收完成

F22.04B / 05 [PR #338](https://github.com/valuetodays/rpg-next/pull/338) 已合并，[PR CI #909](https://github.com/valuetodays/rpg-next/actions/runs/52524947671) 与独立 [Main CI #910](https://github.com/valuetodays/rpg-next/actions/runs/52525759506) FULL SUCCESS。main `0246de12e657c33df6480c51fad2eaef4845c0ae`。每轮 178 XML、871/871（Core 377、GDX 494），失败、错误和跳过均为零。保留 866 个既有测试标识，新增 5 项。F15 排序后 205 行一致，F21 九组输出一致。Unicode 通过，WGL/OpenGL 缺失导致桌面启动 BLOCKED_ENVIRONMENT，未进行玩家验收。

证据与范围见 docs/design/f22-nonlinear-tasks.md §12。正式内容 v22、chapter-01-integrated-01 及战斗公式不变。未启用正式剧情，人工集中试玩继续暂缓。

## 历史交接 · F22.04B / 05

F22.04B / 05 工具展示、缺失推进审查及隔离综合回归。新增 GDX 5 项，双轮 FULL 已通过。见 docs/design/f22-nonlinear-tasks.md §11。

F22.03B / 04A [PR #337](https://github.com/valuetodays/rpg-next/pull/337) 已合并，[PR CI #906](https://github.com/valuetodays/rpg-next/actions/runs/52521389773) 与独立 [Main CI #907](https://github.com/valuetodays/rpg-next/actions/runs/52522679732) FULL SUCCESS。main `1dc46c13d00d9153d83a96b29de75ba4f199ebf9`。每轮 178 XML、866/866（Core 377、GDX 489），失败、错误和跳过均为零。保留 863 个既有测试标识，新增 3 项。F15 排序后 205 行一致，F21 九组输出一致。Unicode 通过，WGL/OpenGL 缺失导致桌面启动 BLOCKED_ENVIRONMENT，未进行玩家验收。

## 历史交接 · F22.03B / 04A

F22.03B / 04A 支线发奖边界、失败依赖及未完成目标重放。新增 GDX 3 项，已通过双轮 FULL，详见 §10。

## 历史交接 · F22.03A 已验收

F22.03A [PR #335](https://github.com/valuetodays/rpg-next/pull/335) 已合并，[PR CI #902](https://github.com/valuetodays/rpg-next/actions/runs/52502651372) 与独立 [Main CI #903](https://github.com/valuetodays/rpg-next/actions/runs/52503453245) FULL SUCCESS。main `9ec2617e8ac96152e902909c73f946cfa6020698`。每轮 178 XML、863/863（Core 377、GDX 486），失败、错误和跳过均为零。保留 860 个既有测试标识，新增 3 项。F15 排序后 205 行一致，F21 九组输出一致。Unicode 通过，WGL/OpenGL 缺失导致桌面启动 BLOCKED_ENVIRONMENT，未进行玩家验收。

详见 docs/design/f22-nonlinear-tasks.md §8。下一步核查写入失败时的资源和事件历史。

## 历史交接 · F22.03A

F22.03A 在恢复会话前校验分阶段任务的旗标与 ONCE 历史。新增 3 项 GDX 回归，两轮 FULL 已通过。

F22.02 [PR #334](https://github.com/valuetodays/rpg-next/pull/334) 已合并，[PR CI #900](https://github.com/valuetodays/rpg-next/actions/runs/52500755067) 与独立 [Main CI #901](https://github.com/valuetodays/rpg-next/actions/runs/52501608351) FULL SUCCESS。main `aff9ab6b345382b32e161827de08972d464315cc`。每轮 178 XML、860/860（Core 377、GDX 483），失败、错误和跳过均为零。保留 857 个既有测试标识，新增 3 项。F15 排序后 205 行一致，F21 九组输出一致。Unicode 通过，WGL/OpenGL 缺失导致桌面启动 BLOCKED_ENVIRONMENT，未进行玩家验收。

## 历史交接 · F22.02

F22.02 外置分阶段支线加载与写入校验。主线保留线性流程，支线可显式失败，互斥选择只可读旧档改选。实际 178 XML / 860 项，双轮 FULL 通过。见 docs/design/f22-nonlinear-tasks.md。

## 历史交接 · F22.00–01 原型已验收

F22.00–01 [PR #332](https://github.com/valuetodays/rpg-next/pull/332) 已合并，[PR CI #896](https://github.com/valuetodays/rpg-next/actions/runs/52492836957) 和独立 [Main CI #897](https://github.com/valuetodays/rpg-next/actions/runs/52493761014) FULL SUCCESS。main `3f61e7d3a86528d5a2c6b7b126735e472ac1c627`，两轮各 178 XML、857/857（Core 377、GDX 480），零失败、错误及跳过。保留 #893 全部 850 个标识，新增 7 项。F15 205 行排序后相同，F21 九组输出保持一致。plan、五阶段、audit、build 和生产 GDX JAR 隔离检查通过，errors=[]。Unicode 自检通过，桌面启动因缺少 WGL/OpenGL 而 BLOCKED_ENVIRONMENT，未进行玩家验收。

非线性任务设计与测试原型见 docs/design/f22-nonlinear-tasks.md。未修改生产引擎、正式剧情、战斗数值、存档格式或延期项。失败范围、重接及互斥改选规则仍需产品确认。

## 历史交接 · F22.00–01

F22.00–01 非线性任务设计与隔离原型，见 docs/design/f22-nonlinear-tasks.md。新增 Core 7 项，预计 178 XML / 857 项，待双轮 FULL。仅测试源集，不改变正式任务、存档、指令或战斗规则。

## 历史交接 · F13 战败、恢复与逃跑已验收

F13 战败、恢复与逃跑 [PR #330](https://github.com/valuetodays/rpg-next/pull/330) 已合并，[PR CI #892](https://github.com/valuetodays/rpg-next/actions/runs/52489413155) 和独立 [Main CI #893](https://github.com/valuetodays/rpg-next/actions/runs/52490630025) FULL SUCCESS。main `e36e19dd04118765bd2d3e59c6c26ccd5b8451d7`，两轮各 177 XML、850/850（Core 370、GDX 480），零失败、错误及跳过。保留 #889 全部 846 个标识，新增 4 项。F15 205 行排序后相同，F21 九组输出与基线一致。plan、五阶段、audit、build 和生产 JAR 隔离检查通过，errors=[]。Unicode 自检通过，桌面启动因缺少 WGL/OpenGL 而 BLOCKED_ENVIRONMENT。未进行玩家验收。

storyReplay 新增 retrySave、defeat、retryLoad 和 escape。见 docs/design/post-f21-engine-review.md。仅测试工具和文档，未修改生产逻辑、v22、综合试玩版、战斗数值、存档格式或延期项。

## 历史交接 · F13 战败与逃跑

F13 战败、读档重试和逃跑重放，新增 GDX 四项，预计 177 XML / 850，待独立双轮 FULL。只改测试和文档。

## 历史交接 · F13 战斗资源差额已验收

F13 战斗差额 [PR #328](https://github.com/valuetodays/rpg-next/pull/328) 已合并，[PR CI #888](https://github.com/valuetodays/rpg-next/actions/runs/52480060479) 和独立 [Main CI #889](https://github.com/valuetodays/rpg-next/actions/runs/52481100786) FULL SUCCESS。main `e6c9e9444f6b48e4d4b36924bc8cbf69c4fadab1`，两轮各 177 XML、846/846（Core 370、GDX 476），零失败、错误及跳过。保留 #884 全部 842 项，新增 4 项。F15 205 行排序后相同，F21 九组输出与基线一致。plan、五阶段、audit、build 和生产 JAR 隔离检查通过，errors=[]。Unicode 自检通过，桌面启动因缺少 WGL/OpenGL 而 BLOCKED_ENVIRONMENT。未进行玩家验收。

storyReplay 的 battleDelta 核对胜利重放中的战斗、结算及紧接剧情的净变化，详见 docs/design/post-f21-engine-review.md。未修改生产代码、v22、综合试玩版、数值、存档格式及延期项。

## 历史交接 · F13 战斗资源差额

F13 剧情重放新增 battleDelta，区分战斗、胜利结算和紧随其后的剧情净变化。新增 GDX 四项，预计 177 XML / 846，待双轮 FULL。仅改测试和文档。

## 历史交接 · F13 角色重放断言已验收

F13 角色重放断言 [PR #326](https://github.com/valuetodays/rpg-next/pull/326) 已合并，[PR CI #883](https://github.com/valuetodays/rpg-next/actions/runs/52471560108) 和独立 [Main CI #884](https://github.com/valuetodays/rpg-next/actions/runs/52472709773) FULL SUCCESS。main `e345c52622bdc716d4ec29692ea2a0c000d0e246`，每轮 177 XML，842/842（Core 370、GDX 472），零失败、错误及跳过。保留 #880 全部 838 个测试标识，新增 4 项。F15 205 行排序后相同，F21 九组输出与基线一致。plan、五阶段、audit、build 和生产 JAR 隔离检查通过，errors=[]。Unicode 自检通过，桌面启动因 WGL/OpenGL 缺失而 BLOCKED_ENVIRONMENT，未进行玩家验收。

storyReplay 新增 vitals、knows、poisoned，只读取已取得角色。详见 docs/design/post-f21-engine-review.md。非线性任务、多阶段战斗和复合武学仍为未排期候选。正式内容、存档格式、战斗参数、图片和延期项不变。

## 历史交接 · F13 角色重放断言

F13 剧情重放补充角色等级、HP、MP、武学及中毒只读断言。新增 GDX 四项，预计 177 XML / 842 项，待两轮 FULL。见 docs/design/post-f21-engine-review.md。仅测试工具，不改产品或存档。

## 历史交接 · F21.09 已验收

F21.09 [PR #324](https://github.com/valuetodays/rpg-next/pull/324) 已合并，[PR CI #879](https://github.com/valuetodays/rpg-next/actions/runs/52466318444) 和独立 [Main CI #880](https://github.com/valuetodays/rpg-next/actions/runs/52467173923) FULL SUCCESS。main `0bd1e077f697a5e183c9890409f6ac664ecbef3f`，每轮 177 XML、838/838（Core 370、GDX 468），零失败、错误及跳过。#876 的全部测试标识、F15 205 行统计及 F21 九组实验输出保持一致。plan、五阶段、audit、build 和生产 JAR 隔离检查通过，errors=[]。Unicode 自检通过，桌面启动因 WGL/OpenGL 缺失而 BLOCKED_ENVIRONMENT，未进行玩家验收。

F21.01–09 研究工程验收完成，综合评估与独立回归工具见 F21 §26–27。保留 M0。仅有两种真实路线遭遇，合成结果不作为正式平衡目标。未改战斗数值、AI、正式内容 v22、综合试玩版、图片、CI 或 Ruleset。正式调整需另行产品决策。

## 历史交接 · F21.09

F21.09 综合评估与自动化回归基线见 §26。新增独立 Python 核验工具及 6 项自测。Java 仍为 838 项，待两轮 FULL 验证。保留 M0，不改正式公式、内容或 CI。

## 历史交接 · F21.08 已验收

F21.08 [PR #322](https://github.com/valuetodays/rpg-next/pull/322) 已合并，[PR CI #875](https://github.com/valuetodays/rpg-next/actions/runs/52457809302) 和独立 [Main CI #876](https://github.com/valuetodays/rpg-next/actions/runs/52458660469) FULL SUCCESS。main `2614d13ffbf0ab7d4342ad2bd61a9a4ace48a176`，每轮 177 XML、838/838（Core 370、GDX 468），零失败、错误及跳过。原 837 个标识全部保留，F15 205 行排序后相同，八份既有 F21 输出不变。plan、五阶段、audit、build 和生产 JAR 隔离检查通过，errors=[]。Unicode 自检通过，桌面启动因 WGL/OpenGL 缺失而 BLOCKED_ENVIRONMENT，未进行玩家验收。

F21 §25 归档 1280 条合成序列，共 6060 场。双人队无休整时在末战前耗尽金疮药。暂不改变 M0、正式数值、AI、剧情、v22 或综合试玩版。正式调整需另行决策。

## 历史交接 · F21.08

F21.08 连续遭遇和资源消耗。新增一项 GDX 测试，预计 177 XML、838 项，待精确 PR 和独立 Main FULL。仅隔离研究，正式 M0、v22 和综合试玩版不变。

## 历史交接 · F21.07 已验收

F21.07 [PR #320](https://github.com/valuetodays/rpg-next/pull/320) 已合并，[PR CI #871](https://github.com/valuetodays/rpg-next/actions/runs/52454530485) 和独立 [Main CI #872](https://github.com/valuetodays/rpg-next/actions/runs/52455357303) FULL SUCCESS。main `c441e0f9be869dd81f81e4e0b127459b62956015`，每轮 176 XML、837/837（Core 370、GDX 467），零失败、错误及跳过。原 836 个标识全部保留，F15 205 行排序后相同，七份既有 F21 实验输出不变。plan、五阶段、audit、build 和生产 JAR 隔离检查通过，errors=[]。Unicode 自检通过，桌面启动因 WGL/OpenGL 缺失而 BLOCKED_ENVIRONMENT，未进行玩家验收。

F21 §23 已归档多敌人、集火与先手实验。固定总 HP 不能保证相同难度。保留 M0、正式参数与 AI、v22 和综合试玩版。正式调整需另行决策。

## 历史交接 · F21.07

F21.07 多敌人、集火与先手对照。新增 1 项 GDX 测试，预计 176 XML、837 项，等待精确 PR 和独立 Main FULL。仅隔离研究，沿用 M0、v22 与 F15 策略。

## 历史交接 · F21.06 已验收

F21.06 [PR #318](https://github.com/valuetodays/rpg-next/pull/318) 已合并，[PR CI #867](https://github.com/valuetodays/rpg-next/actions/runs/52451652874) 和独立 [Main CI #868](https://github.com/valuetodays/rpg-next/actions/runs/52452439103) FULL SUCCESS。main `fb69f0af3b89ff8217a0b6e59b65b3a6dce029f5`，每轮 175 XML、836/836（Core 370、GDX 466），零失败、错误及跳过。保留原 835 个测试标识，F15 205 行排序后相同，六份既有 F21 实验输出不变。plan、五阶段、audit、build 和生产 JAR 隔离检查通过，errors=[]。Unicode 自检通过，桌面启动因 WGL/OpenGL 缺失而 BLOCKED_ENVIRONMENT，未进行玩家验收。

F21 §21 已归档 8640 组隔离对照。双人组治疗改善胜负，三人组主要减少倒地。正式 M0、v22、综合试玩版及战斗数值不变，正式调整需另行决策。

## 历史交接 · F21.06

F21.06 合成队伍对照。新增 1 项 GDX 测试，预计 175 XML、836 项，等待精确 PR 和独立 Main FULL。沿用 v22、M0 与 F15 合法指令，不改变正式剧情、战斗数值或试玩版。

## 历史交接 · F21.05B 已验收

F21.05B [PR #316](https://github.com/valuetodays/rpg-next/pull/316) 已合并，[PR CI #863](https://github.com/valuetodays/rpg-next/actions/runs/52448104801) 和独立 [Main CI #864](https://github.com/valuetodays/rpg-next/actions/runs/52448966765) FULL SUCCESS。main `a989fb7d23227530a0081e9d4371a81cf1eb5c38`，每轮 174 XML、835/835（Core 370、GDX 465），零失败、错误及跳过。保留 #862 全部 834 个测试标识，F15 205 行排序后相同，既有 F21 实验输出不变。plan、五阶段、audit、build 和生产 JAR 隔离检查通过，errors=[]。Unicode 自检通过，桌面启动因 WGL/OpenGL 不可用而 BLOCKED_ENVIRONMENT，未进行玩家验收。

F21.05B 仅为合成单挑研究，见 F21 §19。五档攻击和 HP 1–200 中，同一组敌方参数最多让 13/24 组配置在第 7–10 回合取胜。保留正式 M0、数值、v22 和综合试玩版，任何正式调整需另行决策。

## 历史交接 · F21.05B

F21.05 [PR #315](https://github.com/valuetodays/rpg-next/pull/315) 已合并，[PR CI #861](https://github.com/valuetodays/rpg-next/actions/runs/52446055975) 和独立 [Main CI #862](https://github.com/valuetodays/rpg-next/actions/runs/52446980421) FULL SUCCESS。main 460b848901251c097f2301eb327c073af5339561，两轮各 173 XML / 834/834（Core 370、GDX 464），零失败、错误及跳过，原测试标识全部保留，F15 205 行排序后相同，F21 旧实验统计输出不变。plan、五阶段、audit、build 和生产 GDX JAR 隔离检查通过，errors=[]。桌面 WGL/OpenGL BLOCKED_ENVIRONMENT，Unicode self-check PASS，未进行玩家验收。

F21.05B 合成单挑攻击力对照新增一项 GDX 测试，预计 174 XML / 835，待两轮 FULL。仅研究，不改正式内容与数值。

## 历史交接 · F21.05

F21.05 战斗节奏候选。正式 M0 下扫描 120 个组合、24000 次合成单挑，复用真实成长、装备和合法命令，单独导出真实路线统计。新增 2 项 GDX，预计 173 XML / 834，待精确 PR 与独立 Main FULL。目标区间均为研究假设，未修改正式公式、数值、剧情、图片或延期项。

## 历史交接 · F21.04B 工程验收

F21.04B [PR #313](https://github.com/valuetodays/rpg-next/pull/313) 已合并，[PR CI #857](https://github.com/valuetodays/rpg-next/actions/runs/52440907439) 和独立 [Main CI #858](https://github.com/valuetodays/rpg-next/actions/runs/52441754061) FULL SUCCESS。main `783b8b9c40c9df747976768fd22d9c3a9203dd5d`，两轮各 172 XML / 832/832（Core 370、GDX 462），零失败、错误及跳过，原测试标识全部保留，F15 205 行排序后相同，F21.01、F21.03 XML 统计输出不变。plan、五阶段、audit、build 和生产 GDX JAR 隔离检查通过，errors=[]。桌面 WGL/OpenGL BLOCKED_ENVIRONMENT，Unicode self-check PASS，未进行玩家验收。

F21.04 和补充实验已完成。189 场未决延长后 84 胜、105 负，全部前缀一致。合成单挑结果见 F21 §15。保留 M0，未修改正式数值、剧情、美术及其他延期项。更换公式仍需单独产品决策。

## 历史交接 · F21.04B

F21.04 [PR #312](https://github.com/valuetodays/rpg-next/pull/312) 已合并，[PR CI #855](https://github.com/valuetodays/rpg-next/actions/runs/52439299642) 和独立 [Main CI #856](https://github.com/valuetodays/rpg-next/actions/runs/52439906007) FULL SUCCESS。main `f339ca69ce378b212ff6cfb6496335beb9493384`，两轮各 171 XML / 831/831（Core 370、GDX 461），零失败、错误及跳过，原测试标识全部保留，F15 205 行排序后相同，F21.01、F21.03 XML 统计输出不变。plan、五阶段、audit、build 和生产 GDX JAR 隔离检查通过，errors=[]。桌面 WGL/OpenGL BLOCKED_ENVIRONMENT，Unicode self-check PASS，未进行玩家验收。

F21.04B 候选。原 32 回合下 M0 有 189/960 场未决，保留全部原样本并在相同输入下重跑这 189 场至最多 128 回合，核对前 32 回合完整命令及结果，另验完整隔离 M0。新增一项 GDX，预计 172 XML / 832，待精确 PR 和独立 Main FULL。正式 M0、数值、剧情、图片及延期项均不变。

## 历史交接 · F21.04

F21.04 候选。对主角三级成长、四种装备、四档 MP 和两档敌攻、五档敌防执行隔离单挑，960 组 M0 报告全等后比较六个模型/参数。新增 2 项 GDX，预计 171 XML / 831，待精确 PR 与独立 Main FULL。合成压力实验单独计数，维持正式 M0、数值、剧情、图片及延期项不变。

## 历史交接 · F21.01–03 工程验收

F21.03 [PR #310](https://github.com/valuetodays/rpg-next/pull/310) 已合并，[PR CI #850](https://github.com/valuetodays/rpg-next/actions/runs/52432036782) 和独立 [Main CI #851](https://github.com/valuetodays/rpg-next/actions/runs/52432874947) FULL SUCCESS。main `696211cf540c4682beb5b472a2eb50e49626885c`，两轮各 170 XML / 829/829（Core 370、GDX 459），零失败、错误及跳过，原测试标识全部保留，F15 205 行排序后相同。plan、五阶段、audit、build 成功，errors=[]。桌面 WGL/OpenGL BLOCKED_ENVIRONMENT，Unicode self-check PASS，未进行玩家验收。

F21.01–03 本轮研究工程完成。仅两种真实遭遇，12 个路线场景对应 5 组不同输入。480 对 M0 完整报告相等，2880 行结果两轮一致。保留现行 M0 和全部正式数值。未进行玩家验收，不自动调整公式或开启新的产品功能。详见 F21 §11。

## 历史交接 · F21.03

F21.02 [PR #309](https://github.com/valuetodays/rpg-next/pull/309) 已合并，[PR CI #848](https://github.com/valuetodays/rpg-next/actions/runs/52430233619) 和独立 [Main CI #849](https://github.com/valuetodays/rpg-next/actions/runs/52431026229) FULL SUCCESS。main `5410eb9828ab09a86567e50ff801347a2a739889`，两轮各 170 XML / 828/828（Core 370、GDX 458），零失败、错误及跳过，原测试标识全部保留，F15 205 行排序后相同。plan、五阶段、audit、build 成功，errors=[]。桌面 WGL/OpenGL BLOCKED_ENVIRONMENT，Unicode self-check PASS，未进行玩家验收。

F21.03 候选：按战前输入去重，补充伤害武学 MP 与实扣统计、CSV/JSON 导出、直接伤害曲线数据及生产 GDX JAR 隔离检查。预计 170 XML / 829，待精确 PR 和独立 Main FULL、制品复算。保持正式公式、内容和所有延期项不变。

## 历史交接 · F21.02

F21.02 候选。测试侧复用 F15 真实路线快照、命令选择与策略，仅在临时类加载器替换直接伤害。480 个 M0 完整报告全部相等后才进入五个候选；预计 170 XML / 828，待精确 PR 与独立 Main FULL 核验，正式公式、数值、剧情与资源不变。

## 历史交接 · F21.01 工程验收

F21.01 [PR #307](https://github.com/valuetodays/rpg-next/pull/307) 已合并，精确 [PR CI #844](https://github.com/valuetodays/rpg-next/actions/runs/52426835137) 与独立 [Main CI #845](https://github.com/valuetodays/rpg-next/actions/runs/52427704183) 均 FULL SUCCESS，main `35a0754d7d1ba7dfd3d07f0d1bfd08f0fb28790b`。两轮各 169 XML、827/827（Core 370、GDX 457），零失败、错误、跳过，原 824 个测试标识全部保留，新增 3 项。PR/Main 标识一致，F15 共 205 条输出排序后与基线一致。plan、Windows 五阶段、scope audit、build 成功，errors=[]。两种路径的桌面验证均受 WGL/OpenGL 限制 BLOCKED_ENVIRONMENT，Unicode self-check PASS，未执行玩家验收。

F20 全部工程验收完成。F21.01 合成单次命中实验完成，M0 实扣与真实引擎 640/640 一致，六组共 3840 行，未调整正式公式、数值、剧情、图片或存档。下一阶段 F21.02 先设计隔离及 M0 trace 全等检查，尚未进行整场候选战斗或实际玩家验收。

## 历史交接 · F20.04 工程验收 / F21.01 候选

F20.04 [PR #306](https://github.com/valuetodays/rpg-next/pull/306) 已合并，精确 [PR CI #842](https://github.com/valuetodays/rpg-next/actions/runs/52424929699) 与独立 [Main CI #843](https://github.com/valuetodays/rpg-next/actions/runs/52425854237) 均 FULL SUCCESS，main `d58b665c5a1c3de8c8d33d40ed29ef5e9cfadde8`。两轮各 168 XML、824/824（Core 370、GDX 454），零失败、错误、跳过，原 821 个测试标识全部保留，新增 3 项。PR/Main 标识一致，F15 共 205 条输出排序后与基线一致。plan、Windows 五阶段、scope audit、build 成功，errors=[]。两种路径的桌面验证均受 WGL/OpenGL 限制 BLOCKED_ENVIRONMENT，Unicode self-check PASS，未执行玩家验收。

F19 及 F20 已通过自动化工程验收。F21.01 启动，纯测试侧 DamageResearchTest 对照正式引擎 640 组合成单次命中，记录六种模型/参数的 3840 行 CSV。新增 3 项 GDX 测试，预计 169 XML / 827，待精确 PR 和独立 Main FULL。F21.02 真实路线配对及 F21.03 报告尚未实施。正式公式、内容 v22、综合试玩版、数值、图片及延期项不变。

## 历史交接 · F20.03 工程验收 / F20.04 候选

F20.03 [PR #305](https://github.com/valuetodays/rpg-next/pull/305) 已合并，精确 [PR CI #840](https://github.com/valuetodays/rpg-next/actions/runs/52423095297) 与独立 [Main CI #841](https://github.com/valuetodays/rpg-next/actions/runs/52424011893) 均 FULL SUCCESS，main `2f27c61e998855efc519260ae481e6c7f3bf0a94`。两轮各 167 XML、821/821（Core 370、GDX 451），零失败、错误、跳过，原 817 个测试标识全部保留，新增 4 项。PR/Main 标识一致，F15 共 205 条输出排序后与基线一致。plan、Windows 五阶段、scope audit、build 成功，errors=[]。两种路径的桌面验证均受 WGL/OpenGL 限制 BLOCKED_ENVIRONMENT，Unicode self-check PASS，未执行玩家验收。

F20.04 候选：隔离章节加载真实输入、绕行、确认取消、ONCE 重试、整组 NPC 预留稳定后拒绝关闭、移出重试、站在开放格实际磁盘存读、非法关闭存档拒绝且原会话不变、换图及新局。回放分离跨图持久状态与单次加载动作历史。结合既有 Core 预留、路线、闭门邻格交互及世界 NPC 回归，新增 3 项 GDX 测试，预计 168 XML / 824，待精确 PR 和独立 Main FULL。工程验收后才启动 F21，正式内容、图片、数值、人工试玩及既定延期项不变。

## 历史交接 · F20.02B2b 工程验收 / F20.03 候选

F20.02B2b [PR #304](https://github.com/valuetodays/rpg-next/pull/304) 已合并，精确 [PR CI #838](https://github.com/valuetodays/rpg-next/actions/runs/52421380032) 与独立 [Main CI #839](https://github.com/valuetodays/rpg-next/actions/runs/52422109228) 均 FULL SUCCESS，main `4d709196422eb9f50be5ec1fad584daf1b02f5c5`。两轮各 166 XML、817/817（Core 370、GDX 447），零失败、错误、跳过，原 812 个测试标识全部保留，新增 5 项。PR/Main 标识一致，F15 共 205 条输出排序后与基线一致。plan、Windows 五阶段、scope audit、build 成功，errors=[]。两种路径的桌面验证均受 WGL/OpenGL 限制 BLOCKED_ENVIRONMENT，Unicode self-check PASS，未执行玩家验收。

F20.03 候选：按本地图组和 blockedWhen 解析动作可能写入值，关联依赖及浏览器，审查缺少开启动作的初始关闭组，区分静态潜在通路与实时 scan。V 面板读取状态及最近实际动作，回放新增 obstacle 和 obstacleResult 只读断言，自动寻路使用有效通行。新增 4 项 GDX 隔离测试，预计 167 XML / 821，待精确 PR 和独立 Main FULL。F20.04 综合回归验收后才可启动 F21。正式内容、数值、图片及延期项保持不变。

## 历史交接 · F20.02B2a 工程完成 / F20.02B2b 候选

F20.02B2a [PR #303](https://github.com/valuetodays/rpg-next/pull/303) 已合并。[PR CI #835](https://github.com/valuetodays/rpg-next/actions/runs/52329353368) 与独立 [Main CI #836](https://github.com/valuetodays/rpg-next/actions/runs/52336114832) 均 FULL SUCCESS，main `d1a927634f81e6d638df4177b4002373cfb87eaf`。两轮各 165 XML、812/812（Core 61 XML / 365，GDX 104 XML / 447），零失败、错误及跳过。对照 #833 保留全部 805 个测试标识，新增 7 个 Core，两轮标识相同，三轮 F15 205 条输出按行排序完全一致。plan、Windows 五阶段、audit、build 成功，errors=[]。空格及中文路径桌面均因 WGL/OpenGL 缺失 BLOCKED_ENVIRONMENT，Unicode self-check PASS，未执行玩家验收。 [验收记录](https://github.com/valuetodays/rpg-next/pull/303#issuecomment-8169679709)。

F20.02B2b 候选：基础内容和章节地图共用障碍组解析及 SET_OBSTACLE，保留声明顺序与严格布尔值，目录提供只读旗标引用，复用既有全局写入隔离及保护格校验，补充独立章节入口保护。新增 5 项 Core 隔离测试，预计 166 XML / 817（370 + 447），待精确 PR 与独立 Main FULL、标识和 F15 比对。正式 v22、综合试玩版、图片、数值及延期项不变。下一阶段 F20.03 工具与手册，F20.04 综合回归后才启动 F21。

## 历史交接 · F20.02B1 工程完成 / F20.02B2a 专用动作候选

F20.02B1 [PR #302](https://github.com/valuetodays/rpg-next/pull/302) 已合并，精确 [PR CI #832](https://github.com/valuetodays/rpg-next/actions/runs/52323572433) 与独立 [Main CI #833](https://github.com/valuetodays/rpg-next/actions/runs/52327002319) FULL SUCCESS；实际 main `f857f9a8fd97e663fc0b2f24912c24a0d97b7d29`，两轮实际 165 XML / 805/805（Core 61 XML/358、GDX 104 XML/447），零失败、错误、跳过；保留旧 800 个 test IDs，新五项，PR/Main 805 IDs 与 F15 205 条输出完全一致，scope audit errors=[]。[PR 实证](https://github.com/valuetodays/rpg-next/pull/302#issuecomment-8155318247) / [Main 实证](https://github.com/valuetodays/rpg-next/pull/302#issuecomment-8155494234)。桌面 WGL/OpenGL BLOCKED_ENVIRONMENT，Unicode self-check PASS，非玩家验收。 F20.02B2a 候选：内部 Java SetObstacle 专用终止动作、当前地图/PLAYER/ALL 独占校验、实际占用与预留保护、off-grid NPC ledger 检查、显式开关及幂等、失败和取消不消耗 ONCE、终止动作 trace、旗标角色隔离（任务/物品/迁移、会话成员与结局）。仍不开放外置配置，普通旗标写入门禁不变。新增七项 Core 隔离回归，预计 165 XML / 812（Core365、GDX447），未本地运行；待精确 PR 和独立 Main FULL 实测。F20.02B2b 扩展严格外置解析、完整内容引用和跨图路线保护；F20.03 工具、F20.04 综合后才启动 F21 实验。正式 v22、数值、图片、剧情、人工集中试玩及既定延期项不变。 [详细设计](design/f20-dynamic-obstacles.md) §15–16。

## 历史交接 · F20.02A 工程完成 / F20.02B1 运行时投影候选

F20.02A [PR #301](https://github.com/valuetodays/rpg-next/pull/301) 已合并，精确 [PR CI #830](https://github.com/valuetodays/rpg-next/actions/runs/52309546600) 与独立 [Main CI #831](https://github.com/valuetodays/rpg-next/actions/runs/52319667596) FULL SUCCESS，实际 main `fa28c86a0568c97b945b0410d7bab9283d0bb8fc`。两轮实际 165 XML / 800/800（Core 61 XML/353、GDX 104 XML/447），零失败、错误、跳过；全部 test IDs 及 F15 205 条输出一致，scope audit errors=[]。[独立实证](https://github.com/valuetodays/rpg-next/pull/301#issuecomment-8154645939)。桌面 WGL/OpenGL BLOCKED_ENVIRONMENT，Unicode self-check PASS，非玩家验收。 F20.02B1 候选：内部构造的障碍地图接通 GameProgress 有效碰撞、脚本 WalkTo、队员入场、NPC 日程、交互站位、跨图与同版本 runtime snapshot（含 off-map NPC、静态重定位入档校验）。不开放外置解析或专用旗标动作，普通旗标写入限制保持。原 A 临时 fail-closed 测试 ID 保留，契约改为运行时实际阻挡及非法落点拒绝；增加五项 Core 隔离回归，预计 165 XML / 805（Core358、GDX447），未本地运行，待精确 PR 与独立 Main FULL 实测。F20.02B2 补齐 SET_OBSTACLE、角色/旗标冲突校验、外置配置及原子关闭后方可开放作者功能；F20.03 工具、F20.04 综合回归后才启动 F21 实验。正式 v22、数值、图片、剧情、人工集中试玩和既定延期项不变。 [详细设计](design/f20-dynamic-obstacles.md) §13–14.

## 历史交接 · F20.01 工程完成 / F20.02A 元数据校验候选

F20.01 [PR #300](https://github.com/valuetodays/rpg-next/pull/300) 已合并，精确 [PR CI #828](https://github.com/valuetodays/rpg-next/actions/runs/52288349854) 与独立 [Main CI #829](https://github.com/valuetodays/rpg-next/actions/runs/52289557650) FULL SUCCESS，实际 main `4f3229e5de9299c236ec654668e9e213880168b9`。两轮实际 164 XML / 792/792（Core 60 XML/345、GDX 104 XML/447），零失败、错误、跳过；保留 785 个旧 test IDs、新增 7，PR/Main IDs 与 205 条 F15 输出完全一致，scope audit errors=[]。[PR 实证](https://github.com/valuetodays/rpg-next/pull/300#issuecomment-8149371874) / [Main 实证](https://github.com/valuetodays/rpg-next/pull/300#issuecomment-8152438219)。桌面 WGL/OpenGL BLOCKED_ENVIRONMENT，Unicode self-check PASS，非玩家验收。 F20.02A 候选：EventMap 不可变障碍组元数据与既有构造、EventCatalog 全局专用旗标（禁止普通/嵌套/资源事务写入、整数变量和 NPC presence 冲突）、默认/NPC/显式临时出生格、地图跨图落点、定向门入口及世界 NPC 跨图双端保护。普通交互区域、普通条件与巡逻 waypoint 仍允许。为避免未接通的动态状态被忽略，本批 RuntimeCoordinator 对非空障碍目录 fail closed；不解析外置障碍和 SET_OBSTACLE。8 项 Core 隔离回归，预计 165 XML / 800（Core353、GDX447），未本地编译运行（当前环境无 JDK 编译器），以两轮 FULL 实际 XML 为准。F20.02B 接通有效碰撞/全部运行时路线、存档和专用旗标事务后方可开放外置配置；F20.03 工具、F20.04 综合后才启动 F21 实验。正式 v22、战斗数值、图片、剧情、人工集中试玩及既定延期项不变。 [设计](design/f20-dynamic-obstacles.md)。

## 历史交接 · F20.00 设计完成 / F20.01 核心候选

F20.00 [PR #299](https://github.com/valuetodays/rpg-next/pull/299) 已合并，精确 [PR CI #826](https://github.com/valuetodays/rpg-next/actions/runs/52286812136) 与独立 [Main CI #827](https://github.com/valuetodays/rpg-next/actions/runs/52286997137) DOCS SUCCESS，实际 main `9eb51c71fa31e3cb7e0ce1cf22cc36433d15fffd`，plan/audit 无错误、仅四 Markdown、Windows 按 DOCS 跳过。[实际验收](https://github.com/valuetodays/rpg-next/pull/299#issuecomment-8148998727)。最近 FULL Main #825 仍为 163 XML / 785/785（Core338、GDX447）。 F20.01 候选：不可变 DynamicObstacles 地图目录和旗标投影，GridMovement 有效地形、动态阻挡结果与初始/新增演员校验、纯 prepareObstacleChange 整组占用/预留预检，返回 PREPARED/UNCHANGED/OCCUPIED/RESERVED；PREPARED 才授权同线程立即提交旗标，不保存另一份状态。旧构造和静态碰撞不变，本批无外置配置或实际会话接入。新增 7 项 Core 测试，本地 Java25 定向编译及 JUnit 11/11（含原 GridMovementTest 4 项），非全量；预计 164 XML / 792（Core345、GDX447），待精确 PR / 独立 Main FULL 实测及 F15 输出比较。F20.02 接入内容与完整安全路线，F21 等 F20.04 验收；正式 v22、战斗数值、图片、剧情、人工集中试玩及既定延期项不变。 [设计](design/f20-dynamic-obstacles.md)。

## 历史交接 · F19 工程完成 / F20.00 详细设计候选

F19.01–04 已完成工程验收。[PR #298](https://github.com/valuetodays/rpg-next/pull/298) 已合并；精确 [PR CI #824](https://github.com/valuetodays/rpg-next/actions/runs/52284263117) 与独立 [Main CI #825](https://github.com/valuetodays/rpg-next/actions/runs/52285303401) FULL SUCCESS，实际 main `cefa8d051f5f8defa540c22e980f96a4260b6486`。两轮实际 163 XML、785/785（Core 59 XML / 338，GDX 104 XML / 447），零失败、错误、跳过；原 780 项全部保留，PR/Main 全部 785 test IDs 及 F15 205 条输出一致，scope audit errors=[]。[PR 实证](https://github.com/valuetodays/rpg-next/pull/298#issuecomment-8148715352) / [Main 实证](https://github.com/valuetodays/rpg-next/pull/298#issuecomment-8148886727)。实际桌面 BLOCKED_ENVIRONMENT（WGL/OpenGL），Unicode self-check PASS；不等同玩家验收。 F20.00 [详细设计](design/f20-dynamic-obstacles.md) 候选仅文档，待精确 PR 与独立 Main DOCS SUCCESS；再按 F20.01 纯动态碰撞、F20.02 外置配置与安全运行时、F20.03 作者工具、F20.04 综合回归实施。F21 实验待 F20 完整工程验收。正式 v22、战斗数值、图片、剧情、人工集中试玩及既定延期项不变。

## 历史交接 · F19.03 工程完成 / F19.04 综合回归候选

F19.03 已完成工程验收：[PR #297](https://github.com/valuetodays/rpg-next/pull/297)，精确 [PR CI #822](https://github.com/valuetodays/rpg-next/actions/runs/52279481720) 与独立 [Main CI #823](https://github.com/valuetodays/rpg-next/actions/runs/52283160103) FULL SUCCESS，实际 main `b7d6b1b4c87c4b5c8ff326f8094e6540c839857f`。两轮各 162 XML、780/780（Core335、GDX445），零失败、错误、跳过；原 778 项全部保留，F15 205 条输出一致，scope audit errors=[]。[实际验收](https://github.com/valuetodays/rpg-next/pull/297#issuecomment-8148522583)。 F19.04 候选仅新增/扩展隔离自动化测试，三项 Core 回归（第四队员超限守卫、多个技能后项失败、含装备拥有量 99 的奖励拒绝），两项 GDX 回归（外置普通秘籍/武学/任务的多资源奖励、费用不足后真实重试、确认取消、只执行一次、条件选项、真实战斗、同版本磁盘存读档、新游戏清理；StoryReplay 验证选项及成功/失败结果）。预计 163 XML / 785（Core338、GDX447），待两轮 FULL。F19.01–03 既有所有回归保留，正式 v22、数值、图片、剧情、存档格式、人工集中试玩与既定延期项不变。F20 在 F19 完整工程验收后，F21 在 F20 后。

## 历史交接 · F19.02 工程完成 / F19.03 剧情工具候选

F19.02 已完成工程验收：[PR #296](https://github.com/valuetodays/rpg-next/pull/296)，精确 [PR CI #819](https://github.com/valuetodays/rpg-next/actions/runs/52274203947) 与独立 [Main CI #820](https://github.com/valuetodays/rpg-next/actions/runs/52277015310) FULL SUCCESS，实际 main `ee093bde4928508eb2871d58e2a543161be98347`。两轮 162 XML、778/778（Core335、GDX443），零失败、错误、跳过；原 772 项全部保留，F15 205 条输出相同，scope audit errors=[]。[验收记录](https://github.com/valuetodays/rpg-next/pull/296#issuecomment-8147622514)。 F19.03 候选：开发工具识别组合事务的子操作路径（非独立执行步）、旗标生产与习武／银两／物品可能来源；内容审查识别事务奖励、缺少物品费用来源，可能资源依赖不计入循环；剧情浏览器展示子操作、守卫和更新；即时诊断仅展示当前事实和当前 map load 最新终止 trace；StoryReplay 增加 transaction event SUCCESS|FAILED 断言，复用现有资源与技能断言。新增两项隔离回归，预计 162 XML / 780（Core335、GDX445），待精确 PR 与独立 Main FULL；F19.04 仍执行综合回归。正式 v22、战斗数值、图片、人工试玩、既定延期项不变。

## 历史交接 · F19.01 工程完成 / F19.02 实际执行候选

F19.01 已通过 [PR #294](https://github.com/valuetodays/rpg-next/pull/294)（PR CI #814 / Main CI #815 FULL SUCCESS），实际 161 XML、772/772（Core329、GDX443），零失败、错误、跳过；F15 205 条输出一致，scope audit errors=[]。[实际验收](https://github.com/valuetodays/rpg-next/pull/294#issuecomment-8146336480)。F21 计划 PR #295 已通过 PR #816 / Main #817 DOCS SUCCESS，当前候选基线 `787ebd71f51a87070d9598239e9ef4535b5bf2c2`。[实际记录](https://github.com/valuetodays/rpg-next/pull/295#issuecomment-8146361180)。 F19.02 候选接入 RESOURCE_TRANSACTION、严格连续子操作解析、引用校验、真实 GameSession 同步提交、失败提示与原有 trace；六项隔离测试覆盖确认取消、成功只一次、费用不足、后续武学/守卫拒绝、溢出/容量、无效配置与终止边界。预计 162 XML / 778（Core335、GDX443），待精确 PR 与独立 Main FULL。工具扩展在 F19.03，综合回归在 F19.04；正式内容 v22、数值、图片、人工集中试玩及既定延期项不变。

## 历史交接 · F19 详细设计完成 / F19.01 纯准备器候选

F19.00 详细设计已通过 PR #812 / Main #813 DOCS SUCCESS，实际 main 4b3ea6c1d49f1317488a2049aa256e9ca4ca46be，scope audit errors=[]。[验收证据](https://github.com/valuetodays/rpg-next/pull/293#issuecomment-8145960281)。最近 FULL #811 762/762（Core319、GDX443）。F19.01 候选新增 ResourceTransactionSpec 与纯 ResourceTransactionPreparation，白名单/上限/重复/守卫层级、只读状态投影、结构化失败及十项回归，预计 772，待精确 PR 和独立 Main FULL。未接入实际事件执行；正式 v22、图片、剧情、数值及人工试玩延期不变。

## 历史交接 · F18 工程完成 / F19 详细设计候选

F18.01–04 工程验收完成：PR #292 / PR #810 / Main #811 FULL SUCCESS，实际 main 97924c42213be3042273e5a557ec7f5d84c001f6，两轮各 160 XML 762/762（Core319、GDX443），原 759 项全保留，F15 205 条输出一致，scope audit errors=[]。[实际验收证据](https://github.com/valuetodays/rpg-next/pull/292#issuecomment-8145890525)。F19 详细设计候选（§18）：首期银两、普通物品、独立习武和 guarded flags 一次提交；F19.01 纯准备器，02 外置指令和执行，03 工具，04 隔离综合回归。先验收设计 DOCS 门禁；不改变正式 v22、综合版 01、图片、数值、人工试玩和既定延期项。

## 历史交接 · F18.03B 工程完成 / F18.04 隔离综合回归候选

PR #291 / PR #808 / Main #809 FULL SUCCESS，实际 main 1b73da42db991ef965db3ecf2c480a3f9293330e，两轮各 159 XML 759/759（Core319、GDX440），原 756 项全保留，F15 205 条输出一致，审计无错误。[实际验收证据](https://github.com/valuetodays/rpg-next/pull/291#issuecomment-8145496827)。F18.04 候选新增三项外置隔离综合回归：真实游玩学习/战斗/成长/同版存读档，队员离队及重入，条件化选项和剧情工具；预计 762，待精确 PR 与独立 Main FULL。正式 v22、综合版 01、人工试玩、图片、数值及既定延期项不变。

## 历史交接 · F18.03A 工程完成 / F18.03B 武学条件候选

PR #290 / PR #806 / Main #807 FULL SUCCESS，实际 main abf02c8474e340debc8333f8129cb1e5256fef67，两轮各 159 XML 756/756（Core317、GDX439），原 753 项全保留，F15 205 条输出一致，审计无错误。[实际验收证据](https://github.com/valuetodays/rpg-next/pull/290#issuecomment-8145172308)。#805 编译失败仅修正测试括号；正式 v22、综合版 01、人工试玩、图片、数值及既定延期项不变。 F18.03B 候选增加 CHARACTER_HAS_SKILL（在队有效武学、缺上下文 UNKNOWN）、事件/选项参考校验、诊断/重放、可能来源依赖及手册，新增三项回归，待精确 PR 和独立 Main FULL。F18.04 再做隔离完整游玩链路及工具细项复查。

## 历史交接 · F18.02B 工程完成 / F18.03A 剧情学习动作候选

[F18–F20 计划及验收](design/f18-f20-engine-capabilities.md)：F18.02B 工程验收完成：PR #289 / PR #803 / Main #804 FULL SUCCESS，实际 main 9bfe9cc766b2112cd2d63447a933388a7b53bec1，两轮各 158 XML 753/753（Core314、GDX439），原 748 项全保留，F15 205 条输出一致，审计无错误。[实际验收证据](https://github.com/valuetodays/rpg-next/pull/289#issuecomment-8144754965)。#802 首轮失败记录保留，修正仅测试读档后输入释放。F18.03A 候选增加 LEARN_SKILL 终止资源动作、在队角色/武学引用验证、剧情事务及内容审查分类，新增三项测试，待两轮 FULL；F18.03B 后接武学持有条件及工具。正式 v22、综合版 01、人工测试、图片/美术、数值及既定延期项不变。

## 历史交接 · F18.02A 工程完成 / F18.02B 存档候选

[F18–F20 计划及验收](design/f18-f20-engine-capabilities.md)：F18.02A 工程验收完成：PR #288 / PR #800 / Main #801 FULL SUCCESS，实际 main aad0db8d891a66f58195661c49104c0004694db5，两轮各 157 XML 748/748（Core309、GDX439），原 745 项全保留、F15 205 条输出一致，审计无错误。[实际验收证据](https://github.com/valuetodays/rpg-next/pull/288#issuecomment-8144158744)。本轮 F18.02B 增加独立习得武学 ID 的同版本持久化，v6 仅用于有独立学习记录的角色存档；既有 v4/v5 契约保留，不新增跨版迁移，新增五项候选测试，待两轮 FULL。F18.03 再接剧情指令/条件及工具。正式 v22、综合版 01、图片、数值、人工集中试玩及延期项不变。

## 历史交接 · F18.01 工程完成 / F18.02A 武学目录候选

[F18–F20 计划及验收](design/f18-f20-engine-capabilities.md)：F18.01 工程验收完成：PR #287 / PR #798 / Main #799 FULL SUCCESS，实际 main ffa01a0dc3d622e2e350463c22d0112d353d52b6，两轮各 156 XML 745/745（Core 306、GDX 439），保留原 741 项、F15 205 条输出一致，审计无错误。[实际验收证据](https://github.com/valuetodays/rpg-next/pull/287#issuecomment-8143874745)。本轮 F18.02A 保留完整全局武学目录（包括未分配技能），新增三项测试候选，待两轮 FULL；02B 再接同版本存档。正式 v22、综合版 01、人工集中试玩、F17.B/图片及既定延期项不变。0.0.1 前不要求跨版本存档兼容。

## 历史交接 · F18.01 独立武学内核候选

[F18–F20 计划及 F18.01 内核候选](design/f18-f20-engine-capabilities.md)：计划 PR #286 / PR CI #796 / Main #797 DOCS SUCCESS。F18.01 CharacterState 独立武学列表、有效武学顺序/去重及不可变状态转换，新增四项测试，待 FULL PR/main；不接入外置脚本/存档/正式内容。F18.02 再做分类武学目录和同版本持久化。最近已通过 FULL #789 741/741，F17.B 与所有图片相关研发、人工集中试玩、正式内容和数值、全部延期项保持。

## 历史交接 · F18–F20 通用引擎能力补缺

[F18–F20 引擎补缺实施计划](design/f18-f20-engine-capabilities.md)：用户暂停 F17.B 及图片相关研发，授权按 F18 独立武学习得→F19 组合事务→F20 动态地图障碍顺序研发；F21–23 后续评估。先 DOCS 计划，再 F18.01 纯状态/02 内容与存档/03 脚本工具/04 隔离真实回归。F17.A PR #285 / CI #794 / Main #795 DOCS SUCCESS，最近 FULL #789 156 XML 741/741。正式 v22、综合版 01、人工集中试玩及延期项保持，不改正式剧情数值、图片、母稿、旧候选或反馈 Issue。0.0.1 前不要求跨版本存档兼容。

## 历史交接 · F17.A 候选锁定与来源对照

[F17.A 候选锁定与来源对照](design/f17-a-candidate-provenance.md)：F17 盘点 PR #284 / CI #792 / Main #793 DOCS SUCCESS。用户授权 F17.A；实际重读 10 个独立美术源包（454条目、366 PNG 解码），D 的 48/51 PNG 与独立导出字节一致，另 3 与 Git 两正式占位及 B4 白沿草夹具一致；45 首期复用候选、4 char_d 未登场保留、2 占位回退。本轮 DOCS 候选，不更改美术/代码/测试/正式内容，下一阶段 F17.B 先纸鸢支线 B1a–d 隔离制作。最近 FULL #789 741/741；人工集中试玩、正式迁移、全部延期项保持。跨版本存档政策不变。

## 历史交接 · F17 资源准备度审查与制作计划

[F17 资源准备度审查与制作顺序](design/f17-chapter-01-asset-readiness.md)：F17.00/01 真实静态盘点及 F17.02 计划形成，待本轮 DOCS PR/main。正式 v22 实际两张占位 PNG；历史 D/B3 真实 ZIP 已复核，D 71/71 内容、51/51 PNG 与当前摘要清单相符，B3 70/70 内容、50/50 PNG；未将候选当成正式成品或最新玩家验收。优先复用、补当前可达人物及纸鸢敌人、场景物件、视听，实施前须确认方向。本轮只改文档。F16.02 PR #283 / PR CI #790 / Main CI #791 DOCS SUCCESS；最近 FULL Main #789 156 XML、741/741（Core 302、GDX 439，零失败、错误及跳过）。人工集中试玩及全部延期项不变，26 个开放 Issue 不关闭。0.0.1 前不要求跨版本存档兼容。

## 历史交接 · F16.01 工程验收完成 / F16.02 集中验收清单

[F16 工程证据与集中验收入口](design/f16-chapter-01-product-readiness.md) §7–8：PR #282 / PR #788、Main #789 FULL SUCCESS，工程 main a1237ac0319b0f2f702e5cf38b9c77ae0587a864，两轮各 156 XML、741/741（Core 302、GDX 439），原 740 项和 F15 205 条统计均保留一致，审计无错误；desktop BLOCKED_ENVIRONMENT。F16.02 整理一次集中试玩、正式/综合/小屋入口、真实反馈边界，待 DOCS PR/main；F16.03 暂无新的通用引擎缺口证据。正式 v22、综合版 01、存档政策及全部延期项不变，人工集中试玩继续暂缓，26 个开放 Issue 不关闭。

## 历史交接 · F16.00 评估完成 / F16.01A 失败恢复候选

[F16 评估与证据](design/f16-chapter-01-product-readiness.md) §5–6：PR #281 / PR #786、Main #787 DOCS SUCCESS，工程基线 #783 FULL 740/740。新增 1 项真实仓房失败、标题同版本磁盘档恢复、重新胜利及原结局回归，待两轮 FULL；不改变生产代码、正式内容、存档政策及延期范围。集中试玩暂缓。

## 历史交接 · F16.00 第一章产品化准备度复查 / F16.01 待实施

[F16 评估及研发顺序](design/f16-chapter-01-product-readiness.md)：基线 22b6bf6f，Main #785 DOCS，工程 #783 FULL 740/740。核查 26 个开放 Issue，保留状态。F16.01 先复用并评估真实战斗失败后当前版本磁盘档恢复及重新胜利/结局路径，缺口才补测试，不新增产品机制；F16.02 集中验收清单收口，不要求立即实际试玩。正式 v22、综合版 01、F12.08 隔离、存档政策、全部延期项和母稿不变。F16.00 仅文档候选，待 DOCS PR/main。

## 历史交接 · F15.01–04 综合工程验收完成

[F15 最终工程证据](design/f15-battle-simulation-and-balance.md) §7.14–7.15：PR #279 / PR #782、Main #783 FULL 各 156 XML、740/740（Core 302、GDX 438），F14 719 个测试全部保留，F15 新增 21；205 条统计输出一致，范围审计无错误，桌面 BLOCKED_ENVIRONMENT。03C 八条真实路线冻结战前状态、960 样本、640 配对，单因素隔离候选仅临时包；正式攻击值仍为 8。04 综合回归采用最终 FULL 及跨阶段 Git 差异，归档仅文档，不新增测试或产品代码。正式 v22、综合版 01、存档政策及延期项、反馈 Issue 不变。人工集中试玩继续暂缓；不以模拟统计决定正式战斗数值，后续新阶段先评估现状。

## 历史交接 · F15.03B2 工程验收完成 / F15.03C 隔离数值候选

[F15 实施及工程证据](design/f15-battle-simulation-and-balance.md)。F15 §7.12–7.13：PR #278 / PR #780、Main #781 FULL 各 156 XML、738/738（Core 302、GDX 436），旧 736 项全部保留，PR/main 标识及 168 条 F15 统计输出一致，范围审计无错误。03C 两个独立临时包单因素攻击值候选、八条真实路线固定战前状态与双策略同 seed 配对，2 项新增回归待两轮 FULL；不修改正式 v22、综合版 01、剧情、数值、生产代码、存档政策及延期项；人工集中试玩暂缓。

## 历史交接 · F15.03B1 工程验收完成 / F15.03B2 比较报告候选

[F15 实施及工程证据](design/f15-battle-simulation-and-balance.md)。F15 §7.10–7.11：PR #277 / PR #778、Main #779 FULL 各 156 XML、736/736（Core 302、GDX 434），旧 733 项全部保留，12 个实际来源、240 配对、480 样本统计完全一致。03B2 显式 compare 模式、六份 CSV、2 项新增回归候选，待两轮 FULL；默认 battleSim 不变，03C 隔离候选待实施。正式 v22、综合版 01、存档政策及延期项保持不变；不调整正式战斗数值、剧情、生产代码，人工集中试玩暂缓。

## 历史交接 · F15.03A 工程验收完成 / F15.03B1 策略对照候选

[F15 实施及工程证据](design/f15-battle-simulation-and-balance.md)。F15 §7.8–7.9：PR #276 / PR #776、Main #777 FULL 各 156 XML、733/733（Core 302、GDX 431），旧 731 项全部保留，八条完整路线、12 个观测来源、10 组配对、240 样本统计一致，范围审计无错误。03B1 新增测试侧 TACTICAL_V1 与 BASIC_V1 同状态同 seed 比较，3 项回归候选，待两轮 FULL。03B2 再接开发报告入口，03C 隔离候选；正式 v22、综合版 01、存档政策及延期项不变，不调整正式战斗数值、剧情或生产代码，人工集中试玩暂缓。

## 历史交接 · F15.02B 工程验收完成 / F15.03A 路线对照候选

[F15 实施及工程证据](design/f15-battle-simulation-and-balance.md)。F15 §7.6–7.7：PR #275 / PR #774、Main #775 FULL 各 156 XML、731/731（Core 302、GDX 429），旧 728 项全部保留，PR/main 标识及模拟统计一致，范围审计无错误。03A 仅开发侧八条实际完成路线的独立战前观测及配对 seed，2 项新增测试候选，待两轮 FULL；策略对照与隔离候选数值实验留后续。正式 v22、综合版 01、存档政策及延期项不变；不调整正式战斗数值、剧情或生产代码，人工集中试玩暂缓。

## 历史交接 · F15.02A 工程验收完成 / F15.02B 候选

[F15 实施及工程证据](design/f15-battle-simulation-and-balance.md) §7.4–7.5：PR #274、PR #771 和 Main #772 FULL，各 155 XML、728/728（Core 302、GDX 426），旧 726 项全部保留，范围审计无错误，200 个样本统计输出一致。02B 仅开发 battleSim 与四份 CSV 报告，待两轮 FULL。维持正式 v22、综合版 01、存档政策、所有延期项及反馈 Issue，不调整正式战斗数值或生产代码，人工集中试玩暂缓。

## 历史交接 · F15.01 工程验收完成 / F15.02A 候选

[F15 实施及工程证据](design/f15-battle-simulation-and-balance.md) §7.2–7.3：PR #273、PR #769 和 Main #770 FULL，各 154 XML、726/726（Core 302、GDX 424），旧 719 项全部保留，范围审计无错误。F15.02A 真实路线捕获与 100 seed 独立样本统计候选，待两轮 FULL；02B 才接开发导出入口。维持正式 v22、综合版 01、存档政策、所有延期项及反馈 Issue，未调整正式战斗数值或生产代码，人工集中试玩暂缓。

## 历史交接 · F14 工程验收完成 / F15 观测计划

[F14 正式验收](design/f14-story-conditions-and-variables.md) · [F15 实施计划](design/f15-battle-simulation-and-balance.md)。F14.01–06 工程验收完成，代码基线 051a05367de1f00b081be8546d10808a902cd678，PR #270 / CI #763、Main #764 FULL 实测各 153 XML、719/719（Core 302、GDX 417），审计无错误，保留 #747 的全部 706 项。详见 F14 §9.11。正式 v22、综合版 01、F12.08 隔离候选、既定延期项与反馈 Issue 不变。0.0.1 前不要求跨版本存档兼容，保留同版本存读档正确性。下一步 F15.01 开发侧战斗模拟基础，先观测、不调正式数值；玩家集中试玩仍暂缓。

## 历史交接 · F14.03 / 04 · 工程完成，F14.06 综合回归

[F14 剧情条件、整数变量与存档设计](design/f14-story-conditions-and-variables.md)。工程基线 bc19218ac63ac4d12afe2233a2c0dabb22a1491f，PR #269 的 #761 与 Main #762 FULL 各 718/718，153 XML，审计无错误。F14.01–05 工程完成；第二批 F14.06 综合验收尚待独立 CI。正式 v22、综合版 01、F12.08 隔离候选、旧 v4 和变量 v5 存档不变，玩家集中试玩暂缓，既定延期项和反馈 Issue 不变。F14 完成后评估 F15，不直接调整正式数值。

## 历史交接 · F14.01 / 02 / 05 / 06 · 工程验收完成

[F14 剧情条件、整数变量与存档设计](design/f14-story-conditions-and-variables.md)。工程基线 97ce12c5，PR #263 的 CI #746 与 Main #747 FULL 各 706/706，审计无错误。when、ifvar 与三种变量写入已接入，旧包 v4 保留，变量包用独立 v5 槽。F14.03 和 04 尚未实施，F12.08 仍隔离。 正式 v22、综合版 01 和既定延期项保持不变。人工集中试玩暂缓。

## 历史交接 · F14.02B / 05B / 06 · 外置变量、持久化与回归

[F14 剧情条件、整数变量与存档设计](design/f14-story-conditions-and-variables.md)。02A / 05A 已通过 PR #744、Main #745 FULL 各 695/695。外置章节接入 ifvar 与 SET_VAR、ADD_VAR、SUB_VAR，工具支持比较、诊断和只读重放。真实交互和存档迁移仅用隔离测试包。 正式 v22、综合版 01 和既定延期项保持不变。人工集中试玩暂缓。

## 历史交接 · F14.02A / 05A · 整数模型与存档编解码

[F14 剧情条件、整数变量与存档设计](design/f14-story-conditions-and-variables.md)。01B 已通过 PR #742、Main #743 FULL 各 685/685，旧版写入器产出的固定 v4 样本已核对。新增整数声明模型、比较、范围校验和按变量表选用 v4 或 v5 的存档读写。无变量包继续使用原存档。尚未开放变量脚本。 正式 v22、综合版 01 和既定延期项保持不变。人工集中试玩暂缓。

## 历史交接 · F14.01B · 事件、提示与内容工具

[F14 剧情条件、整数变量与存档设计](design/f14-story-conditions-and-variables.md)。01A 已通过 #739 / #740 FULL 各 677/677。when 接入事件、投影和预览，调试 V 展示短路原因，剧情索引区分必需和可选依赖。新增隔离 NPC、队列复查和固定 v4 字节样本。后续先做变量模型和编解码。 正式 v22、综合版 01 和既定延期项保持不变。人工集中试玩暂缓。

## 历史交接 · F14.01A · 组合条件解析与纯求值

[F14 剧情条件、整数变量与存档设计](design/f14-story-conditions-and-variables.md)。抽取旧条件解码器，增加不可变表达式树、三值短路求值和全叶子遍历。覆盖优先级、别名、非法输入、列号、深度与数量边界。只在内核测试使用，外置 when 留至 01B，ifvar 继续拒绝。 正式 v22、综合版 01 和既定延期项保持不变。人工集中试玩暂缓。

## 历史交接 · F14 · 剧情条件、整数变量与存档详细设计

[F14 剧情条件、整数变量与存档设计](design/f14-story-conditions-and-variables.md)。已记录设计，尚未实现。下一步 F14.01A 旧条件组合与纯求值。F13 工程基线 6695c14a，Main #734 FULL 671/671。当前正式 v22、综合版 01 和存档 v4 保持不变。人工集中试玩及既定延期项继续暂缓。

## 历史交接 · F13.01–08 · 工程完成，集中试玩暂缓

[F13 剧情模拟与内容生产验证](design/f13-story-verification.md)。代码基线 6695c14a，PR #733、Main #734 FULL 各 671/671，审计无错误。storyDiff、storyCompatibility、storyReplay 和 storyBrowser 仅用于开发。七组磁盘档验证通过。保持正式 v22、综合版 01 及 F12.08 隔离候选。玩家实机暂缓，保留反馈 Issue 和全部延期项。

## 历史交接 · F13.04–08 · 场景重放与触发诊断

[F13 剧情模拟与内容生产验证](design/f13-story-verification.md)。01–03 的 #731 与 #732 第 2 次 FULL 各 665/665，七组存档互读通过。开发工具扩展 V、storyBrowser 和 storyReplay。正式 v22、历史美术和默认综合版维持原状，人工集中试玩暂缓。

## 历史交接 · F13.01–03 · 版本与存档验证

[F13 剧情模拟与内容生产验证](design/f13-story-verification.md)。计划已通过 #728 / #729。storyDiff 比较定义与绑定，storyCompatibility 重放隔离的版本矩阵。保持 v22 和综合版 01，未正式迁移。后续 04–08，人工集中试玩暂缓。

## 历史交接 · F13 · 实施计划

[F13 剧情模拟与内容生产验证](design/f13-story-verification.md)。先做 01–03，使用隔离候选验证差异、演出和存档。后续 04–08。正式 v22 与默认综合版不变，人工试玩暂缓，保留反馈。

## 历史交接 · F12.08 · 可达性检查与隔离候选工程验收完成

[F12.08 可达性与候选验收](design/f12-story-authoring.md)。工程基线 0cd35d69（#253，PR #724、Main #725 FULL，各 660/660，审计无错误）。地图交互检查已接入 storyAudit 与 storyBrowser。正式 v22 及默认综合版不变。隔离候选 chapter-01-f12-08-candidate 移除 3 个在场冲突，112 个完成事件的来源不变。未授权正式迁移。第一章及 F11 人工体验暂缓，保留反馈 Issue。

## 历史交接 · F12.08 · 地图交互复查与冗余对白候选

[F12.08 可达性与候选验收](design/f12-story-authoring.md)。在 #252 基线上加入通用地图交互检查及隔离候选，逐条比对正式版与候选版的路线回执。默认正式 v22 和综合试玩不变。未经授权不迁移候选，人工集中试玩暂缓。

## 历史交接 · F12.07 · 复查完成

[F12.07 复查与验收](design/f12-story-authoring.md)。工程基线 80acf1ab（#251，PR #720、Main #721 FULL，各 657/657，范围审计无错误）。八条通关与八个独立片段观测到 112/131 事件、21/30 交互演员。10 条循环提示有完成证据，3 条在场冲突保留。原 61 个缺口已按 ID 归档，余 19 项未观测。./gradlew storyBrowser 可查回执。v22 及综合版不变，第一章和 F11 集中试玩继续暂缓，未关闭反馈。

## 历史交接 · F12.07 · 剧情提示和覆盖复查

[F12.07 复查与验收](design/f12-story-authoring.md)。以 #715 的 13 条提示及 61 个未观测事件为基线。八条通关与独立片段分开标识，完成以调度回执为准。保持 v22 和综合版不变，人工试玩暂缓，反馈 Issue 保留。

## 历史交接 · F12 工程完成 · 保留集中试玩

[F12 剧情编排与验收](design/f12-story-authoring.md)。代码基线 2cec4c6e，#249 / PR #714 / Main #715 FULL 657/657，八路线、Chrome DOM 交互和产品 JAR 隔离通过。ifequip 检查主角穿戴，ifitem 检查背包。./gradlew storyBrowser 生成离线剧情浏览器，./gradlew storyAudit 查询与审查。13 条复查提示待内容评估，未覆盖不等同不可达。F11 与第一章人工试玩暂缓，保持正式 v22、历史美术和反馈 Issue，未授权后续新阶段。

## 历史交接 · F12.06 · 离线剧情浏览器

[F12 剧情编排与验收](design/f12-story-authoring.md)。F12.05 #248 / PR #712 / Main #713 FULL 655/655，正式版八路线均通关。根目录 ./gradlew storyBrowser 生成 engine-gdx/build/reports/story/index.html。报告限定实际观测范围，外置包不借用覆盖。新增纸鸢付款取消重试样本。第一章与 F11 玩家实机暂缓。

## 历史交接 · F12.05 · 多路线剧情覆盖

[F12 剧情编排与验收](design/f12-story-authoring.md)。F12.02–04 #247 / PR #710 / Main #711 FULL 653/653。正式与综合各 131 事件、255 关联、13 条复查提示。F12.05 在正式包记录八条完整路线；下一步离线浏览器。玩家暂缓实机。

## 历史交接 · F12.02–04 · 事件索引、依赖与审查

[F12 剧情编排与验收](design/f12-story-authoring.md)。F12.01 #246 / PR #708 / Main #709 FULL 649/649。./gradlew storyAudit 可审查正式包或外置包，冲突阻断，潜在风险提示。后续多路线覆盖与离线浏览器，集中试玩暂缓。

## 历史交接 · F12.01 · 事件条件和指令手册

[F12 剧情编排与验收](design/f12-story-authoring.md)。计划 #245 / #706、#707 DOCS 通过。ifequip 检查主角穿戴，ifitem 检查共享背包，保留数量语法。见指令手册最新索引。后续为事件索引、依赖分析与逻辑审查，人工集中试玩暂缓。

## 历史交接 · F12 · 剧情编排与内容生产工具计划

[F12 剧情编排与验收](design/f12-story-authoring.md)。第一章与 F11 人工验收暂缓。用户授权按 01–06 推进，新增主角装备与共享背包事件条件。保留 v22、综合试玩、现有 CI 及未验收 Issue。

## 历史交接 · F11.06 · 工程完成，待集中试玩

[F11 实施与验收](design/f11-playtest-and-content-quality.md)。工程基线 a403f02d（#243，PR #702 / Main #703 FULL，644/644，审计无错误，产品 JAR 隔离通过）。正式 v22、综合版 chapter-01-integrated-01。根目录 ./gradlew playtest，01 正常流程，02–10 实际剧情档，11 调试小屋。V 事件、B/N 翻页、G 地图、左 Shift 加速。F11 与此前第一章综合体验仅一次集中验收。托管图形受限，实机待确认，未关闭反馈。交易与当铺、村西出口、轻功、第二章、正式美术迁移、RC2 继续暂缓。

## 历史交接 · F11.04–05 · 资源审查与存档兼容

[F11 实施与验收](design/f11-playtest-and-content-quality.md)。F11.02–03 #242 / PR #700 / Main #701 FULL 639/639。增加试玩包清单和物理门往返审查、D 到综合版的存档回归和产品 JAR 隔离检查。后续 F11.06 归档并交付集中验收。

## 历史交接 · F11.02–03 · 剧情面板与地图视图

[F11 实施与验收](design/f11-playtest-and-content-quality.md)。F11.01 #241 / PR #698 / Main #699 FULL 637/637。试玩窗口 V 事件、B/N 翻页、G 地图，默认关闭。下一步内容审查和存档回归；第一章与 F11 集中试玩待确认。

## 历史交接 · F11.01 · 剧情检查点

[F11 实施与验收](design/f11-playtest-and-content-quality.md)。计划 #240 / PR #696 / Main #697 DOCS 成功。单命令提供 11 个入口，02–10 真实通关存档，07 实际晚于 09。下一步只读事件调试。产品体验保留集中验收。

## 历史交接 · F11 研发效率与内容质量保障 · 计划

[F11 实施与验收](design/f11-playtest-and-content-quality.md)。第一章综合版 #239，PR #694 / Main #695 FULL 635/635。玩家授权按 01–06 连续研发，计划合并并核验 main 后实施。仅在隔离试玩中开放调试，沿用真实剧情与存读档。全阶段结束再与第一章综合体验一起集中验收，保留未验收 Issue 和暂缓范围。

## 历史交接 · 第一章综合体验完善 02–06

[阶段计划与集中验收](design/chapter-01-integrated-playtest.md)。入口 #238 / Main #692 FULL 631/631。综合版 chapter-01-integrated-01 集成 F10.12 与 C3-19，沿用 C24 和 D。仅需一次阶段末试玩。暂缓事项不变。

## 历史交接 · 第一章综合体验完善 01

[阶段计划与集中验收](design/chapter-01-integrated-playtest.md)。计划 #237 / Main #688 DOCS SUCCESS。使用根目录 ./gradlew playtest 自动复用 D、C24、C 或 B5a 美术。继续实施 F10.12、C3-19、自查和整合，不单独要求玩家验收。

## 历史交接 · 第一章综合体验完善 计划

[阶段计划与集中验收](design/chapter-01-integrated-playtest.md)。用户授权按计划持续实施，先简化试玩。每项自动回归后继续，阶段末仅一次集中试玩，C3-24 与 D 一起验收。普通缺陷不要求玩家重复操作。

## 历史交接 · D26.09C3 D

[关键人物与战斗样板](design/d26-09c3-d-presentation.md) 在 #235 / Main #683 FULL 623/623 的 C24 基础上增加对白身份绑定。C3-05、09、13 与 C3-24 待集中试玩。保留 v22 与历史包，F10.12 多人舞台未启动。

## 历史交接 · D26.09C3 C3-24

2026-12-27 玩家确认 A 补充和 C 原四项通过（#234 / Main #681 FULL 620/620）。[跨图演出原则与 C24 候选](design/d26-09c3-c-handoff.md) 待集中复验。保留正式 v22 与原 C。

**剧情 NPC 跨图原则**：主角触发事件后，可在源图演出 NPC 走向出口并消失。主角切图后，NPC 从第一帧起已在剧情目标位置并面向预定方向，不补走入场路线。读档、再次进图同样适用。独立日常巡逻不受影响。

## 历史交接 · D26.09C3 C 批次

[C3-16、C3-17 与 A 补充集中试玩](design/d26-09c3-c-handoff.md)。A 补充 #233 / Main #678 FULL 616/616。使用独立 C 外置包，正式 v22、B5a 保持原样。待玩家复验。

## 历史交接 · D26.09C3 A 补充批次

[C3-01a、C3-18](design/d26-09c3-playtest-feedback.md) 处理缺少受伤帧的倾斜回退与装备名单剧透。前基线 #674 FULL 614/614。下一步 C3-16、17，完成后一起试玩。正式 v22 与原 B5a 保留。

## 历史交接 · D26.09C3 C3-22、C3-23 玩家复验通过

[镜头变更与复验](design/d26-09c3-b1-neighbor-projection.md) 承接反馈 #230 / Main #672。横向居中，纵向缺口延伸邻图边缘地表。沿用已解压 B5a，更新引擎即可。2026-12-27 玩家确认沿岸视野、人物居中和左 Shift 加速跟随均正常。#231 / Main #674 FULL 614/614。C3-10 暂缓，西侧道路、地图与正式资源不变。

## 历史交接 · D26.09C3 B5a 试玩反馈收毕

[本轮反馈](design/d26-09c3-playtest-feedback.md) 仅新增 C3-22、C3-23 两项镜头问题。下一步统一处理纵向视野突变与横向偏心，保留半屏上限。C3-10 要求实际连接西部地图，暂缓且未解决，保留现有水岸。基线 #229 / Main #670 FULL 612/612。

## 历史交接 · D26.09C3 B5a 外置包修正

[手动解压与启动](design/d26-09c3-b5-playtest.md)。原 B5 在 Windows 报错，旧夹具未覆盖独立展示文件。B5a 保留原加载器校验，白沿草只在 presentation.json 注册。测试用候选配置回放八图，非草图美术使用同尺寸占位。实机待复验，原 B5 停用，正式内容不变。

## 历史交接 · D26.09C3 B5 集中试玩

[B5 累计候选及验收路线](design/d26-09c3-b5-playtest.md) 包含东桥、室内门槛、药铺、村西和白沿草。B4 #227 / Main #666 FULL 610/610。B5 新增累计候选八图至结局回归，工程证据见关联 PR。玩家集中试玩待反馈，左 Shift 仅调试。保留 v22 和历史候选，不关反馈，不启动后续批次。

## 历史交接 · D26.09C3 B4 白沿草

[B4 白沿草地图物件](design/d26-09c3-b4-herb.md) 在村西候选上复用静态图与一次性采集事件。仅测试资源使用 32×32 成品，不改 v22。基线 #664 FULL 606/606。B5 综合回归后集中试玩。

## 历史交接 · D26.09C3 B3 村西岔路

[村西候选](design/d26-09c3-b3-west.md) 承接 B2 #225（Main #662 FULL 604/604），只在原有可走地面铺两条回村小路，用水面表示原有西界。独立候选 b3-west 与历史美术包 d26-09b3 分开。没有新增地图、传送或剧情。B2、村西与调试步速待集中试玩，后续 B4 白沿草。

## 历史交接 · D26.09C3 B2 室内出口与药铺

[B2 独立候选](design/d26-09c3-b2-interior-doors.md) 累积已验收的 B1b2 木桥。审查六张室内图，调整五张门槛和药铺四格家具。原基线 #660 FULL 600/600，本次测试与审计见关联 PR。B2 和 C3-20 左 Shift 调试步速均待集中试玩。正式 v22、原美术 B3、B1b2 与存档不变。后续按 B 计划处理村西边界，不添加新去向。

## 历史交接 · C3-20 调试步速

C3-20 已明确为调试专用。测试类路径的 debugWalk（第一章）及 debugRoom（调试小屋）按住左 Shift 以常规两倍步速手动行走，松开从下一步恢复。普通启动器及外置包正常启动不绑定此键。独立记录 C3-21 未来主角轻功影响地图步速，仅设计意向，未开发。 [说明与回归](design/d26-09c3-playtest-feedback.md)。原工程 #656 FULL 595/595，新增测试的实际结果见关联 PR。没有修改正式内容、B3/B1b2、美术或存档结构。

## 历史交接 · B1b2 木桥玩家复验通过

2026-12-26 玩家确认 [B1b2 木桥视觉修正](design/d26-09c3-b1b-village-bank.md) 通过。工程 #656 FULL 595/595。新增 [C3-20](design/d26-09c3-playtest-feedback.md) 行走时按左 Shift 快速移动，仅记录，未开发。此次验收范围为木桥，未扩大到整个 B 批次。

## 历史交接 · 后续章节村庄大地图试点，仅记录

用户确认后续章节选一个村庄试点同一张室外大地图。A、B 两个明示传送点之间的道路永久仅供观景，禁止玩家进入，跨区只走传送。候选技术方案与规模待验证。本轮只记录，不启动试点、第二章或第一章迁移，B1b 暂停。B1a 工程基线仍为 #648 FULL 591/591，原 B3 与正式 v22 保持不变。 [设计记录](design/regional-map-village-pilot.md)。

## 历史工程交接 · D26.09C3 B1a 工程 PASS

B1a ENGINEERING_PASS，B1b 未完成：可选互逆横向静态邻图投影、最大半视口上限、接缝 look-ahead，旧地图与序章不变。正式 v22、原 B3、碰撞/传送/剧情、CI/Ruleset 无改动，不关 Issue、不启动 B2 或其它批次。下一步独立 B1b 候选，用户暂不需操作。

PR #218 / [PR CI #647](https://github.com/valuetodays/rpg-next/actions/runs/51942895206) / [Main CI #648](https://github.com/valuetodays/rpg-next/actions/runs/51943271734) FULL SUCCESS。工程 main `01ca9e3ea48a30fd2ae3b54bcdb956ed87474dc6`，PR head `760777fa1389dcb94151814ccc4ee4f90aa02c1c`，base `66b344652b607edae3d4a08b7a46a7df72290011`，PR checkout `64240c55a6e93c21da1641b259f9df7883caab9e`；实际合并 tree `8ad607e0c8bd728462268e87c431fd68e30cfd95` 与候选一致。两次实际 XML artifact 17910615636 / 17909494903 CRC 正常，591/591（265 core、326 gdx），0 failure/error/skip；NeighborMapProjectionTest 6/6。audit 17910163011 / 17909274918 CRC 正常、FULL、精确 checkout/head/base、五阶段 success、errors=[]、required build success、desktop BLOCKED_ENVIRONMENT、delivery skipped。[实际证据](https://github.com/valuetodays/rpg-next/pull/218#issuecomment-8092287567)。

原 B3 ZIP 已从独立归档只读重新验证，SHA-256 `14b40b126616ddd0697239fff24e34cb80875a160614e4d97326470732e35815` 完全一致；原 70/70 内容文件路径、字节数、SHA-256 与 B3 §5 完全一致。静态取景（非实际 GDX）确认双方原港路、屋顶、真实图集：双侧 GID13 木墙阻断视觉；原 M04 x10–13,row17–18 GID16 实际图形为金色标记而非木板，需 B1b 复用现有木板 GID4；可见木板只有视口边缘，需谨慎延展码头静态地表。原 M01 east_exit_locked 仅 SAY，不回推玩家，不能用隐形墙取代原碰撞。B1b 独立候选、实际视效与 C3-11/15 均尚未验收；先解决清晰边界，保留原事件区域、门禁、坐标，若确实需要改变逻辑坐标/范围另行评估，不擅自改变。

[设计与验证](design/d26-09c3-b1-neighbor-projection.md)。

## 历史工程交接 · D26.09C3 B0 地图布局实施计划

用户同意继续 B 批次规划，B0 完成实际 main 源审：现有 ExplorationCamera clamp 当前逻辑范围，StoryGame 仅当前 map 静态图层，M01/M04 真实接缝道路/河道 row 偏移5，原出口/门禁和锚点不动；M03 下排4家具与原交互 region 有重叠，C3-12 既有 linked map object 仅缺明确 imageId。B1 双向静态视觉投影样板优先（可选配置、最大半视口、无邻区交互），B2 门/家具、B3 西侧边界、B4 白沿草，B5 集中回归。B0 文档-only，不宣称功能已实现；真实视效待独立候选。A 五项实际 PASS、原工程585/585、正式 v22/B3 不变，C/D/E、C3-01a/18/19、C3-07、第二章、RC2 暂缓。 [实施计划](design/d26-09c3-b-map-continuity-plan.md)。以下 A 交接为历史。

## 历史工程交接 · D26.09C3 A 批次玩家复验 5/5 PASS，三项后续反馈

用户最终明确「全部验收了」：A 批次原定五项 5/5 玩家复验 PASS（A_ENGINEERING_AND_PLAYER_PASS_WITH_FOLLOWUPS）；C3-01 通过的是原目标柳清禾诊脉/治疗，许砚客栈姿态残留独立记录 C3-01a，不宣称所有姿态通过。新增 C3-18（装备适用人物提前暴露陆衡）、C3-19（属性与装备部位图标，很低优先级）。三项均待处理，不合并到已验收五项、不关 Issue、不擅自修复；不视为 C3 全反馈、F10 18站、22项美术矩阵、所有 DPI/四分支/存读档等全部通过。B/C/D/E、C3-07、正式美术迁移、第二章、RC2 继续暂缓，等待下一轮明确授权。

2026-12-26 用户在真实 Windows Git Bash 运行：控制台显示 main 从 `ed26137` fast-forward 到 `24df0ef`（完整 SHA `24df0ef865b8420b6c5853de19c48cf90996e4c2`，PR #215 仅 Markdown；工程 SHA `de27d89506ec37775817547cd5f211d2c186a3fd`，Main #640 实际 FULL 585/585，0 failure/error/skip）。`:launcher-desktop:installDist` BUILD SUCCESSFUL in 20s，10任务（7执行、3 up-to-date）。首次 `--content-dir` 指向 B3 外层目录缺 `content-pack.properties` 而失败；搜索实际 manifest，确认 `chapter-01-art-d26-09b3/content-pack` 才是内容根，使用新的隔离 user.home 再启动并完成真实试玩；用户随后通过 `:engine-gdx:debugRoom` 复查装备。Gradle 弃用及 LWJGL/JNI 警告仍存在，未阻止本次试玩。没有收到新的完整 Windows CI XML/audit/自动 GPU smoke ZIP 或 B3 当前重新哈希证据；本次是实际人工试玩和构建日志，不移植旧 C2 自动证据。

[A 验收](design/d26-09c3-a-fixes.md)，[新反馈](design/d26-09c3-playtest-feedback.md)。以下待验收记录为历史。

## 历史工程交接 · D26.09C3 A 批次工程 PASS，集中玩家复验待办

PR #214 / [PR CI #639](https://github.com/valuetodays/rpg-next/actions/runs/51927699542) / [Main CI #640](https://github.com/valuetodays/rpg-next/actions/runs/51928108567) FULL SUCCESS；工程 main `de27d89506ec37775817547cd5f211d2c186a3fd`，PR head `f9e849d810afa860775835094fa880839f5b9216`，base `c7b5afe4bdc95463a3354867a2d56ea150cd1a78`，PR checkout `5f8fe383cddb7a31e8b6ab6ade1692c0ec1eb3ac`。两次实际 XML artifact 17903733071 / 17904054675，CRC 正常，585/585（265 core、320 gdx），0 failure/error/skip；ActorSpriteAssetsTest 6/6、OpeningCinematicTest 6/6、EquipmentPanelLayoutTest 3/3、ItemPresentationTest 6/6、EncounterMarkerProjectionTest 3/3、EncounterScenarioTest 5/5、ChapterOnePlaythroughTest 32/32。audit 17903289112 / 17904054735 CRC 正常，精确 checkout/head/base，FULL、五阶段 success、errors=[]、desktop BLOCKED_ENVIRONMENT，delivery 按原策略 skipped，required build success。合并 tree `46c2991f389adaa1ff466272382a14d2a9d6bf8d` 与候选完全一致。[实际证据](https://github.com/valuetodays/rpg-next/pull/214#issuecomment-8089769866)。

相对 A 起点 `265bac2d33979586a02383129ed3cd05aeb6cc08`，累积 17 文件差异（14 Java 生产/测试、3 Markdown），33 条受保护资源及 CI 路径 Git blob 完全一致；正式 v22、原 B3、母稿、ZIP、剧情/存档、CI/Ruleset 均保持边界。原 575 测试保留并增加 10 项。

A 五项工程 PASS（ENGINEERING_PASS_MANUAL_PENDING）；新工程实际 Windows/GPU 与集中玩家复查 NOT_TESTED，不视为 C3 全17项、F10 原18站或22项美术矩阵全部验收。原 B3 保持独立候选，不迁入正式资源。所有反馈 Issue 保持原状态；B/C/D/E、C3-07 交易/当铺、第二章、RC2 不启动；下一步仅待 A 集中实机复验/用户另行授权。 [A 综合工程验收](design/d26-09c3-a-fixes.md)，[新版固定验收入口](design/f10-consolidated-playtest-regression.md)。以下历史候选/停止点只作追溯。

## 历史候选交接 · D26.09C3-A3（C3-01/04 候选，待 FULL CI）

A2 C3-02/03 工程完成。PR #213 / PR CI #637 / Main CI #638 FULL SUCCESS；实际 main `c7b5afe4bdc95463a3354867a2d56ea150cd1a78`，两次实际 XML artifact 17903603690 / 17904276748 CRC 正常，582/582（265 core、317 gdx），0 failure/error/skip；EquipmentPanelLayoutTest 3/3，ItemPresentationTest 6/6，ChapterOnePlaythroughTest 32/32，EncounterMarkerProjectionTest 3/3。audit 17903588891 / 17904500648 精确 checkout/head/base，FULL，五阶段 success，errors=[]，desktop BLOCKED_ENVIRONMENT，delivery skipped，required build success。合并 tree `9f30ffa40a3cea11eca70b4dd78ab803f4a16392` 与候选一致。[实际证据](https://github.com/valuetodays/rpg-next/pull/213#issuecomment-8089584680)。 A3 仅视觉：缺 TREATING 专用帧统一采用同方向/帧直立回退，程序占位与外置图集一致，保留专用帧和其他姿态；序章按行进 tile 距离取步态周期，保持12秒/原路线/相机/天气/雷声/跳过与普通探索速度。新增3测试预计585（265 core、320 gdx），待 FULL PR/main XML/audit；[A 汇总及实机矩阵](design/d26-09c3-a-fixes.md)。不修改正式 v22、B3、母稿、ZIP、剧情/存档、CI/Ruleset、Issue，实际 GPU/玩家仍待集中，B/C/D/E、交易/当铺、第二章、RC2、正式迁移不启动。

## 历史候选交接 · D26.09C3-A2（C3-02/03，初始候选记录）

A1 C3-14 工程完成。PR #212 / PR CI #635 / Main CI #636 FULL SUCCESS；实际 main `bf539967782749723fa5347115a906111456991b`，两次实际 XML artifact 17903212963 / 17902594129 CRC 正常，578/578（265 core、313 gdx），0 failure/error/skip；EncounterMarkerProjectionTest 3/3、ChapterOnePlaythroughTest 32/32、EncounterScenarioTest 5/5。audit 17903306266 / 17902618902 精确 checkout/head/base，FULL，五阶段 success，errors=[]，desktop BLOCKED_ENVIRONMENT，delivery 按原策略 skipped；required build success。合并 tree `d664ec0733a520c2fccf8741e36a9841d40b18b9` 与候选完全一致。[实际证据](https://github.com/valuetodays/rpg-next/pull/212#issuecomment-8089356038)。 A2 同一装备选择面板先修复 C3-02 实际字体换行重叠，再处理 C3-03 有效列表与效果区：使用同渲染 GlyphLayout 测量、多行布局、高度自适应1–3项、明确「效果」、保持原预览/颜色/卸下/键盘和规则；长内容单项仍不足时面板内局部缩放后恢复字体。新增4项（预计582：265 core、317 gdx），待 FULL PR/main XML 与 audit。GPU/玩家集中待验收，不改正式 v22/旧 B3、CI/Ruleset、Issue，不启动其他批次。下一步 C3-01/04。

## 历史候选交接 · D26.09C3-A1（C3-14，初始候选记录）

用户已授权恢复 A 批次，现先办理 C3-14；后续依次 C3-02/03、C3-01/04，再综合回归。详细见 [A 批次修复与回归](design/d26-09c3-a-fixes.md)。C3-14 保留 M05 70 格逻辑触发、四分支、两真实敌人和全部正式 v22/B3 内容；只读投影不再按格画人，有敌方/首领角色已占区域时不额外绘制占位提示，其余遭遇采用一个固定可走锚点，胜利后的事件尾段不再投影该已结束战斗。新增 3 项投影测试，加强全章四分支现有验证；预计 578/578（265 core、313 gdx），尚未取得 FULL PR/main 证据。GPU 与玩家集中待验收，不关反馈 Issue，不改 CI/Ruleset、原美术文件/ZIP，不进入 B/C/D/E、第二章、RC2、交易/当铺或正式美术迁移。

## 最新交接 · D26.09C3 玩家试玩完成、17 项反馈待处理（2026-12-26）

用户已完成调试小屋及本轮第一章 B3 实机试玩，并明确要求仅整理至文档，暂停研发。[C3 完整反馈清单 C3-01～17、相邻地图视觉延伸规范、交易暂缓与后续处理建议](design/d26-09c3-playtest-feedback.md)。自动 C2 原证据 PASS 保留；人工 PLAYTEST_COMPLETED_WITH_FINDINGS，不宣称 22 项/C3、18 站/F10 全矩阵、正式美术或最终产品全 PASS。最高优先待修 C3-14：M05 10×7 战斗区域被按格投影为70占位人物，源码已定位；C3-17：Q02 妇人真实出药铺后沈柳私下对白保留，延后可见归位动作应消除。C3-15 与地图布局一起规划，最多半屏、共同建筑/树/渡口等连续景物、无邻图事件标识/交互；C3-07 当铺/通用买卖明确暂缓，C3-09/F10.12 及战斗显示布局另行规划。整理前实际 main `ed26137b528562a6d8976a7f23d81343e3d46f0f` / Main #632 DOCS SUCCESS；正式 v22、历史 FULL #588 575/575、原 B3 和所有母稿/ZIP 不变。此轮只更新 Markdown，所有反馈保持开放，不改引擎、正式资源、地图、CI、Ruleset、不迁移美术、不开发第二章/RC2；等待用户明确启动下一阶段。

## 最新交接 · D26.09C2 Windows 隔离自动验收 PASS（2026-12-26）

用户实机通过并上传原证据ZIP；实际SHA `65b69839c520404732c72132a437c57bdc520d7d`，15:04:40–15:05:12 +08:00 / 31.683s / AUTOMATED_PASS_MANUAL_PENDING。ZIP 43文件/653206 bytes CRC与SHA `260b6fc1521abfa9be5ca2131274c29f1e9cfe24c9f923cd4386bab7d3fc8001` 一致；JDK25.0.2、installDist 10任务、12进程10×0+2×2预期拒绝、真实外置 B3 安装和激活、GPU Intel Iris Xe 1280×720/72帧、内存音频/隔离存档往返、回退v22均PASS。独立比对原B3 70/70、正式v22 20/20及59JAR前后清单原字节不变；四张真实截图解码并查看，M01 NPC名字重叠/字号、旧占位风格与重复地块为待优化观察，LWJGL Unsafe/JNI 与Gradle弃用警告另保留。前两轮未跟踪IDE编译目录触发保护，用户本地 `.git/info/exclude` 修复后成功，未改正式 `.gitignore`。[C2完整证据与C3计划](design/d26-09c-art-acceptance.md) §3–4。C3 人工22项仍NOT_TESTED；实际证据ZIP不入Git。正式v22、历史575/575不变，不改Java/正式资源/CI/Ruleset/Issue、F10.12/第二章/RC2/正式迁移暂缓。

## 历史交接 · D26.09C 第一章隔离美术静态复核与实机准备（2026-12-26）

C1 PASS：从独立文件库恢复 B3 两原ZIP，CRC/263正式逐文件哈希/全图帧解码通过；当前main v22 20/20 Git blob 一致，8 TMJ仅source、4288原剧情属性保持，9行走图集108帧、5战斗图集49帧、9/7/4规则/账本/技能覆盖。发现B3预览命名覆盖，原包实际19行走+11战斗GIF；3缺失预览由不变运行图集重建、3存活原字节另名复制，六GIF单独归档，原ZIP与候选不变。[D26.09C 正式记录、脚本/文件哈希和门禁](design/d26-09c-art-acceptance.md)。13文件验收ZIP已保存外部；C2真实JDK25 loader/安装/坏样本拒绝/Windows GPU/回退，C3玩家巡图及分支仍 NOT_TESTED，PowerShell脚本仅源审未执行。正式v22、历史575/575不变，不改 Java、正式资源/存档、CI、Ruleset、Issue；F10.12/第二章/RC2及正式迁移暂缓。

## 最新交接 · D26.09B3 余下地图、关键人物与敌方、物件图标隔离候选（2026-12-26）

用户授权继续 B3；13原生母稿、5角色60行走帧、陆衡及两仓房敌方27战斗帧、13新增物品/剧情/武学图标及12技能效果帧、原ZIP实际19行走GIF/11战斗GIF（应为20/13，3个DOWN命名覆盖，D26.09C补发）、8地图实际TMJ静态预览。严格按现有 ID 绑定，陆衡不是新剧情入队，8地图只换TSJ source；9/9规则、7/7账本、4/4技能图标覆盖。70内容文件完整累积候选 chapter-01-art-d26-09b3，B2 37/46原字节不变、9变更、24新PNG；CRC/逐项SHA/像素切片/引用/GID校验完成，193文件美术ZIP、73文件候选ZIP已保存文件库。[详细设计、限制与完整文件清单](design/d26-09b3-chapter-art.md)。陆衡/棍棒战斗比例偏矮、正背步态镜像、存量占位NPC/其他敌人及图块细节仍待优化；Java25 loader、Windows/GPU/玩家 NOT_TESTED。正式 v22、此前575/575 FULL基线不变，不改 Java、正式资源、CI、Ruleset、Issue；下一步 D26.09C 集中实机门禁，正式迁移另行授权；F10.12、第二章、RC2暂缓。

## 最新交接 · D26.09B2 地图图集与首批常驻 NPC 隔离候选（2026-12-26）

用户授权继续 B2；独立 M01/M02 16格32×32 Tile/256×64 RGB 图集及TSJ、9重复地块对边一致、修补渔网的人与临溪客栈老板两份1086×1448母稿/24帧32×64/2张96×256图集/8 GIF、实际 TMJ 布局静态预览。46内容文件完整累积候选 chapter-01-art-d26-09b2，B1 38/42字节不变，仅manifest/art及2 TMJ的TSJ source变化，新增4个文件；全量CRC/字节哈希/尺寸/引用/GID/切片/alpha验证通过，69文件独立美术ZIP与49文件候选ZIP均保存文件库。[详细实际结果、来源与哈希](design/d26-09-isolated-art-integration.md) §7。旧16 GID限制仍有重复、缺多格建筑和过渡；其他6地图原图集不变，M07同名客栈老板外观复用；实际 Java25 loader、Windows/GPU/玩家未验收。正式 v22、575/575 基线不变，不改 Java、正式资源、CI、Ruleset、Issue，第二章、RC2、F10.12暂缓。下一步 B3 余下资源，C集中实机与正式迁移另行门禁。

## 最新交接 · D26.09B1 双主角完整基础动画与隔离候选（2026-12-26）

用户授权继续 B1，已生产沈舟 W02 四向12帧（32×64 / 96×256，身高59–60px）、B02 五类11帧（64×96 / 192×384，非倒地身高73–78px，修正旧54–56比例）、I01透明512×768全身，3独立原生母稿、8 GIF、5静态预览；46文件美术ZIP。B1完整外置候选 chapter-01-art-d26-09b1，保留 B0 36/39文件字节一致，3配置增量+3新PNG；42内容/45 ZIP 文件、CRC/逐项SHA-256/尺寸/alpha/图集切片/GIF静态验证通过，两ZIP已保存文件库。[详细实际结果、来源及哈希](design/d26-09-isolated-art-integration.md) §6；保持原 A01 及尺寸，步态细节与战斗镜像待实机；Java25加载、Windows/GPU/玩家 NOT_TESTED，验证脚本未执行。下一步 B2 M01/M02地图/常驻NPC，B3/C及正式迁移另行门禁。正式 v22、575/575 基线不变，不改 Java、正式资源、CI、Ruleset、Issue，第二章、RC2、F10.12 暂缓。

## 最新交接 · D26.09A/B0 第一章资源盘点及隔离接入候选（2026-12-26）

用户认可 A01 现有图及既定像素标准，允许继续第一章隔离接入，不等于正式迁移。实际 v22 清单 20/20 Git blob 一致，8地图、3永久角色、8遭遇/11敌人、9物品/4武学、NPC/场景槽及临时图集详细盘点：[D26.09 设计、缺项矩阵、文件哈希与验收](design/d26-09-isolated-art-integration.md)。首个完整外置候选 chapter-01-art-d26-09b0：17/20 原文件不变，3文件仅 manifest/art/5句 SAY 表现元数据增量，新增 presentation.json + 18 源 PNG（char_b W02/B01、双方9头像、char_b I01、6图标），源 SHA-256 与前期文档一致，39内容文件/42 ZIP 文件 CRC 与逐项哈希校验通过，已保存独立文件库。真实 Java25 loader、Windows/GPU/玩家 NOT_TESTED；脚本为后续自检及隔离 user.home 实机准备，未运行。下一步 D26.09B1 沈舟完整行走、战斗及透明立绘；B2 地图/NPC、B3 其余资源，C 集中验收，正式迁移另行授权。正式 v22、575/575 工程基线不变，不改 Java、正式资源、CI、Ruleset、Issue、第二章/RC2，F10.12/F10.11D 待规划/验收。

## 最新交接 · D26.08 其他类型风格协调及尺寸基线（2026-12-26）

用户认可 D26.07 两主角现有 A01 图片及尺寸，后续调整保持标准；新增[美术资源尺寸规范 §7](design/art-resource-size-v01.md)（256×256头像、512×768全/半身、32×64地图人物、64×96战斗帧、32×32 Tile、128×128图标；96×96宽画布历史实验）。D26.08 完成3 NPC站姿、2人形敌方 READY（E01首稿及E02独立修正）、4地块、6图标、青溪环境意向和5静态预览；外置34文件 ZIP CRC/逐项SHA-256/解码/尺寸/alpha/切片校验通过，已保存文件库。[制作、提示词和完整哈希 §17](design/ai-character-art-production-workflow.md)。不是完整行走/战斗动画、无缝 tileset 或实际游戏地图，未接入/实机；旧沈舟战斗帧比例、全量独立动画/透明立绘与纸质图标辨识仍待完善。D26 非正式样板系列收口，正式迁移/批量生产需独立授权；F10.12/F10.11D 保持边界。正式 v22、575/575 基线不变，不改 Java、正式资源、CI、Ruleset、Issue，不开发第二章/RC2。

## 最新交接 · D26.07 沈舟与双主角视觉协调样板（2026-12-26）

char_a A01 原生全身概念、T01 正侧背、E01 三表情板/3×256×256 头像、W01 四方向 32×64 站姿/32×256 单列图集、B01 三姿态 64×96/192×96 图集与 96×96 宽画布研究；8 张预览、29 文件 ZIP（CRC/逐项 SHA-256/尺寸/alpha/图集切片校验通过）归档文件库。见[人物美术制作规范 §16](design/ai-character-art-production-workflow.md)制作、哈希、结果与限制。仅设计及风格对照；沈舟完整行走、战斗动画与透明立绘未完成；剑身伸展导致 64×96 缩小、96×96 实验不改变正式契约；未实机、未接入。v22、575/575 工程基线不变；不改 Java、正式资源、CI、Ruleset、Issue。D26.08 待授权，F10.12/F10.11D、第二章、RC2 保持原边界。

## 最新交接 · D26.06 柳清禾战斗姿态候选交付（2026-12-26）

B01 原生1086×1448 PNG，5类/11帧 64×96 RGBA（IDLE2、ATTACK3、CAST3、HIT2、DOWN1），192×384 图集、5 GIF、4×图集及1280×720独立面板比例示意；36×54 drawSize/18,1 anchor 候选和现有 battleActors 格式参考 JSON，未接入。24文件 ZIP 校验 CRC/逐项字节/尺寸/alpha/边界/图集切片/clip 参数与 GIF 时长通过，保存文件库。详见[人物美术制作规范 §15](design/ai-character-art-production-workflow.md)实际生成提示词、清单/hash 与边界；待机、手形、左向镜像非对称衣物与小面板辨识仍需后续实机。正式 v22、575/575 工程基线不变；未改 Java、运行时资源、CI、Issue。D26.07 沈舟与双主角样板待授权，F10.12/F10.11D 保持原边界。

## 最新交接 · D26.05 柳清禾四方向行走动画候选交付（2026-12-26）

W01 首稿、W02 修正稿均原生1086×1448 PNG；W02 独立 12 帧 32×64 RGBA，96×256 图集，DOWN/LEFT/RIGHT/UP 与列0/1/2契约；5份循环 GIF、放大图及旧地图 1280×720 静态比例预览。24文件 ZIP CRC/逐项字节/尺寸/透明边界/图集切片校验通过，保存文件库。详见[人物美术制作规范 §14](design/ai-character-art-production-workflow.md)实际提示词、哈希、加工及限制；侧面迈步交替、药囊侧与旧地图风格仍待后续完善，非正式艺术验收。正式 v22、575/575 工程基线不变，未改 Java、运行时资源、CI、Issue；D26.06 战斗样板待授权，F10.12 与 F10.11D 保持原边界。

## 最新交接 · D26.04B 半身立绘与多人对白样板交付（2026-12-26）

六种独立原生1024×1536 RGBA H01（NEUTRAL/HAPPY/ANGRY/SAD/SURPRISED/WORRIED），六份512×768导出，4K表情组合页，四张1280×720静态单/双/三人及切换发言预览、两名匿名占位。19图 ZIP CRC/字节/尺寸/透明度校验通过，ZIP及五张预览已保存文件库。详见[人物美术制作规范 §13](design/ai-character-art-production-workflow.md)。45%聆听亮度候选待实机优化；不改引擎、正式资源、剧情、CI、Issue，v22和575/575基线不变。D26.05后续待授权，F10.12仅候选。

## 最新交接 · D26.04B 半身立绘对白视觉方案（2026-12-26）

用户确认重要对白可展示大尺寸半身立绘，1–3 人同屏、发言者亮/其余暗；先做柳清禾六种独立高分辨率半身候选及单/双/三人静态预览，保留小头像/全身详情资源与正式 v22 不变。见[人物美术制作规范 §12](design/ai-character-art-production-workflow.md)。D26.04B 插入 D26.05 前，F10.12 仅未来候选，不修改 Java/正式资源/CI/Issue；其他人物仅临时占位，不批准造型。

## 最新交接 · D26.04 柳清禾游戏头像/立绘/静态预览（2026-12-26）

按用户授权，六张 E01 独立原图转换为 256×256 RGBA 头像（SMILE 源映射 HAPPY，统一中性底色），A01 生成透明 I01 独立原生1024×1536母稿并导出512×768立绘；1280×720现有游戏截图叠加示例对白/头像及1920×1210对照板，均明确静态视觉模拟、非当前实机。十图 ZIP 解码/尺寸/透明度/CRC/字节一致校验，保存文件库。详见[人物美术制作规范 §11](design/ai-character-art-production-workflow.md)来源、提示词、尺寸、哈希、边界。64px 悲伤/忧虑区分度及 DPI/GPU 待实机；不接入正式资源，正式 v22、575/575 工程基线不变，D26.05 后续计划，F10.11D 仍待集中玩家验收。

## 最新交接 · D26.03 柳清禾六表情候选交付（2026-12-26）

A01-E01：平静/微笑/愤怒/悲伤/惊讶/忧虑六份独立原生 1254×1254 PNG；固定 A01→NEUTRAL→五情绪参考关系；8K 组合页、七图 ZIP 已保存，CRC 及字节校验通过。详见[人物美术制作规范 §10](design/ai-character-art-production-workflow.md)实际提示词、原生尺寸、哈希及一致性边界。未接入游戏、未批准最终造型；D26.04 为后续计划，不在本轮开展。正式 v22、575/575 工程基线不变；集中实机 F10.11D 待定。

## 最新交接 · D26.03–D26.08 美术样板分阶段计划（2026-12-26）

用户确认先完成柳清禾单人物样板工作流，当前仅开始 D26.03 六种独立多表情原图及高清组合页；D26.04–08 依序规划头像/立绘、行走、战斗动作、沈舟双主角、其他类型风格对照。见[人物美术制作规范 §9](design/ai-character-art-production-workflow.md)。不接入正式资源，正式 v22 与工程575/575基线不变，F10.11D 仍待集中实机。

## 最新交接 · D26.02D 美术素材库与原稿归档（2026-12-26）

用户确认游戏工程与独立本地/NAS 美术素材库分离。 [人物美术制作规范 §8](design/ai-character-art-production-workflow.md) 取代早期目录提案，规定 rpg-next-art/ 分类、稳定 char_b ID、版本及原稿保护、四图 ZIP 交付清单/原始尺寸/哈希；素材不入 Git、不建新美术仓库/不启用 Git LFS，暂不制作或接入正式资源。原稿尺寸 1024×1536、1536×1024、1536×1024、7680×4320（排版组合而非原生 8K）；用户可后续微调 A01。正式 v22、575/575 工程基线不变，F10.11D 集中实机待定，不改代码/测试/CI/Issue。

## 最新交接 · D26.02C 柳清禾完整设定图草稿（2026-12-26）

按用户授权，用 A01/T01 原图生成服装与道具拆解 A01-C01（1536×1024 PNG），将三份源图与人工排版信息组合为 A01-S01（7680×4320 PNG，14176344 bytes），已保存文件库，源图不覆盖；组合页不是原生 8K 绘画。详见[人物美术制作规范 §7](design/ai-character-art-production-workflow.md)的尺寸、哈希、来源、提示词、制作边界。仅非正式设定资料，待评审、可微调，正式 v22 与工程575/575基线不变，图片不入 Git 游戏资源。F10.11D 集中玩家验收仍待用户方便。

## 最新交接 · D26.02B 柳清禾 A01 暂定认可与首轮三视图（2026-12-26）

用户接受先使用 A01、后续按需微调；保留原始 A01 PNG 1024×1536，直接作为参考生成 A01-T01 正侧背 PNG 1536×1024，仅供镜头一致性及服装构造评审。实际尺寸、文件哈希、工具、提示词、差异与未完成事项记录于[人物美术制作规范 §6](design/ai-character-art-production-workflow.md)。不宣称高清母稿/最终造型验收；图片不入游戏，正式 v22、575/575 工程基线不变。F10.11D 集中玩家验收仍待用户方便。

## 最新交接 · D26.02A AI 美术制作规范及第一个样板（2026-12-26）

用户确认角色设定图、高分辨率美术母稿（目标8K组合页、4096×6144全身、保留原生及生成记录）、AI 一致性工作流，并明确授权先制作柳清禾非正式概念图，不接入正式游戏。基线 main `9b8f87f232a9b48bc68aacef2809f465b107710d`（Main #594 DOCS SUCCESS），正式 v22 和工程575/575不变。见[正式制作规范及 A01 提示词](design/ai-character-art-production-workflow.md)。本次设计先提交，概念图在对话独立交付，不将其当已批准造型；三视图/服装拆解在评审后继续。正式资源、Java、CI、第二章、RC2、Issue 不变。

## 最新交接 · D26.01R 两位主角视觉设计候选（2026-12-26）

用户选择 B：先进行 D26 设计，暂不制作正式美术。基于 main `d3c244960cccd42dcb0c3602ebb1a8ca03f78602`（Main #592 DOCS SUCCESS）、工程 main `59b11404ae0c8df5816fa3213a3552350dce9c5c`（Main #588 FULL 575/575），重新审查旧 PR #25、正式 v22 ID、现有 E01 资源契约与剧情。新增[两位主角视觉设计与样板规格](design/d26-01r-protagonist-visual-design.md)：推荐朴素江湖候选 A，年龄感/配色/比例未冻结，明确地图行走、治疗、头像、立绘、独立战斗 clip、统一身份与实机验收；不生成概念或正式图片，不改任何引擎、内容、CI 或 Issue。后续 D26.02 非正式概念图需明确授权，正式制作/第二章/RC2 不启动。F10.11D 继续待集中实机。

## 最新交接 · v22 工程与集中验收就绪审查（2026-12-26）

main `495538e69b78e072824ac190b3764884cb914a8e`（PR #189 后 Main #590 DOCS SUCCESS）；最新工程 SHA 和575/575证据如下不变。实查26个 open Issue 及旧 PR #25；[剩余反馈、资源技术盘点](design/chapter-01-v22-readiness-audit.md)区分已完成工程、待真实体验、部分实现以及需正式设计的事项，并补足[集中验收唯一推荐固定命令](design/f10-consolidated-playtest-regression.md)。本轮纯文档，不追加无明确需求的引擎测试、不改资源、不关 Issue、不启动正式美术、第二章或 RC2。下一阶段集中实机或用户明确的新设计；D26 仅技术盘点，尚未进入样板制作。

## 最新交接 · F10.11C 工程完成，F10.11D 集中试玩待定

F10.11C [PR #188](https://github.com/valuetodays/rpg-next/pull/188) / [PR CI #587](https://github.com/valuetodays/rpg-next/actions/runs/51809640077) / [Main CI #588](https://github.com/valuetodays/rpg-next/actions/runs/51810180684) FULL SUCCESS；工程 main `59b11404ae0c8df5816fa3213a3552350dce9c5c`，PR head `a258357d888edcc7509f8329737f29d357742b8a`，base `84851e53e1da0940ee96709c91f2856eb8ad2bdc`，preview `27004f2247713e47fabff0ac199f9f95170b02bd`。两次下载实际 XML artifact 17857747167 / 17858905149，CRC 正常，均575/575（265 core、310 gdx），0 failure/error/skip；FormalRecruitmentContentTest 2/2、RecruitmentCandidateTest 3/3、FormalChestContentTest 3/3、ChapterOnePlaythroughTest 32/32。两次 audit artifact 17857593105 / 17856924884，精确 checkout/head/base、FULL、五阶段 success、errors=[]、desktop BLOCKED_ENVIRONMENT，delivery 按原策略 skipped，required build success。Git tree 验证20/20历史 v21 blob 相同且仅两处生产文件变化；Protect main active、no bypass。 [实际证据](https://github.com/valuetodays/rpg-next/pull/188#issuecomment-8070478366)。

正式 v22，M03 回访后双方相向对白，原技术入队时点不变；真实安装、v21 前/后入队磁盘档升级、v22 新档重读及回退 v21 均通过，保留原档字节，不保证任意历史 revision 互读。独立18站不变；当前 SHA 的实际本地 Windows/GPU/人类玩家体验 NOT_TESTED，旧 Windows 证据只对应旧 SHA。#122/#75/#124 刚核查均 open；既有其他反馈不关闭。F10.11D 集中实机待用户有时间，不要求单独验收；正式参战剧情、进一步宝箱分布、正式美术、第二章、RC2、最终冻结不启动。

[设计](design/f10-11c-formal-recruitment.md)。

## 最新交接 · F10.11C 正式入队演出

F10.11B [PR #187](https://github.com/valuetodays/rpg-next/pull/187) / [PR CI #585](https://github.com/valuetodays/rpg-next/actions/runs/51806779824) / [Main CI #586](https://github.com/valuetodays/rpg-next/actions/runs/51807233905) FULL SUCCESS，工程 main `84851e53e1da0940ee96709c91f2856eb8ad2bdc`；实际 XML artifact 17856662014 / 17857765093 均573/573（265 core、308 gdx），0 failure/error/skip；audit 17857365881 / 17857571068 精确 checkout、FULL、五阶段 success、errors=[]，desktop BLOCKED_ENVIRONMENT，delivery 按策略 skipped。首轮 #584 单个重试断言误判同步传送，已修复并全量验证。[证据](https://github.com/valuetodays/rpg-next/pull/187#issuecomment-8070006522)。

F10.11C：用户同意把已通过的 A 候选迁入正式资源 v22，仅 M03 next_day_visit 末尾与 manifest revision 变化；20文件完整冻结 v21 的原 Git blob。原任务、战斗、成长、旗标/完成键/存档格式、静态地图、调试18站及生产 Java 不改。保留 F10.11B 独立候选和 V20→V21 历史宝箱回归，现行全章与主支线回归迁至 v22；新增2项（预计575：265 core、310 gdx），验证正式资源字节差异、实际安装下 v21 入队前后档和 v22 新档回退 v21。待 FULL PR/main XML/audit；实际画面及玩家验收仍 NOT_TESTED，#122/#75/#124 不关闭。正式参战剧情、正式美术、第二章、RC2、最终冻结暂缓。 [设计](design/f10-11c-formal-recruitment.md)。

## 最新交接 · F10.11B 隔离入队候选

F10.11B：按 A 实施隔离回访候选，正式 v21 完全不变；M03 次日回访末尾新增相向走位、明确双方决定，原 COMMIT_FLAGS、原 flag/任务/成长/战斗/存档格式不变。测试候选覆盖真实输入、守卫失败及既有 retry、磁盘互读与四线索组合原章末；保留570旧项，新增3项预计573（265 core、308 gdx），待 FULL PR/main XML 与 audit；玩家验收暂缓，#122/#75 不关闭。 [设计](design/f10-11b-recruitment-candidate.md)。

## 最新交接 · F10.11A 沈柳入队设计审查

F10.11A：用户同意恢复 #122 设计审查；v21 实际技术入队是 M03 next_day_visit 最后 COMMIT_FLAGS，M02 初进客栈的柳清禾是尚未加入的独立演员，旧 v9 截图无法确认 roster 或重复生成。推荐 A：保持技术入队时机，以已有相识、共同救许砚、回访履约与明确双向决定强化叙事和视觉边界；B 仓房战后/C 章末实际推迟会牵连战斗、Q02/Q03、领队、旧档，暂缓。仅设计文档，未确定正式改稿，不改正式 v21、代码、测试或 CI；#122/#75 保持开放。 [候选设计](design/f10-11a-party-recruitment-review.md)。

## 最新交接 · F10.06E 工程完成，待集中试玩

F10.06E [PR #184](https://github.com/valuetodays/rpg-next/pull/184) / [PR CI #578](https://github.com/valuetodays/rpg-next/actions/runs/51798535682) / [Main CI #579](https://github.com/valuetodays/rpg-next/actions/runs/51799074247) FULL SUCCESS；工程 main `6b0360497ced3300ee21e336248685b4cb9777d0`，base `8534147d29d7e1862e37033effef6c1c9880c7e8`。两次下载实际 XML artifact 17853554137 / 17854011186，均570/570（265 core、305 gdx），0 failure/error/skip；FormalChestContentTest 3/3、HistoricalV19Test 2/2、ChapterOnePlaythroughTest 32/32。两次 audit 17853647243 / 17854615194，精确 checkout、FULL、五阶段 success、errors=[]，desktop BLOCKED_ENVIRONMENT，delivery 非必需按原策略 skipped。[实际证据](https://github.com/valuetodays/rpg-next/pull/184#issuecomment-8068695489)。

正式 v21，仅 M05 (5,5) 一个宝箱，普通金疮药1，无银两/钥匙；静态碰撞和剧情保持，保留旧 v20 原档用于回退，已开 v21 档不能反向恢复到 v20。独立18站不变；新工程 SHA 本地及玩家正式首箱体验 NOT_TESTED，#124 不关闭。其余宝箱分布/奖励、#122、正式参战剧情、正式美术、第二章、RC2 暂缓。旧 Windows 证据只适用旧 SHA。

## 最新交接 · F10.06E 正式宝箱候选

F10.06E 正式宝箱候选：用户同意先实现一只低价值、不影响主支线的样板。M05 (5,5) 将原 Entities 12 木箱格替换为通用 CHEST，原静态碰撞不变，新增单格 INTERACT REGION，E/ONCE/ALL/LOOT，金疮药1、银两0、无钥匙、无额外旗标或剧情条件，空箱保留。正式 v21，仅 manifest/章配置/M05 地图三处生产资源变更；20文件完整冻结 v20 原 Git blob，保留既有历史与现行回归，新增3项预计570（265 core、305 gdx）。实际 FULL PR/main 后方可工程完成；#124 保持 open，实际 GPU/玩家仍待集中，正式美术、#122、参战剧情、第二章、RC2 不改。 [设计](design/f10-06e-formal-chest.md)。

## 最新交接 · F10.09B 工程完成，18站集中试玩延后

F10.09B [PR #182](https://github.com/valuetodays/rpg-next/pull/182) / [PR CI #574](https://github.com/valuetodays/rpg-next/actions/runs/51793941223) / [main CI #575](https://github.com/valuetodays/rpg-next/actions/runs/51794523366) FULL SUCCESS；工程 main `c0c1deaf6bff09feb9a94abff3623863b64d685e`。重新下载两次完整 XML（artifact 17851009850 / 17852430889）及 audit（17851739487 / 17852730261），ZIP CRC 正常，实际均567/567（265 core、302 gdx），0 failure/error/skip；DialogueIconTest 4/4、UiRichTextTest 4/4、StoryContentBundleTest 9/9、DebugRoomStationsTest 21/21、DebugRoomIsolationTest 4/4、ChapterOnePlaythroughTest 32/32。PR checkout `f7e27712d14b98d59df48666f8685fa417d55026`、head `758bc08624422a6a02c6b767e79fa3dd56d6ad4c`、base `e97f0000ad51e865bb471e2855b8fdfd934bffc3`，main checkout 与工程 SHA 一致。两份 audit FULL、plan/docs/windows/delivery success、五阶段 success、errors=[]、desktop BLOCKED_ENVIRONMENT。[实际证据](https://github.com/valuetodays/rpg-next/pull/182#issuecomment-8067935469)。

正式 v20、正式剧情/存档不变；独立 debug-room-f10-09b（18站，29×10），新增对白图标站 (26,1)，原17站保留。已有 Windows 实机冒烟 PASS 仅覆盖旧 SHA `75ee1144d54fe450d20ec830eca3e3e92bec3a83` 的553项；最新 SHA 的本地工程、GPU图标实际渲染及人工集中试玩仍 NOT_TESTED/DEFERRED。本轮重新核查 #118–134/#152 共18个反馈 Issue 均 open，不关闭。F10 当前获授权工程批次完成；正式宝箱位置/奖励/数量/钥匙、#122、正式参战剧情接入、正式美术/音效、第二章、RC2、第一章冻结均待决定或验收；不擅自启动。 [最新固定验收命令及18站矩阵](design/f10-consolidated-playtest-regression.md)。

## 最新交接 · 历史候选 · F10.09B 对白行内图标

当前工程基线 `3886ff0fb7cc35bb18b2c774d28267fcad800a5d`，PR #180 / Main CI #571 FULL SUCCESS，实际 561/561（265 core、296 gdx），0 failure/error/skip；文档 main `e97f0000ad51e865bb471e2855b8fdfd934bffc3`，CI #572/#573 DOCS SUCCESS。用户本轮明确同意继续此前暂缓的 F10.09B。

F10.09B 候选仅 SAY 正文支持 `<icon:coin>`、`<icon:medicine>`、`<icon:quest>`，三种程序生成的独立纹理占位，沿用 GlyphLayout 同一排版和已有颜色，未知/不完整/内部保留字符拒绝；不依赖 emoji 或正式美术。仅需要图标时增加 StoryFont owning texture page，DPI 重建及退出随 font 释放；调试包增加(26,1)对白图标站，原17站不动，正式 v20 与剧情/存档不变。保留561项，新增6项预计567（265 core、302 gdx），待 FULL PR/main，实际桌面待集中验收；其它暂缓范围不改，反馈 Issue 不关闭。 [设计](design/f10-09b-inline-dialogue-icons.md)。

## 最新交接 · F10.10A/B 工程完成，集中试玩延后

F10.10B [PR #180](https://github.com/valuetodays/rpg-next/pull/180) / [PR CI #570](https://github.com/valuetodays/rpg-next/actions/runs/51790074423) / [main CI #571](https://github.com/valuetodays/rpg-next/actions/runs/51790605675) FULL SUCCESS，工程 main `3886ff0fb7cc35bb18b2c774d28267fcad800a5d`，实际 XML 两次均561/561（265 core、296 gdx），0 failure/error/skip，RestrictedBattleScenarioTest 6/6、DebugRoomStationsTest 20/20、DebugRoomIsolationTest 4/4、ChapterOnePlaythroughTest 32/32。audit errors=[]、五阶段 success、desktop BLOCKED_ENVIRONMENT。[实际证据](https://github.com/valuetodays/rpg-next/pull/180#issuecomment-8067286470)。重新下载 Main #571 XML artifact 17850288072、audit artifact 17850882023 核对一致。

正式内容 v20、独立调试包 debug-room-f10-10b（17站），原 Windows 实机冒烟 PASS 仅对应旧 SHA `75ee1144d54fe450d20ec830eca3e3e92bec3a83`，新工程 SHA 的本地工程、桌面实机及人工集中试玩仍 NOT_TESTED/DEFERRED。实际复查 #118–134/#152 共18个 Issue 均 open；不关闭。已授权 F10 批次工程完成，无须逐项人工门禁；不擅自实施仍待决的正式宝箱、F10.09B、#122、正式参战限制剧情接入、正式美术/音效、第二章、RC2 或第一章冻结。 [集中验收与最新固定命令](design/f10-consolidated-playtest-regression.md)。

## 最新交接 · F10.10B 调试小屋候选

F10.10A [PR #179](https://github.com/valuetodays/rpg-next/pull/179) / [PR CI #567](https://github.com/valuetodays/rpg-next/actions/runs/51780375904) / [main CI #568](https://github.com/valuetodays/rpg-next/actions/runs/51780872186) FULL SUCCESS；main `b246252d3518c1a5e20c5d9581a580286f736127`，两次实际 XML 558/558（264 core、294 gdx），0 failure/error/skip，audit errors=[]、desktop BLOCKED_ENVIRONMENT。[实际证据](https://github.com/valuetodays/rpg-next/pull/179#issuecomment-8065345381)。本轮重新下载 Main #568 XML 与 audit，核对 checkout、FULL 和五阶段成功。

F10.10B 候选：仅新增非逃跑 REGION 单一 PLAYER 首动作 BATTLE 使用 excluded 的通用入口，逃跑仍严格 ENTER；原14调试站不动，DEBUG_ROOM 扩为29×10、revision debug-room-f10-10b；新增入队、单人参战、全员参战三站，真实 E、相同 ambush、胜利/无资格拒绝、重复、磁盘恢复、R 隔离；正式 v20、剧情与存档格式不改。保留558项、新增3项（预计561：265 core、296 gdx），待 FULL PR/main；#152 及原反馈保持开放，实际试玩待集中。F10.09B、#122、正式美术、第二章、RC2 暂缓。 [设计](design/f10-10b-debug-room-battle-participation.md)。

## 最新交接 · F10.10A 候选、人工试玩延后

2026-12-25 用户表示目前没有时间试玩，要求先记录并继续一批功能。F10 工程验收仍 PASS（固定 `75ee1144d54fe450d20ec830eca3e3e92bec3a83`、553/553、35 policy、真实桌面冒烟 PASS；[PR #178](https://github.com/valuetodays/rpg-next/pull/178) / CI #564/#565 DOCS SUCCESS），人工矩阵保持 NOT_TESTED/DEFERRED，反馈 Issue 不关闭。新批次优先 F10.10A 单场参战资格隔离引擎候选：BATTLE 可选 excluded，限定非主角在队永久 ID；只影响该次战斗快照，未参战无 XP/HP/MP/装备/持久状态变化；胜利、逃跑和拒绝不引入跨场标记，原 defeat 仍返回标题。正式 v20、存档格式、剧情、美术、第二章、RC2 不改；F10.09B 与 #122 暂缓。预计新增5项 JUnit（558：264 core、294 gdx），待 FULL PR/main，B 后续独立调试房。 [设计](design/f10-10-story-battle-participation.md)。

## 最新交接 · F10 Windows 本地工程验收通过

F10 Windows 本地完整工程验收 PASS（精确工程 SHA `75ee1144d54fe450d20ec830eca3e3e92bec3a83`）：2026-12-25 18:11:29–18:13:27 +08:00，117.382s，实际 JUnit 553/553（259 core、294 gdx），0 failure/error/skip，35 policy PASS，全部七阶段 exit 0，FULL scope/docs errors=[]，真实 Windows 桌面 PASS（空格/中文路径、8 张 1280×720 PNG、RTX 3070、OpenAL ASSETS_READY、合成输入、隔离存档往返），内容/native/E05 更新及回退 PASS。本人实际试玩、音频听感、功能 UI 细节仍未验收；下一步同一 worktree 先调试小屋再正式第一章。#118–134/#152 保持开放；F10.09B、F10.10、#122、正式美术、第二章、RC2、冻结暂缓。 [证据及试玩矩阵](design/f10-consolidated-playtest-regression.md)。

## 最新交接 · F10 集中验收

F10.08B [PR #176](https://github.com/valuetodays/rpg-next/pull/176) / [PR CI #560](https://github.com/valuetodays/rpg-next/actions/runs/51763042918) / [main CI #561](https://github.com/valuetodays/rpg-next/actions/runs/51764117138) FULL SUCCESS，main `75ee1144d54fe450d20ec830eca3e3e92bec3a83`，实际 XML 两次均553/553（259 core、294 gdx），0 failure/error/skip，ChapterOnePlaythroughTest 32/32、DebugRoomStationsTest 18/18、DebugRoomIsolationTest 4/4，audit errors=[]、desktop BLOCKED_ENVIRONMENT。[证据](https://github.com/valuetodays/rpg-next/pull/176#issuecomment-8062537749)。F10.08A/B 工程完成，正式 v20 不变。 下一步按 F10 正式计划集中本地工程验证、独立调试小屋和正式第一章实机验收，所有 #118–134/#152 仍 open。正式宝箱方案、F10.09B、F10.10、#122、正式美术、第二章、RC2 和最终冻结暂缓。 [验收计划](design/f10-consolidated-playtest-regression.md)。

## 最新交接 · F10.08B 调试小屋选择样板

F10.08A [PR #175](https://github.com/valuetodays/rpg-next/pull/175) / [PR CI #558](https://github.com/valuetodays/rpg-next/actions/runs/51761008447) / [main CI #559](https://github.com/valuetodays/rpg-next/actions/runs/51762211259) FULL SUCCESS，main `5c3bc93ab55f8b6faaf6b6d869040254925942f5`，实际 XML 两次均551/551（259 core、292 gdx），0 failure/error/skip，audit errors=[]、desktop BLOCKED_ENVIRONMENT。[证据](https://github.com/valuetodays/rpg-next/pull/175#issuecomment-8062221128)。 B 候选：test-only DEBUG_ROOM 独立 revision debug-room-f10-08b，20×10→23×10，原12站坐标/规则保留，(20,1) 两项猜物（先普通对白）、(20,7) 四项选择，两者 ONCE/ALL，真实输入与分支/共同尾段、Esc不消费、重复 rearm、真实磁盘读档/回档与整会话 R 重置；旗标只属调试包，正式 v20/生产 Java/CI/Ruleset 不改。保留551项并新增2项（预计553：259 core、294 gdx），原站点及隔离回归加强；待 FULL PR/main。实际桌面、#131/#132 等仍待集中实机验收，不关 Issue；F10.09B、F10.10、#122、正式美术、第二章、RC2 暂缓。 [设计](design/f10-08b-debug-room-dialogue-choices.md)。

## 最新交接 · F10.08A 简单对话选择

F10.07B2b2 [PR #174](https://github.com/valuetodays/rpg-next/pull/174) / [PR CI #556](https://github.com/valuetodays/rpg-next/actions/runs/51757596927) / [main CI #557](https://github.com/valuetodays/rpg-next/actions/runs/51759871426) FULL SUCCESS，main `dc031d30e934eb099693e787ce81993e8c09f342`，实际 XML 两次均546/546（255 core、291 gdx），0 failure/error/skip，EquipmentShopInteriorCandidateTest 8/8、EquipmentShopPlaythroughTest 2/2，audit errors=[]、desktop BLOCKED_ENVIRONMENT。[证据](https://github.com/valuetodays/rpg-next/pull/174#issuecomment-8061831379)。正式 v20 工程完成，不保证新档回退 v19；保留原档。 F10.08A 候选：外置 CHOICE 2–4 稳定 ID/短标签，单层每项1–16条普通 SAY/WAIT/SET_FLAG，前缀仅无副作用对白/等待，分支后汇合有限共同动作；沿用原 scheduler/输入/完成键，不另建解释器、不改存档 schema。方向键新边沿、确认与取消互斥（导航优先），只一次展开选中分支，Esc 不消费 ONCE；旧 CONFIRM 不变。真实 StoryGame 面板及 StoryFont 全选项字形收集。保留546项，新增5项（预计551：259 core、292 gdx），待 FULL PR/main；B 再接调试小屋、实际包/磁盘存读档回归。正式 v20 资源、剧本、CI、Ruleset 不改。#131 等不关闭；F10.09B、F10.10、#122、正式美术、第二章、RC2 暂缓。 [设计](design/f10-08a-dialogue-choice.md)。

## 最新交接 · F10.07B2b2 装备铺正式迁移

F10.07B2b1 [PR #173](https://github.com/valuetodays/rpg-next/pull/173) / [PR CI #554](https://github.com/valuetodays/rpg-next/actions/runs/51755029665) / [main CI #555](https://github.com/valuetodays/rpg-next/actions/runs/51756442647) FULL SUCCESS，main `fb6930d4893dcdb73b205da91acf248566cd81a4`，实际 XML 两次均544/544（255 core、289 gdx），0 failure/error/skip，audit errors=[]、desktop BLOCKED_ENVIRONMENT。[PR 证据](https://github.com/valuetodays/rpg-next/pull/173#issuecomment-8061192018)。B2b2 正式 v20 候选：原样采用 B1 的 M01/M09/art，manifest revision v20，章配置仅在 B1 上追加 B2a 迁移规则；M01 露天柜台退役，M09 室内独立交易、门与朝向不变，原台词/价格/任务保留。历史 v19 快照不变，现行地图、门、商店、整章回归更新，保留544旧测试并新增2项（预计546，255 core/291 gdx），真实安装/旧档正向迁移/新档重读/原档回退/不相关地图兼容/错误锚点拒绝。生产 Java、CI、Ruleset 不变；待 FULL PR/main，不保证 v20 新档反向读取 v19，保留更新前存档；实际桌面待集中验收，#121 等不关闭。F10.09B、F10.10、#122、正式美术、第二章、RC2 暂缓。 [设计](design/f10-07b2b2-formal-equipment-shop.md)。

## 最新交接 · F10.07B2b1 冻结 v19 回归包

F10.07B2a [PR #172](https://github.com/valuetodays/rpg-next/pull/172) / [PR CI #552](https://github.com/valuetodays/rpg-next/actions/runs/51752051625) / [main CI #553](https://github.com/valuetodays/rpg-next/actions/runs/51753795062) FULL SUCCESS，main `db88f9646a324bba2525ca05c69db9faa3fe7402`，两次实际 XML 均542/542（255 core、287 gdx），0 failure/error/skip；EquipmentShopInteriorCandidateTest 6/6，audit errors=[]、desktop BLOCKED_ENVIRONMENT。[证据](https://github.com/valuetodays/rpg-next/pull/172#issuecomment-8060905449)。B2b1 候选冻结正式 v19 完整19个 manifest 文件的原 Git blob（包括图块/人物占位 PNG），只在 gdx 测试资源中；HistoricalV19 不回退当前资源，历史 B1/B2a、A2/A3/A4/A4b、规则/旧安装回归改用固定包，原断言保留。新增2项（预计544，core255/gdx289），检查全部 blob 指纹、真实安装及当前 v19 字节同一性。不改生产资源、生产 Java、CI；FULL PR/main 通过后 B2b2 才升级正式 v20、调整受影响的现行商店/门/地图/整章测试并增加 v20 回归。仍待真实桌面验收，#121 等不关闭；F10.09B、F10.10、#122、正式美术、第二章、RC2 暂缓。 [设计](design/f10-07b2b1-frozen-v19-regression-pack.md)。

## 最新交接 · F10.07B2a 固定 NPC 存档迁移

F10.07B1 [PR #171](https://github.com/valuetodays/rpg-next/pull/171) / [PR CI #549](https://github.com/valuetodays/rpg-next/actions/runs/51740163503) / [main CI #550](https://github.com/valuetodays/rpg-next/actions/runs/51745482665) FULL SUCCESS，main `8889555c2c9ca4afd2e66570586b269b101bb524`，两次实际 XML 均539/539（255 core、284 gdx），0 failure/error/skip，EquipmentShopInteriorCandidateTest 3/3，audit errors=[]、desktop BLOCKED_ENVIRONMENT。[证据](https://github.com/valuetodays/rpg-next/pull/171#issuecomment-8059855988)。 B2a 隔离候选：可选外置固定本地 NPC 迁移规则，专门识别旧 M01 equipment_vendor (31,13) 并仅移除其位置/朝向，校验旧完整占用及原3格柜台、目标 M09 固定唯一 NPC；剩余存档继续原严格 restore。无规则原有拒绝行为不变，存档格式4不变、无版本来源证明、无需手改档，旧档原文件不改。正式 v19 不变；保留539旧测试，新增3项（预计542）；待 FULL PR/main 后 B2b 正式迁移。反向读取新 M01/M09 档不保证兼容，保留更新前存档；真实桌面待集中验收。F10.09B、F10.10、#122、正式美术、第二章、RC2 暂缓，不关闭反馈。 [设计](design/f10-07b2a-static-npc-save-relocation.md)。

## 最新交接 · F10.07B1 装备铺隔离候选

F10.07A4b [PR #170](https://github.com/valuetodays/rpg-next/pull/170) / [PR CI #547](https://github.com/valuetodays/rpg-next/actions/runs/51733397598) / [main CI #548](https://github.com/valuetodays/rpg-next/actions/runs/51733941125) FULL SUCCESS，main `aaa3353c68e448c5b6a4a52eafd0d6e8adc50d4e`，实际 XML 两次均536/536（255 core、281 gdx），0 failure/error/skip；VillageLivingSpaceMigrationTest 2/2，audit errors=[]、desktop BLOCKED_ENVIRONMENT。[证据](https://github.com/valuetodays/rpg-next/pull/170#issuecomment-8058408188)。 B1 隔离候选：M01 东南既有建筑西侧单格门 (34,8)、回村 (33,8) LEFT，M09 10×8 独立室内入口 (1,3)、落点 (2,3) RIGHT。原露天3格柜台移除，不新增室外阻挡；同一 equipment_vendor、equipment_shop 与原台词/价格迁至室内，柜台 (5..7,4)、唯一交易 (6,4)、掌柜 (6,5)；墙侧三处剑/刀/甲陈列占位无交互。正式 v19 完全不动，零生产 Java/CI 变更，保留536旧测试、预计新增3项（539），含旧 M01 存档角色不匹配安全拒绝与原版本回退；正式迁移前须决定/验证旧档策略，不放宽校验。待 FULL PR/main；不把占位当真实武器图、不关闭反馈。F10.09B、F10.10、#122、正式美术、第二章、RC2 暂缓。 [设计](design/f10-07b1-equipment-shop-interior.md)。

## 最新交接 · F10.07A4b 村落零新增碰撞正式迁移

F10.07A4 [PR #169](https://github.com/valuetodays/rpg-next/pull/169) / [PR CI #545](https://github.com/valuetodays/rpg-next/actions/runs/51732084065) / [main CI #546](https://github.com/valuetodays/rpg-next/actions/runs/51732644418) FULL SUCCESS，main `40eb2c40c08da36730e41726a84a0f07f404f470`，两次实际 XML 均534/534（255 core、279 gdx），0 failure/error/skip，VillageLivingSpaceCandidateTest 3/3，audit errors=[]、desktop BLOCKED_ENVIRONMENT。[合并后证据](https://github.com/valuetodays/rpg-next/pull/169#issuecomment-8057327229)。 A4b 正式 v19 候选：不采用 A4 新增12阻挡格方案，改利用西南原民居东侧 (7,6..9) 及四处既有外墙，32个 Entities 格（均原阻挡），零新增阻挡/零可达变化、所有对象层及其他资源/事件/朝向/经济不变。保留 A4 fixture、v17/v18 历史资源及全部534旧测试，新增2项（预计536）验证正式包逐格、原12格的真实 v18 磁盘存档逐个加载 v19、回退及再激活，不放宽恢复校验。周师傅站位不动，归属仍为作者外观规划，未实现可进室内或玩家可识别房主标识，实际视觉待集中验收。零生产 Java/CI 改动。待 FULL PR/main 后 F10.07B；#133/#125/#121/#123/#124/#132 不关闭，F10.09B、F10.10、#122、正式美术、第二章、RC2 暂缓。 [设计](design/f10-07a4b-formal-living-space.md)。

## 最新交接 · F10.07A4 村落生活空间隔离候选

F10.07A3 [PR #168](https://github.com/valuetodays/rpg-next/pull/168) / [PR CI #543](https://github.com/valuetodays/rpg-next/actions/runs/51730158846) / [main CI #544](https://github.com/valuetodays/rpg-next/actions/runs/51730764981) FULL SUCCESS，main `7d85b91af3a4afde8bb6ce90fb3fd28e57c14d1c`，实际 XML 两次均531/531（255 core、276 gdx），0 failure/error/skip，NaturalBoundaryCandidateTest 6/6，audit errors=[]，desktop BLOCKED_ENVIRONMENT。[合并后证据](https://github.com/valuetodays/rpg-next/pull/168#issuecomment-8057091608)。 A4 隔离 M01 候选：西岸南侧 (19..22,8..10) 4×3 周师傅居所兼修补空间，(23,8..12) 可走生活小路，四处既有民居外墙/窗占位；新增12格阻挡，静态可达1110→1098（仅扣除建筑12格），原门/演员/脚本/经济、M08 和正式 v18 不变。保留531旧测试、新增3项（预计534），待 FULL PR/main；旧存档若位于新增占地则有兼容风险，正式迁移前须处理，不宣称已兼容。外观占位，归属为此候选作者设计，非正式可进室内或真实视觉验收。#133/#125/#121/#123/#124/#132 仍开放；F10.09B、F10.10、#122、正式美术、第二章、RC2 暂缓。 [设计](design/f10-07a4-village-living-space-candidate.md)。

## 最新交接 · F10.07A3 正式自然边界

F10.07A2 [PR #167](https://github.com/valuetodays/rpg-next/pull/167) / [PR CI #541](https://github.com/valuetodays/rpg-next/actions/runs/51728664086) / [main CI #542](https://github.com/valuetodays/rpg-next/actions/runs/51729099611) FULL SUCCESS，main `8cace76a295bff0f3f4b896dc317d64aa6befd51`，实际 XML 两次 529/529（255 core、274 gdx），0 failure/error/skip；NaturalBoundaryCandidateTest 4/4，audit errors=[]、desktop BLOCKED_ENVIRONMENT。[证据](https://github.com/valuetodays/rpg-next/pull/167#issuecomment-8056777751)。 A3 正式候选 v18：将 A2 两张已通过 TMJ 精确复制至正式路径，只改视觉图层与 manifest revision，完整碰撞/对象层/可达/剧情/门守卫均不改；保留 A2 fixture 与 v17 两张原样 fixture，旧四项继续验证；新增正式安装同字节/接缝/空间、真实原门往返及 v18→v17→v18 存档切换回归两项（预计531，255 core/276 gdx）。零生产 Java、新美术及 CI 变化，待 FULL PR/main。保留图内传送点、边缘仍自然阻挡；道路底层对齐不代表真正开放无缝道路或半树像素，实际桌面待集中验收。#125/#133/#121/#123/#124/#132 仍开放；A4 生活空间外观候选后续，F10.09B、F10.10、#122、正式美术、第二章、RC2 暂缓。 [设计](design/f10-07a3-formal-natural-boundary.md)。

## 最新交接 · F10.07A2 自然边界隔离候选

F10.07A1 [PR #166](https://github.com/valuetodays/rpg-next/pull/166) / [PR CI #539](https://github.com/valuetodays/rpg-next/actions/runs/51727296973) / [main CI #540](https://github.com/valuetodays/rpg-next/actions/runs/51727431613) DOCS SUCCESS，main `e04a40d172b882b4fac49d3902b492fc159d6cfa`，audit errors=[]，[证据](https://github.com/valuetodays/rpg-next/pull/166#issuecomment-8056391795)。纯文档未新跑 JUnit，工程基线 PR #165 / CI #537/#538 FULL 实际 525/525（255 core、270 gdx）零 failure/error/skip，desktop BLOCKED_ENVIRONMENT。 A2 隔离候选：两张 test TMJ 边界绘制既有水/树干占位，M01/M04 裸阻挡边界 150/105→0，原碰撞、地图尺寸、全部对象层、正式 v17 完全不变；以世界偏移 (48,3) 匹配 28 行底层水岸/道路/森林，以及同一 grove 双片段、可走树冠；原触碰入口、锁定对白、方向、真实步行及磁盘恢复回归。候选仍保留整条边界碰撞（接缝道路底层匹配但被树林遮挡，不宣称真正可走边缘路或实际半树图片），后续 A3 需确认入口与视觉方案。新增4 gdx（预计529），零生产 Java/资源，待 FULL PR/main。#125/#133/#121/#123/#124/#132 仍开放，F10.09B、F10.10、#122、正式美术、第二章、RC2 暂缓。 [设计](design/f10-07a2-natural-boundary-candidate.md)。

## 最新交接 · F10.07A1 空间审计

F10.06D [PR #165](https://github.com/valuetodays/rpg-next/pull/165) / [PR CI #537](https://github.com/valuetodays/rpg-next/actions/runs/51722812855) / [main CI #538](https://github.com/valuetodays/rpg-next/actions/runs/51726704016) FULL SUCCESS，main `54069170a1cdd407b78a58888bf5e58ea619d66c`；实际 XML 两次均 525/525（255 core、270 gdx），0 failure/error/skip，audit errors=[]，desktop BLOCKED_ENVIRONMENT。[证据](https://github.com/valuetodays/rpg-next/pull/165#issuecomment-8056340002)。 F10.07A1 纯文档：正式7图静态碰撞/可达/边界审计，M01/M04 150/105 个边界阻挡格仅有基础地面；地理接缝候选 M04 原点 (48,3)，单格门守卫保留；常住/经营/来客空间规划及 A2/A3/A4/B 分批。[设计](design/f10-07a1-map-spatial-audit.md)。零生产资源/Java/测试变化，待 DOCS PR/main；A2 才隔离资源+自动化，正式 v17 仍不变。#125/#133/#121 与 #123/#124/#132 保持开放；F10.09B、F10.10、#122、正式美术、第二章、RC2 暂缓。

## 最新交接 · F10.06D 调试小屋物件

F10.06C [PR #164](https://github.com/valuetodays/rpg-next/pull/164) / [PR CI #535](https://github.com/valuetodays/rpg-next/actions/runs/51718855075) / [main CI #536](https://github.com/valuetodays/rpg-next/actions/runs/51719308535) FULL SUCCESS，main `c00b1c4fd814383783eb53aaba4365dd7241dad2`；实际 XML 两次均 523/523（255 core、268 gdx），0 failure/error/skip，audit errors=[]，desktop BLOCKED_ENVIRONMENT。[证据](https://github.com/valuetodays/rpg-next/pull/164#issuecomment-8055115066)。 D 候选：调试包 revision debug-room-f10-06d，原 12 站点中 gain_item 普通物件、chest/batch_receipts CHEST，保持原地图、奖励和隔离重触发；真实 ONCE、磁盘存读档、容量失败与重试、正式隔离回归，保留523项并新增2项（预计525）。零生产 Java/资源改动，正式 v17 不变；待 FULL PR/main 和集中桌面视觉验收。#123/#124/#132 仍开放，正式宝箱位置/数量/奖励待决；随后 F10.07A 先空间审计与规划。F10.09B、F10.10、#122、正式美术、第二章、RC2 暂缓。 [设计](design/f10-06d-debug-room-map-objects.md)。

## 最新交接 · F10.06C 隔离宝箱生命周期

F10.06B [PR #163](https://github.com/valuetodays/rpg-next/pull/163) / [PR CI #533](https://github.com/valuetodays/rpg-next/actions/runs/51713981182) / [main CI #534](https://github.com/valuetodays/rpg-next/actions/runs/51714490239) FULL SUCCESS，main `1123d4d3d0fe20d3b435d63f4328960f78cf2337`；实际 XML 两次均 518/518（253 core、265 gdx），0 failure/error/skip，audit errors=[]，desktop BLOCKED_ENVIRONMENT。[证据](https://github.com/valuetodays/rpg-next/pull/163#issuecomment-8054310546)。C 候选：通用物件 kind=CHEST、可选 openedImage，绑定唯一单格 ONCE LOOT，成功后保留空箱外观，复用 completedOnce、奖励原子事务和已有提示；无独立存档字段。旧 LOOT/药草语义不变，正式 v17 零资源改动；新增5项（预计523），待 FULL PR/main。#124 正式宝箱位置/数量/奖励待决，#123/#124 仍开放；D 调试小屋后续，F10.09B、F10.10、#122、正式美术、第二章、RC2 暂缓。 [设计](design/f10-06c-chest-object-lifecycle.md)。

## 最新交接 · F10.06B 正式白沿草地图物件

F10.06A [PR #162](https://github.com/valuetodays/rpg-next/pull/162) / [PR CI #530](https://github.com/valuetodays/rpg-next/actions/runs/51711148739) / [main CI #531](https://github.com/valuetodays/rpg-next/actions/runs/51711601916) FULL SUCCESS，main `30f595162e4bf2c0ceaace80fd318006edf8ee95`；实际 XML 两次均 517/517（253 core、264 gdx），0 failure/error/skip，audit errors=[]，desktop BLOCKED_ENVIRONMENT。[证据](https://github.com/valuetodays/rpg-next/pull/162#issuecomment-8053868498)。F10.06B 正式 v17 候选：M04 (17,8) 白沿草物件绑定现有 q02_collect，复用原任务、队伍、完成与保存状态，显示单格物件及既有 SIDE 标记，采集成功立即消失；占位样式、不制作正式草药图。零生产 Java、零地图/剧情事件改动，保留517旧测试，再新增1项（预计518）并增强缺队员及旧无物件配置回归。待 FULL PR/main。#123 保留实机验收，#124 C 隔离宝箱，D 调试小屋；正式奖励待决。F10.09B、F10.10、#122、正式美术、第二章、RC2 暂缓。 [设计](design/f10-06b-formal-herb-object.md)。

## 最新交接 · F10.06A 通用地图物件生命周期

F10.05B2 [PR #161](https://github.com/valuetodays/rpg-next/pull/161) / [PR CI #528](https://github.com/valuetodays/rpg-next/actions/runs/51708830927) / [main CI #529](https://github.com/valuetodays/rpg-next/actions/runs/51709220279) FULL SUCCESS，main `be2d89c7b011d314b23933e7c97051c31e0e0a94`；实际 XML 两次均 513/513（251 core、262 gdx），0 failure/error/skip，audit errors=[]，desktop BLOCKED_ENVIRONMENT。[证据](https://github.com/valuetodays/rpg-next/pull/161#issuecomment-8053473904)。F10.06A 候选：外置地图物件、地图局部 ID/固定锚点/可选静态图像、MAP 碰撞策略；复用 ONCE REGION 事件非空间资格及成功完成状态，纯装饰可用旗标；不另建存档状态，不改正式 v16、剧情、奖励。保留513旧测试，新增4项（预计517），待 FULL PR/main。B 接入正式白沿草，C 隔离宝箱，D 调试小屋；#123/#124 保留，正式奖励待决。F10.09B、F10.10、#122、正式美术、第二章、RC2 暂缓。 [设计](design/f10-06a-map-object-lifecycle.md)。

## 最新交接 · F10.05B2 正式任务标识

F10.05B1 [PR #160](https://github.com/valuetodays/rpg-next/pull/160) / [PR CI #525](https://github.com/valuetodays/rpg-next/actions/runs/51705965160) / [main CI #526](https://github.com/valuetodays/rpg-next/actions/runs/51706523930) FULL SUCCESS，main `6c594c5290273722e05db82b418b39516b642adf`；实际 XML 两次均509/509（249 core、260 gdx），0 failure/error/skip，audit errors=[]、desktop BLOCKED_ENVIRONMENT。[合并后证据](https://github.com/valuetodays/rpg-next/pull/160#issuecomment-8052999038)。B2 正式 v16 候选：事件可选 taskHint（MAIN/SIDE/DISCOVERY），39 个显式标记，复用 B1 真实资格、单个固定合法锚点、独立 E 准备状态；HUD 菱形/三角/圆点及图例，保留六芒星与交易、旧资源无标识时保留旧调查 UI。原剧情/地图/存档不改；保留509旧测试，新增4项（预计513），加强 Q02 真实回归，待 FULL PR/main。#120/#126 保留实机集中验收；F10.09B、F10.10、#122、正式美术、第二章、RC2 暂缓。 [设计](design/f10-05b2-formal-task-markers.md)。

## 最新交接 · F10.05B1 通用交互资格投影

F10.05A2 [PR #159](https://github.com/valuetodays/rpg-next/pull/159) / [PR CI #523](https://github.com/valuetodays/rpg-next/actions/runs/51703959822) / [main CI #524](https://github.com/valuetodays/rpg-next/actions/runs/51704373308) FULL SUCCESS，main `41fcda74aad5d7a98948a09fb1ba80ffa15084a4`；实际 XML 两次均 506/506（247 core、259 gdx），0 failure/error/skip，audit errors=[]、desktop BLOCKED_ENVIRONMENT。B1 候选：统一商店和显式任务事件的只读交互目标投影，真实 NPC 优先级、重复/资源/空间守卫、当前面向、动态占用；保持调度区域队列语义，保留旧 HUD 和调查 API、正式 v15 不变。新增3项回归（预计509），待 FULL PR/main；B2 再接入正式主支线与传送图标。#120/#126 不关闭；F10.09B、F10.10、#122、正式美术、第二章、RC2 暂缓。 [设计](design/f10-05b1-interaction-target-projection.md)。

## 最新交接 · F10.05A2 正式单格交易柜台

F10.05A1 [PR #158](https://github.com/valuetodays/rpg-next/pull/158) / [PR CI #520](https://github.com/valuetodays/rpg-next/actions/runs/51701672872) / [main CI #521](https://github.com/valuetodays/rpg-next/actions/runs/51702100046) FULL SUCCESS，main `1df848f4a7e222fab2c1012b3138e6c125258d05`；实际 XML 两次均504/504（247 core、257 gdx），0 failure/error/skip，audit errors=[]、desktop BLOCKED_ENVIRONMENT。A2 正式 v15 候选，M01 (31,12) 与 M03 (14,9) 单格交易；M03 顾客侧前排中心开凹位 (14,8)，经营者原坐标 (14,10) 不变。主线左列、右列加原右端列，6 格不减；Q02 两个区域及实际接近路径原样，事件/台词/价格/守卫不改，零生产 Java。保留504旧测试（A1 多格用隔离实包），新增2项真实回归（预计506），待 FULL PR/main。#120 实机仍待集中验收，不关闭。F10.09B、F10.10、#122、正式美术、第二章、RC2 暂缓。 [设计](design/f10-05a2-single-cell-shop-counters.md)。

## 最新交接 · F10.05A1 商店固定标签

F10.04C [PR #157](https://github.com/valuetodays/rpg-next/pull/157) / [PR CI #517](https://github.com/valuetodays/rpg-next/actions/runs/51699568189) / [main CI #518](https://github.com/valuetodays/rpg-next/actions/runs/51700124988) FULL SUCCESS，main `d73d9f8cf4d795b63afeb258ad6336fc37275919`；实际 XML 502/502（246 core、256 gdx），0 failure/error/skip，audit errors=[]、desktop BLOCKED_ENVIRONMENT。F10.05A1 候选将商店固定标签与动态合法目标、即时 E 交易分离；静态可接近目标中心及确定性平局规则，原 EventMatcher 资格/优先级不变。正式 v14、地图/剧情/价格不变，新增两项回归（预计504），待 FULL PR/main。A2 再迁移正前方单格交易及核查主支线；#120 未关闭，实际桌面待集中验收。F10.09B、F10.10、#122、正式美术、第二章、RC2 暂缓。 [设计](design/f10-05a1-fixed-shop-marker-anchor.md)。

## 最新交接 · F10.04C 人物称谓与关系可读性

F10.04B [PR #156](https://github.com/valuetodays/rpg-next/pull/156) / [PR CI #515](https://github.com/valuetodays/rpg-next/actions/runs/51698127838) / [main CI #516](https://github.com/valuetodays/rpg-next/actions/runs/51698634751) FULL SUCCESS，main `55d3f236d3b385eecc3cb38f2e233ce979443447`；实际 XML 两次均501/501（246 core、255 gdx），零 failure/error/skip，audit errors=[]、desktop BLOCKED_ENVIRONMENT。C 正式 v14 候选：#119 纸鸢孩子展示名和九处说话人统一「爱玩的小孩子」，同步地图元数据；#134 首次提及梁平原句加入「我儿子」，保留人物、后续台词、任务守卫/物品/银两/存档，零生产 Java。保留501旧测试，新增一项资源一致性回归（预计502），加强真实 Q01 逐帧对白断言。待 FULL PR/main；实际玩家集中验收、#119/#134 不关闭；F10.09B、F10.10、#122、正式美术、第二章、RC2 继续暂缓。 [设计](design/f10-04c-character-readability.md)。

## 最新交接 · F10.04B · 老人实际归家后私下对白

F10.04A2c [PR #155](https://github.com/valuetodays/rpg-next/pull/155) / [PR CI #513](https://github.com/valuetodays/rpg-next/actions/runs/51622529497) / [main CI #514](https://github.com/valuetodays/rpg-next/actions/runs/51623079647) FULL SUCCESS，main `0349740e9813400cee5ec5ef3cccebd3b9f34cdd`；本轮重新下载实际 XML 两次各 500/500（246 core、254 gdx），0 failure/error/skip，audit errors=[]、desktop BLOCKED_ENVIRONMENT。B 正式 v13 候选：Q03 原三步走到 M01(10,10) 后先安全跨图进入 M08(1,3)，再播放原私下对白及清理，保留身份 char_g、台词、朝向、任务守卫、银两、存档结构；保留全部旧测试，新增一项非法尾段与当前版本存档重试（预计 501），待 FULL PR/main。F10.09B、F10.10、#122、正式美术、第二章、RC2 暂缓，不关闭反馈。 [设计](design/f10-04b-elder-return-before-private-dialogue.md)。

## 最新交接 · F10.04A2c 妇人正式跨图续演

F10.04A2b [PR #154](https://github.com/valuetodays/rpg-next/pull/154) / [PR CI #510](https://github.com/valuetodays/rpg-next/actions/runs/51618879479) / [main CI #511](https://github.com/valuetodays/rpg-next/actions/runs/51619600019) FULL SUCCESS，main `ae6ccafd3daa2453361b0eecb9be551a125e7ade`，实际 XML 各 500/500（246 core、254 gdx），0 failure/error/skip，audit errors=[]、desktop BLOCKED_ENVIRONMENT。A2c 正式内容 v12：妇人 char_h 绑定 M01 HOME/M03 VISIT、两端独立 passage，先实际离场再私下对白，领队作用域、既有任务守卫、原文及经济不变。保留 500 项测试（A2a 终末跨图变体单独测试，A2b 正式副本直接回归），更新原正式交付时点与门审计契约，待 FULL PR/main。F10.04B 再处理老人；F10.10、F10.09B、#122、正式美术、第二章、RC2 暂缓，不关闭反馈。 [设计](design/f10-04a2c-production-pharmacy-lifecycle.md)。

## 最新交接 · F10.04A2b 安全场景续演（隔离候选）

F10.04A2a PR #151 / [PR CI #506](https://github.com/valuetodays/rpg-next/actions/runs/51612883785) / [main CI #507](https://github.com/valuetodays/rpg-next/actions/runs/51613377602) FULL SUCCESS，495/495（243 core、252 gdx），0 failure/error/skip，audit errors=[]、desktop BLOCKED_ENVIRONMENT。F10.10 仅文档 PR #153 / main #509 DOCS SUCCESS，基线 main `5b294b356930677ecd1ef92ee0c6614fb26676ee`。A2b 显式 sceneTail=true 候选：跨图前预检后续 FACE、普通 SAY/WAIT、末尾临时 DESPAWN 与 RESTORE scope，限制不变更队伍；隔离 Q02 实际离场后私下对白，保留原台词/朝向/剧情和外层领队。新增 5 项（预计 500），旧测试不变，待 FULL PR/main。A2c 才迁移正式 v11。F10.10、F10.09B、#122、正式美术、第二章、RC2 不实施；不关闭反馈。 [A2b](design/f10-04a2b-guarded-scene-tail.md)。

## 新增待办 · F10.10 剧情临时限制参战资格（仅记录）

F10.04A2a [PR #151](https://github.com/valuetodays/rpg-next/pull/151) / [PR CI #506](https://github.com/valuetodays/rpg-next/actions/runs/51612883785) / [main CI #507](https://github.com/valuetodays/rpg-next/actions/runs/51613377602) FULL SUCCESS，main `911a22e95f62149210570a52f6cb84bae16dedca`，两次 XML 495/495（243 core、252 gdx），0 failure/error/skip、audit errors=[]、desktop BLOCKED_ENVIRONMENT；A2a 已验证 runtime M01(19,20)/M03(9,1) 独立 passage，正式 v11 未改。2026-12-24 用户追加 [#152](https://github.com/valuetodays/rpg-next/issues/152) · **F10.10 剧情临时限制参战资格**：队员仍在队伍中，但可因伤或其他剧情原因不参加某场战斗，战后可恢复资格。独立通用引擎待办，先记录、不实施；不改变当前 F10.04A2b→A2c、F10.04B/C 顺序，详细设计/实施时机另行确认。 [设计](design/f10-10-story-battle-participation.md)。

## 最新交接 · F10.04A2a 妇人双向跨图隔离候选

F10.04A1 PR #150 / [PR CI #503](https://github.com/valuetodays/rpg-next/actions/runs/51606552936) / [main CI #504](https://github.com/valuetodays/rpg-next/actions/runs/51607168702) FULL SUCCESS，main `3ea5cc5e55ce6b52c125f81f6ca9815ad7fea066`，两次 XML 492/492（243 core、249 gdx），0 failure/error/skip、audit errors=[]、desktop BLOCKED_ENVIRONMENT。A2a 先在真实外置包隔离候选绑定妇人 char_h，M01 HOME 22,20、M03 VISIT 10,7、双向独立 passage M01 19,20 / M03 9,1；保留原终结事务和对白次序，新增 3 项测试（预计 495）。不改正式 v11 或生产 Java。随后 A2b 完善离场后的朝向/伙伴清理/领队作用域，再迁移正式剧情。F10.09B、#122、正式美术、第二章、RC2 暂缓，不关闭反馈。 [A2a](design/f10-04a2a-pharmacy-customer-candidate.md)。

## 最新交接 · F10.04A1 受保护离场后的对白（候选）

F10.03B2 PR #149 / [PR CI #501](https://github.com/valuetodays/rpg-next/actions/runs/51603217306) / [main CI #502](https://github.com/valuetodays/rpg-next/actions/runs/51604061478) FULL SUCCESS，main `2bbc457a459c4c67911a6b680c84269ce4d5e723`，XML 两次 487/487（238 core、249 gdx），零 failure/error/skip，audit errors=[]，桌面 BLOCKED_ENVIRONMENT。F10.04A1 候选仅增加 opt-in NPC_CROSS_COMMIT dialogueTail=true，同一事件内原子离场后仅允许普通 SAY/WAIT，ONCE、PLAYER、ALL；保留原末尾守卫约束及 487 旧测试，新增 5 项。正式 v11 内容不变。待 FULL PR/main；A2 再解决妇人真实路线、临时领队/伙伴清理与原对白朝向后迁移。F10.09B、#122、正式美术、Chapter 02、RC2 暂缓，不关闭反馈。 [A1](design/f10-04a1-guarded-departure-dialogue.md)。

## 最新交接 · F10.03B2 老人小屋正式迁移（候选）

F10.03B1 PR #148 / [PR CI #499](https://github.com/valuetodays/rpg-next/actions/runs/51601500911) / [main CI #500](https://github.com/valuetodays/rpg-next/actions/runs/51602047445) FULL SUCCESS，main `a0997ee0d830bf3328820a6c66570e5130f96e25`，实际 XML 两次 487/487（238 core、249 gdx），零 failure/error/skip，audit errors=[]，桌面 BLOCKED_ENVIRONMENT。 B2 正式迁移 M08：触碰标记 (1,2)、玩家落点 (2,2) RIGHT、村庄落点 (9,9) LEFT、老人 passage (1,3)，正式 revision v11。保持墙体/家具/锚点/剧本/旗标/守卫，旧 487 项测试全部保留，迁移 A2b 正式包验收并保留旧墙门负面测试。待 FULL PR/main gate，最终 12 方向统一；F10.09B、#122、美术、Chapter 02、RC2 继续暂缓。 [B2](design/f10-03b2-production-elder-home-door.md)。

## 最新交接 · F10.03B1 十个正式触碰门（候选）

F10.03A2b PR #147 / [PR CI #496](https://github.com/valuetodays/rpg-next/actions/runs/51594955237) / [main CI #497](https://github.com/valuetodays/rpg-next/actions/runs/51597593274) FULL SUCCESS，main `81337bdd3d22eae86c600a6668d331b413425718`，实际 XML 两次 487/487（238 core、249 gdx；4 个新场景均通过），零 failure/error/skip，audit errors=[]，桌面 BLOCKED_ENVIRONMENT，未宣称视觉验收。 B1 先正式迁移已有十个触碰方向（客栈、药铺、河道、仓房、厨房五对），显式朝向，河道落点 (3,14) 与村庄返回落点 (43,17)，保持触发格、守卫、NPC passage 与剧情转场；正式内容 revision v10，原 487 用例均保留，更新实际契约相关断言。B2 再正式迁移 M08 两方向；F10.09B、#122、正式美术、第二章、RC2 暂缓。 [B1](design/f10-03b1-production-touch-doors.md) 待 FULL PR/main gate；不关闭反馈。

## 最新交接 · F10.03A2b 老人小屋触碰门候选

F10.09A1 PR #146 / PR CI #492 / [main CI #493](https://github.com/valuetodays/rpg-next/actions/runs/51592172382) FULL SUCCESS，main `67522b6219f2bd337f84009c5223451f1020e20c`，实际 XML 各 483/483（238 core、245 gdx），零 failure/error/skip，audit errors=[]，桌面 BLOCKED_ENVIRONMENT。箭头实机仍待集中验证。用户明确暂缓 F10.09B 对白行内图标，保留独立后续待办，不实施；恢复 F10.03A2b。 M08 隔离候选：玩家触碰 (1,2)、落点 (2,2) 朝 RIGHT；老人独立 passage (1,3)，保留 8×7 室内、3×3 外观、原对白、守卫及存档。新增四项实际外置包回归，待 FULL PR/main；正式内容不迁移。见 [A2b](design/f10-03a2b-elder-home-directed-door.md)。#122、正式美术、第二章、RC2 暂缓，不关闭反馈。

## 最新交接 · F10.09A1 箭头与用户验收（候选）

F10.09A PR #145 / [PR #490](https://github.com/valuetodays/rpg-next/actions/runs/51588279167) / [main #491](https://github.com/valuetodays/rpg-next/actions/runs/51588886212) FULL SUCCESS，main `bbf0d41d6767135c6d61fb1fed7acff9c0395569`，实际 XML 各 482/482，audit errors=[]。用户实机明确除对白行内 icon 外，属性差值颜色、商店持有、分类颜色、对白高亮均验收。新增箭头候选，统一五属性变化格式，U+2192 必需字体覆盖，新增一项回归；待 FULL PR/main 与后续实机确认。见 [A/A1](design/f10-09a-ui-color-and-dialogue-highlight.md)。F10.09B 行内图标仍待办，其余反馈不关闭；A1 后恢复 F10.03A2b。

## 最新交接 · F10.09A 追加 UI 可读性（候选）

F10.03A2a PR #144 / [PR #488](https://github.com/valuetodays/rpg-next/actions/runs/51585090728) / [main #489](https://github.com/valuetodays/rpg-next/actions/runs/51585637289) FULL SUCCESS，main `c3ff92cacb510951bafab93c704c5b1a78af8b30`，实际 XML 各 476/476、audit errors=[]、desktop BLOCKED_ENVIRONMENT。用户截图反馈装备差值、商店持有、分类颜色、对白高亮，允许独立实现。详见 [F10.09A](design/f10-09a-ui-color-and-dialogue-highlight.md)。六项新测试候选，调试小屋普通对白高亮；正式内容不改、行内图标暂缓。FULL PR/main 后恢复 F10.03A2b，不关闭反馈。

## 最新交接 · F10.03A2a 普通门朝向与占用保护（候选）

F10.03A1 PR #143 / [PR #486](https://github.com/valuetodays/rpg-next/actions/runs/51582951688) / [main #487](https://github.com/valuetodays/rpg-next/actions/runs/51583608654) FULL SUCCESS，main `f54cd36d192b492e8927a40ebfe4a735d728a0e9`，实际 XML 两次 471/471，audit errors=[]，桌面 BLOCKED_ENVIRONMENT。A2a 显式 arrivalFacing 的普通门，目标占用安全拒绝，旧剧情不变；五项新增回归候选，真实外置客栈路径，正式内容不迁移。详见 [A2a](design/f10-03a2a-directed-door-transfer.md)。待 FULL PR/main，然后 A2b 小屋隔离布局，不关闭反馈。

## 最新交接 · F10.03A1 门与传送全图盘点（候选）

F10.02A PR #142 / [PR #484](https://github.com/valuetodays/rpg-next/actions/runs/51580246106) / [main #485](https://github.com/valuetodays/rpg-next/actions/runs/51580970744) FULL SUCCESS，main `bb9bf3e7ee2e685dc9d2448425d46073b33954ce`，实际 XML 两次 468/468（235 core、233 gdx），audit errors=[]，desktop BLOCKED_ENVIRONMENT。F10.03A1 盘点 12 方向/6 对、3 剧情转场及章节出口，当前 11 ENTER/1 REGION，3/12 默认朝向合规，M08 候选格与 char_g passage 冲突；新增三项实际外置基线回归，生产不改。详见 [审计](design/f10-03a1-door-transfer-audit.md)。待 FULL PR/main 验证；F10.03A2 隔离候选后再迁移，集中实机待验收，不关闭反馈。

## 最新交接 · F10.02A 战后对白输入回归（候选）

F10.02B1 PR #141 合并 main `f79010828db9ee921d5c014bc5946d5a202e63a5`；[PR #482](https://github.com/valuetodays/rpg-next/actions/runs/51570288572) / [main #483](https://github.com/valuetodays/rpg-next/actions/runs/51570881104) FULL SUCCESS，两次实际 XML 466/466（235 core、231 gdx），零 failures/errors/skips，audit errors=[]，五阶段及 final build success；桌面 BLOCKED_ENVIRONMENT、真实叠加效果待集中试玩。首次 #481 有一项旧松键约束回归失败，已保留真实松键并重测通过，见 PR 证据。 用户授权继续测试。真实纸鸢和调试台，胜利原执行首句须清晰渲染及 E/Enter/Space 真实松开后新确认，保持原快跑/一次性/存档/败战语义。新增2项回归，见 [F10.02A](design/f10-02a-battle-return-input.md)。待 FULL PR/main；真实画面未验收，#129/#130/#132 开放。

## 最新交接 · F10.02B1 叠加反馈与短暂停顿（候选）

B3 PR #140 合并 main `6d61d70c43b4a93cd00a80c066b790c3cf0e4053`；[PR #479](https://github.com/valuetodays/rpg-next/actions/runs/51566818030) / [main #480](https://github.com/valuetodays/rpg-next/actions/runs/51567484816) FULL SUCCESS，实际 XML 各461/461（235 core、226 gdx），零 failures/errors/skips，audit errors=[]，五阶段及 final build success，桌面 BLOCKED_ENVIRONMENT。用户截图仍为此前带等级文字构建，反馈余额已41而旧消息仍称重置为1；证实串行等待是实际代码风险，未断言精确截图构建或全部原因。 3普通+1紧急同时展示，满位同项计数，不同溢出FIFO，独立2秒；地图正常回馈0.5秒输入门禁，已承诺一格完成、清缓冲、NPC/对白/商店不阻塞。5新增回归，商店预留底栏，参见 [F10.02B1](design/f10-01b-debug-room-stations.md)。FULL PR/main待核验，实际视觉未验收。F10.02A未提交，禁扩大范围。

## 最新交接 · F10.01B3 消息视觉精简（候选）

B2 PR #139 合并 main `1b02cd2a853f19e2bcc5b09d5842a0c8b535c0d1`；[PR #477](https://github.com/valuetodays/rpg-next/actions/runs/51563068789) / [main #478](https://github.com/valuetodays/rpg-next/actions/runs/51563657905) FULL SUCCESS，实际 XML 分别459/459（235 core、224 gdx），零 failures/errors/skips，audit errors=[]，五阶段及 plan/audit/build success；桌面 BLOCKED_ENVIRONMENT。用户实机截图确认装备铺 WARN 已显示，但要求取消“警告”这类等级文字。 全部分级消息去除自动等级文字，保留既有色条/文字颜色与原始正文，位置及队列不变，新增两项回归。见 [B3](design/f10-01b-debug-room-stations.md)。待 FULL PR/main gate；真实效果未核验。F10.02A 未提交，#122、正式美术、第二章、RC2 暂缓。

## 最新交接 · F10.01B2 可重复调试与通用消息基础（候选）

B1 PR #138 / PR #475 / main #476 FULL SUCCESS，main `cbd5fface5465b29bf6977dc1f049936c52d75f9`，实际 XML 455/455 两次，audit errors=[]；用户实机验证真实消费和不足。用户要求所有测试站可重复、加万两/余额1两、装备后续测试、上方 INFO/SUCCESS/WARN/ERROR 消息。B2 隔离快照重开选中 ONCE，正式规则不变；12实体台、真实装备铺与分级消息双通道，2秒候选（F10.02B 提前子项）。详细见 [B2](design/f10-01b-debug-room-stations.md)。待 FULL PR/main CI 及用户验证，F10.02A 仍未提交；#132 开放。

## 最新交接 · F10.01B1 调试台实机交互修复（候选）

F10.01B PR #137 / PR #472 / main #473 FULL SUCCESS；main `79da79650ab9eb22afe3789206a23a886dc66f07`，实际 XML 两次454/454，audit errors=[]，真实桌面 BLOCKED_ENVIRONMENT。用户反馈下排台站无法触发，截图与可走 trigger 格过冲相符。B1 九台实体碰撞及实际计数 HUD、方向键长按回归，详见 [正式设计及验收证据](design/f10-01b-debug-room-stations.md#f1001b1--实机反馈站点无法触发2026-12-24)。保留真实 E 指令和资源规则，正式内容/CI 不改；F10.02A 暂停于分析未提交，F10.02B 未开始；等准确 FULL PR/main 及用户复测。#132 开放。

## 最新交接 · F10.01B 真实功能点（待 FULL CI）

用户明确继续。F10.01A [PR #136](https://github.com/valuetodays/rpg-next/pull/136) / [PR #470](https://github.com/valuetodays/rpg-next/actions/runs/51551971724) / [main #471](https://github.com/valuetodays/rpg-next/actions/runs/51552625189) FULL SUCCESS，main `38bf2ed6146ef7252d16127d2018e2316139e1e8`；实际 XML 各447/447（235 core、212 gdx）0 failure/error/skipped，audit errors=[]，五工程阶段及 plan/audit/build success；真实桌面 BLOCKED_ENVIRONMENT。详见 [A 证据](design/f10-01a-debug-room-infrastructure.md)、[B 功能点设计](design/f10-01b-debug-room-stations.md)。9 个隔离真实功能点，DPI 与正式对齐，正式内容不变。七项新增回归候选，待 FULL PR/main CI；F10.02 未开始，不提前修改反馈时间、位置或正式内容；集中实机待验收。

## 历史交接 · F10.01A 基础设施（已通过）

用户明确恢复研发。实际 main `950bc8589fbb9eace03895f6e9827f1f17433536` / PR #135 / main #469 DOCS SUCCESS；Protect main active。详见 [F10.01A 独立调试小屋基础设施](design/f10-01a-debug-room-infrastructure.md)。独立测试类路径、唯一 DEBUG_ROOM、一次真实对白、R 重置及临时存档隔离；正式地图/资源/入口不改。待 FULL PR/main CI 和证据，F10.01B 未开始；玩家验收待集中执行。

## 历史交接 · F10 规划（已恢复 F10.01A）

用户已汇总 F09.02 实机反馈并要求先规划：17 个开放 Issue #118–134，详见 [F10 第二轮实机反馈与实施计划](design/f10-playtest-feedback-and-implementation-plan.md)。工程 v9 基线与本地自动化证据维持原记录；人工体验已发现问题，不宣称玩家通过。优先 F10.01 独立调试小屋（#132），沈柳入队（#122）暂缓。当前仅文档，等待明确启动 F10.01A；不改代码、地图、测试、正式美术或音效，不开始第二章、不发布 RC2、不冻结或关闭反馈。

## 历史交接 · F09 第一章集中综合回归

F08.03 [PR #114](https://github.com/valuetodays/rpg-next/pull/114) squash merged at `ffc78330777f5c4994dcc1c3748cc24c8d6d8f70`. [PR CI #460](https://github.com/valuetodays/rpg-next/actions/runs/51523122557) / [main CI #461](https://github.com/valuetodays/rpg-next/actions/runs/51525014481) FULL SUCCESS; downloaded actual JUnit XML each 442/442 (235 core, 207 gdx), 0 failures/errors/skips, ElderHomeIntegratedRegressionTest 2/2 each. Five stages success, audit errors=[], plan/audit/build success; exact head `181d53de445652ae774ee7fccee4e5714e94d744`, base `4421afd12b53051f462ce847cd92199c45e5d9d5`, merge preview `e492e15a7ad39a4174a010e13b4cd5f53520d4ef` rechecked before merge. [PR XML](https://github.com/valuetodays/rpg-next/actions/runs/51523122557/artifacts/17742541429), [main XML](https://github.com/valuetodays/rpg-next/actions/runs/51525014481/artifacts/17742149088). Delivery skipped by policy; actual desktop BLOCKED_ENVIRONMENT.

[F09](design/f09-consolidated-playtest-regression.md)：新增正式已安装 v9 单会话完整回归（六组反馈、七图、三支线及修补、真实存档及结章），保留生产 Java/资源和旧测试；FULL CI 已核实。F09.02 集中 Windows CI 已通过；玩家验收待执行。

F09.01 [PR #115](https://github.com/valuetodays/rpg-next/pull/115) squash merged at `2d7c150d8883debad8601bacc99e91c08ccdb174`; [PR CI #462](https://github.com/valuetodays/rpg-next/actions/runs/51525762390) and [main CI #463](https://github.com/valuetodays/rpg-next/actions/runs/51530961115) FULL SUCCESS. Downloaded actual JUnit XML each 443/443 (235 core, 208 gdx), zero failures/errors/skips; new installed-v9 one-session regression 1/1 (PR 0.525s, main 0.516s). Five stages success, audit errors=[], plan/audit/build success. Exact PR head `5e4daf76dcc1fdc2e85adc4fffa6fd614f4819df`, base `ffc78330777f5c4994dcc1c3748cc24c8d6d8f70`, preview `852c4947632175bf930cbbab9f51fc29c4ae0f6d` rechecked before merge; main audit matches exact push checkout/head/base. [PR XML](https://github.com/valuetodays/rpg-next/actions/runs/51525762390/artifacts/17743603270), [main XML](https://github.com/valuetodays/rpg-next/actions/runs/51530961115/artifacts/17745487504), [PR audit](https://github.com/valuetodays/rpg-next/actions/runs/51525762390/artifacts/17743702316), [main audit](https://github.com/valuetodays/rpg-next/actions/runs/51530961115/artifacts/17745862148). Delivery skipped by policy; actual desktop BLOCKED_ENVIRONMENT. F09.01 engineering complete; hosted desktop was blocked and F09.02 local evidence subsequently passed (see current handoff). Human player acceptance pending.

F09.02 Windows local automated evidence PASS on exact engineering SHA `2d7c150d8883debad8601bacc99e91c08ccdb174`; user ZIP `rpg-next-2d7c150d8883-20261224T071225016Z.zip`, SHA-256 `ffa2ad5aa3ae14d35e2c161fcf5d34e2b25b1a836cf39e01d0bcc39749214409`, 2026-12-24 15:12:25–15:15:24 +08:00 (179.883 s). Actual XML 443/443 (235 core, 208 gdx), zero failures/errors/skips; new consolidated test 1/1 (0.918s); five engineering stages and two supplementary scope stages exit 0, 35 policy tests PASS; FULL scope, docs errors=[]. Actual desktop PASS (spaces and Unicode paths; 8 valid PNGs, 1280×720, RTX 3070, OpenAL ASSETS_READY, synthetic input and isolated save roundtrip). Native/E05 and content rollback PASS; unchanged engine/JAR/Java hashes. LWJGL unsupported JNI and Unsafe deprecation warnings observed, not failures. Human playthrough/audio perception remains pending; no issue closure, formal art, Chapter 02, RC2 or freeze.

## 历史交接 · F08.03 小屋空间综合回归

F08.02B2B [PR #113](https://github.com/valuetodays/rpg-next/pull/113) merged at `4421afd12b53051f462ce847cd92199c45e5d9d5`. [PR CI #458](https://github.com/valuetodays/rpg-next/actions/runs/51519716850) and [main CI #459](https://github.com/valuetodays/rpg-next/actions/runs/51522370926) FULL SUCCESS; actual XML archives each 440/440 (235 core, 205 gdx), 0 failures/errors/skips; five stages success, audit errors=[], plan/audit/build success. Exact PR head `c2a6100faebd0a95c13d2fb928ded5f7bc0b3971`, base `5e6f3af5bb5055c3b5ab912e2f16e51647f982c9`, preview `db56fe20130e828a249e2434ce61f832b3583b95` checked immediately before merge. Delivery skipped by policy; actual desktop BLOCKED_ENVIRONMENT. Native E05 repair verified. [PR XML](https://github.com/valuetodays/rpg-next/actions/runs/51519716850/artifacts/17740064573), [main XML](https://github.com/valuetodays/rpg-next/actions/runs/51522370926/artifacts/17742631768).

[F08.03](design/f08-03-elder-home-integrated-regression.md)：正式 v9 不变，新增室内四方向真实接取与两套真实作用域下持信跨图/磁盘保存恢复回访验证；PR/main FULL SUCCESS（见上），进入 F09。

## 历史交接 · F08.02B2B 正式接入

F08.02B2A [PR #112](https://github.com/valuetodays/rpg-next/pull/112) merged at `5e6f3af5bb5055c3b5ab912e2f16e51647f982c9`. [PR #455](https://github.com/valuetodays/rpg-next/actions/runs/51516512380) and [main #456](https://github.com/valuetodays/rpg-next/actions/runs/51518154679) FULL SUCCESS; actual JUnit XML archives each 440/440 (235 core, 205 gdx), 0 failure/error/skipped; five stages success, audit errors=[], final build success. Exact PR head `99d265dfb6f90d3648d296c5b3df4a00d5721d87`, base `721e9b97605ca1a5e800dc56161e1286ef0ce86e`, merge preview `97ca871466db9134a9256c76e6e81696e7f648a9` checked; Protect main active, no bypass. Delivery skipped by policy; desktop BLOCKED_ENVIRONMENT.

[F08.02B2B](design/f08-02b2b-elder-home-production.md)：正式 v9、M01 小屋外景及 M08、唯一老人 char_g、原家书支线场景与全部原回归迁移，生产 Java 不变；PR/main FULL SUCCESS（见上）。F08.03 后续独立实施，未开始正式美术、第二章、RC2。

## 历史交接 · F08.02B2A 生命周期候选

F08.02B1 [PR #111](https://github.com/valuetodays/rpg-next/pull/111) 合并至 `721e9b97605ca1a5e800dc56161e1286ef0ce86e`，[PR CI #452](https://github.com/valuetodays/rpg-next/actions/runs/51515031696) 与 [main CI #453](https://github.com/valuetodays/rpg-next/actions/runs/51515593006) FULL SUCCESS；两份实际 XML 各 438/438（235 core、203 gdx），0 failure/error/skipped，新增三项全部通过，五阶段 success、audit errors=[]、最终 build success。PR head 90864f314d4fc9c3d23403e55987a2889ed469ce，base 56cf82a50e8097a5e7bfdb68f23e4c2df7e30a92，merge preview fbf6c90ce19f882afc210223e1fb819ddb3f0c80 均核验；Protect main active、无 bypass。delivery 按策略 skipped，实际桌面 BLOCKED_ENVIRONMENT。

[F08.02B2A](design/f08-02b2a-elder-lifecycle-candidate.md)：真实外置包候选接取→等待→交信→回家，新增两项完整用例（四方向交付、两个守卫失败重试），FULL SUCCESS（见上）；该阶段正式 v8 不变，B2B 单独迁移。

## 历史交接 · F08.02B1 交互式墙门

F08.02A [PR #110](https://github.com/valuetodays/rpg-next/pull/110) 合并至 `56cf82a50e8097a5e7bfdb68f23e4c2df7e30a92`；[PR CI #449](https://github.com/valuetodays/rpg-next/actions/runs/51513218776) 与 [main CI #450](https://github.com/valuetodays/rpg-next/actions/runs/51514006535) FULL SUCCESS，各下载实际 JUnit XML：435/435（235 core、200 gdx），0 failure/error/skipped；五阶段 success、audit errors=[]、最终 build success，delivery 按策略 skipped，桌面 BLOCKED_ENVIRONMENT。精确 PR head d54b9a290b340e9f170f9d75875d301f6a2e56e8、base 587b0ca27ac95d8af501b661c2e80ec899966665、merge preview 6ce511e32ab945c5024dbdbb8740e55e4aa3ff26 均核验，Protect main active、无 bypass。

[F08.02B1](design/f08-02b1-interaction-portal.md)：解决真实 StoryContentBundle 拒绝墙门 REGION 转场，保留 ENTER 严格几何；临时外置包三项新增测试待 FULL CI。正式 v8 和原 Q03 未改，B2 待接入。

## 历史交接 · F08.02A 通用 NPC 跨图事务能力

F08.01 尺寸修订 PR #109 已合并至 `587b0ca27ac95d8af501b661c2e80ec899966665`，[#445](https://github.com/valuetodays/rpg-next/actions/runs/51511153549)/[main #446](https://github.com/valuetodays/rpg-next/actions/runs/51511544571) FULL SUCCESS，实际 XML 两次 429/429、零 failure/error/skipped，five stages success；desktop BLOCKED_ENVIRONMENT。启动 [F08.02A](design/f08-02a-guarded-npc-departure.md)：独立复现旧跨图+guard 失败风险，新增通用终结操作与测试，待 FULL CI；正式 v8 不变，F08.02B 尚未激活。

## 历史交接 · F08.01 小屋尺寸修订

用户确认独立 3×3 外观与 8×7 室内，保留两床/修补桌。隔离样板和五项 JUnit 同步更新，正式 v8 未变；#445/#446 FULL SUCCESS。

## 历史交接 · F08.01 原工程样板完成

用户明确恢复 F08.01。基线 main `56af78406f60fb67c63eb817a868f49b838e49e6`、[CI #438](https://github.com/valuetodays/rpg-next/actions/runs/51501139578) SUCCESS。先提交[老人小屋空间与家书分镜详细设计](design/f08-01-elder-home-layout.md)，再做隔离地图样板和自动化测试。M08 候选，不注册正式包，不改正式 v8/生产 Java，F08.02/03 单独实施。正式美术、第二章、RC2 不启动。设计 PR #106 已合并至 `f41cba57b902a5157e5a19e92960a7649c35c4e9`，CI #439/main #440 DOCS SUCCESS。隔离样板 [PR #107](https://github.com/valuetodays/rpg-next/pull/107) 合并至 main `3a207833ab44763e2043009b88fa2bc9710b2bbc`；[PR #441](https://github.com/valuetodays/rpg-next/actions/runs/51507082968) 与 [main #442](https://github.com/valuetodays/rpg-next/actions/runs/51507516733) FULL SUCCESS。下载两份 JUnit XML ZIP 核验各 429（229 core+200 gdx）、0 failure/error/skipped，新增五项全过，五阶段 success，audit errors=[]；delivery 按策略 skipped，实际桌面 BLOCKED_ENVIRONMENT。独立几何预检 58 条路径可达（非 CI）。正式 v8 不变，F08.01 工程完成，F08.02 正式接入尚未启动。

## 最新交接 · CI-03 已合并

PR #97 已合并至 `9b226f7d9d26308181bf1b988708d24d3481687e`。精确 PR HEAD `49c04fd1b7fabac387cd5013320bd0213e46054c` 的 hosted [CI #419](https://github.com/valuetodays/rpg-next/actions/runs/51478891364) SUCCESS（实际 job steps 完成），Windows 本地完整五阶段 PASS。本地 424/424 JUnit、0 failure/error/skipped。22 项 Python 策略测试在 Linux 通过；独立 Windows 策略日志未上传，不单独宣称其已验证。托管 CI 恢复迹象已确认，main [#420](https://github.com/valuetodays/rpg-next/actions/runs/51480003401) 在本次记录时仍运行中，持续复核。CI-03 仍只提供建议分类，CI-04 尚未接入，F08 暂停。PR #96 的设计已随 #97 落地，原草案已关闭。

[CI-03 设计、实现与验证记录](design/ci-01-02-path-based-verification.md)

## 最新交接 · F06.06 工程回归完成

2026-12-24，[PR #94](https://github.com/valuetodays/rpg-next/pull/94) 按临时门禁合并至 main `bd223951a6fcc4d6bbc774e6230c6504663009fb`。Windows 本地验证 PR HEAD `b16f71c4e6e9fdc8fa51050fd237e707cfa32fd3`，424/424 JUnit 通过，五阶段全部通过。GitHub Actions [PR #413](https://github.com/valuetodays/rpg-next/actions/runs/51464123146) 和 [main #414](https://github.com/valuetodays/rpg-next/actions/runs/51465339361) 均为 failure，build 未返回执行步骤，无法据此确定失败原因。正式内容保持 v8，生产 Java 未改。F06.06 工程回归完成，集中试玩待验收。按用户要求停在此处，F08 未启动，不制作正式美术、不开发第二章、不发布 RC2。

[第三轮报告哈希、阶段耗时与历史故障](design/f06-06-kitchen-integrated-regression.md)

## 当前交接 · OBJ-01

E02.05 PR #37 已合并；main dff0cf2209bd833c2097ee8b2634cedf5e6716c8 的 CI #276 SUCCESS。E03.01 [伙伴名册及生命周期](design/obj-01-e03-01-companion-roster.md) 实现与测试提交，CI 待核验。正式剧情与美术不变；集中实机验收待执行。

### E01B 资源能力续接（2026-12-20）

E01B.01 PR #29 与 E01B.02 PR #30 已合并，main f21b8dc21d6c0ec2f15f9c7407d9df8caceea54f 的 CI #260 SUCCESS；[人物头像、表情、立绘](design/obj-01-e01b-02-character-portraits.md) 的实际画面仍待集中验证。[E01B.03 物品/装备/武学图标](design/obj-01-e01b-03-item-skill-icons.md) PR #31 已合并，main 08733d51969e0013b8e5e2702156cf5b9228f3a2 的 CI #262 SUCCESS。新增 [E01B.04 剧情道具图片及剧情特效](design/obj-01-e01b-04-scene-art.md) 实现及自动化测试，待本次 PR CI 核验。E02 通用剧情演出下一步。正式美术暂停，第二章、RC2、最终冻结未开始。跨章节续玩及 E05 综合验收仍待完成。


[第二章仅更新外置内容的目标、差距与验收方案](design/obj-01-content-only-chapters.md)。D25.05D2 已合并，main 566941ce 的 CI #248 成功。M06 外置扩展和同一程序更新回退已分别验证，跨章节续玩与 E05 综合验收尚未完成。用户暂停美术图片生成，保留现有临时素材。下一项建议 E01 独立战斗动作。本次只记录目标和方案。下方为历史进度。

## OBJ-01 E01A · 独立战斗人物动作（2026-12-19）

PR #26 已合并（CI #250 SUCCESS），PR #25 暂留美术草案。E01A 新增可选 presentation.battleActors、独立 PNG 帧序列/时长/循环/绘制脚底锚点、八种战斗动作及回放接入；无新图片、无 engine-core/正式内容或存档修改。新增外置包、安装、非法配置与回放测试，当前 CI 待核验。详见 [E01A](design/obj-01-e01a-battle-actor-animation.md)。E01 其余表现资源、E02–E05 和最终玩家集中验收仍待完成。

## 第一章 Tiled Blockout 与预览器 — 2026-12-16

新增五张 Tiled JSON 地图（M01–M05）、共享 16 Tile TSJ/PNG Tileset、严格 TMJ 读取器和独立桌面预览模式。视觉层为 Ground、Ground Decoration、Entities、Foreground；逻辑对象层为 Collision、Triggers、SpawnPoints、Actors。预览启动命令：`./gradlew :launcher-desktop:run --args="--map-preview"`；按 1–5 切换地图，C 显示碰撞，O 显示出生点/人物/触发区域。32×32 像素仅是当前 Blockout 临时格子尺寸，不是最终美术规格。当前预览器独立于 P01 StoryGame；第一章地图尚未接入剧情运行时。

新增 `TiledBlockoutMapTest`，检查五张地图尺寸、图层、Tileset 资源、出生点、人物站位、碰撞和关键路线。自动测试覆盖 16 条关键可达路径；用户已检查五张地图预览并确认布局正常。

阶段一空间适配已实现：新增 engine-core 纯 Java MapSpatialData / MapSpatialCatalog，统一表达 Tiled 碰撞、命名出生点、人物锚点、逻辑区域与触发语义；新增 ChapterOneTiledMaps 一次加载 M01–M05 并校验全部 targetMap 引用。M02/M03/M05 室内出口补充 interaction=INTERACT，避免将墙体出口误作可步入区域。新增核心模型单元测试和五地图触发/返回点集成测试；阶段二地图内容接入已实现：ContentLoader.loadChapterMaps 从独立 Java 地图内容文件读取地图显示名、NPC 身份和事件动作；NPC 坐标从 Tiled Actors 锚点解析，地图碰撞、出生点和区域直接复用 MapSpatialData；TransferMap 的 spawn 使用目标地图命名出生点。加载时校验 POSITION/INTERACT 模式、Tiled targetMap 与 Java TransferMap 一致。新增 RuntimeCoordinator 集成测试覆盖六条室内门转场和两条地图边缘出口转场。阶段三运行时接入已实现：GameSession 增加第一章地图内容组合入口，newGame、restore 使用第一章 EventCatalog，战斗、背包、角色成长和存档实现继续复用现有 ContentPack。StoryGame 正式读取五张 Tiled 地图并绘制 Ground / Ground Decoration / Entities，角色之后绘制 Foreground；继续使用固定 690×337 ExplorationCamera 和视口裁剪。新增第一章角色美术映射及 GameSession 新游戏/存档恢复测试。本次提交后由 GitHub Actions 验证；对白、调查、战斗剧情仍待后续阶段接入。

实际探索画面已新增 `ExplorationCamera`：固定 690×337 世界视口，约 21.5×10.5 个 32 单位 Tile；摄像机平滑跟随玩家、夹紧地图边界、小地图在较短轴向居中，地图切换时直接定位新出生点；按视口范围裁剪 Tile 绘制。整图预览器仍用于检查单张地图，不代表实际游戏镜头。当前摄像机已接入 P01 旧 properties 地图；五张 TMJ 尚未接入剧情运行时。

## 第一章室内地图格子级 Blockout — 2026-12-16

新增[第一章室内地图格子级 Blockout V0.1](design/first-installment-chapter-01-indoor-blockout-v0.1.md)，为 M02 临溪客栈（22×16）、M03 药铺（18×14）、M05 旧仓房（22×16）建立左下角原点的逻辑 Tile 坐标。布局覆盖客栈夜袭/救治/问询/休整/急报等状态复用、药铺看诊与经营动线、仓房 10×8 连续对峙空间、调查物件、人物演出站位、南侧双格门和双向地图切换出生点。所有尺寸与坐标仍为 Blockout 提案；五张 TMJ/TSJ/PNG 已生成，并加入独立桌面预览器。第一章剧情运行时尚未接入这些地图，实际桌面视觉检查仍待完成。复核时将三处室外门目标格修正到建筑南墙，交互站位放在墙外相邻格，避免门目标格落在建筑外的空地上。

两张室外地图和三张室内地图的格子级布局提案现已齐备，五张 Tiled 色块地图与独立预览器已提交。下一步进行一次完整的五地图视觉检查，并规划 Tiled 空间数据与第一章剧情运行时的整合；32×32/48×48 像素 Tile 尺寸及相机视野仍未锁定。

V01 functional baseline accepted; resize defect closed by V02.05. [Report](experiments/V01-desktop-runtime.md).

V02 stage accepted: eight manual visual criteria passed, local build and normal exit successful at 7346a43c1f499d26c2740e6d4b82fcab321e8bea. V02.09 high DPI: 200% manual regression PASS after HUD correction; 125%/150% manual tests deferred, physical 4K unverified. [Report](experiments/V02-coordinates-and-viewport.md).

Java 25 / LWJGL native compatibility warnings remain open. Next: V03 map layers, occlusion, collision, grid movement and triggers. V03.01 map layers ACCEPTED: A01–A08 PASS; CI succeeded at bc2a78d; local uncached build/test and normal startup/exit verified at 131bcf30bfcdf570ac7fa9dded401478c5472695. V03.02 ground-anchor Y-sorting ACCEPTED: EXP-01–06 PASS, CI succeeded at d729850, local uncached build/test and successful desktop run/exit verified at acda2daf75aac6248c0efbac4bcbaeeeebc34ef6. V03.03 grid collision ACCEPTED: EXP-01–07 PASS, including fifteen regression checks; CI succeeded at 6d01cd5; local uncached build/test and successful desktop run/exit verified at e11fe3a34396976d3cd02d749b001c47a7e43e1a. Full repository Java coding-style lexical scan at 76265f6: 27 files, no single-line/unbraced if/else violations found. [V03 report](experiments/V03-map-layers-and-exploration.md). V03.04 smooth grid movement ACCEPTED: D01–D18 confirmed; implementation and automated test sources added; CI run 49271531770 completed successfully; EXP-01–08 PASS (EXP-01–05 manual acceptance; EXP-06 14/14 quantitative timing scenarios passed on Windows at 4b4fa00, 7/7 tasks executed without build cache, CI 49302188378 successful; EXP-07 nine and EXP-08 fourteen manual checks accepted by user); final Windows uncached build/test and successful desktop run/exit verified at 7c09ee199681077fcae425a08e2cda3aed213acf (3s build, 16 executed/1 up-to-date; 16s run, 1 executed/5 up-to-date). V03.05 ACCEPTANCE: D01–D16 confirmed (logical arrival / SUCCESS; explicit runtime coordination; unified grid regions; OR triggers and per-fact deduplication; explicit front-tile interaction; actor eligibility and no NPC map transfer; repeat policies; deterministic serial event ordering; scoped movement locks; serial event queue and execution lifecycle; map-transfer lifecycle; continuous-movement input and elapsed-time integration; deterministic simultaneous-completion ordering; minimal read-only AND conditions; minimal sequential nonblocking actions; fail-fast execution and cleanup without event-wide rollback). Static design consistency review complete; [V03.05 implementation and acceptance plan](experiments/V03.05-implementation-plan.md) approved by user; implementation underway. I01 static model/matching CI succeeded at 4f39a0c (run 49320194671). I02 scheduler, session progress, runtime port and JUnit sources submitted; I02 CI success (run 49321989129). I03 runtime coordinator and integration test sources submitted; I03 CI succeeded at 2a802a9 (run 49322664674; initial run 49322547095 failed before test-route correction). I04 desktop runtime, fixtures, event HUD and fixture tests submitted; I04 CI succeeded at 0e9c59b (49323938315). I05 source audit: 46 Java files, 61 source @Test methods, no lexical if/else violations or core libGDX imports at I04 baseline. Supplemental tests submitted at a8b972f; Supplemental test CI succeeded (run 49325252469). [Windows acceptance procedures](experiments/V03.05-acceptance.md) ready; EXP-01 PASS (16/16 user-reported manual checks in SLOW and NORMAL on Windows at c0bc19b, 2026-12-15); EXP-02–09 and final uncached build/normal exit pending. No production gameplay yet.

V02.09 HUD DPI correction: CI 49288902861 succeeded at 93b7113. User screenshot confirms automatic DPI 200%, maximized window/backbuffer 2880x1659, dual-column enlarged HUD, FPS 60 and square tiles on a 2880x1800 display. User explicitly accepted all seven 200% manual regression checks (readability, mouse alignment, reserved layout, restore/paging, maximize, small-map centering, HUD hide/show). HUD readability defect closed for this environment. 125%/150% manual verification and physical 4K remain open; local uncached build and successful desktop run/exit on corrected code evidenced at 7c09ee1. V03.04 ACCEPTED after all eight experiments and final verification. Native warnings remain open.

## Acceptance workflow change — 2026-12-15

User explicitly requested final-product acceptance instead of repeated manual checks for individual technical features. AGENTS.md now separates AI-led engineering verification from user product acceptance. V03.05 EXP-01 remains PASS (16/16 user-reported checks); EXP-02–09 are not declared PASS. Their outstanding manual checks and final local build/exit evidence remain deferred or pending, but no longer form sequential user-operated development gates. Continue automated coverage and CI; report evidence gaps, genuine blockers and eventual integrated playable-game readiness. Technical milestones are not product acceptance. No Java changes or new test execution in this workflow update.

## V1.0 product roadmap — 2026-12-15

[Proposed product roadmap](design/V1.0-product-roadmap.md) recorded based on the existing design baseline. Internal P01–P05 milestones lead from narrative exploration through combat, a complete playable story, content/presentation, and Windows release candidate. Next proposed implementation: P01 data-driven exploration and dialogue vertical slice with automated scenario tests. Scope suggestions are not new user-confirmed decisions. No production code or new test execution in this roadmap update.

## P01 — narrative exploration, increment 1 (2026-12-15)

User approved proceeding with P01. Submitted pure Java versioned content loader and bundle, player-visible SAY dialogue action using existing confirmation lifecycle, and UTF-8 provisional prologue content (village/trail), plus real-runtime scenario and invalid-content tests. Content uses strict Java properties read via a UTF-8 Reader, no external parser dependency; presentation names distinct from IDs. Candidate dialogue and title are not final story decisions. No desktop integration or menu yet; CI not yet verified. No user manual task.

### P01 increment 2 — normal desktop mode

Initial P01 CI 49559573958 failed one content validation test (46 tests, one failure). Replaced Properties subclass with explicit strict UTF-8 key=value parser and indexed mutation assertions at b6f988a; normalize CRLF in fixture mutation tests. Added GameSession menu/pause/resume/new game lifecycle, StoryGame normal default launcher, Chinese font from installed Windows fonts with logged startup error if unsupported, provisional map rendering and dialogue panel. Original diagnostic mode reachable with --args=--diagnostics. New session lifecycle JUnit test. UI objective text currently tied to sample prologue flags; move to content definitions before wider content expansion. Temporary geometric art; no actual desktop rendering or font coverage verification yet. Latest CI pending. No user manual check required.

### P01 increment 3 — content-driven goals and scenario closure

Normal mode CI succeeded at fef4dd4 (run 49560575599), after prior content mutation failures. Objective hints now come from the same UTF-8 content bundle, first matching map/flag rule with mandatory final fallback. The renderer no longer knows the prologue flag IDs or objective copy; the font collects all objective characters. Reference and fallback validation plus prologue scenario assertions cover initial, post-dialogue, new map, completed prologue and fresh new game. New commit CI pending; no actual desktop rendering evidence. P01 engineering closure requires this CI to pass; V03.05 pending visual checks remain deferred. Next internal milestone P02 battle integration, no user manual gate.

## P02 — battle core, increment 1 (2026-12-15)

Submitted standalone pure Java battle domain: immutable combatant/skill definitions, per-battle HP/MP/status state, atomic whole-round command validation, enemy/AI commands collected before execution, unified speed-descending/id-ascending order, at most one action opportunity per combatant, execution-time legality checks, basic attack/skill/defend/wait, victory/defeat and immutable round records. Candidate P02 rules: deterministic damage max(1, ATK + skill power - DEF), defend halves damage after activation until round end, dead target skips, poison current HP quarter rounded down/minimum one but never lethal, sleep/seal/confusion remain during battle and clear at battle end, poison persists, status skills guaranteed for first slice, AI attacks first living opponent, injected confusion target selection (includes self). These are provisional technical choices, not final balance; no item/escape/revive/multi-target skills or rewards yet. Six JUnit methods added. P01 objective CI run 49561329394 was in progress at start of work; latest battle CI not yet verified. Map encounter, battle UI, persistent party and reward integration pending. No user manual action.

### P02 increment 2 — map-to-battle loop

P01 final CI c27be99 / 49561329394 and P02 standalone battle core 99ec9cc / 49561769689 both succeeded. Implemented external initial hero/skill/encounter/reward data; visible walkable encounter region (conditional ENTER, ONCE or ONCE_PER_MAP_LOAD), typed START_BATTLE action waits for battle result while locking all map actors, and runtime discards remaining frame time on battle entry. GameSession owns encounter, round resolution, reward acknowledgement and persistent hero HP/MP/poison plus experience/silver totals. Victory resumes script and commits reward once; defeat cancels map event and returns to title without reward. Candidate story encounter on trail after watcher dialogue, temporary one-hero keyboard UI (1 attack, 2 first affordable damage skill, 3 defend, Enter/Space acknowledge) and battle result presentation. Tests cover actual map movement, dialogue, contact, frame remainder discard, victory, defeat, duplicate reward rejection, permanent encounter removal across reload and ordinary ONCE_PER_MAP_LOAD respawn with inherited hero state. Candidate stats/reward values provisional. No level application, inventory, multiple player command selection or save/load yet; desktop visual/runtime not observed. Integration commit 5a023d2 and follow-up CI not yet verified. No manual gate.

## P03 increment 1 — character growth

P02 integration 5a023d2/49562666210 and respawn regression 209c7d1/49562845421 both succeeded. Added pure Java independent fixed cumulative-XP growth definition and immutable character state with permanent base gains, derived battle entry, status/resource persistence, higher-level initialization and multi-level skill learning. Hero now uses three candidate levels in external content; victory grants character XP and applies level progression. Preserve current HP/MP (clamp to new maxima, no free healing), retain poison, cap level at last defined level while accumulating XP. These are initial engineering choices; no final balance claim. Existing battle scenario extended to assert actual level two, max HP and newly learned skill; three new growth tests. UI shows level; new skill is learned but single-hero battle UI currently chooses first damage skill only. Equipment, party membership, multi-character commands, save/load remain pending. New CI unverified; no user manual gate.

### P03 increment 2 — story party and complete command collection

Growth CI 49564915356 succeeded at 0a9b4ce. Added up to three active party members with independent content-defined growth and plot-controlled membership; departed character state retained. Both new candidate companions join after first battle through NPC dialogue, second encounter requires both flags. Victory applies full XP to each participating member (including fallen allies), preserves their HP/MP and poison; silver remains shared. Added pure command collection with target/skill options and undo; desktop Up/Down selection, Enter/Space confirm each actor then entire round, Esc undo. New scenario exercises three-member recruitment, higher-level companion, healing, round batching, independent levels and restart. Temporary NPC map markers remain after recruitment and normal map still shows hero HP/MP only. UI and balance provisional; CI pending, no manual gate.

### P03 increment 3 — inventory and equipment

Previous party CI 49565657147 failed compilation due to duplicate local/parameter id in ContentLoader.growth; renamed inner variable. Added shared immutable bag, 99 definitions/99 total copies per item (including equipped copies; excess victory drops discarded), four equipment slots, per-character restrictions, fixed-value equipment modifiers independent of permanent gains, map-only HP/MP medicine, poison cure and permanent attribute medicine, quest goods, deterministic victory drops and inventory screen (I, Up/Down, Enter, Esc). Weapon compatibility currently represented by allowed character IDs, no percentage modifiers or turn recovery yet. No revive/battle item use, merchant, pickup or save yet. Added inventory tests and session scenario. Candidate items and prices/stat values are not final; no actual desktop visual validation. CI pending, no manual gate.

### P03 increment 4 — economy and pickup

CI 49566651548 succeeded at 3e8dec4 (party fix, inventory and equipment). Added content-defined shops and prices, repeatable OPEN_SHOP and one-shot GRANT_LOOT interactions, session-wait phase which pauses logical movement and does not consume confirmation input. Merchant buy/sell validates silver and quantity before mutation, counts equipped copies in ownership limit, rejects quest goods, no price arbitrage (sell <= buy). Chest grants all items and silver or nothing; overflow keeps event retryable. Candidate village merchant and chest, keyboard shop interface and marker. Two integrated economy tests added, latest CI not yet verified. Temporary visuals, prices, no stock limits; battle items and saves still pending. No manual gate.

### P03 increment 5 — battle consumables

Economy CI 49567715202 and 49567832365 succeeded. Added ITEM command and outcome, shared immutable bag snapshot in BattleEngine, whole-round quantity reservation with no mutation until execution, player selection filtered by already reserved quantities and undo releasing reservations. Medicine uses one speed-ordered action; restores bounded HP/MP and cures poison. Sleep/confusion/death/invalid target/no effect skip consumption; seal only blocks skills. Permanent-attribute medicines remain map-only; no revival yet. Session publishes consumed bag after each resolved round, then adds drops on victory. New battle medicine unit tests and integrated encounter consumption/reward test. UI lists medicine/target; action log shows generic item use and HP amount (MP/cure detail in domain record). CI pending. Save/load next, no manual gate.

### P03 increment 6 — save/load

Battle medicine CI 49568568901 succeeded. Added stable-boundary runtime snapshots including map actor positions/facing, flags, permanent and current-map completion sets; GameSave records character IDs, XP/permanent attributes, resources/poison/equipment IDs, bag and silver. Restore validates content references, occupancy, ownership and living active party before replacing session. Version 1 bounded binary format, SHA-256 corruption detection (not authentication), temporary sibling file + force + atomic replacement; if atomic move unsupported, saving fails instead of unsafe fallback. One manual and one auto slot in user.home/.rpg-next/saves; pause S saves, title/pause L manual and A auto load; autosave after transfer/victory at stable boundary. Actual Windows storage behavior remains to be observed; no content migration, slot UI or mid-event/battle snapshots. Added disk round-trip/corruption/atomic restore scenarios and party snapshot scenario assertions. Latest CI pending, no manual gate. Next plot, final boss, ending and complete route.

### P03 increment 7 — candidate complete story

Added old temple courtyard and shrine maps, external ending metadata and ENDING mode, the watcher's identity reveal, optional respawning patrol, permanent final boss, rescue dialogue and single ending. Four maps total; candidate short route, not a measured 30–60 minute experience. End state is saved/restored and returned to title explicitly. Full-route headless test extends actual party scenario through disk checkpoint, defeat, reload, equipment/medicine preparation, boss victory, rescue, completed save and restart. Save CI 49569692046 was in progress when this work started; latest story CI pending. No desktop or product acceptance evidence. Candidate plot/names/balance provisional; no manual gate.

## P04 increment 1 — scene and sprite presentation

P03 full-route CI 49570380185 succeeded at 2be2e63. Began P04. Original runtime-generated 32×32 scene textures, four scene themes, 32×64 directional character sprites with three logical-step frames, chest/portal textures and battle role sprites plus HP bars. Presentation metadata validates all current maps/NPCs/encounters/enemies; encounter markers now include stable ID for visual lookup. Art generated on GL creation and disposed with game; no third-party art or font binaries imported. P04 plan and provenance register added. Two headless metadata/animation tests; actual GL output and visual quality unobserved; candidate art intentionally simple. Latest CI pending. Story expansion, audio, battle replay, final balance/duration still pending; no manual gate.

### P04 increment 2 — battle playback and scene fade

Art CI 49571221051 succeeded at a9ed298. Action records now include immutable post-action combatant views. Presentation-only BattlePlayback shows pre-impact then post-impact HP/MP/status, advances by elapsed seconds, and can skip without calling domain resolution again. Desktop plays sequential action feedback (sprite lunge, target panel flash, floating resource delta, status and fallen display, progress bar), suppresses next-round/result input while playback is active, and adds short fade reveal on mode/map changes. Space skips playback; a separate confirmation is still required to submit a round or acknowledge the result. Three headless playback tests verify exact per-action states, timing partition, skip and terminal victory immutability. No actual GL appearance or animation smoothness measured; effects are initial, not final. CI pending. No manual gate.

### P04 increment 3 — optional content and recovery

Playback CI 49572042263 succeeded at 60b8512. Added fifth map bamboo (16x10), optional herbalist rescue after roadblock, two opponents, independent quest flags and one-time accessory/antidote reward. Existing mandatory main route preserved. Added data-driven REST_PARTY safe region action, free village/courtyard recovery of living and fallen members, HP/MP/poison, preserves XP/equipment/currency; supports nonnegative configurable price, no charge if no change, insufficient funds reject. New art role mapping and rest marker. Added integrated side route from actual party play through save/reload and recovery, plus invalid price mutation. Candidate balance and content scope, no measured play duration or actual desktop evidence. Latest CI pending, no manual gate.

### P04 increment 4 — story investigation and map audit

Side-quest/recovery CI 49572748118 succeeded at 761e2cb. Added mandatory sixth map cellar (14x10) between courtyard and shrine: camp, guard encounter, ledger evidence, gated inner door. Revised opening seal clue, misleading watcher, courtyard reveal and boss motive; existing main IDs and optional route retained. Older pre-ledger shrine saves can return to cellar; completed saves retain ending; no migration guarantee. Full route now exercises cellar rest, guard battle, clue gate and existing defeat/reload/boss/ending. New static geometry audit checks map graph, event approach and transfer spawn connectivity with NPC occupancy, not dynamic flag or battle reachability (actual scenarios cover main and optional routes). Candidate balance, no measured duration or desktop evidence. Latest CI pending.

### P04 increment 5 — original audio and lifecycle

Cellar/geometry CI 49574087792 succeeded at 09da01f. Added deterministic original six-track PCM music and eleven effects, scene-based routing, modal music continuity, M mute, battle impact cues sourced from read-only playback, victory/defeat cues and dialogue/transition feedback. Audio initializes once, uses temporary WAV files, disposes music/sounds and attempts cleanup; backend failure disables audio without blocking gameplay. On long frames only the last crossed impact is sounded; skip suppresses intermediate effects. Added waveform integrity/determinism, routing and impact deduplication tests. Actual listening quality, device behavior and full visual output not observed. Latest CI pending. Further product quality and packaging remain; no user manual gate.

### P04 increment 6 — quality audit and deterministic balance matrix

Audio CI 49575535109 succeeded at 966b2e0. Added eligible region dialogue investigation markers for ledger/rescue, hide on completion, clarified E interaction label and obsolete prologue fallback objective. Candidate final boss adjusted HP 74→100, attack 12→16, speed 8→11 to improve challenge without changing reward IDs. Added eight deterministic balance cases across basic/tactical play, optional detour yes/no, rewarded equipment yes/no; no farming, bought gear or medicine; one free cellar rest, actual battle and character state rules. Test prints encounter rounds/survivors/remaining HP and bounds boss rounds; full main and side input scenarios retained, added marker lifecycle assertions. These are proposed balance gates, not verified results until CI. No actual listening/visual evidence or 30–60 minute play measurement. Next review CI and package candidate; no incremental user acceptance.

## P05 increment 1 — portable Windows candidate

P04 quality/balance CI 49576231152 succeeded at 3628baf (including all eight deterministic cases). Added JDK 25 jpackage app-image portable ZIP script, embedded runtime, SHA-256, build metadata and dependency JAR notice extraction. Actual native launcher --self-check validates bundled content/new game/art mapping/PCM and GDX/GLFW native loading with JAVA_HOME removed and PATH stripped of external Java; verifies embedded java.home/amd64 receipt before ZIP. Separate --desktop-smoke renders title and exploration then exits and writes receipt only on success; CI attempts it as separately nonblocking evidence because hosted runner graphics/fonts may be unavailable. Artifacts and JUnit XML uploaded on push. Player instructions, RC1 label; unsigned, depends on installed Windows Chinese font, full dependency redistribution review and product acceptance not completed. No measured duration, no visual/audio approval, no verified ZIP or desktop result until CI. Latest CI pending.

### P05 increment 2 — final archive relocation check and acceptance plan

At review time CI 49577671335 (82dc757) had completed clean build/test and mandatory native app-image packaging/self-check successfully; desktop smoke was still running and artifact upload not yet observed. Added mandatory archive checksum/structure validation plus actual EXE self-check from freshly extracted path containing spaces and Chinese characters, verifying the embedded runtime again with external Java removed. Existing CI artifact glob includes archive-self-check.txt. Added consolidated player acceptance document; no user stepwise gates. Latest archive relocation check and desktop outcome remain unverified until CI, and no public final release claim.

### P05 increment 3 — first user startup evidence and path diagnostics

2026-12-15: user reported “rc1 可以正常运行”. Record as local RC1 startup/runtime evidence only; no exact OS build, hardware, path, full playthrough or save/load verification supplied. The distributed candidate was run 49577671335 / commit 82dc757, artifact 16898013379 (47,533,117 bytes). CI overall success; mandatory clean tests and native self-check receipt PASS (Java 25.0.5.1, embedded runtime, amd64). Desktop step was configured continue-on-error; actual log shows desktop-smoke timed out after 90 s, so hosted desktop smoke is NOT PASS. Latest run 49578353910 / 1f3265f: tests and original app-image self-check passed, extracted path with both spaces and Chinese characters exited 2, no candidate artifact uploaded. Cause not established. Split archive relocation tests into ASCII no-space, ASCII spaces and spaces+Chinese cases; all remain mandatory, collect individual results, path/log diagnostics and upload diagnostic artifact even on failure. New CI pending. User may continue using the known working RC1 for consolidated player acceptance; not final product acceptance or proof of every environment.

### RC2 feedback increment 1 — item transparency and unified menu

User reported RC1 runs and requested item attributes in shops/equipment, unified Esc menu (characters/items/settings/save/exit) replacing I. Implemented read-only definition descriptions, actual replacement/unequip preview, all bag/equipped rows including unusable items, target switching, character panel, settings mute, save/load submenu and confirmed exit. Paused inventory returns to pause; existing direct core inventory path remains compatible for scenarios. Added headless item/preview test and RC2 feedback log. CI pending; visual quality and user verification not yet observed. Prior 49580126473 ASCII and space path PASS, Chinese path exit 2; existing mandatory package gate remains, no new candidate claimed.

### Main-branch product acceptance policy

User explicitly requested no RC2 package at this stage; evaluate the latest main branch directly. At review of 1e5bd5e, CI 49581155743 clean build/test step succeeded, package step failed and desktop check skipped. Normal push/PR CI continues clean build/test and test reports; packaging, path checks and desktop smoke now run only on manual workflow_dispatch. The unresolved Chinese path failure remains recorded, not waived or fixed. No RC2 artifact or release is requested. User can pull main and run the normal desktop launcher with JDK 25; continue collecting integrated product feedback.

### Main feedback increment 2 — backpack and character equipment separation

Prior main CI 49581579038 success. User approved separating backpack and equipped gear and centralizing equip/replace/remove in character UI. Backpack rows reflect bag only, use action medicine-only; paused character screen selects party member and slot, lists compatible available gear/removal, previews effective stats. Core equipment operations allow stable paused boundary; prior inventory API retained for scenarios. Tests cover single/spare copy, removal and save/restore ownership. Shop detail shows bag rather than total owned. Main only; no package. New CI pending and desktop layout unverified.


## 第一部故事与第一章设计归档 — 2026-12-16

已将近期剧情讨论整理为独立设计文档，当前仅进行产品与内容设计，没有修改 Java 代码、地图、游戏数据或美术资源，也没有生成 RC2 发行包。

- [第一部作品设计规范](design/first-installment-world-and-narrative.md)：补充人物观、职业与选择逻辑、短篇人物完整支线原则；修正 C 与柳清禾为同门，不预设血缘关系。
- [第一部故事总纲《寒山旧影》（暂定）](design/first-installment-story-outline.md)：以两个主要门派为核心，整理十五年前寒山驿火案、《寒山录》、十五年后青岚门变故、人物动机和七章结构。
- [第一章《青溪异闻》](design/first-installment-chapter-01-qingxi-rumors.md)：整理沈舟主张追击、柳清禾主张先救人的开场，信使遇袭、文字歧义、调查地点、首次战斗和可选支线《纸鸢不归》。

用户明确认可的叙事原则：没有非黑即白的简单人物评价；每个人都是自己故事的主角；玩家应看到人物做了什么、为什么做、影响了谁以及承担什么后果。人物选择必须符合其职业、经历和处境。沈舟与柳清禾可以逐渐理解彼此，但不被写成同一种性格。

剧情名称、旧案细节、人物身世、线索因果和章节对白仍属于草案，后续需进行逻辑审查。C 已明确为柳清禾同门、阶段性队伍角色，不预设血缘关系；其个人利益高于门派利益的具体表现仍待细化。无代码实施授权，不生成 RC2。


## 全项目人物创作原则归档 — 2026-12-16

根据用户确认，新增 [RPG Next 人物创作总原则](design/character-creation-principles.md)，并将其纳入设计索引及第一部世界观、故事总纲文档。

核心原则：**每个人都在做自己认为最好的选择。**

该原则适用于 RPG Next 所有作品和所有人物，不论重要程度或出场时长，包括主角、伙伴、阶段性队友、对手、普通 NPC、支线人物，以及只通过传闻、书信、遗物或历史记录出现的人物。

同一人物在相同关键信息、外部处境、关系利益和心理状态下，判断依据与行为倾向应保持稳定；如人物改变选择，必须由新信息、风险、关系、心理状态或具体经历变化支撑。人物认为自己的选择最好，不代表选择客观正确，也不免除其对他人造成伤害后的责任。

人物背景可以按戏份分配篇幅，但行为逻辑的自洽性不能按戏份豁免。剧情应从人物在特定环境下的选择自然产生，不应为了预设剧情结果而强迫人物违背自身逻辑。

本次仅更新设计文档与进度记录；未修改游戏代码、地图、静态内容数据、美术资源或运行时状态，未生成 RC2 发行包。


## 第一章《青溪异闻》人物体系建设 — 2026-12-16

根据用户确认，当前剧情设计工作聚焦第一章。第二章暂不开展；不提前扩写后续章节人物，也不在本阶段展开 C。

新增 [第一章《青溪异闻》人物名册与角色档案](design/first-installment-chapter-01-character-registry.md)，覆盖：
- 核心人物：沈舟、柳清禾；
- 主要剧情人物：许砚、临溪客栈老板、药铺经营者、青岚门报信弟子；
- 敌对人物：两名行为逻辑不同的受雇者；
- 支线人物：梁婶、周师傅、梁平（缺席人物）；
- 日常人物：发烧的孩子、提及纸鸢的孩子及青溪村环境人物。

文档区分已有设定、设计建议和待确认问题，重点记录人物目标、行为逻辑、信息边界、人物关系及选择代价。明确闭眼交谈、受雇者雇佣关系、报信可信度和梁平离村原因等关键问题，避免擅自补成既定事实。

本次仅修改剧情设计文档和索引，没有修改 Java 代码、地图、静态游戏数据、美术资源或运行时状态；没有制作第二章内容，没有生成 RC2 发行包。


## 第一章《青溪异闻》主线因果设计 — 2026-12-16

根据用户确认，继续只打磨第一章，不开展第二章设计。新增 [第一章主线真实事件时间线与线索因果](design/first-installment-chapter-01-causal-timeline.md)，并同步更新第一章剧情文档和人物名册。

本轮 V0.1 作者视角方案：
- 一名未登记幸存者希望叶怀舟知道寒山驿幸存者名单不完整，但不愿暴露身份；
- 一名曾参与旧救援、后来帮助隐匿幸存者的保护者，担心旧事重启会让幸存者再次暴露，因此委托取回信件；
- 信使中间人为额外报酬泄露许砚的递送路线；
- 两名受雇者奉命取信、不杀信使，在旧渡口拦截失败后撤至旧仓房；
- 短刀受雇者割绳伤手，袭击后到药铺买药；棍棒受雇者相信雇主给出的有限理由；
- 旧式铜制凭证来自十五年前两派共同救援网络，不是断岳门独有令牌；
- 许砚在得知信件成为袭击目标后，主动选择拆阅并将信托付给柳清禾。

三处调查地点由渡口缆绳与脚印、药铺手伤记录、旧仓房移动痕迹/受雇者/凭证形成相互印证。玩家可以确认这是一次有组织的取信行动，但不能据此断言断岳门正式参与，也不能在第一章确认雇主身份。

第一章局部事件形成闭环；信件发出者、保护者、中间人身份，叶怀舟失联原因、藏档阁火灾真相及 C 的任何身世或行动均不在本轮揭晓。本轮仅修改剧情设计文档、人物档案、索引和进度记录；未修改游戏代码、地图、静态游戏数据、美术资源或运行时状态，未设计第二章，未生成 RC2。


## 第一章《青溪异闻》玩家视角调查设计 — 2026-12-16

根据用户确认，继续只打磨第一章。新增 [玩家视角调查流程与线索揭示设计](design/first-installment-chapter-01-player-investigation.md)，并同步修正章节剧情文档与作者视角时间线。

本轮主要决策：
- 将作者视角真相与玩家实际能获得的信息分层，避免 NPC 提前讲出幕后答案；
- 玩家需要解决的局部问题是“许砚为何遇袭、谁参与拦截、他们想得到什么”，不是在第一章查清寒山驿旧案；
- 旧渡口、药铺、旧仓房可以按不同顺序调查；旧仓房是局部案件收束点，渡口和药铺提供交叉旁证，不作为主线唯一通行条件；
- 旧渡口只提供被割断的缆绳、少量血迹和不完整脚印；药铺只记得一名手掌受伤的顾客；仓房的药包、伤手和两名受雇者供述形成交叉印证；
- 修正空间因果：两名受雇者退向东侧近郊道路；短刀受雇者绕去药铺买药后返回仓房，棍棒受雇者先行等待。雨水破坏脚印，不能声称两人一路直达仓房；
- 修正仓房行为原因：两人按约在临时会合点等待联络、整理装备，不再写成他们确信信件遗落在仓房而翻找；
- 铜制凭证是可转交的物件；玩家可以怀疑断岳门，但凭证来源、持有人和命令链不明，不能据此认定门派组织参与。报信弟子只报告发现形制相近的物件，不确认是同一实物；
- 信件是匿名主张，不是独立历史证据；受雇者只掌握任务和有限理由，不知道完整旧案；
- 不完成《纸鸢不归》也能完成主线；不因漏掉渡口或药铺旁证而卡关。

本轮仅修改剧情设计文档、索引和进度记录；未修改 Java 代码、Tiled 地图、静态游戏数据、美术资源或运行时状态；未设计第二章，未确定 C 的身世或行动，未生成 RC2。


## 第一章《青溪异闻》正式剧本 V1.0 — 2026-12-16

新增 [第一章正式剧本执行稿 V1.0](design/first-installment-chapter-01-script-v1.md)，将已确定的剧情因果和玩家调查体验转化为可供后续制作的场景与对白。

本轮覆盖：
- 青溪村日常、柳清禾救治发烧孩子、许砚夜间遇袭和客栈救治；
- 许砚醒来后的递送委托问询；
- 旧渡口、药铺、旧仓房三处调查的环境文字与条件对白；
- 两名受雇者对峙、战斗起因、战后投降与不同立场；
- 许砚拆阅信件、托付柳清禾、青岚门报信弟子送来急报及章节结尾；
- 支线《纸鸢不归》的完整对白和物品交接流程。

同步更新：
- 第一章剧情文档：链接正式剧本，并修订《纸鸢不归》流程；
- 第一章人物名册：统一客栈老板、药铺经营者、两名受雇者、报信弟子和支线人物的行为逻辑。

本轮采用的关键处理：
- 首次战斗由两名受雇者担心任务暴露、错过联络而强行脱身引发；他们先使用武力，沈舟格挡应对，不由主角无理由先行攻击；
- 渡口和药铺只提供可选旁证，不是旧仓房战斗的前置条件；
- 报信弟子奉门内召回外出弟子的安排沿青溪寻找柳清禾；
- 《纸鸢不归》调整为“找回纸鸢—交还梁婶—梁婶托药—送给周师傅—回报梁婶”，不把支线物品混入主线仓房证物；
- 梁平的愧疚、回避和送药动机作为作者视角候选，明确尚未冻结；周师傅收药不代表原谅。

本轮仅修改剧情设计文档、人物档案、索引和进度记录；未修改 Java 代码、Tiled 地图、静态游戏数据、美术资源或运行时状态；未设计第二章，未确定 C 的身世或行动，未生成 RC2。


## 第一章剧本逻辑审查 V1.1 — 2026-12-16

完成[审查记录](design/first-installment-chapter-01-script-review.md)及剧本 V1.1 修订，覆盖四类玩家路线、早到、回访、失败重试、支线未完成与离村确认。修复必经信息藏于可选询问、仓房冲突缺少独立触发理由、战后处置缺失、伤者后续安排、铜牌辨认矛盾、角色承诺断点与支线物件来源。补充仅被提及货郎何伯。同步剧情、人物、调查及因果文档。仅设计层桌面推演，未运行游戏、未改代码和资源、未设计第二章。地图距离、时间窗口、非致死战斗表现及状态持久化留待制作验证。


## 第一章室外地图格子级 Blockout — 2026-12-16

新增[第一章室外地图格子级 Blockout V0.1](design/first-installment-chapter-01-outdoor-blockout-v0.1.md)，为 M01 青溪村街巷（48×36）与 M04 东岸近郊（44×28）建立左下角原点的逻辑 Tile 坐标，明确主街、溪流、石桥、建筑占地、门前主动交互站位、渡口证据分布、脚印分叉、纸鸢树、碰撞边界及地图往返出生点。坐标均为提案，Tile 像素尺寸仍未锁定。

同步修正上一版地图布局文档：32×32 Tile、32×64 行走图和 20×12 相机视野不再标记为已确认规格；明确 32×32/48×48 Tile 像素尺寸、1×2 Tile 视觉角色尺寸和相机视野均需样板验证，200ms/格移动保持已验收基线。

本轮仅更新设计文档与进度记录；未创建 TMJ/TSJ，未修改 Java 代码、资源、静态内容数据或运行时状态，未生成 RC2。M01 室内门目标格与交互站位已复核为紧邻主街，M04 返回 M01 的出生点统一为 (42,17)。


## 第一章《青溪异闻》地图空间设计 — 2026-12-16

新增[第一章场景空间与地图布局设计](design/first-installment-chapter-01-map-layout.md)。提出五张局部地图：青溪村街巷、临溪客栈、药铺、东岸旧渡口与仓房外场、旧仓房内部。旧渡口与仓房外场共用一张连续近郊地图，纸鸢树位于仓房外场；客栈、药铺独立室内地图；村中普通民居只做外观。同步明确局部地图连接、返回入口、免费休整点、地图候选尺寸、相机估算、天气状态复用，以及地图空间与剧情内容的职责边界。

本轮仅完成设计文档，不创建 Tiled 地图，不修改 Java 代码、正式资源、静态内容数据或运行时状态；不讨论脚本，不设计第二章，不生成 RC2。地图尺寸和相机视野仍待样板验证。


## 第一章 Tiled 运行时整合 — 2026-12-16

阶段一至三已完成：
- 五张 Tiled 地图通过 MapSpatialData / MapSpatialCatalog 进入统一空间目录；碰撞、触发区域、命名出生点和 Actors 锚点由 Tiled 提供。
- Java 地图内容构建第一章 EventCatalog；地图入口、出口和返回出生点由命名 SpawnPoints 解析，RuntimeCoordinator 集成测试覆盖双向转场。
- GameSession 支持第一章地图目录；StoryGame 正式绘制 Tiled GID 图层，Ground / Ground Decoration / Entities 在人物之前，Foreground 在人物之后；保留固定 690×337 玩家跟随摄像机。

阶段四已接入第一章主要剧情事件：
- 药铺救治、客栈夜袭与问询、柳清禾加入队伍；
- 渡口和药铺可选调查；
- 旧仓房四种证据组合下的对峙与战斗；
- 战后信件交托、客栈急报、第一章结尾；
- 《纸鸢不归》支线及梁婶、周师傅互动。
- M01 新增章节出口交互区域，M05 新增仓房对峙位置触发区域；M01/M04/M05 补充相应角色锚点。
- 第一章使用独立 chapter_hired 战斗遭遇，保留原 thieves 遭遇奖励，避免污染旧战斗回归测试。

当前状态：自动化回归正在修正地图访问门槛测试和旧遭遇数据隔离；未生成 RC2，未执行发行打包或桌面候选发布。


## 第一章完整流程自动化验收 — 2026-12-16

基线 `8f4b09fdbca8ee56c1aadacfed9e224293a8dd7d` 的 CI 已通过。此前地图转场、剧情定义和初始存档已有覆盖，但尚无从新游戏到章节结尾的输入驱动测试。

新增 ChapterOnePlaythroughTest：四种调查路线、章节出口限制、真实战斗失败、磁盘存档恢复、已完成事件不重复、纸鸢支线、药铺交易及装备。测试通过 GameSession.update 和正式战斗/存档 API 驱动，不注入剧情 Flag、不重置地图、不直接修改坐标。随机源可注入，寻路依据正式地图碰撞及当前人物占用。

空间审查发现药铺经营者隔着柜台无法直接交互，原商店动作引用不存在的 herbalist 商店 ID。保留经营者、家具和碰撞位置，分出柜台右端独立商店交互区并引用现有 medicine 商店。CI 验证和最终桌面视觉/操作验收尚待记录；未生成 RC2。


## 第一章触碰式地图切换与章节结束 — 2026-12-16

上一轮第一章完整流程基线 `8737c43a5d73013f67b1ad334ee403a5b55baf3e` 已通过 [CI 49815231804](https://github.com/valuetodays/rpg-next/actions/runs/49815231804)，四条主线路线、战斗失败、存档、支线及交易装备测试全部通过。

用户确认：八个双向地图切换点和独立章节结束点均显示旋转六芒星，踏入即触发；NPC、调查、商店和对话交互保持不变。普通切换为青色并显示目标地图名称，章节结束为金色。每个点只占一个可行走格，返回出生点不与触发区重叠。M01 结束点 (44,14) 与东岸入口 (44,17) 分开，保留仓房、信件、急报三个条件；未完成时提示，离开再进入才触发。完成后显示“敬请期待第二章”。新增 ChapterPortals 运行时校验及动画时间测试，更新八条转场测试与完整流程测试。新 CI 尚待验证，实际桌面画面仍待最终验收；不生成 RC2、不开发第二章。


## NPC 对话分派与内容驱动基础 — 2026-12-16

上一轮旋转六芒星触碰转场基线 `daba996747b7d1f626ce65ecb3a942327174ae35` 已通过 CI 49818989227。用户确认第一章建设通用引擎，第二章之后原则上只编辑地图、事件、动画、武学、技能等内容；未来外置数据/资源更新不必重新打包 Java 类。当前外置内容加载尚未实施。

新增 D17 与 [NPC 对话分派规范](design/npc-dialogue-dispatch.md)，沿用现有 ActorInteraction / FlagCondition / Repeat / priority：一次 NPC 交互仅入队一个符合条件的分支，执行前仍复核，不串播其他分支。位置与普通区域事件原调度保持不变。五地图 18 个现存 NPC 各有日常兜底；补充 15 个状态对白，保留旧 ONCE 事件 ID，修正村民提前泄露调查信息的对白。药铺柳清禾可直接触发初见救治。章内容加载严格校验默认对白。新增调度、内容加载、真实输入、存档回归测试；本次 CI 待验证，未进行桌面验收。下一阶段为人物生命周期与演出能力，V1.1 内容仍需完整实现，不开发第二章、不生成 RC2。


## NPC 生命周期基础 — 2026-12-16

上一轮 NPC 对话 CI 49824064777 的 engine-gdx 64 项中有 1 项失败：旧通关测试仍期待问询后 NPC 无对白。修复提交 `7bc51feeed4baeb5f2199ef625ad6ff9c8896323` 将其改为状态对白断言；新 CI 结果待记录。

新增 [NPC 生命周期规范 D18](design/npc-lifecycle.md)；EventMap 提供配置化 presence 条件，RuntimeCoordinator 在安全边界同步实际人物与占用，阻塞锚点延迟出现、稳定存档校验与旧静态 NPC 存档兼容。第一章七个锚点配置状态条件，入队后不再出现固定柳清禾，许砚在夜袭后出现，两名受雇者战后不再留在仓房。新增真实流程和底层生命周期测试。当前仍为简化剧情衔接，完整 V1.1、走位动画、外置资源加载及桌面验收待实施；CI 待验证，不生成 RC2。


## 通用剧情演出指令 — 2026-12-16

NPC 对话修复 CI 49824693190 已成功。NPC 生命周期 CI 49825160053 在纯 Java 84 项中 1 项失败：长按移动在到达边界即接受下一格，测试却要求稳定存档。提交 `e60b19658b73e0f26064a58e1d04990da2b033f9` 将该断言场景改为离散方向输入，修复结果以 CI 为准。

新增 [D19 剧情演出指令](design/scene-actions.md)：FACE/MOVE/CONFIRM 配置化，移动按真实时间和碰撞执行，不触发普通探索区域事件；确认/取消与 ONCE 语义一致。药铺初见加入转向，章节结尾新增真实离村确认；更新字体、桌面输入和回归测试。CI 待验证，未进行桌面验收，不生成 RC2，不开发第二章。下一阶段为剧情物品与任务状态。


## 第一章引擎完善阶段交接 — 2026-12-16

以下为截至代码基线 `89bc249168dcf043ac425a1ee95f2aa0078649cc` 的实际 CI 证据，覆盖上文历史条目中尚待验证的状态：

| 增量 | 通过的提交 | CI |
|---|---|---|
| 六芒星与触碰转场 | daba996747b7d1f62665ecb3a942327174ae35 | [49818989227 SUCCESS](https://github.com/valuetodays/rpg-next/actions/runs/49818989227) |
| NPC 对话分派与回归修正 | 7bc51feeed4baeb5f2199ef625ad6ff9c8896323 | [49824693190 SUCCESS](https://github.com/valuetodays/rpg-next/actions/runs/49824693190) |
| NPC 生命周期与回归修正 | e60b19658b73e0f26064a58e1d04990da2b033f9 | [49825867435 SUCCESS](https://github.com/valuetodays/rpg-next/actions/runs/49825867435) |
| FACE/MOVE/CONFIRM 剧情演出 | 89bc249168dcf043ac425a1ee95f2aa0078649cc | [49826382708 SUCCESS](https://github.com/valuetodays/rpg-next/actions/runs/49826382708) |

最新代码 CI 于北京时间 2026-12-16 22:59:45 完成。此前两次失败保留在历史记录，修正后的后续 CI 已通过。以上是自动化验证，不是最终桌面验收。当前仍为第一章简化剧情、临时美术和演出基础；未生成 RC2。

新对话开工入口：[第一章引擎完善交接与后续实施计划](design/chapter-01-engine-handoff.md)。下一阶段首先实施剧情物品、托管补偿、任务状态与动态目标提示，再完整实现 V1.1 主线及支线；最后实现外置内容包独立更新和集中产品验收。继续使用 main、AI 直接实现及提交，普通工程问题由 AI 解决，不要求用户逐条手动验收。

## D20 剧情物品与任务日志第一增量 — 2026-12-16

新增[剧情物品与任务日志](design/story-journal.md)，以现有持久化 Flag 投影五种剧情持有身份、独立主支线任务、动态目标；医药补偿不进入余额，交托信件阶段结束托管，纸鸢还梁婶、送药给周师傅后独立回报。新增单元及实际输入/磁盘存档回归测试；CI 待核验。正式 V1.1 场景仍待完整实现，未打包 RC2。

D20 第一增量：main b97276195ac12bdac0473fc66d4ed96e6ad0fcd8，[CI 49828264220 SUCCESS](https://github.com/valuetodays/rpg-next/actions/runs/49828264220)。第二增量加入 COMMIT_FLAGS、独立补偿交付、照料结束门槛和历史存档迁移，配套单元与真实输入流程回归，待新 CI 核验。未打包 RC2。

D20 第二增量：main 5ded3282adcbda4b5469c1f771636f337d9e5314，[CI 49830186083 SUCCESS](https://github.com/valuetodays/rpg-next/actions/runs/49830186083)。D21 第一增量按正式剧本 V1.1 补齐各场景对白及四条仓房调查路径核心事实，仍有实际场景演出缺口；详见 [D21 内容落地](design/chapter-01-script-implementation.md)。新 CI 待核验。

D21 第一增量：main 68c7a7cb8ab3d3a64e952ff830f9a3273983d45f，[CI 49831284148 SUCCESS](https://github.com/valuetodays/rpg-next/actions/runs/49831284148)。第二增量新增场景临时演员生命周期及 S03/S08 实际入退场，自动化测试待新 CI 核验；暂不打包 RC2。

D21 第二增量：CI 49832811126 FAILURE（gdx 7 项流程测试失败，core 通过）。修正 S03 许砚路径穿墙配置，加入已知入场坐标的移动路线加载校验与静态/动态阻塞回归。待新 CI 复验；基线恢复前不继续扩展动画功能。

D21.02 修复：c7f6d576d2943b45d109a588d628018a43bf654e，[CI 49833766698 SUCCESS](https://github.com/valuetodays/rpg-next/actions/runs/49833766698)。D21.03 新增事件内 POSE 与 SHOW_PROP、通用临时视觉、回归测试；待新 CI。未打包 RC2，未开展第二章。

D21.03：63209ee87d504be795c7caa95e5313265542403b，[CI 49835043250 SUCCESS](https://github.com/valuetodays/rpg-next/actions/runs/49835043250)。D22.01 增加可复用 clip、有限循环与逻辑时钟等待、事件镜头跟随和回归测试；新 CI 待核验。未打包 RC2、未开发第二章。

D22.01 CI 49836255452 FAILURE：编译、core 测试通过，gdx 66 项中 7 项第一章流程失败；下载 XML 确认均在 night_scene drain 未稳定。暂将该事件动作恢复到 63209ee 已通过版本，保留通用动画与镜头实现及其他场景引用；新增完整事件诊断，待新 CI 复验。原因尚未定位，不宣称已修复。用户确认当前全部人物图像为临时占位，正式制作另设阶段，详见 [人物美术制作与临时素材规范](design/character-art-production-policy.md)。D22.02 暂缓。

D22.01 回归隔离版本 60957e1676a22cc4801b26546b63aae36a6c1e8b，[CI 49837551871 SUCCESS](https://github.com/valuetodays/rpg-next/actions/runs/49837551871)。D22.02 第一增量：配置式环境规则、室内抑制雨滴、夜间色调、流程与纯渲染数学测试；待新 CI。S03 动画恢复、连续镜头、音频待办，所有人物美术仍为占位。


D22.02：715202191a8dd845cf3fe9d524ea18b842fab970，[CI 49838330552 SUCCESS](https://github.com/valuetodays/rpg-next/actions/runs/49838330552)，构建及测试通过，未运行桌面 smoke 或发行包构建。D22.03 第一增量：独立雨声环境音层、室内衰减、静音与场景切换、确定性 PCM 和音频路由测试。新 CI 待核验。S03 动画隔离仍保留；连续场景、次日回访、离村镜头仍待实施。不开发第二章、不打包 RC2。


D22.03 雨声第一增量：991a1f4ef5fd0825e30809259c039131623116d5，[CI 49842185451 SUCCESS](https://github.com/valuetodays/rpg-next/actions/runs/49842185451)。第二增量重新审查 D22.01 失败：原通关助手最多 256 次、0.01 s 每次（且对白确认消耗次数），而 S03 原动画组合含 13 个测试速度移动步、1.2 s 普通等待和 1.56 s 动画，共约 2.89 s，仅时间推进已超过预算。将有限循环预算增加至 16384，恢复原 S03 两段 clip 与两次镜头切换；每条主线流程实际观察动画各帧、锁定期间不能存档及事件结束镜头复位。新 CI 待核验；尚不将推断视为已证实修复。连续场景、次日回访、离村镜头和桌面验收待办。


D22.03 第二增量：f4131293a9a04178abb758cb6c84cbf2e38a196e，[CI 49842962896 SUCCESS](https://github.com/valuetodays/rpg-next/actions/runs/49842962896)，S03 原动画恢复及扩展预算后的真实流程断言通过。D22.03 第三增量：SCENE_TRANSFER/CONTINUATION 显式跨图接续；加载校验目标、锁、循环链，目的事件在发布前验证可执行并入队；旧帧输入和时间不继承，禁止分段间存档和装备操作，普通切图/读档不触发接续。新增核心三地图流程、非法引用与失败回归，尚待新 CI；次日回访与离村正式应用后续实施。


D22.03 第三增量：df6fc1b7f28d5e497f5f28f8e13e6d651632d554，[CI 49843738414 SUCCESS](https://github.com/valuetodays/rpg-next/actions/runs/49843738414)。第四增量：S04 问询后自动接续药铺回访，实际临时演员入场、走位、治疗 clip、家人/经营者照料对白，最终原子提交回访、入队与调查开放；药铺旁证保持可选。增加阶段提示、次日环境规则、旧存档标记迁移和异常重试入口，更新四条真实通关路线及专项断言。新 CI 待核验；离村镜头及桌面验收待办。


D22.03.04 首轮 [CI 49844866320 FAILURE](https://github.com/valuetodays/rpg-next/actions/runs/49844866320)：engine-gdx 72 项测试中 1 项失败，ChapterPortalsTest。六芒星标记收集将 SCENE_TRANSFER 当作普通地面传送点并要求 ENTER。修复仅收集 nextEvent 为空的普通 TRANSFER，新增断言实际回访链存在且原八处普通传送点、一处章节出口保持不变；新 CI 待验证。暂停离村演出增量直至恢复绿色基线。


D22.03.04 修复基线 e4adbc454bd522fafd59d9624cd67f9f274f2e1e，[CI 49847022881 SUCCESS](https://github.com/valuetodays/rpg-next/actions/runs/49847022881)。D22.03.05：新增通用 FOCUS_TILE 与环境规则 fromAction，现有 S09 确认后临时柳清禾出场、沈舟和柳清禾走到现有地图东侧边缘、停止降雨、镜头回望客栈再转向道路、最终原子提交 story_finished。取消时不改天气、不生成临时演员、不消耗 ONCE。新增核心/真实流程回归。没有开发第二章地图或制作正式人物图片；新 CI 待验证，视觉/音效待 D24 集中验收。


D22.03.05 最终基线 7c7868d305f51c795952b6492b65474f7b86c295，[CI 49850997331 SUCCESS](https://github.com/valuetodays/rpg-next/actions/runs/49850997331)，构建与测试通过，未运行桌面 smoke/发行构建。D23.01 开始：[外置内容包规范](design/external-content-pack.md)。新增版本化清单、严格单一内容源、外部目录启动与同源自检、模板导出、动态地图路径、跨内容引用检查和修改外部文件不重新编译的测试。TSJ/PNG 仍仅导出/存在检查，正式外部贴图渲染和发行布局待后续增量。新 CI 待核验；不开发第二章、不打包 RC2。


D23.01 基线 2b112ce9db6c903169305f44fdd75ffd6cfbdac3，[CI 49851749697 SUCCESS](https://github.com/valuetodays/rpg-next/actions/runs/49851749697)。D23.02A：正常游戏改用真实 TMJ/TSJ/PNG 图集，清单约束、路径边界、尺寸/PNG/GID 校验及源字节快照、共享 GPU 纹理和生命周期；自动测试替换外置 PNG 后读取新像素、内置资源不变、碰撞独立、非法引用与图片拒绝。诊断预览不变，人物仍临时程序图片，D23.02B 继续人物独立资源。新 CI 待核验，不宣称桌面视觉验收。


## Historical handoff — D23.02A verified

Code baseline `72d0be46f11f4c9ba5922fabd5c0ab4abafcefa2`, [CI #179 / 49852502545 SUCCESS](https://github.com/valuetodays/rpg-next/actions/runs/49852502545). Build and test, test-report upload succeeded; portable Windows candidate and actual desktop smoke skipped. D17–D22, D23.01 and D23.02A automated verification complete. Normal game renders validated Tiled atlas bytes via GPU texture regions; the PNG substitution test verifies the data feeding the renderer, not a real desktop screenshot. Current actor art remains procedural and temporary; no final character designs. Next D23.02B actor-specific external PNG and animation-frame mapping, D23.03 independent distribution/version rollback, D24 integrated Chapter 01 acceptance. Updated [handoff](design/chapter-01-engine-handoff.md), AGENTS.md, README and [content-pack specification](design/external-content-pack.md). Documentation-only checkpoint; no Java, game content, map or image change, no RC2 or Chapter 02. The verified code commit above is the baseline, not the SHA of this documentation commit.


D23.02B 实施：前置文档 CI [49853268618 SUCCESS](https://github.com/valuetodays/rpg-next/actions/runs/49853268618)。人物独立 sprite ID/role 模板/actor 覆盖、外置 PNG 与方向/帧矩形及可选姿态、透明通道及边界校验、同源字节快照、共享 GPU 纹理、四处绘制入口统一。新增默认九角色临时图集（沿用原程序颜色与形状，像素栅格化细节可能不同），旧无 sprite 配置保留程序占位。专用姿态缺失使用同角色站姿变换。新增外置资源替换、角色隔离、姿态、错误引用及逻辑独立测试。新 CI 待核验，未做正式人物美术、第二章、RC2 或真实桌面验收。


D23.02B 基线 6e448a8b5adeaa7978cf98cff016fdbfeea12f41，[CI 49854173506 SUCCESS](https://github.com/valuetodays/rpg-next/actions/runs/49854173506)。D23.03A：版本目录、安装 staging/校验/原子发布、active.txt 原子激活及回退、失败保留旧版、打包默认内容目录接入、同 JAR 多进程 SHA-256 验证实验及磁盘存档往返测试。push CI 不生成 RC2；新 CI 待核验，真实 EXE 打包及桌面体验尚待 D24。离线单写者、已安装目录不可变约定，不支持运行中热加载/签名自动更新。

D23.03A 自检证据补强：receipt 同时记录 content.source=external/bundled；普通同 JAR 实验与后续 native 打包自检均断言 external，避免默认内置内容 revision 相同造成误判。新 CI 待核验。


D23.03A 已核验：becbc8c23a80e314ddb2839b8165faa4cbf37800 / [CI 49855269979 SUCCESS](https://github.com/valuetodays/rpg-next/actions/runs/49855269979)；自检补强 81448ab1187b1e945fd6338e86f0ec4b83a8a2bd / [CI 49855373504 SUCCESS](https://github.com/valuetodays/rpg-next/actions/runs/49855373504)。Build and test、同 JAR 更新/拒绝/回退 SHA-256 对比、回执与报告上传均成功；最新 content-update-evidence artifact 17027575033。native candidate 与 desktop smoke 跳过。D23.03B 新增工程专用临时 jpackage app-image 实验：空格路径、无外部 JAVA_HOME/PATH、无显式 content-home、不同 cwd 下实际 EXE 初始化/导出/安装/激活/拒绝/回退及 EXE/app 文件 SHA-256 校验，只上传证据并清理临时程序，不创建发行 ZIP 或 RC2。新 CI 待核验；实际窗口、中文路径完整验收和正式发行仍待 D24。


D23.03B 首次实验 [CI #184 / 49856142337 FAILURE](https://github.com/valuetodays/rpg-next/actions/runs/49856142337)：Build and test、同 JAR 更新实验通过；jpackage 原生 EXE 初始化、导出、安装、V2 激活及自检成功。故意激活 missing 时日志为 IOException: Missing or linked content revision: missing / Failed to launch JVM，随后 WaitForExit(90000) 超时，推测 Windows GUI launcher 对逃逸 main 的异常弹窗阻塞（未直接观察弹窗）。回退、最终 EXE/app 哈希比较未执行。保留负面用例及超时门槛；修复 headless CLI 入口捕获 IOException/RuntimeException，stderr CONTENT_COMMAND_FAILED、显式 System.exit(2)，不改正常游戏窗口模式。JAR 与 EXE 实验要求退出码 2，EXE 进一步检查错误诊断、active.txt 保持 V2、无成功回执，再继续回退。新 CI 待核验；暂不进入 D24。


D23.03B 修复基线 c1f19b615ede0cfe35cfe5dd0922b049829ad793，[CI #185 / 49857536421 SUCCESS](https://github.com/valuetodays/rpg-next/actions/runs/49857536421)。普通构建、同 JAR 实验及原生 EXE 工程实验完整通过；missing 诊断/exit=2、指针不变、回退、EXE/app SHA-256 一致，native-content-evidence 17026504907。D23 工程闭环，未构建发行 ZIP，桌面 smoke skipped。进入 D24：[集中验收规范](release/chapter-01-acceptance.md)。D24.01 复用生产 StoryContentBundle 运行已有通关/支线测试，新增从实际安装版本完整通关及磁盘存档检查，待新 CI；D24.02 桌面证据和 D24.03 集中玩家体验后续。不新增非必要功能、不制作正式人物或第二章、不发布 RC2。


D24.01 已核验：836137873e03a417dc4f08d78b7e78b8cdeb45f6，[CI #186 / 49858739556 SUCCESS](https://github.com/valuetodays/rpg-next/actions/runs/49858739556)。Build and test（含生产 StoryContentBundle 通关、已安装外置版本完整通关及结局存档恢复）、同 JAR 更新回退、原生 EXE 工程实验和证据上传均通过；发行 ZIP 与实际 desktop smoke 跳过。D24.01 完成，下一步 D24.02 桌面工程验证（隔离存档、真实窗口渲染、纹理、字体、输入、音频及中文路径证据），再 D24.03 集中试玩。当前仅更新文档，无生产代码/剧情/美术变动，不生成 RC2 或第二章。测试使用确定性战斗与加速格移，不代表实际玩家时长或难度。


D24.02A 实施：前置文档 CI [#187 SUCCESS](https://github.com/valuetodays/rpg-next/actions/runs/49860266846)。增强实际 desktop smoke（真实 GL framebuffer、标题/探索/暂停/恢复截图、注入按键通过正常 update、独立临时磁盘存档和清理、音频后端状态、DPI/renderer、明确回执），原生 app-image 空格/中文路径测试单独记录、证据上传和清理；不发布 RC2。新 CI 待核验，desktop 步骤非阻塞，不可把总体绿色误记为桌面通过。物理键盘、可听声音、实际玩家体验仍待集中验收。


D24.02A 检查 CI #188 / 49946148027：Build/test、JAR 和 native EXE 更新/回退 PASS；desktop step 被 continue-on-error 掩盖，artifact 17068060336 显示 WGL/OpenGL 不可用，未产生截图。Unicode 安装路径 self-check 报 could not find java.dll，已定位 jpackage ANSI path 代码页问题。D24.02B 实施 activeCodePage=UTF-8 manifest patch。首次 CI #189 显示 jpackage app-image 不包含 runtime/bin/java.exe，导致把可选 Java 启动器当必需文件失败；已调整为必须 patch 主 RpgNext.exe、可选 patch java.exe/javaw.exe，并把实际存在的运行时启动器纳入 SHA-256 回归。hosted runner 无 OpenGL 分类为 BLOCKED_ENVIRONMENT；只有中文路径自检 PASS 才能完成路径验收，实际桌面仍须在有图形驱动的 Windows 机器验证。CI #188 总体绿色不代表桌面通过。

D24.02B 首轮 CI #189：构建及 JAR 更新通过；UTF-8 manifest patch 成功写入 RpgNext.exe，但脚本误将 app-image 中不存在的 runtime/bin/java.exe 设为必需，导致 native step failure、桌面测试 skipped。修正为只要求主 launcher，runtime Java launcher 若存在才 patch，并加入哈希校验。Unicode 路径修复尚未验证。


D24.02B CI #190 / 49948394233 SUCCESS：Gradle clean test build、JAR 外置更新/回退、原生 EXE 更新/回退均 PASS；UTF-8 Active Code Page manifest patch 写入主 RpgNext.exe，native update/rollback 运行成功。注意该 run 的 workflow 文件未保留 D24 desktop step，因此没有执行中文路径 self-check，也没有桌面窗口/截图证据。已恢复 D24.02A 桌面代码与 CI 步骤，下一轮 CI #191 将重新验证 Unicode 路径并将 hosted runner WGL 不可用明确记录为 BLOCKED_ENVIRONMENT。实际 GPU 桌面体验仍未验收。


D24.02A/B 实机 PASS：CI #191 [49948999977](https://github.com/valuetodays/rpg-next/actions/runs/49948999977) 中文路径自检 PASS、hosted runner 窗口 BLOCKED；用户 RTX 3070 / 1280×720 / DPI 1.0 / OpenAL / JDK 25.0.5.1 实机回执 desktop-spaces、unicode-self-check、desktop-unicode 3/3 PASS，8/8 PNG，62 项程序哈希一致，非法版本 exit=2，隔离存档恢复通过。证据 d24-evidence.zip SHA-256 6bd67d85a8c6cf18bc08d8443abd7aae93c80e8da05879209abe6f4ca3d1fc12，原始证据留用户侧。两轮退出均有未播放 music-BATTLE.wav 文件锁清理警告；D24.02C 修复为 GeneratedWaveFile 内存 WAV，依据 libGDX 1.14.2 Wav.Music / OpenALMusic 源码，不再产生临时音频文件；新增流重开/独立性、PCM 内容和 <4 MiB 预算测试。修正 restored.png 在 load 后下一渲染帧采集。CI 及实机回归待验证，真实物理输入/声音听感/完整通关体验在 D24.03 集中验收；NPC 名称局部重叠留表现层反馈，不发布 RC2。


D24.02C CI #192 / [49958586886 SUCCESS](https://github.com/valuetodays/rpg-next/actions/runs/49958586886)，基线 `b1e39e551f9a2cca941fd6c2003c85846a1ded33`：Build/test（含内存 WAV）、JAR/native 更新回退、中文路径自检 PASS，hosted Windows 两个实际窗口 BLOCKED_ENVIRONMENT。D24.03 待用户一次集中实机回归和完整试玩。音频实机修复尚未确认，不发布 RC2 或开发第二章。


D24.03 玩家试玩发现待定位问题：[Issue #1 — M05 旧仓房持续按住右方向键会中断，单步移动正常](https://github.com/valuetodays/rpg-next/issues/1)。用户确认发生时相关对话已结束、没有正在显示的对话；单步按下/松开右方向键正常，持续按住则在仓房内某处停止，重复单步仍可继续。当前只记录现象，不认定为碰撞或剧情输入锁问题，也未修改代码。后续用用户对应任务进度和 M05 Tiled 地图建立集成复现，记录停止前后 tile、held/pressed、移动请求结果、当前事件/锁及 collision；修复需同时覆盖连续 held、真实障碍和剧情锁结束行为。D24.03 暂不 PASS，完整试玩可在问题定位修复后继续。


D24.02C Windows 实机回归 PASS（2026-12-17）：用户证据 d24-final-evidence.zip SHA-256 `1c55ac20008562b1e2f4b6d921ffc801fd58ef690b763b6b442ba7ca792b9078`。desktop-spaces、unicode-self-check、desktop-unicode 3/3 PASS；RTX 3070、Java 25.0.5.1、OpenAL、1280×720、DPI 1.0、72 帧；两种路径回执均 memory-backed audio，28 个日志无 Audio cleanup 警告；8 张截图有效，原生更新/回退 PASS，62 项哈希前后相同，非法 revision exit=2。CI #193 [49971237432 SUCCESS](https://github.com/valuetodays/rpg-next/actions/runs/49971237432)。工程桌面/音频清理回归 PASS；自动化使用 synthetic-key-actions 且只截取 M01，不代表真实键盘长按、音频听感或完整通关。D24.03 玩家验收待用户确认是否完整通关及反馈；M05 长按移动问题继续跟踪 Issue #1。


## D24.03 第一章主线完整通关（2026-12-17，用户确认）

用户确认已从第一章开场完整游玩至章节结尾，主线流程完成。主线玩家流程记为 PASS。用户本轮没有游玩支线任务，因此所有支线任务均为 NOT TESTED / 待单独验收；不得将主线通关等同于第一章全部内容（主线+支线）验收完成。

本次完整主线流程中记录的体验问题继续保留：
- [Issue #1 — M05 旧仓房持续按住右方向键会中断，单步移动正常](https://github.com/valuetodays/rpg-next/issues/1)：用户通过单步输入继续流程，问题本身仍未定位/修复，不能因为通关而关闭。
- [Issue #2 — M01 章节出口提示需明确区分许砚托付信与青岚门急信](https://github.com/valuetodays/rpg-next/issues/2)：剧情已能继续，急信通过 M02 的询问桌交互触发；出口提示和标记仍有文案/可理解性改进空间。

D24.03 当前验收边界：第一章主线完整通关 PASS；工程/桌面回归 PASS；支线内容未验收；Issue #1 移动长按问题未修复；Issue #2 文案与章节出口标记待完善。下一阶段先处理影响基础操作和剧情可理解性的已知问题，再制定支线逐项验收清单。正式人物美术仍属于独立后续阶段。


## D24.04 独立雨夜开场序章（已合并，实机 6/7 PASS）

用户确认新增约 12 秒的独立开场：沈舟雨夜赶路、闪电照出不具名黑影、进入临溪客栈、显示「次日清晨」，之后进入原有 M01 开场。硬性约束：不改 `initialMap=M01`、M01 出生点/剧情/事件/NPC/任务/Flag，不改存档；序章播放期间不创建正式 GameSession runtime，结束或跳过后复用原 `session.newGame()`。从标题界面读档不播放序章。实现提交见 [PR #3](https://github.com/valuetodays/rpg-next/pull/3)，分支 `codex/d24-04-opening-cinematic`，head `09678ac434faddf271f183b19aedf723e2841ee0`。CI #197 / [49982354016 SUCCESS](https://github.com/valuetodays/rpg-next/actions/runs/49982354016)：clean test build、内容更新/回退、原生 EXE 更新/回退均 PASS；Unicode 路径 self-check PASS。Hosted Windows runner 的 WGL/OpenGL 窗口启动为 BLOCKED_ENVIRONMENT，workflow_dispatch 的实际桌面 smoke 未执行。故自动化工程回归 PASS，序章实际视觉、动画节奏和声音听感仍未验收；PR 尚未合并。


## D24.04 合并及用户实机验收（2026-12-17）

[PR #3](https://github.com/valuetodays/rpg-next/pull/3) 已合并至 main，代码基线 `f4a2ce3c248d30ad91537b568a6747d029b507cc`。[CI #197](https://github.com/valuetodays/rpg-next/actions/runs/49982354016)、[#198](https://github.com/valuetodays/rpg-next/actions/runs/49982867142) 及合并后 [#199](https://github.com/valuetodays/rpg-next/actions/runs/49983494093) 均 SUCCESS；构建测试、JAR/native 内容更新回退和 Unicode self-check PASS；hosted WGL 两路径窗口仍 BLOCKED_ENVIRONMENT。

用户实机反馈：雨夜赶路、雨滴/闪电/黑影/雨声/雷声、进入客栈、次日清晨自然衔接原 M01、Space 跳过、正式游戏移动/对话/菜单，6/7 项 PASS；旧存档从标题加载且不重播序章一项 NOT TESTED，没有报告失败项。合并前后 engine-core 与 engine-gdx/src/main/resources 下 82 个文件 Git blob SHA 一致，无新增、删除或修改；标题 L/A 仍直接调用原 load/restore，只有 Enter 创建 OpeningCinematic。代码核对不是旧存档实机验收，后者留到下次集中验证，无需用户单独重复操作。序章演出及原开场衔接验收通过，旧存档实机兼容验证未关闭；不声称全部验收完成。占位美术仍非正式资产。

后续按用户最新决定：Issue #1 M05 长按移动暂缓，等待其它地图观察，不修改移动引擎；优先 Issue #2 许砚/客栈老板剧情进度台词及章节出口可理解性，不改变现有开场和已通关主线条件；再整理支线集中验收，最后决定第一章冻结。不开发第二章、不打包 RC2。


## D24.05 交接入口已建立

下一阶段待实施：[D24.05 剧情体验完善与收尾](design/d24-05-dialogue-and-exit-handoff.md)。仅文档交接，无代码改动。用户要求跨对话以 GitHub 文档为准，不再复制长篇交接提示词。Issue #1 暂缓、Issue #2 优先，D24.06 支线集中验收、D24.07 最终验收与冻结。

## D24.05 实施（CI 待核验）

Issue #2：只修改 M02 进度对白、M01 出口锁定提示、任务目标和出口标记（始终显示「章节出口」，真正结章仍走原事件并显示「敬请期待第二章」）。报信弟子仍由询问桌 REGION 交互触发；不提前赋予 NPC 未获知的情报，不修改任何原主线触发、提交 Flag、存档、移动或开场。新增/更新真实 GameSession 通关测试：阶段对白连续两次、无 Flag/ONCE 副作用、原急信与照料主线优先级、急信前出口阻止、照料前出口阻止、照料后结章、读档重复对白。旧存档标题加载实机和新提示视觉仍待集中验收。Issue #1 保持暂缓；无第二章/RC2。

## D24.05 认知边界修正（用户确认，2026-12-17）

首版 PR #4 head `0046f4c8378b5fa3022feab951484cc8cff01624` 的 CI #202（49985552608）SUCCESS，但用户指出出口对白预知未来。该成功记录仅对应修正前代码，不代表新提交已通过。正式新增「未经历的事情不要猜」全项目原则，见人物创作总原则 §8.1、AGENTS.md 和 NPC 对话规范。急信前出口、许砚、老板及日志改为商议行程、普通招待；不再提前暗示青岚门消息。原 M02 inquiry_table 触发、剧情 Flag 和结章条件不变。测试更新明确台词/任务目标与急信前无剧透断言；新 CI 待核验。其他章节全量叙事审查不在本次局部修正内。

## D24.05 自然对白修正（2026-12-17）

用户确认药铺回访沈舟对白改为「看来他们确实来过这里买药。」；同类渡口后置调查改为「这倒和他们说的对得上。」。此前仓房受雇供述已经发生，因此原句问题并非必然剧透，而是把局部证据强行联系幕后人物、像自言自语或分析报告。新增人物创作总原则 §8.2 及 AGENTS.md 约束。仅两处对白文案和内容回归断言，事件条件、动作类型、Flag、原开场不变。上一轮认知边界修正 `cfaf10f3ff97486f4102abcb5fb8a27a3b349885` 的 CI #203 / 49986358920 SUCCESS；本轮新 CI 待核验。未作全章对白审查。

## D24.05 第一章对白专项审查（2026-12-17）

此前自然对白修正 CI #204 / 49986980166 SUCCESS，head 614b778fbb4a889fdc5b878d194eb71556de7604。此次扫描第一章实际配置全部对白（含四条仓房分支），针对明显的认知越界/报告式台词做局部改写：早期出口不提前点名未知的旧仓房；药铺、渡口及仓房旁证按当前所见询问与回应；四条战前分支不先认定雇佣，战后由当事人供述药物来源，取消反复总结案情；信件托付不刻意预告掌门失联；老板不自动获知急信；纸鸢小段自然化。战斗开始前的可见角色/战斗名称采用外观称呼，内部 actor、encounter ID 及作者视角身份不变。未重写原 M01 开场/夜袭及序章；未修改任何事件条件、动作类型/顺序、Flag、战斗数值或存档。更新正式剧本可匹配原句及内容断言；完整语义/听感仍需后续集中体验，新 CI 待核验。

## D24.06 支线专项验收（2026-12-17）

D24.05 PR #4 已合并，CI #205 / 50000195247 SUCCESS，main 合并提交 `5d74a8b42223323c42b3fe1eb39f3d409ec5c9bd`；合并 CI #206 / 50007156665 核查中。D24.06 以现有《纸鸢不归》为样本，在真实地图和 GameSession 中补足顺序、任务物品持有/交付、重复交互、稳定阶段磁盘读档、跨图、晚接任务及未完成支线正常结章的自动化测试。现有配置和引擎无需修改；新 CI 待核验，不将自动化等同于玩家验收。当前交接见 docs/design/d24-06-side-quest-acceptance.md。Issue #1 保持暂缓；Issue #2 的改动已合并，玩家新提示体验仍待集中验收。无第二章、无 RC2、尚不冻结。

## D24.07 引擎冻结前的内容独立性验证（2026-12-17）

D24.06 PR #5 / CI #207（50007610783）SUCCESS 已合并，main `2aeb25d0f5f638165e44a0a17f08ae357746cc9c`；合并 CI #208（50020450627）待核验。D24.07 新增仅在 JUnit 临时目录生成的外置内容扩展探针：新增第六张测试地图、NPC、对话、动画、任务物品、支线、普通药物、武学与学习链，安装/激活、实际交互、存档、回退均由现有引擎完成；不修改正式第一章或运行时代码，不是第二章内容。新 CI 待核验。真实窗口与玩家体验、旧档不重播序章、Issue #1 暂缓及 Issue #2 新文案体验仍待集中处置。详见 docs/design/d24-07-engine-readiness.md；不宣布冻结、不发布 RC2。

## D24.07 探针首次 CI 失败及修正（2026-12-17）

CI #209 / [50021227170](https://github.com/valuetodays/rpg-next/actions/runs/50021227170) FAILURE，engine-gdx 97 项中 1 项失败。下载 test-reports artifact 17098404636，XML 根因 `Scene action requires player-only ALL lock: fixture_take`（EventDefinition.java:284）。代码核查亦发现原探针将 LOOT 混入对白及 COMMIT_FLAGS，违反现有单动作、玩家、ALL、ONCE 的奖励契约；该第二个问题是静态检查发现，并非本次已观察到的第二个 CI 异常。修正探针：演出及提交事件 ALL；归还与独立一次性奖励分开，增加归还后领取前存档、奖励 ONCE 记录及重复交互防重断言。未放松引擎校验，未修改正式内容；新 CI 待核验。D24.06 合并后 CI #208 / 50020450627 SUCCESS。

## D24.07 金钱指令及探针修正（2026-12-17）

CI #210 / 50023420979 FAILURE：test-reports 17099864116 的 XML 显示 fixture_reward 在 M06 已即时完成，而测试 expectEvent 要求 activeEvent 非空。改为同帧交互后检查余额/背包与 ONCE 记录，不改变 LOOT 契约。用户指出缺少剧情金钱收支指令：新增 GAIN_MONEY、SPEND_MONEY，正 long amount，ALL、玩家、最后一个动作；可在 SAY/CONFIRM/WAIT 后执行，奖励及带 Flag 原子转换的事件必须 ONCE，纯消费可 REPEATABLE。可选 expected/updates 同时提供，校验余额、溢出、Flag 守卫，失败不扣款/发钱/提交/消费 ONCE；确认取消不变，余额使用既有存档字段。新增外置探针覆盖不足、溢出、重试、重复领取、确认取消、成功及存档。无正式剧情修改；新 CI 待核验。普通物品 LOOT 仍为独立事件，非本次扩大范围。

## D24.07 真实支线金钱指令落地（2026-12-17）

CI #211 / [50025069724](https://github.com/valuetodays/rpg-next/actions/runs/50025069724) SUCCESS，外置扩展及金钱指令工程探针通过。按用户要求将 GAIN_MONEY/SPEND_MONEY 应用于正式《纸鸢不归》：归还纸鸢时梁婶谢礼五两，与 paper_kite_returned 原子提交；原药包及回报流程不变。回报后可选向周师傅预付二两修补材料费，需确认，余额不足/取消不扣款、不提交，不阻断原支线或主线。支付成功才开启「纸鸢修补」后续任务，向梁婶告知后完成；不提前断言已修好，不改变周师傅与梁平的关系。金额为本轮按现有药铺价格作出的暂定内容设计。已归还纸鸢的旧档不追补谢礼；新 Flag 缺失视为 false，旧原支线状态保留。新增真实地图收支集成回归，覆盖普通商店消费导致不足、取消、成功、重复、读档、任务完成和主线目标不变。既有 D24.06 支线零银两变化断言更新为五两合法奖励；未选择修补仍保留五两。运行时代码未新增修改，新 CI 待核验，尚未实机体验。

## D24.08 基础指令审查（2026-12-17）

PR #6 已合并至 main `ec3dadedfb673a6d8ef7d16a122e097f1e43a700`，CI #212 SUCCESS；合并 CI #213 本次查询 in_progress/尚无结论。已对照实际解析/调度/会话/存档代码建立 22 个可配置动作、5 个触发、3 个条件 token 与 24 项能力矩阵，区分已有/有限/缺失；P1 候选为普通物品收支、只读银两/背包条件、剧情经验，P2 按需求评估定量恢复/属性等；已有 Flag 驱动队伍不重复造指令。详见 docs/design/d24-08-instruction-audit.md。审查仅文档，详细语义尚未批准；D24.09 指令参考手册、D24.10 集中验收与冻结取代早期 D24.07 冻结安排。实机待验收项及 Issue #1 暂缓不变，不开发第二章、不发布 RC2。

## D24.08A P1 资源指令实现及第一章成品顺序（2026-12-17）

PR #7 已合并至 main `25d9068846daf476987879d8c604e2f1dcfd53c6`，CI #213/#214 SUCCESS。用户批准先实施 P1，并明确第二章前要完成角色图片、武学特效、剧情特效等。实现 GAIN_ITEM/TAKE_ITEM/GAIN_EXP 与 MONEY_AT_LEAST/MONEY_BELOW/ITEM_AT_LEAST/ITEM_BELOW，统一资源事务与真实条件调度、旧档读取及标记语义。外置 M06 扩展测试已提交，CI 尚待验证；正式第一章剧情不变。详见 docs/design/d24-08a-resource-primitives.md 和 docs/design/chapter-01-production-roadmap.md。D24 工程基线不等于第一章成品；后续角色/战斗/特效/地图/UI 制作和集中验收完成后，才讨论第二章。

## D24.08B 人物基础剧情指令（2026-12-17）

PR #8 / CI #216 SUCCESS 已合并至 main `83c72d124ebe908ba0972b8cbc94e96a26efaa80`；合并 CI #217 本次最初查询 in_progress。新增 RECOVER（HP/MP 定量恢复，可显式解毒、复活）与 GAIN_ATTRIBUTE（五种永久正向增量），复用 ResourceChange 终止事务与既有角色存档；外置 M06 探针及纯状态/事件校验测试已提交，CI 待验证。详见 docs/design/d24-08b-character-primitives.md。正式第一章剧情不变；暂不新增独立 LEARN_SKILL、战斗新机制和音效指令，先完成基础指令参考手册，再专项设计战斗。第二章不启动，第一章成品路线不变。

## D24.09 引擎剧情指令参考手册（2026-12-17）

P2 PR #9 / CI #218 SUCCESS 合并至 main `b86afc70b95a229e964f5c2841b54739fb9e7b78`；合并 CI #219 / 50045530140：completed/success（本次查询）。 已依据实际 ContentLoader、EventDefinition、EventMatcher、EventScheduler、GameSession、SceneAnimation、StoryJournal 及外置包契约编写 docs/design/engine-instruction-reference.md：27 动作、7 条件、5 触发、完整事件格式、参数/锁/重复/事务/取消失败/存档、真实纸鸢示例和测试证据，明确内部 Java 类型与配置 token、未实现功能。仅文档，不修改正式剧情或运行时。新 CI 待确认。基础指令阶段收口后进入战斗系统与武学规则专项审查，再推进人物美术、武学/剧情特效和第一章完整成品；第二章不启动。Issue #1 继续暂缓，真实玩家验收集中安排。

## D25.01 战斗与武学专项审查（2026-12-17）

D24.09 PR #10 / CI #220 SUCCESS 已合并至 main `fa01552668e8f05d962051795e5dc2a97a0973a2`；合并 CI #221 / 50046613674 本次查询 completed/success。对照 docs/design/README.md §3–6、RES-12.02–06、RC2 FB-03/09/10 与实际 BattleEngine、SkillDefinition、BattleCommandSelection、GameSession、BattlePlayback 等源码，完成 15 项战斗能力/差距审查，建议 D25.02 群体目标/复活/结构化记录，D25.03 状态和百分比修正，D25.04 AI/菜单/逃跑，D25.05 内容 Schema 与表现桥接。详见 docs/design/d25-01-battle-rules-audit.md。本轮仅文档，细则未全部确认，无正式战斗、剧情、美术变更。第一章正式角色图片、武学和剧情特效、成品验收先于第二章；不发布 RC2，Issue #1 暂缓。

## D25.02 武学目标与施法结算（2026-12-17）

PR #11 / CI #222 SUCCESS 已合并至 main `de25b02746a4741f4bee6839540bcf8e533e92e8`。D25.02 新增目标范围、群攻/群疗/SELF/单体复活、共享目标校验、一次施法一次扣费及结构化 TargetImpact；旧技能默认单体，正式剧情与数值不变。新增核心、配置与播放回归，CI 待核验。详见 docs/design/d25-02-skill-targets.md。D25.03 状态/属性修正后续；不开始第二章或正式特效生产，不发布 RC2，集中实际玩家验收。

## D25.03A 状态生命周期及战斗临时修正（2026-12-17）

PR #12 / CI #224 SUCCESS 合并至 main `8903630e2091beb0953dbce06b53da45ce5c23bc`。有限回合 SLEEP/SEAL/CONFUSE、CLEANSE、BUFF/DEBUFF（ATK/DEF/SPEED 百分比，基础值与固定装备分离）代码与回归已提交，待新 CI。具体规则见 docs/design/d25-03a-battle-status-modifiers.md。保留毒、旧技能和正式第一章内容；装备百分比/必要集成验证留 D25.03B，HP/MP 临时上限独立评估。Issue #13 仓房敌方固定攻击第一名存活角色留 D25.04，未修复。第二章不启动，不发布 RC2。

## D25.03B 装备百分比与统一属性公式（2026-12-17）

D25.03A PR #14 / CI #226 SUCCESS 已合并至 main `bd5626b54fb6251192c838066a78aacd20b1f261`。B 新增装备五项可选百分比，统一基础/固定/百分比来源及单次取整，保留现有装备与存档格式；角色和会话回归已提交，B CI 待核验。详见 docs/design/d25-03b-equipment-percent.md。临时 HP/MP 上限、装备免疫/回合恢复仍非本轮范围。下一步 D25.04 优先 Issue #13，敌方技能、分层菜单、逃跑分批处理；不启动第二章或 RC2，集中实机验收。

## D25.04A 战斗 AI 与 Issue #13（2026-12-17）

D25.03B PR #15 / CI #228 SUCCESS 合并至 main `b849fb03cf5fd95c2064561577f34fe21ed3f760`。默认 AI 目标随机选择存活对手，支持 LOWEST_HP/FIRST，敌方可选有序技能列表，按合法性及效果需要选择并回退普攻。新增核心与真实仓房配置自动化测试，PR 待 CI；Issue #13 保持打开等待合并及集中试玩。详见 docs/design/d25-04a-battle-ai.md。D25.04B 菜单/逃跑后续，正式仓房数值及剧情不变，不开发第二章或 RC2。

## D25.04B1 分层战斗菜单（2026-12-17）

基于 D25.04A PR #16 head `4ef03cb4fe9cfb2f9204194f1ab50ae7ecd5858f`，新增分类→武学/物品→目标→整轮确认的桌面菜单及核心导航测试；共享药品预留与原直接接口保持兼容。详见 docs/design/d25-04b1-battle-menu.md。待 A CI/合并及 B1 CI；逃跑独立到 B2，不开放仓房强制战斗逃跑。未做实机，不启动第二章、RC2 或最终美术。

## D25.04B2 逃跑机制（2026-12-17）

B1 PR #17 / CI #232 SUCCESS 合并至 main `2d43d3143a4b1a75f7c7062d7e7cac12ea3015a8`，main CI #233 SUCCESS。新增显式遭遇逃跑概率、独立 ESCAPED 结果、菜单及地图取消/资源保留/存档回归；默认禁逃，正式仓房不变。详见 docs/design/d25-04b2-battle-escape.md。新 CI 待确认；下一阶段 D25.05 武学配置与特效接口。不启动第二章、RC2 或宣布最终冻结。

## D25.05A 武学表现时间轴（2026-12-17）

D25.04B2 PR #18 / CI #234 SUCCESS 已合并至 main `ebf0a852d32e9a8a1cfeae2eafcdaeb84287124e`。A 新增可选外置武学起手/飞行/恢复时间、运动方式及既有音效映射，实际桌面播放使用该配置；旧内容时间轴兼容，规则及存档不变。新增外置包与混合时长回放回归，CI 待核验。详见 docs/design/d25-05a-battle-presentation.md。真实 PNG/外部音频、分类规则文件迁移留后续，不宣称正式特效完成；第二章、RC2 暂停。

## D25.05B 外置武学特效（2026-12-17）

A PR #19 / CI #236 SUCCESS 合并至 main `80ae002daedd5b09f167e5c2340af518609dce95`。B 实现 manifest 声明的透明 PNG clip、三阶段绑定、群体轨迹/命中位置、桌面绘制及纹理释放。新增外置包及纯位置回归，CI 待确认；正式资产/武学未改变。详见 docs/design/d25-05b-battle-effects.md。下一步分类数据文件及外置音频；无正式特效验收、第二章或 RC2。

## D25.05C1 分类 JSON 规则加载（2026-12-17）

B PR #20 / CI #238 SUCCESS 已合并至 main `b7731b17b927692e61f474d593a4166d6e0f751d`。C1 新增四类可选外置 JSON 文件及统一校验，生成现有第一章等价规则测试夹具、逐键/存档兼容回归，正式 bundled 模板仍为旧格式。详见 docs/design/d25-05c1-classified-rules.md。CI 待核验；C2 默认模板迁移、安装/回滚及表现配置和外置音频后续。无第二章、RC2 或最终冻结。

## D25.05C2 正式分类 JSON 内容包（2026-12-17）

C1 PR #21 / CI #240 SUCCESS 已合并至 main `e475e91a3637c6163fd6ce9b0d61e96f1aa2b19e`。C2 将四类等价 JSON 升级为正式内容源，新默认 revision=chapter-01-classified-v1；旧单文件保留作兼容回归基线，不再是正式编辑入口。M06 内容实验改为 JSON，新增旧版→新版→旧版磁盘存档及安装回滚测试。详见 docs/design/d25-05c2-production-json.md。CI 待确认，后续表现数据/外置音频及正式美术；不开发第二章、RC2 或宣称最终冻结。

## D25.05D1 外置音频（2026-12-17）

C2 CI #242 失败于负向测试的换行兼容性，修复 head `72fc967d96df3a588142fb5e75bd3f406588cfbe` / CI #243 待确认。D1 基于该修复，新增外置 PCM WAV 音乐、雨声、通用 cue 与指定武学命中音效、内存加载及生命周期，未修改正式素材。详见 docs/design/d25-05d1-external-audio.md。D1 CI 待验收；后续独立表现配置与剧情音效能力、正式人物美术。无第二章、RC2 或最终冻结。

## D25.05D2 剧情音效与独立表现 JSON（2026-12-17）

D1 PR #23 / CI #245 SUCCESS 已合并至 main `3db23853db2b4514b2bf66c889bdc4b83f7e4629`。D2 新增 PLAY_SOUND 非阻塞事件指令、外置剧情声音映射、独立可选 presentation.json 与严格兼容加载；新增运行时、外置包和安装回归。详见 docs/design/d25-05d2-scene-presentation.md。新 CI 待核验；正式美术、音乐、实际播放未验收。下一步正式人物设计与动画规格，按需要补齐剧情演出能力；不启动第二章、RC2 或最终冻结。

## 2026-12-21 E03.02 · 武学、装备与战斗效果配置审查

PR #38 已合并至 main `1e7a5d5f52a3ac9b14c38b36b07d1c94ae800f39`，[CI #279](https://github.com/valuetodays/rpg-next/actions/runs/50802004175) SUCCESS。基于实际代码核查已支持单体/群体武学、复活、状态/回合修正、成长学习链、四槽装备固定及百分比属性、敌人 AI/技能、外置表现；复合武学、装备免疫/回合恢复、Boss 分阶段仍缺少通用定义。本轮不臆造新脚本或改变正式战斗规则，提交配置兼容及非法引用自动化测试、严格重复校验和正式 [E03.02 能力矩阵](design/obj-01-e03-02-battle-content-audit.md)。新 CI 结果尚待核验，不能把 main #279 当作新分支证据。后续 E04/E05；正式美术、第二章、RC2 与集中玩家验收仍未开始。

## 2026-12-21 E04 · 线性章节与完成档续接

PR #39 已合并，main `46ed7033` 的 [CI #281](https://github.com/valuetodays/rpg-next/actions/runs/50804173345) SUCCESS。本轮 [E04](design/obj-01-e04-chapter-continuation.md) 沿用存档格式和事件队列，加入外置主线串联、入口验证、连续游玩及旧完成档续接回归测试。验证结果以本次 PR 的 Actions 为准。E05 综合演练与集中实机验收待办，正式美术及第二章仍暂停。

## 2026-12-21 E05 · 固定引擎的跨章节综合验收

PR #40 已合并，main `731d453b` 的 [CI #284](https://github.com/valuetodays/rpg-next/actions/runs/50819181164) SUCCESS。新增 [E05 验收驱动和证据说明](design/obj-01-e05-frozen-engine.md)，在同一 Windows 工程镜像上验证临时资源包、两条续玩路径、跨进程读档、非法包拒绝和原档回退。本轮证据见 [PR #41](https://github.com/valuetodays/rpg-next/pull/41) 对应 Actions 和 native-content-evidence。图形实机、成品集中试玩、正式美术和第二章仍待后续安排。

[首轮 CI #285](https://github.com/valuetodays/rpg-next/actions/runs/50823189323) SUCCESS，六个阶段通过，错误入口被拒绝，原版本及两份旧档恢复成功。补充生产 Java 和安装内容哈希核对后，以最新 CI 为准。

## 2026-12-22 第一章试玩修订 F01.01～F01.07

PR #41 合并于 `223c8565`，[CI #287](https://github.com/valuetodays/rpg-next/actions/runs/50825173443) SUCCESS，E05 两条路径、跨进程恢复、拒绝与回退通过，92 个 Java 文件、20 个资源文件和镜像哈希验证通过。WGL 环境仍受限。

本轮 [演出改动与验收](design/f01-01-07-scene-feedback.md) 涵盖客栈搀扶、队友临时走位、对话朝向、序章远影、离村淡出、独立步速、纸鸢索财战与退场。[CI #288](https://github.com/valuetodays/rpg-next/actions/runs/51015638692) 发现旧图集回退缺少新增映射以及演员数、章名、旧序章断言需同步。修正后以 [PR #42](https://github.com/valuetodays/rpg-next/pull/42) 最新 Actions 为准。玩家集中实机确认待办。F01.08、另两条支线、正式美术和第二章均未实施。

## 2026-12-22 第一章支线与演出设计（仅文档）

[PR #42](https://github.com/valuetodays/rpg-next/pull/42) 已合并至 `56064f3`，[CI #290](https://github.com/valuetodays/rpg-next/actions/runs/51017284602) 通过，桌面图形验证仍受 WGL 限制。

新增[剧情演出原则](design/narrative-staging-principles.md)、[Q02《一包药》与 Q03《迟到的家书》](design/chapter-01-side-stories-q02-q03.md)及[剧情主导与地图领队](design/story-map-leader.md)。第一章共规划三条支线，现仅 Q01 已实现。两条新增支线由柳清禾、沈舟各自主导，人物决定结果。领队切换仅为设计，未修改程序、事件、地图、美术或存档。

## 2026-12-22 F02.01 审查及 F02～F05 计划（仅文档）

已核对 main `5640303`，PR #43 合并，[CI #292](https://github.com/valuetodays/rpg-next/actions/runs/51021561310) SUCCESS。[F02.01 审查](design/f02-01-map-leader-audit.md)确认 player 控制格/沈舟成长 ID 重合、柳清禾成长 ID healer 与临时演员 liuqinghe 分离、旧存档无领队字段等缺口。[实施计划](design/f02-f05-implementation-plan.md)明确 F02 领队、F03 采药、F04 家书、F05 回归验收顺序。仅 F02.01 已完成；F02.02 待开始。用户另外确认[第二章家书后续](design/chapter-02-family-letter-followup.md)方向：儿子通过帮助主角取得合理报酬，解决返乡银两问题，不提前开发第二章。

## 2026-12-22 F02.01A 人物身份规范

用户确认永久人物 ID 使用 char_a、char_b，不依赖姓名、职业或数字编号。[人物身份规范与实施步骤](design/character-identity-standard.md)先于 F02.02。保留现有地图键、成长键和 v1 存档语义。此提交仅文档；实施及 CI 另记。

F02.01A.01：实现外置 growth.json 的可选 characterId、严格一对一映射和 GameSession 身份查询。char_a/player、char_b/healer 保留原成长、地图与 v1 存档键；加入身份校验、改名及三人队伍旧档双向字节兼容测试。CI 待核验。演员绑定与其余 ID 分配仍待 F02.01A.02；旧引擎严格解析器不承诺加载含新字段的新版内容包，回退需同时回退内容包。尚未实现领队切换。

## 2026-12-22 F02.01A 发布前存档边界调整

[PR #45](https://github.com/valuetodays/rpg-next/pull/45) 首轮 [CI #295](https://github.com/valuetodays/rpg-next/actions/runs/51027450887) SUCCESS。用户明确：尚未发布 v0.0.1，不需兼容历史开发存档。修订人物规范、F02～F05 计划及 AGENTS.md；F02.01A.02 直接统一成长、战斗、名册、新存档的人物键，清理仅为旧档保留的过渡映射。保留现有剧情、地图控制实体、当前版本存读档及外置章节能力。本次仅调整规范，直接身份迁移尚未实施；修订后的 CI 待核验。

## 2026-12-22 F02.01A.02 统一永久人物键

PR #45 最新 [CI #296](https://github.com/valuetodays/rpg-next/actions/runs/51029325531) SUCCESS，已合并 main `62ee86b2`。实施 F02.01A.02：成长、名册、装备、战斗、当前存档采用 char_a/char_b/char_d；char_c 保留给剧情角色 C，char_d 为既有原型伙伴陆衡。移除仅为历史成长键服务的映射；地图控制实体 player、临时演员槽及原剧情 flag 不改。美术外置 actorIdentity 关联本地演员槽与角色资源及姓名标签，当前存档 VERSION=2，不读取历史开发 v1。调整现有剧情、规则及资源的回归夹具，并增加身份及错误存档测试。CI 待核验；尚未实施领队切换，F02.01A.03 待综合核查。

[CI #298](https://github.com/valuetodays/rpg-next/actions/runs/51032557648) 构建与测试、同 JAR 内容更新和回退通过；原生启动器 E05 安装实验包拒绝旧 ID trial_ally。将实验伙伴、资源角色及独立驱动断言同步迁移至仅用于实验包的 char_z（不是正式剧情人物）。保留严格 ID 校验和既有剧情/入队 flag；重新运行 CI，未合并。


[PR #46](https://github.com/valuetodays/rpg-next/pull/46) 最新 [CI #299](https://github.com/valuetodays/rpg-next/actions/runs/51038099617) SUCCESS，已合并 main `247944e`。F02.01A.02 自动化门禁通过。

## 2026-12-22 F02.01A.03 人物身份综合回归

新增 CanonicalIdentityAcceptanceTest：真实第一章主线出口当前档、外置人物改名内容包的更新/回退、身份与装备限制、拒绝不匹配当前档及原子性、同格式档案字节一致；普通构建前置加载真实 E05 实验包规则增量及资源绑定，保留完整原生 E05 验收。仅测试、构建测试资源配置和文档，无正式剧情或生产代码变更。F02.01A.03 CI 待核验，成功后进入 F02.02 独立领队状态模型；桌面集中验收待办。


[PR #47](https://github.com/valuetodays/rpg-next/pull/47) 的 [CI #301](https://github.com/valuetodays/rpg-next/actions/runs/51039171746) SUCCESS，合并 main `47ac1ddc`；[CI #302](https://github.com/valuetodays/rpg-next/actions/runs/51040043802) SUCCESS。F02.01A 自动化验收完成，真实桌面集中验收仍待办。

## 2026-12-22 F02.02 独立地图领队状态模型

新增 [MapLeaderState](design/f02-02-map-leader-state.md) 与 GameSession 内部接口。有效指定按 scope 最近优先，精确解除、失效清除和回退默认人物不再依赖姓名，现有队伍排序和战斗/物品/银两完全不变。模型内部可测；没有开放任何实际操作或事件指令。暂不持久化非空作用域，内部测试激活后禁止保存以避免无声丢失；正常游戏当前存档格式保持不变，F02.07 后再开放持久化能力。JUnit 模型及真实原型剧情三人队伍集成测试；CI 待核验。F02.03 渲染、后续演员/事件/生命周期/存档及正式支线仍未实施。


[PR #48](https://github.com/valuetodays/rpg-next/pull/48) 的 [CI #303](https://github.com/valuetodays/rpg-next/actions/runs/51041153385) SUCCESS，合并 main `9376075`；[main CI #304](https://github.com/valuetodays/rpg-next/actions/runs/51041924211) 在本步骤开始时运行中。

## 2026-12-22 F02.03 地图领队渲染接入

新增 [MapLeaderAppearance](design/f02-03-map-leader-appearance.md)。StoryGame 探索地图仅替换 player 格的人物显示资源键与姓名，不改变地图实体、朝向、行走动画进度、姿势、相机、原 NPC、战斗状态或现有开场。默认领队仍使用 player 局部美术覆盖，其他领队使用永久人物 ID 的资源与当前成长定义姓名。验证四方向、三个行走/待机帧、真实资源覆盖及会话默认行为。不开放剧情指令或玩家自由切换；重复人物处理归 F02.05。CI 待核验。


[PR #49](https://github.com/valuetodays/rpg-next/pull/49) 的 [CI #305](https://github.com/valuetodays/rpg-next/actions/runs/51042160902) SUCCESS，合并 main `177069c`；[main CI #306](https://github.com/valuetodays/rpg-next/actions/runs/51042868736) SUCCESS。前一步 main CI #304 亦 SUCCESS。

## 2026-12-22 F02.04 外置剧情领队指令

新增 [SET_MAP_LEADER / RESTORE_MAP_LEADER](design/f02-04-map-leader-actions.md)，通过原事件串行 SESSION_WAIT 路径，校验永久 ID、scope、定义与在队状态、ALL 锁。短段显式成对、长段跨事件，尚不自动处理取消/中断后的清理；活跃 scope 暂不可存档。失败不消费 ONCE、不覆盖旧指定。新增真实 properties 载入及地图事件回归，更新指令参考手册。仅测试内容启用，正式剧情及美术未修改，CI 待核验。下一步 F02.05 剧情演员身份。

### F02.05 剧情演员身份

F02.04 已通过 CI #307、main #308 并合并。新增 [剧情演员身份与地图领队约束](design/f02-05-scene-actor-identity.md)：绑定进入核心占位、切换与生成重复身份失败、普通 NPC 安全对账，保持既有剧情及资源。完成第一章相关场景审查，正式剧情 scope 启用延至 F02.06/F02.07 生命周期及持久化保障后。PR #51 / CI #310、main #311 SUCCESS，已合并；下一步 F02.06。


### F02.06 领队生命周期

新增 [生命周期契约](design/f02-06-map-leader-lifecycle.md)：事件级领队编辑恢复、离队永久剪除恢复基线、临时演员清理顺序、普通传送/战斗保留、章节收尾清理，以及自动化回归。保持既有任务标记、资源、剧情和美术；暂不开放正式 scope 或带 scope 存档。PR #52 / CI #313、main #314 SUCCESS，已合并；下一步 F02.07。


### F02.07 领队状态存档

新增 [F02.07 存档契约](design/f02-07-map-leader-persistence.md)：VERSION=3，有序 scope 保存，先还原队伍和领队再验证地图占位；拒绝非法、离队、重复身份、已经结束的章节 scope 和不同版本文件，保留稳定边界、原子写入及完整性检测。新增真实事件、队伍、文件往返与恶意夹具回归。无历史开发档兼容迁移，不启用正式剧情。CI 待核验；下一步 F02.08。

F02.07 [PR #53](https://github.com/valuetodays/rpg-next/pull/53) / CI #316、main #317 SUCCESS，合并 main 9ea99d6。

### F02.08 外置领队测试内容

新增 [外置领队试验内容](design/f02-08-external-map-leader-fixture.md)：仅测试资源中的新人物 char_z、演员身份绑定及独立剧情事件，通过临时导出实际加载并执行地图交互、切换、取消、切图、战斗、存档和离队，验证任意合法配置身份而非特定伙伴。正式包、生产 Java、剧情和美术不变；CI 待核验。下一步 F02.09。

F02.08 [PR #54](https://github.com/valuetodays/rpg-next/pull/54) / CI #318、main #319 SUCCESS，合并 main 7c05ae9。

### F02.09 地图领队综合回归

新增 [F02.09 兼容与回归](design/f02-09-map-leader-regression.md)，第一章六段已入队双人演出配置 char_a 临时覆盖，退场后恢复先前 scope，章末统一清理及取消恢复。仅修改外置动作和自动化测试／文档；保留所有原台词、坐标、任务条件、数值与战斗。新增从真实交互进入持续 char_b 带队的整章测试，含纸鸢支线、切图、存档和章末取消再确认。CI 待核验；下一步 F03.01。

F02.09 [PR #55](https://github.com/valuetodays/rpg-next/pull/55) / CI #320、main #321 SUCCESS，合并 main fe62868。

### F03.01 药铺东南审查与 F03.01A 队伍条件

[布局与对白审查](design/f03-01-pharmacy-area-audit.md)：真实 M01/M03/M04 的 NPC、碰撞、触发区域及候选位置路径检查，保留既有救治与纸鸢支线。无正式内容改动。用户要求指定角色在队才可触发事件，新增 [通用成员条件](design/f03-01a-party-membership-condition.md) PARTY_HAS / PARTY_LACKS，以永久 ID 查询实际成员、加载校验和执行前复核，补单元及真实外置包测试。CI 待核验；下一步 F03.02。

F03.01/F03.01A [PR #56](https://github.com/valuetodays/rpg-next/pull/56) / [CI #322](https://github.com/valuetodays/rpg-next/actions/runs/51078900519)、[main #323](https://github.com/valuetodays/rpg-next/actions/runs/51079989905) SUCCESS，合并 main 0af9480。候选包发布专用步骤按触发条件跳过；不等于最终玩家验收。

### F03.02 《一包药》人物关系与知情边界

[设计](design/f03-02-medicine-character-relationships.md)确定另一户妇人与在家孩子、伙计与原掌柜、修网村民的关系及各自掌握的信息。药铺认可当地同种药材、验收配药，妇人付原价，主角不实际扣银；不重复 S02 看诊。触发及后续共同演出检查 char_a/char_b 实际成员。仅文档；地图、正式事件、Java、存档及素材均未改，CI 待核验。下一步 F03.03 正式剧本和分镜。

F03.02 [PR #57](https://github.com/valuetodays/rpg-next/pull/57) / [CI #324](https://github.com/valuetodays/rpg-next/actions/runs/51081612956)、[main #325](https://github.com/valuetodays/rpg-next/actions/runs/51082414859) SUCCESS，合并 main 5fab3f0。

### F03.03 《一包药》正式剧本、站位与事件契约

[正式实施剧本](design/f03-03-medicine-script.md) 定稿六场对白与转向、虚构白沿草、柜台独立互动及妇人室内外位置状态、任务事实/持有物与领队长短 scope。实际三张地图 blob 与 F03.01 一致，按真实地图再次 BFS 检查合法交互来向和站位。仅文档；运行时与玩家实机未验证。F03.04～06 测试外置内容逐段验证，F03.07 完整再接入正式内容，避免半途死路。CI 待核验，下一步 F03.04。

F03.03 [PR #58](https://github.com/valuetodays/rpg-next/pull/58) / [CI #326](https://github.com/valuetodays/rpg-next/actions/runs/51088089840)、[main #327](https://github.com/valuetodays/rpg-next/actions/runs/51089016349) SUCCESS，合并 main 325c749。

### F03.04 《一包药》争价、查药方与确认药材

[实现及测试边界](design/f03-04-medicine-start.md)：仅测试的 q02 三份外置数据增量（M01/03 地图对象、事件与临时任务日志、现有占位图）和 MedicineQuestContentTest，A/B 使用真实输入、角色条件、领队短作用域、实际走位和原子位置标记，验证两入口、未入队、离队重入、存档、原药铺旁证/商店、资源不变。正式内容、生产 Java、存档格式及美术未改；部分日志仅测试边界，F03.07 完整链才接入。CI 待核验；下一步 F03.05。

F03.04 [PR #59](https://github.com/valuetodays/rpg-next/pull/59) / [CI #329](https://github.com/valuetodays/rpg-next/actions/runs/51091001576) SUCCESS，合并 main 50fe406；[main #330](https://github.com/valuetodays/rpg-next/actions/runs/51091655839) SUCCESS。

### F03.05 《一包药》线索及采集

[实现与验证](design/f03-05-medicine-collection.md)：仅测试外置内容扩展 C/D、真实队伍条件、长 guide scope、原 NPC 对白、白沿草故事物品、临时任务日志；真实输入回归含切图和存档、离队重入、一次采集及资源不变。CI 待核验；下一步 F03.06。

F03.05 [PR #60](https://github.com/valuetodays/rpg-next/pull/60) / [CI #333](https://github.com/valuetodays/rpg-next/actions/runs/51093708141) SUCCESS，合并 main 4182d4d；[main #334](https://github.com/valuetodays/rpg-next/actions/runs/51100668146) 待核验。

### F03.06 《一包药》交药及解除领队

[实现与验证](design/f03-06-medicine-delivery.md)：测试外置内容 E，交药事实/持有物/妇人位置原子提交，银子对白与转向，精确清理短长 scope，离队阻断与重入、取消和失败回滚测试；无玩家钱包或普通背包改动。CI 待核验；F03.07 全链齐备后才启用。

F03.06 [PR #61](https://github.com/valuetodays/rpg-next/pull/61) / [CI #335](https://github.com/valuetodays/rpg-next/actions/runs/51101523468)、[main #336](https://github.com/valuetodays/rpg-next/actions/runs/51102447532) SUCCESS，合并 main d14c866。

### F03.07 《一包药》完整正式接入

[实现与验证](design/f03-07-medicine-integration.md)：正式物品表无食物，按既定剧本备选自然道谢，无物质奖励；F 一次性道谢、交付后的回访、任务才完成。将 A–F 已规划内容和试验地图对象、占位图配置统一接入正式包，删除重复的测试数据，测试读取真实包；不改生产 Java、存档和正式美术。CI 待核验；下一步 F03.08。

F03.07 [PR #62](https://github.com/valuetodays/rpg-next/pull/62) / [CI #339](https://github.com/valuetodays/rpg-next/actions/runs/51105700600)、[main #340](https://github.com/valuetodays/rpg-next/actions/runs/51106610411) SUCCESS，合并 main 5f1bc96。内容 revision chapter-01-classified-v2；#337/#338 的美术 fallback 配置顺序问题在 #339 复验通过。

### F03.08 《一包药》整章综合回归

[矩阵及验证](design/f03-08-medicine-regression.md)：正式包真实输入主线和两支线独立、双顺序、交错、两个实际战斗、故事物品共存、领队 scope、五个阶段暂缓结章及当前版本存读档；沿用原主线断言及八项 Q02 专项测试。仅测试与正式文档，CI 待核验；下一步 F04.01。

F03.08 [PR #63](https://github.com/valuetodays/rpg-next/pull/63) / CI #341、[main #342](https://github.com/valuetodays/rpg-next/actions/runs/51213410750) SUCCESS，合并 main 609fcc6；343 项测试通过（PR CI）。

### 2026-12-23 F04.01 《迟到的家书》人物档案

[人物档案与知情边界](design/f04-01-family-letter-characters.md)：依真实 M01/M02 演员和对话复用修理旧物老人、卸货商贩、搬运者、客栈老板；与 Q01 周师傅和 Q02 家庭区分。确定儿子姓周及左眉疤痕、离家及委托撤回、商贩选择、老人阅读及各自知情来源；第一章不生成儿子。保留第二章实际工作／合理报酬解决返乡银两障碍的约束，不实施第二章。仅文档，未动 Java、正式数据、美术和存档；CI 待核验，下一步 F04.02 正式剧本、可达站位与事件契约。

F04.01 [PR #64](https://github.com/valuetodays/rpg-next/pull/64) / [CI #343](https://github.com/valuetodays/rpg-next/actions/runs/51214729456)、[main #344](https://github.com/valuetodays/rpg-next/actions/runs/51215578178) SUCCESS，合并 main 6d3b9ef。

### F04.02 《迟到的家书》正式剧本、分镜、站位与事件契约

[正式实施剧本](design/f04-02-family-letter-script.md)：保留老人原锚点，从已有西侧支路望向进村道路；搬运者、客栈老板线索可选，直接找商贩也成立；分别问询与交涉，家书交付及最后银子对白作为同一完整事件。真实 M01/M02 TMJ 静态四邻接 BFS 审查全部相邻来向、临时演员锚点、老人退场与中断重试回锚；待运行时验证。独立 Q03 事实、家书持有物、实际双人队伍条件、短长 scope 和原 NPC 日常分派。仅文档，生产 Java、地图、事件、资源、存档格式不变。CI 待核验；下一步 F04.03 村口问询与线索（测试外置内容）。

F04.02 [PR #65](https://github.com/valuetodays/rpg-next/pull/65) / [CI #345](https://github.com/valuetodays/rpg-next/actions/runs/51216686570)、[main #346](https://github.com/valuetodays/rpg-next/actions/runs/51225120251) SUCCESS，合并 main 7688b12。

### F04.03 《迟到的家书》问询与线索

[实施与验证](design/f04-03-family-letter-inquiry.md)：测试外置 A/B1/B2/C 四事件，现有 NPC 与真实 M01/M02 地图，双人在队、短领队 scope、终止原子 Flag；可选线索无序及完全跳过、商人只说明家书仍在自己手里。五项 JUnit 测试包含真实交互、既有领队、存读档、离队重入、错误提交及正式包隔离。仅测试数据/代码及文档，CI 待核验；下一步 F04.04。

F04.03 [PR #66](https://github.com/valuetodays/rpg-next/pull/66) / [CI #347](https://github.com/valuetodays/rpg-next/actions/runs/51225955802)、[main #348](https://github.com/valuetodays/rpg-next/actions/runs/51231369691) SUCCESS，合并 main b721993b。

### F04.04 《迟到的家书》分歧、交涉与取得家书

[实施及验证](design/f04-04-family-letter-accept.md)：测试外置 D，双人在队、沈舟短长领队 scope、14 句正式对白和转向停顿、末尾取得独立家书事实；新增实际三来向交互、切图存读档、离队重入、取消/拒绝提交测试。仅测试及正式文档，生产 Java、正式地图与资源不变，CI 待核验；下一步 F04.05。

F04.04 CI #349 包加载失败：JUnit 报告明确 `Unknown story flags: [q03_delivered]`，暂移除未实现阶段的 released 引用，F04.05 随交付事实补齐；不改变生产校验。复验待确认。

CI #350 仍加载失败，实际 XML 确认 released 属性键必填。改为显式空值而非删除属性；F04.05 填实际交付 flag。复验待确认。

F04.04 [PR #67](https://github.com/valuetodays/rpg-next/pull/67) / [CI #351](https://github.com/valuetodays/rpg-next/actions/runs/51233361734)、[main #352](https://github.com/valuetodays/rpg-next/actions/runs/51234080424) SUCCESS，合并 main cbacd57d。

### F04.05 《迟到的家书》交信与老人反应

[实施与验证](design/f04-05-family-letter-delivery.md)：测试外置 E 前半段，五句正式对白、三次停顿、同屏站位及归位，精确解除长短 scope，原子提交交付及完成事实、释放家书。新增四来向、真实成员资格、无长 scope、切图存读档和拒绝/取消测试；正式内容未启用，CI 待核验。F04.06 同一事件终止前追加老人离开及沈柳对白。

F04.05 [PR #68](https://github.com/valuetodays/rpg-next/pull/68) / [CI #353](https://github.com/valuetodays/rpg-next/actions/runs/51235338349)、[main #354](https://github.com/valuetodays/rpg-next/actions/runs/51236085350) SUCCESS，合并 main 0c851e56。

### F04.06 《迟到的家书》离开、转向、停顿与银子对白

[实施与验证](design/f04-06-family-letter-tail.md)：同一测试外置 E 中原 14 动作后插入 17 动作、六句对白与四次停顿，三格离去，末尾统一提交；扩展完整四来向、朝向/逻辑帧、非原锚点重试与切图存档、受阻失败测试。生产 Java、正式地图与资产不变；PR #69、CI #355、main #356 SUCCESS，已合并 main b002b322。

### F04.07 《迟到的家书》回访与正式接入

[实施与验证](design/f04-07-family-letter-integration.md)：完整 A–F 移入正式第一章资源，删除重复测试剧情，保留测试专用队伍控制；老人完成回访、商人待交提示、双人实际在队才可一次告知，独立保存知情事实；通用 WAIT 契约明确 0.3 秒。正式包 revision v3；CI 待核验。下一步 F04.08。

F04.07 [PR #70](https://github.com/valuetodays/rpg-next/pull/70) / [CI #358](https://github.com/valuetodays/rpg-next/actions/runs/51249037738)、[main #359](https://github.com/valuetodays/rpg-next/actions/runs/51249933743) SUCCESS，合并 main 6fe404cc。CI #357 唯一失败为回访测试未先消耗原一次性日常，复测修正测试，不改变原分派。

### F04.08 《迟到的家书》整章综合回归

[实施与验证](design/f04-08-family-letter-regression.md)：正式包无支线、Q03 独立、三条完成顺序交换、Q02/Q03 长 scope 双顺序叠加、三个持有物经过实际纸鸢与仓房战斗、不同顺序解除非顶层 scope、四个暂缓阶段继续结章、回访及磁盘存读档。只改测试和文档，CI 待核验；下一步 F05。

F04.08 [PR #71](https://github.com/valuetodays/rpg-next/pull/71) / [CI #360](https://github.com/valuetodays/rpg-next/actions/runs/51250827053)、[main #361](https://github.com/valuetodays/rpg-next/actions/runs/51252682235) SUCCESS，合并 main 3eb44767；PR JUnit 360 项全部通过。

### F05 三支线、领队及当前版本存档综合回归

[实施与验收边界](design/f05-integrated-regression.md)：补齐剩余四种三支线完成顺序及四种 Q03 配对顺序；实际安装正式包，三条持有物跨战斗、双 scope、取消章末并结章，完成档续接隔离探针、留存状态、回访交付和再次保存。基线 main CI #361 E05 六阶段 PASS、错误包拒绝、62 个 EXE/app 与 96 个生产 Java 文件哈希清单前后一致；Unicode self-check PASS，桌面窗口 WGL BLOCKED_ENVIRONMENT。仅测试及正式文档，F05 CI 待核验。美术、第二章、RC2 与成品冻结均不在本阶段。

### 2026-12-23 F02–F05 工程结项

F05 [PR #72](https://github.com/valuetodays/rpg-next/pull/72) / [CI #362](https://github.com/valuetodays/rpg-next/actions/runs/51253531777)、[main #363](https://github.com/valuetodays/rpg-next/actions/runs/51254198516) SUCCESS，main f960d3a2。两次 JUnit 362 项（core 186、gdx 176）均通过，无失败/错误/跳过；16 种支线完成顺序、当前版完成档与隔离续接/回访通过。两次 E05 六阶段通过，62 项 EXE/app 与 96 项生产 Java 哈希清单前后相同；非法包拒绝及 Unicode self-check PASS，两条真实窗口路径 WGL BLOCKED_ENVIRONMENT。详见 [F05 最终证据](design/f05-integrated-regression.md)。本轮 F02–F05 工程收尾，不宣称第一章成品冻结。下一项先审查 D26 人物美术规格草案与当前正式内容/身份映射，用户确认画风及样板范围前不生成正式美术。正式武学/剧情特效及实机验收仍待完成；第二章与 RC2 保持暂停。

### F06.01 临溪客栈厨房与通用 NPC 日常行为（实机反馈）

用户确认厨房真实可进入，并考虑伙计进出、柜台/餐桌服务动线与后续剧情复用；新增通用 NPC 日常行为，剧情优先、对话暂停、完成后恢复。F05 结项 PR #73 / CI #364 SUCCESS 已合并 `4dfcca0b7e33403b6faafe1a16d9a9c9065377c0`，main #365 待最终核验。[F06 设计与分阶段计划](design/f06-inn-kitchen-npc-routines.md)；F06.01 隔离外置 M02/M07 样板与真实加载/切图/当前版磁盘存档测试已提交，CI 待确认。正式 v3 内容与引擎不变；下一步 F06.02。D26、第二章、RC2 暂缓。

### 2026-12-23 第一章实机反馈统一实施 F06–F09

F06.01 [PR #74](https://github.com/valuetodays/rpg-next/pull/74) / [CI #366](https://github.com/valuetodays/rpg-next/actions/runs/51260553050) SUCCESS，合并 main `eeaa6484b00b690ac01b39d695a9a97641b5c600`；此前 main #365 SUCCESS，本次合并 CI #367 in_progress，待核验。厨房仅隔离样板，正式 v3 未变。用户实机提出 #75 同行入场、#76 药铺支线阻断、#77 商店标识/商品、#78 独居小屋及等待/返回分镜、#79 银两扣款反馈。正式 [统一实施计划](design/f06-f09-playtest-implementation-plan.md)，优先 F07.01 复现并修复 #76，随后 F07.02–04、F06.02–06、F08、F09。D26、第二章、RC2 暂缓，不宣布成品冻结。本次仅计划与交接，不修复反馈。

### F07.01 药铺左柜台真实交互阻断

交接 [PR #80](https://github.com/valuetodays/rpg-next/pull/80) 已合并 main 32b6167；CI #367/#368/#369 SUCCESS。[F07.01 PR #81](https://github.com/valuetodays/rpg-next/pull/81) RED [CI #370](https://github.com/valuetodays/rpg-next/actions/runs/51273699213) 三新增回归按 E 失败，真实玩家格、面向、候选及资格见 [F07.01 实证与修复](design/f07-01-pharmacy-counter-regression.md)。新增左柜台外置交互区域，原站位、守卫、实际成员条件、商品、生产 Java 与存档结构不变；正式包 v4。补确认/交付真实输入与存档、主线先后、商店和日常对白回归，修复 CI 待核验，实机待集中验收。下一步 F07.02A（须先确认本 PR 与 main CI）。

CI #371 第一轮修复未通过：三个新用例已命中 Q02，但区域重叠触发通用队列追加主线，影响既有三项整章交错；两个新测试误要求直接到达静态柜台后的原掌柜。按实际 XML 修复三段交互区域不重叠（主线中段 x13–15，支线左侧 x11–12，商店 x16），日常回访以可达妇人为证据，不改全局调度，复验待确认。


F07.01 [PR #81](https://github.com/valuetodays/rpg-next/pull/81) / [CI #372](https://github.com/valuetodays/rpg-next/actions/runs/51275226509) / [main #373](https://github.com/valuetodays/rpg-next/actions/runs/51276061983) SUCCESS，main 6deeb532。两次均 367 项 JUnit（core 186，gdx 181）通过、0 failure/error/skipped，三条新增回归均通过；E05 六阶段、拒绝非法包、固定引擎、native rollback PASS；Unicode PASS，真实窗口 WGL BLOCKED_ENVIRONMENT。#76 保持开放待集中实机。

### F07.02A 通用商店交互标记

[设计与验证](design/f07-02a-shop-interaction-markers.md)：从 SHOP 事件、真实资格和目标格派生通用标记，合法面向时显示 E 交易；演员分派和区域歧义安全抑制，事件/非探索时隐藏；纯投影、不修改调度，不更改商品及正式 v4 内容。core 与正式 M03 真实输入/对白/交易/保存回归新增测试。CI 待核验；F07.02B 商品配置另行处理，实机统一验收。

F07.02A [PR #82](https://github.com/valuetodays/rpg-next/pull/82) / [CI #375](https://github.com/valuetodays/rpg-next/actions/runs/51279833716) / [main #376](https://github.com/valuetodays/rpg-next/actions/runs/51280539014) SUCCESS，main d3aadd59；373 JUnit（core 191、gdx 182）0 failure/error/skipped，E05、native rollback 与 Unicode self-check PASS，桌面 WGL BLOCKED_ENVIRONMENT。#374 的唯一失败为新增单测漏模拟方向键释放，已修正。#77 待商品配置及实机。

### F07.02B 青溪装备铺与药铺商品分离

2026-12-23 用户明确决定新增装备店，暂不关联剧情。青溪村主街南侧新增临时装备摊位（独立柜台、普通商贩及通用 SHOP 标记），药铺仅药品，四种装备移到青溪装备铺，买卖价格与起始背包、奖励不变。正式内容 v5；无生产 Java 改动，无新正式美术；[设计与验证](design/f07-02b-equipment-shop.md)。新测试覆盖真实进店、分类拒绝、买卖、装备、当前版磁盘存档、NPC 普通对白及旗标/任务不变；全章回归待 CI。下一步 F07.03（需先确认本 PR/main CI），用户集中实机验收。

F07.02B [PR #83](https://github.com/valuetodays/rpg-next/pull/83) / [CI #378](https://github.com/valuetodays/rpg-next/actions/runs/51283130064) / [main #379](https://github.com/valuetodays/rpg-next/actions/runs/51283975358) SUCCESS，main 66992702；两次均 375 项（core 191、gdx 184）PASS，E05/native rollback/Unicode self-check PASS，WGL BLOCKED_ENVIRONMENT。#377 唯一失败为旧美术格式裁切后漏掌柜定义，移回角色声明区修复；新装备店两测试通过。#77 工程完成、待实机。

### F07.03 通用资源收支反馈

Issue #79：[设计与测试](design/f07-03-resource-feedback.md)。成功提交后发出一次性、带真实方向/金额的瞬态 receipt；模型层无 UI，表现层共用物品/银两 1.8 秒非阻塞提示条，交易成功展示金额，失败仍用原错误提示。保留原守卫、余额、ONCE 与任务标志语义；读档/新游戏无历史 receipt。正式 v5 资源不变，无正式美术/第二章/RC2。真实 Q01 5 两奖励、2 两修补料钱、取消/余额不足/回访/磁盘存档与通用外置测试（守卫、队伍满员、溢出、装备交易、物品）扩充。CI 待核验；下一步 F07.04，待本 PR/main CI。


## F07.04A 通用同行者入场（2026-12-23）

F07.03 PR #84 / CI #381 / main #382 SUCCESS，main 7a088737，379 tests PASS。F07.04A 新增 ENTER_COMPANION 通用原语及测试，待 CI；正式剧情资源仍不变，F07.04B 再接入及审查同类场景。详见 [设计](design/f07-04-companion-entrance.md)。


## F07.04B 正式同行者入场（2026-12-23）

F07.04A PR #85 / #384 / main #385 SUCCESS，main 5136820f，383 JUnit tests PASS。B 接入 16 场实际同行者，独立 NPC 出场保留，Q03 商人两场为避免唯一相邻格死角调整 player 站位与朝向，章末保留确认后离场镜头。正式内容 v6，无生产 Java 或存档结构改变。新增四方向输入路径及资源分流验证；CI 待验证。详见 [F07.04 设计](design/f07-04-companion-entrance.md)，下一阶段 F06.02。


## F06.02 · 通用 NPC 同图日常行为（2026-12-23）

F07.04B PR #86，[PR CI #387](https://github.com/valuetodays/rpg-next/actions/runs/51296858746)、[main CI #388](https://github.com/valuetodays/rpg-next/actions/runs/51297808254) SUCCESS；main `86af4a19fe3273e651d8318c04c0efea6783dd3e`，385 JUnit tests（196 core + 189 gdx）。正式包 v6、16 同行入场，实机待集中验收。

[F06.02 实施契约](design/f06-02-npc-routines.md)：可选 actor routine 定义及严格装载；绝对格目标、面对、有限等待循环，复用共享格移/逻辑时间，不触发剧情。测试循环、确定性、占用重试、默认静态、当前快照和外置解析。正式地图/剧情/素材 v6 不变；本阶段 PR CI 待核验。F06.03 再完善剧情接管和对话，F06.04 完善跨图与持久化日常游标。


## F06.03 · NPC 日常优先级与避让（2026-12-23）

F06.02 PR #87，PR [CI #389](https://github.com/valuetodays/rpg-next/actions/runs/51303622462) / [main #390](https://github.com/valuetodays/rpg-next/actions/runs/51304511371) SUCCESS；main `b1119c409d1dbb62f0cec5071b90fd89ab9cb8cd`，391 tests（201 core + 190 gdx），E05/原生更新回退/Unicode 自检 PASS，实际桌面 WGL 环境阻塞。正式 v6 未改。

[F06.03 契约](design/f06-03-npc-routine-priority.md)：事件接管前完成已接受日常格移，全局保守暂停日常时钟/动作，移动中到达面对格可交互、离开则原事实失效；完结/失败/取消后绝对目标续行。显式 map routineAvoid、其他演员锚点、转场及其他演员场景目的保护，路径规划避开实时预留；无配置生产行为保持不变。新增测试待 CI 验证；通过后 F06.04 独立跨图/持久化，不开启正式厨房。


## F06.04A · NPC 世界身份、持久化与安全重建（2026-12-23）

F06.03 PR #88、[CI #391](https://github.com/valuetodays/rpg-next/actions/runs/51312401755)/[main #392](https://github.com/valuetodays/rpg-next/actions/runs/51313121244) SUCCESS，main `1afb4b96c8f92c7a8b2d98233e8aa807f5bbdd51`，401 tests（210 core +191 gdx），E05/原生更新回退/Unicode 自检 PASS，桌面 WGL 环境阻塞。

[F06.04A 契约](design/f06-04a-world-npc-state.md) 实现外置 HOME/VISIT 绑定、唯一永久 ID 世界账本、当前位置/朝向/日常游标、离屏冻结、被占格安全延后出现、当前 v4 存档和校验。未启用正式角色；本次 CI 待核验。F06.04B 才实现 NPC 自主和剧情跨图命令；不宣称 F06.04 整体完成。


## F06.04B · NPC 独立跨地图行动（2026-12-23）

F06.04A PR #89 / CI #393 / main CI #394 SUCCESS，main `f644313671bcd86f0fc333f29aa25043ac8f9d1e`，两次 406 JUnit（215 core、191 gdx）0 failure/error/skipped；E05/native rollback/Unicode 自检 PASS，实际桌面 WGL BLOCKED_ENVIRONMENT。

[F06.04B 契约](design/f06-04b-npc-crossing.md)：日常 CROSS 自动格移到源门口，目标被占按 0.25 秒重试；剧情 NPC_CROSS 用永久 ID、精确源/目的格，锁内安全提交，支持剧情离开、远端同格返回及后续走位；失败不丢人物，取消不撤销已经提交的移动。离屏冻结、V4 不变。仅通用引擎和隔离测试，正式 v6 不变；本次 CI 待核验，通过后 F06.05 正式厨房接入。

CI #395 两条读档后方向输入回归因缺少方向键释放采样而失败，修正测试等待复验。正式厨房前增加 F06.04C 受限离屏返程，解决玩家停留大厅时 NPC 自主返回；保持默认冻结，并另行验证。


## F06.04C · 有限离屏返程（2026-12-23）

F06.04B [PR #90](https://github.com/valuetodays/rpg-next/pull/90) / [CI #396](https://github.com/valuetodays/rpg-next/actions/runs/51329136346) / [main #397](https://github.com/valuetodays/rpg-next/actions/runs/51329915857) SUCCESS，main `36946ea384fecea5fd0023fd123b0261cd4039a3`；两次 414 JUnit（223 core、191 gdx）0 failure/error/skipped，E05/native rollback/Unicode 自检 PASS，桌面 WGL BLOCKED_ENVIRONMENT。

[契约](design/f06-04c-offscreen-return.md)：明确 WAIT;CROSS_RETURN 仅推进目标为当前地图、远端源格精确匹配的配置人物；同一逻辑时间轴、场景/菜单暂停、源图接管、其他地图冻结、目标格和预留阻塞重试、V4 游标续接。隔离测试与正式文档待 CI；正式 v6 内容不变，通过后 F06.05 正式厨房。


## F06.05A · 正式厨房及伙计（2026-12-23）

F06.04C PR #91 / CI #398 / main CI #399 SUCCESS；main `68b3f35cb5ad2409895dae8e47a54b1ec882e02c`，420 JUnit（229 core、191 gdx）。正式包升 v7，M07 厨房与 M02 双向门启用；新增唯一世界 NPC char_f，复用 MOVE/WAIT/CROSS/CROSS_RETURN，两个地图槽共享身份。测试及 CI 待核验。F06.05B 才接入老板第 41 句后的实际厨房动作；不改原台词、支线或生产 Java。集中实机验收待完成。

[F06.05A 本地验证](design/f06-05a-inn-kitchen.md)： PR #92 首次本地测试失败（421 项，417 PASS、4 failure；新增厨房/伙计三项 PASS），已修正测试夹具及旧地图断言，待新 SHA 全套复验。CI #400 因额度无法启动；保留 hosted CI 与合并门禁，尚未合并。

## F06.05B · 老板烧水行动及返场（2026-12-23）

F06.05A PR #92 已合并 main `343834530b6530171cd3f347ba4352fb379f8970`。用户明确确认 GitHub Actions 额度恢复前暂以精确 PR HEAD 的本地全套自动化 PASS 为合并依据；保留 hosted workflow，不修改现有分支保护、不冒充 CI SUCCESS，合并后仍核对 main CI；恢复 hosted 额度后恢复原正常门禁。Windows 11 实际验证 `69d15cf1a907fdb03eb8e8cfe34194ed06c7311f`、ZIP SHA256 `3e6af9b592f044a585741b055ba9dfa6fcaa6e4f8b384dde2cee02f76d12424a`，2026-12-23 23:13:02–23:14:52 +08:00（110.177s）；421 JUnit（229+192）全 PASS、0 failure/error/skipped，五阶段均 exit 0，内容回退、native E05、实际桌面空格/Unicode 均 PASS。PR CI #404 与 main CI #405 均 failure、未运行任何 job steps，不能视为 hosted PASS。用户认可 %TEMP%\\rpg-next 报告目录。

[F06.05B 设计及测试](design/f06-05b-innkeeper-kitchen-scene.md)：正式 v8 外置场景，同一 char_e 在夜间原台词后实际走向厨房，原对话继续，结尾前回柜台；不变更生产 Java、原剧情及支线。实现与测试待本地全套验证；下一步 F06.06。

F06.05B PR #93 首轮测试 422 项，368 PASS、54 failures，均是同一离屏人物观察器直接查询不存在占用；已修正测试，未修改正式内容，待全套复验。详见 F06.05B 设计文档。

F06.05B 第二轮 422 项，421 PASS、1 failure；原 54 项已通过，唯一朝向断言修正为夜间返场 DOWN 与次晨原对白 gaze 后 LEFT 两个状态，待全套复验。

## F06.06 · 综合回归（2026-12-23）

F06.05B [PR #93](https://github.com/valuetodays/rpg-next/pull/93) 已合并，main `ce600dec87d074d47d4bc2f4c0a57b17402a1812`。精确 PR HEAD `ddb51bc0b3194e9aaaea1324affead34cd0545c7` Windows 11 本地全套 PASS（用户确认临时门禁）：ZIP `rpg-next-ddb51bc0b319-20261223T154728275Z.zip` SHA256 `87635ac3ca4df8c0b04a30e5ecc46ee7530e53c72f44225e99636a575abf43fb`，2026-12-23 23:47:28–23:50:06 +08:00，158.501s；422 JUnit（229 core、193 gdx）全 PASS、0 failure/error/skipped；五阶段 exit 0，native E05、内容更新回退及实际桌面空格/Unicode PASS（8 PNG）。前两轮测试观察器及朝向误断言均修正。Hosted #408 与 main #409 failure、无 job steps，不视为 hosted SUCCESS。

[回归方案及新增测试](design/f06-06-kitchen-integrated-regression.md)：夜间主线前重复进出厨房、两种领队 scope 叠加顺序持三支线物品的厨房存读档与完整通关、阻塞伙计返场存读档及释放。正式 v8 与生产 Java 不改；待全套复验，下一阶段 F08.01。

2026-12-24：PR #94 首轮本地回归 424 项、423 PASS、1 failure（伙计尚未到 M07、真正返场阻塞尚未验证），未执行后四阶段，未合并。详见 [F06.06 阻塞交接](design/f06-06-kitchen-integrated-regression.md)。根因待查；用户要求暂停新功能，先记录问题，F08.01 未开始。

2026-12-24：F06.06 [去程阻塞定位](design/f06-06-kitchen-integrated-regression.md) 已确认原起点占住必经格。保留该场景，新增去程阻塞与主动让路验证，再执行原返场阻塞和磁盘恢复断言。待 PR #94 新 HEAD 的 Windows 五阶段报告，未合并，F08 暂停。

2026-12-24：PR #94 第二轮 3bbc9bf9 仍为 423/424，去程已通过，右移长按导致玩家误入厨房。已拆分厅内单击和跨图长按，保留原断言并检查地图不变。[第二轮证据和修复](design/f06-06-kitchen-integrated-regression.md)。待新 HEAD 全套本地验证，未合并，F08 暂停。

2026-12-24 第三轮通过并合并，详见文首及 [F06.06 最终验证记录](design/f06-06-kitchen-integrated-regression.md)。

## CI-04A 托管观察接入（2026-12-24）

PR #98 已合并到 main `daa74ceaaea7f0439acc423c4e40ce3ce189ed1f`，托管 [CI #423](https://github.com/valuetodays/rpg-next/actions/runs/51481398173) 三个 job SUCCESS。26 项策略测试实际执行通过；mode=FULL、execution_mode=FULL、head d633c992，merge preview e1a7b810，与 build checkout 完全相符，全部五阶段 outcome=success，scope audit errors=[]。文档两个树差异无新增断链，历史 docs/design/README.md 中 research/README.md 相对链接错误在本次纯文档 PR 修复。托管图形受限 (BLOCKED_ENVIRONMENT)，不视为真实桌面通过。main CI 仍需复核。CI-04A 继续全套验证；以本 PR 测试 DOCS 建议但 FULL 执行；可选 Windows 本地 ScopeBase 仍未实测，CI-04B 未启用。F08 暂停。


### 2026-12-24 · CI-04B implementation

Main #430 SUCCESS verified; user approved activation. Implement trusted baseline scope selection, independent Windows-full job, preserved build/audit check names, delivery package verification and outcome audit. Local Linux policy 35 PASS; hosted FULL and independent DOCS execution pending. Local Windows full procedure remains unchanged. No gameplay change, formal art, Chapter 02 or RC2. See [CI design](design/ci-01-02-path-based-verification.md) §8.


CI-04B PR #102 merged at `5446bc612f689b54b08b36aecfa6349c522cbc93`; hosted [#431](https://github.com/valuetodays/rpg-next/actions/runs/51486479079) FULL SUCCESS, 35 policy tests, 8 PowerShell AST checks, five Windows outcomes and engineering archive checks for ASCII/spaces/Unicode all success, audit errors=[]; desktop BLOCKED_ENVIRONMENT. Main #432 and independent DOCS-only hosted execution pending. See [CI scope design](design/ci-01-02-path-based-verification.md).


CI-04B hosted acceptance complete: PR #102 / #431 and main #432 FULL both SUCCESS incl. candidate package verification; PR #103 / #433 and main #434 DOCS both SUCCESS, Windows job skipped with no steps or artifacts, audit errors=[] and build success. Main `6f6e3dce658f51ca4676bee065bbcc42756e3096`. Local full Windows entry unchanged, hosted actual desktop remains BLOCKED_ENVIRONMENT. See [CI scope design](design/ci-01-02-path-based-verification.md) §8. Ruleset configuration is a separate user decision, not changed by this milestone. F08/art/Chapter 02/RC2 paused.


## CI governance · main Ruleset activation (2026-12-24)

User imported [Protect main #30390551](https://github.com/valuetodays/rpg-next/rules/30390551) at 11:25:28 +08:00. GitHub API confirmed active, exact main target, deletion/force-push denied, PR-only, required status check build from GitHub Actions (app 15368), zero approvals, no bypass; main protected=true. [Latest baseline #436](https://github.com/valuetodays/rpg-next/actions/runs/51488017514) actual build success, windows-full skipped, plan/audit success; the check app matches Ruleset. This is a read-only configuration and check identity verification, not a negative push/delete test. Strict up-to-date checks remain disabled as imported; verify exact current base/head/preview before every merge. Local-only temporary merge policy is superseded while this Ruleset is active; hosted build is required. See [CI design](design/ci-01-02-path-based-verification.md) §9. This documentation-only PR will itself use the new gate; no gameplay/further feature work, formal art, Chapter 02 or RC2.
