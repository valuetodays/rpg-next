# D25.05C2 — 正式内容包分类 JSON 迁移

2026-12-17。C1 PR #21 / CI #240 SUCCESS 已合并至 main `e475e91a3637c6163fd6ce9b0d61e96f1aa2b19e`。C2 将之前验收的 279 项规则配置迁移为正式资源，新 CI 待核验。

## 生产数据源

manifest 默认 revision=chapter-01-classified-v1，避免覆盖旧 chapter-01-v1。base=content/chapter-01-base.properties，仅保留标题、角色名称、旧场景地图与事件等非分类规则。四个正式 JSON 位于 engine-gdx/src/main/resources/content/：

- skills.json：4 种武学。
- growth.json：主角与两名伙伴的独立成长链。
- items.json：9 种物品、初始背包、商店及价格。
- encounters.json：7 种战斗遭遇、敌人、奖励、掉落物。

四个文件由 C1 已验证的等价夹具提升为生产资源，不调整任何值；删除重复 JSON 测试副本。旧 engine-core/src/main/resources/content/prologue.properties 保留为历史单文件兼容基线及核心场景回归输入，不是新正式内容包的编辑入口，不由新 manifest 导出。不要在两个地方同步编辑正式规则；如以后修改正式配置，应明确更新需要匹配的迁移/历史测试断言，不能无声改变历史基线。现有章节地图、剧情、美术与表现配置仍由原文件负责。JSON 格式详见 [C1](d25-05c1-classified-rules.md)。

## 升级与回滚

旧 manifest 仍可加载，禁止混用原规则键与分类文件。新引擎可以安装/激活新旧版本；旧引擎不支持新 manifest 的 rules.*。新 revision 不覆盖已有版本，安装仍先私有 staging、校验、原子发布，再独立激活。旧存档结构不变，角色/装备/武学/事件 ID 不变。实际运行时要重新启动并使用支持 C2 的引擎；仅换外置 JSON 不需要重新编译之后的规则数值修改。

## 回归

ClassifiedRuleFilesTest 从冻结的单文件基线重建旧包，与新正式导出包比较全部 279 个规则键值、battle/inventory/objectives 和初始存档，独立编辑新包不污染内置资源；保留部分 manifest、混用、路径、类型、未知/重复/缺失/引用错误测试。ContentInstallationTest 新增旧版安装、旧档磁盘写入、新版安装但不激活、新版激活、文件逐字节复制、读档、写档、回滚、旧文件不变及缺失 JSON 安装失败不改变 active.txt 的检查。ChapterOnePlaythroughTest 的 M06 隔离内容实验改用 JSON 新增武学、学习链和药品，原主线、支线、事件、存档与奖励验收不删减。StoryContentBundleTest 更新 manifest base 路径安全回归。现有 Windows 脚本基于 revision 动态读取，无需指定旧版本号。

CI 尚待核验，不宣称全部测试或实际桌面通过。下一步 D25.05D 独立表现数据与外置音频（优先音频资源加载与生命周期），再开展正式角色与武学美术制作。Issue #13 仍待集中实际试玩，Issue #1 暂缓。第一章未最终冻结，不开始第二章、不发布 RC2。

## CI 修订

CI #242 FAIL：Windows build/test 中 engine-gdx 105 项测试有 1 项失败（ClassifiedRuleFilesTest.java:91）；负向夹具以 LF 字符串删除 CRLF manifest 行，未实际构造缺失声明。改为逐行过滤并断言原键存在、新文本不含该键，保留原拒绝加载断言。重新运行 CI，结果待核验。
