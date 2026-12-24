# F08.03 · Q03 小屋空间变化完整回归（2026-12-24）

F08.02B2B [PR #113](https://github.com/valuetodays/rpg-next/pull/113) merged at `4421afd12b53051f462ce847cd92199c45e5d9d5`. [PR CI #458](https://github.com/valuetodays/rpg-next/actions/runs/51519716850) and [main CI #459](https://github.com/valuetodays/rpg-next/actions/runs/51522370926) FULL SUCCESS; actual XML archives each 440/440 (235 core, 205 gdx), 0 failures/errors/skips; five stages success, audit errors=[], plan/audit/build success. Exact PR head `c2a6100faebd0a95c13d2fb928ded5f7bc0b3971`, base `5e6f3af5bb5055c3b5ab912e2f16e51647f982c9`, preview `db56fe20130e828a249e2434ce61f832b3583b95` checked immediately before merge. Delivery skipped by policy; actual desktop BLOCKED_ENVIRONMENT. Native E05 repair verified. [PR XML](https://github.com/valuetodays/rpg-next/actions/runs/51519716850/artifacts/17740064573), [main XML](https://github.com/valuetodays/rpg-next/actions/runs/51522370926/artifacts/17742631768).

## 范围与基线

正式 v9 已通过 B2B，不扩大剧情及奖励、不更改生产 Java、地图、正式资源、存档格式或测试门禁。仅补齐接取与持信空间变化的真实输入链；仍以早期正式 [F04.08](f04-08-family-letter-regression.md) 和 [F08.01](f08-01-elder-home-layout.md) 为契约。保留全部 440 既有 JUnit 测试。

| 验证维度 | 既有正式回归 | 本轮补强 |
| --- | --- | --- |
| 小屋尺寸、双床、门、原 M01 非相关区域不变 | ElderHomePrototypeTest、ElderHomePortalContentTest | 保留原断言 |
| 未接、接取、等待、回家唯一永久身份 char_g，交付四向，拒绝后存档重试 | ElderHomeLifecycleCandidateTest（已迁到正式包） | 室内四方向真实接取、原九句对白与站位、真实 Q02 引导作用域、空屋往返与磁盘恢复 |
| 实际队伍、既有作用域、可选旁证、无旁证、知情边界、取消/守卫、阻塞、交付四向及停顿/朝向 | FamilyLetterQuestContentTest | 使用未经修改的正式导出包，在真实 Q02 引导存在时完成两条旁证及持信路线 |
| 主线与三支线交叉、两种长作用域次序、结章、回访、厨房 | ChapterOnePlaythroughTest | 持信且 Q02 引导未完时，空屋→客栈→厨房→药铺→东岸→回村交信→回屋回访→告知商人；每个远端检查点写盘/重建会话 |
| 无额外奖励或剧情，原跨章隐性呼应 | 原 Q03 台词及物品、银两、经验、角色资源精确断言 | 不改内容，重复日常与报告，检查任务、物品唯一性、主线目标、角色、银两、包袱及作用域恢复 |

## 实施

新增 ElderHomeIntegratedRegressionTest 两项 JUnit，以真实 StoryContentBundle.exportBundled/load（无 fixture 改写）、真实玩家输入、实际 Q02 引导而非伪造旗标、当前版本 SaveFile 磁盘存读档。第一项覆盖 M08 接取四方向（四次从同一真实磁盘检查点恢复）；第二项保持两套长作用域与唯一家书，在独立地图上连续保存恢复，再交付及回访，保留 Q02 引导。预期 442 个 JUnit（235 core、207 gdx），仅以实际 XML 核实为准。

## 验收

PR 必须 FULL，精确 base/head/merge preview、实际 JUnit XML、五阶段、scope audit errors=[]、最终 build success；合并后再验证 main FULL。当前待 CI，不能宣称通过。F09 再统一实际 Windows 玩家图形、入口可发现性、剧情观感与集中回归；issue #78 保持开放。无正式美术、第二章或 RC2。

## 工程门禁结果

F08.03 [PR #114](https://github.com/valuetodays/rpg-next/pull/114) squash merged at `ffc78330777f5c4994dcc1c3748cc24c8d6d8f70`. [PR CI #460](https://github.com/valuetodays/rpg-next/actions/runs/51523122557) / [main CI #461](https://github.com/valuetodays/rpg-next/actions/runs/51525014481) FULL SUCCESS; downloaded actual JUnit XML each 442/442 (235 core, 207 gdx), 0 failures/errors/skips, ElderHomeIntegratedRegressionTest 2/2 each. Five stages success, audit errors=[], plan/audit/build success; exact head `181d53de445652ae774ee7fccee4e5714e94d744`, base `4421afd12b53051f462ce847cd92199c45e5d9d5`, merge preview `e492e15a7ad39a4174a010e13b4cd5f53520d4ef` rechecked before merge. [PR XML](https://github.com/valuetodays/rpg-next/actions/runs/51523122557/artifacts/17742541429), [main XML](https://github.com/valuetodays/rpg-next/actions/runs/51525014481/artifacts/17742149088). Delivery skipped by policy; actual desktop BLOCKED_ENVIRONMENT.
