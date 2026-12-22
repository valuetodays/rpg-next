# F03.04 ·《一包药》争价、查药方与确认药材

2026-12-22 · 前置 [F03.03 PR #58](https://github.com/valuetodays/rpg-next/pull/58)、[CI #326](https://github.com/valuetodays/rpg-next/actions/runs/51088089840)、[main #327](https://github.com/valuetodays/rpg-next/actions/runs/51089016349) SUCCESS，main `325c749`。依据[正式剧本](f03-03-medicine-script.md)实现 A/B 两场。仍不开放正式剧情、不生成美术、不改生产 Java 或存档格式。

## 可复用外置增量

仅测试资源 `engine-gdx/src/test/resources/q02/`：

- `map-additions.json`：M01 (22,20) 妇人、(24,20) 伙计；M03 (10,7) 等待的同一妇人、独立 INTERACT 区域 (11,9)。基于打包的真实 TMJ 加入对象，分配新对象 ID；原地图和原柜台/商店区域不改。
- `chapter-additions.properties`：两场含实际队伍条件、全部剧本对白与明确 FACE/WAIT、MOVE_TO、临时演员、短领队 scope、末尾 COMMIT_FLAGS；新 NPC 均有独立无条件重复对白。妇人以原子位置 Flag 在两地图互斥。未扣银或授予物品。
- `art-additions.properties`：仅复用现有 MERCHANT/GUARD 角色占位模板；无新图。
- `MedicineQuestContentTest.fixture` 导出原包，向临时目录实际添加上述数据，扩展已有列表并通过正式加载器读取。辅助队伍切换控制事件仅测试，不属于三份剧情增量。测试档的任务日志暂只有 confirm 一步（在 B 完成时显示完成），后续扩充到 clue/collect/deliver/thanks；不是正式任务提前完成。完整任务接入前不得发布此夹具。

## 验证计划

1. 调查开放前普通对话、开主线实际招募、柜台无提前推进；从伙计或妇人实际交互进入 A。
2. 以 char_b 原始领队进入 A/B，明确站位、关键转身、退出临时演员、精确还原既存 scope；接取和确认前无提前写 Flag。
3. 女人位置互斥，确认前后当前版本存档往返，钱包、背包、任务物品不变，重复交互不消费第二次。原主线旁证与商店仍可交互。
4. 真实队伍离队、再次入队分别测试 A/B 条件及不消费 ONCE，保留进度；验证隔离测试外的正式包没有开放残缺任务。
5. CI 以本 PR 对应提交为准，本地仅做数据字段/动作连续性和 JSON 静态检查（执行环境 Java 21，仓库目标 JDK25）。真实运行、窗口演出和成品验收分别记录；不从静态检查推断其已通过。

下一步 F03.05 在同一测试夹具加入 C/D（修网线索、长 scope、采药与任务持有物），F03.06 加入交药，F03.07 完整接入正式内容。
