# F16 · 第一章产品化准备度复查与关键恢复路径

2026-12-28。F16.00 是基于实际仓库与既有验收证据的准备度评估，不等同于 0.0.1 发布计划、成品冻结或用户验收。当前 main 22b6bf6f4c7d9a6fbcc575d10b511c5ae730314a，[Main #785](https://github.com/valuetodays/rpg-next/actions/runs/52239905642) DOCS SUCCESS；最终工程基线 78cb0184ffd3e634efb761005c86303a12b63a94，[Main #783](https://github.com/valuetodays/rpg-next/actions/runs/52235242700) FULL 156 XML、740/740（Core 302、GDX 438），零失败、错误、跳过。[F15 §7.15](f15-battle-simulation-and-balance.md) 已归档，PR #280 / PR #784 与 Main #785 为纯文档门禁，不替代 FULL。

## 1. 以已有能力为起点

| 领域 | 已有工程能力与证据 | 产品化缺口 |
| --- | --- | --- |
| 地图、队伍、主支线与成长 | [OBJ-01](obj-01-content-only-chapters.md)、[第一章制作路线](chapter-01-production-roadmap.md)：E01–E05、F02–F05，外置地图/NPC/事件/成长、跨章隔离探针、同引擎内容更新及回退。F06–F10 已多批次处理地图、任务、战斗、交互与剧情演出 | 工程可运行不是最终第一章完成；不预先扩展第二章 |
| 试玩入口与内容工具 | [F11](f11-playtest-and-content-quality.md)、[F12](f12-story-authoring.md)、[F13](f13-story-verification.md)、[F14](f14-story-conditions-and-variables.md) 已具备实际路线检查点、V 面板、地图调试、事件索引/依赖/审查、浏览器、重放、版本差异、条件与整数变量、条件化选项 | 不另造编辑器、图谱、检查点或报告框架；新增正式内容时按实际问题使用既有工具 |
| 正式内容覆盖 | v22，综合试玩 chapter-01-integrated-01；八条路线、八个片段，112/131 完成事件。隔离清理候选 112/128；13 条静态提示含 10 个已观测循环节点、3 个在场冲突；5 项地图入口风险可重叠，不能相加为缺陷数 | 19 个未观测并非全是缺陷；F12.07 已逐项归因，F13 已用真实检查点检查可达性。F12.08 候选仍不迁移；历史 D 演出绑定存在一处失效风险，等实质内容迭代及产品授权 |
| 战斗、资源与数值 | [F15](f15-battle-simulation-and-balance.md)：真实引擎、合法策略、报告、8 路线 / 12 来源；两候选单因素隔离实验 960 样本/640 配对；实际正式参战与结算有原回归 | 固定种子和策略不代表玩家胜率或完整随机连战体验；不继续盲目增加样本、不改正式攻击/成长/掉落 |
| 保存、启动与部署 | [第一章验收](../release/chapter-01-acceptance.md) 与 F11/F13/F14 当前及历史同版本档回归；Main #783 安装、内容/原生更新回退与审计通过 | 当前版本正确性仍重要，0.0.1 前不以跨版本兼容为门禁；新工程基线真实桌面仍未测试 |
| 视觉与听觉 | [综合试玩](chapter-01-integrated-playtest.md) 复用本地 51 PNG 候选，双人对白、战斗及属性图标；[D26 生产方向](chapter-01-production-roadmap.md) 已规划 | 正式人物、地图、物品、UI、武学/剧情特效、音频等均需美术产品路线和真实体验确认；托管替代图/图形 BLOCKED_ENVIRONMENT 不证明成品画面 |

不以功能数量估算完成百分比。第一章可通关的工程证据与旧版玩家通关证据保留各自版本；正式美术、音频/画面体验、手感、反馈签收、发布批准不是 AI 单靠测试即可替代的事。

## 2. 开放反馈的状态与范围

本次 GitHub 查询 repo:valuetodays/rpg-next is:issue is:open 返回 26 条（2026-12-28 快照）。所有 Issue 保持开放，不在审查中编辑、关闭或重新定义需求。以下按主题分组，未重新判定人工结果：

| 组 | Issue | 证据入口及处理 |
| --- | --- | --- |
| 明确延期 | [#1](https://github.com/valuetodays/rpg-next/issues/1) | M05 长按右键移动中断；按原决定仅记录后续复现，不修改移动引擎 |
| 较早玩家反馈 | #2、#13、#75–79 | [F10 集中验收](f10-consolidated-playtest-regression.md)：章节出口、敌方目标、队员入场、药铺前置、商店、老人居所、扣银，按现有实现/历史证据进行集中复查 |
| 地图、支线与演出 | #118–130、#133–134 | [F10 计划](f10-playtest-feedback-and-implementation-plan.md) 与 [C3 反馈](d26-09c3-playtest-feedback.md)；包括传送、命名、店标、独立店屋、入队、道具、宝箱、边界、图标、妇人/老人离场、战后及提示计时、居民居所和身份描述。F10.06E 的正式首箱、F10.11C v22 入队及 C3 历史候选按不同内容版本记录；不默认全部修复或全部未实现 |
| 引擎与开发能力 | #131、#132、#152 | 对话选项、调试小屋及单场参战限制已在 F10 隔离能力中有工程证据，F14 扩充条件选项；正式内容的使用位置及玩家验收非本阶段自动确认 |

近两轮用户已经明确暂缓人工集中试玩。保存原 F10 与 C3 历史验收矩阵、A 批次的 5/5 实际反馈及独立后续问题，不将旧 RTX 3070 Windows smoke 或旧候选实际图像推广到最新基线。

## 3. 可直接继续的最小研发

F16.01：优先检查 **真实战斗失败后的当前版本恢复路径**。依据实际 Main #783 XML 已有 EncounterScenarioTest.defeatAbandonsGameWithoutVictoryFlagOrReward、RestrictedBattleScenarioTest.defeatUsesOnlyLivingParticipantsAndRetainsOriginalDefeatSemantics、SaveScenarioTest.rejectsCorruptionAndInvalidContentWithoutReplacingCurrentGame、ChapterOnePlaythroughTest.genuineDefeatAbandonsWarehouseEvent 等，以及胜利、支线、检查点和结局回归。当前 ChapterOnePlaythroughTest.genuineDefeatAbandonsWarehouseEvent 在真实仓房战败、确认返回 TITLE、战果标记与 ONCE 不提交处结束；它本身没有检验失败后读取战前真实磁盘档再获胜并走到结局。先核对同类端到端用例，若已有等价覆盖直接复用，避免为数量新增。若缺失，按以下实施：

1. 复用真实路线驱动与原正式 v22，从新局到稳定战前边界创建同版本临时磁盘档；实际触发仓房遭遇，使用原合法败北输入驱动，确认回标题，无虚假胜利、任务、奖励或一次性事件完成；文件字节保持不变。
2. 从标题读取完整战前档（复用实际会话恢复接口或已有输入机制，不伪造状态），核对地图、队伍 HP/MP、装备/物品、银两、任务、标记及 ONCE；再次触发并实际胜利、正常结算和剧情推进至原结局。验证实际正常读写及重复结算防护。必要时另用纸鸢支线失败—恢复检验任务物品与奖励不被提前发放，且主线仍可继续。若现有回归已经覆盖某个子项，不重复造工具或用例。
3. 全部用隔离临时档，禁止写玩家真实档，不实现自动重试、重伤惩罚、失败复活、难度或新的档位策略。只有发现真实缺陷才按现有语义最小修复，先记录失败再加回归。不额外设计旧开发档迁移。

F16.02：整理最新工程基线下的集中验收入口及清单（正式包/综合包/调试小屋分别说明来源），优先高风险真实体验：实际故障恢复、起终场、地图过渡、战斗/对白与存读档、声音和美术。复用现成入口、原矩阵与历史记录；先核实已做内容，不增加独立启动器、强制手动逐项测试或打包 RC2。实际集中试玩继续暂缓。F16.03 只在 F16.01/02 证据表明确有必要的通用引擎缺口时再提出，不能为了延续研发无目标地增加功能。

## 4. 决策与门禁

当前 F16.00 为文档评估及排序，F16.01 是普通工程验证，不需要新产品决策；后续正式美术/音频迁移、F12.08 正式迁移、正式难度/数值、成品/发布标准或任何延期功能均不在授权实施边界。交易与当铺、村西出口、轻功移动加速、第二章、RC2 继续暂缓。保留所有历史测试、母稿、原美术候选，Java if 必须多行块结构，剧情通过外置内容配置。沿用 CI/Ruleset，不关闭 Issue，不将自动化验收当成人工体验。F16.00 仅 DOCS，F16.01 工程变更先独立 PR FULL 核对精确 base/head/preview、plan、audit、required build 和真实 XML，再核对独立 Main FULL；归档仅文档走 DOCS。


## 5. F16.00 正式工程计划门禁

[PR #281](https://github.com/valuetodays/rpg-next/pull/281) base 22b6bf6f4c7d9a6fbcc575d10b511c5ae730314a、head 198301efda1785ed510290aa056c85d38014876b、preview bffe2f5a8906e4b2f0e6922fde8142f40c41d03b；[PR #786](https://github.com/valuetodays/rpg-next/actions/runs/52241669307) 与 [Main #787](https://github.com/valuetodays/rpg-next/actions/runs/52241798879)（main 93aba54ed36309cab4d2e2ddadef1ff13e491672）均 DOCS SUCCESS，实际 plan/audit artifacts PR 18027029098 / 18027458130、main 18027609189 / 18028351729；范围审计 errors=[]，required build 成功。仅三份文档，无新 XML；仍以 #783 的 740/740 为工程基线。

## 6. F16.01A 候选实施边界

实际 #783 XML 复查败北、存档拒绝与恢复、剧情完成相关测试。保留全部原用例，新增一项 ChapterOnePlaythroughTest.warehouseDefeatReloadsCurrentDiskSaveAndCanFinishChapter：复用现有 playToExit 的八号检查点位置与通关断言（只加可选测试 hook，旧调用默认空操作）。真实 v22 M05 稳定战前独立临时磁盘档，真实亏损通过防御直至 DEFEAT；无奖励、标题 runtime/battle 清除，原事件未提交且存档字节保持不变。由同一个 GameSession 从 TITLE 调用现有 restore，核对完整 GameSave；重新触发原战斗并复用既有胜利/奖励、重返仓房、剧情推进和结局断言，章末磁盘往返。同类纸鸢路径与额外失败机制不在首个增量内，先检验是否有必要。仅测试侧一个新增用例，预计 741（Core 302、GDX 439），实际以 FULL PR/Main XML 与 audit 为准。未改生产代码、正式包、存档结构、CI/Ruleset，不等同于 GUI 标题键盘/玩家验收。

## 7. F16.01A 正式工程验收

[PR #282](https://github.com/valuetodays/rpg-next/pull/282) 已合并。base `93aba54ed36309cab4d2e2ddadef1ff13e491672`、head `c7ae2772e7f69dfd8ffbe7452c6c2d88653adb2c`、preview `2ec8ec50fbd8ce1a1aa2626dd6668dc3deec58c0`；[PR #788](https://github.com/valuetodays/rpg-next/actions/runs/52242067569) 与 [Main #789](https://github.com/valuetodays/rpg-next/actions/runs/52246786441)（工程 main `a1237ac0319b0f2f702e5cf38b9c77ae0587a864`）均 FULL SUCCESS。

| 证据 | PR #788 | Main #789 |
| --- | --- | --- |
| scope plan artifact | 18029250164 | 18030027040 |
| scope audit artifact | 18026944827 | 18030451644 |
| 实际 JUnit XML artifact | 18028866295 | 18029678467 |
| desktop artifact | 18029475156 | 18030062790 |

独立下载解析两轮 actual XML，ZIP CRC 正常；各 156 份（Core 54 份/302 项、GDX 102 份/439 项），741/741、0 failure/error/skipped。与 #783 比较原 740 项全部保留，仅增加 warehouseDefeatReloadsCurrentDiskSaveAndCanFinishChapter；两轮测试标识完全一致，F15 的 205 条统计输出与 #783 一致。两次实际输出均为 `F16_RECOVERY encounter=chapter_hired defeat=TITLE restore=EXPLORING retry=VICTORY ending=RESTORED`。plan、audit 精确确认 SHA 和四文件范围、五阶段 success、errors=[]、required build success；delivery 按策略 skipped。desktop BLOCKED_ENVIRONMENT（无可用 WGL/OpenGL），Unicode 路径 SELF_CHECK_PASS、正式 v22。未改生产代码、正式剧情、战斗数值、存档结构、CI/Ruleset；本工程通过不替代实际玩家标题操作及体验验收。纸鸢路径已有独立支线、结算和恢复相关回归，目前没有证据需要新增第二套通用失败恢复机制。

## 8. F16.02 · 最新基线的一次集中试玩

本节仅整理入口及实际验收计划，保留 [F10 历史矩阵](f10-consolidated-playtest-regression.md)、[C3 实机反馈](d26-09c3-playtest-feedback.md)、[综合版](chapter-01-integrated-playtest.md) 和 [F11 检查点](f11-playtest-and-content-quality.md)。旧记录中的 v20、旧候选及 2026-12-25 实际 Windows/RTX 3070 证据不当作本基线的实际结果。A 批次五项已经玩家验收（5/5），保留原结论及后续问题；本轮不是要求重验所有旧功能。

### 8.1 三类入口与样本边界

在玩家方便时，从干净工作区更新 main（Git Bash：`git pull --ff-only origin main`），记录 `git rev-parse HEAD`、正式内容 revision、实际试玩包与美术源。若此后发生新工程变更，先核查最新 FULL 基线，不假定下面固定证据覆盖未来变更。JDK 25；首次 Gradle 下载耗时另计。不得强制清理本地改动。

| 入口 | 指令（仓库根） | 用途与边界 |
| --- | --- | --- |
| 综合试玩（主入口） | `./gradlew playtest` | 选择 01 普通新局。chapter-01-integrated-01 使用正式基础及独立累计候选，51 PNG 从单个本地 D/C24/C/B5a 来源校验，不修改原包。检查 PLAYTEST_ART、PLAYTEST_REVISION、PLAYTEST_AUDIT；无合法图包停止，不悄悄降级。专用存档在同一次窗口内测试。 |
| 正式启动 | `./gradlew :launcher-desktop:run` | 正式 v22，独立确认正常标题、正式资源、无调试功能。启动前备份真实存档（%USERPROFILE%/.rpg-next/saves），避免覆盖；本次不要求旧版档迁移。 |
| 调试小屋 | `./gradlew :engine-gdx:debugRoom` | 独立开发内容/存档，用于集中复现收据、选项、装备比较、战斗返回及参战限制；R 重置小屋，不在正式剧情测试这些隔离样板。 |

组包预检（可选）：`./gradlew playtest --args="--check"`，确认 PLAYTEST_CHECKPOINTS=9；没有实际桌面窗口，不算试玩。只需复现某处时，可另起 `./gradlew playtest --args="--checkpoint=08"`（仓房前）；02–10 的实际边界见 F11，11 为小屋。无需逐个启动编号或再下载 ZIP。退出综合试玩会清理本次临时包；磁盘档恢复留在同一次启动内完成。

### 8.2 主路线与观察记录

全新基线的下列人工观察均 NOT_TESTED（实际试玩 DEFERRED），工程通过不自动勾选。综合版建议一次连贯通关，以实际可走路线为准；不要为演出测试注入标记、调整战斗数值或改存档。

| 路段 | 集中观察 | 涉及旧反馈 |
| --- | --- | --- |
| 起步、药铺、客栈、队伍 | 片头、音效、真实键盘与 Tab 大小地图；诊脉/治疗、救人和次日复诊、正式入队时点、队员从领队身旁入场并走位后对白、领队；立绘单/双人、发言者、旁白清空与文字遮挡 | #75、#76、#122、C3-01a/18/19、F10.12 |
| 村内外、商店、装备 | 双向传送六芒星、落点朝向、相邻地貌与边界、任务/交易提示；柜台前面向交互，药铺任务不受阻，既有装备铺及持有/不足提示、部位图标与增减色；不新增交易/当铺 | #77、#118、#120、#121、#125、#126、#133 |
| 支线 | 纸鸢任务给孩子、战后对白及带路、5两与修理扣2两；白沿草出现/消失与妇人离药铺后再对白；家书老人进屋后切换对白；角色身份明确、首个正式宝箱领取与防重复 | #78、#79、#119、#123、#124、#127–130、#134 |
| 仓房恢复与章末 | 探索稳定时手动存当前档；强制防御直至实际战败（不修改 HP），确认回标题、由正常标题操作读取战前档；再次战斗获胜、结算一次、重访不重发、继续至第一章结局及本版存读档。观察敌方目标、技能、倒地、战后确认、结局出口两封信的提示区别。 | #2、#13、F16.01 |
| 全程体验 | 图像接缝、角色姿态、对白/图标可读性、窗口缩放、背景/战斗/剧情声音与节奏、正常移动；V/B/N/G 仅协助定位，左 Shift 加速仅限调试。 | C3、D、F11 |
| 独立复现（可选） | 小屋看收据、两/四选项、取消、单场参战限制及恢复；F14 条件选项、变量及更多状态由独立自动化候选验收，正式 v22 未接入，不能要求在正式路线找到这些新样板。 | #131、#132、#152、F14 |

#1 仍明确延期，不要求本次复现。#122/124 已有正式工程改动，按实际 v22 内容复查，不沿用旧矩阵“未实现”的描述，也不把全部未来宝箱/剧情设计当成已授权。未获授权的内容、正式美术/音频迁移、交易当铺、村西出口、轻功、第二章、RC2 均不是本次验收项。

### 8.3 反馈与结论

只需集中反馈实际发现的问题及明确认可的项目；非必需不逐站逐项填写。每条问题记录内容版本、入口、地图/事件或最近操作、预期与实际（可附 V/G、截图或安全的独立档），注明操作系统、分辨率和声音环境；不要公开私人路径、真实存档或母稿。分别记录 ENGINEERING_PASS、桌面冒烟及 PLAYER_PASS/FAIL/NOT_TESTED/DEFERRED，发生阻塞记录原因；未实际体验的保持未验收，不关闭 Issue。CI 托管图形 BLOCKED_ENVIRONMENT 不代表真实桌面通过，音频资源加载不等于实际听感通过。若需要重新验证 Windows 本地完整工程，复用 F10 既有 verify-local-ci.ps1 和独立 worktree，固定本次实际工程 SHA 与 scope base；不在本阶段要求立即执行。

F16.03 复查：F16.01 已覆盖先前明确的真实恢复缺口，F16.02 复用已有入口和人工矩阵。尚无仅凭当前工程证据必须新增的通用机制；不为增加测试数量再造纸鸢恢复工具或扩展编辑器、模拟器。若实际试玩发现问题则按具体证据修复，若转正式美术/音频、剧情迁移、难度或发布阶段，则先取得相应产品方向。F16 属于产品化准备，不是第一章成品验收或发布批准。
