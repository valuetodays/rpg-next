# D24.08A — 基础资源指令与只读条件

2026-12-17。PR #7 / CI #214 SUCCESS 已合并至 `25d9068846daf476987879d8c604e2f1dcfd53c6`；CI #213 SUCCESS。用户批准先实施 P1，并明确第二章之前必须完成角色图片、武学特效和剧情特效等第一章成品制作。详见 [第一章制作路线](chapter-01-production-roadmap.md)。

## 语法

| 动作 | 必需参数 |
|---|---|
| GAIN_ITEM | item=普通物品ID, quantity=1..99 |
| TAKE_ITEM | item=普通物品ID, quantity=1..99 |
| GAIN_EXP | target=PARTY 或已定义角色ID, amount=正 long |

与既有 GAIN_MONEY/SPEND_MONEY 共享 ResourceChange 末尾事务、PLAYER/ALL、可选 expected/updates。收益、经验及带守卫的动作必须 ONCE；无守卫的纯扣除可重复。此前只可 SAY/WAIT/CONFIRM；不允许连续不可逆资源操作。物品取得受总拥有量（含装备）99 限制，扣除仅背包，不自动卸装、不支持剧情代管物品。经验仅当前有效队员，PARTY 包含当前全队（包括倒下者），逐个计算后一次提交；固定学习链不变，非法目标/溢出失败不部分更新。失败或取消不扣除、不发放、不消费 ONCE、不提交 Flag；沿用存档字段。

```properties
# 示例：事件最后一个动作，前面可 SAY/CONFIRM，事件 ALL/ONCE
action.3.type=TAKE_ITEM
action.3.item=herb
action.3.quantity=1
action.3.expected=delivered:false
action.3.updates=delivered:true
```

只读条件（多个条件 AND）：

```properties
conditions=FLAG_TRUE:quest_started;MONEY_AT_LEAST:4;ITEM_AT_LEAST:herb:1
# 互补分支 MONEY_BELOW:4 / ITEM_BELOW:herb:1
```

银两阈值非负 long，物品阈值 1..99，普通背包口径。实时会话只读快照提供给 NPC 分支选择、执行开始复核、场景续接及现有非空间条件标记；纯地图测试无会话资源上下文时新条件 fail closed，不把未知余额当零。适用于 event.conditions，不扩展任务目标、NPC presence 或环境规则的 Flag 格式。静态出口标记仍是结构性提示。资源动作自身会复核金额/库存/守卫。启动时检查普通物品及 XP 目标 ID。

## 验收

外置 M06 探针保留之前金钱、地图、NPC、任务、动画、武学和普通奖励验证。扩展真实事件路径：余额不足分支、物品不足分支、边界满足、确认取消交付、实际扣物、背包满拒绝/恢复、取得物品、经验升级、重复交互/采集、稳定存档。正式第一章内容不变。新 CI 待验证；尚未覆盖所有故障注入组合，不声称所有边界已通过。禁止新增与剧情无关的正式演出，仅以测试内容验证 P1。

后续：CI 与代码审查通过后补针对性失败/非法配置回归，再推进 P2 与 D24.09 指令手册。D24.10 的工程稳定基线与最终第一章成品验收须区分，第二章继续暂停。

## D24.08B 人物基础剧情指令（2026-12-17）

PR #8 / CI #216 SUCCESS 已合并至 main `83c72d124ebe908ba0972b8cbc94e96a26efaa80`；合并 CI #217 本次最初查询 in_progress。新增 RECOVER（HP/MP 定量恢复，可显式解毒、复活）与 GAIN_ATTRIBUTE（五种永久正向增量），复用 ResourceChange 终止事务与既有角色存档；外置 M06 探针及纯状态/事件校验测试已提交，CI 待验证。详见 docs/design/d24-08b-character-primitives.md。正式第一章剧情不变；暂不新增独立 LEARN_SKILL、战斗新机制和音效指令，先完成基础指令参考手册，再专项设计战斗。第二章不启动，第一章成品路线不变。
