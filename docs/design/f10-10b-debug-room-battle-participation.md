# F10.10B · 独立调试小屋参战资格样板

日期：2026-12-25。关联 #152。状态：工程完成，FULL PR/main 已核验；玩家验收延后。

F10.10A [PR #179](https://github.com/valuetodays/rpg-next/pull/179) / [PR CI #567](https://github.com/valuetodays/rpg-next/actions/runs/51780375904) / [main CI #568](https://github.com/valuetodays/rpg-next/actions/runs/51780872186) FULL SUCCESS；main `b246252d3518c1a5e20c5d9581a580286f736127`，两次实际 XML 558/558（264 core、294 gdx），0 failure/error/skip，audit errors=[]、desktop BLOCKED_ENVIRONMENT。[实际证据](https://github.com/valuetodays/rpg-next/pull/179#issuecomment-8065345381)。本轮重新下载 Main #568 XML 与 audit，核对 checkout、FULL 和五阶段成功。

## 资源与规则

- 独立 DEBUG_ROOM 从 23×10 向东扩为 29×10，原14站坐标、脚本、出生及其余资源不动，东墙移至 x=28；仅测试包 revision debug-room-f10-10b。现有滚动相机与单格实体交互。
- (23,1) 柳清禾入队：E 用真实 SET_FLAG healer_joined，保留原名册人物 ID，不改初始队伍。R 全部重置才恢复单人初始状态。
- (23,7) 单人参战：真实 REGION、ONCE、ALL、首 BATTLE ambush/excluded=char_b；未入队直接 E 由引擎安全拒绝，不消费事件。已入队仅 char_a 出战；确认胜利与后续对白后 char_b 仍在队、人物状态保持无变化。
- (26,7) 全员参战：真实 REGION、ONCE、ALL、PARTY_HAS:char_b，同一个 ambush，不指定 excluded。在前场后两人正常参战。两个战斗站均复用原 ONCE rearm：完成后再次 E 重开，不改生产存档语义。
- 为支持原交互方式，通用验证增加单一 REGION PLAYER、首动作 BATTLE 的非逃跑情形；既有逃跑必须单一 ENTER 且 BATTLE 首动作，禁止 LEAVE、多触发、先执行动作再战斗。没有新脚本语言或角色状态字段。其余 A 契约不变。
- 不修改正式 v20 资源、第一章剧本、正式存档 schema、CI、Ruleset、#122、F10.09B、正式美术、第二章及 RC2。

## 自动化

保留558旧用例，增加3项（实际561：265 core、296 gdx）。核心验证 REGION 合法、逃跑仍拒绝、LEAVE/多触发/前置动作拒绝；GDX 真实移动与 E、缺人拒绝不消耗、加入后重试与 rearm，单人战斗目标限制、状态/经验、奖励只结算一次、真实磁盘存读档与下一次正常战斗、R 清理。原布局固定14站断言保留并扩为17站；正式包无调试站、无 excluded，正式导出与正常新游戏隔离。

## 待实际玩家验收

后续统一在最新确认的工程 SHA 上运行 `./gradlew :engine-gdx:debugRoom`（缓存约10–30秒，首次1–3分钟）。先去房间东侧 E 入队，再 E 单人参战，观察队员仍在队却不出战，战斗结束后 E 全员参战，确认柳清禾恢复参与及真实图形/目标/战后对白。另用 R 验证重置、未入队的单人参战拒绝。当前用户无时间试玩；实际图形、交互体验 NOT_TESTED，#152 不关闭，正式剧情接入仍 DEFERRED。

## 首轮 CI 修正

PR CI #569：实际 560/561，core 264/265、gdx 296/296，DebugRoomStationsTest 20/20、DebugRoomIsolationTest 4/4；单项失败来自测试把 REGION 样板放进旧序章 ContentPack，而其构造器另外强制 guarded ENTER。改为直接验证共享 chapter resource validator 的事件目录，并额外断言旧 ContentPack 仍拒绝 REGION；正式运行逻辑与所有原断言不改。待新 FULL CI。

## 合并后工程证据

F10.10B [PR #180](https://github.com/valuetodays/rpg-next/pull/180) / [PR CI #570](https://github.com/valuetodays/rpg-next/actions/runs/51790074423) / [main CI #571](https://github.com/valuetodays/rpg-next/actions/runs/51790605675) FULL SUCCESS，工程 main `3886ff0fb7cc35bb18b2c774d28267fcad800a5d`，实际 XML 两次均561/561（265 core、296 gdx），0 failure/error/skip，RestrictedBattleScenarioTest 6/6、DebugRoomStationsTest 20/20、DebugRoomIsolationTest 4/4、ChapterOnePlaythroughTest 32/32。audit errors=[]、五阶段 success、desktop BLOCKED_ENVIRONMENT。[实际证据](https://github.com/valuetodays/rpg-next/pull/180#issuecomment-8067286470)。重新下载 Main #571 XML artifact 17850288072、audit artifact 17850882023 核对一致。

正式内容 v20、独立调试包 debug-room-f10-10b（17站），原 Windows 实机冒烟 PASS 仅对应旧 SHA `75ee1144d54fe450d20ec830eca3e3e92bec3a83`，新工程 SHA 的本地工程、桌面实机及人工集中试玩仍 NOT_TESTED/DEFERRED。实际复查 #118–134/#152 共18个 Issue 均 open；不关闭。已授权 F10 批次工程完成，无须逐项人工门禁；不擅自实施仍待决的正式宝箱、F10.09B、#122、正式参战限制剧情接入、正式美术/音效、第二章、RC2 或第一章冻结。
