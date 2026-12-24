# F10.04A2b · 预检式安全场景续演

2026-12-24；关联 #127、#128。仅隔离候选，非正式剧情迁移。

F10.04A2a PR #151 / [PR CI #506](https://github.com/valuetodays/rpg-next/actions/runs/51612883785) / [main CI #507](https://github.com/valuetodays/rpg-next/actions/runs/51613377602) FULL SUCCESS，495/495（243 core、252 gdx），0 failure/error/skip，audit errors=[]、desktop BLOCKED_ENVIRONMENT。F10.10 仅文档 PR #153 / main #509 DOCS SUCCESS，基线 main `5b294b356930677ecd1ef92ee0c6614fb26676ee`。A2b 显式 sceneTail=true 候选：跨图前预检后续 FACE、普通 SAY/WAIT、末尾临时 DESPAWN 与 RESTORE scope，限制不变更队伍；隔离 Q02 实际离场后私下对白，保留原台词/朝向/剧情和外层领队。新增 5 项（预计 500），旧测试不变，待 FULL PR/main。A2c 才迁移正式 v11。F10.10、F10.09B、#122、正式美术、第二章、RC2 不实施；不关闭反馈。

## 设计

A1 普通 SAY/WAIT 尾段不支持 Q02/Q03 原 FACE、伙伴 DESPAWN 与领队 RESTORE。不能直接放宽验证，否则 guarded crossing 已提交后才发现演员不存在或恢复领队重复，任务交付已成功却丢失私下对白/ONCE。

- 保留 `NPC_CROSS_COMMIT dialogueTail=true` 原限制；进一步显式 `sceneTail=true`（默认 false，必须同时 dialogueTail=true）。仍限 ONCE、PLAYER、ALL、源图离场、禁 SET_FLAG 混用，仍需 SAY；尾段有限闭集：FACE / 普通 SAY（无 gaze）/ WAIT，之后可有 DESPAWN_ACTOR，最后可有 RESTORE_MAP_LEADER。清理开始后不可再播放对白/等待/朝向；恢复开始后不可再销毁演员。不得增加 choice、移动、资源、战斗或旗标事务。
- 在跨图前，RuntimeCoordinator 只读投影更新后的 flags，预检 FACE 的演员在场、锁定、idle 且非即将离场 NPC；DESPAWN 必须是仍存在的本事件临时演员、投影后不属于常驻 NPC，拒绝重复移除；收集剩余演员和恢复 scopes。
- GameSession 对投影 flags 预检当前队伍不变，按既有 MapLeaderState 逐个模拟 scope release，检查每一步有效身份和剩余演员不重复；无会话的 standalone runtime 拒绝领队恢复。未写状态或消耗 ONCE。随后走原有 tryCross 源格、远端占位、守卫及 prospective state 检查，失败不发布 flags / NPC 台账；事件失败按原语义回滚本事件领队编辑、清理临时演员，已完成走位不回滚。
- 成功提交后保留同一事件 ALL 锁及原有确认边缘处理，实际运行已预检的 FACE/SAY/WAIT、DESPAWN、RESTORE，不引入异步计划或另开事件；活动场景不可存档，不允许普通游戏选择取消尾段。锁内无独立 NPC routine 或其他资源/队伍变更；逐个 scope release 的既有语义不变，完成后 ONCE 记录、可保存。游戏会话强制丢弃仍遵循现有行为。
- A2a 旧隔离 fixture 三项不变。A2b 新候选仅重排 A2a Q02 delivery：原动作 1–14 不改，旧 23 MOVE_TO、24 NPC_CROSS_COMMIT 移到 15–16，加两个显式选项；旧 15–22 FACE、SAY、WAIT、FACE、SAY、DESPAWN、两 RESTORE 顺移至 17–24。保留每句原文、演员位置和原 guard/updates；妇人说完即走并实际跨图，随后沈柳私下对白。本场交付旗标和白沿草释放发生在妇人跨图成功时，ONCE 在尾段及清理成功后记录。用额外外层 char_b 领队 scope 验证两任务 scope 解除不丢外层选择，成功后仍可读档/致谢。
- 新增 5 项：core FACE 后置；源 actor 或无会话 scope 预检拒绝；静态非法尾段拒绝；实际 Q02 先离场后私下对白、朝向、临时演员、外层 scope、经济存档；guard/朝向/清理错误时白沿草与 NPC 未跨图、领队不变、读档重试。保留 495 项，预计 500（246 core、254 gdx），以 XML 为准。无正式资源或存档格式修改；真实桌面未验证。

A2c 需迁移正式内容、更新原有 Q02 测试的交付时点契约并完整回归，不降低旧断言；F10.04B 再复用处理老人。不可将 A2b 当作玩家验收。
