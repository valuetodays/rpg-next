# F10.07B2a · 固定本地 NPC 迁移与旧存档兼容（隔离）

日期：2026-12-25。关联 #121、#118、#120。状态：工程候选，待 FULL PR/main；正式 v19 不变。

## 基线及约束

F10.07B1 [PR #171](https://github.com/valuetodays/rpg-next/pull/171) / [PR CI #549](https://github.com/valuetodays/rpg-next/actions/runs/51740163503) / [main CI #550](https://github.com/valuetodays/rpg-next/actions/runs/51745482665) FULL SUCCESS，main `8889555c2c9ca4afd2e66570586b269b101bb524`，两次实际 XML 均539/539（255 core、284 gdx），0 failure/error/skip，EquipmentShopInteriorCandidateTest 3/3，audit errors=[]、desktop BLOCKED_ENVIRONMENT。[证据](https://github.com/valuetodays/rpg-next/pull/171#issuecomment-8059855988)。 B2a 隔离候选：可选外置固定本地 NPC 迁移规则，专门识别旧 M01 equipment_vendor (31,13) 并仅移除其位置/朝向，校验旧完整占用及原3格柜台、目标 M09 固定唯一 NPC；剩余存档继续原严格 restore。无规则原有拒绝行为不变，存档格式4不变、无版本来源证明、无需手改档，旧档原文件不改。正式 v19 不变；保留539旧测试，新增3项（预计542）；待 FULL PR/main 后 B2b 正式迁移。反向读取新 M01/M09 档不保证兼容，保留更新前存档；真实桌面待集中验收。F10.09B、F10.10、#122、正式美术、第二章、RC2 暂缓，不关闭反馈。

## 为什么不能直接提升正式版本

SaveFile VERSION=4 的完整性摘要和 DTO 并未记录内容 revision。不能仅凭存档断言其来自 v19；也不能把未知 NPC 通通裁剪。B1 的候选验证旧村庄存档包含旧柜台掌柜，仍严格拒绝，保留该回归。旧掌柜为地图本地固定角色，不属于永久 NPC ledger、例行游走或队伍身份；旧 M01 (31,13) → 新 M09 (6,5) 的内容定义已经 B1 验证。迁移只识别明确声明的旧形状，而非版本鉴定或任意存档修复。

## 可选外置契约

在候选外置 chapter-01-map-content.properties 中追加以下规则（正式 v19 不添加）：

```properties
save.staticNpcRelocations=equipment
save.staticNpcRelocation.equipment.fromMap=M01
save.staticNpcRelocation.equipment.actor=equipment_vendor
save.staticNpcRelocation.equipment.fromTile=31,13
save.staticNpcRelocation.equipment.toMap=M09
save.staticNpcRelocation.equipment.formerBlocked=30,12;31,12;32,12
```

- 缺省空规则；每源地图/角色最多一项（不做连锁迁移），目标地图唯一普通静态 NPC，不允许 player、场景专用、条件显隐、例行路线、永久 NPC、队伍绑定或多地图同 ID。旧位置/旧阻挡必须在当前源地图已可走，旧位置不得是另一个 NPC 的定义锚点。加载及绑定人物身份时验证规则。
- 仅旧地图中仍含此旧角色时触发。必须原位置一致、位置/朝向 key 一致、无该角色本地游走 cursor 或永久 ledger，全部旧位置不占原柜台格，且完整原占用通过当前 CollisionMap/GridMovement 检查（重复/越界/阻挡不能被删除掩盖）。允许旧掌柜因正常对白转向。
- 构建新 DTO，仅移除该旧角色位置和朝向；原旗标、完成事件、永久 NPC ledger、routine、玩家及其它角色位置/朝向、钱物、队伍和领队作用域不改。接着调用原 journal/party/RuntimeCoordinator.restore 全量校验；其中严格 actor 集合、未知状态、碰撞等仍不修改。任何错误不得覆盖现行会话或磁盘旧档。
- 新村庄档没有旧角色，不改；其它地图不触发。M09 进入时由正常事件与地图生成掌柜，不复制两个角色。
- 仅明确旧形状的正向兼容；没有内容版本来源证明，不能对任意历史档作承诺。以 B1 限定的三格旧碰撞为补充校验，不做通用旧地图解析器。回退 v19 可读取保留的原存档；已经保存的新村庄档因缺旧掌柜、新店档因不存在地图，不承诺向后兼容。玩家更新前保留旧档即可，不自动重写存档，不改 SaveFile.VERSION。

## 验证及后续

保留 539 旧测试（B1 无规则仍拒绝）。新增 3 项 gdx 回归，预计 542（255 core / 287 gdx）：
1. 真正游玩、卖药获得2两、回村磁盘保存，实际安装激活仅追加规则的候选；恢复后逐字段对照只少旧 NPC，原文件字节不变，村内/新店磁盘存读档，回退原包再读原档。
2. 错误旧锚点、占用重叠、原柜台占用、未知额外角色、缺朝向、缺其它角色均原子拒绝，会话不变。
3. 不存在目标角色或旧锚点落墙的非法规则在加载阶段拒绝。

引擎只新增一个独立迁移模型，接入章内容加载及 GameSession 旧档预处理；不改 RuntimeCoordinator、SaveFile、CI 或生产资源。后续含新配置的 v20 需使用具备本能力的引擎，不能承诺旧引擎可读取新配置。B2b 将先冻结 v19 与 B1 隔离测试基线，正式配置提升到 v20 并验证安装、存读档及回退；本候选不冒充正式迁移或实际桌面验收。

## CI #551 失败与修复

[PR CI #551](https://github.com/valuetodays/rpg-next/actions/runs/51748882871) FULL FAILURE。实际 XML 542 个、541 通过、1 failure、0 error/skip（core 255/255，gdx 286/287），原 B1 三项、迁移成功与原子拒绝测试全部通过。唯一失败为非法规则测试外层异常类型断言：正式 StoryContentBundle.load(Path) 将底层 IllegalArgumentException 包装为 IOException，实际 cause 为 `Invalid static NPC relocation target: equipment_vendor`。修正测试同时精确校验 IOException、内容包错误前缀、底层 IllegalArgumentException 及完整拒绝信息；两类非法规则仍均须拒绝，生产代码、其他断言及 CI 不改、不跳过、不降门禁。修复后重新 FULL，实际 XML 核验前不合并。
