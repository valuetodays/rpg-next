# F10.09B · 对白行内图标（独立候选）

2026-12-25，用户同意恢复 F10.09B。状态：FULL PR/main 工程验收通过，玩家集中验收延后。

当前工程基线 `3886ff0fb7cc35bb18b2c774d28267fcad800a5d`，PR #180 / Main CI #571 FULL SUCCESS，实际 561/561（265 core、296 gdx），0 failure/error/skip；文档 main `e97f0000ad51e865bb471e2855b8fdfd934bffc3`，CI #572/#573 DOCS SUCCESS。用户本轮明确同意继续此前暂缓的 F10.09B。

## 最小契约

- 剧情外置 SAY 正文在普通文本中写 `<icon:coin>`（银两）、`<icon:medicine>`（药品）、`<icon:quest>`（任务）。三个固定稳定 ID 是本批技术样板，不绑定具体物品或任务，不引入任意文件路径、脚本解释器、贴图配置格式或正式图标资源库；后续可独立扩展。保留相邻文字说明。
- 与已有 `<r>`、`<g>`、`<y>`、`<b>` 颜色兼容：默认金/青绿/蓝，嵌套时继承当前颜色，之后恢复原颜色；原字面方括号仍转义，未知非 icon 标签仍保持字面。保留 icon 命名空间，未知 ID、坏标签、原始保留 PUA 字符在 StoryContentBundle 加载失败，不静默吞掉。
- UiRichText 保留结构图标片段与可读文本替代 [银两] 等，渲染时使用仅内部的 U+E100–E102 单 glyph。StoryFont 收集实际所有 SAY（含选择分支）所需图标；字体生成不要求 Windows 字体含 PUA。仅在用到时创建独立 runtime mask 页，以 H glyph 原始高宽基线/advance 适配当前 DPI；原 GlyphLayout 和 BitmapFontCache 统一测量、自然换行、实际绘制，图标内部不可拆分，不修改 StoryGame 普通对白布局/版面凑宽。绘制使用原色彩 markup 与单字符尺寸。
- 三种自制白色几何遮罩（圆钱、十字、任务菱形），由 Pixmap 在内存生成、有透明边界，应用语义颜色；无外部图片、emoji、正式美术。字体拥有纹理，DPI 重建、失败释放及退出沿用 StoryFont 所有权，不另加资源生命周期。
- 只支持 SAY 正文；名字、选择按钮、物品描述等保持原文现有逻辑。保留所有 v20 正式资源，零剧情、玩法、存档格式、CI/Ruleset 修改。

## 独立调试与验证

DEBUG_ROOM 仍29×10，原17站全部不动，新(26,1)「对白图标」真实 E、REPEATABLE、两段 SAY，短行混合颜色与三个图标，长行自然换行及连续图标；无经济、人物、旗标副作用，R 回到原始状态。仅测试包 revision debug-room-f10-09b。新增6项：结构/颜色/文字替代、非法标签、真实 CPU GlyphLayout/Cache 多页顶点及两 DPI 比例、实际生成 mask 像素/边界、外置安装包合法与非法、真实调试台重复交互。预计567，保留所有561旧项；FULL PR/main、实际 XML 审计后才工程完成。托管桌面若 BLOCKED_ENVIRONMENT，不宣称实际图标可见验收。

待用户有时间：同一最新工程 SHA 的独立调试小屋，面向(26,1) E，检查短/长行颜色、文字与图标基线、行宽与遮挡、连续图标、缩放、第二段确认、重复及 R。继续集中实际验收；#122、正式宝箱、正式图标美术、正式参战剧情、第二章、RC2 暂缓，不关闭反馈 Issue。

## 工程完成证据（2026-12-25）

F10.09B [PR #182](https://github.com/valuetodays/rpg-next/pull/182) / [PR CI #574](https://github.com/valuetodays/rpg-next/actions/runs/51793941223) / [main CI #575](https://github.com/valuetodays/rpg-next/actions/runs/51794523366) FULL SUCCESS；工程 main `c0c1deaf6bff09feb9a94abff3623863b64d685e`。重新下载两次完整 XML（artifact 17851009850 / 17852430889）及 audit（17851739487 / 17852730261），ZIP CRC 正常，实际均567/567（265 core、302 gdx），0 failure/error/skip；DialogueIconTest 4/4、UiRichTextTest 4/4、StoryContentBundleTest 9/9、DebugRoomStationsTest 21/21、DebugRoomIsolationTest 4/4、ChapterOnePlaythroughTest 32/32。PR checkout `f7e27712d14b98d59df48666f8685fa417d55026`、head `758bc08624422a6a02c6b767e79fa3dd56d6ad4c`、base `e97f0000ad51e865bb471e2855b8fdfd934bffc3`，main checkout 与工程 SHA 一致。两份 audit FULL、plan/docs/windows/delivery success、五阶段 success、errors=[]、desktop BLOCKED_ENVIRONMENT。[实际证据](https://github.com/valuetodays/rpg-next/pull/182#issuecomment-8067935469)。

正式 v20、正式剧情/存档不变；独立 debug-room-f10-09b（18站，29×10），新增对白图标站 (26,1)，原17站保留。已有 Windows 实机冒烟 PASS 仅覆盖旧 SHA `75ee1144d54fe450d20ec830eca3e3e92bec3a83` 的553项；最新 SHA 的本地工程、GPU图标实际渲染及人工集中试玩仍 NOT_TESTED/DEFERRED。本轮重新核查 #118–134/#152 共18个反馈 Issue 均 open，不关闭。F10 当前获授权工程批次完成；正式宝箱位置/奖励/数量/钥匙、#122、正式参战剧情接入、正式美术/音效、第二章、RC2、第一章冻结均待决定或验收；不擅自启动。 [集中验收](f10-consolidated-playtest-regression.md)。
