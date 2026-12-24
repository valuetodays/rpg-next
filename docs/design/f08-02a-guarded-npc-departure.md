# F08.02A · 受保护 NPC 跨图事务能力

日期：2026-12-24。用户确认正式推进 F08.02；F08.01 小屋 3×3/8×7 版本 [PR #109](https://github.com/valuetodays/rpg-next/pull/109) / [CI #445](https://github.com/valuetodays/rpg-next/actions/runs/51511153549) / [main #446](https://github.com/valuetodays/rpg-next/actions/runs/51511544571) FULL SUCCESS（429/429，0 failure/error/skipped）。main 基线 `587b0ca27ac95d8af501b661c2e80ec899966665`。本增量独立解决通用引擎缺口，不改变正式 v8 内容、存档格式、剧情台词、任何地图资源和 NPC 身份。

## 原因与复现

原 NPC_CROSS 为独立的可在场景中多次执行的指令，跨图后不会回滚已提交的世界 NPC 位置信息。COMMIT_FLAGS 必须为事件终结动作，守卫及会话校验失败时不写 flags。用原动作链 MOVE_TO→NPC_CROSS→COMMIT_FLAGS，故意令后一守卫不满足，可观察 NPC 已离开源地图而任务仍未完成。若反转顺序则违反终结动作验证；直接将旗标先置为完成也违反家书持信及原子终态约束。WorldNpcCrossingTest 新增隔离复现，保留旧 NPC_CROSS 行为与厨房既有演出，不把旧指令暗中改为事务。

## 通用指令

NPC_CROSS_COMMIT = NPC_CROSS + COMMIT_FLAGS 的单一终结操作，字段 identity、route、expected、updates；route 与旧跨图格式一致。仅允许 PLAYER + ALL、事件最后一步、当前场景为 passage source，不能与 SET_FLAG 混用或并行；其他守卫字段、写入 flag 引用验证使用现有 CommitFlags。旧 NPC_CROSS 的入口/返回、例程不变。

运行时先核验 source world identity、源格实际 settled/locked、目标地图安全几何（catalog 已验证）、远端 NPC 占位冲突；未通过不触碰旗标和 NPC 台账。随后调用 GameProgress.commitFlags 完整守卫与会话 roster 校验；失败不移除源 NPC、不移动世界身份、不完成 ONCE。通过后在同一个 scheduler 同步步骤移除已经预检的 idle actor 并写目的地台账/朝向和 START cursor，无帧间隔、无玩家转场。该操作仅支持源图离开，不支持向当前活动图到达时原子更改 flags，从而不引入需要回滚的目标预留冲突。保留原剧情移动，拒绝时可能已实际走到离开格（不回滚已播放的走动）但 NPC 仍可交互、可保存和重试。明确区别于试图回滚此前所有剧情动作。

## F08.02B 正式接入约束（不在 A 激活）

- 保留用户确认独立 3×3 大地图小屋、8×7 室内，两张床和修补物；原商人、脚夫、家书、沈柳台词、任务旗标与 scope、无额外奖励全部不变。
- EventCatalog.routineKeepClear 将玩家门触发区、出生点、其他演员锚点及场景站位排除于 NPC passage。F08.01 候选门 (10,9)、玩家出屋 (9,9) 不变；正式 NPC 出屋到 M01 的到达格候选 (10,8)、回屋离开格候选 (10,10)，与玩家门分离，等待格仍 (10,7)。NPC 屋内门侧 (1,2)，玩家入屋 (1,3)，家中锚点 (4,3)。回家演出走过 (10,8)、(10,9)、(10,10)，NPC 场景步进不可触发玩家门。正式激活前需以真实 catalog、剧情走位、持信拒绝提交、四来向验证这些候选坐标，若被其他事件保护则据实调整候选 passage 而不调整用户确认的大小与布局。
- HOME、VISIT 共享同一永久人物身份，实际名册/安装契约先核查；接任务/交信分别使用受保护离开终结动作。目的地本地 NPC routine 走向等待/生活锚点，源地图不留副本。存读档与门触发、失败后重试需独立实际 GameSession 测试；不关闭 #78。未经集中试玩不声称视觉验收。无正式美术、第二章、RC2。

## 验证

1. 隔离复现旧分离动作失败会留下跨图状态，证明不能直接照搬。
2. 新动作守卫失败、会话校验失败、远端目的格被另一个永久 NPC 占用：不交付 flags、不消耗 ONCE、不丢 NPC，释放条件后重试。
3. 成功时 flags、唯一世界 NPC 台账及 ONCE 同步，玩家地图与格不变，磁盘保存恢复一致。
4. 非终结、混用 SET_FLAG、从目标图调用均禁止；真实 ContentLoader 从外置配置解析新指令。
5. 保留全部 429 项原测试并执行新增测试，要求 hosted FULL PR/main 五阶段和精确 Ruleset 门禁；实际桌面 BLOCKED_ENVIRONMENT 不代表视觉验收。

状态：通用实现与隔离验证提交，FULL CI 待验证。正式剧情 F08.02B 尚未激活。

首次 [CI #447](https://github.com/valuetodays/rpg-next/actions/runs/51512403644) core 235 项、2 failure，gdx 未运行。解析真实 XML：磁盘重试夹具临时写入未声明 ready flag 导致保存恢复拒绝（引擎严格校验正常）；远端阻塞夹具的 blocker 正常触发独立 b/incidental ONCE，原断言错误要求所有 completedOnce 为空。修正为已声明 incidental flag、分别断言 b/incidental 完成与 a/guarded 未完成；保留全部交易、持久化及重试断言，生产 Java 不改，待全套复验。

第二轮 [CI #448](https://github.com/valuetodays/rpg-next/actions/runs/51512812449) core 235 项、1 failure：阻塞场景已通过，磁盘重试的 guard 已更为 incidental，但 retry 写入仍误用旧 ready（第 115 行 done 未完成）。将 retry 也同步改为已声明 incidental，并在执行前断言该标志；生产 Java、实际验证要求不改，重新 FULL 验证。


## 最终验证

F08.02A [PR #110](https://github.com/valuetodays/rpg-next/pull/110) 合并至 `56cf82a50e8097a5e7bfdb68f23e4c2df7e30a92`；[PR CI #449](https://github.com/valuetodays/rpg-next/actions/runs/51513218776) 与 [main CI #450](https://github.com/valuetodays/rpg-next/actions/runs/51514006535) FULL SUCCESS，各下载实际 JUnit XML：435/435（235 core、200 gdx），0 failure/error/skipped；五阶段 success、audit errors=[]、最终 build success，delivery 按策略 skipped，桌面 BLOCKED_ENVIRONMENT。精确 PR head d54b9a290b340e9f170f9d75875d301f6a2e56e8、base 587b0ca27ac95d8af501b661c2e80ec899966665、merge preview 6ce511e32ab945c5024dbdbb8740e55e4aa3ff26 均核验，Protect main active、无 bypass。

A 工程完成；后续 [F08.02B1](f08-02b1-interaction-portal.md) 先补正式加载器的墙门缺口，再进行 B2 正式 NPC/剧情接入。
