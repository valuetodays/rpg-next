# D26.02A — RPG Next AI 人物美术制作规范与柳清禾概念样板

日期：2026-12-26（上海）。状态：**用户确认制作原则及开始柳清禾非正式概念图；具体长相、衣装及画风尚未确认，禁止接入正式游戏资源。** 基线 main `9b8f87f232a9b48bc68aacef2809f465b107710d`（Main #594 DOCS SUCCESS），工程 `59b11404ae0c8df5816fa3213a3552350dce9c5c`（Main #588 FULL 575/575），正式 v22。

## 1. 美术风格与原创原则

延续[项目人物创作原则](character-creation-principles.md)、[人物美术政策](character-art-production-policy.md)、[D26.01R](d26-01r-protagonist-visual-design.md)。用户希望 AI 图片尽可能精致，但人物置于同一游戏中必须协调；暗黑武侠是世界氛围、生活质感、剧情与光影，不等于每个人都暗淡。可有漂亮女子、英俊剑客、阳光与普通生活。推荐精致半写实国风人物、低饱和服饰和写实材质，同一场景光源与人物关系一致；地图表现采用精细像素风的候选仍待样板验证。用户提供的精致国风肖像及人物设定图只作为审美/结构参考，不复制其面容、服装、机械装饰、具体角色设计或第三方图片，不将来历不明的图直接作为游戏素材。全部人物、场景及道具应原创并与身份、情节、时代范围相符。

## 2. 人物标准设定图（Character Design Sheet）

重要人物建立独立的标准美术档案。设定图的最小结构：主视觉（脸、衣装、气质）、正面/侧面/背面（同姿态、同尺度、同光照）、服装分解（内外层、腰带、鞋靴）、武器/职业道具、头发/五官/材质细节、标准主辅色及必要文字身份信息。道具仅表达已知身份，不产生新玩法属性；年龄、身高等未确认事实不补写。表情与动作另页，避免在一张图中挤压分辨率。组合页是可读参考，不取代独立原大文件；文本标签使用独立排版或说明文件，避免生成错误文字。先确认主视觉，再基于同一参考图生成三视图；不同视角不是独立创造三个人。三视图尤其检查发髻、衣领、佩戴侧、道具位置、比例及背面衣物结构。

## 3. 高分辨率母稿与游戏交付资源分离

以下分辨率是目标规格（宽×高、像素），**不是任何模型保证的原生输出能力或本次交付承诺**。优先使用当前可用模型最高原生清晰度；如无法达到目标，保留真实原始文件与实际尺寸；必要时分图生成、人工/程序排版组合，或将放大版作为独立派生物标记。不能声称插值放大创造了原生细节。

| 美术源资料 | 目标尺寸 |
| --- | ---: |
| 完整人物设定图（横向组合页） | 7680×4320（8K） |
| 独立全身主视觉 | 4096×6144 |
| 三视图组合页 | 6144×4096 |
| 头肩特写 | 3072×3072 |
| 服装及道具拆解 | 4096×4096 |
| 多表情设定组合页 | 6144×4096 |

优先保存无损 PNG/原始最高质量格式，不覆盖原稿、不反复有损压缩、不以截图替代原图。母稿是设计资料，不进入正式 manifest、不由运行时加载，也不受当前运行时图片上限约束。游戏导出仍遵循[既有尺寸规范](art-resource-size-v01.md)：头像 256×256、立绘 512×768、地图行走候选 32×64/帧（四方向三帧），高分辨率母稿不是直接缩到像素行走的成品；像素表现需专门设计与人工/视觉检查。后续可用同母稿制作宣传图、高清界面、其他导出规格，无需改变稳定角色 ID。

## 4. AI 一致性工作流与档案管理

1. 基于世界设定、人物档案和统一 Art Bible 定义身份、年龄感候选、配色、服饰和轮廓，不把图像反向改写成已有剧情。
2. 仅以一人为试点，生成候选标准主视觉（本次柳清禾 char_b）。先评审长相、服装、配色、比例、艺术风格，批准后建立固定参考锚点，保留失败候选及原因。
3. 将已确认的原图作为参考输入生成同尺度的正侧背、头肩及局部、服装与道具拆解，逐项核对一致性，不直接接受 AI 的多视图差异。需要修正时基于原图迭代，不破坏已批准的特征。
4. 组合高清设定图（独立原图仍保留），用固定标准参考生成 NEUTRAL 与后续可选表情、全身立绘及独立地图像素样板、战斗/剧情动作；不同场景允许光影变化、情绪变化，不能导致人物身份变化。表情不是从文本推断。
5. 将已确认且来源/使用分发权利核查的候选导出为隔离外置包；实际项目接入另需授权。自动检查 ID/透明/尺寸/边界/安装回退/存档及规则不变，真实 GPU/玩家检查 DPI/遮挡/动作/身份与可读性；通过后另行同意正式资源替换。

源资料路径与母稿管理以本文件 §8 用户确认的 `rpg-next-art/` 独立工作区为准（替代早期 `character-design/` 目录提案）。可另建 profile.md、provenance.md、expressions/ 等按需档案，记录每张图的生成日期、模型/工具（实际可知值，未知则标 UNKNOWN）、完整提示词、输入参考及来源/权限、原生尺寸、文件校验、生成版本/派生关系、审核状态与修改缘由。避免将巨幅母稿放入正式资源或无规则增加 Git 二进制体积。当前非正式图片交付于对话及保存文件，正式设计和提示词存 Git；不自动把图提交到仓库。正式分发前遵循 ASSET-LICENSES.md，保存生成与修改证据，不把生成结果自动等同于已确定的合法分发权利。后续更换模型时仍须以固定参考图对照检查；不保证仅靠相同文字就能保持同一长相。

## 5. D26.02A 柳清禾第一个样板

仅制作一张单独、全身、三分之四正面、中性柔光的主视觉 A01 供评审。此为候选，不是正式人像，不是已完成三视图、服装拆解或 8K 组合页。依据 D26.01R：青岚门弟子、医者、二十多岁成年感候选、独立清醒、束发、灰青短外衣、旧白内衫、斜挎药囊、便于行动的衣摆与鞋靴。不要高光仙侠、贵族礼服、现代旗袍、侍女化、医者柔弱刻板印象、复杂饰物，不新增武器或师门徽记。面容、具体发型及衣装均待评审。原生分辨率由生成工具实际输出决定；不承诺4096×6144。

### A01 第一版生成提示词（英文，实际生成输入）

```text
Create ONE original, highly detailed full-body character concept illustration of Liu Qinghe (柳清禾), a young adult Chinese wuxia traveling healer and Qinglan sect disciple in an original fictional historical Chinese jianghu. This is a non-production concept A01 for RPG Next; no existing game character, celebrity or reference image likeness. Aim for the highest native resolution available, a tall portrait composition with entire hair, hands, boots and clothing hem visible, no cropping. A refined beautiful yet natural and composed adult face, intelligent observant eyes, calm independent expression, understated realistic features, dark hair neatly tied into a low practical knot with a small simple wooden pin and a few restrained loose strands. Balanced natural human proportions around seven heads tall, no exaggerated anatomy. A practical layered Chinese wuxia outfit, crossed collar, muted gray-green short outer jacket (#52756D), deep blue green accents (#344E4B), old ivory inner cloth (#D0C8B3), warm worn brown leather (#80654E), wrapped sleeves, layered shorter skirt panels over trousers, plain cloth boots, modest silhouette suitable for long walks and treating patients. A small crossbody herbal medicine pouch with simple fabric bandage tucked inside, no large jewelry, no ornate headpiece, no visible new sect insignia, weapon, glowing magic or modern clothing. Sophisticated semi-realistic Chinese digital character illustration, fine natural skin and fabric detail, restrained cinematic art direction, grounded and lived-in rather than glamorous fashion, dark wuxia through subdued tonal contrast and material texture, not horror or washed-out black. Soft diffuse neutral daylight from upper left, subtle shadows, plain warm gray studio backdrop, clear foot contact shadow, readable silhouette, three-quarter front standing pose, relaxed arms, face prominent enough to see, consistent natural lighting, no scenery, no typography, no text, no watermark, no collage, no multiple views. This is the first master appearance candidate; the character should look capable and elegant without becoming an ornamental court lady.
```

生成并交付后再确认长相和画风；后续 D26.02B 才进行三视图、服装拆解及设定图组合。暂不制作沈舟或其他角色，不制作正式素材/第二章/RC2，不改 Java、测试、CI、manifest、剧本、正式 v22 内容，不关闭 Issue。F10.11D 集中实机仍待用户方便。


## 6. D26.02B · A01 暂定认可及首轮三视图（2026-12-26）

用户确认「可以，我还可以先这样，后续按需要微调」。因此将 A01 作为当前暂定参考，非不可变最终造型；以后可按需要改进面容、衣装、色彩，但变更须记录版本，避免不经意地改变同一人物身份。基于 main `d85d4c1e36b9874c477abe0bf40fd466f4e25f02`（Main #596 DOCS SUCCESS），正式 v22 不变。

| 作品 | 状态 | 实际原始文件 | SHA-256 |
| --- | --- | --- | --- |
| A01 主视觉 | 暂定参考，允许后续微调 | PNG 1024×1536，2057500 bytes | 7a9f9c397af75d905c5b80a0c5a75bf91365624dac18455c52227d4245c8b74b |
| A01-T01 三视图 | 非正式首轮构造参考，未验收 | PNG 1536×1024，2144619 bytes | 7886f7562c2169b319e585f8a6327bac8a35bf35c02810d893f691476b8a4317 |

生成工具：ChatGPT 图像生成（具体模型版本 UNKNOWN）。T01 直接引用 A01 原始 PNG；无第三方图像输入。两图独立在对话交付，原始输出保留；不上传正式 Git 游戏资源。T01 正侧背全身、同尺度、无文字；药囊佩戴侧及灰青/旧白衣层整体一致，仍有脸部、发饰方向、衣物细节等细小生成差异；侧面实际朝向与提示相反但作为非正式构造参考可用。实际尺寸未达到 6144×4096 母稿目标，没有放大冒充原生。未声明三视图完全一致，不批准后续游戏导出。下阶段可按需要制作头肩或衣物拆解，统一人物后组合设定页。暂不做正式美术、第二章、RC2，不关闭反馈。

### A01-T01 实际生成提示词

```text
Create a professional, non-production character turnaround reference sheet based on the attached original Liu Qinghe A01 full-body concept. EXACT SAME adult female face, hair with simple wooden pin, gray-green cross collar layered short outer clothing, ivory inner layer, dark trousers, wrapped forearms, brown belt and boots, crossbody brown healer pouch containing herbs and bandage. Preserve existing appearance and clothing, no redesign, no new accessories or weapons. Wide landscape horizontal composition, exactly THREE full-length figures side by side at identical scale, neutral standing pose with arms slightly away from torso to reveal garment construction, aligned head and soles: left panel directly FRONT view, middle panel true SIDE profile facing left (90 degrees), right panel directly BACK view (180 degrees). Keep strap routing physically consistent, pouch on same anatomical hip in all views, sash knot and clothing layers consistent, hair bun pin orientation consistent, one person same scale in three angles. Show complete shoes and all hair on all three; generous separation, no overlap. Fine grounded, semi-realistic Chinese wuxia character art, subdued warm gray studio background and uniform diffused neutral light. No text, no text placeholders, no borders, no collage or extra portraits. Max available native resolution. The design is a provisional model sheet to review continuity. No resolution claims.
```


## 7. D26.02C · 服装与道具拆解及完整设定页（2026-12-26）

用户授权先完成柳清禾服装/道具拆解，再制作完整人物设定图，保留原始母稿，暂不接入正式游戏资源。基线 main `79e820255269ac4c7173864c35c62e9cd817dc7c`，Main #598 DOCS SUCCESS。延续 A01 暂定认可，不改变人物身份；参考 A01 和 T01 原图，仅生成衣着和物件拆解，不制作其他角色或游戏 Sprite。

| 作品 | 状态 | 实际原始或交付文件 | SHA-256 |
| --- | --- | --- | --- |
| A01-C01 拆解 | 原生概念草稿，待评审 | PNG 1536×1024，2454272 bytes | 6e35ed6b0594322ad87dbe75a2ef1c7464aa4005207eebfea83696f8e4ba89be |
| A01-S01 完整组合页 | 8K 非正式设定母稿，待评审 | Liu-Qinghe-A01-S01-character-sheet-8K.png，7680×4320，14176344 bytes | 3bc546332eebcc3dc4648975bc2827762c5997ecbbd36b0dbde1589a32c31732 |

A01-C01 使用 ChatGPT 图像生成（实际模型版本 UNKNOWN），输入仅 A01/T01 原始 PNG；输出灰青短外衫、深青交领内层/旧白袖、棕腰带/青灰腰封、分层衣摆、深色裤装、绑带靴、护腕、药囊/药草/绷带及木簪，未引入新武器和师门徽记。局部衣物裁片、褶皱、药囊结构及纹样仍属概念参考，不是可直接裁剪为游戏资产的严格工程图。

S01 是排版合成，使用 A01、T01、C01 原始 PNG 放入 7680×4320 画布，文字由排版工具独立绘制（Inkscape SVG 布局导出 PNG），不重新生成角色，不裁掉任何原图内容。含主视觉、三视图、拆解、身份、视觉锚点、候选配色 HEX、构造清单、制作边界；源图因布局显示而缩放，不宣称原生 8K 人物细节。已检查 1920×1080 布局预览：标题、标签、三视图、构造列表均无可见裁切，未改原始 PNG。实际高分辨率组合页保存于用户文件库，源图分别由图像工具交付；不提交图片二进制到 Git 或正式内容包，不把组合页替代原始 PNG。当前母稿不代表头像/立绘/表情/动作/像素 Sprite 验收或正式制作授权。无 Java、内容、测试、CI、第二章、RC2、Issue 改动。

### A01-C01 实际生成提示词

```text
Using the TWO supplied reference images of the same original RPG Next character Liu Qinghe A01 (front 3/4 master and front-side-back turnaround), create one professional LANDSCAPE costume and prop breakdown sheet. Keep the exact clothing construction, muted slate gray green, deep teal, worn ivory, dark charcoal and warm brown colors, realistic linen and leather texture; do not redesign or beautify clothing. On clean warm gray studio background show separately arranged isolated clothing pieces with plenty of breathing room, organized on an invisible grid: upper row a gray-green short open crossover outer jacket with overlapping elbow-length sleeves (match ref), dark teal inner cross-collar layer with ivory under-collar and long ivory sleeves, brown cloth waist sash and teal waist wrap; lower section asymmetrical layered gray green, ivory and teal skirt panels over dark loose trousers, pair of brown calf-high cloth/leather boots with diagonal ties, pair of dark wrapped forearm bands with brown ties. Right-side distinct close-up of the exact brown stitched crossbody medicinal pouch with its leaf embroidery, long brown strap, rolled off-white clean bandage and small bunch of dried herbs; next to it simple wooden hairpin. No new tools, weapon, jewelry, labels, glyphs, text, graphic ornaments or people, no mannequin head or bodies, no extra characters. Each piece is a separate clothing reference laid flat or invisibly supported, not a wardrobe of different designs; accurate references, neutral diffused light, high texture detail, elegant professional game concept art production sheet. Maximize native output resolution, no artificial enlargement. No text.
```

## 8. D26.02D · 独立美术素材库与原稿交付规范（2026-12-26）

用户确认游戏工程与美术素材库分开管理，并要求将现有柳清禾四张图按目录归档为 ZIP，保持原始分辨率。此规范适用于后续角色、环境、怪物、物品、特效与 UI 美术；不启动其他角色或正式美术生产。

### 8.1 存放边界

- GitHub 的 `rpg-next`：游戏工程、正式设计文档、生成提示词、版本/来源记录、资源契约。仅经确认且符合正式资源规范、分发权利要求的游戏导出物，才由后续独立授权接入运行时资源及 manifest。
- 本地或 NAS 独立素材工作区 `rpg-next-art`：原始高清母稿、灵感参考、候选稿、三视图、服装道具拆解、组合设定页及将来的游戏导出文件；建议与游戏工程平级，如 `D:/ws/git_github/rpg-next-art/`。此路径为建议，不假定用户电脑上已创建。建议将原稿另行备份至 NAS 或其他独立存储；ChatGPT 文件库作为辅助备份，不替代本地保存。
- 当前不创建新的 GitHub 美术仓库，不启用 Git LFS，不把母稿或 ZIP 提交到游戏 Git 仓库，不接入正式资源。以后美术库规模或协作需要增加时再决定独立私有仓库与 Git LFS 方案。

### 8.2 目录结构（第一批交付）

```text
rpg-next-art/
├── characters/
│   └── char_b/
│       ├── references/
│       ├── concepts/
│       │   └── char_b-A01.png
│       ├── turnarounds/
│       │   └── char_b-A01-T01.png
│       ├── breakdowns/
│       │   └── char_b-A01-C01.png
│       ├── sheets/
│       │   └── char_b-A01-S01-8K.png
│       └── exports/
├── environments/
├── monsters/
├── items/
├── effects/
└── ui/
````

人物目录及文件名使用稳定角色 ID（柳清禾 `char_b`），不依赖可变的显示姓名。空目录为后续预留。原始主视觉 A01 暂定，A02/A03 等为重大调整后的新主视觉锚点；T/C/S 表示同一锚点下的三视图、拆解、设定页，各自迭代独立编号；不覆盖旧版本。需要时增加 expressions/ 等目录，不预先强制实现复杂资产系统。

### 8.3 首批原稿归档清单

| 文件（相对 char_b/） | 尺寸（px） | 字节 | SHA-256 |
| --- | ---: | ---: | --- |
| concepts/char_b-A01.png | 1024×1536 | 2057500 | 7a9f9c397af75d905c5b80a0c5a75bf91365624dac18455c52227d4245c8b74b |
| turnarounds/char_b-A01-T01.png | 1536×1024 | 2144619 | 7886f7562c2169b319e585f8a6327bac8a35bf35c02810d893f691476b8a4317 |
| breakdowns/char_b-A01-C01.png | 1536×1024 | 2454272 | 6e35ed6b0594322ad87dbe75a2ef1c7464aa4005207eebfea83696f8e4ba89be |
| sheets/char_b-A01-S01-8K.png | 7680×4320 | 14176344 | 3bc546332eebcc3dc4648975bc2827762c5997ecbbd36b0dbde1589a32c31732 |

交付文件名 `rpg-next-art-char_b-A01.zip`，ZIP 根目录为 rpg-next-art/。仅复制和归档原 PNG 字节，改名不改内容；ZIP 无损存储，不截图、重采样、重新编码或提升源图分辨率。校验 ZIP CRC、4 个 PNG 的 SHA-256 与 §6/§7 记录一致，尺寸与清单一致。S01 是 8K 排版组合页，并非原生 8K 人物绘画；保留 A01/T01/C01 三份独立原生输出。后续需修图/放大/裁切/游戏导出时单独保存派生物，记录引用、实际尺寸及修改历史；没有正式接入授权不得替换现有游戏资源。正式 v22 和既有工程 575/575 基线不变，F10.11D 实机仍待用户方便；不关闭反馈 Issue，不启动第二章或 RC2。

## 9. D26.03–D26.08 · 人物美术样板分阶段实施计划（2026-12-26）

用户确认先做深一名人物（柳清禾 char_b），再扩展其他人物；当前仅授权 D26.03 非正式多表情设定。后续阶段按顺序规划，正式接入、正式角色批量制作仍需独立授权，F10.11D 集中玩家验收待用户方便。

| 阶段 | 交付与验证 | 边界 |
| --- | --- | --- |
| D26.03 | A01 六种表情独立头肩母稿、高清组合页；同人物身份、头向、衣领、木簪、配色和光线；实际尺寸及 SHA-256 | 概念草稿，不入游戏 |
| D26.04 | 头像 256×256、立绘 512×768 非正式导出候选，并对照对白界面可读性 | 独立调试预览，不改正式第一章 |
| D26.05 | 四方向行走动画样板（32×64/帧，三帧候选），统一落脚点、比例和运动连贯性 | 隔离调试，按既有资源契约验证 |
| D26.06 | 独立战斗姿态/动作样板，复用既有 clip 机制；实际尺寸及动作帧规格按契约另行核查 | 不改变战斗数值、流程或正式资源 |
| D26.07 | 沈舟人物设定，与柳清禾对照比例、配色、渲染及身份辨识 | 非正式概念，角色 ID 不变 |
| D26.08 | NPC、怪物、地图、道具等少量风格对照样板；验证人物与世界一致性 | 不批量生产，不提前启动第二章 |

D26.03：以 §5 A01 原始 PNG 为身份参考，生成平静 NEUTRAL、微笑 SMILE、愤怒 ANGRY、悲伤 SAD、惊讶 SURPRISED、忧虑 WORRIED 六张独立头肩原始 PNG（不同情绪不得重新设计脸、发饰、衣装；克制且符合柳清禾沉稳气质）。先尝试固定头肩角度、眼位、背景及中性柔光，以平静图作为其他表情共用参考；每张独立生成以保留最大可用原生尺寸。原生输出不承诺特定分辨率；所有生成原始 PNG 保持独立，不做插值冒充原生高清。组合页以 7680×4320 为目标，用排版组合、不覆盖源图。检查表情可读性、五官与光线变化、服装及身份一致性；生成候选差异诚实记录，用户未来可微调。目录为 rpg-next-art/characters/char_b/expressions/，源图采用 char_b-A01-E01-NEUTRAL.png 等稳定 ID/版本命名，组合页 char_b-A01-E01-sheet-8K.png；实际交付记录另补。禁止把生成候选当成已验收游戏头像、立绘或 Sprite；保留正式 v22、既有 575/575 工程基线，不改 Java、测试、CI、Ruleset、Issue、正式游戏资源、第二章或 RC2。

## 10. D26.03 · A01-E01 多表情非正式母稿交付（2026-12-26）

分阶段计划 [PR #196](https://github.com/valuetodays/rpg-next/pull/196) 已合并，main `9822a220c170335e38c80756e623230c0444c008`，PR #603/Main #604 DOCS SUCCESS；两份 scope audit CRC 正常、errors=[]、build success、Windows full 按原策略 skipped。以下为本次已生成并归档的概念候选，不构成正式资源制作或导入授权。

| 文件（相对 char_b/expressions/） | 原始/组合尺寸 | Bytes | SHA-256 |
| --- | ---: | ---: | --- |
| char_b-A01-E01-NEUTRAL.png | 1254×1254 | 2482232 | 191bb9965f16092b87d1847776afb1b3a0da1cda0302df1d4aeccf825c22cd30 |
| char_b-A01-E01-SMILE.png | 1254×1254 | 2424234 | 21a0fab92b9f28fb2ff27c4bfbe03e2495923332349bbb6ce757372b4078a6ee |
| char_b-A01-E01-ANGRY.png | 1254×1254 | 2398855 | 4ccc638fcaed5018fbbc80b6a33a69fa6aa5cc41984b62fb991c0cd520e95ae8 |
| char_b-A01-E01-SAD.png | 1254×1254 | 2415232 | db4d8dba6b2b717fdfce2b086edaa2cf78f6e804c9bdd2aac2f354770b5eaed1 |
| char_b-A01-E01-SURPRISED.png | 1254×1254 | 2455923 | 9d943106695093a07fee8ea749c9c42a238ede475324e3a4265d4d6b9c39928d |
| char_b-A01-E01-WORRIED.png | 1254×1254 | 2356856 | 00bcffe49d0047bd68c8176123dde44b478a70c7445e76f82a03b1ba46969875 |
| char_b-A01-E01-sheet-8K.png | 7680×4320 | 19362508 | 08480f46c49cff830517948eea6a0dd57889290cf2b44b5539863409d4618b7f |

工具：ChatGPT 图像生成（模型具体版本 UNKNOWN）。NEUTRAL 直接参考 A01 原始 PNG，其他五张独立编辑 NEUTRAL 原图，非从组合图裁切。头肩身份、束发木簪、灰青/深青/旧白交领、肩带及背景光照基本一致；微笑、愤怒、惊讶较明显，悲伤下垂视线/忧虑上抬眉心，尚须在 D26.04 实际头像尺寸验证区分度。不宣称五官像素精确一致、表情最终批准或游戏内可读性通过。SHEET 采用 Inkscape SVG 排版（不重新生成角色或修改源 PNG），7680×4320，已观察 1920×1080 预览无明显裁切/重叠；不是原生 8K 人物细节。六份独立 1254×1254 原生文件及组合页保留，ZIP `rpg-next-art-char_b-A01-E01.zip`（33897350 bytes，SHA-256 `5b8eacf42c809dec7c4d4c3a97dcc804a62d1c44bc340900e5e88bd611386336`），7 个文件 CRC 正常、逐字节等同各源；组合页与 ZIP 已分别保存文件库，解压路径 rpg-next-art/characters/char_b/expressions/，不覆盖 A01 旧四图。未提交二进制到 Git。

### 实际生成提示词与参考关系

NEUTRAL（输入 A01 原稿）：

```text
Create ONE independent maximum-native-resolution head-and-shoulders portrait master of the exact same original adult Chinese wuxia healer Liu Qinghe (char_b A01) in the supplied A01 full-body original. This is expression master E01 NEUTRAL, not a new character design. Keep her exact face identity, realistic natural skin, brown eyes, black tied low hair bun with the same simple wooden hairpin visible at image left, loose strands, muted gray-green linen short outer jacket, deep teal cross-collar and worn ivory inner collar, brown strap on the same shoulder. Match A01's three-quarter near-front head angle, eyes toward viewer, quiet gray warm background and diffused neutral studio daylight from upper left; image fills square-like portrait area (entire hair and shoulders included, chest cropped well below collar), face centered, same natural proportions. Expression: serene composed attentiveness, relaxed eyebrows, soft closed lips, no smile, no sadness. Sophisticated semi-realistic grounded dark-wuxia illustration, subtle cloth texture. One single portrait only, no grid, no text, no border, no logos. Highest available native resolution, no upscaling claims. This portrait will be the shared composition/identity anchor for five further expression variants.
```

SMILE（输入 E01-NEUTRAL 原图）：

```text
Edit the supplied original neutral head-and-shoulders expression master of adult Liu Qinghe (RPG Next char_b A01 E01). Generate ONE independent native-resolution portrait. Keep exactly the SAME woman, face shape, nose, skin tone, eye color, hair strands, low black bun, wooden hairpin on image left, gray-green worn linen jacket, ivory inner collar, deep teal crossed collar and brown strap, exact near-front three-quarter head orientation, same framing and facial scale, identical warm gray background and neutral diffused light. DO NOT redesign, change pose, change camera, add accessories or makeup, or introduce a different character. Change facial expression only: a restrained warm closed-mouth smile, subtly lifted lip corners, gently softened eyes and relaxed eyebrows, natural genuine kindness, no teeth. Maintain refined grounded semi-realistic Chinese wuxia art and natural facial musculature. One image only, no grid, no text, no watermark. Highest available native resolution, no upscaling.
```

ANGRY（输入 E01-NEUTRAL 原图）：

```text
Edit the supplied original neutral head-and-shoulders expression master of adult Liu Qinghe (RPG Next char_b A01 E01). Generate ONE independent native-resolution portrait. Keep exactly the SAME woman, face shape, nose, skin tone, eye color, hair strands, low black bun, wooden hairpin on image left, gray-green worn linen jacket, ivory inner collar, deep teal crossed collar and brown strap, exact near-front three-quarter head orientation, same framing and facial scale, identical warm gray background and neutral diffused light. DO NOT redesign, change pose, change camera, add accessories or makeup, or introduce a different character. Change facial expression only: controlled anger, distinctly furrowed brows drawn down and inward, determined steady eyes, slightly compressed lips, no shouting or exaggerated scowl. Maintain refined grounded semi-realistic Chinese wuxia art and natural facial musculature. One image only, no grid, no text, no watermark. Highest available native resolution, no upscaling.
```

SAD（输入 E01-NEUTRAL 原图）：

```text
Edit the supplied original neutral head-and-shoulders expression master of adult Liu Qinghe (RPG Next char_b A01 E01). Generate ONE independent native-resolution portrait. Keep exactly the SAME woman, face shape, nose, skin tone, eye color, hair strands, low black bun, wooden hairpin on image left, gray-green worn linen jacket, ivory inner collar, deep teal crossed collar and brown strap, exact near-front three-quarter head orientation, same framing and facial scale, identical warm gray background and neutral diffused light. DO NOT redesign, change pose, change camera, add accessories or makeup, or introduce a different character. Change facial expression only: quiet sadness, subtly raised inner eyebrows and slightly lowered mouth corners, softly downcast sorrowful eyes without changing head tilt, no tears or exaggerated crying. Maintain refined grounded semi-realistic Chinese wuxia art and natural facial musculature. One image only, no grid, no text, no watermark. Highest available native resolution, no upscaling.
```

SURPRISED（输入 E01-NEUTRAL 原图）：

```text
Edit the supplied original neutral head-and-shoulders expression master of adult Liu Qinghe (RPG Next char_b A01 E01). Generate ONE independent native-resolution portrait. Keep exactly the SAME woman, face shape, nose, skin tone, eye color, hair strands, low black bun, wooden hairpin on image left, gray-green worn linen jacket, ivory inner collar, deep teal crossed collar and brown strap, exact near-front three-quarter head orientation, same framing and facial scale, identical warm gray background and neutral diffused light. DO NOT redesign, change pose, change camera, add accessories or makeup, or introduce a different character. Change facial expression only: mild but clearly readable surprise, gently raised brows, slightly widened eyes, lips parted a little, no screaming or cartoon exaggeration. Maintain refined grounded semi-realistic Chinese wuxia art and natural facial musculature. One image only, no grid, no text, no watermark. Highest available native resolution, no upscaling.
```

WORRIED（输入 E01-NEUTRAL 原图）：

```text
Edit the supplied original neutral head-and-shoulders expression master of adult Liu Qinghe (RPG Next char_b A01 E01). Generate ONE independent native-resolution portrait. Keep exactly the SAME woman, face shape, nose, skin tone, eye color, hair strands, low black bun, wooden hairpin on image left, gray-green worn linen jacket, ivory inner collar, deep teal crossed collar and brown strap, exact near-front three-quarter head orientation, same framing and facial scale, identical warm gray background and neutral diffused light. DO NOT redesign, change pose, change camera, add accessories or makeup, or introduce a different character. Change facial expression only: thoughtful concern, inner brows drawn together and slightly lifted, attentive anxious eyes, gently pressed lips; distinct from anger and sadness, no tears. Maintain refined grounded semi-realistic Chinese wuxia art and natural facial musculature. One image only, no grid, no text, no watermark. Highest available native resolution, no upscaling.
```

D26.03 非正式候选交付完成，D26.04 头像/立绘小尺寸样板为下一计划阶段，不在本轮执行。正式 v22 及 575/575 工程基线不变；未重跑全量 JUnit（本次纯文档），F10.11D 集中玩家实机仍待定，不关闭 Issue，不启动第二章或 RC2。

## 11. D26.04 · 柳清禾游戏头像、立绘及静态 UI 尺寸样板（2026-12-26）

用户授权本阶段仅制作非正式候选：6 张头像、1 张立绘、静态对话预览并保留高清母稿，不接入正式游戏。基线 main `2b4531562a31718fde9804ee909cbff77aceede3`（Main #606 DOCS SUCCESS）；正式 v22 和 575/575 工程基线不变。

### 11.1 现有契约及转换规范

核查 [尺寸规范](art-resource-size-v01.md) 和 [E01B.02](obj-01-e01b-02-character-portraits.md) 及当前 StoryGame、StaticImageArt：逻辑视口 960×540，SAY 显式 portraitActor/expression，已知稳定角色 ID char_b；未指定或缺表情回退 NEUTRAL，未绑定保持原 UI。头像 256×256 PNG，实际 contain(44,45,64,64) 逻辑区域；有头像文字左边 x124，宽792，底板 rect(24,16,912,113+extra)，色 #172c30。独立人物立绘页 contain(368,104,224,336)，P/Esc 返回，不在对白直接绘制全身。运行时静态图片采样可由配置选 LINEAR/NEAREST，插画推荐后续对照 LINEAR；本轮未改配置或运行 GPU。1280×720 物理视口的头像约85.33×85.33，立绘约298.67×448；实际 DPI、字体与过滤待实机。

头像直接以 §10 六张独立 1254×1254 原始 PNG 等比 Lanczos 缩放为 256×256 8-bit RGBA，无裁切、无重新生成、保留统一中性底色（alpha 全255，头像是有意带底的方形候选，而非透明 cutout）。未将 UI 边框、文字或状态烘焙；透明头像另行评估，当前保持视觉一致性。源图 SMILE 对应已确认标准 ID HAPPY，文件名为 HAPPY，源图不改名或覆盖。其余 NEUTRAL/ANGRY/SAD/SURPRISED/WORRIED 同名；任何正式外置绑定另行授权，不由对白文本推断表情。ImageMagick 示例：

```bash
magick input.png -filter Lanczos -resize 256x256 -alpha set -define png:color-type=6 output.png
```

全身立绘：ChatGPT 图像生成（具体模型版本 UNKNOWN）以 A01 原始 PNG 参考编辑生成 I01 透明候选，独立保存原生 1024×1536 RGBA；不是逐像素抠图，有小幅细节变化，不替换原 A01。原图保留实际 alpha (0–254)。以 ImageMagick Lanczos 等比缩至496×744再居中扩展为512×768透明画布，预留边缘，导出 alpha 实测0–255，非零 alpha bbox (142,12,357,751)（右下为开区间），四周有透明边界，无裁切身体或拉伸。原稿与导出路径分开：

```bash
magick input.png -filter Lanczos -resize 496x744 -gravity center -background none -extent 512x768 -define png:color-type=6 output.png
```

实际生成提示词（仅 A01 原图输入，transparent_background=true）：

```text
Remove only the studio background and foot-contact shadow from the supplied original full-body A01 concept of Liu Qinghe (RPG Next char_b), producing ONE isolated full-length transparent PNG cutout, 2:3 vertical composition at the highest available native resolution. Preserve the exact original character identity, three-quarter pose, natural face, eye direction, practical dark hair low bun and simple wood hairpin, gray-green linen jacket, deep teal/ivory cross-collar, layered skirt, trousers, brown tied boots, brown crossbody healer pouch with herbs and bandage, both hands and all feet. Do not redesign or beautify; keep the same neutral diffuse illumination and material colors. No new weapons, accessories, effects, ground, shadow, frame, typography or checkerboard baked in. Preserve complete hair and shoes within safe transparent margins, actual alpha transparency around the silhouette and between arms/legs where visible. This is an isolated non-production candidate cutout derived from the A01 reference; do not claim it is pixel-identical. No other figures.
```

### 11.2 静态预览方法与后续验收

以用户提供的既有 Windows 桌面证据 `rpg-next-75ee1144d54f-20261225T101129684Z.zip` 中 launcher-desktop/build/desktop-evidence/desktop-spaces/exploration.png（1280×720；SHA-256 `223a6b25ad665b4877adea0f522b42f2e572f7312c57102c41b233cb04519da9`）作为原地图背景，Inkscape SVG 排版模拟上述实际底板/头像/文本位置及颜色，示例“别急，先让我看看伤势。”只用于样板，不属于正式剧本；另在1920×1210对照板展示独立立绘区域裁切示意和6个128px/64px头像。标注静态预览而非本次实机截图，不承诺与 GPU/字体/实际材质取样逐像素一致。实际对照板检查：人物身份辨识、发饰/配色一致，立绘头脚完整、透明区域与深底整体协调；64px 的悲伤和忧虑比较接近，细微情绪可读性需后续实际 GPU 及100%/200% DPI检查。绘制尺寸/布局/采样和头像是否改为透明均暂不冻结。背景为用户现有游戏截图，地图仍是旧临时美术，不是新地图或正式场景验收。正式资源分发授权和 ASSET-LICENSES.md 另核查。

### 11.3 文件清单与归档

ZIP 根目录 rpg-next-art/characters/char_b/，新增 illustrations/ 独立 I01 原始 cutout PNG 及 exports/D26.04/{portraits,illustrations,previews}/。D26.02 A01 源图和 D26.03 六份高清母稿仍独立保存，核对 SHA-256 与 §6/§10 一致，不重复打包、不覆盖。实际十份文件如下：

| 相对 char_b/ 路径 | 像素 | Bytes | SHA-256 |
| --- | ---: | ---: | --- |
| exports/D26.04/illustrations/char_b-A01-I01-512x768.png | 512×768 | 274870 | 4d1dec3edd629f54bbabe12d1e662c6a979fdb22daa31307336f24ba811e8840 |
| exports/D26.04/portraits/char_b-A01-E01-ANGRY-256.png | 256×256 | 100095 | b14a5a94be1de2612cf8aff20f63cdb97af8ab3fb0264570f0d51d5d3527e89d |
| exports/D26.04/portraits/char_b-A01-E01-HAPPY-256.png | 256×256 | 99718 | 1acb644057ffa1eddeb28598f247f084e3cb6eb9ae10778a308afdb5bb53765b |
| exports/D26.04/portraits/char_b-A01-E01-NEUTRAL-256.png | 256×256 | 100780 | 725e61a86a0c09a1f375adf583c91ee0bf7f44080839a36e3816d5bad597e2e1 |
| exports/D26.04/portraits/char_b-A01-E01-SAD-256.png | 256×256 | 99451 | 8c9fe9d4cf823199b0f6181dce99054a99668b1f86792ebc9dcd378fbc14c018 |
| exports/D26.04/portraits/char_b-A01-E01-SURPRISED-256.png | 256×256 | 100747 | da3957498d21ffa88d7f5184f173b52fb9f6619a20db992672464f025325e92a |
| exports/D26.04/portraits/char_b-A01-E01-WORRIED-256.png | 256×256 | 98597 | 30ce62a9e4378160ba6813c18242f5330ac512202a7b19c9d372b47f26805cca |
| exports/D26.04/previews/char_b-A01-D26.04-preview.png | 1920×1210 | 587563 | 699ca8043f2e37dadf57152f45d1fc7a59d5c9ec878869d59ca01beb835fad60 |
| exports/D26.04/previews/char_b-A01-dialogue-1280x720.png | 1280×720 | 138594 | 3c316e9eb8cc6abc2aef6df5fc7a50546dd3f76ac2f7072b2ded3fc33cad4a55 |
| illustrations/char_b-A01-I01-cutout-master.png | 1024×1536 | 1802187 | 0125228f176b11a682f74af53e2bd1cc486785a6658a0b34848e27fbe55df668 |

归档 `rpg-next-art-char_b-A01-D26.04.zip`（3405072 bytes，SHA-256 `7d0a9672f038f57470010f1196843e28f52cfa2c77b0eeced0a2fd00425c66db`），10 PNG 全部实际解码为 RGBA，ZIP CRC 正常，逐项数据与归档源字节一致；两张预览及 ZIP 已保存文件库。原始 A01 与 E01 不变；本轮未把任何 PNG/ZIP 提交 Git、未新增/替换正式 presentation.json、剧本、游戏资源或 Java/测试/CI/Ruleset。仅纯文档 CI 验证，原575/575工程基线未重跑。D26.04 非正式尺寸样板完成；下一计划 D26.05 四方向行走样板（待授权）；正式资源、F10.11D 玩家实机验收、第二章、RC2、反馈 Issue 保持原边界。

## 12. D26.04B · 半身多表情立绘及多人对白视觉方案（2026-12-26）

用户进一步确认：重要剧情对白不应限于 32×32/64×64 小头像，可展示较大的上半身人物立绘，同时出现 1–3 名参与者，当前发言者亮、其他人暗。此为视觉方向和候选规格，而非复制其他游戏界面。延续本项目暗黑武侠、独立美术素材库及通用外置资源思路。当前授权仅 D26.04B 美术样板与静态布局预览，插入 D26.05 行走动画之前；不修改引擎、正式剧本/资源、CI、Ruleset、Issue，不制作第二章或 RC2。旧头像对白与人物详情全身立绘保留。

| 用途 | 导出候选 | 边界 |
| --- | --- | --- |
| 小头像 | 256×256 | 保留日常对话/菜单，显示尺寸由 UI 决定 |
| 多表情半身对白立绘 | 512×768 RGBA，2:3 | 头顶/腰部构图；保留独立最高可用原生 PNG（目标 4096×6144，不承诺模型原生尺寸） |
| 全身立绘 | 512×768 RGBA | 继续用于人物详情，不作半身对白替代 |
| 地图行走 | 32×64/帧候选 | D26.05 不在本轮开展 |

六种表情 NEUTRAL/HAPPY/ANGRY/SAD/SURPRISED/WORRIED；HAPPY 对应原 E01 SMILE，保持已确认稳定 ID、A01 衣装、木簪、发型、灰青/旧白/深青、肩带、脸部身份与统一镜头。先生成半身 H01-NEUTRAL 独立透明候选，其他表情使用 H01-NEUTRAL 和 E01 同情绪母稿作参考，禁止重新设计服装或身份；可能有小幅 AI 生成差异，记录实际输出。每张保留真实原生分辨率和 alpha，单独等比导出 512×768，不覆盖 A01/E01/I01。素材路径 rpg-next-art/characters/char_b/half-body/ 与 exports/D26.04B/。

### 12.1 单人/双人/三人布局及发言状态（静态验证）

沿用既有 960×540 逻辑画布，候选预览 1280×720；使用当前用户实机地图证据作静态背景，人物立绘向对白框上方延伸、眉眼不被对话框遮挡，保留地图上下文。单人置左侧（给地图留空间）；双人左右；三人左/中/右，尽量不遮挡彼此面部。底部文本、说话者姓名及继续提示始终清晰，普通对白没有半身立绘仍使用既有小头像或无头像。当前发言者 RGB 亮度 100%，其他候选 45%，alpha 不变，姓名色/发言标识可辅助区分；亮度在渲染时控制，不重复导出亮暗资源。过渡 0.15–0.25 秒为未来候选，不在静态图声称已实现。人物中途进入/退出及表情切换为后续能力，不改变事件、剧情条件、选择与存档。静态验收包括：构图、脸部可见、层级、亮暗区分及文本对比度。其他人物仅匿名临时视觉占位，避免提前确定沈舟或许砚正式造型；示例对白非正式剧本。

后续 F10.12 多人立绘对白演出机制仅作为待规划候选（需授权后复核与现有 SAY/portraitActor/expression 及外置 presentation 的复用方式），不预设新脚本语言或变更存档，不改变普通对白，不在本轮加入引擎。实际窗口、GPU、切换过渡、剧情控制及正式美术验收全都待验证。

## 13. D26.04B · 半身表情与对白静态候选交付（2026-12-26）

§12 方案 [PR #199](https://github.com/valuetodays/rpg-next/pull/199) 已合并；main `177da8691ccdb383c2bda148e96c67724290b976`，PR CI #609 / Main CI #610 DOCS SUCCESS，实际 audit ZIP CRC 正常、errors=[]、required build success，Windows FULL 按既有 DOCS 策略未运行。先正式记录方案再生成样板。

### 13.1 实际生成与预览

以 §8 A01 和 §10 E01-NEUTRAL 为原始参考先生成 H01-NEUTRAL；其余五份使用该 H01 与各 E01 同情绪图（SMILE→HAPPY）逐份编辑生成。原生六份 PNG 均 1024×1536 RGBA；保留原始字节，未达到 4096×6144 原生目标、不插值冒充。每张单独等比缩放 512×768 RGBA。A01/E01/I01 不覆盖。两份匿名成人江湖人物甲/乙均独立生成透明占位，不属于任何正式角色。实际表情与衣装、发饰、构图比较一致但并非像素相同；愤怒和忧虑均有皱眉，未来仍需检查快切辨识与边缘 alpha。最大 alpha 实测至少 245/255，非宣称完全不透明；PNG 解码、尺寸及包含零 alpha 校验通过。

以 §11.2 同一用户既有 exploration.png（SHA-256 `223a6b25ad665b4877adea0f522b42f2e572f7312c57102c41b233cb04519da9`）作为底图，Inkscape 静态排版，1280×720、人物区域 390×585，面部均在对白框上方；单人左；双人左右；三人左中右，额外三人切换对照，只有当前发言者 100% RGB，其他 45% RGB（alpha 不变），固定位置。发言/聆听标识仅为辅助候选而非强制 UI，45% 对深色服装偏暗待实机微调。示例文本/临时人物非正式剧本或沈舟、许砚造型。底图使用暂时地图美术，HUD 在静态预览部分被标签覆盖，非正式 UI 规定。3840×2160 对照页是组合排版、非原生4K单图。实际人工检查四张预览与对照页，文字可读、头部可见、状态明确；未测试真实 GPU、DPI、动态过渡、事件功能、低分辨率及 UI 性能。

### 13.2 归档清单

根目录 `rpg-next-art/characters/char_b/`；H01 原稿 `half-body/`，派生物及预览 `exports/D26.04B/`（匿名两图在 preview-only/）。共 19 PNG + README.txt + manifest.json，ZIP CRC 正常、逐项字节一致、源图哈希校验通过。

| 相对 char_b/ 路径 | 像素 | Bytes | SHA-256 |
| --- | ---: | ---: | --- |
| exports/D26.04B/char_b-A01-H01-ANGRY-512x768.png | 512×768 | 447284 | 42c0408526d45b032562d052c99b8f20078f2b3076c65a1b4925bae2cf3eb259 |
| exports/D26.04B/char_b-A01-H01-HAPPY-512x768.png | 512×768 | 445846 | c918f809f49624a85f7762148386f14a873cd0e4abca7655927ad5b9e07630a5 |
| exports/D26.04B/char_b-A01-H01-NEUTRAL-512x768.png | 512×768 | 440272 | 7438e54a5d1ab9759a2666e193d141acf9f798d6f9f7b65a1926a9da316015d4 |
| exports/D26.04B/char_b-A01-H01-SAD-512x768.png | 512×768 | 443321 | f46f57113af84a7360e6e595aa5cd95cb70e480d129035402b72c29a5506e0ac |
| exports/D26.04B/char_b-A01-H01-SURPRISED-512x768.png | 512×768 | 445195 | 33d2460cec932264faed06744283c37abd982b8e4f676e17e54f24bd171517d1 |
| exports/D26.04B/char_b-A01-H01-WORRIED-512x768.png | 512×768 | 440902 | 8845930630a3024e15fc87385b96a802284847c8431126c55e7a316c354cc7f6 |
| exports/D26.04B/char_b-A01-H01-expression-board-3840x2160.png | 3840×2160 | 3531610 | 3e482ec75d4e2f30fed8c8632f5923ac9a275408ccc7013a89d93ea6ec494798 |
| exports/D26.04B/char_b-A01-dialogue-dual-1280x720.png | 1280×720 | 545063 | ae6fea01b27ca791a00a179f35092ca020fa30234745c1d3c7c363ac5d351933 |
| exports/D26.04B/char_b-A01-dialogue-single-1280x720.png | 1280×720 | 400422 | 9354f75a86c7adebb4ff54f209b7d350b52d662e576c96af6ee15f1effaff3e3 |
| exports/D26.04B/char_b-A01-dialogue-triple-1280x720.png | 1280×720 | 684429 | f88fe89a0d5fa85c7baeaeafe0a60b453da1403e70d2e7b3ad755cb6dc42903b |
| exports/D26.04B/char_b-A01-dialogue-triple-switch-1280x720.png | 1280×720 | 684468 | 14f47b2628040445062e8fd6908d4f2e82c2dbd37f5a44018f0c6cfc34514966 |
| exports/D26.04B/preview-only/P1-placeholder.png | 1024×1536 | 2286235 | fe6558831343ca2c0adb92cb46e03cf823f019f8cc57ae889adcc2288b17011a |
| exports/D26.04B/preview-only/P2-placeholder.png | 1024×1536 | 2591073 | 3c0f4f11e2fe96b7d63b77a64b724b6366dffc7822023e13bff3011d223eadc3 |
| half-body/char_b-A01-H01-ANGRY-master.png | 1024×1536 | 2443248 | 29b2f58edd4959f41b8620a1e38f310ca3ee1ecf517e597fc1427d29783e5024 |
| half-body/char_b-A01-H01-HAPPY-master.png | 1024×1536 | 2468415 | 9985af83682821832b4258c7a45dc2d1f0c5a191890ec93f393e4c14a37b3345 |
| half-body/char_b-A01-H01-NEUTRAL-master.png | 1024×1536 | 2477361 | ec94881e7510cd0ab315bc7d52c3650bce5347de98c60cf7a4dba047455b5eee |
| half-body/char_b-A01-H01-SAD-master.png | 1024×1536 | 2475887 | d7534c6e281f74754983b586376e35a851734a4cce5cd6f33a1d94a0e7042df6 |
| half-body/char_b-A01-H01-SURPRISED-master.png | 1024×1536 | 2445753 | 029f19e3a08826b229f6f242dbfae39d0dc52af74111764222c5680b306d3aad |
| half-body/char_b-A01-H01-WORRIED-master.png | 1024×1536 | 2425942 | 238013777cf18b90d03f02a6344040133cc1b20d33212bcc78f4448c23727928 |

ZIP `rpg-next-art-char_b-A01-D26.04B.zip`（27961138 bytes，SHA-256 `73092037c3cd12ca10a80a333b18d4203e527cf5d254273d074655c005471dcb`）及五张预览均已保存用户文件库；PNG 原图也独立生成。无需将 ZIP/PNG 提交至游戏仓库。

### 13.3 实际生成提示词

#### NEUTRAL

```text
Create an ORIGINAL RPG Next dark wuxia dialogue character cutout, Liu Qinghe (adult woman), using first reference for exactly her established character design, hair, muted gray-green linen layered robe, deep teal/old ivory cross collar, brown herbal pouch strap, second reference for face. Neutral calm expression. A single waist-up / upper-body illustration from top of head down through hips, both shoulders and arms fully inside frame, relaxed arms, facing slightly toward viewer's right, face visible 3/4 nearly frontal. 2:3 vertical composition, head at 10% of frame, ample 6% side margins, bottom cut at hips. Natural painterly semi-realistic game illustration, muted colors, subtle directional soft light, dark wuxia not glamour, no modern fashion, no halo, no text, no border, no props beyond established robe and pouch. Transparent background actual alpha. No other characters. Keep identity and clothing consistent with references. Highest native resolution available.
```

#### HAPPY

```text
Edit the FIRST reference (neutral upper-body cutout for RPG Next, Liu Qinghe). Change only facial expression to gentle restrained smile, soft attentive eyes, lips slightly upturned, as in SECOND facial reference. Preserve exact identity, angle, hair bun and wooden pin, garment construction, weathered gray-green linen, ivory and deep teal layers, brown belt/strap and herb bag, identical relaxed arms, placement, crop, scale and lighting. Keep top of head and side margins and waist-to-hip crop consistent with FIRST reference, 2:3 vertical. Actual transparent alpha background, clean silhouette. Do not add stage, background, text, framing, extra character, glamour, new accessories. Original game asset candidate at highest native resolution.
```

#### ANGRY

```text
Edit the FIRST reference (neutral upper-body cutout for RPG Next, Liu Qinghe). Change only facial expression to controlled anger, furrowed brow, firm lips, focused stare, not shouting, as in SECOND facial reference. Preserve exact identity, angle, hair bun and wooden pin, garment construction, weathered gray-green linen, ivory and deep teal layers, brown belt/strap and herb bag, identical relaxed arms, placement, crop, scale and lighting. Keep top of head and side margins and waist-to-hip crop consistent with FIRST reference, 2:3 vertical. Actual transparent alpha background, clean silhouette. Do not add stage, background, text, framing, extra character, glamour, new accessories. Original game asset candidate at highest native resolution.
```

#### SAD

```text
Edit the FIRST reference (neutral upper-body cutout for RPG Next, Liu Qinghe). Change only facial expression to quiet sorrow, slight downward gaze, sorrowful eyes, restrained lips, no tears, as in SECOND facial reference. Preserve exact identity, angle, hair bun and wooden pin, garment construction, weathered gray-green linen, ivory and deep teal layers, brown belt/strap and herb bag, identical relaxed arms, placement, crop, scale and lighting. Keep top of head and side margins and waist-to-hip crop consistent with FIRST reference, 2:3 vertical. Actual transparent alpha background, clean silhouette. Do not add stage, background, text, framing, extra character, glamour, new accessories. Original game asset candidate at highest native resolution.
```

#### SURPRISED

```text
Edit the FIRST reference (neutral upper-body cutout for RPG Next, Liu Qinghe). Change only facial expression to quiet surprise, slightly widened eyes, lifted brows and barely parted lips, as in SECOND facial reference. Preserve exact identity, angle, hair bun and wooden pin, garment construction, weathered gray-green linen, ivory and deep teal layers, brown belt/strap and herb bag, identical relaxed arms, placement, crop, scale and lighting. Keep top of head and side margins and waist-to-hip crop consistent with FIRST reference, 2:3 vertical. Actual transparent alpha background, clean silhouette. Do not add stage, background, text, framing, extra character, glamour, new accessories. Original game asset candidate at highest native resolution.
```

#### WORRIED

```text
Edit the FIRST reference (neutral upper-body cutout for RPG Next, Liu Qinghe). Change only facial expression to thoughtful worry, slightly knitted brow and concerned eyes, subtle tension, as in SECOND facial reference. Preserve exact identity, angle, hair bun and wooden pin, garment construction, weathered gray-green linen, ivory and deep teal layers, brown belt/strap and herb bag, identical relaxed arms, placement, crop, scale and lighting. Keep top of head and side margins and waist-to-hip crop consistent with FIRST reference, 2:3 vertical. Actual transparent alpha background, clean silhouette. Do not add stage, background, text, framing, extra character, glamour, new accessories. Original game asset candidate at highest native resolution.
```

#### P1

```text
Anonymous adult male dark wuxia traveler, roughly 30, tied-up black hair, simple dark brown and slate hemp robe, angled towards viewer left, nondescript face, reserved expression. Original generic TEMPORARY visual placeholder, no named identity, not a final character design. Semi-realistic muted painterly dark wuxia game cutout. One upper-body figure from head down to hips, both shoulders visible, arms relaxed, 2:3 vertical full-bleed transparent alpha background, no scene, no text, no weapon, no border, natural low-key lighting, clean silhouette. Highest native resolution available.
```

#### P2

```text
Anonymous adult male older dark wuxia villager, roughly 60, gray beard, dark earth-toned cloth cap and worn olive-brown robe, facing slightly left, nondescript face, serious expression. Original generic TEMPORARY visual placeholder, no named identity, not a final character design. Semi-realistic muted painterly dark wuxia game cutout. One upper-body figure from head down to hips, both shoulders visible, arms relaxed, 2:3 vertical full-bleed transparent alpha background, no scene, no text, no weapon, no border, natural low-key lighting, clean silhouette. Highest native resolution available.
```


仅文档交付，无 Java、运行时资源/manifest、正式剧情、存档、测试、CI/Ruleset、Issue 修改；正式 v22 与最近 FULL 575/575 基线不变，本轮 DOCS 不重跑 XML。D26.04B 美术样板已交付待评审；D26.05 行走候选下一步待用户授权，F10.12 引擎机制、F10.11D 玩家实机、正式美术、第二章及 RC2 仍未启动。

## 14. D26.05 · 柳清禾四方向行走动画候选（2026-12-26）

用户授权制作独立美术候选，基线 main `99ceff2fe055ba5af438708b3e7cc45225400035`、Main CI #612 success、正式 v22、最近 FULL 575/575。重新核对 A01、T01 原始 PNG 的 SHA-256 与 §8 完全一致；没有改动既有母稿。工具：ChatGPT 图像生成（具体模型版本 UNKNOWN）。W01 首稿、W02 修正稿分别保留原生 1086×1448 PNG；不是 8K 原稿，不作插值冒充原生。W02 在 W01 参考上纠正正/背面同腿重复；正式资源尚未批准。

### 14.1 契约和加工

实际核查 ActorSpriteAssets.Grid.frame、ActorSpriteArt 和 StoryArtPlan.walkFrame：三列四行、DOWN/LEFT/RIGHT/UP，列 0 静止、1/2 步态；行走进度四段 1/0/2/0，静止 0；NEAREST 采样；RGBA PNG，单帧 32×64、图集 96×256、逻辑 1×2 Tile，脚锚底中心 (16,63)。未来绑定 char_b，不增加永久 ID。当前未调用引擎或改配置。

W02 以 A01/T01→W01→W02 的参考链生成；使用 ImageMagick alpha 40% 阈值、8 邻域连通组件提取 12 个独立主体 bounding boxes（每个 >10000 像素），按 y 分四行、各行 x 排序。统一等比缩放 17.6470588%（max 340px 高及 166px 宽，目标不超过 60px 高/30px 宽），Lanczos 后 alpha 45% 二值化，居中贴底，向上 1px 留透明边。输出为 RGBA 32×64 白边为零、无文字/网格/影子，保留每帧独立文件；不对已确认原稿做覆盖。统一比例仍是设计候选，未进行逐像素人工重绘。12 帧均非空、alpha 范围 0–255、最大底边 bbox y=63（开区间）且有四周透明像素，实测 bbox 顶部 y=3–5、左右边缘不越界；图集逐像素切片与独立帧相等，每方向三帧字节互异。GIF 4 帧按 1/0/2/0、每帧 160ms 循环、4× nearest 放大，另有四方向并列 512×256 GIF；GIF 底色为预览用，不属于 RGBA 游戏图集。

地图预览使用用户既有 exploration.png（1280×720，SHA-256 `223a6b25ad665b4877adea0f522b42f2e572f7312c57102c41b233cb04519da9`），四方向静止帧按实际 960×540→1280×720 比例约43×85 像素，将四个同角色候选临时并排叠加至空地，非游戏内出现四名柳清禾、非本轮实际运行截图。未改旧背景、游戏地图或剧情。

### 14.2 样板检查及剩余限制

- W01 首稿正/背两步过于相似；W02 正/背脚步左右可区分，三列位置不跳格。低发髻、木簪、灰青/旧白/深青层叠衣摆、褐药囊与绑腿保留辨识锚点，与 A01 基本协调；并非逐像素身份或服装一致。
- 侧面步帧近/远腿及手臂的交替仍偏弱，且两侧均可见药囊、实际佩戴侧需要正式绘制前核对；不得宣称步态最终验收。低分辨率缩放后发饰/面部细节有限，侧面细窄，对旧占位地图人物显得更精细、更修长。地图美术本身仍临时，未来 D26.08 统一人物与地图风格、光照和比例。当前 32×64 是可用样板规格，未冻结；若后续对比需更清晰，考虑已规划的 64×128 源帧而不改变逻辑显示尺寸。
- 实际解码/尺寸/透明度/边界/帧字节及 ZIP CRC、归档逐项字节一致通过；GIF 4 帧解码和 160ms 间隔通过。地图、放大图及每帧姿态已静态视觉检查；真实 GPU/DPI、动作运动中重心、速度/步幅对应及玩家体验未测试。候选交付不等于正式艺术验收。

### 14.3 归档清单

根目录 `rpg-next-art/characters/char_b/`；原稿 `walk/`，导出 `exports/D26.05/`。24 个文件包括 2 原稿、1 atlas、12 PNG 独立帧、5 GIF、2 PNG 预览、README.txt、manifest.json。ZIP `rpg-next-art-char_b-A01-D26.05.zip`，2351705 bytes，SHA-256 `26a08c29bb24a68948ff44da834fdc9de5c4faf7987043ee0e193f9624ab53d8`，已保存用户文件库；同批 GIF 总览、地图图、4×图集预览独立保存。原稿不重复覆盖。文件清单如下：

| 相对 char_b/ 路径 | 尺寸/格式 | Bytes | SHA-256 |
| --- | --- | ---: | --- |
| exports/D26.05/README.txt | TXT | 949 | 7a701ab2fd4c6e4a2a9ff0e261494c09e6d0e78a46673fbc0ec33579a1bc4f28 |
| exports/D26.05/char_b-A01-W02-96x256.png | 96×256 | 32749 | 6643b38dab6e5b7b60986d984a485d67d7cf4f743f83d78f11844a4107ff1738 |
| exports/D26.05/frames/char_b-A01-W02-DOWN-0.png | 32×64 | 3249 | bbaa1e7049d20af9e4896d96e048c3641c8b5563fc8b6f0aabab625cbaf597a2 |
| exports/D26.05/frames/char_b-A01-W02-DOWN-1.png | 32×64 | 3214 | c9b71e0a4d480708365f4d217399e6312c1350ac5d0c71a871d8c6cd052baae5 |
| exports/D26.05/frames/char_b-A01-W02-DOWN-2.png | 32×64 | 3289 | f520de84074fd77a502a8d9eddde5dc24051f62241dbfb583ef1059268c2ea25 |
| exports/D26.05/frames/char_b-A01-W02-LEFT-0.png | 32×64 | 2601 | a98215b875f864bc4ae7694f408df3cc7db590f41740e69ec6ab33b98244dab2 |
| exports/D26.05/frames/char_b-A01-W02-LEFT-1.png | 32×64 | 3284 | eb2fa839e4794e57c142e620c3496a8a1cd8add197c4b974e3d47f55dba739ee |
| exports/D26.05/frames/char_b-A01-W02-LEFT-2.png | 32×64 | 3178 | 3d7e2a2a21f4e12cc2d39a863d4213ec65bec7fe5ab925455123ff9b4e0f8b50 |
| exports/D26.05/frames/char_b-A01-W02-RIGHT-0.png | 32×64 | 2585 | c1cf4eac41d51a3b3685ae015407506988784dcc9ace33ae0f41893c3c2c0dbe |
| exports/D26.05/frames/char_b-A01-W02-RIGHT-1.png | 32×64 | 3327 | e147d5cbc9f097f58fede3b208fece3bf6c6bc3970017b6621f98525b1004ae6 |
| exports/D26.05/frames/char_b-A01-W02-RIGHT-2.png | 32×64 | 3181 | 85684088ee3fc58730f7e34fdcb8aeadfa621cb343656a2396cbfeaf8f7adb37 |
| exports/D26.05/frames/char_b-A01-W02-UP-0.png | 32×64 | 3168 | 4dba4be8cdd6d5fea2fb7fbc6458a9730320adfaf66a6ecc57f82f11c57e8d50 |
| exports/D26.05/frames/char_b-A01-W02-UP-1.png | 32×64 | 3192 | f6b8d253f33f277a568620ca61639d2b534de153af5c27015572d39ded505870 |
| exports/D26.05/frames/char_b-A01-W02-UP-2.png | 32×64 | 3235 | c12038d76e963cf57aae518dbbaa2f54fa533a2463a04c7a40bb7685a513d743 |
| exports/D26.05/previews/char_b-A01-W02-DOWN.gif | 128×256 / 4 帧 | 29896 | 0dae159cce8a48eb624d4ec36ba22a09033e4ca7706c9c1486d19be8a8a91b18 |
| exports/D26.05/previews/char_b-A01-W02-LEFT.gif | 128×256 / 4 帧 | 26234 | 42132f999f45c352cff27baf2bcdeb3a4729aaa500217ac9e4b48ec234d5234e |
| exports/D26.05/previews/char_b-A01-W02-RIGHT.gif | 128×256 / 4 帧 | 25811 | 2730130893aaadb13ac52222a1d962e9f5a6a2ccbb5cef40e20f909ddae25554 |
| exports/D26.05/previews/char_b-A01-W02-UP.gif | 128×256 / 4 帧 | 29948 | ad18561810d9e94df59cdb630fa1f72d3fcb3384bd0418f86eddaaf197dc62c4 |
| exports/D26.05/previews/char_b-A01-W02-atlas-4x.png | 384×1024 | 46109 | 08ddc767c26eaee9f129cc909bbac407bcd20f7cd5bf00a462db664f1741923b |
| exports/D26.05/previews/char_b-A01-W02-map-1280x720.png | 1280×720 | 168498 | 148bfa5d56b953fcc643816cf17f8077767d43a0cd4acd120bfec1be6369b5a3 |
| exports/D26.05/previews/char_b-A01-W02-walk-loop.gif | 512×256 / 4 帧 | 103244 | 75757cc21098b64b3c595bb014ebe0884be57041bbc7117ce6064a1ff4677cab |
| walk/char_b-A01-W01-master.png | 1086×1448 | 974241 | a01e0302279cfa98156f4d1d10c79c883e652d7ebff6140de2ec7a1f41557a7c |
| walk/char_b-A01-W02-master.png | 1086×1448 | 985175 | 91abc754e53939b2201eda3b49aeacfb5da03939126cc99120d6b51a7486ab45 |
| exports/D26.05/manifest.json | JSON | 5818 | 238ccf1c38b635dbf71a0a5cc3bb680bc492a92bbb4603ae35d10799da487b22 |

### 14.4 实际生成提示词

W01（输入 A01、T01 原稿）：

```text
Using the two supplied ORIGINAL RPG Next Liu Qinghe A01 concept and turnaround references, generate a high-native-resolution game pixel-art WALK CYCLE MASTER sheet, not a new character. EXACTLY 12 isolated full-body sprites in a clearly regular 3 columns × 4 rows grid, generous transparent separation around every sprite, no overlapping, no lines, no text, no numbering, no floor, no shadow. Equal cell sizes, each sprite aligned center, full body head and boots visible, same size across all 12. Portrait-oriented canvas if possible. Rows TOP to BOTTOM: DOWN (front facing camera), LEFT (true profile facing screen left), RIGHT (true profile facing screen right), UP (back facing camera). Each row columns LEFT to RIGHT: neutral idle both feet near each other, walking left-foot-forward with opposite arm swing, walking right-foot-forward with opposite arm swing. Make the two gait extremes genuinely distinct, modest practical steps, coherent clothing sway, locked body scale and pelvis without exaggerated bobbing. Fine hand-crafted 16-bit style pixel clusters, readable at 32x64 per frame, compact naturalized head slightly enlarged for small sprite readability, approximately 5-6 heads tall, near-orthographic game map view, no painterly blur. Faithfully preserve low black bun with unadorned wooden hairpin, muted gray-green short linen outer robe, dark teal cross collar and ivory inner collar, asymmetrical layered skirts, dark charcoal trousers, brown wrapped boots, brown crossbody herbal satchel on her anatomical right hip with strap over opposite shoulder (the frontal view's left side, back view's right side). Render left and right separately with correct satchel visibility, no mirroring. Quiet grounded Chinese dark wuxia aesthetic; natural muted palette, readable silhouette, no weapon, no new accessories. True transparent alpha outside figures. This is a non-production high-resolution sprite design master to later isolate and resample into a 96x256 atlas. Highest available native resolution.
```

W02（输入 W01 原稿）：

```text
Edit the supplied 12-frame transparent pixel-art master of Liu Qinghe. Keep the EXACT design, grid, dimensions, 12 sprites, scale, background transparent and row direction order exactly. Critical correction: in rows 1 (front) and 4 (back), column 2 and column 3 MUST be visibly opposite footsteps — column 2 has the screen-right boot forward, column 3 MUST have the screen-left boot forward. Keep the other boot clearly behind; swap the arm swing too. DO NOT mirror the torso, clothing or satchel; the satchel remains on the same anatomical hip and strap crosses the same way. In rows 2 (left profile) and 3 (right profile), clearly alternate which near/far leg and arm lead between columns 2 and 3; the front and back boots should trade occlusion and near/far lighting. Preserve existing idle column exactly as possible. No labels, no extra figures, no shadow, pixel art. Each sprite entirely within its own equal-sized cell, aligned with prior layout. Return one full sheet on genuine transparent alpha background, not a new design.
```

仅本次 D26.05 非正式候选交付；不改引擎、正式资源、剧情、存档、CI/Ruleset 或 Issue，不提交 PNG/GIF/ZIP；最近 FULL 575/575 基线未重跑。D26.06 战斗姿态样板下一阶段待授权，本轮不启动；D26.07/08、F10.12、F10.11D、第二章和 RC2 维持原边界。

## 15. D26.06 · 柳清禾战斗姿态及动作候选 B01（2026-12-26）

用户授权继续完成单人物战斗动作样板，不接入正式游戏。核查 main `b0ac763b5107f969f46c66e8a487a5a3ed3e6feb`（PR #201，Main CI #614 DOCS SUCCESS）；正式 v22、最近 FULL 575/575 不变。实际核对 A01 概念与 W02 原始 PNG SHA-256 分别为 `7a9f9c397af75d905c5b80a0c5a75bf91365624dac18455c52227d4245c8b74b`、`91abc754e53939b2201eda3b49aeacfb5da03939126cc99120d6b51a7486ab45`，与旧记录一致。

### 15.1 现有契约、样板规格与范围

复核 BattleActorAssets/BattleActorArt、BattlePresentationPlan、StoryGame 战斗面板、BattleActorAssetsTest。现有独立 battleActors 以永久 ID char_b 绑定；支持 IDLE/ATTACK/CAST/HIT/GUARD/DOWN/ITEM/ESCAPE，1–64 帧/clip，1–5000ms/帧，drawSize 各边 1–512、anchor 从右向素材左下角量度，PNG 必须有 alpha 且正式接入时在 manifest.assets 声明；NEAREST 采样，非循环最后帧保持，缺失动作使用现有地图表现回退。状态由已结算结果与播放阶段决定，图像不参与命中/伤害/回合；左向使用 flipX 和 anchorX=drawWidth-anchorX。

B01 保持柳清禾 A01/W02 角色身份、衣装、发髻、木簪、药囊；统一右向 3/4 侧面。仅制作 5 类最小样板，不画武器、武学光效、受伤血迹、治疗特效或额外人物；普通攻击单掌为通用无武器占位，不确定正式武器、技能或装备表现。CAST 双掌为通用施术姿态，而非回春术专用效果。GUARD、ITEM、ESCAPE 不在本批，仍非完整战斗正式资源。使用当前默认 windup 320ms/recovery 400ms 作预览时序参考；特殊技能 profile 不作修改，实际动画可能被截断/末帧保持，后续独立接入实验需验证。

| 动作 | 资源帧 | 时长候选（ms） | 循环 | 形态 |
| --- | ---: | --- | --- | --- |
| IDLE | 2 | 360,360 | true | 轻微待机 |
| ATTACK | 3 | 320,120,280 | false | 蓄势、单掌推出、收式 |
| CAST | 3 | 320,160,240 | false | 聚手、双掌推出、收式 |
| HIT | 2 | 160,240 | false | 后仰、恢复 |
| DOWN | 1 | 1000（末帧保持） | false | 侧卧蜷缩 |

原生 B01 1086×1448 RGBA PNG 单独保留；未承诺原生 8K，不插值冒充。实际 ImageMagick alpha 40% 阈值连通组件（8 邻域）识别 11 个主体，逐个裁切，所有帧共同缩放 60/260=23.076923%（Lanczos 后 alpha 45% 二值化），不拉伸。站立帧以底部约24原始像素的脚部 alpha 左右边界中心估算 ground-support midpoint，统一落位于 x32；倒地按身体中心 x32，所有最底部 bbox y=94（开区间），留两行透明。具体 crop-plan.tsv 记录原始 bbox 与输出 x 偏移；脚锚为近似值，不表示真实步态或严格骨骼控制。11 独立 64×96 RGBA，图集 192×384，下图最后一格空白：

```text
IDLE-0    IDLE-1    ATTACK-0
ATTACK-1  ATTACK-2  CAST-0
CAST-1    CAST-2    HIT-0
HIT-1     DOWN-0    EMPTY
```

建议仍先保留 64×96 源帧；实际当前 StoryGame 面板 390×67，输入脚点 x+31+lunge/y-42，文本 x+61，lunge 可达 ±12。为不让 64×96 逻辑角色覆盖相邻面板或文字，本批提出保守 drawSize [36,54]、anchor [18,1]（源图约 [32,2]；底左坐标），右向和左向翻转静态比例示意 1280×720，采用原有面板色和逻辑尺寸但独立构图，非实际运行截图。与现有占位角色相比新图精细但显示偏小，未来调整战斗演出布局再评估更大尺寸；不在 D26.06 改 UI。presentation-candidate.json 为 format=1 / battleActors 的非接入示例，路径 actors/char_b-A01-B01-192x384.png 仅假定候选包内路径，不是实际游戏路径；未来需注册 manifest.assets 并执行真实包加载/GPU/旧档实验，无须修改当前资源。

### 15.2 实际验证与限制

- 11 PNG 独立帧均 64×96 RGBA，alpha min=0/max=255，四边透明，bbox x 范围 [2,62] 以内（个别更窄），顶 y16–21（站姿）、y66（倒地），底 y94；空白格全透明，11 图字节互异， atlas 切片逐像素等于独立帧；示例 clip 坐标、尺寸、时长和 loop 与现有契约逐项检查，未调用 Java loader。
- 5 GIF 以原帧 4× nearest 放大，单动作额外 IDLE 收尾仅供预览；DOWN 静态姿态在总览最后展示。总览 GIF 11 帧依序展示 5 类动作，不表示真实战斗指令序列，实际 GIF 时长均解码核查；所有 GIF 的底色仅预览用。
- 视觉静态检查：单/双掌动作、受击后仰及倒地轮廓可区分，身份与 W02 基本一致；待机变化偏小，攻击在小面板中细节减少，手形及收式仍待实机；左向镜像会翻转非对称药囊/衣装，未另做左向原图，若后续实机显著违和再单独规划，不声称完全一致。
- PNG/GIF 解码、尺寸、透明度、独立帧切片、候选 clip 参数、ZIP CRC 与逐项字节一致均通过。未接入正式包或实际运行引擎，GPU/DPI/战斗回放连贯性、时序表现、玩家体验未验收；武器装备覆盖、技能专属动作、武学特效、角色最终造型待后续。

### 15.3 归档清单

根目录 `rpg-next-art/characters/char_b/`；原稿 battle/；其余 exports/D26.06/。24 文件：1 原稿、11 独立帧、1 图集、5 GIF、2 PNG 预览、README、crop-plan、候选 JSON、manifest。ZIP `rpg-next-art-char_b-A01-D26.06.zip`，1710265 bytes，SHA-256 `d2e3ace39d2190dacd6ebe183bb08fc4f0e0299891a28e6d8ebd105f885d6c4c`，已保存用户文件库（动作总览 GIF、图集放大及面板比例预览另存）；CRC 正常、24 文件逐项与源字节一致。

| 相对 char_b/ 路径 | 尺寸/格式 | Bytes | SHA-256 |
| --- | --- | ---: | --- |
| battle/char_b-A01-B01-master.png | 1086×1448 | 1130063 | c150a4ace4b725171d49782d30af90ce21e113025ddd0d557770c49f989c276d |
| exports/D26.06/README.txt | TXT | 1540 | 92e9438f3ddfed7449536f4f2588e5b8dc8db046285baefc290fa4eeae930c09 |
| exports/D26.06/char_b-A01-B01-192x384.png | 192×384 | 56031 | 8eebbcfd341cf3d30afb9bbb0e4940cfd183f9001c84529391b460e84009e878 |
| exports/D26.06/crop-plan.tsv | TSV | 285 | 7b295bb8fb8b41fbf47dc309ce383b50e64488d6babe912dac2a8dbf4482cc5d |
| exports/D26.06/frames/char_b-A01-B01-ATTACK-0.png | 64×96 | 5812 | 35d67afdaf475cb4bd331632bb2a703cd460241264a4b95bb2d645b32e3f3df5 |
| exports/D26.06/frames/char_b-A01-B01-ATTACK-1.png | 64×96 | 5815 | 0295cb6adf4efef37defb2a10722f9ff24f9ae825421de3e1321d43e7c238c43 |
| exports/D26.06/frames/char_b-A01-B01-ATTACK-2.png | 64×96 | 5612 | fc0423ee0b6631ea00e08966e9f83bbf1f4ecbd411bf317b1e9c107542f38dfb |
| exports/D26.06/frames/char_b-A01-B01-CAST-0.png | 64×96 | 5231 | d14d8a2dd9cc386d90df34bf05875244a4f97c87137b019c5325714975c4f74c |
| exports/D26.06/frames/char_b-A01-B01-CAST-1.png | 64×96 | 5510 | 59558e3dc811a31294c9c44c3a5591766de1133db4c43f799aae76a9199ec55b |
| exports/D26.06/frames/char_b-A01-B01-CAST-2.png | 64×96 | 5574 | 353f948b2542a700caf75653d7c54b4c0da3bf2e1c7ec6e702ad183ea761b3da |
| exports/D26.06/frames/char_b-A01-B01-DOWN-0.png | 64×96 | 3963 | e3b94b6292af4b74b5dec82ebdc2e357617e6837173dc84795e754cb112d62b1 |
| exports/D26.06/frames/char_b-A01-B01-HIT-0.png | 64×96 | 5583 | 04f53b833074051ff5b09a5bc1c3839c69b930f27e3e76c045ff074512f49dc4 |
| exports/D26.06/frames/char_b-A01-B01-HIT-1.png | 64×96 | 5854 | 71c9a3dc067475c7d8150d3ea06879657ebf1ebb6a85e5a3a93e239185ea03c2 |
| exports/D26.06/frames/char_b-A01-B01-IDLE-0.png | 64×96 | 5469 | 9a8bb02e869581b45484a020552f6094d7d17d81ab8591f30de802d62564f760 |
| exports/D26.06/frames/char_b-A01-B01-IDLE-1.png | 64×96 | 5449 | 8a43873a8e5e36c7dff5f31ebb679ae0acd395f3125745b06fc4e1e5a35db3fc |
| exports/D26.06/presentation-candidate.json | JSON | 2751 | a0b79706bb8ed984eb1c98d20cdb3e1caf2784065653de088e635911105b0418 |
| exports/D26.06/previews/char_b-A01-B01-ATTACK.gif | 256×384 / 4 帧 | 54078 | 025987dc411f588c0f27a9d71f0018f27899f9ecac3d5973585929202fb77eb7 |
| exports/D26.06/previews/char_b-A01-B01-CAST.gif | 256×384 / 4 帧 | 52347 | 381a373546fc98c5b391466e336482182c7b4730810f17cf013022ab9d6f39b6 |
| exports/D26.06/previews/char_b-A01-B01-HIT.gif | 256×384 / 3 帧 | 40125 | 371a3e84bff56155e80df86889f4da2363a20f455021e1bcee618757a1b1a622 |
| exports/D26.06/previews/char_b-A01-B01-IDLE.gif | 256×384 / 2 帧 | 26512 | 9d9b1ed47b1fb07c18d93c61b746de03433ac362da86b6ca3348da0ca0753fe5 |
| exports/D26.06/previews/char_b-A01-B01-actions.gif | 256×384 / 11 帧 | 143007 | cd96ab7ace9dde86894f2a6341f929e939c8895ba13d97234f0cec6ac0460ed5 |
| exports/D26.06/previews/char_b-A01-B01-atlas-4x.png | 768×1536 | 80901 | 2c5a618d953b35aa4374046a97c4a3a7a60e33505bc8e91a78d82dc65388761d |
| exports/D26.06/previews/char_b-A01-B01-panel-1280x720.png | 1280×720 | 129307 | ccba8fba28927babe3b270e1bf4aaf75fa605f77903eadfdde77cd5cd4330227 |
| exports/D26.06/manifest.json | JSON | 6095 | 5096e4c44751c11007ffb2ef145ff175f4e38bc1e339edc90fec8362be8c5226 |

### 15.4 实际生成提示词（A01/W02 为参考）

```text
Create an original game battle-animation master sheet for the EXACT same adult female Chinese wuxia healer Liu Qinghe char_b A01, based on supplied concept and W02 walk sprite master, not redesign. Same refined grounded 16-bit detailed pixel cluster art, low black bun wooden hairpin, gray-green short robe, ivory/deep teal cross collar, layered skirt, charcoal trousers, brown wrapped boots, crossbody herbal satchel on anatomical right hip. View all standing poses facing SCREEN RIGHT in consistent 3/4 side view, face readable. No weapon, no effects, no magic, no light or motion trails, no text or labels, no ground/shadow, authentic alpha transparent background. Exactly 11 complete figures, 3 columns × 4 rows evenly spaced grid, no overlapping or touching, final bottom-right cell entirely empty. Maintain same head size, garment color and body proportions; same foot-plane within each row, generously separated. Row 1: IDLE ready stance with hands relaxed slightly raised; IDLE subtle breathing ready stance; ATTACK anticipation, weight back with near open palm pulled back. Row 2: ATTACK strike, decisive forward open-palm thrust toward screen right (no violent contact); ATTACK recovery, retract hand and regain composure; CAST gather, both palms near chest. Row 3: CAST release, both palms extended forward in controlled healing gesture, clearly different from one-hand attack; CAST recovery, hands lowering; HIT initial recoil, weight back torso leaning and forearms drawn in. Row 4: HIT recovery, bent knee hand near upper body but alert; DOWN collapsed on ground in compact curled side-lying pose, head and boots and satchel visible, no blood, no injury details; EMPTY. Each figure completely isolated and enough space to crop independently. Keep standing figure height and ground contact uniform, down actually low, shorter due to pose rather than scaling. In the attack and cast use controlled small silhouette, not long flying kicks or stretched limbs. Native high-resolution master, intended for 64x96 sprite export; no UI.
```

仅 D26.06 样板交付，正式 v22/575/575 基线不变（DOCS 不重跑 FULL）。未改 Java、运行时资源、剧情、存档、CI/Ruleset、Issue，不提交 PNG/GIF/ZIP。后续 D26.07 沈舟设计与双主角风格对照，D26.08 其他美术风格协调；下一阶段待授权，F10.12/F10.11D/第二章/RC2 原边界保持。

## 16. D26.07 沈舟 A01 与双主角视觉协调样板（2026-12-26）

本批基于 D26.01R 候选 A 与 §9 的 D26.07 范围，目标为身份及跨表现形式对照，并非沈舟正式美术或全量动画生产。实际起点 main `798ccdd3a70259ec6c3da5bc2e22956fa690856a`；Main CI #616（run 51888926169）DOCS SUCCESS；重新下载 audit 17888138598，CRC 正常、errors=[]、success=true、DOCS、checkout/head 精确匹配。工程 v22、575/575 基线不变，DOCS 不重跑 FULL。

### 16.1 人物与实际制作

- `char_a`（沈舟）A01 原生 1024×1536，朴素青年剑客：黑发高束、窄袖、靛灰短肩层与炭灰衣、米灰内襟、深棕腰带、右腰小袋、左腰普通佩剑、绑腿靴；与 char_b 灰绿行医装、低髻木簪、斜挎药囊形成非仅配色的识别。两位采用同样的粗布、皮革、自然肤色、低饱和度、近真实比例。颜色为视觉候选而非精确 RGB 量测；同尺度排版非确定人物身高、年龄、人物关系、武器特性或战斗机制。
- 原生 T01 1536×1024 正/右向侧/背三视图；同源 E01 1536×1024 三表情板（NEUTRAL/WORRIED/ANGRY），按每 512px 列上方 512×512 裁切缩放生成 3 张 256×256 不透明 RGBA 头像。表情板并非三张独立母稿，不当成已完成独立透明半身立绘或六表情。
- 原生 W01 1774×887 透明四方向站姿参考（实际由左到右 DOWN/RIGHT/LEFT/UP，按观察校正而非照提示词盲排）；4 张 32×64 RGBA 站姿和 32×256 单列图集（DOWN/LEFT/RIGHT/UP），非完整三帧行走图集、不构造伪动画。与 char_b W02 同一像素尺度、约 60px 身高，真实旧地图截图上 43×85 静态复合示意（保留截图中原有角色、不是新游戏运行）。
- 原生 B01 2172×724 透明三姿态：READY、STRIKE（剑尖前伸）、RECOVER，向右展示，非技能配置、非完整战斗 clip。64×96 RGBA 三帧及 192×96 图集；剑身宽度是缩放限制，为不裁剑且维持帧间近似同尺度，三个角色分别高 55/54/56px、较柳清禾 B01 站姿约 73–78px 明显缩小；同时独立试算 96×96 单元的 288×96 宽画布研究图集，三姿态高 74/73/75px，非正式更改既有规格。未来可对独立武器叠层/宽画布/动作构图择优评估，不改引擎，不决定装备或技能实现。
- 像素源以 alpha 45% 阈值隔离，按 crop-plan.tsv 实际区域裁切/trim，box 缩小再二值 alpha、透明画布居中、共同落脚基线；地图 bbox x[6,26]、底 y63，战斗 x[2,61]、底 y94（右/下 exclusive）；不是实际游戏锚点或合法动画序列。预览 4×/5× nearest；原生源保留不覆盖。
- 8 张独立预览：双人全身、三视图、头像风格（两图 framing 不同）、三表情、四向地图像素、旧地图比例、64×96 战斗对照、96×96 宽画布。全身/三视图同缩放对照，不据此推断人物真实身高。静态比较中，主角基本可辨，沈舟衣服偏暗、细节缩小后较弱，侧面剑鞘/腰袋不同角度略有差异、像素头身比例有简化；剑招姿态收式和镜像非对称配件仍待专门制作与实机。D26.07 只完成设计与双人对照，沈舟完整行走/战斗动画、透明全身/半身立绘、独立六表情及衣物道具拆解仍未制作，不冒充柳清禾全规格资源对等。

### 16.2 生成记录及参考

风格参考为现有原稿 `char_b-A01.png` SHA-256 `7a9f9c397af75d905c5b80a0c5a75bf91365624dac18455c52227d4245c8b74b`，T01 `7886f7562c2169b319e585f8a6327bac8a35bf35c02810d893f691476b8a4317`，W02 atlas `6643b38dab6e5b7b60986d984a485d67d7cf4f743f83d78f11844a4107ff1738`，B01 atlas `8eebbcfd341cf3d30afb9bbb0e4940cfd183f9001c84529391b460e84009e878`；生成像素样板使用对应原生 W02/B01 master 作参考。生成 A01 概念使用 char_b A01 作为风格参考而非复制造型；T01/E01/W01/B01 均引用同一 char_a-A01，后两者再引用 char_b 原生像素样板。源图片未覆盖。

A01 提示词（原文）：

```text
Create an ORIGINAL full-length character concept master for Shen Zhou (RPG Next char_a), a young adult Chinese wandering swordsman, in the same grounded dark-wuxia semi-realistic hand-painted/photoreal fabric style as the supplied original Liu Qinghe A01 character concept (style reference only; do NOT reproduce her appearance or outfit). Singly posed male character only, full head and boots visible, natural approximately seven-head proportion, a little taller-looking and straighter shoulders than Liu, lean and wiry, not muscular superhero. Mid-twenties appearance, focused calm eyes, straight brows, clear jaw, natural face with no scar, no beard, black hair in practical short tied-back topknot with a few swept side strands, no ornate headpiece. Worn indigo/slate-gray narrow outer coat (#394B5A approximate), short shoulder layer on both sides, charcoal cross-collar, faded beige inner collar, bound dark sleeves, simple dark brown sash, compact waist pouch, layered hem above knee to walk, charcoal trousers, worn brown wrapped boots. Ordinary plain sheathed traveling sword at anatomical LEFT hip, modest unobtrusive practical wood/leather sheath, no unique motif/legend. He is standing naturally at slight three-quarter front angle facing a little to screen right, arms relaxed, hands visible, no fighting pose. Natural neutral daylight, quiet rustic textured warm gray seamless studio background, matched Liu A01 photographic composition, grounded humble traveler not wealthy ornate hero, no floating fabric, no fantasy magic/armor, no calligraphy or logos, no text. Single full-body composition, high native resolution, portrait aspect 2:3.
```

后续提示词要点（非逐字记录）：T01 正、右向侧、严格背面全身同高同姿服装配件；E01 同人同角度、同发型及衣服，左平静/中忧虑/右克制愤怒，暖灰底无文字；W01 四方向独立站姿、32×64 细像素风格、透明、足线一致；B01 三向右侧 3/4 姿态，剑低持/向前伸剑/收式，64×96 像素风格、不裁剑、不加特效或背景。图像生成输出为原生尺寸，未宣称 8K 绘画。

### 16.3 校验及归档

7 独立像素 PNG 透明边界、RGBA、alpha 仅 0/255、尺寸、bbox 与 atlas 切片逐字节相等；宽画布逐格 alpha/边界/落点通过；3 头像尺寸/模式/opaque alpha 检查通过；全部 PNG 可解码，ZIP CRC、29 个文件逐项 SHA-256 一致。无真实运行、GPU/DPI、动作连续性或玩家验收；不将静态样板称为正式通过的素材。ZIP `rpg-next-art-char_a-A01-D26.07.zip`，12196442 bytes，SHA-256 `df7893b4b5d19f576893b693fb6d00f46b15ecc1b93862dbd44c40f2ddca63b4`，根目录 rpg-next-art/characters/char_a/；文件库归档 ZIP 与八张预览，解压至 rpg-next-art 父目录，不放入游戏仓库。

| 相对 char_a/ 路径 | 尺寸/格式 | Bytes | SHA-256 |
| --- | --- | ---: | --- |
| battle/char_a-A01-B01-master.png | 2172×724 | 964387 | 1d78ec46012c8dab0cff0f856c66f4a5890ce4ad2149c0b2283ba6e70b02b0fb |
| concepts/char_a-A01.png | 1024×1536 | 1964188 | 5338e756721d90436cf789bc0f08773aeeac34c98995b9df5dbd7c840fa21c6b |
| exports/D26.07/README.txt | TXT | 1148 | cc7a2fd6fb03fb8d60186d84455c17bafcebae14d652ee42faf8110cd5ca87f7 |
| exports/D26.07/char_a-A01-B01-192x96.png | 192×96 | 9966 | 6052614a38cabdac1b850d2da130535800d6c7ba2f3b9618498a46ea1c57d420 |
| exports/D26.07/char_a-A01-B01-wide-study-288x96.png | 288×96 | 16756 | 880708a0a1df3d3e8287dcf0551662f9322f57817404be0e511e8ca3a712a3a9 |
| exports/D26.07/char_a-A01-E01-ANGRY-256x256.png | 256×256 | 102065 | 6c883cfe406079b9418121b57289fc01cddbf178d88e1f58effadc79844a6b95 |
| exports/D26.07/char_a-A01-E01-NEUTRAL-256x256.png | 256×256 | 102126 | 3eeda7eee516ee7fad7da33e92246fa51bc18b256eab9821beffdec5a2e94dce |
| exports/D26.07/char_a-A01-E01-WORRIED-256x256.png | 256×256 | 101621 | 583884913a8691ba309d91261fabb843719d6d8287457beb07a34941b9083f0a |
| exports/D26.07/char_a-A01-W01-32x256.png | 32×256 | 9554 | f20d6b5a2bf868de627115483bf91aabb048401fb697ce76edcb89d00faddade |
| exports/D26.07/crop-plan.tsv | TSV | 484 | 169882f0c8a388527ca34649e93f32e815005820e17ba37d5d68c3193e864346 |
| exports/D26.07/frames/char_a-A01-B01-READY.png | 64×96 | 3693 | 7b6c9dfa614eef0d642e15c56ba47c62f769559ca095407dad2ef02c2431a22a |
| exports/D26.07/frames/char_a-A01-B01-RECOVER.png | 64×96 | 3375 | ec1dd731bc7183db9a5bdc5985522ff28aabf544117e043d72a6f3d4d8dfde4c |
| exports/D26.07/frames/char_a-A01-B01-STRIKE.png | 64×96 | 3732 | c2feb67e528cd652ef10372d4a2c86fc575793a5c96c54edc8535e779d7edde8 |
| exports/D26.07/frames/char_a-A01-W01-DOWN-0.png | 32×64 | 3028 | 6dffd25abaab2b10f297393be0e081b58a2d6fe058e6a2c41c26ccded9da788c |
| exports/D26.07/frames/char_a-A01-W01-LEFT-0.png | 32×64 | 2374 | 64d5c34ff3f73261f0f5900c7175329ff8d50861c4339fec59df148cc3a101c7 |
| exports/D26.07/frames/char_a-A01-W01-RIGHT-0.png | 32×64 | 2379 | c452b72cf92974a0421c736c0acf0987e6a14bd95ebb98a5098e691845b0f191 |
| exports/D26.07/frames/char_a-A01-W01-UP-0.png | 32×64 | 2938 | d3712899966d6aead084201da3930c034404f9ab998617c0e46fcf08ec01118f |
| exports/D26.07/manifest.json | JSON | 7119 | cb9946398a349271817d8c54c760b522ae183769a8dafb426e46cd892cd6ac9a |
| exports/D26.07/previews/char_a-A01-battle-wide-study.png | 1200×450 | 33773 | e519a77772566dfe1895278f8f0c10800514a9844387bceaf16f1e06ec772ab8 |
| exports/D26.07/previews/char_a-A01-expressions.png | 800×312 | 306567 | dfb651bbd14365afca63e43d2c315b69319c2d0271d625cebb239348a921e835 |
| exports/D26.07/previews/char_a-char_b-A01-battle.png | 880×848 | 53682 | 7c73d12ee3de18dc99a2e2bcf09657bc294829cce1008f79aceaef94fe1f901a |
| exports/D26.07/previews/char_a-char_b-A01-concepts.png | 1280×800 | 884863 | 41aa70f8f232c844e12ff19aeb11d6ed4b589acb3432d05bd05c9abcdbd374ff |
| exports/D26.07/previews/char_a-char_b-A01-map-1280x720.png | 1280×720 | 170166 | 88c0255dbf6186f6cb3bab193cb71132402250098e8ca5e87494309e5369b8d3 |
| exports/D26.07/previews/char_a-char_b-A01-map-sprites.png | 780×750 | 39727 | d940a46afadbf37548d459c4bb6656ca1b0ed743624502f4b9425f73fe5fd707 |
| exports/D26.07/previews/char_a-char_b-A01-portraits.png | 840×640 | 632891 | 4223d8850f2b62c1ce9af5937f2f02844c9619cb31110e8ac557f8b77f7e3ca4 |
| exports/D26.07/previews/char_a-char_b-A01-turnarounds.png | 1024×1360 | 1654089 | b740ab415a758e851cdc012c83800af306a3dc99d99de7cc71fa841815ceae6e |
| portraits/char_a-A01-E01-master.png | 1536×1024 | 2681467 | d78628bf7b8de1f5c0cc157c28bd155893f68714442b4ea974507d59a03a371b |
| turnarounds/char_a-A01-T01.png | 1536×1024 | 2055560 | d9f15e4e8002ac162d9765363063029ad4143ccc69f945a3d3f46fc4b13cc29a |
| walk/char_a-A01-W01-direction-master.png | 1774×887 | 908558 | ca9493e5a8d9c42a86ae5b27e569bf97913ddb0b8870945506ecfbd93948cf91 |


D26.07 非正式样板交付；D26.08 为 NPC/怪物/地图/道具一致性对照，待授权。未改 Java、资源、正式剧情、存档、CI、Ruleset、Issue；F10.12、F10.11D、第二章、RC2 原边界不变。

## 17. D26.08 其他类型风格协调及尺寸确认（2026-12-26）

用户明确认可 D26.07 样板：“目前很好，先使用这些图片，即使后续调整，也是按这个尺寸标准来的。” A01 两主角作为后续美术视觉基准、现有导出尺寸作为标准。从本阶段起，尺寸调整需独立确认，不因画幅困难自动采用 96×96 宽战斗研究或 64×128 行走源帧；按 [美术资源尺寸规范 §7](art-resource-size-v01.md) 保留 256×256 头像、512×768 全身/半身、32×64 地图角色与 96×256 四向三帧 atlas、64×96 战斗帧、32×32 Tile、128×128 图标。该认可不自动接入当前正式游戏，也不意味着未完成的沈舟完整动画/透明立绘已经制作；原生高分辨率母稿独立、不覆盖。当前只执行 §9 D26.08 少量原创非正式风格样板。

实际 main `48aa60e3af896adb1d2519f9cff1f27482796cf5`，CI #618 DOCS SUCCESS（run 51890496358），重新下载 audit 17889248243，CRC 正常、errors=[]、success=true、DOCS、精确 checkout/head；Ruleset 30390551 active，无 bypass、required build。正式 v22 及 575/575 工程基线不变。本轮不改任何正式资源或代码，不承诺当前运行画面。

### 17.1 选样和风格边界

核查 v22 仓库现有 `engine-gdx/src/main/resources/content/chapter-01-story-art.properties`、`encounters.json`、`items.json`、`maps/chapter-01/m01-qingxi-village.tmj`（48×36 Tile、32×32、原 Ground/Ground Decoration/Entities/Foreground/Collision/Triggers/SpawnPoints/Actors 不动），以及 [第一章人物名册](first-installment-chapter-01-character-registry.md)。仅选择已有角色/敌人/物品；不补写身份、真实年龄、性别、关系或新物品功能，不把现有敌方人形写为新妖怪。

- NPC：`innkeeper`（临溪客栈老板）、`herbalist`（药铺经营者）、`net_mender`（修补渔网的人）。原生 N01 2172×724 独立三站姿参考。粗布、褐色围裙/药囊/渔网区分职业，和主角共享自然光、灰绿/褐/米灰材质；药铺经营者的候选脸看起来偏年轻，和中年提示预期存在差异，身份细节仍待专门设定。选用具体既有 actor ID 作候选名，不修改角色绑定，不将站姿称为完整行走，不批量要求普通 NPC 独立头像/立绘。
- 敌方：`chapter_hired` 的 `chapter_shortknife`、`chapter_club`。E01 1804×872两待机人物原生稿，发髻与沈舟近似，E02 独立校正 1804×872：头巾/瘦身短刀与低束发/宽肩木棍两 silhouette 明显区分，第一稿保留。右向三分之四 READY 样板，无伤害、效果或战斗机制。不是完整动作、未绑定 encounter，不新增怪物、伤害/掉落或装备定义。
- 环境：S01 原生 1619×972 青溪村意向图（灰瓦、木屋、土路、石岸、河水、树木，低饱和但明亮自然），非 M01 正式布局、非可行走背景/Tilemap；未复刻其他游戏地图。T01 原生 1254×1254 四格草地/土路/石板/木板材质参考，取中心区域 256px 方形缩至 32×32 后实际 4×4 重复，保留原始图及独立样本。草地土路基础明度区分可见，石板、木板的接缝和图案重复明显；不是无缝地块、交界/autotile/屋顶/遮挡图层或新地图已完成。
- 图标：I01 原生 1536×1024 6格透明原稿，按现有 ID `herb` 金疮药、`sword` 青锋剑、`coat` 布衣、`letter` 密信、`shoes` 轻履、`charm` 玉佩。保持材质与物品轮廓，不烘焙 UI 色、边框/数量/文字/品质、无新武器属性；密信与药包同为纸质，32px 下区分度仍待强化。尚未制作地图道具贴图、所有库存内容或武学图标。
- 原图 6 张，使用 ChatGPT 图像生成（具体模型版本 UNKNOWN）以两主角现有原创母稿作参考；单图原生保存，无插值冒充高清；首稿与修正版同时保存。已核查上一阶段母稿 SHA-256：char_a W01 `ca9493e5a8d9c42a86ae5b27e569bf97913ddb0b8870945506ecfbd93948cf91`、char_b W02 `91abc754e53939b2201eda3b49aeacfb5da03939126cc99120d6b51a7486ab45`、char_a B01 `1d78ec46012c8dab0cff0f856c66f4a5890ce4ad2149c0b2283ba6e70b02b0fb`、char_a A01 `5338e756721d90436cf789bc0f08773aeeac34c98995b9df5dbd7c840fa21c6b`、char_b A01 `7a9f9c397af75d905c5b80a0c5a75bf91365624dac18455c52227d4245c8b74b`；生成 NPC/环境用已有像素母稿、战斗敌方用 char_a B01 和 char_b W02、图标用两位 A01，E02 基于 E01。两主角图片只参与预览合成而不重复打包独立原图。

### 17.2 导出与检查结果

- N01 原始 alpha 45% 区分，三主体按 crop-plan.tsv 选区、trim、统一 box 9.25% 缩小、alpha 45% 二值化、trim 后透明画布居中贴底；3 个 32×64 RGBA，底 y63（exclusive），实际 bbox 高60/59/57，组合 96×64 行，仅站姿汇览，**不是** 96×256 四方向图集。
- E02 相同步骤共同 box 10% 缩小，2 个 64×96 RGBA，bbox 分别 (10,20,53,94)/(8,20,56,94)，底 y94，组合 128×96 行；不是动画 clip，武器均完整。与 char_a B01 64×96 旧剑身缩水的站姿并排比较，仍见比例差，未在本批更改已认可 A01 尺寸。不能由绘制高度推断人物真实身高。
- T01 四张 32×32 opaque RGBA，64×64 两行两列汇览；box 采样，重复铺设 4×4 + 2× nearest。I01 每格 512×512，alpha 5%–100% level 清理近透明杂质、trim、Lanczos 等比 fit108、128×128 居中（各图标准尺寸 RGBA、实测 alpha 0–255、安全边距至少10px），6 帧组成 768×128 比较行；32px 实际显示缩小样板不是正式 UI。
- 5 张预览：NPC 5×，敌方 READY 4×，场景 1280×720 等比 cover 裁切并用两主角与三 NPC (32×64 源/逻辑，43×85 预览像素) 合成，Tile repeat，物品 128×128 与32×32 对照。我方原图仅作为比较参照；场景未加载 TMJ，也不表示实际 NPC 位置或游戏效果。未通过引擎测试/实机/GPU/100%及200% DPI 验收；NPC 无各向步态，敌方无攻击/受击/倒地，环境未形成可接入 tileset，后续只在既定规格内继续制作/优化。
- 技术验证：5 帧像素人物/战斗图独立 PNG RGBA、二值 alpha、四边透明、落脚基线、4个地块 32×32 RGBA 全不透明、6 个图标 RGBA/透明边界/尺寸；各 4 张汇览图集逐单元与独立 PNG 像素一致。30 PNG 均可解码；34 个文件 ZIP CRC 及逐文件 SHA-256 一致。素材非正式、图像批准与实际游戏验收/分发权利各自独立。

### 17.3 归档、提示词与完整清单

`rpg-next-art-D26.08-world-style.zip`，12941323 bytes，SHA-256 `c665af3bc8bb96e0e54d24ac1d3676cb49129d0595b9e5301020b285647b00ca`，34 文件（6 原生源稿、15 独立导出、4 汇览图集、5 预览、README/crop-plan/generation-prompts/manifest），保存在用户文件库，五张预览亦单独保存。根目录 rpg-next-art/，目录分类遵循 §8；npc-style-study / chapter-hired-style-study / qingxi-style-study / chapter-01-style-study 为本批外置研究分组，不新增正式角色/敌人/资源 ID；解压到本地 rpg-next-art 父目录，不提交任何二进制至游戏仓库。

| 相对 rpg-next-art/ 路径 | 尺寸/格式 | Bytes | SHA-256 |
| --- | --- | ---: | --- |
| characters/npc-style-study/concepts/npc-N01-standing-master.png | 2172×724 | 792959 | 509ece604f61265e7bc85c0f2042f17db67cedd6708d2d9a8d09ebec19fe2549 |
| characters/npc-style-study/exports/D26.08/herbalist-N01-DOWN-0.png | 32×64 | 2941 | 1f2a149a98484f988831735d0c4bebc6bf54df0634b36b5efa02c66d897f4577 |
| characters/npc-style-study/exports/D26.08/innkeeper-N01-DOWN-0.png | 32×64 | 3148 | 01f7e56a80ee012c3a59c0c1b03a8eb955c9a862c0aca56e297fd3d0cc964397 |
| characters/npc-style-study/exports/D26.08/net_mender-N01-DOWN-0.png | 32×64 | 3017 | d2b886831e3275d370681f25aa6cb6521e0d031ae315806d7e999f4b5d734e53 |
| characters/npc-style-study/exports/D26.08/npc-N01-96x64-stand-study.png | 96×64 | 8331 | 9db3426a081abd85e8c97505d7aba9096ca90194d33472ef24b9bbe6fe13f660 |
| environments/qingxi-style-study/concepts/qingxi-S01-scene-master.png | 1619×972 | 3261674 | 4789bfd07146c0556dc0bf613521a6f0db86da32419dcb3cc101f880bb4a0f11 |
| environments/qingxi-style-study/concepts/qingxi-T01-ground-master.png | 1254×1254 | 2396502 | e3c45879a7c45ae630d2a55bee762d7aa58b21e1e93eb53d9efcc1138dff2b95 |
| environments/qingxi-style-study/exports/D26.08/qingxi-T01-64x64-study.png | 64×64 | 8797 | 9a2ed454132179c8aaa517f411e80d350b6a29fa5c5dfd6832a2e068454c7e31 |
| environments/qingxi-style-study/exports/D26.08/qingxi-T01-dirt-32x32.png | 32×32 | 2398 | 2e9947d1f82d62cfa8a017f01b2470af47405a319095c79a6805d8627ea338c5 |
| environments/qingxi-style-study/exports/D26.08/qingxi-T01-grass-32x32.png | 32×32 | 2602 | bdc5922531b8e629f99371727c14e65914d62e64b7375d45eef74702ef23333a |
| environments/qingxi-style-study/exports/D26.08/qingxi-T01-stone-32x32.png | 32×32 | 2696 | 8d6da49c8e156e0cf24e56b89437d55badb0a75de6c4ddb900115efd07f39165 |
| environments/qingxi-style-study/exports/D26.08/qingxi-T01-wood-32x32.png | 32×32 | 2238 | 1647563d875117f4bc1fb3fa13dc0cd7435247944a8009b311b21224c0fc721a |
| items/chapter-01-style-study/concepts/items-I01-master.png | 1536×1024 | 2309138 | 230e55e94040eadcd2c4e03882eb3a821262954592dd8846f4dee00caadb43ad |
| items/chapter-01-style-study/exports/D26.08/charm-I01-128x128.png | 128×128 | 18110 | 8151e6770c8b9bc8fcd7bbd801d865deb53c9ee6b8cdb7927346224844197e6f |
| items/chapter-01-style-study/exports/D26.08/coat-I01-128x128.png | 128×128 | 22919 | 87f1e9f02bcb7f971fffc23391f60b38582c8c0bcebffdcc055689f85f3c0cad |
| items/chapter-01-style-study/exports/D26.08/herb-I01-128x128.png | 128×128 | 22473 | 5d6233f1c0cf93c1d86c29715ad2669588c6421144f166b94068f6a2a20896d3 |
| items/chapter-01-style-study/exports/D26.08/items-I01-768x128.png | 768×128 | 109677 | d1f80d0432bb6712847a37289d5448f9bf01a6d050078f8b70a5106a992737af |
| items/chapter-01-style-study/exports/D26.08/letter-I01-128x128.png | 128×128 | 17856 | a9751526c2febf527b0e4cc6143dae68bca820411b58c29b86afee7a5bb00426 |
| items/chapter-01-style-study/exports/D26.08/shoes-I01-128x128.png | 128×128 | 18912 | 9bb78904c4da5b903dd5b8769b0502a8036be0f29a67f09753f80543223b3884 |
| items/chapter-01-style-study/exports/D26.08/sword-I01-128x128.png | 128×128 | 9906 | c1c69c568485654509179531b2a979e714c0fe165bfe21025a27057ed71ec9d1 |
| manifests/D26.08/README.txt | TXT | 1362 | 49849a028668c1333dbc71597c74c6255d55cf49ea31644246445bbcc816aea5 |
| manifests/D26.08/crop-plan.tsv | TSV | 1252 | 3ce98aca72333a5eb8e4ae9f4f9bbc3d215366b788e0fe510059f8fa6c1bbde0 |
| manifests/D26.08/generation-prompts.txt | TXT | 7145 | 54687499da68ed43c95225ecc1e58c524a6177f4317e6f651c4996c5084c3b07 |
| manifests/D26.08/manifest.json | JSON | 8824 | 30a07d214ccd88b03d371293bccce3aa1781e373d760a01dde317a5a37331c77 |
| monsters/chapter-hired-style-study/concepts/chapter-hired-E01-master.png | 1804×872 | 906228 | fee73e4baa4c95c650bea7dcda961d4d88a755778ea68754dc678b232917f998 |
| monsters/chapter-hired-style-study/concepts/chapter-hired-E02-master.png | 1804×872 | 943941 | 8cffd33502ff2d87b764706c5476bca29cd0f56564bd340419cfae12b4ccd0fe |
| monsters/chapter-hired-style-study/exports/D26.08/chapter-hired-E02-128x96-stand-study.png | 128×96 | 11346 | 8daf1d6d4ffd7ea4840dd1aa164697098432e34ec01ffc9d8de81357204d9e32 |
| monsters/chapter-hired-style-study/exports/D26.08/chapter_club-E02-READY.png | 64×96 | 6605 | 2f033242c33b0ba99b5f9c5ffcead07835c50184ee9332ed1b28e4e6270fc145 |
| monsters/chapter-hired-style-study/exports/D26.08/chapter_shortknife-E02-READY.png | 64×96 | 5172 | 7f30e1023282ecf12d8f49a9a9ab9ad9a0478465f332dc46d8b8b87292c02d25 |
| previews/D26.08/D26.08-NPC-scale.png | 880×400 | 30102 | 8e1008d1bd722e86334f57e50d123f79316845886d458b26ebb18386be407dcb |
| previews/D26.08/D26.08-Qingxi-scene-1280x720.png | 1280×720 | 1962726 | 4c3645e118a11982968e0ba723a67da4c885faea8272fb9b9fd975dd9c1f609d |
| previews/D26.08/D26.08-enemy-scale.png | 1100×464 | 39189 | 4059a2d7cbac65beaa3eca41d5ac40ab4ab9949cebd58aaff8fc9704844f9668 |
| previews/D26.08/D26.08-items-scale.png | 960×330 | 219861 | ff8c761dd2c69f7b36a6a4831c3d60c3ba3394a915e597b94987eaf460f76ab4 |
| previews/D26.08/D26.08-terrain-repeat.png | 600×590 | 61281 | 2d79e9a4191b01a21451cd3cf20902afc408875c9ffdf741ddc77a14730b2072 |


实际生成提示词（同时归档 generation-prompts.txt）：

**npc**（transparent_background=true）：

```text
Create ORIGINAL non-production pixel-art NPC comparison sheet for RPG Next, in exactly the grounded fine-pixel wuxia scale, muted earth colors, realistic narrow silhouettes, head-to-body ratio and restrained cloth texture of the attached existing main character sprites. EXACTLY THREE independent front-facing (down toward camera), full standing figures side by side, equal height scale and feet plane, horizontal 3-by-1 transparent sheet with generous space between figures; no labels, no text, no base, no cast shadow. Left: middle-aged village innkeeper, stockier shoulders, brown cloth apron and simple rolled sleeves, plain black hair tied, warm neutral face. Center: middle-aged herbalist shopkeeper, faded ochre/stone-green modest gown, modest cap and small cloth medicine pouch, upright. Right: older villager who repairs fishing nets, gray hair tied low, weathered plain gray-brown loose coat and simple trousers, small folded net over arm, slightly stooped. All feet and heads fully visible, no weapons, no fancy insignia. No chibi. High native resolution modeled on intended 32x64 RGBA game sprites, transparent background.
```

**enemy**（transparent_background=true）：

```text
Original pixel-art side-view RPG Next visual comparison sheet; match the supplied protagonist B01 wuxia style, muted cloth material and human proportions, not copy character identity. Exactly TWO separate anonymous adult male hired opponents from the first chapter, horizontally spaced on transparent background, facing screen right in three-quarter battle ready stance, both entire head, hands and feet visible. Left: wiry man with simple short knife held compactly close to waist and plain dark rust-brown layered cloth, short tied hair. Right: sturdier man with simple wooden cudgel (held near body, vertical or slightly diagonal; do not extend outside figure), weathered gray-brown clothing, practical shoulders, plain hair knot. No violence, no blood, no magic, no evil stereotypes, no masks, no fantasy monster anatomy, no text or floor shadows. Authentic restrained fine pixel clusters consistent with 64x96 intended battle frame and 32x64 map silhouette, equal ground plane, ample separation, transparent alpha.
```

**items**（transparent_background=true）：

```text
Original grounded wuxia RPG Next item icon concept sheet matching worn fabric and earthy realistic material in supplied protagonist character designs. EXACTLY SIX isolated items, evenly distributed in a 3 columns × 2 rows regular grid, generous transparent padding around each silhouette, not touching, no cells, no labels, no text, no shadow cast on ground. Top row left to right: small folded cream paper medicine packet sealed by brown cord (ordinary Jinchuang wound medicine, no text), simple plain modest straight steel Chinese traveling sword diagonal from lower left to upper right with brown hilt, folded coarse brown cloth coat. Bottom row left to right: folded plain cream sealed letter wrapped with discreet cord, pair of plain brown cloth walking shoes, small muted pale green jade pendant with braided brown cord. Distinct silhouettes, subdued colors, natural soft light top-left, believable worn materials, fine detailed game-icon illustration (no shiny gold border, no UI, no quantity). Each item fully inside own cell, transparent background, designed for 128x128 source and 32x32 logical display.
```

**terrain**（transparent_background=false）：

```text
Create an ORIGINAL ground texture study for RPG Next rural Qingxi village in the muted fine pixel art style that fits the supplied original 32x64 tall human sprites. Exactly 2x2 equal square quadrant texture swatches filling the entire square image, sharp straight quadrant boundaries precisely at horizontal and vertical midlines, no grids outlines labels objects or text. Top left: dull natural short green grass, tiny sparse ochre leaves, fine dense pixel clusters. Top right: light warm grey brown compacted earth path, subtle grain with sparse tiny stones. Bottom left: weathered gray irregular closely fitted stone paving, muted beige undertones, reasonably uniform texture distributed across entire swatch. Bottom right: desaturated worn brown narrow wooden planks, horizontally laid, uniform close view. Direct top-down orthographic flat surfaces, subtle contrast, diffuse lighting, no shadows from tall objects, no perspective, no scene, no dramatic light, no gradient, no border. Individual texture swatches intended to be cropped and resampled to 32x32 logical game tiles for preliminary readability comparison, not a seamless tile atlas guarantee. High native square resolution.
```

**scene**（transparent_background=false）：

```text
Original grounded wuxia RPG Next village outdoor environment visual target study, suitable with the attached detailed pixel art character sprites. Landscape wide 16:9, camera fixed orthographic classic top-down RPG 3/4 view, consistent north-up projection, ordinary historic Chinese rural riverside village. Not a recreation of any existing game or actual layout. Muted green grass, weathered brown timber framing and gray clay-tile roof, pale worn earth path, low stone bank and calm cool gray-green river at upper left, wooden barrels near inn porch, some sparse trees and reeds. A modest building at upper right; a large EMPTY flat central and lower dirt courtyard where 2 tile tall 32x64 pixel people can be overlaid later. No characters, no lettering/sign text, no monsters, no UI, no watermarks, no fog that obscures play area. Fine deliberate pixel clusters and natural daylight; approachable, everyday village life, not dark fantasy. Consistent nominal world scale, approximately 20 tiles wide and 12 tiles high as a visual composition, no strict grid lines. Clear separation of walkable earth from buildings and water. A presentation concept, not a playable tile map.
```

**E02 独立修正版**（引用 E01 原生母稿，transparent_background=true）：

```text
Revise these two ORIGINAL generic hired opponent sprite candidates so they are VISUALLY distinct from the main swordsman and from each other while maintaining exactly the same muted grounded fine pixel art and compact weapon stance. Exactly two separated full body sprites in a horizontal transparent sheet, facing screen right, whole boots weapons and heads visible, consistent height and ground plane. LEFT: wiry adult, slightly older-looking narrow weathered face, **simple dark cloth head wrap covering tied hair (no high topknot)**, plain rust-brown sleeveless rough vest over oatmeal sleeves, no cape-like shoulder layer, simple slim trousers, small compact ordinary short knife at waist level, no gore. RIGHT: broad stocky male, **low tied hair at nape instead of tall topknot**, fuller square jaw and short beard, worn gray-brown padded plain vest, substantial wide sleeves, compact vertical wooden club close to shoulder. Keep modest non-fantasy ordinary human clothes, actual wardrobe readability through different silhouettes at 64x96, no magic, no ground shadow, no letters, no UI. Preserve original art texture, not same person recolored. This is a design study for two distinct existing anonymous hired opponents.
```

### 17.4 本阶段收口

D26.02–D26.08 非正式美术样板系列到此完成，用户认可现有主角图和尺寸，保留后续同尺寸优化路线。正式资源迁移、沈舟未完成的完整动画/独立透明立绘、地图可用 Tile/过渡/图层及其他美术批量化、游戏内玩家验收，应另行制定隔离接入计划后由用户授权。F10.12 多人半身对白机制暂待规划，F10.11D 集中实机仍待用户有空；v22/575/575不变，不启动第二章或 RC2，不关闭 Issue，不修改 Java、正式游戏资源、CI/Ruleset。


## 18. D26.09B1 · 沈舟基础动作与隔离接入

用户授权继续第一章隔离接入；按 [D26.09 实施记录 §6](d26-09-isolated-art-integration.md) 生产 W02（4方向×3帧 / 32×64）、B02（5类11帧 / 64×96）、I01（512×768透明全身）；原 A01、D26.07、B0 均保留。三独立原生 PNG、23帧、2图集、8 GIF、5预览及完整切片/哈希、提示词、源/派生清单见该文；战斗非倒地高73–78px，旧 B01 54–56px 改善，侧向迈步差异及体感仍待实机。美术46文件、隔离包45文件（42内容）均外置归档，不将母稿、PNG或ZIP提交游戏Git；正式 v22/575 不变。下一步 D26.09B2，视觉测试及 Java25 加载未执行。


## 19. D26.09B2 · 地图 Tile 和第一批常驻 NPC

按 [D26.09 实施记录 §7](d26-09-isolated-art-integration.md) 生产独立 M01/M02 16 GID、32×32 的实际图集与TSJ、两 NPC 四向三帧图集；3份原生母稿、24帧、16 Tile、8 GIF、实际地图静态预览、裁剪参数/哈希记录。只修改隔离候选两地图的 tileset source，其他地图、地图逻辑及正式资源不变。GID1–8、15 对边像素相等，但跨地形过渡及大型建筑多格组合尚未实现；正背步态镜像及比例需实机验证。69文件美术ZIP、49文件完整隔离ZIP（46内容）归档在外部文件库。Java25 loader、Windows/GPU/玩家 NOT_TESTED，正式 v22/575/575不变；下一步 B3，C集中验收。


## 20. D26.09B3 · 第一章关键资源累积隔离候选

按 [D26.09B3 制作与完整文件清单](d26-09b3-chapter-art.md)，13独立原生母稿，地图行走32×64（5×12），战斗64×96（11+8+8帧），陆衡512×768立绘/256×256头像，13新增128×128图标及4技能×3帧64×64效果。8地图同B2 16 GID图集；现有身份/场景逻辑不变，未覆盖旧母稿，正背步态镜像与枪棍横向跨度缩小身高为待验收项。193美术文件、70候选内容文件逐项哈希、73文件候选 ZIP 保存独立文件库。Java25 loader/Windows/GPU/玩家 NOT_TESTED；正式 v22及此前575/575不变，下阶段 C 集中实机，正式迁移另行授权。


## 21. D26.09C · 非覆盖验收与预览命名

[D26.09C](d26-09c-art-acceptance.md) C1独立复核通过原候选70内容/193美术文件与全部运行帧。B3 三个 DOWN.gif 同名覆盖，实际19 walk/11 battle；以后预览路径必须明确 walk/battle 类别，写入前拒绝同路径，产出后校验预期数量/帧/时长；历史ZIP不重写，三缺失预览由原图集重建、三存活原字节另名复制至独立验收包。C2/C3仍NOT_TESTED，正式迁移另行授权。尺寸不变。
