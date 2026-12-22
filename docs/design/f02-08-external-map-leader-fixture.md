# F02.08 · 外置领队试验内容

前置：F02.07 [PR #53](https://github.com/valuetodays/rpg-next/pull/53) / [CI #316](https://github.com/valuetodays/rpg-next/actions/runs/51065608056)、[main #317](https://github.com/valuetodays/rpg-next/actions/runs/51066439112) SUCCESS，main 9ea99d6。

## 试验方式

仅测试资源目录 `engine-gdx/src/test/resources/fixtures/f02-08/` 内维护三个配置片段：

- companion.json：全新永久人物 char_z，独立名称、成长、武学和成员标记。
- art.properties：复用已有临时角色资源、普通地图演员槽与 char_z 的显式绑定。
- events.properties：独立剧情事件，真实 SET_MAP_LEADER / RESTORE_MAP_LEADER、队伍变动、确认取消、战斗和普通演员条件。

ExternalMapLeaderContentTest 将正式包导出至 JUnit 临时目录，将三个片段分别合入正式分类成长文件、美术配置和章节指令文件，并通过实际 StoryContentBundle.load 加载。地图、资源和引擎沿用现有实现；事件经真实地图移动、面向、交互、确认和 GameSession 更新执行，不直接修改领队状态、队伍、剧情进度或伪造存档。生产目录不含这些夹具，不新增角色专用 Java 分支。

## 预期验收

| 路径 | 检查 |
| --- | --- |
| 外置新人入队并带队 | char_z 可作为领队、使用配置名称与永久身份资源；玩家格和朝向、背包与银两不变 |
| 已配置另一伙伴覆盖 | char_d 生效，战斗队伍顺序独立于领队顺序 |
| 确认取消 | 恢复两个已提交 scope 的原顺序，失败事件不消费 ONCE |
| 普通传送与磁盘恢复 | 两个 scope 跨图、当前版本存档完整往返 |
| 真实输入战斗 | 领队不改变战斗参战/命令顺序，获胜返回继续保留 scope |
| 非顺序解除及离队 | 先解除早期指定，当前指定不受影响；离队清除对应 scope，重新入队不复活 |
| 普通演员身份 | flag 要求出现但身份正在带队时不重复占位；存档恢复一致；解除后恢复普通演员，重复指定失败且可重试 |
| 正式包隔离 | 重新加载内置包，不出现试验人物、试验事件及演员存在条件变化 |

不新增生产 Java、地图、正式剧情、美术或第二章；不扩大已确认玩法，不做历史开发存档迁移。本轮 CI 待实际核验；真实桌面视觉及成品仍待用户集中验收。下一步 F02.09 综合回归、指令与正式剧情接入审查。
