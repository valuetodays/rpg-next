# F10.07A4 · 青溪村生活空间隔离候选

日期：2026-12-25。关联 [#133](https://github.com/valuetodays/rpg-next/issues/133)、[#125](https://github.com/valuetodays/rpg-next/issues/125)、[#121](https://github.com/valuetodays/rpg-next/issues/121)。状态：隔离工程候选，待 FULL PR/main；正式资源 v18 不变。

## 工程验收

F10.07A4 [PR #169](https://github.com/valuetodays/rpg-next/pull/169) / [PR CI #545](https://github.com/valuetodays/rpg-next/actions/runs/51732084065) / [main CI #546](https://github.com/valuetodays/rpg-next/actions/runs/51732644418) FULL SUCCESS，main `40eb2c40c08da36730e41726a84a0f07f404f470`，两次实际 XML 均534/534（255 core、279 gdx），0 failure/error/skip，VillageLivingSpaceCandidateTest 3/3，audit errors=[]、desktop BLOCKED_ENVIRONMENT。[合并后证据](https://github.com/valuetodays/rpg-next/pull/169#issuecomment-8057327229)。 A4b 改用零新增碰撞布局；保留本候选作为历史测试，不将12格新增占地迁移到正式资源。

## 基线

F10.07A3 [PR #168](https://github.com/valuetodays/rpg-next/pull/168) / [PR CI #543](https://github.com/valuetodays/rpg-next/actions/runs/51730158846) / [main CI #544](https://github.com/valuetodays/rpg-next/actions/runs/51730764981) FULL SUCCESS，main `7d85b91af3a4afde8bb6ce90fb3fd28e57c14d1c`，实际 XML 两次均531/531（255 core、276 gdx），0 failure/error/skip，NaturalBoundaryCandidateTest 6/6，audit errors=[]，desktop BLOCKED_ENVIRONMENT。[合并后证据](https://github.com/valuetodays/rpg-next/pull/168#issuecomment-8057091608)。

## 空间与外观

使用现行 M01 48×36 的坐标，逻辑左下为原点。保留四组既有民居，并优先避免新增独占动态 NPC 家庭或剧情。西南民居距离周师傅当前站位 (23,13) 较远，还紧邻老人西侧生活巷；本次候选采用西岸南侧原空地中的小型 4×3 建筑，近于周师傅，仍保留周围开阔通行格。此为可回退的作者布局决策，非最终房屋审批。

| 空间 | 格子（含端点） | 处理 |
| --- | --- | --- |
| 周师傅居所兼修补空间 | x19..22,y8..10 | 新增 12 个实体阻挡格；上两排旧屋顶 GID8，南面木壁 GID5、架子 GID11、木箱 GID12；不设置门图标、门触发、拾取、室内或新对白。 |
| 屋旁小路 | x23,y8..12 | 五格 Ground Decoration GID2，全部可走；保持周师傅站点 (23,13) 不动。 |
| 西北/西南/东北/东南民居 | x2..8,y24；x2..7,y4；x41..46,y24；x35..43,y4 | 原占地南边一排旧屋顶改木壁/窗框 GID5/9，28 格全在原碰撞内；不指定未证实亲属/房主。 |

合计修改45视觉格（40 Entities、5 Ground Decoration），保留 Ground、Foreground、原碰撞对象（仅追加 zhou-home-workshop）、全部触发/出生/演员对象、七图清单、同一旧 tileset。M01 阻挡 618→630、可走及静态可达 1110→1098；差集严格为新建筑12格，没有隔断其余任何格。原河桥、药铺/客栈/老人门、支线及交易锚点不改，其他6图及所有事件文件逐字相同。沿用原居民/商旅归属原则：老人 M08，经营者可共享经营生活空间，四处民居为村民外观占位，不强制每人独立室内。周师傅归属暂以作者文档及屋体对象名记录，旧 tile 不足以证明玩家能识别具体房主；将来正式外观/标识与可能进入性需单独验证，不添加身世、财产、伤病、NPC 日常。

## 测试与边界

在 test fixture 单独替换 M01，revision fixture-f10-07a4，实际外置载入；不打包进正式 v18，不改生产 Java、剧情、经济、资源清单或 CI。保留531项，新增3项 GDX（预计534：core255／gdx279）：

1. 所有图层逐格断言允许差异，原碰撞、原演员/触发/出生、其余可达格全等，计算确切新增阻挡，逐字节保护其他外置文件。
2. 真实行至新屋东侧，尝试撞墙及 E 不出现假门或事件；磁盘存读档、原周师傅可交互、真实开启调查及老人家出入/等候不变。
3. 真实纸鸢战斗、回村领5两、交药、报告、支付2两、告诉梁婶，保持原台词事件、反馈及稳定存档，不注入旗标或银两。

重要：新增占地改变静态碰撞，正式 v18 的存档可能正处在这12格内；此次只验证候选自身合法位置存读档，不宣称旧档可无损激活候选。正式迁移必须明确处理占地内旧档（例如明确的受控拒绝/迁移方案或改为零新增阻挡布局），并单独回归；候选未升级正式版本。既有 FULL CI 和桌面证据口径不变。实际美术、进入性、房主识别、旧档策略均 pending；#133 等反馈保持开放。

后续：A4 正式迁移（如经验证）与 F10.07B 独立装备铺按阶段执行。F10.09B、F10.10、#122、正式美术、第二章、RC2 暂缓。
