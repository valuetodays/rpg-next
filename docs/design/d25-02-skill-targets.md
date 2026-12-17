# D25.02 — 武学目标范围、战斗复活、结构化施法结果

2026-12-17；基线 main `de25b02746a4741f4bee6839540bcf8e533e92e8`，PR #11 / CI #222 SUCCESS 已合并。本增量实现 D25.01 第一阶段；正式第一章武学、敌人、物价和剧情配置不变，新 CI 待核验。

## 配置契约

保留 skill.ID.name/mp/effect/power，新增可选 skill.ID.target：

| target | 合法目标 |
|---|---|
| SINGLE_ENEMY | 单个存活敌方 |
| ALL_ENEMIES | 所有当前存活敌方 |
| SINGLE_ALLY | 单个友方；HEAL 要求存活，REVIVE 要求倒地 |
| ALL_ALLIES | 所有当前存活友方，含施法者 |
| SELF | 施法者，HEAL |

DAMAGE/POISON/SLEEP/SEAL/CONFUSE 使用敌方 scope；HEAL 使用友方或 SELF；REVIVE 仅 SINGLE_ALLY，power>0 表示复活 HP，钳制上限，不自动改变 MP 或毒等状态。旧配置省略 target 时保持单体，HEAL/REVIVE 默认 SINGLE_ALLY，其余 SINGLE_ENEMY。状态技能 power=0；既有伤害/治疗公式不变。武学不恢复 MP。

示例（隔离测试配置，非正式新增武学）：

```properties
skill.sweep.name=剑气横扫
skill.sweep.mp=3
skill.sweep.effect=DAMAGE
skill.sweep.power=8
skill.sweep.target=ALL_ENEMIES
```

在 skills 列表及学习链声明 ID 后可用；当前仍为严格 properties 格式，分类外置定义与最终特效资源留到后续。敌方 AI 尚未支持技能。

## 行动与复活

单体指令必须 targetId，群体指令 targetId=null，选择器只列一次群体选项；与 domain 共用合法目标枚举。提交整轮前检查所有指令形状、目标、MP；执行时复核。单体目标不合法则跳过，不重选；群体重新枚举当时合法的存活目标，按稳定 ID 顺序执行；封印、没有合法目标或 MP 不足时不扣内力。睡眠、混乱规则沿用。一次群体施法只扣一次 MP，胜负在整个动作后判断。重复复活同一目标时后一次发现已经存活，不耗费 MP。初始倒地者无本轮指令；本轮倒地者取消其剩余行动，即便随后恢复也不追加行动，下一轮重新收集。当前禁止在选择阶段指定尚未倒地的复活目标。原中毒、死亡、速度、防御规则保留。

## 施法结果及播放

ActionRecord 保留旧字段和构造入口，新增 skillId、skillEffect、不可变 impacts。每条 TargetImpact 包含 targetId、实际 HP/MP delta、状态增加/移除及 revived；包含零效果目标。自疗或群疗的施法者 MP delta 包含该次施法扣费；其他施法者扣费通过 before/after 快照取得。一次施法一个 ActionRecord，群体 targetId=null、旧 amount=0（不能视为无伤害）；单体 amount 仍为实际 HP 绝对变化。已有普通攻击/药品等仍使用原单目标字段及快照，本增量不声称所有动作均有新 impacts。成功技能播放及音效按结构化 effect/ID 路由，群体同时显示多个命中，保留 legacy detail 兼容；现有播放时长及跳过行为不变。没有新增正式特效资产，也没有实现独立外置特效 ID 绑定（后续 D25.05）。

## 验收

SkillTargetTest：群攻一次扣费、稳定目标序、群疗与倒地排除、复活及重复无效、下轮恢复行动、非法 scope/形状原子拒绝、SELF、封印、执行时过滤死目标；SkillContentTest：旧默认与显式配置、非法配置拒绝；BattlePlaybackTest：群体同一时刻命中、只播放一次、HP/MP变化、跳过不改变规则。既有 BattleEngineTest、BattleMedicineTest、ContentBalanceTest、ChapterOnePlaythroughTest 全量回归由 CI 核验。实际桌面尚未验证，未改存档格式。

下一步 D25.03：状态生命周期、临时属性修正、百分比公式与 Buff/Debuff。第一章成品前必须完成正式人物美术及武学/剧情特效；不启动第二章、不发布 RC2、不宣布最终冻结。

## D25.03A 状态生命周期及战斗临时修正（2026-12-17）

PR #12 / CI #224 SUCCESS 合并至 main `8903630e2091beb0953dbce06b53da45ce5c23bc`。有限回合 SLEEP/SEAL/CONFUSE、CLEANSE、BUFF/DEBUFF（ATK/DEF/SPEED 百分比，基础值与固定装备分离）代码与回归已提交，待新 CI。具体规则见 docs/design/d25-03a-battle-status-modifiers.md。保留毒、旧技能和正式第一章内容；装备百分比/必要集成验证留 D25.03B，HP/MP 临时上限独立评估。Issue #13 仓房敌方固定攻击第一名存活角色留 D25.04，未修复。第二章不启动，不发布 RC2。
