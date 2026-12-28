# F17.A · 第一章候选资源锁定与来源对照

2026-12-28。用户在 F17 静态盘点后授权开始 F17.A，保留已认可画风、尺寸和既有候选，正式迁移、玩家集中试玩仍暂缓。实际 main `9eaff7aa77e7f03ac120f7380bb86066eabb6f39`，[PR #284](https://github.com/valuetodays/rpg-next/pull/284) / [CI #792](https://github.com/valuetodays/rpg-next/actions/runs/52249784832) / [Main #793](https://github.com/valuetodays/rpg-next/actions/runs/52249940440) DOCS SUCCESS，实际原计划与审计零错误，证据归档于 [PR 评论](https://github.com/valuetodays/rpg-next/pull/284#issuecomment-8143191428)。最近 FULL 仍为 #789，156 XML、741/741（Core302、GDX439）。本轮对照是制作基线，不是正式美术冻结或玩家实机通过。现有 v22、综合版 01、全部延期项不变。

## 1. 复用原则和真实验收

直接沿用 [制作规范](ai-character-art-production-workflow.md) §17 用户明确认可 D26.07 两主角风格与尺寸的决定，以及 [资源尺寸规范](art-resource-size-v01.md) §7；不重复要求批准。char_a/char_b A01 原有角色身份、配色、服装、锚点和现行导出规格保持，制作新角色按同一原创画风参考，禁止提取或模仿其他游戏具体素材。正式使用前必须另行确认真实画面、来源及权利。

本轮实际重新从独立文件库读取 10 个历史 **美术源包**，不是运行候选 ZIP。逐包重算 SHA-256，CRC、条目路径唯一性均通过，454 非目录条目、366 PNG 完整解码。前九个有历史整包 SHA 均完全一致；B01 没有历史整包 SHA 对照，实际四张源图 SHA 各与制作规范 §8.3 一致（未将新整包 SHA 误记为历史值）。与此前独立取回的 D 原 ZIP（实际 SHA `d196d952181bb42d241fb934326e395e478884b0f6cd7a8c286123b205a2f2f2`）逐张比较，D 51/51 PNG 与当前 Git [综合试玩 SHA 清单](../../engine-gdx/src/test/resources/playtest/art.sha256) 相符。48 张匹配独立美术源包中同字节导出物，每张恰好一个匹配；另 3 张实际从 main 拉取 Git blob 解码，重算 SHA 与 D 完全相符。未覆盖、改写、重新压缩任何源包。没有推断本地 NAS/工作区最新文件，源图的视觉质量及使用权不由哈希证明。

| 源包代号 | 独立原档 | 文件/PNG | ZIP bytes | 实测整包 SHA-256 | 对照 |
| --- | --- | ---: | ---: | --- | --- |
| S08 | `rpg-next-art-D26.08-world-style.zip` | 34 / 30 | 12941323 | `c665af3bc8bb96e0e54d24ac1d3676cb49129d0595b9e5301020b285647b00ca` | 历史整包 SHA 一致 |
| S2 | `rpg-next-art-D26.09B2-map-npc.zip` | 69 / 55 | 4905066 | `95570f352fe589770b3ecc01d23ca211de547ad94594c25780d2cf21d2093c0b` | 历史整包 SHA 一致 |
| S3 | `rpg-next-art-D26.09B3-character-enemy-icons.zip` | 193 / 156 | 21323096 | `57428ee6505c6a3dc7631e47848d58c80e8f71f9d34a019ad1244e2a82901189` | 历史整包 SHA 一致 |
| A07 | `rpg-next-art-char_a-A01-D26.07.zip` | 29 / 26 | 12196442 | `df7893b4b5d19f576893b693fb6d00f46b15ecc1b93862dbd44c40f2ddca63b4` | 历史整包 SHA 一致 |
| A1 | `rpg-next-art-char_a-A01-D26.09B1.zip` | 46 / 34 | 5024618 | `aadfb091ac24a11165d7c05e8f3420d2c9c3c1bc6b8bcc60d11e972cfccd0e54` | 历史整包 SHA 一致 |
| B04 | `rpg-next-art-char_b-A01-D26.04.zip` | 10 / 10 | 3405072 | `7d0a9672f038f57470010f1196843e28f52cfa2c77b0eeced0a2fd00425c66db` | 历史整包 SHA 一致 |
| B04B | `rpg-next-art-char_b-A01-D26.04B.zip` | 21 / 19 | 27961138 | `73092037c3cd12ca10a80a333b18d4203e527cf5d254273d074655c005471dcb` | 历史整包 SHA 一致 |
| B05 | `rpg-next-art-char_b-A01-D26.05.zip` | 24 / 17 | 2351705 | `26a08c29bb24a68948ff44da834fdc9de5c4faf7987043ee0e193f9624ab53d8` | 历史整包 SHA 一致 |
| B06 | `rpg-next-art-char_b-A01-D26.06.zip` | 24 / 15 | 1710265 | `d2e3ace39d2190dacd6ebe183bb08fc4f0e0299891a28e6d8ebd105f885d6c4c` | 历史整包 SHA 一致 |
| B01 | `rpg-next-art-char_b-A01.zip` | 4 / 4 | 20835425 | `b35859c9fe890d50d4d6b824da2a3cbadccacd055c2f81a6979c507fd5d7886d` | 4 PNG 与 §8.3 逐项一致 |

历史资料来源：[D26.02–08](ai-character-art-production-workflow.md) §8–17、[D26.09B1/B2](d26-09-isolated-art-integration.md) §6–7、[D26.09B3](d26-09b3-chapter-art.md) §2–6。B04B 和 B01 属于来源/风格研究保留包，不作为现行 D 运行导出；另有历史表情母稿、白沿草高清母稿等尚未独立重读，不宣称全部母稿已复核。10 个源包只读复验，不建立新资产管理系统，不创建新仓库。

## 2. 锁定 51 个导出物的来源及用途

所有路径以 D content-pack 为根；源包路径以 rpg-next-art/ 为根，原字节 SHA 用现行 art.sha256 单一清单，不重复造运行时 manifest。下表“复用候选”指保留已有候选用于后续隔离制作，不代表玩家认可、正式迁移或不再允许改进。4 张 char_d 资源保留但不为当前章提前绑定；2 张正式共享占位回退；45 张当前首期复用候选（包括 B4 白沿草）。现行 51 路径不删除、不重命名。源包中的高分辨率母稿、参考及旧预览不作为游戏运行资产。

| D 路径 | 实际尺寸/模式 / bytes | 处置 | 字节完全相同的来源 |
| --- | --- | --- | --- |
| `actors/char_a-A01-B02-192x384.png` | 192×384 RGBA / 57422 | 复用候选 | A1 / `characters/char_a/exports/D26.09B1/char_a-A01-B02-192x384.png` |
| `actors/char_a-A01-W02-96x256.png` | 96×256 RGBA / 32858 | 复用候选 | A1 / `characters/char_a/exports/D26.09B1/char_a-A01-W02-96x256.png` |
| `actors/char_b-A01-B01-192x384.png` | 192×384 RGBA / 56031 | 复用候选 | B06 / `characters/char_b/exports/D26.06/char_b-A01-B01-192x384.png` |
| `actors/char_b-A01-W02-96x256.png` | 96×256 RGBA / 32749 | 复用候选 | B05 / `characters/char_b/exports/D26.05/char_b-A01-W02-96x256.png` |
| `actors/char_d-A01-W01-96x256.png` | 96×256 RGBA / 34947 | 保留，未登场 | S3 / `characters/char_d/exports/D26.09B3/exports/char_d-A01-W01-96x256.png` |
| `actors/char_d-B01-192x384.png` | 192×384 RGBA / 39209 | 保留，未登场 | S3 / `characters/char_d/exports/D26.09B3/exports/char_d-B01-192x384.png` |
| `actors/club-B01-192x288.png` | 192×288 RGBA / 36327 | 复用候选 | S3 / `monsters/chapter-hired-style-study/exports/D26.09B3/exports/club-B01-192x288.png` |
| `actors/club-N01-W01-96x256.png` | 96×256 RGBA / 25938 | 复用候选 | S3 / `monsters/chapter-hired-style-study/exports/D26.09B3/exports/club-N01-W01-96x256.png` |
| `actors/herbalist-N01-W01-96x256.png` | 96×256 RGBA / 31650 | 复用候选 | S3 / `characters/npc-style-study/exports/D26.09B3/exports/herbalist-N01-W01-96x256.png` |
| `actors/innkeeper-N01-W01-96x256.png` | 96×256 RGBA / 32063 | 复用候选 | S2 / `characters/npc-style-study/exports/D26.09B2/innkeeper-N01-W01-96x256.png` |
| `actors/net_mender-N01-W01-96x256.png` | 96×256 RGBA / 27396 | 复用候选 | S2 / `characters/npc-style-study/exports/D26.09B2/net_mender-N01-W01-96x256.png` |
| `actors/shortknife-B01-192x288.png` | 192×288 RGBA / 33251 | 复用候选 | S3 / `monsters/chapter-hired-style-study/exports/D26.09B3/exports/shortknife-B01-192x288.png` |
| `actors/shortknife-N01-W01-96x256.png` | 96×256 RGBA / 30733 | 复用候选 | S3 / `monsters/chapter-hired-style-study/exports/D26.09B3/exports/shortknife-N01-W01-96x256.png` |
| `actors/temporary-roles.png` | 96×2304 P / 57800 | 占位回退 | Git v22 正式占位 |
| `actors/xuyan-N01-W01-96x256.png` | 96×256 RGBA / 32370 | 复用候选 | S3 / `characters/npc-style-study/exports/D26.09B3/exports/xuyan-N01-W01-96x256.png` |
| `effects/skill-effects-192x256.png` | 192×256 RGBA / 77747 | 复用候选 | S3 / `skills/chapter-01-style-study/exports/D26.09B3/exports/skill-effects-192x256.png` |
| `icons/antidote.png` | 128×128 RGBA / 15219 | 复用候选 | S3 / `items/chapter-01-style-study/exports/D26.09B3/exports/antidote.png` |
| `icons/charm.png` | 128×128 RGBA / 18110 | 复用候选 | S08 / `items/chapter-01-style-study/exports/D26.08/charm-I01-128x128.png` |
| `icons/coat.png` | 128×128 RGBA / 22919 | 复用候选 | S08 / `items/chapter-01-style-study/exports/D26.08/coat-I01-128x128.png` |
| `icons/copper_token.png` | 128×128 RGBA / 13681 | 复用候选 | S3 / `items/chapter-01-style-study/exports/D26.09B3/exports/copper_token.png` |
| `icons/herb.png` | 128×128 RGBA / 22473 | 复用候选 | S08 / `items/chapter-01-style-study/exports/D26.08/herb-I01-128x128.png` |
| `icons/letter.png` | 128×128 RGBA / 17856 | 复用候选 | S08 / `items/chapter-01-style-study/exports/D26.08/letter-I01-128x128.png` |
| `icons/medical_compensation.png` | 128×128 RGBA / 15409 | 复用候选 | S3 / `items/chapter-01-style-study/exports/D26.09B3/exports/medical_compensation.png` |
| `icons/medicine_package.png` | 128×128 RGBA / 17365 | 复用候选 | S3 / `items/chapter-01-style-study/exports/D26.09B3/exports/medicine_package.png` |
| `icons/paper_kite.png` | 128×128 RGBA / 16950 | 复用候选 | S3 / `items/chapter-01-style-study/exports/D26.09B3/exports/paper_kite.png` |
| `icons/pill.png` | 128×128 RGBA / 13553 | 复用候选 | S3 / `items/chapter-01-style-study/exports/D26.09B3/exports/pill.png` |
| `icons/q02_herb.png` | 128×128 RGBA / 21112 | 复用候选 | S3 / `items/chapter-01-style-study/exports/D26.09B3/exports/q02_herb.png` |
| `icons/q03_letter.png` | 128×128 RGBA / 18494 | 复用候选 | S3 / `items/chapter-01-style-study/exports/D26.09B3/exports/q03_letter.png` |
| `icons/shoes.png` | 128×128 RGBA / 18912 | 复用候选 | S08 / `items/chapter-01-style-study/exports/D26.08/shoes-I01-128x128.png` |
| `icons/skill-heal.png` | 128×128 RGBA / 22956 | 复用候选 | S3 / `skills/chapter-01-style-study/exports/D26.09B3/exports/heal.png` |
| `icons/skill-slash.png` | 128×128 RGBA / 21509 | 复用候选 | S3 / `skills/chapter-01-style-study/exports/D26.09B3/exports/slash.png` |
| `icons/skill-thrust.png` | 128×128 RGBA / 18613 | 复用候选 | S3 / `skills/chapter-01-style-study/exports/D26.09B3/exports/thrust.png` |
| `icons/skill-wind.png` | 128×128 RGBA / 29609 | 复用候选 | S3 / `skills/chapter-01-style-study/exports/D26.09B3/exports/wind.png` |
| `icons/sword.png` | 128×128 RGBA / 9906 | 复用候选 | S08 / `items/chapter-01-style-study/exports/D26.08/sword-I01-128x128.png` |
| `icons/tonic.png` | 128×128 RGBA / 10563 | 复用候选 | S3 / `items/chapter-01-style-study/exports/D26.09B3/exports/tonic.png` |
| `illustrations/char_a_full.png` | 512×768 RGBA / 259833 | 复用候选 | A1 / `characters/char_a/exports/D26.09B1/char_a-A01-I01-512x768.png` |
| `illustrations/char_b_full.png` | 512×768 RGBA / 274870 | 复用候选 | B04 / `characters/char_b/exports/D26.04/illustrations/char_b-A01-I01-512x768.png` |
| `illustrations/char_d_full.png` | 512×768 RGBA / 315210 | 保留，未登场 | S3 / `characters/char_d/exports/D26.09B3/exports/char_d_full.png` |
| `portraits/char_a_angry.png` | 256×256 RGBA / 102065 | 复用候选 | A07 / `characters/char_a/exports/D26.07/char_a-A01-E01-ANGRY-256x256.png` |
| `portraits/char_a_neutral.png` | 256×256 RGBA / 102126 | 复用候选 | A07 / `characters/char_a/exports/D26.07/char_a-A01-E01-NEUTRAL-256x256.png` |
| `portraits/char_a_worried.png` | 256×256 RGBA / 101621 | 复用候选 | A07 / `characters/char_a/exports/D26.07/char_a-A01-E01-WORRIED-256x256.png` |
| `portraits/char_b_angry.png` | 256×256 RGBA / 100095 | 复用候选 | B04 / `characters/char_b/exports/D26.04/portraits/char_b-A01-E01-ANGRY-256.png` |
| `portraits/char_b_happy.png` | 256×256 RGBA / 99718 | 复用候选 | B04 / `characters/char_b/exports/D26.04/portraits/char_b-A01-E01-HAPPY-256.png` |
| `portraits/char_b_neutral.png` | 256×256 RGBA / 100780 | 复用候选 | B04 / `characters/char_b/exports/D26.04/portraits/char_b-A01-E01-NEUTRAL-256.png` |
| `portraits/char_b_sad.png` | 256×256 RGBA / 99451 | 复用候选 | B04 / `characters/char_b/exports/D26.04/portraits/char_b-A01-E01-SAD-256.png` |
| `portraits/char_b_surprised.png` | 256×256 RGBA / 100747 | 复用候选 | B04 / `characters/char_b/exports/D26.04/portraits/char_b-A01-E01-SURPRISED-256.png` |
| `portraits/char_b_worried.png` | 256×256 RGBA / 98597 | 复用候选 | B04 / `characters/char_b/exports/D26.04/portraits/char_b-A01-E01-WORRIED-256.png` |
| `portraits/char_d_neutral.png` | 256×256 RGBA / 65898 | 保留，未登场 | S3 / `characters/char_d/exports/D26.09B3/exports/char_d_neutral.png` |
| `tilesets/chapter-01-blockout.png` | 256×64 RGBA / 1924 | 占位回退 | Git v22 正式占位 |
| `tilesets/chapter-01-qingxi-b2.png` | 256×64 RGB / 30873 | 复用候选 | S2 / `environments/qingxi-style-study/exports/D26.09B2/chapter-01-qingxi-b2.png` |
| `objects/white-edge.png` | 32×32 RGBA / 2185 | 复用候选 | Git B4 测试夹具 |

三张 Git 来源实际读取并重算： [临时角色图](../../engine-gdx/src/main/resources/actors/temporary-roles.png) blob `bc00a3874cd7490f91494e4d16cff9f310422f8a`；[blockout](../../engine-gdx/src/main/resources/tilesets/chapter-01-blockout.png) blob `33895d21e815faf444b9d3b010e623b5da616218`；[白沿草](../../engine-gdx/src/test/resources/b4/white-edge.png) blob `739cf7e18ff733c7b0418c8532f406973727bb16`。白沿草来源见 [B4](d26-09c3-b4-herb.md)，不以其已存在而否认原母稿需保留。

## 3. 用于 F17.B 的首轮制作任务

按 [第一章人物名册](first-installment-chapter-01-character-registry.md) 和现行内容实际身份，不提前设计未登场梁平/C，不改人物姓名、剧情、规则或世界观。沿用已有候选尺寸。新角色的衣装/色调/年龄视觉范围仅美术建议，未定事实不写入剧情。第一批建议以纸鸢支线为最小真实可玩闭环：不是全章人物批量生成。

| 顺序 | 实际槽位或规则 ID | 已确认剧情/制作目标 | 导出物 |
| --- | --- | --- | --- |
| B1a | kite_child | 爱玩的小孩子，支线入口；和 fever_child 保持可辨识差异，年龄不冻结 | 独立概念源图/四向3帧 atlas |
| B1b | aunt | 梁婶，老妇人，旧纸鸢主人；朴素衣装，避免刻板夸张 | 同上 |
| B1c | zhou | 周师傅，保留既有支线身份与长期伤痛；不要添加未定伤残特征 | 同上 |
| B1d | kite_thug / kite_robber | 现行地图与遭遇的纸鸢男子；先核对正式关联、武器和实行动作，不擅自把其写成短刀/棍棒受雇者 | 概念、四向行走、实际所需战斗帧 |
| B2 | elder、q02_customer/q02_customer_inside、q02_clerk | 老人、同一白沿草顾客两槽、药铺伙计 | 三份身份而非四份；各一份行走候选 |
| B3 | waiter、fever_child、child_family、messenger | 客栈、医治及章末关键角色 | 只补当前角色需要的行走/姿态，不强制独立立绘 |
| B4 | merchant、porter、equipment_vendor | 次要常驻角色 | 先复用既有同职业模板，必要时再制作独立图 |

B1 每个行走图 32×64 单帧、96×256 图集（3列4行），保持已确立脚底锚点/留边/透明约定；战斗单帧 64×96，依实际 clip 使用，不预先增加 CAST、HP/MP 或武器；新高清母稿不覆盖，实际原生输出、来源参考、提示词、导出路径、hash 及派生关系留档。若需修补原双主角动作或形象，另作新候选，不更换 A01 锚点。针对已知镜像服饰和横幅压缩身高问题，首轮尽量使用原生独立帧，实际比例和裁切验收，不改变逻辑大小。与已有主角/NPC 参考并排检查。所有新图先在独立美术工作区保存，隔离接入需要已有内容模板和正常自动化；实际视觉、动画和任务流程只在集中玩家试玩确认。现有原创源包的出处和生成记录按原制作规范保留；未核实的授权不冒充已清权，正式分发前按 [ASSET-LICENSES](../../ASSET-LICENSES.md) 补齐。

## 4. 本轮结束条件

F17.A 已实际锁定并记录 51/51 文件来源；DOCS PR/main 通过后完成本批。F17.B 首先 B1a–d，优先制作可达支线角色而非已齐资源或未登场角色。候选锁定不阻止后续有依据的改进；人工集中试玩暂缓，正式迁移、第二章、RC2、交易/当铺、村西出口、轻功及正式剧情数值仍不在范围。未更改生产代码、测试、正式图片、母稿或反馈 Issue。


## 5. 最新用户决策（2026-12-28）

F17.A 工程归档已通过 PR #285、CI #794、Main #795 DOCS。用户暂停 F17.B 和所有图片相关研发，继续 [F18–F20 通用引擎补缺](f18-f20-engine-capabilities.md)。上文制作任务作为历史计划保留，不启动新资源制作、隔离接入或正式迁移。
