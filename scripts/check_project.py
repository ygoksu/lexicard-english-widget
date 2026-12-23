"""Read-only project checks. Python 3.9+ and Git, no external packages."""
import argparse
import json
import os
import subprocess
import sys
from pathlib import Path
from xml.etree import ElementTree as ET


def git(*args):
    return subprocess.check_output(["git", *args])


def sensitive(path):
    name = path.name.lower()
    return (name in {"keystore.properties", "local.properties", "id_rsa", "id_ed25519"}
            or name.endswith((".p12", ".pfx", ".keystore", ".jks", ".key", ".pass"))
            or ((name == ".env" or name.startswith(".env.")) and
                name not in {".env.example", ".env.sample", ".env.template"}))


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    args = parser.add_mutually_exclusive_group()
    args.add_argument("--staged", action="store_true")
    args.add_argument("--post-edit", action="store_true")
    mode = parser.parse_args()
    os.chdir(os.fsdecode(git("rev-parse", "--show-toplevel").rstrip(b"\n")))
    errors = []
    removed = set()
    if mode.staged:
        removed = {os.fsdecode(p) for p in git("diff", "--cached", "--no-renames", "--name-only", "-z", "--diff-filter=D").split(b"\0") if p}
        changed = git("diff", "--cached", "--no-renames", "--name-only", "-z", "--diff-filter=ACMT")
        if subprocess.call(["git", "diff", "--cached", "--check"]):
            errors.append("Staged whitespace or conflict marker error.")
    elif mode.post_edit:
        changed = git("diff", "--name-only", "-z", "--diff-filter=ACMT", "HEAD")
        changed += git("ls-files", "-z", "--others", "--exclude-standard")
    else:
        changed = git("ls-files", "-z", "--cached", "--others", "--exclude-standard")
    paths = {os.fsdecode(name) for name in changed.split(b"\0") if name}

    def read(name):
        if mode.staged:
            return git("show", ":" + name)
        return Path(name).read_bytes()

    for name in sorted(paths):
        path = Path(name)
        if sensitive(path):
            errors.append(f"{name!r}: possible local credential or machine-specific file")
            continue
        if not mode.staged and (path.is_symlink() or not path.is_file()):
            continue
        try:
            if path.suffix.lower() == ".json":
                json.loads(read(name))
            elif path.suffix.lower() == ".xml":
                ET.fromstring(read(name))
        except (ValueError, OSError, ET.ParseError, subprocess.CalledProcessError) as error:
            errors.append(f"{name!r}: {error}")

    # Optional LexiCard-specific checks live separately from the portable hook.
    if Path("scripts/lexicard_checks.py").is_file():
        from lexicard_checks import check
        errors.extend(check(read, paths | removed, not mode.staged and not mode.post_edit))
    if errors:
        print("\n".join(errors[:15]), file=sys.stderr)
        return 2 if mode.post_edit else 1
    if not mode.post_edit:
        print(f"OK: {len(paths)} paths checked.")
    return 0


if __name__ == "__main__":
    sys.exit(main())
