# F10.03A2b · 老人小屋触碰门与独立 NPC 通道（隔离候选）

2026-12-24。F10.09A1 PR #146 / PR CI #492 / [main CI #493](https://github.com/valuetodays/rpg-next/actions/runs/51592172382) FULL SUCCESS，main `67522b6219f2bd337f84009c5223451f1020e20c`，实际 XML 各 483/483（238 core、245 gdx），零 failure/error/skip，audit errors=[]，桌面 BLOCKED_ENVIRONMENT。箭头实机仍待集中验证。用户明确暂缓 F10.09B 对白行内图标，保留独立后续待办，不实施；恢复 F10.03A2b。 依据 [门审计](f10-03a1-door-transfer-audit.md)、[A2a](f10-03a2a-directed-door-transfer.md)、[老人小屋正式接入](f08-02b2b-elder-home-production.md)。

## 候选几何

| 路径 | 触发格 | 对侧玩家落点 | 朝向 |
|---|---|---|---|
| M01 → M08 | (10,9) | (2,2) | RIGHT |
| M08 → M01 | (1,2) | (9,9) | LEFT |

M08 (0,2) 墙不变；六芒星转到可走的 (1,2)，不再依赖 E。双向落点均为反向标记的内侧相邻格。原 (1,2) 老人 passage 移至 (1,3)（旧玩家落点），与玩家标记和落点均分离，M01 passage (10,8)/(10,10) 不变。家中锚点 (4,3)、等待 (10,7)、同伴锚点、墙体家具碰撞、8×7 与 3×3 尺寸全部保留。普通传送用 A2a 的 arrivalFacing；老人真实行走后以原 NPC_CROSS_COMMIT 原子提交，不改两端守卫、一次性规则、剧情文字或旗标。此次只在 JUnit 导出包内覆盖 M08 TMJ 与事件配置，不触碰正式资源、manifest、Java 运行时、CI。

## 验证

四个新 JUnit：实际外置包几何/标记/独立 passage 与原碰撞/锚点一致；触碰双向、E 不触发、方向与反向长按屏蔽、两轮磁盘读档；真实 Q03 接任务、等待、领信、回家与读档；拒绝两端守卫后保留原图 NPC、家书和事件状态并用正确配置重新执行。保留先前 483 用例，预期 487。待 FULL PR/main 的实际报告，不等同于视觉验收。B 正式迁移前不得改变已有 A1/F08 回归的旧契约断言；正式迁移时才同步对应断言与内容 revision。未制作美术、未开启第二章、未发布 RC2，不关闭 #118 或其他反馈。

F10.09B 对白行内图标用户明确暂缓，独立保留，不影响 F10.03 后续。

## 首轮 CI #494

[PR CI #494](https://github.com/valuetodays/rpg-next/actions/runs/51593338360) FULL FAILED，实际 XML artifact 17770128534：487 项，483 通过、4 失败（全部新用例在导出 TMJ 的精确多行文本定位处失败），0 error/skip；旧 483 项均通过。仓库 LF 内容与定位片段吻合，Windows 导出文件 CRLF 为直接原因候选。修复仅在临时 fixture 读取时统一 CRLF→LF，保留唯一匹配、几何、事件、守卫、存档等所有断言；未修改正式内容、门禁或跳过测试。重新走 FULL；以新 CI 判定修复结果。


## 第二轮 CI #495

[PR CI #495](https://github.com/valuetodays/rpg-next/actions/runs/51594575124) FULL FAILED，实际 XML artifact 17771866559：487 项，486 通过、1 失败（0 error/skip）。换行修复确认有效；几何、双向输入与磁盘恢复、两端守卫拒绝与重试均通过。完整 Q03 已完成送信与老人返家，但返家对白断言命中尚未执行的高优先级 ONCE `elder_chat`（原剧情优先级）。候选测试补入原 F08 生命周期也执行的初访 `elder_chat` 及默认对白两次、正常离屋，再完成调查和 Q03；保留返家后 `npc_q03_elder_delivered` 的原断言，不改正式优先级或事件规则。重新 FULL。


## 正式验证结论

F10.03A2b PR #147 / [PR CI #496](https://github.com/valuetodays/rpg-next/actions/runs/51594955237) / [main CI #497](https://github.com/valuetodays/rpg-next/actions/runs/51597593274) FULL SUCCESS，main `81337bdd3d22eae86c600a6668d331b413425718`，实际 XML 两次 487/487（238 core、249 gdx；4 个新场景均通过），零 failure/error/skip，audit errors=[]，桌面 BLOCKED_ENVIRONMENT，未宣称视觉验收。 PR XML 17772112801 / audit 17772465595，main XML 17771229830 / audit 17773391213，准确 head/base/preview 已核验，门禁成功，合并树一致；前两轮失败及修复保留。下一步 B1/B2 正式分步迁移，不改变玩家验收范围。
