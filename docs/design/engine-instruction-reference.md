# RPG Next — 引擎剧情指令参考手册

## F12.01 · 当前可配置指令索引

本节根据 ContentLoader 的外置事件解析分支整理，取代下方 D24.09 基线的数量和旧版“尚未支持”清单。5 个触发、20 个条件关键字、1 个仅用于 when 的整数比较关键字、45 个动作关键字。内部 Java 类型、别名和动作子字段不额外计数。下方按版本保留详细示例和组合限制。参数方括号表示选填，守卫为成对的 expected 和 updates。动作使用 action.N.type 和同前缀参数，编号从 1 开始。条件和触发用冒号接参数。

可用 [F12 事件索引、逻辑审查和离线浏览器](f12-story-authoring.md) 追查条件读写与真实路线覆盖。

### F13 · 剧情重放中的角色断言

以下仅用于开发工具 storyReplay 的 UTF-8 场景文件。以 v22 新游戏为例，存读档前后都可检查。

```text
vitals char_a 1 48 12
knows char_a slash true
knows char_a wind false
poisoned char_a false
saveReload
vitals char_a 1 48 12
```

- `vitals 身份 等级 当前HP 当前MP` 逐项精确比较十进制整数。
- `knows 身份 武学ID true|false` 检查成长和独立习得合并后的武学。未定义技能即使期望 false 也会报错。
- `poisoned 身份 true|false` 检查持久中毒状态。布尔值须小写。

在 EXPLORING 模式读取已取得角色的永久身份，离队但保留在名册中的角色也可检查。在队状态另用 `party char_b true`。尚未取得或不存在的身份会失败。检查战后结果时先完成 battle 和后续 drain。失败报告包括文件、行号、地图和原指令。上述操作不能修改状态，也不能写入正式事件配置。

### F13 · 重放中的战斗资源差额

`battleDelta 阶段 资源 有符号整数` 检查后一时点减前一时点的净值。以下片段接在 v22 的 kite.story 已进入夺鸢战斗处，替换原 battle 和紧接的 drain 两行。

```text
battle kite_robbery
battleDelta FIGHT mp/char_a -3
battleDelta REWARD silver 0
drain
battleDelta STORY silver 0
```

- FIGHT 从开战到末回合结束，未确认奖励。REWARD 从终局到确认完成，含经验、升级和实际入袋掉落。STORY 从确认完成到紧接的第一次 drain 结束，可能包含多步事件。各阶段只统计净变化。
- 资源为 `hp/身份`、`mp/身份`、`xp/身份`、`level/身份`、`bag/物品ID` 或 `silver`。只接受实际参战者，物品须已定义。名册中未参战的人不能用零差额代替。
- battle 后可连续检查 FIGHT、REWARD。紧接一次 drain 后三阶段均可检查。空行和整行注释不计，其他操作（含 saveReload）、第二次 drain 或新战斗使旧记录失效。胜利和成功逃跑均可核对，战败后无结算差额可读。

### F13 · 战败重试与逃跑重放

以下片段从 v22 的 kite.story 到达 M04 后开始，要求已接取纸鸢任务。

```text
retrySave
region kite_tree kite_tree
drain
defeat kite_robbery
mode TITLE
retryLoad
mode EXPLORING
flag paper_kite_taken false
region kite_tree kite_tree
drain
battle kite_robbery
drain
flag paper_kite_taken true
saveReload
```

- retrySave 在可保存状态写入当前重放的固定临时槽，重复保存取最后一次。defeat 校验遭遇 ID，持续防御，128 回合内必须实际战败。确认回标题后只允许 mode、battlePhases、battleCauses 和 retryLoad，必须恢复后才能正常结束脚本。
- retryLoad 只接受本次重放保存且未消费的槽，在标题校验文件字节，按当前存档格式恢复并比较快照。不会覆盖玩家存档。
- `escape 遭遇ID` 只用于允许逃跑的战斗。首位待命玩家角色尝试一次，其余防御。禁逃、无可用角色或未成功均报错。沿用重放固定随机选择，不代表真实成功率。成功后用 battleDelta FIGHT 检查已发生的损耗，REWARD 检查无额外结算，紧接 drain 后可查 STORY。正式 kite_robbery 禁逃。

### F22 · 分阶段支线

下面是加入 story.tasks 后的定义片段。仍需配置写入事件。旧任务继续用 steps。主线不允许 stages 或 failure。

```properties
story.task.probe.name=收集线索
story.task.probe.main=false
story.task.probe.start=
story.task.probe.failure=probe_failed
story.task.probe.stages=collect
story.task.probe.stage.collect.rule=ALL
story.task.probe.stage.collect.targets=a,b
story.task.probe.stage.collect.a.done=probe_a
story.task.probe.stage.collect.a.objective=寻找甲线索
story.task.probe.stage.collect.b.done=probe_b
story.task.probe.stage.collect.b.objective=寻找乙线索
```

ALL 全部满足，ANY 至少一项，ONE 恰好一项。关闭阶段后禁止再写。start 为空则自动开始。failure 可省略。仅显式写入失败旗标会失败。失败或互斥选择后需读旧档才能重试或改选。TASK_STAGE 从 1 开始，非进行中一律不匹配。TASK_STATE 的 FAILED 仅适用于配置了 failure 的支线。

从初态取得甲线索，使用 PLAYER、ALL 锁，末动作 COMMIT_FLAGS，之前仅可 SAY。conditions 为 `FLAG_FALSE:probe_a;FLAG_FALSE:probe_b;FLAG_FALSE:probe_failed`，expected 为 `probe_a:false;probe_b:false;probe_failed:false`，updates 为 `probe_a:true`。乙已完成时须另配对应前置状态。全部目标和失败旗标均须有合法写者。[详细约束](f22-nonlinear-tasks.md)。

奖励需独立配置。用 `TASK_STATE:probe:COMPLETE` 限制领取，使用 ONCE 资源事件和独立领取旗标，禁止资源动作写任务进度。资源不足或溢出时保留任务进度和领取资格。

重放脚本可用 `pending probe probe_a,probe_b` 核对当前阶段按声明顺序排列的未完成目标旗标，用 `pending probe -` 断言空列表。未开始、失败、已完成均为空，可配合 task 区分。任务状态依赖包含起始、目标及可选失败旗标。

剧情浏览器的任务页按阶段显示 ALL、ANY、ONE 和失败标记。V 面板的 Task 行显示状态、stage 和 pending。内容审查的 NO_PROGRESS 表示按任务自身的旗标可到达某个活跃状态，但没有可继续推进的非失败写入。应检查各收集顺序下的 conditions 和 expected。未见此提示仍需实际重放验证其他条件。

写入事件的直接 TASK_STATE 和 TASK_STAGE 按提交前的状态判断。若本任务的 expected 只可能处于第一阶段，就不能同时要求第二阶段。内容加载会拒绝这种矛盾。UNREACHABLE_TASK_WRITER 表示从任务初态无法到达某事件的前置旗标组合，请核对进入该组合所需的写入事件。此检查只使用本任务的进度旗标，无法保证其他条件都能满足。

### F14.01 · 组合事件条件

保留必填的 conditions 行，可为空。可选的 when 与原有条件同时生效。示例片段要求 char_a 在队，并且永久主角装备了剑或共享背包有剑，且尚未帮助孩子。

```properties
map.M01.event.example.conditions=PARTY_HAS:char_a
map.M01.event.example.when=(ifequip sword OR ifitem sword) AND NOT FLAG_TRUE:child_helped
```

括号明确分组，默认优先级 NOT、AND、OR。二元运算符两侧留空白，NOT 后加空白或左括号。when 内不使用分号。每条最多 4096 字符、256 节点、32 层括号与取反嵌套。加载时核对所有引用。缺失上下文得到未知，取反仍未知，只有最终为真才执行。保留无条件 NPC 兜底和 ENTER 战斗在 conditions 中的正向 REGION。详见 [F14 设计与限制](f14-story-conditions-and-variables.md)。

### F14.02 / 05 · 章节整数变量

在章节地图脚本顶层用 variables 声明逗号分隔的 ID 列表，并逐项给出初值与闭区间。旧包省略整个列表。每个变量名须匹配 `[a-z][a-z0-9_]{0,63}`，不与剧情标记重名。最多 4096 个变量。以下是可重复计数事件的片段，完整事件见 [F14 §2.2](f14-story-conditions-and-variables.md)。

```properties
variables=practice_visits
variable.practice_visits.initial=0
variable.practice_visits.min=0
variable.practice_visits.max=2
map.M01.event.practice_visit.conditions=
map.M01.event.practice_visit.when=ifvar practice_visits < 2
map.M01.event.practice_visit.action.3.type=ADD_VAR
map.M01.event.practice_visit.action.3.id=practice_visits
map.M01.event.practice_visit.action.3.value=1
```

比较符为 `==`、`!=`、`<`、`<=`、`>`、`>=`，两侧留空白。声明、阈值与操作数都是有符号 32 位十进制整数。加减的操作数不得为负。每个写事件只允许一次顶层写入，限定 PLAYER、ALL 锁、最后一步，之前只允许 SAY、WAIT、PLAY_SOUND 或 CONFIRM。越界失败和取消均不消耗完成资格，成功写入同值正常完成。换图和读档保留值，新游戏回到初值。

声明变量后首次可从同类 v4 槽加载，之后分别写 manual-v5.sav 和 auto-v5.sav。保留旧文件，v5 损坏时不自动回退。先在副本上验证新增、删除和收窄范围。无变量的包继续使用原 v4 槽。开发工具 storyReplay 只允许用 `var practice_visits 1` 断言值。传入场景文件后可再传入外置包目录，例如 `./gradlew :engine-gdx:storyReplay --args="practice.story trial-pack"`。脚本产生的存档仅保存在临时目录。

### 主角装备与背包

以下各行是独立示例，同一事件只保留一行 conditions。原样支持玩家提出的 `ifequip sword11`；sword11 须先在物品表声明为装备，正式第一章可用 sword 测试。

```properties
map.M01.event.example.conditions=ifequip sword11
map.M01.event.example.conditions=ifitem sword11
map.M01.event.example.conditions=IFEQUIP:sword;ITEM_AT_LEAST:herb:2
map.M01.event.example.conditions=IFITEM:sword;FLAG_TRUE:healer_joined
```

- 小写空格写法和大写冒号写法等价。主角由 heroGrowth 确定，换领队或由同伴穿戴均不算。ifitem 是 ITEM_AT_LEAST:item:1 的简写。只数共享背包，不累计身上穿戴的装备。任务物品按原剧情标记判断。
- 分号表示所有条件同时成立。穿戴一把剑且背包另有一把时，两种判断可同时通过。判定本身不消耗、不发奖、不记录 ONCE，资格不满足时走正常优先级和兜底对白。未提供装备上下文时不满足装备条件。
- 事件提示和调度共用 EventMatcher。合法存档保留装备槽和背包，恢复后重新计算。活动事件不允许保存，原格式不变。不可将条件写为动作，不能使用任意脚本表达式或嵌套 CHOICE。暂未增加独立习武或其他新玩法。

### 外置语法对照

| 类别 | 关键字 | 参数 | 含义 |
| --- | --- | --- | --- |
| 触发 | `ENTER` | `region` | 进入地块 |
| 触发 | `LEAVE` | `region` | 离开地块 |
| 触发 | `REGION` | `region` | 面向区域交互 |
| 触发 | `ACTOR` | `actor` | 面向在场演员交互 |
| 触发 | `CONTINUATION` | `event` | 跨图续接事件自身 ID |
| 条件 | `FLAG_TRUE` | `flag` | 标记为真 |
| 条件 | `FLAG_FALSE` | `flag` | 标记为假或未设置 |
| 条件 | `REGION` | `region` | 触发者站在区域中 |
| 条件 | `PARTY_HAS` | `character` | 队伍包含永久角色 |
| 条件 | `PARTY_LACKS` | `character` | 队伍不含永久角色 |
| 条件 | `MONEY_AT_LEAST` | `amount` | 银两达到阈值 |
| 条件 | `MONEY_BELOW` | `amount` | 银两不足阈值 |
| 条件 | `ITEM_AT_LEAST` | `item:quantity` | 共享背包数量达到阈值 |
| 条件 | `ITEM_BELOW` | `item:quantity` | 共享背包数量低于阈值 |
| 条件 | `IFEQUIP` | `equipment` | 主角本人已穿戴 |
| 条件 | `IFITEM` | `item` | 共享背包至少一份 |
| 条件 | `CHARACTER_LEVEL_AT_LEAST` | `character:level` | 在队角色等级达到阈值 |
| 条件 | `CHARACTER_LEVEL_BELOW` | `character:level` | 在队角色等级低于阈值 |
| 条件 | `CHARACTER_ALIVE` | `character` | 在队且 HP 大于零 |
| 条件 | `CHARACTER_FALLEN` | `character` | 在队且 HP 为零 |
| 条件 | `CHARACTER_STATUS` | `character:POISON` | 在队角色持久中毒 |
| 条件 | `CHARACTER_HAS_SKILL` | `character:skill` | 在队角色拥有有效武学（成长或独立习得） |
| 条件 | `LEADER_IS` | `character` | 当前有效地图领队 |
| 条件 | `TASK_STATE` | `task:NOT_STARTED/ACTIVE/COMPLETE/FAILED` | 任务日志状态 |
| 条件 | `TASK_STAGE` | `task:step` | 进行中任务的下一待完成步骤，从 1 开始 |
| 动作 | `PARALLEL` | `count,[skippable],parallel.N.delay,parallel.N.type` | 2～32步并行，不可嵌套 |
| 动作 | `SAY` | `speaker,text,[portraitActor,expression,gaze]` | 对白与角色表现 |
| 表达式 | `ifvar` | `id 比较符 阈值` | 仅用于 when，比较章节整数 |
| 动作 | `SET_VAR` | `id,value` | 给已声明变量赋值 |
| 动作 | `ADD_VAR` | `id,value` | 加非负整数 |
| 动作 | `SUB_VAR` | `id,value` | 减非负整数 |
| 动作 | `SET_OBSTACLE` | `obstacle,blocked` | 显式设置本图障碍组，PLAYER/ALL 顶层末项 |
| 动作 | `SET_FLAG` | `flag,value` | 设置单个标记 |
| 动作 | `COMMIT_FLAGS` | `expected,updates` | 校验并提交多标记 |
| 动作 | `WAIT` | `seconds` | 逻辑等待 |
| 动作 | `PLAY_ANIMATION` | `actor,clip` | 播放指定演员动画 |
| 动作 | `PLAY_SOUND` | `sound` | 剧情音效 |
| 动作 | `SET_ENVIRONMENT` | `[weather,light,music,ambience,reset]` | 环境覆盖或恢复 |
| 动作 | `SCREEN_CUE` | `kind,seconds,strength` | 屏幕效果 |
| 动作 | `PLAY_EFFECT` | `effect,seconds,[actor,at,screen]` | 特效及定位 |
| 动作 | `FOCUS_CAMERA` | `actor` | 镜头跟随 |
| 动作 | `FOCUS_TILE` | `at` | 镜头定位 |
| 动作 | `POSE` | `actor,pose` | 切换姿态 |
| 动作 | `SHOW_PROP` | `style,title,text,[image]` | 展示物件 |
| 动作 | `SPAWN_ACTOR` | `actor,at,direction` | 临时入场 |
| 动作 | `ENTER_COMPANION` | `actor,targets,direction,[speed]` | 同伴入场 |
| 动作 | `DESPAWN_ACTOR` | `actor` | 临时离场 |
| 动作 | `FACE` | `actor,direction` | 转向 |
| 动作 | `MOVE` | `actor,direction,steps,[speed]` | 定向移动 |
| 动作 | `MOVE_TO` | `actor,targets,[speed]` | 按合法路径行走 |
| 动作 | `NPC_CROSS` | `identity,route` | 跨地图转移NPC |
| 动作 | `NPC_CROSS_COMMIT` | `identity,route,expected,updates,[dialogueTail,sceneTail]` | 受保护转移 |
| 动作 | `CHOICE` | `prompt,count,option.N.id/label/actions/action.M.type`；可选 `default,option.N.when/unavailable/reason` | 2～4选项，不嵌套；至少一项无条件兜底 |
| 动作 | `CONFIRM` | `prompt` | 确认或取消 |
| 动作 | `BATTLE` | `encounter,[excluded]` | 遭遇与临时参战限制 |
| 动作 | `SHOP` | `shop` | 交易 |
| 动作 | `REST` | `price` | 休息 |
| 动作 | `SET_MAP_LEADER` | `scope,target` | 指定地图领队 |
| 动作 | `RESTORE_MAP_LEADER` | `scope` | 恢复领队 |
| 动作 | `GAIN_MONEY` | `amount,[守卫]` | 增加银两 |
| 动作 | `SPEND_MONEY` | `amount,[守卫]` | 支出银两 |
| 动作 | `GAIN_ITEM` | `item,quantity,[守卫]` | 取得背包物品 |
| 动作 | `TAKE_ITEM` | `item,quantity,[守卫]` | 移除背包物品 |
| 动作 | `GAIN_EXP` | `target,amount,[守卫]` | 增加经验 |
| 动作 | `RECOVER` | `target,hp,mp,curePoison,revive,[守卫]` | 恢复状态 |
| 动作 | `GAIN_ATTRIBUTE` | `target,hp,mp,attack,defense,speed,[守卫]` | 永久属性 |
| 动作 | `LEARN_SKILL` | `target,skill,[守卫]` | 独立学习指定武学 |
| 动作 | `RESOURCE_TRANSACTION` | `operation.N.type,operation.N.<参数>,[守卫]` | 原子组合资源及习武（1..16 个受限操作） |
| 动作 | `LOOT` | `items,silver` | 组合奖励 |
| 动作 | `TRANSFER` | `map,spawn,[arrivalFacing]` | 普通切图 |
| 动作 | `SCENE_TRANSFER` | `map,spawn,nextEvent,[carryBlackout,carryEnvironment,arrivalFacing]` | 连续演出 |

### F14.04 条件化选项

`CHARACTER_HAS_SKILL:char_a:trial_study` 可用于 conditions、when 和对白选项 when。按稳定角色及武学 ID 查全局目录；缺角色或有效武学事实时为 UNKNOWN，NOT 不会转成满足，已在队且未获得则为 FALSE。成长学习和独立习得均可满足，离队不删除学习记录、但离队期间条件为 UNKNOWN。开发重放使用 `state CHARACTER_HAS_SKILL:char_a:trial_study TRUE`（与已有 state 断言同格式）。

选项 `when` 使用同一条件表达式（不允许 REGION）；不满足或 UNKNOWN 时默认 HIDE，也可用 `unavailable=DISABLE` 并提供 1～32 字符单行 `reason`。无 when 的旧选项无条件可用。CHOICE 必须有无条件兜底，`default` 指定已声明稳定 ID，若不可用则选择首个启用项。方向键只遍历启用项，确认重新验证该 ID；条件失效时保留提示并重新选择，不替玩家确认。子动作限制与原 CHOICE 相同。

### F19.02 组合资源事务

`RESOURCE_TRANSACTION` 是单个终止动作，仅允许 PLAYER/ALL/ONCE，前面仅允许 SAY、WAIT、CONFIRM、PLAY_SOUND。不是可递归的通用 action 列表。连续编号从 1 开始（无单独 count）；首期最多 16 项、至少两项，或一项加外层非空守卫转移。子项只接受 GAIN_MONEY、SPEND_MONEY、GAIN_ITEM、TAKE_ITEM、LEARN_SKILL 的原有参数，不得有子级 expected/updates；禁止同一个银两操作两次、同一个物品 ID 重复（包括反向）及同一个角色+技能对重复。拒绝未知/多余字段、缺号、嵌套、非白名单。费用按原状态先检查，发放使用扣除后的背包，装备仅计入拥有量，不用于扣除。守卫与队伍预检、资源准备均成功才同步发布；失败不消耗资源、旗标、ONCE 或成功回执，确认取消也不提交。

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

以上仅语法示例，不是正式剧情配置；F19.03 继续完善剧情工具。

### RESOURCE_TRANSACTION 的开发工具

剧情浏览器以单个事务动作展示连续 `operation.N`、外层守卫和更新；资源与武学依赖只表示可能来源，不保证可达或足够支付。调试诊断显示 `SNAPSHOT_ONLY` 当前事实和实际终止 trace，不提前承诺事务成功。StoryReplay 可在 `drain` 后断言 `transaction event_id SUCCESS` 或 `transaction event_id FAILED`，要求当前地图当前加载内存在对应事务的终止 trace（取消确认不执行事务，不产生事务失败 trace）。可结合 `silver`、`bag`、`state CHARACTER_HAS_SKILL:char_a:trial_study TRUE`、`flag` 验证提交或失败的实际状态。它们是只读验收断言，不是游戏剧情指令。

## 历史契约与增量示例

文档阶段 D24.09，2026-12-17。源码基线 main `b86afc70b95a229e964f5c2841b54739fb9e7b78`，P2 PR #9 / [CI #218](https://github.com/valuetodays/rpg-next/actions/runs/50045012932) SUCCESS。合并 CI #219 / 50045530140：completed/success（本次查询）。 本手册是该基线已经实现的配置契约，不是未来功能清单，不是最终引擎冻结声明。

## 1. 编写内容前先读

- [第一章成品制作路线](chapter-01-production-roadmap.md)：先完成第一章正式人物美术、战斗、武学特效、剧情特效及整体视听，再考虑第二章。
- [人物创作原则](character-creation-principles.md)：人物做自己认为最好的选择；不知晓的事不能凭空说出；对白是人物间交流，不是作者讲解。
- [外置内容包](external-content-pack.md)：在已有内容包中编辑配置、地图及素材，不自行引入新脚本语言。未支持的行为必须明确提出，不能编造指令或绕过校验。
- 正式实例：`engine-core/src/main/resources/content/chapter-01-map-content.properties`；基础数值定义 `engine-core/src/main/resources/content/prologue.properties`；完整执行回归 `engine-gdx/src/test/java/com/valuetodays/rpgnext/gdx/ChapterOnePlaythroughTest.java`。

## 2. 文件格式与事件结构

严格 UTF-8 行式 key=value。空行与首个非空白字符为 # 的行忽略；键和值去首尾空白，键只允许 ASCII 字母、数字、下划线、点、连字符。以首个等号分隔；不支持 Java Properties 转义、续行、隐式分隔符或行尾注释。未知键、重复键、缺键、非法枚举或引用拒绝加载。布尔值只能是 true/false。逗号分隔 ID 列表、分号分隔条件/触发器/Flag 配对。保持稳定 ID；不要用显示名称当 ID。

以下是新增一个日常 NPC 对话的完整事件例子（已存在的 map.M01.events 列表应追加事件 ID，不要覆盖；npc 需要已在地图中声明。若周师傅已有默认对白，应修改原默认事件而不是再建一个）：

```properties
map.M01.event.npc_zhou_default.triggers=ACTOR:zhou
map.M01.event.npc_zhou_default.conditions=
map.M01.event.npc_zhou_default.actions=1
map.M01.event.npc_zhou_default.action.1.type=SAY
map.M01.event.npc_zhou_default.action.1.speaker=周师傅
map.M01.event.npc_zhou_default.action.1.text=修东西急不得。手稳一点，活才能做得好。
map.M01.event.npc_zhou_default.repeat=REPEATABLE
map.M01.event.npc_zhou_default.priority=0
map.M01.event.npc_zhou_default.lock=PARTICIPANTS
```

事件前缀为 map.<mapId>.event.<eventId>.；所有参数表的字段为 action.N. 后的相对键。actions 为 1..256，编号 1 起连续。事件固定 PLAYER 资格，不能从当前 properties 指定 NPC/ALL 资格。priority 为 int；高值优先，同值按事件 ID 字典序。所有正式地图 NPC 都必须有且仅有一条无条件、priority=0、REPEATABLE、PARTICIPANTS、单 ACTOR 触发、只含 SAY 的默认对白；其余同 NPC 分支 priority>0。

| repeat | 意义 |
|---|---|
| REPEATABLE | 每次合法触发可执行 |
| ONCE_PER_MAP_LOAD | 当前地图加载周期内成功一次，换图重载后可再次执行 |
| ONCE | 当前游戏永久成功一次，按 mapId/eventId 记录，存档持久化 |

| lock | 意义 |
|---|---|
| NONE | 不锁人物；不适用于对话和有锁要求的动作 |
| PARTICIPANTS | 锁当前参与者 |
| ALL | 锁当前全部人物；演出、战斗、守卫提交、资源操作必须使用 |

## 3. 事件触发器（5）

| token | 解释 |
|---|---|
| ENTER:region | 普通格子移动从区域外进入区域 |
| LEAVE:region | 普通格子移动从区域内离开区域 |
| REGION:region | 面向区域中的目标格按 E 交互 |
| ACTOR:actor | 面向 NPC 按 E 交互 |
| CONTINUATION:event | 仅由 SCENE_TRANSFER 续接的目标事件触发 |

多个触发器是 OR，匹配不重复排同一事件。ENTER/LEAVE 必须匹配 Tiled POSITION 区域，REGION 必须匹配 INTERACT 区域；ACTOR 要有已声明的人物。脚本 MOVE 不产生普通探索 ENTER/LEAVE。CONTINUATION 必须是该事件唯一触发器，event 必须等于事件 ID，ALL 锁；不可通过普通切图、初始入场或读档触发。

NPC 对话分派选择一条最高优先级、条件及重复资格都满足的分支；普通位置/区域事件保留优先级及队列语义，不能假设同区域的互斥事件一定只执行一条。执行开始再次检查条件、互动位置与重复资格。

## 4. 条件（9）

| token | 判断 |
|---|---|
| FLAG_TRUE:id | Flag 为 true |
| FLAG_FALSE:id | Flag 为 false；未写入的 Flag 默认 false |
| REGION:region | 触发者当前已提交的站立坐标位于区域 |
| MONEY_AT_LEAST:amount | 普通银两 >= amount，非负 long |
| MONEY_BELOW:amount | 普通银两 < amount，非负 long |
| ITEM_AT_LEAST:item:quantity | 普通背包中该物品 >= quantity，1..99 |
| ITEM_BELOW:item:quantity | 普通背包中该物品 < quantity，1..99 |
| PARTY_HAS:characterId | 已定义的永久人物 ID 当前在队 |
| PARTY_LACKS:characterId | 已定义的永久人物 ID 当前不在队 |

多个条件以分号连接，全部满足（AND）；空 conditions= 无条件。没有任意 OR/表达式语言；用多个有明确优先级的事件分支表达。物品条件只计背包，不计装备中物品、不计剧情物品及代管款。资源条件仅适用事件 conditions，不扩展任务目标、NPC presence 或环境规则的 Flag 格式。资源上下文缺失时失败关闭，而不是把未知余额视为零。队伍条件同样只适用事件 conditions，用 char_a、char_b 等永久 ID（未知 ID 拒绝加载），读取实际成员而非领队或历史名册；没有队伍上下文时两种条件均不满足。见 [F03.01A](f03-01a-party-membership-condition.md)。资源和队伍条件参与选择和执行开始复核；动作提交还独立检查库存、余额、数值及守卫。不要用静态地图出口提示推断事件一定可执行。

## 5. 动作总表（D24.09 基线 27 个配置 token，后续扩展见文末）

### 5.1 剧情、状态与时间（5）

| 指令 | 参数 | 约束与行为 |
|---|---|---|
| SAY | speaker, text，可选 gaze | 等待确认。gaze 为逗号分隔的地图演员 ID，首位说话人面向第二位，余者面向首位。启用时要求 PLAYER/ALL，至少两位且不重复，缺席或移动中拒绝；未列出的人保留朝向 |
| CONFIRM | prompt | ALL；确认继续、取消终止；不是任意多选 |
| WAIT | seconds | 有限非负 double；0 立即完成，使用逻辑时间；例如 0.3 秒 |
| SET_FLAG | flag, value | 立即设置单一布尔值；不回滚，重要交接优先用终止提交 |
| COMMIT_FLAGS | expected, updates | ALL、最后一步、同事件不得有 SET_FLAG；校验全部守卫后一起写入 |

expected/updates 格式示例：`expected=parcel_held:true;delivered:false`、`updates=delivered:true`。updates 非空，每个更新必须在 expected 中有相反旧值；可附加只读守卫；不可重复键。守卫不满足则失败。涉及剧情物品和任务必须保持阶段顺序；Flag 为持久历史事实，而不是每个角色通用知识。

### 5.2 人物与镜头（9）

以下动作均 PLAYER/ALL；涉及人物时需引用合法、存在且锁定的演员；坐标与走位必须通过真实地图验证。

| 指令 | 参数 | 约束与行为 |
|---|---|---|
| SPAWN_ACTOR | actor, at, direction | 已声明且允许场景临时出现的 NPC；at=x,y 可行走且无占用；不允许 player |
| DESPAWN_ACTOR | actor | 移除该演出临时引入且空闲的 NPC；不允许 player |
| FACE | actor, direction | LEFT/RIGHT/UP/DOWN；人物转向 |
| MOVE | actor, direction, steps，可选 speed | 1..64 格直线；不穿墙，等待完成。speed 是本动作相对步速，默认 1，范围 0.25..4；可用于并行轨道 |
| MOVE_TO | actor, targets，可选 speed | PLAYER/ALL 串行动作。例 targets=7,12;6,11。最多 16 个不同候选落脚点，走到最近可达空格，最多 64 步。速度同 MOVE。已到达立即完成；不可达时事件失败，不消耗 ONCE |
| POSE | actor, pose | STANDING/WOUNDED/COLLAPSED/RESTING/TREATING/OFFERING；仅表现，不改 HP |
| PLAY_ANIMATION | actor, clip | 运行已有外置动画 ID，等待完成，不修改人物生命或装备 |
| SHOW_PROP | style, title, text, image（可选） | PAPER/TOKEN/PARCEL/KITE；title 最长48、text 最长180（Java String.length）；可选 image 引用 staticImages，确认后继续，不授予物品 |
| FOCUS_CAMERA | actor | 镜头跟随人物 |
| FOCUS_TILE | at | x,y 地图逻辑格，允许不可走但不可越界；用 WAIT 控制停留 |

动画定义：在 animations 列表声明 ID，配置 animation.ID.frames=STANDING:0;OFFERING:1;OFFERING:0、frameSeconds=0.12、mode=ONCE、cycles=1。帧数1..64，spriteFrame 0..2，帧时长0.02..10秒，cycles 1..32，ONCE 必须1轮，总长<=120秒；LOOP 是有限轮次，不是无限循环。图像帧契约属于外置资源格式，当前姿态枚举与帧数不是最终正式美术规格。事件退出后临时姿态、镜头和演出状态清理，不能用 POSE 模拟持久受伤。

### 5.3 地图与连续演出（2）

| 指令 | 参数 | 约束与行为 |
|---|---|---|
| TRANSFER | map, spawn | 最后动作，PLAYER 非 NONE 锁；目标地图与命名出生点合法，正式地图须匹配 Tiled targetMap |
| SCENE_TRANSFER | map, spawn, nextEvent | 最后动作，ALL；目标事件唯一 CONTINUATION 触发，链路不可循环 |

正式章节的 spawn 使用 Tiled 出生点名称，而非像素坐标；旧基础诊断内容的 spawn 使用 x,y。SCENE_TRANSFER 无需普通传送点标记；准备阶段目标资格/条件/出生点不符保留原地图、不消耗源 ONCE，已经执行的其他动作不回滚。成功切图后下一帧才运行目的段，不携带旧输入或时间。中间队列禁止存档。详见 [连续场景调度](scene-continuation.md)。

### 5.4 战斗与独立服务（4）

| 指令 | 参数 | 约束与行为 |
|---|---|---|
| BATTLE | encounter | 已定义遭遇；PLAYER/ALL；每事件最多一次，胜利继续，败北回标题 |
| SHOP | shop | 已定义商店；单独动作，ALL，唯一 ACTOR 或 REGION 触发 |
| REST | price | 非负 long 银两；同 SHOP；恢复当前全队至满并复活/解毒；状态良好无需休整不收费（先校验余额） |
| LOOT | items, silver | items=item:quantity;item:quantity，单项1..99；silver 非负 long；两者不可同时为空/零；同 SHOP 并必须 ONCE |

#### 银两上限

ONCE 事件中的 BATTLE 首次胜利确认即结算。若后续取消或失败，重入仍要战斗，重战获胜不再发放经验、银两和掉落。战斗消耗、伤势和持续中毒照常保留。初次战败或逃跑不记领奖，重战逃跑也不清除已领取记录。不同事件可共用遭遇，各自结算。REPEATABLE 和 ONCE_PER_MAP_LOAD 的入场及发奖规则不变。

共享银两范围为 0–9,999,999。战斗胜利时按剩余空间发放银两，结算面板显示实际金额，发生截断时提示已达上限。余额已满时本次银两为 0，照常处理经验、掉落和胜利剧情。单场和多阶段战斗共用这条规则。

GAIN_MONEY、RESOURCE_TRANSACTION、LOOT 和出售需要完整入账。超限时整笔拒绝，不消耗物品、不提交对应奖励旗标或 ONCE，腾出余额后可重试。编写主线时避免用必须完整领取的大额奖励阻断唯一进度。存档必须在范围内。

#### F23 多阶段遭遇（隔离验证）

仍只写一次 BATTLE。下列键追加在已有遭遇规则中，展示 Core 读取的扁平键。正式 v22 未启用。不要复制到地图动作字段。

```properties
encounter.sample.phases=help,form
encounter.sample.phase.help.trigger=ADD
encounter.sample.phase.help.target=boss
encounter.sample.phase.help.percent=50
encounter.sample.phase.help.enemies=guard
encounter.sample.phase.help.enemy.guard.name=护卫
encounter.sample.phase.help.enemy.guard.hp=10
encounter.sample.phase.help.enemy.guard.mp=0
encounter.sample.phase.help.enemy.guard.attack=4
encounter.sample.phase.help.enemy.guard.defense=1
encounter.sample.phase.help.enemy.guard.speed=3
encounter.sample.phase.form.trigger=REPLACE
encounter.sample.phase.form.target=boss
encounter.sample.phase.form.percent=25
encounter.sample.phase.form.enemies=next
encounter.sample.phase.form.enemy.next.name=第二形态
encounter.sample.phase.form.enemy.next.hp=30
encounter.sample.phase.form.enemy.next.mp=0
encounter.sample.phase.form.enemy.next.attack=6
encounter.sample.phase.form.enemy.next.defense=2
encounter.sample.phase.form.enemy.next.speed=5
encounter.sample.phase.form.restoreHp=5
encounter.sample.phase.form.restoreMp=2
encounter.sample.phase.form.cleanse=TEMPORARY
```

实际分包使用 encounters.json 中遭遇对象的可选 phases 数组，原有 enemies 仍为第一阵。示例为数组内的一项。

```json
{
  "id": "second",
  "trigger": "CLEAR",
  "message": "援兵到了！",
  "restoreHp": 5,
  "cleanse": "TEMPORARY",
  "enemies": [
    {"id": "guard", "name": "护卫", "hp": 10, "mp": 0, "attack": 4, "defense": 1, "speed": 3}
  ]
}
```

message 是可选单行提示，限制为 28 个非代理 BMP 字符，不含控制字符。仅在回放后等待确认时展示，不执行地图动作。剧情重放在 battle 后用 `battlePhases help@1,form@2` 核对实际切换顺序和全局轮次，未发生切换用 `battlePhases -`。可以与 battleDelta 连用。战斗失败不生成奖励审计。

首阵须已定义 boss。phases 只列后继阶段，按顺序消费。CLEAR 触发于全灭，不填 target、percent。ADD 保留存活敌人并加入新敌。REPLACE 替换全体敌人。后两种在指定敌人 HP 不高于 1–99 的整数百分比时触发，致死也触发。一次完整行动最多切换一段，超额伤害不结转。回放结束后 Enter 或 Space 确认，重新下令。阶段间不可存档或返回地图。

恢复量为非负整数，省略为 0，存活成员恢复至多到上限。cleanse 默认 KEEP，保留剩余时效。TEMPORARY 清除临时状态和修正，保留毒。ALL 同时解毒。阶段内不可重复声明经验、银两、掉落或逃跑率。配置与边界见 [F23](f23-multi-stage-battles.md)。

LOOT 是独立的普通背包/银两奖励，整体检查容量和溢出后提交，可在失败后重试；不是剧情物品交接。战斗胜利经验、银两与掉落走战斗独立结算。基础旧内容 ContentPack 另有一次性/区域 ENTER 遭遇约束，正式 chapter map 的事件以实际加载器校验为准。不能编写不存在的 defeat branch、OPEN_SHOP、GRANT_LOOT 等配置 token。

### 5.5 资源事务（8）

| 指令 | 必需参数 | 数值与范围 |
|---|---|---|
| GAIN_MONEY | amount | 正 long，普通银两增加 |
| SPEND_MONEY | amount | 正 long，余额不足拒绝 |
| GAIN_ITEM | item, quantity | 已定义普通物品，1..99；总拥有量含装备不超99 |
| TAKE_ITEM | item, quantity | 已定义普通物品，1..99；仅扣背包，不自动卸装 |
| GAIN_EXP | target, amount | 正 long；指定当前队员或 PARTY，全队包含倒下者 |
| RECOVER | target, hp, mp, curePoison, revive | hp/mp 非负 int 增量；至少一项恢复能力；revive=true 需要 hp>0 |
| GAIN_ATTRIBUTE | target, hp, mp, attack, defense, speed | 五项非负 int 永久增量，至少一项非零 |
| LEARN_SKILL | target, skill | 已定义稳定角色 ID（当前在队，不支持 PARTY）、全局武学 ID；独立习得 |

共同契约：

- PLAYER + ALL、最后一个动作；之前只能 SAY、WAIT、CONFIRM。不能串联两条资源动作，也不能先 SET_FLAG 或 COMMIT_FLAGS 再扣钱。当前不支持多资源原子兑换/组合事务。
- 每条可选 expected/updates（同时提供，格式同 COMMIT_FLAGS）。资源校验、全部守卫、最终 Flag 与成功记录在同一同步提交边界。
- GAIN_MONEY、GAIN_ITEM、GAIN_EXP、GAIN_ATTRIBUTE、LEARN_SKILL 以及带守卫的任何资源事务必须 ONCE；无守卫的 SPEND_MONEY、TAKE_ITEM、RECOVER 可重复。
- 除 LEARN_SKILL 只接受角色稳定 ID 外，target=PARTY 或角色稳定 ID（不是中文名字或任意 NPC）。指定未在队伍中的角色失败；全队逐个计算后一起提交。数值溢出、余额/数量不足、背包已满、守卫失败和取消确认不更新资源、不提交 Flag、不消耗 ONCE。
- GAIN_EXP 使用既有等级学习链；不会授予链外武学。GAIN_ATTRIBUTE 提升最大 HP/MP 等永久数值，不补满当前 HP/MP、不改变经验/装备/状态。
- LEARN_SKILL 复用终止资源事务；一个在队角色独立学习一个武学（包括尚未分配给任何角色的目录定义），不改变经验、生命、异常状态、装备、金钱和背包。已通过成长或独立学习获得的武学拒绝重复学习，独立列表最多 99 项；如果提前独立获得未来成长技能，后续升级只保留一个有效技能。失败、取消、不在队、守卫不符不提交 Flag 或 ONCE。成功后角色独立武学通过存档 ID 持久化。单独 LEARN_SKILL 不收取费用；收费学习使用独立的 RESOURCE_TRANSACTION，仍不允许在 CHOICE 子动作中执行。
- RECOVER 上限为有效最大 HP/MP；倒地且 revive=false 时该人物整体不变；revive=true 按 hp 增量复活，curePoison 独立；健康或无效果的合法恢复仍成功。剧情复活不等于战斗复活技能。
- 普通物品排除 Goods.quest 与 StoryJournal 任务物品/代管款；不得混用。
- 存档沿用普通背包、silver、角色 XP/permanent/HP/MP/statuses、Flag、ONCE 等既有字段。

### 5.6 内部类型并不是配置 token

Java ShowMessage / WaitForConfirm 目前没有外置配置入口；StartBattle、OpenShop、RestParty、GrantLoot、TransferMap 等 Java 名称也不是外置 token。使用上表的 BATTLE、SHOP、REST、LOOT、TRANSFER/SCENE_TRANSFER。不能凭类名自创指令。

## 6. 可复制的组合示例

以下为说明语法的片段，不是新增正式剧情。前缀、事件 ID、Flag、角色与物品引用应在完整内容中声明。

### 6.1 确认支付后完成任务

真实 M01.kite_repair_pay 的末两步：

```properties
map.M01.event.kite_repair_pay.action.4.type=CONFIRM
map.M01.event.kite_repair_pay.action.4.prompt=替梁婶付二两纸鸢修补料钱？
map.M01.event.kite_repair_pay.action.5.type=SPEND_MONEY
map.M01.event.kite_repair_pay.action.5.amount=2
map.M01.event.kite_repair_pay.action.5.expected=medicine_reported:true;kite_repair_paid:false
map.M01.event.kite_repair_pay.action.5.updates=kite_repair_paid:true
```

该真实事件 ALL/ONCE，付款失败或取消不推进；再次交谈可重试。原支线已完成，付款不是强制主线条件。

### 6.2 背包物品交付

```properties
conditions=FLAG_TRUE:quest_started;FLAG_FALSE:delivered;ITEM_AT_LEAST:herb:1
actions=3
action.1.type=SAY
action.1.speaker=医者
action.1.text=可以给我一份药吗？
action.2.type=CONFIRM
action.2.prompt=交付一份药？
action.3.type=TAKE_ITEM
action.3.item=herb
action.3.quantity=1
action.3.expected=quest_started:true;delivered:false
action.3.updates=delivered:true
repeat=ONCE
priority=80
lock=ALL
```

补齐事件 triggers 和统一 map/event 前缀；若 NPC 有不足分支，用 FLAG_TRUE:quest_started;FLAG_FALSE:delivered;ITEM_BELOW:herb:1 与较低正优先级对白，并保留 priority=0 日常对白。该示例不应直接复制到正式剧本。

### 6.3 全队剧情恢复、指定人训练

```properties
action.2.type=RECOVER
action.2.target=PARTY
action.2.hp=20
action.2.mp=10
action.2.curePoison=true
action.2.revive=false
```

```properties
action.2.type=GAIN_ATTRIBUTE
action.2.target=player
action.2.hp=3
action.2.mp=0
action.2.attack=1
action.2.defense=0
action.2.speed=0
action.2.expected=trained:false
action.2.updates=trained:true
```

这里的 action.2 假设前一动作 SAY/WAIT/CONFIRM；必须设置正确 actions、ALL 和相应 repeat。经验奖励同样使用 GAIN_EXP,target,amount；永久属性不能用装备变化伪造。

## 7. 不需要新动作就能实现的机制

- **任务物品、代管款：** story.items 列表；story.item.ID.name/kind/acquired/released；ITEM/CUSTODY；已获得且未交出才持有。用 FLAG_TRUE:acquired;FLAG_FALSE:released 判断，用终止 COMMIT_FLAGS 或现有资源事务合法交接。released 为空可表示不交出。不要把 CUSTODY 放进普通 silver。
- **任务日志：** story.tasks；story.task.ID.name/main/start/steps；每个 step 配置 done/objective。唯一主任务，start 为空可初始激活；任务顺序由 Flag 投影与恢复校验；不另存重复任务状态。详见 [StoryJournal](story-journal.md)。
- **伙伴加入/离队：** 已定义 companion 的 membershipFlag；Flag true 加入、false 离开，角色独立状态保留，重入队恢复原状态；初次加入按 startLevel。当前在队上限是主角加最多两个伙伴；静态名册可大于三人。不要虚构 JOIN_PARTY/LEAVE_PARTY 命令。队伍同步由会话执行，NPC 地图出现还需独立 presence 配置。
- **NPC 持久出现：** Tiled NPC 定义与普通 presence Flag；SPAWN_ACTOR 是临时演出，不等同持久加入地图。默认对白与高优先级条件分支分离。
- **天气/昼夜：** SceneEnvironment 规则按地图、event/fromAction、Flag 生效；CLEAR/LIGHT_RAIN/RAIN、DAY/NIGHT；从第1个动作开始计数。不是任意 SET_WEATHER 指令。与镜头、WAIT 组合须验证实际表现。
- **内容替换：** 参照外置内容包规则，完整版本安装/激活/回退，关闭后重启；保持稳定 ID，备份存档。不支持运行中热加载。

## 8. 失败与存档语义

只有事件成功完成才标记 ONCE；取消和失败不标记成功。取消优先于同帧确认；普通对白不是任意取消选择。事件取消、动作失败、跨地图续接失败并不提供通用整事件回滚，先前完成的普通动作仍可能保留。因此将重要 Flag 及资源放在最后的守卫事务中，不要用多个不可逆动作拼接事务。BATTLE 本身有独立结算，后续对白失败不会成为通用战斗奖励回滚。

稳定存档必须没有运行事件/待续接队列等阻塞状态，人物完成移动；不能保存半个场景或等待玩家输入的事务。旧档使用稳定 ID 恢复，新增 Flag 默认 false，历史已完成事件不应补发奖励。兼容内容更新可以读旧档，不保证包含新 ID 的新档可以回退到旧内容。遇到缺失 ID、非法人物状态或阶段顺序失败，应修复内容/存档兼容，而非关闭检查。

## 9. 证据与尚未支持的内容

| 范围 | 主要回归入口 |
|---|---|
| 触发、排序、锁、条件及失败 | EventDefinitionsTest、EventSchedulerTest |
| 场景、四分支通关、NPC 默认/阶段对白、切图 | ChapterOnePlaythroughTest、ChapterOneStoryContentTest |
| 纸鸢真实收支及可选付款 | ChapterOnePlaythroughTest.realSideQuestMoneyRewardAndOptionalRepairPayment，CI #212 |
| 资源条件、物品、XP、恢复、属性、外置第六地图 | ChapterOnePlaythroughTest.externalContentCanAddMapNpcTaskAnimationItemAndSkillWithoutEngineChanges，CI #216/#218 |
| 数值恢复、解毒/显式复活、永久增量和溢出 | CharacterStateTest、EventDefinitionsTest，CI #218 |
| 普通背包、商店、战斗 | InventoryTest、InventoryScenarioTest、BattleEngineTest、BattleMedicineTest |
| 任务与兼容存档 | StoryJournalTest、ChapterOnePlaythroughTest |
| 内容安装、激活与回退 | ContentInstallationTest、StoryContentBundleTest |

CI PASS 是工程证据，不代表所有组合、正式美术、真实窗口或玩家体验通过。

D24.09 当时仍未实现或尚未通用化（见本文开头最新清单）：任意多选、任意独立习武 LEARN_SKILL、资源组合事务、动态地图碰撞、剧情指定音乐/音效、外置武学/剧情特效播放体系、分支章节、完全外置开场及结束表现。战斗中的群体技能、复活技能、Buff/Debuff、逃跑应在独立战斗设计阶段处理，不能从剧情 RECOVER 推断已支持。当前动画是人物姿态帧，不是通用粒子或武学特效系统。第二章不启动。

## 10. 维护规则

任何新增、改名、删除 token 或调整参数/语义须同步更新本手册、实际解析/执行测试、内容兼容说明。D24.09 基线覆盖 27 动作、7 条件、5 触发；后续扩展应按实际源码核对计数，不能把 Java 内部动作、待设计能力写成可用配置。下一步进入战斗系统与武学规则专项审查，先整理产品规则与技术差距，不直接生产最终人物美术或第二章。

## D25.05D2 新增指令：PLAY_SOUND

`type=PLAY_SOUND` + `sound=<stable-id>`，PLAYER/ALL 事件，立即发出非阻塞短音效请求；等待另用 WAIT。声音由 art 的 `audio.scene.ID` 或独立 presentation.json 的 `audio.scenes` 声明，必须引用 manifest 内有效 WAV。不是剧情 Flag、存档或奖励动作；静音不阻塞事件，取消不执行后续指令。详见 [剧情声音与表现 JSON](d25-05d2-scene-presentation.md)。

## OBJ-01 E01B.04 新增指令：PLAY_EFFECT

`type=PLAY_EFFECT` + effect、seconds、actor/at/screen 三选一。PLAYER + ALL，seconds 0.02..120；logical timed wait 不受 FPS、图片帧次数或确认键改变，不持久化表现数据。actor 为当前场景已存在角色；at 为地图逻辑格（可位于不可行走的格子，但不可越界）；screen=true 表示画面中心。效果在 sceneEffects 中配置帧、持续时间、循环、图层与偏移，未知 ID/目标/图层不匹配拒绝加载。SHOW_PROP 另有可选 image。详见 [剧情道具与特效](obj-01-e01b-04-scene-art.md)。

## OBJ-01 E02.01 屏幕演出

`type=SCREEN_CUE` 支持 `FADE_TO_BLACK`、`FADE_FROM_BLACK`、`FLASH`、`SHAKE` 四种 `kind`。另填 `seconds` 和 `strength`，事件使用 PLAYER + ALL。持续时间为 0.1–10 秒，闪烁为 0.1–1 秒。淡变和单次白闪的强度为 0–1，震动振幅为 0–16 个世界单位。

淡出由当前黑幕透明度过渡到 strength，随后在同一事件内保持。淡入从当前透明度和 strength 中较高的值过渡到透明。可在两者之间插入 WAIT。黑幕在事件结束时清除，作用域限于同一事件。白闪为单次升降的透明度脉冲。震动幅度随时间衰减，只偏移地图绘制相机。每条指令使用逻辑时间，确认键无法跳过，效果视图在事件结束后清除。

```properties
type=SCREEN_CUE
kind=SHAKE
seconds=0.5
strength=4
```

## OBJ-01 E02.02 并行演出

`PARALLEL` 使用 `count` (2–32)、可选 `skippable`（默认 false），每个 `parallel.N` 子指令使用 `delay`（逻辑秒）及原有 `type`、参数。PLAYER + ALL；全组完成后才进入下一顶层动作。不可嵌套或并行结算剧情状态。纯表现组可跳过，含走位组不可跳过。详见 [E02.02 时间轴契约](obj-01-e02-02-parallel-timeline.md)。

## OBJ-01 E02.03 剧情环境控制

`SET_ENVIRONMENT` PLAYER + ALL，瞬时且事件内有效，weather/light/music/ambience 至少一项，或 reset=true 单独使用。可置于 PARALLEL 子轨道延迟执行；允许纯表现组跳过并保留正常末状态。新增 map 规则、music/ambience 命名循环层；Flag 继续承担跨场景持久状态。详见 [E02.03 契约](obj-01-e02-03-environment-control.md)。

## OBJ-01 E02.04 跨图演出

SCENE_TRANSFER 可选 carryBlackout、carryEnvironment（默认 false），详见 [E02.04](obj-01-e02-04-cross-map-presentation.md)。

## OBJ-01 E03.01 伙伴名册

原 SET_FLAG/COMMIT_FLAGS 继续控制入离队，第三位伙伴加入会超过 3 人（含主角）而被拒绝；换人使用原子 COMMIT_FLAGS。静态名册最多 99 人（含主角），离队状态保留。详见 [E03.01](obj-01-e03-01-companion-roster.md)。

## 线性章节续接

见 [E04](obj-01-e04-chapter-continuation.md)。后续主线使用 entry.map、entry.spawn、entry.event 指向专用 ONCE CONTINUATION。无需新增动作指令。


## F02 地图领队指令

| 指令 | 参数 | 语义 |
| --- | --- | --- |
| SET_MAP_LEADER | scope, target | PLAYER/ALL 串行；永久人物 ID char_[a-z]+，已定义且在队；同 scope 更新并最近优先 |
| RESTORE_MAP_LEADER | scope | PLAYER/ALL 串行；只解除指定 scope，不存在的合法 scope 为无副作用成功 |

领队指令在事件内立即执行；成功结束提交 scope，失败或取消仅恢复该事件领队修改前的顺序与指定，不回滚其他已成功动作。普通传送和战斗正常返回保留 scope；离队、章节结束等规则见 [F02.06 生命周期](f02-06-map-leader-lifecycle.md)。[F02.07](f02-07-map-leader-persistence.md) 支持稳定边界保存有效 scope，事件中不可保存。

scope 是全会话稳定标识，ASCII 字母/数字/下划线/点/连字符 1..80 位；短段显式成对使用，长段可跨事件。未入队失败不消费 ONCE；不改 player 控制格、战斗和共享资源。已支持事件级取消恢复及稳定边界 scope 存档；F02.09 已在第一章六个既有双人场景配置独立覆盖（CI #320/#321 SUCCESS）。详细示例及限制见 [F02.04](f02-04-map-leader-actions.md)。

短段写法：在需要独立演员 char_b 的演出前指定 char_a，执行原有演出，先 DESPAWN_ACTOR 移除 char_b 的局部演员，再解除该段 scope。不要用 SET_MAP_LEADER 强制“恢复默认”，否则会抢占仍有效的其他任务指定。最后一条必须为 COMMIT_FLAGS、TRANSFER 等终结动作时，RESTORE 放在终结动作之前。章末双人走出画面场景保留临时指定直到完成，章节边界统一清除全部 scope；取消则恢复事件前状态。

```properties
# 以下为动作局部字段，实际按 event.<id>.action.<n>. 前缀编写
type=SET_MAP_LEADER
scope=chapter01.example
target=char_a
# ...原有演出及独立演员退场...
type=RESTORE_MAP_LEADER
scope=chapter01.example
```

人物 ID 不得用姓名或局部演员 ID。多任务分别使用唯一 scope；切图不结束任务、仅发言或转向也不切换领队。目标人物已在地图上以另一演员表示时拒绝指令，不消费 ONCE。详见 [F02.09 正式场景接入](f02-09-map-leader-regression.md)。

### 通用剧情停顿（WAIT）

`WAIT` 是引擎串行剧情指令，不依赖具体角色、章节、地图或支线。`seconds=0.3` 表示等待 0.3 秒的逻辑时间，然后才能执行下一指令；可在 FACE 与 SAY 之间使用，亦可独立使用。支持任意有限非负秒数，0 立即完成。等待不阻塞游戏线程；确认键不能跳过停顿或预先确认下一句对白。ALL/PARTICIPANTS 继续遵守本事件的输入锁契约。以逻辑时间测试为准，实际视觉节奏留集中试玩验收。

```properties
event.example.action.2.type=WAIT
event.example.action.2.seconds=0.3
```

上述 `event.example` 为示意前缀，实际章节配置使用对应 map/event 前缀与连续动作编号。


### ENTER_COMPANION（F07.04A）

PLAYER + ALL 串行场景动作；`actor` 为具永久身份绑定的临时地图演员槽，`targets` 为分号分隔的目标格，`direction` 为最终朝向，`speed` 同 MOVE_TO。实际在队的非领队从领队相邻可达空格出现，正常逐格移动到目标并转向后继续下一动作。无空闲可达起点、身份不符或缺席时失败，不直接生成在目标格。正式内容接入见 [F07.04](f07-04-companion-entrance.md)。


### F08.02A 增量：受保护 NPC 离开

`NPC_CROSS_COMMIT`，字段 identity、route、expected、updates，复用原 NPC_CROSS passage 与 COMMIT_FLAGS 守卫语法。仅源图、PLAYER + ALL，默认最后一步，禁 SET_FLAG 混用及并行。预检跨图并校验 prospective flags 后同步提交，不改变玩家地图；失败不消耗 ONCE、不转移 NPC、不写 flags。原 NPC_CROSS 不变。历史 F08.02A 已通过 FULL CI，详见 [F08.02A](f08-02a-guarded-npc-departure.md)。

F10.04A1 可选 `dialogueTail=true`（默认 false），须 ONCE，保留源图及 PLAYER/ALL 条件；事务成功后同一事件锁内至少一条普通 SAY（无 gaze），可有 WAIT，不允许其他尾段动作或取消选择。失败不进入尾段；正常对白完成才记录 ONCE，活动事件不可存档。见 [受保护离场后对白](f10-04a1-guarded-departure-dialogue.md)。

F10.04A2b 可进一步显式启用 `sceneTail=true`（必须同时 `dialogueTail=true`）。候选尾段可 FACE（留在当前场景、锁定且 idle 的演员）、普通 SAY/WAIT；最后可 DESPAWN_ACTOR（仅本事件临时演员），再 RESTORE_MAP_LEADER（按原顺序）。跨图及旗标提交前一次预检投影后的演员和领队冲突，不允许变更当前队伍、gaze、移动、分支或其他事务，失败不提交。默认 A1 只读契约不变。见 [隔离验证](f10-04a2b-guarded-scene-tail.md)。


### 条件对白的开发重放断言（F14.04B）

开发专用 storyReplay 中，`choice <id> <HIDDEN|DISABLED|SELECTED|ENABLED>` 断言当前 CHOICE 投影中指定稳定 ID 的状态，先推进到实际等待选项输入，不确认选项；`choose <id>` 仍仅确认可用 ID，`choose cancel` 取消。未知原始 ID、不可用确认以及状态不符都会报告断言失败。该断言不属于产品剧情指令，不允许直接修改标记、任务或变量，也不改变存档。

### 地图动态障碍与 SET_OBSTACLE（F20）

以下示例仅用于隔离内容。在静态可走的格上附加阻挡，每图最多 64 组，每组 1–64 个格，地图内 ID 和格不能重复。省略 obstacles 表示无组。

```properties
map.trial.obstacles=gate
map.trial.obstacle.gate.tiles=3,4;3,5
map.trial.obstacle.gate.flag=trial_gate_open
map.trial.obstacle.gate.blockedWhen=false
map.trial.event.open.action.1.type=SET_OBSTACLE
map.trial.event.open.action.1.obstacle=gate
map.trial.event.open.action.1.blocked=false
```

示例动作需放在已声明的 PLAYER 事件中，lock=ALL，顶层最后一条，之前只允许 SAY、WAIT、CONFIRM、PLAY_SOUND。blocked=false 开放，true 关闭，布尔值严格小写。旗标缺失视为 false，等于 blockedWhen 时阻挡，所以上例初始关闭，成功开放写入 true。blockedWhen=true 则初始开放，成功关闭写入 true。重复设置相同状态成功但不额外写入。

旗标全局专用，可供条件和对白读取。普通动作、分支、资源事务不得写入，也不能复用作变量、NPC 在场、成员资格、任务、物品、迁移或结局旗标。仅能操作本图组。禁止覆盖静态墙、默认出生格、NPC 与临时演员出生锚点、传送落点、定向门入口、章节入口、世界 NPC 通道和重定位保护格。交互目标可被阻挡，角色须从合法邻格操作。

已接受的移动先按调度规则稳定，关闭预检覆盖整组占用和预留。失败不部分关闭，失败和取消均保留 ONCE 重试资格。换图和同版读档从当前旗标重建阻挡，新局恢复默认。静态审查仅报告潜在通路，实时 scan 计入当前阻挡、实体和预留。剧情面板展示当前图的组状态，面对控制事件可查看本次地图加载的最近动作结果。

开发重放支持 `obstacle M01 trial BLOCKED` 或 `obstacle M01 trial OPEN`，按指定地图定义和当前旗标只读断言。用 `obstacleResult trial_gate SUCCESS` 或 `obstacleResult trial_gate FAILED` 检查当前地图本次加载仍保留的最近实际 SET_OBSTACLE 动作。确认前取消不产生动作结果，不能用事件结束代替动作结果。详见[详细设计](f20-dynamic-obstacles.md)。

## F23.07 开发工具中的风险检查

storyAudit 输出 STORY_BATTLE_RISK，剧情浏览器的复查页可定位事件。

| 代码 | 复查项 |
| --- | --- |
| SILVER_GATE | 直接余额条件与游戏余额区间无交集 |
| SILVER_COST | 支出超过直接条件允许的最大余额 |
| SILVER_BLOCKED | 满足直接条件的余额均无法完整领取 |
| SILVER_ROOM | 部分余额可能无法完整领取，查看可领取上限 |
| PHASE_LETHAL_ONLY | 正整数 HP 下无法满足，仅倒地时满足 |
| PHASE_ALREADY_MET | 同目标增援后下一阈值已满足，下一次行动后再判 |

这些提示不阻止加载。涉及主线写入时，检查替代入口、能否先支出和实际任务进度。when 分支未展开求解。

重放脚本中的 `forcedBattle ambush SKILL_PROBE_V1 8` 表示当前不可逃跑的 ambush 必须在 8 轮内取胜。轮数范围 1–1000，阶段确认不另占一轮。策略取 BattleSimulation.Policy，例如 BASIC_V1、SKILL_PROBE_V1、TACTICAL_V1。可紧跟 battlePhases、battleDelta 和 drain，再经 saveReload 进入下一场。TIMEOUT 表示预算耗尽，DEFEAT 表示实际战败。两者都不能单独证明所有玩家策略均失败。该指令只在开发重放中使用。

## F23.09 指定策略的战败重放

`forcedDefeat ambush SKILL_PROBE_V1 2 reinforce@1` 要求当前不可逃跑的 ambush 用指定策略在第 2 轮战败，且只在第 1 轮确认了 reinforce。轮次为 1–1000 的精确值，既是执行上限，也须与实际战败轮相同。阶段按确认顺序以英文逗号连接，无阶段写 `-`。策略和轮次计算与 forcedBattle 相同。

在进入遭遇前执行 retrySave。失败匹配后自动核对无奖励、确认回标题，此时只允许 mode、battlePhases、battleCauses 和 retryLoad，脚本须读档才能继续。可重新进入同一遭遇并用 forcedBattle 核对另一种策略。提前死亡、胜利、超时、阶段不符均使脚本失败。此指令仅用于开发重放，不写入剧情配置。

## F23.10 分轮行动后逃跑

`escapeAfter ambush SKILL_PROBE_V1,ITEM_PROBE_V1,SKILL_PROBE_V1` 表示在允许逃跑的 ambush 中，前三轮分别优先选技能、物品、技能，第 4 轮实际尝试逃跑。策略按合法命令选择，是否真正消耗物品须另用 `battleDelta FIGHT bag/herb -1` 等断言核对。

策略以英文逗号分隔，不含空格，允许 1–999 轮，禁止空项及 ESCAPE_PROBE_V1。阶段确认不占轮次。提前结束、逃跑失败均使重放失败。开场逃跑仍用 escape。可紧跟 battlePhases 和 battleDelta，差额从第一轮前开始计算。此指令仅供开发重放，不修改遭遇的逃跑概率。

## F23.14 定位遭遇配置错误

- `encounter.ambush.phases[1].id` 指向 ambush 的第二个后续阶段。ID 缺失、无效或重复时，按数组位置定位，下标从 0 开始，不含初始阵容。
- `encounter.ambush.phase.final_form.enemy.last.hp` 指向 final_form 阶段中 last 的 HP。JSON 要使用整数，不能把数字加引号。转换到引擎整数时还须在 32 位有符号范围内。
- trigger、cleanse 和 aiTarget 的非法枚举提示包含候选值。HP 阈值 percent 只能取 1–99，CLEAR 不配置目标或百分比。restoreHp 和 restoreMp 不能为负数。
- 出现 unknown threshold target 时，从初始阵容按顺序检查前一阶段是否已替换目标。修正后重新加载整个内容包并核对 battlePhases。

上述路径按规则 ID 或原数组位置定位。JSON 类型错误会带分类文件路径，核心规则错误使用扁平键。

## F23.15 战斗 ID 冲突排查

- 敌人不能使用主角或任意已定义同伴的 ID，即使同伴尚未入队。对照错误中的敌人路径与成长配置 hero.id 或 companions[0].id 等位置，数组下标从 0 开始。多场遭遇同时与名册冲突时，按遭遇 ID 排序报告首项。
- ADD 仍保留原阵容，若新敌人与已有敌人 ID 相同，检查 conflicts with 后面的原始位置。REPLACE 和 CLEAR 移除旧阵容后，新阵容可重新使用原敌人 ID。
- 阈值目标报 not introduced before this phase 时，检查拼写及定义顺序。报 removed by 时，检查提示中的替换或清场阶段，改为引用当前阵容中的敌人。加载检查只验证配置关系，不能保证实战中敌人仍然存活。

### F23.16 阶段原因与重放断言

待确认期间，调试面板显示 `Phase <阶段ID> cause=<原因>`。剧情重放可在 battle、forcedBattle、escape、escapeAfter 后用 `battleCauses reinforce=LETHAL,final_form=REMOVED` 按顺序核对。无切换写 `battleCauses -`。可穿插 battleDelta、battlePhases 和 drain。saveReload 等其他步骤终止相邻关系。此断言仅用于测试脚本。

| 原因 | 触发时的状态 |
| --- | --- |
| CLEAR | 配置为清场且敌方已无存活者 |
| THRESHOLD | 指定目标存活，HP 已达到或低于阈值 |
| LETHAL | 指定目标仍在战场名册中且已倒地 |
| REMOVED | 指定目标先前倒地并在增援时移除，下一次检查时已不在场 |

以当前阶段配置为准。指定目标倒地即使同时清场也记 LETHAL。REMOVED 不放宽对未定义目标和替换后失效引用的校验。

### F23.17 战败回标题后核对阶段

defeat 和 forcedDefeat 回标题后仍可读取本次战败的阶段与原因。可在 mode TITLE 前后重复核对。无阶段时两项都写 `-`。forcedDefeat 原有的精确轮次与阶段参数仍必填。示例取自隔离测试，未修改正式遭遇。

```text
retrySave
enter east_exit east_exit_locked
drain
forcedDefeat ambush BASIC_V1 4 reinforce@2,final_form@3
mode TITLE
battleCauses reinforce=THRESHOLD,final_form=LETHAL
battlePhases reinforce@2,final_form@3
retryLoad
```

标题下没有战斗结算快照，不能执行 battleDelta、drain 或存档。脚本必须执行 retryLoad，恢复后立即失去对旧阶段的读取权限。

### F23.18 强制战斗失败诊断

forcedBattle、forcedDefeat 的实际结果与预期不符，或战败轮次、阶段不符时，按确认顺序列出 phases 与 causes。before 和 terminal 按资源键升序列出战前与停止时的数值。terminal 取自确认结果之前，不含胜利奖励。TIMEOUT 仅表示到达模拟上限。指令参数不变。

### F23.20 重放中的阶段快照

在 battle、forcedBattle、escapeAfter、escape 后核对已确认阶段。BEFORE 为本轮行动、毒伤及到期处理完毕后，AFTER 为确认完成、下一轮行动前。两者均包含仍在场的倒地成员。

```text
phaseRoster reinforce AFTER bandit,char_a,zz_guard
phaseActor final_form BEFORE char_a 48 6 - -
phaseActor final_form AFTER char_a 48 7 - -
```

phaseRoster 依次填写阶段 ID、时点和按 ID 升序排列的完整名单。phaseActor 依次填写阶段 ID、时点、角色 ID、HP、MP、状态和属性修正。状态如 POISON,SEAL@4，修正如 down@3,up@5。各项按输出文本升序排列，英文逗号连接，无项目写 -。@ 后为绝对到期轮，无到期轮的状态仅写名称。修正核对技能 ID 和期限，不比较百分比。

可与 battlePhases、battleCauses、battleDelta、drain 连用。新战斗替换记录，saveReload 等其他步骤终止相邻关系。标题页仍只允许原有的阶段轮次和原因检查、mode 和 retryLoad。示例仅适用于隔离测试包。

### F24.03 单个演员交互的联合诊断

开发重放可写 `routeCheck 当前图事件ID 结果码 定位键`。须在可存档的稳定探索状态使用。只读输出 ROUTE_CHECK 和详情，结果码及定位键必须全部匹配。未知事件、参数错误、忙碌状态和断言失败会定位脚本行号。以下各行是[隔离实验](f24-route-diagnosis.md)在不同时间的示例。

```text
routeCheck trial_pay TASK_STAGE probe
routeCheck trial_pay INSUFFICIENT_MONEY 2.operation.1
routeCheck probe_east3 OBSTACLE trial
routeCheck probe_east3 CLEAR -
```

先检查重复策略和按配置顺序的条件，再检查当前地图上不经过自动触发区的交互邻格、分支优先级及末尾 RESOURCE_TRANSACTION。定位键如下。

| 结果码 | 定位键 |
| --- | --- |
| USED | 重复策略 |
| TASK_STAGE、TASK_STATE、FLAG | 对应任务或旗标 ID |
| CONDITION | 其他未满足条件的序号，从 1 开始 |
| OBSTACLE | 单独解除碰撞即可恢复通路的唯一障碍组 ID |
| SHADOWED | 占先的事件 ID |
| GUARD | 事务 expected 不匹配的旗标 ID，按 ID 排序 |
| INSUFFICIENT_MONEY、INSUFFICIENT_ITEM 等资源准备拒绝原因 | 如 2.operation.1，表示第 2 个动作的首个操作 |
| REPLAY | TRIGGER、UNKNOWN、ABSENT、SEPARATED、CROSSES_ENTER 或 BRANCH，需要实际重放 |
| CLEAR | 固定写 -，本次检查未发现阻断 |

首期面向单一 ACTOR 入口。CLEAR 不能保证后续演出、队伍变更、开关门或其他动作成功。应继续用 talk、drain、transaction、obstacleResult 和存读档核对实际结果。一次受阻也不代表整个任务无法完成。

### F25.02 指定站位、交互预览与实际分派

仅用于开发重放。在稳定、可存档的探索状态使用。坐标为当前地图的游戏格坐标，向上时 y 增大。运行[药铺完整脚本](../../engine-gdx/src/test/resources/f13/pharmacy-counter.story)可从第 04 个检查点重放接单、确认、采药、交付及读档。

```bash
./gradlew storyReplay --args="engine-gdx/src/test/resources/f13/pharmacy-counter.story"
```

下面是接单后回到药铺的一段。

```text
faceAt 11 8 UP
saveReload
frontCheck REGION q02_confirm,q02_deliver q02_confirm
dispatchHere q02_confirm:COMPLETED,q02_deliver:CANCELLED
flag q02_confirmed true
```

- `faceAt x y 方向` 使用原有通关寻路和实际方向输入走到玩家格，面向 UP、DOWN、LEFT 或 RIGHT。不会按交互键。目标格可以有演员，无法按指定朝向抵达时报告失败。
- `frontCheck 分派类型 候选列表 当前可用列表` 只读。按当前朝向取前方一格。存在匹配的演员分支时为 ACTOR，只预览首个合格演员事件。仅有区域候选时为 REGION，无候选为 NONE。候选按优先级降序、同级 ID 升序，每个事件只出现一次。可用列表再考虑重复限制、条件和演员优先。列表用逗号分隔，空列表写 `-`。输出 FRONT_CHECK 包括实际站位、目标、演员和两张列表。
- `dispatchHere 事件ID:终态,事件ID:终态` 从当前站位实际交互一次，沿用 drain 推进场景，按本次入队顺序核对每个执行编号的 COMPLETED、CANCELLED 或 FAILED。无入队写 `-`。区域候选中尚可重复的事件即使当前条件为假也能入队，执行前会重新检查，取消不消耗 ONCE。输出 DISPATCH_HERE。只适用于能在同一次地图加载内自动收尾的场景。跳图、中途进入战斗或商店、缺少必要跟踪记录都不能作为成功依据。需要手动选择分支的脚本继续用 talk、region 和 choose。

### F24.04 由事件详情查找内置重放

在仓库根目录运行 `./gradlew storyBrowser`，打开输出的 index.html。搜索事件 ID 或样例文件名，点击“选中命令”后复制到终端。也可以直接运行下列命令。

| 事件 | 命令 | 实际起点 |
| --- | --- | --- |
| M04/kite_tree | `./gradlew storyReplay --args="--example kite"` | 新局，首诊、夜谈、开启调查后接取纸鸢 |
| M05/warehouse_battle_both | `./gradlew storyReplay --args="--example warehouse-both"` | 先执行 full 路线生成临时档，再恢复检查点 08。药铺、码头均已调查 |

重放失败时，在对应样例下展开脚本，输入报错中的行号并点击“定位”。行号从 1 开始，包含注释和空行。脚本改动后请重新生成报告。页面只展示命令和内容，不启动进程，不访问玩家存档。

`--example` 只接受上表的两个名称，不可附加外置内容包路径。无参数仍运行纸鸢。自定义脚本仍用 `./gradlew storyReplay --args="my-route.story"`，可在脚本名后追加内容包目录。外置包和 F12.08 清理候选报告不展示内置样例。详见 [F24.04](f24-replay-examples.md)。

### F26.01 · 单次剧情转场重放

开发用 storyReplay 增加 `sceneTalk 演员ID 源事件ID 目标地图ID 接续事件ID COMPLETED或FAILED`。从稳定探索开始，走向演员、按一次交互并自动推进到下一稳定探索状态。例如从首诊和雨夜完成后的客栈开始运行以下片段。

```text
sceneTalk xuyan xuyan_interview M03 next_day_visit COMPLETED
flag child_revisited true
saveReload
party char_b true
```

最后一个参数是**目的接续**的预期终态。源事件必须完成转场，新旧加载编号必须不同，即使地图 ID 相同。核对源按键入队、成功转场及完成记录，再用新加载中的接续事实和执行编号核对入队及终态。允许源交互在按键当帧完成，也允许先有对白。只支持一次转场，缺失必要轨迹、未稳定、需要手选或进入战斗及商店的情况不能据此确认。发布前被拒绝仍停留在源图，使用 talk、drain 和状态断言，具体失败动作由运行时测试核实。原 dispatchHere 仍限同次加载。
