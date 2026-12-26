# D26.09C3 · A 批次实际缺陷修复与回归

2026-12-26，用户明确恢复研发，顺序 C3-14 → C3-02/03 → C3-01/04 → 综合集中回归，不要求逐项人工验收。实际起点 main `265bac2d33979586a02383129ed3cd05aeb6cc08`（PR #211，PR CI #633 / Main CI #634 均 DOCS success，required build success）；正式 v22、历史工程 FULL #588 575/575（265 core、310 gdx）；Protect main active，要求 PR/build，bypass actors 为空。证据分层：D26.09C2 原 Windows 自动验收 PASS 不证明本轮新引擎；C3 玩家试玩完成但有17项反馈。

## A1 · C3-14 仓房遭遇占位重复

- 根因：[反馈源审](d26-09c3-playtest-feedback.md) §3。M05 区域 10×7（70 格），现行 GameSession.markers() 以整个逻辑区域投影；旧 StoryGame 每格绘制一个人物和一个名字。不是实际生成70个NPC。
- 保持触发区域、原四线索分支、两实际敌人、守卫、奖励、对话、旗标提交时机和存档不变；不修改任何正式 v22、原 B3 内容或美术资产。
- GDX 只读投影：复用现有 art role（ENEMY/BOSS）和当前地图真实演员已提交位置。遭遇区域内已有实际敌方/首领表现时，仅普通演员绘制，不加合成占位人；否则每个遭遇区域仅一个固定锚点，按原区域几何中心的曼哈顿距离选择可走格，以 x/y 稳定破平局。无可走格则无合成提示；不缩区域、不创建演员、不影响触发，不根据剧情 ID/名字硬编码。该规则将区域内已有敌方/首领视为该区域的视觉提示，不声称建立逻辑战斗身份绑定。
- 生命周期：同一正在执行事件的 BATTLE 已完成后，即使后续对白尚未提交 ONCE/旗标，也不再产生那次战斗的合成提示；未开始、普通重复遭遇/逃跑后重试仍依原守卫。
- 3 个新增纯投影 JUnit：70格固定锚点、中心阻挡/区域外敌方、区域内敌方抑制、单格与全阻挡；原全章四组合回归加强：战前 70 格原区域、实际两演员、零额外投影；战前演出/战后长对白及清退不重新绘制，保持原流程、奖励、回访与存读档。保留既有 ordinary encounter 回归。
- 工程 PASS：PR #212 / PR CI #635 / Main CI #636 FULL SUCCESS；实际 main `bf539967782749723fa5347115a906111456991b`，两次实际 XML artifact 17903212963 / 17902594129 CRC 正常，578/578（265 core、313 gdx），0 failure/error/skip；EncounterMarkerProjectionTest 3/3、ChapterOnePlaythroughTest 32/32、EncounterScenarioTest 5/5。audit 17903306266 / 17902618902 精确 checkout/head/base，FULL，五阶段 success，errors=[]，desktop BLOCKED_ENVIRONMENT，delivery 按原策略 skipped；required build success。合并 tree `d664ec0733a520c2fccf8741e36a9841d40b18b9` 与候选完全一致。[实际证据](https://github.com/valuetodays/rpg-next/pull/212#issuecomment-8089356038)。真实 GPU/玩家视觉仍待 A 集中验收。

## A2 · C3-02/03 人物装备选择自适应排版

- C3-02：原 `richText` 使用 libGDX 自动换行，但下一行固定减 25，实际换行会遮盖下一行（如内力 +3）。保留原 `ItemPresentation.styledEquipmentPreview` 文案、数值、颜色和规则，仅在装备选择面板用同样的 markup/宽度/换行 `GlyphLayout` 实测行高，考虑字体下降量，按测量结果安排位置。
- C3-03：同一面板以最多三项、至少一项的连续可见窗口按实际高度选择；短列表不保留空行，窗口始终包含当前键盘选择。详情加入显式「效果」标签，保留装备部位、全部效果/适用人物、更换前后和卸下预览；图标宽度/高度纳入测量。若单项仍无法容纳长内容，局部字体比例逐步缩小并重新测量，画完恢复原全局字体比例。只改变选装面板，不改库存或装备规则、输入、交易、存档、资源。真实窗口/不同 DPI 字体及长内容可读性待集中复查。
- 新增3项纯布局回归（短列表、自适应换行、选择窗口和空间不足时重排）及1项实际物品效果标签/卸下对比回归。工程 PASS：PR #213 / PR CI #637 / Main CI #638 FULL SUCCESS；实际 main `c7b5afe4bdc95463a3354867a2d56ea150cd1a78`，两次实际 XML artifact 17903603690 / 17904276748 CRC 正常，582/582（265 core、317 gdx），0 failure/error/skip；EquipmentPanelLayoutTest 3/3，ItemPresentationTest 6/6，ChapterOnePlaythroughTest 32/32，EncounterMarkerProjectionTest 3/3。audit 17903588891 / 17904500648 精确 checkout/head/base，FULL，五阶段 success，errors=[]，desktop BLOCKED_ENVIRONMENT，delivery skipped，required build success。合并 tree `9f30ffa40a3cea11eca70b4dd78ab803f4a16392` 与候选一致。[实际证据](https://github.com/valuetodays/rpg-next/pull/213#issuecomment-8089584680)。真实 GUI/DPI 与可读性未验收。

## A3 · C3-01/04 治疗姿态与序章步态

- C3-01 根因：原 atlas 没有 TREATING 专用帧时，以普通站姿全图 -14° 旋转、1.65 tile 高压缩；B3 的 32×64 行走帧沿用同一路径，导致诊脉时整体倾斜。共用视觉回退改为缺专用帧时以同角色/方向/帧的直立 STANDING 图、原完整2 tile高度及脚底锚点显示；实际给定的 TREATING 专用图集仍按原映射使用，不改剧情 Pose、动画命令、碰撞、状态或其他姿态（WOUNDED/COLLAPSED/RESTING/OFFERING）。程序占位绘制也复用同一回退规则。自然诊脉专用美术若需要另行制作，不声称直立候选已呈现专用手部动作。
- C3-04 根因：OpeningCinematic 用整段镜头比例 p 作为一个步态周期；雨夜 4.2 s/5.5 tile 只有一次步态，步频与位移不匹配。复用普通探索的四阶段选帧（每 tile 一完整周期）：沿镜头 hero motion 的实际行进距离（tile）取小数周期；停止/卡片仍零进度，斜向采用欧氏距离，零位移不播放行走。雨夜理论约1.31周期/秒（2.62次脚步/秒），进客栈1.8 tile/3.2s 保持较慢的行进。原12秒开场镜头、位移/相机、雷声、天气、淡入淡出、跳过及 newGame 边界全部不变；不调全局探索移动速度，不承诺实际视觉手感通过。
- 新增3项 JUnit：柳清禾/char_b 所有四方向×3帧的治疗回退及其他姿态不变；雨夜多步周期/原位置及停止；客栈位移与不同帧间隔一致。既有专用治疗帧、旧开场与真实调度/全章回归全部保留。工程 PASS：PR #214 / [PR CI #639](https://github.com/valuetodays/rpg-next/actions/runs/51927699542) / [Main CI #640](https://github.com/valuetodays/rpg-next/actions/runs/51928108567) FULL SUCCESS；工程 main `de27d89506ec37775817547cd5f211d2c186a3fd`，PR head `f9e849d810afa860775835094fa880839f5b9216`，base `c7b5afe4bdc95463a3354867a2d56ea150cd1a78`，PR checkout `5f8fe383cddb7a31e8b6ab6ade1692c0ec1eb3ac`。两次实际 XML artifact 17903733071 / 17904054675，CRC 正常，585/585（265 core、320 gdx），0 failure/error/skip；ActorSpriteAssetsTest 6/6、OpeningCinematicTest 6/6、EquipmentPanelLayoutTest 3/3、ItemPresentationTest 6/6、EncounterMarkerProjectionTest 3/3、EncounterScenarioTest 5/5、ChapterOnePlaythroughTest 32/32。audit 17903289112 / 17904054735 CRC 正常，精确 checkout/head/base，FULL、五阶段 success、errors=[]、desktop BLOCKED_ENVIRONMENT，delivery 按原策略 skipped，required build success。合并 tree `46c2991f389adaa1ff466272382a14d2a9d6bf8d` 与候选完全一致。[实际证据](https://github.com/valuetodays/rpg-next/pull/214#issuecomment-8089769866)。
- 不生成/改动任何美术 PNG、母稿、B3 ZIP 或正式 v22 文件；B3 可以继续使用原隔离候选并由新版引擎统一表现，不据此宣称新的实际 GPU 通过。

## A 批次集中玩家复查矩阵（工程验收时的历史待验收状态；最新见末节）

| 项目 | 实机路径 | 检查项 | 当前状态 |
| --- | --- | --- | --- |
| C3-14 | B3 旧仓房 M05，原真实路径与四线索分支 | 仓房战前/对话/战后仅原两人物；无70人/叠字；战后剧情、原守卫、奖励、清退和回访不回归 | NOT_TESTED |
| C3-02 | 调试小屋人物装备，玉佩内力 +3；正/负/零、较长名称/数值 | 换行不遮盖下行；增绿减红零灰；不同 DPI/窗口尺寸的文字完整可读 | NOT_TESTED |
| C3-03 | 单项/多项/卸下装备和键盘上下 | 无大块固定空行；效果及真实变化明确，当前选择始终可见 | NOT_TESTED |
| C3-01 | B3 药铺诊脉/客栈治疗，四方向 | 全身不异常倾斜，脚底不漂移；保留其他姿势及显式帧 | NOT_TESTED |
| C3-04 | 正常序章雨夜赶路、客栈及跳过 | 步频与位移自然匹配；暂停/镜头衔接、雷声、进入晨间及跳过均正常 | NOT_TESTED |

保留 D26.09C2 原自动实机证据但不移植到新 SHA；原 B3 图集/清单哈希不变，真实 Windows/GPU 重新验证时使用新工程 SHA 与隔离 user.home/content-home，不覆盖个人存档。旧 D26.09C 工具包固定旧版本证据，不在候选阶段宣称可用作新基线。最终工程 SHA 及集中实机入口见本节和 [新版固定验收入口](f10-consolidated-playtest-regression.md)；F10 原18站及22项矩阵仍独立，不因这五项工程修复标为全 PASS。

## A 批次后续

| 编号 | 状态 | 边界 |
| --- | --- | --- |
| C3-14 | A1 工程 PASS | 仅投影，与事件逻辑分离 |
| C3-02 | A2 工程 PASS | 属性增减排版、颜色保持 |
| C3-03 | A2 工程 PASS | 选项列表、空白和效果布局 |
| C3-01 | A3 工程 PASS | 缺专用治疗帧的通用直立回退；原 B3/母稿不覆盖 |
| C3-04 | A3 工程 PASS | 序章步态、实际动作自然度 |
| 综合 | ENGINEERING_PASS_MANUAL_PENDING | FULL 工程证据与真实集中试玩分开 |

B/C/D/E 未启动；C3-07 暂缓；不改 CI/Ruleset、不关 Issue、不迁入正式美术、不提交美术母稿及 ZIP、不开发第二章、不发 RC2。真实 GPU/玩家视觉需求集中复验。

## 最终综合工程验收（2026-12-26）

PR #214 / [PR CI #639](https://github.com/valuetodays/rpg-next/actions/runs/51927699542) / [Main CI #640](https://github.com/valuetodays/rpg-next/actions/runs/51928108567) FULL SUCCESS；工程 main `de27d89506ec37775817547cd5f211d2c186a3fd`，PR head `f9e849d810afa860775835094fa880839f5b9216`，base `c7b5afe4bdc95463a3354867a2d56ea150cd1a78`，PR checkout `5f8fe383cddb7a31e8b6ab6ade1692c0ec1eb3ac`。两次实际 XML artifact 17903733071 / 17904054675，CRC 正常，585/585（265 core、320 gdx），0 failure/error/skip；ActorSpriteAssetsTest 6/6、OpeningCinematicTest 6/6、EquipmentPanelLayoutTest 3/3、ItemPresentationTest 6/6、EncounterMarkerProjectionTest 3/3、EncounterScenarioTest 5/5、ChapterOnePlaythroughTest 32/32。audit 17903289112 / 17904054735 CRC 正常，精确 checkout/head/base，FULL、五阶段 success、errors=[]、desktop BLOCKED_ENVIRONMENT，delivery 按原策略 skipped，required build success。合并 tree `46c2991f389adaa1ff466272382a14d2a9d6bf8d` 与候选完全一致。[实际证据](https://github.com/valuetodays/rpg-next/pull/214#issuecomment-8089769866)。

相对 A 起点 `265bac2d33979586a02383129ed3cd05aeb6cc08`，累积 17 文件差异（14 Java 生产/测试、3 Markdown），33 条受保护资源及 CI 路径 Git blob 完全一致；正式 v22、原 B3、母稿、ZIP、剧情/存档、CI/Ruleset 均保持边界。原 575 测试保留并增加 10 项。

A 五项工程 PASS（ENGINEERING_PASS_MANUAL_PENDING）；新工程实际 Windows/GPU 与集中玩家复查 NOT_TESTED，不视为 C3 全17项、F10 原18站或22项美术矩阵全部验收。原 B3 保持独立候选，不迁入正式资源。所有反馈 Issue 保持原状态；B/C/D/E、C3-07 交易/当铺、第二章、RC2 不启动；下一步仅待 A 集中实机复验/用户另行授权。

固定实机入口见 [F10 集中复验](f10-consolidated-playtest-regression.md) 最新附节；真实 Windows/GPU 新基线待证据，旧 C2 工具包、原 ZIP 未重建，不将旧实机 PASS 移植到新 SHA。


## 2026-12-26 · A 批次集中玩家复验完成（5/5，另有后续反馈）

2026-12-26 用户在真实 Windows Git Bash 运行：控制台显示 main 从 `ed26137` fast-forward 到 `24df0ef`（完整 SHA `24df0ef865b8420b6c5853de19c48cf90996e4c2`，PR #215 仅 Markdown；工程 SHA `de27d89506ec37775817547cd5f211d2c186a3fd`，Main #640 实际 FULL 585/585，0 failure/error/skip）。`:launcher-desktop:installDist` BUILD SUCCESSFUL in 20s，10任务（7执行、3 up-to-date）。首次 `--content-dir` 指向 B3 外层目录缺 `content-pack.properties` 而失败；搜索实际 manifest，确认 `chapter-01-art-d26-09b3/content-pack` 才是内容根，使用新的隔离 user.home 再启动并完成真实试玩；用户随后通过 `:engine-gdx:debugRoom` 复查装备。Gradle 弃用及 LWJGL/JNI 警告仍存在，未阻止本次试玩。没有收到新的完整 Windows CI XML/audit/自动 GPU smoke ZIP 或 B3 当前重新哈希证据；本次是实际人工试玩和构建日志，不移植旧 C2 自动证据。

| 编号 | 实际反馈 | 本轮原目标 |
| --- | --- | --- |
| C3-04 | 雨夜步频、滑行感、进客栈步态，用户确认正常 | PASS |
| C3-01 | 药铺诊脉及柳清禾治疗姿态正常；后续发现客栈许砚同类异常，另立 C3-01a | PASS（原目标） |
| C3-14 | 仓房触发区不再大面积重复人物/名称，战前战后显示和剧情正常 | PASS |
| C3-02 | 调试小屋装备数值重叠，用户最终明确全部验收 | PASS |
| C3-03 | 调试小屋装备选择界面，用户最终明确全部验收 | PASS |

用户最终明确「全部验收了」：A 批次原定五项 5/5 玩家复验 PASS（A_ENGINEERING_AND_PLAYER_PASS_WITH_FOLLOWUPS）；C3-01 通过的是原目标柳清禾诊脉/治疗，许砚客栈姿态残留独立记录 C3-01a，不宣称所有姿态通过。新增 C3-18（装备适用人物提前暴露陆衡）、C3-19（属性与装备部位图标，很低优先级）。三项均待处理，不合并到已验收五项、不关 Issue、不擅自修复；不视为 C3 全反馈、F10 18站、22项美术矩阵、所有 DPI/四分支/存读档等全部通过。B/C/D/E、C3-07、正式美术迁移、第二章、RC2 继续暂缓，等待下一轮明确授权。

详见 [新反馈登记](d26-09c3-playtest-feedback.md) 最后附节。之前 NOT_TESTED 矩阵为历史工程验收时的待验收状态。未逐项确认的扩展条件仍 NOT_TESTED，不强制要求玩家再次重复五项。原始截图与日志仅保留在会话/独立证据库，不提交游戏仓库，不公开本地路径。
