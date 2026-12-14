#!/usr/bin/env python3
"""Fail-closed, read-only Android CI checks. No devices or network required here."""
import argparse
from pathlib import Path
import re
import subprocess
from xml.etree import ElementTree
from zipfile import ZipFile


ROOT = Path(".")
PRODUCTION = 'API_BASE_URL = "https://iraniyaragh.com/api/v1/"'


def require(condition, message):
    if not condition:
        raise SystemExit(message)


def verify_reports(paths, required_cases=()):
    paths = sorted(paths)
    require(paths, "No test XML files")
    tests, failures, errors, skipped, cases = 0, 0, 0, 0, set()
    for path in paths:
        root = ElementTree.parse(path).getroot()
        suites = [root] if root.tag == "testsuite" else list(root.findall(".//testsuite"))
        require(suites, f"{path}: missing test suite")
        for suite in suites:
            tests += int(suite.get("tests", 0))
            failures += int(suite.get("failures", 0))
            errors += int(suite.get("errors", 0))
            skipped += int(suite.get("skipped", 0))
            for case in suite.findall("testcase"):
                name = case.get("name", "")
                cases.add(name)
                require(not any(case.find(tag) is not None for tag in ("failure", "error", "skipped")),
                        f"{path}: did not pass: {name}")
    require(tests > 0 and not (failures or errors or skipped), "Tests missing, failed, errored or skipped")
    for needle in required_cases:
        require(any(needle in case for case in cases), f"Required test absent: {needle}")
    print(f"Verified {tests} tests in {len(paths)} reports (0 failures, errors or skips)")
    return tests


def checked(*args):
    return subprocess.check_output(args, text=True, stderr=subprocess.STDOUT)


def single(paths, family):
    matches = sorted(paths)
    require(len(matches) == 1, f"Expected exactly one {family}, got {len(matches)}")
    return matches[0]


def verify_release(root=ROOT):
    import json
    from os import environ

    sdk_path = environ.get("ANDROID_HOME") or environ.get("ANDROID_SDK_ROOT")
    require(sdk_path, "SDK path was not supplied")
    tools = Path(sdk_path) / "build-tools/37.0.0"
    apk = single(root.glob("app/build/outputs/apk/release/*-unsigned.apk"), "unsigned APK")
    aab = single(root.glob("app/build/outputs/bundle/release/*.aab"), "AAB")
    config = single(root.glob("app/build/generated/**/release/**/BuildConfig.java"), "release BuildConfig")
    values = config.read_text()
    require(PRODUCTION in values and "10.0.2.2" not in values, "Release API is not the fixed HTTPS origin")
    contract = json.loads((root / "../../apps/api/openapi.json").read_text())
    if "NATIVE_CUSTOMER_AUTH = true" in values:
        paths = contract["paths"]
        require(all(p in paths for p in ("/auth/native/refresh", "/auth/native/logout"))
                and "CUSTOMER_NATIVE_ANDROID" in json.dumps(contract), "Native login enabled without its API contract")
    else:
        require("NATIVE_CUSTOMER_AUTH = false" in values, "Native auth gate not present")

    for path in (apk, aab):
        with ZipFile(path) as archive:
            require(archive.testzip() is None, f"Corrupt archive: {path.name}")
            require(not any(re.match(r"^META-INF/[^/]+\.(?:SF|RSA|DSA|EC)$", name, re.I)
                            for name in archive.namelist()), f"CI artifact unexpectedly signed: {path.name}")
    verified = subprocess.run([tools / "apksigner", "verify", apk], capture_output=True, text=True, check=False)
    require(verified.returncode != 0, "PR CI must not produce signed APKs")
    manifest = checked(tools / "aapt2", "dump", "xmltree", "--file", "AndroidManifest.xml", apk)
    require('package="ir.iraniyaragh.app"' in manifest, "Wrong application ID")
    require(re.search(r"android:allowBackup[^\n]*=false", manifest), "Release backup not disabled")
    require(re.search(r"android:autoVerify[^\n]*=true", manifest), "App link autoVerify missing")
    require(all(f'"{host}"' in manifest for host in ("iraniyaragh.com", "www.iraniyaragh.com"))
            and '="/payment/"' in manifest and re.search(r'android:scheme[^\n]*="https"', manifest),
            "Expected HTTPS payment link declarations not present")
    require(not re.search(r'android:scheme[^\n]*="http"', manifest), "Insecure App Link scheme")
    require(not re.search(r"android\.permission\.(?:READ|SEND|RECEIVE)_SMS", manifest), "Unexpected SMS permission")
    resources = checked(tools / "aapt2", "dump", "resources", apk)
    hit = re.search(r"xml/network_security_config\n[^\n]*\(file\) (\S+) type=XML", resources)
    require(hit, "Compiled network policy missing")
    network = checked(tools / "aapt2", "dump", "xmltree", "--file", hit.group(1), apk)
    require("cleartextTrafficPermitted=false" in network
            and "cleartextTrafficPermitted=true" not in network
            and 'src="system"' in network and 'src="user"' not in network,
            "Release network policy does not use system CA and HTTPS only")
    (root / "build/ci").mkdir(parents=True, exist_ok=True)
    print("Release artifacts, HTTPS origin, auth gate and compiled manifest verified")


if __name__ == "__main__":
    parser = argparse.ArgumentParser()
    parser.add_argument("stage", choices=("unit", "device", "release"))
    stage = parser.parse_args().stage
    if stage == "unit":
        verify_reports(ROOT.glob("**/build/test-results/testDebugUnitTest/TEST-*.xml"),
                       ("staffMfaAuthenticationLevelIsRejectedForNativeSession",))
    elif stage == "device":
        verify_reports(ROOT.glob("app/build/outputs/androidTest-results/connected/**/TEST-*.xml"),
                       ("themeUsesRtlLayoutDirection", "textRemainsAddressableAtTwoHundredPercentScale"))
    else:
        verify_release()
