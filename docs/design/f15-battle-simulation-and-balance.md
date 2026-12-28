# F15 · 战斗模拟及数值平衡自动化观测

2026-12-28 · 设计与分批实施计划。前置 [F14](f14-story-conditions-and-variables.md) §9.11：代码基线 051a05367de1f00b081be8546d10808a902cd678，Main #764 FULL 719/719。正式 v22，综合版 chapter-01-integrated-01；第一章及 F11 玩家集中试玩仍暂缓。

## 1. 现状与缺口

- [BattleEngine](../../engine-core/src/main/java/com/valuetodays/rpgnext/core/battle/BattleEngine.java) 是独立 Java 战斗内核。Choice 注入有界随机选择；Entry、Command、View、RoundResult、ActionRecord 提供初始状态、合法指令、结果和结构化影响。战斗结果为 ONGOING、VICTORY、DEFEAT、ESCAPED。
- [BattleCommandSelection](../../engine-core/src/main/java/com/valuetodays/rpgnext/core/content/BattleCommandSelection.java) 提供真实队伍指令选项、共享物品预留及完成指令序列；不能另造一套技能、目标、耗蓝、物品或逃跑规则。
- [GameSession](../../engine-core/src/main/java/com/valuetodays/rpgnext/core/content/GameSession.java) 已负责现役队伍、装备、成长、背包、战斗结果与奖励提交。[BattleContent](../../engine-core/src/main/java/com/valuetodays/rpgnext/core/content/BattleContent.java) 已有 encounter 定义与奖励。
- [ContentBalanceTest](../../engine-core/src/test/java/com/valuetodays/rpgnext/core/content/ContentBalanceTest.java) 有八组固定确定性路线（可选绕路、装备、BASIC/TACTICAL），读旧 prologue.properties，随机选择固定为首项，并非 v22 实际统计样本。保留原断言，不用其结果代替当前内容观测。
- [StoryContentBundle](../../engine-gdx/src/main/java/com/valuetodays/rpgnext/gdx/StoryContentBundle.java) 加载分类外置包；既有 ChapterOnePlaythroughTest、storyReplay 提供真实路线与触发回执，能作为后续观察入口。先复用，避免为报告重建战斗或伪造有效存档。

## 2. 目标与非目标

提供开发侧可重复的战斗模拟：给定内容、初始状态、策略和随机种子，可以重复验证结果、回合、资源消耗及长尾情况；找到值得人工关注的战斗，不自动调参。统计只说明指定策略与场景在有限样本中的表现，不等同于真实玩家胜率、战斗体验或通关承诺。保持正式数值、配置、剧情、历史美术、正式存档和产品 JAR 不变；不开发第二章，不发布 RC2，不关闭待玩家反馈。0.0.1 发布前不以历史开发档兼容为约束；真实同版本存读档正确性仍需保证。

## 3. F15.01 · 单场战斗模拟基础

首批测试侧工具，使用原有 BattleEngine，独立于故事、UI、GL。输入由明确的场景 ID、每次新建的战斗初始状态及策略、seed、最大回合数构成。场景初始状态包含实际 Entry（HP/MP、状态、技能、有效战斗属性）、独立背包、药品定义、逃跑权限；每次运行重新构造状态和随机源，不共享可变对象。使用 java.util.Random(seed) 的 nextInt(bound) 或明确固定、记录的等价算法；固定顺序，不把无序 Map 迭代作为选择平局依据。策略消费 BattleCommandSelection 的合法选项，通过现有选取及预留逻辑形成完整指令，随后调用 resolve，禁止直接写 HP/MP、改掉落、忽略行动限制。策略版本显式记录；首版 BASIC 优先普通攻击，目标按合法列表稳定选择，无法攻击时选择合法防御或等待；TACTICAL 待单独定义，不能暗中修改内核。

输出包括 seed、场景与策略、实际结束回合、引擎终态或模拟 TIMEOUT（后者不是游戏 DEFEAT）、初末 HP/MP、倒地和消耗品、结构化行动记录。状态不变时也受最大回合限制。非法配置、空合法指令（若仍等待输入）、未推进、异常统一显式失败，不伪作胜利/失败样本。边界：最大回合与样本数均为有限正整数，参数验证防止误跑无界批次。

隔离夹具验证：相同输入 seed 完整输出一致；不同 seed 观察指定真实随机分支；正常胜败、合法逃跑及回合上限分别报告；非满血/MP、状态、物品、多个成员及资源预留；无可行动角色时遵循引擎；独立重复运行不串状态、不改变输入。报告工具仅开发/测试类路径，核验产品 JAR 无新增工具。保留历史八组测试。

## 4. F15.02 · 正式内容单场多样本

复用外置包加载器，默认读取正式 v22，支持指定只读外置包。列举已加载 encounter 并关联实际触发来源。初始状态由真实新局路线或同版本合法检查点生成，不凭空加等级、装备、HP、金钱和物品；无法取得合法抵达状态的 encounter 明确标为未观测，并说明原因。合成满资源场景可以额外作为独立对照，但需标识，不得冒充路线实测。

每组显式场景、策略、样本数及 seed 列表（开发默认可先 100 个连续 seed，回合上限可配置）；真实重建战斗或从同版本合法状态复制，每次独立；策略及路线固定。统计分母包含所有完成样本及 TIMEOUT；执行异常另列并使运行失败。输出 victory/defeat/escaped/timeout 数量与比例、回合 min/median/p95/max（注明分位算法）、初末 HP/MP、药品使用、倒地人数及代表性 seed。逃跑策略/许可独立标示。每个样本的 seed、结果与指标可导出 CSV 或 JSON，汇总报告注明提交、包版本及实际输入来源，不能混合不同场景或样本分母。输出只写 build/reports 下的开发目录，拒绝写回源包。开发入口参考现有 JavaExec storyAudit，名称拟为 battleSim；自动化验证报告中的计数、边界、确定性及无写回。

## 5. F15.03 · 路线与候选对照

通过真实 GameSession 路线推进、奖励结算、队伍状态与装备选择，区分主线无额外练级、合法支线去向、不同实际可达准备情况；若路线失败，不继续冒充到达后续战斗。不同策略、装备或药品的影响做有可追溯初始状态的配对 seed 比较。候选数值仅在临时隔离内容包实验，正式数据不修改；正式内容的调整另列观察结论和产品待决事项，不自动采取。

## 6. F15.04 · 回归与归档

按 F15.01、02、03 顺序推进，每批先精确 PR 项目门禁，再独立 Main CI，下载实际 FULL XML 核对已有测试标识和失败/错误/跳过；审计、build、原生更新等原门禁不放宽。小型确定性样本纳入日常 JUnit，大样本作为明确开发报告入口，避免将随机统计噪声当作 CI 通过阈值。报告验收重点是可复现、覆盖范围、真实来源、端到端观察与产品隔离，不预设必须达到的胜率、耗时、回合或玩家策略。正式平衡设计待报告后讨论，人工集中试玩仍单独安排。

## 7. 分批状态

| 阶段 | 状态 |
| --- | --- |
| F15.01 单场模拟基础 | 工程验收完成（§7.2） |
| F15.02 正式内容单场多样本 | 02A/02B 工程验收完成（§7.4、§7.6） |
| F15.03 路线与候选对照 | 03A/03B1/03B2/03C 工程验收完成（§7.8、§7.10、§7.12、§7.14） |
| F15.04 回归与报告归档 | 综合工程验收完成（§7.15）；玩家集中试玩仍暂缓 |


### 7.1 F15.01 实施边界

新增 engine-gdx 测试类路径 BattleSimulation（不依赖 GDX/GL，便于后续直接连接真实路线）。每次按不可变 Entry/Inventory/medicine 创建 BattleEngine，Random(seed)::nextInt 固定随机算法。用真实 BattleCommandSelection 收集整轮合法指令，记录输入、指令、RoundResult、初末战斗快照、实际消费、最终倒地人数；最大回合限制 1–1000，超过上限拒绝，正常到达上限且 ONGOING 单列 TIMEOUT。BASIC_V1 之外的 ESCAPE/ITEM/SKILL/WAIT_PROBE_V1 是隔离验收策略，不是玩家策略或优化建议。7 项新增回归覆盖种子、胜败、上限、逃跑许可、药品预留与消费、状态/MP、全 AI、无效输入；生产 JAR 隔离名单同步扩充。目标 726 项，实际以 CI XML 为准。未接正式内容或批量分析，未更改生产数值、资源和引擎。

### 7.2 F15.01 最终工程验收

[PR #273](https://github.com/valuetodays/rpg-next/pull/273) base 56f3e9edcb5d84bce106beaa4e03780f69b71f22、head 9dd96cd8551bb38e9fa8b607c2a8086f6f0cf0ba、preview 7cd5e27697dabc53175beacc057a022842c312ed，[PR #769](https://github.com/valuetodays/rpg-next/actions/runs/52221632936) 与 [Main #770](https://github.com/valuetodays/rpg-next/actions/runs/52222132187)（main 28155d80dec4bae42a17113150505fb2b8d71223）均 FULL SUCCESS，实际 plan/audit/XML artifacts：PR 18021310360 / 18020552049 / 18019828241，main 18020801446 / 18021525663 / 18021011550。两轮真实 XML 各 154 份、726/726（Core 302、GDX 424），零失败、错误、跳过，全部 719 旧测试标识保留，新增 7，PR/main 标识完全一致。五阶段、required build 成功，audit errors=[]，desktop BLOCKED_ENVIRONMENT；隔离样本 seed=0 TIMEOUT、seed=2 ESCAPED 重现。自动化验收不代表玩家实机。

### 7.3 F15.02A 真实路线采集与批量统计

优先实际 full 路线，缺少有正式触发的 encounter 则按既有路线顺序补查。只在真实 BATTLE 回合 0 捕获，每个 encounter 保留首个有来源的场景，绑定 route/map/event/encounter，复用真实参战排除、角色 battleEntry、当前背包、药品和规则；新战斗视图、背包、药品、候选行动者、逃跑许可与当前战斗核对，不使用满资源伪造。列举所有已加载 encounter 及 StoryIndex 中 StartBattle 来源，未触发的定义标记 NO_STORY_TRIGGER，未抵达有触发遭遇标记 NOT_OBSERVED；路线断言失败直接失败，不伪造样本。

BASIC_V1 每个实际场景独立 seed=0..99、上限 128 回合；每组重复一次检查全部紧凑样本一致，只将首轮 100 个样本计入分母。支持 1..1000 样本与 1..1000 回合，seed 区间溢出拒绝。按终态分别计数、比例、回合 min/median/p95/max（median 中间两项均值，p95 最近秩），实际队伍合计 HP/MP 前后、药品消耗和最终倒地人数、各结果首个 seed；执行异常使运行失败。XML 输出 F15_CATALOG / F15_OBSERVED / F15_UNOBSERVED 真实统计。只选一个来源，路线与策略对照留 F15.03，CSV/JSON 与 battleSim 命令留 02B。预计新增 2 项测试，合计 728；以两轮 FULL XML 为准。不改正式数值、存档、引擎、剧情或资源。


### 7.4 F15.02A 最终工程验收

[PR #274](https://github.com/valuetodays/rpg-next/pull/274) base 28155d80dec4bae42a17113150505fb2b8d71223、head 01c9370c3eb13aed933ff99264de542d60c59285、preview fcaad7d36ee838b1d1a1f1122e278842aa2f9872；[PR #771](https://github.com/valuetodays/rpg-next/actions/runs/52223465278) 和 [Main #772](https://github.com/valuetodays/rpg-next/actions/runs/52224176874)（44364f69ca468fa6fbaba22bf1cd9aebb8a57e01）FULL SUCCESS。实际 plan/audit/XML artifacts：PR 18019914263 / 18021586916 / 18021780894；main 18022001069 / 18020913159 / 18022046010。两轮各 155 XML、728/728（Core 302、GDX 426），零失败、错误、跳过，PR/main 测试标识相同、旧 726 项全部保留、新增 2。五阶段/required build 成功，audit errors=[]，desktop BLOCKED_ENVIRONMENT。

两轮 BattleObservations XML 的实际统计输出完全相同：v22，full 路线，BASIC_V1，seed 0..99，每场 100。chapter_hired（M05/warehouse_battle_both）100 胜、回合 5/5/5/5，队伍 HP 77→49..53、MP 27→27；kite_robbery（M04/kite_tree）100 胜、2/2/2/2，HP 80→76、MP 30→30。两组均零失败/逃跑/超时/最终倒地/药品消耗；6 个旧定义 ambush、boss、cellar_guard、patrol、roadblock、thieves 为 NO_STORY_TRIGGER，未模拟。8 个已加载定义、2 个不同实际遭遇、200 样本；不代表实际玩家胜率，也未调整数值。

### 7.5 F15.02B 开发入口与 CSV 候选

开发侧命令（仓库根目录，Windows Git Bash）：

```bash
./gradlew battleSim
./gradlew battleSim --args="- 100 0 128"
./gradlew battleSim --args='"D:/packs/example pack" 100 0 128'
```

参数依次是外置包目录或 -（正式内置包）、样本数（1..1000，默认 100）、起始 seed（默认 0，拒绝区间溢出）、回合上限（1..1000，默认 128）；策略固定 BASIC_V1，暂不预先接入 F15.03 的策略比较。外置包需可走通已有正式路线；路线不适配或异常直接失败，不伪造样本。记录真实 Git HEAD、工作树是否有改动、包 revision/来源、实际路线和参数。输出仅在 engine-gdx/build/reports/battle-sim/run-* 新目录，四份 UTF-8 CSV：metadata（参数及来源）、encounters（全部定义及触发/观测状态）、summary（每个实际场景计数/比例、回合分位、HP/MP、消耗、倒地和各结果代表 seed）、samples（逐 seed 结果）。保留既有报告；拒绝与输入包路径重叠或重定向目录；路线临时档清理，失败删除本次新目录。文本 CSV 转义并防止公式注入；统计分母含 TIMEOUT，无剧情触发的定义只出现在 encounters。开发/test classpath，正式 JAR 隔离，3 项新增测试验证参数、重复导出、行数、真实外置包内容哈希不变与重叠路径拒绝。预计 731 项，实际以两轮 FULL XML 为准。正式数值、存档、剧情、引擎、资源不变。


### 7.6 F15.02B 最终工程验收

[PR #275](https://github.com/valuetodays/rpg-next/pull/275) base 44364f69ca468fa6fbaba22bf1cd9aebb8a57e01、最终 head cf8f0b019c8a0dc2579f2cd7b17c225fd911a574、preview 49f368bb0541532cf0f4981569255c8f0793c897。首次 [PR #773](https://github.com/valuetodays/rpg-next/actions/runs/52227256055) 一项新测试因 Windows 目录路径身份断言失败（730/731），改为 Files.isSameFile 真实目录身份检查，不跳过测试；最终 [PR #774](https://github.com/valuetodays/rpg-next/actions/runs/52227715723) 与 [Main #775](https://github.com/valuetodays/rpg-next/actions/runs/52228686400)（main a7adf966267fd5961e923d551c43da263a5eaa4c）均 FULL SUCCESS。实际 plan/audit/XML artifacts：PR 18022563229 / 18022828072 / 18023870066；main 18023960899 / 18024835121 / 18022922808。各 156 XML、731/731（Core 302、GDX 429），零失败、错误、跳过；旧 728 项全部保留、新增 3 项；测试标识及 F15 统计输出完全相同。五阶段与 required build 成功，audit errors=[]，desktop BLOCKED_ENVIRONMENT。

实际 XML 记录 F15_CSV：外置包 26 项文件/目录快照保持一致，重叠输出拒绝；正式包 8 个定义、2 组汇总、6 条样本（seed -2..0、回合上限 1，全 TIMEOUT），重复报告完全一致。既有 200 样本的正式统计不变。验收通过的是 JUnit 中与开发命令共用的报告运行路径，未额外手工执行默认 CLI；非玩家实机验收。

### 7.7 F15.03A 八条路线独立观测候选

只使用已存在的 StoryCoverage.ROUTES 和 ChapterOnePlaythroughTest.recordedRoute，从真实新局进入每条完整路线至 ENDING；路线断言失败则整个矩阵失败，不生成后续虚构状态。沿用 §7.3 的 round-zero 现场校验，每条路线每个 encounter 保留首个真实来源，绑定 route/map/event/encounter；不跨路线合并、不把首个观测当作所有重复遭遇的覆盖。每条路线分别列出 OBSERVED、NO_STORY_TRIGGER、NOT_OBSERVED。保持 02B 默认 battleSim 单来源及 CSV 契约不变。

以 BASIC_V1、seed 0..19、上限 128 的小型自动化样本观察每个来源。记录参与队伍有效 HP/MP、ATK/DEF/SPEED、共享背包和真实战斗统计。按已定义路线顺序选择每个 encounter 首个观测来源为对照，其余来源分别用相同 seed 配对，输出两条来源 ID、实际配对数、结束类型变化数、平均回合差及平均 HP 净损失差（比较路线减对照路线）。同一个遭遇不代表相同战前条件；差异可能来自剧情进度、敌方入口、装备、队员及资源的共同影响，不作单一因素因果推断。拒绝不同 encounter、批次场景绑定不符、不同回合上限、不同样本数或 seed 错位，不将未观测当作失败或胜利。初始状态由真实路线提供，但样本不回写路线；它不是随机多场连锁通关模拟。

新增两项回归：八条完整路线独立捕获、真实来源和配对分母；不同 seed/回合上限拒绝及自配对一致。目标 733，实际以两轮 FULL XML 为准。03B 再引入可解释的合法技能/药品策略对照及报告入口，03C 再评估临时隔离候选数值实验；未经产品决定不调整正式数值。无生产 Java、正式包、存档或既有 CI 修改。


### 7.8 F15.03A 最终工程验收

[PR #276](https://github.com/valuetodays/rpg-next/pull/276) base a7adf966267fd5961e923d551c43da263a5eaa4c、head 0d50ab2bc3ab15b47a0e625ffb918f57d8e90010、preview e17420100792951cb44fd9950fa77c1ea6420b91；[PR #776](https://github.com/valuetodays/rpg-next/actions/runs/52229575204) 与 [Main #777](https://github.com/valuetodays/rpg-next/actions/runs/52230390709)（main b8c07ec6b89ad3c6b2a92f86486755aea1d2079d）均 FULL SUCCESS。实际 plan/audit/XML artifacts：PR 18023277237 / 18023692248 / 18022734189；main 18023093704 / 18023842440 / 18024166886。两轮各 156 XML、733/733（Core 302、GDX 431），零失败、错误、跳过，全部 731 个旧测试标识保留、新增 2、PR/main 标识及 F15 输出完全一致。五阶段、required build 成功，audit errors=[]，desktop BLOCKED_ENVIRONMENT。

实际 F15_ROUTE_MATRIX routes=8 sources=12 pairs=10 samples=240。BASIC_V1，seed 0..19/源，上限 128。chapter_hired 在全部 8 路线观测到，160/160 胜、均 5 回合；none/dock/pharmacy/both 真实起始 HP 80、MP 30，结束 HP 52..56；kite-first/medicine-first/family-first/full HP 77、MP 27，结束 HP 49..53。kite_robbery 在 kite-first/medicine-first/family-first/full 观测到，80/80 胜、均 2 回合、HP 80→76、MP 30→30。所有 10 组配对各 20 seed，changedEnd=0、meanRoundDelta=0、meanHpLossDelta=0.0，零最终倒地、零药品使用、零逃跑/失败/超时。full 与其他路线背包实际不同，不能归因于某一个装备或剧情因素。未观察的四条路线 kite_robbery 为 NOT_OBSERVED，六个无触发定义仍 NO_STORY_TRIGGER；不伪造其样本。路线测试并未改变正式数据，也不是人工体验验收。

### 7.9 F15.03B1 可解释策略候选

测试侧 BattleSimulation 增加 TACTICAL_V1，原有 BASIC_V1 和所有探针行为不变。每个行动者只消费 BattleCommandSelection 已提供的合法选项，以真实战斗 View、技能/药品定义和本轮已选指令决定优先级：睡眠/混乱选合法等待并仍由引擎处理实际行为；否则优先复活倒地、治疗存活且 HP 不高于最大值一半、解除实际异常、必要药品（半血 HP 恢复或实际中毒解毒），再选 DAMAGE 技能，最后回退 BASIC 的合法普攻/防御/等待。相同优先级使用现有选项顺序，不预测伤害、不挑选所谓最优敌人；不主动使用纯回蓝、增益、减益、控制或逃跑。先前计划已覆盖的恢复目标不重复单体恢复；群体恢复仅当还存在未覆盖的实际需要目标时可选，仍可能覆盖已选目标；不预测行动顺序和中途变化，不保证不浪费。内力、封印、共享物品预留、目标合法性及真正消耗始终由原接口和引擎决定。50% 是开发策略阈值，不是正式数值/玩家决策。

复用 03A 的八条真实 route/encounter 来源，BASIC_V1 与 TACTICAL_V1 使用相同战前场景、seed 0..19 和 128 回合上限；每组统计独立，配对检查输入与种子一致，TACTICAL 重跑验证确定性，重复运行不计入样本量。报告输出 F15_POLICY_BASE/CMP 原有统计及 F15_POLICY_PAIR（结束类型变化数、平均回合差、结束 HP/MP 差和累计药品消耗差，均为策略减 BASIC）。相同种子不保证不同动作路径消耗同一随机数序列，不声称是真实玩家概率。新增隔离用例覆盖低血药品、同轮避免重复恢复、封印、内力耗尽、复活、群体治疗、解异常；真实路线配对另增 1 项。合计预计 736 项，实际以两轮 FULL XML 为准。03B2 另行接入显式报告模式，保留 02B 既有默认 CLI/CSV；03C 再进行隔离候选数值实验。无生产 Java、正式内容、存档、产品数值或 CI/Ruleset 修改。


### 7.10 F15.03B1 最终工程验收

[PR #277](https://github.com/valuetodays/rpg-next/pull/277) base b8c07ec6b89ad3c6b2a92f86486755aea1d2079d、head a6cefcb10a64f40c9f4449b4cacdf90e63205cac、preview 4e44490b971f7ec945c4ab8e5295e5487e1d3336；[PR #778](https://github.com/valuetodays/rpg-next/actions/runs/52231347335) 与 [Main #779](https://github.com/valuetodays/rpg-next/actions/runs/52232177221)（main d1173a16102f67e2f53e629745489513e5d3bf31）均 FULL SUCCESS。实际 plan/audit/XML artifacts：PR 18023278502 / 18023749654 / 18024501825；main 18024004176 / 18025331407 / 18024272820。两轮各 156 XML、736/736（Core 302、GDX 434），零失败、错误、跳过，旧 733 项全部保留、新增 3，测试标识及 F15 统计输出完全一致。五阶段、required build 成功，audit errors=[]，desktop BLOCKED_ENVIRONMENT。

实际 F15_POLICY_MATRIX routes=8 sources=12 pairs=240 samples=480。BASIC_V1 与 TACTICAL_V1 各 240 样本，全胜、无失败/逃跑/超时/最终倒地。每个来源 20 seed，均无结束类型变化。chapter_hired 8 源：BASIC 五回合，TACTICAL 4/4.5/5/5（min/median/p95/max）、平均 -0.5 回合，平均结束 HP +10.75、累计药品 +10 单位/源（每样本平均 +0.5）；无前置纸鸢战斗四路线 MP 起始 30→18（比 BASIC -12），有纸鸢四路线 MP 27→18（比 BASIC -9），战术结束 HP 分别 60..70、57..67。kite_robbery 四源两策略均两回合、HP 80→76、无药品；TACTICAL MP 30→27，相对 BASIC -3 且未改善 HP/回合。固定战术并非所有战斗更适合；只说明有限路线/起始状态/策略/seed 的观测，不代表正式数值平衡、玩家概率或人工验收。

### 7.11 F15.03B2 开发比较报告候选

新增可选第五个位置参数 single|compare，省略时保持原 single 模式及四份 CSV 契约不变。仓库根目录开发命令：

```bash
./gradlew battleSim
./gradlew battleSim --args="- 100 0 128 compare"
./gradlew battleSim --args='"D:/packs/example pack" 100 0 128 compare'
```

compare 使用八条既有完整路线（真实新局，route/encounter 首个实际战前场景），每个来源同样的初始状态分别独立运行 BASIC_V1、TACTICAL_V1，按相同 seed 与回合上限配对；无触发/未观测定义保留路线与状态，不生成样本。比较格式 battle-sim-compare-v1：metadata 记录真实 Git、内容来源、revision、策略、参数、路线及定义/来源/样本/配对计数；encounters 每 route/encounter 一行；summary、samples 保持原字段但以 scenario 和 policy 区分；额外 pair-summary 每场景一行（配对数、结束类型变化数、平均回合/结束 HP/MP/倒地差与累计药品单位差），pair-samples 每场景每 seed 一行（双终态和各项差）。所有差为 TACTICAL 减 BASIC，数值仅开发观测；不汇总混合路线或以固定策略推断玩家最优行动。不假定不同策略动作序列消耗相同随机数。绑定源 ID、seed、回合上限与初始 HP/MP 校验，异常整次失败。

沿用单次新报告目录、路径重叠与重定向拒绝、临时档和失败清理、文本 CSV 公式防护，外置内容只读，未触发及失败不伪作数据。两项新增回归：compare 参数、八路线行数、六份报告重复一致、逐 seed 关联双原始样本与重算每组差值；外置包 compare 全文件哈希不变以及重叠拒绝。目标 738 项，以两轮 FULL XML 为准。03C 才评估隔离候选数值实验，不直接调整正式产品数值。


### 7.12 F15.03B2 最终工程验收

[PR #278](https://github.com/valuetodays/rpg-next/pull/278) base d1173a16102f67e2f53e629745489513e5d3bf31、head aa218e867462ca629fdbd9a6fce70d5c7e54e419、preview 146700a533778b9e60d2a87a91850212712378f7；[PR #780](https://github.com/valuetodays/rpg-next/actions/runs/52233109675) 与 [Main #781](https://github.com/valuetodays/rpg-next/actions/runs/52233719875)（main 9896693e41c74446884c7fcf4ad77f0da8d6282c）均 FULL SUCCESS。实际 plan/audit/XML artifacts：PR 18023953619 / 18025346268 / 18025052610；main 18025810512 / 18024134011 / 18025906242。两轮各 156 XML、738/738（Core 302、GDX 436），零失败、错误、跳过；旧 736 项全部保留、新增 2，PR/main 测试标识及 168 条 F15 统计输出完全一致。五阶段、required build 成功，audit errors=[]，desktop BLOCKED_ENVIRONMENT。

实际 F15_COMPARE_CSV 八路线、64 条定义记录、12 个实际来源、48 样本、24 配对，逐 seed 关联与差值重算一致，六份 CSV 重复完全一致；F15_COMPARE_EXTERNAL 26 项文件/目录快照不变、重叠拒绝；外置模式 24 样本、12 配对。原 02B 单场报告回归保留。工程证据非人工玩家验收。

### 7.13 F15.03C 单因素隔离候选实验

先采用最小可解释实验，而非自动搜寻或调整难度。正式 v22 的 chapter_hired / chapter_shortknife 原始攻击 8，使用两个独立导出的临时内容包将单项值分别设为 6、10（仅实验扰动 ±2，不是数值调整提案或玩家体验目标）。从临时包 manifest 定位 encounters JSON，按 encounter/enemy ID 精确修改一个字段并生成独立 revision 后经原 StoryContentBundle.load 实际加载。比较分类规则完整扁平映射，含奖励与掉落，严格只允许一个键变化；逐文件 SHA-256 严格只允许 manifest、encounters 文件变化，其他遭遇加载定义不变。候选是 JUnit 临时目录内容，不提交候选包或修改正式资源；测试 ID 仅在开发侧。

对未改动的基线外置包，使用既有八条完整路线真实 round-zero 观测，选择每条路线该遭遇的首个来源。冻结参与队伍、HP/MP、装备属性、状态、技能、共享背包、药品与逃跑规则；候选通过实际内容加载取得该遭遇敌方 Entry，构造反事实战斗。保留路线/地图/事件 ID，候选 scenario 绑定独立 revision。不得以修改过的候选重跑剧情假装已完成路线；不得回写原始路线或存档。基线及两候选各用 BASIC_V1、TACTICAL_V1，seed 0..19，最大 128 回合；八来源 × 两策略 × 三版本 × 20 = 960 个计数样本，两个候选分别与同源同策略基线配对 = 640 配对；确定性重跑不计入样本数。所有终态含超时，输出双端结束计数、结束类型变化数、平均回合、结束 HP/MP 差、累计倒地与药品消耗单位差（候选减基线）。不从有限策略和 seed 推断玩家胜率，也不要求攻击变化必然单调改善每个指标；不同路径可能消耗不同随机数，不据此做正式产品难度决定。

新增 2 项回归：临时包差异与真实加载、八条路线冻结输入及同 seed 配对 / 候选重跑一致 / 实验后三个包完整文件哈希不变。预计 740 项（Core 302、GDX 438），实际以两轮 FULL XML 为准。先验证该方法，不新增 CLI、生产 Java、正式内容、数值、存档或 CI/Ruleset 变更；可复用候选报告入口是否需要另行评估。


### 7.14 F15.03C 最终工程验收

[PR #279](https://github.com/valuetodays/rpg-next/pull/279) base 9896693e41c74446884c7fcf4ad77f0da8d6282c、head 1aa0c2924e9ade6e171c3a0706d298155ceb5eb1、preview 3b8a0be6e17a1e458c4b3439939e3a44969cfbff；[PR #782](https://github.com/valuetodays/rpg-next/actions/runs/52234509323) 与 [Main #783](https://github.com/valuetodays/rpg-next/actions/runs/52235242700)（main 78cb0184ffd3e634efb761005c86303a12b63a94）均 FULL SUCCESS。实际 plan/audit/XML artifacts：PR 18024518456 / 18025582167 / 18026585017；main 18025192718 / 18026665279 / 18024434515。各 156 XML、740/740（Core 302、GDX 438），零失败、错误、跳过；旧 738 项全部保留、新增 2，PR/main 测试标识及 205 条 F15 统计输出完全一致。五阶段与 required build 成功，audit errors=[]，desktop BLOCKED_ENVIRONMENT。

实际 F15_CANDIDATE_MATRIX routes=8 sources=8 policies=2 candidates=2 samples=960 pairs=640 packsUnchanged=true。两候选分别验证 20 个包文件，仅 manifest 和 encounters JSON 两份文件、一个规则键改变；三个临时包在实验后 SHA-256 保持一致。基线及两个候选各 320/320 胜，零失败、逃跑、超时，共 32 个候选/路线/策略配对组，各 20 seed。跨八个等样本数组重新计算的描述性平均值（候选减基线；不是路线出现概率加权）：

| 候选攻击 | 策略 | 配对数 | 平均回合差 | 平均结束队伍 HP 差 | 平均结束队伍 MP 差 | 累计最终倒地差 | 累计药品单位差 |
| --- | --- | ---: | ---: | ---: | ---: | ---: | ---: |
| 6 | BASIC_V1 | 160 | 0 | +8 | 0 | 0 | 0 |
| 6 | TACTICAL_V1 | 160 | -0.35 | +2.65 | 0 | 0 | -56 |
| 10 | BASIC_V1 | 160 | 0 | -7.8 | 0 | +8 | 0 |
| 10 | TACTICAL_V1 | 160 | +0.16875 | -4.11875 | -0.025 | 0 | +27 |

攻击 10 的 BASIC 每路线 20 seed 累计新增 1 个最终倒地（八条路线累计 8）；不是八名独立玩家，也不代表八条路线独立随机事实。TACTICAL 额外消耗药品且可能降低结束 MP；即使终态胜率相同，队伍 HP、药品、倒地压力仍可不同。所有配对 changedEnd=0。攻击 6/10 仅临时实验，**正式攻击保持 8**。此实验冻结基线真实战前状态，并非让候选贯穿剧情，也不是人工玩家验收；无需把隔离候选迁入正式包。

### 7.15 F15.04 综合回归与归档

以 Main #783 的精确代码基线 78cb0184ffd3e634efb761005c86303a12b63a94 为 F15 最终工程基线。F15.01–03 的回归已经纳入同一 FULL 门禁，F15.04 收口采用真实最终 XML、范围审计及 Git 累积差异，不重复添加无意义的测试或扩大 CI。对照 F14 Main #764（153 XML、719 项，Core 302、GDX 417）的实际 XML：740 个唯一测试标识全部通过，旧 719 项全部保留，新增 21 项，Core 数量不变。分批门禁及实验详见 §7.2–7.14。

| 批次 | 最终 PR CI | 独立 Main CI | FULL 测试数 | 新增 |
| --- | --- | --- | ---: | ---: |
| 01 | #769 | #770 | 726 | 7 |
| 02A | #771 | #772 | 728 | 2 |
| 02B | #774 | #775 | 731 | 3 |
| 03A | #776 | #777 | 733 | 2 |
| 03B1 | #778 | #779 | 736 | 3 |
| 03B2 | #780 | #781 | 738 | 2 |
| 03C（最终综合基线） | #782 | #783 | 740 | 2 |

跨阶段 Git 比较（F14 051a05367de1f00b081be8546d10808a902cd678 → F15 最终）共 12 路径、19 commits：5 文档（AGENTS、PROGRESS、F13/F14/F15 设计），6 个新增 GDX 测试侧 Java 类，1 个 GDX Gradle 文件（battleSim test classpath 入口、产品 JAR 隔离名单扩充）。正式生产 Java、引擎规则、内容版本 v22、综合试玩 chapter-01-integrated-01、第一章资源、存档及 CI/Ruleset 均未改动；无测试删除或跳过。实际安装分发、内容更新回滚、native E05 及范围审计通过；托管桌面 BLOCKED_ENVIRONMENT 不等于实机通过。

交付能力：

- 开发侧 BattleSimulation 使用真实 BattleEngine、指令选择、合法物品预留和固定 seed，回合上限/超时、确定性、非法输入及真实结果分离。
- battleSim 单来源四份 CSV；显式 compare 模式六份 CSV。报告目录为 GDX build/reports/battle-sim，外置包只读、冲突/重定向拒绝。命令见 §7.5、§7.11；自动化验证的是共用报告运行路径，不另称实际手动 CLI 或 GUI 运行。
- 正式加载 8 个遭遇定义，真实观测 2 个（仓房、纸鸢），其余 6 个为 NO_STORY_TRIGGER。八条实际完成路线共 12 个可观测 route/encounter 来源；固定策略与种子对照不代表所有玩家行动或多场随机连锁通关。
- 单因素数值实验仅 JUnit 临时包，未新增任意候选数值 CLI；全矩阵 960 个计数样本/640 配对，重跑用于确定性校验不重复计样本。各批样本含相同场景/seed，不加总当作独立样本或玩家概率。

F15 工程阶段完成，保留产品决策：是否调整正式数值、难度目标、战斗体验须待后续集中试玩与产品讨论；不以现有固定策略全胜直接决定难度。不开发第二章，不正式迁移美术、不发布 RC2、不关闭待实际验收反馈、不恢复交易和当铺、村西出口、轻功移动加速。0.0.1 前暂不考虑跨版本存档兼容，仍保证当前版本读写正确性。F11 玩家验收、F12.08 隔离候选正式迁移及正式剧情覆盖仍按原交接；F15 不增加正式剧情覆盖。归档 PR 仅文档，按 DOCS 门禁；不以 DOCS 代替上列 FULL 工程证据。后续新功能先审查现有能力并明确阶段目标，不在本收口归档中擅自确定产品功能。

## 8. 后续研究计划（未开始）

2026-12-28 用户确认 [F21 战斗伤害模型研究](f21-combat-damage-model-research.md)，待 F19 和 F20 工程验收完成后启动。F15 已验收模拟、真实路线采集、固定策略/seed、候选隔离及报告能力将作为研究基础；不重新实现战斗指令规则，不修改正式战斗数值或伤害模型，不将历史实验计数当作 F21 实验结果。正式模型或数值变更须另经用户决策。
