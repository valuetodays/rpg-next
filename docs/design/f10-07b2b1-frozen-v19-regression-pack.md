# F10.07B2b1 · 冻结 v19 完整历史回归包

日期：2026-12-25。状态：已合并，PR/main FULL SUCCESS；正式 v19 在 B2b1 不变。

## 基线与范围

F10.07B2a [PR #172](https://github.com/valuetodays/rpg-next/pull/172) / [PR CI #552](https://github.com/valuetodays/rpg-next/actions/runs/51752051625) / [main CI #553](https://github.com/valuetodays/rpg-next/actions/runs/51753795062) FULL SUCCESS，main `db88f9646a324bba2525ca05c69db9faa3fe7402`，两次实际 XML 均542/542（255 core、287 gdx），0 failure/error/skip；EquipmentShopInteriorCandidateTest 6/6，audit errors=[]、desktop BLOCKED_ENVIRONMENT。[证据](https://github.com/valuetodays/rpg-next/pull/172#issuecomment-8060905449)。B2b1 候选冻结正式 v19 完整19个 manifest 文件的原 Git blob（包括图块/人物占位 PNG），只在 gdx 测试资源中；HistoricalV19 不回退当前资源，历史 B1/B2a、A2/A3/A4/A4b、规则/旧安装回归改用固定包，原断言保留。新增2项（预计544，core255/gdx289），检查全部 blob 指纹、真实安装及当前 v19 字节同一性。不改生产资源、生产 Java、CI；FULL PR/main 通过后 B2b2 才升级正式 v20、调整受影响的现行商店/门/地图/整章测试并增加 v20 回归。仍待真实桌面验收，#121 等不关闭；F10.09B、F10.10、#122、正式美术、第二章、RC2 暂缓。

## 快照来源与隔离

源 commit `db88f9646a324bba2525ca05c69db9faa3fe7402` 的正式 content manifest，复制完整19个声明文件，包括四个规则 JSON、七张地图、章事件/美术/开场、基础内容、三项资源及 manifest。每个历史文件直接复用同一 Git blob SHA，未重新序列化、未编辑历史资源。

路径为 `engine-gdx/src/test/resources/fixtures/f10-07b2b1/v19/`，不出现在正式 manifest 或发布资源目录。HistoricalV19.source 只读该固定目录，缺失即抛 IOException，不从当前包补齐。测试导出、安装、激活仍走真实 StoryContentBundle 与 ContentInstallation。

| 历史资源 | 原 Git blob SHA |
| --- | --- |
| `content-pack.properties` | `710fe63b9a3086c57d6cdc33e3b0b40edc51a1f6` |
| `content/chapter-01-base.properties` | `dd69c2c752c4ef16582d96eae815461c0e4fb5a2` |
| `content/skills.json` | `ae16878080de058b21d8dee29c2e8f2b6382db94` |
| `content/growth.json` | `20d3c9050e720570f91fd224e4f486971a9513ee` |
| `content/items.json` | `2003159213af3fd10d8e38f59952834531ff54cf` |
| `content/encounters.json` | `e3131a7ff682a80dc5233b6321776344d9eb2978` |
| `content/chapter-01-map-content.properties` | `185ac6c212b3d6531cfaba328cdb16706dd0a2cb` |
| `content/chapter-01-story-art.properties` | `10ecc1511fc13164e020bd9eb00caec4ba912600` |
| `content/opening.properties` | `2117628e5227df98f39902293246cdba9012cc30` |
| `maps/chapter-01/m01-qingxi-village.tmj` | `8b7d27d852f84fce05b2474f0d5a7a3f63402030` |
| `maps/chapter-01/m02-linxi-inn.tmj` | `75106660b9be7bb82edcb1eb5fe534b1139ba901` |
| `maps/chapter-01/m03-pharmacy.tmj` | `3e940b7ef5326e552bab68acbfcc51ee5b7e61cf` |
| `maps/chapter-01/m04-east-bank.tmj` | `b36862d1329a72585b680a597b6e056c3f4fc29b` |
| `maps/chapter-01/m05-old-warehouse.tmj` | `8128540555ac8cb3cfc290aace49495d1061463d` |
| `maps/chapter-01/m07-inn-kitchen.tmj` | `c811e48a1ea297efd1e0da4dfcb6066f93b125d9` |
| `maps/chapter-01/m08-elder-home.tmj` | `d4c57c3e1488ec5dc824fe566624e7bac77ab143` |
| `tilesets/chapter-01-blockout.tsj` | `4358a98423aa6586e6dcbf9c6a049bc62bb1a849` |
| `tilesets/chapter-01-blockout.png` | `33895d21e815faf444b9d3b010e623b5da616218` |
| `actors/temporary-roles.png` | `bc00a3874cd7490f91494e4d16cff9f310422f8a` |

新增两项测试：逐文件校验 Git blob ID（文本允许 Windows CRLF checkout 转换回 LF，PNG 不转换）；完整 manifest、角色/地图、缺失文件拒绝及真实安装逐字节核对；第二项在本阶段验证正式 v19 与快照完全相同，下一阶段改成覆盖完整声明的明确 v20 差异，而不是删除测试。

## 测试切换

- EquipmentShopInteriorCandidateTest：B1 与 B2a 六项从固定 v19 导出/读取/安装；仍证明无规则拒绝、明确规则迁移及回退，不改断言内涵。
- NaturalBoundaryCandidateTest、VillageLivingSpaceCandidateTest、VillageLivingSpaceMigrationTest：固定历史地图、旧版安装和历史候选的基底，不将现行资源当历史源；现行裸边界断言保留。
- ClassifiedRuleFilesTest 与 ContentInstallationTest：固定 v19 规则及旧版迁移回归；其余现行资源安装与非法规则测试保持。
- 现行正式交易、传送、主线及地图审计测试未改动。本阶段仍以 v19 为正式内容。

## B2b2 后续门禁

B2b1 已通过 [PR CI #554](https://github.com/valuetodays/rpg-next/actions/runs/51755029665) 和 [main CI #555](https://github.com/valuetodays/rpg-next/actions/runs/51756442647)，实际 XML 各544/544（255 core、289 gdx），0 failure/error/skip、audit errors=[]；main `fb6930d4893dcdb73b205da91acf248566cd81a4`，desktop BLOCKED_ENVIRONMENT。B2b2 见[正式迁移](f10-07b2b2-formal-equipment-shop.md)。以下为历史门禁原文。

待本 PR 与 main FULL，实际 XML 预计544（255 core / 289 gdx），再复制 B1 已验过的四个变更文件及 M09、加入 B2a 迁移规则、提升 revision v20。注意现行商店及整章测试要使用新门/室内交易，旧内容版本断言要明确历史/现行归属；所有旧测试须保留，新增正式 v20 正反向存档/安装/交易/门回归。新档反向读取 v19 不保证兼容，更新前保留原档。真实桌面仍待集中验收，未关闭反馈，不引入正式美术或第二章、RC2。
