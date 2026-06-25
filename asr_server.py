"""
Local ASR server using faster-whisper.
Provides FunASR-compatible REST API for speech-to-text with timestamps.
POST /api/asr  -  multipart file upload, returns timestamped segments.
"""
import tempfile
import json
import sys
import time
from pathlib import Path
from flask import Flask, request, jsonify
from faster_whisper import WhisperModel

app = Flask(__name__)

# Model will be downloaded on first request
MODEL_SIZE = "small"
_model = None


def get_model():
    global _model
    if _model is None:
        print(f"[ASR] Loading faster-whisper model: {MODEL_SIZE} ...", flush=True)
        _model = WhisperModel(MODEL_SIZE, device="cpu", compute_type="int8")
        print(f"[ASR] Model loaded.", flush=True)
    return _model


def format_time(seconds: float) -> str:
    """Format seconds to HH:MM:SS"""
    h = int(seconds // 3600)
    m = int((seconds % 3600) // 60)
    s = int(seconds % 60)
    ms = int((seconds % 1) * 1000)
    return f"{h:02d}:{m:02d}:{s:02d}.{ms:03d}"


@app.route("/api/asr", methods=["POST"])
def transcribe():
    if "file" not in request.files:
        return jsonify({"error": "No file provided"}), 400

    file = request.files["file"]
    if file.filename == "":
        return jsonify({"error": "Empty filename"}), 400

    input_suffix = Path(file.filename).suffix or ".wav"
    with tempfile.NamedTemporaryFile(suffix=input_suffix, delete=False) as tmp:
        file.save(tmp.name)
        temp_path = Path(tmp.name)

    try:
        model = get_model()
        segments_list, info = model.transcribe(str(temp_path), beam_size=5, word_timestamps=True)

        sentences = []
        for seg in segments_list:
            sentences.append({
                "begin_time": int(seg.start * 1000),
                "end_time": int(seg.end * 1000),
                "text": seg.text.strip(),
            })

        result = {
            "sentences": sentences,
            "language": info.language,
            "duration_ms": int(info.duration * 1000),
        }
        print(f"[ASR] Transcribed {len(sentences)} segments in {info.duration:.1f}s", flush=True)
        return jsonify(result)

    except Exception as e:
        print(f"[ASR] Error: {e}", flush=True)
        return jsonify({"error": str(e)}), 500
    finally:
        try:
            temp_path.unlink()
        except Exception:
            pass


@app.route("/health", methods=["GET"])
def health():
    return jsonify({"status": "ok", "model_loaded": _model is not None})


if __name__ == "__main__":
    port = int(sys.argv[1]) if len(sys.argv) > 1 else 10095
    print(f"[ASR] Starting FunASR-compatible server on port {port} ...", flush=True)
    app.run(host="0.0.0.0", port=port, debug=False)
