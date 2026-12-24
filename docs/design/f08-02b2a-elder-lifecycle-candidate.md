# F08.02B2A · 老人生命周期真实外置包候选

日期：2026-12-24。F08.02B1 [PR #111](https://github.com/valuetodays/rpg-next/pull/111) 合并至 `721e9b97605ca1a5e800dc56161e1286ef0ce86e`，[PR CI #452](https://github.com/valuetodays/rpg-next/actions/runs/51515031696) 与 [main CI #453](https://github.com/valuetodays/rpg-next/actions/runs/51515593006) FULL SUCCESS；两份实际 XML 各 438/438（235 core、203 gdx），0 failure/error/skipped，新增三项全部通过，五阶段 success、audit errors=[]、最终 build success。PR head 90864f314d4fc9c3d23403e55987a2889ed469ce，base 56cf82a50e8097a5e7bfdb68f23e4c2df7e30a92，merge preview fbf6c90ce19f882afc210223e1fb819ddb3f0c80 均核验；Protect main active、无 bypass。delivery 按策略 skipped，实际桌面 BLOCKED_ENVIRONMENT。

基于 B1 的交互式墙门。B2 拆为 A（真实外置包/完整支线候选）和 B（单次正式内容迁移及原全量集成用例适配），避免主线与原 Q03 在未验证的阶段被半激活。B2A 只改 test resources、测试和文档，不改正式 v8、生产 Java、正式美术或存档格式。

## 配置与场景

候选 overlay 直接从正式 v8 的 Q03 事件迁移：保留逐句 SAY 原文、说话人、任务旗标、守卫、ONCE、优先级、领队作用域、家书、资源及原商人/脚夫线索事件；仅更改必要场景坐标、朝向、屋内外槽及终结操作。正式迁移前以候选数据/实际测试为基线，不重写对白。
- 候选永久世界 NPC char_g（不属于队伍成长名册；已有 char_e/f 不变），M08 HOME、M01 VISIT；不在两地图同时生成。正式身份分配待 B2B 一并归档。
- M08 8×7、两床和修补桌不动，留 elder 家中 (4,3)、独立 passage (1,2)；player 入口 (1,3)，墙门 (0,2)；新增 scene-only 伙伴锚点 (3,4)，接取场景 player (4,4)、伙伴 (3,4)。起始重定位 elder，原台词后实际走向 (1,2)，终结 `NPC_CROSS_COMMIT` 到 M01 (10,8)，同时 q03_started=true。原屋内聊天 ONCE 留在 M08。
- M01 小屋仍 3×3；player 门 (10,9)、出屋 (9,9)，elder 等待点 (10,7)。到达后 MOVE 和 WAIT routine 在本地走到等待点；不使用自动跨图例程。交信 player (10,6)、伙伴 (11,6)，先重新锚定 elder，再保持原剧情顺序步行 (10,7)→(10,8)→(10,9)→(10,10)，终结 `NPC_CROSS_COMMIT` M08 (1,2)，同步 q03_delivered/completed，当前地图不转场、家书不额外增删；原台词及回家后的日常提示在 M08。M08 本地 routine 走回 (4,3)。候选屋外 passage 与玩家门/出生不同，经过门的 NPC 场景动作不触发玩家转场。
- 守卫失败，老人仍在源地图最后实际提交格，无任务 ONCE、家书或完成旗标误写；放开事件后例程可回锚点，存读档、修正守卫再交互。拒绝不回滚已播放动作，沿用 A 的事务语义。

## 验证范围

两项新增 JUnit 端到端候选用例，使用 StoryContentBundle 实际导出及加载、GameSession 玩家输入、真实剧情开调查、任务日志、磁盘存读档；不直接 seed 剧情标志。覆盖原台词等价、未接/接取/等待时的唯一 NPC、空屋往返、四方向交信、三个真实行走格及玩家不转场、家书/旗标/资源/作用域、返回小屋日常对话、报告商人，以及两个终结 guard 分别拒绝、存档、修正外置包并重试。保留全部 438 既有用例；不将候选 CI 结果宣称正式内容 QA。等待 FULL PR/main CI，实机图形仍待 F09。

B2B 将使用经验证的 overlay 迁移正式 manifest、地图、剧情与身份标准，重新适配 FamilyLetterQuestContentTest 的接取/交付取消、守卫拒绝、阻塞、队伍条件、四方向、作用域等全部测试，更新 ChapterOnePlaythroughTest 主线与 E05 集成、地图/安装/门户/故事测试；保留 F08.01 几何回归（用明确冻结基线而非删断言）。同时核对 F08.03 范围。无新故事、正式美术、第二章或 RC2。


首次 [CI #454](https://github.com/valuetodays/rpg-next/actions/runs/51516255742) 在 engine-gdx:compileTestJava 失败：候选 overlay 行遍历的 lambda 引用之后重新赋值的局部变量 line（第 260 行），不满足 Java effectively-final。改为独立 original 捕获与 line 变换变量；未运行新场景测试，不降低断言、不改候选剧情或生产内容。重新 FULL 验证。

## 门禁结果

F08.02B2A [PR #112](https://github.com/valuetodays/rpg-next/pull/112) merged at `5e6f3af5bb5055c3b5ab912e2f16e51647f982c9`. [PR #455](https://github.com/valuetodays/rpg-next/actions/runs/51516512380) and [main #456](https://github.com/valuetodays/rpg-next/actions/runs/51518154679) FULL SUCCESS; actual JUnit XML archives each 440/440 (235 core, 205 gdx), 0 failure/error/skipped; five stages success, audit errors=[], final build success. Exact PR head `99d265dfb6f90d3648d296c5b3df4a00d5721d87`, base `721e9b97605ca1a5e800dc56161e1286ef0ce86e`, merge preview `97ca871466db9134a9256c76e6e81696e7f648a9` checked; Protect main active, no bypass. Delivery skipped by policy; desktop BLOCKED_ENVIRONMENT.
