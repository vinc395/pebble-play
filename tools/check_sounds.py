"""Check the WAV resources with only the Python standard library."""
import array
import hashlib
import sys
import wave
from pathlib import Path

base = Path(__file__).resolve().parents[1] / "app/src/main/res/raw"
expected = {f"say_{lang}_{key}" for lang in ("en", "cmn", "yue") for key in range(17)}
expected.update(f"key_{bank}_{key}" for bank in range(2) for key in range(8))
found = {p.stem for p in base.glob("*.wav")}
assert expected == found, "Mismatched audio resources " + str(expected ^ found)
hashes = set()
for name in sorted(found):
    with wave.open(str(base / (name + ".wav")), "rb") as f:
        assert f.getparams()[:3] == (1, 2, 22050), name
        assert .12 < f.getnframes() / f.getframerate() < 3, name
        raw = f.readframes(f.getnframes())
        samples = array.array("h", raw)
        if sys.byteorder == "big":
            samples.byteswap()
        assert max(abs(x) for x in samples) > 12000, name
        hashes.add(hashlib.sha256(raw).digest())
assert len(hashes) == len(found), "There are duplicate audio recordings."
print("Verified 51 spoken words and 16 isolated keys.")
