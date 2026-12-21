# OBJ-01 E02.02 · 通用剧情时间轴

2026-12-21 · 实现与自动化测试提交，CI 待核验。

## 内容契约

复用原有严格 properties 事件、PLAYER + ALL 锁、逻辑时间和地图移动。顶层序列中的 PARALLEL 是一个动作阶段，内部 2–32 条带相对延迟的指令，可同时运行；全部完成后自动汇合，下一顶层动作才开始。环境规则 fromAction 仍按顶层动作编号。无新语言、无存档字段、无正式美术或剧情修改。

```properties
action.4.type=PARALLEL
action.4.count=3
action.4.skippable=false
action.4.parallel.1.delay=0
action.4.parallel.1.type=MOVE
action.4.parallel.1.actor=player
action.4.parallel.1.direction=RIGHT
action.4.parallel.1.steps=2
action.4.parallel.2.delay=0.1
action.4.parallel.2.type=SCREEN_CUE
action.4.parallel.2.kind=SHAKE
action.4.parallel.2.seconds=0.5
action.4.parallel.2.strength=4
action.4.parallel.3.delay=0.3
action.4.parallel.3.type=PLAY_SOUND
action.4.parallel.3.sound=door
```

上述仅为语法示例，必须补齐事件前缀和总动作数，确保路线可行且 sound 已定义。delay 必填，单位秒 0..120；WAIT 最长 120 秒，其他指令仍具有原有参数限制。并行组内可用 WAIT、MOVE、FACE、POSE、PLAY_ANIMATION、PLAY_EFFECT、PLAY_SOUND、SCREEN_CUE、FOCUS_CAMERA、FOCUS_TILE；不支持嵌套。每组同一个演员最多一个移动/转向/姿态/动画写入者，同一组最多一条镜头、剧情特效及屏幕指令；需要连续改变同一通道时拆为多个组或普通顺序动作。音效可以有多条；不等待音频设备，且不能保证已触发音效可停止。演员锚定特效/镜头可跟随正在移动的演员。对白、确认、Flag、奖励、交易、战斗、切图和 NPC 生命周期指令仍只在顶层顺序执行。

## 调度与失败

逻辑时间切片取下一个延迟、播放完成或网格到达的边界；同边界以配置顺序处理，真实格子移动仍遵守碰撞、占用、预留，不触发探索事件。每组开始前校验演员存在、锁定且空闲；静态校验展开子指令检查演员、地图坐标、音效和特效资源。冲突通道、非法类型、越界、未知资源拒绝加载。

运行中若某条移动受阻，立即停止启动新动作，已接受的移动仅完成当前格，保留已提交位置；之后整事件失败、释放锁并丢弃临时表现，不执行后续 Flag，不消耗 ONCE。事件不是整场回滚事务；重要状态应在最后一条守卫动作提交。

默认不可跳过。仅 WAIT、PLAY_ANIMATION、PLAY_EFFECT、PLAY_SOUND、SCREEN_CUE 的纯表现组允许 skippable=true；Space/Enter 快进当前组，不播放尚未触发的声音，立即结束瞬态动画/特效/闪烁/震动，应用正常完成时的末姿态与黑幕状态，下一条对白仍必须独立确认。事件结束清除姿态/黑幕；不能跳过走位或切图。保存仅在稳定边界允许。

## 验证与后续

- RuntimeCoordinatorTest：并行双人走位与延迟特效、音效、屏幕效果、汇合、小步/大步一致性；失败清理、纯表现跳过、配置限制。
- StoryContentBundleTest：导出隔离内容包，替换现有 WAIT 为并行组并重载，拒绝嵌套和未知声音。
- 原第一章和开场不变。真实 Windows 画面与音效留待集中验收；开场通用化、环境变化、跨图组合和跨章节连续另行验证。
