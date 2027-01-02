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
