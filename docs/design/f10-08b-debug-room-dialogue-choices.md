# F10.08B · 独立调试小屋对话选择样板

日期：2026-12-25。关联 #131、#132。状态：工程完成，FULL PR/main 已核验；未实机验收。

F10.08A [PR #175](https://github.com/valuetodays/rpg-next/pull/175) / [PR CI #558](https://github.com/valuetodays/rpg-next/actions/runs/51761008447) / [main CI #559](https://github.com/valuetodays/rpg-next/actions/runs/51762211259) FULL SUCCESS，main `5c3bc93ab55f8b6faaf6b6d869040254925942f5`，实际 XML 两次均551/551（259 core、292 gdx），0 failure/error/skip，audit errors=[]、desktop BLOCKED_ENVIRONMENT。[证据](https://github.com/valuetodays/rpg-next/pull/175#issuecomment-8062221128)。

## 实施范围

- 仅测试资源 DEBUG_ROOM 升级 revision `debug-room-f10-08b`（现有独立启动器严格校验同步），向东扩展3列，23×10；原12站坐标、原地面/西北南墙逻辑、人物出生、交易、物件、经济及所有脚本保持，东墙移至 x=22。采用现有地图相机随角色滚动（736世界像素宽，超出现有690像素视口，初始不保证全部台标签同屏）。未引入正式资源或新美术。
- (20,1) 实体单格「两项选择」独立 E 触发，先普通对白再 CHOICE，玉佩/竹笛两个稳定 ID。每项一条不同 SAY 和专属 SET_FLAG，最后共同 SAY、完成旗标。
- (20,7) 实体单格「四项选择」直接 CHOICE，铜钱/书卷/纸鸢/灯笼，四项各独立 SAY 和专属 SET_FLAG，随后共同尾段。两站使用真实 ONCE/ALL、原调度器及原界面；不使用正式剧本、银两、道具、奖励或任务旗标。不新增生产 Java 或存档 schema。
- 打开选择时上下键切换，E/Enter/Space 确认，Esc 取消；取消不消费本次 ONCE，不执行分支/尾段，稳定后 E 可重新选择。原调试专属 rearm 机制只清当前已完成站的 ONCE 键，保留此前旗标及其它站点进度；因此重复选择可能积累调试旗标，这是刻意保留的原 rearm 语义。R 安全整会话重置才清除所有旗标/存档；活动中禁止 R 与保存。
- 真实 disk save 只在稳定态建立，使用已有 SaveFile；普通 GameSession 重读后依然阻止 ONCE，独立调试 rearm 才允许再次运行，不改生产事务。

## 验证契约

保留551项（259 core、292 gdx），新增2项 GDX（预计553）。原台站布局断言加强14台可达、固定原12台坐标、唯一实体格/标签；隔离测试明确正式 v20 catalog 无样板/CHOICE、正式导出仍无 debug 文件。新增真实2项：两项选择前后输入、环绕/长按/同帧互斥、取消重试、锁及原子完成、独立磁盘写读、原 ONCE 拒绝及调试 rearm 保留此前旗标/其它完成键、R 清除；四项逐个选择、共同尾段/非选副作用为零、逐次真实磁盘恢复、R 重置、不触发正式结章或经济变化。普通 CONFIRM、正式章、安装更新回退及既有全部测试继续 FULL 验证。

## 实机验收计划（仅门禁完成后）

Windows Git Bash 在源码根目录执行 `git pull --ff-only && ./gradlew :engine-gdx:debugRoom`（缓存约10–30秒，首次约1–3分钟，不含窗口停留）。向右移动至新增两站，面向实体格按 E。两项/四项各选择不同路径，核查高亮、输入互斥、对白可见与尾段、Esc 取消后再交互、已完成再触发及 R 重置。检查滚动相机与四项面板实际像素、字形、标签无遮挡。真实桌面证据 pending，不将自动化冒充视觉验收；#131/#132 继续开放。F10.09B、F10.10、#122、正式美术、第二章、RC2 均暂缓。

## 合并后工程证据

F10.08B [PR #176](https://github.com/valuetodays/rpg-next/pull/176) / [PR CI #560](https://github.com/valuetodays/rpg-next/actions/runs/51763042918) / [main CI #561](https://github.com/valuetodays/rpg-next/actions/runs/51764117138) FULL SUCCESS，main `75ee1144d54fe450d20ec830eca3e3e92bec3a83`，实际 XML 两次均553/553（259 core、294 gdx），0 failure/error/skip，ChapterOnePlaythroughTest 32/32、DebugRoomStationsTest 18/18、DebugRoomIsolationTest 4/4，audit errors=[]、desktop BLOCKED_ENVIRONMENT。[证据](https://github.com/valuetodays/rpg-next/pull/176#issuecomment-8062537749)。F10.08A/B 工程完成，正式 v20 不变。 参见 [集中验收](f10-consolidated-playtest-regression.md)。
