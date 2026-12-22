# F02.04 · 外置剧情领队指令

2026-12-22 · 前置 [F02.03](f02-03-map-leader-appearance.md) 已通过 CI #305 及 main #306。本轮仅通用引擎能力、测试夹具和文档；第一章正式事件仍未启用切换，第二章、美术、玩家自由切换均不在范围内。

## 配置契约

事件仍为现有 UTF-8 properties，PLAYER / ALL 锁，串行动作，可在对话前、中、后执行，不是并行表现动作、不需要 ONCE（可根据剧情使用已有重复策略）。

| type | 参数 | 语义 |
| --- | --- | --- |
| SET_MAP_LEADER | scope, target | target 必须是正式永久人物 ID（char_[a-z]+），已定义且执行时在队；同一 scope 覆盖并升至最新 |
| RESTORE_MAP_LEADER | scope | 精确移除这个 scope，其他指定不变；不存在的合法 scope 是无副作用成功 |

scope 使用 1..80 个 ASCII 字母、数字、下划线、点、连字符；区分大小写，为全会话共享稳定标识，建议用任务/场景前缀，避免无关段使用同一键。不存在自动推断领队、根据人物名解析、重排战斗队伍或改变地图控制实体的操作。

示例（仅教学，未进入正式剧情）：

```properties
type=SET_MAP_LEADER
scope=quest.medicine
target=char_b
```

上层剧情可指定另一个 scope，例如 story.interlude → char_a；解除 story.interlude 后若 quest.medicine 还有效，则恢复 char_b。采药收尾执行：

```properties
type=RESTORE_MAP_LEADER
scope=quest.medicine
```

## 作用范围与失败边界

- 当下唯一定义是显式命名的作用域：可以跨多个事件的长段，也可在同一事件内成对指定/释放的短段。当前不存在隐式自动结束的 EVENT lifetime 参数，不添加未经实现的字段。
- [F02.06 生命周期契约](f02-06-map-leader-lifecycle.md)规定事件成功提交领队修改，事件失败或取消恢复该事件修改前的 scope（不撤销已成功的其他动作），离队身份永久移出当前及恢复基线。正式剧情仍暂不启用。[F02.07 存档](f02-07-map-leader-persistence.md) 支持在稳定边界保存已提交的有效 scope；进行中的事件仍不可保存。
- 静态加载检查格式、定义与 ALL 锁（正式章和基础事件的引用共用 ContentPack 校验）；实际执行使用当前队伍名册。已定义但未在队的 target 拒绝动作，不修改此前领队、不执行后续动作、不消费 ONCE，释放事件锁，保留既有调度器失败轨迹。取消前置确认不会执行指令。
- 复用 SESSION_WAIT，请求由 GameSession 同步处理后继续串行事件；无新线程、脚本语言或资源数据格式。不改角色成长、战斗顺序、银两、背包、玩家位置或朝向。

## 验收

MapLeaderEventTest 通过真实 ContentLoader 读取隔离 properties 夹具，触发原型地图实际事件，验证对话间的两层覆盖/恢复、队伍资源与玩家格不变、ONCE 合法完成、错误人物/字段/scope/锁拒绝、已知未入队人物运行失败和取消前置确认。仍保留全量主支线、存读档、E05 同引擎内容更新/回退与原生 CI。CI 以本 PR 实际结果为准，不代表正式故事切换或桌面视觉验收。


