#!/usr/bin/env python3
"""Write a Knit commit into an empty directory under Lattice's names.

Lattice was imported from Knit as a squashed copy and renamed, so the two repositories share no history.
Merging upstream therefore goes through a vendor branch (`vendor/knit`) that holds Knit's tree *after* the
same rename; see `docs/UPSTREAM.md`. This script is the rename, and it must stay deterministic: a merge is
only as quiet as the two snapshots are consistent.

Usage: snapshot.py <knit-checkout> <commit> <empty-output-dir>
"""

import io
import pathlib
import re
import subprocess
import sys
import tarfile

# Path fragments, applied to every file name.
PATHS = (
    ("app/getknit/knit", "org/lattice"),
    ("app.getknit.knit", "org.lattice"),
    ("KnitDatabase", "LatticeDatabase"),
)
# Text, applied to every UTF-8 file. Domain-separation strings such as "knit/lora/..." and the discovery
# markers are wire contracts, not branding: they are deliberately not listed, and must never be.
TEXT = (
    ("app.getknit.knit", "org.lattice"),
    ("app/getknit/knit", "org/lattice"),
    ("app_getknit_knit", "org_lattice"),
    ("KnitDatabase", "LatticeDatabase"),
)
# Knit keeps its screenshot references in Git LFS. GitHub refuses a push that names LFS objects this repository does not
# hold, and Lattice's pictures differ from Knit's anyway, so a pointer is left out of the snapshot.
LFS_POINTER = b"version https://git-lfs.github.com/spec/"
IMPORT = re.compile(r"^import [^\n]+$")
# ktlint's order for this code style: everything else, then java, javax, kotlin, then aliases.
LAST = ("java.", "javax.", "kotlin.")


def import_key(line):
    name = line[len("import ") :]
    if " as " in name:
        return (len(LAST) + 1, name)
    for rank, prefix in enumerate(LAST, start=1):
        if name.startswith(prefix):
            return (rank, name)
    return (0, name)


def sort_imports(text):
    """Re-sort one contiguous import block; the rename moves `app.` imports past `kotlinx.` and friends."""
    lines = text.split("\n")
    at = [i for i, line in enumerate(lines) if IMPORT.match(line)]
    if not at or at[-1] - at[0] + 1 != len(at):
        return text  # no imports, or comments/blank lines inside the block: leave it for ktlintFormat
    lines[at[0] : at[-1] + 1] = sorted(lines[at[0] : at[-1] + 1], key=import_key)
    return "\n".join(lines)


def rename(name, table):
    for old, new in table:
        name = name.replace(old, new)
    return name


def main():
    knit, commit, out = sys.argv[1], sys.argv[2], pathlib.Path(sys.argv[3]).resolve()
    if any(out.iterdir()):
        sys.exit(f"{out} is not empty")
    tar = subprocess.run(["git", "-C", knit, "archive", commit], check=True, capture_output=True).stdout
    skipped = 0
    with tarfile.open(fileobj=io.BytesIO(tar)) as archive:
        for member in archive:
            target = (out / rename(member.name, PATHS)).resolve()
            if out not in target.parents:
                if target == out:
                    continue
                sys.exit(f"refusing a path outside the output directory: {member.name}")
            if member.isdir():
                continue
            target.parent.mkdir(parents=True, exist_ok=True)
            if member.issym():
                target.symlink_to(rename(member.linkname, PATHS))
                continue
            data = archive.extractfile(member).read()
            if data.startswith(LFS_POINTER):
                skipped += 1
                continue
            if b"\0" not in data:
                try:
                    text = rename(data.decode("utf-8"), TEXT)
                except UnicodeDecodeError:
                    text = None
                if text is not None:
                    data = (sort_imports(text) if target.suffix == ".kt" else text).encode("utf-8")
            target.write_bytes(data)
            target.chmod(0o755 if member.mode & 0o100 else 0o644)
    print(f"left out {skipped} Git LFS pointers")


if __name__ == "__main__":
    main()
