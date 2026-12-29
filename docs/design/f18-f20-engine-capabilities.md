# F18–F20 · 通用引擎能力补缺计划

2026-12-28。用户明确先暂停 F17.B、图片及相关功能，重新评估引擎并授权按 F18→F19→F20 研发。以实际 main `4eb7a32bd2b812b5cba46903b0d3a55ef3fcae40`、[PR #285](https://github.com/valuetodays/rpg-next/pull/285) / [PR #794](https://github.com/valuetodays/rpg-next/actions/runs/52251000420) / [Main #795](https://github.com/valuetodays/rpg-next/actions/runs/52251129751) DOCS SUCCESS、[独立审计记录](https://github.com/valuetodays/rpg-next/pull/285#issuecomment-8143382068) 为基线。最近 FULL [Main #789](https://github.com/valuetodays/rpg-next/actions/runs/52246786441) 156 XML、741/741（Core302、GDX439、零失败、错误、跳过）；不把 DOCS 当成重跑 FULL。正式 v22、综合版 01、F12.08 候选仍隔离。0.0.1 前不要求跨版本存档兼容，保留既有测试及当前版本正常存读档、拒绝损坏档。人工集中试玩暂缓。

## 1. 范围与顺序

不为增加功能数重复实现现有 F14 条件/整数变量/对白、F15 战斗模拟、F16 真实战败恢复、队伍生命周期、外置地图、E04/E05 线性续接。详见 [F16](f16-chapter-01-product-readiness.md)、[指令手册](engine-instruction-reference.md)。F18 独立习武、F19 组合事务、F20 动态障碍是现有实现实际限制，先做最小通用能力；用户于 2026-12-28 确认 F19、F20 工程完成后实施 [F21 战斗伤害模型研究](f21-combat-damage-model-research.md)，先实验、不修改正式战斗数值和模型。原编号 F21 复合武学移回未排期候选能力池，原 F22 非线性任务状态、F23 多阶段战斗仍仅候选，不自动实施。暂不引入脚本 VM、自由职业树、技能熟练度、概率学习、任意事务框架、复杂推箱子、第二章内容。图像、美术、正式音频迁移、交易/当铺、村西出口、轻功、RC2、正式剧情/数值变更均不在本阶段。不得关闭未实际验收 Issue。

## 2. F18 · 独立武学习得

### 2.1 已有事实

[GrowthDefinition](../../engine-core/src/main/java/com/valuetodays/rpgnext/core/character/GrowthDefinition.java) 根据累计经验从各等级 learn 列表生成武学；[CharacterState](../../engine-core/src/main/java/com/valuetodays/rpgnext/core/character/CharacterState.java) 的 battleEntry 只用 growth.skills(experience)，afterBattle 比较完整武学列表、恢复/装备/经验创建不可变新状态；[ContentLoader](../../engine-core/src/main/java/com/valuetodays/rpgnext/core/content/ContentLoader.java) 读取全局 skills 并解析成长及敌人，现有 BattleContent 只保留成长、遭遇及名册。没有独立 LEARN_SKILL 或技能持有条件。详见 [D24.08B](d24-08b-character-primitives.md) 的历史延期项；不重新实现已存在的战斗技能选取和等级学习。

### 2.2 领域契约（F18.01）

- 永久角色运行状态单独持有不可变、按技能 ID 唯一的独立学习列表；不修改 GrowthDefinition、SkillDefinition 或经验。新角色独立列表为空；原构造入口兼容为空，现有游戏无额外技能。
- 有效武学按原成长顺序再追加独立习得顺序，ID 去重；同一技能若提前习得而后来升级自动习得，则成长顺序优先且只出现一次，独立记录保留；同 ID 不同定义非法。不允许重复主动习得（失败、无状态变更）；空、超界、重复、冲突定义拒绝。独立武学数有明确有限上限，首期 99 项/角色。不可变列表防止外部修改；学习不补血、不补蓝、不改状态、装备、经验或属性。
- 保留所有既有人物状态转换；战斗结算、经验、永久增益、穿脱装备、恢复、解毒及道具使用均带回独立列表。先纯 Java 测试，无会话/指令入口，无正式内容接入，不能将内核验收称作完整功能。允许以后 F19 用同一个纯状态转换做预检。

### 2.3 内容与存档（F18.02）

- 复用实际加载的全局武学目录（包括未进入成长/敌人列表的武学），验证稳定 ID，避免从 UI/名字猜技能；兼顾现有构造入口及既有调用。明确是否能学由外置剧情条件及角色目标控制，首期不引入职业限制。角色定义的成长与目录中相同 ID 必须一致。
- GameSave.Person 保存独立习得稳定 ID，恢复从当前有效目录解析完整定义；不序列化 Java 对象或技能数值。拒绝未知、重复、超过限制的记录以及内容不完整的档，不替换当前会话。允许必要的有意格式更新；保留无新状态旧测试契约，具体版本/槽位策略先查真实 SaveFile 及所有调用和既有固定字节样本，避免丢失正常存档。新局清空、离队保留、再次入队恢复，当前版本磁盘往返实测。先无外置脚本入口。
- 既有测试全部保留；独立写入、读取、损坏拒绝及版本内状态一致性覆盖。旧开发档迁移不作新研发门禁。

### 2.4 正式指令、条件和工具（F18.03）

提议外置动作 `LEARN_SKILL`，参数 target（在队永久角色 ID，不按领队/中文名猜）、skill（技能 ID）；复用现有 ResourceChange 的原子单动作及可选 expected/updates 守卫模式，先做无费用习得，不单独扣钱或消耗秘籍。条件采用显式角色 ID 与技能 ID（建议 `CHARACTER_HAS_SKILL:char_a:trial_skill`，可在 when 中 NOT；小写 ifskill 简写是否实现以实际一致性为准）。读取有效武学（成长及独立），缺角色上下文 UNKNOWN、不因 NOT 变真，校验全引用。事件中只在安全顶层终止动作执行，CHOICE/CONFIRM 取消无副作用，重复不消耗 ONCE 资格。条件可支撑 NPC、选项、调试提示；同步手册、事件依赖、内容审查、storyBrowser、storyReplay（只读技能断言），避免另造工具。明确尚不支持多资源收费学习，待 F19。

### 2.5 完整隔离回归（F18.04）

隔离候选加入一项当前成长表未含武学，通过真实交互学习，学前/学后条件与选项、重复拒绝、取消、正常战斗合法选择/消耗 MP/结算、升级不重复、同版本实际磁盘存读、离队重入、换图及新局。覆盖已有成长技能仍按原规则获得，正式 v22 数据文件/数值不变；明确桌面和玩家待实机。按实际代码情况细分 02/03，不跳过精确 PR FULL 与独立 Main FULL，下载并解析实际 XML、核对旧测试集合、scope plan/audit、required build，零失败、错误、跳过；纯文档先经过 DOCS 独立门禁。禁止 Java 单行 if。

## 3. F19 · 剧情资源组合事务（初步设计）

现有 ResourceChange 支持银两、道具、经验/恢复/属性和守卫 flags，GRANT/LOOT 已有组合奖励，COMMIT_FLAGS 可批量标记；但普通事件不是事务，先前成功动作不整体回滚。F19 不改变旧契约，不允许借多个独立动作伪装一次收费。复用现有不可变 inventory/character/progress 状态及实际校验：首期支持有限的同一事务中扣/奖银两、扣/奖物品、独立习得武学、完成标记（按 F18 实际结果确认），显式预检所有资源、目标、ID、容量、重复、上下界和最终旗标/队伍约束，失败不提交任何字段及 ONCE。先定义窄类型操作与最小 API，再外置配置，禁止并行、传送、动画、战斗或任意嵌套事务。首例仅隔离收费习武/秘籍消耗/任务奖励，费用不足、物品不足、重复、容量不足、条件变化及取消均无副作用，成功只执行一次并可同版本存读。详细实现须在 F18 验收后重新核实当前代码。

## 4. F20 · 动态障碍（初步设计）

[MapObjectCatalog](../../engine-core/src/main/java/com/valuetodays/rpgnext/core/content/MapObjectCatalog.java) 明确 Collision.MAP，物件不贡献动态阻挡；事件和静态碰撞分离。先评估现有格子占用/目标预留、移动/寻路/图层/地图切换、NPC 和传送落点校验，不改渲染资产。首期按外置成组格子与命名状态（既有 flags 若足够直接复用）为静态通行格附加可撤销障碍，支持开关门或解除封锁；明确只能阻挡原本可通行格，不隐式改变静态不可通行地形，避免把动态状态和实体占用混为一谈。关门请求若影响已占用或已预留格拒绝且无剧情副作用；移动/事件提示/寻路/地图审查及存读档采用同一有效碰撞；换图重建状态、同版本恢复、旧图无配置行为不变。隔离地图使用已有占位色块，涵盖关闭阻挡、打开通行、拒绝占用关闭、重进地图及磁盘恢复。详细契约在 F19 后按代码评估。用户无需对每个小功能逐次确认，若需要新玩法规则则单独提出。

## 5. 阶段状态

本轮先归档计划；F18.01 待 DOCS 主干门禁完成再提交工程候选。F18.02–04、F19、F20 未实施。F17.A 已完成，F17.B 与任何图片相关制作暂停，不覆盖候选或母稿。正式剧情、数值、内容、存档现状及用户反馈保持。


## 6. F18.01 · 内核实现候选

计划 PR #286 已合并，实际 main `35e4fdf03f235e6ffa1851c7be3e89142add2e43`，[PR #796](https://github.com/valuetodays/rpg-next/actions/runs/52252224716) / [Main #797](https://github.com/valuetodays/rpg-next/actions/runs/52252416899) DOCS SUCCESS，实际 plan/audit artifacts PR 18032770660/18031713289、main 18032896519/18033295036；[归档](https://github.com/valuetodays/rpg-next/pull/286#issuecomment-8143592766)。本次修改仅 CharacterState、CharacterStateTest 及本计划/交接文档。新增不可变 learnedSkills、99 上限、skills/hasSkill/learnSkill，原构造入口默认空列表；未独立习得时沿用旧成长列表。成长优先、独立获取顺序稳定、未来成长同 ID 同定义可提前学习且升级去重，冲突拒绝。所有已有 afterBattle、gainExperience、gainPermanent、equip、unequip、restoredAtCamp、recover、use 状态转换保留独立列表。新测试四项：学习不改变其他状态/原对象与重复拒绝；未来成长学习去重；战后、成长/装备、恢复/道具转换；不可变性、不同定义冲突、重复、列表上限和 null 拒绝。预计总 745（Core306、GDX439），以实际 FULL XML 为准。当前执行环境无 javac，无 Java25 本地编译或通过声明；依正式 GitHub FULL 门禁验收。尚未接入武学目录/存档/外置指令/真实玩家操作，不宣称完整学习功能完成；正式 v22、图片及旧候选不变。

## 7. F18.01 · 工程验收完成

PR [#287](https://github.com/valuetodays/rpg-next/pull/287) 已合并，实际 main `ffa01a0dc3d622e2e350463c22d0112d353d52b6`。精确 [PR CI #798](https://github.com/valuetodays/rpg-next/actions/runs/52252672450) （head 282edbcdfbb61531c22724f186792bbdf8448107，预览 cdf9e4ba14b6a6bbec9bf317ec02338df86f2ad1）及独立 [Main CI #799](https://github.com/valuetodays/rpg-next/actions/runs/52253652689) FULL SUCCESS，required build 完成。实际 artifacts：PR test XML 18033815129、plan 18032142686、audit 18032193883、desktop 18033690424；Main test XML 18033186768、plan 18032971757、audit 18031634268、desktop 18031584966。两轮各 156 份 XML（Core 54 份 306/306、GDX 102 份 439/439），零失败、错误、跳过。原 #789 741 项全部保留，新增四项；PR/main 的全部 745 用例标识和 F15 205 条输出一致，scope audit errors=[]。桌面 WGL/OpenGL BLOCKED_ENVIRONMENT、Unicode self-check PASS，不等同玩家实际验收。[归档](https://github.com/valuetodays/rpg-next/pull/287#issuecomment-8143874745)。本阶段仅独立学习领域状态通过。

## 8. F18.02A · 完整武学目录候选

实际 ContentLoader 已从 legacy properties 和分类规则统一进入 battle 解析，但构造 BattleContent 时丢弃完整 skills map。此次保留不可变稳定 ID→SkillDefinition 目录，允许内容中定义但从未分配给成长或敌人的武学，不因此授予任何角色；显式目录检查 key/definition ID 一致并覆盖各等级与敌人所引用的完整定义，同 ID 不同定义拒绝。既有三参构造根据引用推导目录，保持使用习惯；未知 skill(id) 拒绝。没有改变正式 v22、数值、剧情、资源、美术、正式 UI 或脚本。

新增三项测试：隔离 legacy 追加未分配习得候选、分类规则入口对照，不自动授予且未知拒绝/目录不可修改；既有构造入口推导与显式缺失、冲突、错误 key 拒绝；目录防御性复制、原主角不变。预计 748（Core309、GDX439），实际 FULL XML 为准；当前无 javac/Java25 本地编译，走 GitHub 门禁。

### 8.1 F18.02B 后续持久化契约（尚未实施）

GameSave.Person 记录独立学习 ID 列表，不写技能数值，恢复由 BattleContent 解析，所有角色（含已离队）状态在原会话替换前验证。现有 v4/v5 无独立学习时继续使用原契约（保留测试，非新增跨版兼容专项）；拟 v6 仅在至少一名角色具有独立学习时启用，变量表允许为空，随后有界有序 ID 列表，拒绝空记录、未知/重复角色、重复/未知技能、超限及尾随数据，保留 SHA-256 与原子写入，现有存档槽位不新增迁移策略。新局清空、离队保留、同版本磁盘往返及损坏拒绝实际验证，后续才接 F18.03 脚本/条件/工具。F17.B 与所有图片研发、人工集中试玩和全部延期项维持暂停。

## 9. F18.02A · 工程验收完成

[PR #288](https://github.com/valuetodays/rpg-next/pull/288) 已合并，实际 main `aad0db8d891a66f58195661c49104c0004694db5`。精确 [PR #800](https://github.com/valuetodays/rpg-next/actions/runs/52254524817) （head 561068866ac08616a1cbcbbec2f843389f240b44，preview be4d9649dd07e56b62f6225113bfc2fafed2d14f）及独立 [Main #801](https://github.com/valuetodays/rpg-next/actions/runs/52255390916) FULL SUCCESS，required build 完成。实际 artifacts：PR XML 18032253837、plan 18032963127、audit 18032014127、desktop 18032353533；Main XML 18034465403、plan 18033482858、audit 18033817630、desktop 18034515363。各 157 XML（Core 55 份 309/309，GDX 102 份 439/439），零失败、错误、跳过；原 #799 745 项全部保留，新增三个目录测试，PR/main 全部 748 项标识一致，F15 205 条输出一致，scope audit errors=[]。桌面 WGL/OpenGL BLOCKED_ENVIRONMENT、Unicode self-check PASS，不等于玩家验收。[归档](https://github.com/valuetodays/rpg-next/pull/288#issuecomment-8144158744)。

## 10. F18.02B · 独立武学持久化候选

实现 §8.1：GameSave.Person 新增不可变且有序的 stable skill ID 列表，既有构造默认空，最大值复用 CharacterState.MAX_LEARNED_SKILLS；拒绝空白/重复/超限。GameSave.Person.of 写入独立记录（不写成长习得列表、不序列化技能定义）；GameSession.restore 对每个已获取角色含离队角色按当前 BattleContent 目录解析完整定义，在替换当前会话之前验证。SaveFile VERSION=6：没有独立学习记录时继续原 v4/v5 编码，以保留现有固定样本测试；至少一名角色有非空独立记录才写 v6；在原有 leader scopes 后写变量表（v6 允许 0 项），随后写记录角色数（1–99）、按 ID 排序的角色 UTF、技能数（1–99）、按学习顺序的技能 UTF 列表。拒绝未知记录角色、重复记录角色、重复/空白技能 ID、非法计数、截断、尾随数据，保持 SHA-256 与现有原子写入；实际内容中未知技能由 restore 拒绝，不替换现行会话。原 manual/auto 及变量槽位选择不变；未增加旧档迁移策略，不承诺旧引擎读取 v6。

新增五项 LearnedSkillSaveTest：实际磁盘往返主角和离队角色、重存字节一致、新游戏清空、隔离剧情事件再次入队保留学习状态；变量+独立 ID 的固定字节后缀、顺序及重写一致；99 上限实测磁盘往返、不可变/重复/空白/超限；有效校验和的畸形表和尾随数据拒绝；未知技能（在队及离队角色）拒绝且当前会话不变。已有 v4/v5 测试原样保留。预计 753（Core314、GDX439），实际 FULL XML 为准；当前环境无 javac/Java25 本地编译，必须过精确 PR 和独立 Main FULL，不能以候选宣称完成。仅隔离 fixture，无正式剧情、正式数值、图片、脚本及实际玩家验收；F18.03 后续接剧情学习指令/条件/工具。

### 10.1 PR #289 首轮实测失败及修正候选

精确 head `d9b093a691cfaac0db293b38e91e647fb6df80e7` 的 [PR CI #802](https://github.com/valuetodays/rpg-next/actions/runs/52256259718) FULL FAILURE。实际 test-reports artifact 18033213110 含 158 XML，Core 56 份 314 项中 1 failure、GDX 102 份 439 项无失败；总 752/753，0 error/skip。LearnedSkillSaveTest.activeAndDepartedCharactersRestoreFromDiskAndNewGameClearsSkills 在第 88 行再次入队断言失败，此前磁盘恢复和新游戏清空断言已通过，其他四项新增测试均通过。实际 RuntimeCoordinator.restore 将 suppressArrows=true；advanceFrame 要求先观测 held/pressed 都为空的真实 all-up sample，随后才接收新的方向键。测试恢复后直接按 RIGHT，未释放输入，故未转向面前的 NPC。修正仅在该测试补 Input.NONE 与抑制解除/方向断言，再执行原入队及存档断言；未改引擎、未删测试或放宽验收，须重新精确 FULL PR 与独立 Main FULL。未合并失败提交。

## 11. F18.02B · 工程验收完成

[PR #289](https://github.com/valuetodays/rpg-next/pull/289) 已合并，实际 main `9bfe9cc766b2112cd2d63447a933388a7b53bec1`。精确 [PR #803](https://github.com/valuetodays/rpg-next/actions/runs/52257180529) （head a52db67eb5cd0f2967e5711756cfc2bce9bea4aa，preview 97f671d5f18bfb0fc1cf4f78a68f5b90cca0def1）和独立 [Main #804](https://github.com/valuetodays/rpg-next/actions/runs/52259302436) FULL SUCCESS，required build 完成。实际 artifacts：PR XML 18034436901、plan 18032708989、audit 18034737515、desktop 18032714545；Main XML 18035766117、plan 18035480991、audit 18035207754、desktop 18035272025。两轮各 158 XML（Core 56份 314/314、GDX 102份 439/439），零失败、错误、跳过；原 #801 748 项全部保留，新增五项，PR/main 753 用例标识与 F15 205 条输出一致，scope audit errors=[]。§10.1 首轮失败记录保留；修正仅补测试输入释放后真实再入队，全部原断言通过。桌面 WGL/OpenGL BLOCKED_ENVIRONMENT、Unicode self-check PASS，不等于实际玩家验收。[归档](https://github.com/valuetodays/rpg-next/pull/289#issuecomment-8144754965)。

## 12. F18.03A · LEARN_SKILL 剧情动作候选

复用 ResourceChange 终止会话事务，外置 action.N.type=LEARN_SKILL、target=当前在队永久角色 ID（不支持 PARTY/player/NPC）、skill=全局武学 ID（允许未分配成长或敌人的目录定义），可选 expected/updates 同既有 guarded transition。限 PLAYER/ALL、ONCE、最后动作；保留既有前置 SAY/WAIT/CONFIRM/PLAY_SOUND 限制，不允许 CHOICE 子动作、并行、串联资源动作。加载验证角色/技能存在；执行前检查守卫、在队、已通过成长或独立习得，调用现有 CharacterState.learnSkill 生成不可变状态，成功才进行同步 flag/ONCE 提交，失败无状态变化且不消耗 ONCE。学习不自动加经验、恢复生命、扣钱、扣物或改变装备/数值。F19 再设计秘籍/费用组合原子事务。本轮不新增存档布局，复用已验收 F18.02B。EventScheduler 记录明确 actionType、StoryAudit 将其识别为一次性奖励；同步正式指令手册动作关键字数 43。F18.03B 后接有效武学持有条件和更全面工具/回归。

新增三项隔离 StoryLearnSkillTest：取消确认无变化、成功只提交一次；重复成长技能、未入队角色和守卫不满足拒绝并保留状态；非法目标/技能、重复/锁定/非终止位置加载拒绝。预计 756（Core317、GDX439），精确 PR 与独立 Main FULL 实际 XML 为准；当前执行环境无 javac/Java25 本地编译，不将候选视作完成。正式 v22、剧情、图片、数值、人工集中试玩及既定延期项均保持。


### 12.1 首轮 CI 失败及修正

精确 head `0784ac8810edf6ba7cccde01e4bb9adc72f44dc8` 的 [PR CI #805](https://github.com/valuetodays/rpg-next/actions/runs/52260048650) FULL FAILURE。实际 windows-full 日志 StoryLearnSkillTest.java:121 多余右括号导致 :engine-core:compileTestJava 失败，无测试 XML，不能报告通过数量。修正 commit `31410ffa7c1fbc49a7ccf56068010fbdf25b03af` 仅删除多余括号，不更改生产代码、数量、原测试断言或 CI 门禁。[过程记录](https://github.com/valuetodays/rpg-next/pull/290#issuecomment-8145020881)。

## 13. F18.03A · 工程验收完成

[PR #290](https://github.com/valuetodays/rpg-next/pull/290) 已合并，实际 main `abf02c8474e340debc8333f8129cb1e5256fef67`。精确 [PR #806](https://github.com/valuetodays/rpg-next/actions/runs/52261001249)（head 31410ffa7c1fbc49a7ccf56068010fbdf25b03af，preview e628f32c46cd171a75ee6c8c9ea32bc9c55acea3）及独立 [Main #807](https://github.com/valuetodays/rpg-next/actions/runs/52261805312) FULL SUCCESS，required build 完成。实际 artifacts PR XML 18036031498 / plan 18035228733 / audit 18035977606 / desktop 18034349662；Main XML 18035712890 / plan 18034883452 / audit 18035927354 / desktop 18035963290。各 159 XML（Core 57份 317/317、GDX 102份 439/439），零失败、错误、跳过；原 #804 753项全保留，新增三项全部通过，PR/main 756用例标识及 F15 205 条输出一致，scope audit errors=[]。桌面 WGL/OpenGL BLOCKED_ENVIRONMENT，Unicode self-check PASS，不等同玩家验收。[实际记录](https://github.com/valuetodays/rpg-next/pull/290#issuecomment-8145172308)。

## 14. F18.03B · 有效武学条件及工具候选

在 §2.4 基础上复用 F14 StoryStateCondition 的在队事实域、三值逻辑，增加 `CHARACTER_HAS_SKILL:char_a:trial_study`；直接 conditions、when、选项 when 使用同一解析/引用校验。读取当前在队角色成长与独立习得合并后的稳定技能 ID；在队但无技能为 FALSE，缺角色、未提供技能事实或缺整个事实域为 UNKNOWN，NOT 保持 UNKNOWN。离队仍保留独立学习记录但条件为 UNKNOWN，重入后恢复事实。避免改变旧角色等级/生命/状态的事实范围、存档、正式内容及数值；不增加 ifskill 别名。加载检查已知永久角色和全局技能 ID（包括非成长目录定义），拒绝任意无效引用，包括不可达 when 分支及条件化选项。StoryReplay 复用 state 断言及全技能引用检查；StoryDiagnosis 展示排序技能集合或 UNKNOWN；StoryIndex 识别条件角色、授予目标、精确角色+技能的可能来源关系（包括选项，不当必要前置条件、不用于必经循环审计）；StoryBrowser 使用现有条件字符串和可能来源显示；StoryAudit 对明确在队条件与 PARTY_LACKS 冲突沿用静态审查。升级和离队不需额外持久字段。F18.04 再验证真实条件选择、工具输出及完整战斗/存档链路。

新增三个测试：有效技能事实、缺失和 NOT UNKNOWN、非法引用/语法；隔离加载 when/直接条件、真实学习前后真值变化、无效角色/技能拒绝；剧情索引精确候选来源和选项路径、在队冲突。预计 759（Core319、GDX440），实际 FULL XML 为准。无 Java25 本地完整验证声明，精确 PR/main 门禁待验。正式 v22、图片、人工集中试玩及既定延期项不变。

## 15. F18.03B · 工程验收完成

[PR #291](https://github.com/valuetodays/rpg-next/pull/291) 已合并，实际 main `1b73da42db991ef965db3ecf2c480a3f9293330e`。精确 [PR #808](https://github.com/valuetodays/rpg-next/actions/runs/52262797041)（head f9c20594a840cf2dd5bbd6c83129fd6965390577，preview 63719508fda81fe6e368a6719dbad1a196d420d5）及独立 [Main #809](https://github.com/valuetodays/rpg-next/actions/runs/52263468714) FULL SUCCESS，required build 完成。实际 artifacts PR XML 18035964156 / plan 18037310664 / audit 18037565207 / desktop 18037550642；Main XML 18036963218 / plan 18036397058 / audit 18036942735 / desktop 18037596836。各 159 XML（Core 57份 319/319、GDX 102份 440/440），零失败、错误、跳过；原 #807 756 项全保留，新增三项通过，PR/main 759 用例标识及 F15 205 条输出一致，scope audit errors=[]。桌面 WGL/OpenGL BLOCKED_ENVIRONMENT，Unicode self-check PASS，不等同玩家验收。[归档](https://github.com/valuetodays/rpg-next/pull/291#issuecomment-8145496827)。

## 16. F18.04 · 隔离综合回归候选

只新增 GDX SkillLearningIntegrationTest 和本交接文档；在临时目录导出正式内容的副本，添加无初始成长分配的全局试验武学和隔离事件，不变更正式内容或运行时。三个真实链路：

1. 主角确认取消、成功学习、重复学习拒绝、提前请求成长武学；通过实际战斗选择独立技能及消耗 MP，随后成长合并、当前版本磁盘存读档、新游戏清理，验证技能来源及顺序。
2. 实际队员加入、独立学习、离开/重入，离队事实 UNKNOWN 与选择路径、在队事实恢复、同版磁盘存读档、新游戏清理。
3. 实际条件化对白与 StoryReplay 的学习前后、不可选、取消等路径；StoryDiagnosis / StoryIndex / StoryBrowser 检查技能事实、可能来源、索引和 HTML 输出，工具只读。

预计 160 XML / 762 项（Core319、GDX443），保留 759 项，F15 输出不变；以实际精确 PR 和独立 main XML、scope audit、required build 为准。当前无 Java25 本地完整编译，不宣称候选已经通过。桌面环境结论、人工集中验收与工程验收继续分开。正式 v22、综合版 01、数值、图片、人工试玩及所有延期项均保持；F18 完成后再评估 F19。

## 17. F18.04 / F18 · 整体工程验收完成

[PR #292](https://github.com/valuetodays/rpg-next/pull/292) 已合并，实际 main `97924c42213be3042273e5a557ec7f5d84c001f6`。精确 [PR #810](https://github.com/valuetodays/rpg-next/actions/runs/52264853375)（head 13310b0853c821ccf7af9f194c31797c5f0a7053，preview eefed8a14ab40c51befcd881bee0716e631ea7b6）及独立 [Main #811](https://github.com/valuetodays/rpg-next/actions/runs/52265937901) FULL SUCCESS；required build、plan、windows、audit 全部成功。实际 artifacts PR XML 18037868242 / plan 18037867508 / audit 18037049516 / desktop 18037163320；Main XML 18039025311 / plan 18036889185 / audit 18038322162 / desktop 18036469140。各 160 XML（Core 57份 319/319、GDX 103份 443/443），零失败、错误、跳过；原 #809 759 项全部保留，新增三个真实隔离 SkillLearningIntegrationTest 全部通过；PR/main 762 用例标识及 F15 205 条输出一致，scope audit errors=[]。桌面 WGL/OpenGL BLOCKED_ENVIRONMENT，Unicode self-check PASS，正式 v22 保持。F18.01–04 工程完成，不等同人工试玩；未关闭反馈 Issue。[实际证据](https://github.com/valuetodays/rpg-next/pull/292#issuecomment-8145890525)。

## 18. F19 · 详细设计（首期组合事务）

### 18.1 现状与边界

复核 F18 实际 main 的 GameSession.resourceGuard/changeMoney/changeItem/learnSkill/collect、Inventory、ContentPack.validateResourceReferences、EventDefinition.ResourceChange、EventScheduler.completeSessionAction、GameProgress.commitFlags、RuntimeCoordinator.completeSessionAction。已有 LOOT 支持多物品和银两一次性奖励，但不扣费用、不学武功；单项 ResourceChange 共用守卫/终止动作和 ONCE 边界，不能串联不可逆动作。Inventory 不可变，最多 99 种、每种 99；GameSession.owned 含所有已记录角色装备（包括离队），扣除仅背包。PartyRoster.prepareFlags 预检预期队伍、存活成员和地图领队/场景冲突；GameProgress 在 flags 发布前再次调用。F18 学习不改 HP、装备或身份，因此预检旗标后的队伍约束与技能投影一致。复用这些边界，不改旧指令、交易/当铺产品行为或存档结构。

### 18.2 最小配置契约

新增单一终止资源动作 RESOURCE_TRANSACTION（建议名）；仅 PLAYER/ALL/ONCE，与 LEARN_SKILL 同前置 SAY/WAIT/CONFIRM/PLAY_SOUND 约束，不能进入 CHOICE 子动作、PARALLEL、嵌套或连串资源动作，不允许与战斗、换图或其他有副作用动作组合。无需新脚本语言。拟沿用 properties 外置语法（首期上限 16 个操作，至少两个真实资源操作，或一个加非空旗标转移；既有 expected/updates 只在外层）：

```properties
action.3.type=RESOURCE_TRANSACTION
action.3.operation.1.type=SPEND_MONEY
action.3.operation.1.amount=20
action.3.operation.2.type=TAKE_ITEM
action.3.operation.2.item=trial_manual
action.3.operation.2.quantity=1
action.3.operation.3.type=LEARN_SKILL
action.3.operation.3.target=char_a
action.3.operation.3.skill=trial_study
action.3.expected=trial_learned:false
action.3.updates=trial_learned:true
```

首期操作白名单 SPEND_MONEY、GAIN_MONEY、TAKE_ITEM、GAIN_ITEM、LEARN_SKILL；类型可复用已有 record 的参数校验，不允许子级 expected/updates。连续编号，拒绝空、缺号、未知键/类型、非法金额/数量/ID、重复银两操作、同一物品 ID 多次操作（含相反方向）、重复角色+武学对。多角色/多武学可用明确永久 ID；不接受 PARTY、NPC 等动态目标。同种资源无净额抵销、无借用本次奖励支付，费用按进入事务时的真实持有验证。钱最多一项，若业务未来确实需要双向银两另行讨论。以普通物品（不含剧情代管）为范围；不自动卸装。当前设计不扩展经验、属性、变量或队伍直接增删操作，完成标记通过既有 guarded flags，可自然触发已有任务推进/队伍规则。

### 18.3 状态与提交

- F19.01 独立纯准备器：使用不可变输入银两、背包、角色表/在队 ID 和稳定目录；返回新的银两/背包、已变更角色和结构化结果；任何异常/失败均不修改输入及反馈。先费用检查与扣物/扣银，再奖励以最终背包容量检查，允许扣至零腾出背包种类后领取其他物品，不能先领取抵消费用；银两加法防 long 溢出；总拥有量含离队角色装备。所有学习使用 CharacterState.learnSkill，拒绝未入队、已有效习得、未知及上限，已习得并非成功的空操作。内部可保持原操作顺序作为反馈顺序，资源语义不依赖配置排列；所有操作对最终投影生效，且逐项成功不是提交。
- F19.02 接入类型、严格 properties loader、ContentPack 引用校验（每个子操作）、EventScheduler actionType 及 GameSession 执行：现有 ResourceChange 守卫先检查，再只读准备所有资源，全部成功后同同步帧发布（银两/背包/独立技能、guarded flags、ONCE）；预检旗标会员变化与场景身份，禁止在预检和提交间调用异步/可重入代码。沿现有同步 ResourceChange 提交路径并验证无可见部分状态；如提交路径存在新的可失败步骤，应先修正边界，不以 catch 后继续掩盖部分提交。失败返回明确原因（银两/物品不足、容量、重复/角色不可用等），无奖励提示、ONCE 完成或旗标变更；取消 CONFIRM 不到达事务。成功后才发布现有资源反馈以及学习提示，仍不另造 UI。无新持久状态或跨版迁移。
- F19.03 正式手册、StoryIndex/StoryAudit/StoryBrowser/诊断及 StoryReplay：递归检查有限操作列表的引用、资源读取/写入和可能武学来源，识别一次性奖励与旗标生产、展示配置和失败 trace；沿用既有资源/技能事实断言，工具只读，不把可能来源当必经依赖，避免重复计数。
- F19.04 隔离真实全链回归：收费学习（含秘籍）、多物品/银两任务奖励、费用不足、容量不足（总 99 含穿戴、99 种、先扣至零释放格）、银两溢出、多个技能后项失败、错误引用及非法组合、旗标/队伍预检失败、取消和重试、成功只提交一次、条件/选项变化、正常战斗及同版本实际磁盘存读/新游戏。确认原正式内容、旧动作语义、F15 输出及现有全部测试不变。

每批候选保留既有测试、精确 PR FULL 与独立 Main FULL、实际 XML/plan/audit/required build 查验。详细设计先单独 DOCS 门禁；没有玩家实机验收结论。F20 仍在 F19 后。正式 v22、图片/美术、正式剧情与数值、交易/当铺、第二章、RC2 和既定延期项保持。

## 19. F19.00 · 详细设计验收完成

[PR #293](https://github.com/valuetodays/rpg-next/pull/293) 已合并，实际 main `4b3ea6c1d49f1317488a2049aa256e9ca4ca46be`。精确 [PR #812](https://github.com/valuetodays/rpg-next/actions/runs/52267193177)（head 4a8cc9d3866f183db0eb4f4e38a34cca34d376c0，preview e663bee370e9ad13b7e4b59a73576908da9bc5c7）与独立 [Main #813](https://github.com/valuetodays/rpg-next/actions/runs/52267412916) DOCS SUCCESS，实际 plan/audit PR 18039475013/18038692320；Main 18038186837/18038826161；required build、docs 检查及 scope audit errors=[]。按既有策略 Windows 跳过，无新 XML；最近 FULL #811 762/762 为实际工程基线。[实际记录](https://github.com/valuetodays/rpg-next/pull/293#issuecomment-8145960281)。

## 20. F19.01 · 纯准备器候选

新增 ResourceTransactionSpec（独立不可变配置值，不是可执行 Action），复用 MoneyChange、ItemChange、LearnSkill 参数契约，限制 16 操作、至少二项或一项加 guarded flags、同种钱/物及精确角色+技能去重、任何子级 transition 或非白名单均拒绝。ResourceTransactionPreparation 接受不可变 State、InventoryContent/BattleContent，先引用检查再费用、奖励和技能投影；只返回 Prepared（银两、背包、变更角色）或 Rejected（Reason 和失败操作，不包含临时结果），不接触实际会话、旗标、ONCE、反馈、存档或外置解析。旗标预检与同步真实提交留给 F19.02。成功后才由调用者发布，不用补偿回滚；原操作顺序保留供反馈及同角色学习顺序使用。物品容量仍含所有已记录角色装备，离队可占用但不能自动卸装备支付。实际 InventoryContent 本身最多 99 种定义，故合法目录没有可取得的第 100 种新 ID；覆盖新增第 99 种、消费腾位、单品 99 含装备限制，不为测试放宽目录约束。

新增 ResourceTransactionPreparationTest 十项：多费用/奖励/多角色武学成功、不可变性与输入保留；费用不足；银两溢出/背包容量；离队装备与只扣背包；后续学习失败、成长/独立重复与未在队；非法/剧情物品、角色和技能引用；99 独立学习上限后项失败；合法 99 种/99件边界及 long 最大值；操作列表、重复净额、嵌套守卫、类型及数量上限；状态快照合法性及防御复制。预计 161 XML / 772（Core329、GDX443），保留 762 项，F15 205 条输出不变，实际精确 PR 与独立 Main FULL 为准。当前无 Java25 本地完整编译，候选尚非验收完成；无正式内容、数值、图片、交易/当铺或 CI 变更。不要求人工试玩。

## 21. F19.01 · 工程验收完成

F19.01 已通过 [PR #294](https://github.com/valuetodays/rpg-next/pull/294)（PR CI #814 / Main CI #815 FULL SUCCESS），实际 161 XML、772/772（Core329、GDX443），零失败、错误、跳过；F15 205 条输出一致，scope audit errors=[]。[实际验收](https://github.com/valuetodays/rpg-next/pull/294#issuecomment-8146336480)。F21 计划 PR #295 已通过 PR #816 / Main #817 DOCS SUCCESS，当前候选基线 `787ebd71f51a87070d9598239e9ef4535b5bf2c2`。[实际记录](https://github.com/valuetodays/rpg-next/pull/295#issuecomment-8146361180)。 PR XML 18037274038 / plan 18039040832 / audit 18039391119 / desktop 18038567155；Main XML 18038732565 / plan 18039621086 / audit 18038618274 / desktop 18039861533。自动化工程验收并非玩家实际验收。

## 22. F19.02 · 外置指令与真实执行候选

F19.02 候选接入 RESOURCE_TRANSACTION、严格连续子操作解析、引用校验、真实 GameSession 同步提交、失败提示与原有 trace；六项隔离测试覆盖确认取消、成功只一次、费用不足、后续武学/守卫拒绝、溢出/容量、无效配置与终止边界。预计 162 XML / 778（Core335、GDX443），待精确 PR 与独立 Main FULL。工具扩展在 F19.03，综合回归在 F19.04；正式内容 v22、数值、图片、人工集中试玩及既定延期项不变。

沿 §18 契约复用 ResourceChange 与终止动作守卫；只解析白名单 operand，拒绝多余字段、间断编号或超过上限。ContentPack 遍历每个操作校验目录引用。GameSession 先执行已存在的旗标与队伍预检，再以不可变输入准备资源、学习投影与反馈数据，最后同步发布资源并沿已有路径提交守卫及 ONCE。所有准备失败均不发布资源或完成标记，无补偿回滚；技能学习不会改变成员、装备或生存状态。正式指令手册补充语法，完整工具语义留 F19.03。当前未在本地运行 Java25 完整编译，不把候选或预计测试数量当作实测。

### 22.1 首轮编译修正

精确 [PR CI #818](https://github.com/valuetodays/rpg-next/actions/runs/52273065222) 失败于 `:engine-core:compileJava`：事务物品子操作构造调用漏传 item ID，未进入测试。本次补齐 `take(child + "item")`，沿用原 ItemChange 四参数契约，同时消耗该必填配置键；不放宽测试、守卫或 CI。重新等待精确 FULL 门禁。

## 23. F19.02 · 工程验收完成

F19.02 已完成工程验收：[PR #296](https://github.com/valuetodays/rpg-next/pull/296)，精确 [PR CI #819](https://github.com/valuetodays/rpg-next/actions/runs/52274203947) 与独立 [Main CI #820](https://github.com/valuetodays/rpg-next/actions/runs/52277015310) FULL SUCCESS，实际 main `ee093bde4928508eb2871d58e2a543161be98347`。两轮 162 XML、778/778（Core335、GDX443），零失败、错误、跳过；原 772 项全部保留，F15 205 条输出相同，scope audit errors=[]。[验收记录](https://github.com/valuetodays/rpg-next/pull/296#issuecomment-8147622514)。 PR head `39f570930e05aafaf2d83b5115ca820fa4a64554` / preview `357f54adc690ec6684d408b73c25168b7ff757d5`。PR XML 18041247103 / plan 18041730911 / audit 18039774244 / desktop 18041577583；Main XML 18042671824 / plan 18041982339 / audit 18042857511 / desktop 18042602837。桌面 WGL/OpenGL BLOCKED_ENVIRONMENT，Unicode self-check PASS。不等同人工验收。

## 24. F19.03 · 剧情工具候选

F19.03 候选：开发工具识别组合事务的子操作路径（非独立执行步）、旗标生产与习武／银两／物品可能来源；内容审查识别事务奖励、缺少物品费用来源，可能资源依赖不计入循环；剧情浏览器展示子操作、守卫和更新；即时诊断仅展示当前事实和当前 map load 最新终止 trace；StoryReplay 增加 transaction event SUCCESS|FAILED 断言，复用现有资源与技能断言。新增两项隔离回归，预计 162 XML / 780（Core335、GDX445），待精确 PR 与独立 Main FULL；F19.04 仍执行综合回归。正式 v22、战斗数值、图片、人工试玩、既定延期项不变。

事务作为单一 Step，显式资源视图 path.operation.N，不插入时间线，不重复统计事件、动作或旗标。现有独立资源动作和 LOOT 仍为可能来源；新增资源可能来源边仅涉及事务生产者或事务费用消费者，不将这些边当作必经依赖；初始物品、商店、掉落仍由原审查处理。技能按精确角色 ID + 技能 ID 匹配。诊断 SNAPSHOT_ONLY 只列当前银两、背包、含装备拥有量、在队及学习真值、守卫事实，不重写准备器、不预测提交结果；trace 只读当前 map load 有界历史、仅终止 SUCCESS/FAILED。自动重放 transaction 指定当前地图有效事件及预期终止结果；缺 trace 不当作失败。候选只改 GDX 测试/开发工具及文档、无正式运行时改动。未在本地进行 Java25 全量运行，预计计数不作为验收。

### 24.1 首轮 trace 过滤修正

精确 [PR CI #821](https://github.com/valuetodays/rpg-next/actions/runs/52278914712) 在 GDX 445 项中有一项失败（XML artifact 18041369720，SkillLearningIntegrationTest.transactionAuthorToolsAndReplayUseActualAtomicOutcomes：期望 FAILED、实际 null）。既有 EventScheduler.fail 先记录动作 FAILED，再以相同 actionIndex 记录事件终止（outcome=null）；原过滤 `outcome != RUNNING` 错误接受 null。修正为明确 SUCCESS 或 FAILED，跳过生命周期与运行中记录；不改 scheduler、资源执行或任何既有断言，并补确认取消前后无事务 trace 的断言。原失败证据保留，重新等待 FULL。

## 25. F19.03 · 工程验收完成

F19.03 已完成工程验收：[PR #297](https://github.com/valuetodays/rpg-next/pull/297)，精确 [PR CI #822](https://github.com/valuetodays/rpg-next/actions/runs/52279481720) 与独立 [Main CI #823](https://github.com/valuetodays/rpg-next/actions/runs/52283160103) FULL SUCCESS，实际 main `b7d6b1b4c87c4b5c8ff326f8094e6540c839857f`。两轮各 162 XML、780/780（Core335、GDX445），零失败、错误、跳过；原 778 项全部保留，F15 205 条输出一致，scope audit errors=[]。[实际验收](https://github.com/valuetodays/rpg-next/pull/297#issuecomment-8148522583)。 PR head `1ab1d8decd25b217d43864e930b33c230f5bca30` / preview `6eb2b9892ad512f24a74b5b361ec90d279872505`；PR XML 18043506745 / plan 18044555365 / audit 18043691902 / desktop 18041809881；Main XML 18044148956 / plan 18046045160 / audit 18044533343 / desktop 18043594712。首次 #821 失败证据保留（§24.1）；桌面 WGL/OpenGL BLOCKED_ENVIRONMENT，Unicode self-check PASS；工程验收不等同玩家实际验收。

## 26. F19.04 · 隔离综合回归候选

F19.04 候选仅新增/扩展隔离自动化测试，三项 Core 回归（第四队员超限守卫、多个技能后项失败、含装备拥有量 99 的奖励拒绝），两项 GDX 回归（外置普通秘籍/武学/任务的多资源奖励、费用不足后真实重试、确认取消、只执行一次、条件选项、真实战斗、同版本磁盘存读档、新游戏清理；StoryReplay 验证选项及成功/失败结果）。预计 163 XML / 785（Core338、GDX447），待两轮 FULL。F19.01–03 既有所有回归保留，正式 v22、数值、图片、剧情、存档格式、人工集中试玩与既定延期项不变。F20 在 F19 完整工程验收后，F21 在 F20 后。

F19.01 已覆盖纯准备阶段的费用优先、引用、上限和扣除后最终容量；F19.02 已覆盖真实终止动作加载、银两溢出、取消及一次性、背包和技能/旗标原子性；F19.03 已覆盖作者工具与真实 trace。本批填补真实 GameSession 队伍预检、多个学习按原序准备但失败不发布、装备计入总量的边界，及外置秘籍普通 GOODS（quest=false）、新武学、隔离任务和正常战斗的全链。真实剧情通过交互发放任务银两与两类物品、收费学习、再访与同版存读档，不直接注入成功状态；Core 的极限边界用当前版本合法 GameSave 构造可重复场景。仅测试和文档调整，无正式引擎行为修改。未在本地运行 Java25 全量 CI，候选预计数量不是实测。

## 27. F19.04 · 工程验收完成

F19.01–04 已完成工程验收。[PR #298](https://github.com/valuetodays/rpg-next/pull/298) 已合并；精确 [PR CI #824](https://github.com/valuetodays/rpg-next/actions/runs/52284263117) 与独立 [Main CI #825](https://github.com/valuetodays/rpg-next/actions/runs/52285303401) FULL SUCCESS，实际 main `cefa8d051f5f8defa540c22e980f96a4260b6486`。两轮实际 163 XML、785/785（Core 59 XML / 338，GDX 104 XML / 447），零失败、错误、跳过；原 780 项全部保留，PR/Main 全部 785 test IDs 及 F15 205 条输出一致，scope audit errors=[]。[PR 实证](https://github.com/valuetodays/rpg-next/pull/298#issuecomment-8148715352) / [Main 实证](https://github.com/valuetodays/rpg-next/pull/298#issuecomment-8148886727)。实际桌面 BLOCKED_ENVIRONMENT（WGL/OpenGL），Unicode self-check PASS；不等同玩家验收。 PR head `ae1340d17deca6b30f6ca03823a64c2603a78bc3` / preview `02e2aa2d0dc0e8bd293a76d00db38947a60ad560`；PR XML 18044448590 / plan 18046035546 / audit 18045292539 / desktop 18043929167；Main XML 18046656292 / plan 18045319055 / audit 18044239848 / desktop 18046895614。F19 完整工程门禁通过；保持正式 v22、不修改正式数值和剧情，不关闭未实际验收 Issue。

## 28. F20.00 · 动态障碍详细设计候选

[独立详细设计](f20-dynamic-obstacles.md) 以 F19.04 实测为基线；明确静态几何不变、地图组专用旗标投影、顶层终止 SET_OBSTACLE、整组占用及预留关闭预检、关键落点保护、统一有效路线、同版本存读档及作者工具/回放。F20.00 仅 DOCS，待精确 PR 与独立 Main DOCS；F20.01–04 逐批 FULL，F20.04 独立 Main 实测后才开始 F21 实验。无图片、正式内容、数值或代码变更。

## 29. F20.00 · 详细设计工程验收 / F20.01 候选

F20.00 [PR #299](https://github.com/valuetodays/rpg-next/pull/299) 已合并，精确 [PR CI #826](https://github.com/valuetodays/rpg-next/actions/runs/52286812136) 与独立 [Main CI #827](https://github.com/valuetodays/rpg-next/actions/runs/52286997137) DOCS SUCCESS，实际 main `9eb51c71fa31e3cb7e0ce1cf22cc36433d15fffd`，plan/audit 无错误、仅四 Markdown、Windows 按 DOCS 跳过。[实际验收](https://github.com/valuetodays/rpg-next/pull/299#issuecomment-8148998727)。最近 FULL Main #825 仍为 163 XML / 785/785（Core338、GDX447）。 F20.01 候选：不可变 DynamicObstacles 地图目录和旗标投影，GridMovement 有效地形、动态阻挡结果与初始/新增演员校验、纯 prepareObstacleChange 整组占用/预留预检，返回 PREPARED/UNCHANGED/OCCUPIED/RESERVED；PREPARED 才授权同线程立即提交旗标，不保存另一份状态。旧构造和静态碰撞不变，本批无外置配置或实际会话接入。新增 7 项 Core 测试，本地 Java25 定向编译及 JUnit 11/11（含原 GridMovementTest 4 项），非全量；预计 164 XML / 792（Core345、GDX447），待精确 PR / 独立 Main FULL 实测及 F15 输出比较。F20.02 接入内容与完整安全路线，F21 等 F20.04 验收；正式 v22、战斗数值、图片、剧情、人工集中试玩及既定延期项不变。 [详细设计及实现说明](f20-dynamic-obstacles.md) §9–10。

## 30. F20.01 · 工程验收完成 / F20.02A 候选

F20.01 [PR #300](https://github.com/valuetodays/rpg-next/pull/300) 已合并，精确 [PR CI #828](https://github.com/valuetodays/rpg-next/actions/runs/52288349854) 与独立 [Main CI #829](https://github.com/valuetodays/rpg-next/actions/runs/52289557650) FULL SUCCESS，实际 main `4f3229e5de9299c236ec654668e9e213880168b9`。两轮实际 164 XML / 792/792（Core 60 XML/345、GDX 104 XML/447），零失败、错误、跳过；保留 785 个旧 test IDs、新增 7，PR/Main IDs 与 205 条 F15 输出完全一致，scope audit errors=[]。[PR 实证](https://github.com/valuetodays/rpg-next/pull/300#issuecomment-8149371874) / [Main 实证](https://github.com/valuetodays/rpg-next/pull/300#issuecomment-8152438219)。桌面 WGL/OpenGL BLOCKED_ENVIRONMENT，Unicode self-check PASS，非玩家验收。 F20.02A 候选：EventMap 不可变障碍组元数据与既有构造、EventCatalog 全局专用旗标（禁止普通/嵌套/资源事务写入、整数变量和 NPC presence 冲突）、默认/NPC/显式临时出生格、地图跨图落点、定向门入口及世界 NPC 跨图双端保护。普通交互区域、普通条件与巡逻 waypoint 仍允许。为避免未接通的动态状态被忽略，本批 RuntimeCoordinator 对非空障碍目录 fail closed；不解析外置障碍和 SET_OBSTACLE。8 项 Core 隔离回归，预计 165 XML / 800（Core353、GDX447），未本地编译运行（当前环境无 JDK 编译器），以两轮 FULL 实际 XML 为准。F20.02B 接通有效碰撞/全部运行时路线、存档和专用旗标事务后方可开放外置配置；F20.03 工具、F20.04 综合后才启动 F21 实验。正式 v22、战斗数值、图片、剧情、人工集中试玩及既定延期项不变。 [详细设计](f20-dynamic-obstacles.md) §11–12。

## 31. F20.02A · 工程验收 / F20.02B1 候选

F20.02A [PR #301](https://github.com/valuetodays/rpg-next/pull/301) 已合并，精确 [PR CI #830](https://github.com/valuetodays/rpg-next/actions/runs/52309546600) 与独立 [Main CI #831](https://github.com/valuetodays/rpg-next/actions/runs/52319667596) FULL SUCCESS，实际 main `fa28c86a0568c97b945b0410d7bab9283d0bb8fc`。两轮实际 165 XML / 800/800（Core 61 XML/353、GDX 104 XML/447），零失败、错误、跳过；全部 test IDs 及 F15 205 条输出一致，scope audit errors=[]。[独立实证](https://github.com/valuetodays/rpg-next/pull/301#issuecomment-8154645939)。桌面 WGL/OpenGL BLOCKED_ENVIRONMENT，Unicode self-check PASS，非玩家验收。 F20.02B1 候选：内部构造的障碍地图接通 GameProgress 有效碰撞、脚本 WalkTo、队员入场、NPC 日程、交互站位、跨图与同版本 runtime snapshot（含 off-map NPC、静态重定位入档校验）。不开放外置解析或专用旗标动作，普通旗标写入限制保持。原 A 临时 fail-closed 测试 ID 保留，契约改为运行时实际阻挡及非法落点拒绝；增加五项 Core 隔离回归，预计 165 XML / 805（Core358、GDX447），未本地运行，待精确 PR 与独立 Main FULL 实测。F20.02B2 补齐 SET_OBSTACLE、角色/旗标冲突校验、外置配置及原子关闭后方可开放作者功能；F20.03 工具、F20.04 综合回归后才启动 F21 实验。正式 v22、数值、图片、剧情、人工集中试玩和既定延期项不变。 [详细设计](f20-dynamic-obstacles.md) §13–14。

## 32. F20.02B1 · 工程验收 / F20.02B2a 候选

F20.02B1 [PR #302](https://github.com/valuetodays/rpg-next/pull/302) 已合并，精确 [PR CI #832](https://github.com/valuetodays/rpg-next/actions/runs/52323572433) 与独立 [Main CI #833](https://github.com/valuetodays/rpg-next/actions/runs/52327002319) FULL SUCCESS；实际 main `f857f9a8fd97e663fc0b2f24912c24a0d97b7d29`，两轮实际 165 XML / 805/805（Core 61 XML/358、GDX 104 XML/447），零失败、错误、跳过；保留旧 800 个 test IDs，新五项，PR/Main 805 IDs 与 F15 205 条输出完全一致，scope audit errors=[]。[PR 实证](https://github.com/valuetodays/rpg-next/pull/302#issuecomment-8155318247) / [Main 实证](https://github.com/valuetodays/rpg-next/pull/302#issuecomment-8155494234)。桌面 WGL/OpenGL BLOCKED_ENVIRONMENT，Unicode self-check PASS，非玩家验收。 F20.02B2a 候选：内部 Java SetObstacle 专用终止动作、当前地图/PLAYER/ALL 独占校验、实际占用与预留保护、off-grid NPC ledger 检查、显式开关及幂等、失败和取消不消耗 ONCE、终止动作 trace、旗标角色隔离（任务/物品/迁移、会话成员与结局）。仍不开放外置配置，普通旗标写入门禁不变。新增七项 Core 隔离回归，预计 165 XML / 812（Core365、GDX447），未本地运行；待精确 PR 和独立 Main FULL 实测。F20.02B2b 扩展严格外置解析、完整内容引用和跨图路线保护；F20.03 工具、F20.04 综合后才启动 F21 实验。正式 v22、数值、图片、剧情、人工集中试玩及既定延期项不变。 [详细设计](f20-dynamic-obstacles.md) §15–16。

## 33. F20.02B2a 工程验收 / F20.02B2b 候选

F20.02B2a [PR #303](https://github.com/valuetodays/rpg-next/pull/303) 已合并。[PR CI #835](https://github.com/valuetodays/rpg-next/actions/runs/52329353368) 与独立 [Main CI #836](https://github.com/valuetodays/rpg-next/actions/runs/52336114832) 均 FULL SUCCESS，main `d1a927634f81e6d638df4177b4002373cfb87eaf`。两轮各 165 XML、812/812（Core 61 XML / 365，GDX 104 XML / 447），零失败、错误及跳过。对照 #833 保留全部 805 个测试标识，新增 7 个 Core，两轮标识相同，三轮 F15 205 条输出按行排序完全一致。plan、Windows 五阶段、audit、build 成功，errors=[]。空格及中文路径桌面均因 WGL/OpenGL 缺失 BLOCKED_ENVIRONMENT，Unicode self-check PASS，未执行玩家验收。 [验收记录](https://github.com/valuetodays/rpg-next/pull/303#issuecomment-8169679709)。

F20.02B2b 候选：基础内容和章节地图共用障碍组解析及 SET_OBSTACLE，保留声明顺序与严格布尔值，目录提供只读旗标引用，复用既有全局写入隔离及保护格校验，补充独立章节入口保护。新增 5 项 Core 隔离测试，预计 166 XML / 817（370 + 447），待精确 PR 与独立 Main FULL、标识和 F15 比对。正式 v22、综合试玩版、图片、数值及延期项不变。下一阶段 F20.03 工具与手册，F20.04 综合回归后才启动 F21。

## 34. F20.02B2b 工程验收 / F20.03 候选

F20.02B2b [PR #304](https://github.com/valuetodays/rpg-next/pull/304) 已合并，精确 [PR CI #838](https://github.com/valuetodays/rpg-next/actions/runs/52421380032) 与独立 [Main CI #839](https://github.com/valuetodays/rpg-next/actions/runs/52422109228) 均 FULL SUCCESS，main `4d709196422eb9f50be5ec1fad584daf1b02f5c5`。两轮各 166 XML、817/817（Core 370、GDX 447），零失败、错误、跳过，原 812 个测试标识全部保留，新增 5 项。PR/Main 标识一致，F15 共 205 条输出排序后与基线一致。plan、Windows 五阶段、scope audit、build 成功，errors=[]。两种路径的桌面验证均受 WGL/OpenGL 限制 BLOCKED_ENVIRONMENT，Unicode self-check PASS，未执行玩家验收。

F20.03 候选：按本地图组和 blockedWhen 解析动作可能写入值，关联依赖及浏览器，审查缺少开启动作的初始关闭组，区分静态潜在通路与实时 scan。V 面板读取状态及最近实际动作，回放新增 obstacle 和 obstacleResult 只读断言，自动寻路使用有效通行。新增 4 项 GDX 隔离测试，预计 167 XML / 821，待精确 PR 和独立 Main FULL。F20.04 综合回归验收后才可启动 F21。正式内容、数值、图片及延期项保持不变。

## 35. F20.03 工程验收 / F20.04 候选

F20.03 [PR #305](https://github.com/valuetodays/rpg-next/pull/305) 已合并，精确 [PR CI #840](https://github.com/valuetodays/rpg-next/actions/runs/52423095297) 与独立 [Main CI #841](https://github.com/valuetodays/rpg-next/actions/runs/52424011893) 均 FULL SUCCESS，main `2f27c61e998855efc519260ae481e6c7f3bf0a94`。两轮各 167 XML、821/821（Core 370、GDX 451），零失败、错误、跳过，原 817 个测试标识全部保留，新增 4 项。PR/Main 标识一致，F15 共 205 条输出排序后与基线一致。plan、Windows 五阶段、scope audit、build 成功，errors=[]。两种路径的桌面验证均受 WGL/OpenGL 限制 BLOCKED_ENVIRONMENT，Unicode self-check PASS，未执行玩家验收。

F20.04 候选：隔离章节加载真实输入、绕行、确认取消、ONCE 重试、整组 NPC 预留稳定后拒绝关闭、移出重试、站在开放格实际磁盘存读、非法关闭存档拒绝且原会话不变、换图及新局。回放分离跨图持久状态与单次加载动作历史。结合既有 Core 预留、路线、闭门邻格交互及世界 NPC 回归，新增 3 项 GDX 测试，预计 168 XML / 824，待精确 PR 和独立 Main FULL。工程验收后才启动 F21，正式内容、图片、数值、人工试玩及既定延期项不变。

## 36. F20.04 工程验收 / F21.01 候选

F20.04 [PR #306](https://github.com/valuetodays/rpg-next/pull/306) 已合并，精确 [PR CI #842](https://github.com/valuetodays/rpg-next/actions/runs/52424929699) 与独立 [Main CI #843](https://github.com/valuetodays/rpg-next/actions/runs/52425854237) 均 FULL SUCCESS，main `d58b665c5a1c3de8c8d33d40ed29ef5e9cfadde8`。两轮各 168 XML、824/824（Core 370、GDX 454），零失败、错误、跳过，原 821 个测试标识全部保留，新增 3 项。PR/Main 标识一致，F15 共 205 条输出排序后与基线一致。plan、Windows 五阶段、scope audit、build 成功，errors=[]。两种路径的桌面验证均受 WGL/OpenGL 限制 BLOCKED_ENVIRONMENT，Unicode self-check PASS，未执行玩家验收。

F19 及 F20 已通过自动化工程验收。F21.01 启动，纯测试侧 DamageResearchTest 对照正式引擎 640 组合成单次命中，记录六种模型/参数的 3840 行 CSV。新增 3 项 GDX 测试，预计 169 XML / 827，待精确 PR 和独立 Main FULL。F21.02 真实路线配对及 F21.03 报告尚未实施。正式公式、内容 v22、综合试玩版、数值、图片及延期项不变。
