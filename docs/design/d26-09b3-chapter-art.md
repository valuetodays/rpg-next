# D26.09B3 · 第一章余下地图与关键人物、敌方及图标隔离候选

2026-12-26。用户授权继续 B3；B2 完成，当前实际 main `1eefa8ab7b93256c7f087e463e9bdaa969acf0c9`、[PR #207](https://github.com/valuetodays/rpg-next/pull/207)、PR/Main CI #625/#626 DOCS SUCCESS。正式 v22（chapter-01-classified-v22）、工程 FULL #588 实际575/575（265 core、310 gdx）不变。本阶段仅外置候选，不提交美术图片或 ZIP 至游戏 Git，不改引擎/正式内容/CI/Ruleset/Issue；F10.12、第二章、RC2 不启动。遵守 [D26.09 分阶段设计](d26-09-isolated-art-integration.md) §4、[尺寸规范](art-resource-size-v01.md) §7及 [AI制作规范](ai-character-art-production-workflow.md)。

## 1. 原始身份与范围

- char_d 陆衡：growth.json 已有永久成长伙伴、GUARD、破阵枪 thrust；**不是当前正式第一章新入队角色**，不新增地图演员、事件、入队逻辑、装备规则。新增候选 A01 橄榄灰/锈褐普通布衣、束发、短化长枪样板（高清母稿完整长枪），全身512×768、默认头像256×256、W01 32×64×12、B01 64×96×11；原临时角色图保留。
- M02 xuyan 许砚（受托信件相关）和 M03 herbalist（D26.08 NPC中间灰绿布衣）美术绑定现有演员 ID，不绑定独立 messenger 等槽位，不编造剧情。四向行走帧各12；两位主角已完成的 A01 与 B2 NPC 不变。
- M05 shortknife/club 与 `chapter_hired` 遭遇中 `chapter_shortknife`/`chapter_club` 敌人精确绑定 D26.08 E02 参考的两种不同轮廓；角色行走12+12，战斗8+8（IDLE2, ATTACK3, HIT2, DOWN1，MP0，无主动 CAST）。不因名字相似推断 thief1/thief2 为同一身份，其他遭遇保留模板。char_d 战斗 IDLE2、ATTACK3、CAST3、HIT2、DOWN1。
- 规则9物品新增 tonic 回气丹、antidote 解毒散、pill 养元丹；原6图标不改。剧情账本独立命名空间7项新增 copper_token、paper_kite、medicine_package、medical_compensation、q02_herb、q03_letter 六图；story letter 复用现有纸信 item_letter 的外观，不合并规则密信/账本逻辑。CUSTODY 医药补偿仅绘封闭布袋，无金额、无规则改动。
- 四技能 slash 清风剑、wind 流云剑、heal 回春术、thrust 破阵枪 各128×128 PNG，独立四行3帧/64×64 效果同图192×256，drawSize 48×48；skill profile 仍为 LEGACY windup320/travel0/recovery400、LUNGE、DEFAULT，只增加 impactEffect。无战斗机制/数值/音效变更。
- 其余六 TMJ 仅把 blockout.tsj source 指向已有 B2 qingxi-b2.tsj；全部八张保持 32×32、16 GID 语义、Ground/Ground Decoration/Entities/Foreground、碰撞、传送、NPC/触发区、地图坐标、剧情条件原文。旧TSJ/PNG依旧保留。不是重新设计地形或更新自动连接；无独立家具/建筑多格、岸边过渡或更多细节 Tile。
- 未完成的 NPC（merchant、porter、elder、kite_child、aunt、zhou、waiter、messenger、fever_child、child_family、Q02演员、equipment_vendor等）及其他敌方（bandit、pursuer1/2、sentinel、wei、thief1/2、keeper、kite_robber等）保留现有模板，避免批量猜测身份。独立地图剧情道具贴图仍保留旧表现；本轮为库存/账本图标覆盖和关键人物动画样板，不是全部正式美术完成。

## 2. 原生制作、加工与技术验收

13份独立 AI 原生 RGBA master，完整保留原始字节，不将插值称高清；来源 D26.08 NPC三人/E02受雇者/物品样板、D26.09B1 char_a行走、战斗与立绘，陆衡全身原生母稿再作为同身份 walk/battle/portrait 参考。提示约束：原创新武侠、自然旧布/灰棕色、人物同一身份、完整头脚、透明背景、无文字/地面影子；walk 3列4行，battle 3列3或4行末位空，图标3×3及2×2，效果4行3帧逐步扩大与淡出。技术导出 ImageMagick（裁剪按实际 alpha 分布调整框选，不扭曲原始比例），Pillow/NumPy仅验证；图集拼接后逐帧像素一致、每帧内容唯一、RGBA、方向与尺寸/边界验证。所有角色 walk 脚底 exclusive y=63、binary alpha、每角色等比例共同缩放；正背第二迈步镜像第一迈步以保证交替，镜像会反转不对称服饰/挎包/武器，是候选已知限制；侧向保留独立原始帧。60行走帧、27战斗帧、12特效帧，应为20个行走GIF（0,1,0,2，140ms，4×最近邻循环）、13个动作GIF（180ms预览，实际 battleActors 时序独立）；D26.09C复核原ZIP实际19+11（3个DOWN名称碰撞），3缺失预览另行补发，原ZIP/运行帧不变，见 [D26.09C 勘误](d26-09c-art-acceptance.md) §2、8张地图静态预览和对照图。

战斗 64×96 格、36×54 drawSize、18,1 anchor；同角色非倒地帧统一比例，倒地限制在格内。受持枪/挥棍横向轮廓限制，陆衡待机实际60/62px、棍棒62/61px、短刀69/66px，相较双主角约77–78px偏矮；不扩大既有 64×96 画布或更改逻辑绘制尺寸，本轮保留比例差作为后续同尺寸优化项。完整母稿、加工元数据、完整哈希在美术包中。图标规范128×128、透明留边；效果软alpha（最后一帧很淡，非二值）。八幅地图基于实际 TMJ GID、图层和演员静态槽位绘制，非运行时画面；M05 shen 未查到显式 art slot，因此静态预览省略该槽，不改实际演员、脚本或 alias。同屏可能有未替换的占位角色，实际比例、遮挡、步态、镜像、特效对比及所有地图覆盖待真机。

## 3. 外置完整候选与归档

B2 原 ZIP SHA-256 `52e000fa0693e7fcc79cfc88ed02bf12de68a32346ab283b37486e07601495fa`、全部46文件逐项验证；B3 为完整累计包，不是补丁。37/46 B2 文件字节一致、9变更（manifest/story-art/presentation/6 TMJ）、24新 PNG；70内容文件（ZIP73，另 manifest、README、Verify-ArtCandidate.ps1）。原始 v22 20 文件中9原封不动，11变化仅 B0既有5 SAY 表现元数据/manifest/story-art/8图集引用；规则、成长、战斗、剧情逻辑/存档格式保持。候选 manifest 重新构造明确 B2 lineage；无含混继承字段。所有包 CRC、字节、SHA-256、声明/实际文件集合、图片解码/尺寸、引用、GID范围/图层长宽、静态区域、战斗 clip 边界和非空、技能/规则/账本 ID 均核查。八地图 source 逆替换后与 v22 原始字节完全一致；既有 B2 presentation 对象原值全面保留。两个ZIP保存在用户独立文件库，未提交游戏仓库。

- 独立美术素材：`rpg-next-art-D26.09B3-character-enemy-icons.zip`，193文件 / 21323096 bytes，SHA-256 `57428ee6505c6a3dc7631e47848d58c80e8f71f9d34a019ad1244e2a82901189`。
- 独立累积内容候选：`rpg-next-art-D26.09B3-isolated-content.zip`，73文件 / 2866910 bytes，SHA-256 `14b40b126616ddd0697239fff24e34cb80875a160614e4d97326470732e35815`。
- 候选 manifest SHA-256 `cff57cbb44c00073b1f9d194c6054ea12e6ef3566278103efc304ea2ebed78d9`。
- 美术 ZIP 根为 rpg-next-art，分 characters/char_d、characters/npc-style-study、monsters/chapter-hired-style-study、items/chapter-01-style-study、skills/chapter-01-style-study、environments/qingxi-style-study、manifests/D26.09B3；仅 stage-specific 目录。合并解压至独立美术库。候选 root chapter-01-art-d26-09b3 解压至 integration-candidates，不覆盖 B0/B1/B2，不复制至工程正式内容、不修改 active.txt。
- Windows JDK25 + PowerShell7 沿用候选脚本：在工程先执行 `./gradlew :launcher-desktop:installDist`（如未构建），然后 `pwsh -File "解压路径/Verify-ArtCandidate.ps1" -Repo "rpg-next目录" -Visual`，脚本先哈希及 --self-check 外置内容 revision，再用独立临时 user.home 启动。无 -Visual 只自检。当前环境 JDK21、无真实 GPU/Windows，**Java25 loader/self-check/Windows/GPU/玩家 NOT_TESTED**，DOCS CI 不等于工程或画面验收；575/575 是此前已验证基线。

## 4. D26.09C 待集中实机门禁

优先用 B3 验证真实外置内容加载、8地图进出和碰撞/遮挡/传送、新与旧 NPC、主角双人、仓房四分支战斗、规则物品与账本、四技能新图标/特效及既有读档回归（使用独立档）。陆衡取已有独立工程可达场景，不人为修改第一章入队；若第一章无法正常触达，不可触达的路径不能称验收通过。保留历史 B0/B1/B2。C 验收后再按待补资源/比例决定是否同尺寸补充下一轮；正式迁移必须另行授权，保持 v22/575 不变；不关 Issue、不启动第二章、RC2、F10.12。实际角色身份/服饰、行走与战斗循环、动态遮挡和地图细节不能仅凭静态预览宣布通过。

## 5. 候选70内容文件完整清单

| 路径 | 尺寸/帧 | 字节 | SHA-256 |
| --- | --- | ---: | --- |
| `actors/char_a-A01-B02-192x384.png` | 192×384 | 57422 | `c7bd0d7734c882422620f4f9f66a8f806146556160a340c6c0cb4dc1469da2a3` |
| `actors/char_a-A01-W02-96x256.png` | 96×256 | 32858 | `37cb3df472202e746ba8018326566691cd6f10bb9a6fcc8cb1d3134df8263f0c` |
| `actors/char_b-A01-B01-192x384.png` | 192×384 | 56031 | `8eebbcfd341cf3d30afb9bbb0e4940cfd183f9001c84529391b460e84009e878` |
| `actors/char_b-A01-W02-96x256.png` | 96×256 | 32749 | `6643b38dab6e5b7b60986d984a485d67d7cf4f743f83d78f11844a4107ff1738` |
| `actors/char_d-A01-W01-96x256.png` | 96×256 | 34947 | `8ab83878b58a762c934571aa634d63e145a5b683ae35ba59ac809068c2b26638` |
| `actors/char_d-B01-192x384.png` | 192×384 | 39209 | `abad3365186fb07340a9dc1f76d79957e26dfbb933c1bfd4c025a6b67f1bbd4a` |
| `actors/club-B01-192x288.png` | 192×288 | 36327 | `4b37a2441ed346ae5d3e42a30f5624b74a4576964c9f13269bd39a77fb55e7ea` |
| `actors/club-N01-W01-96x256.png` | 96×256 | 25938 | `7b754132074fde5b1ede8f18de61c624faed39083c541b72e5957b9caca84efd` |
| `actors/herbalist-N01-W01-96x256.png` | 96×256 | 31650 | `7c6fcb5cbbc43a7e7301eb5da702127fd257f3e9122aa3f2a5118dcad5756b1f` |
| `actors/innkeeper-N01-W01-96x256.png` | 96×256 | 32063 | `c103ccef791c619d26a3993fc45eed99b219a456b87963a5befe16cdb42590f1` |
| `actors/net_mender-N01-W01-96x256.png` | 96×256 | 27396 | `077ca1468559ff1265bccef2ff1252add1d66a30fa36619c60063c78204d6354` |
| `actors/shortknife-B01-192x288.png` | 192×288 | 33251 | `8256affe735fa52adfe713f7caab7a634536f1ac4f73a48aab4b4216ef076437` |
| `actors/shortknife-N01-W01-96x256.png` | 96×256 | 30733 | `6b41545fd3b23a8a6283fd6464062d4cb18a8d16acf6933e1277c3a4e7e26a59` |
| `actors/temporary-roles.png` | 96×2304 | 57800 | `7054879b6b29f3c990498aeace208b84374c385b8fcf471108e013bd54f6d258` |
| `actors/xuyan-N01-W01-96x256.png` | 96×256 | 32370 | `733cb609e451791076503b4c1b6aec3eface1c7b90f8e8206b6d180fa2837b9b` |
| `content-pack.properties` | — | 2276 | `0bf53b594939e403c43b6ae882d363908f76c61871434b6bf5449444c9278851` |
| `content/chapter-01-base.properties` | — | 25850 | `c0bce6fa6892a3d74e0eb7b017490a6f1f985535f7fb6e5f6ae3389510ed9963` |
| `content/chapter-01-map-content.properties` | — | 269419 | `e874d9d76fcdbebdaf730263e60d8dcaf044ecd9f4a0be3956212047f48952e9` |
| `content/chapter-01-story-art.properties` | — | 5016 | `4624ca6aaf1c87bec56124d173bf256cd7f8ef276ba6c65984dd27c444b8b5ac` |
| `content/encounters.json` | — | 3563 | `139b4b422b662c2f523ac9fa950df207c07a5125064c51470161412420f26d30` |
| `content/growth.json` | — | 1872 | `1c5974ed07f88b9f4858c8237f9ac6184e229e129b550eedc76fdd8e90fb5e80` |
| `content/items.json` | — | 3013 | `2d395cbcf160a115d638db661dfc50decb150901f312826004e57bf68e3c59ab` |
| `content/opening.properties` | — | 1688 | `ed16030540ed70238355bb5a160af12a1be32bd45da40434f811e4e4ff7b5ce2` |
| `content/presentation.json` | — | 25881 | `4c026a89677cc3e1e868aa5c4da31ce44b340e0e294ee6a91e67531db34f4f42` |
| `content/skills.json` | — | 511 | `431487eeda89042510fa5df0620c0bdae43559cc63a2bfd793906fb0451c21ca` |
| `effects/skill-effects-192x256.png` | 192×256 | 77747 | `13d55777b8bf36421ae1e035bb5a9ffa946b95d0844436f5a1a368d7c697aed7` |
| `icons/antidote.png` | 128×128 | 15219 | `78cec080f4d263a9c024452b6feeef7498fe0fa54b4c5af112ea4fac8d84d68c` |
| `icons/charm.png` | 128×128 | 18110 | `8151e6770c8b9bc8fcd7bbd801d865deb53c9ee6b8cdb7927346224844197e6f` |
| `icons/coat.png` | 128×128 | 22919 | `87f1e9f02bcb7f971fffc23391f60b38582c8c0bcebffdcc055689f85f3c0cad` |
| `icons/copper_token.png` | 128×128 | 13681 | `64270d64c5ef9bb120d62989e03cc2906edcea2728a392875453a8c2e5f4ab8f` |
| `icons/herb.png` | 128×128 | 22473 | `5d6233f1c0cf93c1d86c29715ad2669588c6421144f166b94068f6a2a20896d3` |
| `icons/letter.png` | 128×128 | 17856 | `a9751526c2febf527b0e4cc6143dae68bca820411b58c29b86afee7a5bb00426` |
| `icons/medical_compensation.png` | 128×128 | 15409 | `611fa0f0c93da382281033e7ff7e30ef8827dec986dea1f8708f78716904bb4d` |
| `icons/medicine_package.png` | 128×128 | 17365 | `5a3bb7b69342fb3b73099d933a9bfd77556c76746f6ea66460d35cb39b52ddb1` |
| `icons/paper_kite.png` | 128×128 | 16950 | `8e9ae0a87852caec8e9826f850ac8f6739e7e124c97523b62689572d86ce1ffa` |
| `icons/pill.png` | 128×128 | 13553 | `f33745575dda24fdc5524e7742f89845801eeb84b0b6d33b24f568ba5f7772bf` |
| `icons/q02_herb.png` | 128×128 | 21112 | `722a1b6c2ee85b065e9077e3bb360d36610ebb77e6395a135d02f35e5c192aa3` |
| `icons/q03_letter.png` | 128×128 | 18494 | `22758ab9928fd91c44cc34d4bb941b8d247fcbb3fdd12538be9151776efe0d3a` |
| `icons/shoes.png` | 128×128 | 18912 | `9bb78904c4da5b903dd5b8769b0502a8036be0f29a67f09753f80543223b3884` |
| `icons/skill-heal.png` | 128×128 | 22956 | `6503a66a36dee00bcd839e889e412923f10db29130ad1168ee6e9d85558165f1` |
| `icons/skill-slash.png` | 128×128 | 21509 | `41a399d6427e10f384435b563211111d395a1829ad3b94ccbe666b5df8db965d` |
| `icons/skill-thrust.png` | 128×128 | 18613 | `c9f7a1bc9182631ab75857d692c0a95696318ec63b86bd658d846da799388381` |
| `icons/skill-wind.png` | 128×128 | 29609 | `46d9db222e17236d41878884711be03c3bf5868ecaab7f147ba3b01217f77382` |
| `icons/sword.png` | 128×128 | 9906 | `c1c69c568485654509179531b2a979e714c0fe165bfe21025a27057ed71ec9d1` |
| `icons/tonic.png` | 128×128 | 10563 | `ee90fce6f2d096ee4f31e1b3ab99c3de0e2ae3b344f825a6f816515fe43ec337` |
| `illustrations/char_a_full.png` | 512×768 | 259833 | `c93bc7fb2c86bd7db04edb6eafcb65946f41005007cd4008eae001daecc269e7` |
| `illustrations/char_b_full.png` | 512×768 | 274870 | `4d1dec3edd629f54bbabe12d1e662c6a979fdb22daa31307336f24ba811e8840` |
| `illustrations/char_d_full.png` | 512×768 | 315210 | `ba1f058798c7824cf2c3c1f2308b29fe10fe30c6bde9251846d9a31810828f17` |
| `maps/chapter-01/m01-qingxi-village.tmj` | — | 40450 | `8d48fe0b242fbe947c01ac79f3f4c369c858f03e5300bfd127981a819632108a` |
| `maps/chapter-01/m02-linxi-inn.tmj` | — | 28512 | `cafd19fc6d982229db442be6b8586fb46eca3f0a65722b2d40554d54881cde7a` |
| `maps/chapter-01/m03-pharmacy.tmj` | — | 24593 | `2691dbab1b14e0cfc0405138ff0ceffa317cce9f2c99ffcddb73a4aae0a8e659` |
| `maps/chapter-01/m04-east-bank.tmj` | — | 26241 | `d5903faccd07469bea69994570d1901f74047890d44b04b9f7a8cf1e2f84a898` |
| `maps/chapter-01/m05-old-warehouse.tmj` | — | 27072 | `25d72504dc5deb800fac363a97a97ec2c46336542cb7cb60b9f8f862919b0311` |
| `maps/chapter-01/m07-inn-kitchen.tmj` | — | 12996 | `67d46521f166a2e431580cc365d6815d050826858cefa5f6755333ff434e2378` |
| `maps/chapter-01/m08-elder-home.tmj` | — | 9385 | `d9bd3b5d179f068174186caee6ed5a4a89812cf9de71fe98cbb5705098f2e23b` |
| `maps/chapter-01/m09-equipment-shop.tmj` | — | 8769 | `df6097475335c8021f9aa1032eefd311189adc3d7b27e437e0c10e7e47fcea46` |
| `portraits/char_a_angry.png` | 256×256 | 102065 | `6c883cfe406079b9418121b57289fc01cddbf178d88e1f58effadc79844a6b95` |
| `portraits/char_a_neutral.png` | 256×256 | 102126 | `3eeda7eee516ee7fad7da33e92246fa51bc18b256eab9821beffdec5a2e94dce` |
| `portraits/char_a_worried.png` | 256×256 | 101621 | `583884913a8691ba309d91261fabb843719d6d8287457beb07a34941b9083f0a` |
| `portraits/char_b_angry.png` | 256×256 | 100095 | `b14a5a94be1de2612cf8aff20f63cdb97af8ab3fb0264570f0d51d5d3527e89d` |
| `portraits/char_b_happy.png` | 256×256 | 99718 | `1acb644057ffa1eddeb28598f247f084e3cb6eb9ae10778a308afdb5bb53765b` |
| `portraits/char_b_neutral.png` | 256×256 | 100780 | `725e61a86a0c09a1f375adf583c91ee0bf7f44080839a36e3816d5bad597e2e1` |
| `portraits/char_b_sad.png` | 256×256 | 99451 | `8c9fe9d4cf823199b0f6181dce99054a99668b1f86792ebc9dcd378fbc14c018` |
| `portraits/char_b_surprised.png` | 256×256 | 100747 | `da3957498d21ffa88d7f5184f173b52fb9f6619a20db992672464f025325e92a` |
| `portraits/char_b_worried.png` | 256×256 | 98597 | `30ce62a9e4378160ba6813c18242f5330ac512202a7b19c9d372b47f26805cca` |
| `portraits/char_d_neutral.png` | 256×256 | 65898 | `dc02d73e5e13c7cd4fe7b5fe190c286ba730dfb88e864b8e2c5eeedcb8d08841` |
| `tilesets/chapter-01-blockout.png` | 256×64 | 1924 | `e846cca6531557e4793dc24ea0374621766e55c41e3f9eab65c8c591cdead0c1` |
| `tilesets/chapter-01-blockout.tsj` | — | 290 | `a156d52eb90da1f5bfec084be9b73f18d17de773cad8a5c5952bf5d6974fe64c` |
| `tilesets/chapter-01-qingxi-b2.png` | 256×64 | 30873 | `a2556a7b5b40373726865c8b172b5a038cdd04c606279319170423a0db558775` |
| `tilesets/chapter-01-qingxi-b2.tsj` | — | 293 | `5d818f64df6eccef9f0c31a0e9293ee01d417b6acc53f6c215e452e0e5a266d5` |

## 6. 独立193美术文件完整清单

| 路径 | 尺寸/帧 | 字节 | SHA-256 |
| --- | --- | ---: | --- |
| `characters/char_d/exports/D26.09B3/exports/char_d-A01-W01-96x256.png` | 96×256 | 34947 | `8ab83878b58a762c934571aa634d63e145a5b683ae35ba59ac809068c2b26638` |
| `characters/char_d/exports/D26.09B3/exports/char_d-B01-192x384.png` | 192×384 | 39209 | `abad3365186fb07340a9dc1f76d79957e26dfbb933c1bfd4c025a6b67f1bbd4a` |
| `characters/char_d/exports/D26.09B3/exports/char_d_full.png` | 512×768 | 315210 | `ba1f058798c7824cf2c3c1f2308b29fe10fe30c6bde9251846d9a31810828f17` |
| `characters/char_d/exports/D26.09B3/exports/char_d_neutral.png` | 256×256 | 65898 | `dc02d73e5e13c7cd4fe7b5fe190c286ba730dfb88e864b8e2c5eeedcb8d08841` |
| `characters/char_d/exports/D26.09B3/frames/char_d-A01-W01-DOWN-0.png` | 32×64 | 3374 | `785181792e3b66076976aaeb83af6b92984860189bff5656d0e35cc4a436abfc` |
| `characters/char_d/exports/D26.09B3/frames/char_d-A01-W01-DOWN-1.png` | 32×64 | 3330 | `6b13927067e62fbd88b67f0bef55661e4e096bfe8c77204f5a3d2cf8e36def2e` |
| `characters/char_d/exports/D26.09B3/frames/char_d-A01-W01-DOWN-2.png` | 32×64 | 3302 | `3207a0f86b569a1850d9038566ea591c88804baaa30a98ff4820e8c6a3720144` |
| `characters/char_d/exports/D26.09B3/frames/char_d-A01-W01-LEFT-0.png` | 32×64 | 2923 | `5eb57d7f2706417dbb964e2be9ecf4a25cd028ae5b33d5b089b106f59fb3432f` |
| `characters/char_d/exports/D26.09B3/frames/char_d-A01-W01-LEFT-1.png` | 32×64 | 3518 | `1d874cbda224fc27e79b0b5b1b2a2eff2f6663dbb11b7e154374b275a5f1f22e` |
| `characters/char_d/exports/D26.09B3/frames/char_d-A01-W01-LEFT-2.png` | 32×64 | 3454 | `704357ea81710f4d751194a1401a6a992000c456633b4409c369374879157f81` |
| `characters/char_d/exports/D26.09B3/frames/char_d-A01-W01-RIGHT-0.png` | 32×64 | 2909 | `848e59e5229fc70cd8da42057fe6234099fa5af02537ef2e0280806b4ff6f4f4` |
| `characters/char_d/exports/D26.09B3/frames/char_d-A01-W01-RIGHT-1.png` | 32×64 | 3503 | `657c571cba34fb3a147252bc71ec39e051e466882609f8582ed09dffe04d2c24` |
| `characters/char_d/exports/D26.09B3/frames/char_d-A01-W01-RIGHT-2.png` | 32×64 | 3424 | `2dbfaedc3e2814e50fc076a546db69000a730fa62da73eaae7ed3b0e42858f78` |
| `characters/char_d/exports/D26.09B3/frames/char_d-A01-W01-UP-0.png` | 32×64 | 3410 | `55dd0136d78a284299cd4669e371d75aef9f3a61493e53f57b7c8c7747d35933` |
| `characters/char_d/exports/D26.09B3/frames/char_d-A01-W01-UP-1.png` | 32×64 | 3237 | `fedf52a184910f44ad64acdae756b1690672686844450a11d7da3800f516e1af` |
| `characters/char_d/exports/D26.09B3/frames/char_d-A01-W01-UP-2.png` | 32×64 | 3231 | `ebe581b617173d881a03775099fe7d6c33a60613bfa5ddd9a64221bfbb344a2d` |
| `characters/char_d/exports/D26.09B3/frames/char_d-B01-00.png` | 64×96 | 4007 | `cb591c2cb88ed04c3f108d93c552782e8c608eb44f601431aa38ee57792963e9` |
| `characters/char_d/exports/D26.09B3/frames/char_d-B01-01.png` | 64×96 | 3946 | `bb4013530e64855af6223094a1ef979eef7c03bed1e620c0af477746774cf365` |
| `characters/char_d/exports/D26.09B3/frames/char_d-B01-02.png` | 64×96 | 4382 | `6a72c4b8e44a47cac50c4e2d13f2be32f8008f747a726692ff3b0a9f953c9566` |
| `characters/char_d/exports/D26.09B3/frames/char_d-B01-03.png` | 64×96 | 4021 | `2f780d7c4954ccb5c13f40358c9c15a550901d840467754d39a9d447750c844f` |
| `characters/char_d/exports/D26.09B3/frames/char_d-B01-04.png` | 64×96 | 4197 | `0d78bac661e73ed878f06332517a589aded9bdfef7745dd36fa91c2a1a4d130f` |
| `characters/char_d/exports/D26.09B3/frames/char_d-B01-05.png` | 64×96 | 3870 | `3a597ad2521bb63a560d7e6bf8e50ac39fbbd00428670a0cfd472ed42ca605dd` |
| `characters/char_d/exports/D26.09B3/frames/char_d-B01-06.png` | 64×96 | 4050 | `3fb20e5e2de474f4a1804ec3489cdf77db4661b397db025aef0b39af50e95d11` |
| `characters/char_d/exports/D26.09B3/frames/char_d-B01-07.png` | 64×96 | 4049 | `4674adb7683a17f2e4d31d0cae6653936fbdfafc1c3fb89338cdb11766587be2` |
| `characters/char_d/exports/D26.09B3/frames/char_d-B01-08.png` | 64×96 | 4310 | `d54747ae75148b1406ac8ebc57b95de3dc435be333e7e6d91e1ebf1b8c6f6ac8` |
| `characters/char_d/exports/D26.09B3/frames/char_d-B01-09.png` | 64×96 | 3797 | `c245ae28be6623591aec4d6c399052eb8c4ad7f2332794865cc72c9110415fba` |
| `characters/char_d/exports/D26.09B3/frames/char_d-B01-10.png` | 64×96 | 2469 | `72512e3d53220c74400bbd6dac5132b72929f1e004d74e567ce1802e0accbffa` |
| `characters/char_d/exports/D26.09B3/masters/char_d-battle-master.png` | 1086×1448 | 1213489 | `7a2f32137cee6e62aceb93d79a532171a835d72137a0afc3c1ca5dd5d3e318ce` |
| `characters/char_d/exports/D26.09B3/masters/char_d-full-master.png` | 1024×1536 | 1776705 | `1d3c3838e0fa521daa93c31e0009ed33a43d2b6e9074b9ca0a40b875cb4a56eb` |
| `characters/char_d/exports/D26.09B3/masters/char_d-portrait-master.png` | 1024×1536 | 2471014 | `3a9bb43d2779f6e3d25a8d0a0e1be539bd84f3fe99e7e4cc8a6939fecf8d9fab` |
| `characters/char_d/exports/D26.09B3/masters/char_d-walk-master.png` | 1086×1448 | 942566 | `e79714212941299d172ce2335c95163b9de2014ac49a2417a2af004cd8f3aca7` |
| `characters/char_d/exports/D26.09B3/previews/char_d-ATTACK.gif` | 256×384 / 5帧 | 46450 | `30861e4015f679cf00307d3fa79fd09c8081f9306f7f9c3fb4d8e36d67ded383` |
| `characters/char_d/exports/D26.09B3/previews/char_d-CAST.gif` | 256×384 / 5帧 | 45315 | `f52b1a7f8de5b9d8c792cc563a7c58d33392bcd6b626206333b897e9906c7575` |
| `characters/char_d/exports/D26.09B3/previews/char_d-DOWN.gif` | 256×384 / 2帧 | 15336 | `53f4e76a849ef2a44c65ce2081a7c4b9782376b493833c27aff4f70d7b8b7e4b` |
| `characters/char_d/exports/D26.09B3/previews/char_d-HIT.gif` | 256×384 / 3帧 | 27923 | `c7ed281bacad76d73c36c22f42073d7bc1a8bc8e0faf7f9ffbcef6e77b201763` |
| `characters/char_d/exports/D26.09B3/previews/char_d-IDLE.gif` | 256×384 / 2帧 | 18791 | `0fa58316ee3294a6f8238cceb1be48dc5c5a9a80947d544f05e1d0d4192137a9` |
| `characters/char_d/exports/D26.09B3/previews/char_d-LEFT.gif` | 128×256 / 4帧 | 28860 | `9871034aa8fd3329ed77a4ddda31a18f4dcab41088a97aa9ea8d8b697aff1e5d` |
| `characters/char_d/exports/D26.09B3/previews/char_d-RIGHT.gif` | 128×256 / 4帧 | 28299 | `b6c70551cce74fb9d2af10823dc1ac3f2b31034004b8e90d1cf84e5a0bd1174a` |
| `characters/char_d/exports/D26.09B3/previews/char_d-UP.gif` | 128×256 / 4帧 | 30502 | `4069c289691929d7c876dc431e1fe351b87214beed85b1707a25b3ab19a949bb` |
| `characters/char_d/exports/D26.09B3/previews/char_d-and-battle-cast-2x.png` | 1920×768 | 273863 | `70f9d89a115da4dfeb4beed7d26bdc44004bc9c39586ffffb67a3b3bcc1aabf9` |
| `characters/char_d/exports/D26.09B3/previews/char_d-and-map-cast-walk-2x.png` | 1344×512 | 255780 | `4795068259d0052be8c27b912970931040ed67330ba211a98fe3db9b72542744` |
| `characters/char_d/exports/D26.09B3/previews/char_d-battle-3x.png` | 576×1152 | 54985 | `85ca9b04fcb738ac38f11fc80057d437c8c29a380c0da6be54b7155325241562` |
| `characters/char_d/exports/D26.09B3/previews/char_d-walk-4x.png` | 384×1024 | 49981 | `bbb7728b3d079d91abdfd610304a80cef62a226c1e6492eeb0146d9b896a6aae` |
| `characters/npc-style-study/exports/D26.09B3/exports/herbalist-N01-W01-96x256.png` | 96×256 | 31650 | `7c6fcb5cbbc43a7e7301eb5da702127fd257f3e9122aa3f2a5118dcad5756b1f` |
| `characters/npc-style-study/exports/D26.09B3/exports/xuyan-N01-W01-96x256.png` | 96×256 | 32370 | `733cb609e451791076503b4c1b6aec3eface1c7b90f8e8206b6d180fa2837b9b` |
| `characters/npc-style-study/exports/D26.09B3/frames/herbalist-N01-W01-DOWN-0.png` | 32×64 | 3133 | `15802c17797c5842019f23c9fe29934314aa83d37f2dd70231392aaa0b9e8ec8` |
| `characters/npc-style-study/exports/D26.09B3/frames/herbalist-N01-W01-DOWN-1.png` | 32×64 | 3176 | `e27792fb31a43679630c63547cfdea40468e4b44d44298aad16e434fdeeb0f36` |
| `characters/npc-style-study/exports/D26.09B3/frames/herbalist-N01-W01-DOWN-2.png` | 32×64 | 3165 | `df75cf26716e4adf10074b182d08e79f9c4b1078568807782ece77ba13f8a36d` |
| `characters/npc-style-study/exports/D26.09B3/frames/herbalist-N01-W01-LEFT-0.png` | 32×64 | 2558 | `5824f3f1a2dbed0152eb381e619a4ecce0986f1e014719ffbcdb45a5d26928d0` |
| `characters/npc-style-study/exports/D26.09B3/frames/herbalist-N01-W01-LEFT-1.png` | 32×64 | 3225 | `fe150a62662c0797c4ed5b299594eb394c4e61f28b7d82f104c0fe6140431a3a` |
| `characters/npc-style-study/exports/D26.09B3/frames/herbalist-N01-W01-LEFT-2.png` | 32×64 | 3101 | `6c55da6b2473a748b32a4226a98b4ec5d15c8c734dc8bfd10a7c044ab2b95173` |
| `characters/npc-style-study/exports/D26.09B3/frames/herbalist-N01-W01-RIGHT-0.png` | 32×64 | 2553 | `fd9d156d51214d8dff79f5e67e910801e8f27574a72034848f1bd8fafe9b11a0` |
| `characters/npc-style-study/exports/D26.09B3/frames/herbalist-N01-W01-RIGHT-1.png` | 32×64 | 3162 | `584d19597b38b3cc1fe6bc2fd625b9428188ac2f20b7a8047573c9a89503c36c` |
| `characters/npc-style-study/exports/D26.09B3/frames/herbalist-N01-W01-RIGHT-2.png` | 32×64 | 3174 | `e9234ddb12888128725ac0ab3a2d5fb1e7dcb2efa1171b2bea7a7ea8504c5be2` |
| `characters/npc-style-study/exports/D26.09B3/frames/herbalist-N01-W01-UP-0.png` | 32×64 | 2992 | `0abd548cbc3f1e21ca28d7c27352cd0de5ef093d6b33fb5bd0a5a6fa103642ba` |
| `characters/npc-style-study/exports/D26.09B3/frames/herbalist-N01-W01-UP-1.png` | 32×64 | 3141 | `f22b452a873317db95f68a7b67c3a35acd8cce7175ce9df955ce1201fa916797` |
| `characters/npc-style-study/exports/D26.09B3/frames/herbalist-N01-W01-UP-2.png` | 32×64 | 3143 | `43a449a423263eafeb27a118bf418452ebac7678ca1ef28bbd26c104f15a29e3` |
| `characters/npc-style-study/exports/D26.09B3/frames/xuyan-N01-W01-DOWN-0.png` | 32×64 | 3099 | `0c380329773dc3c1bc7413711645a8bdb7aa02d51bca5e844b090519c5349906` |
| `characters/npc-style-study/exports/D26.09B3/frames/xuyan-N01-W01-DOWN-1.png` | 32×64 | 3113 | `a52a09112035e718e25c397c23fafd69d576e2f101309af91e7435debc81ef2b` |
| `characters/npc-style-study/exports/D26.09B3/frames/xuyan-N01-W01-DOWN-2.png` | 32×64 | 3141 | `ad1b0cd1dca3587f8920bd9db793333827de24cb96b3ec44378dc1c9afec24a1` |
| `characters/npc-style-study/exports/D26.09B3/frames/xuyan-N01-W01-LEFT-0.png` | 32×64 | 2484 | `64e9505e13996054a0b9f872060ab2db0ae0f44ac93f042780e925141442f798` |
| `characters/npc-style-study/exports/D26.09B3/frames/xuyan-N01-W01-LEFT-1.png` | 32×64 | 3313 | `fb3bcbddc65c4d76738283dd8c00d60f73f54f2c243f720a90bc0b2b60fd683f` |
| `characters/npc-style-study/exports/D26.09B3/frames/xuyan-N01-W01-LEFT-2.png` | 32×64 | 3262 | `dfe57860bc1c0c8a9b48da8bff7a231d3c3f38e04ba802c255312ffe16935c92` |
| `characters/npc-style-study/exports/D26.09B3/frames/xuyan-N01-W01-RIGHT-0.png` | 32×64 | 2552 | `7b6450b319a34fb8480288d3ae55c3b23ef1fcb85bd0b1f94b07f881f44bde4e` |
| `characters/npc-style-study/exports/D26.09B3/frames/xuyan-N01-W01-RIGHT-1.png` | 32×64 | 3367 | `6ede1e04f98874cc13ab07c339f5842fdf77f36c33327200a91845cab9cc857b` |
| `characters/npc-style-study/exports/D26.09B3/frames/xuyan-N01-W01-RIGHT-2.png` | 32×64 | 3316 | `f0bf365fb44f4b8f405903b5c3cfd60095dfc447fe58c50fc86cf7032a98eb80` |
| `characters/npc-style-study/exports/D26.09B3/frames/xuyan-N01-W01-UP-0.png` | 32×64 | 3063 | `e2f5d0d22cfd141e41e5e41bb65d7460794c4e49d6bf06b0279c522c6a930f7a` |
| `characters/npc-style-study/exports/D26.09B3/frames/xuyan-N01-W01-UP-1.png` | 32×64 | 3218 | `703ea0350bf8c0331c3e138196d2facf943f7319986c861bba6fedfcf44a21c8` |
| `characters/npc-style-study/exports/D26.09B3/frames/xuyan-N01-W01-UP-2.png` | 32×64 | 3217 | `5da4dd8ab878525768165b5ad3c196ce3c0d2faab64376f9b2ac71473758c336` |
| `characters/npc-style-study/exports/D26.09B3/masters/herbalist-walk-master.png` | 1086×1448 | 979803 | `b4e549e622d8cc20f7f1e54ef8651eb35b248e259135f207e79cd8311b0ad7bd` |
| `characters/npc-style-study/exports/D26.09B3/masters/xuyan-walk-master.png` | 1086×1448 | 1015472 | `8b4e674ee0d67044f53b8f93f894488b1de5ee1bc3628fe6eae7381c2a6085c6` |
| `characters/npc-style-study/exports/D26.09B3/previews/herbalist-DOWN.gif` | 128×256 / 4帧 | 28086 | `ce9c405519222e1f6316c6ae1acd609ef36ebbde041833b273090fd886bce970` |
| `characters/npc-style-study/exports/D26.09B3/previews/herbalist-LEFT.gif` | 128×256 / 4帧 | 24461 | `83d8d574bd48c0a8bb37795e01d0545e372fabc4724b187ba7ee174f46c2698c` |
| `characters/npc-style-study/exports/D26.09B3/previews/herbalist-RIGHT.gif` | 128×256 / 4帧 | 24509 | `c297f7add85636f425d2a85dbec51e89ecfe71f1afbdc6577f1dd882c0e178ab` |
| `characters/npc-style-study/exports/D26.09B3/previews/herbalist-UP.gif` | 128×256 / 4帧 | 27762 | `6200b58080d386778408af9b0b6a9dda82a094550e6dac25f5a3a5b2ceb23233` |
| `characters/npc-style-study/exports/D26.09B3/previews/herbalist-walk-4x.png` | 384×1024 | 45572 | `aaf856b647f22500ff93fc2818acc4e43ac223a8e782fa727c09c9b8ea2867bf` |
| `characters/npc-style-study/exports/D26.09B3/previews/xuyan-DOWN.gif` | 128×256 / 4帧 | 26736 | `1624711ef3ac16b1b1eac0fdd6a0fa72c3d426d2bd8e2d024b763427a1d5254e` |
| `characters/npc-style-study/exports/D26.09B3/previews/xuyan-LEFT.gif` | 128×256 / 4帧 | 24037 | `aabafaf6a2113ca74272e34b23bb691074e3dafce4264bcb8d9dacbeb1e9d065` |
| `characters/npc-style-study/exports/D26.09B3/previews/xuyan-RIGHT.gif` | 128×256 / 4帧 | 24545 | `be626be630d74037aacc826eca37ae6fc35442be8dd022a66cdc1c223de49b85` |
| `characters/npc-style-study/exports/D26.09B3/previews/xuyan-UP.gif` | 128×256 / 4帧 | 27377 | `4b3ff594544d406aef58d1cc8fdf99dee7566268a91a856d1d1474100a26c655` |
| `characters/npc-style-study/exports/D26.09B3/previews/xuyan-walk-4x.png` | 384×1024 | 46225 | `8085c2daa1b2ff22ef4636eb3c78a52c690934b4cfc4089d18a3abea16cf2010` |
| `environments/qingxi-style-study/exports/D26.09B3/previews/M01-static-1536x1152.png` | 1536×1152 | 368567 | `1ad1f47bc891dea44c5856cdeba3fdf68db29003b5b007f4e79bafb152581bae` |
| `environments/qingxi-style-study/exports/D26.09B3/previews/M02-static-704x512.png` | 704×512 | 105020 | `6de3aec74c4bb9370a62fb3688f486620d8b5541b322912e7f4f86dccf153bb6` |
| `environments/qingxi-style-study/exports/D26.09B3/previews/M03-static-576x448.png` | 576×448 | 96996 | `f50d98c65a5629f2d57d1c1700a11b5fe9fcdb40750bef417c2c5205dd583ef9` |
| `environments/qingxi-style-study/exports/D26.09B3/previews/M04-static-1408x896.png` | 1408×896 | 202566 | `3300ef3b291d2c58a82fdb09ec7ef36d97bf0c13291a8044734267811d1c49a3` |
| `environments/qingxi-style-study/exports/D26.09B3/previews/M05-static-704x512.png` | 704×512 | 113589 | `bf7b25c730b80f36beaa82543a73412ffd4c0c8243badfc5a3db0a09f3ea8668` |
| `environments/qingxi-style-study/exports/D26.09B3/previews/M07-static-384x320.png` | 384×320 | 56256 | `7592f438681d6b1bfa12196ec34490ffb07361594abdbc2ebda69938acb366f3` |
| `environments/qingxi-style-study/exports/D26.09B3/previews/M08-static-256x224.png` | 256×224 | 23093 | `a15b34add3063d737b2b62271e139178920bc63020ed4b89a1edb0d24c4469d2` |
| `environments/qingxi-style-study/exports/D26.09B3/previews/M09-static-320x256.png` | 320×256 | 23052 | `cd25f20e72ddc4decdd2e638e734761e8aa224aa11066f4d3778c17d92c36b85` |
| `items/chapter-01-style-study/exports/D26.09B3/exports/antidote.png` | 128×128 | 15219 | `78cec080f4d263a9c024452b6feeef7498fe0fa54b4c5af112ea4fac8d84d68c` |
| `items/chapter-01-style-study/exports/D26.09B3/exports/copper_token.png` | 128×128 | 13681 | `64270d64c5ef9bb120d62989e03cc2906edcea2728a392875453a8c2e5f4ab8f` |
| `items/chapter-01-style-study/exports/D26.09B3/exports/medical_compensation.png` | 128×128 | 15409 | `611fa0f0c93da382281033e7ff7e30ef8827dec986dea1f8708f78716904bb4d` |
| `items/chapter-01-style-study/exports/D26.09B3/exports/medicine_package.png` | 128×128 | 17365 | `5a3bb7b69342fb3b73099d933a9bfd77556c76746f6ea66460d35cb39b52ddb1` |
| `items/chapter-01-style-study/exports/D26.09B3/exports/paper_kite.png` | 128×128 | 16950 | `8e9ae0a87852caec8e9826f850ac8f6739e7e124c97523b62689572d86ce1ffa` |
| `items/chapter-01-style-study/exports/D26.09B3/exports/pill.png` | 128×128 | 13553 | `f33745575dda24fdc5524e7742f89845801eeb84b0b6d33b24f568ba5f7772bf` |
| `items/chapter-01-style-study/exports/D26.09B3/exports/q02_herb.png` | 128×128 | 21112 | `722a1b6c2ee85b065e9077e3bb360d36610ebb77e6395a135d02f35e5c192aa3` |
| `items/chapter-01-style-study/exports/D26.09B3/exports/q03_letter.png` | 128×128 | 18494 | `22758ab9928fd91c44cc34d4bb941b8d247fcbb3fdd12538be9151776efe0d3a` |
| `items/chapter-01-style-study/exports/D26.09B3/exports/tonic.png` | 128×128 | 10563 | `ee90fce6f2d096ee4f31e1b3ab99c3de0e2ae3b344f825a6f816515fe43ec337` |
| `items/chapter-01-style-study/exports/D26.09B3/masters/items-master.png` | 1536×1024 | 2201244 | `82420b8127514fc8217ba9ed20ec001eb786e674dc1a835c8f48c18abfcb9523` |
| `items/chapter-01-style-study/exports/D26.09B3/previews/item-skill-icons.png` | 552×552 | 186450 | `9016f6e7a534d80b8c392fe86730b1b7ea2060403ed7503ca90a9c41dd464808` |
| `manifests/D26.09B3/README.txt` | — | 270 | `9a604c64ad03af8a609fb388257cc4beafd72496ebdaedb9184035280e7771c2` |
| `manifests/D26.09B3/art-manifest.json` | — | 53674 | `772b10ce28b50b388be246977f322978cfff2f65abb74c146035568605162a85` |
| `manifests/D26.09B3/candidate-coverage.json` | — | 696 | `1e857d9f8c3416d536e5f89ef057d20b1eae38cbde335f148ac6899978e7710c` |
| `manifests/D26.09B3/metrics.json` | — | 53033 | `c061081b059d1f6fdb0184c7626aa9c429e42ac676d9c085df9f4025a0f6b9be` |
| `manifests/D26.09B3/production-notes.txt` | — | 1365 | `c9a77f6922459041f8b72dbb7cbff28266ea1cb1d68429790e63f3cd199c358c` |
| `manifests/D26.09B3/source-layout.json` | — | 21010 | `811169c8dfad4e8a37b796a5b22ccd407bd35ff99a224e09db429d2a458df946` |
| `manifests/D26.09B3/static-preview-README.txt` | — | 231 | `cbfe84a6ccc6d219392111dbdc4ac1568686989879f311a73742b2a44853be8b` |
| `monsters/chapter-hired-style-study/exports/D26.09B3/exports/club-B01-192x288.png` | 192×288 | 36327 | `4b37a2441ed346ae5d3e42a30f5624b74a4576964c9f13269bd39a77fb55e7ea` |
| `monsters/chapter-hired-style-study/exports/D26.09B3/exports/club-N01-W01-96x256.png` | 96×256 | 25938 | `7b754132074fde5b1ede8f18de61c624faed39083c541b72e5957b9caca84efd` |
| `monsters/chapter-hired-style-study/exports/D26.09B3/exports/shortknife-B01-192x288.png` | 192×288 | 33251 | `8256affe735fa52adfe713f7caab7a634536f1ac4f73a48aab4b4216ef076437` |
| `monsters/chapter-hired-style-study/exports/D26.09B3/exports/shortknife-N01-W01-96x256.png` | 96×256 | 30733 | `6b41545fd3b23a8a6283fd6464062d4cb18a8d16acf6933e1277c3a4e7e26a59` |
| `monsters/chapter-hired-style-study/exports/D26.09B3/frames/club-B01-00.png` | 64×96 | 5377 | `982334249f9b736d0f3f1408f7dbcb8260f210db8ab2b949d6cc5af9175bb70d` |
| `monsters/chapter-hired-style-study/exports/D26.09B3/frames/club-B01-01.png` | 64×96 | 5290 | `b16de10f881876bb6c1c52acff6c4de0f0cce3521a7b84b4d80aa756f713497b` |
| `monsters/chapter-hired-style-study/exports/D26.09B3/frames/club-B01-02.png` | 64×96 | 5630 | `3a1e5bdfadcc1cbbc3cf4d523891da7878799e93f53c8688ed757ca2e69e8e7c` |
| `monsters/chapter-hired-style-study/exports/D26.09B3/frames/club-B01-03.png` | 64×96 | 4917 | `aed24d6bdcf0625e3fd9735dea48af7dd9b6bc6b2c3ebb1c21cc9b62aa48b14f` |
| `monsters/chapter-hired-style-study/exports/D26.09B3/frames/club-B01-04.png` | 64×96 | 4931 | `b9ed6e0d97d3ed1d99b848867b168e838386e574f4724ef62136971325eecbfd` |
| `monsters/chapter-hired-style-study/exports/D26.09B3/frames/club-B01-05.png` | 64×96 | 5311 | `323c1bef1abc23d700ccc648b49eee287c8e0385cab96cb683be9216fafe485c` |
| `monsters/chapter-hired-style-study/exports/D26.09B3/frames/club-B01-06.png` | 64×96 | 4970 | `557f06fd2f59ab6f4f2a6b5a85ada0482689bf5b755f24f421e1c2f2b6f1463d` |
| `monsters/chapter-hired-style-study/exports/D26.09B3/frames/club-B01-07.png` | 64×96 | 2749 | `3769a45df5fa84553accb7dcc5ce4e432b17e71cd9af3acd01fd262ca4956817` |
| `monsters/chapter-hired-style-study/exports/D26.09B3/frames/club-N01-W01-DOWN-0.png` | 32×64 | 2811 | `bf3576b96cc74796191a2c15f81fb2a9da457537000fff89554656108951e582` |
| `monsters/chapter-hired-style-study/exports/D26.09B3/frames/club-N01-W01-DOWN-1.png` | 32×64 | 2745 | `28cc726289453cf9580894db3147fa17121313acd162a4148bbc70fae4dd9f73` |
| `monsters/chapter-hired-style-study/exports/D26.09B3/frames/club-N01-W01-DOWN-2.png` | 32×64 | 2731 | `f353696e458d730dd28f31d56fde5001194aeafd83a7abb1bb93796667830771` |
| `monsters/chapter-hired-style-study/exports/D26.09B3/frames/club-N01-W01-LEFT-0.png` | 32×64 | 2088 | `71bb8a05f3b3b0f7ab1a838b20596afcd9911e57380a5e0069682e662e599eef` |
| `monsters/chapter-hired-style-study/exports/D26.09B3/frames/club-N01-W01-LEFT-1.png` | 32×64 | 2705 | `a6466ba4afaa997910171d65a2ac0a3bc81723f0de2fc9f557a546bfbae93f79` |
| `monsters/chapter-hired-style-study/exports/D26.09B3/frames/club-N01-W01-LEFT-2.png` | 32×64 | 2302 | `2b1282a6d9bd35355a969eb4a67763c8db3da0448963b68b4ae02d074926d467` |
| `monsters/chapter-hired-style-study/exports/D26.09B3/frames/club-N01-W01-RIGHT-0.png` | 32×64 | 2020 | `94f00d59be779af6b91445f8c19b19fc0977a7c9b78ddc22fc51943e7539abc4` |
| `monsters/chapter-hired-style-study/exports/D26.09B3/frames/club-N01-W01-RIGHT-1.png` | 32×64 | 2703 | `e146380ef5110e55733294da812c5960bb8795d63a5f9526fc4f5426b68d2c1a` |
| `monsters/chapter-hired-style-study/exports/D26.09B3/frames/club-N01-W01-RIGHT-2.png` | 32×64 | 2513 | `c7395067b9e2297b196d6baa509576d748c5d4e0ba0802e40464385d570f2be0` |
| `monsters/chapter-hired-style-study/exports/D26.09B3/frames/club-N01-W01-UP-0.png` | 32×64 | 2759 | `87b9511097994c5df5a5f6903d9b14590a8865dfec20a0c36a25897d52fbf680` |
| `monsters/chapter-hired-style-study/exports/D26.09B3/frames/club-N01-W01-UP-1.png` | 32×64 | 2619 | `9d7466753b7a347c25da15a673d55a9d29c228fa8ef90e1d7f0aa736a000e0d1` |
| `monsters/chapter-hired-style-study/exports/D26.09B3/frames/club-N01-W01-UP-2.png` | 32×64 | 2648 | `8b14edd3dce7dc5132586087d5880621eda1959382c56218885cd78a9bd99ed6` |
| `monsters/chapter-hired-style-study/exports/D26.09B3/frames/shortknife-B01-00.png` | 64×96 | 4953 | `8f8f2bd1ea2ff32e730ba5726e114c201da79d3db514cbd6ae494166e793e7d1` |
| `monsters/chapter-hired-style-study/exports/D26.09B3/frames/shortknife-B01-01.png` | 64×96 | 4885 | `234c8d86e8a4cec3c8df35f2e0a3a628e01ab955690ff9600b62f8fbc1b89b85` |
| `monsters/chapter-hired-style-study/exports/D26.09B3/frames/shortknife-B01-02.png` | 64×96 | 4715 | `d88a09d5f039611d461eb89c37949201265bfb63052f041bf0459d0be355322c` |
| `monsters/chapter-hired-style-study/exports/D26.09B3/frames/shortknife-B01-03.png` | 64×96 | 4712 | `6ac393663c483ed662b5034875909cce486deb343dd873798827f0a3e81114a1` |
| `monsters/chapter-hired-style-study/exports/D26.09B3/frames/shortknife-B01-04.png` | 64×96 | 4680 | `fa05bdff4985d28abf23c4c7dca7ee2850f4b466e14393339eb91aa5c647687e` |
| `monsters/chapter-hired-style-study/exports/D26.09B3/frames/shortknife-B01-05.png` | 64×96 | 5137 | `dcad8e2d2b7ab490588c47c0955f69f8e3f877eeea1ea9ac46bbcf44b9a2a932` |
| `monsters/chapter-hired-style-study/exports/D26.09B3/frames/shortknife-B01-06.png` | 64×96 | 4486 | `219c58c7757bd8a41bbb1f38e8ee670719bd24bce9e53ba441a8a845a43cd149` |
| `monsters/chapter-hired-style-study/exports/D26.09B3/frames/shortknife-B01-07.png` | 64×96 | 2388 | `0e024d57047223d8330558059d29283e26d6367721e32d1d1a27bc39ade6ce4d` |
| `monsters/chapter-hired-style-study/exports/D26.09B3/frames/shortknife-N01-W01-DOWN-0.png` | 32×64 | 2983 | `66a2755fe909d63906232fad1b72e3a876aabecce175bc739a867a61e4cb7334` |
| `monsters/chapter-hired-style-study/exports/D26.09B3/frames/shortknife-N01-W01-DOWN-1.png` | 32×64 | 3056 | `8b576f8ab446a2245f66bb4cd2a64a715a4f2a6a13633ab993bff71e65865432` |
| `monsters/chapter-hired-style-study/exports/D26.09B3/frames/shortknife-N01-W01-DOWN-2.png` | 32×64 | 3048 | `2bedf925b67aa51e4a4db1c7d5250138170e9dcaf4af25003af5bbe6438abb08` |
| `monsters/chapter-hired-style-study/exports/D26.09B3/frames/shortknife-N01-W01-LEFT-0.png` | 32×64 | 2477 | `dcb662566e72527a69cea8659e49d2be2b4720890aa5b63067b9d47fcd751f57` |
| `monsters/chapter-hired-style-study/exports/D26.09B3/frames/shortknife-N01-W01-LEFT-1.png` | 32×64 | 3207 | `f46e128fe2e4c820008f357736b87d993d655324c024eed1525374824e6943ca` |
| `monsters/chapter-hired-style-study/exports/D26.09B3/frames/shortknife-N01-W01-LEFT-2.png` | 32×64 | 3071 | `9558ba1616442f30cef7959f15fa6bd38d3ea59513c7fb5076e1ead833ea1baa` |
| `monsters/chapter-hired-style-study/exports/D26.09B3/frames/shortknife-N01-W01-RIGHT-0.png` | 32×64 | 2505 | `37f0fdcbe0c093d781d3399e2dc3db8d937b6f2940a5b3495957f8144d5bbc53` |
| `monsters/chapter-hired-style-study/exports/D26.09B3/frames/shortknife-N01-W01-RIGHT-1.png` | 32×64 | 3246 | `f3d5d0c2f7976826de084a2c20e65eb6c57f0684dd2eac2df10b9cfb99b2b567` |
| `monsters/chapter-hired-style-study/exports/D26.09B3/frames/shortknife-N01-W01-RIGHT-2.png` | 32×64 | 3094 | `3dc9b5ed81066672a8588e9941d407cb99a5fe8f6be0b21cb0194e9c24836927` |
| `monsters/chapter-hired-style-study/exports/D26.09B3/frames/shortknife-N01-W01-UP-0.png` | 32×64 | 2910 | `c0947f25b6588a7083be00f94dce7fbab8319c3fd97c5d313c4d11f6dff96eb7` |
| `monsters/chapter-hired-style-study/exports/D26.09B3/frames/shortknife-N01-W01-UP-1.png` | 32×64 | 2972 | `c099dc34f9169f661acb4331247534197854d61d2dd89c5b36b352f433c17c9e` |
| `monsters/chapter-hired-style-study/exports/D26.09B3/frames/shortknife-N01-W01-UP-2.png` | 32×64 | 2990 | `62a5b4b7c03fff2db170757830a1876b1adb376e6b56f3e949698e6844004714` |
| `monsters/chapter-hired-style-study/exports/D26.09B3/masters/club-battle-master.png` | 1292×1218 | 1186555 | `39085526a285b07a1a6842f74f003da585632be0104c8fef6cfcdaa58037e3e4` |
| `monsters/chapter-hired-style-study/exports/D26.09B3/masters/club-walk-master.png` | 1086×1448 | 1192775 | `066503870ae8868ad13a0afcca5ded850cb3ca4e58cd5e80f3405c85e37cbe05` |
| `monsters/chapter-hired-style-study/exports/D26.09B3/masters/shortknife-battle-master.png` | 1263×1246 | 891644 | `97a51afb0523f93f195e95cc72127f4f51560cbab6a0014f854c692f64417d89` |
| `monsters/chapter-hired-style-study/exports/D26.09B3/masters/shortknife-walk-master.png` | 1086×1448 | 984021 | `2aeeec1c43e0b1b70f8f2bd93dd4745b8a34811c9e1865b901218a67c5b65753` |
| `monsters/chapter-hired-style-study/exports/D26.09B3/previews/club-ATTACK.gif` | 256×384 / 5帧 | 58236 | `8c5385f87dabcb32dcd630fc8de5fd07661b76919325d91fda1e3c22565f773d` |
| `monsters/chapter-hired-style-study/exports/D26.09B3/previews/club-DOWN.gif` | 128×256 / 4帧 | 23745 | `2ce56e40fd8b1c22d4db3e8fa51359ceed9324336403ee155a8bdd54d09b9ff4` |
| `monsters/chapter-hired-style-study/exports/D26.09B3/previews/club-HIT.gif` | 256×384 / 3帧 | 35578 | `83201e6f22e081c9711f864d34934b910757dca5300f6e41639707130f495652` |
| `monsters/chapter-hired-style-study/exports/D26.09B3/previews/club-IDLE.gif` | 256×384 / 2帧 | 24257 | `e4b8eaf81fd37f5ad9f197b55526bc0de45e04adbb4ec914ed36e5c0a06507d3` |
| `monsters/chapter-hired-style-study/exports/D26.09B3/previews/club-LEFT.gif` | 128×256 / 4帧 | 17662 | `196b5cd3a30a693f822e6830d8348028a2e8ac10bafcc56c682884c09d467fbe` |
| `monsters/chapter-hired-style-study/exports/D26.09B3/previews/club-RIGHT.gif` | 128×256 / 4帧 | 17806 | `9a6d8240e222d3b6d602aa8370b5dccbc395d66a8ea5b8507e1675e4447a756c` |
| `monsters/chapter-hired-style-study/exports/D26.09B3/previews/club-UP.gif` | 128×256 / 4帧 | 22437 | `4c2af76a53fa42916996bbfe4890c3fd52f8e88346358393f6996ee80809c724` |
| `monsters/chapter-hired-style-study/exports/D26.09B3/previews/club-battle-3x.png` | 576×864 | 48951 | `b17afa7ad378a98306ed03f48e9e2d6fa532bcf800c491b30a6c6c4d7c5c6eb5` |
| `monsters/chapter-hired-style-study/exports/D26.09B3/previews/club-walk-4x.png` | 384×1024 | 37514 | `e5fa2231fbe960b5068e7d22bfc3148ac84b027b8ffcb02b3e21af0d86153f1b` |
| `monsters/chapter-hired-style-study/exports/D26.09B3/previews/shortknife-ATTACK.gif` | 256×384 / 5帧 | 54456 | `a5ffc24b288363827b0df34f53ff376036f282b5251f7c17d034fc3286d47e4c` |
| `monsters/chapter-hired-style-study/exports/D26.09B3/previews/shortknife-DOWN.gif` | 128×256 / 4帧 | 27002 | `e86d54153790e964f9271ca6ff3ee50b6a9e7abf24d50e6caf1cfc5913b5dd71` |
| `monsters/chapter-hired-style-study/exports/D26.09B3/previews/shortknife-HIT.gif` | 256×384 / 3帧 | 33344 | `1d07c6429c87cc80c557363fccdd04e2adb614f22357c563f5680442fc27bc98` |
| `monsters/chapter-hired-style-study/exports/D26.09B3/previews/shortknife-IDLE.gif` | 256×384 / 2帧 | 22583 | `39ef06d78867f922d90a9c839f8e03780f320490971d31ce3cf7d172ca28de60` |
| `monsters/chapter-hired-style-study/exports/D26.09B3/previews/shortknife-LEFT.gif` | 128×256 / 4帧 | 23909 | `8e797ba661750986a1101072c96d6cf43e06bb3c72940bd3882cf7b3b534ede6` |
| `monsters/chapter-hired-style-study/exports/D26.09B3/previews/shortknife-RIGHT.gif` | 128×256 / 4帧 | 23919 | `790ca209dcf014ae1dc7da87a655b3f0423046f5d975b7dec0f00078d9dc58e2` |
| `monsters/chapter-hired-style-study/exports/D26.09B3/previews/shortknife-UP.gif` | 128×256 / 4帧 | 26732 | `61a665586569f3c8deb5a74e97d8a024568dc5f7d961b4f22b97a4a914d09bfe` |
| `monsters/chapter-hired-style-study/exports/D26.09B3/previews/shortknife-battle-3x.png` | 576×864 | 46115 | `ccb4f4e868d52c1edba74ed3be11546fec8189371d70fe9f1787eb5e0f346f4b` |
| `monsters/chapter-hired-style-study/exports/D26.09B3/previews/shortknife-walk-4x.png` | 384×1024 | 44145 | `7b9392107d9f9236ff1a1c61283cedc8ea0351c8102b5b29215c5509202f1950` |
| `skills/chapter-01-style-study/exports/D26.09B3/exports/heal.png` | 128×128 | 22956 | `6503a66a36dee00bcd839e889e412923f10db29130ad1168ee6e9d85558165f1` |
| `skills/chapter-01-style-study/exports/D26.09B3/exports/skill-effects-192x256.png` | 192×256 | 77747 | `13d55777b8bf36421ae1e035bb5a9ffa946b95d0844436f5a1a368d7c697aed7` |
| `skills/chapter-01-style-study/exports/D26.09B3/exports/slash.png` | 128×128 | 21509 | `41a399d6427e10f384435b563211111d395a1829ad3b94ccbe666b5df8db965d` |
| `skills/chapter-01-style-study/exports/D26.09B3/exports/thrust.png` | 128×128 | 18613 | `c9f7a1bc9182631ab75857d692c0a95696318ec63b86bd658d846da799388381` |
| `skills/chapter-01-style-study/exports/D26.09B3/exports/wind.png` | 128×128 | 29609 | `46d9db222e17236d41878884711be03c3bf5868ecaab7f147ba3b01217f77382` |
| `skills/chapter-01-style-study/exports/D26.09B3/frames/effect-00.png` | 64×64 | 3345 | `cae366d582c5ce4dfcf722cf9c37522d04cb382147c027c2c21f808c32fe78bd` |
| `skills/chapter-01-style-study/exports/D26.09B3/frames/effect-01.png` | 64×64 | 7610 | `d914d0901aa3430d909ae654f5af4365ad5148541e6c7cf661883415070e3848` |
| `skills/chapter-01-style-study/exports/D26.09B3/frames/effect-02.png` | 64×64 | 6603 | `bed6b1547a1ad0a439bc6bc82c1a4450703a482ee209babf7ecbba9677a6455b` |
| `skills/chapter-01-style-study/exports/D26.09B3/frames/effect-03.png` | 64×64 | 6436 | `053443757f227c5ec554f98de2f46cc44c528ab1bde38bd993ab14abaeb4aebc` |
| `skills/chapter-01-style-study/exports/D26.09B3/frames/effect-04.png` | 64×64 | 10182 | `4c2f18639d561e869e07b3d85d1e7a0cbd6a3f641ba724f7550a0f9dda04fdc7` |
| `skills/chapter-01-style-study/exports/D26.09B3/frames/effect-05.png` | 64×64 | 9170 | `ef1755d7fb7400d00e0102827a3b84f1f18bdf5f03115f43d470971e1ae81848` |
| `skills/chapter-01-style-study/exports/D26.09B3/frames/effect-06.png` | 64×64 | 5436 | `82cc6d7f7cdfada2aaa0df663fb12854784660f0c31f9da3c2b01195521577b9` |
| `skills/chapter-01-style-study/exports/D26.09B3/frames/effect-07.png` | 64×64 | 10214 | `c6b32ef85c2738a36d7241b60ad5dc96491b8d3569dd86d830e05d0ccac53958` |
| `skills/chapter-01-style-study/exports/D26.09B3/frames/effect-08.png` | 64×64 | 8749 | `73231f053e1bcdf097b184c27c96ffa04f778eca684b806a62fc51f40399d4cb` |
| `skills/chapter-01-style-study/exports/D26.09B3/frames/effect-09.png` | 64×64 | 3164 | `fb2fed8b8a9834f6bcbaa398c3d3f234e4ee9a6a8ae43251a9f1506f05e5b6bd` |
| `skills/chapter-01-style-study/exports/D26.09B3/frames/effect-10.png` | 64×64 | 6555 | `d8efa6c1bd61192e8aa3bf1331a1527dcff84483ff53cef8e66a387914ab9d00` |
| `skills/chapter-01-style-study/exports/D26.09B3/frames/effect-11.png` | 64×64 | 5450 | `0ecaad76080f80beb950d3bd1361636e4a9043dc197b945b318312b76937979d` |
| `skills/chapter-01-style-study/exports/D26.09B3/masters/skill-effects-master.png` | 1086×1448 | 1778372 | `094c3ceefdef7b384e9fb9ff112d9ab490e93edc7904a48ca1eca25ad969b380` |
| `skills/chapter-01-style-study/exports/D26.09B3/masters/skill-icons-master.png` | 1263×1246 | 1676078 | `b2349a0525a24d02a76e868d58a88c8d88e032a8d894aa128af88ab99a2bb6a9` |
| `skills/chapter-01-style-study/exports/D26.09B3/previews/skill-effects-3x.png` | 576×768 | 107124 | `9a5e60ea367eaf56720787ca09193f6626761d1ad83153b2014deb74bceee7d2` |
