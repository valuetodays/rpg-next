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

## 6. F25.01 同包事件分段比较

[实现](../../engine-gdx/src/test/java/com/valuetodays/rpgnext/gdx/StorySegments.java) · [仓房对应表](../../engine-gdx/src/test/resources/f13/warehouse.segments) · [回归](../../engine-gdx/src/test/java/com/valuetodays/rpgnext/gdx/StorySegmentsTest.java)

从仓库根目录运行，默认读取内置内容。最后可追加一个已解压内容包的根目录。

```bash
./gradlew storyDiff --args="--segments engine-gdx/src/test/resources/f13/warehouse.segments"
```

原有零参数、一目录、双目录的包间比较用法保留。新模式从同一内容包的 StoryIndex 取得解析后的顶层动作。布局单独保存为 UTF-8 文本，空行和以 # 开头的注释行忽略。每行先写地图与事件 ID，再按实际执行列表写各段长度。以下示例只比较两条路线的末尾 34 步。

```text
M05/warehouse_battle_both -=52 tail=34
M05/warehouse_battle_none -=40 tail=34
```

- 每个事件只写一次，逐行覆盖全部顶层动作。名称用英文字母、数字、下划线，长度为正整数。每个同名段至少出现在两个事件中，各自长度相同，在一个事件中只出现一次。`-=N` 显式略过 N 个独有动作。未知事件、单边段、重复、未覆盖或越界都会拒绝，避免提示错误的动作位置。
- 对同名段内的同一偏移按动作值分组。并行或选择整体算一个顶层动作。不同组报告段名、段内序号、各事件真实动作号与动作值。例如 `SEGMENT ending#1` 对应两条单线索的第 47 步、双线索的第 53 步和无线索的第 41 步。所有序号从 1 开始。
- 与原 storyDiff 一样，差异供复核，DIFF_ROWS 给出不同位置的数量。结果为零只说明所列对应段的解析值相同。触发条件、角色是否在场、实际分派、道具是否入账等仍由原审计和重放验证。布局文件属于开发工具，不加入正式内容包。

## 7. F25.01 自动化工程验收

[研究文档 PR #389](https://github.com/valuetodays/rpg-next/pull/389) 的 [#1016](https://github.com/valuetodays/rpg-next/actions/runs/52949226633)、[#1017](https://github.com/valuetodays/rpg-next/actions/runs/52949539647) 均为 DOCS，核对计划、审计和必需检查。

[PR #390](https://github.com/valuetodays/rpg-next/pull/390) 的 PR CI [#1018](https://github.com/valuetodays/rpg-next/actions/runs/52949668741) 与独立 Main CI [#1019](https://github.com/valuetodays/rpg-next/actions/runs/52950660440) 均 FULL SUCCESS。代码基线 `c978d2c90cb66251817d4763731333af49c6b60c`。每轮 200 份 XML，1008/1008（Core 419、GDX 589），零失败、错误和跳过。保留 #1013 全部 1004 个测试标识并新增 4 项。按模块、类、用例名排序，每行制表符分隔、LF 结束，两轮标识 SHA-256 均为 `cc9b92c334461203530c0a711a8bbc26e36a2ff007be6f7f7d1bc70a01304ea4`。

- 两轮 StorySegmentsTest 四项通过。内置 v22 和临时组装的 chapter-01-integrated-01 均 DIFF_ROWS=0。隔离副本只改说话人、道具样式和提交字段时得到 ending 段的第 1、32、34 步。药铺核对对白只改一条线时定位 both#49 与 pharmacy#45，同步修改后清零。独有段略过、错误布局拒绝及输入文件未被工具改写的断言通过。测试直接调用 Java 入口，未将此计为另行手工运行 Gradle 命令。
- 重新核对主线 #989、#994、#996、#1013、本轮的 XML，用例标识逐组包含前一组，979 → 984 → 987 → 1004 → 1008。F15 的 205 行和 F21 九组均通过原检查器。两轮相对 #1013 的 30 组战斗与剧情工具输出一致，含阶段状态与综合战败、逃跑重放。PR 和 Main 之间另计新增分段工具后，31 组输出一致。比较时去掉 START、END 计时行，归一化 JUnit 临时目录编号，按行排序保留重复次数。
- PR base `b70c787b3009af8325d841b4775a32951ced5294`，head `1f9009ce35fa4138d573cbd6f60eafcaef71e0d9`，预合并 checkout `dafc8f2beeb73ebff984ef68fa9a64fc46d782d5`。独立 push 的 base 相同，head 和 checkout 均为上述代码基线。两次范围均为七个文件。计划、五阶段、隔离检查、审计和最终 build 通过，审计零错误。逐件核对运行归属、大小、SHA-256 与 ZIP 完整性。内容和原生更新回退通过。
- Chrome DOM 与 Unicode 自检通过。Windows 两条路径启动均因 WGL/OpenGL 不可用而 BLOCKED_ENVIRONMENT。未进行实机目视或玩家验收。未修改生产 Java、正式内容、玩法、工作流或 Ruleset。

| 制品 | PR #1018 | Main #1019 |
| --- | ---: | ---: |
| test-reports | 18322524895 | 18325125098 |
| ci-scope-plan | 18321774995 | 18323473914 |
| ci-scope-audit | 18324455943 | 18324051749 |
| desktop-evidence | 18323003615 | 18323712919 |
| content-update-evidence | 18323901445 | 18322829144 |
| native-content-evidence | 18324050771 | 18323687883 |

## 8. F25.02 区域交互与事件分派

从 #1019 的代码基线继续。已有 front 展示当前候选，scan 检查接近路线，routeCheck 面向单演员。新增[开发重放指令](engine-instruction-reference.md)分别解决准确复现站位、断言此刻候选、核对按键后结果三个问题。复用 Playthrough、EventMatcher、StoryPreview 和真实调度历史，不改变运行时分派。

[实验设计](../../engine-gdx/src/test/java/com/valuetodays/rpgnext/gdx/StoryInteractionTest.java)与[药铺重放](../../engine-gdx/src/test/resources/f13/pharmacy-counter.story)覆盖以下边界。

1. 未先查药铺主线时接下 Q02。在 (11,8) 分别面对右侧通道和上方重叠格。确认后换到 (11,7) 朝上交付。核对读档、重复策略及可选主线未被消费。
2. 病童占用调查区域。检查演员分支是否优先于更高优先级的区域剧情，重复按键分别取本次结果。
3. 隔离外置包在同一柜台增加三个事件。第一个写旗标，原先合格的第二个应取消，原先不合格的第三个应完成。交换同优先级事件声明顺序，核对按 ID 排序。
4. 比较预览前后的存档对象和历史。忙碌时拒绝预览和交互。候选顺序错误、在空格前复用旧结果都应定位到脚本原行。

这是测试侧工具。若排队或终态记录被有限历史挤出，拒绝推断结果。正式剧情、玩法、数值、配置和玩家操作不变。Issue #76 仍待玩家验收。

## 9. F25.02 自动化工程验收

[PR #392](https://github.com/valuetodays/rpg-next/pull/392) 的 PR CI [#1023](https://github.com/valuetodays/rpg-next/actions/runs/52976625798) 与独立 Main CI [#1024](https://github.com/valuetodays/rpg-next/actions/runs/52977541800) 均 FULL SUCCESS。代码基线 `18e7d19fcde5ebd6969c524b67dc7f5c42562b25`。每轮 201 份 XML，1013/1013（Core 419、GDX 594），零失败、错误和跳过。保留 #1019 全部 1008 个测试标识并新增 5 项。

### 9.1 失败与修正

首次 [#1022](https://github.com/valuetodays/rpg-next/actions/runs/52975890069) 失败。提交 `5f8e8abf045712ef8c438ece61835736c133d253` 的测试报告 18334716335 含 1013 项，1 项失败，错误和跳过为零。old.story 第 4 行要求回到入口 (8,2) 朝上，无法经下方的自动出口安全到达该姿态。原意是验证第 6 行不能重用旧交互结果。只改反例为从柜台向南一步到 (11,7) 朝下，前方 (11,6) 无候选。保留第 6 行失败位置断言与原有寻路保护。首次 Windows 链未完成，范围审计未通过。

### 9.2 实测结果

- pharmacy-counter.story 33 步。确认前 (11,8) 朝右及读档后朝上均只预览 q02_confirm 可用。上方一格命中两个区域，每个事件仅入队一次。确认完成、交付取消。采药回来 (11,7) 朝上，仅交付入队并完成。答谢后读档仍未消费药铺主线调查。
- child.story 6 步。病童在调查区内，候选首位是 patient_scene，但连续两次实际交互都只完成 npc_fever_child_default。
- queue.story 11 步。隔离包预览 trial_write 和 trial_early 合格。真实执行时写入成功、trial_early 取消、trial_late 完成。再按一次时两个已完成的 ONCE 不再入队，trial_early 仍可入队但条件不满足。读档后没有当前可用项。
- 只读预览未改变快照或调度历史。错误候选顺序、空格误用上次入队结果分别在 order.story 第 3 行、old.story 第 6 行被拒绝。使用真实 GameSession 和输入驱动，未据此判定玩家体验。

### 9.3 核验与制品

PR base `43e15e0fe2efede12025d3a5d112566032c014dc`，head `4437eae3162f3cdb29e0d6297d71b8cfa7eacc19`，预合并 checkout `ea864a64d3b6f43b099c226a01b1c54c2d2a5555`。独立 push 的 base 相同，head、checkout 为上述代码基线。两轮均变更八个文件，计划、Windows 五阶段、范围审计与 build 通过，审计错误为空。逐件检查归属、大小、SHA-256 和 ZIP 完整性。生产包隔离、内容与原生升级回退、Chrome DOM、Unicode 自检通过。缺少可用 WGL/OpenGL，游戏桌面两条路径均为 BLOCKED_ENVIRONMENT。

按模块、类、测试名排序，字段用制表符连接，每行以 LF 结束，两轮标识 SHA-256 均为 `38f85f7818addcb6dc9f1007776342f87af726e86986cb06e1c794e85dd4d800`。F15 的 205 行和 F21 九组均通过原检查器。按第 7 节口径对照 #1019 的 31 组输出，含 F23 阶段实验，均一致。新增交互实验后 PR 与 Main 共 32 组一致。

| 制品 | PR #1023 | Main #1024 |
| --- | ---: | ---: |
| test-reports | 18333619569 | 18335028580 |
| ci-scope-plan | 18335230493 | 18333813732 |
| ci-scope-audit | 18334614298 | 18336320177 |
| desktop-evidence | 18335525230 | 18336010857 |
| content-update-evidence | 18334887043 | 18335970574 |
| native-content-evidence | 18334422526 | 18336006548 |

## 10. 候选 3 的范围复核

另做一次静态对照，不新增 JUnit 计数。以[剧本 §8.2、8.5](first-installment-chapter-01-script-v1.md)的四段条件对白为准，将短刀、棍棒受雇者分别对应配置中的持短刀、持棍棒的男子。取每句的调查条件、说话人、全文和相对 BATTLE 的位置，对照 v22 四条路线的入口条件、出现次数和顺序。

| 路线 | 12 句中出现数 | 战前动作 | 战后动作 |
| --- | ---: | --- | --- |
| none | 0 | — | — |
| dock | 6 | 10–13 | 45–46 |
| pharmacy | 6 | 10–13 | 45–46 |
| both | 12 | 10–17 | 49–52 |

48 次句子与路线的组合检查未见差异。内存副本中将药铺核对句放入 none、从 pharmacy 移除该句、把 both 第 51 步说话人改为沈舟，三处均被识别。战后持短刀男子自述买药是所有路线都能获得的新信息，不能仅按“止血药”一词判定线索提前泄露。

当前限定在上述 12 句和四条路线。该方法没有证明其他台词、各角色全程知情状态或玩家屏幕感知。结合第 4 节，暂不扩展通用角色知识系统。若后续制作出现角色分离、私下获知或跨事件转述的实际需求，再决定哪些事实需单独记录。
