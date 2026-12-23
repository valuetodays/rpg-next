# F04.06 ·《迟到的家书》离开、转向、停顿与银子对白

2026-12-23 · 基线 main `0c851e56227de09431de140762bf37dc5eb65311`。F04.05 [PR #68](https://github.com/valuetodays/rpg-next/pull/68) / [CI #353](https://github.com/valuetodays/rpg-next/actions/runs/51235338349)、[main #354](https://github.com/valuetodays/rpg-next/actions/runs/51236085350) SUCCESS，合并 main 0c851e56。 依据[正式剧本 E](f04-02-family-letter-script.md)，仍仅测试外置章节内容。F04.07 完整链才正式接入。

## 内容契约

- 原 q03_deliver 的前 14 个动作及五句对白保持不变；在退场和唯一终止提交之前插入 17 个动作，共 35 个串行动作。老人从 (11,12) 依次 MOVE DOWN、LEFT、DOWN 到 (10,10)，仍是原常驻 NPC，不删除、不传送，不宣称已经回家。两主角 (11,13)/(12,13) 保持站位。
- 六句尾声完全采用正式剧本。柳清禾 LEFT 提问，沈舟仍 DOWN，停 0.5 秒答复；柳转回 DOWN，停 0.3 秒谈银子。沈舟「还债是得攒够银子。」时仍 DOWN，随后 RIGHT 面向柳清禾，停 0.3 秒才说「可回家，哪用得着那么多银子？」；柳 LEFT 回望，停 0.5 秒答「也是。」。没有额外说明或 Q02 的显式引用。
- 退场及精确释放短长领队 scope 后，唯一终止 COMMIT_FLAGS 一次提交交付与完成并释放家书。仍无玩家选项、物质奖励、银两余额变化、战斗或强制后续剧情。
- 终止前失败不吞 ONCE、不释放家书；普通 NPC 已完成的移动不回滚，稳定当前版存档保留其实际格，重进地图恢复原锚。下一次交涉先移动 player 再让 elder 回锚，重试场景。原日常对白仍可交互，阶段回访 F04.07 增补。

## 自动化门禁

扩展真实 FamilyLetterQuestContentTest 的四来向交付测试：完整 11 句对白顺序、三格实际路径、逐句朝向、末尾四次停顿的实际逻辑帧边界、整个演出不可存档、原子提交、旧 scope、银两/普通背包、同图存读档与重新进图。原取消和拒绝提交测试更新为完整尾声后中断，并在存读档后的非原锚点重新交互，验证回锚；取消测试再次确认成功，错误守卫再次失败。新增独立测试将临时演员放在老人第二步目标格，实测 MOVE 受阻、第一步位置保留、道具与作用域无变化。前置资格和正式包隔离测试继续保留。

静态检查属性键唯一、动作连续、对白及朝向；[PR #69](https://github.com/valuetodays/rpg-next/pull/69)、[CI #355](https://github.com/valuetodays/rpg-next/actions/runs/51237949700)、[main CI #356](https://github.com/valuetodays/rpg-next/actions/runs/51238479570) SUCCESS，已合并 main b002b322。暂不制作美术、改正式地图、生产 Java、存档格式或开发第二章；不把逻辑帧断言当成真实桌面演出验收。
