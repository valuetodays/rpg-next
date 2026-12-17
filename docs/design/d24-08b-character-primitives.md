# D24.08B — 人物基础剧情指令

基线 main `83c72d124ebe908ba0972b8cbc94e96a26efaa80`，PR #8 / CI #216 SUCCESS；新实现待 CI。

## RECOVER

必需参数 target（PARTY 或当前队伍内稳定角色 ID）、hp/mp（非负 int 增量）、curePoison/revive（显式 true/false）。至少一项实际恢复能力；revive=true 必须 hp>0。普通 HP/MP 恢复最多到装备及永久属性计算后的上限；倒地且 revive=false 时整个该人物保持不变；revive=true 以指定 HP 增量复活，解毒独立于复活。持久状态只有 POISON；不扩展战斗规则。全队包含倒下者，所有目标预先计算后一次提交；健康队伍的无效果恢复仍算成功，以免阻止剧情。无守卫可 REPEATABLE，带守卫必须 ONCE。

## GAIN_ATTRIBUTE

必需 target、hp/mp/attack/defense/speed（非负 int 永久增量，至少一项大于零）。必须 ONCE。最大生命及内力增加不自动填充当前 HP/MP，装备加成独立；不降低或直接覆盖属性，不修改经验、技能、状态。整数溢出或任一目标无效拒绝整个操作。普通角色/全队的作用域与 GAIN_EXP 相同，不支持离队人物。

两者均使用 PLAYER + ALL 锁、事件最后动作，之前只允许 SAY/WAIT/CONFIRM；可选 expected/updates 与 Flag 原子提交。取消、非法目标、溢出、守卫失败不修改人物或 ONCE；存档复用已有 HP/MP/permanent/statuses。无需新增存档字段。明确治疗与训练为剧情资源动作，不代表战斗复活技能或任意 Buff 已实现。

```properties
action.3.type=RECOVER
action.3.target=PARTY
action.3.hp=20
action.3.mp=10
action.3.curePoison=true
action.3.revive=false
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

## 验收与范围

CharacterStateTest 验证精确恢复、饱和、毒、倒地、显式复活、无效果、永久属性不补满、溢出。EventDefinitionsTest 验证空/非法增量、错误锁、非末尾、重复收益、守卫规则。M06 外置集成探针使用受伤中毒存档、剧情恢复、取消训练、永久属性增长、保存恢复、防重复。仅为测试配置，不是正式剧情。未进行真实桌面体验或全组合验证，待新 CI。

暂缓 LEARN_SKILL（目前固定等级学习链）、独立音效/音乐指令、动态障碍、多选及跨章节机制；后续实际玩法/资产需求决定。先完成 P1/P2 已有能力的手册，再单独审查战斗规则与武学，不宣称引擎最终冻结。用户确认第一章角色图片、武学特效、剧情特效等必须完成后才考虑第二章。

## D24.09 引擎剧情指令参考手册（2026-12-17）

P2 PR #9 / CI #218 SUCCESS 合并至 main `b86afc70b95a229e964f5c2841b54739fb9e7b78`；合并 CI #219 / 50045530140：completed/success（本次查询）。 已依据实际 ContentLoader、EventDefinition、EventMatcher、EventScheduler、GameSession、SceneAnimation、StoryJournal 及外置包契约编写 docs/design/engine-instruction-reference.md：27 动作、7 条件、5 触发、完整事件格式、参数/锁/重复/事务/取消失败/存档、真实纸鸢示例和测试证据，明确内部 Java 类型与配置 token、未实现功能。仅文档，不修改正式剧情或运行时。新 CI 待确认。基础指令阶段收口后进入战斗系统与武学规则专项审查，再推进人物美术、武学/剧情特效和第一章完整成品；第二章不启动。Issue #1 继续暂缓，真实玩家验收集中安排。
