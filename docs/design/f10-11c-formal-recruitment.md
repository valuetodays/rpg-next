# F10.11C · 正式入队演出 v22

2026-12-25 · 正式候选；实际 FULL PR/main 后才能记为工程完成。#122/#75 保留开放。基线：

F10.11B [PR #187](https://github.com/valuetodays/rpg-next/pull/187) / [PR CI #585](https://github.com/valuetodays/rpg-next/actions/runs/51806779824) / [Main CI #586](https://github.com/valuetodays/rpg-next/actions/runs/51807233905) FULL SUCCESS，工程 main `84851e53e1da0940ee96709c91f2856eb8ad2bdc`；实际 XML artifact 17856662014 / 17857765093 均573/573（265 core、308 gdx），0 failure/error/skip；audit 17857365881 / 17857571068 精确 checkout、FULL、五阶段 success、errors=[]，desktop BLOCKED_ENVIRONMENT，delivery 按策略 skipped。首轮 #584 单个重试断言误判同步传送，已修复并全量验证。[证据](https://github.com/valuetodays/rpg-next/pull/187#issuecomment-8070006522)。

## 最小正式迁移

用户同意继续方案 A，原技术入队时点不变。正式 chapter-01-classified-v22 只修改 manifest revision 与 chapter-01-map-content.properties 的 M03 next_day_visit 整个事件，内容与 [F10.11B](f10-11b-recruitment-candidate.md) 已验证 fixture 精确相同。原 1–13 动作保持；柳从 (5,8) 走至 (8,3)，与 (8,2) 的沈相向，镜头转向沈；二人对白完成后原 COMMIT_FLAGS 在第20动作原子提交。保持 child_revisited/xuyan_interviewed/healer_joined/investigation_open、ONCE 键、条件、优先级与锁，不引入新任务、条件、状态、经济、正式系统提示或生产 Java。M02 柳仍是独立场景人物，非队员；章末继续同行不是第一次入队。具体对白见正式 [S04 稿](first-installment-chapter-01-script-v1.md)。

## 历史回归与存档

- 冻结基线 84851e53e1da0940ee96709c91f2856eb8ad2bdc 的全部20个 manifest 文件，直接使用原 Git blob（包括二进制），存放测试专属 fixtures/f10-11c/v21。HistoricalV21 不回落现行资源。Git blob SHA 校验与完整清单、除两文件外逐字节相等；章配置差异仅候选事件，其他字节不动。
- 保留 F10.11B 3项候选测试，以冻结 v21 执行；原失败 guard 负例还检查真实 v22 retry，未提前入队及不消耗 ONCE。原 V20→V21 宝箱测试以冻结 v21 保留语义；现行 v22 宝箱及独立调试房继续回归。现行跨图 blackout fixture 随事件长度调整，原断言不减；现行全章四线索分支、Q01/Q02/Q03 交错/领队及现行整章已安装回归继续运行。
- 新增2项正式测试：冻结及精确差异；真实安装 v21、通过输入生成入队前/后旧磁盘档，安装/激活 v22，前档走新演出、后档不重播，真实队伍与原经济/完成状态一致，v22 新档重读、激活 v21 后新档及原档可读、旧前档走原演出，原档字节保持。仅证明这些 v21/v22 档可互读，不保证任意旧版本或任意新档回退；更新前保留原档。
- 预期575项（265 core/310 gdx），原573项保留。PR/main 实际 XML、audit、所需 build 门禁；真实 GPU 画面及玩家仍未测试，待集中验收。

## 体验验收

参见 [集中试玩回归](f10-consolidated-playtest-regression.md)。不改正式参战剧情、美术、第二章、RC2、最终冻结。不因 CI 通过关闭反馈 Issue。
