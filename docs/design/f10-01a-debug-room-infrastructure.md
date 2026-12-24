# F10.01A · 独立调试小屋基础设施

日期：2026-12-24。关联 Issue #132、[F10 正式计划](f10-playtest-feedback-and-implementation-plan.md)。
用户明确授权启动 F10.01A。实际基线 main `950bc8589fbb9eace03895f6e9827f1f17433536`，PR #135 已合并，
[main CI #469](https://github.com/valuetodays/rpg-next/actions/runs/51550104716) DOCS SUCCESS；plan/audit/build 成功，Windows 按 DOCS 策略未执行。F09 的 443 JUnit + 35 policy 基线保留，玩家验收未通过。Protect main #30390551 active、PR-only、required build、no bypass。

## 审计与技术决定

- EventFixtures/ExperimentMap 属于实验碰撞与事件模型；BlockoutMapPreviewGame 只预览 Tiled 几何，不能替代生产 UI。
- 正常 Lwjgl3Launcher 的 --content-dir 会读正式用户存档；--desktop-smoke 使用合成输入、短期临时目录与固定脚本，不适合人工反复测试。安装内容入口不参与本设计。
- 选择 **Gradle 测试类路径上的独立开发启动器**，不新增正式 launcher 参数。复用经同一 StoryContentBundle 校验的 manifest、Tiled、外置事件及 StoryGame 真正移动、对白、存档与渲染。
- 专用文件在 engine-gdx/src/test/resources/debug-room；仅共享生产冻结的基础规则、分类 JSON 与现有占位资源（明确 allowlist），不读正式场景、正式存档和安装目录。独立源缺失时失败，不回退至生产地图。正常 manifest、导出和 Windows app 不包含该小屋或启动器。
- 一间 12×8 有碰撞的室内，唯一 ID DEBUG_ROOM，出生 (2,2)、朝下；探针单格 (2,1)。E 触发真实可重复对白，确认后设置 debug_probe_seen。兼容既有 loader ending flag 校验，明确只将 story_finished 写 false，不触发结章。
- IsolatedStoryRun 每次创建新的临时存档目录，新的 GameSession，独立初始角色、背包、余额、进度。不更改 user.home。正常退出清理本次两个存档；异常强制结束可能遗留独立临时目录，不会被正常入口读取。R 在稳定探索时重新创建 session 并删除本次两个存档，不能中断对白或交易；无需 F1/F2。新旧场景和 UI 资源反馈分离；普通模式不响应 R。
- F10.01A 只做入口、地图、状态重置、真实输入样板。F10.01B 才增加获得/消费银两和物品、宝箱、商店等功能点；后续新增引擎能力按原计划，不在本阶段更改反馈时间或位置。

## 启动与验收

在仓库根目录 Windows Git Bash：

```bash
./gradlew :engine-gdx:debugRoom
```

首次需解析已有 Java 25/LibGDX 依赖，预计 1–3 分钟，缓存后通常 10–30 秒（不含窗口保持打开时间）。正常退出关闭窗口。只在源码工作区运行，不通过正式发布 EXE。

方向键移动，E 交互，Esc 普通菜单，Enter/Space/E 继续对白。出生时面向调试探针，直接 E。R 仅稳定探索时重置，终端显示独立临时存档路径。已使用现有占位资源，未制作美术。

新增自动化覆盖：真实 content load、正式导出不含调试资源、E 输入反复对白、真实存档往返、R 所用的 session reset、两个同时存在的独立 run、双向存档身份不兼容、对白中拒绝 reset、正常退出清理。不修改原有测试。完整 FULL PR/main CI 待实际核查；真实桌面与玩家验收不能由自动化代替。F10.01B 必须等待准确 FULL gate 通过。

## 正式工程验收记录

[PR #136](https://github.com/valuetodays/rpg-next/pull/136) squash merged at `38bf2ed6146ef7252d16127d2018e2316139e1e8`；[PR CI #470](https://github.com/valuetodays/rpg-next/actions/runs/51551971724) 与 [main CI #471](https://github.com/valuetodays/rpg-next/actions/runs/51552625189) FULL SUCCESS。两次实际 XML 各 447/447（235 core、212 gdx），0 failure/error/skipped，DebugRoomIsolationTest 4/4（PR 0.349s / main 0.288s）。实际 audit errors=[]，五工程阶段、plan/audit/build 均 success；delivery skipped，真实桌面 BLOCKED_ENVIRONMENT。PR head `f053ace6d2210ee5747797644c9cc63dcd110f01`、base `950bc8589fbb9eace03895f6e9827f1f17433536`、merge preview `0a4607e328ad7765d4b4b353e068c8526298e171` 合并前复查、Ruleset active/no bypass。[PR XML](https://github.com/valuetodays/rpg-next/actions/runs/51551971724/artifacts/17754686284)、[main XML](https://github.com/valuetodays/rpg-next/actions/runs/51552625189/artifacts/17753483709)、[PR audit](https://github.com/valuetodays/rpg-next/actions/runs/51551971724/artifacts/17752669226)、[main audit](https://github.com/valuetodays/rpg-next/actions/runs/51552625189/artifacts/17754627563)。F10.01A 工程验收通过，集中实机/玩家验收仍待执行。F10.01B 已授权，详见 [F10.01B](f10-01b-debug-room-stations.md)。
