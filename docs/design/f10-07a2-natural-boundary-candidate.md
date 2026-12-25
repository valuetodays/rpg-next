# F10.07A2 · 自然边界与接缝隔离候选

日期：2026-12-25。状态：隔离工程完成，待后续集中桌面体验。关联 #125；不关闭反馈。

## A2 工程验收

F10.07A2 [PR #167](https://github.com/valuetodays/rpg-next/pull/167) / [PR CI #541](https://github.com/valuetodays/rpg-next/actions/runs/51728664086) / [main CI #542](https://github.com/valuetodays/rpg-next/actions/runs/51729099611) FULL SUCCESS，main `8cace76a295bff0f3f4b896dc317d64aa6befd51`，实际 XML 两次 529/529（255 core、274 gdx），0 failure/error/skip；NaturalBoundaryCandidateTest 4/4，audit errors=[]、desktop BLOCKED_ENVIRONMENT。[证据](https://github.com/valuetodays/rpg-next/pull/167#issuecomment-8056777751)。

## 基线与范围

F10.07A1 [PR #166](https://github.com/valuetodays/rpg-next/pull/166) / [PR CI #539](https://github.com/valuetodays/rpg-next/actions/runs/51727296973) / [main CI #540](https://github.com/valuetodays/rpg-next/actions/runs/51727431613) DOCS SUCCESS，main `e04a40d172b882b4fac49d3902b492fc159d6cfa`，audit errors=[]，[证据](https://github.com/valuetodays/rpg-next/pull/166#issuecomment-8056391795)。纯文档未新跑 JUnit，工程基线 PR #165 / CI #537/#538 FULL 实际 525/525（255 core、270 gdx）零 failure/error/skip，desktop BLOCKED_ENVIRONMENT。

复用 v17 原尺寸与 Collision/Triggers/SpawnPoints/Actors，全保留。两个测试资源 TMJ 放在 `engine-gdx/src/test/resources/fixtures/f10-07a2/`，通过真实 StoryContentBundle.exportBundled 导出到临时目录，再替换其中两图、将隔离 revision 改为 fixture-f10-07a2。所有其他实际导出文件逐字节比较；正式目录、正式 manifest、地图、剧情/经济、Java 和 CI 一律不变。共享既有占位 Tile atlas（32px，非正式美术），不导入图片或新运行时地图系统。

## 候选边界与接缝

- 原先七图只有 M01/M04 外围大范围裸格；候选两图全部边缘阻挡均表达为原有水 GID3 或树干实体 GID13，原 Collision 格集合不变，裸阻挡格分别由 150/105 到 0。保留村庄溪流/桥、东岸栈桥/仓房、室内图、所有 actor/trigger/spawn。
- M01 东边 x47 与 M04 西边 x0 在世界偏移 (48,3) 下匹配 28 行 Ground Decoration。世界 y3..10 为原东岸水向村庄边缘延伸，村庄 x46,y3..10 用原 GID15 岸边过渡，仍静态可走；y11..13 为岸边，y16..18 为道路底层，其余为基础地面。原村庄 x47,y19 的额外道路格收窄一格。水面、树干按原地图阻挡；前景 GID14 不额外产生碰撞。
- 作者 sidecar seam.properties 是一个测试/内容制作契约，不是运行时 manifest 或新脚本：同一 grove ID，世界矩形 x47..48,y22..24，两个本地裁剪 x47,y22..24、x0,y19..21。两片 GID13 底部及 GID14 上部见 TMJ，世界格无重叠、无缺口；独立测试另确认两片前景各超出至可走格，不加碰撞。此处是共享**格子树林占位组**，不是已经制作美术意义的半棵树。
- 当前两个道路都在原地图内单格触碰传送，外围碰撞全部保留。接缝地下道路 GID 对齐但边缘有树干遮挡、并非已经开放的无缝道路；守卫未开放时原沈舟警告仍出现，玩家无法越过树木边缘。原入口 (44,17)/(2,14) 与返回 (43,17)/(3,14)，到达方向 LEFT/RIGHT 不变。A3 迁移前须确认室外路口视觉、是否需要移动至边缘单格、守卫提示和真实体验；不把本隔离候选当作最终地形/像素方案。

## 自动化

新增四项 GDX JUnit，保留 525 旧项，预计总 529（255 core、274 gdx）：
1. 基线七图尺寸/阻挡/可走/BFS/边界复现 A1，药铺后台合法不要求玩家可达。
2. 完整真实外置包装载、两图自然边界覆盖，所有地图的碰撞/对象层/可达集合相同；只允许两图边界、指定岸边/前景的视觉变化，其他文件和正式资源未改。
3. 28 行底层及实体/前景配对、声明同一跨界 grove 的两片世界格无重叠/缺口、前景可走格。
4. 真实方向输入触碰未开放的原东行门、原警告对白、防止绕过边界，走完整次真实开调查后向东切图、朝向、真实水边持续按键阻挡，回村与磁盘 SaveFile 往返。

不放宽旧测试、不跳过测试；FULL CI 继续执行既有原生更新与回退等门禁。实际桌面视觉、正式半棵树素材、最终接缝可走道路及可能的入口点位仍待独立验证。A3/A4/B 后续；正式内容 v17 与已确认 M08 保持原样，#125/#133/#121 不提前关闭。F10.09B/F10.10/#122、正式美术、第二章、RC2 暂缓。
