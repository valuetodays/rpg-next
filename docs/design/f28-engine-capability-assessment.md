# F28 · 一份武侠剧本能用现有引擎做到哪一步

2027-01-01。研究起点 [main @ f6e27067](https://github.com/valuetodays/rpg-next/commit/f6e27067961a55545e2c21a066c8c55fda04d867)。面向编剧、关卡作者和验收人员。只读复核和内存实验，未更改引擎、正式内容、测试或发布物。

## 1. 制作判断

沿用[项目目标](README.md)的线性主线、可选支线、单一结局和整轮制战斗，**可以先拿剧本做外置内容，无需先扩写引擎**。最有把握的是从进村调查、同伴入队到战斗、结章的闭环。最容易低估的是同场多版本的维护、离场后角色知道什么，以及异常路径的实测成本。需要独立多结局、可切换的两支队伍或战败后继续另一段主线时，要先确定玩法范围。

- 按[第一章剧本](first-installment-chapter-01-script-v1.md)、[第一部总纲 §6–7](first-installment-story-outline.md)、[纯内容扩展目标](obj-01-content-only-chapters.md)和已做的工程演练，选了下表 18 个制作问题。前 8 项有正式路线样本，另 6 项有隔离或冻结引擎样本。余下 4 项需要作者拆分或组合，仍有明确限制。另列 6 个超出契约的假设，便于接稿时识别改引擎的需求。
- 计数单位是表中问题，每行只计一次。它们粒度不同，且有意覆盖已知能力和难点。没有收到一份待制作的完整新剧本，不能据此计算任意剧本的完成百分比、工期或通关率。
- “可配置”指不改生产 Java、不重建游戏 JAR 或 EXE，仍需编写包、准备既有格式的地图与资源、校验引用、设计路线。独立验证可能需要新增测试驱动。只看解析器接受、静态索引命中或测试总数，均不能证明一段新剧情已经跑通。

## 2. 编剧与关卡制作矩阵

### A · 已有正式内容和运行样本

| 编号与制作问题 | 作者如何落地 | 证据及适用范围 |
| --- | --- | --- |
| A1 在村内探索，进客栈、药铺、室内再回村 | 在包清单登记有限正交方格 TMJ，配置落点、碰撞、触发区和 TRANSFER | [正式清单](../../engine-gdx/src/main/resources/content-pack.properties) 8 图，[F12](f12-story-authoring.md) 8/8 到达。[地图读取器](../../engine-gdx/src/main/java/com/valuetodays/rpgnext/gdx/TiledBlockoutMap.java)要求正方格、单图块集，不能直接导入任意 Tiled 工程 |
| A2 NPC 随进度换对白、柜台有多处站位 | ACTOR 或 REGION 配合在场条件、优先级、兜底与重复策略 | 药铺 q02_confirm、q02_deliver 各有两个区域。[F25](f25-engine-capability-review.md) 区分预览、按键分派和执行回执，不能只检查站位 |
| A3 夜间演出、走位、转身、镜头与并行动作 | night_scene 串行组织 MOVE_TO、FACE 等动作，在允许的步骤分组 PARALLEL | [事件表](../../engine-core/src/main/resources/content/chapter-01-map-content.properties)及[第一章通关](../../engine-gdx/src/test/java/com/valuetodays/rpgnext/gdx/ChapterOnePlaythroughTest.java)。可验证执行顺序，演出节奏和视觉效果另验 |
| A4 客栈问询无缝转入药铺复诊、同伴入队 | 先写问询事实，再 SCENE_TRANSFER 接 CONTINUATION，末步集中提交四旗标 | [F26](f26-scene-recovery.md) 正常组。中间不能存档，故障恢复另见 C3 |
| A5 玩家可跳过支线、交付物品、完成后回访 | 主线与支线分别声明步骤，用标记投影日志、剧情物品与后续入口 | [F25 §12](f25-engine-capability-review.md) 主线 10 步，纸鸢 5、修补 1、一包药 5、家书 3，共 24/24。支线不可成为理解主线的隐含前提 |
| A6 两条可选线索影响战前质询和战后供述 | 四个互斥事件按渡口、药铺两个布尔值选择，战后反向核对 | [F27](f27-warehouse-dialogue.md) 四线实测 304 次对白展示，12 句条件对白共 48 个出现或缺席判断。共同台词若四线同步错写仍需独立审稿 |
| A7 交互或进区触发战斗、胜利后继续叙事 | BATTLE 引用遭遇，结算后继续对白和提交 | 纸鸢与仓房共 5 个战斗入口，仅引用 kite_robbery 和 chapter_hired 两种遭遇。一次事件至多一场独立战斗，[F24](f24-post-battle-reentry.md) 说明重入规则 |
| A8 在稳定处读档续走，离村收束 | 保留章节目标、地图、队员与领取记录，满足结章条件后回到同一结局 | [F12](f12-story-authoring.md) 9/9 读档检查点和通关路线。[GameSession.canSave](../../engine-core/src/main/java/com/valuetodays/rpgnext/core/content/GameSession.java) 同时约束模式、快照及领队作用域 |

### B · 引擎已支持，有隔离证据，正式章未覆盖整个组合

| 编号与制作问题 | 可配置范围 | 证据和限制 |
| --- | --- | --- |
| B1 凭装备、物品或计数显示不同选项 | when、ifequip、ifitem、ifvar 及 CHOICE，2–4 项，至少一项无条件兜底 | [F14](f14-story-conditions-and-variables.md)、ConditionalChoiceIntegrationTest。主角装备和共享背包分开判断。不可嵌套，长分支另起事件。正式的 4/4 选择来自两处 CONFIRM 的确认与取消 |
| B2 支线需全部线索、任一证人或二选一，也可明确失败 | stages 的 ALL、ANY、ONE，配守卫与末尾 COMMIT_FLAGS | [F22](f22-nonlinear-tasks.md)、TaskStagesTest。只用于支线，失败或完成后无原地重接，领取另行提交。不能把战败自动解释为任务失败 |
| B3 扣钱交材料并学会招式，条件不足时不扣一半 | RESOURCE_TRANSACTION 组合收支银两、增减物品和习武，1–16 个受限操作 | [指令与事务](engine-instruction-reference.md)、SkillLearningIntegrationTest。可检查背包、重学和磁盘恢复。演出、换图和整段剧情不在同一事务中 |
| B4 打开栅栏、抄近路、读档保留开关 | 在可走地面声明本图障碍组，SET_OBSTACLE 显式开闭并预检占用 | [F20](f20-dynamic-obstacles.md)、ObstacleIntegrationTest。每图至多 64 组，每组 1–64 格。不能借此移除静态墙或覆盖受保护落点 |
| B5 首领换形、清场下一波、途中增援 | [F23](f23-multi-stage-battles.md) 配有序阶段、触发阈值、恢复和状态清理 | PhaseChainReplayTest 等。换形或增援中断余下行动，下一轮重下命令，超额伤害不跨形态。最终结算一次，逃跑重进从首段开始。正式两种遭遇均未启用 |
| B6 不换引擎追加一段有新地图、伙伴、招式和战斗的线性内容 | 串接 MAIN、入口演出、地图与分类规则，保留人物 ID | [E05 冻结演练](obj-01-e05-frozen-engine.md) 有新局与已完成档两条路径，见 §4。只覆盖特定包和入口，未验证任意章节排列 |

### C · 有限支持，需要作者显式安排

| 编号与制作问题 | 可落地方案 | 不能省略的工作 |
| --- | --- | --- |
| C1 阶段性伙伴加入、离队、再次登场 | 同一永久 ID 与入队标记，临时领队、单战排除另设 | 见 §3。组合证据来自不同夹具，尚无总纲角色 C 的正式完整路线 |
| C2 NPC 跨门往返，离开区域后仍在合理位置 | [常规路线与跨图](f06-04b-npc-crossing.md)、世界身份与 HOME/VISIT 槽位，必要时[显式安排返回](f06-04c-offscreen-return.md) | WorldNpcPersistenceTest 验证位置、占位和读档。离屏常规行为不能当作持续模拟的全世界时钟，须单独设计堵门与返回 |
| C3 跨图失败后由玩家继续 | 在两个可落脚位置按已提交事实配置补救，正常与补救入口互斥 | [F26](f26-scene-recovery.md)、SceneRecoveryTest。保留早先写入，目标发布前后源 ONCE 消费不同。两处隔离恢复均覆盖原会话和磁盘读档，不保证所有失败自动恢复 |
| C4 同一结局前因证词或选择产生不同告别 | 以旗标分派独立尾声事件，再汇合到一个共同收束点 | [ChapterRoute](../../engine-core/src/main/java/com/valuetodays/rpgnext/core/content/ChapterRoute.java) 校验顺序主线及统一结束信息。这是基于现有分派的设计推断，未实跑不同尾声，需另验各路径能汇合 |

### D · 接稿时要单列的六种超范围要求

以下是边界对照，不代表总纲已要求，也不自动列为缺陷或排期。

| 要求 | 现有机制无法满足的部分 |
| --- | --- |
| D1 多阵营主线各自结章、结局列表 | ChapterRoute 是有序链，条件对白不能建立独立章节图或多个结局存档语义 |
| D2 两队同时在不同地图独立活动，随时切换 | 地图领队和单战排除共用同一会话、活动队伍和背包，无法表达两套独立进度 |
| D3 守住若干轮即胜、护送对象倒地即败、败北转入囚牢剧情 | [BattleEngine](../../engine-core/src/main/java/com/valuetodays/rpgnext/core/battle/BattleEngine.java) 与 GameSession 没有通用胜负脚本，正式战败回标题，不能靠胜利尾段承接败北 |
| D4 一招同时做多种独立效果并分配不同目标 | [SkillDefinition](../../engine-core/src/main/java/com/valuetodays/rpgnext/core/battle/SkillDefinition.java) 每招一个 Effect，现有十种枚举不构成复合效果序列。复合武学保留候选 |
| D5 战斗中、对白中任意存档并精确恢复执行栈 | 稳定快照不保存半场指令、对白等待和演出队列，维持现有规则 |
| D6 自动推导每个角色的私下见闻及转述 | 现有条件能显式记事实，[角色创作原则](character-creation-principles.md)和 F27 可审查指定来源，无法替作者推断任意对白的可信度 |

## 3. 拿总纲里最容易误判的角色 C 做一次纸面拆解

[总纲 §6.3](first-installment-story-outline.md)确定了阶段性正式队员、三人同行、后来下落不明且仍存活。身世是候选，未来再次登场是预留空间。这里不写入角色、不定身世、不推进后续章节。

1. **建档和同行**。在 [growth.json](../../engine-gdx/src/main/resources/content/growth.json) 另建稳定身份、成长和入队旗标。当前只有 char_a、char_b 和 char_d，正式事件表没有 guard_joined，不能把 char_d 当成总纲 C。[BattleContent](../../engine-core/src/main/java/com/valuetodays/rpgnext/core/content/BattleContent.java) 的 99 是含主角的名册上限，实际活动上限 3，主角固定在首位。三人同行可表达，满员时不能假定会自动替换。
2. **分清人物身份和镜头**。队伍条件决定谁能参与叙事，领队决定地图上由谁带路。某一战缺席可排除同伴，不等于离队。印证用例有 PartyScenarioTest 的三人战、[外置领队](../../engine-gdx/src/test/java/com/valuetodays/rpgnext/gdx/ExternalMapLeaderContentTest.java)跨图及磁盘恢复、[限制参战](../../engine-core/src/test/java/com/valuetodays/rpgnext/core/content/RestrictedBattleScenarioTest.java)胜负和逃跑。
3. **离队与回归**。提交前按最终旗标校验成员，防止无人存活或场景身份重复。GameSession.PartyRoster 只在没有旧人物记录时初始化。[习武测试](../../engine-gdx/src/test/java/com/valuetodays/rpgnext/gdx/SkillLearningIntegrationTest.java)实际验证离队后保留技能、回来仍能使用。离队不能靠击杀人物表达。
4. **若获具体剧本，再验一条组合路径**。三人同行 → C 领队并学招 → 离队 → 两人存读档 → 缺席期间获得新线索 → 同一 ID 回归。核对等级、装备、技能、队列、领队、在场唯一性和知识来源。对照 C 未听到及经人转述两种对白。此路径尚未实际执行，不能从若干单项绿色测试推出整条已通。

## 4. “冻结引擎”已有多强的证据

[演练脚本](../../tools/e05/verify.ps1)在独立导出包中扩展清单、地图、章节、演出和分类规则。[剧情](../../tools/e05/story.properties)加 M90、M91、M92 三张复用布局的地图，连接回 M01。[规则](../../tools/e05/rules.json)增加 1 名伙伴、3 招、5 种物品、2 场遭遇。当前地图编号按脚本和[驱动](../../engine-gdx/src/test/java/com/valuetodays/rpgnext/gdx/E05Acceptance.java)核对，历史说明的 M06–M08 已不适用。

- 复读 FULL #1038 的 native-content-evidence 制品 18380340756。e05.txt 中 baseline、live、live-restart、upgrade、upgrade-restart、rollback 均通过。两路普通战均出现 trial_hit1，余额 11，首领战均出现 trial_hit3、trial_hit2，余额 32。错误入口被拒绝，激活指针不变。
- #1037 和 #1038 均记录生产 Java 129 项、内容 23 项、程序 62 项。两轮 engine-before 与 engine-after 四份清单的 SHA-256 均为 `c22ee946d77deca4b28fd0e6b9ac34216df3faffbb1385fcc7fdbd08eb827b24`。两轮 e05-content 清单均为 `081b9727bb1d1c439c1d4c33fadcc7314ae22bc9a8921fe8bfafdd2ee034ef20`。
- EXE 完成内容管理，独立 JDK 进程使用镜像内引擎 JAR 跑真实会话，专用测试驱动在产品之外。该证据不涉及渲染、新版任意旧档兼容或完整新章的内容质量。0.0.1 之前只要求当前版本存读档正确，既有历史测试保留。

## 5. 制作成本按要维护的内容计量

### 5.1 第一章实际规模

取正式清单实际指定的 chapter-01-map-content.properties。共 4,288 个唯一属性。按每个事件的 actions 计顶层步数，按 action.N.type 计 SAY，动作前缀下所有属性都算字段，含并行子字段。不把子动作再加进顶层步数。触发器有 135 条声明（ACTOR 88、ENTER 25、REGION 21、CONTINUATION 1），一个事件可有多个入口。

| 地图 | 事件 | 顶层步 | SAY | 动作字段 |
| --- | ---: | ---: | ---: | ---: |
| M01 村庄 | 50 | 278 | 160 | 836 |
| M02 客栈 | 27 | 218 | 127 | 780 |
| M03 药铺 | 18 | 113 | 61 | 336 |
| M04 东岸 | 10 | 46 | 24 | 149 |
| M05 仓房 | 14 | 332 | 313 | 1,001 |
| M07 厨房 | 3 | 3 | 2 | 10 |
| M08 老人小屋 | 6 | 32 | 16 | 96 |
| M09 装备店 | 3 | 3 | 1 | 9 |
| 合计 | 131 | 1,025 | 704 | 3,217 |

[指令表](engine-instruction-reference.md)有 5 类触发、20 个条件关键字、表达式专用 ifvar 和 45 个动作关键字。正式顶层使用 30 种动作。未出现的指令仍可有隔离测试。规则文件另有 [8 个遭遇](../../engine-gdx/src/main/resources/content/encounters.json)、[4 个技能](../../engine-gdx/src/main/resources/content/skills.json)、[9 种物品和 2 个商店](../../engine-gdx/src/main/resources/content/items.json)。日志的 7 件剧情物品另计，不能按定义数估算实战或游玩时间。

| 改稿样本 | 作者实际面对的规模 | 最值得做的检查 |
| --- | --- | --- |
| 一句日常对白 | 67 个事件各仅含一个 SAY。例 npc_club_default 为 3 个动作字段，另有事件头 | 目标演员是否在场、兜底会否抢先、改稿后说话人是否正确 |
| 柜台确认和交药 | q02_confirm 与 q02_deliver 合计 41 步、121 字段 | 从两个交互区实际按键，检查阶段切换、资源和重复交付 |
| 客栈问询与药铺复诊 | 正常两段 41 + 20 步、222 字段，另有两处补救 | 问询第 40 步先写 interview_discussed，第 41 步换图。目的第 20 步一次提交 child_revisited、xuyan_interviewed、healer_joined、investigation_open。分开验发布前后失败 |
| 仓房共同开场 | 仅 4 个事件却占全章 320/1,025 步。开场同一句改字需同步 4 处 | 同步修改也可能全错。先按剧本做独立审阅，再查分段与真实对白 |

### 5.2 仓房复用实验

在内存中读取 [F25 分段布局](../../engine-gdx/src/test/resources/f13/warehouse.segments)，严格按声明顺序切片。仅去掉地图、事件和顶层序号前缀，保留每步全部字段。同名片段必须逐步相等，按各线原顺序重组，再与完整源序列比较。没有改动任何包，也没有把临时结果交给运行时。

| 计量 | 原四线 | 同名片段各保留一份 | 相差 |
| --- | ---: | ---: | ---: |
| 顶层动作 | 320 | 86 | 234 |
| SAY | 304 | 82 | 222 |
| 动作字段 | 964 | 259 | 705 |

- 7 个片段共引用 20 次。开场、对峙、收尾各 4 次，渡口和药铺各自的质询与核对各 2 次。双线索战前先渡口后药铺，战后相反。四线重组后 86、80、80、74 步及全部字段一致。片段合计与最长路线恰好同为 86 步，仍须按各线语义决定顺序与取舍。
- 假设共同第 9 步后插一句，原有 284 步、856 个属性的数字前缀需要移动，另有 4 个动作总数、新句字段及分段长度要处理。战斗位置从 27/23/23/19 顺延。[F27 反例](../../engine-gdx/src/test/java/com/valuetodays/rpgnext/gdx/WarehouseDialogueTest.java)也按具体步号定位，改稿要检查独立断言。在其他场景还可能有外部引用，例如 M01 结章的环境规则从第 16 步生效。
- 234/320 为该样本可少维护的重复动作位置上限，仍需维护引用、四组事件头、覆盖路线与测试。展开后运行时依然读 320 步。没有测量作者用时、包体缩减或运行提速。当前 [StorySegments](../../engine-gdx/src/test/java/com/valuetodays/rpgnext/gdx/StorySegments.java)负责比较，不会生成配置。

<details>
<summary>只读复算方法（仓库根目录，Python 3）</summary>

仅用于本次两个文件的逐行格式，不支持通用 Properties 转义语法。要求无转义、无重复键、没有私有分段，使用启用断言的 Python。输出依次为总数、分图数、片段计数和第 9 步之后的规模。元组依次为动作、SAY、字段。

```python
from pathlib import Path
from collections import Counter
import re

source = Path("engine-core/src/main/resources/content/chapter-01-map-content.properties")
layout = Path("engine-gdx/src/test/resources/f13/warehouse.segments")
data = {}
for line in source.read_text(encoding="utf-8").splitlines():
    if not line.strip() or line.lstrip().startswith(("#", "!")):
        continue
    key, value = line.split("=", 1)
    assert key not in data and "\\" not in line
    data[key] = value

events = {key[:-8]: [{} for _ in range(int(n))]
          for key, n in data.items() if re.fullmatch(r"map\.\w+\.event\.\w+\.actions", key)}
for key, value in data.items():
    m = re.fullmatch(r"(map\.\w+\.event\.\w+)\.action\.(\d+)\.(.+)", key)
    if m:
        name, index, field = m.groups()
        assert 1 <= int(index) <= len(events[name])
        events[name][int(index) - 1][field] = value

def count(groups):
    steps = [step for group in groups for step in group]
    return len(steps), sum(s["type"] == "SAY" for s in steps), sum(map(len, steps))

print(len(data), len(events), count(events.values()))
for mid in data["maps"].split(","):
    rows = [seq for key, seq in events.items() if key.startswith(f"map.{mid}.")]
    print(mid, len(rows), count(rows))

parts, routes, refs = {}, {}, Counter()
for row in layout.read_text(encoding="utf-8").splitlines():
    if not row.strip() or row.lstrip().startswith("#"):
        continue
    route, *spec = row.split()
    original = events["map." + route.replace("/", ".event.")]
    pos, rebuilt = 0, []
    for token in spec:
        label, size = token.split("=")
        end = pos + int(size)
        assert label != "-" and pos < end <= len(original)
        block = original[pos:end]
        assert parts.setdefault(label, block) == block, (route, pos, label)
        rebuilt.extend(parts[label])
        refs[label] += 1
        pos = end
    assert rebuilt == original and route not in routes
    routes[route] = rebuilt

print(refs, count(routes.values()), count(parts.values()))
print(count(seq[9:] for seq in routes.values()))
```

</details>

## 6. 工程质量和接稿流程

| 维度 | 已有证据 | 下一份剧本的风险与做法 |
| --- | --- | --- |
| 模块边界 | [加载入口](../../engine-gdx/src/main/java/com/valuetodays/rpgnext/gdx/StoryContentBundle.java)将清单、地图和分类规则交给 Core。E05 已在同一引擎镜像演练扩包 | ChapterOneMapContent、ChapterOneTiledMaps 仍体现第一章结构。优先用沿用该结构的外置包验证需求，避免按章节在 Java 写特例 |
| 维护热点 | 当前 [ContentLoader](../../engine-core/src/main/java/com/valuetodays/rpgnext/core/content/ContentLoader.java) 1,260 行、GameSession 1,382 行、[EventScheduler](../../engine-core/src/main/java/com/valuetodays/rpgnext/core/event/EventScheduler.java) 1,170 行、[RuntimeCoordinator](../../engine-core/src/main/java/com/valuetodays/rpgnext/core/event/RuntimeCoordinator.java) 1,188 行。按去除末尾空白后的物理行计，含注释和空行 | 一条新指令可能同时改变解析、合法组合、锁与失败清理、快照、预览和重放。行数用于定位审查范围，不单凭行数启动重构 |
| 运行开销 | [EventMatcher.candidates](../../engine-core/src/main/java/com/valuetodays/rpgnext/core/event/EventMatcher.java) 对合法输入遍历本图事件，过滤再按优先级及 ID 排序。当前最多是 M01 的 50 个事件，最长单事件在 M05 | 事件密度和演出长度是不同变量。若要扩大规模，固定地图、JVM 与输入，分别改变无关事件数和同区命中数，预热后测分派 P50/P95、分配量及顺序一致性。尚无大章节负载、桌面帧时间或内存峰值结论 |
| 检查与重放 | [F12](f12-story-authoring.md) 索引、审查与浏览器，[F13](f13-story-verification.md) 输入重放，[F25](f25-engine-capability-review.md) 分段比较及分派检查，[F26](f26-scene-recovery.md) 跨图交互 | [StoryReplay](../../engine-gdx/src/test/java/com/valuetodays/rpgnext/gdx/StoryReplay.java) 的 checkpoint 复用指定完整路线。外置加载通过不会生成新路线。稳定同图检查不能代替跨图回执，配置比较也不能证明玩家实际看见某句 |
| 存档和奖励 | F24 的 ONCE 按地图与事件记首次胜利，尾段失败再次取胜不重复发经验、银两与掉落。F26 保留已执行的写入 | 按提交点设计失败后的可操作位置，分开验一次性事件、资源事务和后续奖励。既不伪造进度，也不引入全局回滚。正式包未发现该处软锁实证 |

**接稿建议**。先给每场写明入口地图与人物、已知事实、可选行动、提交时点、离场状态、失败时可交互对象和最近稳定存档。对每个互斥条件列出应出现和必须缺席的内容。再填表选择 A/B/C/D，优先试做能暴露未知限制的一小段。最后对隔离包检查引用、真实输入、战斗结算、磁盘恢复及下一场，再决定是否扩大制作。没有脚本依据的玩法请求留作候选。

## 7. 下一步取舍

1. **优先建议 F29，离线共享片段改稿实验，尚未立项。** 证据最集中的成本是同一处改稿需要跨四线同步。先复用仓房布局，仅向临时目录输出，既不引入运行时宏，也不迁移正式源文件。无改动时应保留事件头、顺序和全部字段，重复生成一致。分别试共同段插句、单线私有差异、同名段冲突和外部步号引用。遇冲突必须定位并停止，不能默认取第一份覆盖。用独立剧本预期和真实四线回放防止共同误改。若无法减少手工同步点，维持现有只读比较即可。
2. **有具体人物场景再做 C 的组合验证。** 已有证据支持拆解，尚无必须新增名册、角色知识或分队系统的需求。渡口割绳时点的肯定措辞留给剧本复核。
3. **待需求明确**。多结局、通用胜负脚本和复合武学会改变玩法或存档语义，不从本报告直接开工。图片、交易与当铺、村西出口、轻功加速、第二章、RC2 和集中试玩继续暂缓。

## 8. 证据范围

- 起点为 [PR #400](https://github.com/valuetodays/rpg-next/pull/400) 后 [DOCS Main #1040](https://github.com/valuetodays/rpg-next/actions/runs/53085993875)。最近 [FULL Main #1038](https://github.com/valuetodays/rpg-next/actions/runs/53085075277) 为 `239d0e97fbe10c4bf162a61765980d4a3a2bbda5`，与起点比对生产源码和资源、GDX playtest 测试资源、工作流共 154 项，路径及 Git blob 一致。
- 复核 [PR CI #1037](https://github.com/valuetodays/rpg-next/actions/runs/53083991880)、#1038 和 #1040 共 14 件制品的运行归属、大小、SHA-256、ZIP 完整性和范围审计。两轮 FULL 各 203 XML，1,022/1,022，Core 419、GDX 603，零失败、错误和跳过。测试标识摘要均为 `de7ae89a0daff8495d71b90e2e3fa95aca79561270daf603e1b92c059824fdde`，#1038 test-reports ZIP 的 SHA-256 为 `33f3a062cb9a1e20ed2354aae40ca4e07496c2aaeaf54cd129181f43511fb2b0`。按 [F27](f27-warehouse-dialogue.md) 口径复算 F15 的 205 行、F21 九组和 57 组输出比对，一致。
- 这里沿用正式 8 条路线与 8 段探查的 112/131 个完成事件、21/30 个交互演员。F26 两处隔离补救不抵减正式未观察的 19 项。F27 已有正式四线对白运行证据。正式 v22、综合试玩版 chapter-01-integrated-01、M0 公式和战斗数值均保持。
- 本轮为文档评估，复算了 §5 的静态数据，未新跑 FULL。既有 Unicode 自检与 Chrome DOM 通过。Windows 空格及 Unicode 路径启动受 WGL/OpenGL 驱动限制，均为 BLOCKED_ENVIRONMENT。桌面验证和玩家验收仍待完成，不据此关闭反馈。
