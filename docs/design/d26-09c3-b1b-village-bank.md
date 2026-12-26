# D26.09C3 B1b · 青溪村东口与东岸渡口（2026-12-26）

已获授权按第一章原双图方案继续 B1b。独立外置候选 chapter-01-art-d26-09c3-b1b，使用 B1a 静态投影。村口与东岸之间为窄水道和木栈台，保留原六芒星、门禁、出生点及碰撞。测试专用布局差异与回归用例已提交，实际 CI 以 PR/Main 证据为准。Windows 外置包自检和玩家画面待验证。原 B3 与正式 v22 保持只读，大地图仅作后续章节试点记录。不启动 B2、第二章或 RC2，不关反馈 Issue。

## 设计与交付边界

沿用 [B1a](d26-09c3-b1-neighbor-projection.md)，最低工程基线 01ca9e3ea48a30fd2ae3b54bcdb956ed87474dc6。起点 f542531cfb1f2163bddee3d9fe0122c0c0cffcf8，[大地图试点](regional-map-village-pilot.md) 保留到后续章节。此次没有生产代码、正式地图、存档格式或美术资产提交。仅外置包启用 M01 visualEastNeighbor=M04,3 和 M04 visualWestNeighbor=M01,-3。

使用现有 32×32 图块。坐标以 Tiled 左上为原点。保留东口 (44,18)、返回点 (43,18)、西口 (2,13)、进入点 (3,13)。原两列木墙在路中改画为两格宽水道，两岸木台对齐，碰撞仍在水上。北端以树木收边，南端连河。原 investigation_open 未满足时仍为劝返对白。岸边未增加任何逻辑阻挡，原六芒星旁可走小段栈台，跨水只能触碰传送。树冠在 Foreground，树干在原有不可走格。渡口原 (10–13,17–18) 的标记纹理由木板替换，向西至 (7,16) 增加静态前沿，让村口可见。调查范围和激活条件未改。返程可见村内客栈屋顶。真实行走中的相机跟随、视觉距离、场景遮挡和雨夜效果留待实机。

## 核对记录

原 B3 ZIP SHA-256 14b40b126616ddd0697239fff24e34cb80875a160614e4d97326470732e35815，70/70 内容文件与 [B3 §5](d26-09b3-chapter-art.md) 的 SHA-256 一致。独立文件 rpg-next-D26.09C3-B1b.zip 为 2866964 字节，SHA-256 16a5f372288790c652e165ef55b60239e79652473d9764510ba76b701aa71393。ZIP CRC 及包内清单核对通过。73 个文件，70 个为内容文件，另有 README、校验脚本和清单。67 个内容文件原字节保留。以下为全部差异。

| 文件 | 字节 | SHA-256 |
| --- | ---: | --- |
| content-pack.properties | 2280 | 3a2c91e941308ca8f612aefd39af08991b57ee3b1b99d14113d3513f50348013 |
| maps/chapter-01/m01-qingxi-village.tmj | 22725 | 75ac5bfe55b8c313cbbff4b3f8d672667586559d35e5a1812ff2c02ec1278e30 |
| maps/chapter-01/m04-east-bank.tmj | 15135 | 2a471db68d63c2f66cc9182146994a5cd9dfac0a3d3f52665274813b22cb2a76 |

[测试数据](../../engine-gdx/src/test/resources/b1b/seam.csv) 列出原 GID 与目标 GID，M01 42 格次，M04 56 格次。对每行在对应静态层的 row × width + x 校验原值后写入目标值，再加上述互逆属性。两图全部对象层保持原值。图集仍为原 B3。静态取景使用原图块拼接，未包含动态人物或实时光照。

[VillageBankSeamTest](../../engine-gdx/src/test/java/com/valuetodays/rpgnext/gdx/VillageBankSeamTest.java) 在测试临时目录外置导出正式图，重放同一份差异，分别核对两侧地标、八图空间数据以及真实游戏逻辑拒绝出村、调查开启、往返和两侧存读档。CI 使用随仓库的测试图集，不读取私人 ZIP。实际工程结果见关联 PR 的 FULL XML 和审计。

## Windows 集中试玩

将 ZIP 解压到独立目录，不覆盖历史候选。使用 JDK 25 和 PowerShell 7，在仓库构建 :launcher-desktop:installDist。运行候选外层 Verify-ArtCandidate.ps1，参数 -Repo 指向仓库，-Visual 启动试玩。脚本核对清单并使用临时 user.home，检查外置内容 revision 后启动。直接指定内容目录时必须指向内层 content-pack。自检通过只表示能加载对应版本，需同时使用含 B1a 的引擎。

- 新游戏在调查开放前触碰东口，检查劝返和水边界。调查开放后从村内沿路向东，观察树、河岸和渡口木板。确认对岸无提前显示的调查或交互标记。
- 触碰原东口进入东岸，检查朝向、落点、村内屋顶与渡口木板。到旧渡口调查，再从西口返村，确认没有反复传送或误触章节出口。
- C3-11/15 的实机验收与 B 批次整体验收分开记录。保留所有未验收 Issue。
