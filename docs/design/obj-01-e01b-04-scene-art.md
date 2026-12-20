# OBJ-01 E01B.04 — 剧情道具图片及剧情特效

2026-12-20。基线 PR #31 已合并至 main 08733d51969e0013b8e5e2702156cf5b9228f3a2，CI #262 SUCCESS。继续使用 E01B.01 staticImages 和 [美术尺寸规范](art-resource-size-v01.md)；不生成正式美术，不修改第一章正式脚本、数值、地图或存档格式，不开始第二章或 RC2。

## 外置配置

以下展示新增可选 presentation.json 字段（每个 image ID 先在 staticImages 声明 PNG、源矩形、逻辑 drawSize 和 anchor）：

```json
{
  "format": 1,
  "storyItemIcons": {"paper_kite": "kite_icon"},
  "mapProps": {
    "M04": {
      "kite_on_tree": {
        "image": "kite_map", "tile": [4, 4], "offset": [-2, 8],
        "layer": "ABOVE_ACTORS",
        "visibleWhen": {"flag": "paper_kite_taken", "expected": false}
      }
    }
  },
  "sceneEffects": {
    "spark": {
      "frames": [{"image": "spark_1", "ms": 100}, {"image": "spark_2", "ms": 150}],
      "loop": true, "layer": "ABOVE_ACTORS", "offset": [0, 16]
    },
    "flash": {
      "frames": [{"image": "flash_1", "ms": 100}],
      "loop": false, "layer": "SCREEN", "offset": [0, 0]
    }
  }
}
```

- storyItemIcons 作用于 StoryJournal 托管/任务物品，独立于物品目录 itemIcons；若当前持有至少一个配置图标的剧情物品，背包标题出现 J 剧情物品，按 J 查看只读清单（32×32 图标及 64×64 详情，J/Esc 返回，所有当前持有项可滚动）；未配置时保留旧标题名称。不会改变 Flag、普通背包、卖出或托管银两。
- mapProps 在当前地图固定位置绘制，tile 为左下原点的逻辑格；用格中心加 offset（逻辑单位）再减 staticImages 锚点。可在不可走的格绘制，不更改任何碰撞、交互区域、门、地图标记或 Tile；地图中每个 prop ID 独立，按 ID 稳定绘制。BELOW_ACTORS 在地图低层之后；ABOVE_ACTORS 在人物之后、Foreground 之前。visibleWhen 可省略（总显示），否则 Flag 必须是当前章已声明写入 Flag，且 expected 为布尔值。实际图标、道具显示范围可以不同于源 PNG 尺寸。
- sceneEffects 复用 staticImages 区域而不另建 GPU 纹理；1..64 帧，每帧 20..10000ms，总长 <=120s；循环 clip 只在指定 action 时间内重复，非循环 clip 播完即隐藏，不无限停留。offset 逻辑单位，±4096。地图层同上；SCREEN 由逻辑画面中心+offset 锚定，在天气之后、对白面板之前绘制。
- 没有配置的旧内容仍原样；已明确指定未知物品、图片、地图、Flag、帧、图层或超出地图的配置整个包拒绝。旧 art 属性：storyItemIcon.ID=IMAGE，mapProp.MAP.ID.image/tile/offset/layer/flag/expected，sceneEffect.ID.frames=IMAGE:MS;IMAGE:MS、loop/layer/offset；独立 JSON 禁止与任意旧表现键混用。

## 剧情事件

原 SHOW_PROP（style、title、text）新增可选 image 字段，直接引用 staticImages ID。缺省沿用原 PAPER/TOKEN/PARCEL/KITE；显式引用错误拒绝加载。固定 104×104 逻辑位置等比显示；确认仍只关闭展示，不授予物品。

```properties
map.M04.event.kite_tree.action.3.image=kite_icon
```

新 PLAY_EFFECT 为纯表现的 **逻辑计时动作**，PLAYER + ALL；字段 effect 为 sceneEffects ID，seconds 0.02..120 有限秒数，且在 actor=稳定当前地图角色 ID、at=x,y 格、screen=true 三种定位中选其一。SCREEN clip 必须使用 screen，地图 clip 必须使用 actor 或 at。actor 必须在当前场景存在并被锁定；错误作者引用不进行猜测或替换。at 可以为不可走但不得越界。

```properties
type=PLAY_EFFECT
effect=spark
actor=player
seconds=0.5
```

帧进度由事件逻辑时间驱动，动作时间独立于图片数量及实际 FPS。确认键不会提前完成。动作结束后清理视图然后继续原事件；存档仍只在原有可保存边界进行，读档不重播旧特效。不会自动引入伤害、治疗或奖励。当前一次播放一个特效、不能与对白/走位并行，镜头震动、持续发射器、并行时间轴及开场配置化留 E02；既有资源变更事务动作的顺序约束不放宽。

## 验收

复用现有临时 PNG 图集，测试外置真实包、源图引用与坐标、触发 Flag、非循环及循环帧边界、稳定剧情物品身份、SHOW_PROP 图片可选、三种 PLAY_EFFECT 定位、非法配置拒绝、实际逻辑时间及确认输入、存档兼容、安装激活和回退。正式默认包全部不变；编译/测试和 CI 待实际核对，实际窗口视觉待统一验收。后续 E02 通用演出、E03 成长战斗、E04 章节续玩、E05 端到端验收尚未开始。
