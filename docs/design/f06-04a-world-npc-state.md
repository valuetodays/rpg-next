# F06.04A · 世界 NPC 永久身份、占用与持久化

2026-12-23 · [F06 方案](f06-inn-kitchen-npc-routines.md)。前置 F06.03 PR #88 / CI #391/main #392 SUCCESS，401 tests。

## 分批边界

A 固定身份、当前位置和日常状态的持久化及安全 materialization；B 才实现独立 NPC 的过门命令、门口行走、目的位置预留、剧情接管/取消/失败、跨图当下的状态提交。此阶段不会让 NPC 自主跨图，不把 player TRANSFER 当作 NPC 行为。正式 v6 内容及剧情不启用。

## 外置数据与身份

可选 `map.<map>.actor.<slot>.worldNpc=char_zz:HOME`，另一个地图可声明同一永久 ID 的 `char_zz:VISIT`。char_zz 仅测试身份示例；永久 ID 遵循 char_[a-z]+；每个 ID 全目录恰好一个 HOME、每地图最多一个槽，VISIT 只是外置人物名/锚点/事件引用等局部定义，不代表默认实例。跟踪槽必须是普通无条件 NPC，不得 SCENE_ONLY、flag presence，亦不与可玩人物/领队/现有可玩场景身份槽重叠。普通静态、临时演员、未配置身份的地图对象语义不变。

RuntimeCoordinator 持有单一以永久 ID 为键的世界账本（地图、已提交格、朝向、本地图 routine 游标/剩余等待）。新游戏从 HOME 初始化。只有所在地图的匹配槽可实例化；切玩家地图前记录活动地图，目标地图按账本实际格重建；没有离屏时间模拟，等待冻结；不因玩家离开/返回而重置人物。当前位置被玩家或其他演员占用时留在账本、暂不出现在占用表，原格空闲再按稳定顺序安全出现；不强制移位/穿越/冒用其他槽。待出现状态允许稳定存档，恢复验证确有实际占用才可缺席。已开始的格移仍走 F06.03 稳定边界；诊断 resetMap 仅保留已提交位置，不等同正式剧情。

## 当前版本存档

SaveFile v4：新增确定性排序的世界 NPC 条目及当前地图未跟踪普通 routine 游标，包含有限等待与合法索引、已提交位置及朝向。当前地图跟踪槽状态与账本必须一致，未知/缺失 ID、未声明地图槽、越界、非法游标及错误存在性拒绝；占用校验重用 GridMovement。没有单独全世界位置的第二份长期真值。未配置 worldNpc 的局部 routine 只持久化当前地图游标，玩家重载其他地图/返回仍按原行为重建。旧 v3 开发档明确不兼容（用户已授权发布前不迁移）；当前 v4 的完整性/原子替换及同引擎内容更新回退仍验证。A 对当前目录的 world NPC ID 集合严格匹配；未来正式内容新增/删除身份时的存档目录演进需要另行设计，不放宽本阶段损坏数据校验。

## 自动门禁

- 两个地图同一永久 ID 多槽但仅 HOME 实例；实际玩家双向切图、离屏冻结、当前磁盘存读档、位置/朝向/剩余 WAIT 后续行为保持。
- 目的格占用时不复制/挤开玩家，待出现期间保存/恢复，玩家离开后安全出现。
- 重复/缺 HOME、非法身份/角色绑定重叠、错误地图/位置/朝向/游标/缺失账本拒绝。
- 真实旧 properties 外置数据注入，GameSession 当前 v4 磁盘往返；未跟踪局部 routine 当前快照恢复不重启等待。
- 原全量测试、E05 续接/同引擎安装回退、原生和 Unicode 继续验证；实际桌面与集中实机待执行。

CI 待核验，下一步 F06.04B 独立 NPC 跨图动作。无正式美术、第二章开发或 RC2。


## 工程验收

F06.04A PR #89 / CI #393 / main CI #394 SUCCESS，main `f644313671bcd86f0fc333f29aa25043ac8f9d1e`，两次 406 JUnit（215 core、191 gdx）0 failure/error/skipped；E05/native rollback/Unicode 自检 PASS，实际桌面 WGL BLOCKED_ENVIRONMENT。 [PR](https://github.com/valuetodays/rpg-next/pull/89) · [PR CI](https://github.com/valuetodays/rpg-next/actions/runs/51316358160) · [main CI](https://github.com/valuetodays/rpg-next/actions/runs/51317372189)。下一阶段 [F06.04B](f06-04b-npc-crossing.md)。
