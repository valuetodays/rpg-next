# D24.08 — 基础剧情指令完整性审查

日期：2026-12-17。基线 main `ec3dadedfb673a6d8ef7d16a122e097f1e43a700`，PR #6 已合并，CI #212 / [50026508208](https://github.com/valuetodays/rpg-next/actions/runs/50026508208) SUCCESS；合并后 CI #213 / [50028567504](https://github.com/valuetodays/rpg-next/actions/runs/50028567504) 本次查询：in_progress/尚无结论。本轮为基于实际源码的能力审查及范围决策提案，不新增运行时指令，不宣称所有计划已实现。

## 1. 取证方法和术语

实际读取 ContentLoader.event/parseChapterMaps、EventDefinition、EventMatcher、EventScheduler、EventMap、GameProgress、RuntimeCoordinator 相关契约、GameSession、StoryJournal、Inventory、CharacterState、GrowthDefinition（此前 D24.07 已核查学习链）、BattleContent、SkillDefinition、BattleEngine、SceneEnvironment、StoryAudioPlan、OpeningCinematic、ChapterPortals、AGENTS.md、scene-actions.md 及现有回归测试入口。以 parser 能否接受配置、执行器能否执行、持久化及失败行为是否有证据区分能力。SUPPORTED=配置已有明确接口；LIMITED=只能通过已有专门机制实现或受约束；MISSING=普通剧情配置无此接口；DEFER=不纳入当前默认补齐范围。不是对任意未来剧本的保证。

## 2. 现有配置语法清单（不是完整参考手册）

ContentLoader.event 识别 22 个动作 token。ShowMessage、WaitForConfirm 为 Java 内部动作，不是当前 properties 可用 token；BATTLE、TRANSFER 等以配置名为准，不能把内部类名当配置命令。

| 类别 | 配置 token | 参数概要 |
|---|---|---|
| 对话与选择 | SAY, CONFIRM, WAIT | speaker/text；prompt（确认或取消）；seconds |
| Flag | SET_FLAG, COMMIT_FLAGS | flag/value；expected/updates |
| 人物 | SPAWN_ACTOR, DESPAWN_ACTOR, FACE, MOVE, POSE, PLAY_ANIMATION | actor/at/direction；actor；actor/direction；actor/direction/steps；actor/pose；actor/clip |
| 表现 | SHOW_PROP, FOCUS_CAMERA, FOCUS_TILE | style/title/text；actor；at |
| 地图 | TRANSFER, SCENE_TRANSFER | map/spawn；map/spawn/nextEvent |
| 战斗和服务 | BATTLE, SHOP, REST, LOOT | encounter；shop；price；items/silver |
| 银两 | GAIN_MONEY, SPEND_MONEY | amount，可选 expected/updates |

触发 token 共 5 个：ENTER:region、LEAVE:region、REGION:region（交互）、ACTOR:actor（交互）、CONTINUATION:event（只能由场景续接触发）。条件 token 共 3 个：FLAG_TRUE:id、FLAG_FALSE:id、REGION:id（触发者位置）；对应两个 Java Condition 类型。多个条件是 AND；多触发项为 OR，优先级从高到低，同优先级按 ID 排序，NPC 对话优先匹配单条可执行分支并有日常 fallback。配置事件固定 PLAYER；repeat=REPEATABLE/ONCE_PER_MAP_LOAD/ONCE，lock=NONE/PARTICIPANTS/ALL，actions 1–256。不同动作有额外约束，不能自由混排。

## 3. 能力矩阵

| ID | 能力 | 状态与现有依据 | 建议 |
|---|---|---|---|
| A01 | 普通对话、等待、确认取消 | SUPPORTED SAY/WAIT/CONFIRM；取消停止当前事件但不回滚先前已完成动作 | 保留；任意多选分支不是现有功能 |
| A02 | Flag 条件、提交、事件优先级 | SUPPORTED FLAG_TRUE/FALSE、REGION、SET_FLAG/COMMIT_FLAGS；守卫及 ONCE | 保留；不用全局 Flag 代替人物已获知事实 |
| A03 | 银两收支 | SUPPORTED GAIN_MONEY/SPEND_MONEY，余额/溢出/可选 Flag 事务；实际纸鸢支线 CI #212 | 保留；不是代管款 |
| A04 | 银两判断 | LIMITED 支付末尾校验余额，无法用余额决定前置对白分支 | P1 补只读条件 |
| A05 | 普通物品获得 | LIMITED LOOT 可发物品及钱，必须独立 ONCE/ALL 交互；商店与战斗奖励有独立规则 | P1 通用 GAIN_ITEM |
| A06 | 普通物品扣除 | MISSING 剧情无 TAKE_ITEM；Inventory.remove、使用/出售已存在 | P1 通用 TAKE_ITEM，禁止隐式卸装备 |
| A07 | 物品数量/持有条件 | MISSING EventMatcher 只读 Flag/位置；Inventory.count 与 GameSession.owned 不同 | P1 数量条件明确普通背包口径 |
| A08 | 任务物品及代管款 | SUPPORTED StoryJournal ITEM/CUSTODY，从 acquired/released Flag 投影；不可消费，SHOW_PROP 仅展示 | 不重复造 GIVE_QUEST_ITEM；文档给出配方 |
| A09 | 任务步骤及日志 | SUPPORTED 外置 start/steps/done/objective，校验顺序；一个主任务、多个支线 | 保留，复杂多分支任务 DEFER |
| A10 | HP/MP 恢复、状态处理 | LIMITED REST 可恢复当前队伍至满、复活并清状态；可付费，状态全好不收费；药物消费可定量恢复，剧情不支持指定目标/数额 | P2 建议 RECOVER，明确倒地/状态语义 |
| A11 | 人物永久属性 | LIMITED CharacterState.gainPermanent、药物永久加成，剧情无直接动作 | P2 评估 GAIN_ATTRIBUTE，不开放任意覆盖属性 |
| A12 | 经验奖励 | LIMITED 战斗胜利全体参战者获经验；CharacterState.gainExperience 已有，普通任务无剧情入口 | P1 GAIN_EXP，明确目标及溢出 |
| A13 | 学习武学与成长 | LIMITED 外置固定等级/XP 学习链（至多99级）；无任意剧情授予武学的持久字段 | 先保留固定学习链；独立 LEARN_SKILL 仅有明确剧本需求再设计存档迁移 |
| A14 | 伙伴加入、离开、再次加入 | SUPPORTED 已有 companion 配置+membershipFlag+syncParty；离队角色独立状态保留、读档验证；主角+最多2个伙伴定义 | 不添加 JOIN/LEAVE 同义命令；P2 补实际离队/再入队回归，队伍上限变更需单独产品决策 |
| A15 | NPC 出现、消失、走位、方向 | SUPPORTED presence/SCENE_ONLY、SPAWN/DESPAWN/FACE/MOVE；格子碰撞与锁 | 保留；MOVE 非自动寻路 |
| A16 | 动画、姿态、道具展示、镜头 | SUPPORTED 外置 clip、POSE、SHOW_PROP、FOCUS_CAMERA/TILE；事件结束清理 | 保留现有枚举和表现，不宣称任意新动画动作 |
| A17 | 切图、门、区域触发、连续演出 | SUPPORTED TMJ+TRANSFER/SCENE_TRANSFER、出入口标记、条件 | 保留；M06 探针证据 #211/#212 |
| A18 | 动态碰撞/可变地图物件 | MISSING 碰撞来自静态 TMJ；Flag 可控制事件与 NPC presence，不等价于任意格子开关 | P2 有锁门/桥梁/机关需求再做；先用带条件的出口 |
| A19 | 发起战斗与胜负 | SUPPORTED BATTLE 引用 encounter；胜利继续、失败返回标题，不提交胜利事件；不支持配置任意败北分支 | 普通剧情保留；特殊败北仍需设计 |
| A20 | 战斗技能目标/效果覆盖 | LIMITED 当前 SkillDefinition 为单目标 DAMAGE/HEAL/POISON/SLEEP/SEAL/CONFUSE；无通用群体、复活技能、数值 Buff/Debuff 及逃跑命令 | 独立战斗规则审查，不能把“新增技能配置”误认为新效果也可配置 |
| A21 | 天气及昼夜 | SUPPORTED 规则从 map/event/fromAction/Flag 解析 CLEAR/LIGHT_RAIN/RAIN、DAY/NIGHT；无任意时间轴天气动作 | 保留，不重复造 SET_WEATHER；更多天气按需求 |
| A22 | 音乐及音效 | LIMITED StoryAudioPlan 按 Mode/Theme/战斗表现选固定合成 track/cue；无剧情播放指令或外置音源映射 | P2 后续有音乐/音效素材时独立设计，非本轮默认开发 |
| A23 | 章节起止及连续流程 | LIMITED 开场固定 M01/M02，结尾固定“敬请期待第二章”，单包内通用切图不等于跨章节连续流程 | 冻结仅第一章基线；真正第二章前须有独立章节切换设计 |
| A24 | 内容发布与存档 | SUPPORTED 完整外置包/安装激活回退、稳定 ID、稳定事件边界磁盘读档；新 ID 的存档不保证回退旧包 | 保持格式和校验，不能用测试模拟代替真实玩家验收 |

## 4. 建议补齐范围（尚未实现或锁定）

### D24.08A — 优先 P1：普通资源与条件
- GAIN_ITEM / TAKE_ITEM（命名候选）：item, quantity，正整数，已有物品 ID；单次或有限明确可重试事件，末尾事务，可选 guarded Flag；只扣背包数量、不自动拆装备、不误操作剧情代管物品。库存上限遵循已装备计入总拥有量的现有契约。验证背包满/不足、无效 ID、重复、取消、稳定读档和原主线无回归。
- MONEY_AT_LEAST / MONEY_BELOW、ITEM_AT_LEAST / ITEM_BELOW（命名候选）：在只读资源上下文里进行分支选择，提交前再次验证资源；明确新条件在事件挑选、执行前复核、可见标记和 NPC fallback 的统一语义，不仅在 UI 中判断。精确语法后续确定。
- GAIN_EXP（命名候选）：正 long，目标为已定义且合适的当前人物/队伍，检查溢出和等级链；一次性终止提交，不擅自授予链外武学。若需奖励+扣除多种资源一次提交，先评估一个资源事务模型，不随意串联独立不可逆动作。

### D24.08B — 按必要性 P2
RECOVER / GAIN_ATTRIBUTE 候选、伙伴离队/回归自动回归；动态碰撞、音效、任意多选、独立习武、战斗新效果、跨章节机制各自按真实内容需求设计，不全部列为冻结前强制实现。尤其是技能群体/复活/Buff/逃跑属于战斗玩法，不是简单添加事件 token。先确认玩法范围。P1/P2 是审查建议，非用户已批准的详细语义。

## 5. 证据与验收计划

既有自动化入口：EventDefinitionsTest、EventSchedulerTest、GameSessionTest、InventoryScenarioTest、InventoryTest、StoryJournalTest、CharacterStateTest、BattleEngineTest、BattleMedicineTest、ChapterOnePlaythroughTest（完整四分支、支线全阶段、金钱收支、外置扩展、旧档）、ContentInstallationTest、StoryContentBundleTest、OpeningCinematicTest、StoryAudioTest。CI #212 SUCCESS 仅证明该版本已有测试通过，不证明每一项上述能力都有专用全覆盖测试。新指令逐个采用配置解析、拒绝非法组合、真实 GameSession 以及失败/恢复证据；若无合适正式剧情，不硬塞入故事，可用隔离外置探针。

用户已要求基础能力审查，不在本次审查提交直接实现所有缺失功能。当前工程后续顺序：D24.08 指令审查及必要补齐 → D24.09 指令参考手册（完整参数、示例、失败条件、可组合性、证据）→ D24.10 集中验收与第一章引擎冻结。之前 D24.07 中的冻结入口由此计划替代。Issue #1 M05 长按继续暂缓；Issue #2 新提示、支线（含金钱收支）、旧档不重播序章仍待集中实机，不宣布冻结；不发布 RC2、不开始第二章或制作正式美术。

## D24.08A P1 资源指令实现及第一章成品顺序（2026-12-17）

PR #7 已合并至 main `25d9068846daf476987879d8c604e2f1dcfd53c6`，CI #213/#214 SUCCESS。用户批准先实施 P1，并明确第二章前要完成角色图片、武学特效、剧情特效等。实现 GAIN_ITEM/TAKE_ITEM/GAIN_EXP 与 MONEY_AT_LEAST/MONEY_BELOW/ITEM_AT_LEAST/ITEM_BELOW，统一资源事务与真实条件调度、旧档读取及标记语义。外置 M06 扩展测试已提交，CI 尚待验证；正式第一章剧情不变。详见 docs/design/d24-08a-resource-primitives.md 和 docs/design/chapter-01-production-roadmap.md。D24 工程基线不等于第一章成品；后续角色/战斗/特效/地图/UI 制作和集中验收完成后，才讨论第二章。
