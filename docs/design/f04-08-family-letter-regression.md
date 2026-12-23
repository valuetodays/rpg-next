# F04.08 ·《迟到的家书》正式内容整章回归

基线 main `6fe404cc9495e17e22a7af3e498b904cf1310f5c`，F04.07 [PR #70](https://github.com/valuetodays/rpg-next/pull/70) / [CI #358](https://github.com/valuetodays/rpg-next/actions/runs/51249037738)、[main #359](https://github.com/valuetodays/rpg-next/actions/runs/51249933743) SUCCESS，正式包 revision chapter-01-classified-v3。

## 路线矩阵

全部使用正式包、真实地图输入、现有战斗驱动、真实磁盘当前版存读档，不注入任务完成 flag。不新增生产内容。继续执行 FamilyLetterQuestContentTest 专项测试（真实成员资格、四来向、朝向、停顿、重试、取消、回访和知情边界）。

| 路线 | 验证重点 |
| --- | --- |
| 无三条支线 | 既有完整主线结章，Q03 NOT_STARTED 增量断言 |
| Q03 独立 | Q01/Q02 未接，Q03 完成并告知，不增银、经验、普通背包或改主线目标 |
| Q03→Q02→Q01 / Q01→Q02→Q03 | 顺序交换，三条全完成，只有 Q01 既有五两奖励 |
| Q03 持信→Q02 采药 / Q02 采药→Q03 持信，叠加 Q01 | 两套长 scope 以真实相反次序创建，三份故事物品共同持有，完成实际纸鸢与主线仓房战斗，药包、白沿草、家书与主线铜牌、信物共存；先解除较早非顶层 scope 再解除另一个，精确恢复 |
| Q03 已接并两条可选线索 / 问询 / 持信 / 已交未告知 | 继续完整主线、取消一次章末确认、再确认，真实持有物与事实不假完成；确认结章清理 scope，存读档后保持状态 |

三条完整路线与两条交错路线均验证回访、原首次日常对话优先级、实际队伍身份、主线目标、银两、包袱、经验、故事物品唯一性与精确集合；章末不强制告知商人。已接阶段预先完成两条可选线索以保持主线驱动的既有老板日常断言；直接 C 的无可选线索路线由独立完整及专项测试覆盖。原主线断言只扩充可合法并存的家书 ID，不放宽精确物品集合比较。

仅测试及正式文档；[PR #71](https://github.com/valuetodays/rpg-next/pull/71) / [CI #360](https://github.com/valuetodays/rpg-next/actions/runs/51250827053)、[main #361](https://github.com/valuetodays/rpg-next/actions/runs/51252682235) SUCCESS，合并 main 3eb44767。PR JUnit 360 项通过（core 186、gdx 174），无失败或跳过；不宣称桌面实机效果。第二章、正式美术、生产 Java、存档格式均不变。F05 继续跨三支线的综合覆盖和集中实机验收准备。
