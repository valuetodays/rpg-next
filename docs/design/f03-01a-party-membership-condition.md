# F03.01A · 事件队伍成员条件

2026-12-22 · 用户明确要求：指定角色在队伍时事件才能触发。原有 Flag 可控制伙伴入离队，但条件模型只有 Flag、区域、普通银两及物品比较，未直接读取当前成员，故在新支线实作前补通用引擎能力。

| 配置 | 含义 |
| --- | --- |
| PARTY_HAS:char_b | 该永久人物 ID 当前是队伍成员 |
| PARTY_LACKS:char_b | 该永久人物 ID 已定义但当前不是队伍成员 |

示例（非正式剧情）：

```properties
conditions=FLAG_TRUE:investigation_open;PARTY_HAS:char_b
```

- 条件引用必须符合永久人物 ID char_[a-z]+，且已在当前内容人物定义中存在（含默认主角）。未知 ID、显示名、player、局部演员 ID 均拒绝加载，不解析特定姓名或入队 Flag。
- GameSession 提供实际 activeParty 快照；地图领队、已获得角色历史、地图演员、生命值/战斗是否可行动均不是成员资格。倒下但仍在队者仍满足 HAS。离队后即使角色仍在名册中也不满足 HAS，重新加入后再次满足。队伍上下文缺失时 HAS/LACKS 都失败关闭。
- 仅事件 conditions 支持，复用现有 AND、NPC 优先匹配、实际执行前条件复核、探索标记及续接准备；不中途强行取消已在执行的事件（剧情本身可入离队），不修改 NPC presence、任务目标、环境 Flag 语法或存档格式。
- 不满足条件不执行、不消费 ONCE。普通日常对白保留；成员缺失分支可显式用 LACKS。事件队列等待期间成员离开时，实际开始前会重新检查并拒绝。成员加入不会自动重新触发过去的交互或进入动作。
- 新配置为原严格内容语法扩展（不要求旧引擎读取新 token）；现有正式内容无任何修改。Q02 实施时使用实际成员条件与剧情 Flag 共同约束，不添加角色专用 Java。

验证：EventSchedulerTest 覆盖未知上下文、实际有/无成员、队列中条件变化及 ONCE 重试；PartyMembershipContentTest 用真实外置章节、地图交互、主线招募、离队/重入队与磁盘读档覆盖条件分派、永久人物 ID 引用校验。[PR #56](https://github.com/valuetodays/rpg-next/pull/56) 的 [CI #322](https://github.com/valuetodays/rpg-next/actions/runs/51078900519) 与 [main #323](https://github.com/valuetodays/rpg-next/actions/runs/51079989905) SUCCESS，已合并 main 0af9480；不代表实机视觉验收。
