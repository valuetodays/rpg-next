# F02.09 · 地图领队综合回归与正式场景接入

2026-12-22 · 前置 [F02.08 PR #54](https://github.com/valuetodays/rpg-next/pull/54)、[CI #318](https://github.com/valuetodays/rpg-next/actions/runs/51069821654) 和 [main #319](https://github.com/valuetodays/rpg-next/actions/runs/51070486116) SUCCESS，main 7c05ae9。F02.01A～08 已合并。本阶段不新增产品玩法或 Java 引擎功能，不开放玩家自由切换，不做第二章或正式美术。

## 既有演出兼容

永久人物 ID 以 char_a/char_b 为准，player 是地图控制槽，liuqinghe 是已绑定 char_b 的局部独立演员槽。入队后的六个既有演出需要独立呈现 char_b；保留原有所有台词、姿势、坐标、朝向、战斗、资源、条件和任务推进。新增首步 SET_MAP_LEADER，指定 char_a，避免当前领队 char_b 与场景演员重复。每段使用独立的 chapter01.<eventId> scope，不操作其他任务的 scope。

| 地图 | 事件 | 收尾 |
| --- | --- | --- |
| M02 | compensation_delivery | 独立演员退场后、提交标记前 RESTORE |
| M02 | package_transfer | 同上 |
| M02 | urgent_report | 同上 |
| M02 | care_arrangement | 同上 |
| M04 | kite_tree | 战斗胜利、独立演员退场后 RESTORE |
| M01 | chapter_finish | 完成时由章节边界清除所有 scope；取消时回到原有 scope 顺序 |

章末保留双人走出画面、淡出及原天气切换时机（新增首步导致 fromAction 15 移至 16）。章末不提前 RESTORE，否则仍在场的 char_b 会与控制槽冲突。结束后不保留章节内 scope。入队前 M02 night_scene、M03 next_day_visit 等场景不作多余切换；单纯对白中的发言人也不自动改变领队。默认路线仍由 char_a 带队。

## 验证矩阵

- F02.08 独立外置夹具：任意已配置伙伴（char_z / char_d），覆盖指定、取消、角色互斥、切图、存档、战斗和离队。
- ChapterOnePlaythroughTest 新增持久 char_b 带队整章路线：仅在临时导出的 M03 剧情中加入持久 scope，真实交互触发；原主线、两条证据、既有纸鸢支线及 M01～M05 切图均继续可玩。独立演员出现时必须是 char_a 领队；各稳定节点及磁盘读档必须恢复 char_b 并保留原 scope；章末先取消再确认，最终无 scope、默认领队 char_a。
- 原有默认带队整章、各证据组合、支线、资源/战斗结果、各床边站位、场景天气/道具配置、当前版本存档、错误包拒绝、同 JAR/原生启动器的内容更新与回退仍由全量 CI 检查。
- CI 待实际核验。真实窗口、人物显示质量、玩家体验仍由最终集中试玩确认，不能据 CI 宣称实机验收。历史开发版存档迁移不在范围。

下一步 F03.01 药铺东南布局和既有对白审查。F03/F04 新支线尚未开发；后续使用相同通用指令，不为剧情写专用 Java。
