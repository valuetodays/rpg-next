# D26.09C · 第一章隔离美术验收（C1 静态复核与 C2/C3 实机准备）

2026-12-26。用户授权继续隔离研发。实际 main `00465bef6dc5e6a5c8a457dd7ea535f59b8da08d`，[PR #208](https://github.com/valuetodays/rpg-next/pull/208) / Main CI #628 DOCS SUCCESS，正式 chapter-01-classified-v22，工程 FULL #588 实际 575/575（265 core、310 gdx），本轮未重跑 FULL。基线 [D26.09B3](d26-09b3-chapter-art.md)；本阶段不更改 Java、正式资源/存档、CI、Ruleset 或反馈 Issue，不推进 F10.12、第二章、RC2、正式迁移，不修改用户本地目录。

## 1. C1 实际独立静态复核：PASS

从独立文件库重新取原 B3 两 ZIP（非重建），对照正式 B3 全部清单、当前 main 的 v22 Git blob、各 ZIP manifest。CRC、路径边界、重复路径、文件集合、字节长度和 SHA-256 全部确认。

| 原始归档 | 文件数 | 字节 | SHA-256 |
| --- | ---: | ---: | --- |
| rpg-next-art-D26.09B3-isolated-content.zip | 73 | 2866910 | `14b40b126616ddd0697239fff24e34cb80875a160614e4d97326470732e35815` |
| rpg-next-art-D26.09B3-character-enemy-icons.zip | 193 | 21323096 | `57428ee6505c6a3dc7631e47848d58c80e8f71f9d34a019ad1244e2a82901189` |

- 候选 70 内容文件（50 PNG），与 B3 正式清单全部一致；美术 193 文件（156 PNG、30 GIF、7其他），全部与 B3 哈希一致。PNG/GIF 全帧可解码，候选 50 图、独立美术 269 图/帧（156 PNG+113 GIF 帧）。共 263 条正式文件哈希。候选 manifest SHA `cff57cbb44c00073b1f9d194c6054ea12e6ef3566278103efc304ea2ebed78d9`。
- 当前 main 正式 v22 的 20/20 Git blob 与原本地基线一致； B3 内 9/20 原文件字节不变，11文件差异仅 manifest、story-art 扩展、5句 SAY 的10新增肖像属性和8 TMJ 引用。4288 原章配置属性值全部一致；8地图 TSJ source 逆替换后逐字节还原，地图尺寸/GID/图层/碰撞/传送/事件/演员坐标保持（M01、02、03、04、05、07、08、09）。M05 四种准备条件及 chapter_hired 关联不变。
- 9张 walk atlas，108独立32×64帧，11明确 actorSprite 绑定（含2敌方战斗别名）；所有帧脚底 exclusive y=63。5 battle atlas 共49有效64×96帧（char_a/b/d各11，chapter_club/shortknife各8）；32静态图片，规则9/9、账本7/7、4/4技能、12效果帧。以上为文件/切片/引用静态验证，不证明运行时渲染/实际动作体验。
- 已知视觉债务：陆衡和棍棒相对偏矮、正背步态镜像、旧占位NPC/其他敌方、16 GID重复和缺过渡、多格建筑/独立地图道具均保持原边界。尺寸契约不变。

## 2. B3 预览勘误与非覆盖修正

原B3记录20行走/13战斗 GIF 为应生产数量，实际同目录三个 DOWN 名称碰撞，原 ZIP 只有19行走、11战斗 GIF，仍为193文件。char_d-DOWN.gif 存活为 battle（walk 缺失）；club-DOWN.gif 与 shortknife-DOWN.gif 存活为 walk（battle 缺失）。108行走/49战斗运行帧及实际候选未损失。用原不变 B3 PNG 图集按既定 4×最近邻、步态 0/1/0/2 及倒地预览两帧重新导出三份缺项；将三个存活 GIF 原字节另名复制。CRC、尺寸、帧、时长、循环校验通过；不重写/覆盖历史ZIP、不改游戏内容，六文件仅在 C 验收包 preview-corrections。恢复预览覆盖为20/13，不宣称 B3 原 ZIP 有33个。

| 文件 | 尺寸/帧 | 时长ms/帧 | 字节 | 来源 | SHA-256 |
| --- | --- | ---: | ---: | --- | --- |
| `char_d-walk-DOWN.gif` | 128×256 / 4 | 140 | 30342 | 原图集重新导出 | `22d5567a4a600399a17ecc7021b0fe675bf593a9259cf4fb73b837ac43558c88` |
| `char_d-battle-DOWN.gif` | 256×384 / 2 | 180 | 15336 | 原字节拷贝 | `53f4e76a849ef2a44c65ce2081a7c4b9782376b493833c27aff4f70d7b8b7e4b` |
| `club-walk-DOWN.gif` | 128×256 / 4 | 140 | 23745 | 原字节拷贝 | `2ce56e40fd8b1c22d4db3e8fa51359ceed9324336403ee155a8bdd54d09b9ff4` |
| `club-battle-DOWN.gif` | 256×384 / 2 | 180 | 18860 | 原图集重新导出 | `cb00c269608a7c66c5d7c8ccdfca6c128ec986bedd18312bba83bfcd7d4ff6be` |
| `shortknife-walk-DOWN.gif` | 128×256 / 4 | 140 | 27002 | 原字节拷贝 | `e86d54153790e964f9271ca6ff3ee50b6a9e7abf24d50e6caf1cfc5913b5dd71` |
| `shortknife-battle-DOWN.gif` | 256×384 / 2 | 180 | 17326 | 原图集重新导出 | `abcfcf2b4b6e5e536ec7506955a2778015c6046c90485e5991654d738074acde` |

## 3. C2 Windows 自动化实机：PASS（2026-12-26）

此前验收准备只做源审（PR #209 / PR CI #629 / Main CI #630 DOCS SUCCESS），现已收到用户在真实 Windows 本机执行的验收证据。**实际执行 SHA `65b69839c520404732c72132a437c57bdc520d7d`**，脚本识别的 B3 基线 SHA `00465bef6dc5e6a5c8a457dd7ea535f59b8da08d`，两者仅有 PR #209 的5份Markdown变化；不把 DOCS CI 或历史 FULL 当本次证据。

- 2026-12-26 15:04:40.396–15:05:12.081 +08:00，31.683s，`AUTOMATED_PASS_MANUAL_PENDING`，failure 空；Windows x64、Temurin JDK 25.0.2+10 LTS、PowerShell 7、Gradle 9.9.4，installDist 10任务全部执行、BUILD SUCCESSFUL in 15s。
- 实际上传原始归档 `d26-09c-20261226T070440398Z-11ea55a9.zip`，653206 bytes / 43文件 / 解压总704503 bytes，SHA-256 `260b6fc1521abfa9be5ca2131274c29f1e9cfe24c9f923cd4386bab7d3fc8001`，与控制台一致；独立文件库保存原ZIP，CRC、43项文件集合/实际内容核对完成。ZIP 仅包含证据，不含隔离运行目录或个人存档，不提交Git。
- 沿用 Lwjgl3Launcher / StoryContentBundle / ContentInstallation / StoryGame，所有加载走真实已有入口，无新增引擎接口。独立 user.home/content-home；依据 results.json/控制台/各阶段日志、receipt及哈希树交叉核对，未在云端另跑 Windows。

| 门禁 | 实际证据 | 状态 |
| --- | --- | --- |
| preflight/build | 候选 manifest SHA 与正式一致；70文件；干净工作区、真实 JDK25、installDist 10/10 | PASS |
| packaged/direct | 01 bundled v22、02 external B3 两份 SELF_CHECK_PASS，rev/source/java 正确，exit 0 | PASS |
| initialize | 03 CONTENT_INIT_PASS v22；04 external v22 SELF_CHECK_PASS，20文件 | PASS |
| negative missing | 05 exit 2，NoSuchFileException: icons/tonic.png，CONTENT_COMMAND_FAILED，stdout空，无成功receipt；脚本验明 v22 指针/文件不受影响 | PASS |
| negative wrong size | 06 exit 2，PNG dimensions or format mismatch: icons/tonic.png，CONTENT_COMMAND_FAILED，stdout空，无成功receipt；脚本验明拒绝后旧版仍在且未遗留 staging 版本 | PASS |
| install/activate | 07 CONTENT_INSTALL_PASS B3（先安装不激活），08 CONTENT_ACTIVATE_PASS B3，09 external B3 SELF_CHECK_PASS；均 exit 0，脚本验证70文件与先前 v22 指针 | PASS |
| GPU smoke | 10 exit 0，DESKTOP_SMOKE_PASS external B3；真实 LWJGL3/Intel(R) Iris(R) Xe Graphics，M01/72 frames、1280×720、dpiScale=2.0、ASSETS_READY:OpenALLwjgl3Audio、memory/synthetic-key-actions/isolated-roundtrip-cleaned/nonuniform | PASS |
| rollback/integrity | 11 CONTENT_ACTIVATE_PASS v22、12 external v22 SELF_CHECK_PASS，exit 0；脚本确认 pointer、候选/JAR/工作区/HEAD，前后文件 SHA 一致（见下表） | PASS |

12条实际进程调用皆符合预期 exit（10个0、2个拒绝2）；另 build、preflight 和 integrity_after 全 PASS。实际脚本阶段字段 preflight/build/packaged_v22/direct_b3/initialize_v22/negative_missing/negative_wrong_size/install_b3/activate_b3/desktop_smoke/rollback_v22/integrity_after 中列出的12项全PASS，manual_play 独立 NOT_TESTED。未运行575项JUnit；该工程历史 FULL #588 基线仍不变。

### 3.1 完整性独立复核

不只查看 PASS：逐条重新解析证据 SHA-256 清单、检查路径唯一、最近两树原始清单字节相等；再从原 B3 ZIP 与已核实的 Git blob 基线重算外部候选与正式文件 SHA-256。

| 清单 | 记录数 | before/after 字节 | 清单原始字节 SHA-256（双方相同） | 独立对照 |
| --- | ---: | --- | --- | --- |
| candidate | 70 | 相同 | `6eb6cb0a50e42f76abbe73bad986369e18f582519d0f7ce4346c8acf8e35c696` | 与原 B3 ZIP 70/70 SHA 一致 |
| jars | 59 | 相同 | `c754fb11419c4ae15f2ce5a6d7006b98708dc7edbe2dac9622e188933b87bed6` | 仅证明本次构建产物 before/after 不变；不含JAR本体 |
| v22-installed | 20 | 相同 | `523a9526e86c0e3f19066866152aa30632ef8c7061296c4b0762da7f9e67306f` | 与重算原20 Git blob SHA-256 全一致 |

manifest SHA `cff57cbb44c00073b1f9d194c6054ea12e6ef3566278103efc304ea2ebed78d9` 核对原归档一致。安装中指针与坏样本清理为脚本断言，ZIP不含运行目录/active.txt 原始副本。证据没有泄露隔离存档，也没有用户实际按键试玩。

### 3.2 真实截图核对（C2，非 C3）

4张1280×720 RGBA PNG 均完整可解码且非均匀画面，逐一实际查看；未替换、未放大、未重绘。原始截图仅在证据 ZIP 内。

| 文件 | 字节 | SHA-256 | 观察 |
| --- | ---: | --- | --- |
| screenshots/title.png | 49084 | `1164f211c10683be9add11677c0feb4709a24baa04f484e5f24d6644b407ab49` | 山雨初来标题、开始/读取存档/退出/声音提示可见 |
| screenshots/exploration.png | 259000 | `d1764188b5be7792e5f680e2b2d478cfeb19d22dfab44c0fe397fdaedc9607fb` | M01 青溪村、实际新沈舟与修补渔网NPC、新草地/道路/屋顶图集、下雨/药铺传送标记、原提示可见 |
| screenshots/menu.png | 103488 | `bd49fd38fc1768caf6066c869f7ec70d64c22d9d9f35d21f54309488f1636ea6` | 暂停菜单人物/物品/设置/存档/退出可见 |
| screenshots/restored.png | 253510 | `7a9ebadc35f57dc52c44d0320b409bd282f39083008c67c1483e9233f0bd066f` | 恢复探索画面、角色位置/状态提示一致，可见雨效与传送标记 |

观察到的视觉债务（仅截图证实，待玩家确认，不修改引擎/正式资源）：
1. M01 下方“搬运…/修补渔网的人/卸货商贩”标签拥挤叠加，dpiScale=2.0 的文字对人物比例偏大、沈舟头顶标签接近头部。记录为 UI/标签布局待分析，不凭截图判定由新美术引起。
2. 新沈舟与修补渔网NPC已实际显示，和未替换的爱玩小孩子/梁婶/商贩等临时占位人物的比例与画法差异明显；草地、道路与屋顶重复纹理可见（16 GID历史约束）。不擅自批量替换身份，不改变32×64/32×32尺寸。
3. 标题与暂停菜单仍为现有简约UI；不制作或替换UI。实际四向步态、动态遮挡、其他7地图、战斗图标与特效、入队对白切换等不在本轮截图证明范围。C3 全部 NOT_TESTED。

### 3.3 前置失败及兼容性余项

前两轮用户控制台记录：第一次 0.113s，预检发现未跟踪 .openidea/ 与 engine-core/bin/，故主动终止；第二次 29.2s，实际12条调用均符合预期，最终 git status 发现新增 engine-gdx/bin/、launcher-desktop/bin/，故 integrity_after FAIL。用户确认 bin 目录内为 OpenIDEA 编译 class 文件，采用本地 `.git/info/exclude` 精确排除 `/.openidea/`、`/engine-core/bin/`、`/engine-gdx/bin/`、`/launcher-desktop/bin/`。没有修改正式 .gitignore、没有重置、没有强删、没有新建 worktree；第三次与工程干净门禁均通过。前两次仅依据用户贴出的控制台，不声称已收到其 ZIP。未来共享排除规则若需入库，另按授权及正常CI办理，不影响本轮基线。

实际 Gradle 提示弃用特性未来 Gradle 10 不兼容；6份 self-check/desktop stderr 中有 LWJGL 3.3.3 的 sun.misc.Unsafe::objectFieldOffset 弃用，以及 ThreadLocalUtil Unsupported JNI version detected 警告。本次未发生退出错误或渲染失败，不忽略潜在兼容性风险，后续引擎/依赖升级需单独验证；不改变本次 C2 PASS，不升级依赖、不关闭Issue。

工具包既有 `-HeadlessOnly` 不证明GPU；`-Visual` 在自动测试后以独立 user.home 启动B3新游戏。rollback 只在隔离 content home，构建正常写 Gradle 非跟踪产物，不改正式 active.txt/跟踪内容/个人保存资料。此次脚本已在 Windows 真正执行，云端不冒充执行者。

## 4. C3 人工实机：试玩已结束，存在反馈（2026-12-26）

**最新状态：PLAYTEST_COMPLETED_WITH_FINDINGS。** 用户明确结束调试小屋与本轮第一章试玩，报告 C3-01～17，详见 [C3 完整反馈及地图视觉规范](d26-09c3-playtest-feedback.md)。用户认可战斗攻击/受击动画表现，但仍需放大人物及重排布局。未提交实填22项 CSV，不将未逐项确认的路线、音效/存读档、旧 F10 功能等填 PASS。C3 未达到正式迁移条件，反馈保持开放；仅记录文档，等待明确恢复研发。

以下保留 C3 开始前的原验收计划及初始状态，作为后续复验依据。

已准备的独立 CSV 22项（保持原始文件，不需重新下载工具包），包含8地图进出/碰撞与遮挡、主角步态/领队、回访入队前后和5 SAY、仓房四真实条件分支（分别从真实剧情进入，不改存档/规则）、短刀棍棒战斗、规则物品/剧情账本/可达技能、隔离新档存读、章尾、风格、原音效。建议玩家分批，不要求一次30–60分钟或重复四分支：第一批10–15分钟（M01→M03、M02，观察主角/NPC、地图/字号和交互），从同一隔离新游戏继续回访入队、旧仓房实战和余下地图，最后独立档补分支/图标/存读；依据实际可达性逐项填写CSV。C2真实截图发现的标签重叠、混合风格和重复图块纳入 C-STYLE/C-M01 记录，不扩大门禁。未能走到的项目留 NOT_TESTED，现有第一章不可达的陆衡/破阵枪留 DEFERRED_UNREACHABLE；不得为测试添加正式入队剧情。真实画面按 [F10集中过往矩阵](f10-consolidated-playtest-regression.md) 另行核对。本包人工清单是聚焦美术门禁，不能代替 F10.11D 全矩阵。实际用户试玩、视觉通过和正式迁移必须独立记录；所有原反馈 Issue 保持开放。

## 5. 外部交付

`rpg-next-art-D26.09C-acceptance-kit.zip`（121821 bytes、13文件、CRC/逐文件 SHA-256通过，已保存独立文件库），SHA-256 `c610dcc0263ac435a476b9fc328a3cecba45b7db2e5247887bad685ffe11691b`。根目录 rpg-next-art-D26.09C-acceptance-kit；解压至 rpg-next-art/acceptance，不覆盖 B0/B1/B2/B3，不放入游戏仓库。原 B3 内容候选仍位于 integration-candidates/chapter-01-art-d26-09b3。脚本及资料仅外置，本 PR 仅 Markdown。文件清单（kit-manifest-sha256.json 含以下12项，不含自身）：

| 相对路径 | 字节 | SHA-256 |
| --- | ---: | --- |
| `README.txt` | 2948 | `fa342575def233021849da69a5c533c75d126e3e2ecd17c748dcf53f3b4158cd` |
| `Verify-D26.09C.ps1` | 19349 | `89f1d2ff4913911b599069544780b856c8c6f03ebdfa379b089709ca837a679d` |
| `manual-acceptance-checklist.csv` | 4189 | `87bcf0c69bab0666cbec2e6c5b731bac7e50be4702d2016601999c4753a1a050` |
| `preview-corrections/README.txt` | 277 | `e3242267a632df79d81ffe8bec322c5f0c116d83b336a5a41fbe287597833b36` |
| `preview-corrections/char_d-battle-DOWN.gif` | 15336 | `53f4e76a849ef2a44c65ce2081a7c4b9782376b493833c27aff4f70d7b8b7e4b` |
| `preview-corrections/char_d-walk-DOWN.gif` | 30342 | `22d5567a4a600399a17ecc7021b0fe675bf593a9259cf4fb73b837ac43558c88` |
| `preview-corrections/club-battle-DOWN.gif` | 18860 | `cb00c269608a7c66c5d7c8ccdfca6c128ec986bedd18312bba83bfcd7d4ff6be` |
| `preview-corrections/club-walk-DOWN.gif` | 23745 | `2ce56e40fd8b1c22d4db3e8fa51359ceed9324336403ee155a8bdd54d09b9ff4` |
| `preview-corrections/shortknife-battle-DOWN.gif` | 17326 | `abcfcf2b4b6e5e536ec7506955a2778015c6046c90485e5991654d738074acde` |
| `preview-corrections/shortknife-walk-DOWN.gif` | 27002 | `e86d54153790e964f9271ca6ff3ee50b6a9e7abf24d50e6caf1cfc5913b5dd71` |
| `preview-corrections.json` | 1780 | `bf700f24af2f9db23e04c1ef985886740c8b538c718e4623fa641bdc076c2f85` |
| `static-audit-result.json` | 4007 | `6a71cc9633cdc4ffc89a510dfbda7729aeb3793773ab1192b34c1d69e5292ec3` |

Windows Git Bash（路径按实际机器调整）：

```bash
pwsh -NoProfile -File "D:/ws/git-github/rpg-next-art/acceptance/rpg-next-art-D26.09C-acceptance-kit/Verify-D26.09C.ps1" -Repo "D:/ws/git-github/rpg-next" -CandidateDir "D:/ws/git-github/rpg-next-art/integration-candidates/chapter-01-art-d26-09b3"
```

缓存齐全预计1–4分钟，冷缓存更久，GPU数十秒；需要人工试玩再带 -Visual（30–60分钟起，分支重玩更久）。用户可先上传 EVIDENCE_ZIP，另附实填 CSV/截图；没有时间时只保留待验收，不推定通过。

## 6. 继续门禁

C1 静态和勘误完成；C2 已收到真实 Windows 自动证据并独立复核 PASS（实际 SHA 65b69839c520404732c72132a437c57bdc520d7d）；C3 玩家实际试玩已完成并存在17项反馈（PLAYTEST_COMPLETED_WITH_FINDINGS），详见 [C3 反馈](d26-09c3-playtest-feedback.md)，不视为全部人工项通过。用户明确暂停研发；文档记录后等待授权。后续修正保持原尺寸契约，独立新候选，原归档保持不变。不授权正式内容迁移、不改 engine/CI、Ruleset、Issue；v22/575历史基线、第二章、RC2、F10.12 边界不变。


## 最新状态补记 · 2026-12-26 A 批次

用户已明确授权仅 A 批次，覆盖 C3-14 → C3-02/03 → C3-01/04；三组工程 PR #212/#213/#214 已合并，Main #636/#638/#640 FULL SUCCESS；最新实际 585/585。A 五项工程 PASS（ENGINEERING_PASS_MANUAL_PENDING）；新工程实际 Windows/GPU 与集中玩家复查 NOT_TESTED，不视为 C3 全17项、F10 原18站或22项美术矩阵全部验收。原 B3 保持独立候选，不迁入正式资源。所有反馈 Issue 保持原状态；B/C/D/E、C3-07 交易/当铺、第二章、RC2 不启动；下一步仅待 A 集中实机复验/用户另行授权。

正式工程记录及集中复查矩阵见 [A 批次验收](d26-09c3-a-fixes.md)，新版固定入口见 [F10 集中复验](f10-consolidated-playtest-regression.md)。本补记替代前文历史暂停/未启动 A 的状态，不改原记录及 17 项事实、不覆盖旧 B3 或 C2 证据。


## 最新补记 · 2026-12-26 A 玩家复验完成

用户最终明确「全部验收了」：A 批次原定五项 5/5 玩家复验 PASS（A_ENGINEERING_AND_PLAYER_PASS_WITH_FOLLOWUPS）；C3-01 通过的是原目标柳清禾诊脉/治疗，许砚客栈姿态残留独立记录 C3-01a，不宣称所有姿态通过。新增 C3-18（装备适用人物提前暴露陆衡）、C3-19（属性与装备部位图标，很低优先级）。三项均待处理，不合并到已验收五项、不关 Issue、不擅自修复；不视为 C3 全反馈、F10 18站、22项美术矩阵、所有 DPI/四分支/存读档等全部通过。B/C/D/E、C3-07、正式美术迁移、第二章、RC2 继续暂缓，等待下一轮明确授权。

新工程下已收到真实 Windows 构建日志与玩家试玩确认，不将这次实际体验当作完整 Windows 自动烟测或素材哈希复核，不迁移旧 C2 自动证据。详见 [A 玩家复验](d26-09c3-a-fixes.md) 和 [新增反馈](d26-09c3-playtest-feedback.md)。
