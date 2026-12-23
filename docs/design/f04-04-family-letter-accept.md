# F04.04 ·《迟到的家书》分歧、交涉与取得家书

2026-12-23 · F04.03 [PR #66](https://github.com/valuetodays/rpg-next/pull/66) / [CI #347](https://github.com/valuetodays/rpg-next/actions/runs/51225955802) SUCCESS，合并 main `b721993b51405bfabeb75d93d70df0624c9ec1f1`；[main CI #348](https://github.com/valuetodays/rpg-next/actions/runs/51231369691) SUCCESS。依 [正式剧本 D](f04-02-family-letter-script.md) 实施，继续仅测试外置章节增量。

## 内容契约

- 商人问询 C 已完成且实际 char_a/char_b 在队，主线 investigation_open、已接取、未取信时，下一次 ACTOR:merchant 互动选择 q03_accept（ONCE/80/ALL）。两条可选线索仍不是前置。
- 32 个串行动作，短 scope chapter01.q03.accept 指定 char_a；沈舟 (4,11)、临时柳清禾 (3,11)，商人保持原锚点 (4,12)。按剧本执行 14 句对白、柳 RIGHT、沈 LEFT→UP、商人 RIGHT→DOWN 及 0.5/0.5/0.6/0.3 秒停顿。商人自行作出决定，不增加付款、强取、玩家选项或信文，不改变人物认知边界。
- 退场并精确恢复本场短 scope，再设置 chapter01.q03.delivery 为 char_a，最终 COMMIT_FLAGS 原子提交 q03_letter_received。取消或拒绝提交不消耗 ONCE、不发家书、恢复先前领队和场景演员；不声称普通 NPC 走位自动回滚。
- 家书为独立 story.item.q03_letter（ITEM，acquired=q03_letter_received；released 将随 F04.05 的 q03_delivered 一起声明）；普通背包和银两不变。测试日志扩展 inquire,accept，暂止于取得家书，显示 COMPLETE 只表示夹具边界；F04.05 将增加交付步骤。正式包仍无 Q03 任务、事件、物品。
- 尚未交付，尚未实现 E/F。商人原一次性日常与默认对白不删；阶段回访在 F04.07 完成。持有家书不会意味着老人已收信、青年同意或已归乡。

## 自动化门禁

沿用 FamilyLetterQuestContentTest 及真实 StoryContentBundle、主线和地图输入；新增三个测试，包含：
- 三个合法相邻来向（西、东、南）实际输入、完整 D 台词顺序、台词间朝向、双方同屏站位、取得前无持有物、交涉完成后只持有一份、旧 scope 与新的长 scope 有序并存、切图和当前版本存读档、旧日常及银两/普通背包/其他故事物品不变。
- C 后 char_b 离队阻止 D、存读档和归队恢复；已获信后再次离队、重入不重复获取。
- 测试夹具注入末尾 CONFIRM 取消或错误提交守卫，检查发信事实、ONCE、长短 scope、临时演员、稳定存读档以及资源不变；正式脚本没有 CONFIRM。
- 现有五个测试保留，C 后日志 ACTIVE 并仅提示再与商人交谈。测试输入驱动器增加指定来向的重载，不修改生产代码。

静态核对属性键唯一、编号连续、最终 COMMIT_FLAGS、剧本对白及动作。CI 运行结果待核验；玩家视觉与节奏不作通过声明。下一步 F04.05 老人收信及反应，仍不启用正式支线。不改生产 Java、正式地图、资源、存档格式，不制作美术、不开发第二章。

[CI #349](https://github.com/valuetodays/rpg-next/actions/runs/51232453210) 的 7 个隔离 Q03 测试在包加载时失败；实际 JUnit XML 原因为 StoryJournal.validateReferences 拒绝尚未定义的 q03_delivered。遵循 F03.05 同样的阶段契约，暂不声明 released，F04.05 与交付事实同时补上；保留加载器严格校验，不在生产或测试内容中虚构交付事件。修复待复验。

[CI #350](https://github.com/valuetodays/rpg-next/actions/runs/51232895772) JUnit XML 确认 released 属性键本身为必填，报 Missing content key。按 F03.05 夹具约定保留 `story.item.q03_letter.released=` 空值（非未定义 Flag），待 F04.05 填入真实交付事实；复验待确认。

F04.04 [PR #67](https://github.com/valuetodays/rpg-next/pull/67) / [CI #351](https://github.com/valuetodays/rpg-next/actions/runs/51233361734)、[main #352](https://github.com/valuetodays/rpg-next/actions/runs/51234080424) SUCCESS，合并 main cbacd57d。
