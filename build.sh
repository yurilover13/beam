#!/usr/bin/env bash
# Beam build: Java -> dex -> resources -> zipalign -> signed APK.
# Reproducible: everything it needs is in this folder plus the Android SDK.
set -e

HERE="$(cd "$(dirname "$0")" && pwd)"
SDK="${SDK:-/tmp/sdk}"
JAVA_HOME="${JAVA_HOME:-/tmp/jdk}"
export JAVA_HOME
PATH="$JAVA_HOME/bin:$PATH"

BT="$SDK/build-tools/34.0.0"
ANDROID_JAR="$SDK/platforms/android-34/android.jar"
APKTOOL="${APKTOOL:-/tmp/dl/apktool.jar}"
KEYSTORE="$HERE/beam.keystore"
KS_PASS="beam123456"
KS_ALIAS="beam"

cd "$HERE"
rm -rf build/classes build/dex
mkdir -p build/classes build/dex

echo "[1/6] javac"
javac -source 8 -target 8 -nowarn \
  -bootclasspath "$ANDROID_JAR" -cp "$ANDROID_JAR" \
  -d build/classes $(find src/sources -name '*.java')

echo "[2/6] d8"
"$BT/d8" --release --min-api 21 --lib "$ANDROID_JAR" --output build/dex \
  $(find build/classes -name '*.class')

echo "[3/6] apktool (resources, manifest, assets)"
rm -rf build/res
cp -r decoded build/res
rm -rf build/res/smali build/res/smali_classes* build/res/original build/res/build
java -jar "$APKTOOL" b build/res -o build/unsigned.apk --use-aapt2 >/dev/null

echo "[4/6] inject dex, drop old signature, keep resources.arsc stored"
python3 - "$HERE" <<'PY'
import os, sys, zipfile
here = sys.argv[1]
src = os.path.join(here, 'build/unsigned.apk')
dex = os.path.join(here, 'build/dex/classes.dex')
out = os.path.join(here, 'build/patched.apk')
zin = zipfile.ZipFile(src, 'r')
zout = zipfile.ZipFile(out, 'w')
stored = ('resources.arsc', 'res/raw/castclient_p12')
for item in zin.infolist():
    name = item.filename
    if name.startswith('META-INF/'):
        continue
    if name == 'classes.dex':
        continue
    data = zin.read(name)
    comp = zipfile.ZIP_STORED if (name in stored or name.endswith('.png')) else zipfile.ZIP_DEFLATED
    zi = zipfile.ZipInfo(name, date_time=item.date_time)
    zi.compress_type = comp
    zi.external_attr = item.external_attr
    zout.writestr(zi, data)
zi = zipfile.ZipInfo('classes.dex', date_time=(2026, 12, 10, 18, 0, 0))
zi.compress_type = zipfile.ZIP_DEFLATED
zout.writestr(zi, open(dex, 'rb').read())
zout.close()
zin.close()
os.replace(out, src)
print('    dex injected')
PY

echo "[5/6] zipalign"
"$BT/zipalign" -f -p 4 build/unsigned.apk build/aligned.apk

echo "[6/6] apksigner"
if [ ! -f "$KEYSTORE" ]; then
  keytool -genkeypair -keystore "$KEYSTORE" -alias "$KS_ALIAS" \
    -keyalg RSA -keysize 2048 -validity 10000 \
    -storepass "$KS_PASS" -keypass "$KS_PASS" \
    -dname "CN=Beam, O=Beam, C=HU"
fi
"$BT/apksigner" sign --ks "$KEYSTORE" --ks-key-alias "$KS_ALIAS" \
  --ks-pass "pass:$KS_PASS" --key-pass "pass:$KS_PASS" \
  --v1-signing-enabled true --v2-signing-enabled true --v3-signing-enabled true \
  --out Beam-1.3.3.apk build/aligned.apk

echo
echo "built: $HERE/Beam-1.3.3.apk"
ls -l Beam-1.3.3.apk
