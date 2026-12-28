# F17 · 第一章美术与音频资源准备度审查

2026-12-28。用户授权 F17 盘点与规划；不生成、修改、正式迁移任何美术/音频，不改变剧情、数值、稳定角色 ID、代码或存档。本轮以实际 main `6e7c087f80b9aaf1b744b402259b81bfbd62e6d9`、[PR #283 / PR #790](https://github.com/valuetodays/rpg-next/actions/runs/52247780070)、[Main #791](https://github.com/valuetodays/rpg-next/actions/runs/52248254202) DOCS SUCCESS 为起点；[F16 工程证据与集中试玩](f16-chapter-01-product-readiness.md) §7–8 最新 FULL 为 main a1237ac0319b0f2f702e5cf38b9c77ae0587a864 / [#789](https://github.com/valuetodays/rpg-next/actions/runs/52246786441)，156 XML、741/741（Core 302、GDX 439，无失败/错误/跳过），F16.02 门禁证据已在 [PR #283](https://github.com/valuetodays/rpg-next/pull/283#issuecomment-8142922937) 归档。正式内容 v22，综合试玩 chapter-01-integrated-01。Protect main 30390551 active；本轮仅 DOCS，后续严格遵循实际 PR/main 门禁。

## 1. 盘点口径（F17.00）

- **正式占位/正式成品**：当前正式 manifest 实际加载的文件和程序化表现；占位资源绝不因可运行而标记成品。
- **候选已存在**：原始隔离归档中存在、可解码、摘要相符，或者已知历史母稿/导出记录。前者本轮已重新读原 ZIP，后者仅沿用既有记录。两者都不是正式迁移或玩家通过。
- **候选配置覆盖**：在 B5a/D 及综合试玩重建路径中有实际资源引用；按文件、配置、角色槽位、逻辑 ID 分别统计，不把它们相加为完成百分比。
- **待制作/待确认**：明确尚无对应候选绑定、仍使用共享占位、或者表现与使用权/视觉体验仍需确定；缺候选绑定不证明独立美术工作区绝对无原图。非当前第一章可达内容不列为首期必做。实际覆盖以 [F12–F13 证据](f13-story-verification.md) 与 [F15](f15-battle-simulation-and-balance.md) 为准。

## 2. 正式 Git 树与真实历史归档（F17.01）

以 Git trees recursive API 读取实际 main，795 项树/文件记录、truncated=false。正式 content-pack.properties 明确 v22，20 个内容文件（含 engine-core 中的 chapter 配置，未将未引用的旧 story-art 计入）。8 个 TMJ（M01、02、03、04、05、07、08、09）、一份 32×32 TSJ、两张 PNG：`actors/temporary-roles.png`（共享九角色模板，96×2304）与 `tilesets/chapter-01-blockout.png`（256×64）。其余为 manifest、规则、场景及剧情配置。无正式独立 presentation.json 或外置 WAV/OGG/MP3/字体文件；保留程序化图形、声音及系统字体机制。测试资源、旧 v19/v20/v21 夹具和母稿不是正式文件。

本轮从独立保存档案重新只读取出两份原 ZIP（未重建），逐个检查整包 SHA-256、ZIP CRC、路径唯一、内部 manifest 的路径/字节/SHA-256，与实际 Git 中 `engine-gdx/src/test/resources/playtest/art.sha256` 比对，对所有 PNG 完整解码。未写回档案、玩家机器或仓库资源。

| 归档 | ZIP 字节 / 非目录条目 | 内容文件 / PNG | 本轮实际 SHA-256 |
| --- | --- | --- | --- |
| rpg-next-art-D26.09B3-isolated-content.zip | 2,866,910 / 73 | 70 / 50 | 14b40b126616ddd0697239fff24e34cb80875a160614e4d97326470732e35815 |
| rpg-next-D26.09C3-D.zip | 2,870,277 / 74 | 71 / 51 | d196d952181bb42d241fb934326e395e478884b0f6cd7a8c286123b205a2f2f2 |

- 两整包摘要与 [B3 归档](d26-09c-art-acceptance.md)、[D 归档](d26-09c3-d-presentation.md) 一致，CRC 正常，70/70、71/71 内部文件集合、字节数及摘要一致，无解码失败。B3 的 50 PNG 均与 D 的同路径文件字节相同；D 另外有 `objects/white-edge.png`。两归档均无外置音频。
- D 对当前综合试玩 SHA 清单 51/51，零缺少、多余或哈希不符。B5a manifest 的 51 PNG 路径集合与现行清单一致；尺寸夹具 CSV 列出其中 48 个，另三张为共享 actor/tileset 及白沿草图，不能误写成缺图。D 的两张正式占位 PNG 按 Git blob 算法重算与实际 main 完全一致（bc00a3874cd7490f91494e4d16cff9f310422f8a / 33895d21e815faf444b9d3b010e623b5da616218）。
- D/B3 除全部 50 张共有 PNG 不变外，共有70文件中60字节相同、10变化（manifest、章节、presentation、7 TMJ），新增白沿草图，无删除。仍需保持剧情逻辑、坐标与演出候选的边界，不能把 D 全包直接覆盖正式 v22。
- D 与综合版也非同一 revision。IntegratedPlaytest 以仓库正式基础和累计测试夹具/脚本重建 D，追加对白组合配置，再从单一真实 D/C24/C/B5a 源逐张验摘要，生成独立临时综合包；本轮核实 D 原归档，不假定玩家本地目录、其他候选的最新实际字节或母稿全部重新验证。
- 历史 B3 C2 真实 Windows GPU smoke PASS（准确 SHA 65b69839c520404732c72132a437c57bdc520d7d），C3 玩家实际试玩报告问题，A 五项 5/5 实际反馈和木桥认可保留；当前 #789 托管 GPU BLOCKED_ENVIRONMENT。静态 PNG 解码及清单通过不构成最新 GPU/听感/玩家验收。

## 3. 候选资源清单与真实使用缺口

| 类别 | D 文件数 | 已有配置/表现 | 当前优先缺口 |
| --- | ---: | --- | --- |
| 角色图集 | 15 | 1 共享模板、9 独立四向行走 atlas（32×64/帧，108帧）、5 独立战斗 atlas（64×96/帧，49有效帧，按历史 B3 静态证据）；11 个 actorSprite 绑定含2战斗别名 | 见 §3.1，首要补齐常驻/支线角色及纸鸢战斗，不为未登场角色批量生产 |
| 头像 | 10 | char_a 3、char_b 6、char_d 1；256×256 | 双主角的实际表情可读性、关键 NPC 是否需独立头像按剧情确认，不要求所有 NPC 多表情 |
| 立绘 | 3 | char_a/b/d，各512×768；综合版双人明暗、换位、旁白清除 | 主角一致性与实际对白空间；第三位及未登场角色不提前透露或强制配置 |
| 物品/剧情/武学图标 | 19 | 规则物品9/9、剧情物品7/7（其中 letter 复用规则信件图）、武学4/4，均128×128 | 已齐文件不重复生成；先查实际 HUD、分类/名称、对比及遮挡；地图道具与库存图标不混算 |
| 武学效果 | 1 | 四种武学共12帧（4条3帧 strip，64×64/帧），均 impactEffect，原 windup/travel/recovery 不变 | 命中位置、辨识、治疗表现、粒度和实际节奏；起手/飞行是否要专属素材按武学确定，不强制全三段 |
| 地图图块 | 2 | 共享旧 blockout 加 B2 候选，同为256×64/16 GID，覆盖8地图引用 | 转角/岸边、地面重复、独立建筑/家具、自然边界和邻图地标；不独立修改碰撞或西出口 |
| 地图物件 | 1 | 白沿草32×32，B5a/C/D 实际配置链接 q02_herb | 正式仓房宝箱当前程序化表现；纸鸢、信件、药包、铜牌等展示资源按实际出现位置选择 |
| 合计 | 51 | 49 RGBA、1 RGB、1 调色板 P（两共享旧 PNG 不要求透明） | 不是成品件数或完成率 |

### 3.1 角色与敌人

从实际 chapter 的八条 map.actors 列表静态提取 30 个地图演员槽、22 个不同局部 ID；不含 player、运行时队伍/临时生成槽。按 B5a/D 的显式 actorSprite 和既有 actorIdentity 别名映射：7/22 局部 ID 有独立行走图：net_mender、liuqinghe（指向 char_b）、innkeeper、xuyan、herbalist、shortknife、club。其余15个局部 ID 仍走共享模板：merchant、porter、elder、kite_child、aunt、zhou、q02_customer、q02_clerk、messenger、waiter、fever_child、child_family、q02_customer_inside、kite_thug、equipment_vendor。q02_customer 与 q02_customer_inside 同一 worldNpc char_h 两地身份，不能算两个独立新人物；innkeeper/elder/waiter 共享 HOME/VISIT 也不重复制作。不将局部 ID 当新的永久角色 ID，不以 7/22 估算全章视觉完成率。player 对应 char_a 已有候选；char_d 也已有独立图，但正式第一章未观测到参战/登场，不提前接入。

首期补齐候选的优先分组（仅建议，非新增剧情及人物设定）：① 纸鸢孩子、梁婶、老人、周师傅、妇人及药铺伙计；② 客栈伙计、发烧孩子及家人、报信弟子；③ 卸货商贩、搬运者、装备铺掌柜与纸鸢争夺男子。允许次要 NPC 共用同职业但不混淆关键身份的合法模板，具体造型与人物一致性需按 [AI 人物制作规范](ai-character-art-production-workflow.md) 原有设定确认。重要角色优先保证脸、衣装、主辅色、四向比例、脚底锚点、明确伤病姿态；不重做已存在高清母稿。已知枪棍身高偏差、行走镜像衣饰反转问题先评估现有图。

规则文件 8 个遭遇，其中正式脚本 5 个 BATTLE 动作只引用 chapter_hired（4种前置分支，短刀、棍棒）及 kite_robbery（纸鸢男子 kite_robber）。D 独立 battleActor 为 char_a/b/d、chapter_shortknife、chapter_club；纸鸢敌人无独立战斗图，是当前可达战斗明确缺口，其他6遭遇未作为本章正式触发，不因存在规则 JSON 而生产新敌人。按 [F15](f15-battle-simulation-and-balance.md) 的真实观测复核，不调整武学、敌人数值。

### 3.2 剧情、场景和 UI

源脚本已有 collapse / medical_care / offer 三类可复用姿态动作定义、14 个 SHOW_PROP（PAPER/TOKEN/PARCEL/KITE，无显式 image）、2 个逻辑地图物件（白沿草/正式首箱），未直接声明 PLAY_EFFECT 或 PLAY_SOUND 动作。现有开场4镜头含雨夜赶路、闪电黑影、进入客栈、次日清晨；光照、雨、闪电、淡入淡出等已有通用配置。D 的 presentation 没有 mapProps/sceneEffects/audio，白沿草由实际 object.image 绑定，不代表所有剧情道具都有独立场景图。优先选择已有图标可安全复用的 SHOW_PROP、诊脉/疗伤/受伤表现及雨夜/章末关键画面；若需额外演出或绑定改变正式脚本，须另行授权，不能把已有 PLAY_EFFECT/PLAY_SOUND 能力重复实现。

UI 已有标题/菜单、地图标记、任务、装备/道具/战斗指令、行内及属性程序化图标，且综合版已有双人对白舞台、战斗站位样板。无独立成品 UI 皮肤声明；优先字体覆盖、DPI、拥挤标签、布局及原美术一致性而不是全面推翻。StoryFont 在 Windows 依赖已安装且覆盖实际文本的中文字体，无合格字体明确失败；HUD 有默认 bitmap 回退。正式分发字体是否需独立授权、开源字体或仅支持当前 Windows 环境，未来发布前需确认，不擅自打包系统字体。

### 3.3 音乐及音效

实际 StoryAudioPlan 当前有6个 Track（TITLE、VILLAGE、TRAIL、TEMPLE、BATTLE、ENDING）和12个 Cue（SELECT、CONFIRM、TRANSFER、HIT、SKILL、HEAL、ITEM、GUARD、POISON、THUNDER、VICTORY、DEFEAT），另有雨声及环境/剧情/武学命名音源的既有可选能力。正式与 D 都没有外置音频，StoryAudioAssets 对未声明 track/cue/rain 使用 StoryWave 合成回退；不因无 WAV 文件而写成“无声游戏”。[ASSET-LICENSES](../../ASSET-LICENSES.md) 的早期 P04 11 cue 是历史记录，当前枚举已12（含 THUNDER）；这里只记录事实差异，不更改原证据。

优先规划减少首期配乐数量但覆盖现有标题/村庄/行旅/室内/战斗/结局六个槽，选择独立乐曲还是有意共享/变奏需要音乐方向确认；雨声及雷声、UI 确认/传送、普通命中/武学/治疗/使用药品/防御/中毒/胜败按真实操作分类。先评估合成占位音色是否可用，需要替换时才制作原创音频。新音源必须符合 [外置音频契约](d25-05d1-external-audio.md)：标准 PCM 16-bit little-endian WAV、mono/stereo、8–48 kHz、严格 RIFF 头/数据块，短音效1MiB、长音频32MiB/文件、不同外部文件96MiB预算。后续验证真实听感、循环边缘、音量层次、静音、设备异常、切图/入战/结局恢复；不以 waveform 解析或 OpenAL ASSETS_READY 等同于音质。无授权不生成、下载、引入已有音乐或样本。

## 4. 后续制作顺序与退出边界（F17.02 计划）

先按“复用已有→补最小缺口→隔离组合→真实集中验收→单独正式迁移决策”。以下只排序，不启动资源制作、代码变更或新的外部仓库：

| 建议批次 | 对应输出 | 门禁 |
| --- | --- | --- |
| A 候选资源锁定 | 以现行51张真实 D PNG 为可追溯基础，选择双主角和已有 NPC 的候选；逐类记录来源、版本、原稿、导出及权利；保留全部旧版本 | D 的实际静态验证已 PASS，玩家当前 GPU 及风格未验收；选择成品方向须确认，不强制重生成 |
| B 关键人物缺口 | 先纸鸢/家书/白沿草及客栈、药铺关键常驻人物；纸鸢敌人战斗动作 | 资源样板先隔离，稳定角色/局部槽不变，实际路段与动作覆盖，按已有尺寸和脚底锚点 |
| C 地图物件与演出 | 基于已有8图、16 GID 及白沿草样板，补必要可辨识地貌、家具、宝箱/道具与关键剧情表现 | 不改变可走范围、出入口、剧情条件；保持候选与正式区分，已有演出接口足够则不新增 |
| D 视听统一 | 现有4技能效果及已齐的各类图标先评估，选必要的配乐与音效；UI/字体可读性与声音层级验证 | 不改战斗规则；独立视听预览、静音、DPI、中文字形、许可来源及实机确认 |
| E 第一章隔离集中验收 | 使用 F16 §8 原入口、同一候选真实文件及完整路线，必要时小屋复现 | 自动化、真实桌面、玩家验收分别记录；正式迁移必须另行授权，正式发布不在此计划 |

正式资源入库前复用 [尺寸规范](art-resource-size-v01.md)、[美术制作规范](ai-character-art-production-workflow.md) §8 独立 rpg-next-art 工作区、[资源来源政策](../../ASSET-LICENSES.md)；保存独立高清原稿、生成/参考来源、许可、原生尺寸、派生关系、SHA-256 及验收状态。仅确认游戏导出物进入候选 manifest；PNG/帧/矩形/透明/音频格式、引用、组包、内容更新回退、同版本存读及正式数据保持，使用现有 F11/CI，不另造清单工具或资产管理平台。若未来需正式迁移需明确具体文件、实际 GPU/玩家体验及发布范围。

本轮 F17.00/01 静态盘点与 F17.02 计划已形成，待 DOCS PR/main；所有正式资源、母稿、旧候选、26 个开放反馈 Issue 及 F12.08 隔离候选不变。跨版本存档仍遵循0.0.1前暂不考虑政策。交易/当铺、村西出口、轻功、第二章、RC2 和正式迁移继续延期。下一步若继续实际资源制作需用户确认首批方向；人工集中试玩继续暂缓，不能预先宣布素材或第一章成品通过。


## 5. F17.A 后续实际来源复验

用户授权按 A 开始；F17.00/01 与计划 PR #284 已合并，PR #792、Main #793 DOCS SUCCESS。最新 [F17.A 候选锁定、来源对照及首轮制作任务](f17-a-candidate-provenance.md) 复读 10 个独立美术源包，与现行 D 的 48 个 PNG 精确交叉匹配，其余 3 个实际对照 Git，全部 51 来源明确。45 首期复用、4 未登场保留、2 占位回退；不生成重复资产，不将静态来源核查等同视觉通过。F17.B 先纸鸢支线，正式迁移、最新实机及人工集中试玩仍待后续。
