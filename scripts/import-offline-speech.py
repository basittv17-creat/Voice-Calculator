"""Import the two pinned offline packs and release runtime. No build or inference."""
import argparse
import hashlib
import shutil
import subprocess
from pathlib import Path
from tempfile import TemporaryDirectory

ROOT = Path(__file__).resolve().parent.parent
APP = ROOT / "app"
DESTINATION = APP / "offline-speech"
SHRUTI = "https://huggingface.co/udgamlabs/Shruti-ONNX/resolve/77a3b4cdb7e3c80e7ba4dc814853c8474788df97"
SHERPA = "https://github.com/k2-fsa/sherpa-onnx/releases/download/v2.0.1"
ORT_SOURCE = "https://raw.githubusercontent.com/microsoft/onnxruntime/v1.28.2"
RUNTIME = "sherpa-onnx-2.0.1.aar"
ASSETS = {
    RUNTIME: (f"{SHERPA}/{RUNTIME}", 49441341,
        "a8d09d1d32f3eb8520482c6d3d43fae674681c5b050385967c70a3c2c9bf0ee7"),
    "assets/speech-notices/Shruti-LICENSE": (f"{SHRUTI}/LICENSE", 11358,
        "cfc7749b96f63bd31c3c42b5c471bf756814053e847c10f3eb003417bc523d30"),
    "assets/speech-notices/Shruti-NOTICE": (f"{SHRUTI}/NOTICE", 1031,
        "4e2e035dfd9a58c597cb81e5d644635ce8fd2ebbd51e44cc22b8bc5bf4da8110"),
    "assets/speech-notices/sherpa-onnx-LICENSE": (
        "https://raw.githubusercontent.com/k2-fsa/sherpa-onnx/v2.0.1/LICENSE", 11358,
        "cfc7749b96f63bd31c3c42b5c471bf756814053e847c10f3eb003417bc523d30"),
    "assets/speech-notices/onnxruntime-LICENSE": (f"{ORT_SOURCE}/LICENSE", 1073,
        "2f07c72751aed99790b8a4869cf2311df85a860b22ded05fa22803587a48922c"),
    "assets/speech-notices/onnxruntime-ThirdPartyNotices.txt": (
        f"{ORT_SOURCE}/ThirdPartyNotices.txt", 325054,
        "0e07b95f3a8d6230037707c5c4a2b554d12c4cb67369669ac255635528ffcee2"),
}
FILES = {
    "preprocess.onnx", "encode.onnx", "uncached_decode.onnx", "cached_decode.onnx", "tokens.txt"
}


def entries():
    files = dict(ASSETS)
    expected_models = {f"assets/models/{lang}/{name}" for lang in ("ur", "hi") for name in FILES}
    actual_models = set()
    for line in (APP / "speech-files.sha256").read_text(encoding="utf-8").splitlines():
        digest, size, path = line.split()
        target = f"assets/{path}"
        if target not in expected_models or target in actual_models:
            raise ValueError(f"Unexpected manifest entry: {path}")
        _, lang, name = path.split("/")
        actual_models.add(target)
        files[target] = (f"{SHRUTI}/{lang}/sherpa-onnx/{name}", int(size), digest)
    if expected_models != actual_models:
        raise ValueError("Expected all five files for Urdu and for Hindi")
    return files


def verify(path, size, digest):
    if not path.is_file() or path.stat().st_size != size:
        raise ValueError(f"Incorrect file size: {path}")
    actual = hashlib.sha256()
    with path.open("rb") as source:
        for block in iter(lambda: source.read(1024 * 1024), b""):
            actual.update(block)
    if actual.hexdigest() != digest:
        raise ValueError(f"Incorrect SHA-256: {path}")


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--verify-only", action="store_true")
    args = parser.parse_args()
    files = entries()
    if not args.verify_only:
        # Stage beside the app so final replacements stay on the same filesystem.
        with TemporaryDirectory(dir=APP, prefix=".speech-import-") as temp:
            staging = Path(temp)
            for rel, (url, size, digest) in files.items():
                existing = DESTINATION / rel
                if existing.is_file():
                    verify(existing, size, digest)
                    continue
                pending = staging / rel
                pending.parent.mkdir(parents=True, exist_ok=True)
                subprocess.run([
                    "curl", "--fail", "--silent", "--show-error", "--location",
                    "--proto", "=https", "--proto-redir", "=https", "--retry", "2",
                    "--max-time", "120", "--max-filesize", str(size), "--output", str(pending), url
                ], check=True)
                verify(pending, size, digest)
            for pending in (p for p in staging.rglob("*") if p.is_file()):
                destination = DESTINATION / pending.relative_to(staging)
                destination.parent.mkdir(parents=True, exist_ok=True)
                shutil.move(pending, destination)
    for rel, (_, size, digest) in files.items():
        verify(DESTINATION / rel, size, digest)
        print(f"{size:>9}  {digest}  {rel}")


if __name__ == "__main__":
    main()
