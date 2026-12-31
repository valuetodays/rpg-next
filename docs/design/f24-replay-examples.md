# F24.04 从剧情事件定位重放样例

2026-12-31 · 基线 `f215cc4c3648c33e41c7dcfa9c8404ea291c4556`。承接 [F24.03 §5](f24-route-diagnosis.md)、[F12 离线浏览器](f12-story-authoring.md)、[F13 重放](f13-story-verification.md)。[使用说明](engine-instruction-reference.md)列出完整命令。

## 1. 入口与证据边界

剧情浏览器原有完成路线和脚本行号报错。缺口在于从事件找到可执行样例及其条件。仅为两处已有实际路线的事件关联样例。正式内置报告负责加载内置包并绑定样例，外置报告、复制出的同版本内容和 F12.08 清理候选都不借用。覆盖记录仍来自 StoryCoverage，显示样例不增加覆盖数。

- [kite.story](../../engine-gdx/src/test/resources/f13/kite.story) 沿用原脚本。新局开始，在调查已开启、队员已加入、纸鸢已接取的条件下通过 REGION 交互触发 M04/kite_tree。战后核对纸鸢旗标、演员退场、任务和存读档。
- [warehouse-both.story](../../engine-gdx/src/test/resources/f13/warehouse-both.story) 用 checkpoint 08 在临时目录重建完整路线再读档。检查 M05、两条调查旗标、仓房尚未解决、队员和敌人。通过 ENTER 进入 M05/warehouse_battle_both，检查每位队员各获 12 经验、银两增量为零、胜利确认后尾段尚未提交、事件完成回执、三项旗标、敌人退场和读档。其他三个仓房入口只有各自的覆盖证据，不能复用这个起点。

## 2. 实现及验收方法

[ReplayExample](../../engine-gdx/src/test/java/com/valuetodays/rpgnext/gdx/ReplayExample.java) 集中维护受控 ID、事件键、起点、触发命令和遭遇。HTML 与开发重放读取同一份 UTF-8 测试资源。触发及战斗行须唯一。报告按原文件行号显示，脚本与命令均转义。浏览器不执行终端命令，不需要网络或剪贴板权限。

1. 两条命令通过 StoryReplay.main 真实执行，临时档由原入口清理。坏例只在内存副本替换遭遇，核对错误中的文件、地图、原命令、真实遭遇与物理行号。
2. 拒绝未知样例、缺少名称、路径冒充、额外内容包参数和歧义行。复查相同版本的外置副本、综合试玩包和清理候选。
3. 对正式离线报告逐行核对样例和入口。沿用 Windows 托管 Chrome 独立临时配置验证选中命令、展开脚本、触发行与报错行定位、跳转后无错误入口。仅看到 STORY_DOM_PASS 才记录该项已运行。
4. 正式内容、存档、战斗规则和桌面发行包保持不变。无图像开发，无真实玩家验收。

## 3. 实验与验收证据

[PR #387](https://github.com/valuetodays/rpg-next/pull/387) 的 PR CI [#1012](https://github.com/valuetodays/rpg-next/actions/runs/52941330815) 和独立 Main CI [#1013](https://github.com/valuetodays/rpg-next/actions/runs/52942422255) 均 FULL SUCCESS。代码基线 `ebfe1277e64785c9bc555fe36ecc8c55fa30d1a5`。每轮 199 XML、1004/1004（Core 419、GDX 585），零失败、错误和跳过。保留 #1009 的 1000 个测试标识，新增 4 项。F15 的 205 行、F21 九组及 F23、F24.00–03 既有实验均与基线一致。

| 样例 | 执行结果 | 临时副本的故意错误 |
| --- | --- | --- |
| kite.story | 37 步，恢复至 M04，取得纸鸢 | 第 31 行，M04，预期的错误遭遇与实际 kite_robbery 不符 |
| warehouse-both.story | 30 步，恢复至 M05，三项旗标均为真 | 第 15 行，M05，预期的错误遭遇与实际 chapter_hired 不符 |

两份 XML 均有 STORY_DOM_PASS。托管 Chrome 选择纸鸢命令，在仓房样例中定位第 12 行触发和第 15 行战斗，切换到无调查入口后没有样例。实际网页选择了命令文本，未写入系统剪贴板。重放验证直接调用 Gradle 任务对应的 Java 主入口，未单独启动两次 Gradle 命令。正式覆盖仍为地图 8/8、演员 21/30、完成事件 112/131、选择 4/4、任务步骤 24/24、战斗入口 5/5、恢复点 9/9。

### CI 与制品

- PR base `f215cc4c3648c33e41c7dcfa9c8404ea291c4556`，head `03e3ab3ddfdd3fdb63eafd7fe212e555f28c6247`，合并预览 `9ffad2c9ca6093046d8f1f8d8668bf7a523122c5`。独立 push 的 base 同上，head 与 checkout 均为代码基线。两次各 6 个测试源文件、2 个测试资源及 2 份文档。
- plan-shadow、windows-full、scope-audit-shadow 和 build 均通过，五个 Windows 阶段全部成功，审计零错误。核对试玩隔离、内容升级与回退、原生启动器升级与回退、Unicode 自检。空格及 Unicode 路径启动游戏均因 CI 缺少可用 WGL/OpenGL 驱动而 BLOCKED_ENVIRONMENT。未进行玩家试玩。
- 逐个核对制品归属、大小、SHA-256 及 ZIP 完整性。测试标识按模块、类、用例名以制表符连接、排序、逐行 LF 的 SHA-256 均为 `2c13bbf5e93ff59b3f0f9bcbb45a4ba1e2d95f2c1240fc784bb0fc60e20890f9`。对照 #1009 的 25 组输出及 PR 与主线的 26 组输出，排序后归一化 JUnit 临时目录编号、起止时间和耗时，业务结果一致。

| 制品 | PR CI #1012 | Main CI #1013 |
| --- | ---: | ---: |
| ci-scope-audit | 18321020093 | 18320706550 |
| content-update-evidence | 18320985383 | 18319718753 |
| ci-scope-plan | 18320740455 | 18319897523 |
| desktop-evidence | 18320461567 | 18320568542 |
| test-reports | 18320062474 | 18320941196 |
| native-content-evidence | 18319179409 | 18320242993 |
