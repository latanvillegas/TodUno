#!/usr/bin/env python3
"""Build original Spanish speech clips. Only compressed PCM data is packaged, not eSpeak."""
import gzip
import hashlib
import json
import math
from pathlib import Path
import shutil
import struct
import subprocess
import tempfile
import unicodedata
import wave

ROOT = Path(__file__).resolve().parents[1]
OUT = ROOT / "app/src/main/assets/voice_basic"
RATE = 16000
MAX_BANK = 1_500_000
WORDS = """la hora local es horas y minutos de mañana tarde noche hoy será lunes martes miércoles jueves viernes sábado domingo enero febrero marzo abril mayo junio julio agosto septiembre octubre noviembre diciembre fase lunar calculada para luna nueva creciente cuarto gibosa llena menguante con por ciento iluminación distancia geocéntrica estimada kilómetros próxima el resultado calculadora menos coma mil hola soy asistente voz TodUno temporizador iniciado finalizado consulta respuesta en pantalla prueba uno un a pe eme ciento"""
def key(word):
    return "".join(c for c in unicodedata.normalize("NFD", word.lower()) if not unicodedata.combining(c))
clips = {"w_" + key(word): word for word in WORDS.split()}
for n in list(range(30)) + list(range(30,100,10)) + list(range(100,1000,100)):
    clips[f"n{n}"] = str(n)
LUT = [round(128 + 127 * math.copysign(math.log1p(255 * abs(x) / 32768) / math.log(256), x)) for x in range(-32768, 32768)]
def convert(wav_path):
    with wave.open(str(wav_path), "rb") as w:
        assert w.getnchannels() == 1 and w.getsampwidth() == 2
        hz = w.getframerate()
        raw = w.readframes(w.getnframes())
    values = list(struct.unpack("<" + "h" * (len(raw)//2), raw))
    voiced = [i for i,x in enumerate(values) if abs(x) > 180]
    if not voiced:
        raise ValueError("Silent voice clip")
    values = values[max(0, voiced[0]-hz*15//1000):min(len(values), voiced[-1]+hz*35//1000+1)]
    out = []
    for i in range(len(values)*RATE//hz):
        pos = i*hz
        left, frac = divmod(pos, RATE)
        a, b = values[left], values[min(left+1, len(values)-1)]
        out.append((a*(RATE-frac)+b*frac)//RATE)
    if not out or len(out) > RATE*6:
        raise ValueError("Unexpected voice clip duration")
    return bytes(LUT[x + 32768] for x in out)
def main():
    synth = shutil.which("espeak")
    if not synth:
        raise SystemExit("Install espeak (build-time only), then rerun this script.")
    OUT.mkdir(parents=True, exist_ok=True)
    manifest = {}
    with tempfile.TemporaryDirectory() as tmp:
        for name, phrase in sorted(clips.items()):
            path = Path(tmp)/"clip.wav"
            subprocess.run([synth, "-v", "es-la", "-s", "155", "-w", str(path), phrase], check=True)
            data = gzip.compress(convert(path), compresslevel=9, mtime=0)
            (OUT / (name+".ulaw.bin")).write_bytes(data)
            manifest[name+".ulaw.bin"] = hashlib.sha256(data).hexdigest()
    for path in sorted(set(OUT.glob("*.gz")) | set(OUT.glob("*.ulaw.bin"))):
        if path.name not in manifest:
            path.unlink()
    total = sum((OUT/name).stat().st_size for name in manifest)
    if total > MAX_BANK:
        raise ValueError(f"Basic voice exceeds {MAX_BANK}: {total}")
    (OUT/"manifest.json").write_text(json.dumps({"sample_rate":RATE,"encoding":"mu-law-centered-8","clips":manifest}, sort_keys=True)+"\n", encoding="utf-8")
    print(f"Basic Spanish speech bank: {len(manifest)} clips, {total} compressed bytes")
if __name__ == "__main__":
    main()
