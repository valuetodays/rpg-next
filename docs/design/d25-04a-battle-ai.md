# D25.04A — 敌方与不可控角色战斗 AI

2026-12-17。D25.03B PR #15 / CI #228 SUCCESS 已合并，main `b849fb03cf5fd95c2064561577f34fe21ed3f760`。本轮针对 [Issue #13](https://github.com/valuetodays/rpg-next/issues/13) 并实现可配置武学 AI；新 CI 待验证。

## 目标策略

移除默认 firstOpponent 固定选择，改用 RANDOM：从稳定 ID 排序的存活对手中通过会话已有 Choice 选取索引；真实游戏为 ThreadLocalRandom，自动化可注入确定性选择。不同敌人独立选择，可能同轮集中攻击，不强制平均分配。LOWEST_HP 按当前绝对 HP 升序、同值 ID 升序；FIRST 为显式确定性集中策略，不再是默认。单一合法目标不消耗随机选择。倒地目标不可普通攻击。整轮收集时确定指令，执行前复核，失效仍按已有规则跳过，不自动改目标。

## 武学策略

敌人可选配置 encounter.ID.enemy.ID.skills（逗号分隔已定义武学 ID，优先顺序）与 aiTarget（RANDOM/LOWEST_HP/FIRST，缺省 RANDOM）。现有敌人未配置技能，继续普通攻击；正式第一章敌人数值与武学不变，仅默认目标策略改变。AI 按武学列表顺序检查 MP、封印及合法目标，并要求有至少一个有意义的目标：伤害与复活直接合法，治疗 power>0 且至少一目标当前 HP<=最大值50%，单疗优先最低 HP 比例；解状态需要有状态；状态技能避免重复已有同类状态；增减益避免已有同技能 ID。群体技能选中后仍按完整合法范围施法，不只影响触发选择的目标。没有可用技能回退普通攻击；睡眠/混乱在收集时 WAIT，执行仍由原状态规则决定。不可控队友也使用相同决策器，其成长链技能列表为优先顺序。玩家选择不变。现阶段无需行为树、技能权重、预测或重选，治疗阈值及策略为本轮工程默认，待成品平衡后调整。

示例（非正式配置）：

```properties
encounter.chapter_hired.enemy.chapter_shortknife.mp=3
encounter.chapter_hired.enemy.chapter_shortknife.skills=slash
encounter.chapter_hired.enemy.chapter_shortknife.aiTarget=LOWEST_HP
```

## 验收

BattleAiTest 覆盖两个存活目标、低 HP、倒地排除、群体一次付费、内力回退、治疗/增益/减益优先级与封印、非法随机索引整轮未开始。BattleAiContentTest 读取实际仓房遭遇与沈舟/柳清禾真实角色定义，注入交替选择，验证两名敌人能够分别攻击双方队员；验证配置引用与策略校验。现有第一章四条路线及平衡回归仍由 CI 验证（固定选择源0保留旧测试轨迹）。实际仓房随机目标试玩尚未进行；Issue #13 不在本轮关闭，待合并与集中玩家验收。下一阶段 D25.04B 分层菜单及逃跑，第一章剧情强制遭遇不得被逃跑绕过。第二章不开始。

## D25.04B1 分层战斗菜单（2026-12-17）

基于 D25.04A PR #16 head `4ef03cb4fe9cfb2f9204194f1ab50ae7ecd5858f`，新增分类→武学/物品→目标→整轮确认的桌面菜单及核心导航测试；共享药品预留与原直接接口保持兼容。详见 docs/design/d25-04b1-battle-menu.md。待 A CI/合并及 B1 CI；逃跑独立到 B2，不开放仓房强制战斗逃跑。未做实机，不启动第二章、RC2 或最终美术。
