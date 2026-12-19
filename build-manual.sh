#!/bin/bash
# Build manual do Moraes Mods (sem Gradle) — aapt2 + javac + d8 + apksigner
set -e

SDK=/usr/lib/android-sdk
BT=$SDK/build-tools/35.0.0
JAR=$SDK/platforms/android-35/android.jar
ROOT=/tmp/repo-check
OUT=$ROOT/build/apk
SO=$ROOT/build/ndk/libmoraesspoof.so

echo "== 1/7 limpando"
rm -rf "$OUT"
mkdir -p "$OUT/gen" "$OUT/obj" "$OUT/dex"

sed "s|<manifest |<manifest package=\"com.moraes.mods\" |" "$ROOT/app/src/main/AndroidManifest.xml" > "$OUT/AndroidManifest.xml"

echo "== 2/7 aapt2 compile"
"$BT/aapt2" compile --dir "$ROOT/app/src/main/res" -o "$OUT/res.zip"

echo "== 3/7 aapt2 link"
"$BT/aapt2" link \
  -o "$OUT/base.apk" \
  -I "$JAR" \
  --manifest "$OUT/AndroidManifest.xml" \
  --java "$OUT/gen" \
  --min-sdk-version 26 \
  --target-sdk-version 33 \
  --version-code 25 \
  --version-name 2.5 \
  -R "$OUT/res.zip" \
  --auto-add-overlay

echo "== 4/7 javac"
javac -source 8 -target 8 -encoding UTF-8 -nowarn \
  -bootclasspath "$JAR:$BT/core-lambda-stubs.jar" \
  -cp "$JAR:$ROOT/app/libs/api-82.jar" \
  -d "$OUT/obj" \
  $(find "$ROOT/app/src/main/java" "$OUT/gen" -name "*.java")

echo "== 5/7 d8"
"$BT/d8" --release --lib "$JAR" --min-api 26 \
  --output "$OUT/dex" \
  $(find "$OUT/obj" -name "*.class")

echo "== 6/7 empacotando"
cd "$OUT"
mkdir -p pkg
cd pkg
unzip -q -o ../base.apk
cp ../dex/classes.dex .
mkdir -p lib/arm64-v8a assets
cp "$SO" lib/arm64-v8a/libmoraesspoof.so
cp "$ROOT/app/src/main/assets/xposed_init" assets/xposed_init
zip -q -r -X ../app-unsigned.apk .
cd ..

"$BT/zipalign" -p -f 4 app-unsigned.apk app-aligned.apk

echo "== 7/7 assinando"
"$BT/apksigner" sign \
  --ks "$ROOT/app/moraes.keystore" \
  --ks-type pkcs12 \
  --ks-pass pass:moraes123 \
  --key-pass pass:moraes123 \
  --ks-key-alias moraes \
  --out "$ROOT/MoraesMods.apk" \
  app-aligned.apk

echo "== OK"
"$BT/apksigner" verify --print-certs "$ROOT/MoraesMods.apk" | head -4
ls -la "$ROOT/MoraesMods.apk"
