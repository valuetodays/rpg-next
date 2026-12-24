# F08.02B2B · 老人小屋正式接入

日期：2026-12-24。依据用户确认的独立 3×3 外观、8×7 室内以及老人「在家→门口小路等待→回家」生命周期。先验证 [B2A](f08-02b2a-elder-lifecycle-candidate.md)，再迁移正式包。

F08.02B2A [PR #112](https://github.com/valuetodays/rpg-next/pull/112) merged at `5e6f3af5bb5055c3b5ab912e2f16e51647f982c9`. [PR #455](https://github.com/valuetodays/rpg-next/actions/runs/51516512380) and [main #456](https://github.com/valuetodays/rpg-next/actions/runs/51518154679) FULL SUCCESS; actual JUnit XML archives each 440/440 (235 core, 205 gdx), 0 failure/error/skipped; five stages success, audit errors=[], final build success. Exact PR head `99d265dfb6f90d3648d296c5b3df4a00d5721d87`, base `721e9b97605ca1a5e800dc56161e1286ef0ce86e`, merge preview `97ca871466db9134a9256c76e6e81696e7f648a9` checked; Protect main active, no bypass. Delivery skipped by policy; desktop BLOCKED_ENVIRONMENT.

## 正式内容迁移

- 正式 manifest revision 从 chapter-01-classified-v8 更新为 chapter-01-classified-v9，注册 M08 老人小屋；M01 独立 3×3 外观，M08 8×7，复用已验证样板及既有临时图块。M08 使用 COURTYARD 既有临时场景类别配置；不制作正式美术或音频。
- 永久世界身份 char_g（老人），M08 HOME、M01 VISIT，非成长角色；家中锚点 (4,3)、候客 (10,7)，同一时刻仅一处。进屋与出屋使用 B1 已验证的 POSITION/INTERACT 门规则，玩家、NPC 不互相引发转场。屋内 scene-only 伙伴锚点 (3,4)。
- 直接迁移 B2A overlay 的正式事件键值，原台词及剧情事实、旗标、家书、优先级和临时领队作用域不变。接取 ONCE 事件键从 M01:q03_start 变为 M08:q03_start；原日常 ONCE 移至 M08，M01 保留等待日常提示及交付。NPC_CROSS_COMMIT 在实际走到 passage 后才提交，拒绝时不能误完成或遗失家书。回家后正常本地 routine。
- 不修改任何生产 Java。旧开发存档不承诺兼容（新世界 NPC 和事件键）；正式复测从新游戏开始，v9 当前存档的存读档与守卫拒绝/重试有独立覆盖。不引入迁移、正式美术、第二章或 RC2。

## 自动化门禁

- 使用实际生产默认/外置包，验证迁移的每条 overlay 键值与独立 B2A 基线一致；冻结 v8 原始 M01 TMJ fixture，保留 F08.01 非相关区域不变、尺寸、家具、碰撞及路径断言。
- 保留所有原 440 个 JUnit 用例；调整地图集合、门户计数、安装/回滚 revision、NPC 槽/本地 routine、原 Q03 四方向、原对白/朝向/停顿、支线交叉、队伍条件、取消、守卫拒绝、阻塞、保存及 E05 外置包；测试专用临时事件移到始终可交互的村内装备商人。
- PR exact head/base/merge preview 的 FULL CI 与 XML、五阶段 scope audit 均需核验；通过后按 Protect main 规则合并，再验证 main FULL。B2B 实际 CI 结果待核实；禁止用候选 440 PASS 替代正式包门禁。桌面图形验收列入 F09。

## 后续

F08.03 在 B2B main 验证完成后独立核查；保留现有支线和剧情，不扩大范围。

## 首轮正式 CI #457

[CI #457](https://github.com/valuetodays/rpg-next/actions/runs/51519259508)，head `d55751ee60148a332883211a58d5e5d1f111304a`：下载实际 JUnit XML，440/440（235 core、205 gdx），0 failure/error/skipped；build/test、install-dist、content-update 均通过，但 native E05 失败，日志 `Missing map.M01.events=enter_inn,`。根因是 v9 正式列表新增 enter_home 作为首项，E05 脚本仍匹配旧前缀。同步精确前缀以保留新入口、原入口和 trial_finish；不修改生产配置、不减少验证，无合并。重新 FULL CI。

## 正式门禁结果

F08.02B2B [PR #113](https://github.com/valuetodays/rpg-next/pull/113) merged at `4421afd12b53051f462ce847cd92199c45e5d9d5`. [PR CI #458](https://github.com/valuetodays/rpg-next/actions/runs/51519716850) and [main CI #459](https://github.com/valuetodays/rpg-next/actions/runs/51522370926) FULL SUCCESS; actual XML archives each 440/440 (235 core, 205 gdx), 0 failures/errors/skips; five stages success, audit errors=[], plan/audit/build success. Exact PR head `c2a6100faebd0a95c13d2fb928ded5f7bc0b3971`, base `5e6f3af5bb5055c3b5ab912e2f16e51647f982c9`, preview `db56fe20130e828a249e2434ce61f832b3583b95` checked immediately before merge. Delivery skipped by policy; actual desktop BLOCKED_ENVIRONMENT. Native E05 repair verified. [PR XML](https://github.com/valuetodays/rpg-next/actions/runs/51519716850/artifacts/17740064573), [main XML](https://github.com/valuetodays/rpg-next/actions/runs/51522370926/artifacts/17742631768).
