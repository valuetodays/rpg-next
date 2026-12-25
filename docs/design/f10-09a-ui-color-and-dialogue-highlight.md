# F10.09A · 第二轮调试小屋反馈：属性差值、物品分类与对白高亮

2026-12-24。用户 3 张实际截图：装备玉佩括号内 +5/+3 颜色未区分；商店价格旁“背包”应改“持有”；类型药品及所有装备类型应有颜色（可用 icon）；对白文字高亮，图标可在简单时一并实现。随后明确参考仓库的实现可不沿用，只需功能一致。基线 main `c3ff92cacb510951bafab93c704c5b1a78af8b30`，PR #144 / main #489 FULL SUCCESS，实际 XML 各 476/476（238 core、238 gdx），0 failure/error/skip，audit errors=[]，desktop BLOCKED_ENVIRONMENT。暂停 F10.03A2b 几何候选一个小步，验收本项后恢复。原 [F10 实施计划](f10-playtest-feedback-and-implementation-plan.md) 其他范围不变。

## 本次契约

- 装备替换预览基于现有实际角色 equip/unequip 计算，只给括号内增量整体着色（正绿 #86d9a0、负红 #ff9b92、0 中性灰 #c3ced0），保留文本、正负号、数值及无副作用特性。
- 商店详情“背包”改“持有”；本次只改标签，仍显示原共享背包可用/未装备数量而不是把已装备对象算成可出售数量。真实库存/交易不改。
- 详情类型标签使用共用分类 palette：药品青绿、武器橙、防具浅蓝、鞋履浅紫、饰品粉紫、任务物品金、普通物品灰。保留已有类别文字（不靠颜色单独区分），不增加不存在的装备槽（护甲归防具）。商店、共享背包、人物装备详情同步生效，正式物品图标与 UI 美术不新增。
- 对白正文支持四种配对标签 `<r>红</r>`、`<g>绿</g>`、`<y>黄</y>`、`<b>蓝</b>`；支持多个标签、嵌套后恢复父色、跨自然换行、真实换行，已知标签不匹配/未闭合在正常 content pack 加载时拒绝。其他非识别标签保留字面；用户文字中的 libGDX 左方括号转义，不执行原始 libGDX 标记。渲染采用结构化片段转换到 libGDX 原生颜色 markup，以同一 GlyphLayout 实际测量和绘制，而非固定字数切割；普通文字保持既有颜色和字体。
- [参考实验](https://github.com/valuetodays/tdd_rpg_dialog_color_text) 使用 AWT formatter、四颜色标签及定长换行测试。本实现独立实现 libGDX 排版，不移植 AWT、不复制参考截图或台词。正式对白未改写，调试小屋普通对白提供黄色关键词/绿色 R 演示。所有 SAY 支持此能力；剧情文本正式高亮选择留到后续内容评审。行内图标牵涉专用图集、行内宽高、字体基线和布局，暂留 F10.09B；不得依赖缺字的 emoji 或制作正式美术。

## 验证

新增 6 项 JUnit（4 结构化/真实 libGDX CPU 字形换行、2 装备差值/全类别和商店标签），增强已有调试小屋真实交互断言，原测试不删。实际桌面与用户颜色确认尚未执行；目标 482 项，待精确 FULL PR/main 门禁。无 CI 策略、存档、正式地图或正式资源改动；#122/美术/Chapter 02/RC2 暂缓。实际可见图标、正式剧情关键词选取待后续，不宣称本次已完成。

## 2026-12-24 用户实机验收与 A1 小修

- PR #145 / [PR CI #490](https://github.com/valuetodays/rpg-next/actions/runs/51588279167) / [main CI #491](https://github.com/valuetodays/rpg-next/actions/runs/51588886212) FULL SUCCESS。main `bbf0d41d6767135c6d61fb1fed7acff9c0395569`，实际 XML 两次各 482/482（238 core、244 gdx），零 failure/error/skip，audit errors=[]，hosted desktop BLOCKED_ENVIRONMENT。证据见 [PR 验收评论](https://github.com/valuetodays/rpg-next/pull/145#issuecomment-8033609048)。
- 用户再次提供实际装备截图并明确“除了对话中带图标icon，其它均验收”：括号内正绿负红、商店“持有”、药品/所有装备部位类别颜色、对白文字高亮，四项用户验收通过。分类颜色已经满足需求，不额外要求分类图标。对白行内图标 F10.09B 尚未实现/未验收；不把整体 F10 或其他实机问题标为已验收。
- F10.09A1：截图中的 `>` 容易解释为大于关系，用户同意改为真正的方向箭头 `→`。五项属性均使用同一个预览格式，保留正负及零颜色、现值与新值、原计算规则。将 U+2192 加入 StoryFont 必需字符集合，原字体覆盖门禁不降低；新增 1 项回归，其他断言适配符号但保留数值与颜色检查。新符号待 FULL PR/main 门禁与后续实机确认，不能视为已被旧截图验收。
- 本轮无正式地图、剧情和资源改动；不关闭其他问题；A1 后恢复 F10.03A2b，F10.09B 仍为待办。


## 用户决定 · F10.09B 暂缓（2026-12-24）

F10.09A1 PR #146 / PR CI #492 / [main CI #493](https://github.com/valuetodays/rpg-next/actions/runs/51592172382) FULL SUCCESS，main `67522b6219f2bd337f84009c5223451f1020e20c`，实际 XML 各 483/483（238 core、245 gdx），零 failure/error/skip，audit errors=[]，桌面 BLOCKED_ENVIRONMENT。箭头实机仍待集中验证。用户明确暂缓 F10.09B 对白行内图标，保留独立后续待办，不实施；恢复 F10.03A2b。


## 2026-12-25 恢复 F10.09B

用户同意恢复独立行内图标研发，原颜色验收不变。见 [F10.09B](f10-09b-inline-dialogue-icons.md)。
