# 第一章 v22 工程与集中验收就绪审查

日期：2026-12-26（上海）；只读审查，非新功能、非正式美术启动、非最终冻结。

## 1. 固定证据及范围

- 审查 main `495538e69b78e072824ac190b3764884cb914a8e`，[PR #189](https://github.com/valuetodays/rpg-next/pull/189) 后 DOCS Main CI #590 success；工程固定 SHA `59b11404ae0c8df5816fa3213a3552350dce9c5c`，PR #188 / PR CI #587 / Main CI #588 FULL 575/575（265 core、310 gdx，0 failure/error/skip）；实际 XML/audit 详见[集中验收](f10-consolidated-playtest-regression.md)的 F10.11C 证据。
- 正式 revision chapter-01-classified-v22；独立18站；当前工程 SHA 的桌面/玩家验收仍 NOT_TESTED。旧 Windows 证据不能迁移。
- GitHub open 列表实查 26 个 Issue（18 个 F10 + 8 个较早反馈）；另有旧 D26.01 PR #25。不关闭任何 Issue/PR，不改变标签或门禁。

## 2. 剩余 Issue 归类（不是关闭判定）

| Issue | 工程或已知边界 | 下一步 |
| --- | --- | --- |
| #1 | M05 长按异常未定位，既有明确暂缓决定 | 若用户实际复现，记任务阶段、坐标与按键；不猜测修复 |
| #2 | D24.05 章节出口与急信提示已改 | 正式新游戏章尾确认 |
| #13 | D25.04A 默认敌方目标不再固定第一人 | 仓房实战多轮观察，不要求每轮随机命中不同人 |
| #75, #122 | F10.11C 正式 v22 相向入队，技术提交仍在 M03 回访尾部 | 按集中矩阵检查 M02 未入队、回访前后与读档 |
| #76 | F07.01 药铺剧情顺序修复 | 先接 Q02、未调查主线时再询问掌柜 |
| #77, #120, #121 | 药铺与正式装备铺交互、商品/指示改动 | 两店各自交易、任务侧无串扰 |
| #78, #128 | 老人独屋和实际归家分镜完成 | Q03 初接、等待、归家、屋内回访 |
| #79, #130 | 银两实际扣款与收据时序 | 正式 Q01 与调试小屋成功/不足 |
| #118, #119, #123, #126, #127, #129, #134 | F10 相应工程修订 | 按集中矩阵检查原实际反馈 |
| #124 | 正式 M05 首箱 v21 起已接入，开箱持久化工程通过 | 首箱实机；其他宝箱数量/奖励/钥匙仍待决定 |
| #125, #133 | 自然边界、占位村舍改进；周师傅专属房主标记与独立可进屋未实现 | 验证已改占位/通行；正式图像、空间归属与新增室内方案另议 |
| #131, #132 | 2–4 项对话与独立调试小屋已完成 | 隔离实际 UI/按键，无正式第一章猜物剧情 |
| #152 | F10.10 引擎及 F10.10B 独立单场限制已完成 | 隔离真实体验；正式参战限制剧情接入待确定场景 |

F10.09A/B 的 UI/对白图标也在18站中验收。不能把 F10 早期 DEFERRED 记录解释为最新状态；#122 已工程完成、#124 已完成单箱样板、#152 已完成隔离能力，未完成的是各自实际验证或后续正式扩展。正式第一章仍未冻结。

## 3. D26 人物资源技术盘点（仅预备资料）

依据正式 manifest、chapter-01-story-art.properties、growth.json、encounters.json 与 StoryArtPlan / ActorSpriteAssets / BattleActorAssets，以及[生产政策](character-art-production-policy.md)；不直接沿用旧 [PR #25](https://github.com/valuetodays/rpg-next/pull/25) 的17人名册。

| 类别 | 当前正式包配置 |
| --- | --- |
| 永久队员定义 | char_a、char_b、char_d；永久定义不等于都在本章情节入队 |
| 地图身份别名 | player → char_a；历史局部 actor ID liuqinghe → char_b；不作为新增永久 ID 或图像文件命名建议 |
| 村落/家庭/店铺 | net_mender、merchant、porter、elder、kite_child、aunt、zhou、innkeeper、waiter、fever_child、child_family、herbalist、equipment_vendor |
| 剧情与支线局部演员 | xuyan、shortknife、club、messenger、q02_customer、q02_customer_inside、q02_clerk、kite_robber、kite_thug |
| 遭遇定义（配置级，非都实际出现在本章） | ambush、roadblock、patrol、boss、thieves、cellar_guard、chapter_hired、kite_robbery |
| 对应战斗敌人 ID | bandit、pursuer1、pursuer2、sentinel、wei、thief1、thief2、keeper、chapter_shortknife、chapter_club、kite_robber |

这是实际 art 声明/规则 ID 盘点，不是人物设定名册。地图局部 ID 与战斗 ID 的相似命名不能直接等同，不能通过显示名推导永久身份。Q02 顾客跨图角色应保持演出上的同一人；实际资源绑定需独立确认。缺席人物不是本轮资源生产对象。

当前 manifest 列八张地图 M01/M02/M03/M04/M05/M07/M08/M09；资产声明仅 blockout TSJ、PNG 与 actors/temporary-roles.png。九个角色模板 SWORD/HEALER/GUARD/ELDER/MERCHANT/WATCHER/CHILD/ENEMY/BOSS 共享 96×2304 临时 atlas，32×64 帧，每个模板四方向三帧；无正式角色专属贴图、头像、立绘、战斗 clip 或独立 presentation 配置。此为当前临时实现规格，不是最终绘画规格。

已有引擎契约与测试：
- StoryArtPlan 严格读取地图主题、NPC、永久角色与遭遇角色；拒绝未知剩余键、重复键、非法身份映射。局部身份别名继承永久角色资源覆盖。
- ActorSpriteAssetsTest 已覆盖外置单角色替换共享模板、姿势帧、领队替代身份、非法 PNG/映射及旧素材回退。
- BattleActorAssetsTest 已覆盖外置包、动作 clip 解析及实际战斗结果不受表现改变。
- 因此本轮不重复增加同类测试，也不改变已有渲染接口。后续若进入样板，需按当前正式安装和真实 GPU 验证角色替换、地图领队、局部身份、战斗表现、存档/回退及素材授权，保留原逻辑/碰撞。造型、服饰、比例、表情数量、正式尺寸与样板范围等待用户确认；不制作图片或变更资源。

## 4. 下一步决策边界

1. 已授权 F10 工程批次截至 v22 完成；没有新的独立、明确复现且获授权的缺陷可直接修改。从工程审查转入集中实机待验，不为凑功能重复做测试或扩张范围。
2. 用户可在有时间时一次完成18站与正式新游戏；固定命令和旧档备份见[集中验收](f10-consolidated-playtest-regression.md)最新节。
3. 并行的下一项设计是 D26 人物资源重新审查与确认；本技术清单仅作为输入，不代表用户已同意正式人物美术。依据[路线图](chapter-01-production-roadmap.md)优先确定沈舟、柳清禾样板范围、视觉规格和风格；不自动合并旧 PR #25。
4. #1、更多正式宝箱、周师傅新屋、正式参战限制场景、正式美术/音效、第二章、RC2、最终冻结均不擅自启动。实机有新反馈再按既有 GitHub Ruleset、FULL CI、实际 XML/audit 推进修复。
