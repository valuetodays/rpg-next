"""Check a FULL test-reports.zip against the accepted F15/F21 research baseline."""
import argparse
import hashlib
import json
import sys
import time
import xml.etree.ElementTree as ET
from collections import Counter
from datetime import datetime
from pathlib import Path
from zipfile import BadZipFile, ZipFile


def digest(text):
    return hashlib.sha256(text.encode("utf-8")).hexdigest()


def check(archive, baseline):
    """Compare identities, not XML timings, host names or suite order."""
    suites, experiments, stats = {}, {}, []
    counts = Counter()
    with ZipFile(archive) as z:
        for entry in z.infolist():
            if not entry.filename.endswith(".xml"):
                continue
            module = entry.filename.split("/")[0]
            root = ET.fromstring(z.read(entry))
            key = module + "/" + root.attrib["name"]
            if root.tag != "testsuite" or key in suites:
                raise ValueError(f"invalid or duplicate suite {key}")
            cases = root.findall("testcase")
            if len(cases) != int(root.attrib["tests"]) or not cases:
                raise ValueError(f"invalid testcase count {key}")
            if any(int(root.attrib[k]) for k in ("failures", "errors", "skipped")):
                raise ValueError(f"failed or skipped suite {key}")
            names = set()
            for case in cases:
                name = case.attrib["name"]
                if case.attrib["classname"] != root.attrib["name"] or name in names:
                    raise ValueError(f"invalid or duplicate test {key} {name}")
                if any(case.find(tag) is not None for tag in ("failure", "error", "skipped")):
                    raise ValueError(f"failed or skipped test {key} {name}")
                names.add(name)
            suites[key] = names
            counts[module] += len(names)
            outputs = root.findall("system-out")
            if len(outputs) > 1:
                raise ValueError(f"multiple outputs {key}")
            text = (root.findtext("system-out") or "").replace("\r\n", "\n")
            lines = text.splitlines()
            stats.extend(line for line in lines if line.startswith("F15"))
            if key in baseline["experiments"]:
                experiments[key] = {"rows": len(lines) - 2, "sha256": digest(text)}

    for key, required in baseline["tests"].items():
        missing = set(required) - suites.get(key, set())
        if missing:
            raise ValueError(f"missing tests {key} {sorted(missing)}")
    if digest("\n".join(sorted(stats)) + "\n") != baseline["f15"]:
        raise ValueError(f"F15 statistics changed ({len(stats)} lines)")
    for key, expected in baseline["experiments"].items():
        if experiments.get(key) != expected:
            raise ValueError(f"F21 output changed {key} {experiments.get(key)}")
    return {"xml": len(suites), "tests": dict(counts), "f15_lines": len(stats),
            "f21_rows": {k.split(".")[-1]: v["rows"] for k, v in experiments.items()}}


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("archive", type=Path)
    args = parser.parse_args()
    start = time.monotonic()
    print("START", datetime.now().astimezone().isoformat(), flush=True)
    try:
        baseline = json.loads(Path(__file__).with_suffix(".json").read_text(encoding="utf-8"))
        result = check(args.archive, baseline)
        print("PASS", baseline["source"], json.dumps(result, sort_keys=True))
        return 0
    except (ValueError, KeyError, OSError, ET.ParseError, BadZipFile) as exc:
        print("FAIL", exc, file=sys.stderr)
        return 1
    finally:
        print("END", datetime.now().astimezone().isoformat(), f"{time.monotonic() - start:.3f}s")


if __name__ == "__main__":
    sys.exit(main())
