# F25 第一章剧情制作与引擎能力复审

2026-12-31 · 调研基线 `283b412ee1156fae79af0b614d7d89ff610c06ed`，承接 [F24 复核](post-f23-engine-review.md)。本次检查正式 v22 的配置、现有工具和实际测试报告。F25.00 的改动实验只在内存副本进行。第 6–9 节记录后续实现和真实回归，第 11–12 节汇总阶段验收及第一章需求复核。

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
- F25.00 的验证建议（结果见第 9 节）是先复用真实交互事实，对同一格命中两区、演员占格、两事件同轮有资格但前者写旗标改变后者资格做对照。区分当前预览和实际完成记录。若已有 front 与重放足以定位，仅补可断言输出，不另写寻路器。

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

## 11. F25.03 整体工程验收

2026-12-31 · **F25 在第 1 节约定范围内通过自动化工程验收，阶段收尾。** 前两项已有开发工具及实际回归，第三项完成限定范围的静态复核。未发现需要为第一章当前剧本改动引擎规则的阻塞项。本次只读复核从 `283b412ee1156fae79af0b614d7d89ff610c06ed` 到 `8492d02ade7b4dd14a0fd5c832fc25c5efaa93f4` 的五个合并提交，沿用已有 FULL 制品，不增加测试数量。

| 合并 PR | PR CI | 独立 Main CI | 两次检出的 Git 文件树前缀 | 核验结果 |
| --- | --- | --- | --- | --- |
| [#389](https://github.com/valuetodays/rpg-next/pull/389) 调研 | [#1016](https://github.com/valuetodays/rpg-next/actions/runs/52949226633) | [#1017](https://github.com/valuetodays/rpg-next/actions/runs/52949539647) | `70b0ba32128c` | DOCS |
| [#390](https://github.com/valuetodays/rpg-next/pull/390) 分段比较 | [#1018](https://github.com/valuetodays/rpg-next/actions/runs/52949668741) | [#1019](https://github.com/valuetodays/rpg-next/actions/runs/52950660440) | `665ad537ae12` | FULL，每轮 200 XML，1008/1008 |
| [#391](https://github.com/valuetodays/rpg-next/pull/391) 分段验收记录 | [#1020](https://github.com/valuetodays/rpg-next/actions/runs/52951732566) | [#1021](https://github.com/valuetodays/rpg-next/actions/runs/52952045423) | `c64ac846b65c` | DOCS |
| [#392](https://github.com/valuetodays/rpg-next/pull/392) 交互分派 | [#1023](https://github.com/valuetodays/rpg-next/actions/runs/52976625798) | [#1024](https://github.com/valuetodays/rpg-next/actions/runs/52977541800) | `2bd7bb6a51e4` | FULL，每轮 201 XML，1013/1013 |
| [#393](https://github.com/valuetodays/rpg-next/pull/393) 交互验收记录 | [#1025](https://github.com/valuetodays/rpg-next/actions/runs/52979332315) | [#1026](https://github.com/valuetodays/rpg-next/actions/runs/52979771587) | `4951bcdd0187` | DOCS |

### 11.1 可追溯性与回归

- 逐组核对 PR 基线、分支提交、预合并提交的两个父提交、push 检出和计划变更路径。每组预合并与实际合并的完整 tree SHA 相等，后一组基线等于上一组合并提交。五组审核涉及 15 个不同路径，包括 5 份 Markdown、7 个测试 Java 文件、2 个测试资源和 GDX 构建脚本。对比两端所有模块的 src/main、GDX 测试资源 playtest 目录和 .github/workflows，共 154 个文件的路径与 Git blob 标识完全相同。
- [#1016](https://github.com/valuetodays/rpg-next/actions/runs/52949226633) 至 [#1026](https://github.com/valuetodays/rpg-next/actions/runs/52979771587) 共 11 轮，含第 9 节所列的失败轮。重新下载并核验 39 件制品的归属、大小、SHA-256 和 ZIP 完整性。10 轮通过，6 轮 DOCS 只查计划、文档、审计和最终 build，Windows 按规则跳过。4 轮成功 FULL 均通过五阶段、产品包隔离、内容与原生更新回退及范围审计。[#1022](https://github.com/valuetodays/rpg-next/actions/runs/52975890069) 保留为失败记录，修正前后的测试标识集合相同。
- 4 轮成功 FULL 共 802 份 XML，合计 4,042 次用例执行。按模块、类、用例名逐项比对 [#1013](https://github.com/valuetodays/rpg-next/actions/runs/52942422255)、[#1019](https://github.com/valuetodays/rpg-next/actions/runs/52950660440)、[#1024](https://github.com/valuetodays/rpg-next/actions/runs/52977541800)，从 1,004 项增加到 1,008、1,013 项，先后新增 StorySegmentsTest 4 项、StoryInteractionTest 5 项，无删除。每组通过的 PR 与 Main 标识相同，零失败、错误及跳过。最后一次 FULL 为 Core 419、GDX 594。
- 用仓库 [F21 检查器](../../tools/f21_baseline.py)复算 F15 的 205 行和 F21 九组实验。按第 7 节的输出口径，#1013 → #1018、#1018 → #1019、#1019 → #1023、#1023 → #1024 分别对照 30、31、31、32 组，既有输出无变化。F23 的阶段、状态、战败与逃跑实验保留。

### 11.2 支持边界

| 范围 | 已核实 | 限制 |
| --- | --- | --- |
| 分段比较 | 正式包、临时综合包的仓房四线按七段比较均无差异。说话人、凭证样式、标记写入错改可定位 | 依赖作者指定对应关系。同一错误若写入所有对应段，要靠实际结算和通关断言发现 |
| 交互诊断 | 真实方向输入、当前候选、可用预览及本次按键的执行终态可分别断言。隔离用例实证排队后资格可以改变 | 限稳定探索及同次地图加载内可收尾的交互。不能替代跨图、手选、商店和战斗流程，跟踪记录不足时拒绝推断 |
| 角色知识 | 重新核对 12 句 × 4 条路线的条件、说话人和时序，结论同第 10 节 | 静态样本，未实现角色知识推理或全章语义审查 |
| 展示与验收 | Chrome DOM、Unicode 自检通过 | 空格及 Unicode 路径的 Windows 游戏启动均因 WGL/OpenGL 不可用而 BLOCKED_ENVIRONMENT。最新基线的实机体验和玩家验收均未完成 |

## 12. 第一章制作需求复核与后续次序

### 12.1 用正式内容解释覆盖率

重新读取[正式事件](../../engine-core/src/main/resources/content/chapter-01-map-content.properties)、[遭遇配置](../../engine-gdx/src/main/resources/content/encounters.json)及 [StoryCoverage](../../engine-gdx/src/test/java/com/valuetodays/rpgnext/gdx/StoryCoverage.java)，并与 #1024 报告交叉核对。

- 8 条通关路线和 8 个独立片段记录地图 8/8、交互演员 21/30、完成事件 112/131、读档检查点 9/9。#1013、#1019、#1024 的 19 个未观测事件按 ID 与 [F12.07 分类](f12-story-authoring.md)完全一致。10 个循环节点均有完成路线，3 个在场冲突仍保留。地图入口的 1 项隔断和 4 项跨自动触发区提示与前述清单有交集，不能相加作为缺陷总数。
- 任务 24/24 来自主线 10 步、纸鸢 5 步、修补 1 步、一包药 5 步、家书 3 步。选择 4/4 对应离村、修补两处 CONFIRM 的确认和取消。多选对白及 [F22 非线性任务](f22-nonlinear-tasks.md)另有隔离证据。现有剧本没有要求把这些任务改造成多阶段分支。
- 战斗入口 5/5 来自纸鸢 1 条、仓房 4 条，实际只引用 kite_robbery 与 chapter_hired 两种遭遇。正式配置均未声明多阶段。[F23](f23-multi-stage-battles.md) 的工程实验不能据此视为第一章正式多阶段平衡验收。保留 M0 和现有数值。纸鸢归还的 5 两仍有余额空间提示，已保留消费后重试回归。

### 12.2 优先验证问询到复诊的中断恢复

**候选，未立项，未发现正式包卡关实证。** [接续规则](scene-continuation.md)规定，目的事件准备失败会保留源地图，先前动作已写入的标记不回滚。目的事件启动后失败又是另一种恢复位置。这里涉及主线能否开放调查和队员身份，值得优先确认。

- M02 的 xuyan_interview 第 40 步写 interview_discussed，第 41 步转入 M03 的 next_day_visit。复诊第 20 步一起提交 child_revisited、xuyan_interviewed、healer_joined、investigation_open。正常流程中间不能存档。
- [核心回归](../../engine-core/src/test/java/com/valuetodays/rpgnext/core/event/RuntimeCoordinatorTest.java)已检查目的条件不符时不发布地图、跨图演出失败时恢复控制。[真实通关](../../engine-gdx/src/test/java/com/valuetodays/rpgnext/gdx/ChapterOnePlaythroughTest.java)已检查正常复诊、队员和调查状态。当前覆盖报告里，M02/xuyan_interview_retry 与 M03/next_day_visit_retry 都没有完成回执。按事件 ID 检索 Java，仅命中 [StoryCoverageTest](../../engine-gdx/src/test/java/com/valuetodays/rpgnext/gdx/StoryCoverageTest.java) 的未观测清单。
- 若继续，先在隔离内容中分别验证发布目的地图前被拒绝、发布后演出失败。由实际输入经许砚或孩子家人重试，用同版本稳定存档读回、四项标记只提交一次、队员不重复、可选药铺调查未被消费和后续主线可推进作为判据。不得直接拼接中断存档或改写正式剧情。若只能通过永久损坏配置制造失败，应记录限制，不据此引入通用事务回滚。

### 12.3 无需新增引擎机制的事项

本次 GitHub 查询仍有 26 个开放 Issue，编号集合与 [F16 §2](f16-chapter-01-product-readiness.md)一致。未修改或关闭反馈。以 [#133](https://github.com/valuetodays/rpg-next/issues/133) 为例，[生活空间方案](f10-07a4b-formal-living-space.md)已区分西南民居候选和周师傅的工作站位。当前 M01 有五条面向周师傅的交互，送药与修补均有条件。玩家能否辨认居所属于内容表达与实机感受，不能直接推导出需要新室内或日常模拟系统。

不以提高覆盖率为由删除兜底对白，不迁移 F12.08 清理候选。复合武学、阶段分支对白和通用角色知识系统等待具体剧本需求。图片、交易与当铺、村西出口、轻功加速、第二章、RC2 和集中试玩维持原边界。
