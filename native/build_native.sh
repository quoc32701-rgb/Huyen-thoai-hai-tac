#!/usr/bin/env bash
# Build Huyền Thoại Hải Tặc v2 NATIVE 3D APK (Java + OpenGL ES 3.0, no WebView/HTML assets)
# Usage: ./build_native.sh <versionName> <versionCode> <output.apk>
set -euo pipefail
VERSION_NAME="$1"; VERSION_CODE="$2"; OUTPUT="$3"
ROOT="$(cd "$(dirname "$0")/.." && pwd)"
TOOLCHAIN="$HOME/workspace/proactivity/apk-build/toolchain"
export JAVA_HOME="$TOOLCHAIN/jdk"; export PATH="$JAVA_HOME/bin:$PATH"
SDK="$TOOLCHAIN/android-sdk"; BT="$SDK/build-tools/34.0.0"
ANDROID_JAR="$SDK/platforms/android-34/android.jar"
PROJ="$ROOT/project"; BUILD="$ROOT/native/build"; KEYSTORE="$ROOT/huyenthoaihactac.keystore"
rm -rf "$BUILD"; mkdir -p "$BUILD/compiled-res" "$BUILD/classes" "$BUILD/dex"
sed -e "s/android:versionCode=\"[0-9]*\"/android:versionCode=\"$VERSION_CODE\"/" \
    -e "s/android:versionName=\"[^\"]*\"/android:versionName=\"$VERSION_NAME\"/" \
    "$PROJ/AndroidManifest.xml" > "$BUILD/AndroidManifest.xml"
"$BT/aapt2" compile --dir "$PROJ/res" -o "$BUILD/compiled-res/"
"$BT/aapt2" link -o "$BUILD/app-unsigned.apk" -I "$ANDROID_JAR" \
    --manifest "$BUILD/AndroidManifest.xml" "$BUILD"/compiled-res/*.flat
find "$ROOT/native/src" -name '*.java' > "$BUILD/sources.txt"
javac -encoding UTF-8 -source 8 -target 8 -classpath "$ANDROID_JAR" -d "$BUILD/classes" @"$BUILD/sources.txt"
"$BT/d8" --lib "$ANDROID_JAR" --min-api 26 --output "$BUILD/dex" $(find "$BUILD/classes" -name '*.class')
(cd "$BUILD/dex" && zip -q "$BUILD/app-unsigned.apk" classes.dex)
"$BT/zipalign" -f 4 "$BUILD/app-unsigned.apk" "$BUILD/app-aligned.apk"
mkdir -p "$(dirname "$OUTPUT")"
"$BT/apksigner" sign --ks "$KEYSTORE" --ks-pass "pass:$KEYSTORE_PASS" --key-pass "pass:$KEY_PASS" \
    --out "$OUTPUT" "$BUILD/app-aligned.apk"
echo "Built: $OUTPUT"; ls -lh "$OUTPUT"
