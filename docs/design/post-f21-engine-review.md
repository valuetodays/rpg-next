# F21 后的通用引擎能力复核

基线 main `d202108a89033466c8214d20dbdf1bad38596d98`，最近 FULL #880，838 项。结合[引擎手册](engine-instruction-reference.md)、[F18–20](f18-f20-engine-capabilities.md)、[战斗研究 §26](f21-combat-damage-model-research.md) 和实际代码重新排序。

| 优先顺序 | 能力和现状 | 处理 |
| --- | --- | --- |
| 本轮 | F13 重放能核对在队、背包、装备和事件结果，但无法直接定位哪位成员在结算或重载后丢失资源、武学或中毒状态 | 补只读断言，复用现有会话，不增加产品指令 |
| 后续工具候选 | F21 有合成序列，真实路线仅两种遭遇。现有 F15 记录单次战斗 | 优先评估在真实重放中自动对比战前战后资源差额，区分战斗消耗、升级和剧情奖励。暂不合并统计口径 |
| 玩法候选 | F14 已支持组合条件和整数变量，F18 可独立习武，F19 有资源事务，F20 有动态障碍 | 非线性任务需要明确多目标、失败和回退语义。多阶段战斗需要明确跨阶段状态与奖励。复合武学需要确定效果顺序。保留候选，不自动实施或重排编号 |

图片、第二章、交易与当铺、村西出口、轻功、正式数值调整、RC2 与集中试玩继续暂缓。保持 v22 和综合试玩版不变。

## F13 重放补充

F13 剧情重放补充角色等级、HP、MP、武学及中毒只读断言。新增 GDX 四项，预计 177 XML / 842 项，待两轮 FULL。见 docs/design/post-f21-engine-review.md。仅测试工具，不改产品或存档。

[StoryReplay](../../engine-gdx/src/test/java/com/valuetodays/rpgnext/gdx/StoryReplay.java) 通过 GameSession.characterByIdentity 读取已取得角色，使用持久 CharacterState。战斗中的实时 HP 与临时异常不属于本功能。使用方法见[手册](engine-instruction-reference.md)。不允许脚本设值、写旗标或指定存档路径。

[回归测试](../../engine-gdx/src/test/java/com/valuetodays/rpgnext/gdx/StoryVerificationTest.java) 覆盖新游戏存读档、在已有风筝支线重放中检查入队伙伴的战后和重载状态、未知身份和技能的否定断言、非法参数以及字段级诊断。既有重放样例文件不变。验收需比对 #880 标识及 F21.09 基线。
