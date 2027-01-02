# F44 · 第一章装备购买力与交易取舍

2027-01-02。起点 [efb221d8](https://github.com/valuetodays/rpg-next/commit/efb221d8c3de602747ac267e5d3860a3a3ebf843)，[Main #1084 DOCS](https://github.com/valuetodays/rpg-next/actions/runs/53289463507) 与 [Main #1082 FULL](https://github.com/valuetodays/rpg-next/actions/runs/53288668200) 成功。承接 [F42 原始观察](f37-f43-playtest-engineering.md)。仅做内置 v22 的测试实验，不调整正式银两、物价、奖励、剧情、修理费或战斗规则。

## 先纠正口径

F42 的 full 是相邻观测点间的净变化。装备铺卖剑和买鞋在同一段里，不能用通关结余推断沿途没钱买装备，也不能用脚本推断真实玩家进店比例。[完整路线](../../engine-gdx/src/test/java/com/valuetodays/rpgnext/gdx/ChapterOnePlaythroughTest.java)中另有交易与资源反馈的逐步断言。物品名称以 [items.json](../../engine-gdx/src/main/resources/content/items.json) 为准，herb 是金疮药，tonic 是回气丹。只计算第一章实际触发的事件，不叠加开发示例地图的宝箱或其他遭遇奖励。

## 实验计划与验收

1. F44.01 在调查开放、纸鸢交付及药包回报后、支付修理费后三个可回店的节点分别取样。另沿完整路线核实保留的装备与余额，逐笔对账。
2. F44.02 实走两家柜台，枚举起始物资的出售组合。逐件独立购买，比较不出售、保留剑及至少一份金疮药、不限变卖。核对交易失败无损、实际穿戴、同版本磁盘恢复及任务状态。保留物资是对照假设，未增加游戏限制。
3. F44.03 仅在隔离快照试算不同增量，逐两扫描，比较基础价格、预留 2 两修理费及预留药费的影响。预算假设不等于正式发奖，不写玩家存档。保留原有实验，用 PR 与独立主干 FULL 核对全部标识、稳定输出、范围审计与制品。

## 复现

[EquipmentEconomyTest](../../engine-gdx/src/test/java/com/valuetodays/rpgnext/gdx/EquipmentEconomyTest.java) 复用实际 Playthrough、GameSession、商店与 SaveFile。可在仓库根目录运行 `./gradlew :engine-gdx:test --tests '*EquipmentEconomyTest'`。每项商品重新起步，不把互斥购买相加。按独立出售数量穷举，回购刚卖的剑计作成交，不计作新增装备收益。无变卖对照对每个节点和商品测试 0～27 两增量，另用三个变卖后增量复核周师傅收费、药铺补货和存读档。未支付修理费时预留 2 两，已付后不再预留。开调查时预留仅表示留出未来支出，未把后续任务收入提前计入。
