# F06.05B · 老板烧水行动与返场

2026-12-23 · F06.05A PR #92 已合并 main `343834530b6530171cd3f347ba4352fb379f8970`。用户明确确认 GitHub Actions 额度恢复前暂以精确 PR HEAD 的本地全套自动化 PASS 为合并依据；保留 hosted workflow，不修改现有分支保护、不冒充 CI SUCCESS，合并后仍核对 main CI；恢复 hosted 额度后恢复原正常门禁。Windows 11 实际验证 `69d15cf1a907fdb03eb8e8cfe34194ed06c7311f`、ZIP SHA256 `3e6af9b592f044a585741b055ba9dfa6fcaa6e4f8b384dde2cee02f76d12424a`，2026-12-23 23:13:02–23:14:52 +08:00（110.177s）；421 JUnit（229+192）全 PASS、0 failure/error/skipped，五阶段均 exit 0，内容回退、native E05、实际桌面空格/Unicode 均 PASS。PR CI #404 与 main CI #405 均 failure、未运行任何 job steps，不能视为 hosted PASS。用户认可 %TEMP%\\rpg-next 报告目录。

## 外置实现

- 正式包 v8。老板 char_e 的 HOME 是 M02 原柜台 (17,12)，VISIT 是 M07 (10,2)，同一人物、同一临时外观，不加入队伍或 growth；厨房默认闲聊复用原老板台词以满足内容校验，正常夜间场景中不可交互。
- night_scene 原 55 动作的对白、先后、旗标、转向和等待保持原语义；第 41 动作说完「我去烧水，拿干净布。」后，镜头转向老板，MOVE_TO (19,13)，NPC_CROSS 至 M07 (10,2)，镜头回柳清禾。最后一句「我知道。」之后，反向 NPC_CROSS，镜头跟随老板沿原路返回 (17,12) 面南，回到主角再执行原结尾及 night_scene_done。原子跨图不切换玩家地图，不新增场景或任务；在原 ALL 锁内不可保存。无额外正式道具或取物动画，不声称实现可观察的厨房操作；离屏期间保留原沈柳对话。
- 两个 NPC 的门侧格分离，老板 (19,13)/(10,2)，伙计 (18,14)/(8,2)，玩家门/入场格保持不变。剧情期间已有日常暂停与正常格移保证不会让伙计抢门；不改变厨房碰撞、大厅原锚点和原支线。
- 自动化：所有真主线通关路径强化观察老板实际出/返走位、镜头、离屏对白阶段、地图不切换、夜间禁止存档及返回状态；新增当前版本磁盘往返、回访/默认主线问询与唯一身份测试，厨房见不到未访问的老板；原 NPC 默认闲聊校验槽位 27→28、正式包 revision 断言同步。F06.05B 待全套 Windows 自动化复验，完成后 F06.06 综合回归；最终由用户集中实机验收。

不写生产 Java，不制正式美术，不开发第二章，不发布 RC2。

## 首轮本地回归

2026-12-23 23:28:32–23:30:16 +08:00，PR #93 首次 Windows 11 本地验证：实际/预期 SHA `0bb497309f934ec5d62fd0f6b1c8b4765a5b9506` 一致；ZIP SHA256 `08ef62939ecd8b51dbd2a03a8d1a35fea78c81c986927652560b70f203c8d0d2`；422 JUnit（core 229/229、gdx 139/193，合计 368 PASS、54 failures、0 errors/skips）。54 个失败均为同一新增测试观察器在老板离开大厅后调用 GridMovement.position("innkeeper") 抛出 Unknown occupant；源码确认 process() 同样要求人物在当前占用表。改用 positions().get() 并仅在人物存在时读 process()，保留离屏、返场、镜头和存读档断言。生产 Java/剧情资源不改；01-build-test exit 1，耗时 101.987s，总耗时 103.253s；后续四阶段未执行。等待修订 SHA 全套复验，不合并。

## 第二轮本地回归

2026-12-23 23:42:57–23:44:26 +08:00，PR #93 第二轮本地验证：实际/预期 `d70cb9ac6d10d992a8711cb135b22e63b3e913f4` 一致，ZIP SHA256 `58088217c8ed95d615a63dd47fabefae362caddbe36357cba3fe64b50c0922bc`，422 JUnit（core 229/229、gdx 192/193），421 PASS、1 failure、0 errors/skips；前 54 个失败已消失。唯一失败为新测试在完成 openInvestigation 后仍期待老板朝南，实际朝左；原 xuyan_interview 35/38 两次 gaze 含 innkeeper，次晨离场时应捕获最后朝向 LEFT。将 DOWN 断言移到 night_scene 完成、interview 开始前；保留访后 LEFT 和跨地图、磁盘往返、回访账本一致性断言。生产 Java/剧情不改。01-build-test exit 1，88.308s，总 88.968s，未运行后四阶段。待全套复验，不合并。

## 工程验收

F06.05B [PR #93](https://github.com/valuetodays/rpg-next/pull/93) 已合并，main `ce600dec87d074d47d4bc2f4c0a57b17402a1812`。精确 PR HEAD `ddb51bc0b3194e9aaaea1324affead34cd0545c7` Windows 11 本地全套 PASS（用户确认临时门禁）：ZIP `rpg-next-ddb51bc0b319-20261223T154728275Z.zip` SHA256 `87635ac3ca4df8c0b04a30e5ecc46ee7530e53c72f44225e99636a575abf43fb`，2026-12-23 23:47:28–23:50:06 +08:00，158.501s；422 JUnit（229 core、193 gdx）全 PASS、0 failure/error/skipped；五阶段 exit 0，native E05、内容更新回退及实际桌面空格/Unicode PASS（8 PNG）。前两轮测试观察器及朝向误断言均修正。Hosted #408 与 main #409 failure、无 job steps，不视为 hosted SUCCESS。
