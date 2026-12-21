# OBJ-01 E02.04 · 跨地图连续剧情演出

2026-12-21 · 实现及测试提交，CI 待核验。基线 PR #35 已合并，main 32609e8ce81dcc9b66955689dd5d5acef45f4683，[CI #270](https://github.com/valuetodays/rpg-next/actions/runs/50749829753) SUCCESS。

复用 SCENE_TRANSFER/CONTINUATION 与现有事件系统；不引入脚本语言、不修改正式第一章剧情、不制作美术、不开始第二章。

## 配置契约

SCENE_TRANSFER 增加可选布尔字段 carryBlackout、carryEnvironment，默认 false。普通 TRANSFER 不接受这两个字段。源事件完成淡出后切图，目标事件可自行淡入；例如：

```properties
map.M02.event.example.action.1.type=SCREEN_CUE
map.M02.event.example.action.1.kind=FADE_TO_BLACK
map.M02.event.example.action.1.seconds=0.5
map.M02.event.example.action.1.strength=1
map.M02.event.example.action.2.type=SCENE_TRANSFER
map.M02.event.example.action.2.map=M03
map.M02.event.example.action.2.spawn=player
map.M02.event.example.action.2.nextEvent=visit
map.M02.event.example.action.2.carryBlackout=true
map.M02.event.example.action.2.carryEnvironment=true
map.M03.event.visit.action.1.type=SCREEN_CUE
map.M03.event.visit.action.1.kind=FADE_FROM_BLACK
map.M03.event.visit.action.1.seconds=0.5
map.M03.event.visit.action.1.strength=1
```

- carryBlackout 仅继承逻辑黑幕强度，并对该次地图发布抑制默认切图淡变与传送音；目标待启动帧也保持强度。FLASH、SHAKE、镜头、角色、粒子、时间、输入均不继承。
- carryEnvironment 仅继承 SET_ENVIRONMENT 已建立的覆盖字段，而非源地图默认环境；目的地图规则照常解析。目标事件可覆盖或 reset；结束/失败/取消/reset/读档自动清理。音乐和环境音仍由既有音频路由管理，不保证底层音频采样连续。
- 转移准备失败保持源图且不消费源 ONCE，成功后源事件已完成；目标失败不回滚整个链。重要故事状态在最终段提交。两段间禁止存档、移动及输入边沿复用。
- 旧 SCENE_TRANSFER 不继承表现状态；普通转移和已验收开场保持不变。

## 验证

核心测试覆盖待启动帧、淡入中间值、环境继承、输入隔离、失败/reset 清理、存档恢复以及默认行为。外部内容包测试向第一章既有回访事件插入纯配置淡变和环境覆盖，验证实际进度、对话、存档及非法布尔拒绝；测试素材不进入生产包。真实 Windows 视听接缝待集中实机验收。

下一步 E02.05：评估并配置化原开场，保留 Space 跳过、初始化一次及已验收体验。
