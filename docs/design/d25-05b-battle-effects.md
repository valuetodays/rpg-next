# D25.05B — 外置武学特效序列

2026-12-17。D25.05A PR #19 / CI #236 SUCCESS 已合并至 main `80ae002daedd5b09f167e5c2340af518609dce95`。B 实现外置 PNG 序列与实际桌面绘制，新增 CI 待确认。没有新增正式美术或改变正式武学数值。

## 资源格式

在现有 manifest.art 文件中定义可复用 clip，再将武学表现三个阶段绑定 clip ID。示例为格式说明，不是正式武学：

```properties
battleEffects=charge,projectile,impact
battleEffect.charge.image=effects/demo.png
battleEffect.charge.size=192,64
battleEffect.charge.strip=0,0,32,32,6
battleEffect.charge.drawSize=64,64
battleEffect.projectile.image=effects/demo.png
battleEffect.projectile.size=192,64
battleEffect.projectile.strip=0,32,32,32,3
battleEffect.projectile.drawSize=48,48
battleEffect.impact.image=effects/demo.png
battleEffect.impact.size=192,64
battleEffect.impact.strip=96,32,32,32,3
battleEffect.impact.drawSize=64,64
battleSkill.slash.windupMs=200
battleSkill.slash.travelMs=500
battleSkill.slash.recoveryMs=300
battleSkill.slash.motion=STATIONARY
battleSkill.slash.cue=SKILL
battleSkill.slash.windupEffect=charge
battleSkill.slash.travelEffect=projectile
battleSkill.slash.impactEffect=impact
```

在 content-pack.properties 的 assets 列表追加 effects/demo.png；禁止跨内容源回退。size 是完整 PNG 宽高；strip 为从左上开始的 x,y,单帧宽,单帧高,帧数，水平无间距排列；drawSize 是当前战斗逻辑画布宽高。PNG 必须具有 alpha 通道，尺寸、完整解码、相对路径、manifest 资产引用、重复/缺失键、帧越界均验证。复用同图片时尺寸一致并只加载一份；最大 128 个 clip、每 clip 64 帧、图像单边 4096、总不同图片像素 32Mi、单文件沿用 32MiB 限制、drawSize 每边 1..512。无 clip 或绑定则不绘制对应阶段，旧包完全兼容；travelMs=0 不允许绑定 travelEffect。武学配置仍须满足 A 的完整五项必填键。

## 播放

WINDUP 在施法者中心绘制一次；TRAVEL 从施法者到每一个真实 TargetImpact 的目标中心按阶段进度线性移动，默认图片朝右、向左飞行时水平翻转；RECOVERY 从命中开始在每个实际目标中心播放。每阶段帧序列均匀分配于该阶段时长，非循环，进度1选择末帧；可用单帧表示静态效果。施法者/目标锚点取当前战斗人物图中心近似位置，随人物微位移；不是最终可配置骨骼锚点。效果绘制在现有战斗人物面板之上、菜单之前；不遮挡底部操作面板的优先级。群体只起手一次，按真实 impacts 展开多条飞行和命中，不为未命中/未执行技能或未受影响人物生成特效。若合法群体技能影响自身，允许零距离飞行。回放跳过后不再绘制效果，数值结算仍由核心负责，视觉不改变伤害、奖励和存档。

本轮仅支持水平 PNG 帧序列、线性轨迹、统一命中时刻和阶段相对时间。没有外置独立音频文件、任意曲线路径/旋转/粒子/混合模式、自定义角色动作集和剧情特效指令。既有 cue 仍可配置。正式资源阶段再决定美术规格，不用测试 PNG 冒充成品。

## 验收

BattleEffectAssetsTest 在导出包内生成临时透明 PNG，验证同图复用、起手单份、群体两条轨迹、翻转、命中帧和无绑定/结束不绘制；拒绝未声明资产、缺失文件、尺寸错、无 alpha、越界帧、重复 ID、非法 drawSize、无效绑定、零飞行时长绑定。核对规则数据未改变，内置包未被污染。复用 A 的时间轴与分帧/skip 回归。GPU 真实窗口效果与正式美术仍未验收，CI 待核验。

下一步 D25.05C：分类规则文件契约及旧包兼容，另行处理外置音频与综合表现验收。Issue #13 等集中实机，Issue #1 暂缓。第二章、RC2 与最终冻结仍暂停。

## D25.05C1 分类 JSON 规则加载（2026-12-17）

B PR #20 / CI #238 SUCCESS 已合并至 main `b7731b17b927692e61f474d593a4166d6e0f751d`。C1 新增四类可选外置 JSON 文件及统一校验，生成现有第一章等价规则测试夹具、逐键/存档兼容回归，正式 bundled 模板仍为旧格式。详见 docs/design/d25-05c1-classified-rules.md。CI 待核验；C2 默认模板迁移、安装/回滚及表现配置和外置音频后续。无第二章、RC2 或最终冻结。
