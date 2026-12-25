# F10.07A3 · 正式自然边界资源迁移

日期：2026-12-25。状态：正式资源候选 v18，待 FULL PR/main；桌面视觉待集中验收。关联 #125，不关闭反馈。

## 合并后工程验收

F10.07A3 [PR #168](https://github.com/valuetodays/rpg-next/pull/168) / [PR CI #543](https://github.com/valuetodays/rpg-next/actions/runs/51730158846) / [main CI #544](https://github.com/valuetodays/rpg-next/actions/runs/51730764981) FULL SUCCESS，main `7d85b91af3a4afde8bb6ce90fb3fd28e57c14d1c`，实际 XML 两次均531/531（255 core、276 gdx），0 failure/error/skip，NaturalBoundaryCandidateTest 6/6，audit errors=[]，desktop BLOCKED_ENVIRONMENT。[合并后证据](https://github.com/valuetodays/rpg-next/pull/168#issuecomment-8057091608)。 正式 v18，原门与碰撞不变，桌面待集中验收。

## 基线与决策

F10.07A2 [PR #167](https://github.com/valuetodays/rpg-next/pull/167) / [PR CI #541](https://github.com/valuetodays/rpg-next/actions/runs/51728664086) / [main CI #542](https://github.com/valuetodays/rpg-next/actions/runs/51729099611) FULL SUCCESS，main `8cace76a295bff0f3f4b896dc317d64aa6befd51`，实际 XML 两次 529/529（255 core、274 gdx），0 failure/error/skip；NaturalBoundaryCandidateTest 4/4，audit errors=[]、desktop BLOCKED_ENVIRONMENT。[证据](https://github.com/valuetodays/rpg-next/pull/167#issuecomment-8056777751)。

本次仅迁移已通过 A2 的占位视觉，不引入新地图地理计算、运行时逻辑或未经验证的入口坐标改造。原需求是在看似可走而实际阻挡的位置表达树林、河岸等自然障碍，并按相邻地图对应裁剪；当前正式目标是保留图内单格 ENTER 传送且边缘碰撞有可见占位，接缝视觉服从旧门守卫，不将道路底层拼接当作真正开放的连续道路。将实际半棵树素材和精细路口体验留到美术/实机；如需把入口移动到真正边界、打开无缝道路，须另行验证原剧情守卫、到达方向/落点与不立即返回，不能混在本次已验证资源迁移内。

## 正式变更

- 两张正式地图 M01（48×36）与 M04（44×28）的 TMJ 使用 A2 fixture 的完全相同文件内容，正式 revision 从 chapter-01-classified-v17 提升至 chapter-01-classified-v18。其余正式资源、所有脚本/台词/经济/地图大小、Collision/Triggers/Actors/SpawnPoints、正式 M08、生产 Java 均不变。保持原 M01 east_exit (44,17) 至 M04 (3,14) RIGHT 和 M04 west_exit (2,14) 至 M01 (43,17) LEFT；未开放调查仍显示旧警告。
- 裸阻挡边界 M01 150→0，M04 105→0；原阻挡、静态可达集合不变。边界使用原有 GID3 水、GID13 树干、GID15 岸边和 GID14 树冠。世界格偏移 (48,3) 对应 28 行，A2 的双片段 grove 与可走前景继续验证。道路底层对齐但边界仍被树林遮挡，传送仍由原有事件执行。没有新正式美术/真正半棵树贴图/无缝渲染。
- 原始 v17 的两张正式地图逐字复制为测试 fixture `fixtures/f10-07a3/v17/`，保留 A2 已审批候选及接缝 sidecar，不打包进正式内容。用于重现旧边界统计和旧地图回退；v17 其余资源与 v18 相同，测试从正式导出构造隔离旧版。正式清单只含正式地图。

## 验证

保留全部 529 旧 JUnit，包括 A2 四项：旧统计使用历史 v17 fixture，隔离候选仍使用 A2 fixture，逐格旧→候选等价/地形接缝/实际守卫与存读档仍验证；原版号契约断言明确更新为 v18，不移除断言。新增两项 GDX（预计531，255 core、276 gdx）：

1. 真实安装 v18，核对两张安装 TMJ 与 A2 fixture 字节完全一致、旧/新空间对象与可达集合全等，并在正式安装包直接运行双片段接缝断言。
2. 真实安装 v18，重复未开放警告、方向输入阻挡、实际剧情开调查、原东行与返回落点/朝向、磁盘 SaveFile；将历史 v17 安装并切换，实际读 v18 存档继续走到东岸；旧存档再激活 v18 并回村，校验快照相等、原正式 v18 文件未被覆盖。既有原生安装/内容更新回退及 FULL CI 不变，无跳过测试。

桌面实际图像与自然感仍待集中验收，不能仅用 GID 判定最终美术体验。#125、#133、#121、#123、#124、#132 仍开放。后续 A4 村落生活空间外观候选、B 装备铺独立屋；不实施 F10.09B、F10.10、#122、正式美术、第二章和 RC2。
