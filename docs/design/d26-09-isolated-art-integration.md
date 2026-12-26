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


## 6. D26.09B1 · 沈舟行走、战斗、全身立绘与双主角隔离候选（2026-12-26）

用户授权继续 B1，实际 main `e0765952828bbb89dab12855e04b99d63a8a417b`，PR #205 已合并，[Main CI #622](https://github.com/valuetodays/rpg-next/actions/runs/51894788529) DOCS SUCCESS；与 B0 起点仅两份文档差异。正式 v22、FULL #588 575/575 工程基线、Ruleset active/no bypass 不变。D26.07 A01、T01、E01、W01/B01 和 D26.09B0 原包及源图均保持，不覆盖、不作为正式迁移。按 [尺寸基线](art-resource-size-v01.md) 与 [D26.07 制作规范 §16](ai-character-art-production-workflow.md) 执行。

### 6.1 三独立候选源图 / 运行时导出

- W02：1086×1448 原生 RGBA，3列×4行，DOWN、LEFT、RIGHT、UP，每行独立站姿/两幅迈步，共12幅；现有 A01 青年、高束发、灰靛衣、腰带、佩剑及腰袋，参考旧 W01 和柳清禾 W02 的像素比例。按实测分割 x=[0,380,705,1086]、y=[0,365,727,1085,1448]；45% alpha 阈值、trim、统一 box 缩放18.3%、二值 alpha、32×64 画布横居中、脚底 exclusive y63。atlas 96×256，12帧 59–60px 高（bbox x最小1、最大30 exclusive）。独立帧 RGBA 字节均不同。左右方向两个迈步姿态轮廓接近，不能由此证明真实左右腿交替；后向出现斜带、腰袋与佩剑位置存在 AI 细节变化，实际地图尺度/动画观感待验收。
- B02：1086×1448 原生 RGBA，11独立帧+1透明空格，右向 3/4，保留普通佩剑；姿态顺序与柳清禾 B01 相同（IDLE2 / ATTACK3 / CAST3 / HIT2 / DOWN1），紧凑斜向/垂直剑身，不采用96×96宽画布。实测分割 x=[0,362,724,1086]、y=[0,365,727,1085,1448]；同样阈值和 trim、box 统一23%，倒地帧为完整保留横卧轮廓单独19.3%，二值 alpha，64×96、横居中、落脚底 exclusive y94。非倒地73–78px 高，倒地22px高/60px宽；此前 B01 54–56px（§16）已改善且接近柳清禾73–78px。两方向仍按引擎原镜像策略；动作之间的姿态差与收招/CAST 表现、武器形状和手部细节需实机观察，不代表武学效果、数值或动作机制实现完成。未补 GUARD/ITEM/ESCAPE，依原缺省。
- I01：1024×1536 原生透明 cutout 参考编辑自 D26.07 A01（SHA-256 `5338e756721d90436cf789bc0f08773aeeac34c98995b9df5dbd7c840fa21c6b`）。与原图相近但非逐像素移除背景/不能声称完全相等；保留完整头靴、五官、衣物腰包及剑，原图不改。Lanczos 等比496×744，透明居中扩至512×768，alpha=0..255，非零 bbox (129,12,344,752)；保留平滑边缘。3份原生 PNG 均独立保存到 walk/、battle/、illustrations/，未覆盖 D26.07。

导出8个 GIF（行走4个：0/1/0/2，140ms/帧；战斗四组2/3/3/2，180ms/帧，仅预览而非运行时计时）和5张放大/同尺度双主角静态对照，非地图实际截图。仍未生成沈舟半身立绘或独立六表情（沿用3头像）；F10.12 未启动。

### 6.2 实际生成提示词（原文）

三份请求均 transparent_background=true，参考为 D26.07 A01、W01/B01 原生稿及 D26.05/06 柳清禾像素放大样板（仅同尺度风格，不能替换沈舟身份）。I01 仅引用沈舟 A01。模型具体版本 UNKNOWN。各提示词如下：

**walk**

```text
Create ONE high-resolution source sprite sheet for original RPG Next Shen Zhou char_a, identity exactly as first two supplied references; third image is ONLY the grid and pixel style reference, not the character. Transparent actual alpha background. Exactly THREE columns and FOUR rows, regular equal-size narrow 1:2 cells with generous gutters, no labels, no other items. 12 individually drawn FULL BODY pixel-art characters, consistent scale, matched 32x64 pixel silhouette when reduced, topknot, indigo-gray short shoulder layer, charcoal tunic, pale collar and cuff, brown belt, small waist pouch, plain sheathed sword and tied boots. Row 1 facing DOWN/toward viewer, row 2 LEFT (profile nose points left), row 3 RIGHT (nose points right), row 4 UP/back of head and back. Each row col 1 NEUTRAL feet together/standing, col 2 WALK left leg steps forward and other trails, col 3 WALK opposite leg forward, opposite arm swing. Clearly different leg exchange, not mirrored or merely shifted duplicate. Modest stride, realistic compact limbs, sword remains sheathed closely against torso, no extended sword/sash or cape. Every frame feet fully visible, align head height and soles, identical character proportions and textile colors across all frames, restrained colors not black blobs, crisp chunky pixel art as in reference, not photoreal. No ground shadows, outline boxes, text or checkerboard baked into image. High native resolution portrait image exactly 3 x 4 regular rows. All 12 frames separate.
```

**battle**

```text
Create ONE transparent actual alpha high-resolution reference sheet for RPG Next original Shen Zhou char_a. Use first two references for exactly the same male face/topknot, charcoal/slate indigo short shoulder coat, beige cross-collar and cuff, dark brown sash, compact pouch, plain straight sword, brown tied boots. Use third image only for grid, small pixel-art texture and character scale, not identity. Exactly three columns four rows of equal 2:3 cells. 11 individual full figure pixel-art poses, last cell empty. ALL STANDING poses 3/4 side view looking RIGHT, same head and torso size, feet baselines, no tiny figures. The limiting runtime cell is 64 wide by 96 high; keep sword entirely WITHIN narrow silhouette, point blade steeply diagonal up or down close to center of body, do not use long horizontal lunge, no flying arcs or effects and no cropped blade. A modest plain sword, no exaggerated oversized weapon. Row 1: idle ready low sword; idle alternate breath subtle stance; attack preparation sword rises upright. Row 2: attack compact diagonal downward sword strike into near space, sword angled roughly 60 degrees from horizontal; recover with sword returning to low guard; skill preparation sword vertical near chest. Row 3: skill release concise upright diagonal slash with arm near chest; skill recovery; hit recoil step back. Row 4: hit recovery slightly hunched; down lying on ground head right with sword closely beside body; EMPTY transparent cell. Full figures, independent and completely separated by transparent gutters. The eleven poses must be clearly distinct. At least 75 pixel apparent standing height in final 64x96, compact stance and no extra space/poses. Pixel art, natural face, restrained colors, clear layered clothing; absolutely no text, grid lines, shadows, background, labels, glow or checkerboard.
```

**full**

```text
Edit the supplied ORIGINAL RPG Next Shen Zhou char_a A01 full-length concept. Remove ONLY the seamless studio background and ground/contact shadow; create one full body transparent actual alpha cutout, portrait 2:3 native high resolution. Preserve exact visual identity, same topknot, face, hairstyle, eye direction, pose, indigo charcoal short shoulder robe, pale beige collar/inner cuffs, dark brown tied sash, pouch on anatomical right, plain sheathed sword on anatomical left, layers and trousers, both hands and tied brown boots. Do not redesign, change expression, sculpt face, add weapon or accessories, or change clothing. Keep entire figure including bun and soles in safe transparent margins. Same diffuse illumination and grounded textile color. Actual transparency, no checkered pattern or background, no text. No other figure. This is a transparent full-length candidate derived from supplied A01, not an outfit redesign.
```

### 6.3 B1 隔离接入与门禁

实际复制验证 B0 ZIP SHA-256 `63b4ccd4c77ffe47be2503d6d96aaa50f395d9e6871ac125cce1a509dfab3082`，B0 manifest 39/39 文件字节数与 SHA-256 一致；B1 新增 3 PNG，不替换 B0 已有 18 PNG。旧 36/39 文件字节完全不变，3 个配置文件变化：manifest revision=chapter-01-art-d26-09b1/追加3资产路径，art 增加 sprite.char_a_a01/actorSprite.char_a（canonical player alias 原关系保留，具体引擎映射实际待验证），presentation.json 增加 char_a battleActor 5组、staticImages.char_a_full 与 characterArt.char_a.illustration。沿用 char_b B01 的 36×54 drawSize、18,1 anchor、各 clip 计时与 192×384 frameRect 契约；全身 LINEAR/整图 512×768 和同尺寸 drawSize、256,0 anchor。结构移除 B1 新条目后与 B0 presentation JSON 完全相等；5 原 SAY 表现增量、9头像、6物品图、柳清禾资源、地图8张、剧情、成长、战斗规则与临时九角色图集不动。相对正式 v22 仍是17/20原文件字节不变，仅3份原文件为候选表现增量，不写回游戏仓库。

静态验证：12+11 独立帧全部 RGBA、alpha 0/255/不空、24 atlas 单元（23帧+1空）逐 RGBA 像素一致、非空 bbox 不触边/共同脚底、各类帧无完全重复图像；I01 alpha/边界/尺寸通过；全部PNG实际解码、GIF帧数、尺寸、循环/间隔验证；两份 ZIP CRC/逐文件内容一致。候选42个内容文件恰与 manifest 引用一致，各矩形合法；3新增 PNG 与美术导出逐字节一致，42个文件哈希随包。现有 Java25 loader、Windows/GPU/人物动作、玩家验收均 NOT_TESTED；脚本沿用 B0 并更换 revision，未执行。不能将此静态结果替代实际表现。实际验收先核对自检 external+revision，双主角四向行走/脚底、领队切换、同场五类动作、翻转、P 全身页、原头像/物品回归、隔离临时 home 与原 v22 回退。

### 6.4 文件与哈希

独立美术归档 `rpg-next-art-char_a-A01-D26.09B1.zip`，46文件、5024618 bytes，SHA-256 `aadfb091ac24a11165d7c05e8f3420d2c9c3c1bc6b8bcc60d11e972cfccd0e54`；根目录 rpg-next-art/characters/char_a/，新增版本 D26.09B1，不重复打包旧 A01。完整隔离包 `rpg-next-art-D26.09B1-isolated-content.zip`，45文件（42内容+README/manifest/Verify脚本），1814989 bytes，SHA-256 `353b9a640009ec8303153c62202c8bc76ee8a7ff0b9c576d6e709ae4ef6808ad`；根 chapter-01-art-d26-09b1/，单独解压 rpg-next-art/integration-candidates/，不覆盖 B0 或正式资源/active.txt。两份文件库均已保存。B1 6个差异内容文件 SHA-256 如下，其余36与§5原表逐项一致。

| 包根相对路径 | Bytes | SHA-256 |
| --- | ---: | --- |
| `actors/char_a-A01-B02-192x384.png` | 57422 | `c7bd0d7734c882422620f4f9f66a8f806146556160a340c6c0cb4dc1469da2a3` |
| `actors/char_a-A01-W02-96x256.png` | 32858 | `37cb3df472202e746ba8018326566691cd6f10bb9a6fcc8cb1d3134df8263f0c` |
| `content/chapter-01-story-art.properties` | 3150 | `a1e83ca4c5e24f673b5f931bfb10a6b0b49a0c21ee7ea9ae05b3d90f5e473db0` |
| `content/presentation.json` | 11713 | `2f653ce37c44b07a980d16f7cc1af33b18f0ac97849d13e29d191103ffde0fd9` |
| `content-pack.properties` | 1502 | `47ed424d31319f9b7df29e214fac97588bb1f2a9ce7888951bef5c47af11864c` |
| `illustrations/char_a_full.png` | 259833 | `c93bc7fb2c86bd7db04edb6eafcb65946f41005007cd4008eae001daecc269e7` |

完整新美术 ZIP（相对 char_a/）：

| 路径 | 尺寸/帧数 | Bytes | SHA-256 |
| --- | --- | ---: | --- |
| `battle/char_a-A01-B02-master.png` | 1086×1448 | 1167103 | `bbad1c1feeaa56dbb30989a021c1b3b36ca0899eb649f950ca3a81a20abb7f08` |
| `exports/D26.09B1/README.txt` | — | 616 | `bd7cc0892fecd080ae842ab7686d398c6b6046bc7cd4e785d4c6ba5f9753aeaf` |
| `exports/D26.09B1/char_a-A01-B02-192x384.png` | 192×384 | 57422 | `c7bd0d7734c882422620f4f9f66a8f806146556160a340c6c0cb4dc1469da2a3` |
| `exports/D26.09B1/char_a-A01-I01-512x768.png` | 512×768 | 259833 | `c93bc7fb2c86bd7db04edb6eafcb65946f41005007cd4008eae001daecc269e7` |
| `exports/D26.09B1/char_a-A01-W02-96x256.png` | 96×256 | 32858 | `37cb3df472202e746ba8018326566691cd6f10bb9a6fcc8cb1d3134df8263f0c` |
| `exports/D26.09B1/crop-plan.tsv` | — | 1614 | `169e4dded5ed26015bf1097124247436f2f7c991a18122937a976bb59e5b764c` |
| `exports/D26.09B1/frames/char_a-A01-B02-ATTACK-0.png` | 64×96 | 5926 | `9b097ed9694c6a47756b48019c45394748fe63c69d6bccb28753c2593694b1fa` |
| `exports/D26.09B1/frames/char_a-A01-B02-ATTACK-1.png` | 64×96 | 5819 | `3dead511866888c34432e8efae901a2c6f44a6689081bb61d2c7e7749789aea1` |
| `exports/D26.09B1/frames/char_a-A01-B02-ATTACK-2.png` | 64×96 | 5800 | `eb4f7b0d824041736fefc0bd11d71c5c7c6445481a75938a99e3f30e44d2361b` |
| `exports/D26.09B1/frames/char_a-A01-B02-CAST-0.png` | 64×96 | 5440 | `7f11c05d5e2e1d2436d1689727699471c53c18a76b2abb2bfefa30fd1b0ae7f0` |
| `exports/D26.09B1/frames/char_a-A01-B02-CAST-1.png` | 64×96 | 5734 | `247a627e31bfe79b335dc8cc762a8aad0c944b72df6f9924827d52fc0deac9da` |
| `exports/D26.09B1/frames/char_a-A01-B02-CAST-2.png` | 64×96 | 6051 | `d0ff901ea37a0eb7a3734c4c0575c3d22658e7636b6f316a4716053d69d6ea35` |
| `exports/D26.09B1/frames/char_a-A01-B02-DOWN-0.png` | 64×96 | 3077 | `8ccdf951d184175ddd26b15424158fafe65c5085f4f52686c1af3932d06e2827` |
| `exports/D26.09B1/frames/char_a-A01-B02-HIT-0.png` | 64×96 | 6053 | `e2483fdcb6d243ee0ad585ba09e34cf8a436d4f15a4402c62d85e998a5e9d19c` |
| `exports/D26.09B1/frames/char_a-A01-B02-HIT-1.png` | 64×96 | 5712 | `3510911cdbfb67a96e18e329c129dbc18175152ffad9826b34c941da394ea60e` |
| `exports/D26.09B1/frames/char_a-A01-B02-IDLE-0.png` | 64×96 | 5927 | `283a8d1b91f21077355d4a951637742c5aef5201db66cb5be9b65abcb6727149` |
| `exports/D26.09B1/frames/char_a-A01-B02-IDLE-1.png` | 64×96 | 5866 | `bd47576414b81f47656ef1e4e0080f4e18669707c2c3ef7378b58842b731c7dc` |
| `exports/D26.09B1/frames/char_a-A01-W02-DOWN-0.png` | 32×64 | 3216 | `34284850d3a9e64b322f0e92b23e0709bd15a1cc8ef429beefb9adac6cab1bd7` |
| `exports/D26.09B1/frames/char_a-A01-W02-DOWN-1.png` | 32×64 | 3321 | `47ca2a9eedcbf8313f1f2edac222720255a35f360322cabd0b2e784c2106869a` |
| `exports/D26.09B1/frames/char_a-A01-W02-DOWN-2.png` | 32×64 | 3307 | `90ecc540c5fe8e92e6b77280247a6728a89b64c0c6c80fff1480716345b5db47` |
| `exports/D26.09B1/frames/char_a-A01-W02-LEFT-0.png` | 32×64 | 2668 | `4e1a1aca6978e6a779d10eceb822ca42c3312f4ca36741b56dd1f5a1d9f1a258` |
| `exports/D26.09B1/frames/char_a-A01-W02-LEFT-1.png` | 32×64 | 3375 | `247a89b20e6c05cb63df322d9143d3bd004d7acab5b9894ce71f025eafcad5f5` |
| `exports/D26.09B1/frames/char_a-A01-W02-LEFT-2.png` | 32×64 | 3206 | `0bd63bd6ba86e800949643358f2d846ff6e8174a7f0f6815f308218e4e38da36` |
| `exports/D26.09B1/frames/char_a-A01-W02-RIGHT-0.png` | 32×64 | 2626 | `834b42bb3d655d7f43404633e3d37426b6440b1c189cb2c6a76f3f78b96df222` |
| `exports/D26.09B1/frames/char_a-A01-W02-RIGHT-1.png` | 32×64 | 3355 | `7c2dcbc56c6a235650c75cc69a35fd362da39de480555ee4bcedd2a2c3c3d062` |
| `exports/D26.09B1/frames/char_a-A01-W02-RIGHT-2.png` | 32×64 | 3176 | `c284fd9fa09bbfb2076bd9293687adef4749027582fd96c04129e6eeda5ddff2` |
| `exports/D26.09B1/frames/char_a-A01-W02-UP-0.png` | 32×64 | 3101 | `79129e602fc69e88130b71e3b9969f0516ffb0df415cfe295b36af6325aaa1d6` |
| `exports/D26.09B1/frames/char_a-A01-W02-UP-1.png` | 32×64 | 3124 | `6d19288beb24d8e335a0ffccd43cf089606dbc2956b8a93e56139cd9a30717e8` |
| `exports/D26.09B1/frames/char_a-A01-W02-UP-2.png` | 32×64 | 3243 | `61010e01b4dd8817b090e2b5017b6fc87391b936fe8a3784a3eca23d3b9ad38d` |
| `exports/D26.09B1/manifest.json` | — | 14462 | `67b95ef171bcadf84e0fa4627d6b7da5e77998cf6775f923bf47f212979aca5b` |
| `exports/D26.09B1/presentation-candidate.json` | — | 2751 | `5354c261e5391144e37112c2cdf6c4165c166fa18ae29d4c2c89d5515f6f3d22` |
| `exports/D26.09B1/previews/char_a-A01-B02-ATTACK.gif` | 256×384 / 3帧 | 40920 | `eb83d0002d71c9ac2252028983ed3310c52932a5f4ccb2dd76bd7b1eddc72ba8` |
| `exports/D26.09B1/previews/char_a-A01-B02-CAST.gif` | 256×384 / 3帧 | 40548 | `f36e61a9f7817bff487e76485e8cfa0063955ad9f9501110dffd25a1181b0bc3` |
| `exports/D26.09B1/previews/char_a-A01-B02-HIT.gif` | 256×384 / 2帧 | 27805 | `6dbb4c69e384109c89f13152f09efff5d530b39074ff96ae8ead1402425690f7` |
| `exports/D26.09B1/previews/char_a-A01-B02-IDLE.gif` | 256×384 / 2帧 | 27868 | `330f6fe9679b7cb0f8d8a6ef855ad59235ebc72438866ebd21bb433b0b7d8437` |
| `exports/D26.09B1/previews/char_a-A01-W02-DOWN.gif` | 128×256 / 4帧 | 29012 | `b6107940a23ab49da7283a21065822bca623bbbd63f81038a2dd42cf3dad5e0d` |
| `exports/D26.09B1/previews/char_a-A01-W02-LEFT.gif` | 128×256 / 4帧 | 25793 | `3330ca07d34e6639dceb942f107b151831e59c5851b16dd2d9e7d2afa526ee44` |
| `exports/D26.09B1/previews/char_a-A01-W02-RIGHT.gif` | 128×256 / 4帧 | 25148 | `ca146325bf3be0e3df78465f0cfa0139ce65fa0e9bcb6b8b73e129d9abc789b5` |
| `exports/D26.09B1/previews/char_a-A01-W02-UP.gif` | 128×256 / 4帧 | 27982 | `2d947d084bf63fa5eea7c9c4dde8d1a5d51e59eb1092fdfb77037a49ab708d8a` |
| `exports/D26.09B1/previews/char_a-A01-battle-4x.png` | 768×1536 | 82890 | `a23cf85be53fcc50009e88acdb4a5071dc2b7f6153919ace6e2af350cbd9b86d` |
| `exports/D26.09B1/previews/char_a-A01-walk-4x.png` | 384×1024 | 45836 | `6c0bb5403ab0263d92c086ad4267bcbfa9819774bfb06b0cbdd01b8676a221b0` |
| `exports/D26.09B1/previews/char_a-char_b-D26.09B1-battle-3x.png` | 1152×1152 | 146862 | `4f61abb658f576f1ca1037de1a6c4e01d1fb1799286c91cc9330a91001b8694a` |
| `exports/D26.09B1/previews/char_a-char_b-D26.09B1-full.png` | 1024×768 | 408197 | `0e9406b2a3a2fb830046980fd1c46f8b7d6104fa9afcff88f3910b83d0d19fec` |
| `exports/D26.09B1/previews/char_a-char_b-D26.09B1-walk-4x.png` | 768×1024 | 88349 | `527ef435a1fc3d46e3cf4fb02cd28f4cf674a64d1afa82188db8b8dbe0381369` |
| `illustrations/char_a-A01-I01-cutout-master.png` | 1024×1536 | 1682145 | `dfc24a5702087004da5169db6eabaea20009baf25e85348ac489233b37007cec` |
| `walk/char_a-A01-W02-master.png` | 1086×1448 | 845656 | `6612d43e57477d4d59d8da2a85bf3c378eb8c4d69c6b03e9014939154bcd295e` |

下一步 D26.09B2：先确定现有16 GID 的 Tile 用途与层，优先 M01/M02 实际地图可用无缝地形和第一批常驻 NPC，不直接将概念图作为地图，不改变碰撞、剧情或正式 v22/Java/CI/Ruleset/Issue；后续 B3、C 和正式迁移边界保持。F10.12、第二章、RC2 不开发。


## 7. D26.09B2 · M01/M02 两张实际地图及首批常驻 NPC 隔离候选（2026-12-26）

用户明确授权继续 B2。实际基线 main `eb56e762caf0c96353d7102e77f12a75a880fd6f`，B1 PR #206 / Main CI #624 DOCS SUCCESS，正式 v22、工程 FULL 575/575 不变。以 B1 完整隔离包继续增量；不进入正式游戏 Git 资产目录。原 32×32 Tile、32×64 地图人物及全身/战斗等规格不变。复核现行 TiledAtlasAssets、TiledBlockoutMap、StoryArtPlan、ActorSpriteAssets 加载契约（每图单个外部 TSJ、按图相对解析资产、第一 GID=1、具体 actorSprite 覆盖 roleSprite、DOWN/LEFT/RIGHT/UP 帧映射），不变更代码和测试。

### 7.1 地图与 NPC 制作

- M01 青溪村 48×36 Tile（1536×1152）、M02 临溪客栈 22×16 Tile（704×512）。原八图共用 chapter-01-blockout.tileset；B2 另建 `tilesets/chapter-01-qingxi-b2.tsj` 和同名 PNG（256×64 RGB，8×2，16个32×32，无间距/外边距）。仅 M01/M02 的 tilesets[0].source 改为新 TSJ；其余六图继续使用原 TSJ/PNG，所有地图 GID/地层、碰撞、传送、互动、出生点、NPC 坐标与属性完全不变。
- 从 D26.08 青溪场景原稿及实际占位 16 GID 参照生成独立原生1254×1254 RGB 4×4纹理母稿。按 GID 顺序 crop、缩小 box filter（内缩约1.8%边缘，GID8额外仅取上部连续瓦面去除重复檐口）、按原8×2排序。GID 1–8、15 在两轴各3像素边缘做对称权重混合（最外侧各50%），实测对边 RGB 完全相等，9种各 3×3 复铺预览；不意味着不同地形间自动过渡或无限大地图无重复感。旧全不透明层语义保持。
- GID 用途（原先用途兼容，不改地图 GID）：1 草地、2 土路、3 河水、4 木桥/横木板、5 木地板/木质建筑层、6 石砖地、7 石墙、8 灰瓦屋面、9 木桌/柜台、10 床、11 货架、12 木箱、13 门板/边界木结构、14 树冠、15 碎石地、16 传送视觉标记。16 源实际是四尖光标，不宣称六芒星；原引擎/触发不变，实机可辨识性待验收。
- NPC 首批：D26.08 N01 右侧修补渔网的人 net_mender（灰发、褐灰衣、行走不持渔网），左侧临溪客栈老板 innkeeper（发髻、滚袖、棕围裙）；分别生成1086×1448 RGBA高分辨率12格原稿，完全保留。固定身份/外观、3×4顺序，每格使用 alpha45% 阈值/裁剪、统一比例（net_mender 17.7%、innkeeper 19.0%）、box缩放、二值alpha、水平居中、脚底统一在 exclusive y=63 的32×64 RGBA画布，角色高度分别52–55、55–58px。各正背面原始两跨步为同腿领先，因此第二迈步使用第一迈步水平镜像，衣襟等非对称细节可能镜像；左右侧独立原帧。每名12独立PNG与96×256图集，8方向预览GIF（合计8个、每个0,1,0,2，140ms/帧，4倍128×256、循环），同场双主角+2 NPC 比例图。静态步态侧向抬腿幅度有限，实机待检；不增加 NPC 移动逻辑。
- actorSprite.net_mender / actorSprite.innkeeper 绑定各独立 W01，九种共享角色图集和角色模板保留。同一 innkeeper 在 M02 HOME、M07 VISIT（worldNpc char_e）复用一致外观，M07 地图本身不变。其他 NPC 及敌人仍临时图集。新候选 B2 继承 B1 双主角立绘、行走、战斗动画及头像、物品等资源。

### 7.2 生成提示词与来源

实际使用原 D26.08 母稿 `environments/qingxi-style-study/concepts/qingxi-S01-scene-master.png`、`characters/npc-style-study/concepts/npc-N01-standing-master.png` 的缩小参考图、原v22 atlas 放大图；原文件不覆盖。图像生成输出3个独立原生母稿，ImageMagick 实际裁剪/缩放/拼接/预览，Python 校验字节和元数据/编排命令。关键提示实际内容：

- Tiles (opaque): Create an ORIGINAL hand-painted restrained low-resolution pixel-art wuxia RPG TILESET master, a perfectly square 4 by 4 uniform grid (16 equal square cells, edge-to-edge, no padding, no labels or separators). Match the supplied Qingxi scene aesthetic and use the old 8x2 blockout atlas ONLY as semantic reference. Each cell is a complete TOP-DOWN orthographic 32x32 game tile at large source resolution, not a vignette, no perspective or cast shadow crossing cells. Exact order row 1: muted green short grass, warm dusty beige dirt pathway, blue-green river subtle horizontal ripples, warm brown horizontal timber plank/bridge. Row 2: warm brown indoor wooden floor planks, cool grey stone flagstone, dark grey stone wall masonry, muted charcoal grey curved Chinese roof tiles with brown eaves. Row 3: square top view wooden table, simple tan-cream bedding on wood bed (one tile), dark brown shelf/counter top with warm wood rails, crossed-plank wooden crate top. Row 4: vertical wood door/wall panel, dense green round tree canopy tile, pebbly brown ground path, pale amber stone tile with dark outlined bright six-point portal emblem. Every tile fully opaque edge-to-edge with crisp restrained pixel texture, same palette, readable at actual 32 pixel scale. Seamless-looking grass, dirt, water, wood, stone, wall, roof, pebble tiles. No diagonal cinematic lighting. Pay utmost attention to fixed 4x4 layout, each cell independent.
- Innkeeper (transparent): Original game sprite master for the LEFT character of provided three NPC design reference: innkeeper, compact adult Chinese man with dark topknot, round friendly face, tan rolled sleeve tunic, dark warm brown apron, brown belt and trousers, boots. Match identity, palette, restrained pixel-art and proportions. Transparent background. Exact regular 3-column by 4-row grid, 12 separate full-body sprites on a transparent canvas, each centered within its own equally sized generous cell, generous space all sides, no grid lines/no text/no shadows. Rows top to bottom: facing DOWN toward viewer, facing LEFT (profile), facing RIGHT (profile), facing UP (back). Columns: neutral standing feet together, stride with left foot forward, stride with right foot forward. Exactly same head size body proportions costume and baseline all 12. Hands relaxed, no props. 2D top-down 3/4 wuxia RPG sprite, character occupies approximately 45% cell width and 80% cell height. Authentic readable pixel clusters, no smooth painterly edges. Portrait 3:4 sheet.
- Net mender (transparent): Original game sprite master for the RIGHT character of provided three NPC design reference: elderly Qingxi net mender, grey swept-back untidy hair, small grey beard and moustache, weathered face, muted charcoal-brown wrap jacket with grey tan inner garment, brown belt, dark loose trousers, wrapped shins and brown shoes. Same identity and palette, no carried fishing net for walk cycle (hands free). Transparent background. Exact regular 3-column by 4-row grid, 12 separate full-body sprites on a transparent canvas, centered in equally sized generous cells, no grid lines, labels, shadows. Rows top to bottom: facing DOWN toward viewer, facing LEFT profile, facing RIGHT profile, facing UP back. Columns: neutral standing feet together, stride left foot forward, stride right foot forward. Consistent head size, clothing and height all frames. Classic 2D top-down 3/4 wuxia RPG, readable restrained pixel-art, no airbrush. Character occupies roughly 45% cell width and 80% height. Portrait 3:4 sheet.

### 7.3 静态验证及交付边界

实际 B1 ZIP SHA-256 `353b9a640009ec8303153c62202c8bc76ee8a7ff0b9c576d6e709ae4ef6808ad` 匹配，42/42 manifest 大小/哈希相等；B2 38/42 既有文件字节一致、4个旧文件变化（manifest revision+assets、story-art、2张TMJ仅TSJ source）、新增3 PNG及1 TSJ。46个内容文件与 manifest 所有声明资产、地图、规则、配置引用集合精确相同；所有PNG解码，8图 GID范围/格数/TSJ相对路径/图集尺寸一致；M01/M02 反向替换新 TSJ source 后原 JSON文本与 B1 完全相等。15/20正式v22文件字节不变，5份旧文件仅候选表现增量；其他所有B1剧情/人/战斗/物品/存档相关内容不改。新24帧 alpha 0/255、边界/落脚点、每人物12格切片逐像素匹配且无完全重复、GIF尺寸/帧数/时长/循环校验；16 Tile切片逐像素匹配，9个重复Tile边缘精确相等。两ZIP CRC和逐文件字节核对通过。制作了原地图尺寸实际 TMJ 静态布局图：B1图只绘制瓦片，B2图叠加静态Actor/Player出生槽位；不是实际运行状态/GPU画面。现有16 GID限制：大建筑缺屋檐/墙面多格组件，跨地形缺过渡，家具组重复小方桌，其他角色仍简陋占位；B3或后续视觉专项完善，不把静态替换称为完整正式美术。当前环境 Java21，Java25实际 loader 和 Windows/桌面 GPU/人工体验均 NOT_TESTED；随包 PowerShell 7脚本沿用B1修订revision未运行。D26.09C 集中验证 self-check external+revision、M01/M02出入口、M07客栈老板同一外观、前景/路径可辨、碰撞/剧情回归、NPC与双主角步态，独立 user.home 及正式v22回退；不需要逐版用户实机。

### 7.4 文件与哈希

美术归档 `rpg-next-art-D26.09B2-map-npc.zip`，69文件，4905066 bytes，SHA-256 `95570f352fe589770b3ecc01d23ca211de547ad94594c25780d2cf21d2093c0b`；根 rpg-next-art/，保留现有目录，仅新增版本不覆盖旧原稿。完整累积隔离包 `rpg-next-art-D26.09B2-isolated-content.zip`，49文件（46内容+说明/哈希manifest/验证脚本），1906394 bytes，SHA-256 `52e000fa0693e7fcc79cfc88ed02bf12de68a32346ab283b37486e07601495fa`；根 chapter-01-art-d26-09b2/，单独解压 rpg-next-art/integration-candidates/，旧 B0/B1 不覆盖且不安装正式资源。两 ZIP 已保存文件库。8个与B1差异的内容文件：

| 路径 | 尺寸/帧数 | Bytes | SHA-256 |
| --- | --- | ---: | --- |
| `actors/innkeeper-N01-W01-96x256.png` | 96×256 | 32063 | `c103ccef791c619d26a3993fc45eed99b219a456b87963a5befe16cdb42590f1` |
| `actors/net_mender-N01-W01-96x256.png` | 96×256 | 27396 | `077ca1468559ff1265bccef2ff1252add1d66a30fa36619c60063c78204d6354` |
| `content-pack.properties` | — | 1643 | `9d1aea1e03acbc43ade722bb3bfabc24600d7a41973a7721d006c834220c8264` |
| `content/chapter-01-story-art.properties` | — | 3705 | `95f196dc98c40623ea64d0f01683d388c459db509e1418772af069545e37f575` |
| `maps/chapter-01/m01-qingxi-village.tmj` | — | 40450 | `8d48fe0b242fbe947c01ac79f3f4c369c858f03e5300bfd127981a819632108a` |
| `maps/chapter-01/m02-linxi-inn.tmj` | — | 28512 | `cafd19fc6d982229db442be6b8586fb46eca3f0a65722b2d40554d54881cde7a` |
| `tilesets/chapter-01-qingxi-b2.png` | 256×64 | 30873 | `a2556a7b5b40373726865c8b172b5a038cdd04c606279319170423a0db558775` |
| `tilesets/chapter-01-qingxi-b2.tsj` | — | 293 | `5d818f64df6eccef9f0c31a0e9293ee01d417b6acc53f6c215e452e0e5a266d5` |

完整美术归档（相对 rpg-next-art/，含交付清单和实测裁剪元数据）：

| 路径 | 尺寸/帧数 | Bytes | SHA-256 |
| --- | --- | ---: | --- |
| `characters/npc-style-study/exports/D26.09B2/README.txt` | — | 443 | `77b76bc54452d90c33891a657365f94f488d31015a662569f4991be8b169201f` |
| `characters/npc-style-study/exports/D26.09B2/frames/innkeeper-N01-W01-DOWN-0.png` | 32×64 | 3354 | `d0214f8c1f3fe12f892f7ca6d390ff9b97af3649a855750b48b3f4c54657b510` |
| `characters/npc-style-study/exports/D26.09B2/frames/innkeeper-N01-W01-DOWN-1.png` | 32×64 | 3379 | `44deb20bc5da3dd49344b32db5c4206414cb9573a37159822c36b87fb62e6df1` |
| `characters/npc-style-study/exports/D26.09B2/frames/innkeeper-N01-W01-DOWN-2.png` | 32×64 | 3371 | `19f97621118d136d003e6867121b2fe1f8fe5630ef18dc136b308f9523a12be0` |
| `characters/npc-style-study/exports/D26.09B2/frames/innkeeper-N01-W01-LEFT-0.png` | 32×64 | 2645 | `8773f4e514d9f19f1385e8d5dca607aaa6f82aa90be59ff6290c3ff2c7d78352` |
| `characters/npc-style-study/exports/D26.09B2/frames/innkeeper-N01-W01-LEFT-1.png` | 32×64 | 3191 | `d80e949a3e0d3717ef782b4aa7d8a3a66e4fef30034d90e1475ce43255ba4516` |
| `characters/npc-style-study/exports/D26.09B2/frames/innkeeper-N01-W01-LEFT-2.png` | 32×64 | 3066 | `ee3562c6d346901ffe3cd6f95f44dcfef6cd3b95edb03266205519927ad0fae2` |
| `characters/npc-style-study/exports/D26.09B2/frames/innkeeper-N01-W01-RIGHT-0.png` | 32×64 | 2517 | `cba461985fd2d7f09ed0cabca3f62e1313e9879bf8bba9d444318f0271e85dde` |
| `characters/npc-style-study/exports/D26.09B2/frames/innkeeper-N01-W01-RIGHT-1.png` | 32×64 | 3063 | `bddec5215f22e609946bd5c13f2fe6667d7fb59d28d6666f1374c3032d3a59dd` |
| `characters/npc-style-study/exports/D26.09B2/frames/innkeeper-N01-W01-RIGHT-2.png` | 32×64 | 3075 | `218e5b022ea78dbc56fec95d605b82478bd60c8332c701c80d76c9c647d45a22` |
| `characters/npc-style-study/exports/D26.09B2/frames/innkeeper-N01-W01-UP-0.png` | 32×64 | 3153 | `e8a6227d20bc2fc9ade8aeb9a2f8939d7754f9b09d29dc30721eabe27de454e4` |
| `characters/npc-style-study/exports/D26.09B2/frames/innkeeper-N01-W01-UP-1.png` | 32×64 | 3075 | `aee8890c8467714039925d922f7414fcc8593549a708e7af9bbbc7bd9ca90241` |
| `characters/npc-style-study/exports/D26.09B2/frames/innkeeper-N01-W01-UP-2.png` | 32×64 | 3088 | `35ce44864b1266e779ede746127d92300c016e2d8c0d2164cbccca3681f2be3a` |
| `characters/npc-style-study/exports/D26.09B2/frames/net_mender-N01-W01-DOWN-0.png` | 32×64 | 2933 | `c0a7a8e7e0d6cab0fafd7bc285778ea2e54bbd922fd3d94ab5efb16f362e3ad6` |
| `characters/npc-style-study/exports/D26.09B2/frames/net_mender-N01-W01-DOWN-1.png` | 32×64 | 2959 | `65d7468eb52456ca98134027f46601ba54153fc75d2b26b20e3d49f45bdf23f3` |
| `characters/npc-style-study/exports/D26.09B2/frames/net_mender-N01-W01-DOWN-2.png` | 32×64 | 2945 | `595f30ac266a582037125d0dcdda591605ea93abbe2e02bfe0311a628a8b32a6` |
| `characters/npc-style-study/exports/D26.09B2/frames/net_mender-N01-W01-LEFT-0.png` | 32×64 | 2264 | `96bdc871f0380dd0a7bb4cf6dd57eaa9f22792fe9196d4de001ada544699f2fe` |
| `characters/npc-style-study/exports/D26.09B2/frames/net_mender-N01-W01-LEFT-1.png` | 32×64 | 2854 | `e9bc6bd7aff8a123de4e80eb088ab2bf5dbcb9357aa9df9111d63f0e2196ef6e` |
| `characters/npc-style-study/exports/D26.09B2/frames/net_mender-N01-W01-LEFT-2.png` | 32×64 | 2821 | `cbdebfa66843452f4dd607a25628c2db26cdd9d6080536bd822dcebd9652ee68` |
| `characters/npc-style-study/exports/D26.09B2/frames/net_mender-N01-W01-RIGHT-0.png` | 32×64 | 2194 | `941d24edc12ab72217b6491c93c173817c5c95cf7b59e312afb8cf8bf661d7a4` |
| `characters/npc-style-study/exports/D26.09B2/frames/net_mender-N01-W01-RIGHT-1.png` | 32×64 | 2795 | `7be357f73c08d7752ac1566e4e01751121faf2a7e2d6edf6da57d4a2b41d55ae` |
| `characters/npc-style-study/exports/D26.09B2/frames/net_mender-N01-W01-RIGHT-2.png` | 32×64 | 2807 | `2a733b2e609269d0213251821ed4ba0c09fcc29348658f6e095be280f9507ae5` |
| `characters/npc-style-study/exports/D26.09B2/frames/net_mender-N01-W01-UP-0.png` | 32×64 | 2706 | `325ebc4f7613869ee1fa41e40722617d34a4ce17bf68e02c6bd741f888f13d5b` |
| `characters/npc-style-study/exports/D26.09B2/frames/net_mender-N01-W01-UP-1.png` | 32×64 | 2638 | `082a50ca3c2525911653b3331c2f663d0a33d16a82b0cdf3c73674fb7eb5e767` |
| `characters/npc-style-study/exports/D26.09B2/frames/net_mender-N01-W01-UP-2.png` | 32×64 | 2634 | `7dd10e2bf770968ab4938b5d06e4031828102f2aec2bc94ac91be0c62e20e946` |
| `characters/npc-style-study/exports/D26.09B2/innkeeper-N01-W01-96x256.png` | 96×256 | 32063 | `c103ccef791c619d26a3993fc45eed99b219a456b87963a5befe16cdb42590f1` |
| `characters/npc-style-study/exports/D26.09B2/net_mender-N01-W01-96x256.png` | 96×256 | 27396 | `077ca1468559ff1265bccef2ff1252add1d66a30fa36619c60063c78204d6354` |
| `characters/npc-style-study/exports/D26.09B2/npc-metrics.json` | — | 10965 | `1ee4b09d7c6c6d99be8d6d0253d31de417293daef50a281ef8a3bd331f974177` |
| `characters/npc-style-study/exports/D26.09B2/previews/dual-protagonist-npc-walk-3x.png` | 1152×768 | 160219 | `aa6e34a162c7074a64fef85d0a2214c7a88c8b547f97bd39467158d8a9ec18d5` |
| `characters/npc-style-study/exports/D26.09B2/previews/innkeeper-DOWN.gif` | 128×256 / 4帧 | 30519 | `1fad7e9bd3eaca79465dd4785799ea2beccf7427f302e1bd1ae0de3a13a3a1d9` |
| `characters/npc-style-study/exports/D26.09B2/previews/innkeeper-LEFT.gif` | 128×256 / 4帧 | 25083 | `deca95a52f279cc29a3eb801eda44af70a5ec1b93b3aea01228526e0eb8dcaee` |
| `characters/npc-style-study/exports/D26.09B2/previews/innkeeper-RIGHT.gif` | 128×256 / 4帧 | 24392 | `a8b1333c8d97fbd4de755f1fd409063ca1403447fa1a707476e03bffdf0940c0` |
| `characters/npc-style-study/exports/D26.09B2/previews/innkeeper-UP.gif` | 128×256 / 4帧 | 29420 | `8d53770187df9c8209b221034d5d61f17893fc2a1a34b05f85109d68c97fa719` |
| `characters/npc-style-study/exports/D26.09B2/previews/innkeeper-walk-4x.png` | 384×1024 | 46531 | `8a6a26ca074f66e4486a512cfa7456efb30b564884a17093f481516da535b496` |
| `characters/npc-style-study/exports/D26.09B2/previews/net_mender-DOWN.gif` | 128×256 / 4帧 | 27354 | `cac7fb036d56b6f0c40621ccc943490f7184a234f099f1eebdeb94e9ea2e94be` |
| `characters/npc-style-study/exports/D26.09B2/previews/net_mender-LEFT.gif` | 128×256 / 4帧 | 22828 | `7c609d071f1b82f686b71f462b4339b2e57da51ae39064af55818f6b73d89cb3` |
| `characters/npc-style-study/exports/D26.09B2/previews/net_mender-RIGHT.gif` | 128×256 / 4帧 | 22248 | `47bb8e494b2ccecc31184127d5c03e80e59639228f552cafa2d63da0a4adc1c2` |
| `characters/npc-style-study/exports/D26.09B2/previews/net_mender-UP.gif` | 128×256 / 4帧 | 23918 | `0e5bf9c98af0c4ebdcdec361f31e47ec32b8dd8b31e17e488153d4b116bc3d3a` |
| `characters/npc-style-study/exports/D26.09B2/previews/net_mender-walk-4x.png` | 384×1024 | 40439 | `3cffddbf955b4c408b42505126ec8303c362b6737f822efde890c9a544016266` |
| `characters/npc-style-study/walk/innkeeper-N01-W01-master.png` | 1086×1448 | 892590 | `51f6a677b94df3ea4c95dbb12ca61c9ea7b3046ad19ae4917011b0088454dcdb` |
| `characters/npc-style-study/walk/net_mender-N01-W01-master.png` | 1086×1448 | 949053 | `4af1242ba63a7c58503c54fd0c6c8c12ff4321718b2ea0be556da704fbbc4156` |
| `environments/qingxi-style-study/concepts/qingxi-T02-runtime-master.png` | 1254×1254 | 2104084 | `ccfee20fa085be7f92c919f76058b49529004b14adec8fb001626a327619514b` |
| `environments/qingxi-style-study/exports/D26.09B2/README.txt` | — | 444 | `082d6e38ebbae11d74d6466172f8d8168e58f27c0a613c3e0eabe97fc2b790f2` |
| `environments/qingxi-style-study/exports/D26.09B2/art-manifest.json` | — | 18949 | `df8ef7de81074b22e6b3275221a4dbca144a930438c5896acca91d82a23c73ee` |
| `environments/qingxi-style-study/exports/D26.09B2/chapter-01-qingxi-b2.png` | 256×64 | 30873 | `a2556a7b5b40373726865c8b172b5a038cdd04c606279319170423a0db558775` |
| `environments/qingxi-style-study/exports/D26.09B2/chapter-01-qingxi-b2.tsj` | — | 293 | `5d818f64df6eccef9f0c31a0e9293ee01d417b6acc53f6c215e452e0e5a266d5` |
| `environments/qingxi-style-study/exports/D26.09B2/previews/chapter-01-qingxi-b2-4x.png` | 1024×256 | 46212 | `e3e845c9359cde713146efeb47299d9b788349256cafbbbe368ad2220d45d513` |
| `environments/qingxi-style-study/exports/D26.09B2/previews/m01-qingxi-village-b1-static-1536x1152.png` | 1536×1152 | 24849 | `130a763f1bf4d145ce7f4293a2328695ae3bdd5f869e8fd60929db4decfaf1a7` |
| `environments/qingxi-style-study/exports/D26.09B2/previews/m01-qingxi-village-b2-static-1536x1152.png` | 1536×1152 | 368567 | `9ec2129b30034fc3b5151e656700a0530f2a762303cd0df21752505b69e2cf7c` |
| `environments/qingxi-style-study/exports/D26.09B2/previews/m02-linxi-inn-b1-static-704x512.png` | 704×512 | 4327 | `7a07c3468c5db63bbe9f6e4387da60f621c83d9142c124a6bba62b5c89fba696` |
| `environments/qingxi-style-study/exports/D26.09B2/previews/m02-linxi-inn-b2-static-704x512.png` | 704×512 | 103636 | `88f39401c7458c96cdab200939570211f9ca56c25ed0b5c064e902368ec3d88b` |
| `environments/qingxi-style-study/exports/D26.09B2/previews/terrain-repeat-2x.png` | 624×624 | 79370 | `cae4cd712be6895504243421c33e1fa6988d641387fcd25935930059de29b65d` |
| `environments/qingxi-style-study/exports/D26.09B2/tile-metrics.json` | — | 4605 | `a98b20cd89f4231fb5e348060138a88e7486f5b1d9895a0c499eaff51c3a27fc` |
| `environments/qingxi-style-study/exports/D26.09B2/tiles/gid-01-grass.png` | 32×32 | 2304 | `f6ce63825be366e80611c50bb90199df0b85b00713b094759c85b830d9ae0ebb` |
| `environments/qingxi-style-study/exports/D26.09B2/tiles/gid-02-dirt.png` | 32×32 | 2351 | `4e4d5f7d16994da883fef45ec6261611c00ee6ff7f7fcbdf26722785c9f49f9c` |
| `environments/qingxi-style-study/exports/D26.09B2/tiles/gid-03-water.png` | 32×32 | 2117 | `6f1b43444c5f920ba6ddb4c04fee167d58abdf327d777488a381a25957461f1e` |
| `environments/qingxi-style-study/exports/D26.09B2/tiles/gid-04-bridge.png` | 32×32 | 2057 | `424a9b8ff6d92a0a0245a309769abf9886786eeadad70c52312023067f86da4c` |
| `environments/qingxi-style-study/exports/D26.09B2/tiles/gid-05-wood-floor.png` | 32×32 | 1910 | `05c781968a48701d8eab4e28b54db94673a33fe783b9052ab174a83d15929180` |
| `environments/qingxi-style-study/exports/D26.09B2/tiles/gid-06-flagstone.png` | 32×32 | 2318 | `83a35c01a9da1e6b95d4bbee88d2373b51a28cafb1affe453f11f436b8f27f7b` |
| `environments/qingxi-style-study/exports/D26.09B2/tiles/gid-07-stone-wall.png` | 32×32 | 2416 | `77ff0253157fbf07d4981993181413ac31fb58e84912ed7e09314e7cf3d24feb` |
| `environments/qingxi-style-study/exports/D26.09B2/tiles/gid-08-roof.png` | 32×32 | 2568 | `002b836cfb1440f7a042caaa07587a1e0e4151d4516ab760a39ca6926b719d11` |
| `environments/qingxi-style-study/exports/D26.09B2/tiles/gid-09-table.png` | 32×32 | 2081 | `b1b59f4427185beaa714f663727c2f6f8f2116d9b652f3f588b7a773b3471407` |
| `environments/qingxi-style-study/exports/D26.09B2/tiles/gid-10-bed.png` | 32×32 | 2173 | `973853eda2785e23f3e7965775db3d324c620b1201765cfd2a2510b88b8fcbe4` |
| `environments/qingxi-style-study/exports/D26.09B2/tiles/gid-11-shelf.png` | 32×32 | 1862 | `8b02a09da8a011f7edd409d11cfd9fda02752397d1c000f400376f930f55a82a` |
| `environments/qingxi-style-study/exports/D26.09B2/tiles/gid-12-crate.png` | 32×32 | 2363 | `3a9600fba898339854113555626b49e353d68174b8b1a4a2c2956753f8117ecb` |
| `environments/qingxi-style-study/exports/D26.09B2/tiles/gid-13-door.png` | 32×32 | 1624 | `52a2a35401ce5a0908cf4e3d35163325eac91308e6bf347744c08b978432dc8b` |
| `environments/qingxi-style-study/exports/D26.09B2/tiles/gid-14-tree-canopy.png` | 32×32 | 2598 | `799101a0bc0bcca744fbeb7245dc62921adfc0d5686abc7f9863028579ea3b8b` |
| `environments/qingxi-style-study/exports/D26.09B2/tiles/gid-15-pebbles.png` | 32×32 | 2420 | `5a83a1af51742420e07f622eb1521d705504d0f914ea43a854e9f3278caa92e1` |
| `environments/qingxi-style-study/exports/D26.09B2/tiles/gid-16-portal.png` | 32×32 | 2465 | `9a102db08e846b2516db89663d032569dcea40f33a30d172ef674e3749ab5992` |

下一步 D26.09B3：余下第一章地图、NPC、敌方与物件的必要资源按缺项矩阵进行隔离候选，不擅自改地图逻辑、正式 v22/Java/CI/Ruleset/Issue；D26.09C 集中验收、正式迁移另行门禁。F10.12、第二章、RC2 不开发。


## 8. D26.09B3 · 余下地图、关键人物、敌人及图标（2026-12-26）

用户授权继续，完成5角色60行走帧、3角色27战斗帧、陆衡全身/头像、新增13图标及4技能三帧表现、剩余6张地图同B2图集；完整70内容文件、B2 37/46不变，9配置变化和24新 PNG。详细真实身份、差异门禁、原生母稿、裁剪比例、逐项 SHA-256、70候选/193美术文件清单及 ZIP 校验：见 [D26.09B3 实施记录](d26-09b3-chapter-art.md)。先使用累计 B3，B0/B1/B2 保留。占位角色与材质边界仍保留、陆衡/棍棒战斗相对比例偏矮；本轮不猜测身份、不改正式 v22/Java/规则/存档/CI/Ruleset/Issue、F10.12/第二章/RC2 暂缓。Java25 loader/Windows/GPU/玩家 NOT_TESTED；下一步 D26.09C 集中隔离验收，正式迁移另行授权。


## 9. D26.09C · C1 静态复核与 C2/C3 验收准备（2026-12-26）

已重新核对原B3两ZIP、263条正式文件SHA、当前main v22 20/20 Git blob、8地图source-only、4288原剧情属性、108行走/49战斗帧，C1 PASS。B3预览实际19行走+11战斗GIF，三DOWN重名覆盖，补发六份明确命名的预览而不覆盖原ZIP；运行候选不变。独立13文件验收工具包含Windows JDK25/安装+拒绝+回退+桌面冒烟脚本、22项人工清单、实际静态报告及勘误；脚本仅源审，C2/3 NOT_TESTED。见 [D26.09C 记录](d26-09c-art-acceptance.md)。正式v22、历史575/575不变，正式迁移另行授权，不改Java/CI/Ruleset/Issue、不启动F10.12、第二章或RC2。


## 10. D26.09C2 · Windows 隔离自动实机验收通过（2026-12-26）

用户真实运行 31.683s，证据 ZIP 43文件、CRC及SHA-256一致，实际 `65b69839c520404732c72132a437c57bdc520d7d`。JDK25/真实loader/缺失与错误尺寸拒绝/安装激活/Intel Iris Xe GPU冒烟/回退/工作区完整性均通过；原B3 70、正式v22 20、59个本次JAR前后哈希不变，4张实际截图明确显示新沈舟与M01新地块、修补渔网NPC。实际观察标签重叠、与原占位风格差异及重复地块，记录不改引擎；真实人工C3 22项尚未验证，保持同尺寸与原候选。见 [C2完整证据、兼容警告和C3计划](d26-09c-art-acceptance.md) §3–4。正式v22、历史575/575不变；不启动正式迁移、F10.12、第二章/RC2，不改CI/Ruleset/Issue。
