# F10.07B2b2 · 正式装备铺迁移 v20

日期：2026-12-25。状态：待 FULL PR/main，未实机验收。

F10.07B2b1 [PR #173](https://github.com/valuetodays/rpg-next/pull/173) / [PR CI #554](https://github.com/valuetodays/rpg-next/actions/runs/51755029665) / [main CI #555](https://github.com/valuetodays/rpg-next/actions/runs/51756442647) FULL SUCCESS，main `fb6930d4893dcdb73b205da91acf248566cd81a4`，实际 XML 两次均544/544（255 core、289 gdx），0 failure/error/skip，audit errors=[]、desktop BLOCKED_ENVIRONMENT。[PR 证据](https://github.com/valuetodays/rpg-next/pull/173#issuecomment-8061192018)。B2b2 正式 v20 候选：原样采用 B1 的 M01/M09/art，manifest revision v20，章配置仅在 B1 上追加 B2a 迁移规则；M01 露天柜台退役，M09 室内独立交易、门与朝向不变，原台词/价格/任务保留。历史 v19 快照不变，现行地图、门、商店、整章回归更新，保留544旧测试并新增2项（预计546，255 core/291 gdx），真实安装/旧档正向迁移/新档重读/原档回退/不相关地图兼容/错误锚点拒绝。生产 Java、CI、Ruleset 不变；待 FULL PR/main，不保证 v20 新档反向读取 v19，保留更新前存档；实际桌面待集中验收，#121 等不关闭。F10.09B、F10.10、#122、正式美术、第二章、RC2 暂缓。

## 正式内容差异

- M01 东南既有建筑西侧门 (34,8)，室外返程 (33,8), LEFT；M09 为 10×8 室内，入口 (1,3)，落点 (2,3), RIGHT。
- 店员 equipment_vendor (6,5)，柜台 (5..7,4)，唯一可交易目标 (6,4)。墙侧三处剑/刀/甲仅占位陈列，非交互、非正式美术。
- 原 M01 固定店员与交易事件迁至 M09；露天三格柜台不再阻挡，M01 静态阻挡 618→615、可达 1110→1113；室内 38 阻挡、42 可达。不增加室外障碍。
- 沿用 B1 已审计的两个 TMJ 与 art Git blob；manifest 只改变候选 revision，章节只增加以下 B2a 规则。其余 15 个历史 manifest 文件逐字节不变（包括四个经济/成长规则 JSON）。
- 不修改生产 Java、存档 schema、任务守卫、原商店台词、价格、库存或银两逻辑。门均为已验证通用 ENTER/TRANSFER arrivalFacing。

```properties
save.staticNpcRelocations=equipment
save.staticNpcRelocation.equipment.fromMap=M01
save.staticNpcRelocation.equipment.actor=equipment_vendor
save.staticNpcRelocation.equipment.fromTile=31,13
save.staticNpcRelocation.equipment.toMap=M09
save.staticNpcRelocation.equipment.formerBlocked=30,12;31,12;32,12
```

## 安装与存档

旧 M01 保存如完整匹配旧固定 NPC 占用/位置及三格原柜台约束，仅移除旧店员位置与朝向，再走既有严格恢复。不得放宽其它占用、角色、事件或地图校验。M03 等不相关地图保持普通恢复。旧存档磁盘字节不变；保留更新前文件，回退 v19 用原档，新 v20 M01/M09 档不保证可逆，也不凭此推断存档的来源版本。保留旧内容版本安装目录。

## 回归与门禁

- 冻结包固定 19 个 Git blob；现行 v20 20 个 manifest 文件，明确逐文件差异，已验证 B1 布局及规则拼接。
- 原 B1/B2a 历史候选和迁移失败用例保持；F08 原空间比较、旧 M01 店员外置伙伴实验、多目标标记实验使用独立冻结 v19。
- 当前实包所有十四物理门及十五标记（含结束）、全部八图、交易/药铺单格、任务/整章路线、外置新增 M06 场景继续验证；新增2项实装 v19→v20 保存/回退/再激活和非相关地图/错误锚点案例。
- 预计 546 项全部运行（255 core、291 gdx）；FULL PR/main 均须验实际 XML 与 scope audit。保持现有 Ruleset、测试和脚本，不做跳过或降低标准。
- 桌面实际像素、门和陈列可读性仍待用户集中实机验收，不关闭 #121 和其它反馈。F10.08 简单选择为后续阶段，待本阶段 FULL main 后按计划推进。

## 合并后工程证据

F10.07B2b2 [PR #174](https://github.com/valuetodays/rpg-next/pull/174) / [PR CI #556](https://github.com/valuetodays/rpg-next/actions/runs/51757596927) / [main CI #557](https://github.com/valuetodays/rpg-next/actions/runs/51759871426) FULL SUCCESS，main `dc031d30e934eb099693e787ce81993e8c09f342`，实际 XML 两次均546/546（255 core、291 gdx），0 failure/error/skip，EquipmentShopInteriorCandidateTest 8/8、EquipmentShopPlaythroughTest 2/2，audit errors=[]、desktop BLOCKED_ENVIRONMENT。[证据](https://github.com/valuetodays/rpg-next/pull/174#issuecomment-8061831379)。正式 v20 工程完成，不保证新档回退 v19；保留原档。 实机尚待集中验收；反馈 Issue 不关闭。
