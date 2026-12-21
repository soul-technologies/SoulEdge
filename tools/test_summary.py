"""Prints every unit test result, then a total, so the CI log shows the proof."""
import glob
import sys
import xml.etree.ElementTree as ET

total = 0
fails = 0
for path in sorted(glob.glob("app/build/test-results/testDebugUnitTest/*.xml")):
    root = ET.parse(path).getroot()
    for case in root.iter("testcase"):
        total += 1
        bad = list(case.iter("failure")) + list(case.iter("error"))
        if bad:
            fails += 1
            print("FAIL", case.get("classname"), case.get("name"))
            print((bad[0].text or "")[:800])
        else:
            print("PASS", case.get("classname"), case.get("name"))

print()
print(f"{total - fails}/{total} tests passed")
sys.exit(1 if fails else 0)
