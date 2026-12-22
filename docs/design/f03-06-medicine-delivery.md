# F03.06 ·《一包药》交药、银子对白及领队恢复

基线：F03.05 PR #60 / [CI #333](https://github.com/valuetodays/rpg-next/actions/runs/51093708141) SUCCESS，合并 main 4182d4d；main #334 待核验。按 [剧本 E](f03-03-medicine-script.md) 实施，不改变正式地图、生产 Java、数值、存档格式或美术；F03.07 才启用全链。

## 内容契约
- M03 既有测试柜台 q02_counter，只有调查已开启、char_a/char_b 实际在队、药已采、妇人在室内且尚未交付，才可进入 q02_deliver。重复回访不再消费道具。
- 短 scope chapter01.q02.deliver 覆盖为 char_a，在 (11,8)/(10,8) 演出。妇人面对柜台，停顿表示 NPC 付款及接药；沈舟发言前转向柳清禾，柳仍朝柜台，停 0.3 秒再转向沈舟。原剧本对白不变。NPC 之间的原价交易不扣玩家银两，不给玩家药包。
- 临时演员退场后依次精确释放 deliver 和 guide，保留任何此前仍有效的其他 scope。末尾 COMMIT_FLAGS 同时发布 q02_delivered=true 与 q02_customer_waiting_inside=false；白沿草 released=q02_delivered，任务物品与妇人室内外位置随事实统一变化。
- 测试日志暂止于 deliver，仍不属于正式完成；F03.07 扩展道谢、回访、奖励，再接入正式内容。

## 自动化范围
扩展 MedicineQuestContentTest：经 A–D 实际输入，验证过早回柜台不触发 E、带队跨图/存档及另一个 scope 保留、完整七句对白与视线、提交前物品/妇人存在、提交后原子变更、重复交付不发生、原主线调查/商店仍可用；离队阻断并重新加入继续。另在独立测试副本注入取消提示或错误的只读提交守卫，验证恢复原 guide 和其他 scope、保留道具和位置、不消费 ONCE、可存读档；原场景不增加选择框。CI 待核验，实际演出效果由用户最终集中试玩。

下一步 F03.07 回访、奖励和完整正式内容集成。
