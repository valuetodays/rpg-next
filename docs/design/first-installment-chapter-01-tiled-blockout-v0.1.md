# 第一章 Tiled Blockout V0.1

- 日期：2026-12-16
- 版本：Tiled Blockout V0.1
- 状态：五张 TMJ/TSJ/PNG 资源已生成；独立桌面预览器与解析测试已加入；尚未完成用户侧桌面视觉验收，也尚未接入第一章剧情运行时
- 逻辑布局：[第一章室外地图格子级 Blockout](first-installment-chapter-01-outdoor-blockout-v0.1.md)、[第一章室内地图格子级 Blockout](first-installment-chapter-01-indoor-blockout-v0.1.md)

## 1. 地图资源

五张地图位于 `engine-gdx/src/main/resources/maps/chapter-01/`：

| 地图 ID | 名称 | 尺寸 | Tiled 文件 |
|---|---|---:|---|
| M01 | 青溪村街巷 | 48×36 | `m01-qingxi-village.tmj` |
| M02 | 临溪客栈 | 22×16 | `m02-linxi-inn.tmj` |
| M03 | 药铺 | 18×14 | `m03-pharmacy.tmj` |
| M04 | 东岸近郊 | 44×28 | `m04-east-bank.tmj` |
| M05 | 旧仓房内部 | 22×16 | `m05-old-warehouse.tmj` |

共享 Tileset：

- `engine-gdx/src/main/resources/tilesets/chapter-01-blockout.tsj`
- `engine-gdx/src/main/resources/tilesets/chapter-01-blockout.png`

五张地图引用同一套 16 Tile 原创占位 Tileset。没有引入第三方正式美术资源。

## 2. 图层约定

### 2.1 可见 Tile Layers

| 图层 | 职责 |
|---|---|
| Ground | 基础地面 |
| Ground Decoration | 道路、水面、桥面、泥地和地面线索 |
| Entities | 建筑、家具、货架、木箱、树干等静态占位 |
| Foreground | 屋檐、树冠等需要覆盖角色的前景占位 |

图层顺序固定为上述顺序。正式美术阶段仍需结合 V03 的 Ground Anchor / Y-Sorting 规则处理动态实体；不能把所有高大物件都当作普通地面 Tile。

### 2.2 Object Layers

| 图层 | 职责 |
|---|---|
| Collision | 矩形静态碰撞；矩形边界必须与 Tile 网格对齐 |
| Triggers | 门、出口、调查点、休整点等逻辑区域 |
| SpawnPoints | 玩家默认出生点及地图返回出生点 |
| Actors | NPC 与剧情角色的候选空间锚点 |

剧情对白、人物身份、任务进度、物品归属、战斗结果不写入 TMJ。TMJ 只保存空间和表现相关数据；事件条件与动作继续由 Java 内容系统负责。

## 3. 坐标与临时像素规格

- 设计坐标原点为左下角，与 engine-core 的 TilePosition 一致。
- Tiled Tile Layer 数据按左上角、逐行排列；解析器转换为 engine-core 坐标时执行 `engineY = mapHeight - 1 - tiledRow`。
- Collision/Trigger 矩形对象的像素坐标必须与 Tile 边界对齐；解析器将矩形转换为逻辑格子集合。
- SpawnPoints/Actors 使用 Tile 中心点对象；解析器转换成逻辑 Tile 坐标。
- 当前 TMJ 的 `tilewidth=32`、`tileheight=32` 是为了第一轮 Blockout 与现有 32px 占位渲染兼容而使用的**临时值**，不等于最终美术规格已经确定。32×32 与 48×48 仍是待样板比较的候选方案。
- 逻辑坐标、移动时间和碰撞规则不依赖最终贴图风格；正式像素规格调整时不应改变逻辑格子布局。

## 4. 桌面预览器

预览器类：`com.valuetodays.rpgnext.gdx.BlockoutMapPreviewGame`。

从仓库根目录运行：

```powershell
.\gradlew.bat :launcher-desktop:run --args="--map-preview"
```

操作：

| 按键 | 功能 |
|---|---|
| 1 | M01 青溪村 |
| 2 | M02 临溪客栈 |
| 3 | M03 药铺 |
| 4 | M04 东岸近郊 |
| 5 | M05 旧仓房 |
| C | 显示/隐藏静态碰撞覆盖 |
| O | 显示/隐藏出生点、人物锚点和触发区域 |
| Esc | 退出预览 |

预览器直接读取五张 TMJ 的 Tile Layers 和 Object Layers，并以对应 GID 的程序化占位纹理绘制。TSJ/PNG 是供 Tiled 编辑器打开和继续编辑的共享 Tileset。预览器当前不实现角色移动、剧情事件、地图切换或正式美术动画。

## 5. 当前实现边界

必须区分三件事：

1. **Tiled 资源已存在：** 五张 TMJ、共享 TSJ/PNG 已加入仓库。
2. **独立预览已实现：** `--map-preview` 读取并显示这些地图；Collision、Triggers、SpawnPoints、Actors 均由 TMJ 对象层解析。
3. **正式剧情运行时尚未接入：** 当前 P01 `StoryGame` 仍从 `prologue.properties` 读取候选剧情地图。第一章五张 TMJ 尚未替换或改写 P01 内容，也尚未由 GameSession 驱动。

后续整合时，Tiled 空间数据应转换为 engine-core 的纯 Java 地图几何对象；engine-core 不应依赖 libGDX。剧情 EventDefinition、条件、动作、人物身份和战斗数据继续由内容系统管理。避免把地图碰撞、出生点和区域再次复制进另一份 properties 文件。

## 6. 自动检查

`TiledBlockoutMapTest` 覆盖：

- 五张地图的尺寸、Tile 图层和 Object Layer 名称；
- 共享 TSJ 与 PNG 是否打包；
- Tileset GID 范围；
- 玩家出生点和人物锚点合法性；
- Collision 与 Trigger 区域坐标；
- M01 村庄道路、溪流、石桥和建筑门口；
- M04 渡口、纸鸢树与仓房入口；
- M02 客栈休整、柜台和问询位置；
- M03 药铺看诊区和柜台；
- M05 仓房 10×8 中央对峙区域；
- 16 条关键路径的静态格子连通性。

这些测试是解析与坐标级自动检查，不替代实际桌面画面、Tiled 编辑器打开、摄像机边界、角色遮挡和剧情演出验收。

## 7. 下一步

一次性运行预览器浏览五张地图，重点检查：

1. 村庄主街、溪流、石桥和两侧建筑的整体比例；
2. 东岸河水、渡口、纸鸢树和仓房之间的距离；
3. 客栈主厅与后侧客房的空间是否拥挤；
4. 药铺看诊区与经营柜台是否清楚；
5. 仓房中央空间、箱柜和调查物件是否容易辨认；
6. 角色、碰撞和触发标记是否与视觉布局一致。

确认 Blockout 空间后，再将 Tiled 地图数据接入第一章剧情运行时，最后进行角色移动、主动交互、地图往返和剧情状态的整体验收。

## 变更记录

- 2026-12-16：新增 M01–M05 五张 TMJ、共享 TSJ/PNG Tileset、严格 Tiled Blockout 解析器、独立桌面预览器和自动路径检查。当前使用 32×32 临时 Blockout Tile，不冻结最终美术规格。
