# F30 · 第一章集中试玩显示整改

2027-01-02。承接[反馈 01–06](chapter-01-integrated-playtest.md)和 [F16 集中验收](f16-chapter-01-product-readiness.md)。从 [#407](https://github.com/valuetodays/rpg-next/pull/407) 的 df026549 开始。Main #1056 DOCS 的 Windows 跳过，最近 FULL #1045 为 204 XML、1026 项。Protect main 30390551 生效，build 来自 GitHub Actions 15368。

## F30.00 实物排查和实施顺序

已读取玩家的 D 包（2,870,277 字节，SHA-256 `d196d952181bb42d241fb934326e395e478884b0f6cd7a8c286123b205a2f2f2`）。51 张 PNG 与 [art.sha256](../../engine-gdx/src/test/resources/playtest/art.sha256) 逐项一致。综合版用仓库的图层增量重组地图，只从外包取图。未读取玩家本机临时目录。

1. **F30.01 · 01、03、04。** [选图](../../engine-gdx/src/main/java/com/valuetodays/rpgnext/gdx/CharacterArtPlan.java)用非中性头像替代立绘，旧绘制又分别取上部 56% 和整张头像。D 包只有三张透明 512 × 768 全身图，表情图为另构图头像。按玩家 B 图，把对白改成左侧单人胸像，按源图单独配置取景，保持眼高、纵横比和对白框上沿。没有同构图表情时沿用立绘，没有立绘时仅文字。保留菜单头像、原表情语义及历史配对数据的验证，不让听者进入绘制。
2. **F30.02 · 02。** 人物栏按物品取图造成空栏无占位。用现有七行像素标记绘制剑、铠甲、靴、玉佩，左右共用，右侧部位名称前显示。属性、增减色、右下实物图保留。
3. **F30.03 · 05。** 将 664 × 320 固定框改为按实际字体测量，图、标题、说明居中，长文限宽换行并增高。检查两类图源和底部继续栏间距，不改事件推进。
4. **F30.04 · 06。** [B2 增量](../../engine-gdx/src/test/resources/b2/doors.csv)经 InteriorDoorCandidateTest → VillageWestPathTest → ExternalPresentationCandidateTest → QuestHandoffTest → IntegratedPlaytest 生效。D 包 M05 左上坐标 (10,14) 四层依次为 6、4、0、0。图集第 4 格为棕色木板，六芒星纹理仅含透明底三角描边。八图内另四处相同叠层为 M02 (10,14)、M03 (8,12)、M08/M09 (1,4)，底层均为 5。只在综合副本撤回这五个触发格的 Ground Decoration 0→4，保留外沿 6、M02/M07 原有门洞、道路、调查点及所有触发、碰撞、落点和星标。核对 14 个传送与章末出口，逐层比较。
5. **F30.05 · 工程验收。** 保留历史候选、旧测试标识及实验输出。核验 PR 精确父提交、预合并树、plan/audit/build、XML、制品摘要，通过后合并并独立核验 Main。当前版本存读档沿用全量回归。
6. **F30.06 · 一次集中复验。** 归档工程结果与玩家路线。真实桌面和玩家验收分别记录，WGL 缺失时保持 BLOCKED_ENVIRONMENT。未验收问题不关闭。

本轮仅变更展示和综合试玩组装。保留正式 v22、M0、剧情、战斗、原图及历史包。F17.B 其余部分、第二章与 RC2 继续暂停。
