# D23 外置内容包

## 目标与实施边界

普通内容更新不重新编译 Java，不替换 EXE。先完成 D23.01 内容源与版本清单，再实施 D23.02 真实外置贴图/人物资源引用和渲染，D23.03 独立发行目录与发布/回退验证。关闭程序后更新并重启；暂不支持热加载，不开发第二章，不发布 RC2。

## D23.01 清单与启动

根目录 content-pack.properties 使用严格 UTF-8 key=value，format=1、engineApi=1、packId=rpg-next、revision 为人可读的版本标识。base/chapter/art 指定现有逻辑与临时艺术角色配置，maps 列出地图 ID，map.ID 指向 TMJ，assets 列出资源文件。相对路径使用正斜杠和 ASCII 字母数字、下划线、点、连字符；根目录本身可含空格和中文。拒绝绝对路径、空段、父级跳转、重复路径（不区分大小写）、未知/重复键、错误版本、地图 ID 不匹配及指向根外的符号链接。每次只选择一份完整内容，不混用 JAR 和外部文件。

正常启动参数 --content-dir=PATH；不指定使用 JAR 内清单与默认内容。--self-check 支持同一参数（原 smoke receipt 环境变量仍必需）；--export-content=PATH 从内置内容导出完整模板，要求目标不存在且父目录存在。导出失败尝试清理新目录，不覆盖已有目录。导出模板不是发布/热切换机制。启动先检查版本、必需文件、地图空间引用、剧情、物品/战斗/商店引用、艺术映射与新游戏稳定边界；错误报告包含根目录及原因，不静默回退。实际游戏和自检使用同一加载器。旧诊断地图预览保持内置。

当前支持同一游戏身份 rpg-next 的内容版本；同一存档位置，更新应保留稳定 ID、兼容标记与地图状态，既有存档恢复校验继续生效。任意不兼容内容版本不承诺可读旧档；后续增加发行与回退规范。地图清单不再由 Java 固定五个路径。TSJ/PNG 本增量随模板复制并检查存在/非空，尚未作为实际地图渲染输入；目前仍是程序临时美术与合成音频，不宣称已完全外置图片。

验收：默认加载、导出至含中文空格目录、编辑外部地图显示名称后重新加载、新游戏使用新名称、内置内容不变、缺失文件不回退、版本/重复键/路径/地图 ID/引用错误拒绝。完整 CI 与实际桌面发行验证分别记录。


## D23.02A — 外置地图图集实际渲染

正常游戏通过清单中的 TMJ → 相对 TSJ → 相对 PNG 引用加载实际图集。允许 Tiled 的相对 ../，但归一化不得越出内容根，TSJ 与 PNG 必须列在 assets 且使用同一内容源。当前支持一个外部规则网格图集/地图、方格、无 margin/spacing、无 Tiled 特殊 tile 元数据或翻转 GID；检查图集尺寸、列数、tilecount、地图格尺寸、所有 GID 范围与完整 PNG 解码（最大 4096×4096、32 MiB 编码文件）。加载后保存验证过的 PNG 字节，GL 创建纹理时直接使用这些字节，不重新读取磁盘；按 TSJ 格子生成 TextureRegion，最近邻采样，退出释放共享纹理。原诊断预览仍使用程序临时色块，正常第一章已改为实际图集。碰撞与人物占用仍来自逻辑地图，与图片独立。新增换图集像素验证、错误图片尺寸/编码、越界/未声明引用和 GID 失败测试；尚无真实 GL/桌面证据。D23.02B 人物独立 PNG/帧映射随后实现，正式人物设计仍为后续专门阶段。


## 已核验基线与后续顺序

- D23.01: `2b112ce9db6c903169305f44fdd75ffd6cfbdac3`，[CI 49851749697 SUCCESS](https://github.com/valuetodays/rpg-next/actions/runs/49851749697)。
- D23.02A: `72d0be46f11f4c9ba5922fabd5c0ab4abafcefa2`，[CI 49852502545 SUCCESS](https://github.com/valuetodays/rpg-next/actions/runs/49852502545)。Build and test 与测试报告上传成功，Windows 候选包及桌面 smoke 跳过。已验证 PNG 替换后的渲染输入，不等于实际桌面画面通过。
- 下一步 D23.02B：检查 StoryArtPlan / StoryArt / StoryGame 的角色 ID、Role、方向/帧、Pose、地图/战斗/菜单调用；以稳定 ID 引用外部 PNG 和帧矩形，保留共享临时模板，支持独立角色替换；校验资源声明、尺寸、帧边界、透明图像、方向/姿态缺失策略及生命周期。测试真实源切换与旧内容兼容，不改变碰撞/战斗/存档。不在本阶段锁定正式美术造型或大规模生产角色图片。
- D23.03：独立发行目录、明确外置内容选择及兼容策略；验证同一 Java 二进制前后读取不同内容版本、非法版本拒绝、关闭后替换/回退、原有存档兼容与独立发布。当前尚未实现完整独立发行布局。
- D24：集中实际桌面试玩及完整流程验收，不以 CI 代替视觉、音效、操作或最终用户验收。


## D23.02B — 人物 PNG 与动画帧

清单 assets 声明 PNG；art 文件新增可选 sprites 列表、sprite.ID.image（包根相对路径）、sprite.ID.size=W,H、sprite.ID.standing=x,y,w,h、可选 sprite.ID.pose.WOUNDED 等非 STANDING 姿态。每组为 3 列帧 × 4 行方向（DOWN, LEFT, RIGHT, UP），左上原点，坐标为像素，全部帧必须位于图片内。roleSprite.ROLE 指向共享模板；actorSprite.ACTOR_ID 优先覆盖，未知资源/人物/重复键拒绝。未指定图片的旧配置使用原程序占位；已指定图片但未配置某姿态则对同一外置站姿帧应用原有临时变换，不回退到 JAR 图片。专用姿态帧按原脚底锚点绘制，不重复变换。保持现有 0..2 逻辑帧、两格高渲染、碰撞和存档独立；目前网格规格是临时技术约定，不是最终人物美术规范。PNG 必须在清单内、尺寸匹配、可解码且有 alpha 通道，复用 D23.02A 限制；验证后快照供 GPU 创建，每张 PNG 只创建一份纹理并释放。地图演员/遭遇标记、战斗、人物菜单统一按稳定 ID 渲染；同一剧情角色若拥有场景 ID liuqinghe 与队伍 ID healer，需在 art 文件中分别绑定同一资源 ID（不自动猜测别名）。默认 96×2304 临时九角色图集随内置与导出内容，沿用原始占位设计，栅格化有细微差别；正式设计另行实施。新 CI 待核验，桌面画面与 GPU 证据仍待 D24。


## D23.03A — 版本目录、独立更新与回退

D23.02B CI [49854173506 SUCCESS](https://github.com/valuetodays/rpg-next/actions/runs/49854173506)。发行目录新增 game-content/active.txt 与 game-content/versions/<revision>/。每个 revision 是完整内容包，不覆盖已安装版本；安装只复制清单声明的文件到同文件系统临时目录、完整校验后原子移动到新版本目录，不自动激活。--content-home=PATH 指定版本仓库；--init-content 初始化内置版本，--install-content=PATH 安装新版本，--activate-content=REV 验证并原子替换 active.txt，回退只需再次激活旧版本。安装与激活仅在游戏关闭时进行，约定单写者，不支持并发发布或运行中热更新；失败不覆盖旧指针或旧版本。已安装目录按不可变约定管理，不提供防篡改签名或自动下载；不支持原子移动的文件系统拒绝操作。revision 目录名使用小写安全字符，拒绝 Windows 设备名和尾点；指针/版本根链接及根外目标拒绝。显式 --content-dir 仍支持直接编辑测试，不与显式 --content-home 混用。jpackage 启动器从自身路径定位相邻 game-content，缺失/非法内容不静默回退；非打包开发默认内置，诊断模式保持内置。Windows 打包脚本初始化外置目录并验证自检回执 revision，实际 jpackage/EXE 及 Unicode 路径验证仍待后续授权的发行验收，不在 push CI 打包 RC2。普通 CI 新增 installDist 后同一套 JAR 多进程初始化/更新/失败/回退实验，保存 SHA-256 前后比对及回执；JUnit 使用真实二进制 SaveFile 验证兼容内容往返读档。内容更新应保留稳定 ID 与可读存档；不是对任意不兼容版本的存档保证，更新前备份存档。新 CI 待核验。现有合成音频、道具和部分 UI 仍为程序占位，不等于所有资源已完全外置。


## D23.03B — 原生启动器工程验证

D23.03A 的两次 CI 均已成功：[49855269979](https://github.com/valuetodays/rpg-next/actions/runs/49855269979)、[49855373504](https://github.com/valuetodays/rpg-next/actions/runs/49855373504)。后者同时断言 content.source=external，内容更新/拒绝/回退及 JAR 哈希不变，磁盘存档兼容测试通过。新增 tools/verify-native-content.ps1，使用已构建 installDist 的同一套 JAR 生成临时 Windows jpackage app-image，实际 EXE 通过自身路径定位相邻 game-content，在不同工作目录、含空格安装路径、无系统 JDK 环境下验证内容初始化/安装/激活/非法目标拒绝/回退。每次自检断言外置来源、revision、amd64 与内置 runtime；比较 EXE 及 app 文件 SHA-256 前后一致，上传独立证据，不上传程序、不制作 RC2/发行 ZIP。新 CI 尚待验证；不等于图形窗口、完整 Unicode 路径、发行 ZIP 或用户验收通过。


D23.03B 错误路径修正：CI 49856142337 首次原生实验在 missing 激活时正确抛出 IOException，但 GUI 启动器 Failed to launch JVM 后 90 秒超时；可能为原生错误弹窗（尚未实际观测）。headless 管理命令及 self-check 的预期 IO/运行时错误由 Java 主入口处理，写 stderr（CONTENT_COMMAND_FAILED 和堆栈）并明确退出 2，正常图形启动仍保持原行为。保留完整拒绝/指针不变/回退/哈希断言，不把超时算通过。新 CI 待核验。


D23.03B 修复 CI [49857536421 SUCCESS](https://github.com/valuetodays/rpg-next/actions/runs/49857536421)，headless CLI 拒绝退出 2、原生 EXE 更新/回退及程序 SHA-256 比对已验证；native-content-evidence artifact 17026504907。D23 工程完成，桌面实际窗口、中文安装路径及玩家体验仍需 D24。参阅 [集中验收规范](../release/chapter-01-acceptance.md)。

## OBJ-01 E02.05

可选 opening 指向严格 UTF-8 镜头列表，随清单导出、安装、激活、回滚，旧清单默认原版；显式缺文件拒绝。详见 [序章配置化](obj-01-e02-05-opening-configuration.md)。
