# F15 · 战斗模拟及数值平衡自动化观测

2026-12-28 · 设计与分批实施计划，尚未实现。前置 [F14](f14-story-conditions-and-variables.md) §9.11：代码基线 051a05367de1f00b081be8546d10808a902cd678，Main #764 FULL 719/719。正式 v22，综合版 chapter-01-integrated-01；第一章及 F11 玩家集中试玩仍暂缓。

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
| F15.01 单场模拟基础 | 实施候选，待两轮 FULL |
| F15.02 正式内容单场多样本 | 待实施 |
| F15.03 路线与候选对照 | 待实施 |
| F15.04 回归与报告归档 | 待实施 |


### 7.1 F15.01 实施边界

新增 engine-gdx 测试类路径 BattleSimulation（不依赖 GDX/GL，便于后续直接连接真实路线）。每次按不可变 Entry/Inventory/medicine 创建 BattleEngine，Random(seed)::nextInt 固定随机算法。用真实 BattleCommandSelection 收集整轮合法指令，记录输入、指令、RoundResult、初末战斗快照、实际消费、最终倒地人数；最大回合限制 1–1000，超过上限拒绝，正常到达上限且 ONGOING 单列 TIMEOUT。BASIC_V1 之外的 ESCAPE/ITEM/SKILL/WAIT_PROBE_V1 是隔离验收策略，不是玩家策略或优化建议。7 项新增回归覆盖种子、胜败、上限、逃跑许可、药品预留与消费、状态/MP、全 AI、无效输入；生产 JAR 隔离名单同步扩充。目标 726 项，实际以 CI XML 为准。未接正式内容或批量分析，未更改生产数值、资源和引擎。
