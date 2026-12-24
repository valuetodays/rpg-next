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
- **统一结果** 保留原工作流触发与 build 检查名称，将判定、执行和结果核对分开，目标结构见 3.4。仅 DOCS 可将完整链标记为不适用。所需步骤失败、取消、意外跳过、缺证据或结果未知均不得通过。任务取消不能产生成功结论。上线前核实实际分支保护所需检查，不依靠跳过整个工作流，不更改保护规则。
- **本地与托管** 共用一套判定及样例。旧本地命令缺少可信 base 时仍完整执行。DOCS 报告单列类型、规则版本、事件、各 SHA、文件状态与路径、理由、各检查结果、起止时间与耗时，写入 %TEMP%\rpg-next\ 并附 ZIP 哈希。不得填写虚构的 JUnit 成绩。托管即使只运行分类器也需要可用 runner，不能解决完全无额度问题。

### 3.4 对照 EnvShelf 的执行与门禁设计

参考 EnvShelf main [6d52563b](https://github.com/valuetodays/envshelf/blob/6d52563bd6aeb981b52055135784a6f410ef4374/.github/workflows/ci.yml) 和 [release.yml](https://github.com/valuetodays/envshelf/blob/6d52563bd6aeb981b52055135784a6f410ef4374/.github/workflows/release.yml)，固定到本次查阅版本。以下是对 RPG Next 的设计建议，尚未改变现有 Windows build。

| EnvShelf 已有做法 | RPG Next 取舍 |
|---|---|
| plan 拉取完整历史，先测策略，再由 [detect-changes.py](https://github.com/valuetodays/envshelf/blob/6d52563bd6aeb981b52055135784a6f410ef4374/tools/ci/detect-changes.py) 输出 12 个开关和原因。混合路径取检查并集，无法比较则全部选中 | 复用完整差异、原因和保守回退。首版只输出 DOCS 或 FULL、选择原因及附加检查。区分“缺历史可降级为完整验证”和“策略自身测试失败必须阻断” |
| [check-docs.py](https://github.com/valuetodays/envshelf/blob/6d52563bd6aeb981b52055135784a6f410ef4374/tools/ci/check-docs.py) 检查跟踪的 Markdown 编码、NUL 与冲突标记 | 保留 3.1–3.3 的模式、路径、变更链接及交付物边界。文档检查与路径分类分别测试 |
| verify 为 Linux 和 Windows 矩阵，按步骤开关。consumers 和 import 按 job 开关 | 纯文档时 EnvShelf 仍调度 verify 矩阵。RPG Next 只有一条 Windows 完整链，应在 job 层决定是否申请 Windows runner，不复制矩阵，也不拆分共享同一镜像的五阶段 |
| [check-gate.sh](https://github.com/valuetodays/envshelf/blob/6d52563bd6aeb981b52055135784a6f410ef4374/tools/ci/check-gate.sh) 核对必选与跳过，[check-perf-browser.sh](https://github.com/valuetodays/envshelf/blob/6d52563bd6aeb981b52055135784a6f410ef4374/tools/ci/check-perf-browser.sh) 再核对 job 内各步骤结果 | 同时检查任务和步骤，避免 job 成功但必跑步骤因条件错误未执行。托管的图形环境阻塞仍单列，临时本地门禁要求实际桌面通过 |
| 发布流程通过 workflow_call 复用验证。[release-profile.sh](https://github.com/valuetodays/envshelf/blob/6d52563bd6aeb981b52055135784a6f410ef4374/tools/ci/release-profile.sh) 仅在同一 SHA 的 main push 和 CI Gate 成功时允许试用发布缩减范围 | 只借鉴证据绑定。保留手动完整验证，不引入 quick、trial、标签发布或历史通过抵扣 |

**托管目标结构**

1. **plan** 在轻量 Linux job 运行策略自测、差异判定与文档检查，输出模式、原因、受检提交、文档和交付检查要求。使用只读权限、固定版本依赖和完整历史，不保留 checkout 凭据。共享策略采用 Python 3.10+ 标准库与 Git（CI-03 实施选择），与 EnvShelf 一致；Windows 现有五阶段入口仍使用 PowerShell 7。受信策略决定范围，候选策略仅供自测。
2. **windows-full** 仅当 plan 成功并明确选中 FULL 时运行。保持原 Windows 环境与五阶段顺序。补充每阶段的实际 outcome 和证据清单，手动打包与独立冒烟保留原条件。DOCS 不触发 Windows job。
3. **汇总检查** 直接依赖 plan 与 windows-full，使用 always() 核对结果，缺失输入不按 false 处理。沿用实际要求的 build 检查身份，先确认仓库的检查名称与来源。CI-04A 期间保留原 build，新增汇总只作比对。CI-04B 经批准才切换，避免两个同名检查并存。如无法保证兼容，维持原链。无需引入 CI Gate 这个新必需名称。

| plan 与策略自测 | 计划 | Windows 实际结果 | 汇总结论 |
|---|---|---|---|
| 成功，文档检查通过 | DOCS | skipped | 允许通过，记录五阶段未选中 |
| 成功 | FULL | success | 逐项核对所选步骤、交付要求和证据，均合格才通过 |
| 成功 | DOCS | success、failure 或 cancelled | 计划与执行不符，阻断 |
| 成功 | FULL | skipped、failure 或 cancelled | 阻断 |
| 失败、取消、身份不符，或必要字段缺失 | 任意 | 任意 | 阻断，禁止将未知模式解释为 DOCS |

此表用于正式启用后的判定。试运行期以 FULL 作为执行计划，另记建议分类。若 Linux 执行器也不可用，不能凭推断把托管检查记为成功。本地调用同一套计划和结果核对规则，分别记录预期与实测，不要求本地运行 GitHub job。

**对照验证** 在临时目录运行 EnvShelf 的 [分类器测试](https://github.com/valuetodays/envshelf/blob/6d52563bd6aeb981b52055135784a6f410ef4374/tools/ci/test_detect_changes.py) 4 项和 [门禁脚本测试](https://github.com/valuetodays/envshelf/blob/6d52563bd6aeb981b52055135784a6f410ef4374/tools/ci/test-gate.sh) 8 例，均通过。将 RPG Next 路径单独传入其 from_paths，docs/release/PLAYER-README.md 会被归为 docs，AGENTS.md 则选择全部 12 项。前者需要本项目的交付检查，后者保留文档检查加治理审查。这些结果仅验证参考实现，不代表 RPG Next 的分类器已经实现或 Windows CI 已通过。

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
| CI-03 | 单独 PR 实现共享判定、文档检查及测试。使用临时 Git 仓库覆盖多提交、删除、移动、模式和异常，回放路径样例和 3.4 的汇总真值表，加入必选步骤漏跑、意外执行、空开关和策略自测失败用例。全套验证保持开启 |
| CI-04A | 托管与本地并行记录建议分类，仍运行原验证。对同一组 base/head 核对两端输入与结果，验证失败、取消与过期证据不能误通过。无可用托管运行时保持待验证 |
| CI-04B | 经明确批准后启用 DOCS，确认实际所需检查持续上报、轻量路径不启动 Gradle、FULL 覆盖未减少。新政策写入 AGENTS.md 后才适用后续 PR |
| CI-05 | 用实测耗时、误判和依赖覆盖决定是否细分内容或模块。未证明等价前一律 FULL |

发现漏判时立即停用轻量分支，对受影响提交补完整验证。保留既有五阶段入口，回退分类接入即可，无需移动资源或更改保护规则。未完成轻量流程时，文档 PR 仍按现行门禁执行。

## 参考

- [GitHub Actions 工作流语法与路径过滤](https://docs.github.com/en/actions/reference/workflows-and-actions/workflow-syntax) 说明工作流被过滤时必需检查可能持续 Pending。
- [pull_request 事件与合并预览](https://docs.github.com/en/actions/reference/workflows-and-actions/events-that-trigger-workflows#pull_request) 说明区分 PR head 和默认合并提交的原因。
- [Git diff](https://git-scm.com/docs/git-diff) 说明原始差异、路径分隔与重命名选项。

## 6. CI-03 实施（2026-12-24）

新增 [tools/ci](../../tools/ci/README.md) 内独立工具，不接入工作流或本地完整验证脚本。当前账户计费锁定提示导致托管 CI 仍需恢复；不提高预算、不提交 Support 工单。main 当前游戏代码基线 bd223951，PR #95 仍开放。F08 暂停。

- scope.py 使用不可变 Git 提交、完整原始差异、唯一共同祖先与模式判断。输出 mode（建议）及 execution_mode（此阶段固定 FULL），包含事件、base/head/checkout/merge_base/comparison_base 和原因。真正的获取历史、重新确认 PR 及干净工作区、从受信版本执行由 CI-04 接入层负责。
- check_docs.py 读取两个 Git 树中的 Markdown blob，核对文本、冲突标记和常见 Markdown 相对文件链接/图片/引用定义，包括删除目标后的旧入链。历史问题分开记录。当前仅覆盖常用 Markdown 语法，不验证 HTML href、复杂转义/任意嵌套语法或链接片段/外链可用性，全面解析留待评估；不得据此宣称所有 Markdown 链接均已验证。未知输入错误不返回成功。
- gate.py 核对计划与结果的 JSON 合约，包括全部五阶段、文档/交付检查、提交身份、干净工作区及证据核对标志。它并不自行读取 ZIP、确认账单、确认真实 runner outcome 或授权合并；CI-04 实现可信调用与证据采集后才可成为正式门禁。DOCS 测试样本仅验证目标契约，不在此阶段启用。
- Python 3.12.16、Git 2.56.1 Linux 临时环境执行 `python3 -B -m unittest discover -s tools/ci -v`，22 个 unittest 通过，0 失败、0 跳过，2.778s。真实 Git 临时仓库包含 306 文件差异、移动、删除、模式、路径、浅历史、PR 预览及前进/非快进 push。Windows 兼容及现行完整五阶段验证待执行。本轮没有运行任何游戏 JUnit，不继承旧报告作为新 HEAD 通过。

CI-04 接入前继续保持原策略。待 Windows 全套通过后按现行门禁处理 PR，先后存在 #95 文档收尾与 #96 设计草案；本实施分支包含 #96 的设计内容，避免重复合并设计草案。

### 2026-12-24 · CI-03 Windows 首轮证据及启动器修正

- PR #97 HEAD `85cabcea10066955cb2f06ce4557a0d83e718b29`，ZIP `rpg-next-85cabcea1006-20261224T010031292Z(1).zip`，SHA256 `317b15b9f9be3a4b01a10f9b12799c63719e9c6db6f4be3b7eff119a570f7e0e`。Windows NT 10.0.22621.0 x64，PowerShell 7.7.0，Temurin 25.0.5.1，09:00:31–09:01:01 +08:00，总耗时 30.372 秒。精确 SHA 一致，归档完整。
- 01-build-test exit 0（29.165s），424/424 JUnit PASS（core 229、gdx 195），失败、错误、跳过均 0。02-install-dist exit 0（0.744s）；03-content-update 启动子进程前报错，04、05 未执行。报告整体 FAIL，未合并。原独立 Python 策略日志未随 ZIP 提供，无法单独核验 Windows 策略测试结果。
- 原脚本 `(Get-Command pwsh -CommandType Application).Source` 返回两个 Microsoft Store / WindowsApps 应用执行别名，在字符串参数绑定时展开为一个含两个路径的无效命令。改为从当前 PowerShell 7 的 `$PSHOME` 定位单一 pwsh.exe，检查实体文件并记录真实路径。仅修正子进程启动，不改变五阶段、验证标准或正式工作流。此环境未安装 pwsh，无法直接执行 PowerShell 或验证 Windows Store 安装路径；需用新 HEAD Windows 完整复验。

### 2026-12-24 · CI-03 第二轮全套 PASS

PR #97 已合并至 `9b226f7d9d26308181bf1b988708d24d3481687e`。精确 PR HEAD `49c04fd1b7fabac387cd5013320bd0213e46054c` 的 hosted [CI #419](https://github.com/valuetodays/rpg-next/actions/runs/51478891364) SUCCESS（实际 job steps 完成），Windows 本地完整五阶段 PASS。本地 424/424 JUnit、0 failure/error/skipped。22 项 Python 策略测试在 Linux 通过；独立 Windows 策略日志未上传，不单独宣称其已验证。托管 CI 恢复迹象已确认，main [#420](https://github.com/valuetodays/rpg-next/actions/runs/51480003401) 在本次记录时仍运行中，持续复核。CI-03 仍只提供建议分类，CI-04 尚未接入，F08 暂停。PR #96 的设计已随 #97 落地，原草案已关闭。

- ZIP `rpg-next-49c04fd1b7fa-20261224T010807319Z.zip`，SHA256 `35b29d6fd9d9fc4b8e61bd37a05537972fb65e68fc362938581510f859b818c4`。Windows 11 x64、PowerShell 7.7.0、Temurin 25.0.5.1，09:08:07–09:09:16 +08:00，总耗时 68.945 秒。精确 SHA 相符，归档完整；pwsh_executable 确认来自当前 PowerShell 安装目录。五阶段均 exit 0，分别为 37.379、0.938、5.498、18.012、6.553 秒。E05_FROZEN_ENGINE_PASS、非法内容拒绝、回退到 v8、空格及 Unicode 桌面验证均 PASS，8 张 PNG。仍有 LWJGL JNI 与 Unsafe 警告，未影响本轮运行。
## 7. CI-04A · 双端观察试运行（2026-12-24）

PR #95 已合并，main `fecfa4c8279e3e8c6dde9a23438f86fb6582c32b`。此前 #419、#420、#421 hosted SUCCESS，恢复常规托管验证；不解除分支保护、不提高预算。#422 合并后的 CI 仍需核查。F08 暂停。

- GitHub 工作流增加 plan-shadow（Ubuntu、全历史、只读、候选策略自测、JSON 诊断）和 scope-audit-shadow（核对 plan 与五阶段实际 outcome、事件、base/head/checkout）。保留 build 的名称和独立执行关系，Windows 无条件执行，installDist 从原组合步骤分出独立 outcome，其余构建、原生、桌面、手动候选包及上传顺序保留。桌面 BLOCKED_ENVIRONMENT 只记为环境受限，不声称真实窗口通过。
- PR 同编号的新运行取消过时运行。main push 和手动运行使用各自 run_id，不合并取消。未变更 workflow triggers、所需检查或发布机制。
- 本地 `verify-local-ci.ps1` 增加可选 `-ScopeBase <实际 PR base SHA>`。现有五阶段先完整运行；再执行 06-policy-tests、07-scope-plan，将策略日志和 scope-plan.json 同一 ZIP 保存。旧命令保持原行为，不依赖额外 Python。选用 Python 3.10+，要求完整 Git 对象。若比较不可用则报告 FULL。范围观察失败不表示可以免除完整验证。
- 此阶段执行的候选策略是观察性数据，尚未实现 CI-04B 所需的受信基线分类器加载、正式 gate 证据采集与授权、交付归档比对等。文档诊断的失败单列，不覆盖 build 状态。普通工作流上传报告的历史策略保持原状。观察执行结果仅核对阶段 outcome、身份和桌面回执，不冒充 ZIP/实际归档内容验证。
- Linux Python 3.12 环境 26 项策略测试通过（3.027s，零失败、零跳过），包含 DOCS 仍 FULL、不可用比较、断链诊断、缺失计划/阶段/身份、环境阻塞与错误结果。工作流 YAML 已解析，确认 build 无 needs/if、五个阶段 ID 完整。本轮未执行 Windows PowerShell，待 hosted PR/main 及可选 Windows 本地观察证据。CI-04B 仍需独立启用决定。

### CI-04A 首轮托管执行结果与 DOCS 观察样例

PR #98 已合并到 main `daa74ceaaea7f0439acc423c4e40ce3ce189ed1f`，托管 [CI #423](https://github.com/valuetodays/rpg-next/actions/runs/51481398173) 三个 job SUCCESS。26 项策略测试实际执行通过；mode=FULL、execution_mode=FULL、head d633c992，merge preview e1a7b810，与 build checkout 完全相符，全部五阶段 outcome=success，scope audit errors=[]。文档两个树差异无新增断链，历史 docs/design/README.md 中 research/README.md 相对链接错误在本次纯文档 PR 修复。托管图形受限 (BLOCKED_ENVIRONMENT)，不视为真实桌面通过。main CI 仍需复核。CI-04A 继续全套验证；以本 PR 测试 DOCS 建议但 FULL 执行；可选 Windows 本地 ScopeBase 仍未实测，CI-04B 未启用。F08 暂停。

### CI-04A 本地观察入口解析缺陷（2026-12-24）

PR #99 精确 HEAD a5fe3411 的本地运行在 PowerShell 参数表第 6 行报 ParserError，未开始测试或生成报告。根因是生成变更时 JavaScript 字符串替换的 `$'` 特殊序列展开了原脚本后缀，造成脚本重复。以已通过 Windows 完整验证的 49c04fd1 版本为基础重新构造参数及 ScopeBase 观察段，仅保留一次原五阶段脚本；结果需重新验证。托管 #423、#424、#425、#426 SUCCESS，但当时托管工作流未解析本地入口，不能作为故障版本的本地验证证据。新增 PowerShell AST 解析检查，覆盖 tools 下所有 PowerShell 脚本、自测 malformed input、核对本地入口参数及唯一 Invoke-Step 函数；在 plan-shadow 实际运行，无需执行 Windows 专用命令。保持 FULL 和现有合并门禁，CI-04B 未启用。本地可使用后续 DOCS 观察样例新 HEAD 验证，不修改旧 worktree 内容冒充已验证 SHA。

### 修复后的 DOCS 观察复验

PR #100 已合并至 `26a185ae19b937827ed74dd77450e998225b98df`，托管 [CI #427](https://github.com/valuetodays/rpg-next/actions/runs/51483973109) 三个 job SUCCESS；PowerShell AST 检查实测解析 8 个脚本，26 项 Python 策略自测实测 0.852s。修复后的本地入口仍需运行。本提交仅更新设计文档，以新精确 HEAD 与当前 main base 重新核对 DOCS 建议、FULL 实际执行及同一 ZIP 的策略证据。main 合并后 CI 也需复查。CI-04B 未启用。


## 8. CI-04B · 正式范围门禁实施（2026-12-24）

用户批准在 main #430 SUCCESS 后继续。#430（main b07f62276bd12300ec4e2125d1c93b714b677c3e）已确认 SUCCESS。CI-04A 的 DOCS 观察样例 PR #101 精确 head a4472a22a46634187a450a584a67ee2906f05ce8、base 26a185ae19b937827ed74dd77450e998225b98df；托管 #429 与 Windows 本地计划均 DOCS/FULL，文档成功。Windows ZIP SHA256 97f4f2e3cf031ad5579309f19008395a3c18b7137d509ebaae84e555be9918b4，424 JUnit、26 策略测试及五阶段全部 PASS，实际桌面 8 张 PNG，总耗时 73.686 秒。

- 实际仓库 Settings / Branches 未列出 classic protection，Settings / Rulesets 无 ruleset。当前合并纪律由研发流程执行，不声称 GitHub 强制拦截；本 PR 不修改仓库设置。保留原三项检查名 `plan-shadow`、`scope-audit-shadow`、`build`，新增 Windows job `windows-full`。后续可以由仓库所有者另行配置必需检查。
- [active.py](../../tools/ci/active.py) 从冻结 base 的 Git blob 提取 scope、check_docs 与 shadow，临时目录独立执行受信版本；候选策略另行自测，PR 合并预览也按 base 到实际 checkout 分类。缺失比较回退 FULL + delivery；受信策略执行异常、身份错误、文档错误及汇总不一致阻断。纯文档允许 Windows job skipped；FULL 必须五阶段成功及实际桌面回执，托管图形受限仍单列。
- 保留 workflow_dispatch 完整验证与独立允许失败的桌面冒烟。交付文档、打包脚本或未知范围触发工程候选包验证；两个归档内说明文件与源文件 SHA256 比对。不创建 release/tag，不发布 RC2。原 build 检查成为始终汇总的 Ubuntu job，依赖实际审计结果；未修改 workflow triggers。
- 本地入口暂保留原完整五阶段及可选观察模式，不开放轻量本地合并凭证；正式轻量执行先通过托管实际验证。缺少可用 runner 时仍使用既有精确 HEAD 的完整本地证据。用户无需为本轮重复本地验证，除非托管失败或实际桌面覆盖出现缺口。
- 实施前 Linux 临时 Git 仓库策略测试 35 项 PASS，YAML 解析通过。尚未观察本 PR 的实际 hosted FULL、工程包校验、main 与独立纯文档 PR 的 DOCS skipped 路径，因此 CI-04B 尚未验收完成。后续应记录实测，并继续暂停 F08、正式美术、第二章及 RC2。


### CI-04B 首轮 FULL 托管结果（2026-12-24）

[PR #102](https://github.com/valuetodays/rpg-next/pull/102) 合并至 main `5446bc612f689b54b08b36aecfa6349c522cbc93`。精确 head `4b986c2764c7f5081f4c7b99d353ebae2a38ecdd`，base `b07f62276bd12300ec4e2125d1c93b714b677c3e`，合并预览 `63fbb6648f01bf4359f5fa675286c27f796014f8`。实际 [CI #431](https://github.com/valuetodays/rpg-next/actions/runs/51486479079) 四个 job SUCCESS：

- plan-shadow：35 个策略测试通过（2.249 秒），8 个 PowerShell 脚本 AST 解析通过，受信 base 选择 FULL，docs_status=success，delivery_required=true。
- windows-full：五阶段 outcome 均 success，E05_FROZEN_ENGINE_PASS，Unicode self-check 成功；托管图形状态 BLOCKED_ENVIRONMENT，不声称真实桌面 PASS。JUnit 报告已上传，未在本条重新统计 XML 测试数量。
- 工程候选包步骤 success，ASCII、空格及 Unicode 三种解包路径均输出 DELIVERY_DOCUMENTS_MATCH 和 SELF_CHECK_PASS。两个说明文件的 SHA256 一致，无 release/tag。
- scope-audit-shadow：精确身份相符，errors=[]、success=true；build：success。合并后 main CI #432 启动，状态待后续实核。

### 独立 DOCS 验证

本次后续 PR 只维护设计及进度 Markdown，不修改策略、工作流、运行时、资源或发布交付文档。预期受信 base 与 PR 合并预览均判定 DOCS，文档检查成功、windows-full job skipped 且无 Windows 步骤或产物，scope-audit-shadow 与最终 build 均 success。核对实际运行才认可轻量路径，不把预期写为已验证。若结果不符，保持 PR 未合并，诊断并修复。待 main #432 FULL 和独立 DOCS PR 成功后记录最终证据，再讨论 Ruleset。仍不开发 F08、正式美术、第二章，不发布 RC2。


### CI-04B 验收关闭（2026-12-24）

[main #432](https://github.com/valuetodays/rpg-next/actions/runs/51487050691) 确认 FULL SUCCESS，head/checkout `5446bc612f689b54b08b36aecfa6349c522cbc93`，五阶段及 delivery outcome 均 success，docs_status=success，审计 errors=[]，build success，desktop=BLOCKED_ENVIRONMENT。

[独立 PR #103](https://github.com/valuetodays/rpg-next/pull/103) 的 [#433](https://github.com/valuetodays/rpg-next/actions/runs/51487165977) 为实际 DOCS SUCCESS。合并后 [main #434](https://github.com/valuetodays/rpg-next/actions/runs/51487665288) 再次实际 DOCS SUCCESS，head/checkout `6f6e3dce658f51ca4676bee065bbcc42756e3096`，base `5446bc612f689b54b08b36aecfa6349c522cbc93`。两次均：
- plan-shadow success，受信基线文档检查 success，delivery_required=false。
- windows-full skipped，无任何 Windows job steps，五阶段、checkout、desktop、delivery 回执均为空；只生成 ci-scope-plan、ci-scope-audit 两个归档。
- scope-audit-shadow success，errors=[]，最终 build success。没有执行游戏单测，不能用 DOCS 报告替代 FULL 游戏验证。

实测样本按第一 job 日志开始至最终 build 日志结束：#431 FULL 约 214 秒（含实际工程候选包校验），#433 DOCS 约 33 秒，约少 181 秒。这里只比较这两次端到端观测，不是账单节省、日后稳定耗时或等工作量基准。DOCS 授权确实避免 Windows runner 的整条验证链。CI-04B 托管激活与验收达成；本地完整五阶段保持原样，近期真实 Windows 桌面 PASS 是 CI-04A 的既有报告，不把托管图形限制视为通过。本条关闭文档本身仍须按 DOCS 门禁通过方可合并。

仓库尚无强制 Ruleset，保留流程要求全部适用检查通过才能合并；若后续用户导入 EnvShelf 的 Protect main，建议 Required status check 选 GitHub Actions 的 `build` 最终汇总，勿将 windows-full 当作唯一/必需门禁。配置待用户决定，本阶段未修改仓库设置。F08、正式美术、第二章、RC2 均保持暂停。


## 9. main Ruleset 正式生效及核查（2026-12-24）

用户在 CI-04B 验收后手动导入基于 EnvShelf 的 Ruleset，GitHub 返回 [Protect main #30390551](https://github.com/valuetodays/rpg-next/rules/30390551)，创建时间 2026-12-24 11:25:28 +08:00。下述状态以 GitHub API 实际回读为准，取代 §8 的历史“尚无 Ruleset”状态，不改变 CI 分类、工作流、游戏代码或发布范围。

| 设置 | 实际回读 |
|---|---|
| 目标 / enforcement | branch / active |
| 目标引用 | refs/heads/main；exclude 为空 |
| 删除 / 非快进更新 | 禁止删除、禁止强制推送 |
| 合并要求 | 必须经 PR；审批数 0；允许 merge/squash/rebase |
| 其他 PR 规则 | 不强制 code owner、最后一次推送审批、解决全部 review thread；require_extra_approval_for_unattributed_changes=true |
| 必需状态检查 | 唯一 context: build，integration_id: 15368（GitHub Actions） |
| 严格要求分支更新 | false（保留导入原值） |
| 新建分支免验证 | do_not_enforce_on_create=false |
| 绕过 | bypass_actors=[]；current_user_can_bypass=never |

### 验证证据与边界

- [Ruleset API](https://api.github.com/repos/valuetodays/rpg-next/rulesets/30390551) 回读上述完整规则。 [main 分支 API](https://api.github.com/repos/valuetodays/rpg-next/branches/main) 返回 protected=true，HEAD `de573c99bba230a3e0eccf17ad5f5236e06bf023`。传统 branch-protection 字段与 Ruleset 是独立机制，不能将传统保护 enabled=false 解读为 Ruleset 未生效。
- [main #436](https://github.com/valuetodays/rpg-next/actions/runs/51488017514) 的 [check-runs API](https://api.github.com/repos/valuetodays/rpg-next/commits/de573c99bba230a3e0eccf17ad5f5236e06bf023/check-runs) 回读 build=success、plan-shadow=success、scope-audit-shadow=success、windows-full=skipped；四者均来自 GitHub Actions app id 15368。Required check 名称与来源完全一致，不把 windows-full 设为 required。
- 本次只读核查证明配置 active、目标 main 已受保护、必需检查身份匹配。未尝试违规直推、强制推送或删除分支，不声称已实测这些负向操作。由于 #436 早于 Ruleset 创建，不能单凭 #436 主张新规则下实际 PR 合并成功；当前纯文档记录 PR 通过正常门禁后再核查其合并及 main CI，以实证兼容性。

### 后续研发纪律

1. 所有变更经 PR；仅在实际当前 base、精确 PR head、merge preview 与 hosted plan/audit/build 证据一致且必需 build 成功后合并。即使 GitHub 未强制 strict up-to-date，也不能用已过时的通过结果替代当前验证；若 base 前移，重新核验并取得当前预览的 CI。
2. 受信 DOCS 允许 Windows job skipped，FULL 仍须完整五阶段及实际选中交付验证；托管图形 BLOCKED_ENVIRONMENT 不等于真实桌面 PASS。
3. 本地完整验证和证据 ZIP 可补充真实桌面覆盖，不能代替 GitHub 要求的 build。旧的临时本地证据合并政策在本 Ruleset active 时不再授权合并；如 Actions 不可用，保留 PR 待验证，不绕过、不关闭 Ruleset，不调整预算或仓库设置，除非用户另行明确决定。
4. CI-04B 与保护配置已完成。用户要求暂不开始新功能：可先整理既有实机问题、集成试玩验收清单与待决策事项；F08、正式美术、第二章、RC2 暂停。此条为后续建议，不表示已执行新功能或新试玩。
