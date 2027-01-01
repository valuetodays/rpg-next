# F26 跨地图剧情中断与恢复

2027-01-01 · F26.00 研究与计划。基线 `487f8778be447aab0259468c77d49960f61161e5`。问题来自 [F25 §12.2](f25-engine-capability-review.md)，没有证据表明正式剧情会自然卡关。

## 1. 哪一步决定恢复位置

核对[接续协议](scene-continuation.md)、[第一章编排](chapter-01-script-implementation.md)和 [v22 事件表](../../engine-core/src/main/resources/content/chapter-01-map-content.properties)。两处补救和复诊本身都要求 interview_discussed 为真，investigation_open 和 child_revisited 为假。补救为可重复交互，优先级 110。再次问询本身还受 interview_discussed 为假约束。

| 时点 | 代码路径和持久事实 | 应验证的结果 |
| --- | --- | --- |
| 客栈问询第 40–41 步 | SET_FLAG 已写 interview_discussed。RuntimeCoordinator.prepareTransfer 准备新地图，EventScheduler.prepareContinuation 检查接续资格并入队。准备抛错经 transfer → fail → finish(FAILED) | 同一次 M02 加载。源 ONCE 尚未消费，旧动作不回滚。许砚应进入补救分支 |
| 准备通过 | transfer 先 finish(COMPLETED)，再关闭旧队列并发布。源历史转到 previousHistory。新队列下一次更新才启动 | 源 ONCE 已消费。队列非空和演出中均禁存。不能从当前地图名推断是否换过加载实例 |
| 药铺复诊执行期 | 前 19 步涉及临时演员、镜头、移动及对白。第 20 步 COMMIT_FLAGS 带 expected，GameSession 校验队伍投影。失败要释放锁，按在场规则移除演出角色 | 失败留 M03，复诊未消费。孩子家人补救会重新加载 **同一张** M03。成功才一起写 child_revisited、xuyan_interviewed、healer_joined、investigation_open |
| 稳定探索 | GameSession.canSave 和 runtime.canSnapshot 限定存档边界。SaveFile 持久化世界、ONCE、角色及资源。restore 重新校验任务和队伍 | 只从可存状态写盘，解码后用新会话恢复，比较完整快照和下一次真实交互。运行期跟踪记录不能作为存档字段 |

## 2. 既有证据和缺口

- RuntimeCoordinatorTest 已有不合格目的事件、连续场景的帧与存档边界、移动失败等样本。ChapterOnePlaythroughTest.Playthrough.openInvestigation 已跑首诊、雨夜、问询、接续队列、复诊和入队。缺口是两处中断后的第一章真实交互、存档及后续主线。
- [F12](f12-story-authoring.md) 的 StoryCoverageTest 固定八条通关路线和八个片段。19 个未观察项含两处补救。隔离副本的完成回执单列，不能扣减 v22 清单。仓房四线的 12 句条件对白仍是静态证据。
- [F13](f13-story-verification.md) 可重放 talk、drain 和 saveReload。F25 的 dispatchHere 只覆盖稳定同次加载。M03 的补救只有一个转场动作，须核实按键返回时源事件是否仍活动。不得放宽原来的同图检查。[F24](f24-post-battle-reentry.md) 的战斗回执不能证明剧情回滚或续播。

## 3. F26.01 实验设计与停止条件

1. 导出内置包到独立临时目录。原样对照从新游戏开始，用真实移动、交互、调度和对白确认走到药铺。每次试验只在载入前调整副本。保留两条补救、四项任务写入和正式前置剧情。
2. 发布前组只给目的接续添加一个测试条件。发布后组只给末步提交添加只读守卫。测试条件由隔离包内一次普通 NPC 对话完成后解除，分别使用客栈老板和发烧的孩子。它不充当正式任务事实。测试代码不得写进度、修改存档或在中途替换内容。定位具体失败动作、事件终态和加载编号，拒绝用任意失败代替。
3. 两组各做原会话和失败后稳定存读档。核实锁、临时演员、输入、队列、队员、标记、ONCE 和调查入口。通过许砚或孩子家人实际重试。验证只有一次成功提交，入队不重复，复诊没有代做调查，补救关闭后正常对话可用。沿正式调查路线继续到仓房。
4. 另用剧情重放核对事件和存档事实。若即时转场使现有命令无法取证，只补足可严格核实的开发工具场景。若观察到真实引擎问题，先保留复现和原因，再决定修复范围。不引入全链事务、热加载或执行中存档。
5. 按 PR 预合并和独立 Main 的实际 CI 范围复查，FULL 比较 XML、测试标识、F15、F21 及后续输出，查验制品 SHA-256 和范围审计。完成上述矩阵后统一归档，不为提高覆盖率追加零散样本。

正式 v22、chapter-01-integrated-01、M0、图片和发布范围不变。自动化结论限于受控故障与逻辑输入。桌面环境与玩家体验分别列示，集中试玩暂缓。

## 4. F26.01 实施范围

[SceneRecoveryTest](../../engine-gdx/src/test/java/com/valuetodays/rpgnext/gdx/SceneRecoveryTest.java) 使用三个独立导出副本。故障组中，trial_ready 只由临时副本里的既有对话追加 SET_FLAG 写入。BEFORE 给 next_day_visit 增加 FLAG_TRUE 条件，AFTER 给第 20 步 expected 增加只读前提。两条补救与正式更新列表原样保留。轨迹要分别命中第 41 步目的资格拒绝和第 20 步守卫拒绝。

直接路线和读档路线都在解除条件后重试，后者在解除前先从失败地点写盘并恢复。除失败点外，成功后再次存读档、回访两位演员、取得药铺线索、走东出口、打完仅药铺线索的仓房战并核对交接物。另用 [StoryReplay](../../engine-gdx/src/test/java/com/valuetodays/rpgnext/gdx/StoryReplay.java) 读档后绕行东出口，验证调查开启前确实被挡回。两类证据分别核对，不改变正式覆盖统计。

M03 补救首步立即转场，普通 talk 的活动事件断言无法表示此时已经完成的源事件。新增开发命令 [sceneTalk](engine-instruction-reference.md)，限定一次加载切换和一个可自动收尾的接续事件。它使用真实交互事实、源执行编号、前一加载的转场和完成记录、当前加载的接续入队与终态。错误终态和错误接续 ID 必须被拒绝。测试与工具仅放在 GDX 测试源码，纳入产品 JAR 隔离检查。结果以实际 CI 制品为准。

## 5. F26.02 整体自动化工程验收

**结论。** 两种隔离故障解除后，第一章现有补救可以恢复主线。没有复现正式包自然软锁，也没有证据需要全局回滚或改变入队、任务及存档规则。新增能力限于开发重放和测试，F26 在此收尾。

### 5.1 实测结果

| 实验 | 失败时所在位置 | 问询 ONCE | 复诊 ONCE | 解除条件和重试 | 结果 |
| --- | --- | --- | --- | --- | --- |
| 原样外置副本 | 无失败 | 已消费 | 已消费 | 自动接续 | 正常入队并打完仓房战 |
| BEFORE，同会话及读档各一条 | M02，加载编号未变。问询第 41 步 TRANSFER_MAP 报目的接续不合格 | 未消费，补救后仍未消费 | 失败时未消费，成功后消费 | 找老板交谈，再找许砚触发 xuyan_interview_retry | 两条均成功 |
| AFTER，同会话及读档各一条 | M03，加载编号已变。复诊第 20 步 COMMIT_FLAGS 报 trial_ready 守卫拒绝 | 已消费 | 失败时未消费，成功后消费 | 找发烧的孩子交谈，再找孩子家人触发 next_day_visit_retry | 两条均成功，M03 重新加载 |

- 中断后 interview_discussed 保留。主线目标指向药铺，四项末步标记均为假，队伍只有 char_a。BEFORE 的许砚不会重放问询，原事件还要求 interview_discussed 为假。AFTER 的问询已完成，补救重新开始复诊。两种情形均无活动事件、对话、待执行队列或遗留角色锁，镜头回到玩家。客栈里柳清禾按在场条件保留，药铺临时演员退出。解除条件的交谈也证明移动和交互可用。
- 两个读档用例各在中断后的稳定探索状态写盘，由新 GameSession 读取。五条路线在复诊成功后还各做一次磁盘往返。每次都比较写前、解码及恢复后的完整快照。接续排队期 snapshot 被拒绝，演出中 canSave 为假。没有写入剧情中途档。
- 复诊第 20 步有且仅有一条成功写入记录。child_revisited、xuyan_interviewed、healer_joined、investigation_open 均转真，队伍顺序为 char_a、char_b。回访孩子家人、许砚命中普通分支，已完成集合不变。药铺调查未被代做。五条路线都实际取得药铺线索，进入 warehouse_battle_pharmacy，获胜并确认 warehouse_resolved、copper_token_acquired 和 compensation_held。F26 新路线的终点是仓房交接，未将其记为五次全章通关。
- AFTER 在失败后实按药铺柜台，pharmacy_evidence_before 为 CANCELLED，未消费。两条重放分别用 38、37 步，在中断后存读档，绕行东出口验证 east_exit_locked，再返回原地点解除故障、重试、核对完成记录、读档及药铺调查。另有错误终态和错误接续 ID 的拒绝用例。结果与实际运行路线相符。

### 5.2 支持边界

| 状态 | 结论 |
| --- | --- |
| 已支持 | 在所测前置状态下，两处真实交互补救、失败后稳定存读档、四项标记一起提交和单次入队。分支由已提交的剧情事实和 ONCE 共同决定 |
| 有限支持 | sceneTalk 限单次转场、真实演员交互和可自动收尾的接续，依赖有限长度的轨迹。dispatchHere 仍限同次加载。隔离条件仅模拟可恢复的拒绝，不说明正式包有自然触发路径 |
| 未支持 | 在运行中途存档、从失败动作原地续播、自动修复永久配置错误和跨整条剧情回滚。未扩展到任意多次转场、手选及战斗接续的通用重放 |
| 待桌面环境验证 | Chrome DOM、Unicode 自检通过。Windows 空格及 Unicode 路径均因缺少可用 WGL/OpenGL 驱动而 BLOCKED_ENVIRONMENT，无法验证实际窗口、画面、输入及音效 |
| 待玩家验收 | 集中试玩继续暂缓。真实玩家能否理解目标和找到 NPC 尚无新增证据。保留所有既有反馈状态 |

正式覆盖仍是 112/131，19 个未观察事件包含上述两个补救。隔离实验证据不计入正式路线。仓房四线的 12 句条件对白仍属静态核对。保留 v22、chapter-01-integrated-01 和 M0，不追加无剧本需求的通用机制。

### 5.3 合并和验收依据

| PR | PR CI | 独立 Main CI | 范围 | 预合并与主线共同的 Git tree |
| --- | --- | --- | --- | --- |
| [#395](https://github.com/valuetodays/rpg-next/pull/395) | [#1029](https://github.com/valuetodays/rpg-next/actions/runs/53080137453) | [#1030](https://github.com/valuetodays/rpg-next/actions/runs/53080530379) | DOCS | `9945eeb9b6052ea006afec368a85596dd8464d7d` |
| [#396](https://github.com/valuetodays/rpg-next/pull/396) | [#1031](https://github.com/valuetodays/rpg-next/actions/runs/53080654773) | [#1032](https://github.com/valuetodays/rpg-next/actions/runs/53081441409) | FULL | `878427ecb2bb4567b6b71dd888822e10d14bca2d` |

- #395 从 `487f8778be447aab0259468c77d49960f61161e5` 开始。head `3519e524f0f3a2f9cd088ec27ebc821a76a9b891`，预合并 `2c0f59cc28ae5a5abd869a465667892a794b0d61`，合并 `3869427f1144dcac2fcff618229bbded9148f524`。文档计划、检查、审计及 build 成功，Windows 按规则跳过。
- #396 从 #395 合并提交开始。head `781f2deee1995f6df7d5b888a3bfd18d1d488fca`，预合并 `207b0c8d8a664b70e1efeaa2649522c7cfca1ae2`，合并 `3d62f1fd6394886e4f358107119503caf57d4541`。两次检出均为六个变更文件，五阶段、产品包隔离、范围审计和 build 成功，审计无错误。两组均核对两个父提交、变更路径和实际检出。Protect main #30390551 为 active，要求 PR 和 build。与 F26 起点比较，所有模块的 src/main、GDX 测试资源 playtest 目录和工作流共 154 个文件路径及 Git blob 未变。
- #1031 和 #1032 每轮 202 XML，1020/1020，Core 419、GDX 601，失败、错误、跳过均为 0。逐项保留 [#1024](https://github.com/valuetodays/rpg-next/actions/runs/52977541800) 的 1013 个标识，新增 SceneRecoveryTest 7 项。模块、类、测试名以制表符连接，排序并逐行 LF 结束，两轮 SHA-256 均为 `48ee421670ccfb0c83dc5946a16377cbb148de870e33cea4d763862ee7b0b984`。
- 使用 [F21 检查器](../../tools/f21_baseline.py)复算 F15 的 205 行和 F21 九组。另比较所有有非空标准输出的套件，包含既有战斗与剧情实验。按 F25 口径去掉 START、END 行、归一化 JUnit 临时目录编号，排序保留重复次数。#1024 到 #1031 有 55 组，唯一原始顺序差异在 PharmacyCounterPlaytestRegressionTest 的 flags 映射。仅将该映射按键排序，保留所有值与候选顺序，55 组一致。#1031 到 #1032 同法比较含新增套件共 56 组一致。
- 核对以下 16 件制品的运行归属、字节数、SHA-256 及 ZIP 完整性。两轮 FULL 的内容更新回退及原生回退成功。各轮内 59 项 JAR、62 项原生程序和 129 项 Java 文件的前后清单一致。23 项 E05 内容清单与 #1024 相同。test-reports 压缩包含计时等元数据，#1031 SHA-256 为 `b87b0b4e0ce9758b027272461f3c6ae5318d21b358289a2cfdcd27d0a9e59897`，#1032 为 `89fe38ccb8a4adac7cc8006e8b9a9b804281c3e24bfe010347cc545262d3c327`。

| 制品 ID | #1029 | #1030 | #1031 | #1032 |
| --- | ---: | ---: | ---: | ---: |
| ci-scope-plan | 18376534277 | 18377511901 | 18377507722 | 18378066604 |
| ci-scope-audit | 18376623615 | 18377188282 | 18378310953 | 18378905974 |
| test-reports | — | — | 18377223339 | 18378342000 |
| content-update-evidence | — | — | 18377138891 | 18378302080 |
| native-content-evidence | — | — | 18376994021 | 18378592375 |
| desktop-evidence | — | — | 18377692258 | 18378393047 |
