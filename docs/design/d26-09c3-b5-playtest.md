# D26.09C3 B5 · 第一章集中试玩

[批次计划](d26-09c3-b-map-continuity-plan.md) · [村西](d26-09c3-b3-west.md) · [室内](d26-09c3-b2-interior-doors.md) · [白沿草](d26-09c3-b4-herb.md)

B4 [#227](https://github.com/valuetodays/rpg-next/pull/227) 的 [PR #665](https://github.com/valuetodays/rpg-next/actions/runs/51963301403)、[Main #666](https://github.com/valuetodays/rpg-next/actions/runs/51963809706) 各 FULL 610/610，审计无错误。B5 新增累计候选流程，实际 XML 和范围审计见关联 PR。工程回归与玩家实机反馈分开记录。

## B5a 修正及启动

原 B5 在玩家 Windows 启动时报错 `Legacy and independent presentation keys cannot be mixed`。此前 #668 通过的是 v22 布局夹具，没有启用外置 presentation.json，不能证明原包加载成功。停用原 B5。B5a 恢复 B3-west 的角色配置，将白沿草加入独立 JSON 的 staticImages，保留原 32 个定义。相对 B5 仅修改上述两份配置和修订号，所有地图、PNG、剧情不变。

手动解压 `rpg-next-D26.09C3-B5a.zip` 至 integration-candidates。SHA-256 为 `1fbdd4cd526e2ca3b256b28678faadb5b0c0d5f71ef8bc4ecee37fdf1d900979`。从 Git Bash 启动，已更新至 877a9e9 的引擎可直接使用。

```bash
cd /d/ws/git-github/rpg-next && ./gradlew :engine-gdx:debugWalk --args="D:/ws/git-github/rpg-next-art/integration-candidates/chapter-01-art-d26-09c3-b5a/content-pack"
```

左 Shift 临时加速，独立临时存档，请在同一进程内测试读档。可选的自动检查使用更新后的 main 和 PowerShell 7，指定 JAVA_HOME 为 JDK 25。执行 `pwsh -NoProfile -File tools/play-b5.ps1 -Zip "D:/ws/git-github/rpg-next-art/integration-candidates/rpg-next-D26.09C3-B5a.zip" -CheckOnly`，仅此流程会额外解压到临时目录。

CI 使用 B5a 实际 manifest、角色与展示配置和白沿草成品，其余外置图片使用同尺寸占位，保留旧格式专项及正式 v22 路线。重新混入旧键必须报错。CI 不代表完整 ZIP 已在玩家机器上完成渲染。

## 建议一次走完

1. 新游戏进村后试左 Shift 加方向键，松开恢复，右 Shift 不加速。沿村西水边走南北两条路，尝试越界，再进出老人住宅、装备铺。
2. 药铺诊脉、客栈治疗、厨房往返。观察门槛与六芒星是否对齐。调查开启后到药铺外接妇人委托，进店从左侧问药，试中央交易和旁边调查。
3. 可先去东岸看未获线索时没有草。回村找补网人，过东桥去东岸近郊。检查邻图无任务物件、木桥连贯，进入后在水边看到白边绿叶。采集前存档，面对草按 E，确认对白期间仍可见，获得后消失，重复按 E、读采集后存档和跨图均不再生。
4. 回药铺从新空出的左侧位置交药，出门致谢。走旧仓房进出和战斗。按需继续到章末。本轮无需逐点反馈，只汇总异常及复现位置。

只计入玩家实际确认的结果。未启动 C/D/E、交易当铺、正式轻功、第二章或 RC2，未关闭反馈 Issue。

## B5a 试玩回收

玩家已进入游戏并结束本轮反馈收集。新增 [C3-22 与 C3-23](d26-09c3-playtest-feedback.md)，分别涉及岸边上下行走时的视野跳变与靠近东出口时人物偏心。C3-10 西部对外通路暂缓，保持现状。其余项目未报新问题。

2026-12-27，玩家确认 [C3-22、C3-23 镜头复验](d26-09c3-b1-neighbor-projection.md) 通过，左 Shift 加速时镜头跟随正常。C3-10 仍暂缓。
