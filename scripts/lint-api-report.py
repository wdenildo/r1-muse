#!/usr/bin/env python3
"""Print the lint issues that break on older Android (API level checks), from a lint XML report.

Phone port: the app declares minSdk 29 (Android 10), but its first device, the Rabbit R1, runs Android 13 or 15.
A call to an API newer than the phone's Android compiles fine and fails only on the phone, so CI lists them.
"""
import sys
import xml.etree.ElementTree as ET

API_CHECKS = {"NewApi", "InlinedApi", "WrongConstant", "MissingPermission", "UnsafeOptInUsageError"}

def main(path: str) -> int:
    try:
        root = ET.parse(path).getroot()
    except (OSError, ET.ParseError) as error:
        print(f"No lint report at {path}: {error}")
        return 0
    found = []
    for issue in root.iter("issue"):
        if issue.get("id") not in API_CHECKS:
            continue
        location = issue.find("location")
        where = f"{location.get('file', '?')}:{location.get('line', '?')}" if location is not None else "?"
        found.append(f"{issue.get('severity')} {issue.get('id')} {where}\n    {issue.get('message')}")
    print(f"{len(found)} API-level issues")
    print("\n".join(found))
    return 0

if __name__ == "__main__":
    sys.exit(main(sys.argv[1] if len(sys.argv) > 1 else "app/build/reports/lint-results-debug.xml"))
