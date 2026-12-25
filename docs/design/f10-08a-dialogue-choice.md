# F10.08A · 简单对话选择：外置契约、引擎与 UI

日期：2026-12-25。关联 #131。状态：候选，待 FULL PR/main；正式第一章 v20 不变。

F10.07B2b2 [PR #174](https://github.com/valuetodays/rpg-next/pull/174) / [PR CI #556](https://github.com/valuetodays/rpg-next/actions/runs/51757596927) / [main CI #557](https://github.com/valuetodays/rpg-next/actions/runs/51759871426) FULL SUCCESS，main `dc031d30e934eb099693e787ce81993e8c09f342`，实际 XML 两次均546/546（255 core、291 gdx），0 failure/error/skip，EquipmentShopInteriorCandidateTest 8/8、EquipmentShopPlaythroughTest 2/2，audit errors=[]、desktop BLOCKED_ENVIRONMENT。[证据](https://github.com/valuetodays/rpg-next/pull/174#issuecomment-8061831379)。正式 v20 工程完成，不保证新档回退 v19；保留原档。

## 范围与技术决定

- 保留既有 CONFIRM（二元确认/取消）。新增 CHOICE 为独立动作，由 ContentLoader 解析，EventDefinition 校验，同一 EventScheduler 执行（不新增解释器、事件定义不变、更不嵌套脚本）。
- 2–4 项，唯一稳定 ASCII ID（字母开头、1–40 字符，后续允许字母/数字/_/-），非空单行 prompt/label 各最多32个 Unicode code point；按外置顺序显示，每个选项 1–16 条有限动作。
- A 阶段只允许普通 SAY（无 portraitActor/gaze）、WAIT、SET_FLAG。CHOICE 之前仅普通 SAY/WAIT，避免取消前副作用；之后可有同样有限共同后续动作。选择事件必须 player-only、ALL lock，且只能有一处 CHOICE。禁止分支再选择、条件嵌套、跳转、并行、战斗、交易、资源变更、人物移动等复杂/有独立事务要求的动作。后续若有确切剧情需求另行扩展，不暗中放松规则。
- 选项旗标并入原 writtenFlags 声明与存档校验；执行只复制并展开本次选中分支，原不可变定义与事件键不变，随后沿用共同尾段。没有新存档字段；活动场景沿用原禁止存档约束，完成后已有 flags/completedOnce 保存。A 不承诺中途存档恢复。
- 默认选中第一项，上/下新按键边沿循环移动，不响应持续按住；同帧取消优先于导航，导航优先于确认。Enter/Space/E 独立确认，Esc 仅在选择提示处取消，未选择任何分支、未消费 ONCE，可重新交互。分支对白仍逐条新确认，选项确认不能自动跳过第一句。选择帧阻止地图移动/新 E 触发。
- StoryGame 使用现有 HUD 字体与底部对白区域、突出当前高亮项；StoryFont 收集未选择的所有选项及子对白 glyph。视觉尺寸/长文本真实 Windows 验收仍待集中完成。

## 外置示例（隔离示例，非正式剧本）

```properties
# 事件原有 triggers / conditions / repeat / priority / lock=ALL
# 以下为 action.1 前缀的字段
action.1.type=CHOICE
action.1.prompt=你猜是哪一件？
action.1.count=2
action.1.option.1.id=jade
action.1.option.1.label=玉佩
action.1.option.1.actions=2
action.1.option.1.action.1.type=SAY
action.1.option.1.action.1.speaker=测试员
action.1.option.1.action.1.text=答对了。
action.1.option.1.action.2.type=SET_FLAG
action.1.option.1.action.2.flag=debug_jade
action.1.option.1.action.2.value=true
action.1.option.2.id=flute
action.1.option.2.label=竹笛
action.1.option.2.actions=1
action.1.option.2.action.1.type=SAY
action.1.option.2.action.1.speaker=测试员
action.1.option.2.action.1.text=再想一想。
```

## 验证与下一批

保留实际546项旧回归。新增5项（预计551，259 core / 292 gdx）：真实 RuntimeCoordinator 四分支/共同尾段/单边沿、2项取消/环绕/重试/ONCE；定义校验；实际 ContentLoader 外置2项及非法数量、重复 ID、非白名单/嵌套、额外键拒绝；StoryFont 字形收集。B 在独立调试小屋增加真实 E 交互样板、2/4选项、分支存档/读档、取消重试和重复重置，明确实际包输入与真实 UI 验收。正式 v20 资源零改动、无新正式剧本/美术。保持现行 Ruleset/CI，实际 FULL PR/main XML 与审计通过前不称工程完成；#131 保持 open。

## 合并后工程验收

F10.08A [PR #175](https://github.com/valuetodays/rpg-next/pull/175) / [PR CI #558](https://github.com/valuetodays/rpg-next/actions/runs/51761008447) / [main CI #559](https://github.com/valuetodays/rpg-next/actions/runs/51762211259) FULL SUCCESS，main `5c3bc93ab55f8b6faaf6b6d869040254925942f5`，实际 XML 两次均551/551（259 core、292 gdx），0 failure/error/skip，audit errors=[]、desktop BLOCKED_ENVIRONMENT。[证据](https://github.com/valuetodays/rpg-next/pull/175#issuecomment-8062221128)。 正式 v20 不变。A 工程完成；真实桌面待集中验收，B 继续独立调试小屋。
