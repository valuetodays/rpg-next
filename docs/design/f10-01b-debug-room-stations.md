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
