#!/bin/bash
set -e
export PATH=$HOME/jdk17/bin:$PATH
export OPENSSL_CONF=/dev/null
SDK=/usr/lib/android-sdk
BT=$SDK/build-tools/35.0.0
AJ=$SDK/platforms/android-35/android.jar
cd "$(dirname "$0")"

APP=app/src/main
rm -rf build/gen build/classes build/dex build/res.zip build/base.apk build/aligned.apk
mkdir -p build/gen build/classes build/dex

# manifesto com o applicationId resolvido (o Gradle faz isso, aqui é na mão)
sed -e 's/${applicationId}/com.moraes.mods/g' \
    -e 's|xmlns:android="http://schemas.android.com/apk/res/android"|xmlns:android="http://schemas.android.com/apk/res/android" package="com.moraes.mods"|' \
    $APP/AndroidManifest.xml > build/AndroidManifest.xml

echo "[1/6] aapt2 compile"
$BT/aapt2 compile --dir $APP/res -o build/res.zip

echo "[2/6] aapt2 link"
$BT/aapt2 link -o build/base.apk -I "$AJ" \
  --manifest build/AndroidManifest.xml --java build/gen \
  --min-sdk-version 26 --target-sdk-version 33 \
  --version-code 21 --version-name "2.1" \
  build/res.zip

echo "[3/6] javac"
javac -nowarn -encoding UTF-8 -source 11 -target 11 -classpath "$AJ" \
  -d build/classes $(find $APP/java build/gen -name '*.java')

echo "[4/6] d8"
$BT/d8 --release --lib "$AJ" --min-api 26 --output build/dex \
  $(find build/classes -name '*.class')

echo "[5/6] empacotando"
( cd build/dex && zip -q -9 ../base.apk classes.dex )
$BT/zipalign -f 4 build/base.apk build/aligned.apk

echo "[6/6] assinando"
$BT/apksigner sign --key build/key.pk8 --cert build/cert.pem \
  --v1-signing-enabled true --v2-signing-enabled true --v3-signing-enabled true \
  --out MoraesMods-Spoof.apk build/aligned.apk
$BT/apksigner verify --verbose MoraesMods-Spoof.apk | head -6
ls -la MoraesMods-Spoof.apk
