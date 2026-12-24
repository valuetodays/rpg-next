# F10.04A1 · 受保护离场后的对白

日期：2026-12-24。关联 #127、#128；依据 [F10 正式计划](f10-playtest-feedback-and-implementation-plan.md)。

## 基线

F10.03B2 PR #149 / [PR CI #501](https://github.com/valuetodays/rpg-next/actions/runs/51603217306) / [main CI #502](https://github.com/valuetodays/rpg-next/actions/runs/51604061478) FULL SUCCESS，main `2bbc457a459c4c67911a6b680c84269ce4d5e723`，XML 两次 487/487（238 core、249 gdx），零 failure/error/skip，audit errors=[]，桌面 BLOCKED_ENVIRONMENT。F10.04A1 候选仅增加 opt-in NPC_CROSS_COMMIT dialogueTail=true，同一事件内原子离场后仅允许普通 SAY/WAIT，ONCE、PLAYER、ALL；保留原末尾守卫约束及 487 旧测试，新增 5 项。正式 v11 内容不变。待 FULL PR/main；A2 再解决妇人真实路线、临时领队/伙伴清理与原对白朝向后迁移。F10.09B、#122、正式美术、Chapter 02、RC2 暂缓，不关闭反馈。

PR #149 的 XML artifacts 17776000063 / 17775404238，scope audits 17775209130 / 17775319253；两次 FULL 五阶段成功，真实桌面环境阻塞。候选 main tree b1b0cf8ec03f941c3f8bfc68ee0ad29cf256d86c；Ruleset active、required build、无 bypass。

## 根因与分阶段

- M03 q02_deliver 14 SAY 妇人先去门外，15–19 沈柳对白，23 COMMIT_FLAGS 同时交付和 waiting_inside=false；妇人仅因旗标改变从 M03 显示切换到 M01，未实际跨图。现有 M01 q02_customer、M03 q02_customer_inside 尚非永久世界 NPC 槽。不能用 DESPAWN 替代出门。
- Q03 已有受保护 NPC_CROSS_COMMIT，但目前在 35、沈柳对白之后才归家。不能简单把终结事务移到对白前：旧 EventDefinition 明确禁止非终结 guarded crossing。
- A1 先验证最小通用续演原语；A2 审计妇人永久身份和 M01/M03 双向独立 NPC passage、真实动线及旗标和槽一致性，解决前后朝向、scene-only 伙伴清理、两套领队 scope 的安全生命周期（A1 不允许将这些可能失败的动作直接移入尾段）。正式 Q02 需在隔离真实外置包验证后迁移；B 再处理老人归家，C 文本。既有对白和数值不擅改。

## 外置契约

仍使用 `NPC_CROSS_COMMIT`，可选布尔字段 `dialogueTail=true`（默认 false）。开启仅限 PLAYER/ALL/ONCE、必须实际离开当前地图且携带原 guarded transition。至少一条后续普通 SAY，可以 WAIT；SAY 不得带 gaze，尾段不得含移动、选择、旗标、资源、跨图、领队或其他可能失败/可取消的动作。不引入新脚本语法。原 terminal COMMIT_FLAGS / NPC_CROSS_COMMIT、普通 NPC_CROSS 保持原行为。

序列：MOVE_TO 实际门侧格 → guarded crossing 检查源位、远端占用、守卫及 prospective session state → 同步提交旗标和唯一 NPC 台账 → 原事件锁内对白/等待 → 正常标记 ONCE、释放锁。对白前不可见源 NPC；玩家地图、位置不变；不创建第二事件、不释放/重新取得锁、不保存活动事件。物品交付提交点是实际跨图成功而非尾段结束；仅无副作用、无取消尾段才许可该先后关系。输入确认仍用既有逐动作边缘消费；不会一键连跳。正常探索无法取消普通 SAY，游戏会话重置/退出保留现有丢弃未保存会话规则，不引入中途持久化或强制回滚。失败或被占时不会开始尾段，原子失败、可保存重试契约保留。

## 验证

新增 5 项：真实 RuntimeCoordinator 对白次序/锁/确认/存读档/ONCE；守卫失败不播放、磁盘恢复重试；远端占用失败与释放后重试；拒绝未保护、重复、无对白以及非法尾段；真实 ContentLoader 显式 opt-in 解析及缺失 opt-in 拒绝。保留既有 legacy/terminal 负面用例、全量 487 项。预计 492 项（243 core、249 gdx），必须以实际 XML 为准。保留 CI、Ruleset、正式 v11 数据、旧存档格式，未修改正式剧情或地图，暂不宣称实机通过。
