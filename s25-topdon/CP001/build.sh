#!/bin/bash
set -euo pipefail
cd "$(dirname "$0")"
SDK=/home/agent/Android/Sdk
BT="$SDK/build-tools/35.0.0"
JAR="$SDK/platforms/android-35/android.jar"
NDK="$SDK/ndk/27.0.12077973/toolchains/llvm/prebuilt/linux-x86_64/bin"
mkdir -p tests classes dex lib/x86_64
javac -d tests src/win/fantest/obdbridge/Policy*.java
java -cp tests win.fantest.topdonbridge.PolicyTest
"$NDK/x86_64-linux-android26-clang" -shared -fPIC -O2 usbrestore.c -o lib/x86_64/libusbrestore.so
"$BT/aapt" package -f -M AndroidManifest.xml -I "$JAR" -F resources.apk
javac --release 8 -classpath "$JAR" -d classes src/win/fantest/obdbridge/{Policy,Native,MainActivity,BridgeService}.java
"$BT/d8" --lib "$JAR" --min-api 26 --output dex $(find classes -name '*.class')
cp resources.apk unsigned.apk
zip -q -u unsigned.apk dex/classes.dex
zip -qd unsigned.apk dex/classes.dex
(cd dex && zip -q -u ../unsigned.apk classes.dex)
zip -q -u unsigned.apk lib/x86_64/libusbrestore.so
"$BT/zipalign" -f 4 unsigned.apk aligned.apk
"$BT/apksigner" sign --ks /home/agent/.android/debug.keystore --ks-pass pass:android --key-pass pass:android --out Fantest-OBD-Bridge-0.1.0.apk aligned.apk
"$BT/apksigner" verify --verbose Fantest-OBD-Bridge-0.1.0.apk
sha256sum Fantest-OBD-Bridge-0.1.0.apk
