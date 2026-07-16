#!/usr/bin/env python3
"""Prune a static Maven repo to a rolling window of the newest N incremental versions.

Incremental versions look like ``0.3.0-rc<count>.<sha>`` where ``<count>`` is the
monotonic ``git rev-list --count HEAD`` at build time. For every artifact directory
(the parent of a ``maven-metadata.xml``) this keeps the ``--keep`` newest versions by
that count, deletes the rest, then rewrites ``maven-metadata.xml`` and its checksum
companions so nothing points at a pruned directory. Finally it writes an ``index.html``
landing page at the repo root listing every artifact, its retained versions, and the
copy-paste install snippet.

Usage: prune-maven-repo.py <repo-root> [--keep N] [--base-url URL]
"""

from __future__ import annotations

import argparse
import hashlib
import re
import shutil
import sys
import time
from pathlib import Path
from typing import NamedTuple
from xml.sax.saxutils import escape, quoteattr

VERSION_RE = re.compile(r"-rc(\d+)\.")

DEFAULT_BASE_URL = "https://aneveux.github.io/garnish/"


class ArtifactSummary(NamedTuple):
    """What the landing page needs about one artifact, gathered during pruning."""

    group_id: str
    artifact_id: str
    versions: list[str]  # retained versions, oldest -> newest
    latest: str  # newest retained version, or "" when none
    rel_dir: str  # artifact dir relative to the repo root, e.g. "me/neveux/garnish"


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


def prune_artifact(root: Path, artifact_dir: Path, keep: int, stamp: str) -> ArtifactSummary:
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
    return ArtifactSummary(
        group_id=group_id,
        artifact_id=artifact_id,
        versions=kept_names,
        latest=kept_names[-1] if kept_names else "",
        rel_dir=artifact_dir.relative_to(root).as_posix(),
    )


def human_stamp(stamp: str) -> str:
    """Render a compact YYYYMMDDHHMMSS stamp as a readable UTC timestamp."""
    if len(stamp) != 14 or not stamp.isdigit():
        return stamp
    return f"{stamp[:4]}-{stamp[4:6]}-{stamp[6:8]} {stamp[8:10]}:{stamp[10:12]}:{stamp[12:14]} UTC"


def render_install_snippet(base_url: str, summary: ArtifactSummary) -> str:
    """The copy-paste Maven repository + dependency block for one artifact."""
    version = summary.latest or "<!-- no versions published yet -->"
    return escape(
        "<repositories>\n"
        "  <repository>\n"
        "    <id>garnish-gh-pages</id>\n"
        f"    <url>{base_url}</url>\n"
        "    <releases><enabled>true</enabled></releases>\n"
        "    <snapshots><enabled>false</enabled></snapshots>\n"
        "  </repository>\n"
        "</repositories>\n\n"
        "<dependency>\n"
        f"  <groupId>{summary.group_id}</groupId>\n"
        f"  <artifactId>{summary.artifact_id}</artifactId>\n"
        f"  <version>{version}</version>\n"
        "</dependency>"
    )


def render_versions(summary: ArtifactSummary) -> str:
    """A newest-first list of version links for one artifact, or a placeholder."""
    if not summary.versions:
        return "    <p class=\"muted\">No versions published yet.</p>"
    items = []
    for version in reversed(summary.versions):
        href = quoteattr(f"{summary.rel_dir}/{version}/")
        tag = " <span class=\"muted\">(latest)</span>" if version == summary.latest else ""
        items.append(f"      <li><a href={href}>{escape(version)}</a>{tag}</li>")
    return "    <ul>\n" + "\n".join(items) + "\n    </ul>"


def render_index(summaries: list[ArtifactSummary], base_url: str, stamp: str) -> str:
    """Render the static landing page listing every consumable artifact and its versions.

    Reactor parent POMs (``*-parent``) are published so the library POM resolves, but a
    consumer never depends on them directly, so they are omitted from the page.
    """
    metadata_link = "me/neveux/garnish/maven-metadata.xml"
    consumable = [s for s in summaries if not s.artifact_id.endswith("-parent")]
    if consumable:
        blocks = []
        for summary in consumable:
            coord = escape(f"{summary.group_id}:{summary.artifact_id}")
            blocks.append(
                f"    <h3><code>{coord}</code></h3>\n"
                f"    <pre><code>{render_install_snippet(base_url, summary)}</code></pre>\n"
                f"{render_versions(summary)}"
            )
        artifacts = "\n".join(blocks)
    else:
        artifacts = "    <p class=\"muted\">No versions published yet.</p>"

    return (
        "<!-- SPDX-License-Identifier: MIT — Copyright garnish contributors -->\n"
        "<!DOCTYPE html>\n"
        '<html lang="en">\n'
        "<head>\n"
        '  <meta charset="utf-8">\n'
        '  <meta name="viewport" content="width=device-width, initial-scale=1">\n'
        "  <title>garnish — Maven repository</title>\n"
        "  <style>\n"
        "    :root { color-scheme: light dark; }\n"
        "    body { font-family: system-ui, -apple-system, sans-serif; line-height: 1.5;\n"
        "           max-width: 46rem; margin: 2rem auto; padding: 0 1rem; }\n"
        "    h1 { margin-bottom: 0.25rem; }\n"
        "    pre { background: rgba(127,127,127,0.12); padding: 0.75rem 1rem;\n"
        "          border-radius: 6px; overflow-x: auto; }\n"
        "    code { font-family: ui-monospace, SFMono-Regular, Menlo, monospace; }\n"
        "    a { color: #2563eb; }\n"
        "    .muted { color: #6b7280; }\n"
        "    footer { margin-top: 2.5rem; border-top: 1px solid rgba(127,127,127,0.25);\n"
        "             padding-top: 0.75rem; font-size: 0.85rem; }\n"
        "  </style>\n"
        "</head>\n"
        "<body>\n"
        "  <h1>garnish 🌿</h1>\n"
        "  <p>A token-free static Maven repository on GitHub Pages. Every commit on\n"
        "     <code>master</code> is published as a unique, immutable version — no\n"
        "     authentication required to consume it.</p>\n\n"
        "  <h2>Install</h2>\n"
        "  <p>Add the repository, then pin an exact version:</p>\n"
        f"{artifacts}\n\n"
        "  <h2>Links</h2>\n"
        "  <ul>\n"
        '    <li><a href="apidocs/">API documentation</a> (latest version only)</li>\n'
        f'    <li><a href={quoteattr(metadata_link)}>maven-metadata.xml</a></li>\n'
        "  </ul>\n\n"
        "  <h2>Requirements</h2>\n"
        "  <ul>\n"
        "    <li>Java 25+</li>\n"
        "    <li>Tamboui 0.4.x (depends only on <code>tamboui-toolkit</code>)</li>\n"
        "  </ul>\n\n"
        "  <p class=\"muted\">Only the latest 5 versions are retained — pin an exact\n"
        "     version and bump when you update. Versions are immutable: a given version\n"
        "     always maps to the exact commit it was built from.</p>\n\n"
        "  <footer>\n"
        "    <a href=\"https://github.com/aneveux/garnish\">garnish</a> · MIT ·\n"
        "    © garnish contributors · "
        f"generated {escape(human_stamp(stamp))}\n"
        "  </footer>\n"
        "</body>\n"
        "</html>\n"
    )


def main() -> int:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("root", type=Path, help="Maven repo root directory")
    parser.add_argument("--keep", type=int, default=5, help="versions to retain (default 5)")
    parser.add_argument(
        "--base-url",
        default=DEFAULT_BASE_URL,
        help=f"public site root for the install snippet (default {DEFAULT_BASE_URL})",
    )
    args = parser.parse_args()

    root: Path = args.root.resolve()
    if not root.is_dir():
        print(f"error: {root} is not a directory", file=sys.stderr)
        return 1

    stamp = time.strftime("%Y%m%d%H%M%S", time.gmtime())
    dirs = artifact_dirs(root)
    if not dirs:
        print("no maven-metadata.xml found — nothing to prune")
    summaries = [prune_artifact(root, artifact_dir, args.keep, stamp) for artifact_dir in dirs]

    (root / "index.html").write_text(render_index(summaries, args.base_url, stamp), encoding="utf-8")
    print(f"index.html: {len(summaries)} artifact(s)")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
