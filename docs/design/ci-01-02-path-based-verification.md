# CI-01 / CI-02 · 仓库目录盘点与按变更范围验证

2026-12-24 · 设计提案 · 盘点基线 [main bd223951](https://github.com/valuetodays/rpg-next/commit/bd223951a6fcc4d6bbc774e6230c6504663009fb)

**建议保留三个 Gradle 模块和现有资源位置。** 第一版仅让明确的说明性文档走轻量检查。按 PR 全部净变更判定，任何其他路径都保留完整验证。无需先搬目录。

本文没有启用豁免。现行 [AGENTS.md](../../AGENTS.md) 临时门禁继续有效。本文不变更工作流、分支保护、验证脚本、资源或产品范围，不启动 F08、正式美术、第二章或 RC2。

## 1. CI-01 实际依赖

核对范围为 main 上的构建入口、资源清单、工作流、验证和打包脚本及其引用路径。下表按验证责任归类，列举影响判断的文件，不作为全仓文件清单。

| 已有位置 | 直接消费者或职责 | 判断依据 |
|---|---|---|
| 根目录 [settings.gradle.kts](../../settings.gradle.kts)、[build.gradle.kts](../../build.gradle.kts)、gradle.properties、gradle/、gradlew、gradlew.bat | 三模块共享构建、Java 25、JUnit Platform、Gradle 9.9.4、libGDX 1.14.2 | 任一变化可影响所有模块 |
| [engine-core](../../engine-core/build.gradle.kts) 的 src/main 与 src/test | 核心规则、会话、存档、事件及其测试。主资源下 content/chapter-01-map-content.properties 提供章节剧情，prologue.properties 保留历史场景基线 | 纯数据变动也会改变行为 |
| [engine-gdx](../../engine-gdx/build.gradle.kts) 的 src/main 与 src/test | 依赖 engine-core。地图、表现、资源加载、通关回归和 E05 驱动。build 依赖 e05Tools，驱动取自测试类 | 测试代码同时参与原生验证 |
| [launcher-desktop](../../launcher-desktop/build.gradle.kts) | 依赖 engine-gdx，提供 LWJGL3 入口和 Windows 分发 | installDist、原生和桌面检查均依赖它 |
| [tools/e05](../../tools/e05/verify.ps1) | engine-gdx 的 processTestResources 复制 rules.json、art.properties。原生验证调用此目录的 verify.ps1 | 位于 src 外，仍影响普通测试和 E05 |
| tools/ 下验证、打包及 enable-windows-utf8-paths.ps1 | PowerShell 7 本地入口、JAR 更新、原生镜像、Unicode 路径与桌面验证 | 改验证方法必须验证方法本身 |
| [.github/workflows/ci.yml](../../.github/workflows/ci.yml) | CI 入口、任务条件、证据上传、手动打包 | 影响检查是否执行及结果是否可审计 |
| [docs/release/PLAYER-README.md](../release/PLAYER-README.md)、[ASSET-LICENSES.md](../../ASSET-LICENSES.md) | [package-windows.ps1](../../tools/package-windows.ps1) 复制进镜像，并检查压缩包内必需条目 | 两个 Markdown 文件均属于交付物 |
| docs/design/、docs/research/、docs/PROGRESS.md、根 README.md 与 AGENTS.md | 设计、研究、进度、使用与协作说明 | 仅限下文列出的路径和文件类型，治理修改另审 |

[正式清单](../../engine-gdx/src/main/resources/content-pack.properties) 为 chapter-01-classified-v8。它引用 core 的章节配置以及 gdx 的 base、opening、art、skills/growth/items/encounters 四份 JSON、M01–M05 与 M07 六张 TMJ、TSJ 和 PNG。以清单为准。运行时的 game-content/active.txt 与 versions/ 是安装布局，不能据此推断源码根目录已有独立内容模块。

### 现有验证链

[本地入口](../../tools/verify-local-ci.ps1) 的五阶段依次为 clean test build --no-build-cache、:launcher-desktop:installDist、[JAR 内容更新回退](../../tools/verify-content-update.ps1)、[原生更新与 E05](../../tools/verify-native-content.ps1)（保留镜像）、[桌面检查](../../tools/verify-desktop.ps1)（复用镜像）。不拆散这些依赖。

- 普通 PR 和 main push 共用 CI / build，Windows 执行，installDist 与 JAR 更新在同一步。手动 workflow_dispatch 还运行候选包和独立桌面冒烟，后者允许失败。普通五阶段不包含候选包校验。
- 本地按精确 PR HEAD 校验执行前后 SHA 和干净工作区，保存五阶段结果、JUnit XML、日志、截图和 ZIP。桌面环境阻塞不能记为真实桌面通过。托管运行状态与本地结果分别记录。
- 参考 [PR #94](https://github.com/valuetodays/rpg-next/pull/94) 第三轮，Windows 本地 320.471 秒，424 项全部通过，其中构建测试 199.055 秒，原生阶段 50.799 秒。仅为单次样本，轻量检查节省量待实测，424 不是以后固定的测试总数。

## 2. 目录约定

1. 继续在 docs/design/ 存放正式工程设计，在 docs/research/ 存放调研，进度统一写 docs/PROGRESS.md。docs/release/ 整体保留完整验证。无需为了分类再建 docs/engineering/ 或迁移历史链接。
2. 新增构建、测试与打包输入必须放在轻量范围外。若将来脚本开始读取某个说明文件，先将该路径排除并补回归样例，在同一完整验证 PR 内提交。目录改名要同时检查引用、脚本、清单和文档链接。
3. 实施阶段可将共享分类器、规则及其测试放入 tools/ci/。保留现有脚本路径与命令。是否迁移内容模块另行评估，前提是同版本清单、存读档、JAR 与原生更新、拒绝及回退等价。

## 3. CI-02 判定与门禁

### 3.1 差异范围

| 事件 | 分类所用范围 | 验证身份 |
|---|---|---|
| PR | 冻结 base SHA 和 head SHA，取唯一 merge-base 到 head 的整棵树净差异。不能只取最后一次提交 | 分别记录 base、merge-base、head、实际 checkout SHA。托管保留合并预览检查，本地仍验证精确 head |
| main push | 事件 before 到 after 两端树差异，覆盖整次 push | 检查 after，零 SHA、非快进或旧对象不可用时走完整验证 |
| 手动运行 | 不分类跳过 | 保留现有完整链、候选包和独立冒烟语义 |
| 未知事件 | 不授予轻量资格 | 对已触发的任务要求完整验证，不新增触发事件 |

取 Git 对象后用 git diff --raw -z --no-renames --no-ext-diff --no-textconv 读取两端，直接解析退出码、模式、状态和 NUL 分隔路径。禁用重命名识别使移动表现为删除和新增，两端都必须合格。按 Git 原始路径区分大小写，使用正斜杠，不按空白或换行拆分，不做 Windows 大小写折叠。缺历史先补取所需对象，不用截断的网页或 API 文件列表作完整证明。

若没有唯一共同祖先、数据不全、解析失败、结果为空或不支持的模式，不能选择轻量。能确认目标提交时尝试完整验证并记录原因，无法确认身份或无法完成所需检查则阻止合并。合并前复核 base 与 head，任一变化重新判定，旧报告不得移用。

### 3.2 第一版白名单

对每个路径按下列优先级匹配。仅允许普通非可执行文件，现存一侧模式为 100644，新增、修改、删除分别检查存在的一侧或两侧。符号链接、子模块、权限或类型变化、无法安全表示的路径均走完整验证。

| 优先级 | 条件 | 结果 |
|---|---|---|
| 1 | 交付材料、工作流、构建、脚本、分类规则、源码、测试、资源 | FULL |
| 2 | 根目录精确 README.md、AGENTS.md、CHANGELOG.md，或精确 docs/PROGRESS.md | DOCS 候选。CHANGELOG.md 为预留名 |
| 3 | 以 docs/design/ 或 docs/research/ 开头，目录内任意深度，包括直属文件，文件名以小写 .md 结尾 | DOCS 候选 |
| 4 | 其他所有路径，含 docs/release/、其他 docs 子目录、图片、隐藏配置和新增顶层目录 | FULL |

只有非空集合全部合格才选 DOCS。路径分段拒绝隐藏目录、隐藏文件、空段和相对跳转。白名单只是决定验证成本，不能授予合并权限。AGENTS.md 涉及规则变化时，审查者须单独核对授权与语义，PR 自身文字不能改变本次门禁。实际分类规则和检查程序从受信基线读取，改它们的 PR 必须走 FULL 并单测候选版本。

### 3.3 执行和证据

- **DOCS** 核验文件列表、模式、UTF-8 文本、无 NUL、非空正文、冲突标记及新增或修改的仓库相对链接。删除或移动时检查原路径的既有入链，断链需修复。仅检查新引入的问题，历史问题单列。外链不作联网可用性门禁。保留变更摘要与审查结论。检查失败不得用完整构建的成功覆盖。
- **FULL** 按原门禁执行完整链。混合变更同时检查涉及的说明文档。交付材料还要核对源文件存在、打包映射和归档条目，建议增加解包内容与源文件逐字节比对。实施前明确单独的打包验证入口，不能把普通五阶段当作已测试候选包，也不自动发布。
- **统一结果** 保留原工作流触发与 build 检查名称，优先在同一 job 内先分类再按条件运行步骤，末尾汇总。仅 DOCS 可将完整链标记为不适用。所需步骤失败、取消、意外跳过、缺证据或结果未知均不得通过。任务取消不能产生成功结论。上线前核实实际分支保护所需检查，不依靠跳过整个工作流，不更改保护规则。
- **本地与托管** 共用一套判定及样例。旧本地命令缺少可信 base 时仍完整执行。DOCS 报告单列类型、规则版本、事件、各 SHA、文件状态与路径、理由、各检查结果、起止时间与耗时，写入 %TEMP%\rpg-next\ 并附 ZIP 哈希。不得填写虚构的 JUnit 成绩。托管即使只运行分类器也需要可用 runner，不能解决完全无额度问题。

## 4. 样例与验收

对 GitHub 返回的历史 PR 文件名做路径级试算，未执行未来分类器，未校验历史文件模式。试算不会改变已有 PR 结论。

| 样本 | 文件总数 | 白名单外 | 预期 |
|---|---:|---:|---|
| [#93](https://github.com/valuetodays/rpg-next/pull/93) 厨房剧情 | 14 | 8 | FULL，含章节配置和地图 |
| [#94](https://github.com/valuetodays/rpg-next/pull/94) 厨房回归 | 8 | 2 | FULL，两个 Java 测试类 |
| [#95](https://github.com/valuetodays/rpg-next/pull/95) 最终记录 | 5 | 0 | DOCS 候选，含 AGENTS.md，仍需审查。现行门禁不变 |

CI-03 至少要将以下情形固化为可重复测试，断言分类、原因、必跑步骤、证据与最终结果。

| 场景 | 预期 |
|---|---|
| 直属与嵌套设计文档，中文及空格路径，白名单内移动 | DOCS，检查新旧链接 |
| 删除设计文档且其他文档仍引用旧路径 | DOCS 检查失败，禁止合并 |
| 首次提交改 Java，末次只改 README | FULL |
| 仅改 tools/e05/rules.json、gradlew.bat、ci.yml、TMJ 或测试夹具中的任意一项 | FULL |
| 仅改 PLAYER-README.md 或 ASSET-LICENSES.md | FULL 加交付检查 |
| 源码移入文档、文档移出、大小写改名、可执行位变化、符号链接、未知文件 | FULL |
| 300 个说明文件之后还有一个资源文件，或路径含换行无法可靠记录 | FULL |
| 浅历史补取失败、空差异、读取失败 | 禁止轻量，身份可信时 FULL，否则阻止合并 |
| 文档检查失败、必需步骤被跳过、旧 SHA 报告、工作区发生变化 | 阻止合并 |
| 手动触发且最新改动只含文档 | 完整链及原手动任务 |

## 5. 分阶段实施与回退

| 阶段 | 工作与退出条件 |
|---|---|
| CI-01 / CI-02 本次 | 完成依赖盘点与设计提案。评审白名单、治理文档和发行材料边界。仅文档，不实施 |
| CI-03 | 单独 PR 实现共享判定、文档检查及测试。使用临时 Git 仓库覆盖多提交、删除、移动、模式和异常，回放上表。全套验证保持开启 |
| CI-04A | 托管与本地并行记录建议分类，仍运行原验证。对同一组 base/head 核对两端输入与结果，验证失败、取消与过期证据不能误通过。无可用托管运行时保持待验证 |
| CI-04B | 经明确批准后启用 DOCS，确认实际所需检查持续上报、轻量路径不启动 Gradle、FULL 覆盖未减少。新政策写入 AGENTS.md 后才适用后续 PR |
| CI-05 | 用实测耗时、误判和依赖覆盖决定是否细分内容或模块。未证明等价前一律 FULL |

发现漏判时立即停用轻量分支，对受影响提交补完整验证。保留既有五阶段入口，回退分类接入即可，无需移动资源或更改保护规则。未完成轻量流程时，文档 PR 仍按现行门禁执行。

## 参考

- [GitHub Actions 工作流语法与路径过滤](https://docs.github.com/en/actions/reference/workflows-and-actions/workflow-syntax) 说明工作流被过滤时必需检查可能持续 Pending。
- [pull_request 事件与合并预览](https://docs.github.com/en/actions/reference/workflows-and-actions/events-that-trigger-workflows#pull_request) 说明区分 PR head 和默认合并提交的原因。
- [Git diff](https://git-scm.com/docs/git-diff) 说明原始差异、路径分隔与重命名选项。
