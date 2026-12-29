#!/usr/bin/env python3
"""Safely import the prepared zizaClient source ZIP into this checkout."""
from __future__ import annotations

import argparse
import shutil
import stat
import tempfile
import zipfile
from pathlib import Path, PurePosixPath

SKIP = {"README.md", "NOTICE.md", "SECURITY_REVIEW.md", "SOURCE_IMPORT.md"}
SKIP_DIRS = {".git", ".github", "scripts"}
ROOT_NAME = "zizaClient"


def main() -> None:
    parser = argparse.ArgumentParser()
    parser.add_argument("archive", type=Path, help="Path to zizaClient-source.zip")
    args = parser.parse_args()

    repo = Path(__file__).resolve().parents[1]
    archive = args.archive.resolve()
    if not archive.is_file():
        raise SystemExit(f"Archive not found: {archive}")

    with zipfile.ZipFile(archive) as zf, tempfile.TemporaryDirectory() as tmp:
        temp = Path(tmp)
        members = zf.infolist()
        if not members:
            raise SystemExit("Archive is empty")

        validated = []
        for info in members:
            name = info.filename.replace("\\", "/")
            rel = PurePosixPath(name)
            if rel.is_absolute() or ".." in rel.parts:
                raise SystemExit(f"Unsafe archive path: {info.filename}")
            if not rel.parts or rel.parts[0] != ROOT_NAME:
                raise SystemExit(f"Unexpected archive root: {info.filename}")
            mode = info.external_attr >> 16
            if stat.S_ISLNK(mode):
                raise SystemExit(f"Symlink entry is not allowed: {info.filename}")
            validated.append((info, rel))

        extracted = temp / ROOT_NAME
        for info, rel in validated:
            if info.is_dir():
                continue
            target = extracted.joinpath(*rel.parts[1:])
            target.parent.mkdir(parents=True, exist_ok=True)
            with zf.open(info) as src, target.open("wb") as dst:
                shutil.copyfileobj(src, dst)

        if not (extracted / "build.gradle").is_file():
            raise SystemExit("Archive does not contain the expected Gradle project")

        copied = 0
        for source in extracted.rglob("*"):
            if not source.is_file():
                continue
            rel = source.relative_to(extracted)
            if rel.as_posix() in SKIP or (rel.parts and rel.parts[0] in SKIP_DIRS):
                continue
            destination = repo / rel
            destination.parent.mkdir(parents=True, exist_ok=True)
            shutil.copy2(source, destination)
            copied += 1

    print(f"Imported {copied} files into {repo}")
    print("Next: inspect git status, review the diff, then commit and run the CI build.")


if __name__ == "__main__":
    main()
