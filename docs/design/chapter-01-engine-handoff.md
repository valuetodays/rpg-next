# 第一章引擎完善交接与后续实施计划

## 当前交接 · 2026-12-18

从 [OBJ-01 · 制作第二章无需修改 Java](obj-01-content-only-chapters.md) 恢复上下文。美术图片生成已暂停。下方为历史记录，后续研发顺序以 OBJ-01 和用户最新决定为准。

## 历史交接（D24.03）

- [CI #191](https://github.com/valuetodays/rpg-next/actions/runs/49948999977) SUCCESS；Unicode headless PASS、hosted WGL BLOCKED。用户实机证据 d24-evidence.zip 已核对，RTX 3070、JDK 25.0.5.1、1280×720、DPI 1.0、OpenAL，3/3 路径 PASS、8/8 PNG、62 项程序哈希相同、隔离存档恢复 PASS。具体证据及 SHA-256 见 [集中验收](../release/chapter-01-acceptance.md)。
- 两次退出均出现未播放 music-BATTLE.wav 文件锁，D24.02C 按 libGDX 1.14.2 源码修复为内存 WAV 流；修正 restored.png 在读档后下一实际渲染帧截图；CI #192 已通过 Build/test、JAR/native 回退及 Unicode 自检；hosted 窗口 BLOCKED_ENVIRONMENT。下一步用户集中实机回归与试玩，音频修复仍待实机验证。正式人物资源仍未制作，不发布 RC2、不开发第二章。

## 历史增量交接（D24.02B）

- D24.02A [CI #188 / 49946148027](https://github.com/valuetodays/rpg-next/actions/runs/49946148027)：构建及 headless 更新/回退通过；桌面 WGL 不可用、无截图；中文路径自检报找不到 java.dll。不要把 workflow 的 continue-on-error 绿色当桌面 PASS。D24.02B 添加 activeCodePage=UTF-8 manifest patch，并将无 WGL 明确记为 BLOCKED_ENVIRONMENT。中文路径自检 CI 通过后仍需真实 GPU 桌面验证。

- D24.02A 已实施真实 desktop smoke、隔离存档、GL 截图/状态证据和中文路径独立自检。最新 CI 须逐步骤检查 desktop（非阻塞），读取 desktop-evidence，不能以总体绿色替代真实窗口 PASS。若失败先定位环境/真实缺陷；不发布 RC2，不开发第二章。

- D23.03B 修复基线 `c1f19b615ede0cfe35cfe5dd0922b049829ad793`，[CI #185 / 49857536421 SUCCESS](https://github.com/valuetodays/rpg-next/actions/runs/49857536421)。原生 EXE 外置更新、明确拒绝、回退及程序哈希一致均通过；真实桌面 smoke 与发行 ZIP 未执行。D23 工程闭环。
- D24.01 已通过：测试基线 `836137873e03a417dc4f08d78b7e78b8cdeb45f6`，[CI #186 / 49858739556 SUCCESS](https://github.com/valuetodays/rpg-next/actions/runs/49858739556)。复用生产内容加载器运行四条主线等通关测试，新增已安装外置内容完整通关和结局存档；同 JAR 和原生 EXE 更新回退回归也成功。发行 ZIP 和实际 desktop smoke 跳过。**下一步 D24.02**，先核查实际 main HEAD/CI，隔离真实存档并取得窗口渲染、字体、输入、音频和中文路径证据。后续按 [D24 集中验收规范](../release/chapter-01-acceptance.md) 完成真实桌面工程证据及玩家体验。只修真实缺陷，不扩大引擎范围。全部人物仍为占位，不发布 RC2、不开发第二章。

## 历史增量交接（D23.03B）

- 已核验 D23.02B：[CI 49854173506](https://github.com/valuetodays/rpg-next/actions/runs/49854173506)；D23.03A 最新代码 `81448ab1187b1e945fd6338e86f0ec4b83a8a2bd`，[CI 49855373504 SUCCESS](https://github.com/valuetodays/rpg-next/actions/runs/49855373504)，同 JAR 外置更新/拒绝/回退、SHA-256、兼容存档验证通过。
- D23.03B 首次原生实验 [CI #184 FAILURE](https://github.com/valuetodays/rpg-next/actions/runs/49856142337)：正常更新成功，故意激活 missing 时未捕获异常与 Failed to launch JVM 后超时，尚未执行回退/最终哈希。已提交 headless 命令明确退出码 2 与诊断修复，下一步核查修复 CI；通过后进入 D24。未生成 RC2，未发布游戏 ZIP。真实桌面窗口及最终验收仍缺。
- 本节覆盖下方历史交接中的旧基线及下一步。必须先查询实际 main HEAD 和 CI，参阅 [外置内容包](external-content-pack.md) 与 PROGRESS.md。

## 1. 历史恢复点（D23.02A）

- 仓库：https://github.com/valuetodays/rpg-next
- 已验证代码基线：`72d0be46f11f4c9ba5922fabd5c0ab4abafcefa2`（D23.02A）。
- 最新代码 CI：[49852502545 / #179](https://github.com/valuetodays/rpg-next/actions/runs/49852502545)，completed / success。Build and test 与测试报告上传成功，Windows candidate packaging 与 actual desktop smoke 均 skipped。
- 本次交接只更新文档，故实际 main HEAD 可以晚于上述代码基线。新对话必须查询实际 main HEAD、提交及 CI；若失败先修复，不直接叠加新功能。
- **下一步 D23.02B：外置人物图片与动画帧。** 不重复已完成的 D17–D22、D23.01、D23.02A。

## 2. 已确认的产品及工程原则

第一章《青溪异闻》是完整可玩章节及通用 RPG 引擎验证基线。第二章及后续普通剧情应主要编辑地图、事件、动画、武学、技能、物品、人物和资源，不为每个剧情修改 Java；最终版本化外置内容与 EXE/Java 类分离。当前已经实现外置逻辑配置与地图图集加载，人物资源和完整发行布局仍待实施。该原则不禁止修复真实引擎缺陷。

Java 25 / Gradle 9.9.4 / libGDX 1.14.2 / LWJGL3 / Windows x64；engine-core 不依赖 libGDX，engine-gdx 负责表现、输入、音频。继续使用严格 UTF-8 properties 与 Tiled，不引入新脚本语言、ECS 或大型框架。Java if/else 统一多行大括号。

人物创作原则：每个人都在做自己认为最好的选择，行为来自自身认知、处境、责任、利益和性格；普通 NPC 与支线同样适用。主题包括命运、身不由己、责任、权衡、背叛、愧疚与救赎。

**全部现有人物图片都是临时占位资源。** 正式人物造型、四方向行走图、动作、头像、立绘等在专门人物设计阶段制作，不在当前阶段冻结外观。不开展第二章、不生成 RC2，除非用户另行要求。

AI 直接实施、编写测试、提交 main、核查 CI；不转交 Codex，不要求用户逐项验收小功能。用户只参与重大产品决策、真实阻塞和集中产品验收。不承诺后台工作。

## 3. 已通过的工程阶段

| 阶段 | 主要内容 | CI 证据 |
|---|---|---|
| D17 | NPC 优先级对话、默认重复对白 | [49824693190](https://github.com/valuetodays/rpg-next/actions/runs/49824693190) |
| D18 | Flag 控制人物生命周期、占用、存档 | [49825867435](https://github.com/valuetodays/rpg-next/actions/runs/49825867435) |
| D19 | FACE/MOVE/CONFIRM、独立金色章节出口、取消不消费 ONCE | [49826382708](https://github.com/valuetodays/rpg-next/actions/runs/49826382708) |
| D20 | 剧情物品、补偿托管、任务日志、COMMIT_FLAGS、存档迁移 | [49830186083](https://github.com/valuetodays/rpg-next/actions/runs/49830186083) |
| D21 | 正式剧本 V1.1、四种调查组合、临时演员、POSE/SHOW_PROP | [49835043250](https://github.com/valuetodays/rpg-next/actions/runs/49835043250) |
| D22.01–02 | 逻辑时间动画 clip、镜头跟随、雨天/昼夜环境 | [49838330552](https://github.com/valuetodays/rpg-next/actions/runs/49838330552) |
| D22.03.01 | 独立雨声音轨、室内衰减、静音 | [49842185451](https://github.com/valuetodays/rpg-next/actions/runs/49842185451) |
| D22.03.02 | S03 夜袭动画恢复，真实流程观察动画 | [49842962896](https://github.com/valuetodays/rpg-next/actions/runs/49842962896) |
| D22.03.03 | SCENE_TRANSFER/CONTINUATION 显式跨图接续 | [49843738414](https://github.com/valuetodays/rpg-next/actions/runs/49843738414) |
| D22.03.04 | 次日实际回访、入队及调查开放；修复六芒星分类 | [49847022881](https://github.com/valuetodays/rpg-next/actions/runs/49847022881) |
| D22.03.05 | 确认离村、真实格移、停雨、FOCUS_TILE、fromAction、结尾 | [49850997331](https://github.com/valuetodays/rpg-next/actions/runs/49850997331) |
| D23.01 | 外置目录/清单/导出/校验/地图路径 | [49851749697](https://github.com/valuetodays/rpg-next/actions/runs/49851749697) |
| D23.02A | 实际 Tiled TSJ/PNG 图集、资源校验、GPU 渲染接入 | [49852502545](https://github.com/valuetodays/rpg-next/actions/runs/49852502545) |

上述 CI 均为已观测的成功记录。历史失败和修正详见 PROGRESS.md，不能抹去。五张 Tiled 地图、八处普通六芒星和一处独立章节结束标记已建立；镜头不是整图显示。真实 GameSession.update 流程测试覆盖四种战前旁证组合、战斗失败、存档、支线、交易装备、回访及离村取消。自动化通过不代表完整真实桌面或美术验收。

S03 的动画曾因测试推进次数不足而隔离，已恢复；S04 回访完成才入队且不自动取得药铺旁证；SCENE_TRANSFER 不生成地面传送标记；S09 在现有 M01 边缘收束，不进入第二章地图。

## 4. 当前外置内容实现

正式规范：[external-content-pack.md](external-content-pack.md)。

- 清单 `engine-gdx/src/main/resources/content-pack.properties`，format=1 / engineApi=1 / packId=rpg-next / revision；base/chapter/art、maps/map.ID、assets。启动选择一份内容源，不混入 JAR 文件。严格检查版本、路径、引用、资源存在及新游戏边界。
- `StoryContentBundle` 负责清单、Source、导出和验证；`ChapterOneTiledMaps` 从清单读取地图；`StoryGame` 使用同一 bundle 进行正常启动和 headless check。
- `TiledAtlasAssets` 解析 TMJ→TSJ→PNG，验证根目录边界、声明、图集尺寸、GID、PNG 完整解码，缓存验证后字节。`TiledAtlasArt` 用这些字节创建共享 GPU 纹理、按格生成 TextureRegion、退出释放。正常游戏使用真实 PNG；旧诊断预览仍是程序色块。当前仅支持规则单图集/地图、方格、无 margin/spacing、无特殊 tile 元数据或翻转 GID。
- `--export-content=PATH`：导出到不存在的新目录；`--content-dir=PATH`：使用完整外置目录；省略时使用内置默认。关闭后更新并重启，不支持热加载。
- 现有 `StoryArtPlan` 是角色 ID 到 Role 的映射；`StoryArt` 仍按 Role/Direction/frame 生成临时图片，POSE 使用变换，尚未接入外置人物图片。合成音频也未全面外置。发行包布局还未修改。

## 5. 后续研发顺序

### D23.02B — 人物外置图像及动画帧

先阅读真实 StoryArtPlan、StoryArt、StoryGame、SceneAnimation、EventDefinition、StoryContentBundle、TiledAtlasAssets 和相关测试。核对地图、战斗、人物菜单、临时演员的所有绘制入口。最小可验证增量应：

- 分离稳定人物 ID、资源 ID、方向/帧及姿态映射；可以共享临时模板，同时支持单独替换沈舟、柳清禾等任一人物而不影响同 Role 的其他人物。
- 支持外置 PNG 的方向/帧矩形及必要姿态资源引用，保持现有脚底锚点、两格高临时规格、逻辑动画时间、碰撞与存档独立。明确缺少可选姿态与必需帧的处理，不将临时造型作为最终规格。
- 复用单一 Source、manifest assets、PNG 校验与生命周期约束；缺失/无效文件及越界帧在启动阶段拒绝。验证源数据确实进入绘制路径、替换某人物不影响其他角色，且不改变游戏逻辑。默认内容可运行、旧测试保留。
- 仅做临时占位图片与资源加载能力，不制作正式角色美术。代码、测试、文档一起提交，检查 CI。

### D23.03 — 独立发行与版本回退

引擎与 game-content 独立发布布局；关闭游戏后替换内容并重启，明确版本兼容、错误诊断、完整性验证、发布及回退。验证同一 Java 二进制加载两版内容而不重新编译，错误版本拒绝，稳定 ID 与旧存档兼容。不要为热加载扩大范围，不发布 RC2。

### D24 — 第一章集中验收

自动化完整流程、桌面实际渲染/操作/声音、独立内容更新验证、存档及失败恢复。把尚缺真实桌面证据的各项统一验收；CI 不是最终视觉与用户接受证据。后续专门人物/美术制作与第一章工程验收区分。

## 6. 恢复工作必须读取

- [AGENTS.md](../../AGENTS.md)、[README.md](../../README.md)、[PROGRESS.md](../PROGRESS.md)、[设计总纲](README.md)。
- [外置内容包](external-content-pack.md)、[人物美术制作政策](character-art-production-policy.md)、[第一章剧情实现](chapter-01-script-implementation.md)、[剧情演出指令](scene-actions.md)、[连续场景](scene-continuation.md)、[任务日志](story-journal.md)。
- [正式剧本 V1.1](first-installment-chapter-01-script-v1.md)、[人物创作总原则](character-creation-principles.md)、[剧本审查](first-installment-chapter-01-script-review.md)、[人物名册](first-installment-chapter-01-character-registry.md)、[因果时间线](first-installment-chapter-01-causal-timeline.md)、[调查流程](first-installment-chapter-01-player-investigation.md)、[地图布局](first-installment-chapter-01-map-layout.md)、[Tiled Blockout](first-installment-chapter-01-tiled-blockout-v0.1.md)、[NPC 对话](npc-dialogue-dispatch.md)、[NPC 生命周期](npc-lifecycle.md)。

恢复顺序：查询实际 main HEAD 和 CI → 读取以上文档及实际代码 → 核对最小增量及验收条件 → 直接实施并提交 → 检查真实 CI → 更新证据。若 CI 尚未完成如实说明，若失败先修复。不重复历史已完成任务。

本次仅文档交接，不修改 Java、剧情、地图或美术，不创建 RC2 或第二章内容。

- CI #189 首轮因 patch 脚本要求不存在的 runtime/bin/java.exe 而失败；主 RpgNext.exe manifest 已成功 patch。已修复可选文件处理，下一轮验证中文路径和 WGL blocked 分类。


- D24.02B CI #190 [49948394233 SUCCESS](https://github.com/valuetodays/rpg-next/actions/runs/49948394233)：UTF-8 manifest patch、headless native update/rollback 通过；该 run 的 workflow 未包含 D24 desktop step，故中文路径与窗口未测。已恢复 D24.02A 桌面运行逻辑、截图/存档隔离、WGL blocked 分类及 CI step，下一轮确认 Unicode self-check；真实桌面仍须有 GPU 的 Windows 设备。


D24.03 玩家试玩发现待定位问题：[Issue #1 — M05 旧仓房持续按住右方向键会中断，单步移动正常](https://github.com/valuetodays/rpg-next/issues/1)。用户确认发生时相关对话已结束、没有正在显示的对话；单步按下/松开右方向键正常，持续按住则在仓房内某处停止，重复单步仍可继续。当前只记录现象，不认定为碰撞或剧情输入锁问题，也未修改代码。后续用用户对应任务进度和 M05 Tiled 地图建立集成复现，记录停止前后 tile、held/pressed、移动请求结果、当前事件/锁及 collision；修复需同时覆盖连续 held、真实障碍和剧情锁结束行为。D24.03 暂不 PASS，完整试玩可在问题定位修复后继续。


D24.02C Windows 实机回归 PASS（2026-12-17，基线 bdb5c823bd76c9fe6e2d252d173bade4a47ec47，音频实现来自 CI #192）：用户上传 d24-final-evidence.zip，SHA-256 `1c55ac20008562b1e2f4b6d921ffc801fd58ef690b763b6b442ba7ca792b9078`，51 项。desktop results 三项 desktop-spaces、unicode-self-check、desktop-unicode 全 PASS；两套 desktop receipts 均 DESKTOP_SMOKE_PASS、外置 chapter-01-v1、Java 25.0.5.1、OpenALLwjgl3Audio、desktop.audio.storage=memory、isolated-roundtrip-cleaned、synthetic-key-actions、nonuniform。RTX 3070、1280×720、DPI 1.0，每个窗口 smoke 72 帧。28 个 stdout/stderr 日志中未出现 Audio cleanup 或 Audio directory cleanup；之前 music-BATTLE.wav 文件锁问题在本轮实机回归未再现。原生内容更新/激活/非法版本拒绝/回退均符合预期：NATIVE_CONTENT_UPDATE_ROLLBACK_PASS，11 个进程操作中 10 个 exit=0、非法 revision exit=2；更新前后 62 项 EXE/app 文件 SHA-256 完全相同。两安装路径各 4 张 PNG，8 张均有效且 1280×720。CI #193（[49971237432](https://github.com/valuetodays/rpg-next/actions/runs/49971237432)）文档提交回归 PASS。

边界：这份 ZIP 是工程 desktop smoke 证据，输入为 synthetic-key-actions，不证明真实物理键盘长按行为；ASSETS_READY 证明音频后端与资源初始化，不等于用户听感验收；截图是 M01 自动化窗口，不证明第一章完整通关。故 D24.02C 工程实机回归记 PASS；D24.03 完整玩家体验仍须以用户确认实际是否已通关及游玩反馈为准。M05 长按移动问题继续跟踪 [Issue #1](https://github.com/valuetodays/rpg-next/issues/1)，不得被本轮 smoke 误标为解决。


## D24.03 第一章主线完整通关（2026-12-17，用户确认）

用户确认已从第一章开场完整游玩至章节结尾，主线流程完成。主线玩家流程记为 PASS。用户本轮没有游玩支线任务，因此所有支线任务均为 NOT TESTED / 待单独验收；不得将主线通关等同于第一章全部内容（主线+支线）验收完成。

本次完整主线流程中记录的体验问题继续保留：
- [Issue #1 — M05 旧仓房持续按住右方向键会中断，单步移动正常](https://github.com/valuetodays/rpg-next/issues/1)：用户通过单步输入继续流程，问题本身仍未定位/修复，不能因为通关而关闭。
- [Issue #2 — M01 章节出口提示需明确区分许砚托付信与青岚门急信](https://github.com/valuetodays/rpg-next/issues/2)：剧情已能继续，急信通过 M02 的询问桌交互触发；出口提示和标记仍有文案/可理解性改进空间。

D24.03 当前验收边界：第一章主线完整通关 PASS；工程/桌面回归 PASS；支线内容未验收；Issue #1 移动长按问题未修复；Issue #2 文案与章节出口标记待完善。下一阶段先处理影响基础操作和剧情可理解性的已知问题，再制定支线逐项验收清单。正式人物美术仍属于独立后续阶段。


## D24.04 当前续接：独立雨夜开场序章

用户已批准在标题界面新游戏之前增加约 12 秒的雨夜序章。正式规范见 [opening-cinematic.md](opening-cinematic.md)。核心约束：序章仅属 engine-gdx 表现层；不创建/修改 GameSession runtime、Flag、任务、背包、人物状态或存档；完成/跳过后调用原 `session.newGame()`；M01 原开场必须保持不变。使用独立相机，复用 M01/M02 Tiled 地图、现有雨夜表现与占位角色，增加雷声 cue。实现后必须跑状态机/音频单元测试、desktop smoke 开场隔离断言和 CI；不得把自动化证据误称为真实视觉/听感验收。


D24.04 当前实现证据（PR #3）：分支 `codex/d24-04-opening-cinematic`，head `09678ac434faddf271f183b19aedf723e2841ee0`。CI #197 / [49982354016 SUCCESS](https://github.com/valuetodays/rpg-next/actions/runs/49982354016)：clean test build、内容包更新/回退、原生 EXE 更新/回退 PASS；Unicode 路径 headless self-check PASS。Hosted Windows runner 无 WGL/OpenGL 驱动，desktop-spaces 与 desktop-unicode 窗口证据均 BLOCKED_ENVIRONMENT；workflow_dispatch 候选打包/实际 desktop smoke 未执行。自动化工程回归通过，但新序章真实视觉、动画节奏、实际音效听感尚未验证。PR 尚未合并，main 未改变。


## D24.04 合并及用户实机验收（2026-12-17）

[PR #3](https://github.com/valuetodays/rpg-next/pull/3) 已合并至 main，代码基线 `f4a2ce3c248d30ad91537b568a6747d029b507cc`。[CI #197](https://github.com/valuetodays/rpg-next/actions/runs/49982354016)、[#198](https://github.com/valuetodays/rpg-next/actions/runs/49982867142) 及合并后 [#199](https://github.com/valuetodays/rpg-next/actions/runs/49983494093) 均 SUCCESS；构建测试、JAR/native 内容更新回退和 Unicode self-check PASS；hosted WGL 两路径窗口仍 BLOCKED_ENVIRONMENT。

用户实机反馈：雨夜赶路、雨滴/闪电/黑影/雨声/雷声、进入客栈、次日清晨自然衔接原 M01、Space 跳过、正式游戏移动/对话/菜单，6/7 项 PASS；旧存档从标题加载且不重播序章一项 NOT TESTED，没有报告失败项。合并前后 engine-core 与 engine-gdx/src/main/resources 下 82 个文件 Git blob SHA 一致，无新增、删除或修改；标题 L/A 仍直接调用原 load/restore，只有 Enter 创建 OpeningCinematic。代码核对不是旧存档实机验收，后者留到下次集中验证，无需用户单独重复操作。序章演出及原开场衔接验收通过，旧存档实机兼容验证未关闭；不声称全部验收完成。占位美术仍非正式资产。

后续按用户最新决定：Issue #1 M05 长按移动暂缓，等待其它地图观察，不修改移动引擎；优先 Issue #2 许砚/客栈老板剧情进度台词及章节出口可理解性，不改变现有开场和已通关主线条件；再整理支线集中验收，最后决定第一章冻结。不开发第二章、不打包 RC2。


## 历史交接（D24.05）

详见 [D24.05 剧情体验完善与收尾](d24-05-dialogue-and-exit-handoff.md)。此处保留当时的任务范围与测试条件。
