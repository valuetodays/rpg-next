# D20 剧情物品与任务日志（第一增量）

实现采用现有持久化 Flag 作为唯一事实来源，不另存重复状态。独立的 StoryJournal 只保存内容定义。现有严格 UTF-8 chapter map properties 新增可选的 story.items / story.tasks；无该区块的旧内容继续使用空日志。

- story.item.<id>.name / kind (ITEM 或 CUSTODY) / acquired / released：获得与交接完成的历史 Flag；released 为空表示本章不交出。持有 = 已获得且未交出，历史 Flag 不清除。CUSTODY 绝不进入 silver、普通背包、商店或战斗药品。不存在剧情物品主动出售、丢弃、装备或消费入口。
- story.task.<id>.name / main / start / steps：主任务唯一，start 为空即初始激活，steps 按顺序列出阶段，每个阶段配置 done 和 objective。首个未完成阶段是当前目标；未激活支线不提示，不作为主线前置。主线和支线使用各自的 Flag。
- 加载时校验引用来自现有 SET_FLAG、ID 和阶段唯一；恢复时校验不允许未获得就交出、任务越级或未激活却推进。存档格式 1 不变，既有 Flag 与 ONCE 继续处理重复事件。当前版本用显式 FLAG_TRUE / FLAG_FALSE 条件表达持有，不增加脚本语言或新事件指令。
- 第一章配置五项独立持有身份，仓房取得铜牌与补偿，许砚交托信件同时接收补偿，补偿从持有视图消失。纸鸢交还梁婶、药包交周师傅，增加向梁婶回报的独立支线完成标记。旧已送药存档可继续回报；旧已交托信件存档按既有阶段视为补偿已交接（历史脚本没有单独交接动作）。
- 当前 UI 通过共享背包标题显示只读剧情持有清单；探索时显示主线目标及已激活支线目标。不是最终视觉验收。
- 后续：完整 V1.1 剧本演出、补偿实际交付时序、独立照料标记、完整纸鸢对话和铜牌辨认；进一步完善通用剧情状态转换及持有条件校验。不得把当前简化剧情当作正式剧本已经完整实现。

测试：StoryJournalTest 及 ChapterOnePlaythroughTest；CI 结果须以实际运行记录为准。

## 第二增量：守卫式终止提交与独立补偿

- COMMIT_FLAGS：expected 和 updates 为分号分隔的 flag:true/false 列表；每个写入必须有相反旧值的守卫，全部验证后一次写入。仅玩家、ALL lock、最后一个动作，禁止同事件中 SET_FLAG。取消、失败和重复执行不得发生部分提交。旧 SET_FLAG 保持兼容。仓房四变体将战后物品及处置状态延迟到对白和交接之后提交。纸鸢及药包交接也使用终止提交。
- 医药补偿以 compensation_held 表示已获得，以 compensation_delivered 表示已转交；不清除历史获取标记。许砚单独领取补偿后才进入信件交托，收到急报后才进入照料约定。章节出口独立检查 care_arranged。主线依旧不检查支线。
- 存档格式 1 不变；story.migrations 定义历史 true 标记到缺失新标记的迁移（package_transferred:compensation_delivered、story_finished:care_arranged），显式 false 不覆盖；先迁移再验证阶段顺序和物品状态。迁移不重放历史对白或奖励。
- 本增量未增加新脚本语言；仍使用现有条件 FLAG_TRUE/FALSE 明确查询持有状态。未完成所有 V1.1 演出、最终美术和桌面验收。CI 结果以实际运行记录为准。
