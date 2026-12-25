# F10.06E · 正式宝箱最小样板

2026-12-25，FULL PR/main 工程完成，玩家验收待定。关联 #124；F10.06E 正式宝箱候选：用户同意先实现一只低价值、不影响主支线的样板。M05 (5,5) 将原 Entities 12 木箱格替换为通用 CHEST，原静态碰撞不变，新增单格 INTERACT REGION，E/ONCE/ALL/LOOT，金疮药1、银两0、无钥匙、无额外旗标或剧情条件，空箱保留。正式 v21，仅 manifest/章配置/M05 地图三处生产资源变更；20文件完整冻结 v20 原 Git blob，保留既有历史与现行回归，新增3项预计570（265 core、305 gdx）。实际 FULL PR/main 后方可工程完成；#124 保持 open，实际 GPU/玩家仍待集中，正式美术、#122、参战剧情、第二章、RC2 不改。

## 设计与兼容

- 旧仓房西南现有木箱 (5,5) 原本阻挡，南侧 (5,4) 可站；原碰撞、门、演员、生成点、战斗区、线索与全部旧剧情保持不变。单独 E 交互，无自动触发。金疮药既有买价5/卖价2，最多新增1个，选择低价值普通消耗品，不增任务奖励、不改商店价格；非全局宝箱经济定案。
- 复用 [F10.06C](f10-06c-chest-object-lifecycle.md) 与 [F10.06D](f10-06d-debug-room-map-objects.md)，动态空/闭箱占位，失败原子、已开状态来自完成键。无 Java 生产改动，无正式艺术/音效增加。
- 冻结 v20 完整20个 manifest 文件为测试专属原始 blob；原 v19 迁移、历史候选继续独立。真实 v20 旧档升级 v21，未开/已开读写、跨图、防重复、库存满后重试、新游戏、原档回退；v21 已开新档因 v20 不认识完成键而预期拒绝，必须保留更新前原档，不能宣称向后兼容。
- 玩家集中试玩时在进入旧仓房后观察宝箱与按 E，首次显示金疮药收据，空箱未消失，重复及读档不再发奖。原路线不要求开箱，不关闭 #124。

## 工程完成证据

F10.06E [PR #184](https://github.com/valuetodays/rpg-next/pull/184) / [PR CI #578](https://github.com/valuetodays/rpg-next/actions/runs/51798535682) / [Main CI #579](https://github.com/valuetodays/rpg-next/actions/runs/51799074247) FULL SUCCESS；工程 main `6b0360497ced3300ee21e336248685b4cb9777d0`，base `8534147d29d7e1862e37033effef6c1c9880c7e8`。两次下载实际 XML artifact 17853554137 / 17854011186，均570/570（265 core、305 gdx），0 failure/error/skip；FormalChestContentTest 3/3、HistoricalV19Test 2/2、ChapterOnePlaythroughTest 32/32。两次 audit 17853647243 / 17854615194，精确 checkout、FULL、五阶段 success、errors=[]，desktop BLOCKED_ENVIRONMENT，delivery 非必需按原策略 skipped。[实际证据](https://github.com/valuetodays/rpg-next/pull/184#issuecomment-8068695489)。

正式 v21，仅 M05 (5,5) 一个宝箱，普通金疮药1，无银两/钥匙；静态碰撞和剧情保持，保留旧 v20 原档用于回退，已开 v21 档不能反向恢复到 v20。独立18站不变；新工程 SHA 本地及玩家正式首箱体验 NOT_TESTED，#124 不关闭。其余宝箱分布/奖励、#122、正式参战剧情、正式美术、第二章、RC2 暂缓。旧 Windows 证据只适用旧 SHA。
