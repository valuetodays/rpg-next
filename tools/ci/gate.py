"""Pure result-contract check for CI-03. It does not authorize a merge."""
import argparse
import json
from pathlib import Path
from scope import STAGES, VERSION, SHA


def verify(plan, result):
    if plan.get("version") != VERSION or result.get("version") != VERSION:
        return False
    for name in ("head", "checkout"):
        if not SHA.fullmatch(str(plan.get(name))) or plan[name] == "0" * 40:
            return False
    for name in ("event", "base", "head", "checkout", "merge_base", "comparison_base"):
        if name not in plan or name not in result or plan[name] != result[name]:
            return False
    mode = plan.get("execution_mode")
    if (plan.get("mode") not in ("DOCS", "FULL") or mode not in ("DOCS", "FULL")
            or (mode == "DOCS" and plan["mode"] != "DOCS")
            or type(plan.get("docs_required")) is not bool
            or type(plan.get("delivery_required")) is not bool):
        return False
    if mode == "DOCS" and (not plan["docs_required"] or plan["delivery_required"]):
        return False
    if result.get("plan") != "success" or result.get("policy_tests") != "success":
        return False
    if result.get("docs") != ("success" if plan["docs_required"] else "skipped"):
        return False
    if result.get("delivery") != ("success" if plan["delivery_required"] else "skipped"):
        return False
    stages = result.get("stages")
    if not isinstance(stages, dict) or set(stages) != set(STAGES):
        return False
    state = "success" if mode == "FULL" else "skipped"
    if result.get("windows") != state or any(v != state for v in stages.values()):
        return False
    # The actual evidence collector is deferred to CI-04. Its attestation
    # must be explicitly true, including for a docs-only report.
    return (result.get("evidence_verified") is True
            and result.get("checkout_clean") is True)


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("plan", type=Path)
    parser.add_argument("result", type=Path)
    args = parser.parse_args()
    ok = verify(json.loads(args.plan.read_text(encoding="utf-8")),
                json.loads(args.result.read_text(encoding="utf-8")))
    print("RESULT_CONTRACT_PASS" if ok else "RESULT_CONTRACT_FAIL")
    raise SystemExit(0 if ok else 1)


if __name__ == "__main__":
    main()
