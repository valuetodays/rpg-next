# F10.06C · 通用地图宝箱开启生命周期（隔离样板）

日期：2026-12-25。状态：工程完成，桌面验收待定；关联 #124。

## 工程验收

F10.06C [PR #164](https://github.com/valuetodays/rpg-next/pull/164) / [PR CI #535](https://github.com/valuetodays/rpg-next/actions/runs/51718855075) / [main CI #536](https://github.com/valuetodays/rpg-next/actions/runs/51719308535) FULL SUCCESS，main `c00b1c4fd814383783eb53aaba4365dd7241dad2`；实际 XML 两次均 523/523（255 core、268 gdx），0 failure/error/skip，audit errors=[]，desktop BLOCKED_ENVIRONMENT。[证据](https://github.com/valuetodays/rpg-next/pull/164#issuecomment-8055115066)。

## 1. 基线与审计

B 已合并 PR #163，main 1123d4d3d0fe20d3b435d63f4328960f78cf2337，PR #533/main #534 FULL SUCCESS，实际 518/518（253 core、265 gdx），零 failure/error/skip。[证据](https://github.com/valuetodays/rpg-next/pull/163#issuecomment-8054310546)。

既有 GrantLoot/LOOT 必须为玩家单动作、ONCE、ALL 锁定的 ACTOR 或 REGION 交互；GameSession.collect 先校验所有物品拥有量（含已装备）以及 long 银两溢出，全部合法才提交奖励并完成事件、产生真实收据，失败保持可重试且无部分奖励。lootMarkers 和旧 StoryArt 箱体只显示未完成事件，正式 v17 没有地图宝箱；debug-room 有旧 LOOT 样板。A 的普通物件成功后消失，不适合空箱留下。C 只添加地图物件呈现能力，不重写奖励、不添加规则、存档字段或独立开箱接口。

## 2. 配置与生命周期

下列为隔离配置形状的示意，不是第一章正式宝箱设计：

```properties
map.M04.objects=fixture_chest
map.M04.object.fixture_chest.tile=17,8
map.M04.object.fixture_chest.collision=MAP
map.M04.object.fixture_chest.kind=CHEST
map.M04.object.fixture_chest.event=fixture_chest
# 可选 image / openedImage：分别在现有静态图片目录注册
```

- kind 可省略（OBJECT，A/B 原行为）；CHEST 必须连接同图、唯一单格、ONCE 玩家 REGION 单一 GrantLoot。拒绝非 LOOT、无 event、未知 kind、普通物件设置 openedImage；两个图像引用均严格校验。其他通用目录守卫仍适用。
- closed/opened 由现有 completedOnce 唯一推导。开箱前仍按原非空间资格、真实 E 调度及空间守卫；失败不提交、不变已开、不发收据。没有新确认框、钥匙或额外奖励逻辑。
- 已开空箱保留，后续即便触发条件改变也不消失；跨图时仅当前图展示。该外观为隔离候选，未来可调整正式设计。原 lootMarkers 负责未开标签，已开不显示交互标记；有新 CHEST 物件时不重复绘制旧箱体。image 与 openedImage 可独立指定；未配置时使用已有临时关闭箱体或新临时空箱图形，非正式美术。MAP 静态碰撞始终不变。
- 老 LOOT 无对象配置时原样，白沿草普通物件仍采集成功后消失；正式 v17 未修改任何生产资源。

## 3. 验证

在隔离正式内容副本中复用 M04 单格区域、暂移除白沿草展示，仅为测试配置合成宝箱和测试奖励（药品两种各1、银两7），不进入正式内容包或 debug-room。使用真实 E、真实地图切换、SaveFile、已有 GameSession 奖励及收据。已开与未开磁盘读档、新游戏重置、重复触发无奖励；库存满与银两 long 溢出通过合法快照故障注入，验证没有部分变化、完成键未写入、保存后仍可重试；恢复合法资源后真实 E 成功。核心另验证失败/成功完成键、旗标变化、跨图、非法非 LOOT 或不适用图片。自定义双图片的测试只引用既有占位图集，不制作美术。

新增 2 core + 3 gdx，保留 518 旧测试，预计 523。FULL CI、实际 XML 和审计门禁，既有原生更新回退及两秒收据回归不变。没有实际 GPU 视觉验收；#124 不提前关闭。D 再考虑调试小屋接入；正式宝箱位置/数量/奖励、钥匙以及正式美术待决，不开发第二章、RC2。
