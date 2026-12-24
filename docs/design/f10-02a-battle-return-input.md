# F10.02A · 战后首句对白输入边界

日期：2026-12-24。Issue #129。用户授权继续测试其他项，先以真实调试台及纸鸢路线验证，不展开新剧情或正式美术。

## 前置

F10.02B1 PR #141 合并 main `f79010828db9ee921d5c014bc5946d5a202e63a5`；[PR #482](https://github.com/valuetodays/rpg-next/actions/runs/51570288572) / [main #483](https://github.com/valuetodays/rpg-next/actions/runs/51570881104) FULL SUCCESS，两次实际 XML 466/466（235 core、231 gdx），零 failures/errors/skips，audit errors=[]，五阶段及 final build success；桌面 BLOCKED_ENVIRONMENT、真实叠加效果待集中试玩。首次 #481 有一项旧松键约束回归失败，已保留真实松键并重测通过，见 PR 证据。

## 风险与最小修复

正式 v9 纸鸢脚本已有 BATTLE → SAY「算你们厉害！」→ MOVE RIGHT 19 steps speed=3 → DESPAWN → 沈舟回应「跑得倒快。」。用户已经看到快跑，未看到前句。核查实际 StoryGame：结算确认调用 GameSession.acknowledgeBattle，core 同步推进至原 SAY；同一帧回地图淡入 0.24s，而下一帧直接接受 E/Enter/Space，可能在清晰画面出现前消耗首句。此为代码确认的可复现风险，不宣称已确定用户实机唯一根因。

- engine-gdx 新增 BattleReturnInput，实际 battle acknowledgement 路径捕获胜利前 runtime / mapLoadId / executionId，且只保护该执行的首个 SAY；不会重写内容、增加对话或按时间 sleep。
- 真实 render batch 完成后，必须在非淡入/黑屏/闪屏、探索且原执行实际有对白的帧观察 E/Enter/Space 全部无按住及本帧无 edge，才允许下一次新的确认。保持长按、换确认键和淡入期间多次 edge 不消费首句；已就绪后再被遮挡则需要重新清晰帧。首句确认即解除。运行时/地图/执行改变自动失效，失败或逃跑不武装；普通对白、物件、选择/跳过、NPC、资源反馈、原战斗结果及原存档规则保留。
- 真正 GPU 像素、玩家是否看清、快跑视觉需实际桌面核验；自动化输入/清晰帧接口不等同实际桌面捕获。

## 自动化

新增2项：正式 M01→调查→纸鸢委托→M04→真战斗胜利→多帧提前确认、清晰但按住、真实释放后独立确认→原19步快跑与先离场后回应→唯一纸鸢及实盘存读档；独立调试台普通对白不受约束、战后确认门禁与再次遮挡。原全套466项不删除，既有真实败战测试改由共同确认入口、保留全部旧断言并验证失败不武装。正式资源与 CI Ruleset 不改。待准确 FULL PR/main CI，#129/#130/#132 不关闭，F10.02整体体验未验收。#122、正式美术、第二章、RC2 暂缓。
