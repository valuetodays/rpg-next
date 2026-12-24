# F10.01B · 调试小屋真实功能点

日期：2026-12-24。关联 Issue #132、[F10 正式实施计划](f10-playtest-feedback-and-implementation-plan.md)。
前置 `38bf2ed6146ef7252d16127d2018e2316139e1e8` / PR #136 / main #471 FULL SUCCESS，447 JUnit，详见 [A 阶段验收](f10-01a-debug-room-infrastructure.md#正式工程验收记录)。本阶段已经用户授权，保留 447 项既有测试和所有 CI/Ruleset 门禁。

## 内容与实现

扩展 test-only DEBUG_ROOM 为 20×10 室内，现有 690×337 地图 viewport 能容纳 640×320 世界像素。两排单格交互目标，出生 (2,2) 朝下，仍可直接 E 触发原对白。新增 Tiled trigger 的 debugLabel，仅独立启动时读取、标示实际 region，不改变正式提示资格、资源反馈、商店、地图物件或事件规则。短标签和真实 icon/标识并存；标签持续可见以便复测已完成的 ONCE 站。共享生产 v9 的规则与临时资产，独立 revision debug-room-f10-01b，正式 manifest、资源及启动器不变。调试入口 GLFW DPI 计算与正式 launcher 对齐。

| 坐标（引擎左下原点） | 站点 | 真实动作 | 复测方式 |
| --- | --- | --- | --- |
| (2,1) | 普通对白 | SAY | 重复 |
| (6,1) | 获得5两 | GAIN_MONEY 5 | ONCE / R |
| (10,1) | 花费2两 | SPEND_MONEY 2 | 重复，余额不足时真实拒绝 |
| (14,1) | 获得药品 | GAIN_ITEM herb 1 | ONCE / R |
| (18,1) | 交付药品 | TAKE_ITEM herb 1 | 重复，数量不足时真实拒绝 |
| (2,7) | 宝箱 | LOOT herb 1 | ONCE / R，已领取后真实宝箱 marker 消失 |
| (6,7) | 多项收据 | LOOT herb 1、tonic 1、silver 5 | ONCE / R，真实 FIFO 收据 |
| (10,7) | 买卖交易 | SHOP medicine | 重复，正式药铺价格和选项 |
| (14,7) | 战斗对白 | BATTLE ambush，胜利后 SAY | ONCE / R |

初始 0 两、金疮药 2、回气丹 1、青锋剑 1，复用正式规则，不另设经济模型。宝箱仅作为调试样板，正式宝箱位置/数量/奖励仍待决定。不是将 ONCE 改成无限领取；R 恢复真实初始状态并清理调试存档。战斗失败仍采用已有引擎失败回标题行为，Enter 可重新开始调试内容，R 仅稳定探索时可用。

## 验证与停止点

新增七项自动化：所有单格及标签可达、银两与失败、物品与失败、宝箱真实存档及重置、多项真实 receipts 与原 FIFO、真实商店买卖及失败、战胜后真实待确认对白。通过方向键/E 驱动已有 GameSession，商店和 battle 使用生产领域 API；并不等同真实桌面键盘/UI 验证。保留当前 1.8 秒反馈、位置、交易替换和上下文清理行为，明确留给 F10.02B 修复，不以调试样板假造 2 秒通过。战后对白的真实输入边界留给 F10.02A。选择对白与新地图物件暂不接入。

Windows Git Bash 在源码根目录执行：

```bash
./gradlew :engine-gdx:debugRoom
```

预计缓存后 10–30 秒，首次 1–3 分钟（不含窗口停留时间）。终端显示隔离存档目录。方向键移动，面向站点按 E；普通对白按 E/Enter/Space 继续，商店方向键与 Enter/ESC 按真实 UI 使用；R 在稳定探索时清除本次测试状态与存档。先验证每个功能点真实状态和截图，不需要重走第一章。FULL PR/main CI、实际 XML 和 audit 待核验，真实桌面及玩家验收 pending。下一步须先确认 F10.01B gate，再开始 F10.02A；不改变 #122，不制作正式美术、不开发第二章、不发布 RC2。

## 正式工程验收记录（F10.01B）

PR #137 已 squash merge 至 main `79da79650ab9eb22afe3789206a23a886dc66f07`；[PR CI #472](https://github.com/valuetodays/rpg-next/actions/runs/51555182945) / [main CI #473](https://github.com/valuetodays/rpg-next/actions/runs/51555844277) FULL SUCCESS。两次实际 XML 各454/454（235 core、219 gdx），0 failures/errors/skips，新增七项 7/7；[PR XML](https://github.com/valuetodays/rpg-next/actions/runs/51555182945/artifacts/17754024246) / [main XML](https://github.com/valuetodays/rpg-next/actions/runs/51555844277/artifacts/17755396737)，[PR audit](https://github.com/valuetodays/rpg-next/actions/runs/51555182945/artifacts/17753769595) / [main audit](https://github.com/valuetodays/rpg-next/actions/runs/51555844277/artifacts/17755232187)。Audit errors=[]、精确 base/head/checkout、五工程阶段及 plan/audit/build success；桌面 BLOCKED_ENVIRONMENT。工程门禁通过不代表玩家体验通过。

## F10.01B1 · 实机反馈：站点无法触发（2026-12-24）

用户截图标注下排五站无法交互，角色脚部看起来进入了“花费2两”单格。实际 REGION 匹配的是角色面向的**前方一格**，不是脚下；原九个目标均为地板可走格，长按方向键会穿入目标，使 E 面向南墙/其他格。此前路径测试仅精确停在相邻格，没有覆盖过冲。本轮修复此已由代码确认的交互风险，尚未在用户实机确认究竟每站是否同一原因。

- 九站单格 trigger 与标签坐标不变，Tiled Collision 增加同位置实体台；玩家长按朝台移动，停在邻格并正确朝向，松开方向键按 E。复用正式 REGION、碰撞、真实事务、一次性规则、失败 notice。正式地图和事件/资源逻辑不改。
- 仅隔离渲染在真实 marker 下显示实体底座；稳定探索底部显示当前实际银两/金疮药/回气丹数量，提示靠近台、面向按 E、R 重置，失败仍显示原 notice。独立 revision `debug-room-f10-01b1`，无正式资源变更。
- 原七测试全部保留功能断言；原目标可走断言改为更严格的实体目标及相邻通路契约；所有站点的往返真实方向/长按碰撞/E 业务回归均覆盖；新增上下排默认移速持续输入真实收支/多项奖励回归。实际桌面仍待用户复测，不宣称已实机通过。
- F10.02A 仅分析/未提交，独立修复台站后再推进；F10.02B 反馈时间与位置不变。Issue #132 未关闭。

首次 PR CI #474 Build and test 失败：debug manifest revision 已更新而 DebugRoomLauncher 仍校验旧值，12 个调试测试均拒绝载入（真实报告 IOException: Unexpected Debug Room identity）。同步预期 revision，保留严格身份校验，再跑 FULL；不复用失败结果。

## F10.01B1 正式工程验收及实机反馈

PR #138 合并 main `cbd5fface5465b29bf6977dc1f049936c52d75f9`；[PR #475](https://github.com/valuetodays/rpg-next/actions/runs/51558718365) / [main #476](https://github.com/valuetodays/rpg-next/actions/runs/51559320860) FULL SUCCESS，实际 XML 两次455/455（235 core、220 gdx），零 failure/error/skipped，站点测试8/8，audit errors=[]，五阶段及 plan/audit/build success。桌面 BLOCKED_ENVIRONMENT。用户实机截图验证获得/花费及余额不足提示出现，但发现一次性领取不便反复试验；未要求关闭 #132。

## F10.01B2 · 可重复调试、精准余额、分级消息（用户明确提出）

保留原脚本 ONCE 约束和真实 E/事务：调试窗口专属 `IsolatedStoryRun.update` 仅在稳定探索且 E 指向已完成的单个 ONCE 测试站时，用现有验证过的 GameSave 快照去除该事件的完成键，保留角色属性、装备、背包、钱包、旗标、位置、其他完成键和移速，再让真实引擎执行。无通用生产后门，不将正式 LOOT/GAIN 改为 REPEATABLE。原一次性领域测试全部保留，另测真实隔离交互重复领取、箱子、批量收据、战斗和存读档。失败战斗仍按正常引擎规则回标题；R 仅恢复整个调试会话。重新打开测试箱时原 ONCE 仍真正完成，箱子标签持续可重复 E；正式宝箱状态不变。

20×10 保留，两排每排六台，间距3格，标签94世界像素；临时素材，实际布局待用户验证。新增真实 `GAIN_MONEY 10000`、精准余额 1 两（只在调试窗口经现有 GameSave 验证重写钱包，不伪造收据）、已有正式装备铺；装备购买/更换可由现有菜单测试，后续专项属性测试另议。R 整体重置保持原语义。药铺与装备铺均使用真实商品价格。

### 通用消息基础（F10.02B 的提前子项，不等于全部玩家验收）

用户要求银两不足在获取物品相同的上方区域显示，并支持 Vue 风格 info/success/warn/error。新增瞬时 GameMessage（INFO / SUCCESS / WARN / ERROR）；实际成功收据映射 SUCCESS/INFO，不改变其领域语义。真实收支/领取/休整失败生成 WARN，不产生 ResourceFeedback；商店异常经 UI 转 WARN。原 notice API 保留，已升级为消息的失败不再重复显示于底栏。正常消息与警告/错误双通道 FIFO，警告可与正在显示的收据同时呈现，非阻塞，带等级文字及不同颜色；单条显示逻辑 2.0 秒，移除交易替换，隐藏/淡入过程中暂停计时，真实换章/读档/重置清空，不存档。探索上方，商店沿用原下部区域（位置待集中实机核验）。明确非真实图形证据，尚不声称完整 F10.02B 实机可见性；F10.02A 战后对白逻辑未提交，待复测后按计划处理。

验证：原455项基线；三项隔离回归与一项分级消息独立时长回归，原1.8秒测试提升到2秒。完整 PR/main FULL 待核验；不修改正式内容、CI/Ruleset，无正式美术/第二章/RC2/#122。用户运行命令保持 `git pull --ff-only && ./gradlew :engine-gdx:debugRoom`（已检出 main，缓存约10–30秒）。

## F10.01B3 · 消息视觉精简（用户实机反馈）

B2 PR #139 合并 main `1b02cd2a853f19e2bcc5b09d5842a0c8b535c0d1`；[PR #477](https://github.com/valuetodays/rpg-next/actions/runs/51563068789) / [main #478](https://github.com/valuetodays/rpg-next/actions/runs/51563657905) FULL SUCCESS，实际 XML 分别459/459（235 core、224 gdx），零 failures/errors/skips，audit errors=[]，五阶段及 plan/audit/build success；桌面 BLOCKED_ENVIRONMENT。用户实机截图确认装备铺 WARN 已显示，但要求取消“警告”这类等级文字。

统一消息渲染只显示原始正文，INFO/SUCCESS/WARN/ERROR 保留为内部类型，不自动加“信息/成功/警告/错误”。复用既有蓝/绿/黄/红文字及左侧色条，不额外添加图标，不剥离正文原有词语。探索与商店共享样式；位置、双通道 FIFO、2秒逻辑、真实事务和正常/隔离范围不变。新增两项纯呈现回归，保留现有459项。待 FULL PR/main 实际证据，真实像素效果未核验。#130/#132 开放，F10.02A 未提交，完整 F10.02B 尚未验收。

## F10.02B1 · 叠加反馈与短暂输入停顿（用户授权）

B3 PR #140 合并 main `6d61d70c43b4a93cd00a80c066b790c3cf0e4053`；[PR #479](https://github.com/valuetodays/rpg-next/actions/runs/51566818030) / [main #480](https://github.com/valuetodays/rpg-next/actions/runs/51567484816) FULL SUCCESS，实际 XML 各461/461（235 core、226 gdx），零 failures/errors/skips，audit errors=[]，五阶段及 final build success，桌面 BLOCKED_ENVIRONMENT。用户截图仍为此前带等级文字构建，反馈余额已41而旧消息仍称重置为1；证实串行等待是实际代码风险，未断言精确截图构建或全部原因。

- 普通 INFO/SUCCESS 同时最多三条，WARN/ERROR 独立一条；按实际顺序填空位，各条首次可见起至少2秒；没有按键跳过或替换。满位时相同可见收据/消息（且无前序待播）合并次数并重置2秒；连续相同待播也计数。不同内容溢出仍按顺序等待，不丢失收据，不能保证任意高频的不同消息完全零延迟。预算不超过四个可见行；不更改实际提交/失败语义。正文无等级前缀；仅合并时附“（N 次）”。
- 地图普通 INFO/SUCCESS 到达时短暂停顿0.5秒，与2秒展示分离；禁玩家方向及新的E交互，已承诺的一格允许正常完成，清除旧缓冲避免多走一格；停顿结束后恢复常规移动输入；若原事件锁要求真实松键，则必须松键再按，不伪造松键。WARN/ERROR 不触发停顿；正常脚本对白、物件、选项、演出确认及 NPC/时间线不暂停，菜单与商店不锁输入。隐藏/切换按既有上下文规则清理或暂停显示时间。
- 探索叠加位置下移一行，最多4行，不侵入底部对白区域；商店为叠加保留底部区域，列表改7项可滚动视窗、详情行距略收紧，仍用真实交易；去除同一失败的底部重复文字。非正式美术，实际像素清晰度需集中试玩核验。
- 保留原测试覆盖的真实收据、顺序、最短时长、失败、清理等断言，按并行语义更新串行测试，新增5项（3队列/时间/输入，2真实调试场景）。待 FULL PR/main；F10.02A 未提交，F10.02B 完整验收仍待完成。#130/#132 开放，#122、正式美术、第二章、RC2 暂缓。

首次 PR CI #481 真实 XML 466 项、465 通过、1 失败（真实台站测试在半秒后未松方向键就要求移动）。核查 RuntimeCoordinator.acquireLocks 设置 suppressArrows，原事件门禁须真实全松采样。保留此安全语义，修正回归：先验证全松门禁未被消息过滤伪造，再实际松键并重新按方向，仍在2秒消息可见期完成移动；隔离入口亦尊重 blockPlayerControl。待精确新 HEAD 全量重测。
