"""Small in-memory Gradle report fixtures. No GitHub credentials required."""
import unittest
from io import BytesIO
from zipfile import ZipFile

from f21_baseline import check, digest


class BaselineTest(unittest.TestCase):
    output = "F21_TEST\nheader\nvalue\n"
    expected = {"tests": {"m/T": ["original"]}, "f15": digest("F15a\nF15a\nF15b\n"),
                "experiments": {"m/T": {"rows": 1, "sha256": digest(output)}}}
    case = '<testcase classname="T" name="original"/>'

    def verify(self, cases=case, count=1, output=output, stats="F15b\nF15a\nF15a\n", copies=1):
        data = BytesIO()
        with ZipFile(data, "w") as z:
            for i in range(copies):
                z.writestr(f"m/{i}.xml", f'<testsuite name="T" tests="{count}" failures="0" errors="0" skipped="0">'
                           f'{cases}<system-out>{output}</system-out></testsuite>')
            z.writestr("m/S.xml", '<testsuite name="S" tests="1" failures="0" errors="0" skipped="0">'
                       f'<testcase classname="S" name="stats"/><system-out>{stats}</system-out></testsuite>')
        return check(data, self.expected)

    def test_addition_and_reordered_statistics(self):
        result = self.verify(self.case + self.case.replace("original", "new"), 2)
        self.assertEqual({"m": 3}, result["tests"])

    def test_replacement_at_equal_count(self):
        with self.assertRaisesRegex(ValueError, "missing tests"):
            self.verify(self.case.replace("original", "replacement"))

    def test_duplicate_case_or_suite(self):
        with self.assertRaisesRegex(ValueError, "duplicate test"):
            self.verify(self.case * 2, 2)
        with self.assertRaisesRegex(ValueError, "duplicate suite"):
            self.verify(copies=2)

    def test_inconsistent_counters(self):
        with self.assertRaisesRegex(ValueError, "count"):
            self.verify(count=2)
        for tag in ("failure", "error", "skipped"):
            with self.assertRaisesRegex(ValueError, "failed or skipped"):
                self.verify(self.case.replace("/>", f"><{tag}/></testcase>"))

    def test_statistics_multiplicity(self):
        with self.assertRaisesRegex(ValueError, "F15"):
            self.verify(stats="F15a\nF15b\nF15b\n")

    def test_experiment_change_at_equal_length(self):
        with self.assertRaisesRegex(ValueError, "F21"):
            self.verify(output=self.output.replace("value", "other"))


if __name__ == "__main__":
    unittest.main()
