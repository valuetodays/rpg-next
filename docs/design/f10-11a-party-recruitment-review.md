# F10.11A · 沈柳正式入队与同伴出场审查（#122）

2026-12-25 · 设计候选，非正式剧本、非功能实现。用户同意恢复 #122 设计审查，普通技术事项自主处理；涉及正式入队节点或重大剧情调整须明确确认。#122 保持 open。

## 1. 依据与当前基线

- 实际 main `a56fd235a061184d1fb2dfcf1a04303fbfaeda6f`，Main CI #581 DOCS SUCCESS；工程 SHA `6b0360497ced3300ee21e336248685b4cb9777d0`，PR #184 / Main #579 FULL SUCCESS，实际 570/570（265 core、305 gdx），0 failure/error/skip。正式内容 v21；当前独立18站不变。历史 Windows 实机证据仅覆盖对应旧 SHA，最新实际试玩未验收。
- [#122](https://github.com/valuetodays/rpg-next/issues/122) 原 v9 反馈：进入临溪客栈，柳清禾直接作为地图人物出现，玩家认为已组队。用户要求先共同经历事情再正式入队；旧截图未保存可核查的实际 roster，因此不能认定重复生成或同一时刻已经入队。
- 依据 [正式剧本](first-installment-chapter-01-script-v1.md)、[因果时间线](first-installment-chapter-01-causal-timeline.md)、[人物档案](first-installment-chapter-01-character-registry.md)、[人物创作原则](character-creation-principles.md)、[演出原则](narrative-staging-principles.md)、[同行者入场](f07-04-companion-entrance.md)、[领队机制](story-map-leader.md)、[角色名册](obj-01-e03-01-companion-roster.md)。以实际 v21 外置 chapter-01-map-content.properties / growth.json 为行为依据，文档中未实施的草案不等同运行事实。

## 2. v21 实际时间线（源代码核查，非当前实机观察）

| 环节 | 实际外置事件/条件 | 人物与队伍 |
| --- | --- | --- |
| S02 首见药铺 | M03 patient_scene，末动作24 SET_FLAG child_helped；柳自付一副药并承诺次日再看孩子，介绍姓名并说明住临溪客栈 | 沈单人；柳独立在场。M03 普通柳演员 presence FLAG_FALSE:child_helped |
| S03 客栈初见/救人 | M02 普通柳演员 presence FLAG_TRUE:child_helped;FLAG_FALSE:healer_joined；night_scene 64 SET_FLAG night_scene_done | 沈协助扶许砚、柳救治；沈原想追击，听取现场风险后守门；仍未入队 |
| 次日客栈 | M02 xuyan_interview 40 SET_FLAG interview_discussed，41 SCENE_TRANSFER 到 M03 / next_day_visit；retry 保留 | 二人获许砚许可查渡口；柳要求先履行回访孩子的承诺，仍非实际队员 |
| 次日药铺 | next_day_visit 独立 SPAWN_ACTOR at 8,8，回访后第14动作柳表示一起调查；第15 COMMIT_FLAGS expected 完整旧旗标，updates child_revisited:true;xuyan_interviewed:true;healer_joined:true;investigation_open:true | 此时才实际加入 char_b，原临时演员随事件清理 |
| 自由调查 | M04/M05 普通柳演员仅 FLAG_FALSE:healer_joined；Q02/Q03 多处 PARTY_HAS:char_a;PARTY_HAS:char_b；M05 四种 warehouse_battle 分支 | 实际两人队伍，普通地图由领队槽代表，独立演出按需要入场 |
| S07–S09 | 赔偿、交信、急报、安置、chapter_finish；临时覆盖沈为领队，ENTER_COMPANION / 退场 | 已入队，章末是“继续同路去青岚门”的长期承诺，不是初次技术入队 |

growth.json 的 char_b.flag=healer_joined；GameSession activeParty 从 membership flag 派生，首次入队按成长配置建立角色，角色状态、共享背包和领队是不同概念。未入队者不是可用队员，单独演员存在不等于加入或有两份实体。ChapterOnePlaythroughTest.Playthrough.openInvestigation 已断言初见 M03、M02 存在柳演员，回访执行中 healer_joined=false / investigation_open=false，回访完成后队伍 [char_a,char_b] 且 M03 临时柳演员消失。故现有事件不是“客栈已经入队”，而是可能未让玩家明确感知队伍边界；不可凭史料断定现版本视觉 bug 已修复。旧 v9 的录像/存档未取得。

## 3. 候选取舍

### A（推荐）· 保持技术入队点，强化真实共同经历与双向决定

不是再写一段无关任务、也不是把技术 flag 默认提前。复用三个已经存在的经历：见证行医并各自有责任 → 夜袭中分工与分歧，沈以伤者状态和不确定风险调整判断 → 次日柳兑现承诺，二人商定局部合作。

- S02 仍先相识，各自行动；柳说住在临溪客栈，必要时增加一句明确她先回客栈（不增加地图任务）。避免在第一次见面就出现组队提示。
- S03 独立角色先在自己投宿的地方出现，既有救治/守门因果保留。候选仅改善镜头/朝向及可见动线；若需调整静态站位或独立入场，先核查夜袭从第15动作开始引用柳演员、夜间对话及次日问话必须可达，不能简单把 presence 删除。未审计路线前不承诺新增走廊、客房或实际随行系统。
- 回访末尾让两人面向彼此，有各自的决定理由与双向回应，再完成原原子入队事务。示意台词（非定稿）：柳：“许兄说的那条路，我也想去看看。一起走吧。”沈：“好。先去渡口，回来再看许兄。” 不宣称完全信任、不突然公开门派秘密、不新增选择或强制支线，不为解释系统而长篇说教。依据原场次核对知情边界及视线，避免提前泄露后段信息。
- 技术入队之后可用现有真实队伍菜单、受控剧情同伴入场与后续战斗验证边界；若需要显式系统提示，先审计现有资源通知与消息通道，禁止伪造银两/物品收据或把入队提示作为独立持久奖励；本候选不预设新增 UI。
- 章末继续同行的独立动机仍保留。柳对师门信息保有边界，沈为许砚承诺及调查同行，不转为恋爱剧情。现有第一章敌我、线索、经济、任务顺序、角色永久 ID 与成长表均不变。

优势：明确既有共同经历、给玩家一个可见的双向入队节点，不把叙事调整扩大为战斗难度或任务开放时机重写。局限：实际技术节点并未进一步推迟到旧仓房或章末；如果用户希望技术入队确实更晚，A 不满足该新定义。实际入队画面还有待玩家验收。

### B · 旧仓房共同涉险后正式入队（暂缓）

确实推迟 char_b 加入，需要重新设计回访时 investigation_open 与 healer_joined 的分离、M04/M05 普通柳演员存在和四支仓房战斗参战组成、战斗成长与补偿/后续同伴入场、Q02/Q03 何时开放及旧档。若先单人战斗会改变第一章平衡；若柳参战但不是队员，则现有 activeParty 和 ENTER_COMPANION 不支持此语义，不能通过临时入队又离队伪装或直接使用 excluded（它只排除已在队者）。需要明确产品决定及独立试验，不默认实施。

### C · 章末正式入队（暂缓）

与长期同行承诺一致，但会使整个第一章大多数两人任务、领队、战斗需要临时同行或重新开放设计；与“第一章两人行动中心”和现有 Q02/Q03 自由交错契约不兼容。非推荐。

## 4. 拟实施阶段（均尚未开始）

| 阶段 | 内容 | 放行条件 |
| --- | --- | --- |
| F10.11A | 本文事实审查、候选及范围 | DOCS required build；无正式资源变化 |
| F10.11B | 若认可 A，隔离外置剧情候选；保留原 v21 文件，先固定回访末尾双向决定及必要朝向/安全走位，S02/S03 仅核实必要改动；无新的复杂状态、脚本语言、正式美术 | 真实输入、事件失败和读档；所有旧测试保留，FULL PR/main |
| F10.11C | 隔离通过后正式资源升级至下一 revision（按实际届时版本），保留旧 v21 的可复现基线、必要的真实旧档迁移/回退证据；只迁移通过审查的外置资源 | FULL PR/main 实际 XML/audit、现有规则门禁 |
| F10.11D | 最新固定 SHA 集中实机验收（不要求用户立即执行） | 试玩看出单人与正式入队的转折、实际在队与场景人物关系正确；确认后再讨论 #122 关闭 |

隔离验收最少矩阵：初始 roster 仅 char_a；M03 初见、M02 初入/夜救/回访前跨图和读档不产生 char_b 状态；独立柳演员不重复，对话能进出；回访前失败、retry 后不会提前加入或重复消耗 ONCE；提交后一帧 roster char_a+char_b、临时演员清理、当前领队沈、首次创建一次且无额外经济；旧 v21 已入队档不重播入队、未入队旧档在正确事件继续；旧档不改原文件，验证当前新档与原档回退的边界。真实四种仓房战斗、Q01、Q02/Q03 交错及领队 scope、M02 入场/退场、章末和 v21 宝箱回归全部保留。F10.10 单场排除能力不改变本批。托管 desktop BLOCKED_ENVIRONMENT 仍不能等同玩家通过。

当前仅提交文档；A 是推荐候选，不是用户确认的正式改稿。若用户希望真正推迟技术节点到 B/C，需要明确决定后再设计；其余技术决定自主处理。#122/#75 等反馈不关闭，正式宝箱进一步分布、正式参战剧情、正式美术、第二章、RC2、冻结不启动。
