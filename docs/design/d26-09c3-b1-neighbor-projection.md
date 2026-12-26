# D26.09C3 B1a · 可选横向静态邻图投影

## 1. 实施边界

依据 [B0](d26-09c3-b-map-continuity-plan.md)。B0 main `66b344652b607edae3d4a08b7a46a7df72290011`、Main CI #646 DOCS SUCCESS。工程前基线 A 585/585，五项玩家 PASS。本阶段只实现 B1a，不宣称 B1b/整批 B 或 C3-11/15 已验收；不改变正式 v22、历史 B3、地图资源、高清母稿、ZIP、剧情、碰撞、触发器、门禁、原传送点、存档/CI/Ruleset；不关闭反馈 Issue、不启动其它批次。

## 2. 数据配置

使用 Tiled 地图级字符串属性 `visualEastNeighbor` / `visualWestNeighbor`，值 `mapId,offsetY`，Y 为 Core 左下原点的 tile 位移。缺配置默认禁用。初版有意仅支持横向相接，非通用多地图世界；不递归投影。相邻地图以东西外边界相接，双方映射必须互逆，禁止自身、未知目标、不匹配 tile size、零垂直交集、错误格式和重复属性。

未来独立样板配置（不在正式图中写入）：M01 east `M04,3`；M04 west `M01,-3`。此偏移源自两图尺寸 48×36、44×28 和道路行差5。实际候选需再核实地标、视觉墙、门禁表达。

## 3. 初版投影与相机（后续修订见文末）

仅复用已加载的相邻地图 Ground、Ground Decoration、Entities、Foreground tile layer 和各自 atlas；不创建另一逻辑 session、不绘制邻图动态角色、对象、事件、任务、敌人或交互标记。当前逻辑图、碰撞、地图目录及全部事件数据保持独立。

保留原逻辑视口 690×337 及现有缩放规则。仅明确开启的边允许接近边界时前瞻；邻图完整覆盖当前纵向取景才允许扩展，最多把相机中心移到接缝，实际裁剪包含小数 tile、shake 水平位移限制。目标地图载入时相机即时重定位，图内沿用平滑跟随。序章继续旧入口；无配置的地图保留旧行为。

## 4. 验证

六项新 JUnit：旧地图/相机兼容；与正式地图的碰撞逐格、触发/区域/出生/角色及 portal 对照；拒绝无效及非互逆配置；两侧原出口相机与换图 snap；静态 atlas/GID 取景、互逆坐标及半屏裁剪；纵向覆盖与多视口宽度的边界。实际两轮 FULL 均 591/591，原测试保留；精确证据见 §6。此为无 GPU 的逻辑测试；Windows/B3 实际画面、树/屋顶/木板、两侧视觉墙清理与门禁辨识需 B1b 隔离候选和实机验证，不在本候选标 PASS。

## 5. 下一步

已确认精确 PR/Main CI 成功，下一步独立 B1b 基于原 B3 只读构建候选，保留源 hash 与差异清单；先解决静态地标和视觉墙表达，不移除碰撞或改原出入口以换取视觉效果。待完整可运行样板才请求玩家一次集中对照。

## 6. 工程验收归档（2026-12-26）

PR #218 / [PR CI #647](https://github.com/valuetodays/rpg-next/actions/runs/51942895206) / [Main CI #648](https://github.com/valuetodays/rpg-next/actions/runs/51943271734) FULL SUCCESS。工程 main `01ca9e3ea48a30fd2ae3b54bcdb956ed87474dc6`，PR head `760777fa1389dcb94151814ccc4ee4f90aa02c1c`，base `66b344652b607edae3d4a08b7a46a7df72290011`，PR checkout `64240c55a6e93c21da1641b259f9df7883caab9e`；实际合并 tree `8ad607e0c8bd728462268e87c431fd68e30cfd95` 与候选一致。两次实际 XML artifact 17910615636 / 17909494903 CRC 正常，591/591（265 core、326 gdx），0 failure/error/skip；NeighborMapProjectionTest 6/6。audit 17910163011 / 17909274918 CRC 正常、FULL、精确 checkout/head/base、五阶段 success、errors=[]、required build success、desktop BLOCKED_ENVIRONMENT、delivery skipped。[实际证据](https://github.com/valuetodays/rpg-next/pull/218#issuecomment-8092287567)。

原 B3 ZIP 已从独立归档只读重新验证，SHA-256 `14b40b126616ddd0697239fff24e34cb80875a160614e4d97326470732e35815` 完全一致；原 70/70 内容文件路径、字节数、SHA-256 与 B3 §5 完全一致。静态取景（非实际 GDX）确认双方原港路、屋顶、真实图集：双侧 GID13 木墙阻断视觉；原 M04 x10–13,row17–18 GID16 实际图形为金色标记而非木板，需 B1b 复用现有木板 GID4；可见木板只有视口边缘，需谨慎延展码头静态地表。原 M01 east_exit_locked 仅 SAY，不回推玩家，不能用隐形墙取代原碰撞。B1b 独立候选、实际视效与 C3-11/15 均尚未验收；先解决清晰边界，保留原事件区域、门禁、坐标，若确实需要改变逻辑坐标/范围另行评估，不擅自改变。

## B5a 后续 · C3-22、C3-23

[实机反馈](d26-09c3-playtest-feedback.md) 已先通过 #230 归档，PR #671、Main #672 均 DOCS SUCCESS。以下规则取代初版的整屏高度门槛与横向前瞻。

- 镜头横向范围只由实际视口宽度、地图宽度和已配置的邻图宽度决定。邻图最多显示半屏。沿岸上下走不会再因视口某一行超出邻图而整片收回。实际重叠行仍取原地图静态层，空缺行仅从最近一行延长 Ground 与 Ground Decoration，不复制 Entities 或 Foreground，不新建逻辑地图。
- 以青溪村为例，东岸图相对向上 3 格，南侧空出 3 格，北侧 5 格。当前素材在南侧延伸水面、北侧延伸草地。使用这项机制的新地图应把可连续延展的地表放在边行，将树木、墙等放在上层。
- 开启邻景的地图横向跟随已插值的镜头锚点，保留外边界限制、纵向跟随与震屏裁剪。普通视口宽 690，人物在 M01 第 44 列或 M04 第 3 列中心时（列号从 0 起）距接缝 112，邻图可见 233。码头第 7 列在村内第 44 列才开始露出。未配置地图及序章仍走原路径。
- 保留旧测试场景，按新的居中要求调整原先要求贴接缝、整片收回及提前看见码头的断言。增加南北往返逐行覆盖、双向水平移动、停步和调试步速回归。未更改地图、村西出口、事件、传送、存档和资源。

### 复验

更新 main 后用 [B5a 手动解压目录](d26-09c3-b5-playtest.md) 原命令启动。沿装备铺东侧水岸上下往返，观察水面宽度与边缘填充。再从临溪客栈向东出口走，按住、松开左 Shift，并原路折返。检查人物与视口中心的横向距离，调查开启后从东岸反向检查。

### 2026-12-27 · Windows 玩家复验 PASS

玩家反馈“全部正常了”。装备铺东侧沿岸上下移动时视野连续（C3-22），从临溪客栈向东出口行走时人物保持水平居中（C3-23），左 Shift 加速跟随正常。本次复验只覆盖上述镜头表现，村西对外道路 C3-10 继续暂缓。

修复基线 [#231](https://github.com/valuetodays/rpg-next/pull/231) · `f2cbfa397d01264b498b8a4ca90780d4383d6397`。[PR CI #673](https://github.com/valuetodays/rpg-next/actions/runs/51970950044) 和 [Main CI #674](https://github.com/valuetodays/rpg-next/actions/runs/51971481281) 各 FULL 614/614，桌面画面由玩家实机确认。
