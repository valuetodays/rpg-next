"""F21 test-reports ZIP -> deterministic CSV and JSON. Python 3.10+, standard library."""
import argparse
import csv
import hashlib
import itertools
import json
from pathlib import Path
import re
import statistics
import xml.etree.ElementTree as ET
from zipfile import ZipFile

MODELS = ("M0", "M1_HALF_D", "M2_K7", "M2_K14", "M3", "M4_M150_SUB")
POLICIES = ("BASIC_V1", "TACTICAL_V1")
ENDS = ("VICTORY", "DEFEAT", "ESCAPED", "TIMEOUT")


def require(ok, message):
    if not ok:
        raise ValueError(message)


def read_csv(archive, name, header):
    files = [f for f in archive.namelist() if f.endswith(".gdx." + name + ".xml")]
    require(len(files) == 1, name)
    suite = ET.fromstring(archive.read(files[0]))
    require(all(suite.get(k) == "0" for k in ("errors", "failures", "skipped")), name)
    lines = suite.findtext("system-out").splitlines()
    start = next(i for i, row in enumerate(lines) if row.startswith(header))
    data = lines[start:]
    if name == "DamageResearchTest":
        digest = hashlib.sha256(("\n".join(data) + "\n").encode()).hexdigest()
        require(lines[start - 1].endswith("sha256=" + digest), "grid checksum")
    else:
        require(lines[start - 1] == "F21_PAIRS traceEqual=480 rows=2880", "trace gate")
    return list(csv.DictReader(data))


def write_csv(path, rows):
    with path.open("w", encoding="utf-8", newline="") as stream:
        writer = csv.DictWriter(stream, fieldnames=list(rows[0]), lineterminator="\n")
        writer.writeheader()
        writer.writerows(rows)


def summarize(rows):
    def total(field):
        return sum(int(row[field]) for row in rows)
    wins = sorted(int(row["rounds"]) for row in rows if row["end"] == "VICTORY")
    counts = {end: sum(row["end"] == end for row in rows) for end in ENDS}
    require(sum(counts.values()) == len(rows), "unknown terminal state")
    metrics = {k: total(k) for k in ("hp", "mp", "fallen", "items", "hits", "floor",
                                     "theoretical", "loss", "skillMP", "skillLoss", "deltaRounds")}
    return dict(samples=len(rows), **counts, winMin=min(wins) if wins else None,
                winMedian=statistics.median(wins) if wins else None,
                winP95=wins[(95 * len(wins) - 1) // 100] if wins else None,
                winMax=max(wins) if wins else None, **metrics,
                damagePerMP=total("skillLoss") / total("skillMP") if total("skillMP") else None)


def export(archive, output, revision):
    require(re.fullmatch("[0-9a-f]{40}", revision), "expected full source SHA")
    with ZipFile(archive) as z:
        rows = read_csv(z, "DamagePairTest", "scenario,policy,")
        grid = read_csv(z, "DamageResearchTest", "model,A,")
    require(rows and {"inputId", "skillMP", "skillLoss"} <= rows[0].keys(),
            "F21.03 enhanced sample columns required")
    indexed = {(r["scenario"], r["policy"], int(r["seed"]), r["model"]): r for r in rows}
    scenarios = sorted({k[0] for k in indexed})
    require(len(scenarios) == 12 and len(rows) == 2880 and set(indexed) ==
            set(itertools.product(scenarios, POLICIES, range(20), MODELS)), "incomplete pairs")
    groups = {}
    for (scenario, policy, seed, model), row in indexed.items():
        base = indexed[scenario, policy, seed, "M0"]
        group = groups.setdefault(scenario, row["inputId"])
        require(row["inputId"] == group, "input mismatch")
        require(1 <= int(row["rounds"]) <= 128 and int(row["floor"]) <= int(row["hits"])
                and int(row["loss"]) <= int(row["theoretical"]), "invalid totals")
        for field in ("rounds", "hp", "mp", "fallen", "items"):
            row["delta" + field.capitalize()] = int(row[field]) - int(base[field])
        row["changedEnd"] = int(row["end"] != base["end"])
    curves = {(r["model"], int(r["A"]), int(r["P"]), int(r["D"]), int(r["HP"]), r["guard"]): r for r in grid}
    require(len(grid) == 3840 and set(curves) == set(itertools.product(MODELS, (5, 8, 10, 14, 16),
            (0, 6, 7, 12), (1, 2, 3, 4, 5, 6, 10, 16), (4, 48), ("false", "true"))), "incomplete grid")
    for (_, *key), r in curves.items():
        r["deltaM0"] = int(r["theoretical"]) - int(curves[("M0", *key)]["theoretical"])
    unique = sorted({g: s for s, g in sorted(groups.items(), reverse=True)}.values())
    results = []
    for scope, selection in [("routes", scenarios), ("uniqueInputs", unique)]:
        for model, policy in itertools.product(MODELS, POLICIES):
            batch = [indexed[s, policy, seed, model] for s in selection for seed in range(20)]
            results.append(dict(scope=scope, model=model, policy=policy, **summarize(batch)))
    output.mkdir(parents=True, exist_ok=False)
    write_csv(output / "samples.csv", rows)
    write_csv(output / "curves.csv", grid)
    write_csv(output / "summary.csv", results)
    meta = dict(source=revision, content="chapter-01-classified-v22", maxRounds=128, seeds=[0, 19],
                groups=groups, representatives=unique, summary=results,
                sha256={f.name: hashlib.sha256(f.read_bytes()).hexdigest() for f in sorted(output.glob("*.csv"))})
    (output / "report.json").write_text(json.dumps(meta, indent=2, sort_keys=True) + "\n",
                                        encoding="utf-8", newline="\n")
    print(len(rows), "samples", len(unique), "distinct inputs", meta["sha256"])


if __name__ == "__main__":
    parser = argparse.ArgumentParser()
    parser.add_argument("archive", type=Path)
    parser.add_argument("output", type=Path)
    parser.add_argument("revision")
    args = parser.parse_args()
    export(args.archive, args.output, args.revision)
