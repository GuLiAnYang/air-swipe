"""Verify the final APK, including merged library permissions and the bundled model."""
from hashlib import sha256
from pathlib import Path
import re
import sys
from zipfile import ZipFile


def verify(apk, manifest):
    manifest = "\n".join(line.strip() for line in manifest.splitlines())
    expected = {"android.permission." + name for name in (
        "CAMERA", "POST_NOTIFICATIONS", "FOREGROUND_SERVICE", "FOREGROUND_SERVICE_CAMERA"
    )}
    actual = set(re.findall(r"^uses-permission[^:]*: name='([^']+)'", manifest, re.M))
    if actual != expected:
        raise ValueError(f"Permission mismatch: {actual ^ expected}")
    for line in ("sdkVersion:'31'", "targetSdkVersion:'36'", "native-code: 'arm64-v8a'",
                 "uses-feature: name='android.hardware.camera.front'"):
        if line not in manifest.splitlines():
            raise ValueError(f"Missing APK declaration: {line}")
    if "application-debuggable" in manifest:
        raise ValueError("Debuggable APK")
    with ZipFile(apk) as files:
        model = files.read("assets/hand_landmarker.task")
        if sha256(model).hexdigest() != "fbc2a30080c3c557093b5ddfc334698132eb341044ccee322ccf8bcf3607cde1":
            raise ValueError("Unexpected packaged model")
        for name in ["lib/arm64-v8a/libmediapipe_tasks_vision_jni.so", "assets/licenses/NOTICE", "assets/licenses/LICENSE", "assets/licenses/runtime.txt"]:
            if files.getinfo(name).file_size == 0:
                raise ValueError(name)
    digest = sha256(apk.read_bytes()).hexdigest()
    apk.with_suffix(".apk.sha256").write_text(f"{digest}  {apk.name}\n", encoding="utf-8")
    print(f"APK SHA-256: {digest}")


if __name__ == "__main__":
    verify(Path(sys.argv[1]), Path(sys.argv[2]).read_text(encoding="utf-8"))
