# F10.04B · 老人实际归家后私下对白

2026-12-25；关联 [#128](https://github.com/valuetodays/rpg-next/issues/128)。本阶段仅 Q03。

F10.04A2c [PR #155](https://github.com/valuetodays/rpg-next/pull/155) / [PR CI #513](https://github.com/valuetodays/rpg-next/actions/runs/51622529497) / [main CI #514](https://github.com/valuetodays/rpg-next/actions/runs/51623079647) FULL SUCCESS，main `0349740e9813400cee5ec5ef3cccebd3b9f34cdd`；本轮重新下载实际 XML 两次各 500/500（246 core、254 gdx），0 failure/error/skip，audit errors=[]、desktop BLOCKED_ENVIRONMENT。B 正式 v13 候选：Q03 原三步走到 M01(10,10) 后先安全跨图进入 M08(1,3)，再播放原私下对白及清理，保留身份 char_g、台词、朝向、任务守卫、银两、存档结构；保留全部旧测试，新增一项非法尾段与当前版本存档重试（预计 501），待 FULL PR/main。F10.09B、F10.10、#122、正式美术、第二章、RC2 暂缓，不关闭反馈。

## 基线证据

- PR #513 [实际 XML](https://github.com/valuetodays/rpg-next/actions/runs/51622529497/artifacts/17782259203)、[audit](https://github.com/valuetodays/rpg-next/actions/runs/51622529497/artifacts/17784005192)；head 16e48b9653c19a717f1ed57c7701cb5602133716、checkout 945cbc9f4f191cfedfdfea8faab5fd521cba97d8。
- main #514 [实际 XML](https://github.com/valuetodays/rpg-next/actions/runs/51623079647/artifacts/17782633127)、[audit](https://github.com/valuetodays/rpg-next/actions/runs/51623079647/artifacts/17782822621)；checkout 与 main 一致。两次 FULL 五阶段成功；desktop BLOCKED_ENVIRONMENT，delivery 按策略跳过。
- Protect main Ruleset 30390551 active，要求 PR、build 通过；不绕过、不修改 CI 策略。

## 正式配置

- M01 q03_deliver 仍为 35 动作、ONCE/ALL、原人物/触发/条件/优先级不变。1–17 原样：送信、老人原台词及停顿，包括「家里又不是没他的床」，然后由 (10,7) 连续向北逐格走到 (10,10)。
- 原35跨图变为18，保留原 guard、updates、char_g、M01/10,10/M08/1,3/RIGHT，增加 dialogueTail=true、sceneTail=true。实际物理归家提交是 NPC 从 M01 移除且唯一永久身份进入 M08 独立 passage，玩家仍在 M01，不要求老人走出屏幕。室内 HOME routine、原锚点 (4,3)、玩家门及两床不改。
- 原18–34 顺移到19–35，原文、说话人、朝向、节奏、临时伙伴 DESPAWN 与两 scope RESTORE 逐项无改；银两主题依然由原对白表达。没有额外旁白、奖励或消耗。
- 安全边界沿用 [A2b](f10-04a2b-guarded-scene-tail.md)：跨图前预检后续 actor/cleanup/领队及投影 flags；守卫、走位、占位或尾段预检失败不得改交付 flags 或释放家书，不消费 ONCE；失败清理临时伴侣、恢复原领队 scope，允许从当前版本存档重试。已完成步行不回滚。跨图成功时 q03_delivered/q03_completed 同时提交、家书释放；之后才私下对白，同一事件 ALL 锁和不可保存边界持续至完整尾段结束；ONCE 最终记录。提交后不提供普通对话取消入口。
- 正式 revision v13；无生产 Java、地图、资产、存档结构或其他任务修改。相较基线 101 项 Q03 动作键/值在映射下逐一相同，只新增两个开关；动作以外属性逐字不变。

## 自动化验收

- 保留 F04 正式 Q03 四方向实际输入回归，逐帧核查三步离场、MOVE 与 NPC_CROSS_COMMIT 成功 trace、先归家后原 11 句对白、4 处原停顿、人物朝向、ALL 锁、旗标/信件/ONCE/存档边界及回访/外层 scope/银两/背包。最后一格可能在同一 scheduler update 中提交并跨图，不能要求单独展示一帧；成功 trace 与准确 passage 预检证明已到该格。
- 原取消注入移至跨图前，与 A2c 一致；原 guard、堵塞步行、四方向、真实门、当前存档重试覆盖保留。原 F08 隔离 overlay 不改，测试逐项映射新动作位次及两个 opt-in 开关，保留历史几何验证和所有候选合同。
- 新增实际外置包尾段非法 FACE（即将离场老人）/清理缺失（领队冲突）预检拒绝，保持家书、旗标、老人、临时演员清理及外层 scope；磁盘往返后用正确包重试验证唯一归家、外层领队恢复、经济不变。
- 更新正式 revision 精确断言。原500用例全部保留，预计501（246 core、255 gdx），以 FULL CI 实际 XML 和 audit 为准；任何失败先修复，不降门禁。真实桌面及玩家感受集中验证，#128 仍开放。

## 后续

仅在本阶段 FULL PR/main 成功后，按计划 F10.04C 处理 #119/#134。F10.09B、F10.10、#122、正式美术、第二章、RC2 继续暂缓。
