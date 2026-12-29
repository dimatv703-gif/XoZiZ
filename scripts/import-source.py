#!/usr/bin/env python3
"""Safely import an authorized zizaClient Gradle project from a ZIP."""
from __future__ import annotations
import argparse, shutil, stat, tempfile, zipfile
from pathlib import Path, PurePosixPath

SKIP = {"README.md", "NOTICE.md", "SECURITY_REVIEW.md", "SOURCE_IMPORT.md"}
SKIP_DIRS = {".git", ".github", "scripts"}

def main() -> None:
    parser = argparse.ArgumentParser()
    parser.add_argument("archive", type=Path)
    archive = parser.parse_args().archive.expanduser().resolve()
    repo = Path(__file__).resolve().parents[1]
    if not archive.is_file():
        raise SystemExit(f"Archive not found: {archive}")
    with zipfile.ZipFile(archive) as zf, tempfile.TemporaryDirectory() as td:
        members = zf.infolist()
        if not members: raise SystemExit("Archive is empty")
        normalized = []
        roots = set()
        for info in members:
            name = info.filename.replace("\\", "/")
            rel = PurePosixPath(name)
            if rel.is_absolute() or ".." in rel.parts or not rel.parts:
                raise SystemExit(f"Unsafe archive path: {info.filename}")
            mode = info.external_attr >> 16
            if stat.S_ISLNK(mode): raise SystemExit(f"Symlink not allowed: {info.filename}")
            is_directory = info.is_dir() or stat.S_ISDIR(mode)
            parts = rel.parts
            if parts[0] in (".DS_Store", "__MACOSX"): continue
            roots.add(parts[0])
            normalized.append((info, parts))
        # Accept either a single "zizaClient/" wrapper or project files at ZIP root.
        wrapped = roots == {"zizaClient"}
        if not wrapped and not any((len(parts) == 1 and parts[0] == 'build.gradle') or (len(parts) > 1 and parts[0] == 'build.gradle') for _, parts in normalized):
            raise SystemExit(f"ZIP does not look like a Gradle project; top-level entries: {sorted(roots)[:12]}")
        # Windows ZIPs may mark directory entries without a trailing slash or Unix mode bits.
        # Infer directories from every path that is a parent of another archive entry.
        file_parts = [parts[1:] if wrapped else parts for info, parts in normalized if not info.is_dir()]
        inferred_dirs = set()
        for parts in file_parts:
            for i in range(1, len(parts)):
                inferred_dirs.add(parts[:i])
        extracted = Path(td)
        for info, parts in normalized:
            mode = info.external_attr >> 16
            output_parts = parts[1:] if wrapped else parts
            if info.is_dir() or stat.S_ISDIR(mode) or info.filename.endswith(("/", "\\")) or output_parts in inferred_dirs:
                if output_parts:
                    extracted.joinpath(*output_parts).mkdir(parents=True, exist_ok=True)
                continue
            if wrapped: parts = parts[1:]
            if not parts: continue
            if parts[0] in SKIP_DIRS or parts[0] == '__MACOSX': continue
            target = extracted.joinpath(*parts)
            target.parent.mkdir(parents=True, exist_ok=True)
            with zf.open(info) as src, target.open('wb') as dst: shutil.copyfileobj(src, dst)
        if not (extracted / 'build.gradle').is_file():
            raise SystemExit("ZIP is missing build.gradle at its project root")
        copied = 0
        for source in extracted.rglob('*'):
            if not source.is_file(): continue
            rel = source.relative_to(extracted)
            if rel.as_posix() in SKIP or rel.parts[0] in SKIP_DIRS: continue
            dest = repo / rel
            dest.parent.mkdir(parents=True, exist_ok=True)
            shutil.copy2(source, dest)
            copied += 1
    print(f"Imported {copied} source files.")

if __name__ == "__main__": main()