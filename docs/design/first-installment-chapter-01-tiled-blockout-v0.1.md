# 第一章 Tiled Blockout V0.1

- 日期：2026-12-16
- 版本：Tiled Blockout V0.1
- 状态：五张 TMJ/TSJ/PNG 资源已生成并完成预览；MapSpatialData、GameSession、RuntimeCoordinator 与 StoryGame 已接入；第一章主要剧情事件正在自动化回归验证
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

| Tiled Trigger 属性 | 空间语义 |
|---|---|
| interaction=INTERACT | 玩家站在相邻可通行格，面向触发区域按交互键；由 Java 内容事件决定具体动作 |
| 未设置 interaction | 位置触发区域；Java 内容事件可选择 ENTER 或 LEAVE |
| targetMap | 预期目标地图 ID，仅用于地图连接校验；实际转场动作和目标出生点仍由 Java 内容系统定义 |

所有地图切换与章节结束点均为 POSITION/ENTER 单格触发区，落在门前或地图边缘的可行走地面，不能位于静态墙体内。调查、商店等仍使用 INTERACT。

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

预览器直接读取五张 TMJ 的 Tile Layers 和 Object Layers，并以对应 GID 的程序化占位纹理绘制。TSJ/PNG 是供 Tiled 编辑器打开和继续编辑的共享 Tileset。预览器为了检查整张布局，会把当前选中的一张地图完整显示；这只是编辑/检查模式，不是实际游戏镜头。预览器不实现角色移动、剧情事件、地图切换或正式美术动画。

## 5. 实际游戏镜头与当前实现边界

### 5.1 实际游戏镜头

正式探索画面不采用 Blockout 预览器的整图缩放方式，也不会把 M01–M05 五张地图拼成一张大图。游戏中只存在一个当前活动地图；摄像机围绕玩家显示局部区域，角色移动时平滑跟随。

当前镜头参数：

- 固定世界视口：690×337 个逻辑世界单位；
- 视口在 960×540 游戏画布中居中，位于原探索区域；
- 当前逻辑 Tile 为 32 世界单位，视野约 21.5×10.5 Tile；
- 不随地图宽高缩放 Tile；大地图通过玩家移动滚动查看；
- 摄像机在地图四边夹紧，不显示地图外区域；小于视口的轴向居中；
- 地图切换时摄像机直接定位到目标地图的出生点，不跨地图平移；
- Tile 绘制按摄像机可视范围裁剪，只绘制当前视口内的 Tile。

上述参数是当前运行镜头的第一版基线；未来可在实际试玩后调整视野大小与跟随响应，不改变地图逻辑坐标。

### 5.2 当前实现边界

必须区分三件事：

1. **Tiled 资源已存在：** 五张 TMJ、共享 TSJ/PNG 已加入仓库。
2. **独立预览已实现：** `--map-preview` 读取并完整显示当前选中的一张地图；Collision、Triggers、SpawnPoints、Actors 均由 TMJ 对象层解析。
3. **实际探索镜头已实现：** P01 `StoryGame` 不再把当前整张地图缩小到一屏，而是使用独立玩家跟随摄像机；摄像机只显示当前地图的一部分并在地图边界夹紧。该镜头已用于正式第一章 Tiled 地图。
4. **纯 Java 空间适配已实现：** `MapSpatialData` 保存地图几何、命名出生点、人物锚点、逻辑区域和触发元数据；`MapSpatialCatalog` 校验地图 ID 与跨地图目标引用。`ChapterOneTiledMaps` 统一加载 M01–M05，并通过目录校验所有 Tiled `targetMap`。
5. **Java 地图内容适配已实现：** `ContentLoader.loadChapterMaps` 使用 Tiled 空间目录构建 EventCatalog，Java 内容只定义地图显示名、NPC 身份、触发器引用和事件动作；地图转场使用命名出生点。
6. **第一章剧情运行时已接入：** StoryGame 与 GameSession 使用第一章 EventCatalog。主要剧情已定义；完整通关、存档和战斗回归由 ChapterOnePlaythroughTest 验证，结果需以对应 CI 为准。

后续整合时，Tiled 空间数据应转换为 engine-core 的纯 Java 地图几何对象；engine-core 不应依赖 libGDX。剧情 EventDefinition、条件、动作、人物身份和战斗数据继续由内容系统管理。避免把地图碰撞、出生点和区域再次复制进另一份 properties 文件。

## 6. 自动检查

`TiledBlockoutMapTest` 覆盖：

- 五张地图的尺寸、Tile 图层和 Object Layer 名称；
- 共享 TSJ 与 PNG 是否打包；
- Tileset GID 范围；
- MapSpatialData 对出生点、人物锚点、区域边界和触发元数据的纯 Java 校验；
- MapSpatialCatalog 对全部地图 ID 和 targetMap 引用的交叉校验；
- 八个地图切换点和独立章节结束点均为 POSITION，且不与碰撞、角色锚点、出生点重叠；
- 命名返回出生点与目标地图连接关系；
- Java 地图内容与 Tiled 触发模式、目标地图的双向一致性校验；
- RuntimeCoordinator 对五张地图八条双向转场路径的集成测试；
- 玩家出生点和人物锚点合法性；
- Collision 与 Trigger 区域坐标；
- M01 村庄道路、溪流、石桥和建筑门口；
- M04 渡口、纸鸢树与仓房入口；
- M02 客栈休整、柜台和问询位置；
- M03 药铺看诊区和柜台；
- M05 仓房 10×8 中央对峙区域；
- 16 条关键路径的静态格子连通性。

这些测试是解析与坐标级自动检查，不替代实际桌面画面、Tiled 编辑器打开、摄像机边界、角色遮挡和剧情演出验收。实际探索摄像机另由 `ExplorationCameraTest` 检查固定视口、边界夹紧、地图切换瞬间定位、小地图居中和同地图平滑跟随。

## 7. 下一步

五张地图的用户侧预览检查已完成，布局确认正常。Tiled 已接入正式运行时，下一步是完整流程自动化验证与最终桌面体验检查。重点检查：

1. 村庄主街、溪流、石桥和两侧建筑的整体比例；
2. 东岸河水、渡口、纸鸢树和仓房之间的距离；
3. 客栈主厅与后侧客房的空间是否拥挤；
4. 药铺看诊区与经营柜台是否清楚；
5. 仓房中央空间、箱柜和调查物件是否容易辨认；
6. 角色、碰撞和触发标记是否与视觉布局一致。

当前进行完整流程自动化验收；实际桌面体验仍待最终集中验收。

## 变更记录

- 2026-12-16：新增 M01–M05 五张 TMJ、共享 TSJ/PNG Tileset、严格 Tiled Blockout 解析器、独立桌面预览器和自动路径检查。当前使用 32×32 临时 Blockout Tile，不冻结最终美术规格。
- 2026-12-16：实际探索画面改为 690×337 固定世界视口，摄像机跟随玩家、夹紧地图边界、地图切换时重置位置，并按可视范围绘制 Tile。整图预览仍仅用于编辑检查；Tiled 资源尚未接入剧情运行时。
- 2026-12-16：新增纯 Java MapSpatialData / MapSpatialCatalog 与五地图统一加载器，解析命名出生点、人物锚点、触发区域及 POSITION / INTERACT 语义；补齐 M02、M03、M05 室内出口的主动交互元数据。
- 2026-12-16：第一章 Java 地图内容构建 EventCatalog，GameSession 与 StoryGame 使用 M01–M05；正式绘制 Tiled 图层并保留固定玩家跟随摄像机。
- 2026-12-16：接入第一章主要剧情事件、可选调查、仓房四种证据分支、独立受雇者遭遇、章节出口和纸鸢支线；新增 M01 chapter_exit、M05 warehouse_battle 触发区域。自动化回归仍在进行。

- 2026-12-16：新增真实输入驱动的第一章通关测试。M03 柜台 X 16、Y 8–9 划为独立商店交互区 `pharmacy_shop`，原调查区保留 X 12–15，经营者锚点、柜台外观及碰撞不变；商店使用现有 `medicine` ID。

### 触碰式切换点（2026-12-16 用户确认）

| 地图 | 触发点（左下角逻辑格） | 对应返回出生点 |
|---|---|---|
| M01 | 药铺 (18,20)，客栈 (33,20)，东岸 (44,17) | (18,19)、(33,19)、(42,17) |
| M02 | 村庄 (10,1) | (10,2) |
| M03 | 村庄 (8,1) | (8,2) |
| M04 | 村庄 (2,14)，仓房 (26,16) | (4,14)、(26,15) |
| M05 | 东岸 (10,1) | (10,2) |

M01 独立章节结束 (44,14)，触碰后按三个主线条件执行事件，未完成显示提示，完成后显示“敬请期待第二章”。普通切换标记青色、结束标记金色，均为程序绘制双三角形六芒星，按每秒 45 度旋转，目标名常显；不修改碰撞、地图美术尺寸及 NPC 站位。原设计中按 E 进出室内的约定由此替代。
