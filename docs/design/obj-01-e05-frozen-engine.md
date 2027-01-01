# OBJ-01 · E05 固定引擎的跨章节验收

## 可复现范围

在 Windows x64、JDK 25 和 PowerShell 7 下，CI 先执行 clean test build 与 :launcher-desktop:installDist，再运行 tools/verify-native-content.ps1 -KeepImage。已有原生更新回退演练通过后，脚本调用 tools/e05/verify.ps1。仅在 launcher-desktop/build/native-content-evidence 的临时工程镜像中操作，不向正式资源目录发布测试剧情。不要指向玩家安装目录。

冻结点位于 jpackage 及 Windows 路径处理之后、内容初始化之前。RpgNext.exe 负责导出、安装、激活、拒绝错误包、回退和自检。测试驱动由 Gradle 预先编译到 engine-gdx/build/e05，不打入产品。每个阶段单独启动一个 JDK 进程，仅从镜像 app 目录加载引擎 JAR，检查 GameSession 与 StoryContentBundle 的实际来源。通过输入驱动真实地图、事件、战斗及存档。测试进程不创建 OpenGL 窗口，不验证渲染、菜单或操作手感。

## 内容与路径

在导出的临时包追加 tools/e05 下的外置数据。M90–M92 复用客栈布局，替换地图 ID、人物锚点和出口，新增五名 NPC、一个可控伙伴、一条主线、一条支线、五种药物、三种主动武学、普通战和首领战各一场。过场复用 CONTINUATION 与 ONCE。首领使用 BOSS 表现和独立数值，无分阶段机制。测试资料不属于正式第二章。

| 阶段 | 可核查断言 |
|---|---|
| baseline | 原包从新游戏抵达出口，独立保存结章前与完成档 |
| live | 更新包从新游戏连续进入 M90，比较出口前状态和继承数据，领取支线奖励，重复交谈，普通战后保存 |
| live-restart | 新进程恢复 M91，确认不会重复战斗发奖，进入 M92 打败首领，回访 M01，结章及读档 |
| upgrade | 直接读原完成档，入口演出期间不能保存，到达快照与 live 一致。跳过支线，普通战后保存 |
| upgrade-restart | 独立读档，支线仍处于进行中时也能回访及结章 |
| 错误包 | 用缺失入口的独立版本安装，检查退出码、诊断、版本目录、指针和 EXE 自检 |
| rollback | 重新激活原包，分别恢复原结章前和完成档，重新结章结果一致 |

两个流程均要求战斗记录中实际出现新增技能并造成伤害，检查银两与掉落数量。跨章比较完整人物记录、背包、银两、Flag 和 ONCE 差集。比较只覆盖该路线实际取得的状态，不表示每种装备和异常状态的组合都被穷举。回退只承诺使用原兼容存档，不把新版存档交给旧版继续写入。

## 证据

检查同一 Actions 运行的 native-content-evidence 制品和步骤日志。engine-before.txt 与 engine-after.txt 列出 EXE 及 app 文件 SHA-256，e05-tools.txt 列出测试工具哈希，e05-java-before.txt 和 e05-java-after.txt 核对生产 Java 源文件，e05-content.txt 核对导出修改后与安装后资源哈希。e05.txt 记录提交、阶段、实际加载位置、战斗、存档摘要及起止时间。只有全部阶段通过、指针与哈希检查通过且外层原生更新步骤成功，才能认定本轮工程验收通过。CI 使用临时合并提交时以本次 GITHUB_SHA 为准。不能用上一轮绿色构建替代本轮证据。

本次不改变生产 Java 和正式资源。测试驱动、测试夹具和构建脚本作为验收工具独立维护。流程只检查约定的资源类型与实际生成的文件，不提供不受信任内容包的安全认证。成品验收仍按第一章集中试玩方案进行。

## 首次运行记录

[CI #285](https://github.com/valuetodays/rpg-next/actions/runs/50823189323) 对应 PR 头提交 `8f70ac57`，六个阶段均有 E05_PASS，演练耗时 22.90 秒。两条路径均实际使用 trial_hit1、trial_hit2、trial_hit3，普通战后银两 11、首领战后 32。错误入口 missing_opener 被拒绝，激活指针保持不变。原包恢复成功，程序与测试工具哈希未变。此轮尚未包含后续增加的生产 Java 前后比对及内容安装前后哈希比对。桌面窗口因 WGL 驱动缺失未验证。
