"""Rebuild the bundled speech and individual instrument tones offline. Python 3.10+."""
from pathlib import Path
import math
import os
import shutil
import subprocess
import struct
import tempfile
import wave

OUT = Path(__file__).resolve().parents[1] / "app/src/main/res/raw"
OUT.mkdir(parents=True, exist_ok=True)
EN = "red orange yellow green blue purple pink one two three four five six seven eight nine ten".split()
ZH = "紅色 橙色 黃色 綠色 藍色 紫色 粉紅色 一 二 三 四 五 六 七 八 九 十".split()
RATE = 22050

def save(name, samples):
    peak = max(abs(x) for x in samples)
    assert peak and len(samples) > RATE * .12
    with wave.open(str(OUT / (name + ".wav")), "wb") as dest:
        dest.setparams((1, 2, RATE, 0, "NONE", "NONE"))
        dest.writeframes(b"".join(struct.pack("<h", round(x * 23500 / peak)) for x in samples))

def speech():
    engine = shutil.which("espeak-ng")
    if not engine:
        raise SystemExit("Install eSpeak NG 1.52.0 to render the words.")
    options = ["--path=" + os.environ["ESPEAK_DATA_PARENT"]] if "ESPEAK_DATA_PARENT" in os.environ else []
    with tempfile.TemporaryDirectory() as temp:
        wav = Path(temp) / "word.wav"
        for voice, words in [("en-gb", EN), ("cmn", ZH), ("yue", ZH)]:
            for i, word in enumerate(words):
                subprocess.run([engine, *options, "-s", "132", "-p", "63", "-v", voice,
                                "-w", str(wav), word], check=True)
                with wave.open(str(wav), "rb") as source:
                    assert source.getparams()[:3] == (1, 2, RATE)
                    samples = [x[0] for x in struct.iter_unpack("<h", source.readframes(source.getnframes()))]
                while samples and abs(samples[-1]) < 8:
                    samples.pop()
                save(f"say_{voice.split('-')[0]}_{i}", samples + [0]*550)

def instrument():
    # One isolated key per file. No timing sequence, auto-play or melody.
    for i, offset in enumerate([0,2,4,5,7,9,11,12]):
        freq = 261.626 * 2 ** (offset / 12)
        for kind in range(2):
            samples = []
            for j in range(int(.78 * RATE)):
                t = j / RATE
                a = 2 * math.pi * freq * t
                if kind == 0:
                    value = math.sin(a) + .34 * math.sin(3.98*a) * math.exp(-10*t)
                    value *= math.exp(-5*t)
                else:
                    value = math.sin(a + .25*math.sin(2*a)) + .35*math.sin(a*2.002)
                    value *= math.exp(-3.7*t)
                samples.append(value * min(1, t*180, (.78-t)*50))
            save(f"key_{kind}_{i}", samples)

if __name__ == "__main__":
    speech()
    instrument()
