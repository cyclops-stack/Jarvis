"""Build a locally signed Android APK using Android SDK tools, Java 17+ and Python 3.9+."""
import hashlib
import os
from pathlib import Path
import secrets
import subprocess
import sys
import tempfile
import urllib.request
from zipfile import ZipFile, ZIP_DEFLATED

ROOT = Path(__file__).resolve().parent
os.chdir(ROOT)
MAIN = ROOT / "app/src/main"
SRC = MAIN / "java/dev/local/jarvis"
CACHE = Path(os.environ.get("JARVIS_CACHE", ROOT / ".cache")).resolve()
BUILD = ROOT / "build"
SDK = Path(os.environ["ANDROID_HOME"])
TOOLS = Path(os.environ.get("ANDROID_BUILD_TOOLS", SDK / "build-tools/35.0.0"))
API = Path(os.environ.get("ANDROID_JAR", SDK / "platforms/android-36/android.jar"))
CENTRAL = "https://repo.maven.apache.org/maven2/"
for folder in (BUILD, CACHE):
    folder.mkdir(parents=True, exist_ok=True)


def fetch(url, digest):
    output = CACHE / url.split("/")[-1]
    if not output.is_file():
        print("Downloading", output.name, flush=True)
        urllib.request.urlretrieve(url, output)
    if hashlib.sha256(output.read_bytes()).hexdigest() != digest:
        raise ValueError("Checksum mismatch for " + str(output))
    return output


def run(*cmd, **kw):
    subprocess.run([str(x) for x in cmd], check=True, **kw)


def test_speech(tmp, ecj, classes, model):
    """Run synthetic English audio through the application's real streaming decoder."""
    desktop = [
        fetch(CENTRAL + "com/alphacephei/vosk/0.3.45/vosk-0.3.45.jar",
              "9e38e96e4448a41d889bb254b2f8424945554945c6e77e1cd97a3d8633fac2ba"),
        fetch(CENTRAL + "net/java/dev/jna/jna/5.18.1/jna-5.18.1.jar",
              "260c4b1e22b1db9e110ee441c4f13ce115f841fa48c41d78750986214b395557"),
        fetch(CENTRAL + "org/json/json/20240303/json-20240303.jar",
              "3cf6cd6892e32e2b4c1c39e0f52f5248a2f5b37646fdfbb79a66b46b618414ed")
    ]
    audio = tmp / "audio"
    audio.mkdir()
    with ZipFile(model) as zipped:
        zipped.extractall(audio)
    for name, phrase in {
        "wakeUp": "jarvis wake up", "question": "where is the nearest railway station", "direct": "jarvis what time is it", "wake": "jarvis", "time": "what time is it",
        "hey": "hey jarvis", "torch": "turn on the torch", "unlock": "jarvis unlock my phone",
        "status": "jarvis battery level", "check": "what is the time", "stop": "jarvis stop listening"
    }.items():
        pcm = subprocess.check_output(["ffmpeg", "-loglevel", "error", "-f", "lavfi", "-i",
                                       "flite=text=" + phrase + ":voice=slt", "-ar", "16000", "-f", "s16le", "-"])
        (audio / (name + ".raw")).write_bytes(bytes(8000) + pcm + bytes(54000))
    libs = os.pathsep.join(map(str, [classes, *desktop]))
    run(*ecj, "-cp", libs, "-d", audio, "tests/ChatTest.java")
    run("java", "-cp", os.pathsep.join([str(audio), libs]), "dev.local.jarvis.ChatTest")
    run(*ecj, "-bootclasspath", os.pathsep.join(map(str, [API, TOOLS / "core-lambda-stubs.jar"])),
        "-cp", libs, "-d", audio, "tests/StreamingTest.java")
    run("java", "-cp", os.pathsep.join([str(audio), libs, str(API.resolve())]),
        "dev.local.jarvis.StreamingTest", cwd=audio)


def build(tmp):
    compiler = fetch(CENTRAL + "org/eclipse/jdt/ecj/3.39.0/ecj-3.39.0.jar",
                     "01f5a92ac19bb2b3bf85e295a68f2c73c264369109158b566ce9b490af982948")
    model = fetch("https://alphacephei.com/vosk/models/vosk-model-small-en-us-0.15.zip",
                  "30f26242c4eb449f948e42cb302dd7a686cb29a3423a8367f99ff41780942498")
    hindi = fetch("https://alphacephei.com/vosk/models/vosk-model-small-hi-0.22.zip",
                  "7c50a10866889f0ac21d912c20537a055a597ed09fc1d3e5bcd798f9f0017e48")
    deps = [fetch(CENTRAL + "com/alphacephei/vosk-android/0.3.75/vosk-android-0.3.75.aar",
                  "ab2f8b91ac8051561aa325546b35fed9a68b36b8121bac5c6fb927525c4adfad"),
            fetch(CENTRAL + "net/java/dev/jna/jna/5.18.1/jna-5.18.1.aar",
                  "7f053e3ec99e14dd71259c82c1c8a02738d64a13c31226b2acc170f3060951e0")]
    ecj = ["java", "-jar", compiler, "-1.8", "-encoding", "UTF-8", "-proc:none"]
    if "--skip-tests" not in sys.argv:
        run(*ecj, "-d", tmp / "test", SRC / "Command.java", SRC / "VoiceWindow.java", SRC / "Pcm.java", SRC / "Conversation.java", SRC / "Hinglish.java", "tests/CommandTest.java")
        run("java", "-cp", tmp / "test", "dev.local.jarvis.CommandTest")
    apk = tmp / "base.apk"
    gen = tmp / "gen"
    run(TOOLS / "aapt2", "compile", "--dir", MAIN / "res", "-o", tmp / "res.zip")
    run(TOOLS / "aapt2", "link", "-I", API, "--manifest", MAIN / "AndroidManifest.xml",
        "--java", gen, "-o", apk, tmp / "res.zip")
    jars = []
    with ZipFile(apk, "a") as bundle:
        for item in deps:
            with ZipFile(item) as lib:
                dest = tmp / (item.stem + ".jar")
                dest.write_bytes(lib.read("classes.jar"))
                jars.append(dest)
                for entry in lib.namelist():
                    if entry.startswith("jni/") and entry.endswith(".so") and entry.split("/")[1] in (
                            "arm64-v8a", "armeabi-v7a", "x86", "x86_64"):
                        bundle.writestr("lib/" + entry[4:], lib.read(entry), ZIP_DEFLATED)
        bundle.write(hindi, "assets/hindi.zip")
        bundle.write(model, "assets/english.zip")
        for notice in Path("licenses").glob("*.txt"):
            bundle.write(notice, "assets/" + str(notice))
    classes = tmp / "classes"
    run(*ecj, "-bootclasspath", os.pathsep.join(map(str, [API, TOOLS / "core-lambda-stubs.jar"])),
        "-cp", os.pathsep.join(map(str, jars)), "-d", classes, MAIN / "java", gen)
    if "--test-speech" in sys.argv and "--skip-tests" not in sys.argv:
        test_speech(tmp, ecj, classes, model)
    run(TOOLS / "d8", "--release", "--min-api", "28", "--lib", API, "--output", tmp,
        *jars, *classes.rglob("*.class"))
    with ZipFile(apk, "a") as bundle:
        bundle.write(tmp / "classes.dex", "classes.dex", ZIP_DEFLATED)
    run(TOOLS / "zipalign", "-f", "-p", "4", apk, tmp / "aligned.apk")
    keys = ROOT / ".cache"
    keys.mkdir(exist_ok=True, mode=0o700)
    store = keys / "local.p12"
    keypass = keys / "pass"
    if not store.exists():
        keypass.write_text(secrets.token_urlsafe(30))
        keypass.chmod(0o600)
        run("keytool", "-genkeypair", "-keystore", store, "-storetype", "PKCS12",
            "-alias", "jarvis", "-storepass:file", keypass, "-keyalg", "RSA", "-keysize", "3072",
            "-validity", "9125", "-dname", "CN=Jarvis Local Build")
    signed = BUILD / "Jarvis.apk"
    run(TOOLS / "apksigner", "sign", "--ks", store, "--ks-pass", "file:" + str(keypass),
        "--v4-signing-enabled", "false", "--out", signed, tmp / "aligned.apk")
    run(TOOLS / "apksigner", "verify", "--verbose", signed)
    run(TOOLS / "zipalign", "-c", "4", signed)
    print(signed, hashlib.sha256(signed.read_bytes()).hexdigest())


if __name__ == "__main__":
    with tempfile.TemporaryDirectory(dir=BUILD) as temp:
        build(Path(temp))
