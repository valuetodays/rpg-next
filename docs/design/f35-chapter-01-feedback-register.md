# F35 · 第一章反馈与验收总表

2027-01-02 核对 [main a5b64617](https://github.com/valuetodays/rpg-next/commit/a5b6461737614c49420232bd31672dab47c23d9b) 与 [GitHub 开放反馈](https://github.com/valuetodays/rpg-next/issues?q=is%3Aissue%20is%3Aopen)。本表按反馈来源分账，重叠项目不能相加。Issue 的开放状态、工程结果、桌面启动和玩家签收分别记录。保留原始问题和历史版本的实际结论。

## 近期结论

| 反馈 | 工程与玩家结果 | 下次如何处理 |
| --- | --- | --- |
| 01、03、04 | 胸像、消除方形切换、左侧单发言人，PLAYER_PASS | 没有新异常无需重验 |
| 02、05、06 | 部位图标与预览、道具框、传送地面，PLAYER_PASS | 仅覆盖这六项的原验收范围 |
| 07 | 柳清禾银针，DEFERRED | 保留设定，不开发武器、数值或动作 |
| 08 | 四线高亮 ENGINEERING_PASS，玩家待验 | 检查点 08 战后只将“重新去找那些藏起来的人”标金，句号和下一句恢复白色 |

依据[集中试玩原始记录](chapter-01-integrated-playtest.md)及 [F30](f30-playtest-presentation.md)。[F31–F34](f31-f34-story-safety-and-dispatch.md) 主干 #1071 的 1044 项测试通过。托管 Windows 桌面 BLOCKED_ENVIRONMENT。19 个未观测事件依 [F12](f12-story-authoring.md) 分类，不能按 19 条新缺陷登记。

### F35 归档与后续

[PR #416](https://github.com/valuetodays/rpg-next/pull/416) 以 `a5b6461737614c49420232bd31672dab47c23d9b` 为 base，head `4752e3cce1e8ab68a980c63af316c73a59e9efa2`。[PR #1074](https://github.com/valuetodays/rpg-next/actions/runs/53273715091) 预合并 `9494313de6f555039a43fc0fe97f43f7ecb2faac` 和 [Main #1075](https://github.com/valuetodays/rpg-next/actions/runs/53273794865) 主干 `522c796591e650b73c6f51941115cec83ae7c696` 树一致。两次 DOCS 范围审计无错误，四件计划和审计制品的字节数、SHA-256、ZIP 完整性通过，未执行 FULL。F36 工程验收后重新查询，开放 Issue 集合仍为 26 项。

[F36 对白修订](f36-playtest-dialogue.md)在综合试玩版通过自动化验证，待玩家复验。与 08 同一趟体验，沿用 01–06 签收范围。

## 历史 Issue 快照

26 个编号逐项与 GitHub 返回集合比对。依据 [v22 审查](chapter-01-v22-readiness-audit.md)、[F10 实机矩阵](f10-consolidated-playtest-regression.md) 和 [F16 产品准备](f16-chapter-01-product-readiness.md)。除明确注明的子项外，末列是后续核对点，没有逐项玩家签收依据。不变更 Issue 状态，不要求玩家逐条重复测试。

| Issue | 主题 | 已有证据或边界 | 复验或待定事项 |
| --- | --- | --- | --- |
| [#1](https://github.com/valuetodays/rpg-next/issues/1) | 仓房长按向右 | 延期，未定位 | 再现时记地图、坐标、任务阶段与按键，不推测原因 |
| [#2](https://github.com/valuetodays/rpg-next/issues/2) | 出口与两封信 | D24.05 提示已分开 | 章尾核对许砚托付信、青岚门急信和未完成提示 |
| [#13](https://github.com/valuetodays/rpg-next/issues/13) | 仓房敌人目标 | D25.04A 已调整 | 双人存活时观察多轮，不能以某轮攻击首位判失败 |
| [#75](https://github.com/valuetodays/rpg-next/issues/75) | 队员入场 | F07.04、F10.11C | 同伴从身旁入场并走位，独白无多余演员 |
| [#76](https://github.com/valuetodays/rpg-next/issues/76) | 先接一包药 | F07.01 顺序修复 | 未查药铺主线先问掌柜，主支线都能继续 |
| [#77](https://github.com/valuetodays/rpg-next/issues/77) | 店铺提示与商品 | F07、F10 柜台 | 两店交易区能识别，药铺商品和场景匹配 |
| [#78](https://github.com/valuetodays/rpg-next/issues/78) | 家书老人独居 | F08 独屋与回访 | 初接和交信后核对老人、商人及住处 |
| [#79](https://github.com/valuetodays/rpg-next/issues/79) | 实际支出 | F07.03 收支反馈 | 修补扣款与钱包相符，余额不足不扣款 |
| [#118](https://github.com/valuetodays/rpg-next/issues/118) | 触碰传送 | F10.03，F30-06 仅验地面 | 室内外往返、方向、落点和剧情门禁 |
| [#119](https://github.com/valuetodays/rpg-next/issues/119) | 孩子显示名 | F10.04C | 纸鸢交接前后显示“爱玩的小孩子” |
| [#120](https://github.com/valuetodays/rpg-next/issues/120) | 商店标识和距离 | F10.05A | 移动时标识稳定，柜台前可交易且不串剧情 |
| [#121](https://github.com/valuetodays/rpg-next/issues/121) | 装备铺 | F10.07B 独立店屋 | 进出、陈列、柜台交易和通行 |
| [#122](https://github.com/valuetodays/rpg-next/issues/122) | 正式入队 | F10.11C 正式 v22 | 客栈未入队，复诊后正式入队，读档无重复 |
| [#123](https://github.com/valuetodays/rpg-next/issues/123) | 白沿草 | F10.06B 生命周期，B4 外观 | 采前可辨、采后消失，读档不再生 |
| [#124](https://github.com/valuetodays/rpg-next/issues/124) | 仓房宝箱 | F10.06E 首箱已接入 | 只领一次，读档保持。其他宝箱和钥匙未定 |
| [#125](https://github.com/valuetodays/rpg-next/issues/125) | 自然边界与邻景 | F10.07A、B 批次局部改善 | 碰撞与视觉一致，接缝双向通行。村西新路暂缓 |
| [#126](https://github.com/valuetodays/rpg-next/issues/126) | 任务标识 | F10.05B | 切换任务阶段只提示当前可触发目标 |
| [#127](https://github.com/valuetodays/rpg-next/issues/127) | 妇人离场 | F10.04A，C3-17 已验交药离店 | 分清交药后离场与接任务后进店首帧 C3-24 |
| [#128](https://github.com/valuetodays/rpg-next/issues/128) | 老人归家 | F10.04B | 先回家再开始私谈，跨图回访不重复入场 |
| [#129](https://github.com/valuetodays/rpg-next/issues/129) | 纸鸢战后 | F10.02A 输入保护 | 看清“算你们厉害！”再逃离，持续按键不吞对白 |
| [#130](https://github.com/valuetodays/rpg-next/issues/130) | 资源提示 | F10 收据时序 | 获得 5 两、扣 2 两和物品反馈各至少 2 秒，连按不跳过 |
| [#131](https://github.com/valuetodays/rpg-next/issues/131) | 对话选项 | F10.08、F14 隔离验证 | 小屋检查 2–4 项、取消和不可用项，不指定正式剧情 |
| [#132](https://github.com/valuetodays/rpg-next/issues/132) | 调试小屋 | F10 独立 18 站，已有试玩反馈 | 重置、再次操作、与正式档隔离，未推定逐站通过 |
| [#133](https://github.com/valuetodays/rpg-next/issues/133) | 周师傅居所 | F10.07A 有占位，归属未定 | 复核可辨认性。专属房主标记和独立室内未实现 |
| [#134](https://github.com/valuetodays/rpg-next/issues/134) | 梁平身份 | F10.04C 交代关系 | 初见时能否理解是梁婶的儿子 |
| [#152](https://github.com/valuetodays/rpg-next/issues/152) | 临时不参战 | F10.10B 单场隔离验证 | 小屋检查仍在队、该场缺席、恢复和读档。正式接入待场景 |

## D26.09C3 交叉对照

按[原清单和追加记录](d26-09c3-playtest-feedback.md)的 01–24 及 01a 归档。以下编号均带 C3 前缀。早期“未启动”按后续同项结果更新，验收结论不跨版本扩大。

| 编号 | 已知结果 |
| --- | --- |
| 01、02、03、04、14 | [A 批次](d26-09c3-a-fixes.md) 5/5 玩家通过，含柳清禾诊脉、装备布局、序章步态和仓房重复小人 |
| 01a、18、16、17 | 许砚受伤姿态、适用人物、纸鸢交接、妇人交药后离店四项玩家通过 |
| 22、23 | 水岸横跳与镜头偏移两项玩家通过 |
| 06、08、11、12、15 | [B5a](d26-09c3-b5-playtest.md) 已有试玩，村口木桥单独确认，不能推定家具、门洞、道路、草和整段邻景均签收 |
| 05、09、13、19、24 | [D 样板](d26-09c3-d-presentation.md)与综合版承接。对白构图和装备部位以 F30 为准。首句身份、战斗比例、全部属性图标和跨图首帧仍按原范围保留 |
| 20 | 左 Shift 仅调试加速，有工程证据，正常启动不绑定 |
| 07、10、21 | 交易与当铺、村西新路、轻功对步速的影响均暂缓 |

## 集中复验顺序

1. 走综合试玩时优先看新增改动和 08。顺路观察入队、支线到位、战后对白与两封信。复用 [F16 §8](f16-chapter-01-product-readiness.md) 的入口和记录格式。
2. 正式版验证只记正式版。隔离调试小屋另记版本、站点及重置情况。实机观察和环境阻塞分开，保留未体验项。
3. 新反馈记版本、地图或检查点、操作、预期和实际。引用对应编号与证据，玩家明确确认后才更新相应范围。F17.B 其余图片、第二章、RC2 继续暂停。
