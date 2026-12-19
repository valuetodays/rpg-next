# OBJ-01 · E01A 独立战斗人物动作

2026-12-19 · 第一章引擎增量。PR #26 / CI #250 SUCCESS 已合并至 main `2d6c64f4d81c7fae3498c6cd4e24b777ae390f7d`，独立美术草案 PR #25 仍待评审。禁止将本轮临时资源视为正式美术；不启动第二章、不发布 RC2。

## 内容契约

现有 manifest 可选 `presentation=content/presentation.json`。format=1 增加可选 battleActors 对象，以**战斗身份 ID**（成长链 ID 或遭遇敌方定义 ID）绑定各动作。地图 NPC ID 若与战斗 ID 不同，应使用战斗 ID。示例仅复用现有临时图集：

```json
{
  "format": 1,
  "battleActors": {
    "player": {
      "ATTACK": {
        "image": "actors/temporary-roles.png",
        "size": [96, 2304],
        "frames": [[0, 128, 32, 64, 100], [32, 128, 32, 64, 200]],
        "drawSize": [40, 60],
        "anchor": [12, 4],
        "loop": false
      }
    }
  }
}
```

- 支持 IDLE/ATTACK/CAST/HIT/GUARD/DOWN/ITEM/ESCAPE；各动作独立可省略。没有该动作就走现有地图人物帧或程序占位绘制，不需重复定义。
- image 由同一 Source 加载且要求在 manifest.assets 中声明；透明通道 PNG，size 为实际像素尺寸（每边最多 4096）；同一图片路径的尺寸必须一致。共享图片在本模块内只创建一个快照及纹理，累计解码尺寸上限 32 Mi 像素。
- frames 是有序的 [x,y,width,height,durationMs] 矩形列表，PNG 左上角原点，1–64 帧、每帧 1–5000ms、允许复用原图非连续帧及不同矩形；不得越界。drawSize 是战斗画面逻辑绘制宽高（1–512），anchor 是原图面向右时从绘制矩形左下角到脚底的逻辑单位，必须位于矩形内。敌方使用水平镜像，同时镜像锚点，保持相同脚底位置。实际尺寸须在当前战斗面板中人工评估；当前不重做战斗布局。
- loop 必须为布尔值，false 播完停留尾帧，true 循环。独立动作时长不驱动战斗规则，也不延长既有武学时间轴；可能被下一动作截断。可用已有的技能表现三阶段时长协调。
- 兼容旧 art properties：对应 battleActor.player.ATTACK.image、size、drawSize、anchor、loop、frames 等，frames 用分号连接五整数行。声明独立 JSON 后禁止 art 中出现任何 battleActor.* 旧表现键。错误 actor/action/字段、缺项、类型、矩形、图片引用等拒绝整个包；不静默隐藏显式错误。
- IDLE 按战斗展示时钟采样；行动者按当前回放累计时间采样 ATTACK/CAST/ITEM/GUARD/ESCAPE；恢复阶段实际 HP 降低者播放 HIT；当前可见 HP 为零优先 DOWN，被击倒时按恢复阶段计时，其余按展示时钟采样。复活后恢复 IDLE/合法行动，不根据预结算结果提前倒下。跳过仍直接显示最终快照。GUARD 是防御动作本身的表现而非新增持续状态。

## 工程验收

engine-gdx 中由 BattleActorAssets 做纯配置、校验、动作选择和帧锚点计算；BattleActorArt 管理独立 GPU 纹理；实际 StoryGame.battleScreen 调用，缺动作继续旧 actorArt 路径。原 lunge、特效、规则、地图碰撞、成长及存档不变。未编辑正式内容目录和原临时图集。

BattleActorAssetsTest 覆盖外置真实模板加载、已有 PNG 复用、帧时间与镜像脚底、未知引用拒绝、安装后读取、旧图与规则等价、动作选择、实际受伤/倒地/复活与跳过及战斗结果一致性。CI 尚待实际核验，未完成 GPU 实机检查。下一步 CI 通过后评估 E01 剩余头像/立绘/地图与剧情姿态等按需能力；E02–E05 尚未完成。
