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
