"""F21.05: validate the synthetic HP scan and keep real M0 observations separate."""
import argparse
import csv
import hashlib
import itertools
from pathlib import Path
import xml.etree.ElementTree as ET
from zipfile import ZipFile


def require(ok, message):
    if not ok:
        raise ValueError(message)


def read(z, name, marker):
    member, = [f for f in z.namelist() if f.endswith(".gdx." + name + ".xml")]
    suite = ET.fromstring(z.read(member))
    require(all(suite.get(k) == "0" for k in ("failures", "errors", "skipped")), name)
    lines = suite.findtext("system-out").splitlines()
    return list(csv.DictReader(lines[lines.index(marker) + 1:]))


def validate(rows, windows, expected, boss=False):
    points = []
    for row in rows:
        key = row["encounter"], int(row["level"]), row["gear"], row["mode"]
        if boss:
            key += (int(row["attack"]),)
        require(key in expected, "unexpected or repeated input")
        expected.remove(key)
        lo, hi, anchor = windows[key[0]]
        require((lo, hi, anchor) == tuple(int(row[k]) for k in ("low", "high", "sourceHP")), "window")
        trace = row["trace"].split(";")
        require(len(trace) == 200, "missing HP")
        require(trace[anchor - 1] == row["end"][0] + row["rounds"], "anchor mismatch")
        hits = []
        for hp, token in enumerate(trace, 1):
            end = {"V": "VICTORY", "D": "DEFEAT", "T": "TIMEOUT"}[token[0]]
            turns = int(token[1:])
            require(1 <= turns <= 128 and (end != "TIMEOUT" or turns == 128), "rounds")
            inside = end == "VICTORY" and lo <= turns <= hi
            if inside:
                hits.append(hp)
            points.append(dict(encounter=key[0], level=key[1], gear=key[2], mode=key[3],
                               hp=hp, end=end, rounds=turns, inWindow=int(inside)))
            if boss:
                points[-1]["attack"] = key[4]
        for code, col in zip("VDT", ("wins", "defeats", "timeouts")):
            require(sum(t.startswith(code) for t in trace) == int(row[col]), col)
        first, last = int(row["firstHP"]), int(row["lastHP"])
        require(len(hits) == int(row["inWindow"]) and
                (hits == list(range(first, last + 1)) if hits else first == last == 0), "interval")
    require(not expected, "incomplete grid")
    return points


def export(archive, output, boss=False):
    with ZipFile(archive) as z:
        rows = read(z, "BattleTempoTest", "F21_TEMPO synthetic rows=120 battles=24000")
        observations = read(z, "DamagePairTest", "F21_PAIRS traceEqual=480 rows=2880")
    windows = {"ambush": (2, 3, 23), "cellar_guard": (4, 6, 38), "boss": (7, 10, 100)}
    modes = ("BASIC", "TACTICAL", "SLASH_ONLY", "WIND_ONLY")
    gears = ("NONE", "SWORD", "COAT", "BOTH")
    expected = {(e, level, gear, mode) for e, level, gear, mode in
                itertools.product(windows, (1, 2, 3), gears, modes) if level > 1 or mode in modes[:2]}
    points = validate(rows, windows, expected)
    extra = []
    if boss:
        with ZipFile(archive) as z:
            controls = read(z, "BossTempoTest", "F21_BOSS synthetic rows=120 battles=24000")
        expected = set(itertools.product(("boss",), (1, 2, 3), gears, modes[:2], (8, 10, 12, 14, 16)))
        grid = validate(controls, windows, expected, boss=True)
        baseline = [r for r in rows if r["encounter"] == "boss" and r["mode"] in modes[:2]]
        original = [{k: v for k, v in r.items() if k != "attack"} for r in controls if r["attack"] == "16"]
        require(original == baseline, "authored attack control differs")
        for row in controls:
            del row["trace"]
        extra = [("boss-windows.csv", controls), ("boss-scan.csv", grid)]
    for row in rows:
        del row["trace"]
    real = [r for r in observations if r["model"] == "M0"]
    ids = {r["inputId"] for r in real}
    require(len(real) == 480 and len(ids) == 5, "route coverage")
    selected = {k: min(r["scenario"] for r in real if r["inputId"] == k) for k in ids}
    unique = [r for r in real if r["scenario"] == selected[r["inputId"]]]
    require(len(unique) == 200 and {(r["inputId"], r["policy"], int(r["seed"])) for r in unique}
            == set(itertools.product(ids, ("BASIC_V1", "TACTICAL_V1"), range(20))), "seed pairs")
    output.mkdir(parents=True, exist_ok=False)
    for filename, data in (("windows.csv", rows), ("scan.csv", points), ("routes-m0.csv", unique), *extra):
        path = output / filename
        with path.open("w", encoding="utf-8", newline="") as stream:
            writer = csv.DictWriter(stream, fieldnames=list(data[0]), lineterminator="\n")
            writer.writeheader()
            writer.writerows(data)
        print(filename, len(data), hashlib.sha256(path.read_bytes()).hexdigest())


if __name__ == "__main__":
    parser = argparse.ArgumentParser()
    parser.add_argument("archive", type=Path)
    parser.add_argument("output", type=Path)
    parser.add_argument("--boss", action="store_true", help="require the F21.05B attack sweep")
    args = parser.parse_args()
    export(args.archive, args.output, args.boss)
