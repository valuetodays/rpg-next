# F25.00 第一章剧情制作与引擎能力复审

2026-12-31 · 调研基线 `283b412ee1156fae79af0b614d7d89ff610c06ed`，承接 [F24 复核](post-f23-engine-review.md)。本次检查正式 v22 的配置、现有工具和实际测试报告。下文的改动实验只在内存副本进行，未运行修改后的游戏。

## 1. 优先级

| 顺序 | 制作时的问题 | 证据及建议 |
| --- | --- | --- |
| 1 | 调整一段共同对白、道具演出或结算时，怎样发现只漏改了一条线？ | M05 四线共 320 步，296 步属于四线共有段。先给作者指定的对应段做只读比较，用事件和动作号定位差异。保留各自的线索对白。 |
| 2 | 玩家从柜台不同方向按交互键，当前状态下哪些事件可能执行？ | 19 个事件包含区域交互，药铺确认和交付各有两个重叠触发区。优先验证指定站位、方向和目标的分派，保留不确定结果。 |
| 3 | 台词使用了哪些角色已经掌握的线索？ | 先在四条路线核对线索出现的条件和说话人。现场观察、他人转述及单独调查有不同来源。暂不引入通用角色知识系统。 |

未发现必须先改玩法才能推进第一章制作的证据。继续沿用 [F22 任务](f22-nonlinear-tasks.md)、[F18–20](f18-f20-engine-capabilities.md) 和 [F23 战斗](f23-multi-stage-battles.md) 的已验收范围。正式战斗样本仍少，沿用 [F21](f21-combat-damage-model-research.md) 的 M0，不据合成数据改平衡。开放反馈保留原状态。

## 2. 同一内容包内的四条仓房路线

取[正式配置](../../engine-core/src/main/resources/content/chapter-01-map-content.properties)的地图事件，按地图与事件 ID 分组。只计顶层数字动作号，核对每组的 actions 数量。131 个事件共 1,025 步，其中 SAY 704 步。M05 的四个 warehouse_battle 事件有 304 步 SAY，另各有一次 BATTLE、两次 SHOW_PROP 和一次 COMMIT_FLAGS。

[StoryDiff](../../engine-gdx/src/test/java/com/valuetodays/rpgnext/gdx/StoryDiff.java) 已能对比两个包里同一事件同一路径的变化。[ChapterOneStoryContentTest](../../engine-gdx/src/test/java/com/valuetodays/rpgnext/gdx/ChapterOneStoryContentTest.java) 检查线索互斥、部分台词和结尾提交。[通关测试](../../engine-gdx/src/test/java/com/valuetodays/rpgnext/gdx/ChapterOnePlaythroughTest.java) 还核对实际分支、背包、经验、凭证和读档。剩下的问题是同一个包中，不同事件的动作号在插入线索对白后错开，作者需要知道哪些段仍然一致。

### 2.1 实测对应关系

去掉每步的地图、事件和数字序号前缀，按字段名排序，比较完整键值对，保留说话人、文本、道具字段、标记预期和更新。按顺序在其他三条路线寻找 none 的 74 个动作，再核对余下片段。以下均为配置中的 1 起始闭区间，列名是事件 ID 的末段。

| 动作段 | both | dock | pharmacy | none |
| --- | ---: | ---: | ---: | ---: |
| 开场 | 1–9 | 1–9 | 1–9 | 1–9 |
| 渡口质询 | 10–13 | 10–13 | — | — |
| 药铺质询 | 14–17 | — | 10–13 | — |
| 共同对峙、交战及供述 | 18–48 | 14–44 | 14–44 | 10–40 |
| 药铺核对 | 49–50 | — | 45–46 | — |
| 渡口核对 | 51–52 | 45–46 | — | — |
| 后续问答、凭证及标记提交 | 53–86 | 47–80 | 47–80 | 41–74 |
| BATTLE 位置，已计入共同段 | 27 | 23 | 23 | 19 |

四条路线各自的三个共同段合计 9 + 31 + 34 = 74 步。余下 24 个动作位置按两种线索分别成对出现。双线索战前先问渡口，战后先核对药铺。直接按相同序号或相同线索顺序比较都会误报。全部七段按表比对，正式配置没有差异。296 是四条路线的共同动作出现次数，不能直接当作可删除的动作数。

### 2.2 隔离改动实验

每次从原始配置重新复制四组动作。先检查各路线总长，再按表逐段将相同相对位置的动作按完整字段分组。有多组时列出各组位置，不自动裁定哪一组正确。长度变化时停止该组对齐，不把后续动作全部列成错改。

| 单次改动 | 实际观察 |
| --- | --- |
| 只换 both 第 53 步说话人 | 同段第 1 步分为 both#53 和 dock#47、pharmacy#47、none#41 两组 |
| 只换 none 第 41 步说话人 | 同一处差异，另外三条一致。若固定以 none 为标准会把另外三条都列成错误 |
| dock 第 78 步 TOKEN 改为 PARCEL | 最后一段第 32 步分组不同 |
| pharmacy 第 80 步只提交 warehouse_resolved | 最后一段第 34 步分组不同 |
| 删除 both 第 49 步，另一次把药铺核对插入 dock | 分别先报告 85/86、82/80，实际数在前 |
| 仅改 both 第 49 步文字，另一次同步改 pharmacy 第 45 步 | 前者定位两处，后者无差异 |
| 四条线末步都只提交 warehouse_resolved | 无差异。必须继续由真实通关断言铜牌和补偿款，防止共同错误漏检 |

**建议的最小验证**。使用现有 [StoryIndex](../../engine-gdx/src/test/java/com/valuetodays/rpgnext/gdx/StoryIndex.java) 的真实解析结果。作者明确指定哪些段对应，输出地图、事件、位置和差异字段。确认合法插入不误报，保留长度和越界诊断，不能依赖事件名猜关系。先用测试侧工具验证，避免扩展运行时脚本、引入宏或重写正式内容。

## 3. 柜台分派和路线断言

按完整 triggers 列表分类，每个事件只算一次。单 ACTOR 85，单 REGION 16，双 REGION 2，ACTOR 与 REGION 混合 1，双 ACTOR 1，ENTER 25，CONTINUATION 1。含 REGION 的 19 个事件涉及 15 个不同的地图与区域组合。[routeCheck](f24-route-diagnosis.md) 仅接受单 ACTOR 的玩家交互。85 是触发器形状的数量，不能视为已通过 85 条重放。

- [M03 地图](../../engine-gdx/src/main/resources/maps/chapter-01/m03-pharmacy.tmj) 中 q02_counter 的一个格子包含在 q02_counter_access 的四格内。q02_confirm 和 q02_deliver 共用这两个触发器。[Issue #76](https://github.com/valuetodays/rpg-next/issues/76) 有[历史修复](f07-01-pharmacy-counter-regression.md)，本轮基线的 PharmacyCounterPlaytestRegressionTest 五项通过，包括先查与未查药铺、不同方向和交付。没有证据表明旧故障复发。
- [StoryDiagnosis](../../engine-gdx/src/test/java/com/valuetodays/rpgnext/gdx/StoryDiagnosis.java) 已提供 front 和 scan。[EventMatcher](../../engine-core/src/main/java/com/valuetodays/rpgnext/core/event/EventMatcher.java) 按事件匹配任一触发器。演员分支存在时走演员选择，区域可能有多个候选，排队后还会重新判断条件。仅取最高优先级无法代表区域执行结果。
- 若推进，先复用真实交互事实，对同一格命中两区、演员占格、两事件同轮有资格但前者写旗标改变后者资格做对照。区分当前预览和实际完成记录。若已有 front 与重放足以定位，仅补可断言输出，不另写寻路器。

## 4. 角色知识的边界

[剧本](first-installment-chapter-01-script-v1.md) 在仓房入场演出中已写明木箱旁有包装纸。[地图](../../engine-gdx/src/main/resources/maps/chapter-01/m05-old-warehouse.tmj) 中 red_stamp_paper 位于 warehouse_battle 区域内部。双线索第 16 步与仅药铺第 12 步都由柳清禾辨认红印，前提包含药铺调查。单独调查包装纸另写 warehouse_packaging_investigated，通关测试包含战后回访调查。单看该标记为假，无法断定角色没有看到现场物件。保留[角色知识边界](character-creation-principles.md)，不强制玩家先调查包装纸，不自动改台词。现场信息能否被玩家实际看清仍待实机和玩家验证。

## 5. 证据与范围

- [PR #387](https://github.com/valuetodays/rpg-next/pull/387) 的 [PR CI #1012](https://github.com/valuetodays/rpg-next/actions/runs/52941330815) 和 [Main CI #1013](https://github.com/valuetodays/rpg-next/actions/runs/52942422255) 均为 FULL。重新校验两轮各六件制品的归属、大小、SHA-256 和 ZIP 完整性，核对审计、五阶段、试玩隔离、内容和原生回退。两轮各 199 XML，1004/1004，Core 419、GDX 585，零失败、错误及跳过。测试标识摘要均为 `2c13bbf5e93ff59b3f0f9bcbb45a4ba1e2d95f2c1240fc784bb0fc60e20890f9`。F15 的 205 行和 F21 九组均通过[基线检查器](../../tools/f21_baseline.py)。
- #1013 的 StoryCoverage 观测到 112/131 个事件完成、24/24 个任务步骤和 5/5 个战斗入口。入口计数不表示覆盖所有结局。两条内置重放分别为 37 步和 30 步，Chrome DOM 检查通过。[PR #388](https://github.com/valuetodays/rpg-next/pull/388) 的 [#1014](https://github.com/valuetodays/rpg-next/actions/runs/52943449053) 与 [#1015](https://github.com/valuetodays/rpg-next/actions/runs/52943579020) 均为 DOCS，核对计划和审计，Windows 按规则跳过。
- Unicode 自检通过。Windows 缺少 WGL/OpenGL，游戏桌面为 BLOCKED_ENVIRONMENT。未做集中试玩。以上为既有基线证据及本次配置研究，不计作新增引擎能力验收。正式 v22、chapter-01-integrated-01、M0、图片和暂缓项保持不变。
