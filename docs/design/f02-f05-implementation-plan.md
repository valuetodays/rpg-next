# 第一章后续实施计划 F02～F05

2026-12-22 · 延续 OBJ-01 和 F01.01～07。[F02.01 审查](f02-01-map-leader-audit.md)已完成。F02.01A 自动化门禁已通过，F02.02 PR #48 已合并，F02.03 已合并（CI #305/#306 SUCCESS），F02.04～F02.06 已合并，F02.07～F02.09 已合并，CI #321 SUCCESS。F03.01 审查及 F03.01A 已合并（CI #322/#323 SUCCESS）；F03.02 人物关系已合并（CI #324/#325 SUCCESS）；F03.03 正式剧本及分镜已合并（CI #326/#327 SUCCESS）；F03.04 测试外置内容提交。先通用领队，再独立实施两条支线，最后综合验收。沿用 GitHub PR、自动测试、CI 通过后合并。暂不制作正式美术、不开放自由切换、不开发第二章。

## F02 地图领队

| 步骤 | 工作 | 完成条件 |
| --- | --- | --- |
| F02.01 | 现有能力审查 | 已完成，核实控制格、成长 ID、演员和存档 |
| F02.01A | [统一人物身份标识](character-identity-standard.md) | 永久 char_a/char_b，正式人物键统一；现有剧情不变，当前版本存读档正常；历史开发档无需兼容 |
| F02.02 | 独立领队状态模型 | 任意有效队员可指定；默认及有序作用域恢复不改变战斗/共享资源；单测 |
| F02.03 | 地图渲染 | 玩家格按领队身份取行走、待机、转向、姓名；旧包默认表现和序章不变 |
| F02.04 | 外置事件指令 | 指定、覆盖、精确解除；解析、引用与执行校验；明确持久/临时作用范围，更新指令手册 |
| F02.05 | 剧情演员身份 | 声明身份关联、避免重复形象、修订已有沈舟主导场面；显式朝向与临时演员照常 |
| F02.06 | 生命周期 | 嵌套、非顺序结束、取消、切图、战斗返回、离队、章节结束及标题重开 |
| F02.07 | 当前版本存档 | 保存有效领队指定和顺序、稳定边界恢复、完整性校验、拒绝不匹配版本；不要求读取历史开发档 |
| F02.08 | 外置测试内容 | 独立非正式内容，任意已配置伙伴，不依赖 healer 等固定 ID |
| F02.09 | 回归与文档 | 前述单测、完整章节、安装资源更新回退、指令设计和 CI；不宣称桌面已验收 |

用户最新决定：v0.0.1 发布前不维护历史开发存档兼容层，允许调整人物存储键和存档格式；保留现有剧情与当前版本存读档的回归。

F02.01A 优先于 F02.02；F02.02～07 可先在测试内协作实现，但对外启用须确保状态、演员、生命周期及存档一起成立。每个合并步骤保持现有可玩性。不得为了 F03 硬编码柳清禾或新增脚本语言。

## F03 Q02《一包药》

| 步骤 | 工作 |
| --- | --- |
| F03.01 | [审查药铺东南 NPC 布局和对白](f03-01-pharmacy-area-audit.md) |
| F03.01A | [通用队伍成员事件条件](f03-01a-party-membership-condition.md)，用户确认新增要求 |
| F03.02 | [确定《一包药》人物关系与知情边界](f03-02-medicine-character-relationships.md)；独立家庭、原掌柜与新伙计 |
| F03.03 | [正式剧本、分镜与触发契约](f03-03-medicine-script.md) |
| F03.04 | [争价、查药方、调查药材（测试外置内容）](f03-04-medicine-start.md) |
| F03.05 | [柳清禾主导、切换领队、河岸采药](f03-05-medicine-collection.md) |
| F03.06 | [交药、银子对白、恢复领队](f03-06-medicine-delivery.md) |
| F03.07 | [道谢、回访及正式接入](f03-07-medicine-integration.md)，无适合食物，依既定备选方案不发物质奖励 |
| F03.08 | [整章综合回归](f03-08-medicine-regression.md)，两支线独立、交换顺序、交错、各阶段暂缓结章 |

药铺东南适当疏散拥挤的村民，赋予相关 NPC 合理信息。主线救治不改变；支线不强制花银、不提供购买跳过的选项。

## F04 Q03《迟到的家书》

| 步骤 | 工作 |
| --- | --- |
| F04.01 | [老人、商人、儿子人物档案与知情边界](f04-01-family-letter-characters.md) |
| F04.02 | [正式剧本、分镜、场景站位及事件契约](f04-02-family-letter-script.md) |
| F04.03 | [村口问询、可选线索、找商人（测试外置内容）](f04-03-family-letter-inquiry.md) |
| F04.04 | [沈柳分歧、沈舟主导交涉、取得家书](f04-04-family-letter-accept.md) |
| F04.05 | [交信及老人反应，固定决定不弹选项](f04-05-family-letter-delivery.md) |
| F04.06 | [两人看向老人、沈舟句间转身、停顿及银子呼应](f04-06-family-letter-tail.md) |
| F04.07 | [完成后回访、保存知情事实及正式接入](f04-07-family-letter-integration.md) |
| F04.08 | [整章自动化回归：独立、交错、不同顺序、回访](f04-08-family-letter-regression.md) |

使用[已确认支线方向](chapter-01-side-stories-q02-q03.md)，留意[剧情演出原则](narrative-staging-principles.md)。第二章的[家书后续伏笔](chapter-02-family-letter-followup.md)这里只保留创作约束，不实施。

F03/F04 目标仅改外置内容、测试及文档。如果实作发现 Java 缺口，拆出通用能力审查、测试与提交；不让任务专用规则进入引擎。

## F05 [综合回归](f05-integrated-regression.md)

- 完全不接三条支线可通关；三条分别完成、交换顺序、交错、中途离开再返回。
- 柳清禾带队时触发 M01～M05 既有剧情、进入客栈仓房、纸鸢战斗、切图、存档退出读档；临时沈舟段后恢复，离队或完成时不恢复失效指定。
- 队伍、战斗和物品/银两不受切换影响；同屏不重复，朝向、走位和演员退场正确；可选任务和主线互不阻塞。
- 当前版本存档、外置包的更新和回退、E05 证据、单章结尾与后续章节承接测试内容正常。历史开发版存档无需兼容；工程回退使用配套版本的资源及其快照。
- 逐段复核角色知情边界、无提示式呼应、完成后的回访和章末节奏。玩家集中实机验收图像、朝向、手感、演出；自动化不能代替视觉验收。

研发负责技术、测试、CI 和文档。故事关键决策共同讨论，用户最终集中试玩。F02.01A 已合并（CI #301、#302 SUCCESS）。[F02.02 独立领队状态模型](f02-02-map-leader-state.md)PR #48 / CI #303 SUCCESS，已合并。[F02.03 地图领队渲染](f02-03-map-leader-appearance.md)PR #49 / CI #305、main #306 SUCCESS，已合并。[F02.04 外置指令](f02-04-map-leader-actions.md)PR #50 / CI #307、main #308 SUCCESS，已合并。[F02.05 剧情演员身份](f02-05-scene-actor-identity.md)PR #51 / CI #310、main #311 SUCCESS，已合并。[F02.06 生命周期](f02-06-map-leader-lifecycle.md)PR #52 / CI #313、main #314 SUCCESS，已合并。[F02.07 领队存档](f02-07-map-leader-persistence.md)PR #53 / CI #316、main #317 SUCCESS，已合并。[F02.08 外置测试内容](f02-08-external-map-leader-fixture.md) PR #54 / CI #318、main #319 SUCCESS，已合并。[F02.09 综合回归与正式场景接入](f02-09-map-leader-regression.md) PR #55 / CI #320、main #321 SUCCESS，已合并。F03.01/F03.01A [PR #56](https://github.com/valuetodays/rpg-next/pull/56) / [CI #322](https://github.com/valuetodays/rpg-next/actions/runs/51078900519)、[main #323](https://github.com/valuetodays/rpg-next/actions/runs/51079989905) SUCCESS，已合并。F03.02 [PR #57](https://github.com/valuetodays/rpg-next/pull/57) / [CI #324](https://github.com/valuetodays/rpg-next/actions/runs/51081612956)、[main #325](https://github.com/valuetodays/rpg-next/actions/runs/51082414859) SUCCESS，已合并。F03.03 [PR #58](https://github.com/valuetodays/rpg-next/pull/58) / [CI #326](https://github.com/valuetodays/rpg-next/actions/runs/51088089840)、[main #327](https://github.com/valuetodays/rpg-next/actions/runs/51089016349) SUCCESS，已合并。F03.04 [PR #59](https://github.com/valuetodays/rpg-next/pull/59) / [CI #329](https://github.com/valuetodays/rpg-next/actions/runs/51091001576) SUCCESS，已合并；main #330 SUCCESS。[F03.05 线索与采集](f03-05-medicine-collection.md) [PR #60](https://github.com/valuetodays/rpg-next/pull/60) / CI #333 SUCCESS，已合并；main #334 SUCCESS。[F03.06 交药](f03-06-medicine-delivery.md) [PR #61](https://github.com/valuetodays/rpg-next/pull/61) / CI #335、main #336 SUCCESS，已合并。[F03.07 正式接入](f03-07-medicine-integration.md) [PR #62](https://github.com/valuetodays/rpg-next/pull/62) / CI #339、main #340 SUCCESS，已合并。[F03.08 整章综合回归](f03-08-medicine-regression.md) [PR #63](https://github.com/valuetodays/rpg-next/pull/63) / CI #341、[main #342](https://github.com/valuetodays/rpg-next/actions/runs/51213410750) SUCCESS，已合并。F04.01 [PR #64](https://github.com/valuetodays/rpg-next/pull/64) / [CI #343](https://github.com/valuetodays/rpg-next/actions/runs/51214729456)、[main #344](https://github.com/valuetodays/rpg-next/actions/runs/51215578178) SUCCESS，已合并。F04.02 [PR #65](https://github.com/valuetodays/rpg-next/pull/65) / [CI #345](https://github.com/valuetodays/rpg-next/actions/runs/51216686570)、[main #346](https://github.com/valuetodays/rpg-next/actions/runs/51225120251) SUCCESS，已合并。F04.03 [PR #66](https://github.com/valuetodays/rpg-next/pull/66) / [CI #347](https://github.com/valuetodays/rpg-next/actions/runs/51225955802)、[main #348](https://github.com/valuetodays/rpg-next/actions/runs/51231369691) SUCCESS，已合并。F04.04 [PR #67](https://github.com/valuetodays/rpg-next/pull/67) / [CI #351](https://github.com/valuetodays/rpg-next/actions/runs/51233361734)、[main #352](https://github.com/valuetodays/rpg-next/actions/runs/51234080424) SUCCESS，合并 main cbacd57d。 F04.05 [PR #68](https://github.com/valuetodays/rpg-next/pull/68) / [CI #353](https://github.com/valuetodays/rpg-next/actions/runs/51235338349)、[main #354](https://github.com/valuetodays/rpg-next/actions/runs/51236085350) SUCCESS，合并 main 0c851e56。 F04.06 [PR #69](https://github.com/valuetodays/rpg-next/pull/69)、[CI #355](https://github.com/valuetodays/rpg-next/actions/runs/51237949700)、[main #356](https://github.com/valuetodays/rpg-next/actions/runs/51238479570) SUCCESS，合并 main b002b322。 F04.07 [PR #70](https://github.com/valuetodays/rpg-next/pull/70) / [CI #358](https://github.com/valuetodays/rpg-next/actions/runs/51249037738)、[main #359](https://github.com/valuetodays/rpg-next/actions/runs/51249933743) SUCCESS，合并 main 6fe404cc。 F04.08 [PR #71](https://github.com/valuetodays/rpg-next/pull/71) / [CI #360](https://github.com/valuetodays/rpg-next/actions/runs/51250827053)、[main #361](https://github.com/valuetodays/rpg-next/actions/runs/51252682235) SUCCESS，合并 main 3eb44767。 F05 [PR #72](https://github.com/valuetodays/rpg-next/pull/72) / [CI #362](https://github.com/valuetodays/rpg-next/actions/runs/51253531777)、[main #363](https://github.com/valuetodays/rpg-next/actions/runs/51254198516) SUCCESS，合并 main f960d3a2；362 项测试通过。F02–F05 工程研发与自动化回归收尾，成品验收仍待进行；见 [F05 实证及下一阶段边界](f05-integrated-regression.md)。F03.04～06 仅测试外置内容逐段实现，F03.07 全链齐备才接入正式地图，避免未完成的可接支线。F04.03～06 同样仅测试外置内容，F04.07 全链齐备再正式接入。
