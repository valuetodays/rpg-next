# F10.11B · 沈柳入队隔离候选

2026-12-25 · 按 F10.11A 方案 A，实际技术入队点不变。正式 v21 及引擎不改。

## 候选内容

仅测试资源 fixtures/f10-11b/next-day-visit.properties 替换 M03 next_day_visit 完整事件。测试从官方 v21 导出单独目录，替换该事件与临时 manifest revision fixture-f10-11b；正常安装和正式包不读取候选。前13动作、守卫及更新、ONCE、priority、lock 原样保留；不改变 S02/S03、任务、经验、战斗、角色成长、领队或经济。

回访结束后柳由 (5,8) 走向 (8,3)，与 (8,2) 的沈相向而立，镜头转到沈，二人仍为单人队伍及独立演员。柳：“那我就放心些了。许兄说的渡口，我也想去看看。一起走吧。” 沈：“好。先去渡口，回来再看许兄。” 最后原有 COMMIT_FLAGS 原子提交，char_b 加入且独立演员清理。无新增系统提示、任务、选择或 flag。具体台词和走位属于候选，不代表玩家已接受。

## 自动化门禁

- 实际输入复用全章 Playthrough，回访中尚未入队、不可存档，双向对白时双方位置、朝向、镜头，最后真实 roster、临时演员退出及 ONCE。
- 候选和官方 v21 已入队磁盘档双向读取，旧旗标、人物状态、物品银两、领队、位置与完成记录保持。演出结束方向可不同。
- 真实官方回访前磁盘档；独立负例仅令 COMMIT_FLAGS 的 night_scene_done 守卫故意不匹配，确认失败不消耗 ONCE、不提前入队，失败档恢复后用既有孩子家人重试，成功且与官方重试状态一致。
- 四种线索组合原真实章末路线回归及磁盘档；全部原测试继续运行。仅放宽既有测试 run helper 可见性，不改变断言。
- 预期 573 项（core 265、gdx 308），实际须审核 PR/main FULL XML 和 audit。实际 GPU/玩家验收未执行。正式升级 F10.11C 另行按原计划冻结完整 v21 和迁移回退验证；#122/#75 保持开放。

关联：[F10.11A](f10-11a-party-recruitment-review.md)；[F10 总计划](f10-playtest-feedback-and-implementation-plan.md)。

## 工程完成证据

F10.11B [PR #187](https://github.com/valuetodays/rpg-next/pull/187) / [PR CI #585](https://github.com/valuetodays/rpg-next/actions/runs/51806779824) / [Main CI #586](https://github.com/valuetodays/rpg-next/actions/runs/51807233905) FULL SUCCESS，工程 main `84851e53e1da0940ee96709c91f2856eb8ad2bdc`；实际 XML artifact 17856662014 / 17857765093 均573/573（265 core、308 gdx），0 failure/error/skip；audit 17857365881 / 17857571068 精确 checkout、FULL、五阶段 success、errors=[]，desktop BLOCKED_ENVIRONMENT，delivery 按策略 skipped。首轮 #584 单个重试断言误判同步传送，已修复并全量验证。[证据](https://github.com/valuetodays/rpg-next/pull/187#issuecomment-8070006522)。

F10.11C 保留独立候选测试，历史 v21 从完整冻结资源加载；参见 [正式迁移](f10-11c-formal-recruitment.md)。
