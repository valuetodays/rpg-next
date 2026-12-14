# RES-01～10：表现层与资产调研归档
日期：2026-12-14。概念讨论完成，未进行实际框架实验。以下候选方案不等于冻结规格。

## RES-01 游戏循环
libGDX 管理 create/render/resize/pause/resume/dispose 生命周期；输入、更新、绘制持续运行。以 delta time 而非帧数驱动移动、动画、转场；等待指令或脚本不阻塞渲染。建议单游戏线程管理状态，必要时后台处理非 GL 工作。60 FPS 为候选目标，需实测。
参考：https://libgdx.com/wiki/app/the-life-cycle

## RES-02 渲染与性能
Texture 解码上传后复用，SpriteBatch 批量提交兼容纹理和状态的绘制，TextureAtlas/TexturePacker 减少纹理切换。RGBA8 2048×2048 约16 MiB（不含 mipmap 等）。按地图、战斗、公共资源分组。建议监控 FPS、帧耗时、draw calls、可见对象、堆及纹理估算。旧 RPG-One 固定休眠、Swing repaint、逐帧分配整屏图像仅为性能假设，未采样验证。
参考：https://libgdx.com/wiki/graphics/2d/spritebatch-textureregions-and-sprites

## RES-03 坐标与窗口
Tile、世界、屏幕、UI 坐标分离。人物持有世界坐标，摄像机跟随并限制于地图边界，小地图居中；碰撞和传送不依赖摄像机。旧 RPG-One HeroWalkableCharacter 与 LoadMapCmd 使用窗口相对位置和地图 offset，边界逻辑复杂；新方案不沿用。OrthographicCamera、Viewport、unproject；Fit/Extend 等策略待选，地图和 UI 可独立 viewport。验证缩放、宽高比、4K、高 DPI、像素过滤及输入映射。
参考：https://libgdx.com/wiki/graphics/viewports

## RES-04 场景与转场
主场景切换与弹窗 push/pop 分开；Screen 生命周期及资源释放需管理。转场是通用能力，适用于地图、战斗、商店、背包、对话框等，不依赖地图系统。按时间进度遮盖旧画面、切换、揭示新画面；淡入淡出、百叶窗、闪光、圆形遮罩为候选。简单几何可用 ShapeRenderer，复杂效果可用 FBO/Shader；不阻塞循环。场景栈方案待定。
参考：https://libgdx.com/wiki/graphics/opengl-utils/frame-buffer-objects

## RES-05 动画
序列帧与多元素时间轴分离。时间轴支持重叠轨道、关键帧、位置、缩放、旋转、透明度、颜色、插值及声音；可绑定施法者/目标/地图位置。旧 FrameData 的 show/nShow 为参考，不沿用帧计数。动画是通用引擎能力，可用于战斗、剧情、UI、摄像机、转场；脚本等待动画不阻塞渲染。伤害由领域规则决定，表现层按事件播放，跳过或加速动画不改变结果。多轨格式与编辑工具待定。
参考：https://libgdx.com/wiki/graphics/2d/2d-animation

## RES-06 粒子
发射器控制数量、速度、方向、寿命、颜色、大小、透明度等；支持瞬发火花、持续烟雾、剑光轨迹、治疗、雨雪等。小纹理可复用，结合时间轴和事件；ParticleEffect、ParticleEmitter、ParticleEffectPool 为候选。地图、剧情、UI 同样可用，不局限战斗。验证性能与资源释放。

## RES-07 美术与授权
已确定优先寻找合法授权且风格一致的成套资产，缺失部分再由 AI 补充。覆盖大地图、村镇、客栈、树林、山洞、建筑、装饰、人物行走图/头像、怪物、战斗背景、技能、图标、UI、音乐音效。优先中国武侠/仙侠，其他东亚风格仅候选。免费或非商业不等于授权；核查使用、修改、署名、再分发和仓库公开条件，不使用未经授权的游戏拆包资源。候选来源 OpenGameArt、itch.io、Kenney、CraftPix；未选定任何具体资源包。建议 ASSET-LICENSES.md 记录来源、作者、许可、下载日期、修改及署名，保留许可文本。
先建立美术规范（视角、比例、色调、光照、Tile 尺寸、文化风格），再制作角色参考表、多方向行走图及战斗动作。自动校验尺寸、透明通道、引用、命名；TexturePacker 打包。建议小型美术原型：村庄、客栈、主角、NPC、怪物、战斗背景和技能。Tile 32/48 候选，最终视角和风格待定。

## RES-08 地图
Tiled 为候选编辑器。地面、装饰、实体、前景遮挡、天空、UI 分层；树干与树冠可分层，同层实体按脚底世界坐标 Y 排序。视觉边界、碰撞边界、脚底锚点独立；树冠不必阻挡移动。碰撞与触发器独立于绘制。人物格子移动，宽1 Tile、高2 Tile，脚下单格碰撞待验证。明雷遇敌、地图对象与战斗敌群分离。
参考：https://libgdx.com/wiki/graphics/2d/tile-maps

## RES-09 UI 与字体
用户倾向自绘 UI，尚未冻结。可复用 SpriteBatch、NinePatch、BitmapFont、ScissorStack、Viewport、InputProcessor、Interpolation；Scene2D UI 仍为对照方案。按需实现窗口、列表、按钮、焦点、滚动、模态与布局，不先建完整框架。中文字体可使用 FreeType 或构建期扫描内容生成字形图集；验证字体授权、清晰度、缩放及缺字。

## RES-10 输入、音频、资源
物理按键映射逻辑操作，持续移动与确认事件分开，模态窗口消费输入。Music 流式播放、Sound 短音效；BGM/环境/效果/UI 音量候选。AssetManager 管理缓存、依赖、加载与释放，GL 操作遵循渲染线程要求；公共/队伍/地图/战斗/效果资源分组。转场可遮盖加载等待，验证反复切换地图无泄漏。
参考：https://libgdx.com/wiki/managing-your-assets

以上链接为讨论中列出的参考入口，归档时未重新逐页核验。所有性能、兼容性及美术质量结论须以后续实验为准。
