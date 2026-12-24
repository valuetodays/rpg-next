# F10.04A2c · Q02 妇人正式跨图与私下对白

2026-12-25；关联 #127；仅正式迁移已验证 A2a/A2b，不实施 #128。

F10.04A2b [PR #154](https://github.com/valuetodays/rpg-next/pull/154) / [PR CI #510](https://github.com/valuetodays/rpg-next/actions/runs/51618879479) / [main CI #511](https://github.com/valuetodays/rpg-next/actions/runs/51619600019) FULL SUCCESS，main `ae6ccafd3daa2453361b0eecb9be551a125e7ade`，实际 XML 各 500/500（246 core、254 gdx），0 failure/error/skip，audit errors=[]、desktop BLOCKED_ENVIRONMENT。A2c 正式内容 v12：妇人 char_h 绑定 M01 HOME/M03 VISIT、两端独立 passage，先实际离场再私下对白，领队作用域、既有任务守卫、原文及经济不变。保留 500 项测试（A2a 终末跨图变体单独测试，A2b 正式副本直接回归），更新原正式交付时点与门审计契约，待 FULL PR/main。F10.04B 再处理老人；F10.10、F10.09B、#122、正式美术、第二章、RC2 暂缓，不关闭反馈。

## 前置证据

PR #510 XML 17781872762、audit 17782396191；main #511 XML 17781702883、audit 17782675266。两次 FULL 五阶段 SUCCESS，精确基线与 tree 验证；真实桌面 BLOCKED_ENVIRONMENT。

## 正式迁移

- 保留地图与图块、原站位、说话人文字、事件 ID、完整旗标守卫/更新、角色及经济。M01 HOME (22,20)，M03 VISIT (10,7)；分别由独立 passage (19,20)/(9,1) 双向通过；玩家门 (18,20)/(8,1) 不变。到达目的地后既有 routine 步行至原等待锚点，非远端瞬移回锚点。永久世界身份 char_h 不进入战斗/成长名册。
- q02_start 原末尾 COMMIT_FLAGS 被 MOVE_TO + NPC_CROSS_COMMIT 代替，先清理伙伴和领队、再实际进药铺，守卫与旗标内容原样保留。
- q02_deliver 1–14 原样，第 15 MOVE_TO、16 NPC_CROSS_COMMIT（dialogueTail=true、sceneTail=true），然后才是原 FACE/SAY/WAIT/FACE/SAY/DESPAWN/RESTORE/RESTORE 顺序（17–24）。妇人跨图提交时白沿草释放，ONCE 及可保存性仍待全部尾段完成。私下对白必须在离场之后出现，预检/守卫/占用失败不得交付；取消仅在提交前允许。
- 正式 content revision v12，新增永久世界 NPC 台账键，不提供旧开发 v11 存档迁移（既有用户决定），当前版本磁盘往返及错误拒绝仍检验。无生产 Java、地图、美术或其他剧情变动。
- 保留原 500 用例。A2a 末尾跨图变体从正式副本显式逆序构造，保持双通道、守卫拒绝及重试、经济和独立身份；A2b 正式副本不再重写有效脚本，直接检测私下对白、领队清理、故障重试。原 MedicineQuestContentTest 原台词/朝向/资源/领队/失败回归保留；交付观察改为逐帧校验离场前后旗标与持草，取消注入点移到提交前（提交后静态语法禁止选择），门测试 8 个 passage 与原 12 玩家方向全量检查。实际玩家输入测试在普通门落点断言后用时间推进等待妇人走至原锚点，不修改游戏状态。
- 正式 F10.04A2c FULL CI 与后续玩家验收各自记录；不关闭 #127 或宣称实际桌面 PASS。

## 首轮 CI #512

[PR CI #512](https://github.com/valuetodays/rpg-next/actions/runs/51622032423) 实际 XML 17783252249：500 项，499 通过、1 failure、0 error/skip。唯一失败为 ChapterOneStoryContentTest 的精确 NPC routine 白名单仍使用 v11；将 M01 q02_customer 和 M03 q02_customer_inside 的 MOVE/FACE/WAIT 完整期望加入原 map，保留原白名单和非法输入断言，未修改生产内容。再次 FULL。
