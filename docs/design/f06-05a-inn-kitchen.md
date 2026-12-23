# F06.05A · 正式厨房及客栈伙计

2026-12-23 · 前序 F06.04C PR #91 / CI #398/main #399 SUCCESS（420 tests）。

- 正式 v7 资源 M02 新增门 (19,14)，回厅点 (20,14)，M07 12×10 厨房入口 (9,2)、回厅触发 (9,1)。沿用 F06.01 占位家具、共享图块，原碰撞和旧人物锚点不变；预留后门但不开放。
- 伙计 char_f 的 HOME 槽 M02 (18,10)，VISIT 槽 M07 (8,2)，使用大厅服务位等待 4 秒、独立门侧格 (18,14) 跨图，厨房等待 5 秒后返场；玩家留厅可看到返回，其他地图默认冻结。两向门及返场坐标分离，不抢玩家入场格。默认闲聊无旗标与任务。实际动线与节奏待 Windows 集中实机。
- E05 的三张旧隔离实验 M06/M07/M08 实际占用正式 M07/M08 候选编号，迁往 M90–M92，M06 仍供单独测试。固定原大厅模板为隔离夹具，避免随正式布局/演员演化污染实验；保留所有原生续接/回退断言。实验身份 char_za～char_zd 与正式 char_f 分离。
- 正式厨房包加载、原厅几何、设施路线、格移双向门无回弹、当前格式磁盘存档、单身份离屏返程及复原自动化；整章、支线、E05/native/Unicode 回归继续运行。本 PR CI 待核验。
- 不增加正式美术、不写生产 Java、不开发第二章、不发 RC2。F06.05B 在第 41 句后安排老板 char_e 独立跨图与原剧情返场，单独 PR。

## 本地自动化验证（2026-12-23）

CI #400 三次因账户计算额度耗尽未分配 runner，确认无构建步骤。用户决定先由 Windows 11 本地运行自动化、上传 ZIP，保留原 GitHub Actions 工作流。新增 tools/verify-local-ci.ps1，使用完整预期 SHA 和独立干净 worktree，依次调用原 PR CI 的 Gradle build/test、installDist、内容更新回退、native E05、实际桌面；不执行仅 workflow_dispatch 的候选发布。证据含 SHA、平台、JDK、起止时间、步骤耗时、退出码、JUnit XML、既有 txt/log/PNG、ZIP 哈希。失败或桌面阻塞如实记录，非 PASS 返回非零。不上传 app-image、存档或凭据；日志可能含本机路径，上传前可检查。脚本未在 Windows 上执行，待首次本地验证。GitHub CI 仍失败，合并需检查门禁和明确处理本地证据策略，不能冒充 GitHub SUCCESS 或绕过保护。

用户确认日常入口优先使用 Git Bash；新增 `tools/verify-local-ci.sh <完整预期 SHA>` 作为 Windows Git Bash 入口，调用现有 PowerShell 7 后端（原脚本含 jpackage、Win32 原生启动检查和桌面报告），避免重复实现测试。Git Bash 处理路径转换，非 Windows 环境明确拒绝。后续跨平台验证默认 Bash，只有已有 Windows 专用验证使用 PowerShell。首次真实执行待用户上传 ZIP。
