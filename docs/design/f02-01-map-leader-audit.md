# F02.01 地图领队现有能力审查

> 2026-12-22 后续用户决定：尚未发布 v0.0.1，无需兼容历史开发存档。本文旧 v1 迁移建议作为历史审查记录，不再是验收要求；实际身份迁移和当前版本存档规则见[最新规范](character-identity-standard.md)。

2026-12-22 · **审查完成，未实施**。基线 main `564030379e0a4a9735a72177bc175c6028991abb`，PR #43 已合并，[CI #292](https://github.com/valuetodays/rpg-next/actions/runs/51021561310) SUCCESS。结合[领队设计](story-map-leader.md)、[OBJ-01](obj-01-content-only-chapters.md)、[指令参考](engine-instruction-reference.md)及实际 Java、外置资源审查。此前桌面 WGL 验证受环境限制。此轮只变更文档。

## 1. 当前结构与缺口

| 现有位置 | 实际行为 | F02 风险及处理方向 |
| --- | --- | --- |
| engine-core · EventMap.PLAYER_ID、RuntimeCoordinator（内部地图运行状态）、输入与移动完成处理 | player 是地图占位、输入、交互、触发与锁定的固定键 | 保留控制格键，禁止把整个地图玩家键重命名为成长 ID |
| ContentLoader.battle、BattleContent.activePartyIds、GameSession.PartyRoster | hero 成长 ID 为 player；伙伴使用 growth ID，入离队由 Flag 驱动，主角始终在队伍并排首位 | 领队是独立状态；复用当前成员验证，不修改队伍顺序、战斗出场、共享资源 |
| 外置 growth.json、chapter-01-map-content.properties、chapter-01-story-art.properties | 沈舟成长 ID 与地图控制键均为 player；柳清禾成长 ID 为 healer、入队旗标 healer_joined，地图临时演员为 liuqinghe；两种资源角色均为 HEALER | 必须有可配置的成长 ID 与剧情演员身份关联。不能按名称、角色模板或 liuqinghe 字符串推断。保留旧 ID、剧情标记及存档 |
| StoryGame 地图绘制、ActorSpriteArt.drawPerson、ActorSpriteAssets.Plan.sprite、StoryArtPlan | drawPerson 使用地图演员键取角色与精灵；玩家名称取 session.playerName()；成长角色已有独立图像查找，模板可回退 | 对玩家格使用实际领队成长 ID 对应的图像及名称；其他演员用映射决定资源身份。序章 drawPerson(player) 属于固定沈舟演出；HUD 当前使用 heroState，保持明确的主角数值语义，不让它冒充领队属性 |
| ContentLoader.actions、EventDefinition、EventMap 验证、EventScheduler、EventContext、SceneBlocking | FACE/MOVE/MOVE_TO/POSE/PLAY_ANIMATION/FOCUS_CAMERA 等引用地图演员键，SAY 文本、头像、gaze 独立；临时演员需预定义锚点、空位及锁 | 新指令进入既有类型化动作和解析校验，复用事件执行锁与路径；叙事明确指谁时不可只靠当前 player。切换不能产生同一人物的第二个地图形象 |
| RuntimeCoordinator.spawnSceneActor / despawnSceneActor / releaseLocks | 拒绝已出现的地图键和占位；临时角色随事件锁释放退场。没有跨演员键的人物身份去重 | 现有去重只对键有效；须在角色身份层验证，且禁止直接删除正在占用的控制格 |
| GameSession.newGame、restore、PartyRoster.prepareFlags/applyFlags、enterEndingIfReady、ChapterRoute | 新游戏初始化队伍；Flag 提交更新成员；章节边界从进度恢复 | 领队恢复关系在会话层保存，成员变更同一逻辑事务清理失效指定；切图、战斗胜利返回保留；失败退标题、新游戏正确清空；章节完成时显式结束不再有效的任务指定 |
| RuntimeCoordinator.Snapshot、GameSave、SaveFile | 地图快照只有地图、格坐标、朝向、旗标、完成记录；GameSave 有人物、背包、银两；SaveFile.VERSION=1 严格版本和摘要验证，GameSession.restore 重建迁移后的快照 | 保存有序有效领队指定；建议显式增加可读 v1 的新格式版本，不默改 v1、不要把字符串编码到 Flag。旧档默认主角；严格校验未知 ID、重复 scope、异常长度，保留原子写入。E05 旧引擎读取新档的逆向兼容边界须另行验证和说明 |
| StoryContentBundle、StoryJournal、外置章节清单 | 加载时已有资源引用、头像、音效、条件等验证，任务进度及迁移使用 Flag | 领队映射及指令引用纳入装载校验，任务完成标记与领队作用域解除保持一致。新章节配置不得依赖 Java 写死成员 |

备注：表中地图内部运行状态泛指 RuntimeCoordinator 当前地图上下文；无需为审查新增架构层。

## 2. 第一章已有剧情受影响范围

从外置 chapter-01-map-content.properties 核对，至少 M02 的 night_scene、xuyan_interview、package_transfer、urgent_report、compensation_delivery、care_arrangement，M04 的 kite_tree，以及 M01 的 chapter_finish 存在 player 走位/朝向与柳清禾临时出场语义；结章还有并行离场。M03 药铺救治及入队、M05 仓房战斗返回、普通 NPC 的主角署名也应回归。普通门口、区域触发及路径输入仍使用 player 控制格即可。不能用全局替换 player 来迁移剧情，也不能只改贴图。此前 F01.01～07 的自动转向不能覆盖显式 FACE。

现有剧情多为沈舟视角。F02 优先保留其既有编排，在进入明确的沈舟主导段时用外置配置临时指定沈舟，在离开该段时恢复外层指定；普通探索不强制恢复。对需要由当前领队以外的角色发言或走位的场面，显式绑定人物身份并使用已有临时演员能力。载入校验和运行校验互补，不要求静态分析穷尽全部旗标组合。开场柳尚未入队时正常保持沈舟。

## 3. 建议实现约束（F02.02 起验证）

- 保留地图实体 player 与战斗成长 ID player 的既有语义，独立存储当前领队的成长 ID；默认从 heroGrowth.id() 获得。
- 作用域指定采用有序记录 (scopeId, memberId)，从最新仍有效指定取领队。按 scope 精确解除，支持非栈顶解除；重复指定同一 scope 的行为明确并测试，建议更新同一条并置顶，不增加重复条目。持久段与事件临时覆盖分开；临时覆盖随正常结束/取消/异常清理，持久指定仅按明确事件指令及有效性清理。不要在每次普通切图时清除全部作用域。
- 切换发生在事件持锁、玩家空闲、无冲突演员的边界。先验证再提交；未知、未入队、重复同屏身份或移动中请求失败时保留此前状态。角色 HP 与领队是否有效的规则需与现有地图探索/战斗规则协调，避免擅自改变玩法。
- 候选 SET_MAP_LEADER / RESTORE_MAP_LEADER 使用 growth ID 与 scope，不按中文姓名识别。原设计中的 liuqinghe 为人物示意；当前真实请求应为 healer，正式语法待 F02.04 确定。剧情演员与成员映射可由外置资源声明，现有资源缺省兼容默认沈舟带队。
- 先用独立测试内容模拟任意伙伴（包括非柳清禾的测试伙伴），再用真实章节验证。F02 不开发 Q02/Q03。F03/F04 以外置资源和测试为主，缺口单独作为通用引擎改进审查。

## 4. 测试落点与风险优先级

高：player 双义、healer/liuqinghe 双 ID、临时演员碰撞、存档版本及 E05 升级回退。中：HUD 语义、章节边界、任务交错下的事件清理。低：控制格已独立、已有伙伴图像模板、已有方向移动与资源验证可复用。

- PartyScenarioTest：入离队和独立领队、战斗及成员属性保持。
- RuntimeCoordinatorTest / EventSchedulerTest：锁、切换、身份重复、取消、切图、嵌套和非顺序恢复。
- SaveScenarioTest：真实 v1 fixture、领队作用域往返、损坏/不兼容状态拒绝；继续 E05 冻结引擎证据。
- ActorSpriteAssetsTest / StoryContentBundleTest：成长角色外置图像、身份映射、无效指令引用及旧包回退。
- ChapterOneMapRuntimeTest / ChapterOnePlaythroughTest：无改动主线、床边和纸鸢战、结章，分别在默认和测试伙伴带队背景回归。

结论：现有引擎可以复用控制、移动、剧情调度、角色图像和伙伴名册，尚不能仅靠编辑现有资源安全切换领队。F02.01 结束，下一步 F02.02。实际图形效果、存档迁移实现及所有新增测试仍待实施。
