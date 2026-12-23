# F05 · 第一章三支线与领队综合回归

基线 main `3eb44767d58abaf6986c67a347463e4281c5bf2a`，F04.08 [PR #71](https://github.com/valuetodays/rpg-next/pull/71) / [CI #360](https://github.com/valuetodays/rpg-next/actions/runs/51250827053)、[main #361](https://github.com/valuetodays/rpg-next/actions/runs/51252682235) SUCCESS。正式 revision chapter-01-classified-v3。F02–F04 支线与领队自动化基线，非成品冻结。

## 综合矩阵增量

| 组合 | 本轮验证 |
| --- | --- |
| 完成顺序 | 补齐其余 4 种 Q01/Q02/Q03 全完成排列、Q03 与 Q01/Q02 两两配对的 4 个方向；结合既有无支线、单条、Q01/Q02 双方向及 F04.08 两个全排列，覆盖 0、1、2、3 条的所有完成顺序 |
| 真实存档与当前版本续接 | 从正式安装包开始，Q03 持信、Q02 采药、Q01 持纸鸢，实际战斗及主线五地图，char_b guide 在 char_a delivery 上层；取消章末一次，保持两 scope 和三个持有物；确认结章、双 scope 清除，当前版磁盘完成档保留人物、物品、剧情及银两 |
| 隔离续接探针 | 同一正式资源基线，新增仅测试用 route 入口，与完成档加载路径比较完整快照；不重播已完成剧情、不重复发奖、不复活旧作用域；回第一章完成三条未交任务，只有 Q01 +5 银，Q02/Q03 无额外资源变化，重新存读档、探针结束 |
| 既有回归 | F02 真实领队、演员和持久化；F03/F04 实际成员条件、对白优先级、转向、停顿、事件失败与取消、物品共存、正常战斗及阶段暂缓；本轮全量 CI 继续执行 |

所有新路线从新游戏及真实输入驱动；不注入完成 Flag。测试探针复用已有中性续接测试文案，不是第二章创作。原独立测试均保留。未承诺历史开发版旧存档兼容；回退仅配套包及其快照。

## 基线实证及本轮门禁

CI #360 JUnit 共 360（core 186、gdx 174），0 failure/error/skipped。已抽查 CI #361 native-content-evidence：E05 baseline/live/live-restart/upgrade/upgrade-restart/rollback 六阶段 PASS，错误入口拒绝且指针不变；E05_FROZEN_ENGINE_PASS；62 项 EXE/app、96 项生产 Java 前后 SHA-256 清单文件逐字节一致。desktop-evidence：Unicode self-check PASS，desktop-spaces/desktop-unicode 为 BLOCKED_ENVIRONMENT（WGL/OpenGL）。这些结果只属于已核查基线，本轮 CI 须重新确认，不以旧证据冒充本轮结果。

## 叙事与集中玩家验收

- Q01 原五两奖励和可选两两修鸢支出；Q02 柳清禾主导采药、送达、道谢无物质奖励；Q03 沈舟交涉、交付及可选告知不等于儿子归来，无物质奖励。不让不同人物预知未经历事实；不在第一章点明第二章回响。完整正式对白来源 F03/F04 文档，不在本轮改词。
- 正式 Windows 环境集中试玩入口、雨夜序章/跳过、三条支线及主线、队伍切换和临时覆盖、同屏站位/朝向/停顿、战斗动作和音效、存读档和回访、章末提示与取消；可选不接支线通关作第二条路线。玩家不必逐个运行 JUnit 或重复人工验证 16 种完成顺序。
- 人物美术、武学/剧情正式特效和实际视听手感尚待约定阶段；Issue #1 M05 长按暂缓、Issue #2 新提示体验及 Issue #13 敌方目标选择仍待集中核实。自动化不代替视觉验收；不发布 RC2、不开始正式第二章、不宣布第一章成品冻结。

本轮仅测试及文档。剩余产品事项按用户确认顺序讨论。

## 2026-12-23 · F05 最终工程证据

[PR #72](https://github.com/valuetodays/rpg-next/pull/72) 已合并，功能与测试基线 main `f960d3a2c41db2b0652af944f9643c349094110e`。[PR CI #362](https://github.com/valuetodays/rpg-next/actions/runs/51253531777)、[main CI #363](https://github.com/valuetodays/rpg-next/actions/runs/51254198516) 均 completed/success。两次 JUnit XML 分别核验 core 186、gdx 176，共 362 项，0 failure/error/skipped；两项新增综合测试通过，连同前序覆盖全部 16 种支线完成顺序（1+3+6+6），三条待交任务的当前版完成档隔离续接及返回交付成功。并非穷举每个可能的输入和交错状态。

两次 native-content-evidence：E05 baseline/live/live-restart/upgrade/upgrade-restart/rollback 六阶段 PASS，非法入口拒绝、指针不变，E05_FROZEN_ENGINE_PASS；62 项 EXE/app、96 项生产 Java SHA-256 清单前后逐字节一致。同一引擎、v3 正式包与隔离测试包的工程验收成功，不代表正式第二章已有。两次 desktop-evidence：Unicode self-check PASS，desktop-spaces/desktop-unicode BLOCKED_ENVIRONMENT（hosted WGL/OpenGL 不可用）。[原始 PR 实证记录](https://github.com/valuetodays/rpg-next/pull/72#issuecomment-7980469005)。

F02–F05 本轮工程研发与自动化回归收尾；玩家实机、正式人物/武学/剧情特效及成品冻结未完成。后续参照 [第一章成品制作路线](chapter-01-production-roadmap.md)，先讨论人物资源设计基线，未获确认不生成正式美术、不启动第二章、不发布 RC2。Issue #1 保持暂缓，Issue #2、#13 实际体验待集中核查。
