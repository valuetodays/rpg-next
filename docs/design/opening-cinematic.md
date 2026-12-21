# D24.04 — 第一章独立雨夜开场序章

## 目标

在标题界面开始新游戏后，先播放一段约 12 秒的表现层序章：沈舟雨夜赶路、闪电照出远处黑影、进入临溪客栈、切至「次日清晨」，随后进入现有第一章开场。

本阶段只增加开场演出，不重写或重新编排第一章既有剧情。

## 不可破坏的基线

- `chapter-01-map-content.properties` 的 `initialMap=M01` 保持不变。
- `GameSession.newGame()` 仍是唯一正式新游戏初始化入口；序章结束或跳过后才调用它。
- 序章播放期间不创建 `GameSession` runtime，不写入剧情 Flag、任务状态、背包、人物状态或存档。
- `M01` 原出生点、现有开场事件、NPC 对话、触发条件和任务目标保持不变。
- 从标题界面读取手动/自动存档不播放序章；暂停菜单重启等非标题新游戏入口不被改写。
- 序章跳过与自然播放完成必须落到同一个 `session.newGame()` 路径。

## 时间线

| 时间 | 画面 | 表现 |
|---|---|---|
| 0–4.2 秒 | M01 青溪村道路 | 夜色、暴雨，沈舟从村道东侧向临溪客栈赶路。 |
| 4.2–6.5 秒 | M01 客栈屋檐附近 | 闪电短暂照亮画面，远处出现不具名黑影；播放独立雷声。 |
| 6.5–9.7 秒 | M02 临溪客栈室内 | 镜头切入室内，沈舟进门，雨声逐渐衰减。 |
| 9.7–12 秒 | 黑屏字幕 | 显示「次日清晨」，雨声停止。 |

序章只使用现有 M01/M02 Tiled 地图、现有人物占位绘制、雨夜覆盖层和程序合成音效。黑影是临时剪影，不赋予角色 ID，不暗示其身份。

## 输入与声音

- 标题界面按 Enter 开始序章。
- 序章中按 Enter、Space 或 Esc 可立即跳过；跳过键不会传递给正式游戏，避免误移动或误交互。
- M 静音功能在序章期间仍然有效。
- 雨声作为独立 ambience 层播放；室内衰减，黑屏字幕阶段停止。
- 雷声为独立、确定性生成的 WAV cue；音频后端不可用时，序章和正式游戏仍可继续。

## 实现边界

- 新增 `engine-gdx` 表现层 `OpeningCinematic` 状态机；不向 `engine-core` 增加剧情或新游戏规则。
- 序章使用独立 `ExplorationCamera`，不得改变正式探索相机状态。
- Tiled 绘制复用现有图层渲染，但允许注入独立相机。
- 角色、天气、音频资源仍由现有资源所有者创建和释放。
- 不增加外部素材，不制作正式人物美术，不修改内容包格式或存档格式。

## 自动化验收

1. 状态机验证时间线、地图切换、雷声只触发一次、室内雨声衰减、黑屏卡片、跳过和非法时间输入。
2. 音频测试验证雷声 WAV 确定性、PCM/WAV 结构、时长和振幅边界。
3. desktop smoke 在真实 StoryGame update 路径中按 Enter 开始，验证序章期间 `session.mode=TITLE` 且 `runtime=null`；下一帧按 Space 跳过，验证进入 `chapter.initialMap()` 且可正常存档。
4. 保留原有标题、M01 探索、暂停、存档/读档 desktop smoke 断言。
5. `./gradlew clean test build` 与 GitHub Actions CI 必须通过。

自动化与 CI 不等于实际听感或视觉质量验收；有图形设备的 Windows 实机回归应作为第一章集中验收的一部分，不要求用户逐项测试。

## 明确不做

- 不修改 M01 现有开场或任何现有剧情台词。
- 不把序章变成 `GameSession` 模式、可存档地图或正式事件。
- 不创建新的 NPC、任务、Flag 或人物身份。
- 不在本阶段扩展第二章或制作最终角色图像。

## D24.04 合并及用户实机验收（2026-12-17）

[PR #3](https://github.com/valuetodays/rpg-next/pull/3) 已合并至 main，代码基线 `f4a2ce3c248d30ad91537b568a6747d029b507cc`。[CI #197](https://github.com/valuetodays/rpg-next/actions/runs/49982354016)、[#198](https://github.com/valuetodays/rpg-next/actions/runs/49982867142) 及合并后 [#199](https://github.com/valuetodays/rpg-next/actions/runs/49983494093) 均 SUCCESS；构建测试、JAR/native 内容更新回退和 Unicode self-check PASS；hosted WGL 两路径窗口仍 BLOCKED_ENVIRONMENT。

用户实机反馈：雨夜赶路、雨滴/闪电/黑影/雨声/雷声、进入客栈、次日清晨自然衔接原 M01、Space 跳过、正式游戏移动/对话/菜单，6/7 项 PASS；旧存档从标题加载且不重播序章一项 NOT TESTED，没有报告失败项。合并前后 engine-core 与 engine-gdx/src/main/resources 下 82 个文件 Git blob SHA 一致，无新增、删除或修改；标题 L/A 仍直接调用原 load/restore，只有 Enter 创建 OpeningCinematic。代码核对不是旧存档实机验收，后者留到下次集中验证，无需用户单独重复操作。序章演出及原开场衔接验收通过，旧存档实机兼容验证未关闭；不声称全部验收完成。占位美术仍非正式资产。

后续按用户最新决定：Issue #1 M05 长按移动暂缓，等待其它地图观察，不修改移动引擎；优先 Issue #2 许砚/客栈老板剧情进度台词及章节出口可理解性，不改变现有开场和已通关主线条件；再整理支线集中验收，最后决定第一章冻结。不开发第二章、不打包 RC2。

## E02.05 配置化补充

原序章已迁移为有序外置镜头，保留 D24.04 保护规则、默认镜头参数及真实用户旧证据，见 [E02.05](obj-01-e02-05-opening-configuration.md)。新版本集中实机验收待执行。
