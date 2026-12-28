# F14 · 剧情条件、整数变量与存档设计

## 当前决策 · 0.0.1 前存档策略

**2026-12-28 用户重新确认：0.0.1 发布前暂不考虑跨版本存档兼容。** 此决策优先于历次交接、F11/F13/F14 的旧兼容性设计与门禁表述。新功能不以读取历史开发档、旧版互读、迁移方案或跨版本兼容专项回归为前置条件；必要时允许有意调整存档结构，记录变更及旧开发档可能不可读，不为旧格式额外引入兼容层。已有代码、测试、历史验收证据先保留，不主动删除或跳过既有测试；如未来有意改变格式，须明确相应测试契约变化并验证当前版本正常存读档、数据完整性、损坏档处理。剧情内容、外置配置、同版本行为和 CI/Ruleset 门禁不因此放宽。首次正式发布前另行评估正式存档兼容策略。

2026-12-27 · 首批工程验收完成，范围和证据见 §8。承接 [F12 剧情编排](f12-story-authoring.md)、[F13 工程验收](f13-story-verification.md)。现行语法以[引擎剧情指令参考手册](engine-instruction-reference.md)为准。示例仅供隔离测试。01B 支持 when，02B / 05B 接入整数变量。

## 1. 要解决的两个编写问题

1. 同一件物品可能在主角身上，也可能在共享背包。作者希望两种情况都能触发同一事件，同时要求同伴在队、指定剧情尚未完成。复制两个事件会产生两个完成键，也会使优先级和后续维护变复杂。
2. 一个 NPC 根据已完成的交谈次数切换台词。作者需要有限范围的整数、比较和安全的加减操作。换图、存读档后计数应延续。打开提示、阅读调试面板、取消交谈不能增加次数。

首批范围为 F14.01 条件组合、F14.02 整数变量、F14.05 持久化及对应的 F14.06 自动化验证。F14.03 更多角色、任务条件与 F14.04 条件化选项留作独立增量。声望、好感、门派和武学只是潜在用途，本次不确定其数值、奖励或玩法。

**保持基线。** [main 6a051cf9](https://github.com/valuetodays/rpg-next/commit/6a051cf9dafe773002e9e3cc985502ecd142f583) 对应 [Main #736 DOCS](https://github.com/valuetodays/rpg-next/actions/runs/52124328840)。代码基线 [Main #734 FULL](https://github.com/valuetodays/rpg-next/actions/runs/52123477521) 实测 144 份 XML、671/671。正式 v22、综合版 chapter-01-integrated-01、SaveFile v4、5 类触发器、11 个条件关键字及 39 个动作关键字维持现状。F12.08 继续隔离。

## 2. 作者怎么写

### 2.1 条件组合

保留每个事件原有必填的 `conditions`。新增可选的 `when`，两者同时声明时，最终条件为原有条件全部成立且整条 when 成立。只用表达式时仍保留空的 conditions 行。下面两行是同一事件的条件片段。

```properties
map.M01.event.practice.conditions=PARTY_HAS:char_b;FLAG_FALSE:practice_done
map.M01.event.practice.when=(ifequip sword OR ifitem sword) AND NOT FLAG_TRUE:lesson_closed
```

这里的 sword 是现有装备 ID。示意标记需由测试内容声明来源。主角换领队后，ifequip 仍检查永久主角。若剑只穿在同伴身上且背包没有副本，两项均为假。两项都为真也只产生一个候选、一次执行和一个原事件完成键。

### 2.2 可重放的计数示例

在临时章节脚本中声明变量，向已有 map.M01.events 列表**追加** practice_visit，保留周师傅现有日常兜底。示例的优先级只用于夹具。测试初始状态应排除其他优先剧情干扰。

```properties
variables=practice_visits
variable.practice_visits.initial=0
variable.practice_visits.min=0
variable.practice_visits.max=2

map.M01.event.practice_visit.triggers=ACTOR:zhou
map.M01.event.practice_visit.conditions=
map.M01.event.practice_visit.when=ifvar practice_visits < 2
map.M01.event.practice_visit.actions=3
map.M01.event.practice_visit.action.1.type=SAY
map.M01.event.practice_visit.action.1.speaker=周师傅
map.M01.event.practice_visit.action.1.text=今天也来练手吗？
map.M01.event.practice_visit.action.2.type=CONFIRM
map.M01.event.practice_visit.action.2.prompt=记下这次练习吗？
map.M01.event.practice_visit.action.3.type=ADD_VAR
map.M01.event.practice_visit.action.3.id=practice_visits
map.M01.event.practice_visit.action.3.value=1
map.M01.event.practice_visit.repeat=REPEATABLE
map.M01.event.practice_visit.priority=200
map.M01.event.practice_visit.lock=ALL
```

| 实际输入 | 计数 | 对后续的影响 |
| --- | ---: | --- |
| 新游戏，反复开关提示或调试面板 | 0 | 可以练习 |
| 与周师傅交谈并取消 | 0 | 原事件可以重试 |
| 再次交谈并确认 | 1 | 当前触发事实结束，不立即重入 |
| 切图、存盘、重建会话并读回 | 1 | 仍可练习一次 |
| 第二次确认 | 2 | 下次交互跳过练习事件 |
| 第三次交互 | 2 | 选择下一条符合条件的分支，不能再次加一 |

## 3. F14.01 · 解析和判定

### 3.1 语法和兼容

现行 [ContentLoader](../../engine-core/src/main/java/com/valuetodays/rpgnext/core/content/ContentLoader.java) 以首个等号拆分严格的 UTF-8 行式配置。v22 有 131 个事件，其中 39 个 conditions 为空，25 个包含 REGION。旧分号列表、空值、大小写别名及解析错误行为保持不变，不把已有 ID 中的文本当运算符。

```ebnf
expression = conjunction { "OR" conjunction }
conjunction = unary { "AND" unary }
unary = "NOT" unary | "(" expression ")" | atom
atom = existingCondition | variableComparison
variableComparison = "ifvar" id comparator integer
comparator = "==" | "!=" | "<" | "<=" | ">" | ">="
```

- 优先级由高到低为括号、NOT、AND、OR。同级按书写顺序。二元逻辑关键字必须是独立大写词，左右用空白分隔。NOT 后接空白或左括号。括号内外可留空白。ifvar 的四段用空白分隔。整数采用十进制，可带前置负号。单个等号不作比较。
- 原子沿用现有事件条件，包括 `ifequip sword`、`IFITEM:sword`、`ITEM_AT_LEAST:herb:2`。when 不接受分号、赋值、函数调用、脚本、算术和隐式拼接。保留旧 conditions 的分号 AND。首批 ifvar 只用于 when。
- 未写 when 等价于无附加约束。显式空串、空括号、悬空运算符、多余 token、未知关键字和无效引用均拒绝。报错含文件、地图、事件、键、表达式内从 1 起的列和原因。
- 建议首版限制为每条 when 最多 4096 个字符、256 个语法树节点、32 层括号与连续 NOT 嵌套。解析下降前检查深度，覆盖边界及超限。加载时构建不可变表达式树，运行期间复用，禁止逐帧解析或展开全部真值组合。
- 范围仅限事件的触发资格。NPC 在场、地图物件、环境、任务、队伍入离条件及 COMMIT_FLAGS 的 expected/updates 继续使用各自原有契约。保留无条件、可重复、无副作用的 NPC 兜底。任何带 when 的事件都不能充当兜底或无条件章节开场，即使该表达式恒真。

### 3.2 三种判定结果

[EventMatcher](../../engine-core/src/main/java/com/valuetodays/rpgnext/core/event/EventMatcher.java) 目前分完整位置判定和忽略空间条件的预筛。增加 NOT 后，缺失的装备上下文若先返回 false 再取反，就会错误放行。内部区分真、假和未知，诊断保留未知原因。

| 输入 | AND | OR |
| --- | --- | --- |
| 真、真 | 真 | 真 |
| 真、假 | 假 | 真 |
| 假、假 | 假 | 假 |
| 真、未知 | 未知 | 真 |
| 假、未知 | 假 | 未知 |
| 未知、未知 | 未知 | 未知 |

NOT 交换真假，未知仍为未知。AND 遇假、OR 遇真可短路，但加载时必须遍历每个分支校验资源。缺省布尔标记沿用 false，合法的空背包数量为 0，缺少整个资源上下文则为未知。未声明的变量在加载时失败，不回退为零。

- 完整判定只允许结果为真。实际执行、面前可交互提示和调试预览使用同一求值器。空间叶子读取触发者已提交的位置。缺失所需位置不能靠 NOT 获得资格。
- 仅进行可达性搜索或提示预筛时，将暂不评估的 REGION 作为空间未知，允许保留可能符合的候选，再用真实或明确投影的站位做完整判定。静态候选不能直接标为可执行。资源缺失也不能作为空间待定显示为就绪。
- 继续要求战斗 ENTER 事件在旧 conditions 顶层具有对应的正向 REGION。不得用 OR 的某一支或反向条件绕开这个结构约束。原有区域提示投影、触发优先级、触发资格、重复策略和锁不变。
- [EventScheduler](../../engine-core/src/main/java/com/valuetodays/rpgnext/core/event/EventScheduler.java) 接收一次 NPC 交互只取首个合格分支。执行前重新检查，失效则取消，不能改选第二个 NPC 分支。普通区域队列保留原顺序，每项执行前按最新状态判断。跨图续接预检和到达后复查都必须携带同一会话的变量上下文。

## 4. F14.02 · 整数变量和提交边界

### 4.1 声明与所有权

| 项目 | 首版设计 |
| --- | --- |
| 定义 | 章节脚本顶层可选 variables 列表，逗号分隔。每个 ID 必须声明 initial、min、max。旧包未给列表时为无变量。 |
| ID | 建议使用 `[a-z][a-z0-9_]{0,63}`，同一内容包唯一，采用稳定的业务名。列表内重复、孤立定义、缺字段以及同名布尔标记冲突均报错。 |
| 类型 | 有符号 32 位整数，闭区间 min ≤ initial ≤ max。上限 4096 个变量，沿用现有存档集合数量限制。单项上下限、声明数量和文件总大小分别校验。 |
| 生命周期 | 当前新游戏会话独立。换图、战后、切换领队不重置。再次新游戏使用声明初值，读档从原档重建。无进程全局、账号或地图局部变量。 |
| 读取 | ifvar 支持六种比较。合法但落在声明区间外的比较阈值由审查工具提示恒真或恒假，禁止将越界写入裁剪成合法值。 |

静态定义随章节目录加载，运行值由 [GameProgress](../../engine-core/src/main/java/com/valuetodays/rpgnext/core/event/GameProgress.java) 持有。新游戏、读档、地图切换都从同一份只读定义取得约束。求值读取同一时点的不可变值快照，重复读取不得修改状态或触发事件。正式引擎不依赖调试工具、第一章 ID 或某个具体角色的中文名。

### 4.2 写入动作

沿用 action.N.type、action.N.id、action.N.value。三个动作使用同一检查和提交流程。

| type | value | 候选值 |
| --- | --- | --- |
| SET_VAR | 声明范围内整数 | 直接赋值 |
| ADD_VAR | 0 到 2147483647 的增量 | 当前值加增量 |
| SUB_VAR | 0 到 2147483647 的减量 | 当前值减减量 |

1. 校验 ID 和操作数。先用更宽的整数计算，再校验 32 位范围及变量声明区间。不允许溢出回绕、自动饱和或未声明变量的隐式创建。
2. 首版每个写变量事件只有一个写动作，放在顶层最后一步。PLAYER 触发、ALL 锁。前面可有 SAY、WAIT、PLAY_SOUND、CONFIRM。与其他持久写入、战斗、切图、并行、选择子动作不混排。这个约束保证一次失败不需要回滚已发放的奖励，后续如需联合结算再单独设计。
3. 执行到最后一步按最新值计算，先校验再提交。变量变更与 ONCE 或 ONCE_PER_MAP_LOAD 完成记录在同一同步完成路径内生效。二者之间不开放输入、快照、其他事件调度或可能失败的业务回调。对话取消、资格失效、关闭队列、写入越界均保留原值与原完成集合，解锁并记录 CANCELLED 或 FAILED 及原因。
4. 成功的同值 SET、加减 0 也消耗该次正常完成资格。REPEATABLE 可以在新的交互事实中再次执行。重复渲染、读档、查询提示和重放旧回执不得再次写值。只在稳定边界保存，不能把正在等待确认的事件序号持久化。

## 5. F14.05 · 存档和回退

### 5.1 兼容策略

[SaveFile](../../engine-core/src/main/java/com/valuetodays/rpgnext/core/content/SaveFile.java) 在 F14 之前只接受 v4，拒绝尾部多余字节。F14.05A 起支持读取 v4、v5，按变量表是否为空选择写出版本。无变量的 v22 保持 v4 原字节布局。

| 输入与目标 | 行为 | 再保存 |
| --- | --- | --- |
| v4 → 无变量包 | 沿用当前恢复检查 | v4 |
| v4 → 新增变量包 | 旧剧情、队伍、地图先校验，变量按声明初值补齐 | v5，保留 v4 原件用于回退 |
| v5 → 同定义包 | 逐个 ID 还原，含等于初值的项 | v5 |
| v5 → 只新增变量的包 | 已存 ID 使用存档值，新增 ID 使用目标初值 | v5 |
| v5 → 删除或改名某个已存 ID 的包 | 明确拒绝，列出未知 ID，禁止丢弃状态 | 不写入 |
| v5 → 收窄范围的包 | 所有已存值仍在新范围内才允许恢复 | 成功时 v5 |
| v5 → 无变量 v22 或旧引擎 | 分别因未声明变量或不支持版本而拒绝 | 用升级前保留的 v4 档回退 |

这套规则只描述变量兼容性。原有地图、角色、任务、队伍、装备和完成键检查仍须全部通过。F13 的七组回归均使用无变量内容，不能作为 v5 通过的证据。开发期不承担任意历史档永久迁移。

### 5.2 数据布局与恢复顺序

- 旧包声明为空时，Snapshot 的变量表为空。声明非空时，运行快照必须携带所有值，包括初值和零值，不能凭“是否曾修改”选择编码。v5 沿用原魔数，版本字段为 5。现有 v4 正文字段顺序保持，在 leaderScopes 后、完整性摘要前追加正整数 count 和按 ID 字典序排列的 count 个 `writeUTF(id)`、`writeInt(value)`。摘要覆盖头、版本和完整正文。
- 读取先检查现有 1 MiB 文件上限和摘要，再按版本分派。拒绝未知版本、空的 v5 表、负数或超量计数、非法或重复 ID、截断及尾随字节。反序列化负责结构合法，目标内容负责引用、初值和范围。v5 中未记录的声明按新增处理，不能只凭存档判断该声明首次出现的历史版本。
- [RuntimeCoordinator.Snapshot](../../engine-core/src/main/java/com/valuetodays/rpgnext/core/event/RuntimeCoordinator.java) 增加不可变变量表。特别核对 [StaticNpcRelocations.normalize](../../engine-core/src/main/java/com/valuetodays/rpgnext/core/content/StaticNpcRelocations.java) 以及 [GameSession.restore](../../engine-core/src/main/java/com/valuetodays/rpgnext/core/content/GameSession.java) 的任务标记迁移，两处都会重建快照。旧构造入口可委托空表，复制已有快照时必须显式透传变量。
- 在候选会话完成迁移、声明合并、原有恢复检查和变量恢复后再整体替换。失败时活动会话、手动槽及原始档字节完全不变。读档本身不写盘，升级首次写 v5 使用独立槽或先保留可验证的 v4 原件。保留原临时文件和原子替换写法。无可用回退副本时不得自动覆盖唯一的旧档。

## 6. 内容工具与旧包约束

| 接入点 | 需要保持的契约 |
| --- | --- |
| 加载与定义 | 复用旧叶子解析和引用校验。可将 when 作为一个组合条件加入原有顶层 AND 列表，保持旧事件结构和顺序。遍历所有叶子检查物品、装备、队员、区域、变量引用。禁止条件组合绕过 NPC 兜底、战斗、章节入口及事件安全检查。 |
| 运行时 | 完整位置判定、非空间预筛、交互投影、任务和战斗等标记、续接、调度均接入共享规则。无条件的旧事件仍按原策略运行。 |
| storyAudit / StoryIndex | 区分“所有分支要求”和“任一分支可能要求”。例如 `A OR NOT A` 不应触发同一合取中的标记冲突。保留分组、取反、变量读写来源及初值，不把计数器自增直接判作死循环。 |
| storyBrowser / V 面板 | 按树展示每个分支的实际值、阈值、未知原因及短路位置。V 的只读查询不提交写入。未访问的分支标记为未求值，不能误报为失败。 |
| storyDiff / storyCompatibility | 列出变量新增、删除、范围和初值变化。区分“可能影响旧档”和“给定档已验证”。保留 F13 全部 70 次原有读档对照，再加真实变量包矩阵。 |
| storyReplay | 增加只读断言 `var practice_visits 1`。由事件获得目标值，不提供直接写入指令。用隔离包的真实输入完成两次确认、一次取消和存读。 |
| 指令手册与测试 | 代码落地时同步更新 [InstructionReferenceTest](../../engine-gdx/src/test/java/com/valuetodays/rpgnext/gdx/InstructionReferenceTest.java) 和手册。当前测试按 ContentLoader 源文件区段匹配 token。拆出解析器时保留旧关键字全量比对，另测表达式运算符和新动作，不能只改总数。 |

## 7. 可独立合并的研发顺序

| 顺序 | 增量 | 关键验收 |
| --- | --- | --- |
| 1 · F14.01A | 旧条件组合、语法树和纯求值 | 旧分号和两个空格别名，优先级、括号、短路、未知取反，错误定位和复杂度上限。未实现变量时拒绝 ifvar。 |
| 2 · F14.01B | 触发、标记、预览和工具贯通 | 以隔离 NPC 验证主角穿戴、仅背包、仅同伴、两者都有、两者都无。验证 OR 分支同时成立也只完成一次。验证区域队列后项看到最新状态。 |
| 3 · F14.02A | 变量定义、比较和运算内核 | 纯模型先行，正负数、上下界、整数溢出、同值操作、重复与未知 ID。尚未具备读写闭环时不对外开放可保存的变量内容。 |
| 4 · F14.05A | v4/v5 编解码和快照透传 | 先冻结当前引擎生成的可复现 v4 测试样本。核对旧档字节、排序稳定、零值、截断、重复、未知版本、上限、校验失败和回退。构造结构错误档时同步生成合法摘要，确保实际走到目标检查。 |
| 5 · F14.02B / 05B | 接入外置声明、ifvar、三个写动作和加载恢复 | 临时包从新局走 0→取消→0→确认→1→换图读档→1→确认→2。另测 ONCE、每图一次、失败重试、重复排队、读档不重发、跨版本新增与删除。 |
| 6 · F14.06 | 工具回归和统一交接 | 对照原 8 条通关、8 个片段、112/131 与候选 112/128 的逐项来源，保留 F13 存档矩阵、Chrome DOM、JAR 隔离、安装更新及回退证据。新样本与正式覆盖分开统计。 |

以上为计划验收，实际证据分批记录。每个增量按原 Ruleset 走 PR，核对 base、head、预合并 SHA、plan、审计 errors、required build 和实际 main push。工程 FULL 逐份核验 XML 和旧测试标识，纯文档 DOCS 不新增测试结论。小功能无需逐项人工试玩。

不修改正式剧情、数值、高清母稿或历史美术候选，不关闭未验收反馈。交易与当铺、村西出口、轻功加速、第二章、正式美术迁移和 RC2 继续暂缓。

### F14.01A · 组合条件解析与纯求值

抽取旧条件解码器，增加不可变表达式树、三值短路求值和全叶子遍历。覆盖优先级、别名、非法输入、列号、深度与数量边界。只在内核测试使用，外置 when 留至 01B，ifvar 继续拒绝。

### F14.01B · 事件、提示与内容工具

01A 已通过 #739 / #740 FULL 各 677/677。when 接入事件、投影和预览，调试 V 展示短路原因，剧情索引区分必需和可选依赖。新增隔离 NPC、队列复查和固定 v4 字节样本。后续先做变量模型和编解码。

[PR #260](https://github.com/valuetodays/rpg-next/pull/260)，base 9b705bac，head acb86a4d，预合并 fc40f86f，PR CI [#739](https://github.com/valuetodays/rpg-next/actions/runs/52127673070)，main f377ee49，Main CI [#740](https://github.com/valuetodays/rpg-next/actions/runs/52128330177)。两轮 FULL，审计 errors 为空，各 145 份 XML、677/677，无失败、错误、跳过，保留前轮全部测试。托管桌面 BLOCKED_ENVIRONMENT。

### F14.02A / 05A · 整数模型与存档编解码

01B 已通过 PR #742、Main #743 FULL 各 685/685，旧版写入器产出的固定 v4 样本已核对。新增整数声明模型、比较、范围校验和按变量表选用 v4 或 v5 的存档读写。无变量包继续使用原存档。尚未开放变量脚本。

[PR #261](https://github.com/valuetodays/rpg-next/pull/261)，base f377ee49，head 8f1c80ec，预合并 92bf82d5，PR CI [#742](https://github.com/valuetodays/rpg-next/actions/runs/52129679625)，main 7656aafc，Main CI [#743](https://github.com/valuetodays/rpg-next/actions/runs/52130353039)。两轮 FULL，审计 errors 为空，各 147 份 XML、685/685，无失败、错误、跳过，保留前轮全部测试。托管桌面 BLOCKED_ENVIRONMENT。

#741 的同伴装备夹具尝试让 char_b 穿戴仅限 char_a 的青锋剑，触发 Incompatible equipment。修正仅在内存夹具里开放第二个穿戴者。正式物品表保持原状。新增的固定 v4 样本先在没有新编解码逻辑的 01B 核对了原始字节和摘要。

变量模型先校验初值、闭区间和 ID，运行值为会话独立的不可变表。写入 v5 的顺序跟随 ID，零值也保留。读档先在候选会话验证全部旧值，再填充新增 ID。桌面端变量包单独使用 manual-v5.sav 和 auto-v5.sav。仅当对应 v5 槽不存在时允许读取同类 v4，旧档不覆盖。测试用有效摘要的异常文件检验结构校验，并核对 NPC 迁移前后的变量传递。

### F14.02B / 05B / 06 · 外置变量、持久化与回归

02A / 05A 已通过 PR #744、Main #745 FULL 各 695/695。外置章节接入 ifvar 与 SET_VAR、ADD_VAR、SUB_VAR，工具支持比较、诊断和只读重放。真实交互和存档迁移仅用隔离测试包。

[PR #262](https://github.com/valuetodays/rpg-next/pull/262)，base 7656aafc，head 21e5dd74，预合并 db79a6e9，PR CI [#744](https://github.com/valuetodays/rpg-next/actions/runs/52131109827)，main 18d639d9，Main CI [#745](https://github.com/valuetodays/rpg-next/actions/runs/52131635342)。两轮 FULL，审计 errors 为空，各 149 份 XML、695/695，无失败、错误、跳过，保留前轮全部测试。托管桌面 BLOCKED_ENVIRONMENT。

变量表由章节地图内容声明。所有条件和动作先校验引用，重复 ID、同名标记、未知变量、非法操作数和不安全的动作组合在加载期拒绝。NPC 交互入队、事件开始和最终变量写入前各自读取最新值。区域候选仍在执行时核对条件。取消、失去资格和算术失败不计为完成。旧版指令、v22 文件以及 F12.08 候选不变。

验证入口如下。各命令从仓库根目录独立执行。

- `./gradlew :engine-core:test :engine-gdx:test` 覆盖运行时与磁盘往返。VariableStoryTest 在内存副本新增周师傅计数练习，执行交谈、取消、确认、进出客栈、存读、再次确认和兜底。脚本不会写入正式包。
- `./gradlew :engine-gdx:storyCompatibility` 保留 F13 七组十档对照，并检查 v4 升级、初值变化、增加和删除 ID、缩小范围及旧会话不变。
- `./gradlew :engine-gdx:storyReplay --args="practice.story trial-pack"` 使用作者自己的 UTF-8 断言脚本和外置目录。省略第二个参数时仍然使用内置内容。只读断言 var 不写变量。
- storyDiff 报告声明新增、删除、初值和范围变更。storyAudit 识别恒真与恒假比较。storyBrowser 列出变量来源和声明范围。V 展示实际值、阈值与短路。计数依赖本身不判为循环。

## 8. F14.01 / 02 / 05 / 06 · 工程验收完成

工程基线 97ce12c5，PR #263 的 CI #746 与 Main #747 FULL 各 706/706，审计无错误。when、ifvar 与三种变量写入已接入，旧包 v4 保留，变量包用独立 v5 槽。F14.03 和 04 尚未实施，F12.08 仍隔离。

### 8.1 逐次核验

下面列出合并所用的提交与对应 main push。每行的 XML 文件数与测试数是每轮实测值，PR 和主线未相加。

| PR | base | head / 预合并 | PR CI | main | Main CI | XML | Core + GDX |
| --- | --- | --- | --- | --- | --- | ---: | --- |
| [#260](https://github.com/valuetodays/rpg-next/pull/260) | 9b705bac | acb86a4d / fc40f86f | [#739](https://github.com/valuetodays/rpg-next/actions/runs/52127673070) | f377ee49 | [#740](https://github.com/valuetodays/rpg-next/actions/runs/52128330177) | 145 | 276 + 401 = 677 |
| [#261](https://github.com/valuetodays/rpg-next/pull/261) | f377ee49 | 8f1c80ec / 92bf82d5 | [#742](https://github.com/valuetodays/rpg-next/actions/runs/52129679625) | 7656aafc | [#743](https://github.com/valuetodays/rpg-next/actions/runs/52130353039) | 147 | 280 + 405 = 685 |
| [#262](https://github.com/valuetodays/rpg-next/pull/262) | 7656aafc | 21e5dd74 / db79a6e9 | [#744](https://github.com/valuetodays/rpg-next/actions/runs/52131109827) | 18d639d9 | [#745](https://github.com/valuetodays/rpg-next/actions/runs/52131635342) | 149 | 290 + 405 = 695 |
| [#263](https://github.com/valuetodays/rpg-next/pull/263) | 18d639d9 | 886d747a / d0239604 | [#746](https://github.com/valuetodays/rpg-next/actions/runs/52132270117) | 97ce12c5 | [#747](https://github.com/valuetodays/rpg-next/actions/runs/52132921146) | 150 | 295 + 411 = 706 |

以上八轮均为 FULL，核对了 plan 和 audit 中的事件、base、head、checkout、文件列表和执行模式。审计 errors 为空，required build 成功。按测试类与方法名逐项核对 XML，PR 与对应主线用例集合一致，零失败、错误、跳过。相对 #734 的 671 项新增 35 项，未移除旧项。另有 [#741](https://github.com/valuetodays/rpg-next/actions/runs/52129023820) 的同伴穿戴夹具失败，原因和修正见 01B，未作为合并依据。

### 8.2 主线实测

- 代码提交 [97ce12c5](https://github.com/valuetodays/rpg-next/commit/97ce12c57ed8ffd1976c34a1d619242f4ec9ed70)。周师傅隔离场景共 22 步。取消保持 0，第一次确认到 1，进客栈、磁盘读档和返回后为 1，第二次确认到 2，第三次交谈进入日常分支，读档仍为 2。另有赋值、减法、越界失败后重试及 ONCE 和 ONCE_PER_MAP_LOAD 用例。
- v4 固定样本逐字节一致。变量包首次从 v4 恢复，再存 v5 后原档保持不变。初值变化未覆盖显式零值。新增 ID 取声明初值，删除已有 ID 或旧值越过新范围时拒绝，原会话可继续使用。F13 七组共 70 个存档对照仍通过。
- 8 条路线、8 个片段。正式 v22 覆盖 112/131，F12.08 候选 112/128。正式版和综合版索引各 131 个事件、255 条依赖、13 条审查提示。候选仍有 10 条提示、4 项可达性风险。综合版未改，候选对照仍显示绑定 361→360，19 个事件的 90 条双人演出提示保持一致。
- Chrome DOM、调试隔离、桌面分发安装、JAR 及原生启动器的内容更新与回退均通过。托管图形检查结果为 BLOCKED_ENVIRONMENT，未替代玩家实机验收。从设计基线 9b705bac 到工程基线仅变更 Java 和 Markdown，未改正式资源、CI、Ruleset 或发布物，未关闭反馈 Issue。


## 9. F14.03 / 04 / 06 · 第二批详细实施设计（2026-12-28）

用户授权连续实施，先记录设计，再按顺序通过独立 PR 验收。基线 main `ef42db181ee05a122c5a5bfdaa6994e3a0ba97a7`（#264，Main #749 DOCS success）；最近工程 #747 FULL 706/706、150 XML，详见 §8。正式 v22、综合版 01、候选 F12.08 相互隔离。此节是计划，不宣称功能已经实现。

### 9.1 F14.03 · 复用现有状态，不创建新的业务状态

源码核查：CharacterState 已提供 level()、hp()、statuses()；仅 POISON 是当前允许的持久异常，战斗内临时异常不进入地图剧情。GameSession 已有 activeParty、角色状态表和当前地图领队；StoryJournal.Task.view(flags) 已从同一标记表导出 NOT_STARTED、ACTIVE、COMPLETE 和当前目标。PARTY_HAS/PARTY_LACKS 已实现，禁止重复增加别名。战斗排除名单仅属于单次战斗，不建永久参战开关。

新增只读原子（沿用旧 conditions 和 when 的通用叶子解析）：

| 条件 | 含义 |
| --- | --- |
| CHARACTER_LEVEL_AT_LEAST:char_a:3 / CHARACTER_LEVEL_BELOW:char_a:3 | 指定在队角色的实际等级，与正整数比较 |
| CHARACTER_ALIVE:char_a / CHARACTER_FALLEN:char_a | HP > 0 / HP = 0 |
| CHARACTER_STATUS:char_a:POISON | 指定在队角色持久异常；首版只接受 POISON |
| LEADER_IS:char_a | 当前有效地图领队，含作用域和永久主角回退 |
| TASK_STATE:task_id:ACTIVE | NOT_STARTED、ACTIVE、COMPLETE 三种既有状态 |
| TASK_STAGE:task_id:2 | ACTIVE 且当前待完成步骤为 2；从 1 开始，不以目标文字作为 ID |

角色 ID 必须属于当前内容定义；已知角色未在队时，角色状态叶子为 UNKNOWN（NOT 不能将缺席变成满足生命、等级或异常要求）；PARTY_LACKS 用来判断缺席。领队条件是对当前有效领队的直接比较。任务 ID 和阶段范围在加载时检查；阶段直接使用 StoryJournal 的有序步骤与已完成标记，不增加第二套状态，不改变任务迁移、存档版本或字节。任务已完成/未开始时阶段匹配为 FALSE。缺少完整上下文为 UNKNOWN，不把缺失数据当成等级 0、死亡或未开始。地图域只读，不查询战斗内部。

扩充 EventMatcher.Resources 的不可变上下文，旧构造入口保留未知语义；GameSession 每次获取真实名单、角色和领队投影，任务条件使用同一求值时点的 flags 和现有 journal 定义。特别核对 RuntimeCoordinator 预检、EventScheduler 入队/执行、任务标记投影、只读预览及读档恢复，不依赖正式 char_a 等具体 ID。完整引用校验遍历短路和 NOT 内部，任务定义关联在章节日志可用之后检查。任务读依赖展开到 startFlag 和有序 doneFlag，作为可能依赖而非所有标记必为真；角色读依赖列出 ID，不能伪造角色状态的写入来源。审查、浏览器、V、重放沿用共享求值及只读诊断。

### 9.2 F14.04 · 条件化对白

现行 CHOICE 2..4 个稳定 ID、单层、每项 1..16 个 SAY/WAIT/SET_FLAG 子动作。保留这些约束，不开启嵌套、奖励、变量写入、转图、战斗或其他副作用组合。为每项增加可选 when（共享 F14 表达式语法，禁止 REGION，允许非空间叶子、组合和变量）、unavailable=HIDE 或 DISABLE（默认 HIDE）、reason（DISABLE 时必须提供单行可显示原因）；CHOICE 可选 default=<option id>，缺省首个可用选项。未知同假一样不可选，但开发诊断明确列出 UNKNOWN。

```properties
# 在隔离内容已有 CHOICE 片段内追加，示例 ID 须由实际包定义
action.2.option.1.when=PARTY_HAS:char_b AND (ifequip sword OR ifitem sword)
action.2.option.1.unavailable=DISABLE
action.2.option.1.reason=需要同伴在队并持有指定装备
action.2.option.2.when=ifvar practice_visits >= 1 OR TASK_STATE:practice:COMPLETE
action.2.option.2.unavailable=HIDE
action.2.default=leave
```

- 没写 when 的原有选项保持原样。隐藏项不显示、不占行、不消耗选择索引；不可选项显示灰色、附原因、不能执行。仅可用项可获得键盘焦点，支持首尾循环。默认 ID 必须存在，但运行时不满足则回退至首个可用，不自动确认。不改变取消行为。
- 进入提示时根据此刻状态计算显示投影，确认时以最新状态重新验证稳定 ID。不可将过滤后的索引误用于原始列表。状态变化时重新计算：如果原选择不可用，停留提示并重新选中默认或首个可用，禁止本次确认自动执行其他项。只扩展确认项的子动作；未确认/取消不写该项标记。
- 条件化 CHOICE 应包含至少一个无条件可用兜底项，加载时拒绝无兜底或非法默认/原因配置；即使异常运行时无可用项，也必须明确取消/失败并释放锁，不计完成、不执行选项子动作。与旧 CHOICE 一样仅允许安全的顶层前置呈现，不能承诺撤销已经提交的无关副作用。
- 提示绘制和重放共用运行时投影：不可用提示须可读且不截断，旧对白布局保持不变；V 浏览事务无写操作。剧情浏览器显示原始 ID、条件、默认、隐藏/禁用策略与原因。事件索引把选项读取标作分支依赖而非事件准入必需条件。审查不能把互斥选项的条件或写入直接合并为冲突。所有选项引用在加载时校验，包括永远隐藏的项。重放选择以稳定 ID 操作，对不可用 ID 给出明确断言失败。

### 9.3 分批门禁

| 增量 | 自动化验收 |
| --- | --- |
| F14.03A | 纯模型、解析、三值逻辑、旧 Resources 构造兼容、等级边界、倒地/复活、POISON、领队、任务 3 状态和阶段；非法角色/任务/阶段/异常拒绝。 |
| F14.03B | 真实 GameSession、调度/标记/预览、引用校验、依赖及审查、只读重放；用隔离包验证换领队、离队、战后/恢复、任务推进、存读档后的条件。 |
| F14.04A | CHOICE 模型、解析与引用、稳定 ID 投影、隐藏/禁用/default/兜底、失效确认/取消及子动作互斥；旧构造和外置对白兼容。 |
| F14.04B | GDX 显示和输入、浏览器/V/索引/审查、重放；隔离真实交互覆盖条件变化和取消/重进，不改正式内容。 |
| F14.06 | 两轮 FULL 实际 XML/audit、核对原 706 测试标识均保留；正式 8 路线+8 片段及 112/131，候选 112/128；原 v4 固定字节、v5 和 F13 70 档矩阵，Chrome DOM、产品 JAR 隔离、安装更新与回退；新覆盖单列。 |

按精确 PR base/head/预合并、plan、audit、required build 和主线 push 验收；工程与集中实机试玩分开。Java 禁止单行 if；隔离夹具不得写回正式资源。不改 CI/Ruleset/数值/高清稿/历史候选、不关未验收 Issue，不推进交易与当铺、村西、轻功、第二章、美术迁移或 RC2。F14 工程闭环后才评估 F15 战斗模拟及平衡自动化，不直接调数值。

### 9.4 F14.03A · 内核工程验收

设计 [PR #265](https://github.com/valuetodays/rpg-next/pull/265)，PR [#750](https://github.com/valuetodays/rpg-next/actions/runs/52198900356)、Main [#751](https://github.com/valuetodays/rpg-next/actions/runs/52199039531) DOCS 成功，audit errors=[]。main dc9e01bd。

内核 [PR #266](https://github.com/valuetodays/rpg-next/pull/266)：base dc9e01bd41ba6501416c07c78c9f4fbf9c305314，head 3a94e26d584bd40ef17f74a6098fa42dff5ab097，预合并 cbd0c67b714a80cfe0b09c7e5305d58cfb42e1b2；[PR #753](https://github.com/valuetodays/rpg-next/actions/runs/52199540637)，main 73644cc57bb4d0acc0e4af9d70204bdfd7905cec，[Main #754](https://github.com/valuetodays/rpg-next/actions/runs/52200320637)。实际 plan/audit/XML artifacts：PR 18011227489 / 18012336706 / 18011369191，main 18012062315 / 18012731027 / 18012362356，CRC 正常、FULL、audit errors=[]、五阶段成功、required build SUCCESS、desktop BLOCKED_ENVIRONMENT。两轮各 151 份 XML、710/710（Core 299、GDX 411），零失败、错误、跳过；相对 #747 原 706 项全部保留、新增四项，PR/main 标识完全一致。#752 的浏览器新增类型引用及模式变量遮蔽编译失败已修复，未作为合并依据。

03A 仅内核，不开放外置语法。03B 接入真实会话、外置加载、任务依赖及作者工具，候选工程证据待独立 FULL。旧存档、正式资源、CI/Ruleset 未变，集中试玩仍暂缓。


### 9.5 F14.03B · 会话与工具工程验收

[PR #267](https://github.com/valuetodays/rpg-next/pull/267)：base 73644cc57bb4d0acc0e4af9d70204bdfd7905cec，head e107c05a8d6d1ac1b4736fe189d2c85a72ae02f5，预合并 32033c1fbdf0ea2f81d8cdb0c21eaec470bd1fc8；[PR CI #755](https://github.com/valuetodays/rpg-next/actions/runs/52201241232)，main 820f5812c98f19e5f551937c84f441c39f2f4ee0，[Main CI #756](https://github.com/valuetodays/rpg-next/actions/runs/52203438573)。实际 plan/audit/XML artifacts：PR 18011469393 / 18013330368 / 18011479760，main 18014110009 / 18014350138 / 18013217229。ZIP CRC 正常，FULL、audit errors=[]、五阶段及 required build 成功，desktop BLOCKED_ENVIRONMENT。两轮实际 152 份 XML、712/712（Core 299、GDX 413），零失败、错误、跳过；PR/main 测试标识一致，比 #754 新增两项，保留全部旧项。

03B 已接入真实角色与任务上下文、引用校验、任务分支存读档、只读诊断及依赖工具。F14.03 工程验收完成，不代表玩家实机验收。

### 9.6 F14.04A · 实施边界

为避免原始选项索引与过滤后可见行错位，在内核批次同步迁移 GDX 基础绘制、字体覆盖及重放选择到共享的稳定 ID 投影；F14.04B 继续实现作者工具、只读诊断、分支依赖与隔离交互回归。此节记录实现边界，工程结果以独立 CI 实测为准。

### 9.7 F14.04A · 工程验收

[PR #268](https://github.com/valuetodays/rpg-next/pull/268)：base 820f5812c98f19e5f551937c84f441c39f2f4ee0，head ce18b2b412cfa180440ca8597ea5b666c6f37d6a，预合并 c351c5189da24eddaf3703d34d3e9d59b625b6e5；[PR CI #757](https://github.com/valuetodays/rpg-next/actions/runs/52204148616)，main 6cd4268891b744a8dc92dde7a1c9a3077907a946，[Main CI #758](https://github.com/valuetodays/rpg-next/actions/runs/52204832844)。实际 plan/audit/XML artifacts：PR 18013826699 / 18012379422 / 18013188939，main 18014310744 / 18015045006 / 18014645731。CRC 正常、FULL、audit errors=[]、五阶段及 required build SUCCESS、desktop BLOCKED_ENVIRONMENT。两轮实际各 152 XML、715/715（Core 302、GDX 413），零失败、错误、跳过，PR/main 测试标识完全一致；相对 #756 原 712 项均保留、新增三项。

### 9.8 F14.04B · 作者工具与隔离重放

浏览器列出选项原始 ID、条件表达式、默认 ID、策略与原因。V 预览按当前只读快照展示所有条件选项（包括隐藏项）的 TRUE/FALSE/UNKNOWN、策略及默认回退，不执行其子动作。选项的角色引用加入检索；标记、任务和变量依赖具有独立的“对白分支 路径”标签，不作为事件准入条件或必经循环。审查将分支标记计入读取集合，区分选项区间恒定的变量原子提示；不把分支互斥当作事件级矛盾。

重放新增只读断言 `choice <id> <HIDDEN|DISABLED|SELECTED|ENABLED>`，以现有推进至等待输入的逻辑获取投影，不提供任意变量/标记写接口。隔离练习通过正常交互开始任务、另一次事件递增变量、读档、选择默认完成项，并再次交谈观察隐藏、取消及禁止选取不可用项；另验证短路分支引用和只读诊断。上述为实施边界，实际验收证据以独立 CI 为准。正式 v22、综合版 01、F12.08 候选及存档格式不变。

### 9.9 F14.04B · 工程验收

[PR #269](https://github.com/valuetodays/rpg-next/pull/269)：base 6cd4268891b744a8dc92dde7a1c9a3077907a946，head c42c9f9e9110957f4e05b4b6f5936cfe706f14b2，预合并 d96a83201a8c7f4270c4f621a8b9ffc5bb5ee155；[PR CI #761](https://github.com/valuetodays/rpg-next/actions/runs/52213707080)，main bc19218ac63ac4d12afe2233a2c0dabb22a1491f，[Main CI #762](https://github.com/valuetodays/rpg-next/actions/runs/52218182695)。实际 plan/audit/XML artifacts：PR 18018310202 / 18016484205 / 18017896148，main 18018992820 / 18019471311 / 18017759951。CRC 正常、FULL、精确 base/head/checkout、audit errors=[]、五阶段与 required build success、desktop BLOCKED_ENVIRONMENT。两轮各 153 XML、718/718（Core 302、GDX 416），零失败、错误、跳过；PR/main 标识完全一致。相对 #758 新增 3 项，#747 的 706 项全部保留。

#759 编译失败（原子 Stream 当 Iterable）；#760 实际 717/718（隔离变量即时提交在交互帧已完成、重放要求活动事件），修复为先 SAY 再写入。两轮失败不作为验收依据，未删除断言。#761 实际隔离对白重放 33 步；诊断只读、非法死分支引用检查通过。正式/候选覆盖 112/131、112/128；正式和综合索引各 131 事件、255 依赖、13 提示。F13 7 组 70 个存档对照、Chrome DOM、v4/v5 迁移结果保持。F14.04 工程完成，不代表玩家实机验收。

### 9.10 F14.06 · 第二批综合回归（待独立 CI）

扩展已有外置多人队伍、恢复事件及领队路线，不改变游戏资源或实现：在真实活跃名单、升级、离队及复归、倒地、POISON 恢复、磁盘读档和结局领队清理时通过 EventMatcher 检查条件；快照前后相等证明只读。另以隔离 CHOICE 验证同一把剑在背包与主角穿戴后的 ifitem/ifequip 可用/default 投影变化、取消无标记写入及磁盘读档后重算。全量测试标识、正式及候选覆盖、v4/v5、F13 兼容矩阵、Chrome DOM、产品隔离、内容更新回退及原生验证，按 §9.3 记录真实两轮 FULL；托管图形受限不能替代玩家验收。F15 仅在此工程闭环后评估，不直接调数值。


### 9.11 F14.06 · 第二批综合工程验收完成（2026-12-28）

[PR #270](https://github.com/valuetodays/rpg-next/pull/270)：base bc19218ac63ac4d12afe2233a2c0dabb22a1491f，head baf9db973dfd846a6ddef974b22f45f5f6519149，预合并 632d46b2390524c7e833029966ace55b692eb872；[PR CI #763](https://github.com/valuetodays/rpg-next/actions/runs/52218900900)，main 051a05367de1f00b081be8546d10808a902cd678，[Main CI #764](https://github.com/valuetodays/rpg-next/actions/runs/52219670519)。实际 plan/audit/XML artifacts：PR 18018114142 / 18020205518 / 18019961597，main 18018893413 / 18020580542 / 18019643094。ZIP CRC 正常，FULL，精确 base/head/checkout，audit errors=[]，五阶段及 required build SUCCESS，desktop BLOCKED_ENVIRONMENT。两轮各 153 XML、719/719（Core 302、GDX 417），零失败、错误、跳过；PR 与 main 的 (路径, 类, 测试名) 标识完全一致；#747 的 706 项全数保留，新增 13 项，相对 #762 新增一项。

实际 XML 记录：正式/综合覆盖 112/131，隔离候选 112/128；正式和综合索引各 131 事件、255 依赖、13 提示；33 步条件选项重放、Chrome DOM、七组各 9 检查点与 1 结局（70 个对照），F14 v4/v5 样本、映射回退与拒绝范围检查均通过。此处存档证据为当时实际历史结果；后续以文首 0.0.1 前最新存档策略为准。正式内容 v22、综合版 01、隔离候选未迁移，各延期项与反馈 Issue 不变。

F14.01–06 已完成工程研发和自动化验收；玩家集中试玩仍未进行。下一步见 [F15 战斗模拟及数值平衡观测](f15-battle-simulation-and-balance.md)，不修改正式数值。


### 10. 0.0.1 前存档策略重新确认的验收记录

用户确认的政策见文首。[PR #271](https://github.com/valuetodays/rpg-next/pull/271) [CI #765](https://github.com/valuetodays/rpg-next/actions/runs/52220301024) 与 main c20af60669be28d6b213a080c9377b4964e55a9c 的 [Main #766](https://github.com/valuetodays/rpg-next/actions/runs/52220418167) 均 DOCS SUCCESS，plan/audit artifacts 分别为 18019736875 / 18020790077、18018858797 / 18018319977，ZIP CRC 正常，精确提交、audit errors=[]、required build SUCCESS，Windows FULL 跳过且无测试报告。4 份文档变更，无代码变更。最近 FULL 仍为 #764 的 719/719。
