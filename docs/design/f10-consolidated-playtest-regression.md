# F10 · 第二轮实机反馈集中验收

## F11 · 集中试玩入口更新（2026-12-27）

[工程证据、入口对照及一次集中试玩路线](f11-playtest-and-content-quality.md#一次集中试玩)。在仓库根目录运行 `./gradlew playtest`，01 保留原流程，02–10 快速复现，11 独立小屋。V 事件、B/N 翻页、G 地图，左 Shift 加速。与本页待确认项一起验收。F11 未改变正式剧情、规则、资源版本或历史实机结论。


日期：2026-12-25。状态：本地完整工程及真实桌面冒烟验证 PASS，集中实际试玩待验收，不是产品冻结或发布。此文档不改变引擎、正式 v20、调试包、CI、Ruleset 或测试。

## 1. 固定工程基线

F10.08B [PR #176](https://github.com/valuetodays/rpg-next/pull/176) / [PR CI #560](https://github.com/valuetodays/rpg-next/actions/runs/51763042918) / [main CI #561](https://github.com/valuetodays/rpg-next/actions/runs/51764117138) FULL SUCCESS，main `75ee1144d54fe450d20ec830eca3e3e92bec3a83`，实际 XML 两次均553/553（259 core、294 gdx），0 failure/error/skip，ChapterOnePlaythroughTest 32/32、DebugRoomStationsTest 18/18、DebugRoomIsolationTest 4/4，audit errors=[]、desktop BLOCKED_ENVIRONMENT。[证据](https://github.com/valuetodays/rpg-next/pull/176#issuecomment-8062537749)。F10.08A/B 工程完成，正式 v20 不变。

正式内容 revision v20，独立调试包 revision debug-room-f10-08b。仅以确切工程 main `75ee1144d54fe450d20ec830eca3e3e92bec3a83` 为验收基线；后续纯文档提交不改变该基线。实际 XML 553 项比 F09 的 443 项增加 110 项。原用例全部保留，真实整章 `ChapterOnePlaythroughTest.installedV20CompletesConsolidatedPlaytestRouteAndEnding` 继续验证已安装正式包；调试包 `DebugRoomStationsTest` 18 项、`DebugRoomIsolationTest` 4 项均执行。托管桌面 BLOCKED_ENVIRONMENT，不等于实际桌面 PASS。

## 2. Windows 本地集中工程验证

先在仓库根目录的 Windows Git Bash 中（JDK 25 完整安装含 jpackage、JAVA_HOME、pwsh 7、Python 3.10+）运行下列单行命令；缓存情况下预计约 3–6 分钟，冷缓存更长。独立 detached worktree，不切换或覆盖当前研发工作区。已有同名目录时停下核对 HEAD/清洁状态，不强制删除。

```bash
pwsh_home=$(pwsh -NoProfile -Command '$PSHOME' | tr -d '\r') && export PATH="$(cygpath -u "$pwsh_home"):$PATH" && sha=75ee1144d54fe450d20ec830eca3e3e92bec3a83 && base=5c3bc93ab55f8b6faaf6b6d869040254925942f5 && wt="../rpg-next-verify-${sha:0:12}" && git fetch origin main && git worktree add --detach "$wt" "$sha" && (cd "$wt" && pwsh -NoProfile -File ./tools/verify-local-ci.ps1 -ExpectedCommit "$sha" -ScopeBase "$base")
```

上传最终输出的 `EVIDENCE_ZIP`（%TEMP%\\rpg-next\\）及可选 ZIP_SHA256。逐项核查精确 SHA、ZIP CRC、实际 JUnit XML 553/553（259 core、294 gdx；0 failure/error/skip）、五工程阶段、policy 与 scope plan、桌面实际 PASS/截图、内容与 native 回退。记录任何失败，绝不以托管 SUCCESS 代替本地桌面。先核查 ZIP，再集中试玩。

### 2.1 实际本地证据（2026-12-25）

- 用户提供 ZIP：`rpg-next-75ee1144d54f-20261225T101129684Z.zip`；SHA-256 `3e943bae4d22609db3ba85ccf09b555f4dec228a2bc2ce6c4420d676ce7517b5`；ZIP CRC 全部正常（207 条目），已解析真实 XML、日志并检查 8 张截图。仅记录证据元数据与摘要，不向 GitHub 上传原始 ZIP、截图或本地路径。
- expected_commit 与 actual_commit 均为 `75ee1144d54fe450d20ec830eca3e3e92bec3a83`；scope_base `5c3bc93ab55f8b6faaf6b6d869040254925942f5`；FULL，docs errors=[]。Windows x64，Temurin 25.0.5.1、PowerShell 7.6.6。
- 实际开始 18:11:29.684、结束 18:13:27.071（+08:00），总耗时 117.382s，summary RESULT PASS。
- 实际 JUnit XML 553/553（259 core、294 gdx），0 failure/error/skip；ChapterOnePlaythroughTest 32/32、DebugRoomStationsTest 18/18、DebugRoomIsolationTest 4/4。35 项独立 policy tests OK。

| 阶段 | exit | 秒 |
| --- | ---: | ---: |
| 01-build-test | 0 | 61.989 |
| 02-install-dist | 0 | 0.896 |
| 03-content-update | 0 | 5.847 |
| 04-native-e05 | 0 | 19.688 |
| 05-desktop | 0 | 7.160 |
| 06-policy-tests | 0 | 16.992 |
| 07-scope-plan | 0 | 3.758 |

- CONTENT_UPDATE_ROLLBACK_PASS、NATIVE_CONTENT_UPDATE_ROLLBACK_PASS、E05_FROZEN_ENGINE_PASS；JAR 59 条、native engine 62 条、Java 111 条前后清单字节相同；E05 live/restart/upgrade/rollback、invalid opener rejection PASS；正式 revision chapter-01-classified-v20。
- desktop-spaces、unicode-self-check、desktop-unicode 三项 PASS；8 张 PNG 均可解码，实际查看标题、探索、菜单、恢复画面。1280×720，RTX 3070，OpenAL ASSETS_READY，合成输入、isolated-roundtrip-cleaned。GPU 与图形窗口冒烟 PASS；未证明人工按键体验、音频听感、完整剧情或新增选项 UI 的实机可读性。
- Gradle 弃用、LWJGL Unsupported JNI、Unsafe 弃用警告仍存在；本次均未引起失败，不代表未来版本兼容性已确认。
- 结论：本地完整工程验证及真实桌面冒烟 PASS，补足托管 #560/#561 的 BLOCKED_ENVIRONMENT；非替代 required build。下列个人试玩矩阵仍为 NOT_TESTED/DEFERRED，不关闭任何反馈 Issue。

## 3. 独立调试小屋（不进入正式包）

在上述同一 worktree 运行 `./gradlew :engine-gdx:debugRoom`（缓存 10–30 秒，冷缓存约 1–3 分钟；不含用户操作）。使用真实视图、实际 E 输入和 R 安全重置，不编辑存档。建议聚焦以下组合，而非逐条重复自动化：

| 检查 | 操作与可见结果 | 初始状态 |
| --- | --- | --- |
| #130 / #132 | 获得5两、扣2两、物品/组合收据、交易失败、金币不足；每条成功反馈完整至少2秒、按键不能跳过、不覆盖；失败无成功收据 | NOT_TESTED |
| #124 | 单宝箱、组合宝箱的首次领取、空箱状态、重复操作与 R 重置；正式位置、奖励及钥匙尚未确定 | NOT_TESTED（仅隔离样板） |
| #129 | 战斗返回后显示真实对白，必须新确认才推进；不吞字或立即跳过 | NOT_TESTED |
| #131 | 向东移至两项/四项选择站 (20,1)/(20,7)，E 触发，上下键独立导航、E/Enter/Space 确认、Esc 取消后重试；六分支各自对白、共同尾段、重复与 R 重置；查看滚动和四项高亮/字形/无遮挡 | NOT_TESTED |
| F10.09A | 商店持有、装备正绿负红零中性、物品各类别配色、对白高亮及换行；不验未实现的行内图标 | NOT_TESTED |

## 4. 正式第一章完整集中试玩

先备份 %USERPROFILE%\\.rpg-next\\saves（新游戏自动档可能覆盖；旧 v19 原档保留，不能保证 v20 新档反向进入 v19），同一工程 worktree 执行 `./gradlew :launcher-desktop:run`（预计 30 秒–2 分钟启动）。按正常新游戏操作，结合 F09 原矩阵，不手工变更剧本、资源、跳关或启用诊断。试玩时间由用户决定。下表全为尚未实际玩家验收，不从自动化推断：

| Issue | 实际观察 | 初始状态 |
| --- | --- | --- |
| #118 | 普通门触碰单格六芒星，出入双向、落点/朝向正确且不反复传送 | NOT_TESTED |
| #119/#134 | 孩子显示名「爱玩的小孩子」，梁婶首次提梁平自然说明母子关系 | NOT_TESTED |
| #120/#121 | 药铺正前单格交易、左柜台任务不受影响；青溪村装备铺 M09 双向门，掌柜正前交易、装备墙面占位、原商品/价格 | NOT_TESTED |
| #122 | 沈柳入队剧情 | DEFERRED |
| #123 | 白沿草任务开放后可见，成功采集后消失，读档保持真实状态 | NOT_TESTED |
| #124 | 正式宝箱位置、数量、奖励与钥匙契约未定 | DEFERRED（正式内容） |
| #125/#133 | 相邻地图道路/河岸与自然障碍外观看得懂；村舍及周师傅居所具可信生活空间，非隔离 A4 的新增阻挡方案。周师傅房主标记和独立可进入屋未实现；暂用占位，不能据此确认正式美术或无缝像素 | NOT_TESTED |
| #126 | 主/支线/调查/传送图形有区别，实际可触发条件变化，标签不漂移、不剧透 | NOT_TESTED |
| #127 | Q02 妇人先真实出药铺，随后沈柳私下对白，不突然消失 | NOT_TESTED |
| #128 | 家书老人真实进屋，再开始沈柳私下对白；屋内回访正常 | NOT_TESTED |
| #129/#130 | 纸鸢战后「算你们厉害！」看得见再逃跑，获得5两及修补扣2两完整可见、无重复奖励 | NOT_TESTED |
| #131/#132 | 功能仅在独立调试小屋；正式第一章无新增猜物剧情，正常启动不见调试包 | NOT_TESTED |
| F09 旧矩阵 | 启动/音效/Tab、厨房、领队、主支线、交易、战斗、保存/退出重入及章末确认 | NOT_TESTED |
| #152 | 剧情限制参战 | DEFERRED |

Issues #118–134、#152 均核查为 open。用户明确认可对应实际体验后再讨论关闭；反馈失败记录地图、操作、截图、存档（如适用），不要公开上传本地路径/隐私内容。仍未确认的项目保持 NOT_TESTED。F10.09B、F10.10、#122、正式美术、第二章、RC2 和最终第一章冻结均暂缓。此文档与 [F10 计划](f10-playtest-feedback-and-implementation-plan.md)、[F09 回归](f09-consolidated-playtest-regression.md)、[F10.08B](f10-08b-debug-room-dialogue-choices.md) 一起作为验收依据。

## 2026-12-25 用户决定 · 实际试玩延后

用户目前没有时间试玩，要求先记录并继续一批功能；本地已验证 SHA 与工程/冒烟 PASS 原样保留，人工矩阵仍为 NOT_TESTED/DEFERRED。后续独立候选不改变该证据，也不得冒充新 SHA 的本地实际桌面验收。待用户有时间后，在确认最新工程基线与独立调试小屋功能范围后集中验收。所有反馈 Issue 不关闭。


## 后续批次 · F10.10B 待集中验收

F10.10A [PR #179](https://github.com/valuetodays/rpg-next/pull/179) / [PR CI #567](https://github.com/valuetodays/rpg-next/actions/runs/51780375904) / [main CI #568](https://github.com/valuetodays/rpg-next/actions/runs/51780872186) FULL SUCCESS；main `b246252d3518c1a5e20c5d9581a580286f736127`，两次实际 XML 558/558（264 core、294 gdx），0 failure/error/skip，audit errors=[]、desktop BLOCKED_ENVIRONMENT。[实际证据](https://github.com/valuetodays/rpg-next/pull/179#issuecomment-8065345381)。本轮重新下载 Main #568 XML 与 audit，核对 checkout、FULL 和五阶段成功。

原 Windows ZIP 证据只覆盖固定旧 SHA；本轮不要求用户单独试玩。新版调试房 #152 验收见 [F10.10B](f10-10b-debug-room-battle-participation.md)，入队后单人参战再全员参战，真实界面及玩家操作 NOT_TESTED，正式剧情接入 DEFERRED，不关闭 Issue。

## 最新固定工程基线 · F10.10A/B 完成（2026-12-25）

F10.10B [PR #180](https://github.com/valuetodays/rpg-next/pull/180) / [PR CI #570](https://github.com/valuetodays/rpg-next/actions/runs/51790074423) / [main CI #571](https://github.com/valuetodays/rpg-next/actions/runs/51790605675) FULL SUCCESS，工程 main `3886ff0fb7cc35bb18b2c774d28267fcad800a5d`，实际 XML 两次均561/561（265 core、296 gdx），0 failure/error/skip，RestrictedBattleScenarioTest 6/6、DebugRoomStationsTest 20/20、DebugRoomIsolationTest 4/4、ChapterOnePlaythroughTest 32/32。audit errors=[]、五阶段 success、desktop BLOCKED_ENVIRONMENT。[实际证据](https://github.com/valuetodays/rpg-next/pull/180#issuecomment-8067286470)。重新下载 Main #571 XML artifact 17850288072、audit artifact 17850882023 核对一致。

正式内容 v20、独立调试包 debug-room-f10-10b（17站），原 Windows 实机冒烟 PASS 仅对应旧 SHA `75ee1144d54fe450d20ec830eca3e3e92bec3a83`，新工程 SHA 的本地工程、桌面实机及人工集中试玩仍 NOT_TESTED/DEFERRED。实际复查 #118–134/#152 共18个 Issue 均 open；不关闭。已授权 F10 批次工程完成，无须逐项人工门禁；不擅自实施仍待决的正式宝箱、F10.09B、#122、正式参战限制剧情接入、正式美术/音效、第二章、RC2 或第一章冻结。

上文第1、2、2.1节为历史基线与实际证据，不得覆写或把旧 ZIP 视为本轮验收。待用户有时间时，改用此固定工程 SHA（而非直接随 main 漂移的文档提交）。Windows Git Bash，在源码根目录执行同一套脚本，预期561 JUnit（265 core、296 gdx），实际以 XML 为准；预计缓存约3–6分钟，冷缓存更长。新的 worktree 必须不存在，若已存在先核查，不强制删除：

```bash
pwsh_home=$(pwsh -NoProfile -Command '$PSHOME' | tr -d '\r') && export PATH="$(cygpath -u "$pwsh_home"):$PATH" && sha=3886ff0fb7cc35bb18b2c774d28267fcad800a5d && base=b246252d3518c1a5e20c5d9581a580286f736127 && wt="../rpg-next-verify-${sha:0:12}" && git fetch origin main && git worktree add --detach "$wt" "$sha" && (cd "$wt" && pwsh -NoProfile -File ./tools/verify-local-ci.ps1 -ExpectedCommit "$sha" -ScopeBase "$base")
```

同一 worktree 的调试小屋与正式第一章仍按第3、4节原操作，保留所有旧检查。新增 #152 隔离矩阵（正式剧情接入仍 DEFERRED）：

| 测试 | 操作与观察 | 当前 |
| --- | --- | --- |
| #152 未入队拒绝 | R 重置，不入队直接在 (23,7) 面向按 E，提示拒绝、不消费事件、可继续操作 | NOT_TESTED |
| #152 单场限制 | (23,1) 面向按 E 入队，(23,7) 单人参战；柳仍在队、只沈参战、不可选柳为战斗目标，胜利结算一次并显示尾段 | NOT_TESTED |
| #152 恢复与重复 | (26,7) 全员参战，柳正常参与；存读档、再次交互、R 重置，检查实际界面与状态 | NOT_TESTED |

此为工程证据归档及验收计划更新，不是新功能或玩家验收通过；不执行任何本地脚本，不改变正式内容、代码、测试或 CI。

## 最新固定工程基线 · F10.09B 完成（2026-12-25）

F10.09B [PR #182](https://github.com/valuetodays/rpg-next/pull/182) / [PR CI #574](https://github.com/valuetodays/rpg-next/actions/runs/51793941223) / [main CI #575](https://github.com/valuetodays/rpg-next/actions/runs/51794523366) FULL SUCCESS；工程 main `c0c1deaf6bff09feb9a94abff3623863b64d685e`。重新下载两次完整 XML（artifact 17851009850 / 17852430889）及 audit（17851739487 / 17852730261），ZIP CRC 正常，实际均567/567（265 core、302 gdx），0 failure/error/skip；DialogueIconTest 4/4、UiRichTextTest 4/4、StoryContentBundleTest 9/9、DebugRoomStationsTest 21/21、DebugRoomIsolationTest 4/4、ChapterOnePlaythroughTest 32/32。PR checkout `f7e27712d14b98d59df48666f8685fa417d55026`、head `758bc08624422a6a02c6b767e79fa3dd56d6ad4c`、base `e97f0000ad51e865bb471e2855b8fdfd934bffc3`，main checkout 与工程 SHA 一致。两份 audit FULL、plan/docs/windows/delivery success、五阶段 success、errors=[]、desktop BLOCKED_ENVIRONMENT。[实际证据](https://github.com/valuetodays/rpg-next/pull/182#issuecomment-8067935469)。

正式 v20、正式剧情/存档不变；独立 debug-room-f10-09b（18站，29×10），新增对白图标站 (26,1)，原17站保留。已有 Windows 实机冒烟 PASS 仅覆盖旧 SHA `75ee1144d54fe450d20ec830eca3e3e92bec3a83` 的553项；最新 SHA 的本地工程、GPU图标实际渲染及人工集中试玩仍 NOT_TESTED/DEFERRED。本轮重新核查 #118–134/#152 共18个反馈 Issue 均 open，不关闭。F10 当前获授权工程批次完成；正式宝箱位置/奖励/数量/钥匙、#122、正式参战剧情接入、正式美术/音效、第二章、RC2、第一章冻结均待决定或验收；不擅自启动。

此前第1、2、2.1节及 F10.10B 命令均为历史记录。待用户有时间，Windows Git Bash 在源码根目录运行最新固定命令（预计缓存3–6分钟，冷缓存更长，实际以输出为准；已有目录先核查、不强删）。预期567 JUnit，以 XML、审计、桌面实际结果为准。

```bash
pwsh_home=$(pwsh -NoProfile -Command '$PSHOME' | tr -d '\r') && export PATH="$(cygpath -u "$pwsh_home"):$PATH" && sha=c0c1deaf6bff09feb9a94abff3623863b64d685e && base=e97f0000ad51e865bb471e2855b8fdfd934bffc3 && wt="../rpg-next-verify-${sha:0:12}" && git fetch origin main && git worktree add --detach "$wt" "$sha" && (cd "$wt" && pwsh -NoProfile -File ./tools/verify-local-ci.ps1 -ExpectedCommit "$sha" -ScopeBase "$base")
```

同一 worktree 运行第3节调试小屋，以下18站从该 SHA 的 DebugRoomStationsTest.allEighteenAuthoredStationsHaveDistinctSingleTileLabelsAndReachableApproaches 和外置配置核对；坐标是目标格，不站在柜台上。保留第3、4节的旧细项，以本节为最新状态；除 R 外使用正式真实输入，不手工改档。所有收据成功反馈至少2秒、不可跳过或覆盖；不同 ONCE 或分支样本之间按 R 重置。#152 按上述未入队拒绝→入队→单人→全员顺序，另检查存读档与 R。图标短行核查默认金/青绿/蓝、嵌套红色图标、恢复普通文字；长行核查连续三图标、行基线/换行、黄色嵌套和窗口/DPI缩放无截断或遮挡；第二段后确认、E再次触发、R无副作用。实际 GPU 图标未测试。

| 目标格 | 站点 ID | 观察 | 状态 |
| --- | --- | --- | --- |
| (2,1) | `probe` | 普通对白、颜色高亮、确认及 R 重置提示 | NOT_TESTED |
| (5,1) | `gain_money` | 首次 +5 两及完整收据；再次不重复 | NOT_TESTED |
| (8,1) | `spend_money` | 扣2两收据；不足拒绝且无成功收据 | NOT_TESTED |
| (11,1) | `gain_large` | 首次 +10000 两；重复不发奖 | NOT_TESTED |
| (14,1) | `balance_one` | 余额重置为1两；验证不足场景 | NOT_TESTED |
| (17,1) | `gain_item` | 首次获得药草，物件消失；不重复 | NOT_TESTED |
| (20,1) | `choice_two` | 先对白，两选项、取消重试、选中分支与共同后续 | NOT_TESTED |
| (23,1) | `party_setup` | 柳入队；重复无额外成员 | NOT_TESTED |
| (26,1) | `dialogue_icons` | 两段短/长对白、三种图标、颜色恢复、连续图标、自然换行、DPI、重复 | NOT_TESTED |
| (2,7) | `chest` | 药草一次；开箱后空箱、不可重复 | NOT_TESTED |
| (5,7) | `batch_receipts` | 药草/补药/5两依次收据、不可跳过或重复 | NOT_TESTED |
| (8,7) | `shop` | 药铺购买、卖出、持有、余额不足 | NOT_TESTED |
| (11,7) | `equipment_shop` | 装备类型配色、属性增减及交易 | NOT_TESTED |
| (14,7) | `battle` | 真实战斗返回后的对白需新确认 | NOT_TESTED |
| (17,7) | `take_item` | 扣药草；无物品时拒绝 | NOT_TESTED |
| (20,7) | `choice_four` | 四项可读、方向键、确认、取消；所有分支与共同后续 | NOT_TESTED |
| (23,7) | `battle_restricted` | 未入队拒绝；入队后仅沈出战，柳仍在队 | NOT_TESTED |
| (26,7) | `battle_full` | 已入队全员参战，柳恢复本场资格；原状态保存/恢复 | NOT_TESTED |

正式第一章仍按第4节原清单，正式宝箱/参战剧情/#122 等保持 DEFERRED；不要求用户现在试玩。本文为工程证据归档与验收计划，不是新功能或实机通过。

## 最新固定工程基线 · F10.06E 正式宝箱（2026-12-25）

F10.06E [PR #184](https://github.com/valuetodays/rpg-next/pull/184) / [PR CI #578](https://github.com/valuetodays/rpg-next/actions/runs/51798535682) / [Main CI #579](https://github.com/valuetodays/rpg-next/actions/runs/51799074247) FULL SUCCESS；工程 main `6b0360497ced3300ee21e336248685b4cb9777d0`，base `8534147d29d7e1862e37033effef6c1c9880c7e8`。两次下载实际 XML artifact 17853554137 / 17854011186，均570/570（265 core、305 gdx），0 failure/error/skip；FormalChestContentTest 3/3、HistoricalV19Test 2/2、ChapterOnePlaythroughTest 32/32。两次 audit 17853647243 / 17854615194，精确 checkout、FULL、五阶段 success、errors=[]，desktop BLOCKED_ENVIRONMENT，delivery 非必需按原策略 skipped。[实际证据](https://github.com/valuetodays/rpg-next/pull/184#issuecomment-8068695489)。

正式 v21，仅 M05 (5,5) 一个宝箱，普通金疮药1，无银两/钥匙；静态碰撞和剧情保持，保留旧 v20 原档用于回退，已开 v21 档不能反向恢复到 v20。独立18站不变；新工程 SHA 本地及玩家正式首箱体验 NOT_TESTED，#124 不关闭。其余宝箱分布/奖励、#122、正式参战剧情、正式美术、第二章、RC2 暂缓。旧 Windows 证据只适用旧 SHA。

前文所有旧固定命令均为历史证据。待用户有时间时，Windows Git Bash 在源码根目录执行以下单行命令，预期570 JUnit，以实际 XML 为准；预计缓存3–6分钟，冷缓存更长；若目录已存在，核对后再操作、不强删。

```bash
pwsh_home=$(pwsh -NoProfile -Command '$PSHOME' | tr -d '\r') && export PATH="$(cygpath -u "$pwsh_home"):$PATH" && sha=6b0360497ced3300ee21e336248685b4cb9777d0 && base=8534147d29d7e1862e37033effef6c1c9880c7e8 && wt="../rpg-next-verify-${sha:0:12}" && git fetch origin main && git worktree add --detach "$wt" "$sha" && (cd "$wt" && pwsh -NoProfile -File ./tools/verify-local-ci.ps1 -ExpectedCommit "$sha" -ScopeBase "$base")
```

18站矩阵保持原样，正式第一章 #124 更新为该单一正式候选 NOT_TESTED：备份旧档，进入 M05 旧仓房，在西南原木箱位置(5,5)面向按 E，首次显示金疮药1收据、空箱留存、重复/跨图/读取不再发奖；不打开也能走原主线。其它正式宝箱位置/奖励/钥匙保持 DEFERRED。实际外观、收据与手感须玩家确认。无须用户现在执行。

## F10.11C #122 集中玩家验收增量（待工程 CI）

F10.11C：用户同意把已通过的 A 候选迁入正式资源 v22，仅 M03 next_day_visit 末尾与 manifest revision 变化；20文件完整冻结 v21 的原 Git blob。原任务、战斗、成长、旗标/完成键/存档格式、静态地图、调试18站及生产 Java 不改。保留 F10.11B 独立候选和 V20→V21 历史宝箱回归，现行全章与主支线回归迁至 v22；新增2项（预计575：265 core、310 gdx），验证正式资源字节差异、实际安装下 v21 入队前后档和 v22 新档回退 v21。待 FULL PR/main XML/audit；实际画面及玩家验收仍 NOT_TESTED，#122/#75/#124 不关闭。正式参战剧情、正式美术、第二章、RC2、最终冻结暂缓。

实机仍按固定最新工程 SHA 的正常新游戏：S02 药铺相识后队伍菜单只有沈；初入 M02 客栈，柳为独立剧情角色，仍未入队；S03 救许砚、次日问询后自动返药铺，回访末尾看见柳走近沈、相向对话，结束后菜单新增 char_b、地图不重复出现柳；进入旧仓房后仍是原两人队伍及战斗。回访前后分别存档、读档，不重复播放已完成回访；检查 Q01/Q02/Q03 与章尾正常。全部 NOT_TESTED，集中试玩时核查，不单独要求用户介入。更新前保留原档；本次 v21↔v22 具体档互读由自动化验证，不保证任意历史 revision 互读。具体设计见 [F10.11C](f10-11c-formal-recruitment.md)。


## F10.11C 工程完成证据（2026-12-25）

F10.11C [PR #188](https://github.com/valuetodays/rpg-next/pull/188) / [PR CI #587](https://github.com/valuetodays/rpg-next/actions/runs/51809640077) / [Main CI #588](https://github.com/valuetodays/rpg-next/actions/runs/51810180684) FULL SUCCESS；工程 main `59b11404ae0c8df5816fa3213a3552350dce9c5c`，PR head `a258357d888edcc7509f8329737f29d357742b8a`，base `84851e53e1da0940ee96709c91f2856eb8ad2bdc`，preview `27004f2247713e47fabff0ac199f9f95170b02bd`。两次下载实际 XML artifact 17857747167 / 17858905149，CRC 正常，均575/575（265 core、310 gdx），0 failure/error/skip；FormalRecruitmentContentTest 2/2、RecruitmentCandidateTest 3/3、FormalChestContentTest 3/3、ChapterOnePlaythroughTest 32/32。两次 audit artifact 17857593105 / 17856924884，精确 checkout/head/base、FULL、五阶段 success、errors=[]、desktop BLOCKED_ENVIRONMENT，delivery 按原策略 skipped，required build success。Git tree 验证20/20历史 v21 blob 相同且仅两处生产文件变化；Protect main active、no bypass。 [实际证据](https://github.com/valuetodays/rpg-next/pull/188#issuecomment-8070478366)。

正式 v22，M03 回访后双方相向对白，原技术入队时点不变；真实安装、v21 前/后入队磁盘档升级、v22 新档重读及回退 v21 均通过，保留原档字节，不保证任意历史 revision 互读。独立18站不变；当前 SHA 的实际本地 Windows/GPU/人类玩家体验 NOT_TESTED，旧 Windows 证据只对应旧 SHA。#122/#75/#124 刚核查均 open；既有其他反馈不关闭。F10.11D 集中实机待用户有时间，不要求单独验收；正式参战剧情、进一步宝箱分布、正式美术、第二章、RC2、最终冻结不启动。

后续集中实机优先固定工程 SHA `59b11404ae0c8df5816fa3213a3552350dce9c5c`，使用现有 worktree/本地 CI 与18站/正式新游戏矩阵；不得将旧 Windows 结果移植到该 SHA。纯证据文档提交不改变工程基线。当前不要求用户立即执行。


## 2026-12-26 · v22 历史固定验收入口（A 批次前）

工程基线仍为 Main #588 FULL 575/575；后续纯文档不产生新 JUnit。详见[剩余反馈与资源技术审查](chapter-01-v22-readiness-audit.md)。Windows Git Bash 在源码根目录执行下列单行命令（预计缓存3–6分钟、冷缓存更长；实际以脚本报告为准；若目录已存在先核查，勿强删）。前文旧命令仅供历史复现：

```bash
pwsh_home=$(pwsh -NoProfile -Command '$PSHOME' | tr -d '\r') && export PATH="$(cygpath -u "$pwsh_home"):$PATH" && sha=59b11404ae0c8df5816fa3213a3552350dce9c5c && base=84851e53e1da0940ee96709c91f2856eb8ad2bdc && wt="../rpg-next-verify-${sha:0:12}" && git fetch origin main && git worktree add --detach "$wt" "$sha" && (cd "$wt" && pwsh -NoProfile -File ./tools/verify-local-ci.ps1 -ExpectedCommit "$sha" -ScopeBase "$base")
```

预期575 JUnit（265 core、310 gdx），以实际 XML、audit、真实桌面证据为准。同一固定 worktree 用原 debugRoom 与正式 launcher 入口；先备份原档，保留上述18站和正式矩阵。最新覆盖优先级：#124 M05 首箱、#122/#75 M02–M03 回访入队、#152 调试限制参战、F10.09B 图标与实际渲染。补查 #2 章尾急信/出口提示、#13 敌方目标、#76 先接药铺支线再问主线、#77 两店商品和交互、#78 老人小屋、#79 扣银。#1 仍属暂缓问题，仅记录新复现；其余全部按现行矩阵，不把工程成功当玩家通过。此处不要求用户立即执行。


## 2026-12-26 · 与 D26.09C3 合并收集的人工反馈（非全量通过）

玩家明确完成调试小屋和本轮 B3 第一章试玩，报告两项装备 UI（C3-02/03）、药铺/地图/剧情及战斗/对白表现等共17项。完整状态及对应旧 Issue 的复查方向见 [D26.09C3 正式反馈清单](d26-09c3-playtest-feedback.md)。本轮不单独证明官方 v22 全量 F10.11D 或18站/原矩阵每项通过；未明确确认的覆盖保留 NOT_TESTED/DEFERRED。原 Windows 工程证据对应其各自 SHA，不把隔离 B3 自动验收当最新575项本地 JUnit。本轮只记录，所有反馈 Issue 不关闭，不开始新功能或正式迁移。


## 2026-12-26 · D26.09C3 A 批次工程验收后的集中复验入口

本节取代上面的旧固定工程入口；原证据仅为历史复现。A 批次工程基线 `de27d89506ec37775817547cd5f211d2c186a3fd`，正式 v22 与原 B3 候选不变。工程证据见 [A 批次记录](d26-09c3-a-fixes.md)；Main #640 FULL 585/585（265 core、320 gdx），0 failure/error/skip；真实 Windows/GPU/人工集中复查仍待实际证据。旧 Windows 和 C2 实机证据不得迁移到新 SHA。

在 Windows Git Bash 仓库根目录执行（JDK25、pwsh7、Python3.10+；缓存预计3–6分钟，冷缓存更久；已存在 worktree 时先核查，不强删）：

```bash
pwsh_home=$(pwsh -NoProfile -Command '$PSHOME' | tr -d '\r') && export PATH="$(cygpath -u "$pwsh_home"):$PATH" && sha=de27d89506ec37775817547cd5f211d2c186a3fd && base=265bac2d33979586a02383129ed3cd05aeb6cc08 && wt="../rpg-next-verify-${sha:0:12}" && git fetch origin main && git worktree add --detach "$wt" "$sha" && (cd "$wt" && pwsh -NoProfile -File ./tools/verify-local-ci.ps1 -ExpectedCommit "$sha" -ScopeBase "$base")
```

上传最终 `EVIDENCE_ZIP`（%TEMP%\\rpg-next\\），检查实际 XML、audit、真实桌面、原内容/存读/回退；这个工程脚本验证官方 v22 及现有调试资源，不替代原 B3 的隔离 GPU 和人工体验。B3 仍选原 `chapter-01-art-d26-09b3`，用同一新工程 SHA 的 `:launcher-desktop:installDist` 构建应用；启动其已有 Lwjgl3Launcher（`--content-dir=原B3候选绝对路径`），给应用 JVM 设置独立 `-Duser.home=新的隔离目录`，勿同时指定 `--content-home`，先用 `--self-check` 核对候选，再用 `--desktop-smoke` 验证真实图形，最后去掉 smoke 参数启动游戏，使用新隔离档集中复查五项。原候选仅作读取，不覆盖原 ZIP/母稿/个人存档。C2 外置验收脚本/ZIP 仍为旧固定证据，未在本轮改造或重新验证，不能直接宣称新基线 PASS。

原 F10 18站、正式路线与 D26.09C3 22项美术矩阵分别保留；本轮只评估 A 五项，不另启动 B/C/D/E、不关闭 Issue、不要求用户立即复验，实际画面结果另行归档。


## 2026-12-26 · A 玩家实际复验完成

用户最终明确「全部验收了」：A 批次原定五项 5/5 玩家复验 PASS（A_ENGINEERING_AND_PLAYER_PASS_WITH_FOLLOWUPS）；C3-01 通过的是原目标柳清禾诊脉/治疗，许砚客栈姿态残留独立记录 C3-01a，不宣称所有姿态通过。新增 C3-18（装备适用人物提前暴露陆衡）、C3-19（属性与装备部位图标，很低优先级）。三项均待处理，不合并到已验收五项、不关 Issue、不擅自修复；不视为 C3 全反馈、F10 18站、22项美术矩阵、所有 DPI/四分支/存读档等全部通过。B/C/D/E、C3-07、正式美术迁移、第二章、RC2 继续暂缓，等待下一轮明确授权。

2026-12-26 用户在真实 Windows Git Bash 运行：控制台显示 main 从 `ed26137` fast-forward 到 `24df0ef`（完整 SHA `24df0ef865b8420b6c5853de19c48cf90996e4c2`，PR #215 仅 Markdown；工程 SHA `de27d89506ec37775817547cd5f211d2c186a3fd`，Main #640 实际 FULL 585/585，0 failure/error/skip）。`:launcher-desktop:installDist` BUILD SUCCESSFUL in 20s，10任务（7执行、3 up-to-date）。首次 `--content-dir` 指向 B3 外层目录缺 `content-pack.properties` 而失败；搜索实际 manifest，确认 `chapter-01-art-d26-09b3/content-pack` 才是内容根，使用新的隔离 user.home 再启动并完成真实试玩；用户随后通过 `:engine-gdx:debugRoom` 复查装备。Gradle 弃用及 LWJGL/JNI 警告仍存在，未阻止本次试玩。没有收到新的完整 Windows CI XML/audit/自动 GPU smoke ZIP 或 B3 当前重新哈希证据；本次是实际人工试玩和构建日志，不移植旧 C2 自动证据。

复现用的原 B3 解压目录并不是内容根本身；应使用包含 `content-pack.properties` 的 `chapter-01-art-d26-09b3/content-pack`，启动已构建的 Lwjgl3Launcher 并保持隔离 user.home；调试房仍用 `./gradlew :engine-gdx:debugRoom`。实际完整记录见 [A 批次复验](d26-09c3-a-fixes.md)。此处不要求重复运行五项，其他 F10/美术验收边界照旧。

## D26.09C3 B5 · 新一轮集中试玩入口

[累计候选与试玩步骤](d26-09c3-b5-playtest.md) 覆盖 C3-15/11、08/06、10、12 和调试专用 C3-20。此前 B1b2 木桥已获玩家确认，新增项目待集中试玩。历史记录及正式 v22 保留。
