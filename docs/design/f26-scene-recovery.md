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
