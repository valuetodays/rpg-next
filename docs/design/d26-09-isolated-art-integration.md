# D26.09A / B0 · 第一章美术资源盘点、隔离接入候选

2026-12-26。用户认可当前图片及 [尺寸规范 §7](art-resource-size-v01.md)，授权继续第一章盘点和隔离候选；此授权不是正式资源迁移或最终美术验收。实际基线 main `58c42707c9ba029e31c1b8f3623129de6a57098a`、[PR #204](https://github.com/valuetodays/rpg-next/pull/204) / [Main CI #620](https://github.com/valuetodays/rpg-next/actions/runs/51892163946) DOCS SUCCESS；正式内容 chapter-01-classified-v22，最新工程 FULL #588 575/575（265 core、310 gdx）。核查 AGENTS、PROGRESS、[制作规范](ai-character-art-production-workflow.md)、[v22 盘点](chapter-01-v22-readiness-audit.md) 以及当前 content manifest、四类规则、章配置、地图、art 和 Java 只读契约。D26.09A/B0 不更改 Java、正式包、CI、Ruleset、反馈 Issue；不启动第二章、RC2 或 F10.12。

## 1. D26.09A 现有运行时资源清点

直接从固定 Git HEAD 取得 manifest 声明的全部 20 个文件（manifest 1、base/chapter/art/opening 4、分类 JSON 4、TMJ 8、共享资产 3），逐项核对字节数与 Git blob SHA-1（含 blob 头），20/20 一致。chapter 属性位于 engine-core resources，其余位于 engine-gdx resources；按包根路径合并，不采用历史截图或旧 v21 文件代替 v22。八张地图均为 32×32 tile，共用 256×64、8列2行、16 GID 临时图集；碰撞、触发、生成点与美术层独立。

| 地图 | 格数 | 优先级 / 尚待制作 |
| --- | --- | --- |
| M01 青溪村 | 48×36 | P0 室外地形、道路、建筑、岸边、树木及通用物件 |
| M02 临溪客栈 | 22×16 | P0 室内墙地、柜台、桌椅、床、门 |
| M03 青溪药铺 | 18×14 | P1 药柜、药材、家具 |
| M04 东岸 | 44×28 | P1 道路、河岸、植物、户外障碍物 |
| M05 旧仓房 | 22×16 | P1 仓房、木箱、宝箱 |
| M07 厨房 | 12×10 | P1 灶、厨具、桌案 |
| M08 老者家 | 8×7 | P1 家具、室内外衔接 |
| M09 装备铺 | 10×8 | P1 桌柜、武器装备陈设 |

D26.08 四块草/土/石/木是独立试色，非无缝 16 blockout GID 替换，也非成品地图。M01/M02 先验证实际地图网格和可识别地表，再扩展；不得直接用环境概念图覆盖可玩地图；不得重新编号既有 GID 或改动碰撞/触发，仅在独立候选调整外观（若需要扩容/图层转换则另列差异并验证）。

| 类型 | 当前身份及已有样板 | B0 / 缺口 |
| --- | --- | --- |
| 主角 | char_a 沈舟 (player)、char_b 柳清禾 (liuqinghe)、char_d 陆衡；三者在成长表具有稳定 ID，别名不是额外人物 | char_b 12 行走帧/11 战斗帧可试接入；char_a 只有四方向单站姿、3 战斗姿态（比例偏小），不伪造 12 帧；char_d 无独立候选 |
| 头像/全身立绘 | char_a 3、char_b 6 张 256×256；char_b 全身 512×768；char_b 另有6半身 | B0 九头像/一全身；char_a 全身、char_d、其它人物待做；半身图保留 F10.12 |
| 村民/商店角色 art 绑定 | net_mender、merchant、porter、elder、kite_child、aunt、zhou、innkeeper、waiter、fever_child、child_family、herbalist、equipment_vendor | D26.08 仅 net_mender、innkeeper、herbalist 三张正向站姿；不能冒充四方向3帧 |
| 场景/任务角色 art 绑定 | xuyan、shortknife、club、messenger、q02_customer、q02_customer_inside、q02_clerk、kite_robber、kite_thug | 按实际场景与世界身份归并后再生产，不能把局部槽位计作独立人物；现有静态样板不足 |
| 8个遭遇配置，11个敌人定义 | ambush:bandit；roadblock:pursuer1,pursuer2；patrol:sentinel；boss:wei；thieves:thief1,thief2；cellar_guard:keeper；chapter_hired:chapter_shortknife,chapter_club；kite_robbery:kite_robber | D26.08 后两受雇者 READY 样板；缺动画、地图标记/角色对应；不把同名或相似职业自动视为同一人物 |
| 9个规则物品 | herb,tonic,antidote,pill,sword,coat,shoes,charm,letter | B0 接入 herb/sword/coat/shoes/charm/letter 6种；tonic/antidote/pill 缺图。独立剧情账本道具另核对 storyItemIcons，不混规则背包 |
| 4个规则技能 | slash,wind,heal,thrust | 图标/武学效果/剧情特效未完成；先样板独立接入后扩展 |
| 共享临时图集 | SWORD,HEALER,GUARD,ELDER,MERCHANT,WATCHER,CHILD,ENEMY,BOSS；96×2304 | 全部保留，用于未完成身份，不全局替换 HEALER/ENEMY；不承诺所有角色已正式美术化 |

以上是版本中配置身份清单，不是剧情实际出场去重统计；世界人物、本地槽、遭遇标记及战斗敌人的映射仍需按真实场景确认。

## 2. D26.09B0 · 首个隔离完整候选实际结果

从上述 20 文件复制构造外置完整 pack，revision=`chapter-01-art-d26-09b0`、packId=rpg-next、engineApi=1，保持原 8 地图和全部规则。仅候选 3 个原文件有差异：

- content-pack.properties：独立 revision、18 PNG 声明、presentation 指针。
- content/chapter-01-story-art.properties：追加 sprite.char_b_a01 的 96×256 / standing=0,0,32,64 和 actorSprite.char_b；既有 actorIdentity.liuqinghe=char_b 由当前 StoryArtPlan 继承 canonical sprite；旧九角色和共享 atlas 原样保留。没有全局替换角色模板。
- content/chapter-01-map-content.properties：原字节完整保留，仅附加五句原 SAY 的显式 portraitActor/expression（10 属性）。M01 net_mender_chat action.1 char_a NEUTRAL；M02 night_scene action.36 char_a NEUTRAL、38 char_b WORRIED、39 char_a WORRIED、40 char_b WORRIED。选择仅验证界面，不冻结正式表情，也不依据中文说话名自动批量绑定。原所有属性值、文本、动作顺序、条件/位置不变。

新增 content/presentation.json：B01 右向战斗 5类11帧/36×54 drawSize/18,1 anchor 等沿用 D26.06 独立配置；缺 GUARD/ITEM/ESCAPE 不制作伪帧，现有引擎回退。 staticImages 9头像+1全身+6图标，LINEAR，整图 region / 同尺寸 drawSize / 底部中心 anchor；UI 自身 contain 不改变尺寸标准。characterArt 仅 char_a、char_b，缺表情按 NEUTRAL；itemIcons 明确规则 ID 对应图。对照 [D23](external-content-pack.md)（现有外置目录契约）、[战斗动作](obj-01-e01a-battle-actor-animation.md)、[静态图](obj-01-e01b-01-static-image-assets.md)、[人物](obj-01-e01b-02-character-portraits.md)、[图标](obj-01-e01b-03-item-skill-icons.md)。未配置多人半身立绘、其他地图人物或新音频。

18 新 PNG 未重新编码，逐项 SHA-256 已与 D26.04–08 正式美术清单匹配 18/18，源尺寸保持。

| 运行时相对路径 | 像素 | 源阶段 |
| --- | --- | --- |
| `actors/char_b-A01-W02-96x256.png` | 96×256 | D26.05 |
| `actors/char_b-A01-B01-192x384.png` | 192×384 | D26.06 |
| `portraits/char_a_neutral.png` | 256×256 | D26.07 |
| `portraits/char_a_angry.png` | 256×256 | D26.07 |
| `portraits/char_a_worried.png` | 256×256 | D26.07 |
| `portraits/char_b_neutral.png` | 256×256 | D26.04 |
| `portraits/char_b_happy.png` | 256×256 | D26.04 |
| `portraits/char_b_angry.png` | 256×256 | D26.04 |
| `portraits/char_b_sad.png` | 256×256 | D26.04 |
| `portraits/char_b_surprised.png` | 256×256 | D26.04 |
| `portraits/char_b_worried.png` | 256×256 | D26.04 |
| `illustrations/char_b_full.png` | 512×768 | D26.04 |
| `icons/herb.png` | 128×128 | D26.08 |
| `icons/sword.png` | 128×128 | D26.08 |
| `icons/coat.png` | 128×128 | D26.08 |
| `icons/shoes.png` | 128×128 | D26.08 |
| `icons/charm.png` | 128×128 | D26.08 |
| `icons/letter.png` | 128×128 | D26.08 |

## 3. 文件完整性与实际验收

静态检查 PASS：20原始 Git blob、17原文件完整不变、3处候选差异、原章属性全数相等/新增10键、5个 SAY 人物及表情与绑定、6个 item ID、RGBA 实际解码和尺寸、12行走格与11战斗帧非空/边界、全部清单路径恰好匹配39文件；18 PNG 的原哈希与此前正式文档一致。ZIP CRC 完整、压缩包逐项重读39个内容文件 SHA-256/字节数一致。不是 Java loader 测试；当前执行环境仅 Java21、无 Java25 构建产物，Main #588 artifacts 无安装 JAR，Windows/GPU、当前候选加载和人工视觉未执行，NOT_TESTED。既有 575 工程测试不代表本候选运行 PASS。

独立 ZIP `rpg-next-art-D26.09B0-isolated-content.zip`（1,465,754 bytes，SHA-256 `63b4ccd4c77ffe47be2503d6d96aaa50f395d9e6871ac125cce1a509dfab3082`），42 个文件=39完整包文件+README.txt+Verify-ArtCandidate.ps1+manifest-sha256.json。已归档用户独立文件库，外层为 chapter-01-art-d26-09b0/；建议用户解压到 rpg-next-art/integration-candidates/ 而不是 Git 生产资源或直接激活。母稿不覆盖、不放入游戏 Git。脚本供将来 Windows PowerShell 7 使用，未实机执行；读取已构建 JDK25 installDist、39 SHA-256；用显式 --content-dir、独立临时 -Duser.home、--self-check 并核对 SELF_CHECK_PASS / external / revision；可选 -Visual 启动正常游戏、新档，用临时 home 隔离存档，不主动激活或修改原 pack。保留回执目录。需要实际检查以下矩阵：

| 验收项 | 正例 / 反例 | 状态 |
| --- | --- | --- |
| 加载 | 自检精确 revision、外置来源；原 v22 仍可加载；拒绝缺文件与错误图尺寸，原 active.txt 无修改 | NOT_TESTED |
| 人物 | M02 剧情柳清禾地图走位；入队后切换领队四向3帧、脚底与地图遮挡；其他角色仍可行走 | NOT_TESTED |
| 战斗 | 柳清禾五类动作、方向与锚点、GUARD/ITEM/ESCAPE 缺省、敌我比例与原规则 | NOT_TESTED |
| 对白/人物页 | M01 补网及 M02 夜间4句头像，其他 SAY 不自动显示；P 全身页、无立绘/缺表情回退、100%/200% DPI | NOT_TESTED |
| 图标 | 背包、药铺、装备铺，6 SKU 绑定，3 个未制图项保持文字；不影响价格交易 | NOT_TESTED |
| 存档/隔离/回退 | 临时 home 新档；原内容目录、存档和程序保持；退出后正常启动原 v22；正式迁移前另做旧档兼容验证 | NOT_TESTED |

## 4. 分阶段生产和门禁

- D26.09B1：补齐 char_a 四方向12帧、五类战斗帧、透明全身立绘；现有 A01 身份与标准不变。重点纠正剑伸展造成过小战斗比例，不用宽画布替代标准；使用独立版本，不覆盖 D26.07。两主角候选在同一包比对。
- D26.09B2：优先 M01/M02 与相关角色，围绕共同地图格尺度补齐无缝 tileset、边缘/角/遮挡、物件，以及常驻 NPC 的地图12帧；先形成真实可用候选，再批量补 M03/04/05/07/08/09。
- D26.09B3：按角色出场和遭遇顺序补齐 char_d、关键 NPC/敌人、战斗动作、剩余规则物品/独立剧情道具和四技能图标/效果；以投入最小的样板递进，不批量猜测身份。
- D26.09C：独立包完整自动/Windows GPU 与实际玩家集中验收、缺项和错误配置/回退证据；依据真正视觉反馈修图并保持尺寸。未通过不得转为正式 v23。F10.12 多人半身对白机制仍独立待规划，未授权修改引擎。
- D26.10（待另行授权）：仅当资源分发许可、原稿与导出 SHA-256、稳定 ID、完整测试、视觉验收均满足后，确定正式接入方式；先检查 [资源来源](../../ASSET-LICENSES.md)、内容版本安装及回退。不能把 CI DOCS 或静态包校验等同于实机结果。

## 5. 候选完整内容文件清单

| 包根相对路径 | Bytes | SHA-256 |
| --- | ---: | --- |
| `actors/char_b-A01-B01-192x384.png` | 56031 | `8eebbcfd341cf3d30afb9bbb0e4940cfd183f9001c84529391b460e84009e878` |
| `actors/char_b-A01-W02-96x256.png` | 32749 | `6643b38dab6e5b7b60986d984a485d67d7cf4f743f83d78f11844a4107ff1738` |
| `actors/temporary-roles.png` | 57800 | `7054879b6b29f3c990498aeace208b84374c385b8fcf471108e013bd54f6d258` |
| `content/chapter-01-base.properties` | 25850 | `c0bce6fa6892a3d74e0eb7b017490a6f1f985535f7fb6e5f6ae3389510ed9963` |
| `content/chapter-01-map-content.properties` | 269419 | `e874d9d76fcdbebdaf730263e60d8dcaf044ecd9f4a0be3956212047f48952e9` |
| `content/chapter-01-story-art.properties` | 2906 | `4da79ed5fa3648adae15cf56e12c06ed46599210f5bdba004bbcf0146d8a2bf6` |
| `content/encounters.json` | 3563 | `139b4b422b662c2f523ac9fa950df207c07a5125064c51470161412420f26d30` |
| `content/growth.json` | 1872 | `1c5974ed07f88b9f4858c8237f9ac6184e229e129b550eedc76fdd8e90fb5e80` |
| `content/items.json` | 3013 | `2d395cbcf160a115d638db661dfc50decb150901f312826004e57bf68e3c59ab` |
| `content/opening.properties` | 1688 | `ed16030540ed70238355bb5a160af12a1be32bd45da40434f811e4e4ff7b5ce2` |
| `content/presentation.json` | 8636 | `37c162758f601fee0da8a938e947a0b52f24371f1134541ecb7e6ca3bad6c2f0` |
| `content/skills.json` | 511 | `431487eeda89042510fa5df0620c0bdae43559cc63a2bfd793906fb0451c21ca` |
| `content-pack.properties` | 1405 | `687e5218cca03b2c5642497fbe30b9bb2cb2621e80f6576a0fa523e89ba9e450` |
| `icons/charm.png` | 18110 | `8151e6770c8b9bc8fcd7bbd801d865deb53c9ee6b8cdb7927346224844197e6f` |
| `icons/coat.png` | 22919 | `87f1e9f02bcb7f971fffc23391f60b38582c8c0bcebffdcc055689f85f3c0cad` |
| `icons/herb.png` | 22473 | `5d6233f1c0cf93c1d86c29715ad2669588c6421144f166b94068f6a2a20896d3` |
| `icons/letter.png` | 17856 | `a9751526c2febf527b0e4cc6143dae68bca820411b58c29b86afee7a5bb00426` |
| `icons/shoes.png` | 18912 | `9bb78904c4da5b903dd5b8769b0502a8036be0f29a67f09753f80543223b3884` |
| `icons/sword.png` | 9906 | `c1c69c568485654509179531b2a979e714c0fe165bfe21025a27057ed71ec9d1` |
| `illustrations/char_b_full.png` | 274870 | `4d1dec3edd629f54bbabe12d1e662c6a979fdb22daa31307336f24ba811e8840` |
| `maps/chapter-01/m01-qingxi-village.tmj` | 40449 | `b9dadf2757aa535397da9db42550d3c334399f33db977b0aaf5cfcafa743e22b` |
| `maps/chapter-01/m02-linxi-inn.tmj` | 28511 | `be13aad6facc5aaec33205047e970c8fcbf696c697a433b147c1f147ab25c69e` |
| `maps/chapter-01/m03-pharmacy.tmj` | 24592 | `935ac0c5bbc4cf169729629ec838ed7cee5516371f6c576bc28bca8d9c83342f` |
| `maps/chapter-01/m04-east-bank.tmj` | 26240 | `938196c4dc45cfc563b9243cdfefd86f2d884d2ba4319d3e63c798f47c13b9b5` |
| `maps/chapter-01/m05-old-warehouse.tmj` | 27071 | `97e9a8fbc2c92c4cc1773b7c960853c8398f0c12afdd4caaf23d2adab24da4df` |
| `maps/chapter-01/m07-inn-kitchen.tmj` | 12995 | `56101a469ffcc8ea1e999aae1cb96fc18595226c0e32767eb2b62ff190fb323d` |
| `maps/chapter-01/m08-elder-home.tmj` | 9384 | `1f59fa8c8af20b6791ccc0b4395eab4da26495ae7d4a480a04935c594133b9fa` |
| `maps/chapter-01/m09-equipment-shop.tmj` | 8768 | `eb912d72c59ed0e402ff8e5d80d5fff2adad4f4e98c670f61eb01e344f9c9ff8` |
| `portraits/char_a_angry.png` | 102065 | `6c883cfe406079b9418121b57289fc01cddbf178d88e1f58effadc79844a6b95` |
| `portraits/char_a_neutral.png` | 102126 | `3eeda7eee516ee7fad7da33e92246fa51bc18b256eab9821beffdec5a2e94dce` |
| `portraits/char_a_worried.png` | 101621 | `583884913a8691ba309d91261fabb843719d6d8287457beb07a34941b9083f0a` |
| `portraits/char_b_angry.png` | 100095 | `b14a5a94be1de2612cf8aff20f63cdb97af8ab3fb0264570f0d51d5d3527e89d` |
| `portraits/char_b_happy.png` | 99718 | `1acb644057ffa1eddeb28598f247f084e3cb6eb9ae10778a308afdb5bb53765b` |
| `portraits/char_b_neutral.png` | 100780 | `725e61a86a0c09a1f375adf583c91ee0bf7f44080839a36e3816d5bad597e2e1` |
| `portraits/char_b_sad.png` | 99451 | `8c9fe9d4cf823199b0f6181dce99054a99668b1f86792ebc9dcd378fbc14c018` |
| `portraits/char_b_surprised.png` | 100747 | `da3957498d21ffa88d7f5184f173b52fb9f6619a20db992672464f025325e92a` |
| `portraits/char_b_worried.png` | 98597 | `30ce62a9e4378160ba6813c18242f5330ac512202a7b19c9d372b47f26805cca` |
| `tilesets/chapter-01-blockout.png` | 1924 | `e846cca6531557e4793dc24ea0374621766e55c41e3f9eab65c8c591cdead0c1` |
| `tilesets/chapter-01-blockout.tsj` | 290 | `a156d52eb90da1f5bfec084be9b73f18d17de773cad8a5c5952bf5d6974fe64c` |
