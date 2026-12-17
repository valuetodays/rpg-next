# D25.05C1 — 分类 JSON 规则加载契约

2026-12-17。D25.05B PR #20 / CI #238 SUCCESS 已合并至 main `b7731b17b927692e61f474d593a4166d6e0f751d`。本阶段新增可选分类加载，先用实际第一章规则的等价 JSON 测试迁移。暂不替换正式 bundled 内容，避免旧实验和外置包直接编辑 properties 的工作流被打断；默认模板迁移在 C2 单独完成。

## Manifest

在 content-pack.properties 增加四项（全部出现或全部省略）：

```properties
rules.skills=content/skills.json
rules.growth=content/growth.json
rules.items=content/items.json
rules.encounters=content/encounters.json
```

manifest 原 format=1/engineApi=1；已有包无需修改。新包的 base 保留 format/title/player.name、地图、目标、事件及其他非规则字段；禁止同时包含分类规则根键或 skill./hero./companion./item./inventory./shop./encounter. 前缀，即使某字段只出现一次也不允许混用。分类文件进入 manifest.files，沿用路径、大小写重复、外置源、复制/安装校验。没有静默回退、覆盖或跨来源合并。新包需要支持 C1 的引擎；旧引擎会拒绝新 manifest 键。

## JSON 结构（format=1）

| 文件 | 根字段（除 format） | 内容 |
|---|---|---|
| skills.json | skills 数组 | id/name/mp/effect/power，target/turns/attackPercent/defensePercent/speedPercent 可选 |
| growth.json | hero 对象、companions 数组 | hero.levels；伙伴 id/name/controlled/startLevel/flag/levels；levels 顺序为等级1..99，xp/hp/mp/attack/defense/speed/learn 数组 |
| items.json | items 数组、initial 对象、shops 数组 | 物品按 MEDICINE/EQUIPMENT/GOODS 现有字段；bonus/permanent/percent 对象；allowed 数组；initial 为物品ID→数量；shops 为 id/name/prices 对象，prices 为物品ID→buy/sell 对象 |
| encounters.json | encounters 数组 | id/name/experience/silver/escapeChance(可选)/drops 对象/enemies 数组；敌人 id/name/hp/mp/attack/defense/speed/skills(可选数组)/aiTarget(可选) |

测试资源 engine-gdx/src/test/resources/content/classified/ 下的四个完整 JSON 从当前 prologue.properties 转换，保留原始 ID、列表顺序、属性、引用、空列表和数量。它们是验收夹具，不是新的正式生产数据源。每文件上限4MiB，严格 UTF-8 解码；使用现有 libGDX JsonReader，无新增依赖，验证对象、数组、整数、布尔及非空单行字符串类型，拒绝重复字段、未知字段、缺失字段、重复 ID。JsonReader 支持部分宽松 JSON 语法，因此不是严格 RFC 8259 词法校验器；正式数据按标准 JSON 编写。分类适配器仅转换到统一的规则键值模型，ContentLoader.loadClassified 复用原有领域构造、取值范围、规则和交叉引用校验，不实现第二套战斗规则。核心 engine-core 不依赖 libGDX。

## 验收

ClassifiedRuleFilesTest 从原模板导出临时包、剥离原规则键、添加四个 JSON，逐键比对原规则数据、战斗/背包定义、初始存档可恢复性；修改独立 JSON 中 slash.power 后验证仅该外置包生效。验证缺失文件、部分 manifest、路径穿越、混用、未知/重复/非法字段、重复 ID、无效武学引用。CI 待核验，真实桌面尚未验证；安装复制依赖 manifest.files 的现有机制，C2 追加完整安装/回滚测试。下一步 C2 迁移默认模板及回归原始实验，随后独立处理表现 JSON 和外置音频；不开始第二章、不宣布最终冻结。Issue #13 待集中实机、Issue #1 暂缓。

## D25.05C2 正式分类 JSON 内容包（2026-12-17）

C1 PR #21 / CI #240 SUCCESS 已合并至 main `e475e91a3637c6163fd6ce9b0d61e96f1aa2b19e`。C2 将四类等价 JSON 升级为正式内容源，新默认 revision=chapter-01-classified-v1；旧单文件保留作兼容回归基线，不再是正式编辑入口。M06 内容实验改为 JSON，新增旧版→新版→旧版磁盘存档及安装回滚测试。详见 docs/design/d25-05c2-production-json.md。CI 待确认，后续表现数据/外置音频及正式美术；不开发第二章、RC2 或宣称最终冻结。
