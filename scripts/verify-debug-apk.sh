#!/usr/bin/env bash
set -euo pipefail
apk=app/build/outputs/apk/debug/app-debug.apk
tools="$ANDROID_HOME/build-tools/36.0.0"
mkdir -p quality-reports
"$tools/apksigner" verify --verbose --print-certs "$apk" | tee quality-reports/apk-signature.txt
grep -F 'CN=Android Debug' quality-reports/apk-signature.txt
"$tools/aapt" dump badging "$apk" >quality-reports/apk-badging.txt
grep -F "package: name='com.awasigogera.voicecalculator' versionCode='1' versionName='1.0'" quality-reports/apk-badging.txt
"$tools/aapt" dump permissions "$apk" >quality-reports/apk-permissions.txt
if grep -Fq android.permission.INTERNET quality-reports/apk-permissions.txt; then
  echo "::error::APK declares INTERNET"
  exit 1
fi
python3 -B - "$apk" <<'PY'
import hashlib
import sys
from pathlib import Path
from zipfile import ZipFile

with ZipFile(sys.argv[1]) as apk:
    assert apk.testzip() is None
    expected = set()
    for line in Path("app/speech-files.sha256").read_text().splitlines():
        digest, size, path = line.split("  ")
        entry = "assets/" + path
        expected.add(entry)
        with apk.open(entry) as model:
            assert apk.getinfo(entry).file_size == int(size), entry
            actual = hashlib.sha256()
            for block in iter(lambda: model.read(1024 * 1024), b""):
                actual.update(block)
            assert actual.hexdigest() == digest, entry
    assert expected == {n for n in apk.namelist() if n.startswith("assets/models/")}
    for abi in ("arm64-v8a", "x86_64"):
        for lib in ("libsherpa-onnx-jni.so", "libonnxruntime.so"):
            assert apk.getinfo(f"lib/{abi}/{lib}").file_size > 0
    for notice in Path("app/offline-speech/assets/speech-notices").iterdir():
        assert apk.read("assets/speech-notices/" + notice.name) == notice.read_bytes()
print("Verified 10 packaged model hashes, notice bytes and ARM64/x86_64 JNI libraries")
PY
mkdir -p apk-delivery
cp "$apk" apk-delivery/Voice-Calculator-debug.apk
(cd apk-delivery && sha256sum Voice-Calculator-debug.apk > SHA256SUMS.txt)
