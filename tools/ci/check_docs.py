"""Advisory repository Markdown validation using immutable Git trees.

Check relative file targets (not external URLs or heading anchors). Recognize
inline links/images and reference definitions; ignore fenced/inline code.
An existing broken link is reported separately from a newly broken link.
"""
import argparse
from collections import Counter
import json
from pathlib import Path
import posixpath
import re
from urllib.parse import unquote, urlsplit

from scope import commit, git

FENCE = re.compile(r"^ {0,3}(`{3,}|~{3,})")
INLINE_CODE = re.compile(r"(`+).*?\1")
INLINE_LINK = re.compile(r"(?<!\\)\]\(\s*(?:<([^>\n]+)>|([^\s()]+(?:\([^()\n]*\)[^\s()]*)*))")
REFERENCE = re.compile(r"^ {0,3}\[[^\]\n]+\]:\s*(?:<([^>\n]+)>|(\S+))", re.M)
CONFLICT = re.compile(r"^(?:<{7}(?: |$)|>{7}(?: |$)|\|{7}(?: |$))", re.M)


def tree(repo, sha):
    result = {}
    raw = git(repo, "ls-tree", "-r", "-z", "--full-tree", commit(repo, sha))
    for entry in raw.split(b"\0"):
        if entry:
            meta, name = entry.split(b"\t", 1)
            mode, kind, oid = meta.decode("ascii").split()
            result[name.decode("utf-8")] = (mode, kind, oid)
    return result


def prose(text):
    lines = []
    fence = None
    for line in text.splitlines():
        match = FENCE.match(line)
        if fence:
            if match and match[1][0] == fence[0] and len(match[1]) >= len(fence):
                if not line[match.end():].strip():
                    fence = None
            continue
        if match:
            fence = match[1]
            continue
        if line.startswith(("    ", "\t")):
            continue
        lines.append(INLINE_CODE.sub("", line))
    return "\n".join(lines)


def relative_targets(source, text):
    for regex in (INLINE_LINK, REFERENCE):
        for match in regex.finditer(prose(text)):
            value = next(g for g in match.groups() if g is not None)
            # URL schemes, protocol-relative links and repository-host absolute
            # links are outside this offline file check.
            if not value or value.startswith(("#", "/", "//")):
                continue
            parsed = urlsplit(value)
            if parsed.scheme or not parsed.path:
                continue
            target = posixpath.normpath(posixpath.join(posixpath.dirname(source),
                                                        unquote(parsed.path)))
            yield target


def inspect(repo, sha):
    entries = tree(repo, sha)
    directories = {""}
    for path in entries:
        parent = posixpath.dirname(path)
        while parent and parent not in directories:
            directories.add(parent)
            parent = posixpath.dirname(parent)
    errors = Counter()
    links = Counter()
    for path, (mode, kind, oid) in entries.items():
        if not path.lower().endswith(".md"):
            continue
        if kind != "blob" or mode not in ("100644", "100755"):
            errors[(path, "not a regular Markdown file")] += 1
            continue
        data = git(repo, "cat-file", "blob", oid)
        try:
            text = data.decode("utf-8-sig")
        except UnicodeError:
            errors[(path, "invalid UTF-8")] += 1
            continue
        if not text.strip():
            errors[(path, "empty Markdown")] += 1
        if "\0" in text:
            errors[(path, "NUL in Markdown")] += 1
        if CONFLICT.search(text):
            errors[(path, "conflict marker")] += 1
        for target in relative_targets(path, text):
            if target not in entries and target not in directories and target != ".":
                links[(path, target)] += 1
    return errors, links


def records(counter):
    return [{"path": path, "detail": detail, "count": count}
            for (path, detail), count in sorted(counter.items())]


def check(repo, base, head):
    old_errors, old_links = inspect(repo, base)
    errors, links = inspect(repo, head)
    new_errors = errors - old_errors
    new_links = links - old_links
    # Changed documentation must itself be valid even if its old version
    # was invalid; other pre-existing issues are advisory.
    before, after = tree(repo, base), tree(repo, head)
    for key in errors:
        path = key[0]
        if before.get(path) != after.get(path):
            new_errors[key] = errors[key]
    return dict(success=not (new_errors or new_links),
                errors=records(new_errors), broken_links=records(new_links),
                historical_errors=records(errors - new_errors),
                historical_broken_links=records(links - new_links))


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--repo", type=Path, default=Path("."))
    parser.add_argument("--base", required=True)
    parser.add_argument("--head", required=True)
    args = parser.parse_args()
    result = check(args.repo, args.base, args.head)
    print(json.dumps(result, ensure_ascii=True, indent=2, sort_keys=True))
    raise SystemExit(0 if result["success"] else 1)


if __name__ == "__main__":
    main()
