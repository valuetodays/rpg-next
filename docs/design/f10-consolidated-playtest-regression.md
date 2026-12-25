# F10 · 第二轮实机反馈集中验收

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
