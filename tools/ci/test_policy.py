import copy
import tempfile
import unittest
from pathlib import Path

from scope import docs_only, plan, git, STAGES
from check_docs import check, relative_targets
from gate import verify


class Repository(unittest.TestCase):
    def setUp(self):
        self.temp = tempfile.TemporaryDirectory()
        self.addCleanup(self.temp.cleanup)
        self.repo = Path(self.temp.name)
        self.git("init", "-q", "-b", "main")
        self.git("config", "user.email", "ci@example.invalid")
        self.git("config", "user.name", "CI test")
        self.git("config", "core.autocrlf", "false")
        self.write("README.md", "[design](docs/design/a.md)\n")
        self.write("docs/design/a.md", "# Design\n")
        self.write("engine-core/src/Test.java", "class Test {}\n")
        self.base = self.save("base")

    def git(self, *args):
        return git(self.repo, *args).decode().strip()

    def write(self, name, content):
        p = self.repo / name
        p.parent.mkdir(parents=True, exist_ok=True)
        p.write_bytes(content if isinstance(content, bytes) else content.encode("utf-8"))

    def save(self, message):
        self.git("add", "-A")
        self.git("commit", "-qm", message)
        return self.git("rev-parse", "HEAD")

    def scope(self, head=None, base=None, event="pull_request"):
        return plan(self.repo, event, head or self.git("rev-parse", "HEAD"),
                    base if base is not None else self.base)

    def test_docs_direct_nested_and_unicode(self):
        self.write("docs/design/a.md", "# New\n")
        self.write("docs/research/专题/中文 空格.md", "# Notes\n")
        p = self.scope(self.save("docs"))
        self.assertEqual(p["mode"], "DOCS")
        self.assertEqual(p["execution_mode"], "FULL")
        self.assertEqual(len(p["changes"]), 2)

    def test_multiple_commits_not_last_commit(self):
        self.write("engine-core/src/Test.java", "class Test { int x; }\n")
        self.save("code")
        self.write("README.md", "# Docs\n")
        self.assertEqual(self.scope(self.save("docs"))["mode"], "FULL")

    def test_rename_and_delete(self):
        self.git("mv", "engine-core/src/Test.java", "docs/design/code.md")
        self.git("rm", "README.md")
        p = self.scope(self.save("rename"))
        self.assertEqual(p["mode"], "FULL")
        self.assertEqual({c["status"] for c in p["changes"]}, {"A", "D"})

    def test_docs_rename(self):
        self.git("mv", "docs/design/a.md", "docs/design/b.md")
        self.write("README.md", "[design](docs/design/b.md)\n")
        head = self.save("rename")
        self.assertEqual(self.scope(head)["mode"], "DOCS")
        self.assertTrue(check(self.repo, self.base, head)["success"])

    def test_case_only_rename(self):
        self.git("mv", "docs/design/a.md", "docs/design/temp.md")
        self.git("mv", "docs/design/temp.md", "docs/design/A.md")
        self.assertEqual(self.scope(self.save("case rename"))["mode"], "FULL")

    def test_file_mode(self):
        self.git("update-index", "--chmod=+x", "README.md")
        self.git("commit", "-qm", "mode only")
        self.assertEqual(self.scope()["mode"], "FULL")

    def test_symlink_mode_in_index(self):
        self.write("docs/design/link.md", "a.md")
        oid = self.git("hash-object", "-w", "docs/design/link.md")
        self.git("update-index", "--add", "--cacheinfo", "120000," + oid + ",docs/design/link.md")
        self.git("commit", "-qm", "link")
        self.assertEqual(self.scope()["mode"], "FULL")

    def test_delivery_and_tool_paths(self):
        self.write("docs/release/PLAYER-README.md", "# player")
        p = self.scope(self.save("delivery"))
        self.assertEqual(p["mode"], "FULL")
        self.assertTrue(p["delivery_required"])
        self.assertTrue(p["docs_required"])
        prior = p["head"]
        self.write("tools/e05/rules.json", "{}")
        p = self.scope(self.save("fixture"), prior)
        self.assertEqual(p["mode"], "FULL")
        self.assertFalse(p["delivery_required"])
        self.assertFalse(p["docs_required"])

    def test_dirty_worktree_does_not_change_commit_diff(self):
        self.write("README.md", "# docs")
        head = self.save("docs")
        self.write("engine-core/src/Test.java", "dirty")
        self.assertEqual(self.scope(head)["mode"], "DOCS")
        # Caller must separately require a clean checkout before verification.
        self.assertTrue(check(self.repo, self.base, head)["success"])

    def test_large_diff(self):
        for i in range(305):
            self.write(f"docs/design/{i}.md", "# Doc")
        self.write("zzz-resource.png", b"image")
        p = self.scope(self.save("large"))
        self.assertEqual(len(p["changes"]), 306)
        self.assertEqual(p["mode"], "FULL")

    def test_merge_base_and_push(self):
        self.git("switch", "-qc", "topic")
        self.write("docs/design/a.md", "# topic\n")
        head = self.save("topic")
        self.git("switch", "main")
        self.write("engine-core/src/Test.java", "class New {}")
        main = self.save("advance main")
        self.git("switch", "topic")
        p = self.scope(head, main)
        self.assertEqual(p["merge_base"], self.base)
        self.assertEqual(p["mode"], "DOCS")
        self.assertEqual(self.scope(head, main, "push")["mode"], "FULL")
        self.assertEqual(self.scope(head, self.base, "push")["mode"], "DOCS")

    def test_merge_preview_identity(self):
        self.git("switch", "-qc", "topic")
        self.write("docs/design/a.md", "# topic")
        head = self.save("topic")
        self.git("switch", "main")
        self.git("merge", "--no-ff", "-qm", "preview", "topic")
        actual = self.git("rev-parse", "HEAD")
        p = plan(self.repo, "pull_request", head, self.base, actual)
        self.assertEqual(p["mode"], "DOCS")
        self.assertEqual(p["checkout"], actual)
        with self.assertRaises(ValueError):
            plan(self.repo, "pull_request", head, "0" * 40, actual)

    def test_unknown_comparison_and_manual(self):
        for base in ("0" * 40, "f" * 40, "", self.base):
            with self.subTest(base=base):
                self.assertEqual(self.scope(base=base)["mode"], "FULL")
        self.assertEqual(self.scope(event="workflow_dispatch")["mode"], "FULL")
        self.assertEqual(self.scope(event="unknown")["mode"], "FULL")
        with self.assertRaises(ValueError):
            self.scope(head="0" * 40)

    def test_shallow_history(self):
        self.write("README.md", "# new")
        head = self.save("docs")
        with tempfile.TemporaryDirectory() as directory:
            git(self.repo, "clone", "--depth=1", self.repo.as_uri(), directory)
            self.assertEqual(plan(directory, "pull_request", head, self.base)["mode"], "FULL")

    def test_deleted_referenced_doc(self):
        self.git("rm", "docs/design/a.md")
        head = self.save("delete")
        r = check(self.repo, self.base, head)
        self.assertFalse(r["success"])
        self.assertEqual(r["broken_links"][0]["path"], "README.md")

    def test_historical_broken_link(self):
        self.write("README.md", "[old](missing.md)")
        base = self.save("historical problem")
        self.write("docs/design/a.md", "# new")
        head = self.save("unrelated docs")
        r = check(self.repo, base, head)
        self.assertTrue(r["success"])
        self.assertEqual(len(r["historical_broken_links"]), 1)
        self.write("README.md", "[old](missing.md) [again](missing.md)")
        r = check(self.repo, base, self.save("more broken"))
        self.assertFalse(r["success"])
        self.assertEqual(r["broken_links"][0]["count"], 1)

    def test_text_invalid(self):
        for name, content in (("a.md", b"\xff"), ("b.md", b"nul\0"),
                              ("c.md", b"\n"), ("d.md", b"<<<<<<< HEAD\n")):
            self.write("docs/research/" + name, content)
        r = check(self.repo, self.base, self.save("invalid"))
        self.assertFalse(r["success"])
        self.assertEqual(len(r["errors"]), 4)

    def test_changed_invalid_document_and_setext_heading(self):
        self.write("docs/design/a.md", b"\xff")
        base = self.save("invalid")
        self.write("docs/design/a.md", b"\xfe")
        self.assertFalse(check(self.repo, base, self.save("still invalid"))["success"])
        self.write("docs/design/a.md", "Heading\n=======\n")
        self.assertTrue(check(self.repo, base, self.save("fixed"))["success"])

    def test_reference_and_inline_links(self):
        self.write("docs/design/a.md", "[ok](../design/a.md#heading)\n"
                   "[ref]: missing.md\n")
        r = check(self.repo, self.base, self.save("links"))
        self.assertFalse(r["success"])
        self.assertEqual(r["broken_links"][0]["detail"], "docs/design/missing.md")


class Policy(unittest.TestCase):
    def test_path_cases(self):
        for path in ("tools/e05/rules.json", "gradlew.bat", ".github/workflows/ci.yml",
                     "engine-gdx/src/main/resources/map.tmj", "docs/release/PLAYER-README.md",
                     "ASSET-LICENSES.md", "docs/other/a.md", "docs/design/.hidden/a.md",
                     "docs/design/a.MD", "docs/design/a\nb.md", "docs/design/a\\b.md",
                     "docs/design/../x.md"):
            with self.subTest(path=path):
                self.assertFalse(docs_only([dict(path=path, status="A",
                    old_mode="000000", new_mode="100644")]))
        for path in ("README.md", "AGENTS.md", "CHANGELOG.md", "docs/PROGRESS.md"):
            self.assertTrue(docs_only([dict(path=path, status="M",
                old_mode="100644", new_mode="100644")]))

    def test_markdown_links(self):
        text = "[a](<中文 空格.md>)\n[b](hello%20world.md)\n"
        text += "`[code](missing.md)`\n```md\n[a](missing.md)\n```\n"
        text += "[site](https://example.com) [anchor](#heading)\n"
        self.assertEqual(list(relative_targets("docs/a.md", text)),
                         ["docs/中文 空格.md", "docs/hello world.md"])

    def test_gate_contract(self):
        p = dict(version=1, event="pull_request", base="a"*40, head="b"*40,
                 checkout="b"*40, merge_base="a"*40, comparison_base="a"*40,
                 mode="DOCS", execution_mode="DOCS", docs_required=True,
                 delivery_required=False)
        r = {k: p[k] for k in ("version", "event", "base", "head", "checkout",
                               "merge_base", "comparison_base")}
        r.update(plan="success", policy_tests="success", docs="success", delivery="skipped",
                 windows="skipped", stages=dict.fromkeys(STAGES,"skipped"),
                 evidence_verified=True, checkout_clean=True)
        self.assertTrue(verify(p, r))
        for key, val in (("plan","failure"), ("policy_tests","failure"),
                         ("docs","failure"), ("windows","success"),
                         ("windows","cancelled"), ("evidence_verified",False), ("checkout_clean",False),
                         ("base","c"*40), ("head","d"*40), ("checkout","e"*40),
                         ("delivery","success"), ("stages",{})):
            with self.subTest(key=key, val=val):
                bad = dict(r, **{key: val})
                self.assertFalse(verify(p,bad))
        self.assertFalse(verify(dict(p,docs_required=None),r))
        self.assertFalse(verify(dict(p,mode="unknown"),r))
        full = dict(p,execution_mode="FULL")
        full_r = dict(r,windows="success",stages=dict.fromkeys(STAGES,"success"))
        self.assertTrue(verify(full,full_r))
        self.assertFalse(verify(full,r))
        bad = copy.deepcopy(full_r)
        bad["stages"]["05-desktop"] = "skipped"
        self.assertFalse(verify(full,bad))


if __name__ == "__main__":
    unittest.main()
