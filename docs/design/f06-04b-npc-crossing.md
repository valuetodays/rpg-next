# F06.04B · NPC 独立跨图动作

2026-12-23 · [F06 方案](f06-inn-kitchen-npc-routines.md)。F06.04A PR #89 / CI #393 / main CI #394 SUCCESS，main `f644313671bcd86f0fc333f29aa25043ac8f9d1e`，两次 406 JUnit（215 core、191 gdx）0 failure/error/skipped；E05/native rollback/Unicode 自检 PASS，实际桌面 WGL BLOCKED_ENVIRONMENT。

## 外置指令

沿用 HOME/VISIT 永久身份和本地图 routine 定义。NPC 专用 passage 字符串格式为 `sourceMap/exitX,exitY/destinationMap/arrivalX,arrivalY/FACING`。源地图及目的地图必须不同，两地图均声明同一永久身份的槽；门侧格必须可通行，不得占用默认玩家出生点、玩家传送范围、返回出生格、其他演员锚点和保护格。NPC 门侧格独立于玩家真正触发传送的格，资源作者负责让门侧格在画面上合理对应门。引擎不进行任意全世界寻路或模拟。

- 普通 routine 例：`WAIT:0.25;CROSS:a/3,2/b/4,2/UP`。CROSS 必须是本地图最后一步，且 routine 仍需正 WAIT；到门口前逐格寻路，到门口后目的被占以 0.25 秒重试；成功移除当前槽并更新世界账本，目标的 routine 从 START 开始；玩家不在目标地图时立即冻结，不自动执行其 routine。配置反向 routine 可在玩家处于目的图时验证回程。
- 剧情 `NPC_CROSS`（属性 `identity=char_zz`、`route=a/3,2/b/4,2/UP`），必须 PLAYER/ALL 锁，不能放入并行组。先用现有 MOVE_TO 实际行走至源门侧格，再 CROSS。可在仍处于源图的同一剧情内通过反向指令使 NPC 返回，但离屏人物必须已经位于反向源格；不模拟离屏行走。一个事件场景必须是 passage 的其中一端。回到活动地图即加入当前场景锁，支持后续 MOVE_TO/FACE；离开后清理该槽 pose 及相机引用。不会调用玩家 TRANSFER、不触发玩家入口或 NPC incidental ENTER/LEAVE。

## 原子边界、阻塞和存档

源格须为活跃已提交位置且 idle；远端源必须为账本准确位置。目标静态几何装载时校验；远端目标检查已提交/待出现世界 NPC 占用，活动目标另检查实际占用与格移预留。成功移除/添加槽和更新账本是同一逻辑边界。日常被堵安全重试，剧情被堵立即失败而不丢人物（ALL 锁下等待玩家让路可能死锁）；后续可按内容设计重试。取消发生在跨图前不会位移；跨图已提交后沿用现有场景非事务式移动语义，取消不凭空回滚人物，不能把提交后才要求确认的事件视为事务。剧情作者须将有取消可能的关键选择置于不可逆行动之前。

当前 V4 存档无需改格式，跨图处的完整提交及等待游标使用同一账本；活动场景和格移中仍禁止存档。保留 F06.04A 的离屏冻结及严格身份集合校验。跨修订新增/删除世界身份的存档演进不是本轮事项。

## 测试门禁

隔离双地图：实际格移、双向 NPC 过门、玩家不切图、无 incidental 触发、离屏冻结、V4 磁盘往返；阻塞源格、离屏人物占目的格和活动地图占目的格；剧情内远端返场后继续走位、失败重试、取消前后位置语义；拒绝错误源、地图、保护格、非末尾跨图与未锁剧情。旧 properties 真实加载 routine/剧情指令；完整既有测试、外置包 E05 及 Unicode。正式 v6 资源不变；无正式美术、第二章或 RC2。CI 待核验，F06.05 再正式厨房接入。

## 首轮 CI 与下一步必要补充

CI #395：223 core 测试其中两条新用例失败，均是读档后没有先采样无方向键的释放帧，实际玩家未移动导致后续断言失败；修正输入序列，不更改引擎的方向键保护，等待复验。

F06.05 的伙计需要在玩家一直留于大厅时仍可返回。A/B 的离屏冻结无法实现此体验；在启用正式厨房前增加 F06.04C 受限离屏返程能力，以外置配置显式启用、逻辑时间/菜单及场景暂停、当前存档与占位安全为门禁；不引入全世界 NPC 模拟。保持 A/B 已验证的未启用默认冻结语义。


## 工程验收

F06.04B [PR #90](https://github.com/valuetodays/rpg-next/pull/90) / [CI #396](https://github.com/valuetodays/rpg-next/actions/runs/51329136346) / [main #397](https://github.com/valuetodays/rpg-next/actions/runs/51329915857) SUCCESS，main `36946ea384fecea5fd0023fd123b0261cd4039a3`；两次 414 JUnit（223 core、191 gdx）0 failure/error/skipped，E05/native rollback/Unicode 自检 PASS，桌面 WGL BLOCKED_ENVIRONMENT。 两条 CI #395 用例修正方向键释放采样，复测全过。下一步 [F06.04C](f06-04c-offscreen-return.md)。
