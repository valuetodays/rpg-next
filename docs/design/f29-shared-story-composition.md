# F29 · 共享剧情片段与离线改稿

2027-01-01，起点 [main @ 6dcc987e](https://github.com/valuetodays/rpg-next/commit/6dcc987ef0abfe099ab69d54b2e5b4e34022f2ea)。承接 [F28 §5–7](f28-engine-capability-assessment.md)。范围限开发工具和独立演练。正式 v22、综合试玩版、引擎、存档格式、战斗规则与资源全部保持。

## 1. F29.00 问题和判据

[F25 的比较器](f25-engine-capability-review.md)能指出漏改，作者仍要维护四组编号。仓房 7 种片段用到 20 次，按四线分别写需维护 320 步。先验证能否只改一份草稿，继续让运行时读取普通编号属性。无法无损展开或无法区分私有差异时停止，保留原始包。

- 原样往返。按 [warehouse.segments](../../engine-gdx/src/test/resources/f13/warehouse.segments) 提取 7 段 86 步。每次生成新目录，核对清单所有文件逐字节不变，二次生成一致，重新提取与原草稿一致。
- 共有插句。第 9 步后仅在 opening 增加一条隔离对白，四线均延长一步，战斗位置按 none、dock、pharmacy、both 应为 20、24、24、28。实际输入经过战斗、结算与结章。仅剔除逐字核定的新增句，原有 304 次展示仍须匹配 [F27](f27-warehouse-dialogue.md) 四个独立摘要和剧本的线索顺序。
- 私有改稿。另以每线第 1 步为私有段，只改双线索路线。其余三线保留原句。试图按原共享布局再提取必须报告分歧，不能挑一份覆盖。
- 反例。错版草稿、重名、未知段、重复字段、转义、非法指令和有外部步号依赖的场景不得作为成功输出。已改动的历史测试定位要可见。

## 2. F29.01 作者操作

[StoryCompose](../../engine-gdx/src/test/java/com/valuetodays/rpgnext/gdx/StoryCompose.java) 位于 GDX 测试源码，使用 JDK 25。仓库根目录 Git Bash，首次含编译预计几十秒至数分钟，依赖下载另计。命令打印开始和结束时间、耗时及实际输出路径。先提取随附包的草稿。

```bash
./gradlew :engine-gdx:storyCompose --args="--extract engine-gdx/src/test/resources/f13/warehouse.segments"
```

打开 DRAFT 指向的 UTF-8 文本。首行绑定章节原始字节和布局行的 SHA-256。保留该行和各段名。每个 @名称 开始一个片段，每个 type= 开始一个顶层动作，后续字段沿用原配置去掉顶层前缀的名称。空行仅供阅读。按本实验，在 @opening 最后、@dockAsk 之前加以下三行。此句仅用于识别插入位置。

```properties
type=SAY
speaker=沈舟
text=等一下。
```

用实际草稿路径替换示例。两个命令均可在末尾再加同一个外置包目录。参数中有空格时保留内层引号。

```bash
./gradlew :engine-gdx:storyCompose --args="--expand engine-gdx/src/test/resources/f13/warehouse.segments 'D:/work/draft.txt'"
```

在 OUTPUT 下检查 pack、result.segments 和 review.txt。再用现有工具检查重组后的布局。示例目录需换成 OUTPUT。

```bash
./gradlew :engine-gdx:storyDiff --args="--segments 'D:/work/result.segments' 'D:/work/pack'"
```

使用私有段时先把原布局复制到工作区，把四行 opening=9 均换成 -=1 opening=8，重新提取。私有段的名称含地图、事件和从 1 开始的段序号，例如 @M05/warehouse_battle_both#1。不同事件的私有段互不合并。生成布局使用更新后的段长，可供下一轮提取。

## 3. 边界及审查

1. 先用 [StorySegments](../../engine-gdx/src/test/java/com/valuetodays/rpgnext/gdx/StorySegments.java) 验证布局、语义和位置，再验证原始字段。当前只接受所选事件的 actions 和所有 action.N 字段连续排列，type 在各步首行，字面量 key=value，无转义。段内字段顺序不同也拒绝。支持整份 LF 或 CRLF。保留事件条件、触发、锁和其他区域原文。
2. 受环境 fromAction（大于 1，沿用引擎解析后的地图和事件 ID）或包内 dialoguePair 步号约束的事件只允许原样往返。即使只是换一句话也保守拒绝，避免同一说话人导致静默错位。历史 c3-d/bindings.csv 独立于实际包，按旧位置比较前后完整对白对象，列出变化位置。外部手写测试、文档或脚本中的常量仍需人工复核，不自动修订。
3. 通过完整内容加载和分段复查后才向新的临时目录写入。仅复制清单所列文件，不安装、不覆盖目录、不操作玩家存档。制作期间保持源包不变。草稿摘要只绑定章节与布局，不认证其他资源。生成结果保留原 revision，禁止直接当作新版本发布。保留需要的草稿，临时演练目录用完可清理。
4. [往返及负例](../../engine-gdx/src/test/java/com/valuetodays/rpgnext/gdx/StoryComposeTest.java)和[真实路线](../../engine-gdx/src/test/java/com/valuetodays/rpgnext/gdx/WarehouseDialogueTest.java)分别检查文件和行为。共同改错不会产生分段差异，仍需独立预期。若日后正式改台词，必须先按剧本审阅差异，不直接照抄新输出更新摘要。
5. 当前不支持改变路线拓扑、导入任意 Properties 语法或自动修正步号引用。实验不测编剧工时和渲染性能，不代表桌面或玩家验收。

## 4. F29.02 实验结果与验收

**结论**。保留 storyCompose 作为可选的离线编排工具。四线共享开场只改一处，自动重算 4 个事件的动作数、编号和对应段长。适用于已有明确共享关系的场景。单线短对白仍可直接维护。当前没有证据支持全章迁移或增加运行时脚本语法。

| 路线 | 总步数原始 → 实验 | 实际战斗步号原始 → 实验 | 战前对白原始 → 实验 | 战后对白 |
| --- | ---: | ---: | ---: | ---: |
| none | 74 → 75 | 19 → 20 | 18 → 19 | 52 |
| dock | 80 → 81 | 23 → 24 | 22 → 23 | 54 |
| pharmacy | 80 → 81 | 23 → 24 | 22 → 23 | 54 |
| both | 86 → 87 | 27 → 28 | 26 → 27 | 56 |

- **原样往返**。随附包导出到含中文和空格的目录。经命令参数入口提取，7 段 86 步展开回 320 步。两次结果目录不同，所有清单文件与源文件逐字节一致。生成布局亦可复用。自动化直接调用命令参数处理方法，未单独验证手工输入 Gradle 命令。
- **实际插句**。独立重载生成包，从新局按四种线索组合进入战斗并结章。对各线实际采集的战前第 10 句核对沈舟和“等一下。”，移除这一个采样后再计算对话摘要，四线逐一等于 [F27 §5](f27-warehouse-dialogue.md) 的基线。原有 304 次展示加 4 次插句共 308 次。另用无改动的独立对照和剧本条件句检查顺序、来源与缺席。战斗前后标记、奖励、ONCE 与后续主线沿用通关断言。
- **差异与拒绝**。单线私有首句只在 both 改变。套回共享布局会定位 opening#1。源章节或布局变化后旧草稿不能继续套用。重复段、未知段、重复字段、反斜杠、未知动作、环境步号依赖均有拒绝样本。环境样本含冒号两侧空格，按加载后的规则识别。包内 dialoguePair 为保守拦截，未在本轮单独模拟该类绑定。
- **定位成本**。另从起点事件表和历史 c3-d 绑定表静态复算。插句后 156 个原仓房绑定位置中，140 个位置上的对白对象会发生变化，按表中路线顺序为 32、35、35、38。自动化另断言 review.txt 含双线索 #10。此数是历史位置对照，不是正式包出现 140 个故障。没有自动修改任何绑定或反馈状态。

### 4.1 GitHub 工程证据

- [PR #402](https://github.com/valuetodays/rpg-next/pull/402) 最初的 [#1043](https://github.com/valuetodays/rpg-next/actions/runs/53093297477) 在测试编译阶段发现草稿路径局部变量与遍历变量重名，Windows 作业失败，修订提交触发新一轮，原运行最终状态为 cancelled。已修正变量名，并改用解析后的环境作用域。未用该轮作验收凭据。
- 最终 base `6dcc987ef0abfe099ab69d54b2e5b4e34022f2ea`，head `fab20094941ee48d2b12f911c84a113520babed2`，[PR CI #1044](https://github.com/valuetodays/rpg-next/actions/runs/53093580676) 预合并 `9c781a916b63d92c1d51663a77579b36c74c8d42`，[Main CI #1045](https://github.com/valuetodays/rpg-next/actions/runs/53094392744) 合并 `6e2d8f79ad57acb94d26a37acea1bbb965c9b0a8`。二者有相同的有序父提交及文件树 `475cea8ed3c037bf833759e5568b1cb7de18f08d`。变更共五份文件，包括三份测试源码、GDX 构建文件和本文。Protect main #30390551 保持 active，PR 和 build 要求生效。
- 两轮 FULL 五阶段、产品 JAR 隔离、范围审计、最终 build 均通过。每轮 204 XML，1,026/1,026（Core 419、GDX 607），零失败、错误、跳过。[#1038](https://github.com/valuetodays/rpg-next/actions/runs/53085075277) 的 1,022 项标识全部保留，新增 StoryComposeTest 三项和 WarehouseDialogueTest 一项。沿用 [F26 §5.3](f26-scene-recovery.md) 的标识及统计输出比较方法。标识 SHA-256 均为 `917bee4a5640a45199e48b96138fef0f1d0e8f44475f34413caecd1a2e99f2a7`。
- [检查器](../../tools/f21_baseline.py)复核 F15 的 205 行和 F21 九组。#1038 到 #1044 的 57 组既有输出、#1044 到 #1045 的全部 58 组均一致。每轮 59 项 JAR、62 项原生程序、129 项 Java 的前后清单一致，23 项 E05 内容清单与 #1038 一致。更新回退和错误包拒绝通过。
- 两轮共 12 件制品逐件核对运行归属、大小、SHA-256 和 ZIP 完整性。test-reports 压缩包 SHA-256 分别为 `3bcab8e90bcd5d0d0c9875d6dd13fb55e5f1d8523f548179022d173b1e7c0b0f` 和 `447f720f6701de25f4b814b083ed9828fe05eb32a2c256b8416ee361e5d11c0f`。制品 ID 如下。

| 制品 | #1044 | #1045 |
| --- | ---: | ---: |
| ci-scope-plan | 18382593050 | 18383975965 |
| ci-scope-audit | 18382864884 | 18383826846 |
| test-reports | 18384050505 | 18383788145 |
| content-update-evidence | 18383317374 | 18383238549 |
| native-content-evidence | 18383317441 | 18382449885 |
| desktop-evidence | 18383781366 | 18383138940 |

Unicode 自检和 Chrome DOM 通过，Windows 空格与 Unicode 路径启动仍因 WGL/OpenGL 驱动不可用而 BLOCKED_ENVIRONMENT。桌面效果待可用环境验证，玩家集中试玩暂缓。正式未观察清单仍为 19 项。渡口割绳时点的措辞仍待剧本复核，不因重组一致而判定叙事正确。
