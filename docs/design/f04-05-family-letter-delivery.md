# F04.05 ·《迟到的家书》交信与老人反应

2026-12-23 · 基线 main `cbacd57ddbc7eeca1f18a77555ff9e2db3ee0a33`。F04.04 [PR #67](https://github.com/valuetodays/rpg-next/pull/67) / [CI #351](https://github.com/valuetodays/rpg-next/actions/runs/51233361734)、[main #352](https://github.com/valuetodays/rpg-next/actions/runs/51234080424) SUCCESS，合并 main cbacd57d。 依据[正式剧本 E](f04-02-family-letter-script.md)，继续仅测试外置章节内容。F04.06 在同一事件终止提交前追加老人离开、沈柳对白和银子呼应，F04.07 完整链才正式接入。

## 内容契约

- M01 q03_deliver 复用 elder，调查开启、char_a/char_b 实际在队、已接取、已问询、已取得信但尚未交付和完成才可分派。ONCE/80/ALL。
- 18 个串行动作：短 scope chapter01.q03.deliver 覆盖 char_a，player 到 (11,13)，elder 回 (11,12)（为 F04.06 移动后重试预留；原位 MOVE_TO 合法空路线），临时 char_b 在 (12,13)，沈柳 DOWN、老人 UP。严格使用正式五句对白，停顿 0.4/1.0/0.5 秒表示交信、阅读和回忆；不展示或朗读信文，不声称青年已经平安归家。老人本阶段留在原锚点。
- 退场后依序精确解除本场短 scope 和 chapter01.q03.delivery 长 scope；保留有效的其他作用域，即使本长 scope 已被解除也可无副作用继续。终止 COMMIT_FLAGS 同时提交 q03_delivered 和 q03_completed，家书 released=q03_delivered，任务日志第三步骤 deliver 以 q03_completed 完成；该完成只属于隔离夹具，正式包未接入。
- 无普通背包、银两变化，不新增奖励、战斗、玩家选项；取消/提交失败不发布事实、不消耗 ONCE，保留家书、原 scope 与可重试的稳定状态。原日常保留，F04.07 才加阶段回访。

## 自动化门禁

在 FamilyLetterQuestContentTest 增加三个测试（原八个继续执行）：真实主线、接取和交涉路径；四个合法相邻来向、递信前目标、五句台词顺序/同屏站位/朝向、原子交付和独立任务物品、先前及后置领队 scope、切图与当前版本存读档、原 NPC 首次/默认对白和资源不变；char_b 实际离队阻止交付、归队后无长 scope 也可完成；独立夹具取消或拒绝末尾提交并检查状态、领队、可保存及回滚。真实事件不含 CONFIRM。

静态检查属性键和动作序号；运行结果待 CI 核验，真实演出留集中实机验收。F04.06 才覆盖老人离开、偏移重试及最后的视线和停顿。生产 Java、正式地图、资源、存档格式、美术、第二章均不改。

F04.05 [PR #68](https://github.com/valuetodays/rpg-next/pull/68) / [CI #353](https://github.com/valuetodays/rpg-next/actions/runs/51235338349)、[main #354](https://github.com/valuetodays/rpg-next/actions/runs/51236085350) SUCCESS，合并 main 0c851e56。
