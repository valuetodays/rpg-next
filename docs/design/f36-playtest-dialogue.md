# F36 · 第一章综合试玩对白修订

2027-01-02。承接 [F35 反馈总表](f35-chapter-01-feedback-register.md) 和 [F32 认知复核](f31-f34-story-safety-and-dispatch.md)。本次只在综合试玩的临时脚本调整四处语境，合计五句、十个 SAY 位置。保留正式 v22 和原始剧本、D 候选与摘要，不更改动作顺序、表情、调查门槛、战斗、奖励或存档。

## 台词与取舍

| 场景与步号 | 试玩新台词 | 理由 |
| --- | --- | --- |
| 药铺复诊 next_day_visit 18 | 柳清禾「那我就放心些了。昨夜的事，我也想查个明白。一起走吧。」 | 客栈是柳清禾先提渡口。下一句仍由沈舟提议先去渡口，玩法允许跳过调查。 |
| 仓房双线索和仅渡口 10 | 沈舟「渡口的缆绳像是被人割断的。昨夜你们去过那儿吗？」 | 现场能看到断口，没人确认割绳时间。“昨夜”只用来询问行踪。 |
| 仓房双线索 18、单线索 14、无调查 10 | 沈舟「昨夜有个人沿着河岸跑。两位可曾见过他？」 | 四线共用许砚说过的逃跑路线，不断言受伤位置，不提前说出油布包。 |
| 仓房双线索 16、仅药铺 12 | 柳清禾「这张包装纸上的红印，倒像是那家药铺的。」 | 掌柜提过红印。现场看见包装纸，保留辨认余地，不假定玩家已经单独调查。 |
| 客栈安排照料 care_arrangement 3 | 柳清禾「你这伤还得养些日子。住店、复诊，身上的钱够用吗？」 | 孩子复诊时掌柜的答复不代替对许砚的承诺。接许砚讲盘缠、补偿和住处，再由柳清禾留下联络办法。 |

## 实现与回归

[组包器](../../engine-gdx/src/test/java/com/valuetodays/rpgnext/gdx/IntegratedPlaytest.java)在 D 候选校验完成后读取 [wording.properties](../../engine-gdx/src/test/resources/playtest/wording.properties)。每行按动作文本键指定发言人、旧句和新句，用竖线分隔。校验全部通过才写临时脚本。随后单独应用 08 高亮。F31 也索引这些新引用，不自动修订步号。

[措辞测试](../../engine-gdx/src/test/java/com/valuetodays/rpgnext/gdx/PlaytestWordingTest.java)独立列出预期台词及位置，跑四条真实输入路线，检查确认时实际显示的文字、说话人和调查记录。另测错位、旧句变化、非对白、重复和局部失败不写入。F31 共同插句试验应列出八处仓房引用。[08 测试](../../engine-gdx/src/test/java/com/valuetodays/rpgnext/gdx/WarehouseHighlightTest.java)保留四线色标、标点恢复和全文比对，预期基准加入独立指定的十处文字修改。正式内容沿用 F27、F32 原断言。

## 一次复验

运行 `./gradlew playtest --args="--checkpoint=03"`，确认控制台有 `PLAYTEST_WORDING=F36`。雨夜后询问许砚，留意药铺复诊时柳清禾的提议。问药铺掌柜并查渡口，进旧仓房触发战斗。听沈舟怎样试探两人，留意柳清禾辨认红印的语气。战后顺便核对 08 金色短语、白色句号和下一句。回客栈继续至急报后，再找许砚听照料安排。只看仓房及后续可直接从 08 开始。未要求重复其他路线或已通过的六项。

## 自动化工程验收

[PR #417](https://github.com/valuetodays/rpg-next/pull/417) 在 [F35 #416](https://github.com/valuetodays/rpg-next/pull/416) 的独立 [Main #1075](https://github.com/valuetodays/rpg-next/actions/runs/53273794865) DOCS 成功后实施。Protect main #30390551 生效，build 由 GitHub Actions 15368 提供。精确提交如下。

| 对象 | SHA |
| --- | --- |
| base | `522c796591e650b73c6f51941115cec83ae7c696` |
| head | `afa8789e5fb8100737471beab6e958eee3ba886e` |
| [PR CI #1076](https://github.com/valuetodays/rpg-next/actions/runs/53274100967) 合并预览 | `8af1809cec9489e347d4ab7557cacb623cacc63e` |
| [Main CI #1077](https://github.com/valuetodays/rpg-next/actions/runs/53274655392) 合并提交 | `f0d8ca2136282d10e6c206bd617a3e3c1335b3de` |
| 两次检出相同的树 | `0476d5113abba05fa127dbc761adf757e5af99a5` |

两份提交父序均为 base、head。核对 Git 树和范围计划，差异为文档和开发测试目录下 7 个文件。两次 FULL 均通过五阶段和范围审计，无审计错误。各 212 份 XML，1047/1047（Core 422、GDX 625），无失败、错误、跳过或重复标识。保留 #1071 全部 1044 个测试标识及 63 组稳定输出，新增 PlaytestWordingTest 三项。沿用 [F31–F34](f31-f34-story-safety-and-dispatch.md) 的比较口径。

- 测试标识 SHA-256 均为 `13d0a7c97ec25d5c2e1fb904858936f464d1657bb58afff29f95908a53831b75`，64 组归一化输出一致。F15 的 205 行与 F21 九组复算一致。F34 的 15 组时延与分配观测单独核对，不要求跨机器性能相等。
- 实际对白等待处按路线核对，无调查 3 句、仅渡口 4 句、仅药铺 4 句、双线索 5 句。F31 插句定位八处引用。综合测试夹具审计 8 图、131 事件、14 门、51 图像，包含原 08 高亮、读档和回归用例。未借此推定玩家对新台词或画面的感受。
- 内容与原生更新、坏包拒绝、回滚通过。两轮各 59 项 JAR、62 项原生引擎及 130 项 E05 Java 清单前后一致，23 项 E05 内容与 #1071 相同。Unicode 自检通过。空格路径及 Unicode 路径的托管桌面启动均因缺 WGL/OpenGL 记录 BLOCKED_ENVIRONMENT。

各制品核对所属工作流、提交、字节数、SHA-256 和 ZIP 完整性。

| 流程 | 制品 | ID | ZIP SHA-256 |
| --- | --- | ---: | --- |
| #1076 | ci-scope-audit | 18455449241 | `46358d0c1aea2bfe448e02a1b33c10ff1f70e9cae9d8570742242908a75f5ca0` |
| #1076 | ci-scope-plan | 18455938241 | `136aa3f68234c59538c1e6166fc88b8c004592cb4b84993719b59a419ea801ce` |
| #1076 | content-update-evidence | 18455762944 | `9d3ba8a85923cfee3278ad788faccabeb8f7b1b51dd2c1c2a51c423b535714e6` |
| #1076 | desktop-evidence | 18456845539 | `0ea14aa8154c43acf6f8d24571a02f3e536928e8156e0c91d22d466170b949bb` |
| #1076 | native-content-evidence | 18455379043 | `bbf40fe1a7c1f0068626b14ee8c47a9e6de4a11216a8315e677ba4f7939cb06a` |
| #1076 | test-reports | 18455763024 | `7e772f9367d571e5e90c67de0012689d035eca64c0a8f5037c4d78fb0a651a57` |
| #1077 | ci-scope-audit | 18456107645 | `462f098ded95fd3400f3c18d1cf199cbbd5a1c0f57ad97d3da03127543b6d3c8` |
| #1077 | ci-scope-plan | 18456276382 | `4825c1cb3dd04871cbe41908265b90928b89d4a317be793d371ed7d20283951c` |
| #1077 | content-update-evidence | 18456057521 | `c50329ba5bd52a28412827d7796f8ef87aa60f740d0dd872f80fdc5faf3909df` |
| #1077 | desktop-evidence | 18456651283 | `5f5fdd30c6776fe33bf074baaa828e8c154ad923f2fb22a121c45fefbc7b20a3` |
| #1077 | native-content-evidence | 18455618919 | `ebab2c323f546b27e109a3600971418795baa22a2b6b471bccd34f712039fa0c` |
| #1077 | test-reports | 18456517159 | `20e1e4f7609e5b6452128d2e967918b33b086886eb714f3b9a990970f9a827a8` |
