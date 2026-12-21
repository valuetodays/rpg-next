# OBJ-01 E02.03 · 剧情环境控制

2026-12-21 · 实现与测试提交，CI 待核验。基线 E02.02 PR #34 已合并至 main f8ac8a8df112293a634b285e0c4a1add2ef6088a，CI #268 SUCCESS。

## 1. 地图默认环境和持续环境

保留已有 environment.outdoors、environment.rules、Flag 与 event/fromAction 规则。按规则列表从前往后取第一个匹配项，规则仍须声明 weather、light；新增可选 map（仅 map 范围时 event= 空），可选 music、ambience（未填写均 AUTO）。event=地图:事件 与 map 互斥；fromAction 仅用于事件。地图范围规则应位于适当优先级，通用无条件规则依旧在末尾。天气 CLEAR/LIGHT_RAIN/RAIN，光照 DAY/NIGHT。室内不绘制雨滴，AUTO 雨声保持原衰减。

```properties
environment.rule.riverside.event=
environment.rule.riverside.map=M04
environment.rule.riverside.conditions=
environment.rule.riverside.weather=CLEAR
environment.rule.riverside.light=DAY
environment.rule.riverside.music=river_music
environment.rule.riverside.ambience=water
```

将 riverside 加入 environment.rules（按期望优先级）；该示例不是正式第一章配置。需要永续改变环境用既有 Flag 和规则，不写新的存档字段。

## 2. 临时演出覆盖

```properties
action.4.type=SET_ENVIRONMENT
action.4.weather=RAIN
action.4.light=NIGHT
action.4.music=night_music
action.4.ambience=wind
```

PLAYER + ALL，至少填写一个字段，未填字段保持先前覆盖或基础规则。本动作即时完成；加入 PARALLEL 延迟子指令时使用相同参数及 delay，单组最多一条环境指令。纯表现可跳过组保留正常最终环境状态。使用 type=SET_ENVIRONMENT 与 reset=true（不得混用其他字段）恢复当前基础规则。结束、失败、取消、跨图后清除事件临时覆盖；无跨图临时状态继承、无存档格式变化。持久 Flag 规则可在新地图继续生效。无需新脚本语言。

## 3. 自定义循环音频

art 可配置 audio.music.ID=路径.wav、audio.ambience.ID=路径.wav；独立 presentation.json 对应 audio.music、audio.ambience 两个 ID 到路径的对象。仍需 manifest.assets 声明，旧格式混用限制不变。各最多 64 ID，ID 1–80 个 ASCII 字母数字、下划线、连字符；AUTO/SILENT 保留。循环 WAV 使用原 PCM 格式、32 MiB 单文件、96 MiB 外部唯一文件总预算（与短声共用资产时按较严格限制）。加载校验未知 ID、错误地图/文件。音乐层 AUTO 使用原模式/地图主题分配；环境层 AUTO 使用原雨声逻辑，SILENT 关闭相应循环层，自定义环境声使用 0.35 音量，音乐 0.38；环境声替换自动雨声而非叠加。标题、战斗、结束音乐优先，离开这些模式重新依据环境路由。选择不变不重复播放，切换立即停止上一循环，静音暂停、恢复播放，关闭释放两层。短音效 PLAY_SOUND 独立；不新增无声卡阻塞，不保证音频采样级同步。

此增量仅支持即时切换，不含音频交叉淡变、渐变天气、雾雪等新增效果。正式美术/音频、第一章剧本及序章不修改；测试生成 WAV 仅作测试夹具。

## 4. 自动化验收

RuntimeCoordinatorTest 覆盖延迟、合并、reset、取消清除、纯表现跳过及稳定边界；StoryAudioTest 覆盖模式优先级、AUTO/SILENT 及自定义路由；StoryContentBundleTest 使用导出外置包校验 map 规则、并行指令、未知引用；PresentationFileTest 验证新旧配置等价。CI 未观察通过前不宣称成功。实际 Windows 音画、切换听感待集中试玩。后续 E02.04 跨地图连续演出、E02.05 开场配置化、E02.06 综合验证。

E02.04 增加显式跨图覆盖继承，见 [跨图演出](obj-01-e02-04-cross-map-presentation.md)。未启用则保留原事件作用域。
