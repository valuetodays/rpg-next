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

- 保留原独立 q02_counter (11,9) 和原 pharmacy_counter / pharmacy_shop / ACTOR 区域；新增 q02_counter_access，逻辑 x=11–12、y=8–9（TMJ x352 y128 64×64），使左侧自然朝柜台的目标格都可以命中 Q02。区域只改变交互语义，不改变可行走格、人物或站位。
- q02_confirm 与 q02_deliver 都增加 REGION:q02_counter_access；保留原 ONCE、优先级 60、PARTY_HAS、flags、前置守卫、原始对白、演出移动及原子提交。与左端主线区域部分重叠时只在支线合格阶段优先派发；完成或条件不满足后原优先级 10/5 主线仍可使用，右侧交易区域完全不变。不增加商店高亮（F07.02A）。
- 当前正式外置包 revision chapter-01-classified-v4；生产 Java、身份、存档结构、商品和美术不变。旧开发档不承诺兼容；新版本真实磁盘存读档及既有 E05 更新/回退仍需 CI 验证。
- 三条真实路线补完整 Q02 采集、交付、道谢；核查待确认时右侧交易可达、主线未查/先查、原掌柜默认对白、完成后恢复、同一引擎外置内容测试。CI 待核验；不宣称实机已经通过，不关闭 #76。
