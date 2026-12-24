# CI-03 · 独立验证策略工具

Python 3.10+（标准库）和 Git。现行 Windows 五阶段仍由 ../verify-local-ci.ps1 执行，所有变更仍执行完整门禁。本目录没有接入任何工作流。

## 运行

在仓库根目录：

```bash
python -B -m unittest discover -s tools/ci -v
python -B tools/ci/scope.py --event pull_request --base BASE_SHA --head HEAD_SHA
python -B tools/ci/check_docs.py --base MERGE_BASE_SHA --head HEAD_SHA
python -B tools/ci/gate.py PLAN_JSON RESULT_JSON
```

替换示例中的 SHA 为实际 40 位提交。scope 默认核对实际 HEAD；托管预览可显式传入 --checkout，必须是 head 或由 base/head 构成的预览合并。用可信完整 Git 历史运行。对于 push，base 是事件 before；手动使用 workflow_dispatch。若差异不可用或为空，建议 FULL；无法核对目标身份直接报错。

mode 为建议分类，execution_mode 当前始终 FULL。输出为 JSON。文档检查比较两个树的 Markdown 文件目标，忽略外链、锚点和常见代码块，历史断链单列。不是通用 Markdown 解析器。比较不可用时，应完整验证并人工核实文档边界。

gate 只验证 JSON 结果契约，不执行命令、不校验 ZIP 哈希、不授予合并许可。result 必须复制 plan 的 version/event/base/head/checkout/merge_base/comparison_base，plan 和 policy_tests 为 success；docs、delivery、windows、stages 的结果由实际验证观察取得；checkout_clean、evidence_verified 必须由可信调用方根据证据给出。缺字段、未知状态、取消、漏跑或不符合计划均失败。CI-04 负责生成这些证据、验证 clean checkout、重新核查 PR base/head 并接入实际门禁。不能手工填 true 代替验证。

详见 [设计文档](../../docs/design/ci-01-02-path-based-verification.md)。

## CI-04A 观察模式

```bash
python -B tools/ci/shadow.py plan --event pull_request --head HEAD_SHA --base BASE_SHA --out /tmp/scope-plan.json
pwsh -NoProfile -File ./tools/verify-local-ci.ps1 -ExpectedCommit HEAD_SHA -ScopeBase BASE_SHA
```

第二条仅在 Windows 执行，替换为实际 SHA。所有五阶段保持开启，额外策略测试和观察计划写进同一证据 ZIP。未传 ScopeBase 时旧入口不变。GitHub 的 plan-shadow 和 scope-audit-shadow 只记录并核对实际完整执行结果，不能决定跳过 Windows。


## CI-04B 托管正式门禁

`active.py plan` 从实际 base 的 Git 对象提取分类和文档检查程序，验证 head、checkout、合并预览及干净工作区。候选策略仍由 unittest 自测。只有有效 DOCS 选择可跳过 Windows，`active.py audit` 审查实际 job outcome、阶段回执和交付要求。原 shadow.py 命令仍是 FULL 观察模式；本地 Windows 命令暂时不变。托管结果与本地实际桌面证据分开记录。
