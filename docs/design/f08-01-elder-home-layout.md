# F08.01 老人小屋空间与家书分镜详细设计

日期：2026-12-24。状态：原方案工程验收已完成；用户确认缩小的小屋修订已合并，PR/main FULL CI 均通过；实际玩家验收待 F09。
基线：main `56af78406f60fb67c63eb817a868f49b838e49e6`，[CI #438](https://github.com/valuetodays/rpg-next/actions/runs/51501139578) SUCCESS。用户明确恢复 F08.01；F08.02/03 仍按单独增量推进。

## 1. 依据与边界

- [#78 及用户补充](https://github.com/valuetodays/rpg-next/issues/78#issuecomment-7983020289)：未接任务时老人住在小屋，接取后到门外小路等消息，交信后走回家；回访在屋内。委托与商人/脚夫之间须有自然空间间隔，不为增加时长而跑图。
- [F04.02 原剧本](f04-02-family-letter-script.md)、[F04.05 交付](f04-05-family-letter-delivery.md) 是台词、知识边界、持信与终态的基线；[总计划](f06-f09-playtest-implementation-plan.md) 定义 F08.01–03；复用 [厨房世界 NPC 方案](f06-inn-kitchen-npc-routines.md)。
- F08.01 只做 test resources 的 M01 候选副本和小屋 M08 blockout、测试及设计，不向正式 manifest 注册，不激活门、人物或剧情，不改正式 v8、存档格式、生产 Java、原地图、其他任务、正式美术。M06 留给 E05 扩展验收，M07 为厨房，M08 尚未在当前 manifest 注册。
- 无新增剧情、奖励、货币、道具；不启动第二章、RC2 或最终冻结。自动化不是实机视觉验收。

## 2. 外部位置（左下角为 0,0；Tile 32×32）

2026-12-24 用户明确确认：老人房屋从大地图和室内均应缩小，独立 3×3 Tile 外观与 8×7 Tile 室内为本轮正式布局约束。此前借用原住宅组和 12×10 室内的方案由本节及第 3 节替代，历史 CI 记录不改写。

M01 仍为 48×36。西南原住宅组 x=2..7/y=4..10 保持不变；利用原岔路东侧空地 x=11..13/y=8..10，新增独立 3×3 小屋碰撞与 9 格视觉色块，门面朝西，对应现有 x=8..10/y=7..10 小路。原住宅组不改，不改变其他碰撞、建筑、地形、演员/出生点/触发器。无需加长岔路。旧 GID 16 门面提示恢复原状，新房西侧中央用 GID 16 提示门，其余 8 格为 GID 8 临时建筑色块。

| 要素 | 候选逻辑坐标 | 约束 |
| --- | --- | --- |
| 独立建筑 | x=11..13/y=8..10 | 正好 9 格，原为空地 |
| 外部门触发区 | (10,9) | 可走，指向 M08 |
| 出屋出生点 from_elder_home | (9,9) | 不在触发区及 NPC 返程路线 |
| NPC 外部跨图锚点 | (10,9) | 不是玩家出生格 |
| 屋外等待/交信 | (10,7) | 四邻格均可达 |
| 交付主角候选 | (10,6) | 邻接等待者 |
| 伙伴候选 | (11,6) | 避开返程 |
| 回家路 | (10,7) → (10,8) → (10,9) | 逐格移动再跨图 |
| 商人、脚夫 | (4,12)、(4,13) | 原互动保留 |

等待点至商人曼哈顿距离 11（原址为 7），真实碰撞图 BFS 验证道路与原商人/脚夫邻格。候选 M01 相比正式地图仅声明新增 9 格碰撞、9 格视觉色块、新门与出生点、老人等待锚点移动；其余不变。

## 3. M08 小屋室内

8×7（56 Tile，由 120 Tile 缩减约 53.3%），内部 x=1..6/y=1..5。西门与外部门面一致。两张单人床各 1×2、工作桌/修补物 1×1，紧凑但保留通道，彰显老人独居仍留着儿子的床；不增加调查、对白或剧情。仍用原有 blockout tileset，不制作正式美术。

| 要素 | 坐标/占用 |
| --- | --- |
| 西侧出口 | (0,2)，墙体相邻交互门；目标 M01 |
| 玩家出生 | (1,3)，不在 NPC 路线 |
| NPC 室内跨图锚点 | (1,2)，门内可走 |
| 老人初始及回访 | (4,3)，四邻格均可走 |
| 两张床 | x=2/y=4..5 与 x=5/y=4..5 |
| 工作桌/修补物 | (6,5) |
| 接取主角/伙伴候选 | (4,4)、(3,4)，不占返程 |
| 入屋路线 | (1,2) → (2,2) → (3,2) → (4,2) → (4,3)，出屋反向 |

门与出生点不重合；两张床各自独立碰撞，家具旁必有可达站位。固定场景角色不占预定移动格，动态抢占仍须 F08.02 测试。

## 4. 后续接入的状态契约（F08.02，不在本阶段实现）

| 状态 | 老人位置与可交互内容 | 指引 |
| --- | --- | --- |
| 未 q03_started | M08 屋内，同一 NPC，原接取及闲聊 | 只显示已有知识，未接不得暗示家书 |
| 已接、未交 | M08 出门途中→M01 路旁等待；商人、脚夫原事件保持 | 按真实线索指向商人；持信后回老人地点 |
| 已 q03_completed | M01 真实走向门→M08 屋内；后续回访原完成对白 | 不再引导到旧位置 |

同一永久 world NPC identity，HOME=M08、VISIT=M01；接入前核查完整人物名册，不复用已有 ID，不使用姓名/数字作为永久标识。事件仍用本地图槽 elder；不因换地图重置 ONCE 事件或增加副本。保留 q03_started/q03_inquired/q03_letter_received/q03_delivered/q03_completed、可选旁证、商人告知状态，原物品和 scope 生命周期、原终态原子提交及无奖励契约。没有额外任务状态可绕开门禁。

接取对白原义不变；完成后老人自行走出，不能传送到等候格。交信在门外等待格，保持原读信、沉默、家里有他的床、沈柳注视、转身和关于银子的对白；原走远动作改为真实小路走向门，不增加旁白或直说隐性主题。剧情阻塞、玩家抢占、保存恢复与取消必须明确：F08.02 先验证事件移动及跨图的取消语义；不能在终态提交前让持信的玩家失去可交付 NPC。若原动作序列保留要求与跨图可取消性冲突，采用可恢复的分段演出/例程或有证据的回滚，不以跳过移动、提前置完成 flag 或生成第二个 NPC 规避。利用既有 MOVE_TO/NPC_CROSS、NPC routine 与 F07 入场能力，确有引擎缺口先独立复现并上报，不做支线专用生产逻辑。保存点必须覆盖等待、阻塞、跨图中间状态、屋内完成态；既有历史存档兼容策略不扩大。

## 5. 实施及自动化验收

测试专用路径 `engine-gdx/src/test/resources/fixtures/f08-01/village.tmj`、`elder-home.tmj`，使用真实 TMJ 读取器与共享 tileset 语义；测试类 `ElderHomePrototypeTest`。不改变其他测试断言，不 skip。

| ID | 必须通过的断言 |
| --- | --- |
| A01 | 候选地图可由 TiledBlockoutMap 解析，尺寸、图层、id/targetMap、命名出生、actors 与逻辑坐标一致；正式 manifest/地图未启用 M08。 |
| A02 | 全格对照正式 M01 仅新增独立 3×3 小屋 9 格碰撞及视觉，原碰撞对象不变；其他 actors/spawns/triggers 不变；原老人旧格无 actor 锚点，候选老人等待锚点唯一；新增门与出生坐标精确。 |
| A03 | 从初始出生、商人/脚夫实际邻格、药铺/客栈/东出口原入口可达新门及等待区，原交互邻格仍可达；避免路由借用 actor/碰撞格。 |
| A04 | 8×7 小屋家具及墙阻塞，西门存在，玩家出生与 NPC 跨图格均可走且不同；到老人四邻格及家具旁可达；来回路线逐格可走，无穿墙。 |
| A05 | 交付的两名角色候选站位各自可达、相异、与老人及返程路径不冲突；屋外/屋内返程逐格可走且与固定角色和返回出生点不冲突；门/出生不重合，双向目标明确。 |
| A06 | 正式 424 项及新增测试全通过，hosted FULL 五阶段、plan/audit/build 全绿；无测试跳过或标准降低。 |

F08.01 不宣称真实 GameSession 跨图、剧情取消、持信存读档通过：这些为 F08.02、F08.03 的实际 runtime 测试。设计 PR 仅用受信 DOCS 门禁，样板 PR 必须 FULL。main Ruleset 已启用，无 bypass；核对精确 base/head/merge preview、audit errors=[]、build SUCCESS 后合并，再核对 main。托管桌面 BLOCKED_ENVIRONMENT 仍不是真实图形 PASS。最终玩家集中试玩，不要求用户为设计或隔离样板逐次手动验收。

## 6. 退出条件

F08.01 设计及样板均须合并、main CI 成功才进入 F08.02；F08.03 执行四来向、两领队、可选旁证、持信切图/保存/恢复、交付及回访的完整综合回归，F09 再集中实机验收。不关闭 #78 直到正式行为与集中验收完成；不提前发布 RC2。

## 7. 实施记录

设计 [PR #106](https://github.com/valuetodays/rpg-next/pull/106) 已合并至 `f41cba57b902a5157e5a19e92960a7649c35c4e9`，精确 [PR CI #439](https://github.com/valuetodays/rpg-next/actions/runs/51506564306) 与 [main CI #440](https://github.com/valuetodays/rpg-next/actions/runs/51506687050) DOCS SUCCESS，plan/audit/build 成功、Windows 按策略 skipped；PR audit errors=[]，合并前确认 base/head/merge preview 与当前 main 一致。

样板增加两份测试专用 TMJ 与五项 JUnit 测试，真实 Tiled reader 与完整空间目录验证、走格 BFS 避开 actors、M01 全格碰撞与视觉层对照、家具及动线、双向门元数据；独立生成前置检查 58 条可达路线均可达（不是 JUnit 或 CI 证据）。室外门面与室内出口使用既有 GID 16 色块提示，非正式美术。屋外返回出生点位于 NPC 回家路上，F08.02 须明确瞬时占用的等待/让路与续跑，不能把静态路径 PASS 认作运行时无阻塞。正式 v8 / 正式地图 / Java production 保持不变。

## 8. F08.01 工程验收（2026-12-24）

样板 [PR #107](https://github.com/valuetodays/rpg-next/pull/107) 精确 HEAD `a5cbcf35891352a6fe1895b6c2d81760aa42e35e`，base `f41cba57b902a5157e5a19e92960a7649c35c4e9`，merge preview `9f7dc3ef2c845178b1d586101262d4dd01c1b949`。合并前复查 protected main、PR clean 与审计精确 SHA，required build success；squash 至 main `3a207833ab44763e2043009b88fa2bc9710b2bbc`。

| 验证 | PR [#441](https://github.com/valuetodays/rpg-next/actions/runs/51507082968) | main [#442](https://github.com/valuetodays/rpg-next/actions/runs/51507516733) |
| --- | --- | --- |
| scope / execution | FULL / FULL | FULL / FULL |
| JUnit（实际下载 ZIP、解析 XML） | 429（229 core + 200 gdx），0 failure/error/skipped | 429（229 core + 200 gdx），0 failure/error/skipped |
| ElderHomePrototypeTest | 5/5 PASS | 5/5 PASS |
| build-test、install-dist、content-update、native-e05、desktop 五阶段 | success | success |
| plan / audit / required build | success，errors=[] | success，errors=[] |
| 真实桌面 | BLOCKED_ENVIRONMENT（WGL） | BLOCKED_ENVIRONMENT |
| 额外发行包工程验证 | delivery_required=false，按策略 skipped | delivery_required=false，按策略 skipped |

报告 artifact [PR XML ZIP](https://github.com/valuetodays/rpg-next/actions/runs/51507082968/artifacts/17736031369)、[main XML ZIP](https://github.com/valuetodays/rpg-next/actions/runs/51507516733/artifacts/17735712300)。A01–A05 实际 JUnit 通过，A06 工程门禁满足。原生 E05 与正式 v8 内容回退成功、Unicode 自检通过；真实图形未被验证。F08.01 完成；F08.02 尚未启动，下一步按第 4 节正式迁入同一永久 NPC、门与生命周期，单独 PR 和 FULL CI，不改原剧情语义；#78 保持开放，正式美术、第二章、RC2 暂停。

## 9. 用户确认尺寸修订（已验收）

保留历史第 7–8 节原尺寸验证证据，不将其当作本轮结果。独立小屋 3×3 Tile，室内 8×7 Tile；场景坐标与隔离 TMJ 同步更新，生产 v8 不变。原五项 JUnit 继续全量执行，增加严格 9 格新增碰撞、原视觉逐格保留、两个出生点与 NPC 返程分离、屋内接取座位可达断言。独立生成预检：两图全部出生点、演员至少一个邻格和计划目标可达（非 CI 证据）。[PR #109](https://github.com/valuetodays/rpg-next/pull/109) 已合并至 main `587b0ca27ac95d8af501b661c2e80ec899966665`，精确 HEAD `6b56fb94ec5db2981c1108f486bceb3ab14af07f` / merge preview `002e2585e9d7742bc73d5a35753a4f1051965a8d`，base `8881983bc99a8a361d28a84380adc04d8c435f36`。[PR #445](https://github.com/valuetodays/rpg-next/actions/runs/51511153549) / [main #446](https://github.com/valuetodays/rpg-next/actions/runs/51511544571) FULL SUCCESS，五阶段、plan/audit/build 成功、errors=[]，实际两份 XML 各 429（229 core +200 gdx），0 failure/error/skipped，5/5 小屋测试通过。实际 desktop BLOCKED_ENVIRONMENT。生产 v8 不变。F08.01 尺寸修订验收完成。

F08.02A 实际引擎校核补充：EventCatalog 将玩家转场触发格及出生格列为 NPC passage 禁用格，故第 2 节的 NPC 跨图锚点为静态样板候选，正式接入必须改为相邻独立格，门面、房屋尺寸、玩家出生/等待位不改变。详见 [F08.02A 通用受保护跨图](f08-02a-guarded-npc-departure.md)。
