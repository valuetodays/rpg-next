"""CI-04A: record classifications without permitting any skipped build."""
import argparse
import json
import os
from pathlib import Path

from scope import plan, STAGES, VERSION, SHA
from check_docs import check


def capture(repo, event, head, base=None, checkout=None):
    p = plan(repo, event, head, base, checkout)
    docs = {"status": "unavailable"}
    if p["comparison_base"]:
        result = check(repo, p["comparison_base"], p["head"])
        docs = {"status": "success" if result["success"] else "failure",
                "head_diff": result}
        if p["checkout"] != p["head"]:
            preview = check(repo, p["base"], p["checkout"])
            docs["preview_diff"] = preview
            if not preview["success"]:
                docs["status"] = "failure"
    return {"version": VERSION, "plan": p, "docs": docs}


def compact(report):
    p = report["plan"]
    return {k: p[k] for k in ("version", "event", "head", "base", "checkout",
                             "mode", "execution_mode", "reason")} | {
                                 "docs_status": report["docs"]["status"]}


def audit(selection, expected_head, expected_checkout, build_checkout,
          plan_result, build_result, stages, desktop, expected_event, expected_base):
    # Doc diagnostics and candidate scope do not authorize skipping anything.
    # Require successful plan self-tests and all actual build steps in pilot.
    errors = []
    if (not SHA.fullmatch(expected_head) or not SHA.fullmatch(expected_checkout)
            or expected_head == "0" * 40 or expected_checkout == "0" * 40
            or plan_result != "success" or selection.get("version") != VERSION
            or selection.get("event") != expected_event
            or selection.get("base") != expected_base
            or selection.get("head") != expected_head
            or selection.get("checkout") != expected_checkout
            or selection.get("mode") not in ("DOCS", "FULL")
            or selection.get("execution_mode") != "FULL"):
        errors.append("invalid or missing advisory plan")
    if selection.get("docs_status") not in ("success", "failure", "unavailable"):
        errors.append("missing document diagnostic")
    if build_result != "success" or build_checkout != expected_checkout:
        errors.append("build failed or checkout mismatch")
    if set(stages) != set(STAGES) or any(v != "success" for v in stages.values()):
        errors.append("whole Windows chain was not executed successfully")
    if desktop not in ("PASS", "BLOCKED_ENVIRONMENT"):
        errors.append("missing or failed desktop receipt")
    return {"version": VERSION, "success": not errors, "errors": errors,
            "selection": selection, "build_checkout": build_checkout,
            "expected_head": expected_head, "expected_checkout": expected_checkout,
            "expected_event": expected_event, "expected_base": expected_base,
            "plan_result": plan_result, "build_result": build_result,
            "stages": stages, "desktop": desktop,
            "note": "Advisory only; no scope-based skip and no release authorization"}


def save(path, data):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(data, ensure_ascii=True, indent=2, sort_keys=True) + "\n",
                    encoding="utf-8")
    print(json.dumps(data, ensure_ascii=True, sort_keys=True))


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    sub = parser.add_subparsers(dest="action", required=True)
    p = sub.add_parser("plan")
    p.add_argument("--repo", type=Path, default=Path("."))
    p.add_argument("--event", required=True)
    p.add_argument("--head", required=True)
    p.add_argument("--base")
    p.add_argument("--checkout")
    p.add_argument("--out", type=Path, required=True)
    p.add_argument("--github-output", type=Path)
    a = sub.add_parser("hosted-audit")
    a.add_argument("--out", type=Path, required=True)
    args = parser.parse_args()
    if args.action == "plan":
        report = capture(args.repo, args.event, args.head, args.base, args.checkout)
        save(args.out, report)
        if args.github_output:
            value = json.dumps(compact(report), ensure_ascii=True, separators=(",", ":"))
            with args.github_output.open("a", encoding="utf-8") as f:
                f.write("selection=" + value + "\n")
        return
    try:
        selection = json.loads(os.environ.get("SCOPE_SELECTION", ""))
        if not isinstance(selection, dict):
            selection = {}
    except ValueError:
        selection = {}
    stages = {name: os.environ.get("STAGE_" + name[:2], "") for name in STAGES}
    result = audit(selection, os.environ.get("EXPECTED_HEAD", ""),
                   os.environ.get("EXPECTED_CHECKOUT", ""), os.environ.get("BUILD_CHECKOUT", ""),
                   os.environ.get("PLAN_RESULT", ""), os.environ.get("BUILD_RESULT", ""),
                   stages, os.environ.get("DESKTOP_RESULT", ""),
                   os.environ.get("EXPECTED_EVENT", ""), os.environ.get("EXPECTED_BASE", ""))
    save(args.out, result)
    raise SystemExit(0 if result["success"] else 1)


if __name__ == "__main__":
    main()
