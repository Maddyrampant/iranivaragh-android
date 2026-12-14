import os
import pathlib
import subprocess
import tempfile
import unittest


SCRIPT = pathlib.Path(__file__).with_name("ci-android-sdk.sh")


class AndroidSdkRetryTest(unittest.TestCase):
    def run_scenario(self, mode):
        with tempfile.TemporaryDirectory() as directory:
            temp = pathlib.Path(directory)
            stage = temp / "cmdline-tools/latest/bin/sdkmanager"
            stage.parent.mkdir(parents=True)
            stage.write_text(
                "#!/usr/bin/env bash\n"
                "if [[ \"$*\" == *--licenses ]]; then read -r answer; exit 0; fi\n"
                "printf '%s\\n' \"$*\" >> \"$CALLS\"\n"
                "count=$(wc -l < \"$CALLS\")\n"
                "if [ \"$SCENARIO\" = unrelated ]; then echo 'Invalid SDK package'; exit 21; fi\n"
                "if [ \"$SCENARIO\" = persistent ] || [ \"$count\" -eq 1 ]; then\n"
                "  echo 'Warning: An error occurred while preparing SDK package Android Emulator: Connection timed out.'; exit 22\n"
                "fi\n"
            )
            stage.chmod(0o700)
            sleep = temp / "sleep"
            sleep.write_text("#!/usr/bin/env bash\nexit 0\n")
            sleep.chmod(0o700)
            calls = temp / "calls"
            env = dict(os.environ, PATH=f"{temp}:{os.environ['PATH']}", CALLS=str(calls), SCENARIO=mode, ANDROID_HOME=str(temp))
            result = subprocess.run(["bash", str(SCRIPT.resolve()), "36"], env=env, capture_output=True, text=True, timeout=10)
            return result, calls.read_text().splitlines()

    def test_network_timeout_retries_the_exact_pinned_packages(self):
        result, calls = self.run_scenario("recovered")
        self.assertEqual(result.returncode, 0)
        self.assertEqual(len(calls), 2)
        self.assertEqual(calls[0], calls[1])
        self.assertIn("system-images;android-36;google_apis;x86_64", calls[0])

    def test_persistent_download_failure_stays_red(self):
        result, calls = self.run_scenario("persistent")
        self.assertEqual(result.returncode, 22)
        self.assertEqual(len(calls), 3)

    def test_unrelated_failures_are_not_retried(self):
        result, calls = self.run_scenario("unrelated")
        self.assertEqual(result.returncode, 21)
        self.assertEqual(len(calls), 1)
