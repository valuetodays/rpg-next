# F06 · 临溪客栈空间与通用 NPC 日常行为

2026-12-23 · 用户集中试玩反馈及确认。F02–F05 工程结项 PR #73 / CI #364 SUCCESS，已合并 `4dfcca0b7e33403b6faafe1a16d9a9c9065377c0`；合并 CI #365 另行核验。F06 不代表整个第一章重新冻结。D26 正式美术、第二章、RC2 暂停。

## 用户确认与设计边界

- 老板说「我去烧水，拿干净布」时，必须有空间依据和可见行动。厨房应真实可进入，可为后续剧情复用，不为当前剧情造一个一次性房间。
- 位置符合客栈经营：厨房与柜台邻近，伙计端菜、收拾餐桌不穿过休息区；预留后门与物资路线，后院本阶段不开放。
- 新增一名普通客栈伙计，日常行为通过通用引擎与外置资源驱动；当前不需要新增支线、烹饪/经营系统、复杂时间表或正式美术。
- 区分静态、日常、剧情与对话行为。剧情优先于日常，玩家交互暂停相关人物日常行为，结束后恢复。不可因 NPC 移动阻塞主线、临时领队、存档或转场。
- 走位、碰撞、存在、角色身份、朝向、状态与故事标记一致；姓名不承担身份。现有人物认知边界、对白与旗标语义不改。

## F06.01 · 实际地图及能力审查、隔离空间样板

现行 M02 22×16、32px tile，柜台 x15–19,y11；老板锚点 (17,12)，休息区与原场景演员在左侧。现有柜台左 x14、右 x20 均可绕行。不移动原人物锚点、餐桌、柜台、出入口、碰撞和剧情格。候选厨房门位于北侧 (19,14)，大厅返回点 (20,14)，与入口不是同一格；右侧走道 x20 连接厅内，左侧可绕柜台；若后续实际多人运行导致单格拥塞，优先扩宽或设等待位，不允许穿人。新增 M07（M06 已用于 E05 测试探针，避免相互覆盖），12×10 格，厨房入口/返回大厅点 (9,2)/(9,1)。灶台、水缸、置物架、案板、柴火占位与通行分离。北墙预留未来后门方向，本次保留碰撞，不设神秘传送、不开放后院。

F06.01 只在测试资源中提供修改后 M02 与 M07 TMJ，沿用旧 tileset，使用占位图块表达家具，不声称已完成正式厨房视觉。基于导出的正式包加载器添加两向门事件及展示主题，验证新增地图、原大厅所有碰撞及人物锚点不变、服务通道与设施可达、实际格移切图、保持按键不回弹、当前版磁盘存读档及返回旗标不变。正式包仍是 v3，玩家本轮试玩不受影响；本阶段不加伙计与新剧情，不修改生产 Java。CI 待核验。

## 通用引擎能力缺口（按实际源码）

- [NPC 生命周期](npc-lifecycle.md) 当前按 Flag/场景/领队绑定核对当前地图演员，锚点与运行占用分离。切图重建目的地图运行时，存档只保存当前 map 的占用、朝向及剧情状态；缺少一个 NPC 跨地图持续身份与位置。
- RuntimeCoordinator 已有 npcMoves 输入，使用共享格移、预留和事件锁；不是自治日常调度器。脚本 MOVE/MOVE_TO 等可复用正常碰撞，但不能单独将一个 NPC 从本地图转移至另一地图；TRANSFER/SCENE_TRANSFER 面向玩家与场景，不能假装 NPC 自己跨图。
- EventScheduler 支持 PARTICIPANTS/ALL、取消、等待、队列与稳定边界。不得为日常行为另建不遵守这些锁的计时器。日常移动不应意外触发玩家入口或者剧情 ENTER/LEAVE。
- 本轮不设置全世界所有不可见 NPC 的持续模拟。候选离屏模型：只保留跨图路段/进度的轻量状态，以逻辑时间推进，进入地图时安全重建；菜单、战斗、剧情锁内暂停相关日常时钟。先测试再固定精确语义。

## 分阶段实施（具体技术细节为候选，由测试驱动）

| 阶段 | 交付与门禁 |
| --- | --- |
| F06.01 | 地图实证、通用机制审查、隔离外置样板；本 PR |
| F06.02 | 通用日常行为定义、严格解析/引用校验、同图 MOVE/WAIT/FACE 循环；复用格移、确定性逻辑时间，无碰撞穿越；原内容默认静态 |
| F06.03 | 通用优先级、暂停与恢复、剧情接管/失败/取消、玩家对话、拥堵等待与避让；不抢占已提交格移、不挤开玩家；主线演员锚点/走位和互动门槛保护 |
| F06.04 | NPC 自主跨图和独立剧情跨图动作：单一身份单一位置，门口到达后目的保留/安全出现；不切玩家地图，不调用玩家传送；离屏规则与当前版本存档验证 |
| F06.05 | 正式 M02/M07 地图接入、新伙计外置日常及默认对话；老板原剧本第 41 句后实际走向厨房并离开，在合适剧情边界返回，保留其后主线/三支线问询的可达性，不改变沈柳对白和既有事实；暂不制作正式图或物品端取动画 |
| F06.06 | 完整通关、三支线 16 种完成顺序、领队、厨房存读档、当前版外置安装及回退、门堵塞/切图/夜景、反复回访；CI 通过才合并，集中实机观察实际动线和演出 |

F06.05 在 F06.02–04 的 test-only 模型可用后启用生产内容，避免半成品扰动用户正在执行的 F05 实机体验。允许前期普通阻塞等待，必要时引入受限路径寻找；不承诺通用任意 AI 或全世界模拟。后续剧情可以调用厨房，但不在本阶段创作额外剧情。保留历史开发档不兼容的用户决定，验证本次当前版本档。

## 2026-12-23 集中实机反馈后的执行顺序

PR #74 / [CI #366](https://github.com/valuetodays/rpg-next/actions/runs/51260553050) SUCCESS，已合并 `eeaa6484b00b690ac01b39d695a9a97641b5c600`；main #365 SUCCESS，合并 CI #367 待核验。F06.01 隔离样板完成，正式地图未启用。最新 [F06–F09 统一实施计划](f06-f09-playtest-implementation-plan.md) 优先处理 #76 进度阻断及 F07 交互/资源反馈/同行入场，再回到 F06.02。F06.04 同时为 #78 老人回家分镜提供通用能力。原 F06 方案和门禁保留，不重复 F06.01。


## F06.02 实施记录

F07.04B 已合并，main CI #388 SUCCESS。见 [F06.02 同图日常行为契约](f06-02-npc-routines.md)，本阶段只实现通用能力、隔离测试，不启用正式厨房与伙计，不更新正式 v6 资源。等待 CI；下一阶段 F06.03 完善剧情/对话接管、恢复及堵塞语义。


## F06.03 实施记录

F06.02 PR #87 / CI #389 / main #390 SUCCESS（391 tests），main b1119c409。详见 [F06.03 剧情接管和避让](f06-03-npc-routine-priority.md)。本阶段采用保守全当前地图日常暂停、等待已提交格移、原交互事实复核、保留等待时间以及显式/自动保护格；不承诺任意拥堵必然解开，不启用正式内容，F06.04 再处理跨图和持久化。CI 待核验。


## F06.04 分批执行

F06.03 PR #88、CI #391/main #392 SUCCESS（401 tests）。F06.04A [世界 NPC 身份、位置与存档](f06-04a-world-npc-state.md) 先建立唯一身份和多地图槽、离屏冻结、安全出现与当前 v4 存档；CI 待核验。F06.04B 再实现独立 NPC 过门（自治/剧情两种入口），不是调用玩家 transfer。A/B 都不启用正式厨房或修改家书剧情。


F06.04A 验收：F06.04A PR #89 / CI #393 / main CI #394 SUCCESS，main `f644313671bcd86f0fc333f29aa25043ac8f9d1e`，两次 406 JUnit（215 core、191 gdx）0 failure/error/skipped；E05/native rollback/Unicode 自检 PASS，实际桌面 WGL BLOCKED_ENVIRONMENT。 B [独立跨图](f06-04b-npc-crossing.md) 实现待 CI。正式内容仍未启用厨房；下一步 F06.05。

正式厨房前增加 F06.04C：默认离屏冻结不变；显式配置有限返程，让玩家不跟进厨房时仍能观察伙计自然返回。不得以支线专用 Java 解决。


F06.04B [PR #90](https://github.com/valuetodays/rpg-next/pull/90) / [CI #396](https://github.com/valuetodays/rpg-next/actions/runs/51329136346) / [main #397](https://github.com/valuetodays/rpg-next/actions/runs/51329915857) SUCCESS，main `36946ea384fecea5fd0023fd123b0261cd4039a3`；两次 414 JUnit（223 core、191 gdx）0 failure/error/skipped，E05/native rollback/Unicode 自检 PASS，桌面 WGL BLOCKED_ENVIRONMENT。 C [受限离屏返程](f06-04c-offscreen-return.md) 仅启用显式 WAIT;CROSS_RETURN、目标为当前地图且人物处于精确源格；实现与隔离测试待 CI。下一步 F06.05 正式厨房。


## F06.05A · 正式厨房及伙计（2026-12-23）

F06.04C PR #91 / CI #398 / main CI #399 SUCCESS；main `68b3f35cb5ad2409895dae8e47a54b1ec882e02c`，420 JUnit（229 core、191 gdx）。正式包升 v7，M07 厨房与 M02 双向门启用；新增唯一世界 NPC char_f，复用 MOVE/WAIT/CROSS/CROSS_RETURN，两个地图槽共享身份。测试及 CI 待核验。F06.05B 才接入老板第 41 句后的实际厨房动作；不改原台词、支线或生产 Java。集中实机验收待完成。

## F06.05B · 老板烧水行动及返场（2026-12-23）

F06.05A PR #92 已合并 main `343834530b6530171cd3f347ba4352fb379f8970`。用户明确确认 GitHub Actions 额度恢复前暂以精确 PR HEAD 的本地全套自动化 PASS 为合并依据；保留 hosted workflow，不修改现有分支保护、不冒充 CI SUCCESS，合并后仍核对 main CI；恢复 hosted 额度后恢复原正常门禁。Windows 11 实际验证 `69d15cf1a907fdb03eb8e8cfe34194ed06c7311f`、ZIP SHA256 `3e6af9b592f044a585741b055ba9dfa6fcaa6e4f8b384dde2cee02f76d12424a`，2026-12-23 23:13:02–23:14:52 +08:00（110.177s）；421 JUnit（229+192）全 PASS、0 failure/error/skipped，五阶段均 exit 0，内容回退、native E05、实际桌面空格/Unicode 均 PASS。PR CI #404 与 main CI #405 均 failure、未运行任何 job steps，不能视为 hosted PASS。用户认可 %TEMP%\\rpg-next 报告目录。

[F06.05B 设计及测试](f06-05b-innkeeper-kitchen-scene.md)：正式 v8 外置场景，同一 char_e 在夜间原台词后实际走向厨房，原对话继续，结尾前回柜台；不变更生产 Java、原剧情及支线。实现与测试待本地全套验证；下一步 F06.06。

## F06.06 · 综合回归（2026-12-23）

F06.05B [PR #93](https://github.com/valuetodays/rpg-next/pull/93) 已合并，main `ce600dec87d074d47d4bc2f4c0a57b17402a1812`。精确 PR HEAD `ddb51bc0b3194e9aaaea1324affead34cd0545c7` Windows 11 本地全套 PASS（用户确认临时门禁）：ZIP `rpg-next-ddb51bc0b319-20261223T154728275Z.zip` SHA256 `87635ac3ca4df8c0b04a30e5ecc46ee7530e53c72f44225e99636a575abf43fb`，2026-12-23 23:47:28–23:50:06 +08:00，158.501s；422 JUnit（229 core、193 gdx）全 PASS、0 failure/error/skipped；五阶段 exit 0，native E05、内容更新回退及实际桌面空格/Unicode PASS（8 PNG）。前两轮测试观察器及朝向误断言均修正。Hosted #408 与 main #409 failure、无 job steps，不视为 hosted SUCCESS。

[回归方案及新增测试](f06-06-kitchen-integrated-regression.md)：夜间主线前重复进出厨房、两种领队 scope 叠加顺序持三支线物品的厨房存读档与完整通关、阻塞伙计返场存读档及释放。正式 v8 与生产 Java 不改；待全套复验，下一阶段 F08.01。

## F06.06 最终状态

2026-12-24，[PR #94](https://github.com/valuetodays/rpg-next/pull/94) 按临时门禁合并至 main `bd223951a6fcc4d6bbc774e6230c6504663009fb`。Windows 本地验证 PR HEAD `b16f71c4e6e9fdc8fa51050fd237e707cfa32fd3`，424/424 JUnit 通过，五阶段全部通过。GitHub Actions [PR #413](https://github.com/valuetodays/rpg-next/actions/runs/51464123146) 和 [main #414](https://github.com/valuetodays/rpg-next/actions/runs/51465339361) 均为 failure，build 未返回执行步骤，无法据此确定失败原因。正式内容保持 v8，生产 Java 未改。F06.06 工程回归完成，集中试玩待验收。按用户要求停在此处，F08 未启动，不制作正式美术、不开发第二章、不发布 RC2。

[完整验证记录](f06-06-kitchen-integrated-regression.md)
