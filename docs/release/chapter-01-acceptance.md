# D24 — 第一章《青溪异闻》集中验收

## 范围与基线

第一章是可玩剧情与可复用引擎的共同验证。正式人物、美术和音乐制作另设阶段；现有占位资源的可用性须验证，但不把它们当成最终审美成果。第二章、RC2 及正式对外发行不在本次范围。停止非必要引擎扩展，优先修复影响通关、存档、资源加载、操作的真实缺陷。

已验证代码基线 `c1f19b615ede0cfe35cfe5dd0922b049829ad793`，[CI #185 / 49857536421 SUCCESS](https://github.com/valuetodays/rpg-next/actions/runs/49857536421)。Build and test、同 JAR 更新、原生 Windows EXE 更新/回退、异常退出码、EXE/app 哈希一致均通过；产物 native-content-evidence 17026504907、content-update-evidence 17029165031、test-reports 17029130173。未构建玩家发行 ZIP，实际 desktop smoke 跳过。先前 #184 原生拒绝超时保留记录。

## D24.01 自动化覆盖与证据

| 编号 | 验收目标 | 现有证据及状态 |
|---|---|---|
| A01 | 真实地图、碰撞、八处普通转场、结束出口 | TiledBlockoutMapTest、ChapterPortalsTest、ChapterOnePlaythroughTest；#185 已通过 |
| A02 | 四种旁证组合、S01–S09 主线、结局门槛与取消 | ChapterOnePlaythroughTest；#185 已通过；测试以确定性战斗及加速逻辑格移执行，不代表正常玩家难度与耗时 |
| A03 | 支线、NPC 默认对白/状态变化、商店/装备、战败 | ChapterOnePlaythroughTest、GameSessionTest、领域测试；#185 已通过 |
| A04 | 稳定边界存档、旧问询迁移、剧情物品/补偿、读档继续 | ChapterOnePlaythroughTest、SaveScenarioTest、StoryJournalTest；#185 已通过 |
| A05 | 外置地图/人物帧、资源无效拒绝、更新与回退 | StoryContentBundleTest、TiledAtlasAssetsTest、ActorSpriteAssetsTest、ContentInstallationTest、两个独立更新脚本；#185 已通过 |
| A06 | 通过生产 StoryContentBundle 读取内置与已安装外置版本并完整通关、结局存档 | ChapterOnePlaythroughTest；#186 已通过 |
| A07 | 真实 desktop 渲染、窗口、输入、声音后端、无副作用 smoke | 实际 Windows smoke PASS（合成键动作、非物理输入）；音频临时文件清理缺陷 D24.02C 修复待验证 |
| A08 | 实际 Unicode/空格安装路径与真实玩家窗口体验 | D24.02A/B 实机路径及窗口 PASS；D24.03 玩家集中体验待验收 |

D24.01 不重新造一套测试驱动；既有四条主线和支线等测试全部使用正式生产加载器，而非直接读固定内置 properties。新增已安装内容源完整通关、多个真实磁盘存档检查点和结局存档恢复。CI #186 已确认 Build and test 成功，A06 记为 PASS；同 JAR 与原生 EXE 更新回退回归亦通过。当前测试基线 `836137873e03a417dc4f08d78b7e78b8cdeb45f6`，[CI #186 / 49858739556](https://github.com/valuetodays/rpg-next/actions/runs/49858739556)。真实桌面 smoke 与发行 ZIP 仍未执行。

## D24.02 桌面工程证据（原始验收计划）

核对当前 StoryGame.desktopSmoke，确保不触碰真实用户存档。在独立临时目录执行正常游戏窗口渲染，捕获启动、进入探索、GPU 纹理上传及退出的真实证据；若 CI 无可用图形/音频会话，明确失败或未验证，不以 headless self-check 替代。评估中文路径、DPI、窗口尺寸与字体；保留有限超时、异常诊断和资源释放记录。不发布 RC2。

## D24.03 集中玩家体验（待用户验收）

在当前 main 的可玩版本，从新游戏开始正常游玩第一章：青溪村→药铺救治→客栈夜袭与次日问询/回访→调查（旁证可选）→旧仓房战斗→补偿、信件、急报、照料→离村确认→“敬请期待第二章”。可按喜好完成纸鸢支线、购物和装备。在适当地点保存、退出并重新启动读档，再继续通关。备份真实存档，不要求玩家逐项验证每个技术功能。

集中记录：能否启动/通关/存读档/退出；卡死、闪退、无法继续或状态丢失；剧情连贯性、人物动机、探索路线与有效游戏时长；战斗难度、节奏、界面/文字/声音、地图及演员遮挡与镜头。记录环境与提交号，问题尽量附地图/操作/截图。将阻断性缺陷与正式美术制作需求分开，不能因占位素材未最终设计而误判引擎缺陷，也不能用 CI 代替玩家判断。

工程通过、桌面 smoke、玩家接受分别记录；未经实际证据不得标为通过。最终只有用户认可集中体验后才记为第一章产品验收通过。


## D24.02A 实际桌面实验实施

文档基线 CI #187 [49860266846 SUCCESS](https://github.com/valuetodays/rpg-next/actions/runs/49860266846)。增强现有 --desktop-smoke：通过正常 update() 输入处理注入 Enter、Esc、M（非 OS 键盘测试）；实际 GL 渲染标题/探索/暂停/恢复，检查 GL error 与非均匀 framebuffer、保存 PNG（可选证据目录）；稳定探索时使用独立临时存档目录调用正常 save/load 并比对 DTO，退出后删除临时存档目录，不访问真实用户存档；记录实际 revision、audio backend/asset 状态、DPI 与 renderer，成功回执要求 dispose 完成。声音资产初始化不代表实际可听。原生工程实验保留临时 app-image 供单独 desktop 步骤使用，验证含空格路径、中文路径独立 headless self-check 及中文路径窗口，最终清理程序，只上传回执、截图和日志。desktop 步骤非阻塞于既有 headless CI，但任何失败/超时/未运行必须如实记录，不以总体绿色替代桌面通过。新 CI 待核验，不发布 RC2；实际物理输入、声音听感、不同 DPI 与完整通关体验仍须集中验证。


## D24.02A 真实桌面实验结果（CI #188）

[CI #188 / 49946148027](https://github.com/valuetodays/rpg-next/actions/runs/49946148027) 的 Build and test、JAR 更新/回退、原生 EXE 更新/回退均通过；desktop step 因 workflow `continue-on-error` 被 job 级绿色状态掩盖，必须以 artifact `desktop-evidence`（ID 17068060336）和日志为准。实际桌面启动失败：`GLFW_API_UNAVAILABLE` / `WGL: The driver does not appear to support OpenGL`，说明 hosted Windows runner 无可用 WGL/OpenGL 驱动，不能据此判断玩家机器。未生成四张截图。

中文路径 headless 自检失败：`Error: could not find java.dll`。原生 app-image 在 ASCII/空格路径可正常定位内置 runtime；复制到 `install 游戏/RpgNext` 后失败。根因符合 jpackage Windows launcher 通过 ANSI 路径 API 定位 bundled runtime、路径超出系统活动代码页时无法解析的已知问题。参考修复案例 [Kototoro UTF-8 launcher manifest](https://github.com/Kototoro-app/Kototoro/commit/f89d7d6376169684b09bbfd5f07eb43099671ffb)。D24.02B 为主 `RpgNext.exe` manifest 写入 `activeCodePage=UTF-8`，并对 app-image 中可能存在的 `runtime/bin/java.exe`、`javaw.exe` 做可选 patch；桌面 smoke 对 WGL 不可用应明确记为 BLOCKED_ENVIRONMENT，不能 PASS，也不应让可预测的 hosted runner 图形限制掩盖真正回归。CI #188 overall success 不代表 D24.02 通过。


D24.02B 首次执行 CI #189 [run 49947925907](https://github.com/valuetodays/rpg-next/actions/runs/49947925907) 未通过：Gradle 构建、JAR 更新回归通过；UTF-8 patch 已成功更新主 `RpgNext.exe` manifest，但脚本错误地将 `runtime/bin/java.exe` 当成必需文件，而该 jpackage app-image 中不存在该文件，导致提前退出，桌面测试被跳过。已修正为主 launcher 必需、独立 Java launcher 可选，并将存在的 runtime launcher 纳入哈希回归。此失败是验收脚本的文件假设错误，不是 UTF-8 修复结果；中文路径尚未重新验证。


## D24.02B UTF-8 manifest 修复与 CI #190

CI #190 / [49948394233 SUCCESS](https://github.com/valuetodays/rpg-next/actions/runs/49948394233) 验证了 clean build/test、JAR 外置更新/回退、原生 EXE 更新/回退；UTF-8 Active Code Page manifest 写入主 `RpgNext.exe` 成功，native launcher 后续操作通过。但该 run 未包含 D24 desktop workflow step（因此未执行中文路径自检、窗口 smoke 或截图），不能将 Unicode 路径或 D24.02 记为 PASS。D24.02A 的桌面代码、PowerShell 实验及 CI 步骤现已恢复，下一轮 CI 单独验证 Unicode path；WGL 不可用必须记为 BLOCKED_ENVIRONMENT。实际桌面验收仍待有图形驱动的 Windows 设备。


## D24.02A/B 实机验收证据（2026-12-17）

基线 `e552a3cafec01167b6eb360f4cefae82f19c8d5b`，[CI #191 SUCCESS](https://github.com/valuetodays/rpg-next/actions/runs/49948999977)：中文路径 headless self-check PASS；两个真实窗口在 hosted runner 均 BLOCKED_ENVIRONMENT，不计为窗口通过。用户在实际 Windows 机器使用 PowerShell 7.7.0 执行工程实验，提供完整日志和 d24-evidence.zip（SHA-256 `6bd67d85a8c6cf18bc08d8443abd7aae93c80e8da05879209abe6f4ca3d1fc12`）。原始证据保留在用户侧，不提交含本机路径的日志或截图。实机环境 NVIDIA GeForce RTX 3070、Java 25.0.5.1、amd64、OpenALLwjgl3Audio、1280×720、DPI scale=1.0。

- results.txt 三项 desktop-spaces、unicode-self-check、desktop-unicode 全部 PASS；两个 desktop receipt 均 DESKTOP_SMOKE_PASS、外置 chapter-01-v1、内置 runtime、isolated-roundtrip-cleaned、synthetic-key-actions、nonuniform。每轮 71 帧，M01 青溪村，音频资产 ASSETS_READY。
- 原生工程 result.txt 为 NATIVE_CONTENT_UPDATE_ROLLBACK_PASS，11 次进程操作中非法版本退出 2、其他均 0；engine-before/after.txt 字节一致，62 项 EXE/app 文件 SHA-256 一致。
- 两个安装路径各 4 张 PNG（title/exploration/menu/restored），8 张均可解码且 1280×720；实际可见中文标题/菜单、地图纹理、临时人物、天气、任务提示、传送标记。NPC 名称局部重叠列为表现层反馈，不属于当前启动阻断缺陷；正式美术另设阶段。注意原 smoke 在 load() 后同帧截图，逻辑存档恢复已通过，但 restored.png 仍是当帧此前绘制的画面；D24.02C 将其移到下一次实际绘制之后。
- 两次退出均出现 music-BATTLE.wav 被 Windows 文件锁占用以及临时目录清理警告，D24.02C 修复；LWJGL/JDK 25 兼容警告仍存在，不能当作已消除。真实键盘、声音听感、完整通关时长和难度、不同 DPI 仍待集中体验。

## D24.02C 音频资源释放修复（CI 与 Windows 实机回归 PASS）

核对 libGDX 1.14.2 [Wav.java](https://github.com/libgdx/libgdx/blob/1.14.2/backends/gdx-backend-lwjgl3/src/com/badlogic/gdx/backends/lwjgl3/audio/Wav.java) 与 [OpenALMusic.java](https://github.com/libgdx/libgdx/blob/1.14.2/backends/gdx-backend-lwjgl3/src/com/badlogic/gdx/backends/lwjgl3/audio/OpenALMusic.java)：Wav.Music 构造器打开输入流，reset() 关闭；OpenALMusic.stop() 在未取得 sourceID 时提前返回，dispose() 调用 stop()，因此未播放音乐可能保留 WAV 文件句柄，与实机 music-BATTLE.wav 日志吻合。改为 GeneratedWaveFile 提供可重复打开的 ByteArrayInputStream，保留 WAV 合成、流式播放/循环、音量及音频资源 dispose，不创建音频临时文件，不引入后端私有 API。测试所有生成音频内容不变、重复读取相互独立及总 PCM 小于 4 MiB。桌面 smoke 在实际下一帧截图，回执增加 desktop.audio.storage=memory，脚本拒绝旧清理警告；CI #192 和 2026-12-17 Windows RTX 3070 实机回归均通过，见下方最终证据。用户运行使用 PowerShell 7（pwsh），Windows PowerShell 5.1 无 BOM UTF-8 与 utf8NoBOM 不兼容；调用 pwsh -File 避免嵌套引号问题。不发布 RC2、不开发第二章。


D24.02C CI #192 / [49958586886 SUCCESS](https://github.com/valuetodays/rpg-next/actions/runs/49958586886)，基线 `b1e39e551f9a2cca941fd6c2003c85846a1ded33`：Build/test（含内存 WAV）、JAR/native 更新回退、中文路径自检 PASS；hosted Windows 两个实际窗口 BLOCKED_ENVIRONMENT。2026-12-17 用户 RTX 3070 实机回归已补齐，三项 desktop 检查 PASS，8 张 1280×720 截图、62 项原生文件哈希不变、无音频临时文件清理警告。D24.02C 工程回归 PASS，D24.03 完整玩家体验仍待用户反馈。

集中验收入口：关闭游戏，在仓库根目录进入 PowerShell 7（`pwsh -NoProfile -ExecutionPolicy Bypass`），fast-forward 拉取 main，执行 installDist、verify-native-content.ps1 -KeepImage，复制临时工程 app-image 到独立试玩目录（active chapter-01-v1），再执行 verify-desktop.ps1（会删除原测试镜像）。三项结果必须全部 PASS。备份用户目录 .rpg-next/saves 后启动保留的 RpgNext.exe，正常游玩第一章并完成一次手动存档、退出重启及读档；最后提供 desktop-evidence、native-content-evidence ZIP 和集中反馈。不上传个人存档，不生成 RC2。Windows PowerShell 5.1 不支持此脚本，使用 pwsh，避免跨版本嵌套引号。


D24.03 玩家试玩发现待定位问题：[Issue #1 — M05 旧仓房持续按住右方向键会中断，单步移动正常](https://github.com/valuetodays/rpg-next/issues/1)。用户确认发生时相关对话已结束、没有正在显示的对话；单步按下/松开右方向键正常，持续按住则在仓房内某处停止，重复单步仍可继续。当前只记录现象，不认定为碰撞或剧情输入锁问题，也未修改代码。后续用用户对应任务进度和 M05 Tiled 地图建立集成复现，记录停止前后 tile、held/pressed、移动请求结果、当前事件/锁及 collision；修复需同时覆盖连续 held、真实障碍和剧情锁结束行为。D24.03 暂不 PASS，完整试玩可在问题定位修复后继续。


D24.02C Windows 实机回归 PASS（2026-12-17，基线 bdb5c823bd76c9fe6e2d252d173bade4a47ec47，音频实现来自 CI #192）：用户上传 d24-final-evidence.zip，SHA-256 `1c55ac20008562b1e2f4b6d921ffc801fd58ef690b763b6b442ba7ca792b9078`，51 项。desktop results 三项 desktop-spaces、unicode-self-check、desktop-unicode 全 PASS；两套 desktop receipts 均 DESKTOP_SMOKE_PASS、外置 chapter-01-v1、Java 25.0.5.1、OpenALLwjgl3Audio、desktop.audio.storage=memory、isolated-roundtrip-cleaned、synthetic-key-actions、nonuniform。RTX 3070、1280×720、DPI 1.0，每个窗口 smoke 72 帧。28 个 stdout/stderr 日志中未出现 Audio cleanup 或 Audio directory cleanup；之前 music-BATTLE.wav 文件锁问题在本轮实机回归未再现。原生内容更新/激活/非法版本拒绝/回退均符合预期：NATIVE_CONTENT_UPDATE_ROLLBACK_PASS，11 个进程操作中 10 个 exit=0、非法 revision exit=2；更新前后 62 项 EXE/app 文件 SHA-256 完全相同。两安装路径各 4 张 PNG，8 张均有效且 1280×720。CI #193（[49971237432](https://github.com/valuetodays/rpg-next/actions/runs/49971237432)）文档提交回归 PASS。

边界：这份 ZIP 是工程 desktop smoke 证据，输入为 synthetic-key-actions，不证明真实物理键盘长按行为；ASSETS_READY 证明音频后端与资源初始化，不等于用户听感验收；截图是 M01 自动化窗口，不证明第一章完整通关。故 D24.02C 工程实机回归记 PASS；D24.03 完整玩家体验仍须以用户确认实际是否已通关及游玩反馈为准。M05 长按移动问题继续跟踪 [Issue #1](https://github.com/valuetodays/rpg-next/issues/1)，不得被本轮 smoke 误标为解决。


## D24.03 第一章主线完整通关（2026-12-17，用户确认）

用户确认已从第一章开场完整游玩至章节结尾，主线流程完成。主线玩家流程记为 PASS。用户本轮没有游玩支线任务，因此所有支线任务均为 NOT TESTED / 待单独验收；不得将主线通关等同于第一章全部内容（主线+支线）验收完成。

本次完整主线流程中记录的体验问题继续保留：
- [Issue #1 — M05 旧仓房持续按住右方向键会中断，单步移动正常](https://github.com/valuetodays/rpg-next/issues/1)：用户通过单步输入继续流程，问题本身仍未定位/修复，不能因为通关而关闭。
- [Issue #2 — M01 章节出口提示需明确区分许砚托付信与青岚门急信](https://github.com/valuetodays/rpg-next/issues/2)：剧情已能继续，急信通过 M02 的询问桌交互触发；出口提示和标记仍有文案/可理解性改进空间。

D24.03 当前验收边界：第一章主线完整通关 PASS；工程/桌面回归 PASS；支线内容未验收；Issue #1 移动长按问题未修复；Issue #2 文案与章节出口标记待完善。下一阶段先处理影响基础操作和剧情可理解性的已知问题，再制定支线逐项验收清单。正式人物美术仍属于独立后续阶段。


## D24.04 独立雨夜开场（新增回归范围）

- A09 序章时间线：M01 雨夜赶路 → 闪电/不具名黑影 → M02 客栈室内 →「次日清晨」。状态机测试覆盖时间边界、地图切换、雷声单次触发、室内雨声衰减及跳过。
- A10 状态隔离：序章期间 `GameSession` 保持 TITLE 且 runtime 为空；跳过与自然结束均只调用原 `session.newGame()`，进入原 `initialMap=M01`。desktop smoke 通过真实 StoryGame update 路径验证。
- A11 旧流程回归：标题、M01 探索、暂停、存档/读档、NPC/剧情/任务与旧存档路径不变；读取存档不播放序章。
- A12 音频：雷声 WAV 确定性与结构测试通过；音频不可用不得阻断开场或正式游戏。

本阶段自动化/CI 通过后，D24.04 仅记工程回归 PASS；序章实际视觉、节奏与听感留到 Windows 实机集中体验，不替代第一章最终产品验收。


D24.04 CI 结果：PR #3，CI #197 / [49982354016 SUCCESS](https://github.com/valuetodays/rpg-next/actions/runs/49982354016)。Build/test、内容包更新/回退、原生 EXE 更新/回退 PASS；Unicode headless self-check PASS。Hosted runner 的 WGL/OpenGL 不可用，desktop-spaces 与 desktop-unicode 窗口均为 BLOCKED_ENVIRONMENT；候选打包/实际 desktop smoke 未运行。D24.04 自动化工程回归 PASS，实际视觉/听感/用户体验仍待有 GPU 的 Windows 实机集中验收。


## D24.04 合并及用户实机验收（2026-12-17）

[PR #3](https://github.com/valuetodays/rpg-next/pull/3) 已合并至 main，代码基线 `f4a2ce3c248d30ad91537b568a6747d029b507cc`。[CI #197](https://github.com/valuetodays/rpg-next/actions/runs/49982354016)、[#198](https://github.com/valuetodays/rpg-next/actions/runs/49982867142) 及合并后 [#199](https://github.com/valuetodays/rpg-next/actions/runs/49983494093) 均 SUCCESS；构建测试、JAR/native 内容更新回退和 Unicode self-check PASS；hosted WGL 两路径窗口仍 BLOCKED_ENVIRONMENT。

用户实机反馈：雨夜赶路、雨滴/闪电/黑影/雨声/雷声、进入客栈、次日清晨自然衔接原 M01、Space 跳过、正式游戏移动/对话/菜单，6/7 项 PASS；旧存档从标题加载且不重播序章一项 NOT TESTED，没有报告失败项。合并前后 engine-core 与 engine-gdx/src/main/resources 下 82 个文件 Git blob SHA 一致，无新增、删除或修改；标题 L/A 仍直接调用原 load/restore，只有 Enter 创建 OpeningCinematic。代码核对不是旧存档实机验收，后者留到下次集中验证，无需用户单独重复操作。序章演出及原开场衔接验收通过，旧存档实机兼容验证未关闭；不声称全部验收完成。占位美术仍非正式资产。

后续按用户最新决定：Issue #1 M05 长按移动暂缓，等待其它地图观察，不修改移动引擎；优先 Issue #2 许砚/客栈老板剧情进度台词及章节出口可理解性，不改变现有开场和已通关主线条件；再整理支线集中验收，最后决定第一章冻结。不开发第二章、不打包 RC2。

## D24.06 支线专项验收（2026-12-17）

D24.05 PR #4 已合并，CI #205 / 50000195247 SUCCESS，main 合并提交 `5d74a8b42223323c42b3fe1eb39f3d409ec5c9bd`；合并 CI #206 / 50007156665 核查中。D24.06 以现有《纸鸢不归》为样本，在真实地图和 GameSession 中补足顺序、任务物品持有/交付、重复交互、稳定阶段磁盘读档、跨图、晚接任务及未完成支线正常结章的自动化测试。现有配置和引擎无需修改；新 CI 待核验，不将自动化等同于玩家验收。当前交接见 docs/design/d24-06-side-quest-acceptance.md。Issue #1 保持暂缓；Issue #2 的改动已合并，玩家新提示体验仍待集中验收。无第二章、无 RC2、尚不冻结。

## D24.07 引擎冻结前的内容独立性验证（2026-12-17）

D24.06 PR #5 / CI #207（50007610783）SUCCESS 已合并，main `2aeb25d0f5f638165e44a0a17f08ae357746cc9c`；合并 CI #208（50020450627）待核验。D24.07 新增仅在 JUnit 临时目录生成的外置内容扩展探针：新增第六张测试地图、NPC、对话、动画、任务物品、支线、普通药物、武学与学习链，安装/激活、实际交互、存档、回退均由现有引擎完成；不修改正式第一章或运行时代码，不是第二章内容。新 CI 待核验。真实窗口与玩家体验、旧档不重播序章、Issue #1 暂缓及 Issue #2 新文案体验仍待集中处置。详见 docs/design/d24-07-engine-readiness.md；不宣布冻结、不发布 RC2。

## D24.08 基础指令审查（2026-12-17）

PR #6 已合并至 main `ec3dadedfb673a6d8ef7d16a122e097f1e43a700`，CI #212 SUCCESS；合并 CI #213 本次查询 in_progress/尚无结论。已对照实际解析/调度/会话/存档代码建立 22 个可配置动作、5 个触发、3 个条件 token 与 24 项能力矩阵，区分已有/有限/缺失；P1 候选为普通物品收支、只读银两/背包条件、剧情经验，P2 按需求评估定量恢复/属性等；已有 Flag 驱动队伍不重复造指令。详见 docs/design/d24-08-instruction-audit.md。审查仅文档，详细语义尚未批准；D24.09 指令参考手册、D24.10 集中验收与冻结取代早期 D24.07 冻结安排。实机待验收项及 Issue #1 暂缓不变，不开发第二章、不发布 RC2。

## 2026-12-23 F02–F05 工程阶段验收记录

[F05 最终证据](../design/f05-integrated-regression.md)：PR #72/CI #362、main #363 SUCCESS；基线 f960d3a2，JDK/引擎自动化 362 项通过（两次报告均无失败/错误/跳过），16 种支线完成顺序，当前版本存档、三条待交任务隔离续接/回访、E05 六阶段、外置内容更新/回退通过。62 项 EXE/app 与 96 项生产 Java SHA-256 清单前后相同。正式包 v3；测试探针不是第二章。

工程验收此阶段 PASS；真实桌面窗口为 BLOCKED_ENVIRONMENT（托管 runner 无 WGL/OpenGL），Unicode self-check PASS。此前实机已确认的雨夜序章等证据保留，不能自动扩展到本轮新支线、领队或最终美术。正式人物、武学/剧情特效和成品体验仍待设计/制作及集中实机验收；Issue #1 暂缓，#2 和 #13 实际体验待核查。不得要求逐一手测 16 种顺序。历史开发档无需兼容，当前版本重启存读档仍是正式验收项。不发布 RC2、不宣布成品冻结、不制作第二章。

## 2026-12-23 实机集中反馈与后续验收

用户试玩后提出厨房经营/烧水演出、#75 队员同行入场、#76 药铺支线阻断、#77 交易点/药铺商品、#78 老人小屋及等待/回家、#79 银两反馈六组问题。详见 [F06–F09 统一实施及验收计划](../design/f06-f09-playtest-implementation-plan.md)。均待实际修复及对应验收；F06.01 仅隔离样板已合并。F05 362 项自动化 PASS 不等于此轮问题已解决。优先修复 #76，再按阶段核验，最终仍由用户统一实机确认，不要求逐阶段人工反复测试，不宣称成品冻结。
