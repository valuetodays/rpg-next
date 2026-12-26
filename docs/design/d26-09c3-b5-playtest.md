# D26.09C3 B5 · 第一章集中试玩

[批次计划](d26-09c3-b-map-continuity-plan.md) · [村西](d26-09c3-b3-west.md) · [室内](d26-09c3-b2-interior-doors.md) · [白沿草](d26-09c3-b4-herb.md)

B4 [#227](https://github.com/valuetodays/rpg-next/pull/227) 的 [PR #665](https://github.com/valuetodays/rpg-next/actions/runs/51963301403)、[Main #666](https://github.com/valuetodays/rpg-next/actions/runs/51963809706) 各 FULL 610/610，审计无错误。B5 新增累计候选流程，实际 XML 和范围审计见关联 PR。工程回归与玩家实机反馈分开记录。

## 独立包

保留下载原件 `rpg-next-D26.09C3-B5.zip`（2,868,264 字节），SHA-256 `15acbfbac998cc0cbd94590a1c799290d0336b43a58a0c4ed48b05b47adea8fc`。基于 B3-west，保留全部八张地图。原 70 项中 67 项按字节不变，更新 manifest、美术配置与章节的图片绑定，新增 objects/white-edge.png，共 71 项。独立目录 `chapter-01-art-d26-09c3-b5/content-pack`。不覆盖原始美术 B3、其他候选、正式 v22 和真实存档。

## Windows Git Bash

JDK 25（JAVA_HOME 指向安装目录）、PowerShell 7。把 ZIP 保留在用户 Downloads，更新 main 后从仓库根目录执行一次。

```bash
pwsh -NoProfile -File tools/play-b5.ps1
```

其他路径可追加 `-Zip "D:/路径/rpg-next-D26.09C3-B5.zip"`。只做自动检查可加 `-CheckOnly`。脚本校验原包摘要、独立解压，指定 RPG_NEXT_B5_PACK 强制在该外置包上运行完整路线并核对版本回执，然后验证文件清单、桌面启动器自检，最后用测试类路径的 DebugWalkLauncher 启动。每次启动使用新临时存档目录，需在同一进程内测试读档。普通启动器无左 Shift 加速。

CI 默认使用累计布局夹具和同一张白沿草成品，不依赖私有 ZIP。原安装 v22 路线保留，另跑候选路线。两者覆盖八图、商店、三条支线、旧仓房、结局及读档，柜台交付按各自碰撞布局走位。托管环境图形受限，不能据此判定外置 ZIP 已通过本地实机验收。

## 建议一次走完

1. 新游戏进村后试左 Shift 加方向键，松开恢复，右 Shift 不加速。沿村西水边走南北两条路，尝试越界，再进出老人住宅、装备铺。
2. 药铺诊脉、客栈治疗、厨房往返。观察门槛与六芒星是否对齐。调查开启后到药铺外接妇人委托，进店从左侧问药，试中央交易和旁边调查。
3. 可先去东岸看未获线索时没有草。回村找补网人，过东桥去东岸近郊。检查邻图无任务物件、木桥连贯，进入后在水边看到白边绿叶。采集前存档，面对草按 E，确认对白期间仍可见，获得后消失，重复按 E、读采集后存档和跨图均不再生。
4. 回药铺从新空出的左侧位置交药，出门致谢。走旧仓房进出和战斗。按需继续到章末。本轮无需逐点反馈，只汇总异常及复现位置。

只计入玩家实际确认的结果。未启动 C/D/E、交易当铺、正式轻功、第二章或 RC2，未关闭反馈 Issue。
