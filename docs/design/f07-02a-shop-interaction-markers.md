# F07.02A · 通用商店交互标记

2026-12-23；Issue #77 可发现性部分，F07.01 基线 main `6deeb53234622f4c9d876f512a711d5a88d4d7a7`，PR #81 CI #372 / main #373 SUCCESS，二者均 367 项 JUnit 通过及 E05/native rollback 通过，桌面 WGL 仍 BLOCKED_ENVIRONMENT。

## 契约与实现

- 从外置单动作 SHOP/OpenShop 事件推导可交互目标，不新增药铺专用坐标、事件类型或资源配置。支持 REGION 与 ACTOR；静态阻挡的柜台可交互，必须存在合法相邻落脚格。隐藏/离场演员不标记。
- 读当前旗标、银两、背包、实际在队与重复状态；空间守卫按候选相邻落脚格计算。用 EventMatcher 检查相同触发匹配，NPC 优先分派保持原语义；普通区域存在多个当前合格候选时保守不标记，避免误导玩家或承诺单一交易。标记不改变引擎队列、执行、条件或存档。
- 地图上用与传送/调查区别的淡紫框标记目标格，每个事件只显示一次「商店」标签。当玩家停稳、实际面向合格目标时改为亮框及「E 交易」，并以正常 E 输入交易。不在对白/剧情/事件队列、商店、菜单等状态显示；关闭后按实时资格恢复。不保证地图任意远处的全局寻路，仅检查可站立的相邻交互格。
- core 纯逻辑投影，gdx 仅渲染占位几何与文字；不做正式美术，不新增贴图、不改变商品和价格、不更改正式 v4 地图、事件、角色身份、存档结构或商品配置。F07.02B 后续单独执行。
- 测试：旗标／资源／实际成员／空间条件，重复、一次／每图一次、演员缺席、封闭格、NPC优先及区域冲突、无副作用、移动朝向、请求及关闭；M03 正式地图真实移动按 E、对白抑制、菜单暂停、同版本磁盘存读档、交易/关闭、离店回访。现有 F07.01 与全章回归继续执行。真实画面可读性与视觉表现待集中 Windows 实机验收；不把 CI 当实际视觉验收。

[PR #82](https://github.com/valuetodays/rpg-next/pull/82)、[CI #375](https://github.com/valuetodays/rpg-next/actions/runs/51279833716) 及 [main #376](https://github.com/valuetodays/rpg-next/actions/runs/51280539014) SUCCESS；main d3aadd59226ea486fa91440c82a04ff168934050。两次 XML core 191 / gdx 182，373 PASS、0 failure/error/skipped；E05_FROZEN_ENGINE_PASS、NATIVE_CONTENT_UPDATE_ROLLBACK_PASS、Unicode self-check PASS；真实 WGL 两路径 BLOCKED_ENVIRONMENT。#374 失败系新测试未模拟交易后方向键释放，修正并新增真实 MOVING 断言后通过。工程已验证，视觉集中验收未执行。
