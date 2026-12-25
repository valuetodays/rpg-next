# F10.07A4b · 村落生活空间零新增碰撞正式迁移

日期：2026-12-25。状态：正式候选 v19，待 FULL PR/main；桌面视觉验收 pending。关联 #133/#125/#121。

## 合并后工程验收

F10.07A4b [PR #170](https://github.com/valuetodays/rpg-next/pull/170) / [PR CI #547](https://github.com/valuetodays/rpg-next/actions/runs/51733397598) / [main CI #548](https://github.com/valuetodays/rpg-next/actions/runs/51733941125) FULL SUCCESS，main `aaa3353c68e448c5b6a4a52eafd0d6e8adc50d4e`，实际 XML 两次均536/536（255 core、281 gdx），0 failure/error/skip；VillageLivingSpaceMigrationTest 2/2，audit errors=[]、desktop BLOCKED_ENVIRONMENT。[证据](https://github.com/valuetodays/rpg-next/pull/170#issuecomment-8058408188)。

## 工程基线

F10.07A4 [PR #169](https://github.com/valuetodays/rpg-next/pull/169) / [PR CI #545](https://github.com/valuetodays/rpg-next/actions/runs/51732084065) / [main CI #546](https://github.com/valuetodays/rpg-next/actions/runs/51732644418) FULL SUCCESS，main `40eb2c40c08da36730e41726a84a0f07f404f470`，两次实际 XML 均534/534（255 core、279 gdx），0 failure/error/skip，VillageLivingSpaceCandidateTest 3/3，audit errors=[]、desktop BLOCKED_ENVIRONMENT。[合并后证据](https://github.com/valuetodays/rpg-next/pull/169#issuecomment-8057327229)。

## 选择与理由

A4 隔离工程样板把周师傅居所拟放在原空地 x19..22,y8..10，新增12个阻挡格。实际 GameSession.restore → RuntimeCoordinator.restore → GridMovement 校验占位，旧档若停在该区域可能拒绝加载。为一次外观改动增加普适的坐标迁移逻辑会引入不必要的碰撞、触发与角色占位风险。本批采用零新增阻挡方案，保留 A4 fixture 和三项旧测试，不删除历史证据，不更改存档格式或恢复规则。

- 西南既有民居 x2..7,y4..10 的东侧临生活巷一面定义周师傅居所兼修补空间候选，(7,6..9) 依次既有 GID5/11/12/5（木壁、架子、木箱、木壁），均位于旧阻挡内；相邻 (8,6..9) 保持可走，(8,7..9) 原有小路不改。周师傅原站位 (23,13) 继续代表在外修补工作的站点，与住宅分离；不新编身份/家庭/财富/伤病/日常路线。
- 四处既有民居南缘 x2..8,y24；x2..7,y4；x41..46,y24；x35..43,y4 维持 A4 外墙占位改造：原屋顶8替为木壁5、两处窗框9，共28格，全部在旧阻挡。其余包括旧自然边界、水岸、桥、药铺、客栈、老人 M08、生活巷、主支线与交易不变。
- M01 共32个 Entities GID 变化；全部原阻挡格。Ground、Ground Decoration、Foreground、所有对象层、地图尺寸、静态空间（618阻挡、1110可走且静态可达）、其他6图与所有其他正式文件逐字相同，仅 manifest revision v18→v19。没有新增 trigger、可进门或物件拾取。所有资源仍为旧占位 tileset；玩家能否读出房主归属未证实，没有新增房主标识或正式美术。该既有民居距离周师傅现站位较远，是以保持空间兼容为优先的作者布局选择，未来美术/日常动线再讨论。

## 回归与存档

沿用 A2 已批准 fixture 精确重建历史正式 v18（M01/M04），v17 fixture 保留。A3 两项实际 v18 安装测试改为先初始化现行 v19、实际安装激活历史 v18，原往返、精确字节、v17↔v18 存档验证不删。A4 三项候选测试以历史 v18 的 M01 为基线，仍验证原12格增量及旧完整剧情；其余五个正式版号断言明确更新 v19。

保留全部534项；新增2项 GDX（预计536，core255/gdx281）：
1. 真实安装正式 v19，比历史 v18 逐格检查32个允许变化、原碰撞对象与所有空间字段相等，其他文件字节不变，验证临巷可走及周师傅锚点。
2. 实际激活 v18，真实走进原 A4 新增建筑的每个12格并写磁盘存档；不注入任何坐标、旗标或货币。激活 v19，逐个加载并比较完整快照，然后实际写 v19 存档、回退至 v18 再激活 v19；真实走到新临巷侧撞墙及 E 不产生假门，真实原周师傅对白及稳定存档继续有效。

不改变生产 Java 或 CI，不降低校验，无跳过测试。CI 工程合格不替代桌面真实视觉/房主识别，不关闭反馈。FULL PR/main 后 F10.07B 独立装备店；其他暂缓项维持。
