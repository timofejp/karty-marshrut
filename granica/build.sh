#!/bin/bash
# sudo apt-get install aapt apksigner zipalign dalvik-exchange
# ./build.sh android-all.jar(API 34, org.robolectric:android-all) key.jks выход.apk   (assets: node mkdata.js)
set -e
AJ=$1 KEY=$2 OUT=$3
cd "$(dirname "$0")"
rm -rf build; mkdir -p build/gen build/cls
aapt2 compile --dir res -o build/res.zip
aapt2 link -o build/base.apk -I "$AJ" --manifest AndroidManifest.xml -A assets --java build/gen build/res.zip
javac -encoding UTF-8 -nowarn -source 8 -target 8 -classpath "$AJ" -d build/cls build/gen/pl/granica/R.java src/pl/granica/*.java
dalvik-exchange --dex --min-sdk-version=29 --output=build/classes.dex build/cls
(cd build && zip -q base.apk classes.dex)
zipalign -f 4 build/base.apk build/aligned.apk
apksigner sign --ks "$KEY" --ks-pass pass:granica-key --out "$OUT" build/aligned.apk
apksigner verify --min-sdk-version 29 "$OUT"
