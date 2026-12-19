# OBJ-01 E01B.02 — 人物头像、表情和立绘

2026-12-19。基线 E01B.01 PR #29、main b0e0f8b1b5d80a016476266a677bd6616fb9e2fc，合并后 CI #258 SUCCESS。采用 [尺寸与多表情规范](art-resource-size-v01.md)，所有现有图仅为临时占位；不生成正式图片或开始第二章。

## 配置与显示

同一外置 content pack 的 presentation.json 增加可选 characterArt 对象，键为稳定人物 ID，头像表情/立绘值引用 E01B.01 的 staticImages ID；例如：

```json
{"format":1,"characterArt":{
  "player":{"portraits":{"NEUTRAL":"hero_neutral","HAPPY":"hero_happy"},"illustration":"hero_full"},
  "healer":{"portraits":{"NEUTRAL":"liu_neutral"}}
}}
```

示例中四个图像 ID 必须先在 staticImages 声明有效 PNG 区域。portraits 与 illustration 均可省略一项；portraits 若声明必须包含 NEUTRAL，可配置 1–64 个稳定大小写敏感 ASCII 表情 ID（字母数字、下划线、连字符，最多 80 字符）。未指定表情/未定义该表情用自身 NEUTRAL。不存在头像绑定时不显示头像（人物菜单仍保留原角色小图）；明确配置了未知图片或未知人物、缺少 NEUTRAL、空人物定义、重复/未知字段或非法表情 ID 则拒绝整个包。可只声明立绘。不同合法人物 ID（例如 healer 与 liuqinghe）如表示同一人物，应明确绑定相同资源，不推断别名。已知身份来自当前章/基础地图 NPC 及成长、遭遇敌人定义，不允许伪遭遇展示标记 ID。旧 art 等价属性为 characterArt=player 等列表及 characterArt.player.portrait.NEUTRAL=hero_neutral、characterArt.player.illustration=hero_full；独立 JSON 不能与任何旧表现键混用。

旧 SAY 的 speaker 为显示文本、text 为对白，保持原义。新增同级可选 portraitActor（稳定人物 ID）与 expression（表情 ID）；有 expression 必须有 portraitActor，未知人物在外置内容加载时拒绝。已知人物即使未制作头像也允许引用；对话仍可继续。旧脚本保持无头像布局，不自动识别中文名称或读对白猜表情。示例为已有对白而非新增剧情：

```properties
map.M01.event.net_mender_chat.action.1.type=SAY
map.M01.event.net_mender_chat.action.1.speaker=沈舟
map.M01.event.net_mender_chat.action.1.text=雨这么大，还补网？
map.M01.event.net_mender_chat.action.1.portraitActor=player
map.M01.event.net_mender_chat.action.1.expression=HAPPY
```

SAY 运行时按当前一行传递可选元数据，不在不同行继承表情、不改变剧情状态、触发、锁或存档格式。作者决定表情，本例仅用于验证选择，不是正式剧情表情决定。

StoryGame 真实对白渲染使用 64×64 头像区域，文字区域按是否有头像调整并测量文本高度；无头像沿用原布局。人物菜单默认头像替换旧小图（缺省仍是旧小图）。有立绘的角色显示 P 查看立绘；独立子页使用 224×336 等比区域，P/Esc 返回，左右切换人物；切换至无立绘角色返回原人物页。选择装备时不切换子页，原装备操作不变。不使用 F1–F12。此为工程临时 UI 选择，正式界面排版及美术样板待集中实机讨论。现有第一章正式脚本、PNG 及角色绑定未修改，因此默认版不显示新头像；外置作者配置后即可显示。

## 验收

新增核心对话切换、默认元数据/缺少 actor 拒绝、对话结束和存档恢复；真实导出包中的对白添加显式身份和表情、默认/缺表情/无头像回退、合法/非法绑定、不同源比例、独立立绘、同一图集共享、安装后重读。自动化证据区分编译与纯配置/运行时测试和实际 GPU/UI 视觉检查；CI 待核验，托管环境真实窗口可能 BLOCKED_ENVIRONMENT。无正式美术、第二章或 RC2。下一步 E01B.03 物品/装备/武学图标。
