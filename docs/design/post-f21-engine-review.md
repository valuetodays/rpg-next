# F21 后的通用引擎能力复核

基线 main `d202108a89033466c8214d20dbdf1bad38596d98`，最近 FULL #880，838 项。结合[引擎手册](engine-instruction-reference.md)、[F18–20](f18-f20-engine-capabilities.md)、[战斗研究 §26](f21-combat-damage-model-research.md) 和实际代码重新排序。

| 优先顺序 | 能力和现状 | 处理 |
| --- | --- | --- |
| 本轮 | F13 重放能核对在队、背包、装备和事件结果，但无法直接定位哪位成员在结算或重载后丢失资源、武学或中毒状态 | 补只读断言，复用现有会话，不增加产品指令 |
| F13 续作 | F21 有合成序列，真实路线仅两种遭遇。现有 F15 记录单次战斗 | 在真实重放中自动对比战前战后资源差额，区分战斗消耗、升级和剧情奖励。暂不合并统计口径 |
| 复核时的玩法候选 | F14 已支持组合条件和整数变量，F18 可独立习武，F19 有资源事务，F20 有动态障碍 | 非线性任务需要明确多目标、失败和回退语义。多阶段战斗需要明确跨阶段状态与奖励。复合武学需要确定效果顺序。保留候选，不自动实施或重排编号 |

图片、第二章、交易与当铺、村西出口、轻功、正式数值调整、RC2 与集中试玩继续暂缓。保持 v22 和综合试玩版不变。

## F13 重放补充

F13 剧情重放补充角色等级、HP、MP、武学及中毒只读断言。新增 GDX 四项，验收结果见下文。仅测试工具，不改产品或存档。

[StoryReplay](../../engine-gdx/src/test/java/com/valuetodays/rpgnext/gdx/StoryReplay.java) 通过 GameSession.characterByIdentity 读取已取得角色，使用持久 CharacterState。战斗中的实时 HP 与临时异常不属于本功能。使用方法见[手册](engine-instruction-reference.md)。不允许脚本设值、写旗标或指定存档路径。

[回归测试](../../engine-gdx/src/test/java/com/valuetodays/rpgnext/gdx/StoryVerificationTest.java) 覆盖新游戏存读档、在已有风筝支线重放中检查入队伙伴的战后和重载状态、未知身份和技能的否定断言、非法参数以及字段级诊断。既有重放样例文件不变。验收需比对 #880 标识及 F21.09 基线。

## 工程验收

F13 角色重放断言 [PR #326](https://github.com/valuetodays/rpg-next/pull/326) 已合并，[PR CI #883](https://github.com/valuetodays/rpg-next/actions/runs/52471560108) 和独立 [Main CI #884](https://github.com/valuetodays/rpg-next/actions/runs/52472709773) FULL SUCCESS。main `e345c52622bdc716d4ec29692ea2a0c000d0e246`，每轮 177 XML，842/842（Core 370、GDX 472），零失败、错误及跳过。保留 #880 全部 838 个测试标识，新增 4 项。F15 205 行排序后相同，F21 九组输出与基线一致。plan、五阶段、audit、build 和生产 JAR 隔离检查通过，errors=[]。Unicode 自检通过，桌面启动因 WGL/OpenGL 缺失而 BLOCKED_ENVIRONMENT，未进行玩家验收。

base d202108a89033466c8214d20dbdf1bad38596d98，head 65d83bcbb875ddb40da0a5c3db26dcfb231c3c82，preview 8176c3e78690e2bcf30dc2300efaedde4a0dbcb5。按测试报告、plan、audit、desktop 顺序，PR 18123569944 / 18123252759 / 18124511048 / 18124162165，Main 18124257504 / 18123763057 / 18124686776 / 18123883085。两轮均核对归档 SHA-256，并独立执行 F21.09 基线检查。当前覆盖新游戏实际数值、风筝战后技能与未中毒状态、重载和错误诊断，尚未通过剧情重放验证中毒为真的路线。

## F13 战斗资源差额

F13 剧情重放新增 battleDelta，区分战斗、胜利结算和紧随其后的剧情净变化。新增 GDX 四项，验收见下文。仅改测试和文档。

沿用现有胜利重放和 GameSession。按战斗实际参战身份记录 HP、MP、经验与等级，另记录共享背包和银两。确认前保留终局，确认后按 pendingDrops、遭遇银两、afterBattle 和 gainExperience 核对实际结算。该检查覆盖结算接线，复用生产规则，不独立重算掉落上限和成长公式。紧接的 drain 单列剧情变化。详见[指令手册](engine-instruction-reference.md)。

验收覆盖 v22 风筝支线、临时副本中的非零经验与升级、银两和金疮药掉落、存读档后拒绝陈旧数据、无效角色与物品、错误阶段和错误差额定位。临时副本只在 JUnit 临时目录中生成。不改变 F15、F21 的模拟口径，也不新增战斗决策或正式指令。

### 战斗资源差额验收

F13 战斗差额 [PR #328](https://github.com/valuetodays/rpg-next/pull/328) 已合并，[PR CI #888](https://github.com/valuetodays/rpg-next/actions/runs/52480060479) 和独立 [Main CI #889](https://github.com/valuetodays/rpg-next/actions/runs/52481100786) FULL SUCCESS。main `e6c9e9444f6b48e4d4b36924bc8cbf69c4fadab1`，两轮各 177 XML、846/846（Core 370、GDX 476），零失败、错误及跳过。保留 #884 全部 842 项，新增 4 项。F15 205 行排序后相同，F21 九组输出与基线一致。plan、五阶段、audit、build 和生产 JAR 隔离检查通过，errors=[]。Unicode 自检通过，桌面启动因缺少 WGL/OpenGL 而 BLOCKED_ENVIRONMENT。未进行玩家验收。

[初轮 #887](https://github.com/valuetodays/rpg-next/actions/runs/52479147972) 因手工估计风筝战消耗 6 MP 而失败。实际 FIGHT mp/char_a 为 -3，F15 kite-first 路线在夺鸢前和后续仓房战前分别为 12、9。修正测试和手册，保留精确断言。临时副本另验证结算时 +20 经验、主角升一级、+7 两、+2 份金疮药，未将这些奖励写入正式内容。仅支持胜利重放阶段净值，不推断同阶段各次收支，也未扩展逃跑或战败。

base ff7868cc1e3803d1a3012ef13eddf78f8bd0704d，head 1dfaacd277886694c5a14226217481e36c949d30，preview 5011c277e6ffe0e6a54b4ddbc2dd7dbbd3defe8e。按 XML / plan / audit / desktop 顺序，PR 18126499018 / 18125764544 / 18127722300 / 18125939824，Main 18128845477 / 18127197773 / 18127757417 / 18128346324。已核对归档 SHA-256，两轮均通过 F21.09 检查。

## F13 战败、恢复与逃跑

F13 战败、读档重试和逃跑重放，新增 GDX 四项，验收见下文。只改测试和文档。

复用 F16 战败回标题和同会话磁盘恢复流程。战前仅在可保存状态写测试目录固定槽，读取时校验字节未变和会话快照全等，禁止跨次重放使用旧文件。用 v22 夺鸢战真实防御至败、确认无奖励、恢复后再战获胜并复核旗标和存读档。标题态诊断不能再读取已释放的地图。

正式夺鸢战验证禁逃。允许逃跑的测试仅在临时导出的副本中使用 ENTER 首动作战斗，令敌人先攻、逃跑率 100%。确认保留实际伤害、无经验银两与掉落、再次进入可战斗并获奖。只核对确定性命令结果，不估计概率。详见[手册](engine-instruction-reference.md)。

### 战败、恢复与逃跑验收

F13 战败、恢复与逃跑 [PR #330](https://github.com/valuetodays/rpg-next/pull/330) 已合并，[PR CI #892](https://github.com/valuetodays/rpg-next/actions/runs/52489413155) 和独立 [Main CI #893](https://github.com/valuetodays/rpg-next/actions/runs/52490630025) FULL SUCCESS。main `e36e19dd04118765bd2d3e59c6c26ccd5b8451d7`，两轮各 177 XML、850/850（Core 370、GDX 480），零失败、错误及跳过。保留 #889 全部 846 个标识，新增 4 项。F15 205 行排序后相同，F21 九组输出与基线一致。plan、五阶段、audit、build 和生产 JAR 隔离检查通过，errors=[]。Unicode 自检通过，桌面启动因缺少 WGL/OpenGL 而 BLOCKED_ENVIRONMENT。未进行玩家验收。

v22 夺鸢战防御至实际战败，标题校验临时存档字节，读回完整快照，重试胜利并在再次读档后确认 paper_kite_taken。拒绝未败先读、跨脚本旧槽、错误遭遇和正式禁逃。隔离副本先受 5 点伤害，逃跑后经验、银两和金疮药均无奖励，读档后仍为 43 HP、12 MP。再次进入后胜利，得到 20 经验、12 两、1 份金疮药。仅验证固定选择下成功逃跑和禁逃，不覆盖随机失败分布。

base b25d0ed68c8e61eb41ca40b174da924da7a8b2ba，head cff8709119323d7d99f01438bce77125289e6278，preview 2b2a463932acd8bf3c11165fd488c868eea1848f。按 XML / plan / audit / desktop 顺序，PR 18131985902 / 18130659172 / 18132340438 / 18131686368，Main 18131807142 / 18131627922 / 18132181956 / 18132695815。两轮均校验 SHA-256 并独立运行 F21.09 检查器。

## F22 研究启动

非线性任务已进入[设计和隔离原型](f22-nonlinear-tasks.md)。多阶段战斗和复合武学仍未排期。

## F23 多阶段战斗

[研究、实施与实测](f23-multi-stage-battles.md) 见 §1–8。已接入引擎并在隔离内容验证，正式剧情未启用。复合武学仍保留为候选。

## F23.06 后续能力复核

[结算与模拟器](f23-multi-stage-battles.md) §9–12 已覆盖满背包、装备占用、银两上限、战后对白与多阶段模拟。后续优先检查现有能力在外置内容中的可用性，例如阻断主线的超额奖励、阶段触发是否可达、连续强制战的资源消耗。上述为候选检查方向，尚未实施。复杂分支战中对白和复合武学仍需明确玩法后再排期。

## F23.07 外置内容复核结果

[隔离实验与验收](f23-multi-stage-battles.md) §13–14 已覆盖上述三个方向。正式 v22 扫描仅提示风筝支线 5 两奖励的余额空间。阶段阈值与连续强制战已用临时内容验证。静态审查仅覆盖直接条件，重放仅覆盖指定路线与策略。未调整正式内容或战斗平衡。
