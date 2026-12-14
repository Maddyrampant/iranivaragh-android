import importlib.util
from pathlib import Path
import tempfile
import unittest

spec = importlib.util.spec_from_file_location("ci_audit", Path(__file__).with_name("ci-verify-android.py"))
module = importlib.util.module_from_spec(spec)
assert spec.loader
spec.loader.exec_module(module)


class ReportContract(unittest.TestCase):
    def write(self, folder, count=1, failures=0, skipped=0, bad_node=""):
        path = Path(folder) / "TEST-examples.xml"
        path.write_text(f'<testsuite tests="{count}" failures="{failures}" errors="0" skipped="{skipped}">'
                        f'<testcase name="customerOnly">{bad_node}</testcase></testsuite>')
        return path

    def test_requires_executed_passed_tests(self):
        with tempfile.TemporaryDirectory() as folder:
            self.assertEqual(1, module.verify_reports([self.write(folder)], ["customerOnly"]))
            for config in ({"count": 0}, {"failures": 1}, {"skipped": 1}, {"bad_node": "<skipped/>"}):
                with self.assertRaises(SystemExit):
                    module.verify_reports([self.write(folder, **config)])

    def test_missing_essential_scenario_is_a_failure(self):
        with tempfile.TemporaryDirectory() as folder:
            with self.assertRaises(SystemExit):
                module.verify_reports([self.write(folder)], ["notRun"])
