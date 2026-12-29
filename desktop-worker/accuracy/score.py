"""Score ad predictions against labels, in seconds per hour of audio.

Same interval arithmetic as AdEvaluationHarness.kt. Two main numbers:
  content lost = auto-skipped seconds that are not a sponsor ad and not another labeled non-show part
  ads missed   = labeled sponsor-ad seconds that are not auto-skipped

Usage: python score.py --labels labels.json --predictions DIR [--json out.json]
DIR holds one <episode id>.json analysis bundle for each episode.
"""
from __future__ import annotations

import argparse
import json
from collections import defaultdict
from pathlib import Path

Span = tuple[float, float]


def merge(spans: list[Span]) -> list[Span]:
    out: list[Span] = []
    for a, b in sorted(s for s in spans if s[1] > s[0]):
        if out and a <= out[-1][1]:
            out[-1] = (out[-1][0], max(out[-1][1], b))
        else:
            out.append((a, b))
    return out


def total(spans: list[Span]) -> float:
    return sum(b - a for a, b in spans)


def subtract(a: list[Span], b: list[Span]) -> list[Span]:
    """Parts of `a` that `b` does not cover. Both inputs must be merged."""
    out: list[Span] = []
    for s, e in a:
        for bs, be in b:
            if be <= s or bs >= e:
                continue
            if bs > s:
                out.append((s, bs))
            s = max(s, be)
            if s >= e:
                break
        if s < e:
            out.append((s, e))
    return out


def score_episode(labels: list[dict], skips: list[Span]) -> dict:
    ads = merge([(x["start"], x["end"]) for x in labels if x["class"] == "sponsor_ad"])
    other = merge([(x["start"], x["end"]) for x in labels if x["class"] != "sponsor_ad"])
    skips = merge(skips)
    not_ad = subtract(skips, ads)
    lost = subtract(not_ad, other)
    missed = subtract(ads, skips)
    return {
        "ad_sec": total(ads),
        "skipped_sec": total(skips),
        "hit_sec": total(ads) - total(missed),
        "missed_sec": total(missed),
        "content_lost_sec": total(lost),
        "other_skipped_sec": total(not_ad) - total(lost),
        "missed": missed,
        "content_lost": lost,
    }


def auto_skips(bundle: dict) -> list[Span]:
    return [
        (a["startMs"] / 1000.0, a["endMs"] / 1000.0)
        for a in bundle["adSegments"]
        if a["isHighConfidence"] and a["adClass"] == "sponsor_ad"
    ]


def summarize(rows: list[dict]) -> dict:
    hours = sum(r["duration"] for r in rows) / 3600.0
    s = {k: sum(r[k] for r in rows) for k in (
        "ad_sec", "skipped_sec", "hit_sec", "missed_sec", "content_lost_sec", "other_skipped_sec")}
    p = s["hit_sec"] / s["skipped_sec"] if s["skipped_sec"] else 1.0
    r = s["hit_sec"] / s["ad_sec"] if s["ad_sec"] else 1.0
    return {
        "episodes": len(rows),
        "hours": hours,
        "content_lost_per_hour": s["content_lost_sec"] / hours,
        "ads_missed_per_hour": s["missed_sec"] / hours,
        "other_skipped_per_hour": s["other_skipped_sec"] / hours,
        "ad_per_hour": s["ad_sec"] / hours,
        "recall": r,
        "precision": p,
        "f1": 2 * p * r / (p + r) if p + r else 0.0,
    }


def main() -> None:
    ap = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    ap.add_argument("--labels", type=Path, default=Path(__file__).with_name("labels.json"))
    ap.add_argument("--predictions", type=Path, required=True)
    ap.add_argument("--split", choices=("tune", "final"), help="score only one part of the set")
    ap.add_argument("--json", type=Path)
    args = ap.parse_args()

    rows = []
    for ep in json.loads(args.labels.read_text())["episodes"]:
        if args.split and ep["split"] != args.split:
            continue
        path = args.predictions / f"{ep['id']}.json"
        if not path.exists():
            raise SystemExit(f"no prediction for {ep['id']}")
        bundle = json.loads(path.read_text())
        if bundle["fileSha256"] != ep["sha256"]:
            raise SystemExit(f"{ep['id']}: prediction is for a different audio file, so the times do not match")
        rows.append({"id": ep["id"], "show": ep["show"], "duration": ep["duration"],
                     **score_episode(ep["spans"], auto_skips(bundle))})

    by_show = defaultdict(list)
    for r in rows:
        by_show[r["show"]].append(r)
    report = {"all": summarize(rows), "shows": {k: summarize(v) for k, v in by_show.items()}, "episodes": rows}

    print(f"{'':24}{'hours':>6}{'lost s/h':>10}{'missed s/h':>12}{'recall':>8}{'prec.':>8}")
    for name, s in [("ALL", report["all"]), *sorted(report["shows"].items())]:
        print(f"{name:24}{s['hours']:6.1f}{s['content_lost_per_hour']:10.1f}{s['ads_missed_per_hour']:12.1f}"
              f"{s['recall']:8.3f}{s['precision']:8.3f}")
    print("\nLargest errors:")
    errs = [(b - a, "lost", r["id"], a, b) for r in rows for a, b in r["content_lost"]]
    errs += [(b - a, "missed", r["id"], a, b) for r in rows for a, b in r["missed"]]
    for d, kind, i, a, b in sorted(errs, reverse=True)[:25]:
        print(f"  {kind:7}{d:7.1f} s  {i}  {a:.1f}-{b:.1f}")
    if args.json:
        args.json.write_text(json.dumps(report, indent=1))


if __name__ == "__main__":
    main()
