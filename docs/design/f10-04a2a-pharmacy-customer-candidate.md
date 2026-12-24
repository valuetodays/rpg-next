# F10.04A2a · 妇人双向实际跨图隔离候选

2026-12-24；关联 #127；F10.04A1 [设计](f10-04a1-guarded-departure-dialogue.md)。

F10.04A1 PR #150 / [PR CI #503](https://github.com/valuetodays/rpg-next/actions/runs/51606552936) / [main CI #504](https://github.com/valuetodays/rpg-next/actions/runs/51607168702) FULL SUCCESS，main `3ea5cc5e55ce6b52c125f81f6ca9815ad7fea066`，两次 XML 492/492（243 core、249 gdx），0 failure/error/skip、audit errors=[]、desktop BLOCKED_ENVIRONMENT。A2a 先在真实外置包隔离候选绑定妇人 char_h，M01 HOME 22,20、M03 VISIT 10,7、双向独立 passage M01 19,20 / M03 9,1；保留原终结事务和对白次序，新增 3 项测试（预计 495）。不改正式 v11 或生产 Java。随后 A2b 完善离场后的朝向/伙伴清理/领队作用域，再迁移正式剧情。F10.09B、#122、正式美术、第二章、RC2 暂缓，不关闭反馈。

## 门禁证据

A1 PR CI #503：XML artifact 17776269697，audit 17775769096；main CI #504：XML 17777381803、audit 17776953679。两次五阶段 FULL，正式 main tree d0c3c3de0efd082d81e2ae663646a3a1aaba7d3e；真实桌面未验证。

## 隔离设计

- 保留正式 M01 q02_customer、M03 q02_customer_inside 局部槽及锚点、显示名、全部原对白、任务旗标。候选将两个基于 waiting_inside 的 presence 槽换为同一永久世界身份 char_h 的 HOME/VISIT；不新增成长角色或剧情事实。正式身份分配在最终迁移时记录。
- M01 建筑南侧边界为运行时 y=21，门触碰 (18,20)，玩家落点 (18,19)；NPC 独立 passage 候选 (19,20)。M03 触碰 (8,1)，玩家入口 (8,2)，南墙运行时 y=0；NPC 独立 passage 候选 (9,1)。使用实际 ContentLoader / catalog 保护区域验证两端，拒绝将 passage 改为玩家触碰格。原地图无变动。
- 在当前正式包导出的测试副本中，Q02 start 原终末 COMMIT_FLAGS 替换为 NPC 实际 MOVE_TO + NPC_CROSS_COMMIT（现有原子事务）；M03 delivery 同理。保留原 expected/updates、领队和临时伙伴恢复。目的地 NPC routine 走回原等待锚点。村庄与药铺唯一身份、远端台账、任务交付旗标共同验证。
- **本 A2a 暂不改变 delivery SAY 的次序**：妇人依旧在原沈柳私下对白之后才移动出门；本阶段仅验证双向空间、事务和身份，不将其当成 #127 已修复。A2b 必须让妇人说完即走、实际跨图后才进入沈柳对白，并安全保留两人朝向、临时演员和领队作用域结束。不得将可能失败的恢复操作直接放入 A1 只读尾段；需先设计预检/清理机制和验证。A2c 再正式迁移，候选之外不增加世界身份，不动正式存档/资源版本。
- 三个新增测试：实际 catalog 双向 passage + 门重叠反例；从真实 Q02 入口（包括伙计入口）、收药、交付、致谢、存档往返及经济不变；start/delivery guard 拒绝、原地图唯一身份、持草/领队状态不变、存档重试。保留全部 492 个旧用例，预计 495（243 core + 252 gdx），准确数量以 XML 为准。完整 PR/main CI 未通过前不合并。

## 首轮 CI #505

[CI #505](https://github.com/valuetodays/rpg-next/actions/runs/51612255788) 实际 XML artifact 17779536654：495 项、3 failure、0 error/skip，旧 492 全通过。三项均与候选坐标错误有关：实际 catalog HOME 为 (22,20) 非 (22,15)，M03 的候选 routine 目标 (10,6) 非原锚点 (10,7)。根因 Tiled 顶部原点坐标与运行时底部原点不同（tileY = height - 1 - floor(pixelY/tileSize)）。按实际映射修正正式锚点及相邻独立 passage M01 (19,20)、M03 (9,1)，并修正玩家门负面测试为 M01 (18,20)、M03 (8,1)，所有原断言保留，重新 FULL CI；未动生产文件、未合并。
