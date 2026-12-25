# RPG Next — AI Engineering Instructions

## Current handoff · F10.07A1 spatial audit (2026-12-25)

F10.06D [PR #165](https://github.com/valuetodays/rpg-next/pull/165) / [PR CI #537](https://github.com/valuetodays/rpg-next/actions/runs/51722812855) / [main CI #538](https://github.com/valuetodays/rpg-next/actions/runs/51726704016) FULL SUCCESS，main `54069170a1cdd407b78a58888bf5e58ea619d66c`；实际 XML 两次均 525/525（255 core、270 gdx），0 failure/error/skip，audit errors=[]，desktop BLOCKED_ENVIRONMENT。[证据](https://github.com/valuetodays/rpg-next/pull/165#issuecomment-8056340002)。 F10.07A1 纯文档：正式7图静态碰撞/可达/边界审计，M01/M04 150/105 个边界阻挡格仅有基础地面；地理接缝候选 M04 原点 (48,3)，单格门守卫保留；常住/经营/来客空间规划及 A2/A3/A4/B 分批。[设计](docs/design/f10-07a1-map-spatial-audit.md)。零生产资源/Java/测试变化，待 DOCS PR/main；A2 才隔离资源+自动化，正式 v17 仍不变。#125/#133/#121 与 #123/#124/#132 保持开放；F10.09B、F10.10、#122、正式美术、第二章、RC2 暂缓。

## Current handoff · F10.06D debug-room map objects (2026-12-25)

F10.06C [PR #164](https://github.com/valuetodays/rpg-next/pull/164) / [PR CI #535](https://github.com/valuetodays/rpg-next/actions/runs/51718855075) / [main CI #536](https://github.com/valuetodays/rpg-next/actions/runs/51719308535) FULL SUCCESS，main `c00b1c4fd814383783eb53aaba4365dd7241dad2`；实际 XML 两次均 523/523（255 core、268 gdx），0 failure/error/skip，audit errors=[]，desktop BLOCKED_ENVIRONMENT。[证据](https://github.com/valuetodays/rpg-next/pull/164#issuecomment-8055115066)。 D 候选：调试包 revision debug-room-f10-06d，原 12 站点中 gain_item 普通物件、chest/batch_receipts CHEST，保持原地图、奖励和隔离重触发；真实 ONCE、磁盘存读档、容量失败与重试、正式隔离回归，保留523项并新增2项（预计525）。零生产 Java/资源改动，正式 v17 不变；待 FULL PR/main 和集中桌面视觉验收。#123/#124/#132 仍开放，正式宝箱位置/数量/奖励待决；随后 F10.07A 先空间审计与规划。F10.09B、F10.10、#122、正式美术、第二章、RC2 暂缓。 [设计](docs/design/f10-06d-debug-room-map-objects.md)。

## Current handoff · F10.06C isolated chest lifecycle (2026-12-25)

F10.06B [PR #163](https://github.com/valuetodays/rpg-next/pull/163) / [PR CI #533](https://github.com/valuetodays/rpg-next/actions/runs/51713981182) / [main CI #534](https://github.com/valuetodays/rpg-next/actions/runs/51714490239) FULL SUCCESS，main `1123d4d3d0fe20d3b435d63f4328960f78cf2337`；实际 XML 两次均 518/518（253 core、265 gdx），0 failure/error/skip，audit errors=[]，desktop BLOCKED_ENVIRONMENT。[证据](https://github.com/valuetodays/rpg-next/pull/163#issuecomment-8054310546)。C 候选：通用物件 kind=CHEST、可选 openedImage，绑定唯一单格 ONCE LOOT，成功后保留空箱外观，复用 completedOnce、奖励原子事务和已有提示；无独立存档字段。旧 LOOT/药草语义不变，正式 v17 零资源改动；新增5项（预计523），待 FULL PR/main。#124 正式宝箱位置/数量/奖励待决，#123/#124 仍开放；D 调试小屋后续，F10.09B、F10.10、#122、正式美术、第二章、RC2 暂缓。 [Design](docs/design/f10-06c-chest-object-lifecycle.md).

## Current handoff · F10.06B formal white-edge herb (2026-12-25)

F10.06A [PR #162](https://github.com/valuetodays/rpg-next/pull/162) / [PR CI #530](https://github.com/valuetodays/rpg-next/actions/runs/51711148739) / [main CI #531](https://github.com/valuetodays/rpg-next/actions/runs/51711601916) FULL SUCCESS，main `30f595162e4bf2c0ceaace80fd318006edf8ee95`；实际 XML 两次均 517/517（253 core、264 gdx），0 failure/error/skip，audit errors=[]，desktop BLOCKED_ENVIRONMENT。[证据](https://github.com/valuetodays/rpg-next/pull/162#issuecomment-8053868498)。F10.06B 正式 v17 候选：M04 (17,8) 白沿草物件绑定现有 q02_collect，复用原任务、队伍、完成与保存状态，显示单格物件及既有 SIDE 标记，采集成功立即消失；占位样式、不制作正式草药图。零生产 Java、零地图/剧情事件改动，保留517旧测试，再新增1项（预计518）并增强缺队员及旧无物件配置回归。待 FULL PR/main。#123 保留实机验收，#124 C 隔离宝箱，D 调试小屋；正式奖励待决。F10.09B、F10.10、#122、正式美术、第二章、RC2 暂缓。 [Design](docs/design/f10-06b-formal-herb-object.md).

## Current handoff · F10.06A map object lifecycle (2026-12-25)

F10.05B2 [PR #161](https://github.com/valuetodays/rpg-next/pull/161) / [PR CI #528](https://github.com/valuetodays/rpg-next/actions/runs/51708830927) / [main CI #529](https://github.com/valuetodays/rpg-next/actions/runs/51709220279) FULL SUCCESS，main `be2d89c7b011d314b23933e7c97051c31e0e0a94`；实际 XML 两次均 513/513（251 core、262 gdx），0 failure/error/skip，audit errors=[]，desktop BLOCKED_ENVIRONMENT。[证据](https://github.com/valuetodays/rpg-next/pull/161#issuecomment-8053473904)。F10.06A 候选：外置地图物件、地图局部 ID/固定锚点/可选静态图像、MAP 碰撞策略；复用 ONCE REGION 事件非空间资格及成功完成状态，纯装饰可用旗标；不另建存档状态，不改正式 v16、剧情、奖励。保留513旧测试，新增4项（预计517），待 FULL PR/main。B 接入正式白沿草，C 隔离宝箱，D 调试小屋；#123/#124 保留，正式奖励待决。F10.09B、F10.10、#122、正式美术、第二章、RC2 暂缓。 [Design](docs/design/f10-06a-map-object-lifecycle.md).

## Current handoff · F10.05B2 formal task markers (2026-12-25)

F10.05B1 [PR #160](https://github.com/valuetodays/rpg-next/pull/160) / [PR CI #525](https://github.com/valuetodays/rpg-next/actions/runs/51705965160) / [main CI #526](https://github.com/valuetodays/rpg-next/actions/runs/51706523930) FULL SUCCESS，main `6c594c5290273722e05db82b418b39516b642adf`；实际 XML 两次均509/509（249 core、260 gdx），0 failure/error/skip，audit errors=[]、desktop BLOCKED_ENVIRONMENT。[合并后证据](https://github.com/valuetodays/rpg-next/pull/160#issuecomment-8052999038)。B2 正式 v16 候选：事件可选 taskHint（MAIN/SIDE/DISCOVERY），39 个显式标记，复用 B1 真实资格、单个固定合法锚点、独立 E 准备状态；HUD 菱形/三角/圆点及图例，保留六芒星与交易、旧资源无标识时保留旧调查 UI。原剧情/地图/存档不改；保留509旧测试，新增4项（预计513），加强 Q02 真实回归，待 FULL PR/main。#120/#126 保留实机集中验收；F10.09B、F10.10、#122、正式美术、第二章、RC2 暂缓。 [Design](docs/design/f10-05b2-formal-task-markers.md).

## Current handoff · F10.05B1 interaction target projection (2026-12-25)

F10.05A2 [PR #159](https://github.com/valuetodays/rpg-next/pull/159) / [PR CI #523](https://github.com/valuetodays/rpg-next/actions/runs/51703959822) / [main CI #524](https://github.com/valuetodays/rpg-next/actions/runs/51704373308) FULL SUCCESS，main `41fcda74aad5d7a98948a09fb1ba80ffa15084a4`；实际 XML 两次均 506/506（247 core、259 gdx），0 failure/error/skip，audit errors=[]、desktop BLOCKED_ENVIRONMENT。B1 候选：统一商店和显式任务事件的只读交互目标投影，真实 NPC 优先级、重复/资源/空间守卫、当前面向、动态占用；保持调度区域队列语义，保留旧 HUD 和调查 API、正式 v15 不变。新增3项回归（预计509），待 FULL PR/main；B2 再接入正式主支线与传送图标。#120/#126 不关闭；F10.09B、F10.10、#122、正式美术、第二章、RC2 暂缓。 [Design](docs/design/f10-05b1-interaction-target-projection.md).

## Current handoff · F10.05A2 single-cell formal shop counters (2026-12-25)

F10.05A1 [PR #158](https://github.com/valuetodays/rpg-next/pull/158) / [PR CI #520](https://github.com/valuetodays/rpg-next/actions/runs/51701672872) / [main CI #521](https://github.com/valuetodays/rpg-next/actions/runs/51702100046) FULL SUCCESS，main `1df848f4a7e222fab2c1012b3138e6c125258d05`；实际 XML 两次均504/504（247 core、257 gdx），0 failure/error/skip，audit errors=[]、desktop BLOCKED_ENVIRONMENT。A2 正式 v15 候选，M01 (31,12) 与 M03 (14,9) 单格交易；M03 顾客侧前排中心开凹位 (14,8)，经营者原坐标 (14,10) 不变。主线左列、右列加原右端列，6 格不减；Q02 两个区域及实际接近路径原样，事件/台词/价格/守卫不改，零生产 Java。保留504旧测试（A1 多格用隔离实包），新增2项真实回归（预计506），待 FULL PR/main。#120 实机仍待集中验收，不关闭。F10.09B、F10.10、#122、正式美术、第二章、RC2 暂缓。 [Design](docs/design/f10-05a2-single-cell-shop-counters.md).

## Current handoff · F10.05A1 fixed shop marker anchor (2026-12-25)

F10.04C [PR #157](https://github.com/valuetodays/rpg-next/pull/157) / [PR CI #517](https://github.com/valuetodays/rpg-next/actions/runs/51699568189) / [main CI #518](https://github.com/valuetodays/rpg-next/actions/runs/51700124988) FULL SUCCESS，main `d73d9f8cf4d795b63afeb258ad6336fc37275919`；实际 XML 502/502（246 core、256 gdx），0 failure/error/skip，audit errors=[]、desktop BLOCKED_ENVIRONMENT。F10.05A1 候选将商店固定标签与动态合法目标、即时 E 交易分离；静态可接近目标中心及确定性平局规则，原 EventMatcher 资格/优先级不变。正式 v14、地图/剧情/价格不变，新增两项回归（预计504），待 FULL PR/main。A2 再迁移正前方单格交易及核查主支线；#120 未关闭，实际桌面待集中验收。F10.09B、F10.10、#122、正式美术、第二章、RC2 暂缓。 [Design](docs/design/f10-05a1-fixed-shop-marker-anchor.md).

## Current handoff · F10.04C Q01 character readability (2026-12-25)

F10.04B [PR #156](https://github.com/valuetodays/rpg-next/pull/156) / [PR CI #515](https://github.com/valuetodays/rpg-next/actions/runs/51698127838) / [main CI #516](https://github.com/valuetodays/rpg-next/actions/runs/51698634751) FULL SUCCESS，main `55d3f236d3b385eecc3cb38f2e233ce979443447`；实际 XML 两次均501/501（246 core、255 gdx），零 failure/error/skip，audit errors=[]、desktop BLOCKED_ENVIRONMENT。C 正式 v14 候选：#119 纸鸢孩子展示名和九处说话人统一「爱玩的小孩子」，同步地图元数据；#134 首次提及梁平原句加入「我儿子」，保留人物、后续台词、任务守卫/物品/银两/存档，零生产 Java。保留501旧测试，新增一项资源一致性回归（预计502），加强真实 Q01 逐帧对白断言。待 FULL PR/main；实际玩家集中验收、#119/#134 不关闭；F10.09B、F10.10、#122、正式美术、第二章、RC2 继续暂缓。 [Design](docs/design/f10-04c-character-readability.md).

## Current handoff · F10.04B elder return before private dialogue (2026-12-25)

F10.04A2c [PR #155](https://github.com/valuetodays/rpg-next/pull/155) / [PR CI #513](https://github.com/valuetodays/rpg-next/actions/runs/51622529497) / [main CI #514](https://github.com/valuetodays/rpg-next/actions/runs/51623079647) FULL SUCCESS，main `0349740e9813400cee5ec5ef3cccebd3b9f34cdd`；本轮重新下载实际 XML 两次各 500/500（246 core、254 gdx），0 failure/error/skip，audit errors=[]、desktop BLOCKED_ENVIRONMENT。B 正式 v13 候选：Q03 原三步走到 M01(10,10) 后先安全跨图进入 M08(1,3)，再播放原私下对白及清理，保留身份 char_g、台词、朝向、任务守卫、银两、存档结构；保留全部旧测试，新增一项非法尾段与当前版本存档重试（预计 501），待 FULL PR/main。F10.09B、F10.10、#122、正式美术、第二章、RC2 暂缓，不关闭反馈。 [Design](docs/design/f10-04b-elder-return-before-private-dialogue.md).

## Current handoff · F10.04A2c production pharmacy lifecycle (2026-12-25)

F10.04A2b [PR #154](https://github.com/valuetodays/rpg-next/pull/154) / [PR CI #510](https://github.com/valuetodays/rpg-next/actions/runs/51618879479) / [main CI #511](https://github.com/valuetodays/rpg-next/actions/runs/51619600019) FULL SUCCESS，main `ae6ccafd3daa2453361b0eecb9be551a125e7ade`，实际 XML 各 500/500（246 core、254 gdx），0 failure/error/skip，audit errors=[]、desktop BLOCKED_ENVIRONMENT。A2c 正式内容 v12：妇人 char_h 绑定 M01 HOME/M03 VISIT、两端独立 passage，先实际离场再私下对白，领队作用域、既有任务守卫、原文及经济不变。保留 500 项测试（A2a 终末跨图变体单独测试，A2b 正式副本直接回归），更新原正式交付时点与门审计契约，待 FULL PR/main。F10.04B 再处理老人；F10.10、F10.09B、#122、正式美术、第二章、RC2 暂缓，不关闭反馈。 [Design](docs/design/f10-04a2c-production-pharmacy-lifecycle.md).

## Current handoff · F10.04A2b preflighted guarded scene tail (2026-12-24)

F10.04A2a PR #151 / [PR CI #506](https://github.com/valuetodays/rpg-next/actions/runs/51612883785) / [main CI #507](https://github.com/valuetodays/rpg-next/actions/runs/51613377602) FULL SUCCESS，495/495（243 core、252 gdx），0 failure/error/skip，audit errors=[]、desktop BLOCKED_ENVIRONMENT。F10.10 仅文档 PR #153 / main #509 DOCS SUCCESS，基线 main `5b294b356930677ecd1ef92ee0c6614fb26676ee`。A2b 显式 sceneTail=true 候选：跨图前预检后续 FACE、普通 SAY/WAIT、末尾临时 DESPAWN 与 RESTORE scope，限制不变更队伍；隔离 Q02 实际离场后私下对白，保留原台词/朝向/剧情和外层领队。新增 5 项（预计 500），旧测试不变，待 FULL PR/main。A2c 才迁移正式 v11。F10.10、F10.09B、#122、正式美术、第二章、RC2 不实施；不关闭反馈。 [Design](docs/design/f10-04a2b-guarded-scene-tail.md).

## Current handoff · F10.10 requested battle participation restriction (documentation only)

F10.04A2a [PR #151](https://github.com/valuetodays/rpg-next/pull/151) / [PR CI #506](https://github.com/valuetodays/rpg-next/actions/runs/51612883785) / [main CI #507](https://github.com/valuetodays/rpg-next/actions/runs/51613377602) FULL SUCCESS，main `911a22e95f62149210570a52f6cb84bae16dedca`，两次 XML 495/495（243 core、252 gdx），0 failure/error/skip、audit errors=[]、desktop BLOCKED_ENVIRONMENT；A2a 已验证 runtime M01(19,20)/M03(9,1) 独立 passage，正式 v11 未改。2026-12-24 用户追加 [#152](https://github.com/valuetodays/rpg-next/issues/152) · **F10.10 剧情临时限制参战资格**：队员仍在队伍中，但可因伤或其他剧情原因不参加某场战斗，战后可恢复资格。独立通用引擎待办，先记录、不实施；不改变当前 F10.04A2b→A2c、F10.04B/C 顺序，详细设计/实施时机另行确认。 [Design](docs/design/f10-10-story-battle-participation.md). No F10.10 implementation or issue closure; continue F10.04A2b after docs gate.

## Current handoff · F10.04A2a pharmacy customer candidate (2026-12-24)

F10.04A1 PR #150 / [PR CI #503](https://github.com/valuetodays/rpg-next/actions/runs/51606552936) / [main CI #504](https://github.com/valuetodays/rpg-next/actions/runs/51607168702) FULL SUCCESS，main `3ea5cc5e55ce6b52c125f81f6ca9815ad7fea066`，两次 XML 492/492（243 core、249 gdx），0 failure/error/skip、audit errors=[]、desktop BLOCKED_ENVIRONMENT。A2a 先在真实外置包隔离候选绑定妇人 char_h，M01 HOME 22,20、M03 VISIT 10,7、双向独立 passage M01 19,20 / M03 9,1；保留原终结事务和对白次序，新增 3 项测试（预计 495）。不改正式 v11 或生产 Java。随后 A2b 完善离场后的朝向/伙伴清理/领队作用域，再迁移正式剧情。F10.09B、#122、正式美术、第二章、RC2 暂缓，不关闭反馈。 [Design](docs/design/f10-04a2a-pharmacy-customer-candidate.md).

## Current handoff · F10.04A1 guarded departure dialogue tail (2026-12-24)

F10.03B2 PR #149 / [PR CI #501](https://github.com/valuetodays/rpg-next/actions/runs/51603217306) / [main CI #502](https://github.com/valuetodays/rpg-next/actions/runs/51604061478) FULL SUCCESS，main `2bbc457a459c4c67911a6b680c84269ce4d5e723`，XML 两次 487/487（238 core、249 gdx），零 failure/error/skip，audit errors=[]，桌面 BLOCKED_ENVIRONMENT。F10.04A1 候选仅增加 opt-in NPC_CROSS_COMMIT dialogueTail=true，同一事件内原子离场后仅允许普通 SAY/WAIT，ONCE、PLAYER、ALL；保留原末尾守卫约束及 487 旧测试，新增 5 项。正式 v11 内容不变。待 FULL PR/main；A2 再解决妇人真实路线、临时领队/伙伴清理与原对白朝向后迁移。F10.09B、#122、正式美术、Chapter 02、RC2 暂缓，不关闭反馈。 [Design](docs/design/f10-04a1-guarded-departure-dialogue.md).

## Current handoff · F10.03B2 formal elder home door (2026-12-24)

F10.03B1 PR #148 / [PR CI #499](https://github.com/valuetodays/rpg-next/actions/runs/51601500911) / [main CI #500](https://github.com/valuetodays/rpg-next/actions/runs/51602047445) FULL SUCCESS，main `a0997ee0d830bf3328820a6c66570e5130f96e25`，实际 XML 两次 487/487（238 core、249 gdx），零 failure/error/skip，audit errors=[]，桌面 BLOCKED_ENVIRONMENT。 B2 正式迁移 M08：触碰标记 (1,2)、玩家落点 (2,2) RIGHT、村庄落点 (9,9) LEFT、老人 passage (1,3)，正式 revision v11。保持墙体/家具/锚点/剧本/旗标/守卫，旧 487 项测试全部保留，迁移 A2b 正式包验收并保留旧墙门负面测试。待 FULL PR/main gate，最终 12 方向统一；F10.09B、#122、美术、Chapter 02、RC2 继续暂缓。 [B2 design](docs/design/f10-03b2-production-elder-home-door.md). No visual PASS or issue closure.

## Current handoff · F10.03B1 ten existing touch doors (2026-12-24)

F10.03A2b PR #147 / [PR CI #496](https://github.com/valuetodays/rpg-next/actions/runs/51594955237) / [main CI #497](https://github.com/valuetodays/rpg-next/actions/runs/51597593274) FULL SUCCESS，main `81337bdd3d22eae86c600a6668d331b413425718`，实际 XML 两次 487/487（238 core、249 gdx；4 个新场景均通过），零 failure/error/skip，audit errors=[]，桌面 BLOCKED_ENVIRONMENT，未宣称视觉验收。 B1 先正式迁移已有十个触碰方向（客栈、药铺、河道、仓房、厨房五对），显式朝向，河道落点 (3,14) 与村庄返回落点 (43,17)，保持触发格、守卫、NPC passage 与剧情转场；正式内容 revision v10，原 487 用例均保留，更新实际契约相关断言。B2 再正式迁移 M08 两方向；F10.09B、#122、正式美术、第二章、RC2 暂缓。 [B1 design](docs/design/f10-03b1-production-touch-doors.md). Candidate awaits exact FULL PR/main gate, then B2. No feedback closure.

## Current handoff · F10.03A2b isolated elder door (2026-12-24)

F10.09A1 PR #146 / PR CI #492 / [main CI #493](https://github.com/valuetodays/rpg-next/actions/runs/51592172382) FULL SUCCESS，main `67522b6219f2bd337f84009c5223451f1020e20c`，实际 XML 各 483/483（238 core、245 gdx），零 failure/error/skip，audit errors=[]，桌面 BLOCKED_ENVIRONMENT。箭头实机仍待集中验证。用户明确暂缓 F10.09B 对白行内图标，保留独立后续待办，不实施；恢复 F10.03A2b。 M08 隔离候选：玩家触碰 (1,2)、落点 (2,2) 朝 RIGHT；老人独立 passage (1,3)，保留 8×7 室内、3×3 外观、原对白、守卫及存档。新增四项实际外置包回归，待 FULL PR/main；正式内容不迁移。见 [A2b](docs/design/f10-03a2b-elder-home-directed-door.md)。#122、正式美术、第二章、RC2 暂缓，不关闭反馈。

## Current handoff · F10.09A1 arrow and user acceptance (2026-12-24)

F10.09A PR #145 / #490 / main #491 FULL SUCCESS, main `bbf0d41d6767135c6d61fb1fed7acff9c0395569`, actual XML 482/482 each, audit errors=[], hosted desktop BLOCKED_ENVIRONMENT. User provided real screenshot and explicitly accepted equipment delta colors, shop 持有, category colors and dialogue highlight; dialogue inline icons alone remain unaccepted/deferred. User authorized replacement of > with → in equipment preview; A1 candidate central format and required font glyph, one added regression (expected 483), existing delta/color tests retained. [Design](docs/design/f10-09a-ui-color-and-dialogue-highlight.md). Exact FULL gate; arrow actual desktop pending; resume F10.03A2b after gate. No art/Chapter 02/RC2/#122 or other issue closure.

## Current handoff · F10.09A UI readability (2026-12-24)

F10.03A2a PR #144 / #488 / main #489 FULL SUCCESS, main `c3ff92cacb510951bafab93c704c5b1a78af8b30`, actual XML 476/476 each, audit errors=[], desktop BLOCKED_ENVIRONMENT. New user screenshots: equipment delta green/red, shop 持有, category accents, dialogue inline color (icons optional later); user authorizes independent implementation rather than copying old formatter. [F10.09A](docs/design/f10-09a-ui-color-and-dialogue-highlight.md) candidate, six added tests, actual debug dialogue fixture; production script/map/resources unchanged. Exact FULL gate then resume A2b. Inline icons, formal keyword selection and real desktop acceptance pending. #122/art/Chapter 02/RC2 deferred.

## Current handoff · F10.03A2a directed door candidate (2026-12-24)

F10.03A1 PR #143 / #486 / main #487 FULL SUCCESS, main `f54cd36d192b492e8927a40ebfe4a735d728a0e9`, actual XML 471/471 each, audit errors=[], desktop BLOCKED_ENVIRONMENT; evidence [PR comment](https://github.com/valuetodays/rpg-next/pull/143#issuecomment-8032784721). User authorized continued testing. [A2a](docs/design/f10-03a2a-directed-door-transfer.md) opt-in ordinary TRANSFER arrivalFacing, fail occupied arrival before publish, no legacy/script changes; five new tests, actual external inn pair isolated. No formal resource migration. Exact FULL gate, then A2b M08 candidate before B; no real desktop acceptance, #122/art/Chapter 02/RC2 deferred.

## Current handoff · F10.03A1 door audit (2026-12-24)

F10.02A PR #142 / PR #484 / main #485 FULL SUCCESS, main `bb9bf3e7ee2e685dc9d2448425d46073b33954ce`, actual XML 468/468 each, audit errors=[], desktop BLOCKED_ENVIRONMENT. User authorized further testing. F10.03A1 [door audit](docs/design/f10-03a1-door-transfer-audit.md) characterizes all 12 physical transfers and 6 NPC routes using the installed pack; three new regression cases, no production changes. Current facing and nonadjacent spawns are known gaps, not new contract acceptance. Exact FULL gate, then isolated F10.03A2 before production migration B; preserve prior tests, do not close feedback, #122/art/Chapter 02/RC2 deferred.

## Current handoff · F10.02A battle-return regression (2026-12-24)

F10.02B1 PR #141 / PR #482 / main #483 FULL SUCCESS, main `f79010828db9ee921d5c014bc5946d5a202e63a5`, actual XML 466/466 each (235 core, 231 gdx), audit errors=[], desktop BLOCKED_ENVIRONMENT. User authorizes continued testing other items. F10.02A candidate protects the returning victory event's first SAY until a clear rendered frame with real released confirmation keys and next fresh edge; no official script changes. Two new real route/debug tests plus existing defeat checks, see [F10.02A](docs/design/f10-02a-battle-return-input.md). Exact FULL PR/main gate; real pixels/player acceptance pending, #129/#130/#132 stay open; #122/art/Chapter 02/RC2 deferred.

## Current handoff · F10.02B1 stacked messages and brief input hold (2026-12-24)

B3 PR #140 / PR #479 / main #480 FULL SUCCESS, main `6d61d70c43b4a93cd00a80c066b790c3cf0e4053`, actual XML 461/461 each, audit errors=[], desktop BLOCKED_ENVIRONMENT. User reported delayed receipts while moving, approved short hold and stacking. Candidate: 3 normal + 1 urgent visible, each at least 2s; full identical feedback counted, distinct overflow FIFO; exploration normal message .5s player input gate, committed tile finishes, buffered command discarded, NPC/script/shop unaffected, no severity text. Shop footer reserved, actual pixels unverified. Five added regression tests; see [B1](docs/design/f10-01b-debug-room-stations.md). Exact FULL PR/main gate; #130/#132 remain open, F10.02A uncommitted, F10.02B not fully accepted; #122/art/Chapter 02/RC2 deferred.

## Current handoff · F10.01B3 message presentation (2026-12-24)

B2 PR #139 / PR #477 / main #478 FULL SUCCESS, main `1b02cd2a853f19e2bcc5b09d5842a0c8b535c0d1`, actual XML 459/459 both, audit errors=[], desktop BLOCKED_ENVIRONMENT. User screenshot confirms shop WARN and requests no severity words. B3 candidate shows unmodified message body with existing distinct accent/color stripe, no extra icon, two new presentation tests, same queue, duration, position and transactions. See [B3](docs/design/f10-01b-debug-room-stations.md). Exact FULL PR/main gate, no real desktop PASS claim; #130/#132 open, F10.02A not committed, F10.02B not fully accepted; #122/art/Chapter 02/RC2 deferred.

## Current handoff · F10.01B2 repeatable debug and typed messages (2026-12-24)

F10.01B1 PR #138 / PR #475 / main #476 FULL SUCCESS, main `cbd5fface5465b29bf6977dc1f049936c52d75f9`, actual XML both 455/455, audit errors=[], desktop BLOCKED_ENVIRONMENT; user screenshot shows actual spend and insufficient balance. User requests all debug stations repeat, +10000 / set1, future equipment testing, upper typed info/success/warn/error messages. B2 candidate uses isolated save re-arm only; no relaxation of normal ONCE, adds real equipment shop, exact debug-only balance and typed transient message lanes; 2s candidate, actual desktop not verified. See [B2](docs/design/f10-01b-debug-room-stations.md). F10.02A uncommitted; message foundation is explicit early F10.02B subtask only, not full player acceptance. Exact FULL PR/main gate, no issue closure, #122/art/Chapter 02/RC2 deferred.

## Current handoff · F10.01B1 debug station usability repair (2026-12-24)

F10.01B PR #137 merged at `79da79650ab9eb22afe3789206a23a886dc66f07`, PR #472/main #473 FULL SUCCESS, both actual XML 454/454 (235 core/219 gdx), audit errors=[], desktop BLOCKED_ENVIRONMENT; exact evidence in [B document](docs/design/f10-01b-debug-room-stations.md). User real screenshot reports five bottom stations inaccessible. Debug-region interaction checks faced tile not standing tile; B allowed stepping onto targets. B1 candidate makes all nine region targets solid counters, keeps production interaction unchanged, clarifies debug display and tests sustained direction input. F10.02A analysis paused, not committed; wait for FULL PR/main and user debug-room retest. #122, formal art/audio, Chapter 02, RC2 deferred. No issue closure or real desktop PASS claim.

## Current handoff · F10.01B explicitly resumed (2026-12-24)

User authorized continuation. F10.01A PR #136 merged at `38bf2ed6146ef7252d16127d2018e2316139e1e8`, PR #470/main #471 FULL SUCCESS; downloaded actual XML both 447/447 (235 core, 212 gdx), zero failures/errors/skips, exact audit errors=[], five stages plus plan/audit/build success, desktop BLOCKED_ENVIRONMENT. See [A evidence](docs/design/f10-01a-debug-room-infrastructure.md) and [B stations](docs/design/f10-01b-debug-room-stations.md). F10.01B candidate adds nine real isolated stations and seven regressions, GLFW DPI parity; official content unchanged; next exact FULL PR/main gate then F10.02A. No issue closures or player acceptance claim. #122, official art/audio, Chapter 02 and RC2 remain paused.

## Historical handoff · F10.01A explicitly resumed (2026-12-24)

User authorized F10.01A. Actual main `950bc8589fbb9eace03895f6e9827f1f17433536`, PR #135 merged, main #469 DOCS SUCCESS; Protect main active, no bypass. Read [F10.01A infrastructure](docs/design/f10-01a-debug-room-infrastructure.md) and formal F10 plan. Candidate implementation awaits exact FULL PR/main CI; debug room exists only in test scope, production content unchanged. F10.01B waits for FULL gate. Do not close #132 or other feedback before consolidated player acceptance. #122, official art/audio, Chapter 02 and RC2 remain paused.

## Historical handoff · F10 planning ONLY (2026-12-24)

Read [F10 second playtest feedback and staged plan](docs/design/f10-playtest-feedback-and-implementation-plan.md) first. F09.02 user playtest feedback #118–134 collected (17 open); engineering baseline v9 `2d7c150d8883debad8601bacc99e91c08ccdb174` 443 JUnit + 35 policy, exact local desktop PASS. Prior evidence doc main `e21253e12d4df8ffbc88fce8d33cf7980fa61307` / main #467 DOCS SUCCESS. User explicitly requests formal plan ONLY, debug room #132 first when authorized, #122 Shen/Liu party-joining narrative deferred; do not start F10.01 or change code/content/tests/assets until explicitly resumed. F09 human acceptance not passed; unverified observations remain pending. No official art/audio, Chapter 02, RC2, final freeze, or issue closure. Follow F10 plan and existing exact CI/ruleset gate; preserve all historical evidence below, latest stop overrides old next-step notes.

## Current handoff · F09 consolidated Chapter 01 regression (2026-12-24)

User explicitly resumed F08.01 after main CI #438 SUCCESS at `56af78406f60fb67c63eb817a868f49b838e49e6`. Read [F08.01 detailed design](docs/design/f08-01-elder-home-layout.md) and issue #78 first. Design PR #106 merged at f41cba57b902a5157e5a19e92960a7649c35c4e9; PR #439 and main #440 DOCS SUCCESS. Prototype PR #107 merged at 3a207833ab44763e2043009b88fa2bc9710b2bbc; PR #441 and main #442 FULL SUCCESS, both XML archives verified 429 tests (229 core/200 gdx), 0 failure/error/skipped, five new tests; audit errors=[]; actual desktop BLOCKED_ENVIRONMENT; no production manifest/map/content/Java changes in F08.01. Follow active Ruleset and exact hosted gate below. User confirmed smaller standalone 3x3 exterior and 8x7 indoor M08; F08.01 revision PR #109 merged at 587b0ca27ac95d8af501b661c2e80ec899966665, PR #445 and main #446 FULL SUCCESS, actual XML each 429 tests. Read [F08.02A guarded NPC departure](docs/design/f08-02a-guarded-npc-departure.md); PR #110 merged at 56cf82a50e8097a5e7bfdb68f23e4c2df7e30a92, PR #449 and main #450 FULL SUCCESS, both actual XML 435 tests, zero failure/error/skipped, exact audit and build success. [F08.02B1 interaction portal](docs/design/f08-02b1-interaction-portal.md) merged PR #111 at 721e9b97605ca1a5e800dc56161e1286ef0ce86e, PR #452 and main #453 FULL SUCCESS, actual XML both 438 tests, zero failure/error/skipped. [F08.02B2A lifecycle candidate](docs/design/f08-02b2a-elder-lifecycle-candidate.md) tests the whole external Q03 route with the original narrative and guard failures; B2A FULL passed. F08.02B2A [PR #112](https://github.com/valuetodays/rpg-next/pull/112) merged at `5e6f3af5bb5055c3b5ab912e2f16e51647f982c9`. [PR #455](https://github.com/valuetodays/rpg-next/actions/runs/51516512380) and [main #456](https://github.com/valuetodays/rpg-next/actions/runs/51518154679) FULL SUCCESS; actual JUnit XML archives each 440/440 (235 core, 205 gdx), 0 failure/error/skipped; five stages success, audit errors=[], final build success. Exact PR head `99d265dfb6f90d3648d296c5b3df4a00d5721d87`, base `721e9b97605ca1a5e800dc56161e1286ef0ce86e`, merge preview `97ca871466db9134a9256c76e6e81696e7f648a9` checked; Protect main active, no bypass. Delivery skipped by policy; desktop BLOCKED_ENVIRONMENT. Read [F08.02B2B production migration](docs/design/f08-02b2b-elder-home-production.md); formal v9 M08 and lifecycle, all prior tests migrated without weakening. F08.02B2B [PR #113](https://github.com/valuetodays/rpg-next/pull/113) merged at `4421afd12b53051f462ce847cd92199c45e5d9d5`. [PR CI #458](https://github.com/valuetodays/rpg-next/actions/runs/51519716850) and [main CI #459](https://github.com/valuetodays/rpg-next/actions/runs/51522370926) FULL SUCCESS; actual XML archives each 440/440 (235 core, 205 gdx), 0 failures/errors/skips; five stages success, audit errors=[], plan/audit/build success. Exact PR head `c2a6100faebd0a95c13d2fb928ded5f7bc0b3971`, base `5e6f3af5bb5055c3b5ab912e2f16e51647f982c9`, preview `db56fe20130e828a249e2434ce61f832b3583b95` checked immediately before merge. Delivery skipped by policy; actual desktop BLOCKED_ENVIRONMENT. Native E05 repair verified. [PR XML](https://github.com/valuetodays/rpg-next/actions/runs/51519716850/artifacts/17740064573), [main XML](https://github.com/valuetodays/rpg-next/actions/runs/51522370926/artifacts/17742631768). [F08.03](docs/design/f08-03-elder-home-integrated-regression.md) adds two independent real v9 input/save regressions. F08.03 [PR #114](https://github.com/valuetodays/rpg-next/pull/114) squash merged at `ffc78330777f5c4994dcc1c3748cc24c8d6d8f70`. [PR CI #460](https://github.com/valuetodays/rpg-next/actions/runs/51523122557) / [main CI #461](https://github.com/valuetodays/rpg-next/actions/runs/51525014481) FULL SUCCESS; downloaded actual JUnit XML each 442/442 (235 core, 207 gdx), 0 failures/errors/skips, ElderHomeIntegratedRegressionTest 2/2 each. Five stages success, audit errors=[], plan/audit/build success; exact head `181d53de445652ae774ee7fccee4e5714e94d744`, base `4421afd12b53051f462ce847cd92199c45e5d9d5`, merge preview `e492e15a7ad39a4174a010e13b4cd5f53520d4ef` rechecked before merge. [PR XML](https://github.com/valuetodays/rpg-next/actions/runs/51523122557/artifacts/17742541429), [main XML](https://github.com/valuetodays/rpg-next/actions/runs/51525014481/artifacts/17742149088). Delivery skipped by policy; actual desktop BLOCKED_ENVIRONMENT. [F09](docs/design/f09-consolidated-playtest-regression.md) adds one installed-v9 one-session full route across all six fixes. F09.01 [PR #115](https://github.com/valuetodays/rpg-next/pull/115) squash merged at `2d7c150d8883debad8601bacc99e91c08ccdb174`; [PR CI #462](https://github.com/valuetodays/rpg-next/actions/runs/51525762390) and [main CI #463](https://github.com/valuetodays/rpg-next/actions/runs/51530961115) FULL SUCCESS. Downloaded actual JUnit XML each 443/443 (235 core, 208 gdx), zero failures/errors/skips; new installed-v9 one-session regression 1/1 (PR 0.525s, main 0.516s). Five stages success, audit errors=[], plan/audit/build success. Exact PR head `5e4daf76dcc1fdc2e85adc4fffa6fd614f4819df`, base `ffc78330777f5c4994dcc1c3748cc24c8d6d8f70`, preview `852c4947632175bf930cbbab9f51fc29c4ae0f6d` rechecked before merge; main audit matches exact push checkout/head/base. [PR XML](https://github.com/valuetodays/rpg-next/actions/runs/51525762390/artifacts/17743603270), [main XML](https://github.com/valuetodays/rpg-next/actions/runs/51530961115/artifacts/17745487504), [PR audit](https://github.com/valuetodays/rpg-next/actions/runs/51525762390/artifacts/17743702316), [main audit](https://github.com/valuetodays/rpg-next/actions/runs/51530961115/artifacts/17745862148). Delivery skipped by policy; actual desktop BLOCKED_ENVIRONMENT. F09.01 engineering complete; hosted desktop was blocked and F09.02 local evidence subsequently passed (see current handoff). Human player acceptance pending. F09.02 Windows local automated evidence PASS on exact engineering SHA `2d7c150d8883debad8601bacc99e91c08ccdb174`; user ZIP `rpg-next-2d7c150d8883-20261224T071225016Z.zip`, SHA-256 `ffa2ad5aa3ae14d35e2c161fcf5d34e2b25b1a836cf39e01d0bcc39749214409`, 2026-12-24 15:12:25–15:15:24 +08:00 (179.883 s). Actual XML 443/443 (235 core, 208 gdx), zero failures/errors/skips; new consolidated test 1/1 (0.918s); five engineering stages and two supplementary scope stages exit 0, 35 policy tests PASS; FULL scope, docs errors=[]. Actual desktop PASS (spaces and Unicode paths; 8 valid PNGs, 1280×720, RTX 3070, OpenAL ASSETS_READY, synthetic input and isolated save roundtrip). Native/E05 and content rollback PASS; unchanged engine/JAR/Java hashes. LWJGL unsupported JNI and Unsafe deprecation warnings observed, not failures. Human playthrough/audio perception remains pending; no issue closure, formal art, Chapter 02, RC2 or freeze. Request one concentrated player playthrough on the same detached worktree; docs-only evidence commits do not change the test baseline. Historical F08 pause below is superseded for this scope; no formal art, Chapter 02 or RC2.

## Temporary verification policy · 2026-12-23

The user explicitly approved full local Windows CI PASS for an exact PR HEAD as a temporary merge gate while hosted Actions compute is exhausted. Preserve workflows and branch protection; do not represent local results as hosted CI success. Verify exact head, clean checkout, full five-step evidence ZIP, record its hash/results and actual main CI after merge; resume normal hosted CI gate when allowance returns. F06.05A PR #92 merged, main 34383453, local 421 tests and actual desktop PASS, hosted #404/#405 failure without steps. F06.05B PR #93 merged, main ce600dec, exact local 422 tests and all five steps PASS, hosted #408/#409 failure without steps. [F06.06 integrated kitchen regression](docs/design/f06-06-kitchen-integrated-regression.md) merged via PR #94 at bd223951. Exact PR HEAD b16f71c4 passed all 424 tests and five local stages. Hosted #413 and #414 failed without recorded steps. User paused new features; do not start F08.01 until explicitly resumed. For user-run Bash/PowerShell commands provide an estimated duration when possible. Keep all prior content and product constraints.

## Current handoff · CI-04B completed (2026-12-24)

Read [CI scope design](docs/design/ci-01-02-path-based-verification.md) section 8. PR #102 / #431 and main #432 FULL SUCCESS; PR #103 / #433 and main #434 DOCS SUCCESS, windows-full skipped with no steps/outputs/artifacts, audit errors=[] and build success. Main baseline `6f6e3dce658f51ca4676bee065bbcc42756e3096`. CI-04B hosted activation accepted; require successful plan, audit and final build for exact PR base/head/merge preview before merging. Only trusted DOCS may skip Windows; local entry remains FULL, and temporary local evidence must include real desktop PASS. Hosted desktop BLOCKED_ENVIRONMENT is not real desktop PASS. User imported [Protect main Ruleset #30390551](https://github.com/valuetodays/rpg-next/rules/30390551) on 2026-12-24. GitHub API verifies active, main protected, required GitHub Actions check build (app 15368), PR-only, deletion/force-push denied, no bypass including current user. Strict up-to-date status checks are disabled: independently recheck the actual current base, exact head and merge preview immediately before merging. Local full evidence is supplementary; the earlier temporary local-only merge policy is superseded while this Ruleset is active. If Actions is unavailable, leave the PR open until required build succeeds; never bypass, disable or modify protection without explicit user decision. See design section 9. No new feature work until explicitly resumed. F08, formal art, Chapter 02 and RC2 remain paused.

## Current handoff · CI-03 (2026-12-24)

CI-03 PR #97 merged at 9b226f7d9d26; exact head 49c04fd1 local full five-stage PASS (424 JUnit, both desktop paths), hosted #419 SUCCESS, main #420 in progress when recorded. Python scope policy 22 tests passed on Linux; standalone Windows policy log unavailable. Read [CI scope design](docs/design/ci-01-02-path-based-verification.md). Keep full verification until CI-04 is implemented and approved; use hosted CI where available and retain documented local evidence policy if blocked. Do not start F08, art, Chapter 02 or RC2 yet.

## Current handoff · F06–F09 consolidated playtest fixes (2026-12-23)

Read [the consolidated playtest implementation plan](docs/design/f06-f09-playtest-implementation-plan.md) first. F06.01 PR #74 / CI #366 SUCCESS and merged; main #367 pending at the time of writing. Check actual main, handoff PR/CI and Issues #75–79 including follow-up comments. F07.01 PR #81, CI #372/main #373 SUCCESS; main 6deeb532, 367 tests pass, Issue #76 pending integrated real playtest. F07.02A PR #82, CI #375/main #376 SUCCESS; main d3aadd59, 373 tests pass, visual verification pending. F07.02B PR #83, CI #378/main #379 SUCCESS; main 66992702, 375 tests pass, official content v5. F07.03 PR #84, PR CI #381/main #382 SUCCESS; main 7a088737, 379 tests passed. F07.04A PR #85, PR CI #384/main #385 SUCCESS; main 5136820f, 383 tests passed. F07.04B PR #86, PR CI #387/main #388 SUCCESS; main 86af4a19, 385 tests passed, 16 production companion entrances, content v6. F06.02 PR #87, PR CI #389/main #390 SUCCESS, main b1119c409, 391 tests passed; [NPC routine baseline](docs/design/f06-02-npc-routines.md), no production activation. F06.03 PR #88, PR CI #391/main #392 SUCCESS, main 1afb4b96, 401 tests. F06.04 split A [world NPC identity and persistence](docs/design/f06-04a-world-npc-state.md) PR #89, PR CI #393/main #394 SUCCESS, main f644313, 406 tests. B [independent NPC crossings](docs/design/f06-04b-npc-crossing.md) PR #90, PR CI #396/main #397 SUCCESS, main 36946ea, 414 tests. C [bounded opt-in offscreen return](docs/design/f06-04c-offscreen-return.md) implementation/test awaits CI; then F06.05–06 and F08 elderly-home staging, F09 regression. This ordering supersedes earlier F06/D26 next-step notes. No formal art, Chapter 02 or RC2; no per-increment user manual gates. Keep permanent IDs, current-version save tests and external content-first design.

## Current handoff · F06 kitchen and NPC routines (2026-12-23)

User playtest found the innkeeper's promise to boil water lacks a kitchen; user approved a real kitchen next to the counter, believable waiter access and reusable NPC daily routines. See [F06 plan](docs/design/f06-inn-kitchen-npc-routines.md). F06.01 is an isolated external layout prototype; no production changes until F06.05 after the general engine behavior is tested. Preserve the user's current F05 playtest baseline; D26 art discussion is deferred, no Chapter 02 or RC2. Verify actual main and CI before continuing.

## Current handoff · F02–F05 engineering closeout (2026-12-23)

F05 PR #72 merged at `f960d3a2c41db2b0652af944f9643c349094110e`; PR CI #362 and main CI #363 SUCCESS, 362 JUnit tests passed and E05 frozen-engine evidence passed. See [F05 final evidence](docs/design/f05-integrated-regression.md) and [production roadmap](docs/design/chapter-01-production-roadmap.md). F02–F05 engineering work is complete, not Chapter 01 final product acceptance. Next: review the stale D26.01 character-art proposal (open PR #25) against today's permanent IDs, actual NPC roster, resource contracts and confirmed script; discuss visual direction and sample scope before any formal art generation. Keep placeholders, no Chapter 02 production, RC2 or final freeze. Do not merge the old draft unchanged. Verify actual main and CI when resuming.

## Current priority · OBJ-01 (2026-12-18)

Read [the Chapter 01 engine handoff and acceptance plan](docs/design/obj-01-content-only-chapters.md) first. It supersedes earlier next-step notes on art production. The user paused image generation pending discussion. Keep existing placeholders. Ordinary Chapter 02 content should ship through external data and assets with unchanged Java, JARs and EXE, including continuation from a Chapter 01 completion save. The isolated E05 engineering probe passed; actual Chapter 02 content and final player acceptance remain pending. Verify actual main, PRs and CI before resuming. No Chapter 02 production, RC2 or final freeze.

## Current identity and pre-release save policy · F02.01A (2026-12-22)

The user confirmed permanent character IDs `char_a`, `char_b`, etc. and explicitly removed any requirement to load historical development saves before v0.0.1. Read [the identity standard](docs/design/character-identity-standard.md) and [F02–F05 plan](docs/design/f02-f05-implementation-plan.md). Prefer one canonical character ID for growth, battle, roster and new saves; retain separate map control entity `player` and explicit local scene bindings. Do not add permanent historical save migrations. Existing story, gameplay, current-version save round trips/integrity, and same-engine external content acceptance remain required. This supersedes older handoff notes requiring historical development-save compatibility, not the content-only chapter objective.

## Mission
Build a small, complete 2D Chinese wuxia RPG and reusable core RPG engine as an AI-led engineering experiment. Finish a playable game before expanding scope.

## Confirmed platform and stack
- Windows x64 desktop only in this phase.
- Java 25, Gradle 9.9.4, libGDX 1.14.2, LWJGL3; Gradle Kotlin DSL.
- Web, Android, iOS, Linux, and macOS are out of scope. Do not constrain Java features for hypothetical portability.

## Architecture
- engine-core must not depend on libGDX, graphics, or desktop APIs.
- engine-gdx owns rendering, input integration, audio, maps, animation, particles, and presentation.
- launcher-desktop owns LWJGL3 startup and packaging.
- Keep game content separate from reusable engine rules.
- All current character images, sprites and pose frames are temporary placeholders, not approved final art. Produce actual character artwork in a dedicated character-design phase; preserve stable character IDs and separate replaceable art references from gameplay. See docs/design/character-art-production-policy.md.
- Chapter 01 must establish reusable engine capabilities; Chapter 02 and later should be authorable by changing maps, events, animation, martial arts, skills and other data/assets, without new Java code for ordinary content. Plan external versioned content packages independent of the executable/classes, so content-only updates do not require rebuilding Java. External pack loading exists. Isolated cross-chapter continuation and E05 engineering checks passed; actual Chapter 02 content and final product acceptance remain pending.
- Scripted scene movement uses normal grid reservations and committed arrivals; FACE/MOVE/CONFIRM must be data-driven, never bypass collision or consume a cancelled ONCE. See docs/design/scene-actions.md.
- Authored NPC anchors are not live occupants. Flag-driven presence, collision occupancy, dialogue eligibility and saves must agree; defer blocked appearances and do not remove actors during an active event. See docs/design/npc-lifecycle.md.
- NPC interaction selects exactly one eligible priority branch; each authored chapter NPC must have an unconditional repeatable, side-effect-free daily dialogue. Completed plot events must never make an NPC permanently silent. See docs/design/npc-dialogue-dispatch.md.
- Separate static definitions from runtime state.
- Prefer composition/interfaces for variable behavior; inheritance for stable type relationships.
- Do not add ECS, Spring, databases, scripting VMs, or large frameworks without a concrete need.

## Confirmed gameplay rules
The canonical baseline is docs/design/README.md; research details are in docs/research/. Distinguish confirmed decisions, proposals, and open questions.
- Grid movement; character art provisionally two tiles tall.
- Turn-based combat collects round commands and executes in descending speed order; at most one action per combatant per round.
- Each growth-capable character has an independent fixed progression chain.
- Permanent attribute gains contribute to base attributes and survive save/load and level-ups.
- Base attribute = level-derived attribute + permanent attribute bonuses.
- Effective attribute = base attribute × (1 + sum of percentage modifiers) + sum of flat modifiers.
- Shared inventory/currency; weapon, armor, shoes, accessory equipment slots.
- Item catalogue cap 99 definitions; each stack cap 99.
- Poison persists between battles; sleep/confusion clear after battle. Battle statuses do not tick during map movement.
- Manual and automatic saves intended; scripts may prohibit saves in special scenes.

## Engineering
- Java control flow: every `if`, `else if`, and `else` body must use braces and a multiline block, even when it contains only one statement. Never write `if (condition) return true;` or a one-line braced block. Use:
  ```java
  if (condition) {
      return true;
  }
  ```
- Avoid F1–F12 function keys for experiment shortcuts; prefer non-conflicting letter or number keys.
- Work in small, verifiable engineering increments, but do not turn those increments into mandatory user acceptance gates. Prefer automated unit, integration, regression and end-to-end tests; retain manual procedures for evidence gaps without claiming they passed.
- Domain rules need JUnit tests; inject deterministic random sources for random rules.
- Rendering FPS must not affect game rules or combat outcomes.
- Never block the render loop waiting for dialogue, animation, scripts, asset loading, or input.
- Dispose GPU/audio resources deterministically; avoid large per-frame allocations.
- Keep asset IDs stable and validate content references where practical.
- Do not add unlicensed assets. Record author, source, license, attribution, modifications, and redistribution terms in ASSET-LICENSES.md.
- Never claim tests, builds, performance, or visual behavior passed without executing and observing them.

## Current Chapter 01 continuation
Read `docs/design/chapter-01-engine-handoff.md` and `docs/PROGRESS.md` before resuming Chapter 01 work. Verify actual main HEAD and CI; the handoff is a baseline, not a substitute for current repository evidence. D24.04 PR #3 merged into main; CI #197–199 SUCCESS. User confirmed six real desktop opening checks PASS including natural M01 handoff, skip, visuals/audio and normal gameplay; loading a pre-intro save is NOT TESTED. Preserve this distinction. Next: defer Issue #1 pending observation on other maps; implement Issue #2 dialogue/exit clarity without changing opening or quest conditions, then consolidated side-quest acceptance. See docs/release/chapter-01-acceptance.md. D23.01–D23.03B including native EXE update/rollback verified by CI #185. D24.01 production content source playthrough verified by CI #186. D24.02A CI #188 found two issues: hosted Windows runner has no WGL/OpenGL driver; jpackage launcher fails to locate java.dll from a CJK path. D24.02B added activeCodePage=UTF-8 to the main jpackage launcher manifest. CI #190 verified build, JAR update/rollback and native EXE update/rollback, but the desktop workflow step was accidentally absent in that run; it did not verify the Unicode path. CI #191 restored the desktop chain and passed Unicode self-check; hosted WGL remains BLOCKED_ENVIRONMENT. User-provided real Windows desktop evidence on RTX 3070 passed both paths, 8 PNGs and isolated saves; see D24 acceptance doc. D24.02C fixes the observed audio WAV file lock using in-memory generated WAV streams and captures restored screenshot on the next rendered frame. CI #192 passed build/test and headless native/Unicode regression; hosted WGL remains BLOCKED_ENVIRONMENT. Next: D24.03 consolidated real desktop regression and full player acceptance. Do not claim audio fix verified on Windows until observed. Do not repeat completed stages. Temporary native app-image experiments are engineering evidence only, not RC2 releases. Read docs/design/external-content-pack.md and docs/design/character-art-production-policy.md. Current character images remain temporary, not final character design. Do not start Chapter 02 content or package RC2 unless requested.

## Workflow
1. Inspect repository and relevant docs.
2. State the smallest objective and acceptance criteria.
3. Implement code, tests, and docs together.
4. Run checks and report exact results/limitations.
5. Resolve ordinary technical decisions, verification and defects within the AI-led engineering workflow. Do not require the user to approve every technical decision or manually test each small feature.
6. Update progress only when evidence supports it; distinguish automated verification, outstanding manual/visual evidence and product acceptance.
7. Deliver an integrated, playable game for user-level acceptance rather than a sequence of technical demonstrations. Ask for user input on material gameplay/product decisions or genuine blockers that cannot be resolved through available tools; consolidate unavoidable manual checks and explain their limitations.

## Product-level acceptance policy — 2026-12-15

The user explicitly rejected step-by-step manual acceptance of small features and requested acceptance based on the finished product. Engineering interpretation: continue incremental implementation, CI, automated tests and honest evidence collection internally; do not make remaining per-feature manual checks a prerequisite for each subsequent development stage. Defer ordinary user visual/interaction checks to an integrated playable product. A successful CI run is not proof of visual quality or final acceptance. Preserve existing evidence and record unverified coverage as pending/deferred. A complete playable game remains the mission; exact content scope and release criteria should be established from the confirmed product direction, not silently expanded. No claim of unattended background development.

## Scope discipline
Do not implement the full RPG, asset pipeline, map editor, or advanced combat in V01. First establish a reliable desktop runtime and repeatable build/test workflow.


D24.04 protection rule: the rain-night opening is presentation-only before new-game initialization. Preserve the existing M01 opening, initial spawn, story events, NPC dialogue, flags and save format. Do not construct a GameSession runtime until the cinematic completes or is skipped; both paths must call the existing session.newGame() exactly once. See docs/design/opening-cinematic.md.

D24.04 user verification: six of seven checks PASS, old-save title loading NOT TESTED. Do not require a standalone manual rerun; include it in the next consolidated acceptance. Issue #1 deferred at user request.


## Historical handoff entry (D24.05)
Read [D24.05 dialogue and exit handoff](docs/design/d24-05-dialogue-and-exit-handoff.md) for the current implementation scope and next steps. For a new conversation, persist the handoff in GitHub and give the user only the repository URL and handoff link; do not require copying long context prompts. Latest explicit decisions supersede historical entries. Issue #1 is deferred; Issue #2 is next. D24.04 6/7 manual PASS; old-save check remains NOT TESTED.

## Narrative knowledge boundary (2026-12-17)
All characters and player-facing guidance must follow the user-confirmed rule 「未经历的事情不要猜」. Use only character-specific acquired knowledge and current evidence; grounded inference and ordinary planning are allowed, but no author-only foresight or unsupported guesses about future events, including indirect hints. Flags do not imply universal knowledge. Apply to main/side stories, NPC dialogue, quest objectives and map/system hints. See docs/design/character-creation-principles.md §8.1.

Dialogue must be natural character-to-character communication, not author narration or a recurring evidence report. Let ordinary clues corroborate local facts without repeatedly steering players toward a hidden culprit or the final truth. See docs/design/character-creation-principles.md §8.2.

## Historical handoff entry (D24.06)
Read [D24.06 side quest acceptance](docs/design/d24-06-side-quest-acceptance.md) and verify actual main/PR/CI before continuing. PR #4 merged; Issue #1 remains deferred. Do not start Chapter 02 or RC2; D24.07 is final first-chapter acceptance and freeze only after evidence and explicit pending-item disposition. Consolidate real player checks.

## Historical handoff entry (D24.07)
Read [D24.07 engine readiness](docs/design/d24-07-engine-readiness.md). PR #5 merged; confirm exact CI results. The content-only extension probe is test-only, not Chapter 02. Do not claim final freeze until the acceptance boundary and remaining real-player checks are resolved or explicitly deferred by the user. Do not modify the deferred Issue #1, publish RC2, or begin Chapter 02 without approval.

## Historical handoff entry (D24.08)
Read [D24.08 instruction audit](docs/design/d24-08-instruction-audit.md) and confirm actual main/PR/CI. PR #6 merged; audit is a documentation-only decision proposal, not implementation of all candidate commands. Prioritize only necessary content primitives; D24.09 is the reference manual and D24.10 consolidated acceptance/freeze. Keep Issue #1 deferred; no RC2 or Chapter 02 without approval. Do not claim player acceptance or final freeze from CI.

## Historical handoff entry (D24.08A)
Read [resource primitives](docs/design/d24-08a-resource-primitives.md) and [Chapter 01 production roadmap](docs/design/chapter-01-production-roadmap.md). Verify exact main/PR/CI first. User confirmed character images, martial-arts effects and story effects must be completed before Chapter 02. The engineering baseline is not the finished chapter. Keep Chapter 02/RC2 paused, Issue #1 deferred, temporary art explicitly temporary. Consolidate player acceptance; no final freeze claim from CI alone.

## Historical handoff entry (D24.08B)
Read [character primitives](docs/design/d24-08b-character-primitives.md), [resource primitives](docs/design/d24-08a-resource-primitives.md), and [Chapter 01 production roadmap](docs/design/chapter-01-production-roadmap.md). Verify main/PR/CI; P1 merged. Do not begin Chapter 02, RC2 or final-art production before agreed stage. D24.09 reference manual follows necessary instruction work; battle rules and presentation remain distinct. Keep Issue #1 deferred; consolidate actual player acceptance.

## Historical handoff entry (D24.09)
Read [engine instruction reference](docs/design/engine-instruction-reference.md) before authoring events, and [Chapter 01 production roadmap](docs/design/chapter-01-production-roadmap.md). Verify actual main/PR/CI. P2 merged with CI #218 SUCCESS. D24.09 is documentation-only; next review battle rules and martial arts against confirmed product decisions before implementation. Chapter 02 stays paused until Chapter 01 character art, martial-arts effects, story effects and finished presentation are completed and accepted. No RC2 or final freeze claim from CI; Issue #1 deferred, consolidate player checks.

## Historical handoff entry (D25.01)
Read [battle and skill audit](docs/design/d25-01-battle-rules-audit.md), [engine instruction reference](docs/design/engine-instruction-reference.md), and [Chapter 01 production roadmap](docs/design/chapter-01-production-roadmap.md). Verify main/PR/CI. D24.09 merged, CI #220 SUCCESS. D25.01 is audit/proposal only, D25.02 target/cast/revival and structured result next. Preserve existing first-chapter narrative, old skill behavior and pure-rule/playback separation. User requires finished character art, martial-arts effects and story effects before Chapter 02. No Chapter 02, RC2 or final freeze; Issue #1 deferred, consolidate player acceptance.

## Historical handoff entry (D25.02)
Read [skill targeting and structured casts](docs/design/d25-02-skill-targets.md), [battle rules audit](docs/design/d25-01-battle-rules-audit.md) and [Chapter 01 production roadmap](docs/design/chapter-01-production-roadmap.md). Verify main/PR/CI; D25.01 merged, D25.02 implementation awaits verification. Preserve old single-target content and no rule mutation from playback. Next D25.03 state lifecycle and attribute modifiers. No Chapter 02, RC2, final freeze or final art until the appropriate production stage; Issue #1 deferred.

## Historical handoff entry (D25.03A)
Read [battle statuses and modifiers](docs/design/d25-03a-battle-status-modifiers.md), [skill targets](docs/design/d25-02-skill-targets.md), and [Chapter 01 production roadmap](docs/design/chapter-01-production-roadmap.md). Verify actual main/PR/CI. D25.02 merged; D25.03A implementation awaits verification. Next D25.03B equipment percentage and integration. D25.04 must track Issue #13 enemy targeting, do not change early. Keep Issue #1 deferred, Chapter 02/RC2 paused, no final freeze; consolidated player acceptance.

## Historical handoff entry (D25.03B)
Read [equipment percentages](docs/design/d25-03b-equipment-percent.md), [battle status rules](docs/design/d25-03a-battle-status-modifiers.md), and [Chapter 01 production roadmap](docs/design/chapter-01-production-roadmap.md). Verify actual main/PR/CI. A merged with CI #226 SUCCESS; B implementation awaits CI. Next D25.04 prioritize Issue #13 enemy targeting, then skill AI/menu/escape. Do not start Chapter 02, RC2 or claim final freeze; Issue #1 deferred, consolidated player acceptance.

## Historical handoff entry (D25.04A)
Read [battle AI](docs/design/d25-04a-battle-ai.md), [equipment percentages](docs/design/d25-03b-equipment-percent.md), and [Chapter 01 production roadmap](docs/design/chapter-01-production-roadmap.md). Verify actual main/PR/CI. D25.03B merged; AI implementation awaits verification. Track Issue #13 until consolidated player acceptance; next D25.04B menu and escape, mandatory warehouse encounter not escapable. Keep Issue #1 deferred, no Chapter 02, RC2 or final freeze.

## Historical handoff entry (D25.04B1)
Read [layered battle menu](docs/design/d25-04b1-battle-menu.md), [battle AI](docs/design/d25-04a-battle-ai.md) and [Chapter 01 production roadmap](docs/design/chapter-01-production-roadmap.md). Verify actual main/PR/CI. B1 is layered menu only; B2 implements escape permission and outcome, preserves resources and cancels map event, no escaping mandatory warehouse. Issue #13 awaits consolidated player verification. No Chapter 02, RC2 or final freeze; Issue #1 deferred.

## Historical handoff entry (D25.04B2)
Read [battle escape](docs/design/d25-04b2-battle-escape.md), [layered battle menu](docs/design/d25-04b1-battle-menu.md), and [Chapter 01 production roadmap](docs/design/chapter-01-production-roadmap.md). Verify actual main/PR/CI; B1 merged, B2 implementation awaits CI. Default escape disabled, mandatory warehouse unchanged. Next D25.05 skill configuration and presentation bridge. Issue #13 awaits consolidated actual play; Issue #1 deferred. No Chapter 02, RC2 or final freeze.

## Historical handoff entry (D25.05A)
Read [battle presentation timeline](docs/design/d25-05a-battle-presentation.md), [battle escape](docs/design/d25-04b2-battle-escape.md) and [Chapter 01 production roadmap](docs/design/chapter-01-production-roadmap.md). Verify main/PR/CI. B2 merged, A awaits CI. Next external effect sprite assets and category-separated data contract, preserve old content and playback purity. No final art claim, Chapter 02, RC2 or final freeze. Issue #13 awaits consolidated actual play, Issue #1 deferred.

## Historical handoff entry (D25.05B)
Read [external battle effects](docs/design/d25-05b-battle-effects.md), [battle presentation](docs/design/d25-05a-battle-presentation.md) and [Chapter 01 production roadmap](docs/design/chapter-01-production-roadmap.md). Verify actual main/PR/CI. A merged, B awaits CI; next category-separated rule files and external audio. No formal asset completion or real GL acceptance claim. No Chapter 02, RC2 or final freeze; Issue #13 awaits concentrated actual play, Issue #1 deferred.

## Historical handoff entry (D25.05C1)
Read [classified JSON rules](docs/design/d25-05c1-classified-rules.md), [external battle effects](docs/design/d25-05b-battle-effects.md), and [Chapter 01 production roadmap](docs/design/chapter-01-production-roadmap.md). Verify actual main/PR/CI. B merged, C1 awaits CI. C2 migrate default template after adapting tests, verify install/rollback; later presentation JSON and external audio. No formal asset completion or real desktop acceptance claim. No Chapter 02, RC2 or final freeze; Issue #13 awaits consolidated actual play, Issue #1 deferred.

## Historical handoff entry (D25.05C2)
Read [production JSON migration](docs/design/d25-05c2-production-json.md), [classified JSON contract](docs/design/d25-05c1-classified-rules.md), [battle effects](docs/design/d25-05b-battle-effects.md), and [Chapter 01 production roadmap](docs/design/chapter-01-production-roadmap.md). Verify main/PR/CI. C1 merged; C2 awaits CI. Production rule edits use the four manifest JSON files; core prologue.properties is frozen legacy scenario baseline. Next presentation data and external audio, then formal art. No Chapter 02, RC2 or final freeze; Issue #13 awaits consolidated actual play, Issue #1 deferred.

## Historical handoff entry (D25.05D1)
Read [external audio](docs/design/d25-05d1-external-audio.md), [production JSON migration](docs/design/d25-05c2-production-json.md), [battle effects](docs/design/d25-05b-battle-effects.md) and [Chapter 01 production roadmap](docs/design/chapter-01-production-roadmap.md). Verify actual main/PR/CI. C2 CI #242 failed in fixture, #243 retest; D1 branch based on fixed C2. Next independent presentation config and scene/plot audio, then formal art. No final assets or actual playback acceptance claim. No Chapter 02, RC2 or final freeze. Issue #13 awaits consolidated actual play, Issue #1 deferred.

## Current handoff entry (D25.05D2)
Read [scene sound and presentation JSON](docs/design/d25-05d2-scene-presentation.md), [external audio](docs/design/d25-05d1-external-audio.md), [Chapter 01 production roadmap](docs/design/chapter-01-production-roadmap.md). Verify actual main/PR/CI. D1 merged; D2 awaits CI. Next D26 formal character design and animation specifications, and fill remaining presentation needs as needed. No formal asset or native playback acceptance claim. No Chapter 02, RC2 or final freeze. Issue #13 awaits consolidated actual play, Issue #1 deferred.
