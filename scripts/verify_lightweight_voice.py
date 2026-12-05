#!/usr/bin/env python3
"""Prevent packaging inference runtimes/models; allow only existing AndroidX native support."""
from pathlib import Path
import sys
import zipfile

MAX_APK_BYTES = 8 * 1024 * 1024
ABIS = ("arm64-v8a", "armeabi-v7a", "x86", "x86_64")
ANDROIDX_NATIVE_NAMES = ("libandroidx.graphics.path.so", "libdatastore_shared_counter.so")
ALLOWED_NATIVE_PATHS = frozenset(f"lib/{abi}/{name}" for abi in ABIS for name in ANDROIDX_NATIVE_NAMES)
MODEL_SUFFIXES = (".onnx", ".ggml", ".gguf", ".tflite", ".ort", ".npz")
VOICE_ASSET_MARKERS = ("sherpa-onnx", "onnxruntime", "voice-native-notices", "voice_models")

def verify(apk: Path) -> int:
    size = apk.stat().st_size
    if size > MAX_APK_BYTES:
        raise ValueError(f"APK exceeds lightweight budget: {size} bytes")
    native_count = 0
    with zipfile.ZipFile(apk) as z:
        for entry in z.infolist():
            name = entry.filename
            lower = name.lower()
            if lower.endswith(".so"):
                if name not in ALLOWED_NATIVE_PATHS:
                    raise ValueError("Unexpected native library: " + name)
                native_count += 1
            if lower.endswith(MODEL_SUFFIXES):
                raise ValueError("Unexpected embedded model: " + name)
            if lower.startswith("assets/") and any(x in lower for x in VOICE_ASSET_MARKERS):
                raise ValueError("Unexpected voice engine asset: " + name)
    return native_count

def main() -> int:
    apk = Path(sys.argv[1])
    try:
        native_count = verify(apk)
    except (ValueError, OSError, zipfile.BadZipFile) as failure:
        print(str(failure), file=sys.stderr)
        return 1
    print(f"Lightweight APK verified: {apk.stat().st_size} bytes; {native_count} allowed AndroidX libraries; no bundled neural runtime or model files.")
    return 0

if __name__ == "__main__":
    sys.exit(main())
