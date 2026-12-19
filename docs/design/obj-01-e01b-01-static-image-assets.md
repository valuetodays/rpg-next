# OBJ-01 E01B.01 — 通用静态图片资源

2026-12-19。E01A PR #27 合并后 CI #253 SUCCESS。尺寸及多表情头像规范见 PR #28（设计文档）。本轮是静态图片资源底座，不是正式人像、物品图标或 UI 布局，不生成美术图片。用户确认 E01B.02 应支持单默认头像及可选多表情，缺表情回退该人物默认头像，显式无效图片仍拒绝。下一阶段再接入人物/对话绑定。

## 配置

同一内容包的可选 presentation.json 增加 `staticImages`，ID 与人物/物品/武学/道具等游戏身份分离。以下示例仅复用临时素材：

```json
{"format":1,"staticImages":{
  "test_portrait":{"image":"actors/temporary-roles.png","size":[96,2304],
                   "region":[0,0,32,64],"drawSize":[40,80],"anchor":[20,0],
                   "sampling":"NEAREST"}
}}
```

image 为同一 Source 内 manifest.assets 声明的 PNG，必须含 alpha；size 为真实图片尺寸 1–4096 像素。region 为左上原点 x,y,w,h，与 drawSize（逻辑尺寸 1–4096）独立；anchor 为逻辑绘制矩形内的左下原点 x,y。sampling 可省略，默认 NEAREST，也可 LINEAR；同一图片路径共享缓存和纹理，同路径必须声明一致尺寸及采样。图集使用 LINEAR 时应由作者预留区域边缘间隔。可重复引用同图不同区域；总静态图预算 32 Mi 像素与 64 MiB 编码字节，单图继承 32 MiB PNG 限制，最多 4096 个 ID。缺省整个对象或空对象合法；未声明旧内容不变。旧 art properties 等价 staticImages=id 与 staticImage.id.image/size/region/drawSize/anchor/sampling；独立 JSON 与旧表现键禁止混用。

StaticImageAssets 提供 require（未知确定引用拒绝）、anchored（精确逻辑尺寸和锚点）、contain（在调用方框内以源区域比例等比居中）；UI 缺可选绑定由调用者处理，不要求加载器假定某张素材为通用头像。StaticImageArt 从加载阶段验证并快照的字节创建独立 GPU texture，并在 StoryGame 启动/关闭管理生命周期。现阶段尚无人物 UI/道具 UI 的实际资源引用，不以底座初始化宣称显示已完成；后续阶段接入真实绘制。无 engine-core、存档、正式资产、地图或剧情修改。

## 验证

StaticImageAssetsTest 以现有真实第一章导出包和测试运行时生成的透明像素夹具，覆盖不同源尺寸、绘制尺寸、锚点和等比 contain、多个 ID 共享同图、源字节防御性快照、默认旧包、安装后重读、无效配置/矩形/引用/采样/混用/不透明 PNG 拒绝。CI 待核验。真实窗口及美术质量尚未验证；第一章完工前统一实机验收，不启动第二章、RC2 或宣布 OBJ-01 完成。
