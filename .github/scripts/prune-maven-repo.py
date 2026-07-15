#!/usr/bin/env python3
"""Prune a static Maven repo to a rolling window of the newest N incremental versions.

Incremental versions look like ``0.3.0-rc<count>.<sha>`` where ``<count>`` is the
monotonic ``git rev-list --count HEAD`` at build time. For every artifact directory
(the parent of a ``maven-metadata.xml``) this keeps the ``--keep`` newest versions by
that count, deletes the rest, then rewrites ``maven-metadata.xml`` and its checksum
companions so nothing points at a pruned directory.

Usage: prune-maven-repo.py <repo-root> [--keep N]
"""

from __future__ import annotations

import argparse
import hashlib
import re
import shutil
import sys
import time
from pathlib import Path
from xml.sax.saxutils import escape

VERSION_RE = re.compile(r"-rc(\d+)\.")


def incremental_count(version: str) -> int | None:
    """Commit count embedded in an incremental version, or None if not incremental."""
    match = VERSION_RE.search(version)
    return int(match.group(1)) if match else None


def artifact_dirs(root: Path) -> list[Path]:
    """Every directory that already holds a maven-metadata.xml (an artifact root)."""
    return sorted({meta.parent for meta in root.rglob("maven-metadata.xml")})


def version_dirs(artifact_dir: Path) -> list[Path]:
    return [p for p in artifact_dir.iterdir() if p.is_dir()]


def write_with_checksums(path: Path, content: str) -> None:
    data = content.encode("utf-8")
    path.write_bytes(data)
    for algo in ("md5", "sha1", "sha256", "sha512"):
        digest = hashlib.new(algo, data).hexdigest()
        path.with_name(path.name + "." + algo).write_text(digest, encoding="utf-8")


def render_metadata(group_id: str, artifact_id: str, versions: list[str], stamp: str) -> str:
    version_lines = "\n".join(f"      <version>{escape(v)}</version>" for v in versions)
    latest = versions[-1] if versions else ""
    return (
        '<?xml version="1.0" encoding="UTF-8"?>\n'
        "<metadata>\n"
        f"  <groupId>{escape(group_id)}</groupId>\n"
        f"  <artifactId>{escape(artifact_id)}</artifactId>\n"
        "  <versioning>\n"
        f"    <latest>{escape(latest)}</latest>\n"
        f"    <release>{escape(latest)}</release>\n"
        "    <versions>\n"
        f"{version_lines}\n"
        "    </versions>\n"
        f"    <lastUpdated>{stamp}</lastUpdated>\n"
        "  </versioning>\n"
        "</metadata>\n"
    )


def coordinates(root: Path, artifact_dir: Path) -> tuple[str, str]:
    """Derive (groupId, artifactId) from the artifact dir's path under the repo root."""
    parts = artifact_dir.relative_to(root).parts
    return ".".join(parts[:-1]), parts[-1]


def prune_artifact(root: Path, artifact_dir: Path, keep: int, stamp: str) -> None:
    incrementals: list[tuple[int, Path]] = []
    others: list[Path] = []
    for vdir in version_dirs(artifact_dir):
        count = incremental_count(vdir.name)
        (incrementals.append((count, vdir)) if count is not None else others.append(vdir))

    incrementals.sort(key=lambda item: item[0])
    doomed = incrementals[:-keep] if keep > 0 else []
    for _, vdir in doomed:
        shutil.rmtree(vdir)
        print(f"pruned {vdir.relative_to(root)}")

    kept = [vdir for _, vdir in incrementals[-keep:]] if keep > 0 else [v for _, v in incrementals]
    kept_names = sorted(
        [v.name for v in kept] + [v.name for v in others],
        key=lambda name: (incremental_count(name) or -1, name),
    )
    group_id, artifact_id = coordinates(root, artifact_dir)
    metadata = render_metadata(group_id, artifact_id, kept_names, stamp)
    write_with_checksums(artifact_dir / "maven-metadata.xml", metadata)
    print(f"metadata {artifact_dir.relative_to(root)}: {len(kept_names)} version(s)")


def main() -> int:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("root", type=Path, help="Maven repo root directory")
    parser.add_argument("--keep", type=int, default=5, help="versions to retain (default 5)")
    args = parser.parse_args()

    root: Path = args.root.resolve()
    if not root.is_dir():
        print(f"error: {root} is not a directory", file=sys.stderr)
        return 1

    stamp = time.strftime("%Y%m%d%H%M%S", time.gmtime())
    dirs = artifact_dirs(root)
    if not dirs:
        print("no maven-metadata.xml found — nothing to prune")
        return 0
    for artifact_dir in dirs:
        prune_artifact(root, artifact_dir, args.keep, stamp)
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
