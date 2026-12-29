# Ad skip accuracy test

This folder measures the worker's ad finder on 31 real episodes (25.8 hours) from 9 shows. It holds ad times and
episode links only. Podcast audio and transcripts must stay out of the repository.

## Metrics

- **Content lost:** seconds that HushPod skips but that are not a sponsor ad, for each hour of audio. Main limit.
- **Ads missed:** seconds of sponsor ads that still play, for each hour of audio.

Skipped seconds of other labeled parts, such as "We'll be right back", are reported separately (`other_skipped`).

## Baseline (worker 1.2.4, draft labels)

| | Episodes | Hours | Content lost (s/h) | Ads missed (s/h) |
|---|---|---|---|---|
| All | 31 | 25.8 | 4.5 | 1.5 |
| `tune` | 21 | 16.6 | 5.5 | 1.0 |
| `final` | 10 | 9.2 | 2.6 | 2.4 |

Use `tune` to compare changes. Use `final` only to confirm a change that you want to keep.

Limits of this baseline:

- No person has checked the labels yet. The label author could see the model output while labeling.
- 26 of the 91 ads have edges from the same transcript that the ad finder uses, so their edge errors look too small.
- The transcripts were searched for ad words and model hits, not read in full. An ad with neither would be missed.
- It ran on a CPU with the int8 Parakeet 0.6B v3 model, no forced word alignment, and no matching of repeated audio
  between episodes. The cloud worker has all of these. The smaller on-phone speech model was not measured.

## BLAB cross-check

19 podcasts (21.4 hours) from the public BLAB set gave 85 s/h of ads missed and 9.9 s/h of content lost. Do not compare
this with the baseline. BLAB has no audio files, and its text has no punctuation, so the ad finder had no sound
features and poor sentence splits. BLAB also counts self-promotion as ads. Many of the misses were casual sponsor reads
by the host, which the 9 shows here rarely have. BLAB's card permits evaluation only, so do not train on it.

## Labels

`labels.json` has the class, start and end of each part. `basis` tells how the time was found:

- `audio`: difference between a copy with inserted ads and a copy without (see `fetch.py`, `find_inserts.py`), extended
  to the full ad sentence where the edge fell inside one.
- `transcript`: read from the transcript, for ads that are in both copies.

The times are valid only for the file with the given `sha256`. Hosts change the inserted ads, so a new download needs
new labels. `score.py` stops if the file is different.

## Run

```bash
python accuracy/fetch.py WORK_DIR
python accuracy/find_inserts.py WORK_DIR
python accuracy/run_finder.py WORK_DIR MODELS_DIR
python accuracy/score.py --predictions WORK_DIR/predictions --split tune
```

On an Intel CPU with AMX, build `llama-cpp-python` with `CMAKE_ARGS="-DGGML_NATIVE=OFF"`. With a native build, episodes
after the first one in a process got wrong sentence vectors, with no error, and the ad finder missed their ads.
