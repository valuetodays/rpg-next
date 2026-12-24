"""CI-03 advisory scope policy. No third-party dependencies."""
import argparse
import json
import re
import subprocess
from pathlib import Path

VERSION = 1
STAGES = ("01-build-test", "02-install-dist", "03-content-update",
          "04-native-e05", "05-desktop")
SHA = re.compile(r"[0-9a-f]{40}")
ROOT_DOCS = {"README.md", "AGENTS.md", "CHANGELOG.md", "docs/PROGRESS.md"}
DELIVERY = {"docs/release/PLAYER-README.md", "ASSET-LICENSES.md"}


def git(repo, *args):
    return subprocess.check_output(["git", "-C", str(repo), *args],
                                   stderr=subprocess.PIPE)


def commit(repo, sha):
    if not isinstance(sha, str) or not SHA.fullmatch(sha) or sha == "0" * 40:
        raise ValueError("invalid commit")
    git(repo, "cat-file", "-e", sha + "^{commit}")
    if git(repo, "rev-parse", sha + "^{commit}").decode().strip() != sha:
        raise ValueError("not a commit SHA")
    return sha


def safe_path(path):
    return (bool(path) and not any(c in path for c in '\\:*?"<>|')
            and not any(ord(c) < 32 or ord(c) == 127 for c in path)
            and all(p and not p.startswith(".") and not p.endswith((" ", "."))
                    for p in path.split("/")))


def doc_path(path):
    return (safe_path(path) and (path in ROOT_DOCS or
            (path.startswith(("docs/design/", "docs/research/"))
             and path.endswith(".md") and len(path.rsplit("/", 1)[-1]) > 3)))


def raw_diff(repo, base, head):
    raw = git(repo, "diff", "--raw", "-z", "--no-renames", "--no-ext-diff",
              "--no-textconv", "--abbrev=40", base, head, "--")
    if not raw:
        return []
    parts = raw.split(b"\0")
    if parts[-1] != b"" or (len(parts) - 1) % 2:
        raise ValueError("incomplete diff")
    changes = []
    for metadata, path in zip(parts[:-1:2], parts[1:-1:2]):
        fields = metadata.decode("ascii").split()
        if len(fields) != 5 or not re.fullmatch(r":[0-7]{6}", fields[0]):
            raise ValueError("invalid raw metadata")
        old, new, a, b, status = fields
        if (not re.fullmatch(r"[0-7]{6}", new) or not SHA.fullmatch(a)
                or not SHA.fullmatch(b) or status not in ("A", "M", "D", "T")):
            raise ValueError("unsupported diff")
        changes.append(dict(path=path.decode("utf-8"), old_mode=old[1:],
                            new_mode=new, status=status))
    return changes


def docs_only(changes):
    if not changes:
        return False
    names = [c["path"].casefold() for c in changes]
    if len(set(names)) != len(names):
        return False
    expected = {"A": ("000000", "100644"), "M": ("100644", "100644"),
                "D": ("100644", "000000")}
    return all(doc_path(c["path"]) and expected.get(c["status"]) ==
               (c["old_mode"], c["new_mode"]) for c in changes)


def plan(repo, event, head, base=None, checkout=None):
    head = commit(repo, head)
    actual = git(repo, "rev-parse", "HEAD").decode().strip()
    checkout = commit(repo, checkout or actual)
    if actual != checkout:
        raise ValueError("checkout differs from HEAD")
    if checkout != head:
        # Hosted PR merge preview must have exactly the event's two parents.
        parents = git(repo, "show", "-s", "--format=%P", checkout).decode().split()
        if event != "pull_request" or parents != [base, head]:
            raise ValueError("checkout is neither head nor expected merge preview")
    p = dict(version=VERSION, event=event, head=head, base=base,
             checkout=checkout, merge_base=None, comparison_base=None,
             mode="FULL", reason="no trusted comparison", changes=None,
             delivery_required=True, docs_required=True,
             execution_mode="FULL")  # Advisory in CI-03, even for DOCS.
    if event not in ("pull_request", "push"):
        p["reason"] = "manual or unknown event"
        return p
    try:
        base = commit(repo, base)
        if event == "pull_request":
            ancestors = git(repo, "merge-base", "--all", base, head).decode().split()
            if len(ancestors) != 1:
                raise ValueError("no unique merge base")
            p["merge_base"] = commit(repo, ancestors[0])
            start = p["merge_base"]
        else:
            git(repo, "merge-base", "--is-ancestor", base, head)
            start = base
        p["comparison_base"] = start
        p["changes"] = raw_diff(repo, start, head)
        # A shallow graph can omit an alternative merge base.
        if git(repo, "rev-parse", "--is-shallow-repository").strip() != b"false":
            raise ValueError("shallow history")
        p["mode"] = "DOCS" if docs_only(p["changes"]) else "FULL"
        p["reason"] = ("all changes are eligible documents" if p["mode"] == "DOCS"
                       else "empty comparison or non-document change")
        p["delivery_required"] = any(c["path"] in DELIVERY or
            c["path"].startswith("docs/release/") for c in p["changes"])
        p["docs_required"] = any(c["path"].lower().endswith(".md") for c in p["changes"])
    except (ValueError, OSError, subprocess.SubprocessError, UnicodeError):
        p.update(reason="unavailable comparison", changes=None,
                 comparison_base=None, merge_base=None)
    return p


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--repo", type=Path, default=Path("."))
    parser.add_argument("--event", required=True)
    parser.add_argument("--head", required=True)
    parser.add_argument("--base")
    parser.add_argument("--checkout")
    args = parser.parse_args()
    print(json.dumps(plan(args.repo, args.event, args.head, args.base, args.checkout),
                     ensure_ascii=True, indent=2, sort_keys=True))


if __name__ == "__main__":
    main()
