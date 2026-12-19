#!/bin/bash
set -euo pipefail
cd /home/agent/projects/topdon-bridge-20261023
SDK=/home/agent/Android/Sdk
BT=$SDK/build-tools/35.0.0
JAR=$SDK/platforms/android-35/android.jar
mkdir -p classes dex lib/x86_64 testclasses
javac -d testclasses src/win/fantest/obdbridge/Policy.java src/PolicyTest.java
java -cp testclasses PolicyTest
javac --release 8 -classpath "$JAR" -d classes src/win/fantest/obdbridge/*.java
$BT/d8 --lib "$JAR" --output dex classes/win/fantest/obdbridge/*.class
NDK=$SDK/ndk/27.0.12077973/toolchains/llvm/prebuilt/linux-x86_64
$NDK/bin/x86_64-linux-android26-clang -shared -fPIC -O2 restore.c -o lib/x86_64/librestore.so
$BT/aapt package -f -M AndroidManifest.xml -I "$JAR" -F unsigned.apk
(cd dex && zip -q ../unsigned.apk classes.dex)
zip -q unsigned.apk lib/x86_64/librestore.so
$BT/zipalign -f 4 unsigned.apk aligned.apk
$BT/apksigner sign --ks /home/agent/.android/debug.keystore --ks-key-alias androiddebugkey --ks-pass pass:android --key-pass pass:android --out Fantest-OBD-Bridge-0.1.1.apk aligned.apk
$BT/apksigner verify --verbose Fantest-OBD-Bridge-0.1.1.apk
sha256sum Fantest-OBD-Bridge-0.1.1.apk

