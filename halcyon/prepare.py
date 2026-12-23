#!/usr/bin/env python3
# SPDX-License-Identifier: Apache-2.0
"""Check or apply Scout's public patches. No fetch, push or private checkout."""
import argparse
import os
import re
import subprocess
import sys
import tempfile
import xml.etree.ElementTree as ET
from pathlib import Path

HERE = Path(__file__).resolve().parent
DEVICE = HERE.parent
HOST_DIR = Path("device/motorola/scout")
VENDOR_DIR = Path("vendor/motorola/scout")
KERNEL_DIR = Path("device/motorola/scout-kernel")


def git(repo, *args, **overrides):
    proc = subprocess.run(["git", "-C", str(repo), *map(str, args)],
                          env={**os.environ, **overrides}, capture_output=True, text=True)
    if proc.returncode:
        raise ValueError(f"{repo}: git {args[0]} failed. {proc.stderr.strip()}")
    return proc.stdout.strip()


def public_projects():
    nodes = ET.parse(HERE / "scout.xml").getroot()
    pins = {}
    for node in nodes:
        if node.tag not in ("project", "extend-project"):
            continue
        path, revision = node.attrib["path"], node.attrib["revision"]
        if (path in pins or not re.fullmatch(r"[A-Za-z0-9_-]+(?:/[A-Za-z0-9_-]+)+", path)
                or not re.fullmatch(r"[0-9a-f]{40}", revision)
                or path.startswith(("vendor/motorola/", "device/motorola/"))):
            raise ValueError(f"Invalid or duplicate public project {path}")
        pins[path] = revision
    patches = {p.stem: p for p in (HERE / "patches").glob("*.patch")}
    targets = {p: patches[p.replace("/", "_")] for p in pins if p.replace("/", "_") in patches}
    if len(targets) != len(patches) or len(targets) != 12 or len(pins) != 14:
        raise ValueError("Incomplete public project list or patch set")
    return pins, targets


def published_forks():
    """Map each reviewed upstream revision to its pre-patched Scout commit."""
    manifest = ET.parse(HERE / "scout_forks.xml")
    return {node.attrib["path"]: (node.attrib["base-rev"], node.attrib["revision"])
            for node in manifest.findall("extend-project")}


def clean_head(repo):
    if not (repo / ".git").exists():
        raise ValueError(f"{repo}: missing checkout. Install scout.xml and sync first")
    if git(repo, "status", "--porcelain", "--untracked-files=normal"):
        raise ValueError(f"{repo}: save local edits and untracked files before preparing")
    for marker in ("MERGE_HEAD", "CHERRY_PICK_HEAD", "REVERT_HEAD", "rebase-merge", "rebase-apply"):
        if (repo / git(repo, "rev-parse", "--git-path", marker)).exists():
            raise ValueError(f"{repo}: finish the existing Git operation first")
    return git(repo, "rev-parse", "HEAD")


def patched_tree(repo, rev, patch):
    # An isolated index allows a full preflight and an exact repeat-run check.
    with tempfile.TemporaryDirectory(prefix="scout-index-") as tmp:
        env = {"GIT_INDEX_FILE": str(Path(tmp) / "index")}
        git(repo, "read-tree", rev, **env)
        git(repo, "apply", "--cached", "--whitespace=error", patch, **env)
        return git(repo, "write-tree", **env)


def prepare(root, apply=False, ready=False):
    pins, patches = public_projects()
    forks = published_forks()
    todo = []
    for path, rev in pins.items():
        repo = root / path
        head = clean_head(repo)
        if path in patches and forks.get(path) == (rev, head):
            # A fork may contain several commits. Only accept its exact pin and
            # check the patch in reverse without modifying the index or worktree.
            git(repo, "apply", "--cached", "--reverse", "--check", patches[path])
            print(f"Verified published {path} at {head[:12]}")
            continue
        if head != rev and (path not in patches or
                            git(repo, "show", "-s", "--format=%P", head) != rev):
            raise ValueError(f"{path}: expected {rev}, got {head}. Check your manifest and sync")
        if path not in patches:
            continue
        tree = patched_tree(repo, rev, patches[path])
        if head == rev:
            git(repo, "read-tree", "--dry-run", "-m", "-u", rev, tree)
            todo.append((path, rev, tree))
        elif git(repo, "rev-parse", "HEAD^{tree}") != tree:
            raise ValueError(f"{path}: local commit differs from the pinned Scout changes")
    if todo and not apply:
        raise ValueError("Pending changes. Run with --apply for " + ", ".join(t[0] for t in todo))
    for path, rev, tree in todo:
        repo = root / path
        if clean_head(repo) != rev:
            raise ValueError(f"{repo}: checkout changed during preparation")
        stamp = git(repo, "show", "-s", "--format=%cI", rev)
        commit = git(repo, "-c", "user.name=Scout Build", "-c", "user.email=scout@localhost",
                     "commit-tree", tree, "-p", rev, "-m", f"scout: adapt {path} for Halcyon 17.0",
                     "-m", "Based on the public Motorola Scout bring-up series. "
                     "See device/motorola/scout/halcyon/patches for credits.",
                     GIT_AUTHOR_DATE=stamp, GIT_COMMITTER_DATE=stamp)
        # Leave named branches and the user's existing commits alone.
        git(repo, "switch", "--detach", "--no-overwrite-ignore", commit)
        if clean_head(repo) != commit or git(repo, "rev-parse", "HEAD^{tree}") != tree:
            raise ValueError(f"{path}: result verification failed")
        print(f"Applied {path} at {commit[:12]}")
    print(f"Verified {len(pins)} public revisions and {len(patches)} patched trees")
    if ready:
        check_inputs(root)


def materialized(path):
    if not path.is_file() or not path.stat().st_size:
        raise ValueError(f"{path}: missing or empty")
    with path.open("rb") as stream:
        if stream.read(44).startswith(b"version https://git-lfs.github.com/spec/"):
            raise ValueError(f"{path}: Git LFS pointer. Fetch the object in its private checkout")


def enabled(name):
    value = os.environ.get(name, "false")
    if value not in ("true", "false"):
        raise ValueError(f"{name} must be true or false")
    return value == "true"


def check_inputs(root):
    """Local checks only. No proprietary content is copied or printed."""
    device, vendor, kernel = root / HOST_DIR, root / VENDOR_DIR, root / KERNEL_DIR
    if not (kernel / "kernel").is_file():
        kernel = device / "prebuilts"
    for name in ("Android.bp", "BoardConfigVendor.mk", "scout-vendor.mk"):
        materialized(vendor / name)
    for name in ("kernel", "boot.img", "dtbo.img", "system_dlkm.img"):
        materialized(kernel / name)
    dtbs = list((kernel / "dtb").glob("*.dtb"))
    if not dtbs:
        raise ValueError(f"{kernel}/dtb: missing DTB files")
    for dtb in dtbs:
        materialized(dtb)
    for name, location in [("vendor_ramdisk", "vendor_ramdisk"),
                           ("vendor_ramdisk_recovery", "vendor_ramdisk"),
                           ("recovery.touch", "vendor_dlkm")]:
        for line in (device / ("modules.load." + name)).read_text().splitlines():
            module = line.split("#")[0].strip()
            if module:
                materialized(kernel / "modules" / location / Path(module).name)
    if enabled("SCOUT_SCOUTDROP"):
        extras = vendor / "scoutdrop"
        materialized(extras / "vendor_dlkm.img")
        materialized(extras / "SHA256SUMS")
        subprocess.run(["sha256sum", "--quiet", "-c", "SHA256SUMS"], cwd=extras, check=True)
    else:
        materialized(kernel / "vendor_dlkm.img")
    if enabled("SCOUT_CSOT_HDR"):
        module = "dsi-panel-mot-csot-nt37706-667-1220x2712-dphy-vdo-120hz.ko"
        for path in ("vendor_ramdisk", "csot_hdr"):
            materialized(kernel / "modules" / path / module)
    for repo in (vendor, kernel):
        if (repo / ".git").exists() and (repo / ".gitattributes").exists():
            pointers = git(repo, "lfs", "ls-files", "--name-only")
            for name in pointers.splitlines():
                materialized(repo / name)
    if enabled("WITH_GMS"):
        materialized(root / "vendor/gms/config.mk")
    for name in ("vendor/halcyon/config/common.mk", "vendor/halcyonui/config.mk",
                 "vendor/halcyon/build/tasks/carthage.mk", "build/envsetup.sh"):
        materialized(root / name)
    release = (root / "vendor/halcyon/vars/aosp_target_release").read_text()
    if not re.search(r"^aosp_target_release=cp2a\s*$", release, re.M):
        raise ValueError("Unexpected target release. Recheck the Halcyon revision")
    print("Required local images, module lists, build configuration and LFS pointers checked")


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    mode = parser.add_mutually_exclusive_group()
    mode.add_argument("--apply", action="store_true", help="prepare all clean public projects")
    mode.add_argument("--ready", action="store_true", help="also check local build inputs")
    args = parser.parse_args()
    root = Path.cwd().resolve()
    if (root / HOST_DIR).resolve() != DEVICE:
        parser.error("run from the Android source root with this tree at device/motorola/scout")
    try:
        prepare(root, args.apply, args.ready)
    except (OSError, ValueError, ET.ParseError, subprocess.CalledProcessError) as exc:
        sys.exit(f"Scout: {exc}")


if __name__ == "__main__":
    main()
