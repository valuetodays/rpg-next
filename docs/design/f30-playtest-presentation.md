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

## F30.01–04 实施记录

- [取景表](../../engine-gdx/src/test/resources/playtest/busts.properties)采用立绘区域内从左上起算的 x、y、宽、高。[DialogueStage](../../engine-gdx/src/main/java/com/valuetodays/rpgnext/gdx/DialogueStage.java)加载时校验裁剪边界和溢出，按源图比例适配 216 × 240 上限。左缘 x=24，底部随对白框上沿移动。现有三张图均取高 240，保留 LINEAR 采样；常规头部位于画面左侧。对白过高、空间不足时优先保留文字。对话期间不按表情切换方形图。现有资源因此不会出现新的担忧或高兴胸像。角色菜单头像和 P 全图仍读取原资源。综合包不再附加配对表，F13 回归显式装入历史 19 个事件、90 条配对。
- [部位标记](../../engine-gdx/src/main/java/com/valuetodays/rpgnext/gdx/EquipmentRows.java)按 Slot 映射，左侧统一预留 24 逻辑像素。右侧详情在“装备部位”标签后、名称前复用，属性布局沿用实测字宽。选择列表和右下实物预览仍显示具体物品。
- [道具框](../../engine-gdx/src/main/java/com/valuetodays/rpgnext/gdx/PropPanelLayout.java)内边距 16，图文间隔 10，图标 48–76。用当前字体测量实际标题与说明，在 448 的初始内容限宽内收紧，过高先放宽至 624、848 并换行。特殊多行超高内容才临时缩小字体，绘制完恢复。自动化几何用例使用代表性字宽及 48/180 字上限，实际字形、缩放和极端换行效果仍需桌面观察。
- [组包](../../engine-gdx/src/test/java/com/valuetodays/rpgnext/gdx/IntegratedPlaytest.java)复核 B2 增量、传送标记坐标和现值后才还原装饰层。八图原始四层按 B1b / B2 / B3-west 的 98、19、143 条变动重放，与实物 D 的 32 层 16,688 个值逐项一致。独立复算仅撤五格。每图以地图 ID 为键，值为 width 和 layers（层名到一维 GID 数组），按键排序、无空格的 UTF-8 JSON，原 SHA-256 `17587ab0204336823fe692108c7c8f841e4e6377c312c3a1cfe52f4d31fbe70d`，预期 `cc726b022ab4e468d5a2eb14a73c065b65a8688b6bb69b7d0dd5e4a7be02d326`。实际组装测试逐格、逐层比对，并核对标记、触发、对象、出生点与碰撞。

## F30.05 工程验收记录

2027-01-02，ENGINEERING_PASS。Windows 托管图形 BLOCKED_ENVIRONMENT，工程验收当时尚未进行玩家复验。后续玩家结论见 F30.06。

- [PR #408](https://github.com/valuetodays/rpg-next/pull/408) 的首轮 #1057 因更新首次诊脉的旧接口断言被替代，已取消。最终 base `df0265493cd3e3540e6835de1431f1d4b68354aa`，head `eaea9b58dca305383d63c67fcebd65d3cd589f45`。[PR CI #1058](https://github.com/valuetodays/rpg-next/actions/runs/53252627323) 预合并 `5031eb9bbadb8a4b0fc725e8d9240a7324706228`，[Main CI #1059](https://github.com/valuetodays/rpg-next/actions/runs/53253289751) 合并 `f7e6dce84e9a048fe9dfc9b556fc28d8570db4e4`。二者的有序父提交一致，树均为 `d05e1f43968f9d5b5d47be2e197481d16ae8917b`。两轮 FULL 五阶段成功，审计 errors=[]，build 由 15368 报告成功。
- 每轮 206 XML，1032/1032（Core 419、GDX 613），失败、错误、跳过均为 0。保留 [#1045](https://github.com/valuetodays/rpg-next/actions/runs/53094392744) 的 1026 个测试标识。新增六项覆盖裁剪边界、雨夜第 38–40 和 47 步、四槽标记、短框、长文及八图差异。旧配对和头像断言按新显示约定更新，保留配对校验、菜单表情、当前版本读写与结章回归。按 [F26 §5.3](f26-scene-recovery.md) 口径逐项核对，标识 SHA-256 均为 `37d16321c1f26373455c0e94578562ab748d875eb3f42f919535fe5f849b8e6a`。
- [F21 检查器](../../tools/f21_baseline.py)通过 F15 的 205 行和 F21 九组。排除起止计时行，归一化 JUnit 临时目录编号和药铺 flags 键序，逐套件排序保留重复次数。#1045 → #1058 全部 58 组旧输出一致，#1058 → #1059 全部 59 组一致。
- 两轮 59 项 JAR、62 项原生、130 项 Java 的更新前后及两轮之间清单相同。相对 #1045 多出 PropPanelLayout.java，七份变更生产源码按 Windows CRLF 复算 SHA-256 与两轮 Java 清单相符。23 项 E05 内容清单与 #1045 一致。更新、拒绝无效包、回退及 Unicode 自检通过。空格和 Unicode 路径均因缺 WGL/OpenGL 无法启动桌面。
- 逐件核对运行归属、大小、SHA-256 和 ZIP 完整性。test-reports 压缩包 SHA-256 分别为 `592c4722fb10cd800f46edff4187031dbeefcad7d009520a502c382b6ef753c0` 和 `3ca651838b05706b5f437d716d9d3017a22693f246e0a1fa1112becdd37503b1`。

| 制品 | #1058 | #1059 |
| --- | ---: | ---: |
| native-content-evidence | 18448095509 | 18447158934 |
| test-reports | 18447562570 | 18447628581 |
| desktop-evidence | 18447302627 | 18448525080 |
| ci-scope-audit | 18447122499 | 18446549810 |
| ci-scope-plan | 18447117134 | 18446709349 |
| content-update-evidence | 18446583599 | 18448320147 |

CI 组包使用等尺寸测试图。另以真实 D 包检查源图 Alpha > 128 的像素，三图上边均无切除，char_b 左右无切除，char_a 与 char_d 分别从源图 y=150、152 起有肩侧裁剪。只验证源图边界，不代替屏幕、键盘或玩家验收。

## F30.06 集中试玩验收结果

**2027-01-02 · PLAYER_PASS 6/6。** 玩家提供六项整改清单并明确回复“全部验收”。本次结论覆盖以下六项。

| 编号 | 验收内容 | 玩家结论 |
| --- | --- | --- |
| 01 | 按 B 方案调整胸像构图 | 通过 |
| 02 | 四类装备部位常驻图标，保留实物预览 | 通过 |
| 03 | 修复对白突然切换方形头像 | 通过 |
| 04 | 左侧仅显示当前发言人 | 通过 |
| 05 | 道具展示框按内容自动调整尺寸 | 通过 |
| 06 | 撤除五处传送点专用木板，保留原地面 | 通过 |

[新增反馈 07、08](chapter-01-integrated-playtest.md) 在这次验收时均仅确认方案。随后 08 已单独实施，见文末。第一章其他验收项目仍按各自记录处理。托管机 WGL/OpenGL 阻塞结论保持不变。

### 本次试玩路线（留供回归）

在已有 D、C24、C 或 B5a 解压资源的 Windows 电脑，仓库根目录用 Git Bash 执行一次。

```bash
git pull --ff-only origin main && ./gradlew playtest
```

启动时确认 PLAYTEST_PRESENTATION=F30、PLAYTEST_AUDIT 中 maps=8、events=131、doors=14、images=51。PLAYTEST_REVISION 仍为 chapter-01-integrated-01。选 **02 药铺首次诊脉前**，可连续走到仓房。需要单独复现时才选 03 或 08。左 Shift 加速，V 看事件步号。不要直接启动原 D 包。

| 地点与操作 | 观察重点 |
| --- | --- |
| 02 药铺，接近病人后推进诊脉，观察单人、孩子及沈柳换人 | 01、04。对照 B 图，保留发髻、五官、衣领，胸像贴左下对白框上沿，不盖地图中心。换人即时更新，孩子无图时清空。无暗色听者，右侧无人物或下划线。 |
| 03 临溪客栈找掌柜，雨夜第 38、39、40、47 步 | 03。左侧依次柳、沈、柳、沈，沈舟第 39 与 47 步头部位置和大小稳定。没有方形底图。现有担忧头像仅供其他界面使用，未制作新表情立绘。 |
| 打开人物菜单，移动到四个部位，换装、卸下再装回 | 02。剑、甲、靴、佩各自固定，空栏图标不丢，四行起点相同。右侧部位图标一致，实物预览、增减色和名称随装备更新。人物头像与 P 查看原立绘不受影响。 |
| 往返药铺、客栈、住宅和装备铺，途经村路与东岸 | 06。木地板连续，外沿、道路、厨房门洞保持原貌，六芒星旋转、地名清晰，按原方式切图，检查落点与朝向。 |
| 08 仓房战前，在安全处存档并同窗口读回，随后获胜 | 01、03、04、05。多人轮换只看当前发言人，旁白无残影。双线索路线第 74 步柳清禾发言，84、85 步依次看旧式铜牌和医药补偿。短框紧凑，文字完整，底部继续栏不动，确认后正常推进。 |
| 仓房出口往返东岸，调整窗口大小 | 06。石地上没有棕色方块，传送条件和落点正常。顺路查看对白、装备和道具是否重叠或越界。 |

结束后只需集中反馈一次，标明实际看过的项目和异常所在入口、地图、操作或 V 步号。未体验项目保留待验，窗口退出后清理临时试玩包。完整章末、战败恢复等仍沿用 [F16 §8](f16-chapter-01-product-readiness.md)，本清单不扩大本轮范围。

## 反馈 08 · 仓房关键对白高亮

2027-01-02，综合试玩版 ENGINEERING_PASS，玩家复验 NOT_TESTED。[反馈原文和复验入口](chapter-01-integrated-playtest.md)中 01–06 的玩家验收结论保持不变，07 银针继续暂缓。

持棍棒的男子转述拦信缘由时，仅“重新去找那些藏起来的人”使用淡金色 `#F0D18A`，前文和句号为白色。综合试玩临时副本复用既有 `<y>` 标签。没有改动正式 v22、旧候选、存档、剧情流程或数值。

[WarehouseHighlightTest](../../engine-gdx/src/test/java/com/valuetodays/rpgnext/gdx/WarehouseHighlightTest.java) 实跑双线索、仅渡口、仅药铺、无两处线索四条路线，分别在战后事件第 65、59、59、53 步观测到指定说话人及带标签原句。逐行核对综合副本与 D 候选，只有这四处文字属性变化。用 libGDX GlyphLayout 和测试字宽检查 872、160 两种宽度，断行前后色段边界、句号恢复白色及文本尺寸均符合预期。重复配置、错句、缺失目标和非对白动作均在写入前拒绝。

另以 D 原包脚本独立复算，SHA-256 从 `d04febfbb65a1d818a34da369feb40c3d3f7df99cea77524cb278f8bafe499b0` 变为 `78cf0ed81bcd632698151e0a9d5bbbc655c23d6e1e832e4824fa86ea9ecbbbb9`，仅增加 28 字节，去掉四对标记后与原稿逐字节相同。

- [PR #412](https://github.com/valuetodays/rpg-next/pull/412) 的 base 为 `078758e414af3847f9d4cce4298432b6d3f2aaeb`，head 为 `b86cbc00a1cde5a2bc424bc6084b3f571848ccaa`。[PR CI #1066](https://github.com/valuetodays/rpg-next/actions/runs/53258940971) 预合并 `d0da2d09bd948bd8e109a8b699263d1003987c20`，[Main CI #1067](https://github.com/valuetodays/rpg-next/actions/runs/53260231761) 合并 `1ab3af254cbe10f7ffc227e9e45256a906076b6a`。两者有序父提交相同，文件树均为 `9753b2abc5170c6188afe320c01bfd7f061cc23b`。Protect main 30390551 生效，build 由 15368 报告成功。
- 两轮 FULL 五阶段及范围审计通过，errors=[]。每轮 207 份 XML，1035/1035（Core 419、GDX 616），失败、错误及跳过均为零。保留 #1059 全部 1032 个标识，新增三项。标识 SHA-256 均为 `61bbeaaa1cb92a07474c41392c1fa3064ada552178313a1736caa72c527c231e`。沿用 F30.05 口径，#1059 到 #1066 的 59 组旧输出、#1066 到 #1067 的 60 组输出分别一致，F15 的 205 行和 F21 九组均通过基线检查。
- 两轮 59 项 JAR、62 项原生文件、130 项 Java 的前后清单一致，并与 #1059 及其 23 项 E05 内容清单逐项比对通过。Unicode 自检通过，托管机空格与 Unicode 路径均因 WGL/OpenGL 不可用而 BLOCKED_ENVIRONMENT。实际字体及屏幕效果待复验。
- 核对下面 12 件制品的归属、大小、SHA-256 和 ZIP 完整性。test-reports SHA-256 分别为 `9b3678f8c3314b60420662d423e28a911fc87e06c06b0bd4eb8ad892e2af21a0` 和 `bbbf30d7d6c45da0bea4564eb8268646983d94c70c2e41861ec2ff3c85b3fb24`。

| 制品 | #1066 | #1067 |
| --- | ---: | ---: |
| content-update-evidence | 18450895257 | 18450956026 |
| ci-scope-plan | 18450595751 | 18450273013 |
| test-reports | 18450477163 | 18450478615 |
| native-content-evidence | 18449809257 | 18451070763 |
| desktop-evidence | 18449598909 | 18451131371 |
| ci-scope-audit | 18449384753 | 18450952137 |
