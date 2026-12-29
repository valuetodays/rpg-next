# F21 · 战斗伤害模型研究（F21.01–07 已验收）

以下是 2026-12-28 的计划基线，实际进度见 §5–6。用户明确授权将本计划写入正式文档，**F19、F20 全部工程验收完成后才启动实验；暂不修改正式战斗数值。** 现在仅归档研究计划，不新增引擎代码、实验、测试、配置或资产，不改变现有研发顺序。F21 原“复合武学”仅候选，保留于未排期能力池，不按旧编号并行实施。

## 1. 研究基线

本计划编写时 main 为 `4b3ea6c1d49f1317488a2049aa256e9ca4ca46be`，最近 FULL #811 160 XML、762/762（Core319、GDX443），正式内容 v22、综合试玩 chapter-01-integrated-01。计划拟定时 F19.01 PR #294 在研，提交本计划前已核查 PR #814 161 份 XML 772/772（Core329、GDX443）、旧 762 项保留、F15 205 条输出一致及范围审计通过并合并至 main cc884133772de04605327905b0d085df48a317e3；独立 Main #815 待验收。本计划不把 PR 结果冒充完整 F19 验收，不固定未来实验必须使用上述历史提交。启动时重新核查实际 main、F19/F20 验收记录、内容、现行属性/技能/防御及模拟工具。

[BattleEngine.damage](../../engine-core/src/main/java/com/valuetodays/rpgnext/core/battle/BattleEngine.java) 当前为减法型：
有效攻击 A + 武学固定威力 P − 目标有效防御 D，最小 1；目标防御时再按整数除 2，最小 1；实际 HP 扣除不超过剩余 HP。有效属性由现有成长、装备、永久增益、战斗 Buff/Debuff 生成。此处只描述当前直接伤害路径，不把它等同于中毒、治疗、复活等其他结算路径。

[F15 §7.15](f15-battle-simulation-and-balance.md) 已完成真实战斗模拟、真实路线 round-zero 快照、固定 seed、多策略及配对比较。现有模拟使用正式 BattleEngine/CommandSelection；基线与候选比较需保留这些契约，而不是另建不受实际指令限制的完整战斗系统。F15 历史 205 条统计输出及所有现有测试保留；实际启动重新下载精确 FULL XML 并核对。

## 2. 研究目标与非目标

- 比较基础公式在不同攻防差距、角色成长阶段、武学威力、HP 和 MP 约束下的分布与敏感性，尤其是减法型破防临界点及最低伤害集中现象。
- 分离公式影响与数值配置影响；先相同输入比较，再做明确标注的候选归一化对照、单因素扰动。测试小数舍入、边界、溢出、击杀浪费、实际 HP 扣除。
- 研究固定威力与攻击倍率组合、比例减伤的可行性；暴击、伤害随机浮动、命中/闪避、破防、抗性、护盾等只作为后续扩展候选，在基础模型可比较后按需要单独设计，不自动新增。
- 所有候选仅用于研究；不修改正式伤害公式、角色/敌人属性、等级成长、武学/装备/道具、奖励、战斗规则、正式内容及存档，不默认启用候选，不自动平衡，不引入新正式功能。若研究发现值得改变的模型或数值，必须提出独立产品决策及迁移计划，经用户确认后再实施，不能因实验结果自动迁移。
- 不做图片、美术、第二章、RC2 或其他既有延期项，不要求立即进行人工试玩、不关闭未验收反馈。

## 3. 候选公式与比较契约

A=有效攻击，D=目标有效防御，P=武学额外固定威力，m=武学攻击倍率，K=比例减伤常数（正值）。以下均为待研究的示例，不是正式数值；系数/范围实验开始再根据已加载输入制定并记录。

| 模型 ID | 防御前/后直接伤害候选（应用统一取整及下限前） | 观察重点 |
| --- | --- | --- |
| M0 | A + P − D | 当前基线，最低伤害及攻防临界点 |
| M1 | a × A + P − b × D（例如 a=1,b=0.5） | 加权减法，攻防收益可独立变化 |
| M2 | (A + P) × K / (K + D) | 比例减伤，防御持续生效且不会因 D≥A 直接归零 |
| M3 | (A + P)² / (A + P + D) | 攻防比值，随伤害基数改变抗防御能力（零分母显式处理） |
| M4 | m × A + P，再分别应用入选防御模型 | 单独研究倍率与固定威力的贡献，不与防御曲线变化混淆 |

实验先固定 m=1 及相同 P、相同有效属性与守住现行防御姿态、最小伤害、实际 HP 上限；再独立变化倍率。固定 P 并不意味着治疗等其他路径使用同一模型。统一定义零值、整数/定点运算或受控舍入、异常/上界；M0 必须逐项复现原引擎的整数结算与防御除半次序，无溢出或隐含浮点精度差异。公式应同时支持玩家和敌人相同机制，不借角色/剧情 ID 做硬编码修正。标明模型输入是未减伤基数、理论伤害还是实际 HP 损失；不得把过量伤害截断伪装成模型性能。比例减伤 K 等参数先预注册实验范围；可做同一参考攻防点等伤害标定再对照，不能用任选 K 直接宣布胜负。若出现同一公式的多参数版本，使用明确模型 ID/参数签名。

## 4. 分阶段实施

### F21.01 · 基线及纯公式实验

启动前确认 F19/F20 整体工程完成、CI 实证，以及正式内容只读。梳理 BattleEngine.damage、AttributeMath、SkillDefinition 等实际接口，明确哪些伤害路径纳入比较，生成当前 M0 的确定性黄金样本。实验仅测试/开发侧、独立于产品运行时，先做可复现攻防网格（真实属性范围及标注的合成极端值），检查非负、单调性（固定其他量、理论伤害）、边界/舍入、伤害下限覆盖率、属性扰动收益、参考点和过量伤害。保存每个输入、模型参数与输出，不凭一张曲线做结论。

### F21.02 · 真实输入及隔离战斗对照

复用 F15 实际外置包读取、合法路线快照及固定策略（如 BASIC_V1、TACTICAL_V1，实际版本以启动时核查为准）。若只读 M0 与原引擎无法一致，停止并修复实验，不宣称可比。公式实验不接入正式运行时；完整候选战斗若必须使用隔离内核或研究侧替换点，先单独设计并验证隔离、M0 trace 全等与合法行动契约，不复制一套漂移的战斗规则、不改生产默认路径。若不能可靠隔离或复现，保留纯公式结果并标为未开展完整战斗对照，而非伪造统计。

冻结同一场景的有效属性、装备、成长、技能、状态、背包、HP/MP、敌人、策略、回合上限和 seed，先仅改变伤害模型。候选不改正式资料或回写路线/存档。随后可开展独立攻防±10%等敏感性扰动、低/中/高成长合成夹具、固定威力/倍率、同参考点归一化参数对照，真实场景与合成始终分组。基线、候选逐场景/策略/seed 配对，明确随机流可能因行动差异改变；记录实际样本数、分母、终态、超时及执行错误，不把同源重复或多个模型共享 seed 当作独立玩家。日常 CI 使用有限确定性边界样本；大样本开发报告量在实际启动时定义。

### F21.03 · 指标、工程验收与保留产品决策

记录模型、参数、源提交、正式内容版本与输入来源、seed、策略、回合上限、可重现命令、报告路径/哈希、异常；导出逐样本及汇总 CSV/JSON、攻防曲线和差值。比较理论伤害/实际扣血、最低伤害比例、击杀回合 min/median/p95/max、胜败/逃跑/TIMEOUT、剩余 HP/MP、倒地人数、药品消耗、单位 MP 伤害、攻防属性变化敏感性，以及极端组合。所有样本必须计数自洽；重跑一致，不将超时删出分母，不将合成场景冒充实地路线。

工程验收重点为 M0 一致性、隔离、完整旧测试及可重复性、实际 XML、范围审计、required build 和精确 PR / 独立 Main CI；正式规则、配置及内容文件哈希不变，产品 JAR 无研究工具/候选暴露；F15 既有报告契约不弱化。实际人工战斗体验与工程证据区分。可提出普通/强敌/BOSS 的回合目标作为待讨论假设，不能预设为产品门禁或宣称行业标准；正式平衡仍需用户确认。

## 5. 状态

| 阶段 | 状态 |
| --- | --- |
| F21.00 计划归档 | 已在主线归档 |
| F21.01 纯公式实验 | 已验收，见 §7 |
| F21.02 真实输入配对实验 | 已验收，见 §9 |
| F21.03 报告及验收 | 已验收，见 §11 |
| F21.04 及补充实验 | 已验收，见 §13–15 |
| F21.05 节奏扫描 | 已验收，见 §16–17 |
| F21.05B 攻击力对照 | 已验收，见 §18–19 |
| F21.06 队伍与治疗 | 已验收，见 §20–21 |
| F21.07 多敌人 | 已验收，见 §22–23 |
| F21.08 连续遭遇 | 待验收，见 §24 |
| 正式战斗模型/数值调整 | 不在本计划研发授权范围；另行产品决策 |

F19、F20 已完成工程验收，F21.01 结果见 §7。复合武学、非线性任务状态、多阶段战斗等仍作为未排期候选，不因本计划自动实施。

## 6. F21.01 单次直接伤害预注册

2026-12-29。前置证据见 [F19.04](f18-f20-engine-capabilities.md) 和 [F20.04](f20-dynamic-obstacles.md) §23。输入基线 main `d58b665c5a1c3de8c8d33d40ed29ef5e9cfadde8`，Main CI #843 已核对 168 XML / 824 项，F15 205 行不变。正式内容 chapter-01-classified-v22 只读。

- 仅在 [DamageResearchTest](../../engine-gdx/src/test/java/com/valuetodays/rpgnext/gdx/DamageResearchTest.java) 运行。实际 BattleEngine.damage 先用 long 做差，至少 1，再按已生效的防御姿态整数除半且至少 1，最后按当前 HP 截断。AttributeMath.battle 在有效属性层先处理百分比与固定值并饱和到非负 int，实验直接使用有效值，不重复计算装备。仅普通攻击及 SkillDefinition.Effect.DAMAGE 纳入；治疗、复活、中毒和其他结算排除。
- v22 growth.json 与 encounters.json 的裸属性范围 A=5–16、D=1–6。取 A∈{5,8,10,14,16}，D∈{1,2,3,4,5,6,10,16}，末两档为合成高防。由正式技能表读取 P=6、7、12，另加普攻 0。HP=4 或 48，守势开/关。全因子 640 组均为合成输入，不是 640 场真实剧情战斗。
- 每组以更快玩家等待或防御，单敌普攻或施放唯一可用的单体直接伤害武学。固定随机源返回 0，核对 HP 差和 MP 消耗。黄金点 (10,0,3,48,否) 理论值 7；(10,6,3,4,是) 理论 6、实扣 4。额外覆盖全零、负输入与 int 上界。
- M0、M1_HALF_D (a=1,b=0.5)、M2_K7、M2_K14、M3、M4_M150_SUB (1.5A+P−D)。K=7 在 A=10、P=0、D=3 标定为 7，K=14 检查参数敏感性。M4 只改变攻击倍率，保留减法防御。向下取整后统一下限、防御和 HP 上限，M3 用 BigInteger 平方，基数为 0 时直接走下限。deltaA、deltaD、deltaP 分别为仅增加该项 1 点的理论伤害差。
- 可在仓库根目录执行 `./gradlew :engine-gdx:test --tests '*DamageResearchTest' --rerun-tasks`。在 test-reports 的 TEST-com.valuetodays.rpgnext.gdx.DamageResearchTest.xml 的 system-out 中，从 model,A,P 开始取 3840 行数据及表头，UTF-8、LF 含尾换行，核对 F21_GRID 的 SHA-256。按模型分组，最低伤害分母为该组全部 640 行，另按防御与否拆分；不要用实扣 1 代替理论下限。只为检验曲线，不据此推荐正式数值。完整路线、回合及胜率对照留 F21.02。

## 7. F21.01 单次命中实验结果

F21.01 [PR #307](https://github.com/valuetodays/rpg-next/pull/307) 已合并，精确 [PR CI #844](https://github.com/valuetodays/rpg-next/actions/runs/52426835137) 与独立 [Main CI #845](https://github.com/valuetodays/rpg-next/actions/runs/52427704183) 均 FULL SUCCESS，main `35a0754d7d1ba7dfd3d07f0d1bfd08f0fb28790b`。两轮各 169 XML、827/827（Core 370、GDX 457），零失败、错误、跳过，原 824 个测试标识全部保留，新增 3 项。PR/Main 标识一致，F15 共 205 条输出排序后与基线一致。plan、Windows 五阶段、scope audit、build 成功，errors=[]。两种路径的桌面验证均受 WGL/OpenGL 限制 BLOCKED_ENVIRONMENT，Unicode self-check PASS，未执行玩家验收。

base `d58b665c5a1c3de8c8d33d40ed29ef5e9cfadde8`，head `8ba67406dde95b1b7e60ef361245842ca498c5e2`，preview `ea972309864ddabed21d29591504ea91b1acd30e`。已下载并核对 SHA-256，按 XML / plan / audit / desktop 顺序，PR 18106155500 / 18104542617 / 18105037875 / 18106126015，Main 18105172736 / 18103394952 / 18104139836 / 18105896368。 [独立实证](https://github.com/valuetodays/rpg-next/pull/307#issuecomment-8170980469)。

### 数据核验

从两次实际 XML 分别提取 §6 所述 CSV，规范化 LF 后 SHA-256 均为 `5b5d31ee8899d8a1d209593f2e2800206eac8f99c5a4c881efb01f2361d3aa40`。每份 3840 个不同的模型与输入组合，独立整数复算每行理论伤害、实扣、过量及三种单属性增量，均一致。M0 实扣与真实引擎在 640/640 组一致。重复执行和两轮 CI 均不增加独立样本数。制品过期后可从上述工程提交按 §6 命令重建。

| 模型 | 理论伤害为 1 / 640 | 未防御为 1 / 320 | 防御为 1 / 320 | 超出剩余 HP / 640 | D 增加 1 后理论值不变 / 640 |
| --- | ---: | ---: | ---: | ---: | ---: |
| M0 | 86 | 38 | 48 | 227 | 212 |
| M1_HALF_D | 26 | 6 | 20 | 264 | 360 |
| M2_K7 | 26 | 2 | 24 | 211 | 288 |
| M2_K14 | 12 | 0 | 12 | 253 | 338 |
| M3 | 24 | 4 | 20 | 255 | 344 |
| M4_M150_SUB | 42 | 14 | 28 | 267 | 188 |

在参考点同为 7 的 M0 与 M2_K7 中，后者出现最低伤害的次数从 86 降至 26，同时防御增加 1 点却不改变理论伤害的次数从 212 增至 288。两种现象可以同时发生，持续比例减伤经过取整也会有平台。K 从 7 调至 14 后，过量命中从 211 增至 253。此处网格把低 HP、高防御等条件等权组合，理论值还按两个 HP 档重复采样，比例仅描述本表。不能据此判断常见遭遇的胜率、技能收益、实际体验或选定平衡方案。

### 边界与下一步

相对 F20.04，工程提交仅新增测试代码并更新文档，正式 BattleEngine、成长/技能/遭遇配置、综合试玩内容均未改动。未进行完整候选战斗、包内类清单专项审计或玩家验证。F21.02 先复用 F15 的真实战前快照及合法命令，单独核验隔离方案与 M0 完整 trace 一致性，再决定是否开展整场配对；F21.03 后续汇总。正式调整必须另行确认。

## 8. F21.02 隔离和配对协议

F21.02 候选。测试侧复用 F15 真实路线快照、命令选择与策略，仅在临时类加载器替换直接伤害。480 个 M0 完整报告全部相等后才进入五个候选；预计 170 XML / 828，待精确 PR 与独立 Main FULL 核验，正式公式、数值、剧情与资源不变。

基线 main `9889aef454405ee25f287dd0bc59dba46f80705c`，最近 FULL #845。仅 processTestResources 拷贝 BattleEngine.java 到测试资源。JDK 25 在 JUnit 临时目录编译此源码，直接伤害算术段要求精确唯一匹配，否则立即失败。保留 HP 扣减及其他战斗规则。临时加载器仅独立加载 BattleEngine、BattleCommandSelection 和 BattleSimulation 及其嵌套类。后两者直接使用已编译字节码。每次调用安装独立公式计数器，finally 清除。正式引擎无该字段，不使用产品开关。跨加载器按记录组件、枚举名称和集合重建数据。先验证 M0 的完整 Report 相等，覆盖初始状态、命令、每轮全部动作及状态、消耗、终态，再运行候选，关闭加载器后复跑原始基线。

- chapter-01-classified-v22，captureEachRoute 提取 8 条路线共 12 个已观测的路线与遭遇组合。未观测场景不伪造。从每份相同初始快照独立运行 BASIC_V1、TACTICAL_V1，seed 0–19，每场上限 128 回合。策略只从合法选项选取。不同战斗可能改变随机流消耗次序。
- 模型及参数沿用 §6，每个模型 480 场。TIMEOUT 保留，运行错误直接失败。CSV 中 hp、mp 是我方终态合计，items 是消耗件数，hits、floor、theoretical、loss 是双方直接命中次数、理论下限次数、理论伤害和实扣总和，排除中毒和治疗。原始引擎重跑不扩大分母。
- 仓库根目录执行 `./gradlew :engine-gdx:test --tests '*DamagePairTest' --rerun-tasks`。在 test-reports 的 TEST-com.valuetodays.rpgnext.gdx.DamagePairTest.xml 中读取 system-out 的 F21_PAIRS 及后续 CSV。场景 ID 包含路线、地图、事件和遭遇。统计用于本组输入的配对研究，不能推断实际玩家胜率或直接选定正式模型。

## 9. F21.02 实测

F21.02 [PR #309](https://github.com/valuetodays/rpg-next/pull/309) 已合并，[PR CI #848](https://github.com/valuetodays/rpg-next/actions/runs/52430233619) 和独立 [Main CI #849](https://github.com/valuetodays/rpg-next/actions/runs/52431026229) FULL SUCCESS。main `5410eb9828ab09a86567e50ff801347a2a739889`，两轮各 170 XML / 828/828（Core 370、GDX 458），零失败、错误及跳过，原测试标识全部保留，F15 205 行排序后相同。plan、五阶段、audit、build 成功，errors=[]。桌面 WGL/OpenGL BLOCKED_ENVIRONMENT，Unicode self-check PASS，未进行玩家验收。

base `9889aef454405ee25f287dd0bc59dba46f80705c`，head `f9e33217d90185b2ac51b269a11306b443b95d9f`，preview `ae40d4433e4ea2c30ce3acd79c8cb9727d235e90`。已核对 SHA-256，按 XML / plan / audit / desktop 顺序，PR 18107310584 / 18105253831 / 18105184878 / 18107195881，Main 18106028545 / 18107275835 / 18105344876 / 18105219971。

两轮 M0 报告均为 480/480 全等，随后六种模型/参数共 2880 行，原始 CSV SHA-256（UTF-8 LF）均为 `b643bcd41eda859bdd614cd00f7edb94adfbe6b664ab0b4124c89aaf5e1b6245`。仅 kite_robbery 与 chapter_hired 两种遭遇。全部胜利，未出现最低直接伤害。M2_K7 有 200/480 场多用一至两回合；M4_M150_SUB 有 400/480 场少用一至两回合。M3 的本次输出指标逐行与 M0 相同，不能推断公式等价。F21.03 保留原列再追加指标。

## 10. F21.03 报告协议

F21.03 候选：按战前输入去重，补充伤害武学 MP 与实扣统计、CSV/JSON 导出、直接伤害曲线数据及生产 GDX JAR 隔离检查。预计 170 XML / 829，待精确 PR 和独立 Main FULL、制品复算。保持正式公式、内容和所有延期项不变。

在仓库根目录用 Python 3.10+ 执行 `python tools/f21_damage_report.py test-reports.zip out-f21 <完整源码提交SHA>`。输入为 F21.03 的 Actions 原始 test-reports 制品；输出目录必须尚未存在。提交号由调用者按 GitHub 制品元数据核对后提供。脚本见[导出器](../../tools/f21_damage_report.py)。

- samples.csv 按场景、策略、seed 对齐 M0，给出候选减基线的差值。inputId 对 Scenario 仅去掉场景名，按 entries、bag、medicines 和 escapeChance 的完整值分组。summary.csv 和 report.json 分别按全路线和每组字典序首个场景汇总，胜利回合只用胜场、p95 用最近秩，终态计数保留全部场次。HP/MP、倒地人数和消耗为合计。单位 MP 伤害只统计我方成功的 DAMAGE 武学，按所有目标实扣之和除以该类施法 MP 总消耗；分母为零时留空。
- curves.csv 保留 §6 的合成网格及单点增量，增加相对 M0 的理论伤害差。与真实路线样本分别计数。生产 verifyPlaytestIsolation 增加测试资源路径、研究类及其嵌套类检查。

## 11. F21.03 结果与研究结论

F21.03 [PR #310](https://github.com/valuetodays/rpg-next/pull/310) 已合并，[PR CI #850](https://github.com/valuetodays/rpg-next/actions/runs/52432036782) 和独立 [Main CI #851](https://github.com/valuetodays/rpg-next/actions/runs/52432874947) FULL SUCCESS。main `696211cf540c4682beb5b472a2eb50e49626885c`，两轮各 170 XML / 829/829（Core 370、GDX 459），零失败、错误及跳过，原测试标识全部保留，F15 205 行排序后相同。plan、五阶段、audit、build 成功，errors=[]。桌面 WGL/OpenGL BLOCKED_ENVIRONMENT，Unicode self-check PASS，未进行玩家验收。

base `5410eb9828ab09a86567e50ff801347a2a739889`，head `0c3cbbbee8b06948d4415a5fbb2134a004adb1ca`，preview `c4fb1b4ccaea56f5ad24c190eca8bd8408d642ea`。已核对 SHA-256，按 XML / plan / audit / desktop 顺序，PR 18107148895 / 18107103656 / 18106753769 / 18108271011，Main 18108380884 / 18107352451 / 18108056984 / 18106913430。

### 可复核范围

两轮 Windows 日志均有 verifyPlaytestIsolation 和 PLAYTEST_ISOLATION_PASS。对比 F20.04 至本次工程提交，未改正式 Java 源码、资源、成长、技能、装备、战斗配置及存档。正式引擎不含研究字段，GDX 产品 JAR 检查未发现研究类或临时源码。导出的原 14 列逐行与 #849 一致。脚本在两份实际 XML 制品上各执行两次，重复输出一致，跨提交只有 JSON 的 source 值不同。旧版 #849 输入缺少新增列，导出器拒绝。

8 条路线实际只覆盖 kite_robbery、chapter_hired。12 个场景按完整战前输入归为 5 组，分别出现 4、3、3、1、1 次。同一输入、策略、模型和 seed 的输出指标一致。以下采用去重口径，每行 5 组 × 20 seed = 100 场，合计 1200 场。全部胜利，失败、逃跑、超时、执行错误均为零，双方理论直接伤害为 1 的命中为零。不能把同源输入视为独立玩家。

回合列为最小/中位/p95/最大。Δ 为相对同策略 M0 的平均回合差。倒地指终态倒地人数合计；药品、终态我方 HP/MP、双方理论伤害与实扣均为各行合计。末列为我方伤害武学实扣总和除以对应 MP 消耗，未施放时为 —。

| 模型 | 策略 | 胜利回合 | Δ | 倒地 | 药品 | HP/MP | 理论/实扣 | 每 MP |
| --- | --- | --- | ---: | ---: | ---: | --- | --- | ---: |
| M0 | BASIC_V1 | 2/5.0/5/5 | 0 | 0 | 0 | 6166/2880 | 6054/5674 | — |
| M0 | TACTICAL_V1 | 2/4.0/5/5 | 0 | 0 | 30 | 6811/2160 | 6639/5509 | 3.625 |
| M1_HALF_D | BASIC_V1 | 2/5.0/5/5 | 0 | 3 | 0 | 5829/2880 | 6469/6011 | — |
| M1_HALF_D | TACTICAL_V1 | 2/4.0/5/5 | 0 | 0 | 30 | 6561/2310 | 6299/5819 | 4.702 |
| M2_K7 | BASIC_V1 | 2/6.0/7/7 | 0.72 | 12 | 0 | 5536/2880 | 6538/6304 | — |
| M2_K7 | TACTICAL_V1 | 2/4.5/5/5 | 0.2 | 0 | 30 | 6701/2040 | 6849/5619 | 3.012 |
| M2_K14 | BASIC_V1 | 2/5.0/5/5 | 0 | 3 | 0 | 5829/2880 | 6226/6011 | — |
| M2_K14 | TACTICAL_V1 | 2/4.0/5/5 | 0 | 0 | 30 | 6561/2100 | 6979/5819 | 3.282 |
| M3 | BASIC_V1 | 2/5.0/5/5 | 0 | 0 | 0 | 6166/2880 | 6054/5674 | — |
| M3 | TACTICAL_V1 | 2/4.0/5/5 | 0 | 0 | 30 | 6811/2160 | 6639/5509 | 3.625 |
| M4_M150_SUB | BASIC_V1 | 2/4.0/4/4 | -0.6 | 9 | 0 | 5521/2880 | 6939/6319 | — |
| M4_M150_SUB | TACTICAL_V1 | 1/3.0/3/3 | -1.3 | 0 | 0 | 6740/2400 | 5520/5100 | 6.125 |

### 解释和决定

- M0 的合成网格有 86/640 个理论下限样本，但当前两种遭遇未观测到该现象。高防御边界的潜在问题不能直接解释当前第一章体验。
- M2_K7 在 BASIC_V1 平均增加 0.72 回合，终态倒地由 0 增至 12 人次。M4 在该策略下平均缩短 0.60 回合，倒地却增至 9 人次。在 TACTICAL_V1 下 M4 缩短 1.30 回合，药品消耗由 30 降至 0。策略影响明显，不能只按战斗长短或胜率选模型。
- M3 与 M0 在本批输出指标相同，但合成网格已证明两者并非普遍等价。现有样本不足以支持迁移。建议保留 M0。未估计真实玩家胜率，未实施正式平衡改动。如需进一步研究，可独立设计高防、低 MP 和成长差距压力场景，另行标注合成输入。

### 重现证据

从 [Main #851 test-reports](https://github.com/valuetodays/rpg-next/actions/runs/52432874947/artifacts/18108380884) 取得 ZIP，按 §10 使用源提交 `696211cf540c4682beb5b472a2eb50e49626885c`。若制品已过期，在该提交执行 `./gradlew :engine-gdx:test --tests '*DamageResearchTest' --tests '*DamagePairTest' --rerun-tasks`，将 engine-gdx/build/test-results/test 下两个对应 XML 打包为 ZIP 后导出。

| 文件 | Main SHA-256 |
| --- | --- |
| samples.csv | `547cccac6f9150ffb1b7f793d08099656b3f79f71f9f5f13f2f500be66c78ab2` |
| curves.csv | `9d2e4336cba1dfc3f89b525542adae1e4220a7fb7567a3cb7c4652c7a7bfddcf` |
| summary.csv | `9fb02144775954930a5b8faf11b8ceac582ddf03441eb647b89893fd739db8ee` |
| report.json | `b47e0ba577b1e5a327ab2e153582f5b4a52c3759c3adbefb339a0210a13389e1` |

## 12. F21.04 合成压力实验预注册

F21.04 候选。对主角三级成长、四种装备、四档 MP 和两档敌攻、五档敌防执行隔离单挑，960 组 M0 报告全等后比较六个模型/参数。新增 2 项 GDX，预计 171 XML / 831，待精确 PR 与独立 Main FULL。合成压力实验单独计数，维持正式 M0、数值、剧情、图片及延期项不变。

- 基线 `6a4fdf35fac7341da13da26930aa41f0cdfc3117`，最近 FULL #851。复用 v22 的 heroGrowth、技能和装备，通过 CharacterState.start、equip、restoredAtCamp 产生等级 1/2/3 的无装备、青锋剑、布衣和双装备样本。满 HP，MP 取 0、2、3 或本级满值，覆盖首个伤害武学消耗阈值。等级变化包含成长链的 HP、速度和武学变化，不能单独归因于攻击。
- 合成单敌 HP 60，速度 9，攻击 6 或 12，防御 3、10、14、20 或 30，无技能、无药品、不可逃跑。等级差在固定敌方属性下以主角成长阶段比较，敌方无虚构等级。480 个场景各运行 BASIC_V1、TACTICAL_V1，单一目标固定 seed 0，不用重复种子扩大样本。回合上限 32，未决保留 TIMEOUT。场景等权，与 §11 分开。
- [测试](../../engine-gdx/src/test/java/com/valuetodays/rpgnext/gdx/DamageStressTest.java) 复用 §8 真实命令及隔离内核，先验证全部 M0 逐回合一致，候选后原始引擎再跑。每模型 960 场，共 5760 行。记录双方理论直接伤害下限次数、实扣、我方终态 HP/MP 和伤害武学消耗。对同一场景与策略，用候选胜而 M0 未胜、M0 胜而候选未胜分别统计收益和退步。防御或装备效应仅在其他输入相同时比较。
- 在仓库根目录执行 `./gradlew :engine-gdx:test --tests '*DamageStressTest' --rerun-tasks`，将对应 XML 打包或直接用 CI 的 test-reports.zip。执行 `python tools/f21_stress_report.py test-reports.zip out-stress`（Python 3.10+，新输出目录）。[导出器](../../tools/f21_stress_report.py) 检查完整笛卡尔积、MP 守恒与低 MP 对照，输出 duels.csv、summary.csv 和 SHA-256。

## 13. F21.04 原始 32 回合结果

F21.04 [PR #312](https://github.com/valuetodays/rpg-next/pull/312) 已合并，[PR CI #855](https://github.com/valuetodays/rpg-next/actions/runs/52439299642) 和独立 [Main CI #856](https://github.com/valuetodays/rpg-next/actions/runs/52439906007) FULL SUCCESS。main `f339ca69ce378b212ff6cfb6496335beb9493384`，两轮各 171 XML / 831/831（Core 370、GDX 461），零失败、错误及跳过，原测试标识全部保留，F15 205 行排序后相同，F21.01、F21.03 XML 统计输出不变。plan、五阶段、audit、build 和生产 GDX JAR 隔离检查通过，errors=[]。桌面 WGL/OpenGL BLOCKED_ENVIRONMENT，Unicode self-check PASS，未进行玩家验收。

base `6a4fdf35fac7341da13da26930aa41f0cdfc3117`，head `ea17fa547c6943ae96bfb136d090a13b731c10f0`，preview `8f129e5b0f24bb197a9fcaa871ac6096e6ad17e3`。已核对 SHA-256，按 XML / plan / audit / desktop 顺序，PR 18109548343 / 18109794077 / 18109942737 / 18109223936，Main 18110488823 / 18110457115 / 18110349278 / 18110109850。

两轮 duels.csv SHA-256 均为 `4f57e0e8695a023f9b3d178946d3370d435a66de43f069d0c771b518fdd26d71`，summary.csv 均为 `21c529b677a3dab46a294116b92f63850e9079bb7f35a7e457b2099bf91b3f5e`。以下新增胜场、失去胜场均以同输入 M0 是否在 32 回合内获胜为准。双方直接伤害合计，不含治疗。未决不等于失败。

| 模型 | 策略 | 场次 | 胜 | 负 | 未决 | 新增胜场 | 失去胜场 | 最低伤害 | 命中 |
| --- | --- | ---: | ---: | ---: | ---: | ---: | ---: | ---: | ---: |
| M0 | BASIC_V1 | 480 | 128 | 256 | 96 | 0 | 0 | 8924 | 13480 |
| M0 | TACTICAL_V1 | 480 | 140 | 247 | 93 | 0 | 0 | 8605 | 13040 |
| M1_HALF_D | BASIC_V1 | 480 | 208 | 272 | 0 | 88 | 8 | 1264 | 8096 |
| M1_HALF_D | TACTICAL_V1 | 480 | 245 | 235 | 0 | 109 | 4 | 1115 | 7511 |
| M2_K7 | BASIC_V1 | 480 | 172 | 308 | 0 | 52 | 8 | 164 | 9916 |
| M2_K7 | TACTICAL_V1 | 480 | 187 | 293 | 0 | 54 | 7 | 144 | 9647 |
| M2_K14 | BASIC_V1 | 480 | 252 | 228 | 0 | 124 | 0 | 0 | 7756 |
| M2_K14 | TACTICAL_V1 | 480 | 269 | 211 | 0 | 129 | 0 | 0 | 7371 |
| M3 | BASIC_V1 | 480 | 252 | 228 | 0 | 128 | 4 | 0 | 7996 |
| M3 | TACTICAL_V1 | 480 | 282 | 198 | 0 | 144 | 2 | 0 | 7362 |
| M4_M150_SUB | BASIC_V1 | 480 | 176 | 304 | 0 | 48 | 0 | 1768 | 6632 |
| M4_M150_SUB | TACTICAL_V1 | 480 | 198 | 282 | 0 | 58 | 0 | 1601 | 6328 |

## 14. F21.04B 回合上限敏感性

F21.04B 候选。原 32 回合下 M0 有 189/960 场未决，保留全部原样本并在相同输入下重跑这 189 场至最多 128 回合，核对前 32 回合完整命令及结果，另验完整隔离 M0。新增一项 GDX，预计 172 XML / 832，待精确 PR 和独立 Main FULL。正式 M0、数值、剧情、图片及延期项均不变。

全部未决样本的敌攻均为 6。此项是观察结果后的补充分析。已终结的对局无需延长，保留原终态。延长样本不得增加分母。使用 §12 命令时追加 `--tests '*DamageHorizonTest'`，将两份 XML 一起打包。导出器按 scenario、policy、seed、model、inputId 精确核对未决集合，输出 extended.csv 和 paired128.csv，原始两份 CSV 保留。

## 15. F21.04B 延长观察及结论

F21.04B [PR #313](https://github.com/valuetodays/rpg-next/pull/313) 已合并，[PR CI #857](https://github.com/valuetodays/rpg-next/actions/runs/52440907439) 和独立 [Main CI #858](https://github.com/valuetodays/rpg-next/actions/runs/52441754061) FULL SUCCESS。main `783b8b9c40c9df747976768fd22d9c3a9203dd5d`，两轮各 172 XML / 832/832（Core 370、GDX 462），零失败、错误及跳过，原测试标识全部保留，F15 205 行排序后相同，F21.01、F21.03 XML 统计输出不变。plan、五阶段、audit、build 和生产 GDX JAR 隔离检查通过，errors=[]。桌面 WGL/OpenGL BLOCKED_ENVIRONMENT，Unicode self-check PASS，未进行玩家验收。

base `f339ca69ce378b212ff6cfb6496335beb9493384`，head `1968258f95e34ebcc5a61a6891429345ddfdb66a`，preview `2ee029fca68b8d9794d7678b1b2092c02866c6c1`。已核对 SHA-256，按 XML / plan / audit / desktop 顺序，PR 18110338698 / 18111601225 / 18112255223 / 18112190238，Main 18110793665 / 18112495167 / 18111123903 / 18111054745。

原 32 回合数据的两份 CSV 与 §13 逐字节相同。原 189 个未决匹配 189 次延长，全部前 32 回合指令及结果一致，延长后的隔离 M0 与正式引擎报告也相同。所有未决在第 36–60 回合结束，BASIC_V1 新确认 40 胜、56 负，TACTICAL_V1 新确认 44 胜、49 负。将这 84 胜补回后，M0 在合成网格中的总胜场为 352。没有未决、逃跑或执行错误。

### 配对结果

每行 960 场，含两个策略。新增胜场指同输入下 M0 负、候选胜，失去胜场反之。最长和平均回合均计入败局。候选均在 32 回合内结束，无需重跑。

| 模型 | 胜 | 负 | 新增胜场 | 失去胜场 | 平均回合 | 最长回合 |
| --- | ---: | ---: | ---: | ---: | ---: | ---: |
| M0 | 352 | 608 | 0 | 0 | 18.32 | 60 |
| M1_HALF_D | 453 | 507 | 135 | 34 | 8.36 | 31 |
| M2_K7 | 359 | 601 | 38 | 31 | 10.38 | 21 |
| M2_K14 | 521 | 439 | 169 | 0 | 8.15 | 15 |
| M3 | 534 | 426 | 188 | 6 | 8.28 | 18 |
| M4_M150_SUB | 374 | 586 | 70 | 48 | 6.94 | 31 |

### M0 的敏感性

- 防御 3、10、14、20、30 时各 192 场，胜场为 171、79、38、32、32。防御 20、30 两档在 32 回合时均无胜场，延长后各有 32 胜。高防下的耗时对结论影响很大。
- 主角等级 1、2、3 各 320 场，胜场分别为 61、79、212。这里包含 HP、属性及技能的综合成长效应。无装备、仅剑、仅布衣、两件各 240 场，依次为 67、98、78、109 胜。
- TACTICAL_V1 的 0、2、3、满 MP 各 120 场，依次为 42、42、44、56 胜。0 和 2 均不足以使用第一招。达到 3 点施放门槛并不保证翻盘。BASIC_V1 不依赖 MP，保留重复对照以验证该不变量。
- M3 胜场最多；M2_K14 在此网格内保留 M0 全部胜局且最长仅 15 回合。但 §11 的真实路线中，M2_K14 在基础策略下增加倒地人次。胜场更多或结束更快并不能确定玩家体验。这里固定单敌、先手、无药品，重复战况不是独立玩家样本。建议正式版本继续保留 M0。如要变更，先确定期望战斗节奏和容许的难度变化，再独立决策。

### 复现

[Main #858 制品](https://github.com/valuetodays/rpg-next/actions/runs/52441754061/artifacts/18110793665) 可按 §12 导出。过期后在本节 main 提交执行 `./gradlew :engine-gdx:test --tests '*DamageStressTest' --tests '*DamageHorizonTest' --rerun-tasks`，按 §14 打包。两轮四份 CSV 均逐字节相同。extended.csv 的 SHA-256 为 `50727298c51c5e08c0e15560ff974e9d51e82f75e05f7a04856522b60666fe91`，paired128.csv 为 `0e3b3c5d87ec3990387b902c1bde67ab618fca19d33be1895a9a7b6755e4fad3`。

## 16. F21.05 节奏实验预注册

F21.05 战斗节奏候选。正式 M0 下扫描 120 个组合、24000 次合成单挑，复用真实成长、装备和合法命令，单独导出真实路线统计。新增 2 项 GDX，预计 173 XML / 834，待精确 PR 与独立 Main FULL。目标区间均为研究假设，未修改正式公式、数值、剧情、图片或延期项。

输入基线 main `ee978ef4e2a9b6a0976bfbc0cedeefef51e9d729`，最近 FULL #858。问题是固定敌方攻防、速度和主角配置后，哪些敌人 HP 能让玩家在给定回合区间内取胜。以较短、适中、较长的三个观察窗检验成长跨度。它们没有行业标准或玩家验收含义，也不为正式敌人新增类别。

| 假设 | 单敌配置 | 回合窗口 | 原 HP | 攻/防/速 |
| --- | --- | --- | ---: | --- |
| 普通 | ambush | 2–3 | 23 | 8/2/6 |
| 精英 | cellar_guard | 4–6 | 38 | 9/3/8 |
| BOSS | boss | 7–10 | 100 | 16/4/11 |

- [测试](../../engine-gdx/src/test/java/com/valuetodays/rpgnext/gdx/BattleTempoTest.java) 使用 v22 实际配置，敌方仅改变 HP。先核对原 HP 重建的 Entry 和原始报告一致。主角为满 HP/MP 的 1–3 级，装备沿用 §12 四档，无药品、无伙伴、不可逃跑，单目标固定 seed 0，上限 128 回合。未模拟取得装备或剧情过程。每组 HP 从 1 到 200 逐点运行，胜利且处于窗口才计入；无符合点的首尾列记 0。结果受扫描范围限制。
- BASIC 和 TACTICAL 沿用 BASIC_V1 和 TACTICAL_V1。2、3 级增加两组技能列表隔离对照，SLASH_ONLY 只允许清风剑，WIND_ONLY 只允许流云剑，均用 TACTICAL_V1，MP 不足时按原策略选招。仅改变测试副本。原 HP 的 slashCommands、windCommands 为提交指令数，spentMP 为实际 MP 差值，未执行的指令不能算成功施放。
- F15 真实路线不套用上述区间。取同轮 F21.03 的 M0 样本，按 §10 去重并保留两种策略和 20 个 seed。单独统计真实遭遇回合。不能据此推断合成单挑的玩家体验。
- 运行 `./gradlew :engine-gdx:test --tests '*BattleTempoTest' --tests '*DamagePairTest' --rerun-tasks`，打包两份 XML 或直接用 Actions test-reports.zip。执行 `python tools/f21_tempo_report.py test-reports.zip out-tempo`（Python 3.10+，目录须不存在）。[导出器](../../tools/f21_tempo_report.py) 校验各点结果、区间和覆盖率，输出 windows.csv、scan.csv、routes-m0.csv。

## 17. F21.05 节奏扫描结果

F21.05 [PR #315](https://github.com/valuetodays/rpg-next/pull/315) 已合并，[PR CI #861](https://github.com/valuetodays/rpg-next/actions/runs/52446055975) 和独立 [Main CI #862](https://github.com/valuetodays/rpg-next/actions/runs/52446980421) FULL SUCCESS。main 460b848901251c097f2301eb327c073af5339561，两轮各 173 XML / 834/834（Core 370、GDX 464），零失败、错误及跳过，原测试标识全部保留，F15 205 行排序后相同，F21 旧实验统计输出不变。plan、五阶段、audit、build 和生产 GDX JAR 隔离检查通过，errors=[]。桌面 WGL/OpenGL BLOCKED_ENVIRONMENT，Unicode self-check PASS，未进行玩家验收。

base ee978ef4e2a9b6a0976bfbc0cedeefef51e9d729，head e016fe93b2784911aca58cac3b0a0a2ade5d2e68，preview 0e0f2fa21a47ad49884df6177a910989e95ae2f0。已核对 SHA-256，按 XML / plan / audit / desktop 顺序，PR 18113331959 / 18112373788 / 18112909986 / 18113796128，Main 18114581625 / 18113911754 / 18113727104 / 18112534976。

两轮导出逐字节一致。windows.csv、scan.csv、routes-m0.csv 的 SHA-256 依次为

```text
bb4cdcacdf9bb716b3559b6bfa8a722e9ea60ae443be413a5452128821993e12
1b7ef7e9a1d6a80c98b162204fe3601a0d7fa27049a9aa20d96741a265dffb7f
703915fa347032230536b46b3af6076b83c42e0beac79ce23bef648496eb3b03
```

每种敌人取 3 等级 × 4 装备 × 2 常规策略。对每个 HP 统计窗口内取胜的配置数，取最大值。配置等权，比例不代表玩家胜率。

| 单敌 | 原 HP 命中 | 最优固定 HP 命中 | 达到最大值的 HP |
| --- | ---: | ---: | --- |
| ambush | 24/24 | 24/24 | 23、24 |
| cellar_guard | 10/24 | 18/24 | 55–60、64–66 |
| boss | 0/24 | 1/24 | 61–70、79–91、103–112、121–133 |

cellar_guard 原 HP 的 10 组均为 BASIC。boss 原 HP 下 20 负、4 胜（5–6 回合）。只有 3 级穿护甲的四种常规配置能在扫描范围内找到窗口，四段区间按表中顺序分别对应 COAT 普攻、BOTH 普攻、COAT 战术、BOTH 战术。另看隔离策略，3 级仅护甲时，原 HP 战术策略提交 6 次清风剑，消耗 18 MP，第 6 回合胜。仅允许流云剑时提交 3 次，消耗 15 MP，第 7 回合胜。这不代表更长战斗更好。

去重后的真实路线 M0 共 200 场，均胜。kite_robbery 两策略各 40 场均为 2 回合。chapter_hired 普攻 60 场均为 5 回合，战术各 30 场为 4、5 回合。没有真实路线的 boss 样本。

## 18. F21.05B 攻击力对照

[对照测试](../../engine-gdx/src/test/java/com/valuetodays/rpgnext/gdx/BossTempoTest.java) 保持 §16 的 boss 单挑条件，仅取常规 24 组。敌方攻击设为 8、10、12、14、16，各自逐点扫描 HP 1–200。记录原 HP 胜负、能在任一 HP 命中窗口的配置数和单个固定 HP 的最大覆盖数。另统计第 7 回合前已落败的配置，区分过早取胜与无法坚持。攻击力取值仅为实验对照。

§16 的 Gradle 命令追加 `--tests '*BossTempoTest'`，打包三份 XML。导出命令追加 `--boss`，会强制检查 120 组输入、24000 个结果，攻击 16 对照的整行数据含逐点轨迹必须与 §16 相同。另输出 boss-windows.csv 和 boss-scan.csv。

## 19. F21.05B 结果和工程验收

F21.05B [PR #316](https://github.com/valuetodays/rpg-next/pull/316) 已合并，[PR CI #863](https://github.com/valuetodays/rpg-next/actions/runs/52448104801) 和独立 [Main CI #864](https://github.com/valuetodays/rpg-next/actions/runs/52448966765) FULL SUCCESS。main `a989fb7d23227530a0081e9d4371a81cf1eb5c38`，每轮 174 XML、835/835（Core 370、GDX 465），零失败、错误及跳过。保留 #862 全部 834 个测试标识，F15 205 行排序后相同，既有 F21 实验输出不变。plan、五阶段、audit、build 和生产 JAR 隔离检查通过，errors=[]。Unicode 自检通过，桌面启动因 WGL/OpenGL 不可用而 BLOCKED_ENVIRONMENT，未进行玩家验收。

F21.05B 仅为合成单挑研究，见 F21 §19。五档攻击和 HP 1–200 中，同一组敌方参数最多让 13/24 组配置在第 7–10 回合取胜。保留正式 M0、数值、v22 和综合试玩版，任何正式调整需另行决策。

| 敌方攻击 | HP 100 胜 / 负 | 其中第 7 回合前落败 | HP 100 窗口内胜 | 各自可选 HP 时命中 | 共用一个 HP 时最多命中 |
| ---: | ---: | ---: | ---: | ---: | ---: |
| 16 | 4 / 20 | 18 | 0 | 4 | 1 |
| 14 | 5 / 19 | 16 | 1 | 8 | 3 |
| 12 | 8 / 16 | 8 | 4 | 12 | 6 |
| 10 | 13 / 11 | 0 | 8 | 20 | 10 |
| 8 | 19 / 5 | 0 | 10 | 24 | 13 |

各行分母 24，全扫描无超时。原攻击 16 的 4800 个结果与 §17 常规配置逐点相同。HP 100 时每档都有 4 组在第 7 回合前取胜。攻击 8 时另有 5 组在第 10 回合后获胜，5 组落败。降低敌方攻击减少了早败，但不同输出能力对应的 HP 区间仍有差异。攻击 8、HP 89 或 90 达到本次扫描的最大覆盖。该结果受等级、装备、策略和单人无药假设限制，不能据此设定正式 BOSS 参数。真实路线未覆盖这场战斗。

base 460b848901251c097f2301eb327c073af5339561，head 9002766518393fa8b6e7c500544d8bc6ddea0df8，preview 6bbd8716c77439ee0afbe2c392783addb4fb7014。按 XML / plan / audit / desktop 顺序，PR 18113817894 / 18113647678 / 18113744872 / 18115011285，Main 18113733403 / 18115030707 / 18113584063 / 18115101146。已核对归档 SHA-256。两轮五份 CSV 逐字节相同，前三份哈希同 §17。

```text
ecd599e83fcefbc9c6fb1ad389579cebd0a0e11bd5d96be0cd5f4c0bbec9e95b  boss-windows.csv
86d27646cd590942258592ee2a403dd415a720587a9003e99c82af056df10ac0  boss-scan.csv
```

## 20. F21.06 队伍与治疗

F21.06 合成队伍对照。新增 1 项 GDX 测试，预计 175 XML、836 项，等待精确 PR 和独立 Main FULL。沿用 v22、M0 与 F15 合法指令，不改变正式剧情、战斗数值或试玩版。

[PartyTempoTest](../../engine-gdx/src/test/java/com/valuetodays/rpgnext/gdx/PartyTempoTest.java) 从 §19 的原始 boss（HP 100、攻击 16）出发。主角 1–3 级、四档装备、零或满 MP。单人、加 1 级柳清禾、再加 2 级陆衡。伙伴使用初始成长、满 HP、无装备。禁用道具和逃跑。沿用 BASIC_V1 与 TACTICAL_V1，seed 0–19，128 回合上限。合成场景不代表剧情可达性。

- 单人只跑 OFF。双人与三人各跑四档。OFF 保留柳清禾满 MP，仅从测试副本移除回春术。BELOW、ONE、FULL 保留技能，起始 MP 分别为 3、4、18。OFF 与 FULL 隔离治疗可用性，BELOW 与 ONE 检验首次施放边界。主角 MP 对照固定其余条件。新增伙伴同时改变输出和受击分布，不能把全部差异归给治疗。
- 3 × 4 × 2 × (1 + 4 + 4) × 2 × 20 = 8640 行。每行重跑并比较完整报告，重跑不计样本。统计提交的治疗指令、实际执行次数、实际恢复量、全队总 MP 消耗、倒地人数和回合，按已执行技能成本核对 MP 差额。相同 seed 不保证不同策略的随机调用顺序相同。
- 执行 `./gradlew :engine-gdx:test --tests '*PartyTempoTest' --rerun-tasks`，读取对应 JUnit XML 的 system-out 中 F21_PARTY 后的 CSV。按等级、装备、主角 MP、策略及 seed 配对比较。统计窗口沿用 §16，仅作观察。

## 21. F21.06 实测与验收

F21.06 [PR #318](https://github.com/valuetodays/rpg-next/pull/318) 已合并，[PR CI #867](https://github.com/valuetodays/rpg-next/actions/runs/52451652874) 和独立 [Main CI #868](https://github.com/valuetodays/rpg-next/actions/runs/52452439103) FULL SUCCESS。main `fb69f0af3b89ff8217a0b6e59b65b3a6dce029f5`，每轮 175 XML、836/836（Core 370、GDX 466），零失败、错误及跳过。保留原 835 个测试标识，F15 205 行排序后相同，六份既有 F21 实验输出不变。plan、五阶段、audit、build 和生产 JAR 隔离检查通过，errors=[]。Unicode 自检通过，桌面启动因 WGL/OpenGL 缺失而 BLOCKED_ENVIRONMENT，未进行玩家验收。

F21 §21 已归档 8640 组隔离对照。双人组治疗改善胜负，三人组主要减少倒地。正式 M0、v22、综合试玩版及战斗数值不变，正式调整需另行决策。

每行 480 场，含主角零和满 MP 各 240 场。下表仅取 TACTICAL_V1。倒地为终局倒地人数之和，MP 为全队总消耗。所有 8640 场均无超时。BELOW 与 OFF 在相同输入下各输出指标逐行相同。BASIC_V1 各治疗档指标也相同，单、双、三人分别胜 0、120、480 场。

| 队伍 | 治疗 | 胜 | 第 7–10 回合胜 | 倒地 | 指令 / 实施 | 实际回血 | MP |
| --- | --- | ---: | ---: | ---: | ---: | ---: | ---: |
| 单 | OFF | 80 | 0 | 400 | 0 / 0 | 0 | 3120 |
| 双 | OFF | 176 | 96 | 735 | 0 / 0 | 0 | 3240 |
| 双 | ONE | 223 | 143 | 640 | 476 / 464 | 7424 | 5096 |
| 双 | FULL | 363 | 240 | 289 | 1684 / 1608 | 25728 | 9672 |
| 三 | OFF | 480 | 10 | 96 | 0 / 0 | 0 | 7074 |
| 三 | ONE | 480 | 5 | 50 | 281 / 256 | 4096 | 8104 |
| 三 | FULL | 480 | 7 | 0 | 401 / 372 | 5952 | 8568 |

- 双人 OFF → FULL 配对有 187 场败转胜，0 场胜转败。FULL 的 363 胜中，80 场早于第 7 回合、43 场晚于第 10 回合。主角零 / 满 MP 时分别胜 145 / 240、218 / 240，平均战斗时长（含败局）分别为 10.58、7.88 回合。76 条治疗指令未实际施放，不能按指令数扣费。
- 三人 OFF 有 95 场终局存在倒地，FULL 无倒地。FULL 有 473 场早于第 7 回合获胜。主角零 / 满 MP 均全胜，平均时长分别为 5.20、3.83 回合。仅看胜率会忽略生存和资源差异。
- 观察窗不能从单挑直接移用到三人队。上述配置等权且部分结果对 seed 不敏感，不代表独立玩家样本或正式路线胜率。保留原参数。

base 86f5cf63afbe12809798bfed4d9db825dc33d912，head 40fb3cf61b766935b34735b9193eb34dc095705a，preview 3d8231d008fcf47a983134aa53f6e6b9d7b905fe。按 XML / plan / audit / desktop 顺序，PR 18115931247 / 18114908844 / 18116670237 / 18114663887，Main 18114489702 / 18114864513 / 18116256417 / 18114829098。已校验归档 SHA-256。两轮 PartyTempoTest 的 XML system-out 文本按 UTF-8 计算 SHA-256 均为 `31b30c344dc654fb8eb64e15bd6f55fc1cc9a1bcf16cccb78a4f9ccfb9f03419`。

## 22. F21.07 多敌人、集火与先手

F21.07 多敌人、集火与先手对照。新增 1 项 GDX 测试，预计 176 XML、837 项，等待精确 PR 和独立 Main FULL。仅隔离研究，沿用 M0、v22 与 F15 策略。

[EnemyTempoTest](../../engine-gdx/src/test/java/com/valuetodays/rpgnext/gdx/EnemyTempoTest.java) 复用 §20 的三人满 MP 队伍。主角 1 或 3 级，无装备或剑甲齐全。禁用物品和逃跑，BASIC_V1、TACTICAL_V1 各跑 seed 0–19，上限 128 回合。

- 将 120 HP 等分给 1、2、3 名纯普攻敌人，每名防御 4、攻击 12 或 16。固定总 HP 仍会改变敌方总攻击机会、目标死亡和伤害溢出。速度 8 慢于全队，12 与柳清禾及 3 级主角同速，13 快于全队。按 ID 升序破同速，char_* 先于 probe_*。
- 仅改变敌方选人。RANDOM 随机，FIRST 选首个存活目标，LOWEST_HP 按绝对 HP 最低、ID 升序选人。回合开始统一选定，后两种策略校验同轮一致。速度 12 与 13 额外校验首个行动方。相同 seed 便于配对，确定性选人重复不增加独立证据。
- 2 × 2 × 3 × 2 × 3 × 3 × 2 × 20 = 8640 行，每行另做完整报告重放比对。记录结局、回合、倒地人数、队伍实际普攻与技能次数、敌方实际攻击次数及扣血、敌方自身倒地跳过和目标已倒地跳过。战斗提前结束后未轮到的行动不算跳过。
- 执行 `./gradlew :engine-gdx:test --tests '*EnemyTempoTest' --rerun-tasks`，读取 JUnit XML 的 system-out 中 F21_ENEMY 后 CSV。每次改变一个因素，按其他输入含 seed 配对。仅合成场景，不修改敌人 AI 或正式遭遇。

## 23. F21.07 实测与验收

F21.07 [PR #320](https://github.com/valuetodays/rpg-next/pull/320) 已合并，[PR CI #871](https://github.com/valuetodays/rpg-next/actions/runs/52454530485) 和独立 [Main CI #872](https://github.com/valuetodays/rpg-next/actions/runs/52455357303) FULL SUCCESS。main `c441e0f9be869dd81f81e4e0b127459b62956015`，每轮 176 XML、837/837（Core 370、GDX 467），零失败、错误及跳过。原 836 个标识全部保留，F15 205 行排序后相同，七份既有 F21 实验输出不变。plan、五阶段、audit、build 和生产 JAR 隔离检查通过，errors=[]。Unicode 自检通过，桌面启动因 WGL/OpenGL 缺失而 BLOCKED_ENVIRONMENT，未进行玩家验收。

F21 §23 已归档多敌人、集火与先手实验。固定总 HP 不能保证相同难度。保留 M0、正式参数与 AI、v22 和综合试玩版。正式调整需另行决策。

8640 行无超时。下表按敌人数、速度、选人三个维度分别汇总同一批结果，每行 2880 场。队伍行动只计实际普攻和技能，敌方跳过两列分别为行动者倒地和目标倒地。各列均为累计值。

| 条件 | 队伍胜 | 队伍行动 | 敌方攻击 | 实际扣血 | 自身倒地 | 目标倒地 |
| --- | ---: | ---: | ---: | ---: | ---: | ---: |
| 1 × 120 HP | 2766 | 48210 | 17696 | 169376 | 0 | 0 |
| 2 × 60 HP | 2296 | 44571 | 27685 | 252234 | 1081 | 653 |
| 3 × 40 HP | 1508 | 36715 | 36971 | 322952 | 2398 | 1928 |
| 速度 8 | 2412 | 45771 | 24555 | 226332 | 2698 | 526 |
| 速度 12 | 2177 | 43636 | 27925 | 254522 | 781 | 802 |
| 速度 13 | 1981 | 40089 | 29872 | 263708 | 0 | 1253 |
| RANDOM | 2370 | 45316 | 26452 | 243362 | 1199 | 361 |
| FIRST | 1940 | 45240 | 29000 | 251080 | 1100 | 1000 |
| LOWEST_HP | 2260 | 38940 | 26900 | 250120 | 1180 | 1220 |

- 仅改变敌人数，单敌转双敌有 470 组胜转败，单敌转三敌有 1258 组胜转败，均无败转胜。每名敌人攻击力不变时，三敌累计实际攻击超过单敌两倍。总 HP 无法单独衡量威胁。
- 仅改变速度，8 → 13 有 431 组胜转败，无败转胜。敌人先手时没有因自身倒地跳过的记录，但仍有 1253 次目标已倒地。回合开始锁定目标使集火存在浪费。
- FIRST 和 LOWEST_HP 每个配置的 20 个 seed 均逐项一致。只看三敌，取 seed 0 去重得到 48 对，19 对两者均胜、22 对均败、7 对仅 LOWEST_HP 下队伍获胜。FIRST 先锁定 char_a，不能将结果推广为对任意阵容的最优 AI。
- 固定其他输入，BASIC_V1 与 TACTICAL_V1 各 4320 场，分别胜 2634、3936 场。1302 对败转胜，无胜转败。汇总按配置等权，不能推算玩家胜率。后续评估正式遭遇时应同时记录敌人数、行动顺序、选人及实际出手，不能只按 HP 或伤害公式推算。

base 4301a08e9b2e3d75130cc5b05cd696435185a38e，head bed29add62cd58a555d88786b1a17e634eaaf7fb，preview b9644d7ac1605e7dd9158a6752e6840b1740634d。按 XML / plan / audit / desktop 顺序，PR 18116352950 / 18117560418 / 18117556167 / 18115609100，Main 18118031504 / 18117735429 / 18116254182 / 18116534503。已校验归档 SHA-256。两轮 EnemyTempoTest 的 XML system-out 文本按 UTF-8 计算 SHA-256 均为 `f3d6f3ee66207e19f9e982d15d44fe9a3643edbf235af6b90ce03c7ed665351f`。

## 24. F21.08 连续遭遇与资源消耗

F21.08 连续遭遇和资源消耗。新增一项 GDX 测试，预计 177 XML、838 项，待精确 PR 和独立 Main FULL。仅隔离研究，正式 M0、v22 和综合试玩版不变。

[EnduranceTest](../../engine-gdx/src/test/java/com/valuetodays/rpgnext/gdx/EnduranceTest.java) 使用 v22 原遭遇的敌人配置，合成顺序为 chapter_hired → roadblock → cellar_guard → roadblock → boss。不模拟剧情、奖励、成长或掉落。冻结初始等级，无装备、满状态入场。禁用逃跑，每场上限 128 回合，一旦未胜即停止该序列。

- 主角 1 或 3 级，双人带柳清禾，三人再加陆衡。共享背包初始金疮药 0 或 3 份，始终沿用上场剩余库存。BASIC_V1、TACTICAL_V1 两策略，20 个序列种子（0–19），每场种子为序列种子 × 100 + 从 0 起的场次。
- 每场使用 CharacterState.afterBattle 结算。NONE 原样延续，HP 或 MP 仅补满存活成员的对应资源，CAMP 通过 restoredAtCamp 完整休整并恢复倒地队员。休整不补药。逐人检查 HP、MP、倒地及恢复边界，按实际执行的技能、物品核对 MP 和药品扣减，每场重跑比对完整报告。
- 共 2 × 2 × 2 × 2 × 4 × 20 = 1280 条序列。执行 `./gradlew :engine-gdx:test --tests '*EnduranceTest' --rerun-tasks`，读取 XML system-out 的 F21_ENDURANCE 后 CSV。每行是实际发生的一场战斗，Out 列在休整之前记录。通关指五连胜，分母包含提前结束的序列。配对只改变一个输入，按序列比较，抵达末战的子集另列。不能把幸存队伍的剩余资源当成全部队伍的平均值。
