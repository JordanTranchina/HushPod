from __future__ import annotations

import sys
from pathlib import Path

import pytest

sys.path.insert(0, str(Path(__file__).resolve().parents[1] / "accuracy"))

from score import merge, score_episode, subtract, summarize  # noqa: E402


def test_merge_and_subtract() -> None:
    assert merge([(5, 6), (0, 2), (1, 3), (4, 4)]) == [(0, 3), (5, 6)]
    assert subtract([(0, 10), (20, 30)], [(2, 4), (9, 22), (29, 40)]) == [(0, 2), (4, 9), (22, 29)]


def test_score_separates_lost_content_from_skipped_promos() -> None:
    labels = [
        {"start": 10, "end": 40, "class": "sponsor_ad"},
        {"start": 40, "end": 50, "class": "house_promo"},
    ]
    s = score_episode(labels, [(15, 55)])
    assert (s["ad_sec"], s["hit_sec"], s["missed_sec"]) == (30, 25, 5)
    assert s["other_skipped_sec"] == 10 and s["content_lost_sec"] == 5
    total = summarize([{"duration": 1800, **s}])
    assert total["content_lost_per_hour"] == pytest.approx(10)
    assert total["ads_missed_per_hour"] == pytest.approx(10)


def test_ad_free_episode_counts_only_lost_content() -> None:
    s = score_episode([], [(1, 4)])
    assert s["content_lost_sec"] == 3 and s["missed_sec"] == 0
