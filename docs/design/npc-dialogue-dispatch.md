# NPC 对话分派与内容驱动规范

- 日期：2026-12-16
- 状态：用户确认的通用规则；实施及 CI 证据见 PROGRESS.md。
- 参考：用户提供的《伏魔记》无机阁脚本 1-100.s 中按事件标记 31、30、2、1 分派，并以日常对白兜底的方式。借鉴控制语义，不移植其脚本语言。

## 1. 内容驱动目标

第一章完成通用引擎基础能力及真实内容验证。第二章及后续普通内容应通过编辑地图、人物、事件、动画、武学、技能、物品等数据和美术资源制作，不应为每个剧情修改 Java。最终采用可独立更新的外置版本化内容包与运行程序分离；只更新资产时无需重新编译、打包 Java 类。外置资源加载、兼容版本及内容发布校验为后续实施项；当前仍使用打包资源，不宣称已经支持热更新。

## 2. 对话规则（D17）

| 优先级 | 类型 | 重复策略 |
|---|---|---|
| 100 | 必经主线剧情 | ONCE |
| 80 | 支线剧情 | ONCE |
| 50 | 任务当前状态提醒及首次日常招呼 | 状态提醒 REPEATABLE；首次招呼可 ONCE |
| 0 | 日常兜底 | REPEATABLE |

每个正式章节可交谈 NPC 必须且只能有一个默认分支：唯一 ACTOR 触发器、空条件、priority=0、REPEATABLE、PARTICIPANTS 锁、仅 SAY 动作，不能发放奖励或更新 Flag。其余 ACTOR 分支优先级必须大于 0。章内容加载时严格验证；旧实验/序章 fixture 不强制新内容校验。

玩家面向 NPC 主动交互时，若存在该 NPC 的 ACTOR 候选，独占此次交互（不同时执行覆盖此格的 REGION 事件）。从当前 Flag、重复资格选出优先级最高的分支；同优先级按 ID 升序。分派时只入队一个，已占用的同一分支合并，不降级到次选。实际执行前仍复核原目标、条件和重复资格；无效时取消，不自动更换目标或分支。成功完成才消耗 ONCE 资格。剧情修改 Flag 后，必须下一次新的玩家交互才重新分派。没有 ACTOR 候选的旧场景以及 ENTER/LEAVE、普通 REGION 事件保留 D08/D10 多事件队列语义。

不得为了对话便利提前暴露人物不知道的信息，或把普通村民变成必须提供谜题线索的工具。任务完成后继续交谈；日常对白可以重复，不需要引入随机对话或新脚本语言。

## 3. 配置示例（现有 properties 格式）

```properties
map.M02.event.npc_xuyan_investigation.triggers=ACTOR:xuyan
map.M02.event.npc_xuyan_investigation.conditions=FLAG_TRUE:xuyan_interviewed;FLAG_FALSE:warehouse_resolved
map.M02.event.npc_xuyan_investigation.actions=1
map.M02.event.npc_xuyan_investigation.action.1.type=SAY
map.M02.event.npc_xuyan_investigation.action.1.speaker=许砚
map.M02.event.npc_xuyan_investigation.action.1.text=东边近郊或许还有线索。你们多加小心。
map.M02.event.npc_xuyan_investigation.repeat=REPEATABLE
map.M02.event.npc_xuyan_investigation.priority=50
map.M02.event.npc_xuyan_investigation.lock=PARTICIPANTS
```

同一 NPC 的主线和默认事件使用同样格式，仅改变条件、优先级、重复规则及动作。首次日常招呼保留旧 ONCE ID，避免现有存档中的完成键失效；后续选择新默认事件。

## 4. 验收

- 多个分支同时符合时只触发最高优先级；同优先级结果确定。
- 分支内部改变 Flag 不触发下一条；重复交谈才改变对白。
- 无主线/支线时可反复交谈，默认对白不得有副作用。
- 完成 ONCE、跨地图、存档恢复后仍可交谈；目标移动或条件变化时取消，不串播。
- 五张地图全部 18 个当前 NPC 锚点有且只有一个合规默认对白；缺失时加载失败。
- 原有位置/区域事件、商店、战斗、传送、章节结束及存档测试保持通过。

人物生命周期、完整 V1.1 剧本、剧情物品、动画执行和外置内容加载不属于本次增量；当前固定 NPC 锚点将在下一阶段处理。

## 5. 人物认知边界（2026-12-17）

遵循 [人物创作总原则 §8.1](character-creation-principles.md)：未经历的事情不要猜。Flag 只代表世界/流程状态，不证明 NPC 知情；任务引导应表达人物已知目标，不暗示未来事件。未收到青岚门急信之前，仅引导到客栈商议行程，不提将到来的消息。
