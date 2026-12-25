# F10 · 第一章第二轮实机反馈与分阶段实施计划

日期：2026-12-24。状态：**正式规划，研发暂停，等待用户明确启动 F10.01。**

## 1. 基线、证据与范围

用户结束本轮问题收集，明确要求先形成正式设计与实施计划，优先建设调试小屋，暂缓沈柳正式入队剧情，先不研发。此次只修改 Markdown，不改 Java、测试、地图、正式内容、CI、Ruleset 或资源，不发布 RC2、不开展正式美术/音效或第二章，也不冻结第一章。

- 实测工程基线为正式 v9、`2d7c150d8883debad8601bacc99e91c08ccdb174`。F09.01 [PR #115](https://github.com/valuetodays/rpg-next/pull/115) / [PR CI #462](https://github.com/valuetodays/rpg-next/actions/runs/51525762390) / [main CI #463](https://github.com/valuetodays/rpg-next/actions/runs/51530961115) FULL SUCCESS，443/443 JUnit。
- [F09 实际证据](f09-consolidated-playtest-regression.md)：F09.02 本地全套 PASS，443 JUnit（235 core、208 gdx）、35 policy、五工程阶段及两补充阶段 exit 0；真实 Windows 桌面 PASS，耗时 179.883s。本地 ZIP SHA-256 与详细步骤见原记录。工程通过不代表体验通过。
- 当前 main `e21253e12d4df8ffbc88fce8d33cf7980fa61307`，[main #467](https://github.com/valuetodays/rpg-next/actions/runs/51534843093) DOCS SUCCESS；此为文档证据提交，不改实测工程基线。已核查 Issue #118–134 全部 open 及补充评论。F09.02 玩家反馈已收集，存在体验不合格项；未明确确认的音频、完整结章、其他矩阵项不记 PASS；不关闭 #75–79 或旧 #1/#2/#13。#122 暂缓；其余也只是计划，不是已实施或已验收。
- 目标：消除实际体验障碍，补齐通用引擎能力及地图规范，使后续章节普通内容依靠外置地图、脚本、配置与资产完成。已有能力优先复用，先审计再决定最小 Java 变更；不得为单一剧情硬编码，不引入新脚本语言或大型框架。

## 2. 反馈清单及分派

下表的优先级为计划编排，不是故障严重度实测排名。所有项保留原 Issue 与评论，确认规则和候选实现分开；不根据截图推断未核实的根因。

| Issue | 用户观察/确认方向 | 分派 |
| --- | --- | --- |
| [#118](https://github.com/valuetodays/rpg-next/issues/118) | 小屋 E 出门与触碰提示冲突；统一门前可行走六芒星、触碰传送、落点与朝向 | F10.03 |
| [#119](https://github.com/valuetodays/rpg-next/issues/119) | 「提及纸鸢的孩子」改为「爱玩的小孩子」，不提前泄露线索 | F10.04C |
| [#120](https://github.com/valuetodays/rpg-next/issues/120) | 药铺、装备铺商店文字漂移；经营者正前方单格交易目标、固定标识 | F10.05A、F10.07B |
| [#121](https://github.com/valuetodays/rpg-next/issues/121) | 装备铺有独立小屋，墙上剑/刀/铠甲为背景 | F10.07B |
| [#122](https://github.com/valuetodays/rpg-next/issues/122) | 沈柳正式入队前应有共同经历；角色直接出现的观感 | **暂缓，独立剧情讨论** |
| [#123](https://github.com/valuetodays/rpg-next/issues/123) | 白沿草任务开放后显现，成功采集后消失；通用地图物件 | F10.06A/B |
| [#124](https://github.com/valuetodays/rpg-next/issues/124) | 地图宝箱、开箱状态与奖励 | F10.06C |
| [#125](https://github.com/valuetodays/rpg-next/issues/125) | 自然障碍表达不可走区域，邻图同一物体半边拼接 | F10.07A |
| [#126](https://github.com/valuetodays/rpg-next/issues/126) | 区分主线/支线/传送图标；提示当前可触发事件，减少反复试探 | F10.05B |
| [#127](https://github.com/valuetodays/rpg-next/issues/127) | 妇人先说去门外，却在对白结束瞬间消失 | F10.04A |
| [#128](https://github.com/valuetodays/rpg-next/issues/128) | 老人必须实际进屋，再开始沈柳私下对白 | F10.04B |
| [#129](https://github.com/valuetodays/rpg-next/issues/129) | 纸鸢战后男子快速逃跑已看到；「算你们厉害！」没看到 | F10.02A |
| [#130](https://github.com/valuetodays/rpg-next/issues/130) | 获得5两未见、花费2两及物品提示过快、位置太靠上；至少实际显示2秒，不可按键跳过 | F10.02B |
| [#131](https://github.com/valuetodays/rpg-next/issues/131) | 外置2–4项对话选择，单层分支，不嵌套 IF | F10.08 |
| [#132](https://github.com/valuetodays/rpg-next/issues/132) | 可重复触发真实引擎/UI的独立调试小屋 | **F10.01 优先** |
| [#133](https://github.com/valuetodays/rpg-next/issues/133) | 周师傅居所及常住居民生活空间可信度 | F10.07A/B |
| [#134](https://github.com/valuetodays/rpg-next/issues/134) | 梁平是梁婶儿子，但多次试玩仍未识别；首次提及明确关系 | F10.04C |
| [#152](https://github.com/valuetodays/rpg-next/issues/152) | 剧情可临时让在队队员不出战，战后恢复资格 | F10.10（新增独立待办，未实施） |

## 3. 建设顺序与门禁

F10 为本轮规划编号（不是用户已授权实施的编号）。每个阶段再细分必要小 PR，通过准确 PR/main CI 后方可下一阶段。**当前只做本文件及交接链接；F10.01 等待明确启动。** 不要求用户每个小 PR 人工验收；在调试小屋集中验证 UI，并在 F10.09 进行同一实际基线集中回归。需要产品决定的部分列于第 5 节。

| 顺序 | 阶段 | 内容与依赖 | 阶段退出条件 |
| --- | --- | --- | --- |
| 0 | F10.00 | 本轮正式规划 | DOCS PR/main gate，全部17项可追踪；不写功能 |
| 1 | F10.01A/B | 调试小屋：先隔离入口与可重复会话，再用现有真实指令接入功能点 | 安全隔离、重置、真实 UI、独立启动；无正式内容变更 |
| 2 | F10.02A/B | 输入衔接与资源提示：#129、#130，利用调试场景复现并修复 | 胜利后对白不被吞；每项反馈至少2秒且不被跳过 |
| 3 | F10.03A/B | 门与传送标准：先盘点正式门/独立 NPC passage，再隔离验证并迁移正式门 | 可走格、落点朝向、双向和玩家/NPC 不误触发 |
| 4 | F10.04A/B/C | #127 妇人真实出门、#128 老人先回家、#119/#134 文本可读性 | 复用已验证跨图事务；真实离场后对白，守卫/存档/原剧情保留 |
| 5 | F10.05A/B | #120 稳定单格商店标记，#126 主支线任务资格提示 | 统一资格与固定目标，商店经营者正前方，真实可交互，角色/标签不漂移 |
| 6 | F10.06A/B/C/D | #123 通用地图物件与白沿草；#124 宝箱隔离样板及正式接入候选 | 配置、状态、事务和存档验证；正式宝箱位置/数量/奖励另行决定 |
| 7 | F10.07A/B | #125 邻图边界与自然障碍、#133 村庄整体空间和周师傅居所规划；#121 装备铺接入，复用已通过门/标记/装饰契约 | 先全图规划再落地，邻图连续、通路完整、原剧情交易不变 |
| 8 | F10.08A/B | #131 2–4项单层选择，隔离实现/调试小屋示例 | 外置脚本验证，输入与一次性执行正确，不改正式第一章剧本 |
| 9 | F10.09 | 同一正式包及独立调试包的综合工程回归，集中玩家验收 | 现有443项全部保留、新增断言、真实桌面证据、玩家反馈明确记录 |
| 待排期 | F10.10 | #152 剧情临时限制参战资格 | 单场及恢复契约、队伍与参战集合分离；先隔离验证，无正式剧情变更 |
| 延后 | F10-D1 | #122 沈柳正式入队、相识与共同经历 | 仅独立讨论，未授权不实施；不以移动、重复生成修补替代剧情决定 |

F10.03、F10.05、F10.06 的隔离契约可先在调试小屋验证，不依赖装备铺正式建筑。F10.05A 可先对露天装备摊采用同一标记契约；F10.07B 迁入店屋后再验证。F10.07A 的空间规划需尊重 F10.03 门规范及已有 M08 尺寸。F10.06C 若正式宝箱配置尚无产品决定，隔离样板可验收、正式接入标待确认，不得捏造奖励方案。涉及新的正式资源版本时按既有打包/回退契约提升 revision，不预定无依据编号。

## 4. 正式设计契约与专项验收

### 4.1 F10.01 · 独立调试小屋（优先）

**用途：** 不重走第一章便可反复验证真实引擎、UI 和边界状态。先审计 EventFixtures、ExperimentMap、BlockoutMapPreviewGame、外置 fixture、启动参数与存档路径；选择显式开发启动入口或独立内容包，不先指定实现。目录、命令、参数及资源清单由 F10.01A 详细设计确定；不得误进入正式 manifest、正常新游戏入口、正式安装包或正式存档。使用独立 session、测试存档目录及初始资源，验证隔离与重置；正常游戏及测试数据相互不可污染。界面使用正常生产渲染/事件/真实收支，不伪造输出。

初期一间小屋、固定单格目标、靠近按 E；功能点可重复试验或重置，不改变正式事件的 ONCE 规则。先用已有能力，某项尚无能力时明示未接入，不阻塞基本小屋，也不为测试建设新的完整地图编辑器。

| 功能点 | 实际验收 |
| --- | --- |
| 获得5两、消耗2两、余额不足 | 真正余额变化、无失败成功提示、重复/重置 |
| 物品取得/消耗、连续多条收据 | 背包与提示一致，不覆盖，截图可读 |
| 宝箱样板 | 首次领取、再次交互、恢复隔离状态；正式地图另议 |
| 商店购买/出售/失败 | 真实价格、交易 UI、资源反馈 |
| 普通对白、战斗回地图/对白 | 真实输入、确认和可见性；需要时补增量场景 |
| 选择对白及地图物件 | 相关引擎能力后续完成再接入 |
| 重置/观察 | 一键返回测试初始状态；专用暂停观察/停帧是否必要待详细设计，不影响正式2秒契约 |

验收至少证明测试入口不出现在正式 UI、正式存档不变、独立重置/重复结果可测、开发包与发布包隔离、普通启动不回归。实际桌面供集中截图；不给每个小功能新增强制人工门禁。启动命令等实施后给出，附预计耗时。

### 4.2 F10.02 · 输入和资源时间契约

- #129 已核对正式 `kite_tree` action14 BATTLE → 15 SAY「算你们厉害！」 → 16 MOVE RIGHT speed=3 → 17 DESPAWN。用户只未见 SAY，快跑已经看到；不是缺配置，按键重复消费只是候选根因。用同一输入链复现胜利/结算关闭/返回地图，核查 SAY 是否渲染且等新一次确认（E/Enter/Space，含长按/释放），才允许 MOVE。保留原对白、快跑、一次性纸鸢提交、领队 scope、失败重试及后续场景；不以额外重复对白、任意 sleep 掩盖问题。
- #130 现有 [F07.03](f07-03-resource-feedback.md) 是 1.8 秒非阻塞 FIFO，但允许交易替换及上下文清除；自动化已经证明 +5/-2 receipt，而非实际可见。新最小时间为**每条真实成功反馈从首次可见起至少 2.0 秒**，E/Enter/Space 等不允许跳过或覆盖，连续收支与物品多条要有序可见；无失败/取消/未提交的成功提示，读档不重播历史。界面位置用户反映太靠上，调试小屋实测后设计清晰安全区，不能遮挡重要对白和菜单。
- 采用确定性时间/显示层输入测试和真实路线测试；检查商店、地图与对白切换、战斗结算避免重复奖励。具体移动/剧情是否冻结、多个收据是否合并以及清除/强制关闭边界，详细设计中明确；原则不应为资源反馈无必要锁住整个游戏，但不得让实际可见时间不足。

### 4.3 F10.03 · 门与传送全局契约

- 普通地图门全部触碰单格六芒星，不需 E；标记位于门前实际可走格，门作为建筑视觉元素，不能把图标嵌入阻挡墙体。F08.02B1 旧墙门 (0,2)、出生 (1,3) 为历史设计；不可仅把 INTERACT 改成 ENTER 留下不可达格。
- 落点为目的地图传送格沿进入方向的一格（西门右、东门左、北门下、南门上），面向进入方向；即 M08 西门新六芒星右侧一格向右。明确可达、无默认 NPC/静态障碍、无自动反向传送，并校验全部普通门双向、存读档、被占状态。特殊剧情转场不得未经确认取消其确认语义。
- NPC 独立 passage 与玩家触发格继续安全隔离，NPC 不调用玩家 TRANSFER。先盘点正式全图和隔离验证再迁移，保留老人 3×3 外观、8×7 室内与回访；若确实需要调整路径/锚点，明确迁移影响、原守卫及测试不减少。

### 4.4 F10.04 · 剧情动作与人物可读性

- #127 正式 Q02 交付 action14 SAY 妇人先到门外，随后 15–19 沈柳对白，23 提交 waiting_inside=false；用户确认人先不走、结尾突然消失。重排真实转身、逐格走出药铺及跨图，再开始沈柳私下对白；复用 F06/F08 能力，核查 M01/M03 两槽同一身份。
- #128 Q03 送信 action15–17 向北走三格、18–31 沈柳对白、35 NPC_CROSS_COMMIT 归家。用户确认必须看到老人进屋后才继续沈柳对白。保留「家里又不是没他的床」、两床、原对白与后续回家日常，不要求走出屏幕。两项均应详细设计安全事务与 continuation，不能简单前移最终提交造成堵塞时误完成、遗失信件/药草或重复/丢失后续对白。验证双向占用安全、唯一身份、失败/取消/保存恢复、原领队 scope 和真实主支线。
- #119 展示名统一「爱玩的小孩子」，不改人物 ID 和任务逻辑；#134 梁平为梁婶儿子，缺席人物；首次提及尚未明确母子关系，直至回报才说「我是他娘」。候选在原句自然加入「我儿子梁平」，具体措辞待详细剧本核对。保留事故、长期送药与不原谅的关系、隐性银两呼应，不能替玩家剧透未经历事实，也不让梁平现身或重写剧情。
- #122 暂缓：不改沈柳正式入队、领队、编队与支线先决条件，不把这一项当本轮局部修复，也不认定截图重复生成根因。

- 2026-12-24 追加用户反馈：先以 F10.02B1 修复串行消息滞后，普通/紧急可见叠加，独立至少2秒；地图 INFO/SUCCESS 暂停玩家移动与新E输入0.5秒，WARN/ERROR 不暂停，商店不中断交易；满位相同计数，不同溢出等待。详见 [B1 设计](f10-01b-debug-room-stations.md)。真实可见性及整体 F10.02B 验收仍待完成。

- 2026-12-25 F10.04B 实施见 [老人实际归家后私下对白](f10-04b-elder-return-before-private-dialogue.md)：正式 v13 候选复用 A2b 的预检续演；待 FULL PR/main、实际玩家集中验收。保留 #128 开放。

- 2026-12-25 F10.04C [人物称谓与关系可读性](f10-04c-character-readability.md)：正式 v14 候选，仅显示名及首次介绍措辞；不改任务或生产 Java。待 FULL PR/main、实际玩家集中验收，#119/#134 开放。

### 4.5 F10.05 · 统一事件资格与提示

- 传送：六芒星；主线任务/支线任务用不同形状 icon，色彩仅辅助。商店用独立固定文字/标识；采集用物件 sprite 和单格提示。图标样式及配色先用占位，正式美术待决。
- #120 药铺和装备铺均有漂移反馈；标签固定于地图目标格，不随玩家位置、候选格或朝向漂移（正常相机平移不属缺陷）。经营者正前方柜台设单格目标，顾客侧合法落脚/朝向，E 交易；保证药铺左柜台原主支线可达、对白优先级不变。单格表示与底层合法站位/区域触发区别对待，不通过隐藏其他真正可触发格或缩减复杂剧情区域蒙混。
- #126 接取、推进、交付时以真实资格、队伍、旗标、阶段、完成/重复、当前地图与优先级统一推导；远处提示可发现而非声称能立即交互，近处结合实际面向/可用交互。未开放/完成消失或移动到下一目标，未知剧情不泄露。Q02 交白沿草左柜台提示明确。截图处于对白内，不能断言对白内应显示；在普通探索状态核实，剧情中避免 UI 干扰。审计 investigationMarkers/shop markers/StoryJournal 与 EventMatcher，避免两套资格逻辑。
- 自动化真实 Q01/Q02/Q03 主支线、多事件同地、商店交易、状态/队伍变化、读档及菜单/对白恢复；实际桌面检查固定锚点、单格、主支线区分与位置可读。

F10.05A 分两批： [A1 固定商店文字锚点](f10-05a1-fixed-shop-marker-anchor.md) 先分离标签位置与真实动态资格，不改变现有地图和交易格；A2 独立审计并正式迁移掌柜正前方单格，保留药铺左柜台主支线，不以隐藏真实交易候选格代替迁移。两批均须 FULL PR/main；桌面集中验收前保留 #120。

F10.05B 分两批： [B1 通用交互资格投影](f10-05b1-interaction-target-projection.md) 先共享实际调度的 NPC 分支选择与重复规则，并以显式事件集合查询真实局部交互格；B2 再配置正式主/支线标识、替换现有探索调查渲染及区分传送，验证各阶段与近处 E 提示。B1 不改变正式 v15 或现有 HUD，#126 不关闭，两批均验 FULL PR/main。

[B2 正式任务标识](f10-05b2-formal-task-markers.md)：正式 v16 候选为交互事件声明可选 taskHint，将 B1 唯一合法目标投影收敛到一个固定可交互格/NPC 锚点；分离实际面向的 E 状态，图形区分主、支、调查，保留传送六芒星。旧资源无显式标识保留旧探索调查 UI，后续正式章节外置配置。#126 实机集中验收前不关闭。

[A2 正式单格交易柜台](f10-05a2-single-cell-shop-counters.md)：M01 与 M03 均为顾客侧 UP 面向真实柜台单格；M03 中央凹位保留经营者位置、原左侧主支线、六格主线覆盖及所有事件脚本，正式内容 v15 候选；实际桌面待集中验收。

### 4.6 F10.06 · 外置地图物件和宝箱

2026-12-25：C 工程完成（523 JUnit；PR #164 / CI #535/#536 FULL）。D [调试小屋物件接入](f10-06d-debug-room-map-objects.md) 工程完成（525 JUnit；PR #165 / CI #537/#538 FULL）：复用现有12站中的普通物件、单宝箱和组合宝箱；仅隔离资源及测试改动，原奖励、地图、正式 v17 不改。新增2项回归（实际525），FULL PR/main 已通过；桌面视觉验收及正式宝箱方案仍待定。

2026-12-25：B 工程完成（518 JUnit），C [隔离宝箱生命周期](f10-06c-chest-object-lifecycle.md) 候选，kind=CHEST 绑定单格 ONCE LOOT，成功后保留空箱外观，复用原奖励事务及完成键，仅隔离资源副本，正式 v17 不变。正式宝箱位置、数量、奖励和是否需要钥匙未定；D 再接入调试小屋。

2026-12-25：A 已通过 FULL PR/main（517 JUnit），B [正式白沿草配置](f10-06b-formal-herb-object.md) 候选 v17，M04 (17,8) 关联 q02_collect，原有事件条件及剧情不改，暂用既有占位外观；C/D 后续分批。

2026-12-25 分批实施：A [通用物件目录与显示生命周期](f10-06a-map-object-lifecycle.md)，B 正式白沿草配置迁移，C 外置宝箱隔离样板及事务/存档契约，D 调试小屋接入。A 不改正式内容版 v16，B/C/D 分批独立验证；正式宝箱奖励、数量、位置和已开外观仍待决。

- #123 先审计现有静态图块、演员、ShowProp、任务物品与标记。候选统一稳定对象 ID、地图坐标/脚部锚点、外置图像、显示资格、交互、碰撞策略和可见生命周期；不引入完整 ECS 或新脚本语言。纯装饰可仅静态图块，不强迫所有墙上装备拥有收集状态。真实事件执行成功才提交状态，失败/取消不可错误消失，切图/当前存档一致。
- 白沿草：M04 q02_herb 单格交互，现有 q02_clue、队伍及其他条件；采集阶段开放时显现明显图/单格提示，提交 q02_collected 后消失（不是等交付），故事物品原语义不改，不对未开放任务泄露线索。
- #124 当前 GameSession.lootMarkers、StoryArt 临时宝箱、旧 chapter-01-base 样板有 LOOT；正式 v9 map-content 未发现 loot/chest 配置。先审计与复用，隔离验证外置宝箱未开/已开、首次奖励及不重复、容量/失败策略、状态持久。已开仍留空箱为候选，奖励/数量/位置、钥匙等另行决策，未确认不接入正式地图。
- 调试小屋分别添加获得、消耗、宝箱及地图状态点；验证失败原子性、真实收据与两秒显示既有契约，以及 native E05 内容替换/回退；地图物件图像先占位，不制作正式资源。

### 4.7 F10.07 · 村落生活空间与相邻地图

2026-12-25：F10.07B2b1 [PR #173](https://github.com/valuetodays/rpg-next/pull/173) / [PR CI #554](https://github.com/valuetodays/rpg-next/actions/runs/51755029665) / [main CI #555](https://github.com/valuetodays/rpg-next/actions/runs/51756442647) FULL SUCCESS，main `fb6930d4893dcdb73b205da91acf248566cd81a4`，实际 XML 两次均544/544（255 core、289 gdx），0 failure/error/skip，audit errors=[]、desktop BLOCKED_ENVIRONMENT。[PR 证据](https://github.com/valuetodays/rpg-next/pull/173#issuecomment-8061192018)。B2b2 正式 v20 候选：原样采用 B1 的 M01/M09/art，manifest revision v20，章配置仅在 B1 上追加 B2a 迁移规则；M01 露天柜台退役，M09 室内独立交易、门与朝向不变，原台词/价格/任务保留。历史 v19 快照不变，现行地图、门、商店、整章回归更新，保留544旧测试并新增2项（预计546，255 core/291 gdx），真实安装/旧档正向迁移/新档重读/原档回退/不相关地图兼容/错误锚点拒绝。生产 Java、CI、Ruleset 不变；待 FULL PR/main，不保证 v20 新档反向读取 v19，保留更新前存档；实际桌面待集中验收，#121 等不关闭。F10.09B、F10.10、#122、正式美术、第二章、RC2 暂缓。 [B2b2](f10-07b2b2-formal-equipment-shop.md)。

2026-12-25：F10.07B2a [PR #172](https://github.com/valuetodays/rpg-next/pull/172) / [PR CI #552](https://github.com/valuetodays/rpg-next/actions/runs/51752051625) / [main CI #553](https://github.com/valuetodays/rpg-next/actions/runs/51753795062) FULL SUCCESS，main `db88f9646a324bba2525ca05c69db9faa3fe7402`，两次实际 XML 均542/542（255 core、287 gdx），0 failure/error/skip；EquipmentShopInteriorCandidateTest 6/6，audit errors=[]、desktop BLOCKED_ENVIRONMENT。[证据](https://github.com/valuetodays/rpg-next/pull/172#issuecomment-8060905449)。B2b1 候选冻结正式 v19 完整19个 manifest 文件的原 Git blob（包括图块/人物占位 PNG），只在 gdx 测试资源中；HistoricalV19 不回退当前资源，历史 B1/B2a、A2/A3/A4/A4b、规则/旧安装回归改用固定包，原断言保留。新增2项（预计544，core255/gdx289），检查全部 blob 指纹、真实安装及当前 v19 字节同一性。不改生产资源、生产 Java、CI；FULL PR/main 通过后 B2b2 才升级正式 v20、调整受影响的现行商店/门/地图/整章测试并增加 v20 回归。仍待真实桌面验收，#121 等不关闭；F10.09B、F10.10、#122、正式美术、第二章、RC2 暂缓。 [B2b1](f10-07b2b1-frozen-v19-regression-pack.md)。

2026-12-25：F10.07B1 [PR #171](https://github.com/valuetodays/rpg-next/pull/171) / [PR CI #549](https://github.com/valuetodays/rpg-next/actions/runs/51740163503) / [main CI #550](https://github.com/valuetodays/rpg-next/actions/runs/51745482665) FULL SUCCESS，main `8889555c2c9ca4afd2e66570586b269b101bb524`，两次实际 XML 均539/539（255 core、284 gdx），0 failure/error/skip，EquipmentShopInteriorCandidateTest 3/3，audit errors=[]、desktop BLOCKED_ENVIRONMENT。[证据](https://github.com/valuetodays/rpg-next/pull/171#issuecomment-8059855988)。 B2a 隔离候选：可选外置固定本地 NPC 迁移规则，专门识别旧 M01 equipment_vendor (31,13) 并仅移除其位置/朝向，校验旧完整占用及原3格柜台、目标 M09 固定唯一 NPC；剩余存档继续原严格 restore。无规则原有拒绝行为不变，存档格式4不变、无版本来源证明、无需手改档，旧档原文件不改。正式 v19 不变；保留539旧测试，新增3项（预计542）；待 FULL PR/main 后 B2b 正式迁移。反向读取新 M01/M09 档不保证兼容，保留更新前存档；真实桌面待集中验收。F10.09B、F10.10、#122、正式美术、第二章、RC2 暂缓，不关闭反馈。 [B2a](f10-07b2a-static-npc-save-relocation.md)。

2026-12-25：F10.07A4b [PR #170](https://github.com/valuetodays/rpg-next/pull/170) / [PR CI #547](https://github.com/valuetodays/rpg-next/actions/runs/51733397598) / [main CI #548](https://github.com/valuetodays/rpg-next/actions/runs/51733941125) FULL SUCCESS，main `aaa3353c68e448c5b6a4a52eafd0d6e8adc50d4e`，实际 XML 两次均536/536（255 core、281 gdx），0 failure/error/skip；VillageLivingSpaceMigrationTest 2/2，audit errors=[]、desktop BLOCKED_ENVIRONMENT。[证据](https://github.com/valuetodays/rpg-next/pull/170#issuecomment-8058408188)。 B1 隔离候选：M01 东南既有建筑西侧单格门 (34,8)、回村 (33,8) LEFT，M09 10×8 独立室内入口 (1,3)、落点 (2,3) RIGHT。原露天3格柜台移除，不新增室外阻挡；同一 equipment_vendor、equipment_shop 与原台词/价格迁至室内，柜台 (5..7,4)、唯一交易 (6,4)、掌柜 (6,5)；墙侧三处剑/刀/甲陈列占位无交互。正式 v19 完全不动，零生产 Java/CI 变更，保留536旧测试、预计新增3项（539），含旧 M01 存档角色不匹配安全拒绝与原版本回退；正式迁移前须决定/验证旧档策略，不放宽校验。待 FULL PR/main；不把占位当真实武器图、不关闭反馈。F10.09B、F10.10、#122、正式美术、第二章、RC2 暂缓。 [B1](f10-07b1-equipment-shop-interior.md)。

2026-12-25：F10.07A4 [PR #169](https://github.com/valuetodays/rpg-next/pull/169) / [PR CI #545](https://github.com/valuetodays/rpg-next/actions/runs/51732084065) / [main CI #546](https://github.com/valuetodays/rpg-next/actions/runs/51732644418) FULL SUCCESS，main `40eb2c40c08da36730e41726a84a0f07f404f470`，两次实际 XML 均534/534（255 core、279 gdx），0 failure/error/skip，VillageLivingSpaceCandidateTest 3/3，audit errors=[]、desktop BLOCKED_ENVIRONMENT。[合并后证据](https://github.com/valuetodays/rpg-next/pull/169#issuecomment-8057327229)。 A4b 正式 v19 候选：不采用 A4 新增12阻挡格方案，改利用西南原民居东侧 (7,6..9) 及四处既有外墙，32个 Entities 格（均原阻挡），零新增阻挡/零可达变化、所有对象层及其他资源/事件/朝向/经济不变。保留 A4 fixture、v17/v18 历史资源及全部534旧测试，新增2项（预计536）验证正式包逐格、原12格的真实 v18 磁盘存档逐个加载 v19、回退及再激活，不放宽恢复校验。周师傅站位不动，归属仍为作者外观规划，未实现可进室内或玩家可识别房主标识，实际视觉待集中验收。零生产 Java/CI 改动。待 FULL PR/main 后 F10.07B；#133/#125/#121/#123/#124/#132 不关闭，F10.09B、F10.10、#122、正式美术、第二章、RC2 暂缓。 [A4b 正式迁移](f10-07a4b-formal-living-space.md)。

2026-12-25：F10.07A3 [PR #168](https://github.com/valuetodays/rpg-next/pull/168) / [PR CI #543](https://github.com/valuetodays/rpg-next/actions/runs/51730158846) / [main CI #544](https://github.com/valuetodays/rpg-next/actions/runs/51730764981) FULL SUCCESS，main `7d85b91af3a4afde8bb6ce90fb3fd28e57c14d1c`，实际 XML 两次均531/531（255 core、276 gdx），0 failure/error/skip，NaturalBoundaryCandidateTest 6/6，audit errors=[]，desktop BLOCKED_ENVIRONMENT。[合并后证据](https://github.com/valuetodays/rpg-next/pull/168#issuecomment-8057091608)。 A4 隔离 M01 候选：西岸南侧 (19..22,8..10) 4×3 周师傅居所兼修补空间，(23,8..12) 可走生活小路，四处既有民居外墙/窗占位；新增12格阻挡，静态可达1110→1098（仅扣除建筑12格），原门/演员/脚本/经济、M08 和正式 v18 不变。保留531旧测试、新增3项（预计534），待 FULL PR/main；旧存档若位于新增占地则有兼容风险，正式迁移前须处理，不宣称已兼容。外观占位，归属为此候选作者设计，非正式可进室内或真实视觉验收。#133/#125/#121/#123/#124/#132 仍开放；F10.09B、F10.10、#122、正式美术、第二章、RC2 暂缓。 [A4 村落生活空间候选](f10-07a4-village-living-space-candidate.md)。

2026-12-25：A2 隔离工程完成（PR #167 / #541/#542 FULL，529/529）。[A3 正式自然边界迁移](f10-07a3-formal-natural-boundary.md) 候选 v18，将验证的两张 TMJ 复制至正式资源；仅视觉图层和 revision，原门位置、守卫、碰撞/可达、剧情、经济、生产 Java 不改。保留 A2 与 v17 原样 fixture，新增正式安装/存档回退两项（预计531）。待 FULL PR/main；跨界半树正式素材、真正无缝路面和实机体验不宣称完成，#125 保持开放。随后 A4 生活空间外观候选。

2026-12-25：A1 文档已合并 PR #166（#539/#540 DOCS SUCCESS）。[A2 自然边界隔离候选](f10-07a2-natural-boundary-candidate.md) 使用两张测试 TMJ 与作者侧接缝描述，原碰撞及入口不动，正式 v17 不变。边界水岸/树干占位、28 行底层连续、同一 grove 裁剪及真实走路/门守卫/存读档，新增4项（预计529），待 FULL PR/main。真实可走边缘、半棵树素材和像素体验未验收，A3 再确定正式资源与入口方案。

2026-12-25：F10.06D 工程完成（525 JUnit；PR #165 / CI #537/#538 FULL）。[A1 空间审计与实施计划](f10-07a1-map-spatial-audit.md) 为纯文档候选，正式七图碰撞与可达数据、M01/M04 世界格映射候选、现有生活空间与门保护区；A2 隔离验证、A3 正式自然边界、A4 村庄生活空间外观候选、B 装备铺。A1 不修改任何地图、Java、测试或正式资源；后续工程变更一律 FULL，桌面实际验收仍待完成。

- #125 M04 西边界存在 west-wall 碰撞，视觉普通草地不可走。盘点全图视觉与碰撞，室外河流、树木、建筑、山崖，室内墙/家具等提供可理解障碍；树冠/遮挡与脚部碰撞区分，不把所有画面物体一律阻挡。开放道路及入口保持有效。
- 确定 M01/M04 等真正空间连续的地理拓扑、方向、世界坐标或显式边缘区段映射；跨边界树木/建筑用同一逻辑对象及相符裁剪，河岸/道路/地形接续。地图不等宽高不能假设全边等长；室内外及非相邻传送不强行拼图。用占位资源先验证拼接与通路。
- #133 周师傅要有可信居所/工作空间，审计青溪村常住角色、经营者、旅客，确定住房归属、道路/河桥与容量，允许家庭/经营空间共享，不为每个 NPC 强建可进独立屋，不擅加身世、财富、伤病。先总布局再落地，周师傅室内可进入性/尺寸位置待定。
- #121 装备铺独立店屋，适当小规模，掌柜前方交易点，墙上剑/刀/铠甲作为背景装饰，无独立拾取；保留原掌柜、商品价格/库存及经济平衡。正式尺寸与位置待实际地图规划，遵循 F10.03/05/06 契约。既有 M08 尺寸与剧情不改，避免道路、桥、剧情和 NPC 动线冲突。

### 4.8 F10.08 · 简单对话选择

现有 ConfirmChoice 仅确认/取消，不等同多选项。外置脚本定义 2–4 项稳定选项 ID、显示文本、单层有限动作序列、分支结束或汇合共同后续动作；一次主动确认只执行选中分支。第一期不支持嵌套 IF、分支内再选择、循环/任意跳转；复用现有事件资格与状态/动作，不新增脚本语言。保留旧 ConfirmChoice 行为。校验非法数量/重复 ID/动作约束，确定取消/默认值与中断恢复；方向键选择、确认键必须独立新输入。测试每条分支只执行一次、无非选分支副作用、失败/取消/ONCE、读档和输入状态。只在调试小屋/隔离示例启用，不新增正式猜宝剧情。

2026-12-25：F10.07B2b2 PR #174 / CI #556/#557 FULL SUCCESS，正式 v20，实际546/546。F10.08 分 A [引擎、外置契约与真实 UI](f10-08a-dialogue-choice.md)，B 独立调试小屋样例、实际包/存档回归；正式第一章不修改。A 候选尚待 FULL PR/main，#131 仍开放。

2026-12-25：F10.08A PR #175 / CI #558/#559 FULL SUCCESS，实际551/551；B [独立调试小屋选择样板](f10-08b-debug-room-dialogue-choices.md) 候选（预计553），实际磁盘和输入回归，正式 v20 资源不改，#131 仍开放。

### 4.9 F10.09 · 调试小屋追加的 UI 可读性反馈（2026-12-24）

用户截图确认装备差值正绿负红、零中性；商店“背包”改“持有”；所有物品类别着色或使用图标；对白局部文字高亮、可选行内图标。用户补充旧实验写法无需照搬。先实施 [F10.09A](f10-09a-ui-color-and-dialogue-highlight.md) 共享颜色展示和对白高亮，使用调试小屋示例，不选取正式剧情提示或正式美术；F10.09B 行内图标为独立引擎待办；2026-12-24 用户明确暂缓，不在本轮实施，继续 F10.03A2b。A 通过完整 CI 后恢复 F10.03A2b，集中实际桌面验收时检查颜色、换行和可读性。

### 4.10 F10.10 · 剧情临时限制参战资格（2026-12-24 追加）

2026-12-24 用户追加 [#152](https://github.com/valuetodays/rpg-next/issues/152) · **F10.10 剧情临时限制参战资格**：队员仍在队伍中，但可因伤或其他剧情原因不参加某场战斗，战后可恢复资格。独立通用引擎待办，先记录、不实施；不改变当前 F10.04A2b→A2c、F10.04B/C 顺序，详细设计/实施时机另行确认。 见 [独立需求](f10-10-story-battle-participation.md)。

## 5. 待决与限制

已确认：Debug Room 优先、沈柳入队暂停、门前单格触碰、入图落点和朝向、经营者正前方单格/固定标识、主支线样式区别、任务物件显示生命周期、NPC 真实离场、反馈至少2秒不可跳过、对话2–4项有限单层、常住人物具备可信生活归属。其余不擅自确定。

- 调试入口/内容包方式及 UI 截图观察手段：实施前技术设计。
- 资源反馈呈现位置、是否冻结剧情或移动、队列聚合/关闭边界：先证据和样板，涉及玩家操作的决定再讨论。
- 主支线 icon 图形/配色与隐藏探索节点策略、宝箱正式奖励/数量/位置、已开外观/钥匙是否需要：待确定；不擅自改经济、难度及剧情。
- 村庄总规划、装备铺/周师傅建筑位置与尺寸、是否可进入及 NPC 日常：单独方案后再落地，正式图像仍暂停。
- 梁平措辞为候选（应介绍关系），沈柳入队情节 #122 独立暂缓；第一章冻结、正式美术/音效、第二章与 RC2 均须另行决定。

## 6. 质量门禁与集中验收

三层验收：自动化（功能和数据契约）→ 独立调试小屋（真实 UI、可复现截图和状态）→ 正式内容完整试玩（整体体验）。前者不替代后者。以 443 JUnit 为保留基线，所有旧断言、真实输入/存档/原剧情与 E05 外置内容更新、拒绝及回退不弱化；逐阶段新增回归。实际测试总数以 XML 为准，不能跳过或降级以凑数。新增测试入口/外置包不进入正式导出，正式内容可继续独立更新，无必要不改引擎程序。保持 Java 25/libGDX 栈及多行 braced if 风格。

每个代码/内容/测试 PR 走 FULL；纯可信 Markdown 才 DOCS。按 Protect main Ruleset、准确 base/head/merge preview、plan/audit/build 成功且无错误才合并，立即核验 main；不可绕过保护。托管阻断则 PR 保持开放；本地验证是补充而非冒充 required build。最终同一确切工程 SHA 的 Windows Git Bash 全套脚本报告存在 %TEMP%\\rpg-next，提供单行命令和预计耗时、核验实际 XML/日志/桌面 evidence。复查 #118–134 各自状态、关键反馈截图与 F09 原矩阵的未验证项；结果逐项 PASS/FAIL/NOT_TESTED，#122 DEFERRED；只有用户认可才关闭对应体验 issue。F10.09 仍不是第一章最终产品冻结或发布。

**当前停止点（2026-12-25）：F10.08B 工程完成，进入 F10 集中验收。**

F10.08B [PR #176](https://github.com/valuetodays/rpg-next/pull/176) / [PR CI #560](https://github.com/valuetodays/rpg-next/actions/runs/51763042918) / [main CI #561](https://github.com/valuetodays/rpg-next/actions/runs/51764117138) FULL SUCCESS，main `75ee1144d54fe450d20ec830eca3e3e92bec3a83`，实际 XML 两次均553/553（259 core、294 gdx），0 failure/error/skip，ChapterOnePlaythroughTest 32/32、DebugRoomStationsTest 18/18、DebugRoomIsolationTest 4/4，audit errors=[]、desktop BLOCKED_ENVIRONMENT。[证据](https://github.com/valuetodays/rpg-next/pull/176#issuecomment-8062537749)。F10.08A/B 工程完成，正式 v20 不变。 下一步按 F10 正式计划集中本地工程验证、独立调试小屋和正式第一章实机验收，所有 #118–134/#152 仍 open。正式宝箱方案、F10.09B、F10.10、#122、正式美术、第二章、RC2 和最终冻结暂缓。 [集中验收矩阵与 Windows 命令](f10-consolidated-playtest-regression.md)。

2026-12-25 本地证据：F10 Windows 本地完整工程验收 PASS（精确工程 SHA `75ee1144d54fe450d20ec830eca3e3e92bec3a83`）：2026-12-25 18:11:29–18:13:27 +08:00，117.382s，实际 JUnit 553/553（259 core、294 gdx），0 failure/error/skip，35 policy PASS，全部七阶段 exit 0，FULL scope/docs errors=[]，真实 Windows 桌面 PASS（空格/中文路径、8 张 1280×720 PNG、RTX 3070、OpenAL ASSETS_READY、合成输入、隔离存档往返），内容/native/E05 更新及回退 PASS。本人实际试玩、音频听感、功能 UI 细节仍未验收；下一步同一 worktree 先调试小屋再正式第一章。#118–134/#152 保持开放；F10.09B、F10.10、#122、正式美术、第二章、RC2、冻结暂缓。 [具体验证证据与试玩矩阵](f10-consolidated-playtest-regression.md)。

2026-12-25 新批次：2026-12-25 用户表示目前没有时间试玩，要求先记录并继续一批功能。F10 工程验收仍 PASS（固定 `75ee1144d54fe450d20ec830eca3e3e92bec3a83`、553/553、35 policy、真实桌面冒烟 PASS；[PR #178](https://github.com/valuetodays/rpg-next/pull/178) / CI #564/#565 DOCS SUCCESS），人工矩阵保持 NOT_TESTED/DEFERRED，反馈 Issue 不关闭。新批次优先 F10.10A 单场参战资格隔离引擎候选：BATTLE 可选 excluded，限定非主角在队永久 ID；只影响该次战斗快照，未参战无 XP/HP/MP/装备/持久状态变化；胜利、逃跑和拒绝不引入跨场标记，原 defeat 仍返回标题。正式 v20、存档格式、剧情、美术、第二章、RC2 不改；F10.09B 与 #122 暂缓。预计新增5项 JUnit（558：264 core、294 gdx），待 FULL PR/main，B 后续独立调试房。 [F10.10A](f10-10-story-battle-participation.md)。


### F10.10A/B 更新（2026-12-25）

F10.10A [PR #179](https://github.com/valuetodays/rpg-next/pull/179) / [PR CI #567](https://github.com/valuetodays/rpg-next/actions/runs/51780375904) / [main CI #568](https://github.com/valuetodays/rpg-next/actions/runs/51780872186) FULL SUCCESS；main `b246252d3518c1a5e20c5d9581a580286f736127`，两次实际 XML 558/558（264 core、294 gdx），0 failure/error/skip，audit errors=[]、desktop BLOCKED_ENVIRONMENT。[实际证据](https://github.com/valuetodays/rpg-next/pull/179#issuecomment-8065345381)。本轮重新下载 Main #568 XML 与 audit，核对 checkout、FULL 和五阶段成功。

F10.10B 候选：仅新增非逃跑 REGION 单一 PLAYER 首动作 BATTLE 使用 excluded 的通用入口，逃跑仍严格 ENTER；原14调试站不动，DEBUG_ROOM 扩为29×10、revision debug-room-f10-10b；新增入队、单人参战、全员参战三站，真实 E、相同 ambush、胜利/无资格拒绝、重复、磁盘恢复、R 隔离；正式 v20、剧情与存档格式不改。保留558项、新增3项（预计561：265 core、296 gdx），待 FULL PR/main；#152 及原反馈保持开放，实际试玩待集中。F10.09B、#122、正式美术、第二章、RC2 暂缓。 [B 设计](f10-10b-debug-room-battle-participation.md)。


### F10.10B 工程完成与当前停止点（2026-12-25）

F10.10B [PR #180](https://github.com/valuetodays/rpg-next/pull/180) / [PR CI #570](https://github.com/valuetodays/rpg-next/actions/runs/51790074423) / [main CI #571](https://github.com/valuetodays/rpg-next/actions/runs/51790605675) FULL SUCCESS，工程 main `3886ff0fb7cc35bb18b2c774d28267fcad800a5d`，实际 XML 两次均561/561（265 core、296 gdx），0 failure/error/skip，RestrictedBattleScenarioTest 6/6、DebugRoomStationsTest 20/20、DebugRoomIsolationTest 4/4、ChapterOnePlaythroughTest 32/32。audit errors=[]、五阶段 success、desktop BLOCKED_ENVIRONMENT。[实际证据](https://github.com/valuetodays/rpg-next/pull/180#issuecomment-8067286470)。重新下载 Main #571 XML artifact 17850288072、audit artifact 17850882023 核对一致。

正式内容 v20、独立调试包 debug-room-f10-10b（17站），原 Windows 实机冒烟 PASS 仅对应旧 SHA `75ee1144d54fe450d20ec830eca3e3e92bec3a83`，新工程 SHA 的本地工程、桌面实机及人工集中试玩仍 NOT_TESTED/DEFERRED。实际复查 #118–134/#152 共18个 Issue 均 open；不关闭。已授权 F10 批次工程完成，无须逐项人工门禁；不擅自实施仍待决的正式宝箱、F10.09B、#122、正式参战限制剧情接入、正式美术/音效、第二章、RC2 或第一章冻结。 [集中验收与最新固定命令](f10-consolidated-playtest-regression.md)。


### F10.09B 恢复研发（2026-12-25）

当前工程基线 `3886ff0fb7cc35bb18b2c774d28267fcad800a5d`，PR #180 / Main CI #571 FULL SUCCESS，实际 561/561（265 core、296 gdx），0 failure/error/skip；文档 main `e97f0000ad51e865bb471e2855b8fdfd934bffc3`，CI #572/#573 DOCS SUCCESS。用户本轮明确同意继续此前暂缓的 F10.09B。

F10.09B 候选仅 SAY 正文支持 `<icon:coin>`、`<icon:medicine>`、`<icon:quest>`，三种程序生成的独立纹理占位，沿用 GlyphLayout 同一排版和已有颜色，未知/不完整/内部保留字符拒绝；不依赖 emoji 或正式美术。仅需要图标时增加 StoryFont owning texture page，DPI 重建及退出随 font 释放；调试包增加(26,1)对白图标站，原17站不动，正式 v20 与剧情/存档不变。保留561项，新增6项预计567（265 core、302 gdx），待 FULL PR/main，实际桌面待集中验收；其它暂缓范围不改，反馈 Issue 不关闭。 [设计](f10-09b-inline-dialogue-icons.md)。

### F10.09B 工程完成与当前停止点（2026-12-25）

F10.09B [PR #182](https://github.com/valuetodays/rpg-next/pull/182) / [PR CI #574](https://github.com/valuetodays/rpg-next/actions/runs/51793941223) / [main CI #575](https://github.com/valuetodays/rpg-next/actions/runs/51794523366) FULL SUCCESS；工程 main `c0c1deaf6bff09feb9a94abff3623863b64d685e`。重新下载两次完整 XML（artifact 17851009850 / 17852430889）及 audit（17851739487 / 17852730261），ZIP CRC 正常，实际均567/567（265 core、302 gdx），0 failure/error/skip；DialogueIconTest 4/4、UiRichTextTest 4/4、StoryContentBundleTest 9/9、DebugRoomStationsTest 21/21、DebugRoomIsolationTest 4/4、ChapterOnePlaythroughTest 32/32。PR checkout `f7e27712d14b98d59df48666f8685fa417d55026`、head `758bc08624422a6a02c6b767e79fa3dd56d6ad4c`、base `e97f0000ad51e865bb471e2855b8fdfd934bffc3`，main checkout 与工程 SHA 一致。两份 audit FULL、plan/docs/windows/delivery success、五阶段 success、errors=[]、desktop BLOCKED_ENVIRONMENT。[实际证据](https://github.com/valuetodays/rpg-next/pull/182#issuecomment-8067935469)。

正式 v20、正式剧情/存档不变；独立 debug-room-f10-09b（18站，29×10），新增对白图标站 (26,1)，原17站保留。已有 Windows 实机冒烟 PASS 仅覆盖旧 SHA `75ee1144d54fe450d20ec830eca3e3e92bec3a83` 的553项；最新 SHA 的本地工程、GPU图标实际渲染及人工集中试玩仍 NOT_TESTED/DEFERRED。本轮重新核查 #118–134/#152 共18个反馈 Issue 均 open，不关闭。F10 当前获授权工程批次完成；正式宝箱位置/奖励/数量/钥匙、#122、正式参战剧情接入、正式美术/音效、第二章、RC2、第一章冻结均待决定或验收；不擅自启动。 [集中验收与最新固定命令](f10-consolidated-playtest-regression.md)。

### F10.06E 正式宝箱候选（2026-12-25）

F10.06E 正式宝箱候选：用户同意先实现一只低价值、不影响主支线的样板。M05 (5,5) 将原 Entities 12 木箱格替换为通用 CHEST，原静态碰撞不变，新增单格 INTERACT REGION，E/ONCE/ALL/LOOT，金疮药1、银两0、无钥匙、无额外旗标或剧情条件，空箱保留。正式 v21，仅 manifest/章配置/M05 地图三处生产资源变更；20文件完整冻结 v20 原 Git blob，保留既有历史与现行回归，新增3项预计570（265 core、305 gdx）。实际 FULL PR/main 后方可工程完成；#124 保持 open，实际 GPU/玩家仍待集中，正式美术、#122、参战剧情、第二章、RC2 不改。 [设计](f10-06e-formal-chest.md)。

### F10.06E 工程完成（2026-12-25）

F10.06E [PR #184](https://github.com/valuetodays/rpg-next/pull/184) / [PR CI #578](https://github.com/valuetodays/rpg-next/actions/runs/51798535682) / [Main CI #579](https://github.com/valuetodays/rpg-next/actions/runs/51799074247) FULL SUCCESS；工程 main `6b0360497ced3300ee21e336248685b4cb9777d0`，base `8534147d29d7e1862e37033effef6c1c9880c7e8`。两次下载实际 XML artifact 17853554137 / 17854011186，均570/570（265 core、305 gdx），0 failure/error/skip；FormalChestContentTest 3/3、HistoricalV19Test 2/2、ChapterOnePlaythroughTest 32/32。两次 audit 17853647243 / 17854615194，精确 checkout、FULL、五阶段 success、errors=[]，desktop BLOCKED_ENVIRONMENT，delivery 非必需按原策略 skipped。[实际证据](https://github.com/valuetodays/rpg-next/pull/184#issuecomment-8068695489)。

正式 v21，仅 M05 (5,5) 一个宝箱，普通金疮药1，无银两/钥匙；静态碰撞和剧情保持，保留旧 v20 原档用于回退，已开 v21 档不能反向恢复到 v20。独立18站不变；新工程 SHA 本地及玩家正式首箱体验 NOT_TESTED，#124 不关闭。其余宝箱分布/奖励、#122、正式参战剧情、正式美术、第二章、RC2 暂缓。旧 Windows 证据只适用旧 SHA。

### F10.11A · #122 入队设计恢复（2026-12-25）

F10.11A：用户同意恢复 #122 设计审查；v21 实际技术入队是 M03 next_day_visit 最后 COMMIT_FLAGS，M02 初进客栈的柳清禾是尚未加入的独立演员，旧 v9 截图无法确认 roster 或重复生成。推荐 A：保持技术入队时机，以已有相识、共同救许砚、回访履约与明确双向决定强化叙事和视觉边界；B 仓房战后/C 章末实际推迟会牵连战斗、Q02/Q03、领队、旧档，暂缓。仅设计文档，未确定正式改稿，不改正式 v21、代码、测试或 CI；#122/#75 保持开放。 [候选设计](f10-11a-party-recruitment-review.md)。


## F10.11B 隔离候选实施

F10.11B：按 A 实施隔离回访候选，正式 v21 完全不变；M03 次日回访末尾新增相向走位、明确双方决定，原 COMMIT_FLAGS、原 flag/任务/成长/战斗/存档格式不变。测试候选覆盖真实输入、守卫失败及既有 retry、磁盘互读与四线索组合原章末；保留570旧项，新增3项预计573（265 core、308 gdx），待 FULL PR/main XML 与 audit；玩家验收暂缓，#122/#75 不关闭。 [正式设计](f10-11b-recruitment-candidate.md)。

## F10.11B 工程完成 / F10.11C 正式候选

F10.11B [PR #187](https://github.com/valuetodays/rpg-next/pull/187) / [PR CI #585](https://github.com/valuetodays/rpg-next/actions/runs/51806779824) / [Main CI #586](https://github.com/valuetodays/rpg-next/actions/runs/51807233905) FULL SUCCESS，工程 main `84851e53e1da0940ee96709c91f2856eb8ad2bdc`；实际 XML artifact 17856662014 / 17857765093 均573/573（265 core、308 gdx），0 failure/error/skip；audit 17857365881 / 17857571068 精确 checkout、FULL、五阶段 success、errors=[]，desktop BLOCKED_ENVIRONMENT，delivery 按策略 skipped。首轮 #584 单个重试断言误判同步传送，已修复并全量验证。[证据](https://github.com/valuetodays/rpg-next/pull/187#issuecomment-8070006522)。

F10.11C：用户同意把已通过的 A 候选迁入正式资源 v22，仅 M03 next_day_visit 末尾与 manifest revision 变化；20文件完整冻结 v21 的原 Git blob。原任务、战斗、成长、旗标/完成键/存档格式、静态地图、调试18站及生产 Java 不改。保留 F10.11B 独立候选和 V20→V21 历史宝箱回归，现行全章与主支线回归迁至 v22；新增2项（预计575：265 core、310 gdx），验证正式资源字节差异、实际安装下 v21 入队前后档和 v22 新档回退 v21。待 FULL PR/main XML/audit；实际画面及玩家验收仍 NOT_TESTED，#122/#75/#124 不关闭。正式参战剧情、正式美术、第二章、RC2、最终冻结暂缓。 [设计](f10-11c-formal-recruitment.md)。


## F10.11C 工程完成证据（2026-12-25）

F10.11C [PR #188](https://github.com/valuetodays/rpg-next/pull/188) / [PR CI #587](https://github.com/valuetodays/rpg-next/actions/runs/51809640077) / [Main CI #588](https://github.com/valuetodays/rpg-next/actions/runs/51810180684) FULL SUCCESS；工程 main `59b11404ae0c8df5816fa3213a3552350dce9c5c`，PR head `a258357d888edcc7509f8329737f29d357742b8a`，base `84851e53e1da0940ee96709c91f2856eb8ad2bdc`，preview `27004f2247713e47fabff0ac199f9f95170b02bd`。两次下载实际 XML artifact 17857747167 / 17858905149，CRC 正常，均575/575（265 core、310 gdx），0 failure/error/skip；FormalRecruitmentContentTest 2/2、RecruitmentCandidateTest 3/3、FormalChestContentTest 3/3、ChapterOnePlaythroughTest 32/32。两次 audit artifact 17857593105 / 17856924884，精确 checkout/head/base、FULL、五阶段 success、errors=[]、desktop BLOCKED_ENVIRONMENT，delivery 按原策略 skipped，required build success。Git tree 验证20/20历史 v21 blob 相同且仅两处生产文件变化；Protect main active、no bypass。 [实际证据](https://github.com/valuetodays/rpg-next/pull/188#issuecomment-8070478366)。

正式 v22，M03 回访后双方相向对白，原技术入队时点不变；真实安装、v21 前/后入队磁盘档升级、v22 新档重读及回退 v21 均通过，保留原档字节，不保证任意历史 revision 互读。独立18站不变；当前 SHA 的实际本地 Windows/GPU/人类玩家体验 NOT_TESTED，旧 Windows 证据只对应旧 SHA。#122/#75/#124 刚核查均 open；既有其他反馈不关闭。F10.11D 集中实机待用户有时间，不要求单独验收；正式参战剧情、进一步宝箱分布、正式美术、第二章、RC2、最终冻结不启动。
