# F10.07B1 · 装备铺独立店屋隔离候选

日期：2026-12-25。关联 [#121](https://github.com/valuetodays/rpg-next/issues/121)、#118、#120。状态：隔离候选，待 FULL PR/main；正式 v19 不变。

## 基线

F10.07A4b [PR #170](https://github.com/valuetodays/rpg-next/pull/170) / [PR CI #547](https://github.com/valuetodays/rpg-next/actions/runs/51733397598) / [main CI #548](https://github.com/valuetodays/rpg-next/actions/runs/51733941125) FULL SUCCESS，main `aaa3353c68e448c5b6a4a52eafd0d6e8adc50d4e`，实际 XML 两次均536/536（255 core、281 gdx），0 failure/error/skip；VillageLivingSpaceMigrationTest 2/2，audit errors=[]、desktop BLOCKED_ENVIRONMENT。[证据](https://github.com/valuetodays/rpg-next/pull/170#issuecomment-8058408188)。

## 空间方案

| 项目 | 隔离候选 |
| --- | --- |
| M01 外观 | 沿用东南 x35..43,y4..10 既有建筑组西侧，墙 (35,8) GID16 占位；单格走入门 (34,8)，回村 (33,8) LEFT，原主街/桥/居所/脚本锚点不变。 |
| 原露天店 | 移除 (30..32,12) 柜台视觉与阻挡、(31,12) 原触发和 (31,13) 原掌柜；M01 618→615 阻挡、1110→1113 静态可达，未新增室外阻挡。 |
| M09 青溪装备铺 | 10×8，内部边界墙，退出触发 (1,3)，进入落点 (2,3) RIGHT；38 静态阻挡、42 可走并静态可达。旧木地板与墙占位。 |
| 经营 | 三格柜台 (5..7,4)，唯一 REGION 交易 (6,4)，掌柜 (6,5)，顾客正面 (6,3) UP；保留原 equipment_vendor、equipment_shop、npc_equipment_vendor_default 事件内容和 shop=equipment，不增商品或更改价格。 |
| 陈列 | (2,6)/(4,6)/(7,6) 剑、刀、铠甲陈列架占位，既有 GID11/11/12，具名静态碰撞物体；无独立物件/拾取/触发/交易。不把色块称为最终剑刀甲图片，正式美术另议。 |

不扩大 M01；M09 仅在 test fixture 的外置 manifest/地图/事件/美术角色表中注册，复用现有室内 COURTYARD 表现与 MERCHANT 角色；环境室外列表不变。旧七图其余六张、规则文件、开场、所有资产字节不变。建筑归属、房屋细节和门到墙的视觉仍待真实桌面确认。

## 工程与存档

只在测试导出包替换5个候选文件（manifest、M01、M09、事件、art），不动正式资源、生产 Java 或 CI；保留536旧测试，新增3项，预计539（core255/gdx284）：
1. 外置真实加载：M01 仅去除旧3格阻挡，八图/唯一掌柜/双向单格门/交易目标/陈列无独立互动及价格不变，其余包文件逐字节相同。
2. 真实进出、原药铺卖药2两、装备铺卖剑9两并购鞋10两，错误品类拒绝、左右柜格/陈列不交易不拾取、固定标签与前向 E、磁盘稳定存读档、回村再进及真实调查/老人家路线。
3. 实际安装激活候选：旧 v19 M01 存档包含原掌柜，因严格角色集合校验而原子拒绝（不覆盖旧档、现行会话不变）；候选室内档在 v19 不存在 M09，同样安全拒绝；实际回退 v19 后旧档能读取。

第三项是刻意保留的工程兼容性边界，不代表已解决迁移。正式实施 B2 前须决定并验证明确旧档策略（最小可控迁移或用户明确接受旧档不兼容），不放宽通用角色校验，不复制两个永久掌柜。初次正式 v19 仍不变。#121 等保持开放，真实桌面统一验收，F10.09B、F10.10、#122、正式美术、第二章、RC2 暂缓。
