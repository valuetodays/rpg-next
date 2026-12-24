# F09 · 第一章集中综合回归与玩家验收准备（2026-12-24）

F08.03 [PR #114](https://github.com/valuetodays/rpg-next/pull/114) squash merged at `ffc78330777f5c4994dcc1c3748cc24c8d6d8f70`. [PR CI #460](https://github.com/valuetodays/rpg-next/actions/runs/51523122557) / [main CI #461](https://github.com/valuetodays/rpg-next/actions/runs/51525014481) FULL SUCCESS; downloaded actual JUnit XML each 442/442 (235 core, 207 gdx), 0 failures/errors/skips, ElderHomeIntegratedRegressionTest 2/2 each. Five stages success, audit errors=[], plan/audit/build success; exact head `181d53de445652ae774ee7fccee4e5714e94d744`, base `4421afd12b53051f462ce847cd92199c45e5d9d5`, merge preview `e492e15a7ad39a4174a010e13b4cd5f53520d4ef` rechecked before merge. [PR XML](https://github.com/valuetodays/rpg-next/actions/runs/51523122557/artifacts/17742541429), [main XML](https://github.com/valuetodays/rpg-next/actions/runs/51525014481/artifacts/17742149088). Delivery skipped by policy; actual desktop BLOCKED_ENVIRONMENT.

## 边界

F06–F08 六组实机反馈工程实现已合并，正式 v9。不启动新功能、正式美术/音效、第二章、RC2 或第一章冻结。先完成 F09.01 工程综合路线，再 F09.02 同一确切 main Windows 本地自动化证据和一次集中玩家体验；未验证项明确标为待验证。Issue #75–79 与厨房实机反馈保持开放/待体验，不以 CI 成功代替玩家接受。

## F09.01 工程总验收矩阵

本轮补一个真实已安装 v9 单会话用例 `ChapterOnePlaythroughTest.installedV9CompletesConsolidatedPlaytestRouteAndEnding`：通过 ContentInstallation.initialize/resolve 和含中文及空格的目录、正式 StoryContentBundle 加载、新游戏、真实移动与事件输入，保留原主线夜袭及次晨、两条主线旁证、仓房战斗、补偿/交信/急报/照料、章末取消再确认。使用既有确定性格移与战斗驱动，非真实物理输入或难度计量。保留全部 442 既有 JUnit，预期 443（235 core +208 gdx），以实际报告为准。

| 反馈 | 原有专项证据（仍全量执行） | 本轮同一会话关联检查 |
| --- | --- | --- |
| F06 厨房 | [F06.06](f06-06-kitchen-integrated-regression.md)，InnKitchenPrototypeTest、ChapterOnePlaythroughTest | 原夜间老板 out/away/back、厨房磁盘恢复，三份剧情道具及两套领队 scope 不变 |
| #75 同行入场 | [F07.04](f07-04-companion-entrance.md)，MedicineQuestContentTest 四来向 | Q02 外部真实入场、相邻起点逐格到位、首句前面向 |
| #76 左柜台阻断 | [F07.01](f07-01-pharmacy-counter-regression.md)，PharmacyCounterPlaytestRegressionTest | 未做主线药铺调查先用自然左侧 (11,7) 向上确认；主线调查后 (11,8) 向右交付，两个地点均实际磁盘恢复，期间右侧商店可用 |
| #77 商店高亮及商品 | [F07.02A](f07-02a-shop-interaction-markers.md)、[B](f07-02b-equipment-shop.md)，ShopMarkerPlaythroughTest、EquipmentShopPlaythroughTest | 任务未确认时标记、实际就绪、交易时隐藏；药/装备商品表分离，拒绝跨类别，真实卖药+2/卖剑+9/买鞋-10，各 receipt 精确 |
| #78 老人小屋 | [F08.03](f08-03-elder-home-integrated-regression.md)（两新增回归）、几何/门/唯一身份测试 | 真实接取→等待，持信访问空屋+厨房并保存，完成后回家/回访/报告，Q02/Q03 两套 scope 及三支线并存 |
| #79 银两反馈 | [F07.03](f07-03-resource-feedback.md)，ResourceFeedbackPlaybackTest、原 Q01 余额不足/取消/恢复 | 同一通关路线 Q01 获得5、支付2 的一次性成功 receipt，实际恢复不回放，终态银两 4，修补告知完成 |
| 主线/存读档/E05 | F05 综合回归、既有 16 种支线完成顺序和未完成结章、当前档、外置安装回退/E05 | 全部七张正式地图，实际章末确认及磁盘结局，四项支线（含修补）完成，主线铜牌/信件保留，active.txt 不变 |

PR 精确 base/head/merge preview 的 FULL CI、实际 XML、五阶段及 scope audit、required build 均成功才合并；合并后验证 main FULL。不得跳过或降低测试。正式内容与生产 Java 不修改。本次待 CI。

## F09.02 · 一次集中 Windows 玩家验收（工程通过后）

以 F09.01 合并后确认的精确 main 为基线，创建独立 detached worktree。Windows Git Bash 运行仓库 `tools/verify-local-ci.ps1 -ExpectedCommit <精确 SHA> -ScopeBase <精确前序 main>`（经 pwsh，完整五阶段；历史约 3–6 分钟，仅估算；报告 %TEMP%\\rpg-next）。将报告 ZIP 上传，核实 SHA、XML、五阶段和 desktop receipt；真实桌面 smoke 不等于人工视听。具体可复制命令在 main gate 通过后给出。

使用同一个工作树 `./gradlew :launcher-desktop:run`（JDK 25；预计启动 30 秒–2 分钟，取决于缓存）。**先备份** `%USERPROFILE%\\.rpg-next\\saves` 中的现有存档，避免新游戏自动档覆盖；不尝试恢复旧开发档。从新游戏开始正常玩家操作，不开启诊断/加速/手工改包，不发布 RC2。建议一次通关体验，耗时由玩家节奏决定，无硬性时限。

| 体验项 | 观察内容 | 初始状态 |
| --- | --- | --- |
| 启动与操作 | 窗口、字体、输入、地图 Tab、音乐/音效、存档/退出重启是否正常 | 待真实玩家确认 |
| 厨房 | 新游戏适时走入/走出客栈厨房，看伙计往返及老板烧水/回柜台是否自然、不穿模、不阻路 | 待确认 |
| 药铺及 Q02 | 次晨未先查药铺主线，接争价委托；柳从沈附近走到位开口，进店左侧自然朝柜台按 E，右侧仍能交易；之后独立查主线及交草 | 待确认 |
| 商店 | 药铺/装备铺柜台是否明显、靠近面向显示 E 交易、对话时不抢占；商品符合地点 | 待确认 |
| 家书 | 老人独立 3×3 小屋外观、8×7 室内是否显小且可达，两床、修补桌、空屋等待、门外读信后走回家；回访屋内，原台词和空间叙事是否自然 | 待确认 |
| Q01 | 纸鸢归还获得5两，接续修补付2两，正负提示清楚且不阻塞，不重复扣款 | 待确认 |
| 整章 | 战斗目标/难度、台词剧情连贯、可选支线、持物时切图/保存恢复、章末确认通关；结局存档重启确认 | 待确认 |

记录 PASS / FAIL / NOT_TESTED（不强迫每项逐个机械重复）；阻断问题附地图、操作、截图、存档如适用，保留旧 issue #1 暂缓及 #2/#13 原状态，除非用户明确确认或新实证。占位图不作为正式美术验收。工程与实机均分别记录；用户认可后才可关闭相应反馈，第一章最终产品接受/冻结以及下一阶段美术需独立决定。
