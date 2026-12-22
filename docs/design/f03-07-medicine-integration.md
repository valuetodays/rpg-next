# F03.07 ·《一包药》道谢、回访与正式内容接入

2026-12-23 · 基线 main d14c866 / F03.06 [PR #61](https://github.com/valuetodays/rpg-next/pull/61)、[CI #335](https://github.com/valuetodays/rpg-next/actions/runs/51101523468)、[main #336](https://github.com/valuetodays/rpg-next/actions/runs/51102447532) SUCCESS。

## 收尾
核查正式 content/items.json：现有 9 个物品为药品、装备及密信，无食物。依 [正式剧本 F 的备选约定](f03-03-medicine-script.md) 不新造物品、美术或数值奖励；妇人自然道谢：「药已配齐了，真是多亏二位。我这就回去了。」这是一项一次性剧情事实，不给玩家银两、经验或物品；不让缺钱的妇人再次花钱。q02_thanks 仅在交付后且 char_a/char_b 在队时触发，末尾 COMMIT_FLAGS 写 q02_thanked；任务此时才完成。未道谢但已交付或完成后，符合本地事实的 repeatable 回访仍可用，原无条件默认分支保留，妇人和伙计不推测孩子已喝药或痊愈。

## 一次性完整接入
将 F03.04～06 已验证的三份增量提升至正式 chapter properties、M01/M03/M04 TMJ、art properties；新增 actor/region ID（仅局部槽），保留已有图层、旧对象 ID、永久人物 ID、主线、Q01、规则与临时角色图。M04 采集位于现有湿草区域、M03 柜台左侧与主线/商店分离。原测试数据副本迁出，测试直接读取正式包或导出后仅追加测试控制／故障注入，不保留双套剧情源。正式包无测试事件、无任务专用 Java。将默认内容 revision 从 chapter-01-classified-v1 提升为 chapter-01-classified-v2，以便安装在独立不可覆盖的版本目录；engineApi、格式、规则数据不变。不是 v0.0.1 发布。未接剧情不会阻塞通章。

## 证据与后续
全链实际输入：A–F、断点存读、领队恢复、交药前置、离队重入、道谢一次及日常重复、资源不变；已有 ChapterOnePlaythroughTest、外置包 JAR/native 更新回退等全量 CI。现阶段 CI 待核验；F03.08 单独完成顺序、交错、各阶段可放弃及整章综合矩阵。玩家观察、草药交互提示可发现性、转向和正式素材仍留到集中验收，不以 CI 代替视觉验收。

CI #337 首轮发现旧式无 sprite 键回退夹具会截取共享图集注释之前的角色定义；将新增角色键放在角色段而非图集段末尾，保留原 fallback 检查并重新验证。
