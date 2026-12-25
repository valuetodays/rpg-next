# F10.06A · 通用地图物件目录与显示生命周期

日期：2026-12-25。状态：工程完成（PR #162、PR CI #530 / main CI #531 FULL SUCCESS，实际 517/517、0 failure/error/skip；[证据](https://github.com/valuetodays/rpg-next/pull/162#issuecomment-8053868498)），真实桌面待集中验收。依赖 F10.05B1/B2，关联 #123/#124。

## 1. 基线与目的

正式 v16，F10.05B2 PR #161，main be2d89c7b011d314b23933e7c97051c31e0e0a94，PR #528/main #529 FULL SUCCESS，实际 513 JUnit（251 core、262 gdx）。本批只建设通用配置/只读显示投影，不接入正式白沿草、不调整任务/奖励/地图，不制作正式图像。

已有地面图块与碰撞、ShowProp 临时演出、LOOT 和一次性事件分别承担既有职责。不能把临时演出图像当持久地图物件，也不能用一个 HUD 标记替代物件。复用事件调度、资源及旗标判断、完成事件键、静态图片目录、GroundAnchor、地图静态碰撞，不另建 ECS、拾取 API、存档字段或脚本语言。

## 2. 外置配置

以下为示意结构，实际测试用隔离的正式内容副本；不直接写进正式资源：

```properties
map.M04.objects=test_collect,test_decor
map.M04.object.test_collect.tile=12,8
map.M04.object.test_collect.collision=MAP
map.M04.object.test_collect.event=q02_collect
map.M04.object.test_collect.image=object_test
map.M04.object.test_decor.tile=13,8
map.M04.object.test_decor.collision=MAP
map.M04.object.test_decor.conditions=FLAG_TRUE:q02_clue
```

- objects 可省略，旧包不产生物件；ID 为地图内稳定标识（字母数字下划线连字符），同图 ID 和锚点不得重复。
- tile 必须在图内；image 可省略，使用中性占位图形。指定图片须通过现有静态图片资源目录校验。
- MAP 是唯一支持的碰撞策略。地图静态碰撞仍权威；物件显示和消失绝不增删墙或改路径，事件锚点至少有一个静态可行走的相邻格。暂不支持动态碰撞。
- event 若指定，须关联同一个地图、允许玩家主动触发的 ONCE REGION 事件，且其唯一触发区域为该单格。不可另写 presence conditions 来复制/漂移事件条件。
- event 若省略，为非交互装饰，可选已声明的 FLAG_TRUE/FLAG_FALSE 条件；不新增交互、奖励或完成状态。

## 3. 生命周期与绘制

| 状态 | 显示 |
| --- | --- |
| 其他地图 | 否 |
| Linked ONCE 已完成 | 否 |
| 自身事件正在执行且未完成 | 是 |
| 尚未开始、事件非空间条件不成立 | 否 |
| 尚未开始、事件非空间条件成立 | 是 |
| 装饰 | 根据旗标谓词（无谓词始终可见） |

显示与 E 准备状态独立：距离、面向、人物占位和当前 HUD mode 不直接决定物件是否存在。实际交互仍使用原 matcher/dispatch，不绕过静态或动态空间约束。真实事件完成后依据原 completedOnce 消失；取消/失败不新增完成键。存档、读档及地图切换读取原状态，无独立消耗标志。显示查询不改变状态。

地面之后、演员之前绘制固定脚部锚点图片或临时占位；与物件共用锚点的任务提示向上偏移；既有传送、交易、宝箱和调查提示保留。图片是临时资产/示意，不承诺正式美术或实机效果。

## 4. 验收边界

- 2 项 core：实际 E 触发、取消/完成、切图、旗标、只读投影、碰撞不变；非法 ID、地图锚点、事件和条件拒绝。
- 2 项 gdx：隔离外置正式 v16 内容副本，加入图像与装饰，真实 Q02 调查、采集、对话阶段、存读档、切图；校验非法图片、事件、坐标、旗标和碰撞。正式包零变更。预计 517 JUnit，旧测试不减、不跳过；验收必须读实际 XML 与审计产物。
- 本批未实施宝箱已开外观（C）、正式白沿草（B）、调试小屋（D）；不确定的正式宝箱奖励、数量及位置不擅定。真实 Windows 桌面观察留集中验收，#123/#124 不关闭。
