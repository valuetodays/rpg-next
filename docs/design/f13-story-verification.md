# F13 · 剧情模拟与内容生产验证

## 当前决策 · 0.0.1 前存档策略

**2026-12-28 用户重新确认：0.0.1 发布前暂不考虑跨版本存档兼容。** 此决策优先于历次交接、F11/F13/F14 的旧兼容性设计与门禁表述。新功能不以读取历史开发档、旧版互读、迁移方案或跨版本兼容专项回归为前置条件；必要时允许有意调整存档结构，记录变更及旧开发档可能不可读，不为旧格式额外引入兼容层。已有代码、测试、历史验收证据先保留，不主动删除或跳过既有测试；如未来有意改变格式，须明确相应测试契约变化并验证当前版本正常存读档、数据完整性、损坏档处理。剧情内容、外置配置、同版本行为和 CI/Ruleset 门禁不因此放宽。首次正式发布前另行评估正式存档兼容策略。

2026-12-27。承接 [F12.08](f12-story-authoring.md) 和 [F11](f11-playtest-and-content-quality.md)。基线 4d7d8335，#253 的 PR #724 与 Main #725 各 142 份 XML、660/660，#254 的 #726 和 #727 为 DOCS。四次范围审计 errors 为空。桌面 BLOCKED_ENVIRONMENT，集中试玩暂缓。

## 目标及迁移决策

让内容作者能在改动前后查明哪些剧情、存档和演出会受影响，复现未触发原因，并从实际运行取得证据。保持正式 chapter-01-classified-v22、默认 chapter-01-integrated-01、SaveFile v4 和原有试玩入口。

暂缓正式迁移 F12.08。三条在场冲突均为可重复单句，没有一次性完成键或标记写入。删除后已观测完成数仍为 112，分母由 131 变为 128。D 的 bindings.csv 第 56 行仍引用 M03/npc_liuqinghe_treated 第一步，直接换底包还会影响历史候选摘要。保留冻结历史的重建校验，只对临时副本做演练。下次有实质内容更新再评估版本升级，未经授权不迁移。保留另外 16 个未观测事件和十条循环提示。

## 实施顺序与验收

| 阶段 | 范围 | 自动验收目标 |
| --- | --- | --- |
| 01 P0 | 两包差异和变更影响 | 真实加载，区分事件新增、删除、条件、动作、次序、标记和持久键变化，列出地图及规则资源影响。F12.08 只删指定三项。 |
| 02 P0 | 演出引用 | 检查 SAY 序号、身份、对白漂移、双人站位和孤立绑定。复现一条失效引用，在测试副本消除。原 361 句具名对白保留历史回归，清理副本预期 360 句，19 组 90 句双人绑定不变。 |
| 03 P0 | 版本存档互读 | 02–10 和章末实际磁盘档，v22 和候选自读与双向读取，历史 D 到综合版，综合版到隔离清理版。校验快照、目标、物品、队伍、再入和结局。拒绝损坏及异包，保护原槽。 |
| 04 P0 | 未触发诊断 | 只读解释在场、空间、重复策略、条件及优先级。共享运行时语义，区分 NPC 单分支与区域队列。 |
| 05 P1 | 有限动态可达性 | 在真实路线和稳定检查点观察角色、阻挡、自动区域和实际完成回执。静态风险、当前受阻、未观测和已完成分别报告。 |
| 06 P1 | 外置测试场景 | 从真实新局驱动移动、交互、选择、战斗、存读和断言。拒绝未知操作，报告场景和失败步骤。保留既有 Java 回归。 |
| 07 P1 | 演出时间线 | 展开动作、分支、并行、等待和对白身份，检查角色、镜头、环境与姿态的潜在问题。区分配置时间与实际耗时。 |
| 08 P1 | 工具整合 | 汇总入口、覆盖边界、负例和工程证据，检查产品 JAR 隔离。人工体验保留一次集中验收。 |

## 边界和工程门禁

先计划 PR，再按序推进可独立验证的增量。沿用现有 Ruleset、CI、全部历史测试。每次对齐 base、head、合并预览与实际 push，检查 plan、审计 errors、required build，FULL 下载并统计实际 XML，DOCS 不折算 JUnit。合并后核验 Main 再推进。仅在测试类路径提供工具，使用临时目录，不对源包写回，不注入标记或伪造实际剧情。对照只证明被测版本和路线，不承诺所有历史开发档兼容。自动化通过不代表 GPU、真实美术或玩家验收通过。

不覆盖高清母稿、历史候选，不关闭未验收 Issue。交易与当铺、村西出口、轻功、第二章、正式美术迁移、RC2 均暂缓。

## 01–03 · 版本验证入口

计划 [#255](https://github.com/valuetodays/rpg-next/pull/255) 的 PR #728 和 Main #729 均为 DOCS，范围审计通过。以下为此次工程验收范围，最终结果以两轮 FULL 为准。

- 根目录 `./gradlew storyDiff` 对照 v22 和临时 F12.08，另查 D 表是否引用已删除的动作。给一个目录时对照内置包与该目录，给两个目录时按旧、新顺序比较，例如 `./gradlew storyDiff --args="old/content-pack new/content-pack"`。只读清单内文件。EVENT 对照地图及事件 ID，ORDER 只比较共同事件，PERSIST 指 ONCE、每次进图及可写标记集合。SAY 和 ACTION 带原动作路径。CHAPTER 列非事件属性差异，地图、碰撞和规则等文件按字节提示复查，未推断每个数值的玩法影响。
- 同一包中检查不同事件的共同段，见 [F25.01 对应表与用法](f25-engine-capability-review.md)。用 `./gradlew storyDiff --args="--segments engine-gdx/src/test/resources/f13/warehouse.segments"` 核对四条仓房路线，可在参数末尾追加外置包目录。
- 已通过加载的包另比较身份、站位、同一发言者的文字变化。REVIEW_TEXT 可能是正常文案修订。失效动作等加载错误仍立即失败。默认演练单列 D_BINDING，历史绑定只用于该固定案例。
- `./gradlew storyCompatibility` 只接受自动生成的临时档。正式与候选分别用原完整路线，历史 D、综合版及其清理副本走真实交付给孩子的路线。各自形成九个检查点和章末档，验证四组正式/候选组合、D 到综合版、综合版和清理副本双向共七组。核对快照、目标、任务物品、领队、原档字节，重打一场仓房战、重返现场、重新走到结局。沿用损坏档和异包拒绝回归。
- 使用测试夹具按历史摘要先组装综合版，再复制清单内文件到临时目录。只在副本删除三事件及其属性，重载后逐项核对保留事件。校验 51 张占位图声明、双人身份和动作序号。未写回默认内容，未替换美术。实际安装、玩家档和实机显示不在本次演练范围内。

### 01–03 验收

| PR | base | head / 预合并 | PR CI | main | Main CI | 实测 |
| --- | --- | --- | --- | --- | --- | --- |
| [#255](https://github.com/valuetodays/rpg-next/pull/255) | 4d7d8335 | c108e589 / 715b432e | [#728](https://github.com/valuetodays/rpg-next/actions/runs/52119944967) | c6d3f15f | [#729](https://github.com/valuetodays/rpg-next/actions/runs/52120044769) | DOCS |
| [#256](https://github.com/valuetodays/rpg-next/pull/256) | c6d3f15f | 18c20cc0 / 7b365ead | [#731](https://github.com/valuetodays/rpg-next/actions/runs/52121074235) | dcdef3e2 | [#732](https://github.com/valuetodays/rpg-next/actions/runs/52121676131) | FULL 各 665/665 |

四轮审计 errors 均为空。两轮 FULL 各 143 份 XML，core 270、gdx 395，失败、错误、跳过均 0。较 #725 原有 660 个测试标识全部保留。两次均见七组 F13_COMPAT（每组九个检查点和一个章末档）、F13_BINDINGS、F13_DIFF、STORY_DOM_PASS 和 PLAYTEST_ISOLATION_PASS。清理前后无存档键变更，D 表新增失效引用仅 M03/npc_liuqinghe_treated 第一步。原综合版 361 句，清理副本 360 句，双人 19 组、90 句一致。当前证据支持继续保留隔离候选。未实际迁移，未执行个人美术和桌面试玩。

初次 [#730](https://github.com/valuetodays/rpg-next/actions/runs/52120444891) 两项失败，修正了路径加载器 IOException 包装断言及 C 版纸鸢改写导致的 D 表既有差异。实际综合版另独立核对全部绑定。[Main #732 首次](https://github.com/valuetodays/rpg-next/actions/runs/52121676131/attempts/1) 已见 DOM 通过，JUnit 清理 chrome.log 和 dom.html 时被 Windows 文件占用阻断。相同提交重跑失败任务，第 2 次成功。04–08 中对两个临时输出做有界清理重试，保留原 DOM 断言、错误传播和清理要求。

## 04–05 · 解释当前交互和路径

在综合试玩 V 面板用 B/N 翻页。面前一格的候选以问号开头。NPC preview 为当前唯一入选的演员分支，behind 指明抢先的分支，region preview 仅供预览。区域事件执行期间前一个动作可能改变后一个分支。BUSY 指当前有活动、队列或模式限制，USED 指一次性资格已使用。标记、银两、背包阈值、主角穿戴、队员和区域条件分别报告。运行时匹配和预览通过测试类路径访问，不送入新的触发事实，不消耗事件。

场景中的 scan 在稳定点从玩家当前位置搜索四邻格。冻结当前角色与移动预约，按玩家资格、重复策略和非空间条件筛选 ENTER 足迹。ABSENT 表示目标演员不在场，OCCUPIED 表示交互区域暂时被占用。CLEAR 表示有路径避开上述区域，CROSSES_ENTER 表示需经过，SEPARATED 表示本次快照未找到通路。括号中的条件按当前站位判断。未模拟未来演员走动、进入时机、LEAVE 及路径中的标记变化，不能证明全局不可达。完成以实际 COMPLETED 为准。原静态 storyAudit 仍从全部出生点出发。

## 06 · 外置自动化路线

根目录 `./gradlew storyReplay` 重放[首诊到纸鸢战及读档](../../engine-gdx/src/test/resources/f13/kite.story)。也可运行 `./gradlew storyReplay --args="my-route.story"`。外置的是测试步骤，目标内容固定为内置 v22。UTF-8 每行一条，以空白分隔，空行和以 # 开头的行忽略。失败显示文件名、行号、地图、步骤和原因。脚本没有执行系统命令、任意读写档位、传送或注入状态的指令。

| 操作 | 参数及语义 |
| --- | --- |
| checkpoint | 首条可选 02–10，先从新局重放完整路线生成临时档，再恢复对应位置。默认直接从新局开始。 |
| door | 区域、目的地图、出生点。沿正常路径触碰切图并断言到达。 |
| talk / region / enter | 角色或区域、预期事件 ID。分别面向演员、面向区域、走进区域，校验实际启动。 |
| drain / choose / battle | drain 推进普通对白到稳定边界或战斗，默认确认。要明确选择时先用 choose 加 confirm、cancel 或选项 ID。battle 加遭遇 ID，走测试驱动的真实胜利分支。 |
| saveReload / scan | 无参数。临时档落盘重读并核对完整快照，或输出当前交互可达性。 |
| map / mode / silver / complete | 期望地图、模式、银两或本图有限历史中已完成的事件 ID。 |
| flag / party / actor / equip | ID 和 true 或 false，检查剧情标记、永久队员、地图演员或主角实际穿戴。 |
| bag / task | 物品 ID 和数量，或任务 ID 和 NOT_STARTED、ACTIVE、COMPLETE。 |

例：从章末前真实档确认离村，再读回完成档。

```text
checkpoint 10
enter chapter_exit chapter_finish
choose confirm
drain
mode ENDING
saveReload
```

## 07–08 · 演出和工具整合

`./gradlew storyBrowser` 在原事件详情内展示演出时间线。动作路径保留分支、并行子序号。并行延迟相对于该组起点，等待、画面、特效显示配置秒数。对白显示绑定身份、表情和输入等待。顶层显式离场后同 ID 引用、未复位的姿态、镜头、环境和黑屏仅供复查，跨图继承及引擎自动恢复可能合理。超过 40 个码点提示检查换行，实际字号、窗口、DPI 和渲染效果仍需集中试玩。离线页不请求外部服务，外置包不使用内置包回执。

版本变更先用 storyDiff 查变更，再用 storyCompatibility 检查固定样本。编写剧情时用 storyAudit、storyBrowser 和 storyReplay，最后从原 playtest 入口集中试玩。新增工具及场景文件均纳入产品 JAR 泄漏检查。保留历史回归和全部暂缓项。

### 04–08 工程验收与交接

| PR | base | head / 预合并 | PR CI | main | Main CI | 实测 |
| --- | --- | --- | --- | --- | --- | --- |
| [#257](https://github.com/valuetodays/rpg-next/pull/257) | dcdef3e2 | 0e480042 / aabdeb77 | [#733](https://github.com/valuetodays/rpg-next/actions/runs/52122950755) | 6695c14a | [#734](https://github.com/valuetodays/rpg-next/actions/runs/52123477521) | FULL 各 671/671 |

工程提交 [6695c14a](https://github.com/valuetodays/rpg-next/commit/6695c14a5fa458a6042c23ebb654fdf9167878bc)。两轮均核对实际 checkout、plan、scope-audit 和 required build，errors 为空。分别解析 144 份 XML，engine-core 49 份 270 项、engine-gdx 95 份 401 项，失败、错误及跳过均为 0。两轮测试名称集合一致，相对 Main #725 保留 660 项，新增 11 项，其中 01–03 五项、04–08 六项。

| 证据 | 两轮结果 |
| --- | --- |
| F13_REPLAY | 内置纸鸢样本 37 步到 M04，外置中文含空格文件 5 步，章末 12 步含取消、读档、重试确认及完成档读回。未知操作、错误参数、错误条件及非法检查点均有拒绝回归。 |
| F13_ACCESS | 08 仓房战前，包装纸入口 CROSSES_ENTER。09 战后 CLEAR，短刀男子不在场。另验药铺柜台隔断、柳退场、客栈老板优先分支与真实调度一致。 |
| F13_TIMELINE / STORY_DOM_PASS | 正式 131 事件生成，Chrome 核对首诊时间线、输入提示和既有筛选、跳转及覆盖操作。两轮均正常清理。 |
| F13_DIFF / F13_BINDINGS / F13_COMPAT | 新增一处 D 绑定失效，清理后 360 句具名对白，90 句同屏保留。七组各十个读档断言及战斗、再入回归通过。 |
| STORY_CLEANUP_PASS / PLAYTEST_ISOLATION_PASS | 隔离候选 112/128、246 条关联、10 条提示、4 个地图入口风险。产品 JAR 检查通过，既有内容更新和回退门禁保留。 |

工程验收覆盖 Java 入口或对应方法，未逐条手工启动 Gradle 命令。重放以第一章正式包和现有测试驱动为界。选择分支实测为章末 CONFIRM 的取消及确认，未将其他测试的多选覆盖归入该样本。路径分析仅限真实时点快照。桌面回执 BLOCKED_ENVIRONMENT，不能确认实际美术、DPI、键盘、窗口及演出观感。后续仍合并到[第一章统一试玩](chapter-01-integrated-playtest.md)收集反馈，附加观察 V 面板在药铺或客栈面前的分支解释。不要求单独试玩。

F13.01–08 工程完成。正式 v22 仍为 112/131，综合试玩仍为 chapter-01-integrated-01。候选不转正，未新增章节、发布或关闭玩家反馈。下一轮研发范围另定。
