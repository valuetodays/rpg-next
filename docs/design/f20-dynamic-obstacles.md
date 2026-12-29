# F20 · 地图动态障碍详细设计

F20.01–04 已完成自动化工程验收，见 §23。以下保留 2026-12-28 设计基线。前置 F19 已完成工程验收，基线 main `cefa8d051f5f8defa540c22e980f96a4260b6486`、[Main CI #825](https://github.com/valuetodays/rpg-next/actions/runs/52285303401) FULL SUCCESS、实际 163 XML / 785 项。见[总计划](f18-f20-engine-capabilities.md) §27–28。当前语法见[指令手册](engine-instruction-reference.md)。

## 1. 目标与边界

支持外置配置的可逆通道障碍（门、栅栏等的逻辑通行状态）；不改变任何正式图片、地图资源、地图对象渲染、正式剧情或数值。只在现有静态可行走格上附加禁止通行状态，绝不开放本来不可行走的墙或水域。不包括推动物体、地形编辑、定时自动关门、远程跨图修改、任意脚本、自动补偿重试或新 UI 美术。正式 v22 保持不变；隔离内容先验证。本阶段不开发第二章，不迁移美术，不发布 RC2；人工集中试玩仍暂缓。

## 2. 现有实现与复用

- CollisionMap 是静态碰撞几何；GridMovement 负责格移动与 EntityOccupancy 的当前占用、移动目标预留。地图对象的 MAP 碰撞含义保持静态。
- RuntimeCoordinator.MapRuntime.prepare 组装移动状态；SceneBlocking.plan、NpcRoutineRuntime、InteractionTargets 各有路线/站位查询，必须区分静态设计可达性与运行时有效可达性。
- EventMap / ContentLoader / ContentPack / ChapterOneMapContent 已有地图、事件、引用校验；EventScheduler 已有终止动作及事件完成判定；GameProgress 已有旗标与持久化路径，GameSession.restore 先准备再替换会话。
- StoryIndex / StoryAudit / StoryBrowser / StoryDiagnosis / StoryAccess / StoryReplay 现有依赖、审查、浏览、诊断与回放上扩展，不新增另一套脚本/地图调试器。
- F19 的组合资源事务具有准备/提交边界，不把地图占用失败引入其资源发布中。F20 不重写 F19 或移动调度。

## 3. 外置定义与状态

每张地图可选零至 64 个障碍组，每组 1–64 个唯一格，仅用于控制通行。稳定组 ID 在地图内唯一，布尔旗标在有效内容目录全局唯一且专用于该组；同一地图组之间不能重叠。首期采用明确有限上限，避免无界输入；未来若有需求以测试修订上限。坐标按已有 tile 格式（x,y；格间分号），配置键示例（隔离示例）：

```properties
map.trial.obstacles=gate
map.trial.obstacle.gate.tiles=3,4;3,5
map.trial.obstacle.gate.flag=trial_gate_open
map.trial.obstacle.gate.blockedWhen=false
```

有效阻挡 = 静态不可通行 OR 任一在该格的组旗标值等于 blockedWhen。缺失旗标按既有 false 语义；上例新局默认关闭，blockedWhen=true 则新局默认开放。定义不可变；运行状态从 GameProgress 当前旗标投影，不建立第二份可变障碍状态或额外存档字段。无配置地图沿用既有行为/构造入口。拒绝空组、未知子字段、重复 ID/格/旗标、越界、静态阻塞格、无效布尔值、孤立定义及无效引用，错误带 map/group/key 上下文；命名/列表解析复用已有规则，禁止沉默接受拼写错误。

为避免从任意旗标写入路径绕过关闭预检，专用旗标只能由本地图的 SET_OBSTACLE 写入；允许普通剧情条件、对白条件、诊断读取。组合事务、普通旗标动作、嵌套动作、跨图动作等其他生产路径均须在完整内容校验中拒绝；与成员资格、NPC 存在性、路线/结局边界、任务/物品归属旗标、整数变量 ID 等关键语义角色冲突拒绝。具体检查以实际全局目录和全部写入路径审计为准。不可将任意旗标写作地图级命令旁路，也不把专用旗标用作要求单调完成的任务目标。

## 4. 终止动作与原子性

新增明确设置而非 toggle 的终止动作 `SET_OBSTACLE`，参数 obstacle（当前地图障碍 ID）和 blocked（严格 true/false）。隔离示例：obstacle=gate / blocked=false 打开整个组；blocked=true 关闭。首期仅允许持有 ALL 锁的顶层终止动作，复用合法的 ONCE / REPEATABLE / ONCE_PER_MAP_LOAD 等已有触发策略及只读前置动作 SAY、WAIT、CONFIRM、PLAY_SOUND；不支持嵌套选择、并行、前置其他状态修改或与资源事务/传送/战斗混用。严格校验实际指令解析、语义及引用。

- 已处于请求状态：幂等成功，无多余状态写入。
- 开：静态几何不变，仅撤销本组附加阻挡。
- 关：先检查整组每格的当前位置（含移动起点）及未完成移动预留目标，涵盖领队、队员、NPC 等所有活动实体；任意冲突均拒绝，无部分关闭、无旗标写入、不消费 ONCE 成功资格。清除占用后可重新触发；不自动挤出/传送实体。
- 预检与提交使用同一现有游戏逻辑线程同步边界，提交后无可失败步骤；先失败或取消则状态完全不变。专用旗标不得触发 roster 等有副作用的其他角色，禁止把 F19 普通旗标守卫当作本动作替代。
- 复用既有动作成功/失败 trace 和提示通道；实际执行失败区别于取消、尚未执行、条件不满足，终止 trace 不误认为动作结果。

## 5. 有效通行与不变量

GridMovement 保留静态 CollisionMap，与可选动态阻挡查询组合；统一有效 isWalkable，先静态/动态、再实体占用与目标预留；旧构造默认无动态障碍。针对动态阻挡单独原因（如 DYNAMIC_BLOCKED），实现前审计所有枚举使用点；移动返回拒绝、位置与预留无变化，不能遗漏 NPC、脚本移动、真实输入或加入实体入口。tryAddIdleActor 对静态非法格保持已有契约，对动态阻挡合法坐标拒绝。初始实体列表按当前有效通行校验后才可发布。

保护不可关闭的关键格：默认玩家出生格、所有已声明 NPC/临时实体出生锚点（含暂不可见者）、所有地图切换落点（含脚本）、定向门入口、世界 NPC 家/跨图出口与落点、必要的静态重定位锚点；跨图引用在内容组装时校验，不能只检查当前地图。常规巡逻点可以被动态阻挡，需正常等待或寻找合法替代路径，禁止瞬移、跳格。普通站位/交互区域不一律禁止定义障碍；可以通过门阻挡访问区域。

运行时 SceneBlocking.plan、脚本 WalkTo、队员入场、NPC 日程、活跃交互站位与地图转场统一有效通行查询，保留既有占用与预留语义，规划后逐步移动仍检查有效碰撞。无路径按各自已有失败/等待规则处理，不用静态几何绕过动态阻挡。禁止盲目隐藏障碍所在的交互目标：关闭的门本身仍可从相邻合法位置交互；应判断实际站位和触发路径。静态 EventMap 校验及 StoryAccess 静态几何继续作为“潜在可达”分析，不能声称动态状态下一定可达。

## 6. 生命周期与存档

换图以同一 GameProgress 旗标重新投影组状态；新局重置，支持先开门→换图→返回仍开放，以及同版本实际磁盘保存/加载后状态和行为一致。优先复用已有旗标存档格式，不新增版本号；不要求跨开发版本兼容。

恢复时必须按存档旗标而非默认状态验证已保存玩家、队员、NPC 位置及 off-map 世界 NPC ledger，静态重定位归一化不能掩盖被关闭格上的非法存档。可采用现有 restore 准备阶段的正确顺序，不允许恢复时先发布默认碰撞或不一致会话。非法旗标/不一致占用、损坏档按现有拒绝路径处理，不替换旧会话。跨图落点除内容保护声明之外，运行时仍验证有效通行，不能用临时传送绕过预留或阻挡。关闭动作只影响当前图，不在其他图偷偷变更障碍；无重复持久化状态。

## 7. 作者工具与自动验证

指令参考手册同步记录外置语法、读写约束、失败/取消、默认值、地图保护格、版本内存读档；剧情索引将 SET_OBSTACLE 解析到地图组和对应旗标的可能生产者（开/关按 blockedWhen 推导），不把参数当任意旗标。依赖分析、内容审查识别冲突和静态潜在通路；剧情浏览器展示组/格/状态旗标与动作；运行时诊断/地图调试显示当前有效阻挡、可达站位及最近实际动作结果，优先使用现有文字/语义层，不制作图像或新的美术能力。StoryReplay 增加指定地图/组 BLOCKED|OPEN 状态断言及必要实际动作结果断言；只读断言，不注入状态或直接调用成功路径。保持原有工具功能及旧配置测试。

## 8. 分批实施与工程门禁

| 批次 | 开发范围 | 验收底线 |
| --- | --- | --- |
| F20.00 | 本设计、交接及 F19 实证归档 | 精确 PR 与独立 Main DOCS，审计无错误；无代码变更 |
| F20.01 | 纯障碍定义/投影与 GridMovement 有效碰撞入口 | 新旧移动构造、默认开/关、多格、重叠/越界、静态屏障、占用/预留保护、开/关/幂等、旧移动测试；不暴露脚本 |
| F20.02 | 外置配置、目录/保护格校验、SET_OBSTACLE、实际 RuntimeCoordinator/会话/存读档 | 解析与引用、所有旗标写入旁路、关闭预检原子性、终止动作、当前地图、默认/换图/恢复、新局；公开配置前必须接通运行时路线、站位及交互全部有效通行安全入口，不能留下已启用但可绕过的中间版本 |
| F20.03 | 深入路线/交互交叉验证、指令手册、作者工具、诊断与回放 | 路线/巡逻/触发站位、闭门可从邻格交互、静态与实时分析区分、依赖/审查真实结果、实际回放 |
| F20.04 | 隔离候选全链综合回归 | 真实输入：初始关闭、开后通行、关前占用/预留拒绝（含 NPC）、空闲再关、绕行、取消、ONCE 重试、换图/同版磁盘存读、损坏档拒绝、新局；无配置正式地图行为及 F15 基线不回退 |

F20.01–04 各批均走精确 PR FULL + 独立 Main FULL，实际 XML、test ID 留存、plan/audit、F15 固定 seed 输出比较；全量既有测试不得删除/跳过，新增回归按实际报告归档。所有 Java if 必须多行块结构。若真实代码发现更小方案，以保留上述不变量为前提记录差异；不因术语/命名重复建设。F20.04 工程验收完后才能开始 [F21 战斗伤害模型研究](f21-combat-damage-model-research.md) 的实验；不擅自替换正式公式或战斗数值。主机桌面环境阻塞与玩家实际验收仍独立记录。

## 9. F20.00 · 设计验收证据

F20.00 [PR #299](https://github.com/valuetodays/rpg-next/pull/299) 已合并，精确 [PR CI #826](https://github.com/valuetodays/rpg-next/actions/runs/52286812136) 与独立 [Main CI #827](https://github.com/valuetodays/rpg-next/actions/runs/52286997137) DOCS SUCCESS，实际 main `9eb51c71fa31e3cb7e0ce1cf22cc36433d15fffd`，plan/audit 无错误、仅四 Markdown、Windows 按 DOCS 跳过。[实际验收](https://github.com/valuetodays/rpg-next/pull/299#issuecomment-8148998727)。最近 FULL Main #825 仍为 163 XML / 785/785（Core338、GDX447）。 PR head `f45e6a1713a06858137cc301cf566e00b6eeae0a` / preview `a2ad4adc4eee1d3fbaab8098ea2c9c1107f45f39`；PR plan 18046915770 / audit 18047570453；Main plan 18047005962 / audit 18047815086。无 FULL 重跑，无玩家验收。

## 10. F20.01 · 核心实现候选

 F20.01 候选：不可变 DynamicObstacles 地图目录和旗标投影，GridMovement 有效地形、动态阻挡结果与初始/新增演员校验、纯 prepareObstacleChange 整组占用/预留预检，返回 PREPARED/UNCHANGED/OCCUPIED/RESERVED；PREPARED 才授权同线程立即提交旗标，不保存另一份状态。旧构造和静态碰撞不变，本批无外置配置或实际会话接入。新增 7 项 Core 测试，本地 Java25 定向编译及 JUnit 11/11（含原 GridMovementTest 4 项），非全量；预计 164 XML / 792（Core345、GDX447），待精确 PR / 独立 Main FULL 实测及 F15 输出比较。F20.02 接入内容与完整安全路线，F21 等 F20.04 验收；正式 v22、战斗数值、图片、剧情、人工集中试玩及既定延期项不变。

- DynamicObstacles.Group 保存定义顺序、不可变格集语义（以不可变 List 保留诊断顺序并拒绝重复格），目录按 ID 与 tile 建索引，地图内同旗标拒绝，跨图全局冲突留 F20.02；64 组、每组 64 格的包含边界已测试。
- GridMovement 新构造直接使用目录自带 CollisionMap 以防几何不一致，接收只读 Predicate<String>（调用方按 GameProgress 缺失 false）；旧构造使用空目录。DYNAMIC_BLOCKED 追加到 MovementResult，保留既有枚举顺序；现有 RuntimeCoordinator/NpcRoutineRuntime 消费 ACCEPTED 或失败，不需要 switch 分支修改。有效地形查询不混入实体占用；静态失败优先，动态失败不创建预留。
- 关闭预检同步遍历整组，返回拒绝的格和实体（先遇到的冲突），不修改旗标、占用或移动过程；PREPARED 含专用旗标和目标值，调用方必须在同一 owner thread、无中间移动/旗标动作的边界立即提交，不允许缓存/异步使用预检结果。幂等 UNCHANGED 不写入。当前批只提供纯预检，真实旗标写入的独占性与终止事件成功语义在 F20.02 校验；测试使用隔离 Map 模拟提交而非实际剧情执行。
- 所有新增 Java if 使用块结构；现有测试不变。尚不接入路线、存档、指令、正式内容或图像，因此不能宣称动态障碍已可在正式游戏中使用。

## 11. F20.01 · 独立工程验收

F20.01 [PR #300](https://github.com/valuetodays/rpg-next/pull/300) 已合并，精确 [PR CI #828](https://github.com/valuetodays/rpg-next/actions/runs/52288349854) 与独立 [Main CI #829](https://github.com/valuetodays/rpg-next/actions/runs/52289557650) FULL SUCCESS，实际 main `4f3229e5de9299c236ec654668e9e213880168b9`。两轮实际 164 XML / 792/792（Core 60 XML/345、GDX 104 XML/447），零失败、错误、跳过；保留 785 个旧 test IDs、新增 7，PR/Main IDs 与 205 条 F15 输出完全一致，scope audit errors=[]。[PR 实证](https://github.com/valuetodays/rpg-next/pull/300#issuecomment-8149371874) / [Main 实证](https://github.com/valuetodays/rpg-next/pull/300#issuecomment-8152438219)。桌面 WGL/OpenGL BLOCKED_ENVIRONMENT，Unicode self-check PASS，非玩家验收。 PR head `8e8e85f599a5f9316a37a903984310a7d027b204` / preview `f93fb780eb7162bdff2474507dc51f16e0b1cf16`；PR XML 18046977849 / plan 18046189656 / audit 18046334809 / desktop 18047586301；Main XML 18048576370 / plan 18048520694 / audit 18046398919 / desktop 18047302764。

## 12. F20.02A · 内部地图元数据及安全校验候选

 F20.02A 候选：EventMap 不可变障碍组元数据与既有构造、EventCatalog 全局专用旗标（禁止普通/嵌套/资源事务写入、整数变量和 NPC presence 冲突）、默认/NPC/显式临时出生格、地图跨图落点、定向门入口及世界 NPC 跨图双端保护。普通交互区域、普通条件与巡逻 waypoint 仍允许。为避免未接通的动态状态被忽略，本批 RuntimeCoordinator 对非空障碍目录 fail closed；不解析外置障碍和 SET_OBSTACLE。8 项 Core 隔离回归，预计 165 XML / 800（Core353、GDX447），未本地编译运行（当前环境无 JDK 编译器），以两轮 FULL 实际 XML 为准。F20.02B 接通有效碰撞/全部运行时路线、存档和专用旗标事务后方可开放外置配置；F20.03 工具、F20.04 综合后才启动 F21 实验。正式 v22、战斗数值、图片、剧情、人工集中试玩及既定延期项不变。

F20.02 拆为 A（内部元数据及静态安全校验）与 B（使能运行时、外置配置和指令；必要时可进一步细分但在完整安全路径之前不开放配置）。EventMap record 保存不可变 List，以保持值相等语义；dynamicObstacles() 按该地图静态碰撞建立索引，不保存旗标状态。旧 11 参数构造及其更短重载委托空 List。保护格无论默认开关都拒绝；临时显式 SpawnActor 校验通过展开动作扫描，跨图 TransferMap 双端及世界 NPC crossing 包括 routine 复用现有目录校验。动态 waypoint 与普通可交互目标不是永久出生或传送落点，不一律禁止。

EventCatalog 先收集全局专用旗标再检查任意地图的写入，复用已有 writtenFlags（包括嵌套 CHOICE、COMMIT_FLAGS、CROSS_NPC、RESOURCE_TRANSACTION）。当前批没有专用写入者，B 批仅允许实际 SET_OBSTACLE 写入，继续检查 ContentPack/ChapterOneMapContent 成员、任务、结局及静态重定位等额外语义冲突，补齐实际存读档与工具识别。RuntimeCoordinator 当前明确拒绝非空障碍组的目录，避免未启用功能悄悄按静态碰撞运行；该门禁只在 B 的完整安全路径验收候选中移除，此阶段不可供剧情作者使用。既有正式配置和 runtime 路径无变化。

## 13. F20.02A · 独立工程验收

F20.02A [PR #301](https://github.com/valuetodays/rpg-next/pull/301) 已合并，精确 [PR CI #830](https://github.com/valuetodays/rpg-next/actions/runs/52309546600) 与独立 [Main CI #831](https://github.com/valuetodays/rpg-next/actions/runs/52319667596) FULL SUCCESS，实际 main `fa28c86a0568c97b945b0410d7bab9283d0bb8fc`。两轮实际 165 XML / 800/800（Core 61 XML/353、GDX 104 XML/447），零失败、错误、跳过；全部 test IDs 及 F15 205 条输出一致，scope audit errors=[]。[独立实证](https://github.com/valuetodays/rpg-next/pull/301#issuecomment-8154645939)。桌面 WGL/OpenGL BLOCKED_ENVIRONMENT，Unicode self-check PASS，非玩家验收。

PR head `bc1c6d0651ccf0107d0e4df48f5fc4eb18304b02`，PR XML 18054884012；Main XML 18061246321 / audit 18060417760 / plan 18058604076 / desktop 18059972900。

## 14. F20.02B1 · 运行时有效通行投影候选

F20.02B1 候选：内部构造的障碍地图接通 GameProgress 有效碰撞、脚本 WalkTo、队员入场、NPC 日程、交互站位、跨图与同版本 runtime snapshot（含 off-map NPC、静态重定位入档校验）。不开放外置解析或专用旗标动作，普通旗标写入限制保持。原 A 临时 fail-closed 测试 ID 保留，契约改为运行时实际阻挡及非法落点拒绝；增加五项 Core 隔离回归，预计 165 XML / 805（Core358、GDX447），未本地运行，待精确 PR 与独立 Main FULL 实测。F20.02B2 补齐 SET_OBSTACLE、角色/旗标冲突校验、外置配置及原子关闭后方可开放作者功能；F20.03 工具、F20.04 综合回归后才启动 F21 实验。正式 v22、数值、图片、剧情、人工集中试玩和既定延期项不变。

- 使用 GridMovement 的单一实时旗标读者；路线规划额外接收 effective terrain predicate，静态几何仍为下限，NPC 的占用/预留及步进规则不变；交互只过滤非法站位，不过滤关闭的目标本身，标签仍按静态几何固定。
- 恢复时专用旗标允许作为已知状态，按存档旗标验证活动实体与所有地图的世界 NPC ledger；拒绝关闭格上的已保存位置，静态重定位不得掩盖非法输入，并保护其旧锚点和 formerBlocked。跨图落点重新按当前旗标构建 movement，NPC passage 双端仍检查。
- B1 仅开放 Java 内部地图结构（测试初始状态/同版本 snapshot），不提供外置语法或动作，普通剧情写入仍被 EventCatalog 拒绝；B2 继续验证 off-grid ledger 占用、原子提交、会话及外置专用角色隔离，在完整门禁通过前不公开配置。原 A 临时构造拒绝测试从临时 gate 转为实际 runtime fail-closed 碰撞和非法落点拒绝，保留 test ID；无删测或跳过。

## 15. F20.02B1 · 独立工程验收

F20.02B1 [PR #302](https://github.com/valuetodays/rpg-next/pull/302) 已合并，精确 [PR CI #832](https://github.com/valuetodays/rpg-next/actions/runs/52323572433) 与独立 [Main CI #833](https://github.com/valuetodays/rpg-next/actions/runs/52327002319) FULL SUCCESS；实际 main `f857f9a8fd97e663fc0b2f24912c24a0d97b7d29`，两轮实际 165 XML / 805/805（Core 61 XML/358、GDX 104 XML/447），零失败、错误、跳过；保留旧 800 个 test IDs，新五项，PR/Main 805 IDs 与 F15 205 条输出完全一致，scope audit errors=[]。[PR 实证](https://github.com/valuetodays/rpg-next/pull/302#issuecomment-8155318247) / [Main 实证](https://github.com/valuetodays/rpg-next/pull/302#issuecomment-8155494234)。桌面 WGL/OpenGL BLOCKED_ENVIRONMENT，Unicode self-check PASS，非玩家验收。

PR head `c79faabe08b2839c6247d4187c357988746d6925` / preview `a80521377270cdc62c1c05d36cb3267928532444`；PR XML 18061482608 / plan 18059779536 / audit 18061512760 / desktop 18060983417；Main XML 18063038511 / plan 18061294336 / audit 18064720660 / desktop 18063797189。

## 16. F20.02B2a · 专用障碍状态动作候选

F20.02B2a 候选：内部 Java SetObstacle 专用终止动作、当前地图/PLAYER/ALL 独占校验、实际占用与预留保护、off-grid NPC ledger 检查、显式开关及幂等、失败和取消不消耗 ONCE、终止动作 trace、旗标角色隔离（任务/物品/迁移、会话成员与结局）。仍不开放外置配置，普通旗标写入门禁不变。新增七项 Core 隔离回归，预计 165 XML / 812（Core365、GDX447），未本地运行；待精确 PR 和独立 Main FULL 实测。F20.02B2b 扩展严格外置解析、完整内容引用和跨图路线保护；F20.03 工具、F20.04 综合后才启动 F21 实验。正式 v22、数值、图片、剧情、人工集中试玩及既定延期项不变。

将 B2 细分为 B2a（内部事件动作、原子运行时及封闭角色）和 B2b（完整外置配置/语法、作者入口和剩余引用检查）。B2a 仅支持 Java 内部构造，不允许 ContentLoader 解析新动作或障碍字段；在完成 B2b 全部门禁前不开放剧情作者配置。

- SetObstacle(obstacleId, blocked) 只引用本地图组；不是任意 flag 写入，不能放在 CHOICE/并行、不能与其他变更混合，仅允许前置 SAY/WAIT/CONFIRM/PLAY_SOUND，必须为 PLAYER/ALL 顶层末项。终止前按既有逻辑重新判断资格、交互、条件。锁定并等待已接受移动稳定；不强行取消行走，不先修改任何旗标。GridMovement.prepareObstacleChange 再检查完整组当前占用及预留；未显示的当前图世界 NPC ledger 亦不能被关闭覆盖，活跃 NPC 按真实位置而不是过期 ledger 判断。
- UNCHANGED 不写入；PREPARED 在同一逻辑线程调用 GameProgress 的既有前置校验及一次旗标提交。拒绝以实际 SET_OBSTACLE FAILED trace 记录，不标记 ONCE 成功；取消为 CANCELLED；动作成功在当前图生效。会话与 journal 保证专用旗标不能用于成员、任务、物品、迁移及结局，避免无关副作用。B2b 再完成所有内容解析和引用检查（包括跨章入口保护）；F20.03 补作者诊断和回放。

## 17. F20.02B2a · 独立工程验收

F20.02B2a [PR #303](https://github.com/valuetodays/rpg-next/pull/303) 已合并。[PR CI #835](https://github.com/valuetodays/rpg-next/actions/runs/52329353368) 与独立 [Main CI #836](https://github.com/valuetodays/rpg-next/actions/runs/52336114832) 均 FULL SUCCESS，main `d1a927634f81e6d638df4177b4002373cfb87eaf`。两轮各 165 XML、812/812（Core 61 XML / 365，GDX 104 XML / 447），零失败、错误及跳过。对照 #833 保留全部 805 个测试标识，新增 7 个 Core，两轮标识相同，三轮 F15 205 条输出按行排序完全一致。plan、Windows 五阶段、audit、build 成功，errors=[]。空格及中文路径桌面均因 WGL/OpenGL 缺失 BLOCKED_ENVIRONMENT，Unicode self-check PASS，未执行玩家验收。

base `f857f9a8fd97e663fc0b2f24912c24a0d97b7d29`，head `74c126d29d49a8decc2d96ab0c8a2365e7d392e4`，preview `f98862fb8f75bc81ab04673cba5136359f064d46`。按 XML / plan / audit / desktop 顺序，PR 制品 18065196564 / 18065340631 / 18062908838 / 18064487719，Main 制品 18066073941 / 18067790731 / 18066309555 / 18068140976，与 #833 XML 18063038511 均下载核对 SHA-256。

## 18. F20.02B2b · 外置配置候选

F20.02B2b 候选：基础内容和章节地图共用障碍组解析及 SET_OBSTACLE，保留声明顺序与严格布尔值，目录提供只读旗标引用，复用既有全局写入隔离及保护格校验，补充独立章节入口保护。新增 5 项 Core 隔离测试，预计 166 XML / 817（370 + 447），待精确 PR 与独立 Main FULL、标识和 F15 比对。正式 v22、综合试玩版、图片、数值及延期项不变。下一阶段 F20.03 工具与手册，F20.04 综合回归后才启动 F21。

采用 §3–4 的键和动作参数。省略 obstacles 或空列表表示无组，声明组必须有非空 tiles、flag 和 blockedWhen。组 ID 和旗标限英文字母、数字、下划线和连字符。章节入口经 ChapterRoute 单独检查，默认开放也不能覆盖落点。测试仅修改内存中的内容副本。

首次 PR CI #837 为 166 XML / 817 项，指令索引一致性测试失败，遗漏 SET_OBSTACLE。将手册动作索引与外置语法同步提前至 B2b，工具说明仍归 F20.03。保留所有测试，重新执行 FULL。

## 19. F20.02B2b 独立工程验收

F20.02B2b [PR #304](https://github.com/valuetodays/rpg-next/pull/304) 已合并，精确 [PR CI #838](https://github.com/valuetodays/rpg-next/actions/runs/52421380032) 与独立 [Main CI #839](https://github.com/valuetodays/rpg-next/actions/runs/52422109228) 均 FULL SUCCESS，main `4d709196422eb9f50be5ec1fad584daf1b02f5c5`。两轮各 166 XML、817/817（Core 370、GDX 447），零失败、错误、跳过，原 812 个测试标识全部保留，新增 5 项。PR/Main 标识一致，F15 共 205 条输出排序后与基线一致。plan、Windows 五阶段、scope audit、build 成功，errors=[]。两种路径的桌面验证均受 WGL/OpenGL 限制 BLOCKED_ENVIRONMENT，Unicode self-check PASS，未执行玩家验收。

base `d1a927634f81e6d638df4177b4002373cfb87eaf`，head `be9bd6bb1ceb0557bbf6ed590382e51bf7049b6d`，preview `21469c8ac0377e94364ce93b83d14a8e7d12f217`。已下载并核对 SHA-256，按 XML / plan / audit / desktop 顺序，PR 18102829043 / 18103760152 / 18102527897 / 18101924389，Main 18102638915 / 18104060303 / 18102169102 / 18102603964。 [独立实证](https://github.com/valuetodays/rpg-next/pull/304#issuecomment-8170100275)。

## 20. F20.03 候选

F20.03 候选：按本地图组和 blockedWhen 解析动作可能写入值，关联依赖及浏览器，审查缺少开启动作的初始关闭组，区分静态潜在通路与实时 scan。V 面板读取状态及最近实际动作，回放新增 obstacle 和 obstacleResult 只读断言，自动寻路使用有效通行。新增 4 项 GDX 隔离测试，预计 167 XML / 821，待精确 PR 和独立 Main FULL。F20.04 综合回归验收后才可启动 F21。正式内容、数值、图片及延期项保持不变。

## 21. F20.03 独立工程验收

F20.03 [PR #305](https://github.com/valuetodays/rpg-next/pull/305) 已合并，精确 [PR CI #840](https://github.com/valuetodays/rpg-next/actions/runs/52423095297) 与独立 [Main CI #841](https://github.com/valuetodays/rpg-next/actions/runs/52424011893) 均 FULL SUCCESS，main `2f27c61e998855efc519260ae481e6c7f3bf0a94`。两轮各 167 XML、821/821（Core 370、GDX 451），零失败、错误、跳过，原 817 个测试标识全部保留，新增 4 项。PR/Main 标识一致，F15 共 205 条输出排序后与基线一致。plan、Windows 五阶段、scope audit、build 成功，errors=[]。两种路径的桌面验证均受 WGL/OpenGL 限制 BLOCKED_ENVIRONMENT，Unicode self-check PASS，未执行玩家验收。

base `4d709196422eb9f50be5ec1fad584daf1b02f5c5`，head `7092667de11b6115fc34f147076af3a9a9294346`，preview `50f240afdb28b59a8a399184d2b64523fe234e22`。已下载并核对 SHA-256，按 XML / plan / audit / desktop 顺序，PR 18102939062 / 18103796170 / 18102224828 / 18103483964，Main 18104630897 / 18103337728 / 18104690845 / 18104640860。 [独立实证](https://github.com/valuetodays/rpg-next/pull/305#issuecomment-8170394964)。

## 22. F20.04 候选

F20.04 候选：隔离章节加载真实输入、绕行、确认取消、ONCE 重试、整组 NPC 预留稳定后拒绝关闭、移出重试、站在开放格实际磁盘存读、非法关闭存档拒绝且原会话不变、换图及新局。回放分离跨图持久状态与单次加载动作历史。结合既有 Core 预留、路线、闭门邻格交互及世界 NPC 回归，新增 3 项 GDX 测试，预计 168 XML / 824，待精确 PR 和独立 Main FULL。工程验收后才启动 F21，正式内容、图片、数值、人工试玩及既定延期项不变。

## 23. F20.04 独立工程验收

F20.04 [PR #306](https://github.com/valuetodays/rpg-next/pull/306) 已合并，精确 [PR CI #842](https://github.com/valuetodays/rpg-next/actions/runs/52424929699) 与独立 [Main CI #843](https://github.com/valuetodays/rpg-next/actions/runs/52425854237) 均 FULL SUCCESS，main `d58b665c5a1c3de8c8d33d40ed29ef5e9cfadde8`。两轮各 168 XML、824/824（Core 370、GDX 454），零失败、错误、跳过，原 821 个测试标识全部保留，新增 3 项。PR/Main 标识一致，F15 共 205 条输出排序后与基线一致。plan、Windows 五阶段、scope audit、build 成功，errors=[]。两种路径的桌面验证均受 WGL/OpenGL 限制 BLOCKED_ENVIRONMENT，Unicode self-check PASS，未执行玩家验收。

base `2f27c61e998855efc519260ae481e6c7f3bf0a94`，head `3af6ea175f676fe41f5532ae25d89e3e47695feb`，preview `19c05ec65389483f17f0b68ba0ddd327f39c173c`。已下载并核对 SHA-256，按 XML / plan / audit / desktop 顺序，PR 18103874412 / 18104576388 / 18104886528 / 18104243733，Main 18105216079 / 18104393553 / 18104202936 / 18103299249。 [独立实证](https://github.com/valuetodays/rpg-next/pull/306#issuecomment-8170652015)。

## 24. F21.01 候选

F19 及 F20 已通过自动化工程验收。F21.01 启动，纯测试侧 DamageResearchTest 对照正式引擎 640 组合成单次命中，记录六种模型/参数的 3840 行 CSV。新增 3 项 GDX 测试，预计 169 XML / 827，待精确 PR 和独立 Main FULL。F21.02 真实路线配对及 F21.03 报告尚未实施。正式公式、内容 v22、综合试玩版、数值、图片及延期项不变。
