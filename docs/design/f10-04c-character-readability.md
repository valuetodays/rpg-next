# F10.04C · 人物称谓与关系可读性

2026-12-25；关联 [#119](https://github.com/valuetodays/rpg-next/issues/119)、[#134](https://github.com/valuetodays/rpg-next/issues/134)。

F10.04B [PR #156](https://github.com/valuetodays/rpg-next/pull/156) / [PR CI #515](https://github.com/valuetodays/rpg-next/actions/runs/51698127838) / [main CI #516](https://github.com/valuetodays/rpg-next/actions/runs/51698634751) FULL SUCCESS，main `55d3f236d3b385eecc3cb38f2e233ce979443447`；实际 XML 两次均501/501（246 core、255 gdx），零 failure/error/skip，audit errors=[]、desktop BLOCKED_ENVIRONMENT。C 正式 v14 候选：#119 纸鸢孩子展示名和九处说话人统一「爱玩的小孩子」，同步地图元数据；#134 首次提及梁平原句加入「我儿子」，保留人物、后续台词、任务守卫/物品/银两/存档，零生产 Java。保留501旧测试，新增一项资源一致性回归（预计502），加强真实 Q01 逐帧对白断言。待 FULL PR/main；实际玩家集中验收、#119/#134 不关闭；F10.09B、F10.10、#122、正式美术、第二章、RC2 继续暂缓。

## 基线证据

- PR #515 [实际 XML](https://github.com/valuetodays/rpg-next/actions/runs/51698127838/artifacts/17814182413)、[audit](https://github.com/valuetodays/rpg-next/actions/runs/51698127838/artifacts/17814081108)；main #516 [实际 XML](https://github.com/valuetodays/rpg-next/actions/runs/51698634751/artifacts/17814795297)、[audit](https://github.com/valuetodays/rpg-next/actions/runs/51698634751/artifacts/17813783129)。两轮 FULL 五阶段及 build success，实际 desktop BLOCKED_ENVIRONMENT。
- Protect main 要求 PR 与 build，不修改 CI、Ruleset 或测试门禁。

## 正式 v14 内容

1. M01 `kite_child` 玩家展示名从「提及纸鸢的孩子」改为「爱玩的小孩子」。正式外置 properties 中 1 个 actor.name、9 个 SAY speaker 同步（接取4、归还1、默认/等待/找到/已归还各1）；正式 M01 Tiled 对象 displayName 同步，ID、空间、触发资格不变。发烧的孩子仍是不同角色。F08 历史地图 fixture 不改。
2. M01 `kite_child_return` action 4 原梁婶台词「下次先告诉我，别独自爬树。这只纸鸢，是梁平少年时给我糊的。」改为「下次先告诉我，别独自爬树。这只纸鸢，是我儿子梁平少年时给我糊的。」采用实施计划原候选，仅新增三个字；玩家首次听见梁平名字即可知道母子关系。后半段自然揭示药物、受伤经过、母亲牵挂但不求情、周师傅收药不原谅等旧叙事完全保留。不新增梁平登场或透露去向；不改变纸鸢、银两、原有事件守卫、步骤、支线完成与保存逻辑。
3. 正式编剧脚本与人物档案同步。除 M01 单个地图对象展示名元数据外，不改地图几何、资产、生产 Java 或其他正式内容；revision v14，存档结构不改。

## 验收

- 添加一项正式加载回归：Tiled 及剧情 MapView 玩家名字一致、演员 ID/坐标一致、全部九处对白名称准确、首次梁平提及及后一句准确。
- 加强原实际 Q01 全流程：默认/等待/取得/归还后的重复对白说话人；接取原全部七句说话人且不泄露梁平，交付实际首次介绍及后一句准确；原守卫、战斗、物品、五两奖励、两两修理、保存恢复及后续支线断言保留。
- 正式 revision 断言同步，保留全部501旧用例，预期502（246 core、256 gdx），仅以实际 XML 和 FULL 审计作为门禁。玩家能否自然理解仍待集中实机验收，#119/#134 不关闭。
- F10.05 下一阶段需独立实施；F10.09B、F10.10、#122、正式美术、第二章、RC2 暂缓。
