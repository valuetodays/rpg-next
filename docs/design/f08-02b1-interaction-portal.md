# F08.02B1 · 交互式墙门与外置小屋验证

日期：2026-12-24。F08.02A [PR #110](https://github.com/valuetodays/rpg-next/pull/110) 合并至 `56cf82a50e8097a5e7bfdb68f23e4c2df7e30a92`；[PR CI #449](https://github.com/valuetodays/rpg-next/actions/runs/51513218776) 与 [main CI #450](https://github.com/valuetodays/rpg-next/actions/runs/51514006535) FULL SUCCESS，各下载实际 JUnit XML：435/435（235 core、200 gdx），0 failure/error/skipped；五阶段 success、audit errors=[]、最终 build success，delivery 按策略 skipped，桌面 BLOCKED_ENVIRONMENT。精确 PR head d54b9a290b340e9f170f9d75875d301f6a2e56e8、base 587b0ca27ac95d8af501b661c2e80ec899966665、merge preview 6ce511e32ab945c5024dbdbb8740e55e4aa3ff26 均核验，Protect main active、无 bypass。

## 实际发现

F08.01 样板 M08 西门 (0,2) 是不可走的墙体区域、Tiled INTERACT；玩家门内相邻 (1,2)，出生点 (1,3)。ContentLoader 已支持 REGION 触发与 Tiled INTERACT 目标一致性检查，但正式 StoryContentBundle 的 ChapterPortals.collect 拒绝一切非 ENTER 的物理传送。因此依照样板接入正式包会失败。把墙改为可走或拿 NPC 通道当玩家出生/传送格会破坏已确认的 8×7 布局与独立 NPC 路线。

## 最小增量

- 保留 ENTER 单格可走、无 NPC 锚点或出生重合的严格规则及章末出口 ENTER 要求；仅对单一 REGION 物理转场开放交互门。Tiled trigger mode/targetMap 校验保持不变。
- 交互门允许不可走的门墙格，必须存在至少一个可走且无其他 NPC 锚点的四邻格；仍不能与任何演员锚点、出生格或其他门重叠。门标记仍锚定同一目标格、显示目的地图名；不另建门坐标，不改变碰撞、玩家输入或通用转场引擎。
- 在 JUnit 临时目录 exportBundled 后接入 F08.01 两个样板与 ENTER/REGION 数据，真实 StoryContentBundle、GameSession 与玩家输入进出两次；面向墙门而未交互不转场，当前版本磁盘存读档后理解同一门，旗标、银两、背包不变。M08 老人槽仅 scene-only，隔离试验中没有第二个活老人；该试验不是正式 Q03 流程。
- 拒绝把墙门改成位置触发；拒绝无可达四邻格的交互门。保留现有生产十个传送门/章末标记测试、435 项旧测试和所有原地图。实际图形显示仍待 F09。

## 下一步

B2 将在正式 manifest/map/content 注册 M08、分配 char_g（身份标准中 char_e/f 为客栈老板/伙计，最终分配前核查全仓），用 HOME/VISIT 和 NPC_CROSS_COMMIT 实现接任务后等待、交信后回家及回访。沿用 A 的室内外独立 passage，保留全部 Q03 原台词、资源、条件、守卫、非法/取消/阻塞路径、四方向和完整主支线测试。正式 v8 目前未改；无正式美术、第二章或 RC2。

状态：B1 实现与三项自动化测试提交，待 FULL PR/main CI；未声称实际通过。


首次 [CI #451](https://github.com/valuetodays/rpg-next/actions/runs/51514591589) core 235 项、gdx 203 项（2 failure）。下载真实 JUnit XML：真实外置包玩家进出门、存读档及资源状态测试 PASS；两个负例在构造变异样板前的字符串锚点断言失败（第 58、74 行），Windows 检出换行与 LF 锚点不一致，尚未执行拒绝校验。改用 Files.readAllLines 后统一为 LF；两个变异锚点与预期拒绝消息断言均保留，生产 Java 不改，FULL 复验待执行。


## 最终验证

F08.02B1 [PR #111](https://github.com/valuetodays/rpg-next/pull/111) 合并至 `721e9b97605ca1a5e800dc56161e1286ef0ce86e`，[PR CI #452](https://github.com/valuetodays/rpg-next/actions/runs/51515031696) 与 [main CI #453](https://github.com/valuetodays/rpg-next/actions/runs/51515593006) FULL SUCCESS；两份实际 XML 各 438/438（235 core、203 gdx），0 failure/error/skipped，新增三项全部通过，五阶段 success、audit errors=[]、最终 build success。PR head 90864f314d4fc9c3d23403e55987a2889ed469ce，base 56cf82a50e8097a5e7bfdb68f23e4c2df7e30a92，merge preview fbf6c90ce19f882afc210223e1fb819ddb3f0c80 均核验；Protect main active、无 bypass。delivery 按策略 skipped，实际桌面 BLOCKED_ENVIRONMENT。

B1 工程完成；[B2A 生命周期候选](f08-02b2a-elder-lifecycle-candidate.md) 先用真实外置包验证完整路线，再由 B2B 正式迁移及全部既有用例适配。
