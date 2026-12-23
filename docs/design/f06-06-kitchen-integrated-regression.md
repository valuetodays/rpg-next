# F06.06 · 厨房与 NPC 行为综合回归

F06.05B [PR #93](https://github.com/valuetodays/rpg-next/pull/93) 已合并，main `ce600dec87d074d47d4bc2f4c0a57b17402a1812`。精确 PR HEAD `ddb51bc0b3194e9aaaea1324affead34cd0545c7` Windows 11 本地全套 PASS（用户确认临时门禁）：ZIP `rpg-next-ddb51bc0b319-20261223T154728275Z.zip` SHA256 `87635ac3ca4df8c0b04a30e5ecc46ee7530e53c72f44225e99636a575abf43fb`，2026-12-23 23:47:28–23:50:06 +08:00，158.501s；422 JUnit（229 core、193 gdx）全 PASS、0 failure/error/skipped；五阶段 exit 0，native E05、内容更新回退及实际桌面空格/Unicode PASS（8 PNG）。前两轮测试观察器及朝向误断言均修正。Hosted #408 与 main #409 failure、无 job steps，不视为 hosted SUCCESS。

## 回归增量

- 新游戏通过真实格移进出厨房两次，均在厨房中磁盘保存、恢复、回厅；原老板仍在柜台、夜晚主线未提前解锁，之后通过原夜间剧情及次晨调查。检查旗标、ONCE 历史、人物状态、背包、银两、任务目标、领队与世界老板状态不变。
- 增强原家庭/药材双 scope 的两种交叠顺序全章回归：同时持有家书、药材和旧纸鸢时，实际进入 M02/M07、厨房磁盘往返，检查三种任务道具、任务旗标、领队栈及人物/经济状态不变，再按原流程过仓房、交付三支线和章末保存。对这两条路线显式要求访问 M07；其余通关路径仍要求原五地图集合，不放宽条件。
- 正式资源实测伙计由 M02 赴 M07，玩家占据伙计返场格 (18,14)，等待超过完整离屏时钟后仍安全保持 M07、玩家不被挤走；阻塞中磁盘保存、恢复，释放格后实际返场，检查老板 char_e 状态及剧情/背包/银两不变。
- 继续执行现有 16 种支线完成顺序、未完成支线、领队与章末状态、当前格式磁盘存读档、外置更新/拒绝/回退、E05/native、空格及 Unicode 路径和真实桌面。不得仅凭测试断言声称正式艺术/真实玩家体验通过。

正式内容保持 v8、生产 Java 不变；不新增正式美术、第二章或 RC2。新增两个 JUnit 测试，另强化双顺序既有通关回归。待完整 Windows 验证（预计 424 项，以 XML 实际为准）；通过并合并后继续 F08.01 老人独居小屋隔离样板，最后集中实机验收。

## 2026-12-24 首轮本地回归及阻塞交接

- [PR #94](https://github.com/valuetodays/rpg-next/pull/94) 仍开放，未合并；main `ce600dec87d074d47d4bc2f4c0a57b17402a1812`，正式内容 v8。验证的实际/预期 SHA 均为 `c5fef843625a9e9397a8fcd259360e6523eeac5b`。Hosted #410 failure，未作为本地通过证据。
- Windows 11 x64，PowerShell 7.6.6、Temurin 25.0.2；ZIP `rpg-next-c5fef843625a-20261223T160355371Z.zip`，SHA256 `6cc5c7aaeb672c1db069e519d1fa0bb4832bd510b5e9289d4fe6186b3034a422`。2026-12-24 00:03:55–00:05:54 +08:00，总耗时 118.963 秒。01-build-test exit 1（117.807 秒），其余四阶段未执行。
- 424 JUnit：core 229/229、gdx 194/195，合计 423 PASS、1 failure、0 error/skipped。夜间主线前重复厨房访问、双 scope 交叠两顺序持三道具厨房磁盘往返及完整通关均 PASS；既有伙计正常跨图往返 PASS。
- 唯一失败 `InnKitchenPrototypeTest.blockedWaiterReturnSurvivesSaveAndResumesWithoutPushingPlayer`，报错 `Waiter did not reach M07`，测试第 116 行调用 `awaitWaiterMap(game, "M07")`，第 151 行超时。测试初始 resetMap M02 (17,14)，0.01 秒格移；在玩家尝试走到 (18,14) 阻塞返场之前，伙计未完成去厨房这一步。因此没有验证到真正的返场阻塞、磁盘恢复与释放，不得声称这几项失败或通过。既有正常测试初始玩家在 (10,2) 已通过。
- 根因尚未确认。下一对话先检查通用 NpcRoutineRuntime 的寻路/避让、地图几何和保护格、实际 M02 周边位置，以及当前地图占用/日常游标；用可重复测试区分初始玩家位置阻断动线、测试夹具与引擎缺陷，保留真正阻塞返场的验证，不跳过、不降低断言。若需修复，优先通用引擎能力或外置配置，不能写支线专用生产 Java。修复后由用户在 Git Bash 执行全套本地验证并上传 ZIP，需给出预计耗时（历史 2–4 分钟，仅估算），报告路径 %TEMP%\\rpg-next。精确新 HEAD 完整五阶段 PASS 后才能合并；随后核对实际 main CI，诚实记录 hosted 与 local 区别。
- 用户要求本轮只记录问题、暂停新功能开发；F08.01 未开始，待用户明确恢复后再进入。此交接提交仅修改文档；失败证据仍绑定上述 SHA，不代表交接文档提交已执行测试。\n