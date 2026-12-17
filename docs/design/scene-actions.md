# 剧情演出指令 D19

日期：2026-12-16。第一章建设可复用内容驱动引擎，不引入新脚本语言。

## 1. 指令

沿用严格 UTF-8 properties、按序动作和事件 Flag。三种新增动作均要求 PLAYER + ALL 锁；等待已接受移动结束后开始，执行期间自由方向输入不生效。

| 指令 | 参数 | 语义 |
|---|---|---|
| FACE | actor, direction | 已存在、已锁定且空闲的人物转向 |
| MOVE | actor, direction, steps | 1～64 个格子的直线移动，每格使用真实移动时间、碰撞与占用预留；完成才继续下一动作 |
| CONFIRM | prompt | 玩家确认继续，Esc 取消当前事件，不消耗 ONCE |
| WAIT | seconds | 复用已有逻辑时间等待 |
| SAY | speaker, text | 复用已有逐句对白 |

direction 为 LEFT/RIGHT/UP/DOWN。多个 MOVE 组成折线路径；不自动寻路、不越过墙或人物。配置引用不存在的静态角色立即拒绝加载；运行时未出现的角色或受阻移动使事件失败，不提交后续 Flag，已完成的动作不回滚。演出动作与正常地图移动使用同一格子坐标；脚本主动移动不生成探索 ENTER/LEAVE，防止走位意外触发切图或战斗。事件触发后不能保存至稳定边界。中途退出游戏/读档沿用旧稳定存档。

## 2. 配置示例

```properties
map.M03.event.patient_scene.action.1.type=FACE
map.M03.event.patient_scene.action.1.actor=liuqinghe
map.M03.event.patient_scene.action.1.direction=DOWN
```

MOVE 示例（仅语法示例，具体场景必须验证路线）：

```properties
map.M03.event.example.action.1.type=MOVE
map.M03.event.example.action.1.actor=liuqinghe
map.M03.event.example.action.1.direction=RIGHT
map.M03.event.example.action.1.steps=2
```

CONFIRM 示例：

```properties
map.M01.event.chapter_finish.action.6.type=CONFIRM
map.M01.event.chapter_finish.action.6.prompt=离开青溪村，结束第一章吗？
```

取消优先于同帧确认。取消只停止当前事件，不回滚先前动作，因此不可逆的任务交接、奖励、章节完成 Flag 必须安排在确认之后。普通对白仍然不可取消。已取消的 ONCE 事件可由下一次合法触发重试。

## 3. 本轮应用与边界

药铺初见救治先转向；独立六芒星出口在原有主线门槛满足后，显示明确离村确认，取消留在村内，确认才设置 story_finished。新增测试覆盖时间线、移动占用、普通事件隔离、阻塞失败、确认/取消及完整通关。实际剧情走位还需结合 V1.1 场景布局制作；本轮不宣称完成入场动画、路径编排、镜头、天气、复杂分支选项或外置资源包。

后续阶段需补齐剧情物品与任务状态、完整主线和支线、外置内容加载和集中桌面验收。


## D22.03.05 固定镜头及分段环境

FOCUS_TILE 指令参数 at=x,y（地图逻辑格坐标，允许非可行走格，禁止越界）；要求 PLAYER + ALL 锁。与 FOCUS_CAMERA 互相覆盖，事件结束、取消、失败或切图后恢复玩家镜头；现有平滑跟随和边界约束不变。通过 WAIT 控制镜头停留。环境规则可选 fromAction=N（从 1 开始，与 properties 动作编号一致，要求 event=map:event，且不超出动作数），仅在匹配事件达到指定动作阶段后生效；未配置默认 1，持久状态和存档格式不变。S09 用于确认后停雨及回望客栈。实际视觉待 D24。

## 剧情银两收支（D24.07，2026-12-17）

- `GAIN_MONEY` / `SPEND_MONEY`：`amount` 为正整数银两（Java long），不使用负数。玩家、ALL 锁、必须是事件最后动作；此前仅允许 SAY、CONFIRM、WAIT。GAIN_MONEY 与含 Flag 转换的收支事件必须 ONCE；纯消费可 REPEATABLE。
- 可选 `expected` 和 `updates` 必须同时给出，沿用 COMMIT_FLAGS 格式。校验余额/溢出及所有守卫后同帧更新余额、Flag 和 ONCE。余额不足、溢出、守卫失败或取消确认不改变余额、不提交 Flag、不消费 ONCE。旧银两存档字段不变。
- 示例（某个 ALL/ONCE 事件的最后动作）：

```properties
map.M06.event.pay.action.3.type=SPEND_MONEY
map.M06.event.pay.action.3.amount=6
map.M06.event.pay.action.3.expected=paid:false
map.M06.event.pay.action.3.updates=paid:true
```

这是普通银两；任务代管款仍用 StoryJournal custody，不混入可消费钱包。LOOT 仍为独立一次性动作，商店/休整规则不变。禁止在扣款前用 SET_FLAG 提前完成剧情。新 CI 待核验。

## D24.08A P1 资源指令实现及第一章成品顺序（2026-12-17）

PR #7 已合并至 main `25d9068846daf476987879d8c604e2f1dcfd53c6`，CI #213/#214 SUCCESS。用户批准先实施 P1，并明确第二章前要完成角色图片、武学特效、剧情特效等。实现 GAIN_ITEM/TAKE_ITEM/GAIN_EXP 与 MONEY_AT_LEAST/MONEY_BELOW/ITEM_AT_LEAST/ITEM_BELOW，统一资源事务与真实条件调度、旧档读取及标记语义。外置 M06 扩展测试已提交，CI 尚待验证；正式第一章剧情不变。详见 docs/design/d24-08a-resource-primitives.md 和 docs/design/chapter-01-production-roadmap.md。D24 工程基线不等于第一章成品；后续角色/战斗/特效/地图/UI 制作和集中验收完成后，才讨论第二章。

## D24.08B 人物基础剧情指令（2026-12-17）

PR #8 / CI #216 SUCCESS 已合并至 main `83c72d124ebe908ba0972b8cbc94e96a26efaa80`；合并 CI #217 本次最初查询 in_progress。新增 RECOVER（HP/MP 定量恢复，可显式解毒、复活）与 GAIN_ATTRIBUTE（五种永久正向增量），复用 ResourceChange 终止事务与既有角色存档；外置 M06 探针及纯状态/事件校验测试已提交，CI 待验证。详见 docs/design/d24-08b-character-primitives.md。正式第一章剧情不变；暂不新增独立 LEARN_SKILL、战斗新机制和音效指令，先完成基础指令参考手册，再专项设计战斗。第二章不启动，第一章成品路线不变。
