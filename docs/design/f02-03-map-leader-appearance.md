# F02.03 · 地图领队渲染接入

2026-12-22 · 继 [F02.02](f02-02-map-leader-state.md)。地图的控制实体一直是 player；切换是渲染资源和标签变化，不是重新生成实体、替换坐标、重排队伍或改动剧情。

- MapLeaderAppearance 从 GameSession 当前领队身份和人物成长定义读取显示名。如果领队等于艺术配置中 player 默认关联的身份，继续原 player 演员槽，以保留局部 sprite 覆盖及角色资源继承；其他领队直接使用其永久 ID 选择资源、角色模板及姿势帧。
- StoryGame 探索地图绘制的坐标、朝向、动作帧/姿势、镜头仍全部来自原地图 player 控制实体。只替换绘制时的素材键与名字。非 player 演员、序章独立绘制、战斗、立绘、HUD 主角属性不变。
- 沿用当前 art.properties 和 ActorSpriteAssets 解析/回退；未添加正式美术或新资源格式。临时同屏演员可能与领队身份重合，实际切换启用前由 F02.05 处理；F02.04 事件指令、F02.06 生命周期、F02.07 存档仍未启用。
- 测试：真实外置包中为 player 设置局部 sprite 覆盖，为 char_b 设置其自己的 sprite；验证默认保留局部覆盖，备用领队按人物 ID 取图且显示可变姓名；检查四方向三个帧，默认会话世界/队伍/背包存档快照不变。F02.02 测试独立覆盖实际领队状态；F02.03 测试素材选择，不宣称已完成真实同屏切换与桌面视觉验收。

以本 PR 实际 CI 为准；正式剧情、美术、控制指令、存档和战斗规则保持现状。后续 F02.04 才扩展外置指令。


## CI 证据

[PR #49](https://github.com/valuetodays/rpg-next/pull/49) 的 [CI #305](https://github.com/valuetodays/rpg-next/actions/runs/51042160902) SUCCESS，已合并 main `177069c`；[main CI #306](https://github.com/valuetodays/rpg-next/actions/runs/51042868736) SUCCESS。桌面视觉待集中验收；接续 [F02.04](f02-04-map-leader-actions.md)。
