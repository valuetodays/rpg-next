"""Exercise advisory classification and audit independently of Windows CI."""
import unittest

from scope import STAGES
from shadow import capture, audit
import test_policy


class ShadowRepository(unittest.TestCase):
    setUp = test_policy.Repository.setUp
    git = test_policy.Repository.git
    write = test_policy.Repository.write
    save = test_policy.Repository.save
    # Use real Git history and the existing fixture helpers.
    def test_capture_docs_is_still_full(self):
        self.write("docs/design/a.md", "# Revised")
        head = self.save("docs")
        report = capture(self.repo, "pull_request", head, self.base)
        self.assertEqual(report["plan"]["mode"], "DOCS")
        self.assertEqual(report["plan"]["execution_mode"], "FULL")
        self.assertEqual(report["docs"]["status"], "success")

    def test_docs_failure_is_visible(self):
        self.write("docs/design/a.md", "[broken](missing.md)")
        report = capture(self.repo, "pull_request", self.save("broken"), self.base)
        self.assertEqual(report["docs"]["status"], "failure")
        self.assertEqual(report["plan"]["execution_mode"], "FULL")

    def test_missing_comparison_is_visible(self):
        report = capture(self.repo, "pull_request", self.base, "0" * 40)
        self.assertEqual(report["docs"]["status"], "unavailable")
        self.assertEqual(report["plan"]["execution_mode"], "FULL")


class Audit(unittest.TestCase):
    def test_truth_table(self):
        s = dict(version=1, event="pull_request", base="c"*40, head="a"*40, checkout="b"*40, mode="DOCS",
                 execution_mode="FULL", docs_status="failure")
        stages = dict.fromkeys(STAGES, "success")
        def verify(**changes):
            args = dict(selection=s, expected_head=s["head"], expected_checkout=s["checkout"],
                        build_checkout=s["checkout"], plan_result="success", build_result="success",
                        stages=stages, desktop="PASS", expected_event=s["event"], expected_base=s["base"])
            return audit(**(args | changes))["success"]
        self.assertTrue(verify())
        self.assertTrue(verify(desktop="BLOCKED_ENVIRONMENT"))
        for change in (dict(plan_result="failure"), dict(build_result="cancelled"),
                       dict(build_checkout="c"*40), dict(desktop=""),
                       dict(selection={}), dict(selection=s | {"execution_mode": "DOCS"}),
                       dict(stages=stages | {"03-content-update": "skipped"}),
                       dict(stages={}), dict(expected_head="c"*40), dict(expected_base="d"*40),
                       dict(expected_event="push")):
            with self.subTest(change=change):
                self.assertFalse(verify(**change))


if __name__ == "__main__":
    unittest.main()
