# 第一章实机反馈 · F06–F09 统一实施计划与交接

日期：2026-12-23。范围：第一章《青溪异闻》F02–F05 完成后，用户集中试玩提出的六组问题。用户要求先整理计划，再分阶段研发。此文件为最新交接，覆盖此前“下一步 D26”以及 F06.01 后“直接 F06.02”的旧顺序；旧设计中的已确认内容仍有效。

## 1. 实际基线和 CI

- F05 PR #72 已合并，main f960d3a2，CI #362/#363 SUCCESS。两次已核实 362 项 JUnit、0 失败/错误/跳过；E05 隔离续接/更新/回退通过、程序哈希不变，真实窗口 WGL/OpenGL 限制不等于视觉通过。详见 [F05](f05-integrated-regression.md)。
- 结项文档 [PR #73](https://github.com/valuetodays/rpg-next/pull/73) 已合并 main 4dfcca0b；[CI #364](https://github.com/valuetodays/rpg-next/actions/runs/51257802800)、[main CI #365](https://github.com/valuetodays/rpg-next/actions/runs/51259882200) SUCCESS。
- F06.01 [PR #74](https://github.com/valuetodays/rpg-next/pull/74) 已合并 main `eeaa6484b00b690ac01b39d695a9a97641b5c600`；[CI #366](https://github.com/valuetodays/rpg-next/actions/runs/51260553050) SUCCESS，Build and test 与报告上传成功；[main CI #367](https://github.com/valuetodays/rpg-next/actions/runs/51272251104) 本次查询 in_progress，下一次必须核实最终结果。F06.01 只有测试资源、测试及文档，正式 v3 游戏没有厨房或伙计；不宣称当前实机已修复。后续交接 PR 及其 CI 按实际 GitHub 查询。
- F02–F05 工程验证成果仍保留；本次实机发现说明自动化覆盖和成品体验之间仍有差距。暂不启动 D26 正式人物美术、不做第二章、不发布 RC2、不冻结第一章。

## 2. 问题清单

| 来源 | 用户确认的现象/要求 | 处理级别 |
| --- | --- | --- |
| [F06 厨房](f06-inn-kitchen-npc-routines.md) / PR #74 | 老板说烧水却无厨房；增设厨房，合理经营动线、伙计往返、通用 NPC 日常/剧情跨图行为。 | 空间与通用能力 |
| [#75](https://github.com/valuetodays/rpg-next/issues/75) | Q02 争价时柳直接出现在目标位；先在沈身旁体现同行，再实际走位、到位转向后才开始首句对白。 | 通用剧情入场 |
| [#76](https://github.com/valuetodays/rpg-next/issues/76) | 未先触发药铺主线调查，Q02 已接且妇人进店；按左侧柜台提示按 E 无对白，反之右侧可交易。 | **P0：支线阻断** |
| [#77](https://github.com/valuetodays/rpg-next/issues/77) | 商店交互点应亮起来并有清晰提示；药铺出售武器不合场景。 | 可发现性与内容逻辑 |
| [#78](https://github.com/valuetodays/rpg-next/issues/78) | Q03 委托人与商旅过近；老人初始住独居小屋，接取后在门口小路等待，收到家书后走回家，回访在屋内。 | 空间与分镜 |
| [#79](https://github.com/valuetodays/rpg-next/issues/79) | 周师傅收两两修补料钱，应显示花费 2 两及与获得物品一致的反馈。 | 通用资源反馈 |

#76 补充证据见 [用户复现](https://github.com/valuetodays/rpg-next/issues/76#issuecomment-7982590783)；#78 最新确认分镜见 [用户决定](https://github.com/valuetodays/rpg-next/issues/78#issuecomment-7983020289)，优先于早期候选。现有其他已记录问题 #1 M05 长按暂缓、#2 提示体验、#13 战斗目标保持原状态；不假定实机通过或在本轮无依据扩展修复范围。

## 3. 统一实施顺序

保持 F06 编号不变；新增 F07（实机阻断及通用交互/反馈/入场）、F08（家书空间分镜）、F09（最终综合回归）。先修复阻断，再做独立小增量，之后复用引擎建设到厨房和家书场景。每阶段单独 PR、自动化测试、正式设计/进度、CI 全绿后合并，再核验 main CI。下表为实施计划而非已完成状态。

| 顺序 | 阶段 | 内容及合并门禁 |
| --- | --- | --- |
| 0 | F06.01 | 隔离厨房样板已合并；确认 main #367，正式包不变。 |
| 1 | F07.01 | #76 真实复现及修复：新游戏实际走主线到 investigation_open，不取药铺可选调查，接 Q02，按提示进店，在柜台左侧按 E；记录触发格、面向、队伍与 flags、事件资格/分派及阻塞。先写失败回归，再针对证实的根因最小修复；同时验证先调查/后接、先支线/后主线、商店与默认对白、当前版保存恢复和支线完成。不能以取消 PARTY_HAS 等条件逃避问题。 |
| 2 | F07.02A | #77 可发现性：通用数据驱动商店/交互标记，实际可用区域高亮，近处显示 E 交易；与现有传送/剧情标记区别，不泄漏隐藏事件、不遮挡/抢占对白。测试显示/交互一致及状态转换。 |
| 3 | F07.02B | #77 商品配置：药铺以药品药材为主，明确不出售武器；检查出售/收购不同类别、起始装备、奖励及其他获取途径、经济/战斗回归。移除其他装备销售、是否新增合理购买地点或改变价格若影响产品平衡先请用户决定；不自动增加武器店。 |
| 4 | F07.03 | #79 通用资源反馈：SPEND_MONEY 成功后一次显示「花费 2 两银子」等真实金额；GAIN_MONEY 正向一致，复用获得物品表现，取消、余额不足、提交失败不得显示成功。读档/回访无重复效果，非阻塞，测试次数、金额、时序。 |
| 5 | F07.04 | #75 通用队友入场：基于实际队伍与当前领队位置，用空闲相邻格实例化真实同行者，再正常格移至目标，等待到达/朝向才首句对白。如需引擎原语先隔离测试；不同来向、领队、占位、失败/取消/重试、退场、存档及已有双 scope。不要求常态双人地图跟随或修改名字身份。审查 Q01/Q02/Q03/主线同类场景，只有确属同行者入场的才按通用契约接入；保留非同行 NPC 的合理独立出场。 |
| 6 | F06.02 | 日常行为定义/解析及确定性同图 MOVE/WAIT/FACE 循环；现有无配置 NPC 行为不变。 |
| 7 | F06.03 | 剧情优先、对话暂停恢复、等待/避让、取消失败及占用安全；禁止 NPC 触发玩家转场。 |
| 8 | F06.04 | NPC 独立跨图/剧情跨图动作，单一身份单一位置；离屏策略与当前版磁盘存档，安全门口和被堵等待。不可调用玩家 TRANSFER 假装 NPC 跨图。 |
| 9 | F06.05 | 正式 M02/M07 厨房、伙计日常、老板烧水行动与返场；柜台/餐桌动线，房间家具及预留后门。原夜袭及支线问询保持可达，不新增烹饪系统、后院或正式美术。 |
| 10 | F06.06 | 厨房和 NPC 行为综合回归：完整通关/三支线/领队/切图/当前存档/内容包安装回退；集中实机待验收。 |
| 11 | F08.01 | #78 老人小屋隔离空间、地图入口及重新分镜，保留两床/修旧物等生活化候选细节；老人小屋 ID 必须避开实际包、M07 厨房及 E05 测试 M06。规划真实道路、Waiting 位置、商人可达性，不人为延长跑图。 |
| 12 | F08.02 | #78 正式接入：接取前屋内→接取后屋外小路等消息→交信后沿小路走回小屋→回访屋内。复用 F06 跨图及 F07 入场机制；保留原读信、离去、沈柳注视与银子对白、知识边界，避免重复演员及跨图时意外影响玩家。 |
| 13 | F08.03 | Q03 空间变化完整回归：四来向、真实队伍与领队、可选旁证、持信期间切图/保存/恢复、交付及回访，原跨章节隐性呼应不变；无额外奖励或剧情。 |
| 14 | F09 | 统一第一章自动化回归及真实玩家集中验收准备。不得仅以 CI 成功关闭实机问题或宣称最终成品冻结。 |

## 4. 验收与工程约束

- GitHub 直接研发，不使用 Codex；遵循 AGENTS.md、Java 块式 if/else、core 不依赖 gdx、稳定身份与外置数据/引擎通用能力优先，不写支线专用生产 Java。保留实际在队条件，剧情停顿仍为通用 WAIT 可配置 0.3 秒。
- 明确区分可配置内容修正、引擎能力缺口与 UI；只在通用能力不足时扩展生产 Java。
- v0.0.1 前不兼容历史开发档，但每一新版本当前存档的校验、恢复、原子语义、异常失败必须通过。各新增地图/角色在新内容 revision 集成，不能改坏 E05 同引擎外置加载、更新和回退验证。
- 保护 F05 的完整主线、雨夜和跳过、16 种支线完成顺序、持有物和叠加领队作用域、章末取消/完成与隔离续接；再补覆盖 #76 主支线交错及商店访问不同顺序、新 NPC 的生命周期、入场时序、资源反馈与新增房间存档。CI 成功只证明观察到的自动化范围；实际图形/音效/动线和玩家手感仍需用户统一验收。
- 通过每阶段 CI 后在 issue 中补充修复 PR、精确证据与未确认项。若仅自动化通过，标记“工程已验证、待实机确认”，最终由用户集中确认；不要求每阶段亲自试。
- D26 人物正式美术、武学/剧情正式特效、第二章和 RC2 均暂停；不从临时资源或工程证据宣布成品冻结。

## 5. 新对话恢复

先查 main 实际 HEAD、交接 PR/CI、PR #74 与 #367、Issues #75–79 及 #76/#78 补充评论，再读 AGENTS.md、docs/PROGRESS.md、本文件、[F06 计划](f06-inn-kitchen-npc-routines.md)、[F05 综合回归](f05-integrated-regression.md)。先处理未通过的 CI，随后执行 F07.01；不重复历史已经通过的阶段。用户不需要复制完整对话；以仓库正式文档和实证为准。


## 6. F06.02 续接记录（2026-12-23）

F07.01–F07.04B 均已合并；F07.04B PR #86、main CI #388 SUCCESS（385 tests），正式包 v6。F06.02 [同图 NPC 日常行为](f06-02-npc-routines.md) 实现及测试待本轮 PR/main CI 核验；不启用正式 NPC 行为，不改变正式内容。通过后继续 F06.03，不重复 F07。仍由用户集中验收。


## 7. F06.03 续接记录（2026-12-23）

F06.02 PR #87、CI #389/main #390 全绿（391 tests）。F06.03 [日常优先级与避让](f06-03-npc-routine-priority.md) 实现/测试待本轮 CI；禁止生产剧情改动，下一阶段 F06.04 跨图 NPC/持久化。最终实机仍集中验证。


## 8. F06.04A 续接（2026-12-23）

F06.03 PR #88/main CI #392 SUCCESS。F06.04 拆为 A [世界身份、位置与存档](f06-04a-world-npc-state.md) 和 B 独立 NPC 跨图指令及测试。A 完成实现待 CI，保持 v6 正式资源、剧情不变；B 通过后才进入 F06.05。最终实机集中验证。


## 9. F06.04B 续接（2026-12-23）

F06.04A PR #89 / CI #393 / main CI #394 SUCCESS，main `f644313671bcd86f0fc333f29aa25043ac8f9d1e`，两次 406 JUnit（215 core、191 gdx）0 failure/error/skipped；E05/native rollback/Unicode 自检 PASS，实际桌面 WGL BLOCKED_ENVIRONMENT。 [NPC 独立跨图契约](f06-04b-npc-crossing.md) 实现及隔离测试待本次 CI；通过后 F06.05，预留独立 NPC 门侧格，不占玩家出入口；正式 v6 不变，集中实机待验收。

F06.05 前增加 F06.04C：受限、显式启用的离屏返程（默认冻结保持），使伙计在玩家一直留在大厅时仍自然返场；要求逻辑时间、暂停、占位及当前存档自动化验证，不执行全世界 NPC 模拟。


## 10. F06.04C 续接（2026-12-23）

F06.04B [PR #90](https://github.com/valuetodays/rpg-next/pull/90) / [CI #396](https://github.com/valuetodays/rpg-next/actions/runs/51329136346) / [main #397](https://github.com/valuetodays/rpg-next/actions/runs/51329915857) SUCCESS，main `36946ea384fecea5fd0023fd123b0261cd4039a3`；两次 414 JUnit（223 core、191 gdx）0 failure/error/skipped，E05/native rollback/Unicode 自检 PASS，桌面 WGL BLOCKED_ENVIRONMENT。 [有限离屏返程](f06-04c-offscreen-return.md) 实现/测试待本次 CI；通过后 F06.05，正式包 v6 未改，真实桌面集中验收。


## F06.05A · 正式厨房及伙计（2026-12-23）

F06.04C PR #91 / CI #398 / main CI #399 SUCCESS；main `68b3f35cb5ad2409895dae8e47a54b1ec882e02c`，420 JUnit（229 core、191 gdx）。正式包升 v7，M07 厨房与 M02 双向门启用；新增唯一世界 NPC char_f，复用 MOVE/WAIT/CROSS/CROSS_RETURN，两个地图槽共享身份。测试及 CI 待核验。F06.05B 才接入老板第 41 句后的实际厨房动作；不改原台词、支线或生产 Java。集中实机验收待完成。

[F06.05A 本地验证](f06-05a-inn-kitchen.md)： PR #92 首次本地测试失败（421 项，417 PASS、4 failure；新增厨房/伙计三项 PASS），已修正测试夹具及旧地图断言，待新 SHA 全套复验。CI #400 因额度无法启动；保留 hosted CI 与合并门禁，尚未合并。

## F06.05B · 老板烧水行动及返场（2026-12-23）

F06.05A PR #92 已合并 main `343834530b6530171cd3f347ba4352fb379f8970`。用户明确确认 GitHub Actions 额度恢复前暂以精确 PR HEAD 的本地全套自动化 PASS 为合并依据；保留 hosted workflow，不修改现有分支保护、不冒充 CI SUCCESS，合并后仍核对 main CI；恢复 hosted 额度后恢复原正常门禁。Windows 11 实际验证 `69d15cf1a907fdb03eb8e8cfe34194ed06c7311f`、ZIP SHA256 `3e6af9b592f044a585741b055ba9dfa6fcaa6e4f8b384dde2cee02f76d12424a`，2026-12-23 23:13:02–23:14:52 +08:00（110.177s）；421 JUnit（229+192）全 PASS、0 failure/error/skipped，五阶段均 exit 0，内容回退、native E05、实际桌面空格/Unicode 均 PASS。PR CI #404 与 main CI #405 均 failure、未运行任何 job steps，不能视为 hosted PASS。用户认可 %TEMP%\\rpg-next 报告目录。

[F06.05B 设计及测试](f06-05b-innkeeper-kitchen-scene.md)：正式 v8 外置场景，同一 char_e 在夜间原台词后实际走向厨房，原对话继续，结尾前回柜台；不变更生产 Java、原剧情及支线。实现与测试待本地全套验证；下一步 F06.06。

F06.05B PR #93 首轮测试 422 项，368 PASS、54 failures，均是同一离屏人物观察器直接查询不存在占用；已修正测试，未修改正式内容，待全套复验。详见 F06.05B 设计文档。

F06.05B 第二轮 422 项，421 PASS、1 failure；原 54 项已通过，唯一朝向断言修正为夜间返场 DOWN 与次晨原对白 gaze 后 LEFT 两个状态，待全套复验。

## F06.06 · 综合回归（2026-12-23）

F06.05B [PR #93](https://github.com/valuetodays/rpg-next/pull/93) 已合并，main `ce600dec87d074d47d4bc2f4c0a57b17402a1812`。精确 PR HEAD `ddb51bc0b3194e9aaaea1324affead34cd0545c7` Windows 11 本地全套 PASS（用户确认临时门禁）：ZIP `rpg-next-ddb51bc0b319-20261223T154728275Z.zip` SHA256 `87635ac3ca4df8c0b04a30e5ecc46ee7530e53c72f44225e99636a575abf43fb`，2026-12-23 23:47:28–23:50:06 +08:00，158.501s；422 JUnit（229 core、193 gdx）全 PASS、0 failure/error/skipped；五阶段 exit 0，native E05、内容更新回退及实际桌面空格/Unicode PASS（8 PNG）。前两轮测试观察器及朝向误断言均修正。Hosted #408 与 main #409 failure、无 job steps，不视为 hosted SUCCESS。

[回归方案及新增测试](f06-06-kitchen-integrated-regression.md)：夜间主线前重复进出厨房、两种领队 scope 叠加顺序持三支线物品的厨房存读档与完整通关、阻塞伙计返场存读档及释放。正式 v8 与生产 Java 不改；待全套复验，下一阶段 F08.01。

2026-12-24：PR #94 首轮本地回归 424 项、423 PASS、1 failure（伙计尚未到 M07、真正返场阻塞尚未验证），未执行后四阶段，未合并。详见 [F06.06 阻塞交接](f06-06-kitchen-integrated-regression.md)。根因待查；用户要求暂停新功能，先记录问题，F08.01 未开始。

## F06.06 最终状态

2026-12-24，[PR #94](https://github.com/valuetodays/rpg-next/pull/94) 按临时门禁合并至 main `bd223951a6fcc4d6bbc774e6230c6504663009fb`。Windows 本地验证 PR HEAD `b16f71c4e6e9fdc8fa51050fd237e707cfa32fd3`，424/424 JUnit 通过，五阶段全部通过。GitHub Actions [PR #413](https://github.com/valuetodays/rpg-next/actions/runs/51464123146) 和 [main #414](https://github.com/valuetodays/rpg-next/actions/runs/51465339361) 均为 failure，build 未返回执行步骤，无法据此确定失败原因。正式内容保持 v8，生产 Java 未改。F06.06 工程回归完成，集中试玩待验收。按用户要求停在此处，F08 未启动，不制作正式美术、不开发第二章、不发布 RC2。

[完整验证记录](f06-06-kitchen-integrated-regression.md)


## F08.01 恢复（2026-12-24）

用户明确恢复 F08.01；基线 main `56af78406f60fb67c63eb817a868f49b838e49e6` / CI #438 SUCCESS。先提交 [F08.01 详细设计](f08-01-elder-home-layout.md)，隔离样板另以 FULL CI 验收。上述历史暂停记录保留，不再阻止 F08.01 本阶段；正式美术、第二章、RC2 仍暂停。

设计 PR #106 / #439 / main #440 DOCS SUCCESS；M01/M08 隔离样板 PR #107 合并至 `3a207833ab44763e2043009b88fa2bc9710b2bbc`，PR #441 / main #442 FULL SUCCESS，实际 XML 均 429/429 全通过、新增 5/5、0 failure/error/skipped；五阶段成功、audit errors=[]，桌面 BLOCKED_ENVIRONMENT。F08.01 工程完成，F08.02 正式激活后续单独实现，#78 仍待集中验收。

用户确认 F08.01 小屋外观独立 3×3 Tile、室内 8×7 Tile；隔离样板、详细设计及自动化更新，待 FULL PR/main CI 后再进行 F08.02；保留原尺寸历史验收证据。

尺寸修订 PR #109 / #445 / main #446 FULL SUCCESS，429/429。F08.02 拆分 A [通用受保护 NPC 跨图事务](f08-02a-guarded-npc-departure.md)（隔离实现及验证），B 正式接入，修正 NPC passage 不得占玩家转场触发格的实际引擎约束。F08.02A 不改变正式剧情。

## F08.03 工程完成与 F09 续接

F08.03 [PR #114](https://github.com/valuetodays/rpg-next/pull/114) squash merged at `ffc78330777f5c4994dcc1c3748cc24c8d6d8f70`. [PR CI #460](https://github.com/valuetodays/rpg-next/actions/runs/51523122557) / [main CI #461](https://github.com/valuetodays/rpg-next/actions/runs/51525014481) FULL SUCCESS; downloaded actual JUnit XML each 442/442 (235 core, 207 gdx), 0 failures/errors/skips, ElderHomeIntegratedRegressionTest 2/2 each. Five stages success, audit errors=[], plan/audit/build success; exact head `181d53de445652ae774ee7fccee4e5714e94d744`, base `4421afd12b53051f462ce847cd92199c45e5d9d5`, merge preview `e492e15a7ad39a4174a010e13b4cd5f53520d4ef` rechecked before merge. [PR XML](https://github.com/valuetodays/rpg-next/actions/runs/51523122557/artifacts/17742541429), [main XML](https://github.com/valuetodays/rpg-next/actions/runs/51525014481/artifacts/17742149088). Delivery skipped by policy; actual desktop BLOCKED_ENVIRONMENT.

[F09 集中综合回归与玩家验收准备](f09-consolidated-playtest-regression.md)，待新增路线 FULL CI；实机与产品接受仍待用户，不扩大美术、第二章、RC2。

## F09.01 工程通过 · F09.02 集中验收（2026-12-24）

F09.01 [PR #115](https://github.com/valuetodays/rpg-next/pull/115) squash merged at `2d7c150d8883debad8601bacc99e91c08ccdb174`; [PR CI #462](https://github.com/valuetodays/rpg-next/actions/runs/51525762390) and [main CI #463](https://github.com/valuetodays/rpg-next/actions/runs/51530961115) FULL SUCCESS. Downloaded actual JUnit XML each 443/443 (235 core, 208 gdx), zero failures/errors/skips; new installed-v9 one-session regression 1/1 (PR 0.525s, main 0.516s). Five stages success, audit errors=[], plan/audit/build success. Exact PR head `5e4daf76dcc1fdc2e85adc4fffa6fd614f4819df`, base `ffc78330777f5c4994dcc1c3748cc24c8d6d8f70`, preview `852c4947632175bf930cbbab9f51fc29c4ae0f6d` rechecked before merge; main audit matches exact push checkout/head/base. [PR XML](https://github.com/valuetodays/rpg-next/actions/runs/51525762390/artifacts/17743603270), [main XML](https://github.com/valuetodays/rpg-next/actions/runs/51530961115/artifacts/17745487504), [PR audit](https://github.com/valuetodays/rpg-next/actions/runs/51525762390/artifacts/17743702316), [main audit](https://github.com/valuetodays/rpg-next/actions/runs/51530961115/artifacts/17745862148). Delivery skipped by policy; actual desktop BLOCKED_ENVIRONMENT. F09.01 engineering complete; hosted desktop was blocked and F09.02 local evidence subsequently passed (see current handoff). Human player acceptance pending.

[正式验收矩阵与 Windows Git Bash 单行命令](f09-consolidated-playtest-regression.md)。已核验精确工程 main 的本地全套 ZIP，等待一次集中试玩。六组反馈保留待玩家验收，不冻结第一章、不制作正式美术、不开始第二章、不发布 RC2。


F09.02 Windows local automated evidence PASS on exact engineering SHA `2d7c150d8883debad8601bacc99e91c08ccdb174`; user ZIP `rpg-next-2d7c150d8883-20261224T071225016Z.zip`, SHA-256 `ffa2ad5aa3ae14d35e2c161fcf5d34e2b25b1a836cf39e01d0bcc39749214409`, 2026-12-24 15:12:25–15:15:24 +08:00 (179.883 s). Actual XML 443/443 (235 core, 208 gdx), zero failures/errors/skips; new consolidated test 1/1 (0.918s); five engineering stages and two supplementary scope stages exit 0, 35 policy tests PASS; FULL scope, docs errors=[]. Actual desktop PASS (spaces and Unicode paths; 8 valid PNGs, 1280×720, RTX 3070, OpenAL ASSETS_READY, synthetic input and isolated save roundtrip). Native/E05 and content rollback PASS; unchanged engine/JAR/Java hashes. LWJGL unsupported JNI and Unsafe deprecation warnings observed, not failures. Human playthrough/audio perception remains pending; no issue closure, formal art, Chapter 02, RC2 or freeze.


## 第二轮玩家反馈与后续 F10（2026-12-24）

F09 本地工程 PASS，用户集中试玩已收集 #118–134 共17项，真实体验未通过/未验证项不关闭。统一见 [F10 正式实施计划](f10-playtest-feedback-and-implementation-plan.md)；调试小屋优先，沈柳入队剧情暂缓。当前只做规划，等待用户明确启动；不擅自实施。
