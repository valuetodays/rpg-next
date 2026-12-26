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

## 3. C2 Windows 自动化实机：NOT_TESTED，仅验收准备

沿用 Lwjgl3Launcher 真实入口与 StoryContentBundle、ContentInstallation、StoryGame 已有验证逻辑，不实施新引擎接口。使用干净 B3 基线或只改文档的后续 HEAD，比较 B3 固定 SHA 及所有非文档路径；JDK25、Windows、pwsh7，重建 installDist（--rerun-tasks --no-build-cache），保存实际 SHA/JAVA_HOME 版本、JAR 树哈希。当前云环境仅 JDK21，无 pwsh、Windows/GPU；**工具脚本仅源代码核对，尚未真正 PowerShell 解析或执行；所有运行时结果均 NOT_TESTED**。不得以 DOCS CI、旧 FULL 或脚本编写替代结果。

| 阶段 | 验证合同 | 实际状态 |
| --- | --- | --- |
| preflight/build | 原候选 manifest SHA +70内容完整，干净仓库、JDK25、installDist退出0 | NOT_TESTED |
| packaged/direct | bundled v22 与 direct B3 各真实 SELF_CHECK_PASS，revision/source/JDK25 正确 | NOT_TESTED |
| initialize | 隔离 content home 初始化 v22，20文件哈希/active.txt，真实 self-check | NOT_TESTED |
| negative 1/2 | 仅对临时副本删除 icons/tonic.png 或用错误尺寸 PNG 替换；真实 install 拒绝 exit 2、无成功 receipt、仍仅 v22、指针及旧文件不变 | NOT_TESTED |
| install/activate | B3 独立安装逐70文件哈希但仍保持 v22 active；显式 activate B3 后 revision 正确且真实 self-check | NOT_TESTED |
| GPU smoke | 实际 LWJGL3 DESKTOP_SMOKE_PASS，真实窗口合成输入、非均匀 framebuffer、内存音频、隔离存档往返；title/exploration/menu/restored 4 PNG 验收证据 | NOT_TESTED |
| rollback/integrity | 激活原 v22、指针字节和20内容文件相等、真实 self-check、B3仍原字节，JAR/原候选/工作区/HEAD无意外变化 | NOT_TESTED |

工具包默认自动 GPU 冒烟，不等待人工；-HeadlessOnly 不证明 GPU，-Visual 自动测试后以独立 user.home 启动实际 B3 新游戏。实际退回 v22 仅在独立 content home；游戏工程正常产生 Gradle 构建产物，但不改跟踪内容/正式 active.txt/个人档案。保存日志、receipt、截图、before/after 哈希、阶段 JSON 和时间/耗时至 TEMP/rpg-next/d26-09c-*.zip，临时运行存档不上报。脚本生成失败证据（若预检系统/脚本未能启动，可能无 ZIP）；GPU 失败尝试隔离回退，均不升格为 PASS。

## 4. C3 人工实机：NOT_TESTED

独立 CSV 22项，包含8地图进出/碰撞与遮挡、主角步态/领队、回访入队前后和5 SAY、仓房四真实条件分支（分别从真实剧情进入，不改存档/规则）、短刀棍棒战斗、规则物品/剧情账本/可达技能、隔离新档存读、章尾、风格、原音效。人工可先巡一次主线，再补其他分支。未能走到的项目留 NOT_TESTED，现有第一章不可达的陆衡/破阵枪留 DEFERRED_UNREACHABLE；不得为测试添加正式入队剧情。真实画面按 [F10集中过往矩阵](f10-consolidated-playtest-regression.md) 另行核对。本包人工清单是聚焦美术门禁，不能代替 F10.11D 全矩阵。实际用户试玩、视觉通过和正式迁移必须独立记录；所有原反馈 Issue 保持开放。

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

C1 静态和勘误完成；C2（Windows真实自动证据）、C3（玩家实际确认）仍未通过而是 NOT_TESTED。用户无需提出新的设计决策，但实机验收必须取得真实证据，有问题则同尺寸修正、另存新候选，原归档保持不变。不授权正式内容迁移、不改 engine/CI、Ruleset、Issue；v22/575历史基线、第二章、RC2、F10.12 边界不变。
