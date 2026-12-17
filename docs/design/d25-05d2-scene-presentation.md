# D25.05D2 — 剧情音效与独立表现数据

2026-12-17。D1 PR #23 / CI #245 SUCCESS 已合并至 main `3db23853db2b4514b2bf66c889bdc4b83f7e4629`。D2 新 CI 待验收。正式第一章事件、图像及音频素材未变。

## PLAY_SOUND

外置事件指令 `type=PLAY_SOUND`，同级 `sound=door`，稳定 ID 匹配 [A-Za-z0-9_-]{1,80}；PLAYER/ALL 锁定事件，非阻塞。例：

```properties
map.M01.event.example.action.1.type=PLAY_SOUND
map.M01.event.example.action.1.sound=door
```

旧 art 中可配置 `audio.scene.door=audio/door.wav`；也可在下述 JSON 的 audio.scenes 中声明。同一内容包的 manifest.assets 必须包含该 WAV；未知事件声音引用在内容加载阶段拒绝，包括旧场景和正式章节。底层发出逻辑请求并立即执行下一指令；需要等待时另加 WAIT。声音不改变角色属性、剧情 Flag、事件资格，不写存档，不从历史 Trace 重播。请求由当前 RuntimeCoordinator 单帧队列收集，按执行顺序消费一次，包含同帧切图前的声音；下次 advanceFrame 丢弃未消费的旧请求。每帧最多 256 条，超出仅丢弃表现请求而不影响规则。取消事件不会发出后续未执行指令，已经发出的声音不撤回。静音或设备异常时不播放，事件正常推进。短声音沿用 D1 PCM WAV 约束、1MiB 单文件、内存句柄、共享 custom Sound 对象、静音及释放机制。场景声音最多 256 个 ID。不是阻塞式配音/任意音乐切换指令；现有背景音乐仍按游戏模式与地图主题路由，任意地图独立曲目或脚本音乐控制后续按正式素材需要扩展。

## 独立表现文件

manifest 可选 `presentation=content/presentation.json`，进入同一 files() 校验、安装、复制。未声明则保持旧 art 的 battleEffects/battleEffect.* / battleSkill.* / audio.*。声明后禁止 art 中保留任一旧表现键，即使新 JSON 为空。地图主题、人物角色与人物贴图继续保留 art。新旧格式共用既有三阶段时间、贴图、音频校验器。示例（非正式素材）：

```json
{
  "format": 1,
  "effects": {
    "flash": {"image":"effects/flash.png","size":[16,16],"strip":[0,0,16,16,1],"drawSize":[32,32]}
  },
  "skills": {
    "slash": {"windupMs":200,"travelMs":300,"recoveryMs":400,"motion":"STATIONARY",
              "cue":"DEFAULT","impactEffect":"flash"}
  },
  "audio": {
    "tracks":{"BATTLE":"audio/battle.wav"},
    "cues":{"HIT":"audio/hit.wav"},
    "skills":{"slash":"audio/slash.wav"},
    "scenes":{"door":"audio/door.wav"},
    "rain":"audio/rain.wav"
  }
}
```

effects/skills/audio 根对象可省略，audio 内各组可省略。effects 各 clip 四项必填，skills 三项时长/motion/cue 必填、三个 effect 绑定可选。数组尺寸严格；复用分类 JSON 的 4MiB、UTF-8、结构/类型/重复/未知字段校验；同样不声称 RFC8259 严格词法解析。实际图片和音频仍须 manifest.assets 声明。默认正式包目前无正式武学贴图和外置声音配置，保持现有 art；正式资源制作时可直接选择独立 JSON。没有本轮自动迁移默认空配置，以保留已有外置编辑实验。

## 验收

RuntimeCoordinatorTest 覆盖连续声音、WAIT、消费一次、切图、取消及存档恢复；PresentationFileTest 用真实第一章导出包修改临溪客栈入口事件，验证未知声源拒绝、旧/new 表现等价、独立文件安装和混用/非法结构拒绝。未新增正式素材，未做真实声卡/窗口验收。下一步先核验 CI，再进入第一章正式角色设计与动画规格（D26），以及必要的剧情演出能力补齐；不开发第二章，不发布 RC2，Issue #13 待集中试玩，Issue #1 暂缓。
