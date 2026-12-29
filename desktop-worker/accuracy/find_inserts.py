"""Find ads that the host inserted at download time, by comparing the copy with ads to the copy without.

Both copies become 100 ms spectrum frames. The search walks through them together; where they stop matching,
it looks ahead in the copy with ads for the place where the other copy continues. The part in between is an
insert. Check each result by hand: repeated music can match in the wrong place, and an edge can be a few
seconds late where both copies have the same silence. "expected" and "found" must agree to about 1 second.

Usage: python find_inserts.py WORK_DIR [episode id ...]   (writes WORK_DIR/inserts.json)
"""

from __future__ import annotations

import json
import subprocess
import sys
from pathlib import Path

import numpy as np

SR = 8000
H = 800


def feat(p):
    x = (
        np.frombuffer(
            subprocess.run(
                ["ffmpeg", "-v", "error", "-i", str(p), "-ac", "1", "-ar", str(SR), "-f", "s16le", "-"],
                capture_output=True,
            ).stdout,
            np.int16,
        ).astype(np.float32)
        / 32768
    )
    n = len(x) // H
    f = np.empty((n, 24), np.float32)
    win = np.hanning(H)
    ed = np.geomspace(3, 400, 25).astype(int)
    ed = np.maximum(ed, np.arange(25) + 3)
    for a in range(0, n, 5000):
        P = np.abs(np.fft.rfft(x[a * H : (min(n, a + 5000)) * H].reshape(-1, H) * win)) ** 2
        f[a : a + len(P)] = np.log(np.add.reduceat(P, ed[:-1], axis=1) + 1e-5)
    f -= f.mean(1, keepdims=True)
    return f / (np.linalg.norm(f, axis=1, keepdims=True) + 1e-3)


def inserts(ad, cl):
    # walk both copies; at each step keep the current offset while a 1 s window matches, else search later offsets
    A, C = feat(ad), feat(cl)
    K = 10
    res = []
    i = c = 0

    def sim(i, c, k=K):
        k = min(k, len(A) - i, len(C) - c)
        return float((A[i : i + k] * C[c : c + k]).sum(1).mean()) if k > 0 else -1

    def slip(i, c):  # allow sub-frame drift of +-1 frame
        return max(((sim(i, c + d), -abs(d), d) for d in (0, -1, 1) if c + d >= 0))

    while i < len(A) - K and c < len(C) - K:
        s, _, d = slip(i, c)
        if s > 0.80:
            c += d
            i += 5
            c += 5
            continue
        T = C[c : c + 100]
        k = len(T)
        best = (-1, 0)
        lim = min(len(A) - k, i + 6000)
        if lim > i:
            v = np.array([0.0] * (lim - i))
            for q in range(k):
                v += (A[i + q : lim + q] * T[q]).sum(1)
            v /= k
            j = int(v.argmax())
            best = (float(v[j]), j)
        if best[0] > 0.80 and best[1] > 20:
            res.append([i / 10, (i + best[1]) / 10])
            i += best[1]
        else:
            i += 5
            c += 5
    if len(A) - i > 30 and len(C) - c <= 30:
        res.append([i / 10, len(A) / 10])
    return res


def main() -> None:
    work = Path(sys.argv[1])
    found = {}
    for ep in json.loads((work / "manifest.json").read_text()):
        if (len(sys.argv) > 2 and ep["id"] not in sys.argv[2:]) or ep["sha256"] == ep["clean_sha256"]:
            continue
        spans = inserts(work / "ads" / f"{ep['id']}.mp3", work / "clean" / f"{ep['id']}.mp3")
        found[ep["id"]] = spans
        total = sum(b - a for a, b in spans)
        print(
            f"{ep['id']}: expected {ep['duration'] - ep['clean_duration']:.1f} s, found {total:.1f} s, {spans}",
            flush=True,
        )
    (work / "inserts.json").write_text(json.dumps(found, indent=1))


if __name__ == "__main__":
    main()
