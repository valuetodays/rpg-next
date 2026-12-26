# D26.09C3 C 批次与 A 补充集中试玩

2026-12-27。A 补充 [#233](https://github.com/valuetodays/rpg-next/pull/233) 的 PR #677 与 Main #678 均 FULL 616/616。C 使用独立外置候选，保留正式 v22 与历史 B3、B5a。两批均待玩家集中复验。

## 场景与边界

- C3-16 取回旧纸鸢后，战后对白、任务目标、提示和交还事件均指向爱玩的小孩子。先找梁婶只获提示。孩子先走到梁婶身旁，沈舟跟上，孩子当面道歉。保留梁平身份、一次性五两奖励、后续药包及修理流程。沿用原事件键与存档标记。
- C3-17 妇人照常走到药铺出口，跨图提交直接落在村中日常位置 (22,20)，朝右。保留沈柳店内私谈与户外道谢。无额外等待或引擎特判。
- 测试从 B5a 夹具和 c3-c/handoff.properties 重建脚本，按 LF 核对清单与章节摘要。默认使用尺寸占位图及白沿草测试资源。可设置 RPG_NEXT_C_PACK 指向解压后的 content-pack 目录运行 ChapterOnePlaythroughTest 的 cCandidateCompletesConsolidatedRouteAndEnding。工程回归不替代桌面试玩。

## 发奖约束

仅在带状态校验的单次银两奖励前允许 WalkTo 与 FaceActor。保留玩家触发、全锁、末步发奖和原子更新标记。扣款及无校验奖励不放宽。

## 外置交付

从 B5a ZIP（SHA-256 1fbdd4cd526e2ca3b256b28678faadb5b0c0d5f71ef8bc4ecee37fdf1d900979）派生。71 个文件中 69 个不变。ZIP 和美术母稿不入库。

| 文件 | SHA-256 |
| --- | --- |
| rpg-next-D26.09C3-C.zip（2868454 字节） | a241c07575708e6cfc824b7d3cf1bde9113f07b140cf29c3a10c36dfe066b511 |
| content-pack.properties | 43080a80f186e278037a0e2898e16776e72526dad034e03465a3dff7a5006904 |
| content/chapter-01-map-content.properties | deba194a9d5e64f37e4818a04b0dfbb31938303d037aa3d7fea9bdb30319c55f |

手动解压到 integration-candidates 下，与 B5a 并列。Git Bash 执行

```bash
cd /d/ws/git-github/rpg-next && git pull --ff-only origin main && ./gradlew :engine-gdx:debugWalk --args="D:/ws/git-github/rpg-next-art/integration-candidates/chapter-01-art-d26-09c3-c/content-pack"
```

使用临时存档开新游戏。独行时查看布衣适用名单，再看客栈许砚受伤时的站姿和脚底。柳清禾入队后复查名单。完成纸鸢和白沿草支线，特别检查先找梁婶、交还后再对话、药铺出门瞬间的妇人位置。左 Shift 仅供调试加速。
