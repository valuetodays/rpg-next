# F10.06B · Q02 正式白沿草地图物件

日期：2026-12-25。状态：工程完成（PR #163、PR #533/main #534 FULL SUCCESS，实际 518/518，零 failure/error/skip；[证据](https://github.com/valuetodays/rpg-next/pull/163#issuecomment-8054310546)），真实桌面待集中验收。关联 #123，依赖 [F10.06A](f10-06a-map-object-lifecycle.md)。

## 1. 基线与配置

A 已合并 PR #162，main 30f595162e4bf2c0ceaace80fd318006edf8ee95，PR #530/main #531 FULL SUCCESS，实际 517/517（core 253、gdx 264，零 failure/error/skip），[证据](https://github.com/valuetodays/rpg-next/pull/162#issuecomment-8053868498)。正式 v16 → v17，生产变更仅 chapter-01-map-content.properties 和 manifest revision。

M04 正式 TMJ 中 q02_herb INTERACT region 是单格：Tiled 左上像素 (544,608)，32px tile，地图 28 格高，对应运行时 (17,8)。原采集事件 q02_collect 的移动终点 (17,9) 与向下朝向保留。配置：

```properties
map.M04.objects=q02_herb
map.M04.object.q02_herb.tile=17,8
map.M04.object.q02_herb.collision=MAP
map.M04.object.q02_herb.event=q02_collect
```

事件条件不重复写：investigation_open、char_a/char_b 在队、q02_clue、未 identified 和 collected。原任务 SIDE 标记锚点与物件同格，A 的绘制契约将标记上移。临时中性占位图形，不是最终药草图片；未生成图像、不将人物图集误用为药草。未来可用外置 image 引用替换，不改 Java。静态地图、碰撞及其他主支线标记不动。

## 2. 生命周期

| 实际状态 | M04 物件与采集资格 |
| --- | --- |
| 任务未开始、已接任务但未取得修网村民线索 | 隐藏 |
| 线索已获但队员守卫不满足 | 隐藏，原 E 拒绝 |
| 线索已获且原非空间条件满足 | 地图显示，占位锚点与 SIDE 标记对应 |
| 距离、面向不满足 E | 物件仍显示；实际 E 须匹配原条件 |
| 采集事件进行中 | 物件保留，不提前消失 |
| 原 COMMIT_FLAGS 成功且 ONCE 完成 | 立即消失，不等回药铺 |
| 切图/存读档/交付 | 已完成不重生，不重复授予 |

故事物品 q02_herb 仍由原旗标取得/交付释放，不进入普通背包。未改变对白、朝向、路径、银两、任务奖励、队伍和领队逻辑或存档 schema。A 原取消/失败回归保留。#123 不提前关闭，GPU 画面/可辨识性待用户集中实机；#124、C/D、正式美术、第二章、RC2 不实施。

## 3. 自动化与门禁

- 新增一项 bundled 真实 Q02 完整回归：未获线索隐藏与 E 拒绝、存档，线索后固定物件/任务标记及只读性、激活存档、采集演出过程保留、成功立即消失、剧情物品一次取得、银两/普通背包不变、E 不重复、读档/切图/交付不重生。
- 加强既有真实缺队员/重入队回归；保留 A 两项外置目录/非法数据测试（隔离副本移除正式物件配置，先证实无物件旧格式可读，再加入原测试配置），不删测试。
- 更新 revision 断言（正式内容安装、规则迁移、正式外置通关），预计 518 项（253 core、265 gdx），以实际 XML 与 scope audit 为准；CI、Ruleset 不改、不跳过。
