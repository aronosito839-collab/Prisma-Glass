#!/usr/bin/env bash
# Compila Prisma Glass sin Gradle: aapt2 + javac + d8 + zipalign + apksigner.
set -euo pipefail
cd "$(dirname "$0")"

TC="${ANDROID_TOOLCHAIN:-$HOME/.android-toolchain}"
export JAVA_HOME="${JAVA_HOME:-$TC/jdk}"
export PATH="$JAVA_HOME/bin:$PATH"
SDK="${ANDROID_SDK_ROOT:-$TC/sdk}"
BT="$SDK/build-tools/34.0.0"
ANDROID_JAR="$SDK/platforms/android-34/android.jar"
OUT="${1:-$PWD/PrismaGlass.apk}"

rm -rf build
mkdir -p build/gen build/classes build/dex "$(dirname "$OUT")"

echo "== Recursos =="
"$BT/aapt2" compile --dir res -o build/res.zip
"$BT/aapt2" compile --dir libs/liquidglass/res -o build/res-lib.zip
"$BT/aapt2" link -o build/unsigned.apk \
  -I "$ANDROID_JAR" \
  --manifest AndroidManifest.xml \
  --java build/gen \
  --min-sdk-version 26 --target-sdk-version 34 \
  --extra-packages com.example.liquidglass \
  build/res.zip build/res-lib.zip

echo "== Java =="
find src build/gen -name '*.java' > build/sources.txt
javac -encoding UTF-8 -source 11 -target 11 \
  -cp "$ANDROID_JAR:libs/liquidglass/classes.jar:libs/kotlin-stdlib.jar" \
  -d build/classes @build/sources.txt

echo "== Dex =="
"$BT/d8" --lib "$ANDROID_JAR" --min-api 26 --output build/dex \
  $(find build/classes -name '*.class') libs/liquidglass/classes.jar libs/kotlin-stdlib.jar

cp build/unsigned.apk build/with-dex.apk
(cd build/dex && zip -q ../with-dex.apk classes*.dex)
# Libreria QWEA0/Liquid-Glass-Android (MIT): .so nativos del AAR oficial
mkdir -p build/lib && cp -r libs/liquidglass/jni/* build/lib/ 2>/dev/null || true
(cd build && zip -q with-dex.apk -r lib)

echo "== Alinear y firmar (debug) =="
"$BT/zipalign" -f -p 4 build/with-dex.apk build/aligned.apk
mkdir -p signing
if [ ! -f signing/debug.keystore ]; then
  keytool -genkeypair -keystore signing/debug.keystore -storepass android -keypass android \
    -alias androiddebugkey -keyalg RSA -keysize 2048 -validity 10000 \
    -dname "CN=Prisma Glass,O=Prisma Glass" >/dev/null 2>&1
fi
"$BT/apksigner" sign --ks signing/debug.keystore --ks-pass pass:android \
  --key-pass pass:android \
  --v1-signing-enabled false --v2-signing-enabled true --v3-signing-enabled true \
  --out "$OUT" build/aligned.apk

echo "== Verificación =="
"$BT/apksigner" verify --verbose --print-certs "$OUT"
"$BT/aapt2" dump badging "$OUT" > build/badging.txt
head -8 build/badging.txt
ls -lh "$OUT"
echo "APK lista: $OUT"
