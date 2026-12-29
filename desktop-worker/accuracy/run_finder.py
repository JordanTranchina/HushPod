"""Run the worker's own pipeline over the test episodes and save one analysis bundle for each.

Settings match the cloud worker (Parakeet TDT 0.6B v3, 30 s windows, neural speaker model) but use the CPU
build of the speech model and no forced word alignment, unless those packages are installed.

Build llama-cpp-python with CMAKE_ARGS="-DGGML_NATIVE=OFF" on Intel CPUs with AMX. A native build shares the
AMX tile state with ONNX Runtime in the same process, and then returns wrong sentence vectors with no error.

Usage: python run_finder.py WORK_DIR MODELS_DIR [episode id ...]
"""
from __future__ import annotations

import json
import os
import sys
import time
from pathlib import Path

os.environ.setdefault("HUSHCAST_ASR_ENGINE", "parakeet")
os.environ.setdefault("HUSHCAST_DIARIZER", "neural")
os.environ.setdefault("HUSHCAST_DIARIZER_THRESHOLD", "0.58")
sys.path.insert(0, str(Path(__file__).resolve().parents[1]))

import numpy as np  # noqa: E402

from hushpod_worker import asr_parakeet, pipeline  # noqa: E402

captured: dict[str, np.ndarray] = {}


def _hook() -> None:
    """Keep the model output so that threshold and boundary changes can be replayed without a new scan."""
    decode = pipeline.decode_ad_segments

    def keep(probs, segments):
        captured["probs"] = np.array(probs)
        return decode(probs, segments)

    pipeline.decode_ad_segments = keep
    transcribe = asr_parakeet.ParakeetTranscriber.transcribe
    asr_parakeet.ParakeetTranscriber.transcribe = lambda self, pcm, **kw: transcribe(
        self, pcm, **{"chunk_sec": 30.0, "overlap_sec": 3.0, **kw})


def main() -> None:
    work, models = Path(sys.argv[1]), Path(sys.argv[2])
    out = work / "predictions"
    out.mkdir(exist_ok=True)
    _hook()
    backend = pipeline.LocalMlBackend(models)
    for ep in json.loads((work / "manifest.json").read_text()):
        if (len(sys.argv) > 3 and ep["id"] not in sys.argv[3:]) or (out / f"{ep['id']}.json").exists():
            continue
        t0 = time.monotonic()
        bundle, emb = backend.analyze_with_embeddings(
            audio_path=work / "ads" / f"{ep['id']}.mp3", file_sha256=ep["sha256"], episode_id=ep["id"],
            feed_transcript_raw=None, feed_transcript_mime="", on_progress=lambda *a: None,
            episode_title=ep["title"], podcast_title=ep["show"])
        np.savez_compressed(out / f"{ep['id']}.npz", emb=emb, **captured)
        (out / f"{ep['id']}.json").write_text(bundle.model_dump_json())
        print(f"{ep['id']}: {ep['duration']:.0f} s of audio in {time.monotonic() - t0:.0f} s", flush=True)


if __name__ == "__main__":
    main()
