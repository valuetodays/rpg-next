# F06.06 · 厨房与 NPC 行为综合回归

## 2026-12-24 第三轮验证与合并结论

2026-12-24，[PR #94](https://github.com/valuetodays/rpg-next/pull/94) 按临时门禁合并至 main `bd223951a6fcc4d6bbc774e6230c6504663009fb`。Windows 本地验证 PR HEAD `b16f71c4e6e9fdc8fa51050fd237e707cfa32fd3`，424/424 JUnit 通过，五阶段全部通过。GitHub Actions [PR #413](https://github.com/valuetodays/rpg-next/actions/runs/51464123146) 和 [main #414](https://github.com/valuetodays/rpg-next/actions/runs/51465339361) 均为 failure，build 未返回执行步骤，无法据此确定失败原因。正式内容保持 v8，生产 Java 未改。F06.06 工程回归完成，集中试玩待验收。按用户要求停在此处，F08 未启动，不制作正式美术、不开发第二章、不发布 RC2。

- ZIP `rpg-next-b16f71c4e6e9-20261223T233138204Z.zip`，SHA256 `509a9075071a1c9b7022a87374cd8daef5e228d3fc0f82a23aecee3e2646f107`。归档完整性检查通过。Windows 11 x64、PowerShell 7.6.6、Temurin 25.0.2，07:31:38–07:36:58 +08:00，320.471 秒。脚本通过干净工作区检查，预期和实际 SHA 与合并前 PR HEAD 一致。合并后逐个核对 8 个变更文件，Git blob 均与已验证版本相同。
- JUnit XML 汇总为 engine-core 229/229、engine-gdx 195/195，失败、错误、跳过均为 0。原失败用例 blockedWaiterReturnSurvivesSaveAndResumesWithoutPushingPlayer 通过，覆盖去程让路、返场受阻、磁盘存读档、释放后实际落位及人物、剧情、背包和银两不变。前两轮故障记录保留在下方。

| 阶段 | 耗时（秒） | 退出码 | 验证结果 |
|---|---:|---:|---|
| 01-build-test | 199.055 | 0 | clean、test、build 通过 |
| 02-install-dist | 40.189 | 0 | 桌面分发安装通过 |
| 03-content-update | 12.510 | 0 | 安装、激活并回退至 v8 |
| 04-native-e05 | 50.799 | 0 | 非法内容拒绝、回退、E05_FROZEN_ENGINE_PASS |
| 05-desktop | 13.989 | 0 | 空格路径、Unicode 自检和 Unicode 桌面均通过 |

两个桌面路径各记录 72 帧，Intel Iris Xe，音频资源就绪，8 张 1280×720 PNG。stderr 有 LWJGL JNI 版本及 Unsafe 弃用警告，本轮未导致进程失败。此处仅记录自动化桌面证据，未进行人工视听验收。

## 历史基线与实施过程

F06.05B [PR #93](https://github.com/valuetodays/rpg-next/pull/93) 已合并，main `ce600dec87d074d47d4bc2f4c0a57b17402a1812`。精确 PR HEAD `ddb51bc0b3194e9aaaea1324affead34cd0545c7` Windows 11 本地全套 PASS（用户确认临时门禁）：ZIP `rpg-next-ddb51bc0b319-20261223T154728275Z.zip` SHA256 `87635ac3ca4df8c0b04a30e5ecc46ee7530e53c72f44225e99636a575abf43fb`，2026-12-23 23:47:28–23:50:06 +08:00，158.501s；422 JUnit（229 core、193 gdx）全 PASS、0 failure/error/skipped；五阶段 exit 0，native E05、内容更新回退及实际桌面空格/Unicode PASS（8 PNG）。前两轮测试观察器及朝向误断言均修正。Hosted #408 与 main #409 failure、无 job steps，不视为 hosted SUCCESS。

## 回归增量

- 新游戏通过真实格移进出厨房两次，均在厨房中磁盘保存、恢复、回厅；原老板仍在柜台、夜晚主线未提前解锁，之后通过原夜间剧情及次晨调查。检查旗标、ONCE 历史、人物状态、背包、银两、任务目标、领队与世界老板状态不变。
- 增强原家庭/药材双 scope 的两种交叠顺序全章回归：同时持有家书、药材和旧纸鸢时，实际进入 M02/M07、厨房磁盘往返，检查三种任务道具、任务旗标、领队栈及人物/经济状态不变，再按原流程过仓房、交付三支线和章末保存。对这两条路线显式要求访问 M07；其余通关路径仍要求原五地图集合，不放宽条件。
- 正式资源实测伙计由 M02 赴 M07，玩家占据伙计返场格 (18,14)，等待超过完整离屏时钟后仍安全保持 M07、玩家不被挤走；阻塞中磁盘保存、恢复，释放格后实际返场，检查老板 char_e 状态及剧情/背包/银两不变。
- 继续执行现有 16 种支线完成顺序、未完成支线、领队与章末状态、当前格式磁盘存读档、外置更新/拒绝/回退、E05/native、空格及 Unicode 路径和真实桌面。不得仅凭测试断言声称正式艺术/真实玩家体验通过。

正式内容保持 v8、生产 Java 不变；不新增正式美术、第二章或 RC2。新增两个 JUnit 测试，另强化双顺序既有通关回归。实际验证结论见文首。

## 2026-12-24 首轮本地回归及阻塞交接

- [PR #94](https://github.com/valuetodays/rpg-next/pull/94) 仍开放，未合并；main `ce600dec87d074d47d4bc2f4c0a57b17402a1812`，正式内容 v8。验证的实际/预期 SHA 均为 `c5fef843625a9e9397a8fcd259360e6523eeac5b`。Hosted #410 failure，未作为本地通过证据。
- Windows 11 x64，PowerShell 7.6.6、Temurin 25.0.2；ZIP `rpg-next-c5fef843625a-20261223T160355371Z.zip`，SHA256 `6cc5c7aaeb672c1db069e519d1fa0bb4832bd510b5e9289d4fe6186b3034a422`。2026-12-24 00:03:55–00:05:54 +08:00，总耗时 118.963 秒。01-build-test exit 1（117.807 秒），其余四阶段未执行。
- 424 JUnit：core 229/229、gdx 194/195，合计 423 PASS、1 failure、0 error/skipped。夜间主线前重复厨房访问、双 scope 交叠两顺序持三道具厨房磁盘往返及完整通关均 PASS；既有伙计正常跨图往返 PASS。
- 唯一失败 `InnKitchenPrototypeTest.blockedWaiterReturnSurvivesSaveAndResumesWithoutPushingPlayer`，报错 `Waiter did not reach M07`，测试第 116 行调用 `awaitWaiterMap(game, "M07")`，第 151 行超时。测试初始 resetMap M02 (17,14)，0.01 秒格移；在玩家尝试走到 (18,14) 阻塞返场之前，伙计未完成去厨房这一步。因此没有验证到真正的返场阻塞、磁盘恢复与释放，不得声称这几项失败或通过。既有正常测试初始玩家在 (10,2) 已通过。
- 根因尚未确认。下一对话先检查通用 NpcRoutineRuntime 的寻路/避让、地图几何和保护格、实际 M02 周边位置，以及当前地图占用/日常游标；用可重复测试区分初始玩家位置阻断动线、测试夹具与引擎缺陷，保留真正阻塞返场的验证，不跳过、不降低断言。若需修复，优先通用引擎能力或外置配置，不能写支线专用生产 Java。修复后由用户在 Git Bash 执行全套本地验证并上传 ZIP，需给出预计耗时（历史 2–4 分钟，仅估算），报告路径 %TEMP%\\rpg-next。精确新 HEAD 完整五阶段 PASS 后才能合并；随后核对实际 main CI，诚实记录 hosted 与 local 区别。
- 用户要求本轮只记录问题、暂停新功能开发；F08.01 未开始，待用户明确恢复后再进入。此交接提交仅修改文档；失败证据仍绑定上述 SHA，不代表交接文档提交已执行测试。

## 2026-12-24 去程阻塞定位与修复（待 Windows 复验）

M02 柜台、老板锚点及剧情保护格共同限制了伙计的路线。EventCatalog.routineKeepClear 保留调查事件的 (17,13)、(18,12) 和夜间事件的 (19,13) 等目标。SceneBlocking 还会排除玩家占用格。按正式 TMJ 碰撞和上述保护格做四邻域寻路复核，从 (18,10) 到 (18,14)，玩家站在 (17,14) 时无路，退至 (17,13) 后可经 (16,14) 和 (17,14) 抵达。保护格限制日常 NPC，玩家可以站上去。无路时 NpcRoutineRuntime 保留 CROSS 并每 0.25 秒重试，原测试一直没有让路。

保留原起点，先等待 6 秒，检查伙计仍在 M02 原位、游标处于 CROSS，玩家没有被挤走。玩家下移让路，伙计进入 M07 后玩家上移、右移进入返场格。保留原 7 秒阻塞、磁盘往返、释放和全部状态断言，增加伙计实际返场落格检查。原等待上限不变。仅修正测试和文档，未改生产 Java、地图、剧情或 CI。PR #94 需以新 HEAD 重跑完整五阶段，F08 暂停。

## 2026-12-24 第二轮本地回归与单步输入修正

- PR #94 验证 SHA `3bbc9bf9d312478b296f865c20e75800145bc4a4`，预期与实际一致。Windows 11 x64、PowerShell 7.6.6、Temurin 25.0.2。上传件 `rpg-next-3bbc9bf9d312-20261223T232502451Z(1).zip`，SHA256 `7c2cab34d3da3512c4bea396dad6e70135b35ebad6407c8dc870b2979c1bce55`。07:25:02–07:28:53 +08:00，231.142 秒。01-build-test exit 1，余四阶段未运行。core 229/229，gdx 194/195，合计 423/424，1 failure，0 error/skipped。Hosted #412 failure，build 无步骤。
- 去程受阻、让路、伙计进入 M07 及玩家回到 (17,14) 均已通过。唯一失败为 InnKitchenPrototypeTest 第 135 行，玩家预期 (18,14)，实际 (9,2)。原跨图辅助方法同时发送 pressed 和 held。每格 0.01 秒，单帧 0.05 秒，RuntimeCoordinator 在到格后根据 held 继续移动，玩家越过返场格并由 (19,14) 进入 M07。七秒阻塞、磁盘恢复与释放尚未执行。
- 保留跨图长按与防回弹验证。大厅内四次移动独立使用 pressed 单击，随后释放，核对地图加载编号、M02 和坐标稳定性。保留原时间上限与全部业务断言。JDK 21 独立实验使用该提交的 GridMovement、EntityOccupancy 和简化空地模拟到格续步，复现长按到 (19,14)，单击停在 (18,14)，占用时拒绝添加伙计，左移后允许落位。该实验未运行完整会话、磁盘或桌面流程。待新 HEAD 的 Windows 五阶段复验。
