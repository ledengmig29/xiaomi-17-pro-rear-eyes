"""Build and debug-sign the offline rear-display app with Android SDK tools."""
import os
from pathlib import Path
import shutil
import subprocess
import tempfile
import zipfile

ROOT = Path(__file__).resolve().parent
OUTPUT = ROOT / "build" / "RearEyes-17Pro.apk"


def run(*args):
    subprocess.run([str(arg) for arg in args], check=True)


def build():
    sdk_home = os.environ.get("ANDROID_HOME") or os.environ.get("ANDROID_SDK_ROOT")
    if not sdk_home:
        raise SystemExit("Set ANDROID_HOME to your Android SDK directory.")
    sdk = Path(sdk_home)
    tools = sdk / "build-tools" / "35.0.0"
    android_jar = sdk / "platforms" / "android-35" / "android.jar"
    if not (tools / "lib" / "d8.jar").is_file() or not android_jar.is_file():
        raise SystemExit("Install Android SDK Platform 35 and Build-Tools 35.0.0.")
    java_home = os.environ.get("JAVA_HOME")
    javac = shutil.which("javac")
    if not java_home and not javac:
        raise SystemExit("Set JAVA_HOME to a JDK or put javac on PATH.")
    jdk = Path(java_home) / "bin" if java_home else Path(javac).resolve().parent
    suffix = ".exe" if os.name == "nt" else ""

    key_home = Path(os.environ.get("LOCALAPPDATA") or os.environ.get("XDG_DATA_HOME") or Path.home() / ".local" / "share")
    key = key_home / "RearEyes17Pro" / "development.jks"
    key.parent.mkdir(parents=True, exist_ok=True)
    if not key.exists():
        run(jdk / ("keytool" + suffix), "-genkeypair", "-keystore", key,
            "-storepass", "android", "-keypass", "android", "-alias", "reareyes",
            "-keyalg", "RSA", "-keysize", "2048", "-validity", "10000", "-dname", "CN=Local Rear Eyes")

    OUTPUT.parent.mkdir(exist_ok=True)
    with tempfile.TemporaryDirectory(dir=OUTPUT.parent) as tmp:
        work = Path(tmp)
        classes = work / "classes"
        classes.mkdir()
        run(jdk / ("javac" + suffix), "-encoding", "UTF-8", "-source", "8", "-target", "8",
            "-bootclasspath", os.pathsep.join(map(str, (android_jar, tools / "core-lambda-stubs.jar"))), "-d", classes, *sorted((ROOT / "src").glob("*.java")))
        java = jdk / ("java" + suffix)
        run(java, "-cp", tools / "lib" / "d8.jar", "com.android.tools.r8.D8",
            "--min-api", "30", "--lib", android_jar, "--output", work, *sorted(classes.rglob("*.class")))
        unsigned = work / "base.apk"
        run(tools / ("aapt2" + suffix), "link", "-I", android_jar, "--manifest",
            ROOT / "AndroidManifest.xml", "-A", ROOT / "assets", "-o", unsigned)
        with zipfile.ZipFile(unsigned, "a") as apk:
            apk.write(work / "classes.dex", "classes.dex")
            apk.write(ROOT / "LICENSE", "assets/LICENSE.txt")
        aligned = work / "aligned.apk"
        run(tools / ("zipalign" + suffix), "-f", "4", unsigned, aligned)
        signer = [java, "-jar", tools / "lib" / "apksigner.jar"]
        signed = work / OUTPUT.name
        run(*signer, "sign", "--v4-signing-enabled", "false", "--ks", key,
            "--ks-key-alias", "reareyes", "--ks-pass", "pass:android", "--out", signed, aligned)
        run(*signer, "verify", signed)
        signed.replace(OUTPUT)
    print(OUTPUT)


if __name__ == "__main__":
    build()
