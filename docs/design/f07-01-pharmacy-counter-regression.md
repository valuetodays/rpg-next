# F07.01 · 药铺左柜台真实输入阻断

2026-12-23 · [Issue #76](https://github.com/valuetodays/rpg-next/issues/76) / [PR #81](https://github.com/valuetodays/rpg-next/pull/81)。交接 PR #80 已合并 main `32b6167c786d8512d998981a266870e519fa0024`，main [#367](https://github.com/valuetodays/rpg-next/actions/runs/51272251104)、PR [#368](https://github.com/valuetodays/rpg-next/actions/runs/51272631648)、main [#369](https://github.com/valuetodays/rpg-next/actions/runs/51273396654) SUCCESS。

## RED · 正式 v3 实证

独立回归提交 `e6aadf6f2eee925272a045522ace309529e11994` / [CI #370](https://github.com/valuetodays/rpg-next/actions/runs/51273699213) FAILURE。engine-gdx 181 项执行，新增三项失败；实际 JUnit XML artifact 17637598401 核验。新游戏走正式主线，真实队员 char_a/char_b，investigation_open、q02_started、q02_customer_waiting_inside 均 true，真实移动、朝向与按 E 前磁盘存读档均已通过断言。

| 主线药铺调查 | 玩家格 / 面向 → 目标格 | 实际候选与结果 |
| --- | --- | --- |
| 未做 | (11,7) UP → (11,8) | candidates=[]，无事件 |
| 未做 | (11,8) RIGHT → (12,8) | pharmacy_evidence_before=true，其余主线候选 false；实际主线对白而非 q02_confirm |
| 已做 | (11,8) RIGHT → (12,8) | 三个主线调查候选全部 false，无事件 |

原区域 q02_counter 仅覆盖 (11,9)，既有测试通过区域导航精确定位它，未覆盖自然走向左柜台的上述格。引擎使用面前一格匹配 REGION；并非 PARTY_HAS、存档损坏或优先级计算错误。未取得用户实机精确坐标，以上为同一玩家可观察症状的实证路径，不假称复现其每一帧。

## 最小修复及约束

- 保留原独立 q02_counter (11,9)、pharmacy_shop / ACTOR 区域；原 pharmacy_counter 中段缩至 x13–15/y8–9，左端 x12/y8–9 归入支线。新增 q02_counter_access，逻辑 x=11–12、y=8–9（TMJ x352 y128 64×64），使左侧自然朝柜台的目标格都可以命中 Q02。区域只改变交互语义，不改变可行走格、人物或站位。
- q02_confirm 与 q02_deliver 都增加 REGION:q02_counter_access；保留原 ONCE、优先级 60、PARTY_HAS、flags、前置守卫、原始对白、演出移动及原子提交。与主线区域严格分离；中段原优先级 10/5 主线独立可用，即使有待交药材也不会被 Q02 抢占，右侧交易区域完全不变。不增加商店高亮（F07.02A）。
- 当前正式外置包 revision chapter-01-classified-v4；生产 Java、身份、存档结构、商品和美术不变。旧开发档不承诺兼容；新版本真实磁盘存读档及既有 E05 更新/回退仍需 CI 验证。
- 三条真实路线补完整 Q02 采集、交付、道谢；核查待确认时右侧交易可达、主线未查/先查、妇人默认对白、原掌柜 ACTOR 日常定义保持不变、完成后恢复、同一引擎外置内容测试。CI 待核验；不宣称实机已经通过，不关闭 #76。

## #371 第一轮修复回归与修正

[CI #371](https://github.com/valuetodays/rpg-next/actions/runs/51274510066) FAILURE，JUnit XML artifact 17638131363。3 新测试均已正确命中 q02_confirm，但左端重叠使同一 REGION 输入追加主线对白（一个失败），并影响 3 项既有交错/结束档回访测试；另外 2 新测试试图直接到达柜台后掌柜 ACTOR，而当前静态地图无合法相邻路径（原默认定义未改，并非本次触发修复引入）。EventScheduler 对 ACTOR 选择一个分支，对 REGION 则保留既有排队语义；不全局改变调度。现将主线交互区域左边界移向中段 x13，保留 x13–15 两行；支线 x11–12、商店 x16，三段互不重叠。旧 q02_counter 别名与新 access 区重叠但只指向同一 Q02 事件，不产生不同事件冲突。更新测试日常回访使用真正可达的妇人，保留原掌柜 ACTOR 默认定义及其他既有测试；不声称原柜台后掌柜可直接接近。重新执行全量 CI，待核验。

## 工程结项

PR #81 已合并 main `6deeb53234622f4c9d876f512a711d5a88d4d7a7`；CI #372/#373 均 SUCCESS，367 项通过（core 186、gdx 181），E05/native rollback PASS，Unicode PASS，hosted desktop WGL BLOCKED_ENVIRONMENT。Issue #76 工程已验证，待集中实机确认，不关闭。
