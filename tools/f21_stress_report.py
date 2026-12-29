"""Export and cross-check F21.04 synthetic duels from the GitHub test-reports ZIP."""
import argparse
import csv
import hashlib
from itertools import product
from pathlib import Path
import xml.etree.ElementTree as ET
from zipfile import ZipFile

MODELS = ("M0", "M1_HALF_D", "M2_K7", "M2_K14", "M3", "M4_M150_SUB")
POLICIES = ("BASIC_V1", "TACTICAL_V1")
GEAR = ("NONE", "SWORD", "COAT", "BOTH")
DEFENSE = (3, 10, 14, 20, 30)


def require(ok, message):
    if not ok:
        raise ValueError(message)


def export(archive, destination):
    with ZipFile(archive) as z:
        name, = [f for f in z.namelist() if f.endswith(".gdx.DamageStressTest.xml")]
        suite = ET.fromstring(z.read(name))
        extra = [f for f in z.namelist() if f.endswith(".gdx.DamageHorizonTest.xml")]
        horizon = ET.fromstring(z.read(extra[0])) if len(extra) == 1 else None
        require(len(extra) <= 1, "duplicate horizon suite")
    require(all(suite.get(k) == "0" for k in ("failures", "errors", "skipped")), "failed suite")
    lines = suite.findtext("system-out").splitlines()
    start = lines.index("F21_STRESS synthetic traceEqual=960 rows=5760") + 1
    rows = list(csv.DictReader(lines[start:]))
    expected = {(model, policy, level, gear, mp, a, d)
                for model, policy, level, gear, a, d in product(
                    MODELS, POLICIES, (1, 2, 3), GEAR, (6, 12), DEFENSE)
                for mp in (0, 2, 3, (12, 14, 18)[level - 1])}
    index = {}
    for r in rows:
        key = (r["model"], r["policy"], int(r["level"]), r["gear"], int(r["startMP"]),
               int(r["enemyAttack"]), int(r["enemyDefense"]))
        index[key] = r
        require(r["seed"] == "0" and r["items"] == "0", "unexpected seed or item")
        require(r["end"] in ("VICTORY", "DEFEAT", "TIMEOUT"), "unexpected outcome")
        require(1 <= int(r["rounds"]) <= 32 and (r["end"] != "TIMEOUT" or r["rounds"] == "32"), "rounds")
        require(int(r["startMP"]) == int(r["mp"]) + int(r["skillMP"]), "MP accounting")
        require(int(r["theoretical"]) >= int(r["loss"]) and int(r["hits"]) >= int(r["floor"]), "damage")
    require(len(rows) == 5760 and index.keys() == expected, "incomplete or duplicate grid")
    for (m, policy, level, gear, mp, a, d), r in index.items():
        base = index["M0", policy, level, gear, mp, a, d]
        require(r["scenario"] == base["scenario"] and r["inputId"] == base["inputId"], "pair mismatch")
        r["m0End"] = base["end"]
        r["deltaRounds"] = int(r["rounds"]) - int(base["rounds"])
        if policy == "BASIC_V1" or mp <= 2:
            zero = index[m, policy, level, gear, 0, a, d]
            require(all(r[k] == zero[k] for k in ("end", "rounds", "hp", "loss", "hits", "floor")),
                    "unusable MP affected outcome")
    summary = []
    for model, policy in product(MODELS, POLICIES):
        batch = [r for r in rows if r["model"] == model and r["policy"] == policy]
        summary.append(dict(model=model, policy=policy, samples=len(batch),
                            wins=sum(r["end"] == "VICTORY" for r in batch),
                            defeats=sum(r["end"] == "DEFEAT" for r in batch),
                            timeouts=sum(r["end"] == "TIMEOUT" for r in batch),
                            gained=sum(r["end"] == "VICTORY" and r["m0End"] != "VICTORY" for r in batch),
                            lost=sum(r["end"] != "VICTORY" and r["m0End"] == "VICTORY" for r in batch),
                            floor=sum(int(r["floor"]) for r in batch),
                            hits=sum(int(r["hits"]) for r in batch)))
    outputs = [("duels.csv", rows), ("summary.csv", summary)]
    if horizon is not None:
        require(all(horizon.get(k) == "0" for k in ("failures", "errors", "skipped")), "failed horizon")
        trace = horizon.findtext("system-out").splitlines()
        extended = list(csv.DictReader(trace[trace.index("F21_HORIZON prefixEqual=189 limit=128") + 1:]))
        def identity(row):
            return row["scenario"], row["policy"], row["seed"], row["model"], row["inputId"]
        pending = {identity(r) for r in rows if r["end"] == "TIMEOUT"}
        lookup = {identity(r): r for r in extended}
        require(len(extended) == len(pending) == 189 and lookup.keys() == pending, "horizon mismatch")
        for r in extended:
            require(r["model"] == "M0" and 32 < int(r["rounds"]) <= 128 and
                    r["end"] in ("VICTORY", "DEFEAT", "TIMEOUT") and
                    (r["end"] != "TIMEOUT" or r["rounds"] == "128"), "invalid extension")
        adjusted = []
        for key, r in index.items():
            base = index[("M0", *key[1:])]
            end = lookup.get(identity(r), r)
            ref = lookup.get(identity(base), base)
            adjusted.append(dict(scenario=r["scenario"], policy=r["policy"], seed=r["seed"],
                                 model=r["model"], end32=r["end"], end128=end["end"],
                                 rounds128=end["rounds"], m0End128=ref["end"],
                                 deltaRounds128=int(end["rounds"]) - int(ref["rounds"])))
        outputs.extend([("extended.csv", extended), ("paired128.csv", adjusted)])
    destination.mkdir(parents=True, exist_ok=False)
    for filename, data in outputs:
        path = destination / filename
        with path.open("w", encoding="utf-8", newline="") as stream:
            writer = csv.DictWriter(stream, fieldnames=list(data[0]), lineterminator="\n")
            writer.writeheader()
            writer.writerows(data)
        print(filename, len(data), hashlib.sha256(path.read_bytes()).hexdigest())


if __name__ == "__main__":
    parser = argparse.ArgumentParser()
    parser.add_argument("archive", type=Path)
    parser.add_argument("destination", type=Path)
    args = parser.parse_args()
    export(args.archive, args.destination)
