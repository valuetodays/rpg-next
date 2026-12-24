"""CI-04B hosted selection and outcome audit. No release authorization."""
import argparse
import json
import os
from pathlib import Path
import subprocess
import sys
import tempfile

from scope import SHA, STAGES, VERSION, commit, git
from shadow import save


def trusted_plan(repo, event, head, base, checkout):
    # Validate identity even when the old policy is unavailable.
    head = commit(repo, head)
    checkout = commit(repo, checkout)
    if git(repo, "rev-parse", "HEAD").decode().strip() != checkout:
        raise ValueError("checkout differs from HEAD")
    if checkout != head and (event != "pull_request" or
            git(repo, "show", "-s", "--format=%P", checkout).decode().split() != [base, head]):
        raise ValueError("unexpected merge preview")
    if git(repo, "status", "--porcelain"):
        raise ValueError("checkout is not clean")
    fallback = dict(version=VERSION, event=event, head=head, base=base, checkout=checkout,
                    mode="FULL", execution_mode="FULL", reason="no trusted policy/comparison",
                    comparison_base=None, merge_base=None, changes=None,
                    docs_required=True, delivery_required=True)
    report = dict(plan=fallback, docs={"status": "unavailable"}, policy_base=None)
    if event not in ("pull_request", "push"):
        return report
    try:
        commit(repo, base)
        blobs = {name: git(repo, "show", base + ":tools/ci/" + name)
                 for name in ("scope.py", "check_docs.py", "shadow.py")}
    except (ValueError, OSError, subprocess.SubprocessError):
        return report
    with tempfile.TemporaryDirectory() as tmp:
        root = Path(tmp)
        for name, blob in blobs.items():
            (root / name).write_bytes(blob)
        # The trusted scripts import only their own adjacent Git blobs.
        command = [sys.executable, "-E", "-s", "-B", str(root / "shadow.py"), "plan",
                   "--repo", str(Path(repo).resolve()), "--event", event, "--head", head,
                   "--base", base, "--checkout", checkout, "--out", str(root / "plan.json")]
        subprocess.run(command, cwd=root, check=True, stdout=subprocess.DEVNULL)
        report = json.loads((root / "plan.json").read_text(encoding="utf-8"))
        p = report["plan"]
        if (p["version"], p["event"], p["head"], p["base"], p["checkout"]) != (
                VERSION, event, head, base, checkout):
            raise ValueError("trusted plan identity mismatch")
        report["policy_base"] = base
        # Also classify the actual preview tree; never skip if a merge
        # result introduced a non-document change relative to current base.
        if checkout != head:
            preview = subprocess.check_output(
                [sys.executable, "-E", "-s", "-B", str(root / "scope.py"),
                 "--repo", str(Path(repo).resolve()), "--event", "push",
                 "--head", checkout, "--base", base], cwd=root)
            preview = json.loads(preview)
            report["preview_plan"] = preview
            if preview["mode"] != "DOCS":
                p["mode"] = "FULL"
                p["reason"] = "merge preview is not docs-only"
            p["delivery_required"] = p["delivery_required"] or preview["delivery_required"]
            p["docs_required"] = p["docs_required"] or preview["docs_required"]
        # Changes to the packaging implementation itself also need packaging tests.
        for diff in (p, report.get("preview_plan", {})):
            if any(c["path"] == "tools/package-windows.ps1" for c in (diff.get("changes") or [])):
                p["delivery_required"] = True
        if (p["mode"] == "DOCS" and p["comparison_base"] and
                p["docs_required"] is True and p["delivery_required"] is False):
            p["execution_mode"] = "DOCS"
        else:
            p["mode"] = "FULL"
            p["execution_mode"] = "FULL"
        return report


def selection(report):
    p = report["plan"]
    return {k: p[k] for k in ("version", "event", "head", "base", "checkout",
                             "mode", "execution_mode", "reason", "comparison_base",
                             "docs_required", "delivery_required")} | {
        "policy_base": report["policy_base"], "docs_status": report["docs"]["status"]}


def audit(s, expected, plan_result, windows_result, build_checkout, stages, desktop, delivery):
    errors = []
    mode = s.get("execution_mode")
    if (plan_result != "success" or s.get("version") != VERSION or
            any(s.get(k) != expected[k] for k in ("event", "base", "head", "checkout")) or
            any(not SHA.fullmatch(expected[k]) or expected[k] == "0"*40 for k in ("head", "checkout")) or
            mode not in ("DOCS", "FULL") or s.get("mode") != mode or
            type(s.get("docs_required")) is not bool or type(s.get("delivery_required")) is not bool):
        errors.append("invalid plan or identity")
    docs = s.get("docs_status")
    if docs not in ("success", "unavailable") or (docs == "unavailable" and
            (s.get("comparison_base") or mode != "FULL")):
        errors.append("document validation failed or missing")
    if mode == "DOCS":
        if (expected["event"] not in ("pull_request", "push") or
                not SHA.fullmatch(expected["base"]) or s.get("policy_base") != expected["base"] or
                not s.get("comparison_base") or docs != "success" or
                s.get("docs_required") is not True or s.get("delivery_required") is not False):
            errors.append("DOCS not authorized")
        if (windows_result != "skipped" or build_checkout or desktop or delivery or
                set(stages) != set(STAGES) or any(stages.values())):
            errors.append("unexpected Windows execution or output")
    elif mode == "FULL":
        if (windows_result != "success" or build_checkout != expected["checkout"] or
                set(stages) != set(STAGES) or any(v != "success" for v in stages.values()) or
                desktop not in ("PASS", "BLOCKED_ENVIRONMENT")):
            errors.append("required Windows chain incomplete")
        if delivery != ("success" if s.get("delivery_required") else "skipped"):
            errors.append("required delivery result missing or unexpected")
    return dict(success=not errors, errors=errors, selection=s, expected=expected,
                plan_result=plan_result, windows_result=windows_result, checkout=build_checkout,
                stages=stages, desktop=desktop, delivery=delivery)


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    sub = parser.add_subparsers(dest="action", required=True)
    p = sub.add_parser("plan")
    p.add_argument("--repo", type=Path, default=Path("."))
    for key in ("event", "head", "base", "checkout"):
        p.add_argument("--" + key, required=True)
    p.add_argument("--out", type=Path, required=True)
    p.add_argument("--github-output", type=Path)
    a = sub.add_parser("audit")
    a.add_argument("--out", type=Path, required=True)
    args = parser.parse_args()
    if args.action == "plan":
        report = trusted_plan(args.repo, args.event, args.head, args.base, args.checkout)
        save(args.out, report)
        s = selection(report)
        if args.github_output:
            with args.github_output.open("a", encoding="utf-8") as f:
                f.write("selection=" + json.dumps(s, separators=(",", ":"), ensure_ascii=True) + "\n")
                f.write("mode=" + s["execution_mode"] + "\n")
                f.write("delivery=" + str(s["delivery_required"]).lower() + "\n")
        return
    env = os.environ
    try:
        s = json.loads(env.get("SCOPE_SELECTION", ""))
        if not isinstance(s, dict):
            s = {}
    except ValueError:
        s = {}
    expected = {k: env.get("EXPECTED_" + k.upper(), "") for k in ("event", "head", "base", "checkout")}
    result = audit(s, expected, env.get("PLAN_RESULT", ""), env.get("BUILD_RESULT", ""),
                   env.get("BUILD_CHECKOUT", ""), {n: env.get("STAGE_" + n[:2], "") for n in STAGES},
                   env.get("DESKTOP_RESULT", ""), env.get("DELIVERY_RESULT", ""))
    save(args.out, result)
    raise SystemExit(0 if result["success"] else 1)


if __name__ == "__main__":
    main()
