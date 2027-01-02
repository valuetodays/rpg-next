# F31–F34 · 剧情改稿、认知复核、独立重放和分派实验

2027-01-02。起点 [a85bb6f5](https://github.com/valuetodays/rpg-next/commit/a85bb6f586749e7fa3ad58d38cca568ac8ef47dd)，[Main #1069](https://github.com/valuetodays/rpg-next/actions/runs/53261310765) DOCS 和 [FULL #1067](https://github.com/valuetodays/rpg-next/actions/runs/53260231761) 通过。按用户确认的顺序分提交，保留 1035 项既有测试及实验基线。只动开发工具、测试和文档。保留正式 v22、试玩配置、M0、存读档语义、素材及所有暂停项。08 仍待实机复验。

## 计划与验收

1. F31 扩展 [离线改稿](f29-shared-story-composition.md)。对比同一事件改稿前后的动作，列明高亮、表情、演出及外部源码和文档的复核位置。保留已有强制拒绝和历史审查。验证插句、删除、重复、同位置换词、无改动和四条路线，禁止自动改写引用。
2. F32 按[人物认知边界](character-creation-principles.md)从第一章原文和实际路线复核调查事实、角色推断、战后转述与结章。对照 [19 项未观测事件](f12-story-authoring.md)和综合版差异。提出文字建议，暂不修改正式剧情或清理事件。
3. F33 补充[旧仓房重放](f24-replay-examples.md)。保留双线索样例，三条新脚本独立取得真实起点，核对线索、选路、战斗、奖励、离场和同版本磁盘恢复，拒绝错误前提。
4. F34 按 [F28 §6](f28-engine-capability-assessment.md)做隔离压力实验。分别改变事件总量、命中数、条件和演出长度，预热、统计分位数和分配量，验证顺序和语义。时间仅作观测，不据此改生产引擎。

PR 与独立 Main 分别检查精确提交、范围审计、制品摘要、XML、旧测试标识和稳定输出。性能原始采样单列，不混入稳定输出。托管桌面和玩家验收另记。

## F31 · 外部引用报告

沿用 [F29 命令](f29-shared-story-composition.md)。从仓库根目录执行 storyCompose --expand 时同时打印并在临时输出写入 references.txt，原 review.txt 保留。未改动时两者为空。已有包内环境起始步和 dialoguePair 约束仍在写出前拦截。

- 按同一事件内顶层完整动作比较。MOVED 只给出前后各出现一次的候选新位置，EDITED_OR_REMOVED 表示旧动作不再存在，重复项 AMBIGUOUS，原位置越界 UNRESOLVED。插入不触及旧位置时仍列出事件长度。没有稳定语义 ID，候选不证明创作意图。
- REVIEW 给出仓库内试玩高亮、对白配对、B5a 表情和 C3-D 历史绑定的资源行号与旧步号。以当前类路径快照作参考，外置包不一定采用这些资源。不修改资源或解除组包摘要保护。
- POSSIBLE 是两个模块 src/test 和 docs 下 Java、story、Markdown 中事件名或受影响长原句的字面命中。SKIPPED 指缺少扫描目录，MANUAL 提醒检查拼接 ID、别名、短引文、纯数字表及仓库外文件。脚本未改动时不执行全量孤立引用审计。确认文意后另行调整绑定并复跑，禁止把临时包作为发布包。

## F32 · 第一章认知复核

依据[正式事件](../../engine-core/src/main/resources/content/chapter-01-map-content.properties)的发言、条件和已发生动作。[顺序回归](../../engine-gdx/src/test/java/com/valuetodays/rpgnext/gdx/ChapterEvidenceOrderTest.java)在四条正式路线的实际对白等待处取首次出现次序，结合 [F27](f27-warehouse-dialogue.md) 的逐句核对。下列疑点记录当前写法，不将原文锁定为正确答案。

| 位置 | 证据与结论 |
| --- | --- |
| M02 night_scene 38–54、xuyan_interview 10、25–35，M03 next_day_visit 18–19 | 夜间沈舟没看清追兵。次日许砚说沿河岸跑、两人往东退，柳清禾先提出查渡口。复诊时“许兄说的渡口”归因不准。建议“我也想去渡口看看。一起走吧。”随后“先去渡口”是人物计划，任务允许跳过。 |
| M04 dock_evidence_before 1–3，仓房渡口两线 10–13 | 沈舟见齐整断口，柳清禾见血，但她明确说时点不好说。短刀男子承认割绳在战后。若不打算写沈舟试探，建议“渡口的缆绳让人割了。昨夜你们在那儿吗？”四线共有的“昨夜渡口有人受了伤”也将遇袭地点说得过实，可一并改问“昨夜河岸边有人受伤。两位可曾见过？” |
| M03 pharmacy_evidence_before 8，M05 packaging_paper 1–3，仓房药铺两线 | 店家能证实药品和红印，不能认人。含药铺线才指认红印。独立包装纸交互没有作为开战前置，剧中可现场看到纸。建议用“你脚边那张纸，印记倒像药铺的。”保留可选交互，不新增必须调查的门槛。 |
| 仓房双线索 33–48、57–73，M02 compensation_delivery 3–10 | 时间地点来自受雇者供述。信物只相似。拦信动机是转述，男子不知道内容及真假，回报许砚时仍保留疑问。08 仅强调话中后果，未将其升级为事实。 |
| M02 package_transfer 6–18、urgent_report 10–26、care_arrangement 3，M01 chapter_finish 3–13 | 托付的信先由许砚拆阅，急信后来才带来掌门失联和火灾消息。未据相似铜牌定罪。复诊 9–11 的请医承诺说的是孩子，未明说也负责许砚，可收窄为“我会把联络办法留给掌柜。”并与后文合并审稿。 |
| 支线抽查 | 纸鸢争夺者说是自己的，沈舟问修补处核实。Q02 修网村民只指地点，柳清禾需见实物。Q03 老人先给姓氏、眉疤和年限，商人再讲欠债，交信时沈舟保留消息来源。未据此推断三条支线所有排列均已人工验收。 |

[19 项复查](f12-story-authoring.md)按原因逐组保留。退场后 3 条提示仍有在场冲突，演出专用 4 条和跨图 1 条受输入/离场约束，入口限制 3 条、阶段优先 4 条均无新增稳定窗口。中断补救 2 条沿用 F26 隔离证据，战斗区 1 条、柜台 1 条保持原交互。F12.08 隔离删除没有增加完成数。本轮不迁移该候选，正式统计仍按 112/131。综合版的高亮和展示绑定不能证明玩家已触发相关事件，也不增加正式证据。剧情建议均待后续审稿，不进入本次发布内容。

## F33 · 仓房三条独立重放

在仓库根目录分别运行以下命令。三条新脚本使用现成的文件入口，从新局走完首诊、雨夜和复诊，再决定是否问掌柜、查渡口。各自在仓房战前和战后实际写读临时档。尾段完成后先查当前地图的完成回执，再通过存档快照完整比对和读档后的退场、调查记录核验持久结果。加载前的运行日志不会写入新会话。双线索保留原有内置入口及检查点 08。没有为外置包、浏览器或覆盖率报告推断新入口。

```bash
./gradlew storyReplay --args="engine-gdx/src/test/resources/f13/warehouse-dock.story"
./gradlew storyReplay --args="engine-gdx/src/test/resources/f13/warehouse-pharmacy.story"
./gradlew storyReplay --args="engine-gdx/src/test/resources/f13/warehouse-none.story"
./gradlew storyReplay --args="--example warehouse-both"
```

[测试](../../engine-gdx/src/test/java/com/valuetodays/rpgnext/gdx/WarehouseReplayTest.java)逐份读取相同资源并执行。负例在无调查脚本的内存副本中要求渡口调查已完成，必须在 M05 战前按原文件行号失败。

## F34 · 分派与剧情长度

运行 `./gradlew :engine-core:test --tests '*DispatchScaleTest' --rerun-tasks`。在测试 XML 中查看 system-out 的稳定排序摘要和 system-err 的 15 组原始统计。每组先预热 200 次，再测 101 次单操作。按最近秩取 P50、P95 和线程分配字节中位数，分配计数不可用时记 -1。只对语义设断言。

- 固定地图、移动事实和 1 个命中，分别配置 50、100、500、1000 个事件。再固定 1000 个事件令 10、100、1000 个同区命中。独立优先级桶检查降序及同优先级 ID 升序。计时含候选收集、排序及结果列表，未混入条件判断。
- 单个已选事件核对 1、32、256、1000 个全部满足的旗标条件。另在计时外删除末项验证拒绝。
- 10、100、500、1000 句逐句确认。计时含创建调度器、入队、推进、核对顺序、完成记录与锁检查。无渲染或玩家等待，不代表帧时间。
