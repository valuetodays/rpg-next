# F04.03 ·《迟到的家书》问询与线索（测试外置内容）

2026-12-23 · [F04.02 正式剧本](f04-02-family-letter-script.md) 已通过 PR #65 / [CI #345](https://github.com/valuetodays/rpg-next/actions/runs/51216686570)，合并 main `7688b128f0aed6eeec0445cfd72e22743de97381`。[main CI #346](https://github.com/valuetodays/rpg-next/actions/runs/51225120251) SUCCESS。仅实现 A、B1、B2、C；D 交涉、E 交付与银子演出、F 回访尚未实现。

## 实现

`engine-gdx/src/test/resources/q03/chapter-additions.properties` 增量添加到 exportBundled 的临时真实包。无额外地图或美术增量：所有 NPC、位置及 char_b 场景演员已存在（M02 原柳也用于主线临时同框）；不重新绑定身份或改变主线。

| 事件 | 前置（共同要求 investigation_open，实在队 char_a/char_b） | 结束事实 |
| --- | --- | --- |
| M01 q03_start | !started | started |
| M01 q03_porter_clue | started && !inquired && !porter_clue | porter_clue |
| M02 q03_innkeeper_clue | started && !inquired && !innkeeper_clue | innkeeper_clue |
| M01 q03_inquire | started && !inquired | inquired |

均 ONCE、priority=80、ALL；SET_MAP_LEADER 短 scope char_a，MOVE_TO 预定 player 格，SPAWN 绑定 char_b 的既有局部演员，FACE/WAIT/SAY，DESPAWN、RESTORE，最终 COMMIT_FLAGS。四个事件 22/13/10/16 动作，唯一属性键、连续动作编号与终止提交已做静态检查。老人先朝北，沈柳到位后转向沈，问完再望道路；搬运者指向身边商人（南），将原一句线索分成两句配合转向，不改变内容；老板仅陈述自己听到的行踪；商人亲口说明失利、撤回家书委托、信仍在手，**尚未交出家书**。

两条旁证独立、不要求任一线索才找商人；答复后关闭剩余问路分支。原日常默认与一次性招呼仍保留，客栈主线优先级 100 不改。测试临时日志仅含 inquire 步骤，完成状态只是当前隔离夹具边界，不代表正式 Q03 完成；F04.04 起扩展任务日志和持有物。正式包无 Q03 任务、事件或持有物。

## 自动化门禁

`FamilyLetterQuestContentTest`（5 个 JUnit 测试，含多个独立情形）使用真实 StoryContentBundle 外置加载、主线实际输入和 npc/地图交互；不注入运行时 Flag 作为剧情推进。测试控制事件只加在临时测试包，用于真实队伍离开、重入及先存的领队 scope。

- 两条线索交换顺序，接取之前正常对话，已交谈才取得事实，图片占位演员及位置、转向、既有 char_b scope 恢复、当前版文件存读档，任务目标及银两、普通背包、已有剧情持有物不变。
- 无线索、只问搬运者、只问客栈老板，直接问商人；剩余线索不再触发，原 NPC 对话、主线提醒仍可访问。
- char_b 真实离队阻止 A/B1/B2/C，不消耗 ONCE，当前版存档恢复后重新入队继续。
- 测试专用错误终止守卫拒绝提交，接取与 ONCE 不被消耗，短 scope 和临时演员清理，先前领队保留。
- 正式包不出现半完成支线。运行结果以 PR CI 为准，尚未宣称运行时测试或 Windows 实机通过。

不改生产 Java、正式地图、资产、正式事件、存档结构，不开发第二章。下一步 F04.04：商人作选择、沈舟主导交涉，取得家书并启用跨事件 delivery scope，继续仅测试外置内容。
