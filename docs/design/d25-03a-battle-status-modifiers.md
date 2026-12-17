# D25.03A — 战斗状态生命周期与临时属性修正

基线 main `8903630e2091beb0953dbce06b53da45ce5c23bc`；D25.02 PR #12 / CI #224 SUCCESS 已合并。D25.03 分为本轮 A（战斗状态与 ATK/DEF/SPEED 百分比）及后续 B（装备百分比与必要的集成验证）。本轮不修改正式武学、敌人或剧情，CI 尚待验证。

## 状态契约

保留 POISON 当前 HP/4、向下取整、至少1且不致死；跨战斗保留，地图不扣血。SLEEP/SEAL/CONFUSE 可选 turns=1..99；省略或 0 沿用旧战斗全程。有限效果在第 r 轮施加，经过当前轮剩余部分及后续 turns 个完整回合，在 r+turns 轮结束时清除。该语义刻意不采用“施加后立刻扣一轮”，即慢速施法不会浪费持续时间。重复施加同种状态按最新定义刷新，不叠加。战斗结束清理非毒状态和所有临时修正，不写入存档。现有睡眠、混乱、封印、倒地、毒结算顺序不变；不引入睡眠受击解除或随机命中。CLEANSE 对存活友军（可单体、全体、自身）清除毒/眠/封/乱，不移除属性增减益；power=0，不恢复 MP。

## BUFF / DEBUFF

可选属性参数 attackPercent/defensePercent/speedPercent，整数百分比，BUFF 每项 0..100、DEBUFF 每项 -100..0，至少一项非零；power=0，turns=1..99。BUFF 友方，DEBUFF 敌方，可单体或群体，BUFF 可 SELF。以武学 ID 作为目标身上的修正来源，同 ID 重复刷新而不是叠加，不同 ID 加法叠加（即使来自不同施法者）；同样以 r+turns 回合结束为到期边界。效果施加后立即影响当前伤害与防御计算；本轮速度顺序已锁定，下一轮才重新排序。死亡仍取消本轮剩余行动；临时状态不因复活隐式清理。

基础属性=等级属性+永久属性。固定装备加成与基础分开；非成长敌人以固定定义作基础。有效属性=基础×(1+临时百分比之和)+装备固定加成，整数除法向零取整（非负时向下）；采用 BigInteger 中间计算，最终饱和在 0..Integer.MAX_VALUE，不静默溢出。此为明确技术选择，并非用户已确认具体取整与上下限。最大 HP/MP 不在本轮临时修正范围；装备百分比尚未实现，后续统一到同一基础公式。原永久增益和装备固定修正规则不变。

```properties
# 示例而非正式武学
skill.focus.name=凝神
skill.focus.mp=4
skill.focus.effect=BUFF
skill.focus.power=0
skill.focus.target=SELF
skill.focus.turns=2
skill.focus.attackPercent=25
skill.focus.defensePercent=0
skill.focus.speedPercent=10
```

View 新增不可变状态到期轮次和修正来源快照，definition 暴露当前有效属性；到期生成 STATUS_EXPIRED 记录，UI 显示增强/削弱及状态效果结束，无额外声音。技能结构化记录沿用，修正变化可由前后 View 比较。终局清理恢复静态战斗定义，现有 CharacterState.afterBattle 契约保持。无新存档字段、无正式特效资源。

## 验收及后续

BattleModifierTest 覆盖刷新、毒、解状态、基础与固定装备分离、不同来源叠加、同 ID 刷新、到期、速度下轮重排、削弱、战后清理、非法配置、极值饱和。SkillContentTest 覆盖新旧配置与非法参数。待全量 CI 检验；未声称桌面或集成全部通过。D25.03B 继续处理装备百分比及必要的角色/存档/播放回归；D25.04 再处理 AI、分层菜单与逃跑，其中 [Issue #13](https://github.com/valuetodays/rpg-next/issues/13) 用户报告仓房敌方总攻击第一人，已有源码证据，本轮不修复。第二章、正式角色图片和特效仍按第一章成品制作路线执行。

## D25.03B 装备百分比与统一属性公式（2026-12-17）

D25.03A PR #14 / CI #226 SUCCESS 已合并至 main `bd5626b54fb6251192c838066a78aacd20b1f261`。B 新增装备五项可选百分比，统一基础/固定/百分比来源及单次取整，保留现有装备与存档格式；角色和会话回归已提交，B CI 待核验。详见 docs/design/d25-03b-equipment-percent.md。临时 HP/MP 上限、装备免疫/回合恢复仍非本轮范围。下一步 D25.04 优先 Issue #13，敌方技能、分层菜单、逃跑分批处理；不启动第二章或 RC2，集中实机验收。
