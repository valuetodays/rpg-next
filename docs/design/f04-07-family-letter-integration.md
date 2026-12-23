# F04.07 ·《迟到的家书》回访与正式接入

2026-12-23 · 基线 main `b002b322e5a945e121668fca3f8692c6bb5182b2`，F04.06 PR #69 / CI #355、main CI #356 SUCCESS。依据[正式剧本 F](f04-02-family-letter-script.md)。

- 将已验证 A–E 事件、任务 q03、道具 q03_letter 原样纳入第一章正式属性资源；M01 与 M02 原地图、演员、日常事件不变。正式内容版本 chapter-01-classified-v3。删除重复 q03 测试剧情，测试加载正式资源，仅在明确需要时附加测试控制事件。
- M01 老人完成回访：任意领队（实际收信事实 q03_completed），重复优先级 10，原日常保留。
- 商人待交提示：实际 char_a 和 char_b 在队、已取得未交且未完成；重复优先级 10。普通一次日常优先级 50 不变，默认 0 不变。
- 商人完成告知：实际双人在队、已交并完成、尚未告知；ONCE 优先级 80、ALL 锁、短 scope chapter01.q03.report 由 char_a 回答；恢复 scope 后终止 COMMIT_FLAGS 保存 q03_merchant_informed。只确认已交，不透露信文、不推断儿子会回家。完成不依赖告知，无额外任务、道具、银两、战斗或奖励；告知后原普通对白继续可用。
- 通用 WAIT 使用逻辑秒数，0.3 秒停顿已经是现有引擎能力，无需额外支线生产 Java。参考[指令契约](engine-instruction-reference.md)。F04.06 实际事件精确断言转向与四段逻辑停顿；核心已有通用调度、确认门控、时间分片回归，并新增独立 0.3 秒分片与确认不可跳过的回归。

## 自动化门禁

正式加载、前置主线限制、全部 A–E 原测试改用正式内容、阶段性回访、双人缺席及重新加入、告知前后存读档、旧 scope 保持、原对白回退与无奖励断言。待 CI；F04.08 将增加整章综合运行回归。无生产 Java、正式地图、正式美术或第二章变更。当前版本存档测试，不承诺旧开发存档兼容；实际画面与对白节奏统一试玩验收。

CI #357 首轮：核心通过，engine-gdx 171 项中新增独立回访测试 1 项失败；JUnit 证实未消耗 priority 50 的原 elder_chat，先于 priority 10 回访正确分派。补充真实缺席断言及原一次日常对白互动，再验证重复回访；生产内容和优先级保持不变。复测 [CI #358](https://github.com/valuetodays/rpg-next/actions/runs/51249037738) SUCCESS，合并 [PR #70](https://github.com/valuetodays/rpg-next/pull/70)，main 6fe404cc， [main CI #359](https://github.com/valuetodays/rpg-next/actions/runs/51249933743) SUCCESS。
