#!/usr/bin/env python3
"""Prevent accidentally repackaging an inference runtime or model into TodUno."""
from pathlib import Path
import sys
import zipfile

apk = Path(sys.argv[1])
# Preview-28 archive was about 2.96 MB; 8 MiB leaves substantial growth headroom.
if apk.stat().st_size > 8 * 1024 * 1024:
    raise SystemExit(f"APK exceeds lightweight budget: {apk.stat().st_size} bytes")
with zipfile.ZipFile(apk) as z:
    for entry in z.infolist():
        name = entry.filename.lower()
        if name.endswith((".so", ".onnx", ".ggml", ".gguf", ".tflite", ".ort", ".npz")):
            raise SystemExit("Unexpected embedded runtime/model: " + name)
        if name.startswith("assets/") and any(x in name for x in ("sherpa-onnx", "onnxruntime", "voice-native-notices", "voice_models")):
            raise SystemExit("Unexpected voice engine asset: " + name)
print(f"Lightweight APK verified: {apk.stat().st_size} bytes; no native libraries or model files.")
