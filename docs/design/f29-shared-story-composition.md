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
