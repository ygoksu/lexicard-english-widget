"""Exercise the hooks in a disposable Git repository, without remote access."""
import shutil
import subprocess
import tempfile
import unittest
from pathlib import Path


class HookTests(unittest.TestCase):
    def setUp(self):
        temp = tempfile.TemporaryDirectory()
        self.addCleanup(temp.cleanup)
        self.root = Path(temp.name)
        self.run_cmd("git", "init", "-q")
        self.run_cmd("git", "config", "--local", "core.hooksPath", ".githooks")
        for name in (".githooks/pre-commit", "scripts/check_project.py"):
            self.copy(name)
        self.run_cmd("git", "add", ".")
        self.commit()

    def copy(self, name):
        target = self.root / name
        target.parent.mkdir(parents=True, exist_ok=True)
        shutil.copy2(Path(__file__).resolve().parents[1] / name, target)

    def run_cmd(self, *cmd, ok=True):
        result = subprocess.run(cmd, cwd=self.root, capture_output=True, text=True)
        self.assertEqual(result.returncode == 0, ok, result.stderr)
        return result

    def commit(self, ok=True):
        return self.run_cmd("git", "-c", "user.name=Test", "-c", "user.email=test@example.invalid",
                            "-c", "commit.gpgSign=false", "commit", "-qm", "fixture", ok=ok)

    def test_staged_snapshot(self):
        p = self.root / "file with spaces.json"
        p.write_text("{")
        self.run_cmd("git", "add", ".")
        p.write_text("{}")
        self.assertIn(p.name, self.commit(False).stderr)
        self.run_cmd("git", "add", ".")
        p.write_text("{")
        self.commit()

    def test_private_files(self):
        (self.root / "mobile.p12").write_text("fake")
        self.run_cmd("git", "add", ".")
        self.assertIn("mobile.p12", self.commit(False).stderr)

    def test_post_edit(self):
        import sys
        (self.root / "broken.xml").write_text("<broken>")
        result = self.run_cmd(sys.executable, "scripts/check_project.py", "--post-edit", ok=False)
        self.assertEqual(result.returncode, 2)
        self.assertIn("broken.xml", result.stderr)

    def test_widget_id(self):
        from lexicard_checks import PROVIDER, LAYOUTS
        for name in [PROVIDER, *LAYOUTS, "scripts/lexicard_checks.py"]:
            self.copy(name)
        self.run_cmd("git", "add", ".")
        self.commit()
        layout = self.root / LAYOUTS[0]
        layout.write_text(layout.read_text(encoding="utf-8").replace("btn_quick_add", "removed"), encoding="utf-8")
        self.run_cmd("git", "add", ".")
        self.assertIn("btn_quick_add", self.commit(False).stderr)
        layout.unlink()
        self.run_cmd("git", "add", "-A")
        self.assertIn("LexiCard validation failed", self.commit(False).stderr)


if __name__ == "__main__":
    unittest.main()
