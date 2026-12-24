# F08.01 老人小屋空间与家书分镜详细设计

日期：2026-12-24。状态：F08.01 工程样板已合并，PR 与 main FULL CI 均通过；实际玩家验收待 F09。
基线：main `56af78406f60fb67c63eb817a868f49b838e49e6`，[CI #438](https://github.com/valuetodays/rpg-next/actions/runs/51501139578) SUCCESS。用户明确恢复 F08.01；F08.02/03 仍按单独增量推进。

## 1. 依据与边界

- [#78 及用户补充](https://github.com/valuetodays/rpg-next/issues/78#issuecomment-7983020289)：未接任务时老人住在小屋，接取后到门外小路等消息，交信后走回家；回访在屋内。委托与商人/脚夫之间须有自然空间间隔，不为增加时长而跑图。
- [F04.02 原剧本](f04-02-family-letter-script.md)、[F04.05 交付](f04-05-family-letter-delivery.md) 是台词、知识边界、持信与终态的基线；[总计划](f06-f09-playtest-implementation-plan.md) 定义 F08.01–03；复用 [厨房世界 NPC 方案](f06-inn-kitchen-npc-routines.md)。
- F08.01 只做 test resources 的 M01 候选副本和小屋 M08 blockout、测试及设计，不向正式 manifest 注册，不激活门、人物或剧情，不改正式 v8、存档格式、生产 Java、原地图、其他任务、正式美术。M06 留给 E05 扩展验收，M07 为厨房，M08 尚未在当前 manifest 注册。
- 无新增剧情、奖励、货币、道具；不启动第二章、RC2 或最终冻结。自动化不是实机视觉验收。

## 2. 外部位置（左下角为 0,0；Tile 32×32）

实际 M01 为 48×36，西南住宅碰撞 x=2..7/y=4..10，现有岔路装饰 x=8..10/y=7..10，商人(4,12)、脚夫(4,13)、老人现址(11,12)。不改村庄边界、溪桥、地形、其他建筑或出生点。利用现有西南住宅组东侧作为小屋门面，在 x=8..10 的既有小路上进入。F08.01 不拆除建筑碰撞，只增门面提示和门点；保留住宅组其余部分。门面只用已有 blockout tileset，正式外观以后统一处理。

| 要素 | 候选逻辑坐标 | 约束 |
| --- | --- | --- |
| 外部门触发区 | (8,8) | 可走，指向 M08，实际入户方式沿用相邻门契约 |
| 出屋出生点 from_elder_home | (9,8) | 不在触发区，出屋不会立即反弹 |
| NPC 外部跨图锚点 | (8,8) | 不是玩家出生格 |
| 屋外等待/交信 | (10,7) | NPC 单格锚点，玩家四来向至少有实际可达邻格 |
| 交付主角候选 | (10,6) | 与等待者邻接，不占回家路线 |
| 伙伴候选 | (11,6) | 不占主角格，避开原有演员和返程 |
| 回家路 | (10,7) → (10,8) → (9,8) → (8,8) | 逐格移动再跨图，玩家不被带走 |
| 商人、脚夫 | (4,12)、(4,13) | 不移动，原互动站位保留 |

等待点至商人曼哈顿距离 11（原址为 7），实际路线需用真实碰撞图及避障测试，不把曼哈顿距离当作路径证明。候选路与西侧市场主路连接，无专用绕路。原老人在样板中移至新等待锚点；候选 M01 与正式 M01 对照时，仅允许这个演员锚点、新门及出生点和门面 tile 的声明差异；所有碰撞不变、其他触发与演员不变。

## 3. M08 小屋室内

12×10，四周墙体，内部 x=1..10/y=1..8。候选东门与外部门面方向一致，室内角色从 (10,2) 走向屋内，玩家出生独立。仅复用现有色块资源。两张床、旧桌和修补物件用于生活气息，不产生调查、交互或剧情；不刻意写悲情标签。家具布局是技术样板，允许后续在不破坏路径条件下微调。

| 要素 | 坐标/占用 |
| --- | --- |
| 东侧出口 | (11,2)，墙体相邻交互门；目标 M01 |
| 玩家出生 | (10,3)，远离出口触发 |
| NPC 室内跨图锚点 | (10,2)，门内可行走 |
| 老人初始及回访 | (5,5)，周围留四侧可走格 |
| 两床 | x=2..3/y=7..8 与 x=5..6/y=7..8 |
| 工作桌/修补物 | x=8..9/y=7..8 |
| 其余 | 保留空地，尤其 x=4..10/y=2..6 |

NPC 入屋路线候选 (10,2)→(9,2)→(8,2)→(7,2)→(6,2)→(5,2)→(5,3)→(5,4)→(5,5)，出屋反向。室内接取站位候选主角(5,4)、伙伴(6,4)，若人物动作冲突由 F08.02 依据 F07 合法站位方案调整。家具是碰撞体；门触发区与实际出生/跨图锚点区分，不出现无法互动的墙内站位或传送即反弹。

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
| A02 | 全格对照正式 M01 碰撞不变；其他 actors/spawns/triggers 不变；原老人旧格无 actor 锚点，候选老人等待锚点唯一；新增门与出生坐标精确。 |
| A03 | 从初始出生、商人/脚夫实际邻格、药铺/客栈/东出口原入口可达新门及等待区，原交互邻格仍可达；避免路由借用 actor/碰撞格。 |
| A04 | 小屋家具及墙阻塞，东门存在，玩家出生与 NPC 跨图格均可走且不同；到老人四邻格及家具旁可达；来回路线逐格可走，无穿墙。 |
| A05 | 交付的两名角色候选站位各自可达、相异、与老人及返程路径不冲突；屋外返程逐格可走；门/出生不重合，双向目标明确。 |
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
