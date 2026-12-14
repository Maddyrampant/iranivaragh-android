import os
import pathlib
import subprocess
import tempfile
import unittest


SCRIPT = pathlib.Path(__file__).with_name("ci-gradle-bootstrap-retry.sh")
RATE_LIMIT = "Could not GET 'https://repo.maven.apache.org/maven2/org/example/1/test.jar'. Received status code 429 from server: Too Many Requests"
MISSING = "could not resolve plugin artifact 'org.jetbrains.kotlin.plugin.compose:official-marker:2.4.21'"


class GradleBootstrapRetryTest(unittest.TestCase):
    def run_scenario(self, mode):
        with tempfile.TemporaryDirectory() as directory:
            temp = pathlib.Path(directory)
            stage = temp / "gradle"
            stage.write_text(
                "#!/usr/bin/env bash\n"
                "printf '%s\\n' \"$*\" >> \"$CALLS\"\n"
                "count=$(wc -l < \"$CALLS\")\n"
                "case \"$SCENARIO\" in\n"
                "  fail-test) echo '> Task :app:testDebugUnitTest FAILED'; echo \"$MISSING\"; exit 7 ;;\n"
                "  maven-recovered) if [ \"$count\" -eq 1 ]; then echo \"$RATE_LIMIT\"; exit 17; fi ;;\n"
                "  maven-during-task) echo '> Task :app:connectedDebugAndroidTest FAILED'; echo \"$RATE_LIMIT\"; exit 19 ;;\n"
                "  fake-maven) echo \"${RATE_LIMIT/repo.maven.apache.org/example.test}\"; exit 23 ;;\n"
                "  other) echo 'could not resolve plugin artifact other.group'; exit 11 ;;\n"
                "  failed-bootstrap) echo \"$MISSING\"; exit 13 ;;\n"
                "  recovered) if [ \"$count\" -eq 1 ]; then echo \"$MISSING\"; exit 9; fi ;;\n"
                "esac\n"
                "echo success; exit 0\n"
            )
            stage.chmod(0o700)
            sleep = temp / "sleep"
            sleep.write_text("#!/usr/bin/env bash\nexit 0\n")
            sleep.chmod(0o700)
            calls = temp / "calls"
            env = dict(os.environ, PATH=f"{temp}:{os.environ['PATH']}", CALLS=str(calls), SCENARIO=mode, MISSING=MISSING, RATE_LIMIT=RATE_LIMIT)
            result = subprocess.run(
                ["bash", str(SCRIPT.resolve()), str(stage), "--no-daemon", "testDebugUnitTest", "lintDebug", "assembleDebug"],
                env=env, capture_output=True, text=True, timeout=10,
            )
            return result, calls.read_text().splitlines()

    def test_exact_bootstrap_error_repeats_identical_tasks(self):
        result, calls = self.run_scenario("recovered")
        self.assertEqual(result.returncode, 0)
        self.assertEqual(calls, [
            "--no-daemon testDebugUnitTest lintDebug assembleDebug",
            "--no-daemon testDebugUnitTest lintDebug assembleDebug --refresh-dependencies",
        ])

    def test_maven_rate_limit_repeats_identical_tasks_without_refresh(self):
        result, calls = self.run_scenario("maven-recovered")
        self.assertEqual(result.returncode, 0)
        self.assertEqual(calls, ["--no-daemon testDebugUnitTest lintDebug assembleDebug"] * 2)

    def test_rate_limit_after_starting_tasks_is_not_retried(self):
        result, calls = self.run_scenario("maven-during-task")
        self.assertEqual(result.returncode, 19)
        self.assertEqual(len(calls), 1)

    def test_unrelated_host_does_not_match(self):
        result, calls = self.run_scenario("fake-maven")
        self.assertEqual(result.returncode, 23)
        self.assertEqual(len(calls), 1)

    def test_test_failure_never_retries(self):
        result, calls = self.run_scenario("fail-test")
        self.assertEqual(result.returncode, 7)
        self.assertEqual(len(calls), 1)

    def test_other_repository_failure_never_retries(self):
        result, calls = self.run_scenario("other")
        self.assertEqual(result.returncode, 11)
        self.assertEqual(len(calls), 1)

    def test_persistent_marker_failure_is_still_red(self):
        result, calls = self.run_scenario("failed-bootstrap")
        self.assertEqual(result.returncode, 13)
        self.assertEqual(len(calls), 3)


if __name__ == "__main__":
    unittest.main()
