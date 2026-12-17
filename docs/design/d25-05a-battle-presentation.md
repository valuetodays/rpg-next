# D25.05A — 武学表现时间轴与外置映射

2026-12-17。基线 main `ebf0a852d32e9a8a1cfeae2eafcdaeb84287124e`，PR #18 / CI #234 SUCCESS 已合并。D25.05 拆分为 A 表现时间轴、后续 PNG/音效资产接口、分类数据文件契约与综合回归；不在 A 同时迁移规则文件格式。

## 现状与契约

保留 BattleEngine 一次整轮结算、ActionRecord.skillId/skillEffect/impacts、before/after 快照。表现层新增 BattlePresentationPlan，以真实可学习/敌方已引用武学的稳定 ID 映射，禁止使用显示名称作为索引。配置位于 manifest.art 所指定的现有外置美术描述文件；旧内容不需新增键。示例仅用于说明，不是正式武学配置：

```properties
battleSkill.slash.windupMs=200
battleSkill.slash.travelMs=500
battleSkill.slash.recoveryMs=300
battleSkill.slash.motion=STATIONARY
battleSkill.slash.cue=SKILL
```

windupMs 与 recoveryMs 1..5000，travelMs 0..5000，整数毫秒；motion=LUNGE/STATIONARY；cue=DEFAULT/SILENT/HIT/SKILL/HEAL（当前已有音效，不是任意外部文件）。只要配置某技能的一个键，就必须提供完整五项；未知技能、未知键、重复键、非法值与缺键拒绝加载，遵守原内容包无回退规则。无映射时沿用 320ms 起手、0ms 飞行、400ms 恢复，原有音效路由。普通攻击、未执行技能等仍走默认时间轴。

## 播放契约

- WINDUP 起手；TRAVEL 可选飞行；RECOVERY 从统一命中时刻开始；FINISHED 已完结。phaseProgress 为各阶段 0..1 进度，可用于后续贴图动画、轨迹和命中效果。飞行长度为零直接进入命中恢复。
- 命中时才将本次已计算的 HP/MP 与状态快照展示；群体技能仍同一次施法、同一命中时刻。所有目标从既有结构化结果提取，不能在表现层重新计算命中或伤害。
- 动作时长可以不同；连续 delta、粗/细帧推进与 skip 共享同一结果；当前长帧只播放最近一次命中音效，防止堆叠。跳过不额外播放音效或执行规则。
- 桌面端使用 profile 的动作方式、命中音效、恢复阶段进度；仍使用当前临时人物资源和临时表现。此次仅实现时间轴、现有音效映射和运动开关，没有新增 PNG 特效、外部音频文件、真正飞行绘制、正式角色动作集，也没有迁移正式规则配置。
- 不新增存档字段、不修改正式武学数值或剧情。旧默认命中时间不变；伤害高亮与浮字调整为以命中后阶段的相对进度计算。

## 验收

BattlePlaybackTest 增加不同武学时长、起手/飞行/命中边界、群体 HP/MP 变化、不同帧分割和跳过一致性；StoryContentBundleTest 验证导出外置包仅改 art 可改变播放参数、不改变规则、原内置包无污染，并拒绝未知技能、重复/缺失/非法配置。新 CI 待核验，未做真实窗口播放或正式特效验收。

下一步：定义并加载外置特效贴图的帧、锚点与阶段绑定，保持无资源的旧内容兼容；分类规则文件使用独立阶段确定格式和迁移方案，保持既有外置包兼容。完成第一章角色美术、武学与剧情特效并验收之前不开始第二章，不发布 RC2、不声明最终冻结。Issue #13 待集中试玩，Issue #1 暂缓。

## D25.05B 外置武学特效（2026-12-17）

A PR #19 / CI #236 SUCCESS 合并至 main `80ae002daedd5b09f167e5c2340af518609dce95`。B 实现 manifest 声明的透明 PNG clip、三阶段绑定、群体轨迹/命中位置、桌面绘制及纹理释放。新增外置包及纯位置回归，CI 待确认；正式资产/武学未改变。详见 docs/design/d25-05b-battle-effects.md。下一步分类数据文件及外置音频；无正式特效验收、第二章或 RC2。
