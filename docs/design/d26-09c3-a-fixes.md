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
- 新增3项纯布局回归（短列表、自适应换行、选择窗口和空间不足时重排）及1项实际物品效果标签/卸下对比回归。原578测试保留，预计 582（265 core、317 gdx）；等待 FULL PR/main XML 与 audit，不声明图形验收。

## A 批次后续

| 编号 | 状态 | 边界 |
| --- | --- | --- |
| C3-14 | A1 工程 PASS | 仅投影，与事件逻辑分离 |
| C3-02 | A2 候选待 CI | 属性增减排版、颜色保持 |
| C3-03 | A2 候选待 CI | 选项列表、空白和效果布局 |
| C3-01 | 待实施 | 独立新候选人物姿态，原 B3/母稿不覆盖 |
| C3-04 | 待实施 | 序章步态、实际动作自然度 |
| 综合 | 待实施 | FULL 工程证据与真实集中试玩分开 |

B/C/D/E 未启动；C3-07 暂缓；不改 CI/Ruleset、不关 Issue、不迁入正式美术、不提交美术母稿及 ZIP、不开发第二章、不发 RC2。真实 GPU/玩家视觉需求集中复验。
