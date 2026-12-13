#!/usr/bin/env python3
"""Fill the generated part of docs/testing/test-report.md from the latest backend test run.

Usage (from the repository root, after the backend tests ran):

    cd backend && ./mvnw clean test && cd ..
    python3 docs/testing/update_test_report.py

Reads:
  backend/target/surefire-reports/TEST-*.xml   results of the last `mvn test`
  backend/src/test/java/**/*.java              to find which test belongs to which TC

A test belongs to a test case if its @DisplayName starts with "TC-07" (or contains "TC-07:"),
or its method name starts with "tc07_". Only the text between the two markers in the
report is replaced; everything else in the report is written by hand.
Standard library only, so it runs anywhere Python 3.9+ is installed.
"""

from __future__ import annotations

import re
import subprocess
import sys
import xml.etree.ElementTree as ET
from collections import defaultdict
from datetime import datetime, timezone
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
REPORTS = ROOT / "backend" / "target" / "surefire-reports"
TEST_SOURCES = ROOT / "backend" / "src" / "test" / "java"
REPORT = ROOT / "docs" / "testing" / "test-report.md"
START = "<!-- generated:start -->"
END = "<!-- generated:end -->"

# Owner of each top-level package, for the per-module table.
OWNERS = {
    "assessment": "Doğukan",
    "search": "Doğukan",
    "dev": "Doğukan",
    "evaluation": "Ali",
    "criteria": "Yaman",
    "document": "Tunahan",
    "notification": "Tunahan",
    "organization": "Berivan",
    "auth": "Berivan",
    "shared": "shared",
}

TC_PATTERN = re.compile(r"\bTC-(\d{2})\b")
METHOD_TC_PATTERN = re.compile(r"^tc(\d{2})_")


def test_case_ids_by_method() -> dict[tuple[str, str], set[str]]:
    """(class simple name, method name) -> {"TC-12", ...}, read from @DisplayName and method names."""
    result: dict[tuple[str, str], set[str]] = defaultdict(set)
    for path in TEST_SOURCES.rglob("*.java"):
        lines = path.read_text(encoding="utf-8").splitlines()
        pending: set[str] = set()
        for line in lines:
            if re.search(r"\b(class|record|interface)\s+\w+", line):
                pending = set()           # a class-level @DisplayName belongs to no method
                continue
            display = re.search(r'@DisplayName\("(.*)"\)', line)
            if display:
                pending |= {f"TC-{n}" for n in TC_PATTERN.findall(display.group(1))}
                continue
            method = re.search(r"\bvoid\s+(\w+)\s*\(", line)
            if method:
                name = method.group(1)
                ids = set(pending)
                tc = METHOD_TC_PATTERN.match(name)
                if tc:
                    ids.add(f"TC-{tc.group(1)}")
                if ids:
                    result[(path.stem, name)] |= ids
                pending = set()
    return result


def read_results():
    """One dict per test method (parameterized runs are merged), in file order."""
    if not REPORTS.is_dir():
        sys.exit(f"No test results in {REPORTS}. Run `./mvnw test` in backend/ first.")
    methods: dict[tuple[str, str], dict] = {}
    for xml_file in sorted(REPORTS.glob("TEST-*.xml")):
        for case in ET.parse(xml_file).getroot().iter("testcase"):
            full_class = case.get("classname", "")
            method = case.get("name", "").split("(")[0].split("[")[0]
            key = (full_class, method)
            entry = methods.setdefault(key, {"class": full_class, "method": method, "runs": 0,
                                             "failed": 0, "skipped": 0, "time": 0.0})
            entry["runs"] += 1
            entry["time"] += float(case.get("time") or 0)
            if case.find("failure") is not None or case.find("error") is not None:
                entry["failed"] += 1
            elif case.find("skipped") is not None:
                entry["skipped"] += 1
    return list(methods.values())


def status(entry) -> str:
    if entry["failed"]:
        return "❌ failed"
    if entry["skipped"] == entry["runs"]:
        return "⏭ skipped"
    return "✅ passed"


def module_of(full_class: str) -> str:
    parts = full_class.split(".")
    return parts[2] if len(parts) > 3 and parts[:2] == ["com", "localready"] else "app"


def git_commit() -> str:
    try:
        return subprocess.run(["git", "rev-parse", "--short", "HEAD"], cwd=ROOT,
                              capture_output=True, text=True, check=True).stdout.strip()
    except (OSError, subprocess.CalledProcessError):
        return "unknown"


def build_block(results, tc_map) -> str:
    total_runs = sum(e["runs"] for e in results)
    failed = sum(e["failed"] for e in results)
    skipped = sum(e["skipped"] for e in results)
    when = datetime.now(timezone.utc).strftime("%d/%m/%Y %H:%M UTC")

    out = [
        START,
        "",
        f"**Last run:** {when} · commit `{git_commit()}` · "
        f"**{total_runs} test runs, {total_runs - failed - skipped} passed, {failed} failed, {skipped} skipped**",
        "",
        "### Test case results",
        "",
        "| Test case | Automated by | Result |",
        "|---|---|---|",
    ]

    by_tc: dict[str, list] = defaultdict(list)
    for entry in results:
        simple = entry["class"].rsplit(".", 1)[-1]
        for tc in tc_map.get((simple, entry["method"]), ()):
            by_tc[tc].append(entry)
    for n in range(1, 21):
        tc = f"TC-{n:02d}"
        entries = by_tc.get(tc, [])
        if not entries:
            out.append(f"| {tc} | — | ⬜ not automated yet |")
            continue
        tests = "<br>".join(f"`{e['class'].rsplit('.', 1)[-1]}.{e['method']}`" for e in entries)
        result = "❌ failed" if any(e["failed"] for e in entries) else "✅ passed"
        out.append(f"| {tc} | {tests} | {result} |")

    out += ["", "### All tests by module", "",
            "| Module | Owner | Test class | Methods | Runs | Result |", "|---|---|---|---|---|---|"]
    by_class: dict[str, list] = defaultdict(list)
    for entry in results:
        by_class[entry["class"]].append(entry)
    for full_class in sorted(by_class, key=lambda c: (module_of(c), c)):
        entries = by_class[full_class]
        module = module_of(full_class)
        runs = sum(e["runs"] for e in entries)
        bad = sum(e["failed"] for e in entries)
        out.append(f"| {module} | {OWNERS.get(module, '—')} | `{full_class.rsplit('.', 1)[-1]}` | "
                   f"{len(entries)} | {runs} | {'❌ ' + str(bad) + ' failed' if bad else '✅ passed'} |")

    failures = [e for e in results if e["failed"]]
    if failures:
        out += ["", "### Failing tests", ""]
        out += [f"- `{e['class']}.{e['method']}`" for e in failures]

    out += ["", END]
    return "\n".join(out)


def drop_stale(results):
    """Results of test classes that no longer exist in the sources come from an old build."""
    existing = {p.stem for p in TEST_SOURCES.rglob("*.java")}
    stale = sorted({e["class"] for e in results if e["class"].rsplit(".", 1)[-1] not in existing})
    if stale:
        print("Warning: ignoring results of classes with no source (old build output); "
              "run `./mvnw clean test` next time:", file=sys.stderr)
        for name in stale:
            print(f"  {name}", file=sys.stderr)
    return [e for e in results if e["class"] not in stale]


def main() -> None:
    report = REPORT.read_text(encoding="utf-8")
    if START not in report or END not in report:
        sys.exit(f"Markers {START} / {END} not found in {REPORT}")
    block = build_block(drop_stale(read_results()), test_case_ids_by_method())
    before, rest = report.split(START, 1)
    after = rest.split(END, 1)[1]
    REPORT.write_text(before + block + after, encoding="utf-8")
    print(f"Updated {REPORT.relative_to(ROOT)}")


if __name__ == "__main__":
    main()
