"""Test trusted baseline selection and actual job-result contract."""
from pathlib import Path
import unittest

from active import trusted_plan, selection, audit
from scope import STAGES
import test_policy


class Repository(unittest.TestCase):
    setUp = test_policy.Repository.setUp
    git = test_policy.Repository.git
    write = test_policy.Repository.write
    save = test_policy.Repository.save

    def baseline(self):
        for name in ("scope.py", "shadow.py", "check_docs.py"):
            self.write("tools/ci/" + name, Path(__file__).with_name(name).read_bytes())
        return self.save("trusted baseline")

    def select(self, base, head, checkout=None, event="pull_request"):
        return selection(trusted_plan(self.repo, event, head, base, checkout or head))

    def test_docs(self):
        base = self.baseline()
        self.write("docs/design/a.md", "# Updated")
        s = self.select(base, self.save("docs"))
        self.assertEqual(s["execution_mode"], "DOCS")
        self.assertEqual(s["policy_base"], base)
        self.assertEqual(s["docs_status"], "success")

    def test_policy_edit_cannot_authorize_skip(self):
        base = self.baseline()
        self.write("tools/ci/scope.py", "raise RuntimeError('candidate classifier must not execute')")
        self.assertEqual(self.select(base, self.save("policy edit"))["execution_mode"], "FULL")

    def test_mixed_and_delivery(self):
        base = self.baseline()
        self.write("docs/design/a.md", "# Revised")
        self.write("docs/release/PLAYER-README.md", "# Package")
        s = self.select(base, self.save("delivery"))
        self.assertEqual(s["execution_mode"], "FULL")
        self.assertTrue(s["delivery_required"])

    def test_package_script_requires_delivery(self):
        base = self.baseline()
        self.write("tools/package-windows.ps1", "# Changed package")
        s = self.select(base, self.save("package script"))
        self.assertEqual(s["execution_mode"], "FULL")
        self.assertTrue(s["delivery_required"])

    def test_missing_and_manual_are_full(self):
        s = self.select(self.base, self.base)
        self.assertEqual(s["execution_mode"], "FULL")
        self.assertTrue(s["delivery_required"])
        s = self.select("", self.base, event="workflow_dispatch")
        self.assertEqual(s["execution_mode"], "FULL")
        self.assertTrue(s["delivery_required"])

    def test_preview_with_extra_code_is_full(self):
        base = self.baseline()
        self.write("docs/design/a.md", "# Revised")
        head = self.save("docs")
        self.git("checkout", "--detach", base)
        self.git("merge", "--no-ff", "--no-commit", head)
        self.write("engine-core/src/Test.java", "class Test { int x; }")
        checkout = self.save("unexpected preview change")
        self.assertEqual(self.select(base, head, checkout)["execution_mode"], "FULL")

    def test_preview_docs(self):
        base = self.baseline()
        self.write("docs/design/a.md", "# Revised")
        head = self.save("docs")
        self.git("checkout", "--detach", base)
        self.git("merge", "--no-ff", "-m", "preview", head)
        self.assertEqual(self.select(base, head, self.git("rev-parse", "HEAD"))["execution_mode"], "DOCS")

    def test_broken_docs_not_a_success(self):
        base = self.baseline()
        self.write("docs/design/a.md", "[broken](missing.md)")
        self.assertEqual(self.select(base, self.save("broken"))["docs_status"], "failure")


class Audit(unittest.TestCase):
    def test_outcome_matrix(self):
        expected = dict(event="pull_request", head="a"*40, base="b"*40, checkout="c"*40)
        s = expected | dict(version=1, mode="DOCS", execution_mode="DOCS",
                            docs_required=True, delivery_required=False, docs_status="success",
                            policy_base=expected["base"], comparison_base=expected["base"])
        args = dict(s=s, expected=expected, plan_result="success", windows_result="skipped",
                    build_checkout="", stages=dict.fromkeys(STAGES, ""), desktop="", delivery="")
        def verify(**changes):
            return audit(**(args | changes))["success"]
        self.assertTrue(verify())
        for change in (dict(plan_result="failure"), dict(windows_result="success"),
                       dict(windows_result="cancelled"), dict(s=s | {"docs_status": "failure"}),
                       dict(s=s | {"policy_base": None}), dict(s=s | {"delivery_required": True}),
                       dict(s=s | {"head": "d"*40}), dict(s={}), dict(desktop="PASS"),
                       dict(stages={}), dict(delivery="success")):
            with self.subTest(change=change):
                self.assertFalse(verify(**change))
        args.update(s=s | dict(mode="FULL", execution_mode="FULL"), windows_result="success",
                    build_checkout=expected["checkout"], stages=dict.fromkeys(STAGES, "success"),
                    desktop="BLOCKED_ENVIRONMENT", delivery="skipped")
        self.assertTrue(verify())
        self.assertTrue(verify(desktop="PASS"))
        for change in (dict(windows_result="skipped"), dict(stages=dict.fromkeys(STAGES, "skipped")),
                       dict(build_checkout=""), dict(desktop=""), dict(delivery=""),
                       dict(s=args["s"] | {"delivery_required": True})):
            with self.subTest(change=change):
                self.assertFalse(verify(**change))
        self.assertTrue(verify(s=args["s"] | {"delivery_required": True}, delivery="success"))
