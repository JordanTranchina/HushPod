"""Download two copies of each test episode: one with inserted ads and one without, when the host serves both.

The copy with ads is fetched with httpx's default user agent, the same as the worker, so it matches what the
worker scans. The other is fetched with curl, for which several hosts leave the inserted ads out.

A host inserts different ads on different days, so a fresh download will not match labels.json. Score only
audio whose sha256 is in labels.json; anything else needs new labels.

Usage: python fetch.py WORK_DIR   (reads episodes.json, writes WORK_DIR/{ads,clean}/ and WORK_DIR/manifest.json)
"""
from __future__ import annotations

import hashlib
import json
import subprocess
import sys
from concurrent.futures import ThreadPoolExecutor
from pathlib import Path

import httpx


def duration(path: Path) -> float:
    return float(subprocess.run(
        ["ffprobe", "-v", "error", "-show_entries", "format=duration", "-of", "csv=p=0", str(path)],
        capture_output=True, text=True, check=True).stdout)


def fetch(ep: dict, work: Path) -> dict:
    ads, clean = work / "ads" / f"{ep['id']}.mp3", work / "clean" / f"{ep['id']}.mp3"
    if not ads.exists():
        part = ads.with_suffix(".part")
        with httpx.stream("GET", ep["url"], follow_redirects=True, timeout=120) as r:
            r.raise_for_status()
            with part.open("wb") as f:
                for chunk in r.iter_bytes(1 << 20):
                    f.write(chunk)
        part.rename(ads)
    if not clean.exists():
        part = clean.with_suffix(".part")
        subprocess.run(["curl", "-fsSL", "--retry", "3", "-o", str(part), ep["url"]], check=True)
        part.rename(clean)
    sha = {k: hashlib.sha256(p.read_bytes()).hexdigest() for k, p in (("ads", ads), ("clean", clean))}
    return {**ep, "sha256": sha["ads"], "clean_sha256": sha["clean"], "duration": duration(ads),
            "clean_duration": duration(clean)}


def main() -> None:
    work = Path(sys.argv[1])
    for d in ("ads", "clean"):
        (work / d).mkdir(parents=True, exist_ok=True)
    eps = json.loads(Path(__file__).with_name("episodes.json").read_text())
    with ThreadPoolExecutor(6) as pool:
        out = list(pool.map(lambda e: fetch(e, work), eps))
    (work / "manifest.json").write_text(json.dumps(out, indent=1))
    print(f"{len(out)} episodes, {sum(e['duration'] for e in out) / 3600:.1f} hours")


if __name__ == "__main__":
    main()
